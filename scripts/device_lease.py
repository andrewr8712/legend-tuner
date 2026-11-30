#!/usr/bin/env python3
"""One lease per device serial, for every tool that drives a device.

Until now each caller guarded itself, and two of them disagreed: `verify_ui.py` locked
`/tmp/hermes-adb-10.0.0.224:5555.lock` (raw serial) while the adb skill's `dump_ui.py`
locks `/tmp/hermes-adb-10_0_0_224_5555.lock` (serial sanitised to `[A-Za-z0-9]`). Both
claim to share a lock; neither did. Two agents could therefore dump and tap the same
tablet at once, which is how one agent's tap lands between another's dump and the
coordinates it read.

This module is the single implementation:

  lock_path(serial)        canonical path, sanitised like dump_ui.py, so all tools queue
  acquire(serial, timeout) blocking-with-timeout exclusive flock (caller closes)
  lease(serial, timeout)   the same as a context manager
  wait_idle(serial, ...)   wait until two consecutive dumps are identical - a screen
                           mid-animation gives coordinates that are stale on arrival
  install(serial, apk)     INSTALL_FAILED_UPDATE_INCOMPATIBLE is routine when worktrees
                           sign with different debug keys; --replace does uninstall then
                           install, and says what that costs
  run(serial, cmd)         any command, under the lease

CLI:

    python3 scripts/device_lease.py state  --serial 10.0.0.224:5555
    python3 scripts/device_lease.py adb    --serial 10.0.0.224:5555 -- shell wm density
    python3 scripts/device_lease.py lock   --serial 10.0.0.224:5555 -- ./some-tool
    python3 scripts/device_lease.py install --serial ... --apk app-debug.apk --replace
    python3 scripts/device_lease.py self-test

Exit: 0 done, 1 refused/failed, 2 could not run.
"""
from __future__ import annotations

import argparse
import fcntl
import hashlib
import os
import re
import subprocess
import sys
import tempfile
import time
from contextlib import contextmanager
from pathlib import Path

# Fixed, deliberately not `tempfile.gettempdir()`: TMPDIR differs between an
# interactive shell, a cron job and a gateway-spawned worker (Hermes points it at its
# scratch dir), so a lock that follows TMPDIR is a different file per caller and
# serialises nothing. /tmp is the rendezvous every tool agrees on.
LOCK_ROOT = Path("/tmp")
DEFAULT_PACKAGE = "dev.legendtuner.app.debug"
DEFAULT_LOCK_TIMEOUT = 90.0


class LeaseError(RuntimeError):
    pass


def lock_path(serial: str) -> Path:
    """The one lock path for a serial.

    `[^A-Za-z0-9]` -> `_` is not cosmetic: it is the scheme `dump_ui.py` already uses and
    the reason the two tools were silently not sharing a lock. Keep them identical, or
    parallel agents collide again while each believes it holds the device.
    """
    safe = re.sub(r"[^A-Za-z0-9]", "_", serial)
    return LOCK_ROOT / f"hermes-adb-{safe}.lock"


def acquire(serial: str, timeout: float = DEFAULT_LOCK_TIMEOUT):
    """Take an exclusive lease on `serial`, waiting up to `timeout` seconds.

    Returns an open handle holding the flock; close it to release. Blocking-with-timeout
    rather than LOCK_NB-once, because a queued agent should wait its turn, not fail.
    """
    path = lock_path(serial)
    path.touch(exist_ok=True)
    fh = open(path, "w")
    deadline = time.monotonic() + timeout
    while True:
        try:
            fcntl.flock(fh, fcntl.LOCK_EX | fcntl.LOCK_NB)
            fh.write(f"{os.getpid()} {time.time():.0f}\n")
            fh.flush()
            return fh
        except BlockingIOError:
            if time.monotonic() >= deadline:
                fh.close()
                raise LeaseError(f"{serial} stayed locked for {timeout:.0f}s by another agent")
            time.sleep(0.25)


@contextmanager
def lease(serial: str, timeout: float = DEFAULT_LOCK_TIMEOUT):
    fh = acquire(serial, timeout)
    try:
        yield fh
    finally:
        try:
            fcntl.flock(fh, fcntl.LOCK_UN)
        finally:
            fh.close()


def adb(serial: str, *args: str, check: bool = True) -> str:
    r = subprocess.run(["adb", "-s", serial, *args], capture_output=True, text=True)
    if check and r.returncode != 0:
        raise LeaseError(f"adb {' '.join(args)} failed: {(r.stderr or r.stdout).strip()}")
    return r.stdout


