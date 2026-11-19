package dev.legendtuner.app.ui

import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the window-width -> layout-lane mapping to the behaviour the app had with
 * hand-rolled `maxWidth` comparisons (compact < 600dp, two columns >= 840dp,
 * setup side-by-side >= 900dp, docked inspector >= 1000dp).
 *
 * Width classes come from the real `WindowSizeClass.compute` rather than a copy of
 * the breakpoint numbers, so this fails if the library's thresholds ever move.
 */
class AppWindowLayoutTest {

    /** Height the tablet reports; only the width class matters here. */
    private val tabletHeightDp = 866f

    private fun layoutAt(widthDp: Int): AppWindowLayout = appWindowLayout(
        widthSizeClass = WindowSizeClass.compute(widthDp.toFloat(), tabletHeightDp).windowWidthSizeClass,
        windowWidth = widthDp.dp
    )

    /** The pre-adaptive predicates, kept here as the reference behaviour. */
    private fun legacyAt(widthDp: Int): AppWindowLayout = AppWindowLayout(
        compact = widthDp < 600,
        twoColumns = widthDp >= 840,
        dockedInspector = widthDp >= 1000,
        setupWide = widthDp >= 900
    )

    @Test
    fun compactWidthKeepsBottomNavigation() {
        val layout = layoutAt(588)
        assertTrue("588dp is compact", layout.compact)
        assertFalse("588dp is single column", layout.twoColumns)
        assertFalse("588dp has no docked inspector", layout.dockedInspector)
        assertFalse("588dp keeps the stacked setup screen", layout.setupWide)
    }

    @Test
    fun mediumWidthDropsTheRailButStaysSingleColumn() {
        val layout = layoutAt(700)
        assertFalse(layout.compact)
        assertFalse("700dp is still single column", layout.twoColumns)
        assertFalse(layout.dockedInspector)
        assertFalse(layout.setupWide)
    }

    @Test
    fun tabletPortraitMatchesTodaysLayout() {
        val layout = layoutAt(866)
        assertFalse(layout.compact)
        assertTrue("866dp is two columns", layout.twoColumns)
        assertFalse("866dp keeps the inspector as a sheet", layout.dockedInspector)
        assertFalse("866dp keeps the stacked setup screen", layout.setupWide)
    }

    @Test
    fun tabletLandscapeMatchesTodaysLayout() {
        val layout = layoutAt(1385)
        assertFalse(layout.compact)
        assertTrue(layout.twoColumns)
        assertTrue("1385dp docks the inspector", layout.dockedInspector)
        assertTrue("1385dp uses the wide setup screen", layout.setupWide)
    }

    @Test
    fun matchesLegacyBreakpointsAcrossEveryWidth() {
        val mismatches = mutableListOf<String>()
        for (widthDp in 320..1600) {
            val actual = layoutAt(widthDp)
            val expected = legacyAt(widthDp)
            if (actual != expected) mismatches.add("${widthDp}dp: $actual != $expected")
        }
        assertTrue(
            "window-size-class mapping diverges from the old maxWidth breakpoints: " +
                mismatches.take(10),
            mismatches.isEmpty()
        )
    }
}
