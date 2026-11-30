package dev.legendtuner.app.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowWidthSizeClass

/**
 * Layout lanes for the app chrome, derived from the window rather than from the
 * measurer's width.
 *
 * `compact` and `twoColumns` come straight from [WindowWidthSizeClass], so they
 * follow the platform's window-size classes instead of a copy of the numbers and
 * they keep working when the window changes size through rotation, multi-window
 * or a foldable hinge.
 *
 * Two tighter product lanes have no window-size class of their own, so they stay
 * explicit dp breakpoints measured against the same window: [windowWidth].
 */
internal data class AppWindowLayout(
    /** Bottom navigation instead of the rail. */
    val compact: Boolean,
    /** Two-column list/detail layouts in the picker, dashboard and editors. */
    val twoColumns: Boolean,
    /** Inspector stays pinned beside the setting list instead of opening as a sheet. */
    val dockedInspector: Boolean,
    /** Setup screen puts the access-mode cards side by side. */
    val setupWide: Boolean
)

/** Width at which the setup screen switches to side-by-side access cards. */
internal const val SETUP_WIDE_MIN_WIDTH_DP = 900

/** Width at which the setting inspector stays docked beside the list. */
internal const val DOCKED_INSPECTOR_MIN_WIDTH_DP = 1000

/**
 * Font scale at which a side-by-side lane stops fitting its own labels.
 *
 * Matches the threshold the dashboard tiles already stack at (A11Y-FS-4): the
 * type ramp doubles, the lane does not, so the label is broken inside a word.
 */
internal const val LARGE_TEXT_FONT_SCALE = 1.7f

/** Content width below which two setup route cards cannot hold their labels. */
internal const val SETUP_GRID_MIN_WIDTH_DP = 640

/**
 * Width of one setup route card below which the status line moves under the label
 * at any text scale — the icon, the label and the status no longer share a row.
 */
internal const val ACCESS_CARD_MIN_WIDTH_DP = 380

/**
 * Width below which a route card gives up the side-by-side status at large text.
 * A full-width card at 2.0 on a tablet is wider than this and keeps the original
 * one-line arrangement.
 */
internal const val ACCESS_CARD_LARGE_TEXT_MIN_WIDTH_DP = 700

/**
 * True when a route card must put its status line under the label.
 *
 * [setupGridStacks] handles the grid, but a stacked card is still only as wide as
 * the window: in a split-screen pane at 2.0 the status word takes most of the row
 * and the route name is broken inside the word (A11Y-FS-5). Below
 * [LARGE_TEXT_FONT_SCALE] the card layout is unchanged, so 1.0 and 1.3 look the
 * same as before.
 */
internal fun accessCardStacks(cardWidth: Dp, fontScale: Float): Boolean =
    cardWidth < ACCESS_CARD_MIN_WIDTH_DP.dp ||
        (fontScale >= LARGE_TEXT_FONT_SCALE && cardWidth < ACCESS_CARD_LARGE_TEXT_MIN_WIDTH_DP.dp)

/**
 * True when the setup route grid must put one card per row.
 *
 * At font_scale 2.0 the two-column lane gives each card ~430 dp against a doubled
 * type ramp, so "Shizuku" broke inside the word and the longer route names wrapped
 * with their status pushed underneath (A11Y-FS-5). Stacking at [LARGE_TEXT_FONT_SCALE]
 * or on a narrow window keeps every label on one line without shrinking the type;
 * 1.0 / 1.3 layout is untouched because [wide] already requires a 900 dp window.
 */
internal fun setupGridStacks(wide: Boolean, contentWidth: Dp, fontScale: Float): Boolean =
    !wide || fontScale >= LARGE_TEXT_FONT_SCALE || contentWidth < SETUP_GRID_MIN_WIDTH_DP.dp

/**
 * Maps the window's width class onto the app's layout lanes.
 *
 * `twoColumns` is expressed as "wider than medium" rather than "equals expanded"
 * so it keeps holding for the large and extra-large classes that newer
 * `WindowSizeClass` versions report (a 1385dp window is large, not expanded).
 */
internal fun appWindowLayout(
    widthSizeClass: WindowWidthSizeClass,
    windowWidth: Dp
): AppWindowLayout {
    val compact = widthSizeClass == WindowWidthSizeClass.COMPACT
    val twoColumns = !compact && widthSizeClass != WindowWidthSizeClass.MEDIUM
    return AppWindowLayout(
        compact = compact,
        twoColumns = twoColumns,
        dockedInspector = windowWidth >= DOCKED_INSPECTOR_MIN_WIDTH_DP.dp,
        setupWide = windowWidth >= SETUP_WIDE_MIN_WIDTH_DP.dp
    )
}
