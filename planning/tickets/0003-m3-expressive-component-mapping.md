# TICKET-0003 — M3 Expressive component mapping (screen by screen)

**Owner:** planner · **Status:** done — mapping recorded, follow-up tickets raised · **Created:** 2026-12-01
**Parents:** `TICKET-0009` (scope, W2) · **Depends on:** #4, landed as `f93cf27` (material3 1.4.0)
**Decision input:** D1 = **tokens only, no Expressive motion** (ticket 0009 §6)

## How this was built

Two inventories, both mechanical rather than remembered:

1. **What material3 1.4.0 actually changed** — read from the AndroidX release notes for
   `1.4.0` (September 24, 2025), the version this app now resolves.
2. **What this app actually uses** — every `androidx.compose.material3.*` import across
   `app/src/main` (34 distinct symbols), plus the icon imports.

Nothing below is a guess about what Expressive "offers"; each row names a 1.4.0 change and
what this codebase does about it.

## The one change that matters most — icons are deprecated

material3 1.4.0 release notes, verbatim in substance: `androidx.compose.material.icons` is
**no longer recommended**, is no longer published with updates, and **has been removed from
the Material 3 library**. Apps that relied on the transitive dependency must declare it (which
`f93cf27` did as an unblock) and should migrate to **Material Symbols** vector drawables
downloaded from `fonts.google.com/icons`.

This app imports nine icons across six files:

| File | Symbols |
|---|---|
| `Components.kt` | `Icons`, `AutoMirrored.Filled.KeyboardArrowRight` |
| `AccessScreens.kt` | `Icons`, `Filled.Close` |
| `EditorScreen.kt` | `Icons`, `Filled.Close` |
| `SettingInspector.kt` | `Icons`, `Filled.Close` |
| `TitleEditorScreen.kt` | `Icons`, `Filled.Close` |
| `LegendIcons.kt` | `Icons`, `Filled.Delete` (+ `Refresh`, `Settings`, `Warning`, `MoreVert` usage) |

So the bump left the app **compiling against a library Google has stopped maintaining**, with an
explicit dependency that exists only because 1.4.0 stopped providing it. That is the real
adoption work, and it is bounded: nine icons.

## The change that would have been silent — rail label colour

1.4.0 changed `NavigationBarItem` / `NavigationRailItem` **active label colour** from
`onSurface` to `secondary`. This app's rail already pins every colour explicitly
(`Components.kt:176-182`: selected icon/text `onSecondaryContainer`, indicator
`secondaryContainer`, unselected `onSurfaceVariant`), so the change cannot reach it.

**Recorded as insulated, with the line numbers, because the alternative is discovering it later
as an unexplained contrast complaint.** `SchemeTest` asserts scheme contrast, not component
defaults — it would not have caught this.

## Adopt / defer / not applicable

| Component (in use) | 1.4.0 relevance | Call |
|---|---|---|
| Icons (`material-icons-core`) | Library deprecated and removed from M3 | **ADOPT** — ticket T-1: migrate to Material Symbols drawables |
| `NavigationRail`, `NavigationRailItem` | Active label colour change | **No action** — all colours already pinned |
| `CircularProgressIndicator` (3 sites: `App.kt:438`, `EditorScreen.kt`, `PickerScreen.kt`) | Indeterminate motion now uses `MotionScheme` | **Verify only** — ticket T-4; no code change under D1 |
| `ModalBottomSheet` (editor sheet, access sheet) | New `VerticalDragHandle` component exists | **DEFER** — ticket T-3; sheet geometry was just measured in #10 and must not drift without a fresh run |
| `ListItem`, `Card`, `Surface`, `HorizontalDivider` | Token-only changes | **ADOPT tokens** — pick up type/shape updates by being on 1.4.0; no widget swap |
| `ButtonGroup`, `SplitButton`, `ToggleButton`, `LoadingIndicator` (Expressive set) | Option rows could become grouped buttons | **DEFER** — ticket T-2; would restructure the editor rows and re-open the a11y contract |
| `AlertDialog`, `DropdownMenu`, `Snackbar`, `Slider`, `RadioButton`, `Tab`s, `IconButton`, `TextButton` | No adoption motivation | **Not applicable** |
| `SecureTextField`, `OutlinedSecureTextField`, `TimePicker`, `SearchBar` / expanded variants, `HorizontalCenteredHeroCarousel`, `TextField.autoSize` | New/enhanced components with no matching surface | **Not applicable** — the app has no text input, no carousel, no time picking, and its search is DocumentsUI's |

## Follow-up tickets raised

**T-1 · Icons → Material Symbols — DONE, `2f6a310`.**
Replace the nine `androidx.compose.material.icons` imports with vector drawables under
`res/drawable/` sourced from Material Symbols, then drop the `material-icons-core` dependency
added in `f93cf27`. Acceptance: compiles with no `material.icons` import, 86 tests green,
gate unchanged at 1.0/2.0 on both devices, and the icons visually match (`shot_matrix compare`
with no geometry change is the check that placement did not shift).

**T-2 · Option rows → grouped buttons (needs a design pass first).**
`ButtonGroup`/`ToggleButton` could replace the custom option rows in the editor. Do not start
without a design decision: the rows carry one named accessibility stop per control (`365394d`),
and `ButtonGroup` semantics differ. This would also invalidate the #10 sheet measurements.

**T-3 · `VerticalDragHandle` for the two sheets (after #10's numbers are re-baselined).**
Only worth doing if the handle's touch target is larger than the current implicit one. Needs a
fresh geometry run, not an impression.

**T-4 · Verify indeterminate progress motion (cheap, do alongside T-1).**
Three `CircularProgressIndicator` call sites now animate via `MotionScheme`. D1 declines adopting
motion APIs, but the defaults changed underneath us; a smoke check that nothing looks wrong
during import is the whole task.

## What is NOT in this mapping

- No dynamic colour (ticket 0009 §4).
- No window-size-class work — that is the other half of the #3 title and belongs with #6/`AppWindowLayout`.
- No motion adoption (D1).
