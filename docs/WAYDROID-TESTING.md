# Testing in Waydroid

Waydroid is the fast UI loop for Config Tuner. It does not replace a real Feral game on a tablet, but it exercises the Compose UI, the system document picker, file writes and the Back confirmation against a real Android runtime.

## Prerequisites

- Waydroid is running on the host.
- The ADB connection is authorised:

```bash
waydroid status
waydroid adb connect
adb -s 192.168.240.112:5555 shell getprop ro.build.version.sdk
```

The default serial used by the harness is `192.168.240.112:5555`.

## Run the smoke test

```bash
python3 scripts/waydroid_ui_smoke.py
```

The script installs `app/build/outputs/apk/debug/app-debug.apk`, imports `testdata/tomb-raider-preferences-sample.xml` through the **Manual file** picker, changes **Fullscreen** to **Off**, saves it, verifies the XML on disk, then checks that a dirty Back press shows **Discard unsaved changes?**.

Useful options:

```bash
python3 scripts/waydroid_ui_smoke.py \
  --serial 192.168.240.112:5555 \
  --apk app/build/outputs/apk/debug/app-debug.apk \
  --fixture testdata/tomb-raider-preferences-sample.xml
```

## Layout gate

`scripts/verify_ui.py` is the deterministic check that a screen has not broken: it dumps the
`uiautomator` tree at each font scale and looks for four viewport-relative failures — two text
rectangles intersecting (`OVERLAP`), text past the window edge (`CLIPPED`), text ending exactly
on the fold (`SHEARED`), and labels truncated with an ellipsis (`ELLIPSIS`). No vision model,
no judgement, so the same tree gives the same verdict.

```bash
python3 scripts/verify_ui.py --self-test                       # offline; proves each detector fires
python3 scripts/verify_ui.py --serial 192.168.240.112:5555 \
  --screen editor --scales 1.0,1.3,2.0
python3 scripts/verify_ui.py --serial 10.0.0.224:5555 --screen setup --scales 1.0,2.0 --json
```

Exit 0 is clean, 1 means findings, 2 means it could not run — a 2 is never a pass. Each run
writes `result.json`, plus a screenshot and XML dump per scale, and restores `font_scale`,
`wm size` and `wm density` afterwards by parsing the `Override ...` line (the physical line is
always printed first, so testing for `Physical density` alone silently wipes an override).

`--screen setup` stops on the Root/Shizuku/Manual file route cards; `--screen editor` imports
`testdata/tomb-raider-preferences-sample.xml` first. The gate installs the APK itself and takes
a per-device `flock` at `/tmp/hermes-adb-<serial>.lock` for the whole run, so it queues behind
the adb skill's `dump_ui.py` and any parallel agent instead of interleaving taps with them.
`--replace` allows uninstall-then-install when a differently-signed build is already present;
it also deletes app-private backups, so use it on test devices only.

Screen coverage is not symmetric. The editor route depends on DocumentsUI listing the fixture;
when the tablet's Downloads folder holds dozens of files it does not appear in the visible
list, so `--screen setup` is the reliable tablet check and the editor screen is checked on
Waydroid.

## MediaProvider quirk

A file pushed with `adb push` is visible in DocumentsUI but is not readable by the app until MediaProvider has scanned it. The harness broadcasts the scan automatically. For manual testing:

```bash
adb -s 192.168.240.112:5555 shell am broadcast \
  -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
  -d file:///sdcard/Download/tomb-raider-smoke.xml
```

This is a Waydroid/MediaProvider issue, not an app permission bug.

## What this does not cover

- Root and Shizuku access paths.
- A real installed Feral game and its private `Android/data` directory.
- Sensor/gyro behaviour.
- Production signing or store installation.
