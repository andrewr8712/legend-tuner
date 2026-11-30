package dev.legendtuner.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression for the compact setting-details sheet: a short option list must not be
 * stretched into the 0.92 viewport.
 *
 * [CappedToContentHeight] is driven here with a panel shaped exactly like the embedded
 * `ControlInspector` (`Column(fillMaxSize())` around a `weight(1f)` + `verticalScroll`
 * body, `TitleEditorScreen.kt:458-463`), because that greediness is what produced the dead
 * band: the panel reports whatever height it is measured with, so a two-option control
 * filled the whole cap. The inspector's own internals belong to a different card, so this
 * test pins the layout contract from the caller side.
 */
@RunWith(AndroidJUnit4::class)
class CompactSheetHeightTest {

    @get:Rule
    val compose = createComposeRule()

    private val slotHeight = 400.dp
    private val headerHeight = 48.dp
    private val cap = slotHeight * 0.92f // 368.dp

    /** Mirrors ControlInspector's embedded body: greedy Column(fillMaxSize) + weighted scroll. */
    @Composable
    private fun GreedyPanel(rows: Int) {
        Column(Modifier.fillMaxSize().testTag("panel")) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text("description", modifier = Modifier.height(30.dp).testTag("description"))
                Spacer(Modifier.height(16.dp))
                repeat(rows) { index ->
                    Box(Modifier.fillMaxWidth().height(50.dp).testTag("option-$index")) {
                        Text("Option $index")
                    }
                }
            }
        }
    }

    @Composable
    private fun SheetBody(rows: Int) {
        BoxWithConstraints(Modifier.size(width = 360.dp, height = slotHeight)) {
            val capHeight = maxHeight * 0.92f
            Column(Modifier.fillMaxWidth().heightIn(max = capHeight)) {
                Box(Modifier.fillMaxWidth().height(headerHeight).testTag("header"))
                CappedToContentHeight(Modifier.fillMaxWidth()) {
                    GreedyPanel(rows)
                }
            }
        }
    }

    @Test
    fun shortOptionList_sheetSizesToContentAndHasNoDeadBand() {
        compose.setContent { LegendTunerTheme { SheetBody(rows = 3) } }
        compose.waitForIdle()

        val panelBounds = compose.onNodeWithTag("panel").getUnclippedBoundsInRoot()
        val panelH = panelBounds.bottom - panelBounds.top
        val header = compose.onNodeWithTag("header").getUnclippedBoundsInRoot()
        val description = compose.onNodeWithTag("description").getUnclippedBoundsInRoot()
        val firstOption = compose.onNodeWithTag("option-0").getUnclippedBoundsInRoot()

        // Content: 30dp description + 16dp gap + 3 x 50dp options = 196dp, well under the cap.
        val expected = 30.dp + 16.dp + 150.dp
        assertEquals(
            "panel must be content-sized, not the 0.92 cap",
            expected.value.toDouble(),
            panelH.value.toDouble(),
            1.0
        )
        assertTrue("panel must be shorter than the cap", panelH < cap)
        // The whole point of the card: no band between the description and the first row.
        assertEquals(
            "gap between description and first option",
            16.0,
            (firstOption.top - description.bottom).value.toDouble(),
            0.5
        )
        // Body top starts right under the sheet header, and the sheet is shorter than the slot.
        assertEquals(headerHeight.value.toDouble(), panelBounds.top.value.toDouble(), 0.5)
        assertTrue(
            "sheet body must not fill the slot",
            panelBounds.bottom < slotHeight
        )
    }

    @Test
    fun longOptionList_clampsAtCapAndScrolls() {
        compose.setContent { LegendTunerTheme { SheetBody(rows = 30) } }
        compose.waitForIdle()

        val panelBounds = compose.onNodeWithTag("panel").getUnclippedBoundsInRoot()
        val panelH = panelBounds.bottom - panelBounds.top
        // The cap covers the whole sheet body (header row + inspector), exactly as the fixed
        // fillMaxHeight(0.92f) it replaces did, so the panel gets the cap minus the header.
        val bodyCap = cap - headerHeight
        assertEquals(
            "a long list must clamp at the 0.92 cap",
            bodyCap.value.toDouble(),
            panelH.value.toDouble(),
            1.0
        )
        // Unscrolled: the tail lives below the clamped viewport, i.e. the panel really scrolls.
        val lastBefore = compose.onNodeWithTag("option-29").getUnclippedBoundsInRoot()
        assertTrue("tail starts outside the viewport", lastBefore.bottom > panelBounds.bottom)

        compose.onNodeWithTag("option-29").performScrollTo()
        compose.waitForIdle()
        val lastAfter = compose.onNodeWithTag("option-29").getUnclippedBoundsInRoot()
        assertTrue(
            "tail must be reachable by scrolling inside the clamped panel",
            lastAfter.bottom <= panelBounds.bottom + 0.5.dp
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun existingSheetBody_inRealModalBottomSheet_isContentSized() {
        compose.setContent {
            LegendTunerTheme {
                ModalBottomSheet(onDismissRequest = {}) {
                    // The production structure from TitleEditorScreen.kt: a 0.92 max on the
                    // sheet body, the header row, then the inspector through the cap helper.
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.92f)) {
                            Box(Modifier.fillMaxWidth().height(headerHeight).testTag("header"))
                            CappedToContentHeight(Modifier.fillMaxWidth()) { GreedyPanel(rows = 3) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()

        val panel = compose.onNodeWithTag("panel").getUnclippedBoundsInRoot()
        val panelH = panel.bottom - panel.top
        assertEquals(
            "inside the real sheet the body must size to its content, not to the window",
            30.0 + 16.0 + 150.0,
            panelH.value.toDouble(),
            1.0
        )
    }
}
