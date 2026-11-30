package dev.legendtuner.app.ui.theme

import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF070908)
val BgElevated = Color(0xFF0C0F0B)
val Surface = Color(0xFF121512)
val SurfaceHigh = Color(0xFF171B17)
val SurfaceHighest = Color(0xFF1D221B)
/**
 * Non-text boundary tones. WCAG 2.1 SC 1.4.11 requires 3:1 for the visual
 * information that identifies a component or a meaningful graphic, so these two
 * tones are held to that floor on *every* surface tier — they are the default for
 * borders, dividers and glyph strokes, and the ratio is asserted in SchemeTest.
 *
 * The floor is what sets the values: on `surface` (#121512) a tone needs
 * relative luminance >= 0.1213 to reach 3:1, which lands around sRGB 0x6E. The
 * old #272D24 / #20251F pair measured 1.30:1 and 1.18:1 there, which is why
 * every `GhostButton` (fill delta 1.05:1) had no visible affordance at all.
 *
 * [Line] is the stronger of the two — interactive component boundaries (button
 * outlines, tab outlines, card edges, chevrons). [LineSoft] is the lighter
 * weight for dividers and container edges: still >= 3:1, deliberately less
 * assertive than a control's own outline.
 */
val Line = Color(0xFF767E72)
val LineSoft = Color(0xFF6E7568)
val Ink = Color(0xFFF3F5EF)
val Muted = Color(0xFF98A092)
/**
 * Quiet but *active* information: footer helpers, stored-key lines, group counts,
 * "Not stored in this file", breadcrumbs. It was #5E675D, which measured 2.76:1
 * on `surfaceContainerHighest` and 3.40:1 on `background` — active small text has
 * to clear WCAG 2.2 SC 1.4.3's 4.5:1, so the tone is now the lightest value that
 * still reads as secondary next to [Muted] (#828C80 clears 4.64:1 on the lightest
 * tier, 5.72:1 on `background`). Asserted in SchemeTest.
 *
 * Disabled labels are a different job and are exempt under 1.4.3; they use
 * [DimOff], so "quiet" and "off" no longer share one tone.
 */
val Dim = Color(0xFF828C80)
val DimOff = Color(0xFF5E675D)
val Lime = Color(0xFFD7FF3F)
val LimeDim = Color(0xFFB9DD31)
val LimeWash = Color(0x14D7FF3F)
val Amber = Color(0xFFFFB454)
val AmberWash = Color(0x0EFFB454)
val Red = Color(0xFFFF6259)
