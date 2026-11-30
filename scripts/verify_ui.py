#!/usr/bin/env python3
"""Deterministic UI gate for Config Tuner on a device, emulator or Waydroid.

Turns "the fix looks right" into a number. Every check is derived from a
`uiautomator dump`, so it needs no vision model and no judgement, and it exits
non-zero the moment a screen would have to be defended rather than asserted.

Checks, all viewport-relative:

  OVERLAP   two text nodes whose rectangles intersect - the failure that made a
            settings group header read "IMAGE QUALITYSETTING / S".
  CLIPPED   a text node that extends past the window edge - the failure that
            turned "Dashboard" into "Dashboa" with no ellipsis, because the
            parent clipped it instead of the Text measuring against it.
  SHEARED   a text node whose bottom sits on the viewport fold while its
            container scrolls - the FS-2 failure.
  ELLIPSIS  a text node that ends in "..." - truncated copy the user cannot read.

Usage:
    python3 scripts/verify_ui.py --serial 192.168.240.112:5555
    python3 scripts/verify_ui.py --serial 10.0.0.224:5555 --screen editor \
        --scales 1.0,1.3,2.0 --out /tmp/gate
    python3 scripts/verify_ui.py --build            # assembleDebug first
    python3 scripts/verify_ui.py --json             # machine-readable result

Exit: 0 all checks clean, 1 findings, 2 could not run (device/app/build).

The script restores font_scale, wm size and wm density on the way out, in a
finally block, including on failure.
"""
from __future__ import annotations

import argparse
import fcntl
import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = "dev.legendtuner.app.debug"
ACTIVITY = f"{PACKAGE}/dev.legendtuner.app.MainActivity"
DEFAULT_APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
FIXTURE = ROOT / "testdata/tomb-raider-preferences-sample.xml"
BOUNDS = re.compile(r"^\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]$")
# The pushed name is fixed here: the handover path and the picker selector must agree,
# and a rename in one place silently becomes "the picker never listed the fixture".
REMOTE_FIXTURE = "verify-ui-fixture.xml"


class GateError(RuntimeError):
    pass


def adb(serial: str, *args: str, check: bool = True) -> str:
    r = subprocess.run(["adb", "-s", serial, *args], capture_output=True, text=True)
    if check and r.returncode != 0:
        raise GateError(f"adb {' '.join(args)} failed: {r.stderr.strip()}")
    return r.stdout


def get(serial: str, shell: str) -> str:
    return adb(serial, "shell", shell).strip()


def dump(serial: str) -> tuple[list[dict], tuple[int, int]]:
    """Return (text nodes, (width, height)) for the current screen."""
    adb(serial, "shell", "uiautomator", "dump", "/sdcard/verify_ui.xml", check=False)
    raw = adb(serial, "exec-out", "cat", "/sdcard/verify_ui.xml")
    try:
        root = ET.fromstring(raw)
    except ET.ParseError as e:
        raise GateError(f"could not parse UI hierarchy: {e}") from e

    width, height = 0, 0
    nodes: list[dict] = []
    for node in root.iter("node"):
        m = BOUNDS.match(node.get("bounds", ""))
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        width = max(width, x2)
        height = max(height, y2)
        label = (node.get("text") or node.get("content-desc") or "").strip()
        if not label:
            continue
        nodes.append({
            "text": label.replace("\n", " / "),
            "bounds": [x1, y1, x2, y2],
            "scrollable": node.get("scrollable") == "true",
            "package": node.get("package", ""),
        })
    if not width:
        raise GateError("empty UI hierarchy (screen off, or uiautomator unavailable)")
    return nodes, (width, height)


def intersect(a: list[int], b: list[int]) -> bool:
    return not (a[2] <= b[0] or b[2] <= a[0] or a[3] <= b[1] or b[3] <= a[1])


