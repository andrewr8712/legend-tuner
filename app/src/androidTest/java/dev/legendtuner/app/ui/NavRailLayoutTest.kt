package dev.legendtuner.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.legendtuner.app.access.AccessMode
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavRailLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun normal_scale_labels_fit() = assertStandardLabelsFit(1f)

    @Test
    fun medium_scale_labels_fit() = assertStandardLabelsFit(1.3f)

    @Test
    fun large_scale_labels_fit() = assertStandardLabelsFit(2f)

    @Test
    fun oversized_destination_is_ellipsized_inside_rail() {
        val label = "An intentionally long destination label that cannot fit the entire rail"
        showRail(2f, editorLabel = label)
        val layout = textLayoutInsideRail(label)
        assertTrue(layout.isLineEllipsized(0))
    }

    private fun assertStandardLabelsFit(scale: Float) {
        showRail(scale)
        for (label in listOf("MANUAL FILE", "Dashboard", "Settings", "Backups", "Raw XML")) {
            val result = textLayoutInsideRail(label)
            assertFalse("$label overflows at $scale", result.hasVisualOverflow)
            assertFalse("$label is ellipsized at $scale", result.isLineEllipsized(0))
        }
    }

    private fun showRail(scale: Float, editorLabel: String = "Settings") {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                LegendTunerTheme {
                    Box(Modifier.width(600.dp)) {
                        NavRail(
                            selected = AppDestination.DASHBOARD,
                            mode = AccessMode.MANUAL,
                            monogram = "CT",
                            destinations = AppDestination.entries,
                            onMonogramClick = {},
                            onSelect = {},
                            editorLabel = editorLabel,
                            modifier = Modifier.testTag("rail")
                        )
                    }
                }
            }
        }
    }

    private fun textLayoutInsideRail(label: String): TextLayoutResult {
        val text = compose.onNodeWithText(label, useUnmergedTree = true)
        val results = mutableListOf<TextLayoutResult>()
        text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val result = results.single()
        val rail = compose.onNodeWithTag("rail", useUnmergedTree = true).fetchSemanticsNode()
        val left = text.fetchSemanticsNode().layoutInfo.coordinates.positionInRoot().x
        val railLeft = rail.layoutInfo.coordinates.positionInRoot().x
        assertTrue("$label extends past the rail's start", left >= railLeft)
        assertTrue("$label extends past the rail's end", left + result.size.width <= railLeft + rail.size.width)
        assertTrue("$label needs bounded text constraints", result.layoutInput.constraints.hasBoundedWidth)
        return result
    }
}