def screen_signature(serial: str) -> str:
    """Hash of the exported hierarchy - the cheapest 'is the screen still moving' probe."""
    r = subprocess.run(["adb", "-s", serial, "exec-out",
                        "uiautomator dump /dev/tty"], capture_output=True, text=True)
    body = r.stdout
    if "<hierarchy" not in body:
        # Older uiautomator builds refuse /dev/tty; fall back to the file dance.
        adb(serial, "shell", "uiautomator", "dump", "/sdcard/.lease.xml", check=False)
        body = adb(serial, "exec-out", "cat", "/sdcard/.lease.xml", check=False)
    return hashlib.sha1(body.encode("utf-8", "ignore")).hexdigest()


def device_state(serial: str) -> str:
    """ready | asleep | locked | unknown - a locked screen swallows `input tap`."""
    policy = adb(serial, "shell", "dumpsys", "window", "policy", check=False)
    if "mScreenOnFully=false" in policy or "mAwake=false" in policy:
        return "asleep"
    guard = adb(serial, "shell", "dumpsys", "window", check=False)
    if re.search(r"Keyguard.*showing=true", guard, re.I) or "mDreamingLockscreen=true" in guard:
        return "locked"
    if "mCurrentFocus" not in guard:
        return "unknown"
    return "ready"


def wait_idle(serial: str, timeout: float = 20.0, settle: int = 2) -> float:
    """Wait for `settle` consecutive identical dumps; returns seconds waited.

    Driving a screen mid-animation reads coordinates that are stale by the time the tap
    lands - the single most common cause of "the tap did nothing" in this repo.
    """
    deadline = time.monotonic() + timeout
    last = None
    streak = 0
    start = time.monotonic()
    while time.monotonic() < deadline:
        sig = screen_signature(serial)
        streak = streak + 1 if sig == last else 0
        last = sig
        if streak >= settle:
            return time.monotonic() - start
        time.sleep(0.35)
    raise LeaseError(f"{serial} never settled in {timeout:.0f}s (screen still changing)")


def install(serial: str, apk: Path | str, replace: bool = False,
            package: str = DEFAULT_PACKAGE, settle_timeout: float = 15.0) -> str:
    """Install over the existing build; returns 'updated' or 'reinstalled'.

    A different debug keystore (every worktree has its own) cannot update an existing
    install: adb reports INSTALL_FAILED_UPDATE_INCOMPATIBLE. `replace` does
    uninstall-then-install, which also deletes app-private backups **and assigns a new
    app UID** - on a root-managed device that silently drops the su grant, so it stays
    opt-in and the caller is told.
    """
    apk = str(apk)
    r = subprocess.run(["adb", "-s", serial, "install", "-r", apk], capture_output=True, text=True)
    out = r.stdout + r.stderr
    if r.returncode == 0:
        try:
            wait_idle(serial, settle_timeout)
        except LeaseError:
            pass  # a busy first frame is not an install failure
        return "updated"
    if "INSTALL_FAILED_UPDATE_INCOMPATIBLE" not in out:
        raise LeaseError(f"adb install failed: {out.strip()}")
    if not replace:
        raise LeaseError(
            "the device already has this package installed with a different signing key "
            "(INSTALL_FAILED_UPDATE_INCOMPATIBLE). Re-run with --replace to uninstall it "
            "first: that deletes app-private backups and gives the app a new UID, so a "
            "root grant on that device will need re-approving."
        )
    adb(serial, "uninstall", package, check=False)
    r2 = subprocess.run(["adb", "-s", serial, "install", apk], capture_output=True, text=True)
    if r2.returncode != 0:
        raise LeaseError(f"reinstall after uninstall failed: {(r2.stdout + r2.stderr).strip()}")
    try:
        wait_idle(serial, settle_timeout)
    except LeaseError:
        pass
    return "reinstalled"


def run(serial: str, cmd: list[str], timeout: float = DEFAULT_LOCK_TIMEOUT) -> int:
    """Run any command while holding the lease - the door for tools that are not ours."""
    with lease(serial, timeout):
        return subprocess.run(cmd).returncode


