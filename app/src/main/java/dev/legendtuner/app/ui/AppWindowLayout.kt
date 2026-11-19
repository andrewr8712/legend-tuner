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
