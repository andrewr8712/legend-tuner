# TICKET-0023 — Picker header collapses to one character per line at phone width + font_scale 2.0

**Status:** open · **Found:** 2026-12-01 · **Severity:** high (screen unusable at that combination)

## Symptom

On a 360 dp-wide device at font_scale 2.0, the picker header collapses. Measured on Waydroid
overridden to 1080x2340 @ 480 dpi (= 360 dp wide), `dev.legendtuner.app.debug`, commit `1ac30cc`:

- "CONFIG TUNER" renders as `CO / NF / IG / TU / NE / R` — one or two characters per line.
- The subtitle renders as `Fera / l / runti / me / setti / ngs · read , verif y,`.
- The rest of the screen is empty; the title column has taken the height instead of the width.

At **font_scale 1.0 on the same 360 dp width the header is correct** — "CONFIG / TUNER" breaks at
the space and the subtitle wraps normally, so this is the width-plus-scale interaction, not width
alone.

## Cause (to confirm)

The header `Row` gives the "NO ACCESS" and "Access" chips their intrinsic width and leaves the title
column the remainder. At 2.0 the chips grow, so the title is measured with a width of roughly one
character, and Compose breaks inside the word rather than overflowing. This is the same failure
class as TASKS #21 on the dashboard, but in `PickerScreen.kt` and far more severe.

Note the picker already stacks *other* things at large text (`PickerScreen.kt:441`:
`stacked = maxWidth < 520.dp || fontScale >= 1.7f`) — the header row is simply not covered by it.

## Repro

```
adb -s <device> shell wm size 1080x2340
adb -s <device> shell wm density 480
adb -s <device> shell settings put system font_scale 2.0
# launch, land on the picker
```

## Not covered by the gate

`verify_ui.py` reported **0 findings** at this width and scale: OVERLAP / CLIPPED / SHEARED /
ELLIPSIS are all clean, because each glyph sits inside its bounds. A word broken across lines is
invisible to the current checks — the same gap noted in TASKS #22.

## Why it matters

The app is tablet-first but the picker is the first screen anyone sees, and phone + large text is
exactly the accessibility configuration this project has been fixing elsewhere (A11Y-FS-5). Every
screen measured so far — #21 and this — shows the same root cause: a `Row` whose two children must
share a width that no longer fits, with no wrap policy.

## Suggested fix

Same shape as the dashboard fix (`6c8af1f`): at `LARGE_TEXT_FONT_SCALE`, stack the header — title
above, chips below — or let the chips drop to their own line. Prefer the existing pure-function
convention in `AppWindowLayout.kt` so the rule is unit-testable and the 1.0/1.3 tablet layout stays
pixel-identical.

A phone-width pass over the remaining screens (setup, editor, backups, raw XML) has not been done;
this ticket covers only the picker, which is where the sweep started.