def audit(nodes: list[dict], size: tuple[int, int], scale: str, shots: dict) -> list[dict]:
    width, height = size
    findings: list[dict] = []

    def add(kind: str, text: str, detail: str, bounds: list[int]) -> None:
        findings.append({"scale": scale, "kind": kind, "text": text[:60],
                         "detail": detail, "bounds": bounds,
                         "screenshot": shots.get(scale, "")})

    # CLIPPED: a node reaching past the window edge. 2px tolerance for rounding.
    for n in nodes:
        x1, y1, x2, y2 = n["bounds"]
        if x2 > width + 2:
            add("CLIPPED", n["text"], f"right edge {x2} > viewport {width}", n["bounds"])
        elif x1 < -2:
            add("CLIPPED", n["text"], f"left edge {x1} < 0", n["bounds"])
        elif y2 > height + 2:
            add("CLIPPED", n["text"], f"bottom {y2} > viewport {height}", n["bounds"])

    # SHEARED: a text row ending exactly on the fold inside a scrollable screen.
    if any(n["scrollable"] for n in nodes):
        for n in nodes:
            if abs(n["bounds"][3] - height) <= 2 and n["bounds"][1] < height - 2:
                add("SHEARED", n["text"],
                    f"ends on the fold at {n['bounds'][3]} in a scrollable screen", n["bounds"])

    # ELLIPSIS: truncated copy.
    for n in nodes:
        t = n["text"].rstrip()
        if t.endswith("...") or t.endswith("\u2026"):
            add("ELLIPSIS", n["text"], "label truncated for the user", n["bounds"])

    # OVERLAP: text-on-text collisions between distinct labels.
    texts = [n for n in nodes if n["text"]]
    for i in range(len(texts)):
        for j in range(i + 1, len(texts)):
            a, b = texts[i], texts[j]
            if a["text"] == b["text"]:
                continue
            if intersect(a["bounds"], b["bounds"]):
                # Ignore identical geometry trees (a parent carrying the child's text).
                if a["bounds"] == b["bounds"]:
                    continue
                add("OVERLAP", f"{a['text']}  |  {b['text']}",
                    "text rectangles intersect", a["bounds"])
    return findings


def device_lock(serial: str, timeout: float = 90.0):
    """Serialise whole runs per device with the same lock file the adb skill uses.

    Parallel workers and this gate share one phone/emulator; without the lock one
    agent's tap can land between another's dump and the coordinates read from it.
    The path matches dump_ui.py (/tmp/hermes-adb-<serial>.lock) so both tools queue
    on the same lock rather than one each.
    """
    path = f"/tmp/hermes-adb-{serial}.lock"
    fh = open(path, "w")
    deadline = time.monotonic() + timeout
    while True:
        try:
            fcntl.flock(fh, fcntl.LOCK_EX | fcntl.LOCK_NB)
            return fh
        except BlockingIOError:
            if time.monotonic() >= deadline:
                fh.close()
                raise GateError(f"{serial} stayed locked for {timeout:.0f}s by another agent")
            time.sleep(0.5)


def install(serial: str, apk: Path, replace: bool) -> None:
    """Install the APK, refusing to wipe app data on a signature mismatch unless asked.

    A build from a different machine (or a different debug keystore) cannot update
    an existing install: adb reports INSTALL_FAILED_UPDATE_INCOMPATIBLE. Wiping the
    package also wipes its app-private backups, so this is opt-in.
    """
    r = subprocess.run(["adb", "-s", serial, "install", "-r", str(apk)],
                       capture_output=True, text=True)
    if r.returncode == 0:
        return
    if "INSTALL_FAILED_UPDATE_INCOMPATIBLE" in (r.stdout + r.stderr):
        if not replace:
            raise GateError(
                "the device already has this package installed with a different signing key "
                "(INSTALL_FAILED_UPDATE_INCOMPATIBLE). Re-run with --replace to uninstall it "
                "first, which also deletes app-private backups on that device."
            )
        adb(serial, "uninstall", PACKAGE, check=False)
        adb(serial, "install", str(apk))
        return
    raise GateError(f"adb install failed: {(r.stdout + r.stderr).strip()}")


def build(timeout: int = 900) -> None:
    import os
    env = dict(os.environ)
    cmd = (f"source /home/andrew/android-dev/env.sh >/dev/null 2>&1; "
           f"export GRADLE_USER_HOME={ROOT}/.gradle-home; "
           f"flock -w 900 /raid/Workspaces/legend-tuner/.build.lock "
           f"{ROOT}/gradlew --offline -q :app:testDebugUnitTest :app:assembleDebug")
    r = subprocess.run(["bash", "-lc", cmd], capture_output=True, text=True, env=env, timeout=timeout)
    if r.returncode != 0:
        tail = (r.stdout + r.stderr).strip().splitlines()[-12:]
        raise GateError("build failed:\n" + "\n".join(tail))


def _labelled(nodes: list[dict], fragment: str) -> list[dict]:
    return [n for n in nodes if fragment.lower() in n["text"].lower()]