def self_test() -> int:
    """Offline: path parity, real mutual exclusion, and the replace-on-mismatch path."""
    failures = []

    # 1. Path parity with dump_ui.py's scheme. If this string drifts, two tools lock
    #    different files and both think they own the device.
    want = Path("/tmp") / "hermes-adb-10_0_0_224_5555.lock"
    if lock_path("10.0.0.224:5555") != want:
        failures.append(f"lock_path drifted from dump_ui.py: {lock_path('10.0.0.224:5555')}")
    if str(tempfile.gettempdir()) in str(lock_path("10.0.0.224:5555")):
        failures.append("the lock path follows TMPDIR - it must be a fixed rendezvous")

    # 2. Mutual exclusion, with two real processes rather than two calls in one process
    #    (fcntl locks are per-file-descriptor, so a single-process test proves nothing).
    serial = "self-test-serial"
    probe = (
        "import sys, time; sys.path.insert(0, %r); import device_lease as D; "
        "fh = D.acquire(%r, 5); print('in', time.time(), flush=True); time.sleep(0.9); "
        "fh.close()"
    ) % (str(Path(__file__).resolve().parent), serial)
    t0 = time.time()
    procs = [subprocess.Popen([sys.executable, "-c", probe]) for _ in range(2)]
    [p.wait() for p in procs]
    elapsed = time.time() - t0
    if elapsed < 1.6:
        failures.append(f"two holders overlapped: {elapsed:.2f}s for 2 x 0.9s (lock not exclusive)")
    if any(p.returncode != 0 for p in procs):
        failures.append("a contender failed instead of queueing")

    # 3. INSTALL_FAILED_UPDATE_INCOMPATIBLE: refuse by default, uninstall-then-install
    #    when asked, and record the order through a PATH shim.
    import tempfile as tf
    with tf.TemporaryDirectory() as td:
        shim = Path(td) / "adb"
        log = Path(td) / "calls.log"
        shim.write_text(
            "#!/bin/sh\n"
            f'echo "$@" >> {log}\n'
            'case "$*" in\n'
            '  *"install -r"*) echo "Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE]"; exit 1;;\n'
            '  *uninstall*) exit 0;;\n'
            '  *install*) exit 0;;\n'
            'esac\n'
            "exit 0\n"
        )
        shim.chmod(0o755)
        old = os.environ["PATH"]
        os.environ["PATH"] = f"{td}:{old}"
        try:
            try:
                install("S", "x.apk", replace=False, settle_timeout=0.1)
                failures.append("a signature mismatch installed without --replace")
            except LeaseError as e:
                if "INSTALL_FAILED_UPDATE_INCOMPATIBLE" not in str(e):
                    failures.append(f"unexpected refusal message: {e}")
            log.write_text("")
            kind = install("S", "x.apk", replace=True, settle_timeout=0.1)
            calls = log.read_text().splitlines()
            if kind != "reinstalled":
                failures.append(f"replace returned {kind!r}")
            if not (any("uninstall" in c for c in calls) and
                    calls.index(next(c for c in calls if "uninstall" in c)) <
                    len(calls) - 1):
                failures.append(f"replace did not uninstall before installing: {calls}")
        finally:
            os.environ["PATH"] = old

    if failures:
        for f in failures:
            print(f"SELF-TEST FAIL: {f}")
        return 1
    print("SELF-TEST PASS: lock path matches dump_ui.py, two processes serialise, "
          "a signature mismatch refuses unless --replace, which uninstalls first")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--lock-timeout", type=float, default=DEFAULT_LOCK_TIMEOUT)
    sub = ap.add_subparsers(dest="cmd", required=True)

    st = sub.add_parser("state")
    st.add_argument("--serial", required=True)

    ad = sub.add_parser("adb", help="run adb against a leased serial")
    ad.add_argument("--serial", required=True)
    ad.add_argument("args", nargs=argparse.REMAINDER)

    lk = sub.add_parser("lock", help="run any command while holding the lease")
    lk.add_argument("--serial", required=True)
    # NOT "cmd": that is the subparser dest, and a positional with the same name
    # overwrites the subcommand name, sending `lock` into whichever branch is last.
    lk.add_argument("argv", nargs=argparse.REMAINDER)

    ins = sub.add_parser("install")
    ins.add_argument("--serial", required=True)
    ins.add_argument("--apk", required=True)
    ins.add_argument("--package", default=DEFAULT_PACKAGE)
    ins.add_argument("--replace", action="store_true")

    sub.add_parser("self-test")
    args = ap.parse_args()

    try:
        if args.cmd == "self-test":
            return self_test()
        if args.cmd == "state":
            print(f"{args.serial}: {device_state(args.serial)} (lock {lock_path(args.serial)})")
            return 0
        if args.cmd == "adb":
            with lease(args.serial, args.lock_timeout):
                wait_idle(args.serial, timeout=10)
                argv = [a for a in args.args if a != "--"]
                return subprocess.run(["adb", "-s", args.serial, *argv]).returncode
        if args.cmd == "lock":
            argv = [a for a in args.argv if a != "--"]
            return run(args.serial, argv, args.lock_timeout)
        with lease(args.serial, args.lock_timeout):
            print(f"{args.serial}: {install(args.serial, args.apk, args.replace, args.package)}")
        return 0
    except LeaseError as e:
        print(f"FAIL: {e}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
