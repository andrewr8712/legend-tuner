# Config Tuner — session handover

Living resume point. Last updated at `e966d3d` on `main` (plus #16's finding: a ~20 MB config OOMs the app — see `TASKS.md` #19), pushed to `origin/main`
2026-12-01 (picker-loop fix; sheet verification #10 measured and closed; screenshot matrix #13). The old `p2/rawxml-a11y` branch was merged into `main` and deleted — a note
elsewhere naming it is stale.
Read this, then `git log --oneline -10`, then `/raid/Workspaces/legend-tuner/TASKS.md`.

## Where the project is

- Checkout `/raid/Workspaces/legend-tuner/legend-tuner`, branch **`main`** (in sync with
  `origin/main` at `4a2d747`), carrying the whole p2 line on top of the last release
  (`2fba90d`, v1.4.0 / versionCode 17).
- **Kanban is retired** (2026-12-01). The live backlog is
  `/raid/Workspaces/legend-tuner/TASKS.md`; work fans out through `delegate_task`.
  The old board DB stays at `~/.hermes/kanban/boards/legend-tuner/kanban.db` read-only.
- Company process lives in `company/runbook.md`; completion-comment shape in
  `company/handoff-template.md`.
- The dev loop itself is the `config-tuner-dev-loop` skill — read it before building.

Always use `git -c core.fileMode=false` (`/raid` is mounted 0777, so every file otherwise
shows as a mode change), and pass commit messages with `-F <file>`.

## What landed in the a11y / layout phase

| Commit | Change |
|---|---|
| `ea06f03` | smoke harness matches merged a11y labels |
| `365394d` | one named stop per control; raw XML horizontal scroll (FS-3) |
| `2decc74` | `Dim` split into active `#828C80` + `DimOff`; contrast floors in SchemeTest (C-2) |
| `a596b69` | dashboard tiles stack at fontScale ≥ 1.7 or narrow width (FS-4) |
| `9556a7a` | preset tabs: two lines + scrolling row at large text (FS-6) |
| `4f64b01` | settings group headings stack over their counts (FS-7) |
| `9c2547b` | PageHeader puts actions under the title block at large text (FS-8) |
| `6611c3b` | **`scripts/verify_ui.py`** layout gate + per-device lock |
| `92857ba` `8fb83e1` `2b67538` | merges: content-driven sheet height, bounded tab strip, stacked route grid + FAB clearance |
| `f0bbe2f` | FS-9 tab-strip bound, rescued from a worker that marked itself done without committing |
| `1026064` | `--screen setup` now actually stops on the route cards (it was auditing the dashboard and passing) |
| `9f52715` | gate restores `wm density`/`size` overrides **by value** after a run |

Unit tests: **86, 0 failures** on the merged tree.

## Verification tooling — read before trusting any claim

**One device lease.** `scripts/device_lease.py` owns `/tmp/hermes-adb-<sanitised
serial>.lock` (fixed `/tmp`, not `TMPDIR`, and the serial sanitised to `[A-Za-z0-9]`).
Until `7a5a489` the gate locked the *raw* serial under `TMPDIR` while `dump_ui.py` locked
the sanitised one under `gettempdir()` — two different files, both tools believing they
held the device. Use `device_lease.py adb|lock|install|state` for ad-hoc work rather than
calling adb directly, and never `--replace` on the tablet (it reassigns the app UID and
drops the Magisk grant).

`scripts/shot_matrix.py` keeps the captures and makes them comparable:
`record --label L --serial S --screen setup --screen editor --scales 1.0,2.0` stores them
under `/raid/Workspaces/legend-tuner/shots/L/<device>/` with git HEAD, density, sdk and a
sha256 per shot; `compare --from A --to B` diffs node geometry **in dp** and prints
MOVED (dx/dy/dh), ADDED and REMOVED. Exit 0 same, 1 changed, **2 could not compare** — two
runs with no device in common exit 2 rather than claiming SAME. PNG bytes are not a signal:
two runs of the same tree differ (status-bar clock, antialiasing) while the geometry does
not. Baselines exist at `5d7e1c1` for both devices.

`scripts/verify_ui.py` is the gate. `--self-test` runs offline and proves each detector can
still fail. It reports OVERLAP, CLIPPED, SHEARED and ELLIPSIS from the `uiautomator` tree at
each font scale; exit 0 clean, 1 findings, **2 = could not run, never a pass**.

Coverage is now symmetric: `--screen setup` and `--screen editor` both pass on Waydroid and on
the tablet (`5d7e1c1` fixed the picker loop that shut the roots drawer it had opened; the
fixture is found through the picker's search). Re-measure if `navigate()` changes.

The gate takes `/tmp/hermes-adb-<serial>.lock` for the whole run — the same lock the adb
skill's `dump_ui.py` uses — so it queues behind other agents instead of tapping into their
dumps. `--replace` handles `INSTALL_FAILED_UPDATE_INCOMPATIBLE` (worktrees sign with
different debug keys); it also deletes app-private backups, so test devices only.

## Sheet verification (#10) — measured 2026-12-01, closed

Numbers, taken on the TB520FU at `Override density 288` (1.8 px/dp) with `wm size 1600x2560`
(888.9 dp) so the inspector opens as a sheet instead of docking:

| Criterion | Measured |
|---|---|
| Empty band, description → first option | 29 px = **16.1 dp** — identical in the sheet and the docked panel (within one pixel of the 16 dp limit) |
| Short list | 2-option sheet 696 px = 386.7 dp = 27.2 % of screen — content-sized, cap unused |
| Longest list (16-option `Fixed render height`) at font 2.0 | 2003 px = 78.2 %, no clamp needed, nothing to scroll |
| Clamp at 0.92 | only reaches it at font 3.0: body 2327 px = **92.0 % of the 2529 px the sheet is given** (90.9 % of the screen), then scrolls — `2160 px` and the stored key/value block appear after a swipe |
| Insets | last content ends at y 2470 against nav bar `[0,2502][1600,2560]` → **32 px / 17.8 dp clear** |
| Dismissals | close button, swipe-down from the handle, and scrim tap all dismiss |
| Docked inspector (1022 dp) | same element order, same 29 px band, key/value pinned at 2841–2864 |

Root is no longer a blocker: the user added the app to the Magisk allow list (it does not
prompt on this device). The grant is stored **per UID** — `dev.legendtuner.app.debug` is uid
**10359** — so any `--replace` / uninstall-reinstall silently loses it. Do not use `--replace`
on this tablet.

The Manual-file route still goes through the picker's search on this device: the drawer row
selects Downloads but the fixture sits below the fold in a crowded folder.
`scripts/verify_ui.py` now does this itself (`5d7e1c1`), and `--screen editor` passes on the
tablet at 1.0 and 2.0.

## Device state, as left

- **TB520FU `10.0.0.224:5555`**: restored to its normal state after the sheet run — no `wm size`
  override (physical 1840x2944), `Override density: 288` (physical 340), `font_scale 1.0`,
  app data cleared and stopped, no dialogs. Two files were pushed to
  `/sdcard/Download/`: `grid-legends.xml` (the GRID Legends fixture) and
  `verify-ui-fixture.xml`. Remove them if they get in the way; neither affects the app.
- Density matters: at 288 the tablet is ~1022 dp wide, not the 866 dp of the physical 340.
  Quote `wm density; settings get system font_scale` with any layout finding — a measurement
  taken under one density and reported as the other is worthless.
- **Waydroid `192.168.240.112:5555`**: API 33, 1920x1050@180, font_scale 1.0, left clean by
  the last gate run.

## Traps that cost time (already solved — do not re-derive)

- The app restores its last document, so a run can open on the dashboard, a title's setup
  screen or the picker. `navigate()` handles all three; `pm clear dev.legendtuner.app.debug`
  makes a run reproducible.
- A centre tap on the Manual file route card lands on the floating edit FAB; tap the card's
  left quarter.
- Opening a file from the empty-state action gives the *generic* dashboard ("Manual file");
  the titled guided editor needs the title card first.
- DocumentsUI needs the media-scan broadcast **before** opening the picker, not immediately
  before the tap.
- Workers do not always commit: one finished `done` with +27/−8 uncommitted in its worktree.
  Check `git -C .worktrees/<id> status --short` for every card before merging, not just the
  branch log.

## Next sensible steps

1. ~~Finish the sheet verification (`TASKS.md` #10)~~ — done, measured above.
2. The next ready item in `TASKS.md` is #9 (M3 Expressive ticket). #12, #13 and the first half
   of #14 landed 2026-12-01; `wt-grid-off` is the last tree standing and everything it contained
   is already in `main`, so it only needs a delete confirmation.
3. Then the blocked set: nav-rail width (#6) needs a design call, the BOM/M3 migration (#4)
   needs an API 37 / AGP compatibility check, Play compliance (#5) needs a targetSdk
   decision, docs sync (#7) waits on the phase branches settling.
4. Before a release: bump versionCode, write the changelog, and re-run the gate on the
   release build — debug and release are separate package identities.
