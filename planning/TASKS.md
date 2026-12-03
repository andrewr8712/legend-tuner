# legend-tuner — live backlog

Replaces the `legend-tuner` kanban board as the source of truth for outstanding work.
Kanban was retired 2026-12-01: 61 done vs 9 live items meant it was a work log with
claim overhead, not a scheduler.

## How work runs now

- **Fan-out** happens through `delegate_task` (parallel children, one summary each).
  No board, no claim delay, no gateway-child lifecycle to babysit.
- **Durability** that kanban used to give us: this file + the per-task report the child
  returns. If a run must survive a restart or a session end, use `cronjob_manage` or a
  `terminal(background=True, persist_on_release=True)` job — not kanban.
- **Model pinning** that `kanban set-model` used to do: `delegation.model` /
  `delegation.provider` in config.yaml, or a per-call model override on the subagent.
- **Evidence** that `task_runs.error` + `logs/<task>.log` used to hold: the child's
  final summary, plus whatever log the child writes under
  `~/.hermes/cache/scratch/<task>-<date>/`.

One item at a time per file area; state the precondition before the command, not after.

## Open items (carried from the board, 2026-12-01)

Open — each needs a human decision or an upstream change before it can start:

| # | Owner | Item | Blocked on |
|---|-------|------|------------|
| 1 | verifier | Verify guided-inventory reconciliation across four titles | needs the four title worktrees built |
| 2 | verifier | Capture pre-change baseline of sheet geometry + docked path on device | device free of concurrent builds (differing debug keys) |

Ready:

Nothing is startable without the owner: #16 has no observable path left, #17 is parked on a design
call, #18 on a fresh measurement, and #1/#2 need the title worktrees.

| # | Owner | Item |
|---|-------|------|
| 16 | compose | **T-4** `MotionScheme` smoke check on the three `CircularProgressIndicator` sites — **not observable, and now closed by design** | A 15.6 MB config imported in <350 ms with **no loading frame in a 10 fps recording**; larger files used to OOM. #19 (`d1f483a`) caps imports at 10 MB, so the file size can no longer be used to hold the screen. The only remaining avenue is the 16 dp picker spinner (`PickerScreen.kt:123`) during document enumeration. Code path unchanged by 1.4.0 (colour/stroke only, no motion API under D1) |
| 17 | planner | **T-2** Design pass: option rows → `ButtonGroup`/`ToggleButton`. Do not start: it changes the one-stop-per-control a11y contract and invalidates #10's sheet numbers |
| 18 | compose | **T-3** `VerticalDragHandle` for the sheets, only if its touch target beats the implicit handle — needs a fresh geometry run |

## Done since the board was retired

