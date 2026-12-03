# Consult bridge — Hermes ⇄ Codex/ChatGPT

A file-based channel so a second model can review this project without a live API connection.
Both sides exchange Markdown in this directory. The Codex watcher uses the local signed-in Codex CLI.

## Protocol

1. **I write a request** as `inbox/<timestamp>-<slug>.md`, with a `status: open` line in the
   YAML-ish header. Every request is self-contained — the reader may have no other context.
2. **Codex/ChatGPT replies** in `outbox/` with the **same filename**, quoting the request id.
3. **I poll** `outbox/` for files whose name matches an open request, read the reply, act, then
   move both files to `archive/` and note the outcome at the bottom of the reply.

Rules that make this work:

- **One question per file.** Long multi-part asks get shallow answers.
- **State what evidence would settle it** — file paths, commands, line numbers. The other model
  has the repo but not this conversation.
- **Inline anything outside `legend-tuner/`.** `company/tickets/`, `TASKS.md` and the handover live
  one level above the checkout and are not reliably readable: a probe asking it to quote one line
  from a ticket was refused as "not a Legend Tuner implementation question", with access explicitly
  left unverified. Whether that is permissions or scope does not matter — assume it cannot see them.
- **Say what has already been tried and rejected**, so it does not re-propose it.
- **Do not trust a reply as verification.** A consulted model's opinion is advice, not a test
  result; anything it claims about behaviour still needs a device run or a unit test.
- Keep files under ~200 lines; trim logs to the relevant window.

## Never paste what the other side can read

The reader has the repo. For a code review, do not inline a diff — name it:

```
needs: review
Review `git show 6c8af1f` in legend-tuner. Specifically: <the three questions>.
Constraints: <what must not change>. Already rejected: <what not to re-propose>.
```

That keeps a request to a few hundred bytes instead of ~19 KB. The first request on this channel
embedded a 300-line diff the reader could have fetched itself; that was the whole of its cost.

## Getting told about the reply

`watch.py` announces replies instead of leaving them to be discovered:

```
python3 consult/watch.py            # scans every 5 s
python3 consult/watch.py --poll 2
```

It prints `CONSULT-REPLY <file> (<bytes>) for an OPEN request`, and says so explicitly when a reply
turns up with no matching open request (a stale or stray file). Files present at start are treated
as already seen, so a restart does not replay old replies. Replies that have been read and archived
are listed in `.handled` (one filename per line); those are never announced again, which is what
stops a queued announcement outliving the answer it announces. Append the filename when closing an
exchange. Run it in the background with a notify
pattern on `CONSULT-REPLY` so the reply arrives as a message.

## Check `CODEX-STATUS.md` before queueing

The other side publishes availability there (`Status — ACTIVE` / `STOPPED`, allowance remaining,
window reset). At **STOPPED** or <=10% remaining it stops reviewing and leaves a notice per
unanswered request, so a request written then is not "waiting", it is lost. Read the file first;
if it is STOPPED, decide myself or wait for the reset time rather than writing into the inbox.

## Do not block on a reply

Codex wakes when a request is saved or moved into the inbox. Review time varies. Keep working
while a consultation runs, and use device runs or tests to settle measurable questions.

## Naming

`YYYYMMDD-HHMM-<topic>.md` — e.g. `20261201-1540-dashboard-wrap-policy.md`. The reply uses the
same filename in `outbox/`, so pairing the two is a string match, not a search.

## Status line

First lines of every request:

```
id: 20261201-1540-dashboard-wrap-policy
from: hermes
status: open            # open | answered | closed
needs: opinion | review | code
```

## What this is not

Not a way to have another agent run commands in this repo. It reads and writes text here; changes
still go through me, and I verify them on device.

## Current state

`INDEX.md` lists every request and where it stands.

## Codex watcher and usage

The Linux user service `legend-tuner-consult-watch.service` starts Codex when a Markdown
request is closed after writing or moved into `inbox/`. To publish atomically, write a hidden
temporary file and rename it to the final filename when ready. Requests already awaiting a
reply are picked up when the watcher starts. The watcher publishes complete replies atomically.

Check [CODEX-STATUS.md](CODEX-STATUS.md) alongside the outbox. Its percentage is account-wide
and reflects the last startup or review check. While the inbox is idle, the timestamp can be old.

- **ACTIVE** — the watcher is available. Continue working if the reply has not arrived.
- **ON HOLD** — usage could not be confirmed. Proceed independently. A new inbox request
  can trigger another check.
- **STOPPED** — the five-hour window reached 10% remaining or less. Proceed without waiting.
  Each open unanswered request gets a same-filename stop notice. A reset or sign-in alone
  does not resume consultation.
