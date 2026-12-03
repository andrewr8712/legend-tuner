# TICKET-0019 — A large config file kills the app (OutOfMemoryError)

**Owner:** compose · **Status:** **fixed 2026-12-01 in `d1f483a` — option A (size cap). Option B (streaming parse) remains open** · **Found:** 2026-12-01 during #16
**Tree:** `2f6a310` (material3 1.4.0, Material Symbols) · **Device:** TB520FU `10.0.0.224:5555`,
API 37, `Override density 288`, font_scale 1.0

## What happens

Open a config file of roughly 20 MB or more and the app process dies. There is no error
screen, no toast, no dialog — the window disappears and the launcher is behind it.

Measured on the tablet, three sizes, same import path (Manual file → picker → file):

| File | Values | Result |
|---|---|---|
| 15.6 MB | 120,469 | imports fine in **< 350 ms** |
| 22.7 MB | 190,000 | **`java.lang.OutOfMemoryError`, process killed** |
| 92.1 MB | 700,000 | **`java.lang.OutOfMemoryError`, process killed** |

So the ceiling is somewhere between 15.6 MB and 22.7 MB. The two failures are the same
crash; the larger one is not a different mode.

## Evidence

```
12-01 05:40:45.666 27461 27461 E AndroidRuntime: FATAL EXCEPTION: main
12-01 05:40:45.666 27461 27461 E AndroidRuntime: Process: dev.legendtuner.app.debug, PID: 27461
12-01 05:40:45.666 27461 27461 E AndroidRuntime: java.lang.OutOfMemoryError: OutOfMemoryError
thrown while trying to throw an exception; no stack trace available
```

Note what the message says: the JVM could not even build the exception it wanted to throw. This
is heap exhaustion, not a stack overflow or a bad-input exception.

## Root cause

`ConfigDocument.parse` builds a **DOM**:

- `app/src/main/java/dev/legendtuner/app/data/ConfigDocument.kt:227` — `fun parse(bytes: ByteArray)`
- `…:242` — `val doc = builder.parse(ByteArrayInputStream(bytes))`
- `…:250` — `fun parse(text: String) = parse(text.toByteArray(UTF_8))`

The whole file is materialised twice before parsing starts (a `ByteArray`, then a `String`
copy for the text overload), and then the DOM holds an object graph for every key and value.
Real Feral configs are ~45 KB (`testdata/tomb-raider-preferences-sample.xml` is 45,409 bytes),
so a 20 MB input asks for perhaps two orders of magnitude more memory than the app ever
allocates in normal use.

**Not yet verified:** whether the read runs off the main thread. The crash is tagged
`FATAL EXCEPTION: main`, which suggests the parse is on the main thread, but that is inference
from the log tag, not from reading the call site. Confirm before claiming an ANR risk in
addition to the OOM.

## Second symptom worth deciding on

No frame of the "READING CONFIG" loading screen appeared in a **10 fps screen recording** of the
15.6 MB import. At that speed the parse is over before a frame is painted; at larger sizes the
process dies first. Two readings, and the ticket should pick one:

1. The load is simply too fast to see — the screen is correct, the sample is the problem.
2. The parse runs synchronously, so the loading state never gets a frame at all — the screen
   exists but is dead code for this path.

(2) would also mean every import blocks the UI thread, which is a bigger deal than the OOM.

## Options

**A · Cap the size with a clear message (small, do first).**
Read the file length (`ContentResolver`/SAF gives it, or `available()`), refuse above a cap
with a real error surface — "This file is 22.7 MB; Config Tuner opens files up to N MB" — and
keep the app alive. Turns a crash into a message.

Open question for the cap: the practical ceiling measured here is between 15.6 and 22.7 MB on
a device with a healthy heap, so a cap near **10 MB** leaves margin for a smaller heap, and is
still ~200× the largest real config.

**B · Stream the parse (real fix, bigger).**
Replace the DOM with `XmlPullParser` fed from an `InputStream`, building only the model the app
needs (`LinkedHashMap<String, String>` per key + the value nodes). Memory becomes proportional
to the document's value count rather than its byte size, and the 92 MB file becomes slow rather
than fatal. Touches `ConfigDocument.parse` and anything that assumes random access to the DOM.

**C · Both.** B for correctness, A as the outer guard for the pathological case where a
streamed parse still would not finish in reasonable time.

Recommendation: **A now, C's habit later** — but do not start B without checking whether the
in-memory document model is load-bearing elsewhere (the raw-XML view and the backup diff both
read it).

## What was done (`d1f483a`)

Option A, in two stages, because the failure had two causes:

- `data/DocumentSize.kt` adds `MAX_BYTES` (10 MB), `DocumentTooLargeException` and
  `readBounded()` — a 64 KB-buffered read that throws as soon as the total passes the limit, so
  a 92 MB file is never allocated. It replaces `readBytes()` in the SAF path, the root/manual
  file path, the Shizuku `FileService` and `BackupStore`.
- `ConfigFileLoader` refuses on the size the filesystem reports, *before* reading, so the user
  sees the real size rather than the amount a bounded read got through ("10.1 MB" in the first
  iteration of this fix; the shipped message says "21.7 MB" for a 22,702,079-byte file).
- `ConfigDocument.parse(bytes, maxBytes)` keeps a last-line check for callers that pass an
  array directly.

Verified on the TB520FU with the exact 22,702,079-byte file that used to kill the process: the
app stays up and shows "This file is 21.7 MB; Config Tuner opens config files up to 10.0 MB."
90 unit tests (86 + 4 new) green; matrix diff vs `baseline-5d7e1c1` identical on all four shots.

**Residual risk, unchanged:** the DOM is still the memory model, so a file just under the cap
still costs roughly ten times its size in heap. Option B (XmlPullParser streaming) is the real
fix and is still worth doing before the cap is ever raised.

## Acceptance criteria

- A config above the cap produces a user-visible error and **no crash**; process survives.
- The 22.7 MB and 92.1 MB files from this ticket no longer kill the app.
- 86 unit tests still green; `scripts/verify_ui.py --self-test` still PASS.
- Gate and `shot_matrix compare` unchanged at 1.0/2.0 on the tablet (an error path should not
  move the normal screens).
- A new unit test constructs an oversized input and asserts the refusal, so the guard cannot be
  removed silently.

## Out of scope

- Making normal 45 KB imports faster — they are already <350 ms.
- The `MotionScheme` question in #16; this ticket only unblocks the ability to observe it.

## Reproducing

The fixtures are not committed (they are 15–90 MB of synthetic `<key>`/`<value>` rows). To
rebuild one: take `testdata/tomb-raider-preferences-sample.xml` and insert N copies of
`<key name="HKEY_CURRENT_USER\Software\F<N>"><value name="v<N>" type="string">p-<N></value></key>`
before `</registry>`. At N = 190,000 the file is 22.7 MB and reliably OOMs on the TB520FU.
Push to `/sdcard/Download/`, broadcast `MEDIA_SCANNER_SCAN_FILE`, then import via
Manual file → picker search.