| # | Item | Evidence |
|---|------|----------|
| 5 | Play compliance: targetSdk 35 vs an API 37 device — **re-scoped, not a Play app** (`8528fd1`) | Play requires API 36 from 2026-08-31 (extension to 2026-11-01, both now past), but the app needs root or Shizuku for direct access and ships as a signed APK from GitHub, so the rule does not bind. AGP 8.7.3 caps at API 35, so 36 would mean AGP 8.10+ / Gradle 8.13 / Kotlin+Compose re-verification — deferred with that trigger recorded in the README |
| 6 | Nav rail width — **closed, symptom does not reproduce** (`8528fd1`) | Measured on the TB520FU at font_scale 1.0 / 1.3 / 2.0: rail items 144 → 152 → 231 px, labels intact, no clipping or mid-word break. The break the ticket described was fixed by leaving the status label uncapped (`Components.kt:259-264`). The 2.0 pass did surface a different defect — see #21 |
| 7 | Docs, README and website sync (`5569df8`, `8528fd1`) | README said root was **KernelSU** — the device returns `context=u:r:magisk:s0`, so both mentions now say Magisk, plus the per-UID silent-grant warning, the per-title marks, the 10 MB cap and the targetSdk rationale. `docs/ui-plan.md` decision 2 no longer says identity comes from the monogram. Website advertised 51 unit tests; the suite reports 90/0 from the XML. **Outstanding:** `docs/website/assets/shots/picker.png` is still the 1.3.1 capture (old monograms) and needs a landscape recapture + taskbar crop |
| 23 | Picker header collapsing at phone width + font_scale 2.0 — **fixed** (`e966d3d`) | Header Row gave the status/Access chips their intrinsic width and left the weighted title ~1 char, rendering `CO/NF/IG/TU/NE/R`; the section row below had the same fault (`0` over `DETECTED TITLESinstalle/d`). Both stack at `LARGE_TEXT_FONT_SCALE`; below it the original weighted row is kept verbatim (a shared two-up helper would drop the title's weight and shift the chips at 1385 dp). 360 dp / 2.0 verified on a device capture; tablet 1.0 before/after diff 661 px, all inside the status-bar clock; 90 tests green |
| 24 | Android CI red since the Compose BOM bump — **fixed** (`d31d231`) | `f93cf27` moved the BOM to `2026.06.01` → Compose 1.11.4, whose bundled `lint.jar` is built against a newer `lint-api` than AGP 8.7.3 loads, so all three `lintAnalyze*` tasks died with `IncompatibleClassChangeError` in Compose's own detectors. Five pushes were reported green locally because the loop ran `assembleDebug`+`testDebugUnitTest` while CI also runs `lintDebug`. AGP → 8.11.1, Gradle → 8.13; `compileSdk` stays 35. CI on PR #4 passed in 6m10s on JDK 17 (local is JDK 21). Skill loop now includes `:app:lintDebug`. Detail: `company/tickets/0024-ci-lint-agp-skew.md` |
| 22 | `shot_matrix.py` had no dashboard screen — **fixed** (`052bebb`) | The dashboard is the state the fixture lands on, one tap before `Edit settings`, so `verify_ui.py --screen dashboard` stops there and asserts the dashboard rendered. `--screen dashboard --scales 1.0,2.0` on the TB520FU: "PASS: no overlap, clipping, shear or ellipsis (2 captures)", exit 0; `--self-test` still passes. Scope note: the gate detects OVERLAP/CLIPPED/SHEARED/ELLIPSIS, so it would have caught #21's "TEXTU…" but **not** "Resolu/tion" — a mid-word break sits inside its bounds |
| 21 | Mid-word breaks at font_scale 2.0 — **fixed** (`6c8af1f`) | Four causes in `DashboardScreen.kt`: `SnapshotRow` capped the label at `width(76.dp)` (now `widthIn(min)` + `softWrap=false`), two `SpaceBetween` header rows (now a `TwoUp` helper stacking at `LARGE_TEXT_FONT_SCALE`, the same 1.7 the access/setup screens use for A11Y-FS-5), the four hero stats ellipsised to "TEXTU…" (now 2x2 above the threshold), and the metadata row broke "Internal storage" per character (now a `FlowRow`). 90 tests green; 2.0 verified whole on the TB520FU; 1.0/1.3 pixel diff 1,883 px (0.035%); matrix identical |
| 20 | Per-title marks: styled set shipped (`534da6e`) | `ui/TitleIcons.kt` now holds the redrawn 19 — original single-colour paths, no publisher art; the six that failed at 47 px (alien, EMPIRE, ROME, Alexander, torch, locomotives) all read now. Integration carries `PathFillType.EvenOdd`: under Compose's NonZero default the shield loses its chevron and the flag its chequers (verified by rendering both ways). 90 tests green; matrix identical vs `title-glyphs`; checked on the TB520FU at 288 dpi — cut-outs visible, none blank |


| 19 | Large config no longer kills the app (`d1f483a`) | `readBounded()` (64 KB buffer, throws past the limit) replaces `readBytes()` in SAF, root/manual, Shizuku `FileService` and `BackupStore`; `ConfigFileLoader` refuses on the reported size before reading; `ConfigDocument.parse` keeps a last-line check. Cap 10 MB. 22,702,079-byte file that used to OOM now yields "This file is 21.7 MB; Config Tuner opens config files up to 10.0 MB" with the app alive. 90 tests green; matrix identical. Option B (XmlPull streaming) still open — the DOM is still the memory model |
| # | Item | Evidence |
|---|------|----------|
| 15 | Icons migrated to Material Symbols, `material-icons-core` dropped | `2f6a310` on `main` (pushed). Seven Symbols embedded as path data in `LegendIcons` (`symbol()` helper handles the 960-unit grid, `autoMirror` keeps the RTL chevron); five files no longer import `material.icons`; artifact count on the runtime classpath is 0. 86 tests green; tablet matrix identical at 1.0/2.0 (gate exit 0), Waydroid same pre-existing −10.6 dp card delta. Visually confirmed: chevrons, sheet close, rail glyphs, download, access gear. Not exercised on screen: Delete, Restore, MoreVert, Warning (conditional states) |
| 10 | Content-driven sheet height verified on the TB520FU | band 29 px = 16.1 dp (docked and sheet, identical); short sheet 386.7 dp = 27.2 % of screen at 888.9 dp; 16-option list 78.2 % at font 2.0, no clamp needed; at font 3.0 the body clamps to 2327 px = 92.0 % of the space the sheet is given and scrolls (`2160 px` + stored key/value appear after a swipe); last content 32 px / 17.8 dp clear of the nav bar `[0,2502][1600,2560]`; dismissals close button, swipe-down and scrim all clean; docked inspector at 1022 dp shows the same order and the same 29 px band |
| 9 | M3 Expressive adoption ticket created and linked | `company/tickets/0009-m3-expressive-adoption.md` — verified version stack (BOM 2024.12.01 → material3 1.3.1; material3 1.4.0 stable since 2026-11-04), lane/a11y constraints, W1–W4 workstreams, non-goals (no dynamic colour), risk table, and decisions D1–D4 pending from the owner. Linked from #3 and #4 |
| 3 | M3 Expressive component mapping (adopt/defer per screen) | `company/tickets/0003-m3-expressive-component-mapping.md` — built from the 1.4.0 release notes and a mechanical inventory of 34 material3 symbols in use. Key finding: `material-icons` is deprecated and **removed from M3**, leaving 9 icons across 6 files on an unmaintained library (mitigated only by the explicit dependency in `f93cf27`). Rail label-colour change recorded as insulated (`Components.kt:176-182`). Raised T-1..T-4 as #15–#18 |
| 4 | Compose BOM + material3 1.4.0 landed | `f93cf27` on `main` (pushed, `ls-remote` verified). BOM `2026.06.01` → material3 1.4.0 / ui 1.11.4 / icons 1.7.8; material3 1.4.0 no longer pulls `material-icons-core` transitively, so it is declared explicitly. 86 unit tests green; matrix diff vs `baseline-5d7e1c1`: tablet identical at 1.0/2.0, Waydroid identical except one benign delta (single-line route card −10.6 dp at 2.0, no detector fired). Manual pass on the TB520FU at 288 dpi, font_scale 1.0 **and** 2.0 over dashboard, backups, raw XML and the access-route sheet: no clipped labels, no overlap, no truncation; raw-XML horizontal overflow is the FS-3 scroll region, not clipping. Unchanged by the bump: the access sheet still fills 0.92 with empty space (`AccessScreens.kt` `fillMaxHeight(0.92f)`) unlike the content-driven editor sheet |
| 14 | Worktree sweep closed: all three trees removed | `wt-rail`, `wt-sr3` and `wt-grid-off` deleted with `git worktree remove --force`. All three changes were already in `main` — rail comment at `Components.kt:261` with no `widthIn` cap; `Role.Button`/`clearAndSetSemantics`/`disabled()` at `AccessScreens.kt:423-434`; shared `quality5WithOff()` + five `qOff` keys in `TitleCatalog.kt`, with fuller docs than the patch. The grid-off probe test passed against `main` before removal and was never committed (its header declares it temporary). Patches archived in `/raid/Workspaces/legend-tuner/patches/discarded/` |
| 12 | Device lease shared by every tool | `scripts/device_lease.py` (`7a5a489`): one flock at `/tmp/hermes-adb-<sanitised serial>.lock` regardless of TMPDIR; `verify_ui.py` and `dump_ui.py` (skill copy) now queue on it; `wait_idle()` before driving, `install()` refuses on a signature mismatch unless `--replace`, which uninstalls first and warns that it reassigns the app UID; self-test proves two processes serialise and the replace order; cross-tool proof with `flock(1)` holding the device: `dump_ui` exits 1, `verify_ui` exits 2, both after the 3 s wait |
| 13 | Screenshot matrix with an index, diffable against a baseline | `scripts/shot_matrix.py` (`2fad5dc`): `record` stores captures under `/raid/Workspaces/legend-tuner/shots/<label>/<device>/` with git HEAD, density, sdk and sha256; `compare` diffs node geometry in dp and reports MOVED/ADDED/REMOVED; self-test proves 0.5 dp is quiet and 12 dp is reported; baselines recorded at `5d7e1c1` for both devices, `setup` + `editor` at 1.0 and 2.0 |
| 11 | `verify_ui.py` picker loop no longer toggles the roots drawer | `5d7e1c1` (pushed to `origin/main`); `--screen editor` now exits 0 at scales 1.0 and 2.0 on **both** the TB520FU and Waydroid; captures show the editor; self-test gained the breadcrumb-vs-drawer-row case |

## Archived board

`~/.hermes/kanban/boards/legend-tuner/kanban.db` is left in place, read-only, as the
historical record of the 61 completed tasks. Nothing writes to it any more.
