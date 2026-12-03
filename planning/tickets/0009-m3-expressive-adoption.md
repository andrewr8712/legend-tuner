# TICKET-0009 — Material 3 Expressive adoption

**Owner:** planner · **Status:** **closed** — decisions recorded (§6), #3 and #4 startable · **Created:** 2026-12-01 · **Tree:** `7a5a489`
**Supersedes nothing.** Parents in the backlog: #3 (plan the BOM / window-size-class / icon
migration tickets), #4 (bump Compose BOM + material3 to 1.4.x). This ticket is the scope
document both of those hang off; it is not a work order for code changes.

Read with: `TASKS.md`, `company/runbook.md`, the `config-tuner-dev-loop` skill,
`docs/catalogues/` for what the app actually renders.

## 1. Where the app is today (verified, not assumed)

| Thing | Value | Source |
|---|---|---|
| Compose BOM | `2024.12.01` | `app/build.gradle.kts:111` |
| material3 (resolved) | **1.3.1** | `./gradlew :app:dependencies` |
| compose ui (resolved) | 1.7.6 | same |
| material3.adaptive | 1.1.0 | `app/build.gradle.kts:120` |
| Kotlin / Compose plugin | 2.0.21 | `build.gradle.kts:3-4` |
| AGP | 8.7.3 | `build.gradle.kts:2` |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 | `app/build.gradle.kts:30-36` |
| versionName / versionCode | 1.4.0 / 17 | `app/build.gradle.kts:37-38` |
| Unit tests | 86, 0 failures | `app/build/test-results/` |

**Upstream fact that starts this ticket:** material3 **1.4.0 is the current stable** (AndroidX
release page dated 2026-11-04; 1.5.0-rc01 is in RC). 1.4.0 is the first stable carrying the
Expressive component, motion and shape set, so "adopt Expressive" reduces to "get onto
material3 1.4.x without regressing layout or accessibility".

Deliberately **not** claimed here: which Compose BOM tag first ships material3 1.4.0, and
which Expressive components map onto which screen. Both are #4's and #3's deliverables, and
both must be resolved against the release notes and the built artifact, not from memory.

## 2. Surface area that any adoption has to survive

Fourteen UI sources under `app/src/main/java/dev/legendtuner/app/ui/`:
`App.kt`, `AppWindowLayout.kt`, `AccessScreens.kt`, `BackupsScreen.kt`, `ChoiceSelection.kt`,
`Components.kt`, `DashboardScreen.kt`, `DocumentIntents.kt`, `EditorScreen.kt`,
`LegendIcons.kt`, `PickerScreen.kt`, `RawXmlScreen.kt`, `SettingInspector.kt`,
`TitleEditorScreen.kt`; theme in `ui/theme/` (`Color.kt`, `Shape.kt`, `Theme.kt`, `Type.kt`).

Layout is already lane-based and must stay that way (`AppWindowLayout.kt`): `compact`,
`twoColumns`, `dockedInspector` (≥1000 dp), `setupWide` (≥900 dp), plus text-scale
thresholds (`LARGE_TEXT_FONT_SCALE` 1.7, `ACCESS_CARD_MIN_WIDTH_DP` 380,
`ACCESS_CARD_LARGE_TEXT_MIN_WIDTH_DP` 700, `SETUP_GRID_MIN_WIDTH_DP` 640).

Accessibility is a hard constraint, not a nice-to-have: one named stop per control
(`365394d`), raw-XML horizontal scroll (FS-3), stacking rules (FS-4/6/7/8), and a contrast
floor asserted in `SchemeTest`. Expressive's motion and shape changes are exactly the kind
of thing that reintroduces merged or clipped semantics.

## 3. Scope — four workstreams