def _lowest(hits: list[dict]) -> dict:
    """The candidate furthest down the screen.

    DocumentsUI paints "Downloads" twice at once: as the app-bar breadcrumb and as
    the row inside the roots drawer. The drawer row is always the lower of the two,
    so taking the lowest match taps the row instead of the breadcrumb - which is
    what a plain label match did, leaving the drawer open and the fixture unlisted.
    """
    return max(hits, key=lambda n: (n["bounds"][1] + n["bounds"][3]) // 2)


def _tap_node(serial: str, node: dict) -> None:
    x1, y1, x2, y2 = node["bounds"]
    adb(serial, "shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))


def select_in_picker(serial: str, name: str, timeout: float = 25.0) -> None:
    """Pick `name` in DocumentsUI without fighting its drawer.

    The roots drawer is a *toggle*, so the old polling loop - which tapped "Show
    roots" on every 0.7 s tick - closed the drawer it had just opened. On the
    tablet in landscape that left the drawer shut for the whole run and the
    fixture (below the fold in a crowded Downloads) was never listed, which is
    why `--screen editor` failed there and passed on Waydroid. Each step below
    happens once, then the screen is re-read; the picker's search box is the
    escalation, because it lists the file directly wherever it sits.
    """
    deadline = time.monotonic() + timeout
    roots_tapped = downloads_tapped = searched = False
    while time.monotonic() < deadline:
        nodes, _ = dump(serial)
        hit = _labelled(nodes, name)
        if hit:
            _tap_node(serial, hit[0])
            return
        if not roots_tapped:
            roots = _labelled(nodes, "Show roots")
            if roots:
                _tap_node(serial, roots[0])
                roots_tapped = True
                time.sleep(1.2)  # a dump taken mid-slide sees an empty drawer
                continue
        elif not downloads_tapped:
            rows = _labelled(nodes, "Downloads")
            if rows:
                _tap_node(serial, _lowest(rows))
                downloads_tapped = True
                time.sleep(1.5)
                continue
        elif not searched:
            search = _labelled(nodes, "Search")
            if search:
                _tap_node(serial, search[0])
                time.sleep(0.8)
                adb(serial, "shell", "input", "text", Path(name).stem)
                searched = True
                time.sleep(2.0)
                continue
        time.sleep(0.7)
    raise GateError(f"the document picker never listed {name} "
                    "(no drawer row and no search result on either device)")


def navigate(serial: str, screen: str) -> None:
    """Drive to the requested screen through the titled manual-file route."""
    sys.path.insert(0, str(ROOT / "scripts"))
    from waydroid_ui_smoke import Smoke  # noqa: E402

    s = Smoke(serial, 20.0)
    # Push the fixture before launch: DocumentsUI only shows a pushed file once
    # MediaProvider has scanned it, and the picker can open before that completes.
    remote = f"/sdcard/Download/{REMOTE_FIXTURE}"
    adb(serial, "push", str(FIXTURE), remote)
    adb(serial, "shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE",
        "-d", f"file://{remote}", check=False)
    time.sleep(1)
    adb(serial, "shell", "am", "force-stop", PACKAGE, check=False)
    for attempt in (1, 2):
        adb(serial, "shell", "am", "start", "-W", "-n", ACTIVITY, check=False)
        deadline = time.monotonic() + 10
        while time.monotonic() < deadline:
            focus = adb(serial, "shell", "dumpsys", "window", check=False)
            if PACKAGE in focus.split("mCurrentFocus")[-1][:200]:
                break
            time.sleep(0.7)
        else:
            if attempt == 2:
                raise GateError("the app never took focus after launch (crashed, or the "
                                "activity name changed) - see `adb logcat -b crash`")
            adb(serial, "shell", "am", "force-stop", PACKAGE, check=False)
            continue
        break
    time.sleep(1.5)
    if screen == "picker":
        return
    # The app restores whatever document was open last, so a launch can land on the
    # dashboard, a title's setup screen, or the picker itself.
    def has(label: str) -> bool:
        try:
            return s.find(label, exact=False) is not None
        except Exception:
            return False

    if not has("always available"):
        if has("Choose another game"):
            s.tap("Choose another game", exact=False)
            time.sleep(2)
        try:
            s.tap_scroll("Tomb Raider, not installed")
        except Exception as e:  # UiError from the smoke harness
            raise GateError(f"could not reach the titled route: {e}") from e
        time.sleep(2)
    if screen == "setup":
        # The route cards ("Root", "Shizuku", "Manual file") are the setup screen.
        # Importing a file would leave it for the dashboard, so stop here.
        return
    remote = f"/sdcard/Download/{REMOTE_FIXTURE}"
    adb(serial, "push", str(FIXTURE), remote)
    adb(serial, "shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE",
        "-d", f"file://{remote}", check=False)
    # Tap the left third of the route card, not its centre: the floating edit FAB
    # overlaps the Manual file card at compact widths (A11Y-FS-5), so a centre tap
    # lands on the FAB and nothing opens.
    bounds = s.wait("always available", exact=False)
    x1, y1, x2, y2 = bounds
    adb(serial, "shell", "input", "tap",
        str(x1 + (x2 - x1) // 4), str((y1 + y2) // 2))
    time.sleep(2)
    # The picker may restore Recent or Downloads from a previous run; select_in_picker
    # opens the roots drawer once and falls back to the search box.
    select_in_picker(serial, REMOTE_FIXTURE)
    time.sleep(3)
    if screen == "editor":
        if not s.find("Edit settings", exact=False):
            raise GateError("imported the fixture but the dashboard never offered 'Edit settings'")
        s.tap("Edit settings", exact=False)
        time.sleep(3)


def self_test() -> int:
    """Prove each detector fires on the geometry it is meant to catch.

    The last harness in this repo rotted silently because nothing checked that it
    could still fail; these fixtures are the guard against repeating that.
    """
    size = (1080, 1920)

    def node(text: str, bounds: list[int], scrollable: bool = False) -> dict:
        return {"text": text, "bounds": bounds, "scrollable": scrollable, "package": PACKAGE}

    cases = {
        # group header collision: "IMAGE QUALITY" painted over "11 SETTINGS"
        "OVERLAP": [node("IMAGE QUALITY", [40, 700, 420, 726]), node("11 SETTINGS", [330, 700, 560, 726])],
        # nav rail label clipped by an 80dp container
        "CLIPPED": [node("Dashboa", [900, 800, 1120, 840])],
        # FS-2: last line ends exactly on the fold
        "SHEARED": [node("Blocked by Android 11+ scoped", [40, 1500, 1000, 1920], scrollable=True),
                    node("route-04", [40, 400, 500, 440])],
        # truncated tab label
        "ELLIPSIS": [node("Performance ca\u2026", [10, 100, 300, 140])],
    }

    failures = []
    for kind, nodes in cases.items():
        found = {f["kind"] for f in audit(nodes, size, "self", {})}
        if kind not in found:
            failures.append(f"{kind} not detected (got {sorted(found) or 'nothing'})")

    clean = [node("Settings", [40, 100, 300, 140]), node("Backups", [40, 200, 300, 240])]
    stray = audit(clean, size, "self", {})
    if stray:
        failures.append(f"clean screen produced false positives: {[f['kind'] for f in stray]}")

    # The picker's drawer row and the app-bar breadcrumb share the label "Downloads";
    # the selector must take the row, or the run taps the toolbar and never opens the
    # drawer. Bounds are the ones measured on the TB520FU (2026-12-01).
    breadcrumb = node("Downloads", [0, 196, 240, 298])
    drawer_row = node("Downloads", [136, 434, 659, 479])
    picked = _lowest(_labelled([breadcrumb, drawer_row], "Downloads"))
    if picked["bounds"] != drawer_row["bounds"]:
        failures.append(f"picker selector chose {picked['bounds']}, not the drawer row")

    if failures:
        for f in failures:
            print(f"SELF-TEST FAIL: {f}")
        return 1
    print("SELF-TEST PASS: OVERLAP, CLIPPED, SHEARED and ELLIPSIS each detected; "
          "clean screen is quiet; picker takes the drawer row, not the breadcrumb")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--serial", default="")
    ap.add_argument("--apk", default=str(DEFAULT_APK))
    ap.add_argument("--screen", choices=["picker", "setup", "editor"], default="editor")
    ap.add_argument("--scales", default="1.0,1.3,2.0")
    ap.add_argument("--out", default="/tmp/verify_ui")
    ap.add_argument("--build", action="store_true")
    ap.add_argument("--replace", action="store_true",
                    help="uninstall first if the device has a differently-signed install (wipes app data)")
    ap.add_argument("--json", action="store_true")
    ap.add_argument("--self-test", action="store_true",
                    help="run the detector self-test only; no device needed")
    ap.add_argument("--lock-timeout", type=float, default=90.0,
                    help="seconds to wait for another agent's run on the same device")
    args = ap.parse_args()

    if args.self_test:
        return self_test()

    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)

    serial = args.serial
    if not serial:
        listing = subprocess.run(["adb", "devices"], capture_output=True, text=True).stdout
        live = [l.split()[0] for l in listing.splitlines()[1:] if l.strip().endswith("device")]
        if not live:
            print("FAIL: no adb device in state 'device'", file=sys.stderr)
            return 2
        serial = live[0]

    if args.build:
        build()

    apk = Path(args.apk)
    if not apk.is_file():
        print(f"FAIL: APK not found: {apk}", file=sys.stderr)
        return 2

    original = {}
    findings: list[dict] = []
    shots: dict[str, str] = {}
    lock = None
    try:
        lock = device_lock(serial, args.lock_timeout)
        original["font_scale"] = get(serial, "settings get system font_scale")
        original["size"] = get(serial, "wm size")
        original["density"] = get(serial, "wm density")

        sdk = get(serial, "getprop ro.build.version.sdk")
        install(serial, apk, args.replace)
        adb(serial, "logcat", "-c", check=False)
        for scale in [s.strip() for s in args.scales.split(",") if s.strip()]:
            adb(serial, "shell", "settings", "put", "system", "font_scale", scale)
            time.sleep(0.6)
            navigate(serial, args.screen)
            nodes, size = dump(serial)
            shot = out / f"{args.screen}-{scale}.png"
            raw = subprocess.run(["adb", "-s", serial, "exec-out", "screencap", "-p"],
                                 capture_output=True).stdout
            shot.write_bytes(raw)
            shots[scale] = str(shot)
            (out / f"{args.screen}-{scale}.xml").write_text(
                adb(serial, "exec-out", "cat", "/sdcard/verify_ui.xml"))
            findings.extend(audit(nodes, size, scale, shots))

        # A crash during the run invalidates every capture above.
        logcat = adb(serial, "logcat", "-d", "-b", "crash", check=False)
        if "FATAL EXCEPTION" in logcat and PACKAGE in logcat:
            findings.append({"scale": "any", "kind": "CRASH", "text": PACKAGE,
                             "detail": "FATAL EXCEPTION in logcat crash buffer",
                             "bounds": [], "screenshot": ""})
    except GateError as e:
        print(f"FAIL: {e}", file=sys.stderr)
        return 2
    except Exception as e:  # noqa: BLE001 - any driver error is a gate failure, not a crash
        print(f"FAIL: {type(e).__name__}: {e}", file=sys.stderr)
        return 2
    finally:
        if original.get("font_scale"):
            adb(serial, "shell", "settings", "put", "system", "font_scale",
                original["font_scale"], check=False)
        # `wm size` / `wm density` always print the physical line first, so a
        # startswith("Physical …") test was true even when nothing had been
        # overridden -- and the reset then wiped a real override (the tablet's
        # 288 dpi one). Restore only what was actually overridden, by value.
        override_size = re.search(r"Override size: (\d+x\d+)", original.get("size", ""))
        if override_size:
            adb(serial, "shell", "wm", "size", override_size.group(1), check=False)
        override_density = re.search(r"Override density: (\d+)", original.get("density", ""))
        if override_density:
            adb(serial, "shell", "wm", "density", override_density.group(1), check=False)
        if lock is not None:
            fcntl.flock(lock, fcntl.LOCK_UN)
            lock.close()

    result = {
        "serial": serial,
        "screen": args.screen,
        "scales": args.scales,
        "apk": str(apk),
        "sdk": sdk,
        "findings": findings,
        "screenshots": shots,
        "restored": original,
    }
    (out / "result.json").write_text(json.dumps(result, indent=2))

    if args.json:
        print(json.dumps(result, indent=2))
    else:
        print(f"device {serial}  sdk {sdk}  screen {args.screen}  scales {args.scales}")
        if not findings:
            print(f"PASS: no overlap, clipping, shear or ellipsis ({len(shots)} captures)")
        else:
            for f in findings:
                print(f"FAIL [{f['scale']}] {f['kind']}: {f['text']} -- {f['detail']}")
            print(f"\n{len(findings)} finding(s); captures in {out}")
    return 0 if not findings else 1


if __name__ == "__main__":
    raise SystemExit(main())
