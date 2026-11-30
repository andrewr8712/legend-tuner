#!/usr/bin/env python3
"""Record and diff the layout screenshot matrix.

`verify_ui.py` writes `<screen>-<scale>.png` per font scale under `--out` and then the
directory is just... there, unnamed, unattributed and unreferenced, so the next run has
nothing to be compared against and every layout change is re-eyeballed. This keeps the
captures in a named store, indexes them with the conditions they were taken under, and
diffs one run against another by node *geometry in dp*, which is the part a reviewer
actually cares about ("this row moved 12 dp off the fold").

    python3 scripts/shot_matrix.py record --label pre-rail --serial 10.0.0.224:5555 \\
        --screen setup --screen editor --scales 1.0,2.0
    python3 scripts/shot_matrix.py list
    python3 scripts/shot_matrix.py compare --from pre-rail --to post-rail
    python3 scripts/shot_matrix.py self-test

Exit: 0 clean/same, 1 the diff found changes, 2 could not run. A matrix run that could
not be recorded is never reported as a baseline.

The store lives outside the repo (`--store`, default
`/raid/Workspaces/legend-tuner/shots`) because the captures are ~0.5 MB per shot: git is
the wrong home for them, and the index carries the commit SHA so a shot still says which
tree it came from.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
STORE = Path("/raid/Workspaces/legend-tuner/shots")
VERIFY = ROOT / "scripts" / "verify_ui.py"
INDEX = "index.json"
BOUNDS = re.compile(r"^\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]$")
# Compose exports the same label on nested views (a row and its inner Text), so nodes are
# keyed by label plus instance; comparing bare label sets would hide a move behind a dup.
MOVE_TOLERANCE_DP = 1.0


def git_head() -> str:
    r = subprocess.run(["git", "-C", str(ROOT), "rev-parse", "--short", "HEAD"],
                       capture_output=True, text=True)
    return r.stdout.strip() or "unknown"


def device(serial: str) -> str:
    return serial.replace(":", "_").replace(".", "_")


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    h.update(path.read_bytes())
    return h.hexdigest()[:16]


def load_index(store: Path) -> dict:
    p = store / INDEX
    if not p.is_file():
        return {"runs": []}
    return json.loads(p.read_text())


def save_index(store: Path, data: dict) -> None:
    (store / INDEX).write_text(json.dumps(data, indent=2, sort_keys=True) + "\n")


def nodes_in_dp(xml_path: Path, density: int) -> dict[str, list[float]]:
    """label(+#n) -> [x1, y1, x2, y2] in dp, so two devices or two densities compare."""
    root = ET.fromstring(xml_path.read_text())
    scale = 160.0 / density
    out: dict[str, list[float]] = {}
    seen: dict[str, int] = {}
    for node in root.iter("node"):
        m = BOUNDS.match(node.get("bounds", ""))
        if not m:
            continue
        label = (node.get("text") or node.get("content-desc") or "").strip()
        if not label:
            continue
        n = seen.get(label, 0)
        seen[label] = n + 1
        key = label if n == 0 else f"{label}#{n + 1}"
        out[key] = [round(int(v) * scale, 1) for v in m.groups()]
    return out


def diff_runs(before: dict[str, list[float]], after: dict[str, list[float]],
              tolerance: float = MOVE_TOLERANCE_DP) -> list[dict]:
    """Added, removed and moved nodes between two dp-indexed screens.

    A move is any edge that shifted by more than `tolerance`; the largest shift is
    reported so a 1 dp rounding wobble never reads like a layout change.
    """
    findings: list[dict] = []
    for key in sorted(set(before) - set(after)):
        findings.append({"kind": "REMOVED", "label": key, "was": before[key]})
    for key in sorted(set(after) - set(before)):
        findings.append({"kind": "ADDED", "label": key, "now": after[key]})
    for key in sorted(set(before) & set(after)):
        delta = [round(a - b, 1) for a, b in zip(after[key], before[key])]
        if max(abs(d) for d in delta) > tolerance:
            findings.append({"kind": "MOVED", "label": key, "delta_dp": delta,
                             "was": before[key], "now": after[key]})
    return findings


def resolve_run(index: dict, label: str) -> dict | None:
    for run in index["runs"]:
        if run["label"] == label:
            return run
    if label in ("", "@latest") and index["runs"]:
        return index["runs"][-1]
    if label == "@first" and index["runs"]:
        return index["runs"][0]
    return None


def cmd_record(args) -> int:
    store = Path(args.store)
    label = args.label
    index = load_index(store)
    if any(r["label"] == label for r in index["runs"]) and not args.force:
        print(f"FAIL: run {label!r} already recorded; pass --force to overwrite", file=sys.stderr)
        return 2

    run = {"label": label, "created": datetime.now(timezone.utc).isoformat(timespec="seconds"),
           "git_head": git_head(), "devices": {}}
    for serial in args.serial:
        dev_dir = store / label / device(serial)
        tmp = dev_dir / ".tmp"
        if tmp.exists():
            shutil.rmtree(tmp)
        tmp.mkdir(parents=True, exist_ok=True)
        for screen in args.screen:
            cmd = [sys.executable, str(VERIFY), "--serial", serial, "--screen", screen,
                   "--scales", args.scales, "--out", str(tmp), "--json"]
            if args.replace:
                cmd.append("--replace")
            print(f"  capturing {serial} {screen} at {args.scales} ...", flush=True)
            r = subprocess.run(cmd, capture_output=True, text=True)
            if r.returncode == 2:
                print(f"FAIL: gate could not run on {serial}: {(r.stdout + r.stderr).strip()[-400:]}",
                      file=sys.stderr)
                return 2
            # exit 1 = layout findings: the capture is still a valid baseline. Only a
            # could-not-run (2) blocks the matrix, otherwise a known-bad screen can never
            # be recorded to prove a later fix.
            if r.returncode == 1:
                print(f"  note: {serial} {screen} recorded WITH layout findings", flush=True)

        sdk = subprocess.run(["adb", "-s", serial, "shell", "getprop", "ro.build.version.sdk"],
                             capture_output=True, text=True).stdout.strip()
        density = subprocess.run(["adb", "-s", serial, "shell", "wm", "density"],
                                 capture_output=True, text=True).stdout
        m = re.search(r"Override density: (\d+)", density) or re.search(r"Physical density: (\d+)", density)
        dev = {"sdk": sdk, "density": int(m.group(1)) if m else 0, "screens": {}}
        for screen in args.screen:
            shots = {}
            for png in sorted(tmp.glob(f"{screen}-*.png")):
                scale = png.stem.split("-", 1)[1]
                xml = png.with_suffix(".xml")
                kept_png = dev_dir / png.name
                shutil.copy2(png, kept_png)
                kept_xml = kept_png.with_suffix(".xml")
                if xml.is_file():
                    shutil.copy2(xml, kept_xml)
                shots[scale] = {
                    "png": str(kept_png.relative_to(store)),
                    "xml": str(kept_xml.relative_to(store)) if kept_xml.is_file() else None,
                    "sha256": sha256(kept_png),
                }
            if shots:
                dev["screens"][screen] = shots
        shutil.rmtree(tmp, ignore_errors=True)
        if not dev["screens"]:
            print(f"FAIL: no captures landed for {serial} (check --screen names)", file=sys.stderr)
            return 2
        run["devices"][serial] = dev

    index["runs"] = [r for r in index["runs"] if r["label"] != label] + [run]
    save_index(store, index)
    shots = sum(len(s) for d in run["devices"].values() for s in d["screens"].values())
    print(f"RECORDED {label}: {shots} shots across {len(run['devices'])} device(s) "
          f"at {run['git_head']} -> {store / label}")
    return 0


def cmd_list(args) -> int:
    index = load_index(Path(args.store))
    if not index["runs"]:
        print(f"no runs recorded in {args.store}")
        return 0
    for run in index["runs"]:
        shots = sum(len(s) for d in run["devices"].values() for s in d["screens"].values())
        print(f"{run['label']:<24} {run['created']:<22} {run['git_head']:<9} {shots:>2} shots  "
              f"{', '.join(run['devices'])}")
    return 0


def cmd_compare(args) -> int:
    store = Path(args.store)
    index = load_index(store)
    before = resolve_run(index, args.__dict__["from"])
    after = resolve_run(index, args.to)
    if not before or not after:
        print(f"FAIL: run not found (from={args.__dict__['from']!r} to={args.to!r}); see `list`",
              file=sys.stderr)
        return 2

    total = compared = 0
    print(f"comparing {before['label']} ({before['git_head']}) -> "
          f"{after['label']} ({after['git_head']})")
    for serial, dev_after in after["devices"].items():
        dev_before = before["devices"].get(serial)
        if not dev_before:
            print(f"  {serial}: only in {after['label']} - nothing to compare")
            continue
        compared += 1
        for screen, shots_after in dev_after["screens"].items():
            shots_before = dev_before["screens"].get(screen, {})
            for scale, shot in shots_after.items():
                old = shots_before.get(scale)
                tag = f"{serial} {screen} @{scale}"
                if not old:
                    print(f"  {tag}: new in this run")
                    total += 1
                    continue
                if old["sha256"] == shot["sha256"]:
                    print(f"  {tag}: identical")
                    continue
                if not (old.get("xml") and shot.get("xml")):
                    print(f"  {tag}: PNG changed, no XML to attribute it (re-record with this tool)")
                    total += 1
                    continue
                a = nodes_in_dp(store / old["xml"], dev_before["density"] or 160)
                b = nodes_in_dp(store / shot["xml"], dev_after["density"] or 160)
                findings = diff_runs(a, b, args.tolerance)
                if not findings:
                    print(f"  {tag}: PNG bytes differ, geometry identical")
                    continue
                total += len(findings)
                print(f"  {tag}: {len(findings)} finding(s)")
                for f in findings[:args.max_findings]:
                    if f["kind"] == "MOVED":
                        print(f"    MOVED   {f['label'][:44]:<44} dx={f['delta_dp'][0]:>7} "
                              f"dy={f['delta_dp'][1]:>7} dh={f['delta_dp'][3] - f['delta_dp'][1]:>7} dp")
                    elif f["kind"] == "ADDED":
                        print(f"    ADDED   {f['label'][:44]:<44} at {f['now']}")
                    else:
                        print(f"    REMOVED {f['label'][:44]:<44} was {f['was']}")
                if len(findings) > args.max_findings:
                    print(f"    ... {len(findings) - args.max_findings} more")

    if not compared:
        # Two runs that share no device (or no screen) prove nothing; refusing to print
        # SAME keeps an empty comparison from reading as a verified no-op.
        print("FAIL: the two runs share no device - nothing was compared", file=sys.stderr)
        return 2
    if total:
        print(f"CHANGED: {total} finding(s) between {before['label']} and {after['label']}")
        return 1
    print(f"SAME: no geometry change between {before['label']} and {after['label']}")
    return 0


def self_test() -> int:
    """Prove the diff fires on a real move and stays quiet on a rounding wobble."""
    failures = []
    base = {"Settings": [10.0, 20.0, 200.0, 44.0], "Save changes": [300.0, 60.0, 420.0, 90.0]}

    wobble = {k: v[:] for k, v in base.items()}
    wobble["Settings"][1] += 0.5  # sub-tolerance: must not report
    if diff_runs(base, wobble):
        failures.append("a 0.5 dp wobble was reported as a change")

    moved = {k: v[:] for k, v in base.items()}
    moved["Save changes"][1] += 12.0
    f = diff_runs(base, moved)
    if not (len(f) == 1 and f[0]["kind"] == "MOVED" and f[0]["label"] == "Save changes"):
        failures.append(f"a 12 dp move was not reported as MOVED: {f}")

    gone = {"Settings": base["Settings"]}
    f = diff_runs(base, gone)
    if not (len(f) == 1 and f[0]["kind"] == "REMOVED"):
        failures.append(f"a dropped node was not reported as REMOVED: {f}")

    if failures:
        for x in failures:
            print(f"SELF-TEST FAIL: {x}")
        return 1
    print("SELF-TEST PASS: 0.5 dp is quiet, 12 dp move and a removed node are both reported")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--store", default=str(STORE))
    sub = ap.add_subparsers(dest="cmd", required=True)

    rec = sub.add_parser("record", help="capture the matrix and index it")
    rec.add_argument("--label", required=True)
    rec.add_argument("--serial", action="append", required=True)
    rec.add_argument("--screen", action="append", required=True)
    rec.add_argument("--scales", default="1.0,2.0")
    rec.add_argument("--replace", action="store_true")
    rec.add_argument("--force", action="store_true")

    sub.add_parser("list", help="list recorded runs")

    cmp = sub.add_parser("compare", help="diff two recorded runs")
    cmp.add_argument("--from", dest="from", default="@first",
                     help="baseline label (default: the first recorded run)")
    cmp.add_argument("--to", default="", help="run to compare (default: latest)")
    cmp.add_argument("--tolerance", type=float, default=MOVE_TOLERANCE_DP)
    cmp.add_argument("--max-findings", type=int, default=40)

    sub.add_parser("self-test", help="offline check that the diff can still fail")
    args = ap.parse_args()

    if args.cmd == "self-test":
        return self_test()
    if args.cmd == "record":
        return cmd_record(args)
    if args.cmd == "list":
        return cmd_list(args)
    return cmd_compare(args)


if __name__ == "__main__":
    sys.exit(main())