**W1 · Dependency (owner: compose, = #4) — MEASURED 2026-12-01.**

Result: **BOM 2026.06.01** (material3 1.4.0, ui 1.11.4, icons 1.7.8). It is the ceiling on this
toolchain: 2026.08.00+ pin compose ui 1.12.x, whose `aar-metadata` demands compileSdk 37 and
AGP 9.1.0 (project is on 35 / 8.7.3), so **D2's compileSdk raise is not needed**. material3
1.4.0 itself requires only compileSdk 35 / AGP 8.6.0. The bump needed one addition nobody's
version table predicts: material3 1.4.0 stops pulling `material-icons-core` transitively, and
six UI files import `androidx.compose.material.icons`. Evidence: 86 tests green; matrix diff
against `baseline-5d7e1c1` shows the tablet identical at 1.0/2.0 and one benign Waydroid delta
(single-line route card 10.6 dp shorter at 2.0, no detector fired). Commit `f93cf27` on
`p1/bom-2026.06.01`. Not covered by any gate screen: dashboard, backups, raw XML, picker.

Original scope:
Move material3 to the first 1.4.x the chosen BOM resolves, and prove it: `./gradlew
:app:testDebugUnitTest :app:assembleDebug`, then the gate on both devices. Blocked today on
the compatibility question in §6 — plus a compileSdk check, because a material3 minor bump
can raise the required compileSdk and `compileSdk = 35` is not obviously enough for 1.4.x.

**W2 · Component mapping (owner: planner → compose, = #3).**
One table, screen by screen, of "current component → expressive candidate → adopt / defer /
not applicable", with the reason. Output is tickets, not code. Anything that touches the
editor's row/option structure has to be validated against the a11y contract before it is
ticketed as worth doing.

**W3 · Motion, shape and type tokens (owner: compose).**
Decide whether Expressive motion is in scope for a config editor at all. A tool whose job is
"read this value, verify it, write it" has a strong argument for *less* motion than the
default. Shape/type tokens that make rows easier to scan are the better value. This
workstream may legitimately conclude "adopt tokens, decline motion", and that is a decision
this ticket asks for rather than assumes.

**W4 · Verification (owner: verifier).**
No adoption lands without: gate green on `--screen setup` **and** `--screen editor` at
font_scale 1.0 and 2.0 on both the TB520FU and Waydroid, a `shot_matrix.py compare` against
the `baseline-5d7e1c1` runs, and `SchemeTest` still asserting the contrast floor. The matrix
baseline exists precisely so this is a diff rather than a re-eyeball.

## 4. Non-goals

- **No dynamic colour.** The palette (`Ink`, `Lime`, `Surface`, `Dim`, `DimOff`, `Line`,
  `BgElevated`) is deliberate brand identity for an unofficial fan tool; Material You would
  hand that away to the wallpaper.
- **No architecture rewrite.** Lanes, screens and the `TitleCatalog` model are not in scope.
- **No targetSdk change** — that is #5 and needs its own decision against the API 37 device.
- **No release-label bump** for the adoption work; versioning stays a release step.

## 5. Risks

| Risk | Why it bites here | Mitigation |
|---|---|---|
| Component swap merges semantics | The a11y phase fixed exactly this (one stop per control) | Every W2 item carries a gate run on both devices |
| Large-text thresholds move | 1.7 / 700 / 380 dp were tuned against 1.3.1 type and shape | Re-measure at 1.0/1.3/2.0; update constants only with device numbers attached |
| Motion contradicts the tool | A verification tool that animates wastes the user's attention | W3 decide-first, not adopt-first |
| compileSdk raise ripples | 1.4.x may require compileSdk 36 | #4 checks it before any bump lands |
| Release/debug identity split | The gate drives the debug package only | Release build gets its own gate run before shipping |

## 6. Decisions — **answered 2026-12-01** (owner: accept defaults)

| # | Question | Decision |
|---|---|---|
| D1 | Expressive **motion**, or only shape/type/component tokens? | **Tokens only.** No Expressive motion. W3 adopts shape/type/component tokens and declines the motion subsystem. |
| D2 | Accept a `compileSdk` raise if 1.4.x requires it? | **Yes, conditional**: only after #4 has actually measured the requirement, and the raise lands as its own commit with the build + gate evidence attached. |
| D3 | Wait for #5 (targetSdk/API 37) or run ahead? | **Run ahead.** Adoption is independent of the targetSdk decision; #5 keeps its own decision. |
| D4 | Expressive rail sizing, or keep the current call? | **Deferred to #6.** Adoption must not change rail width or rail sizing; #6 owns that call and its design input. |

Consequences, in order:

1. **#4 is startable** — W1: measure what material3 1.4.x requires (compileSdk, AGP), pick the BOM
   that carries it, land the bump with build + unit tests + gate.
2. **#3 is startable after W1** — W2: the screen-by-screen adopt/defer table. With D1 answered,
   every row that only makes sense with motion is "not applicable" and drops out.
3. **W3's remit narrows** to shape/type/component tokens: scan-ability of rows, type ramp at
   font_scale 1.0/1.3/2.0, shape hierarchy for panels vs sheets.
4. **#6 stays independent** and is not a prerequisite for any of the above.

## 7. Definition of done for *this* ticket

A decision-ready scope with the four workstreams ticketed, D1–D4 answered, and #4 carrying a
named next action with an owner. This ticket closes when the decision table is filled in and
the tickets exist — not when code lands.
