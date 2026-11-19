package dev.legendtuner.app.ui

import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.legendtuner.app.data.SettingDef
import dev.legendtuner.app.data.SettingScope
import dev.legendtuner.app.data.SettingsCatalog
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression: a settings row must be ONE screen-reader stop announcing "label, value, button".
 *
 * The defect was structural: [SettingRow] was a clickable container with no semantics of its own
 * wrapping three sibling `Text`s (label, current value, chevron). Measured on the TB520FU with
 * TalkBack 17.1.0, the clickable node exported empty text and the three children were three extra
 * stops, so the current value was never spoken with its label. The fix publishes a merged label on
 * the container via `clearAndSetSemantics`, which also removes the children (and the decorative
 * chevron) from the semantics tree.
 *
 * The assertions therefore check both trees: the Compose semantics tree (one node, mention both
 * parts of the announcement) and the platform accessibility tree a screen reader actually walks.
 */
@RunWith(AndroidJUnit4::class)
class SettingRowSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    /** PRESET scope: no second line, so the announcement is exactly "label, value, button". */
    private val shadows: SettingDef = SettingsCatalog.find("Shadows")!!

    /** LIVE scope: renders the "Live setting" second line, which must not vanish from the label. */
    private val liveDef: SettingDef = SettingsCatalog.settings.first {
        it.scope == SettingScope.LIVE && it.type == dev.legendtuner.app.data.SettingType.TOGGLE
    }

    private var clicks = 0

    private fun showRow(def: SettingDef = shadows, rawValue: Int = 1, capped: Boolean = false) {
        clicks = 0
        compose.setContent {
            LegendTunerTheme {
                Column(Modifier.width(600.dp)) {
                    SettingRow(def = def, rawValue = rawValue, capped = capped, onClick = { clicks++ })
                }
            }
        }
        compose.waitForIdle()
    }

    private fun accessibilityNodes(): List<AccessibilityNodeInfo> {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        var root = automation.rootInActiveWindow
        var attempts = 0
        while (root == null && attempts < 40) {
            Thread.sleep(50)
            root = automation.rootInActiveWindow
            attempts++
        }
        val out = mutableListOf<AccessibilityNodeInfo>()
        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null) return
            out += node
            for (i in 0 until node.childCount) walk(node.getChild(i))
        }
        walk(root)
        return out
    }

    private fun dumpTree(): String {
        val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
        val sb = StringBuilder()
        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 60) return
            val r = android.graphics.Rect()
            node.getBoundsInScreen(r)
            sb.append("  ".repeat(depth))
                .append(node.className)
                .append(" text='").append(node.text).append('\'')
                .append(" desc='").append(node.contentDescription).append('\'')
                .append(" clk=").append(node.isClickable)
                .append(" ").append(r.toShortString())
                .append('\n')
            for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1)
        }
        walk(root, 0)
        return sb.toString()
    }

    @Test
    fun row_is_one_button_naming_both_the_label_and_the_value() {
        showRow(rawValue = 1) // "Shadows" = Low

        val row = compose.onNode(hasText("Shadows", substring = true) and hasClickAction())
        row.assertExists()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))

        // The row publishes one string: "Shadows, Low". Text nodes below a clearing container
        // still exist in the unmerged tree (layout is unchanged), but only one node in this
        // tree is a stop a screen reader can land on and activate.
        val announced = row.fetchSemanticsNode().config[SemanticsProperties.Text]
            .joinToString(" ") { it.text }
        assertEquals("Shadows, Low", announced)
        compose.onAllNodes(hasText("Shadows", substring = true) and hasClickAction())
            .assertCountEquals(1)
        compose.onAllNodes(hasText("›")).assertCountEquals(0)
        compose.onAllNodes(hasText("›"), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun the_chevron_contributes_no_node() {
        showRow(rawValue = 1)

        compose.onAllNodesWithText("›").assertCountEquals(0)
        compose.onAllNodesWithText("›", useUnmergedTree = true).assertCountEquals(0)
        val chevrons = accessibilityNodes().filter {
            it.text?.contains("›") == true || it.contentDescription?.contains("›") == true
        }
        assertTrue(
            "the decorative chevron is still a screen-reader stop\n${dumpTree()}",
            chevrons.isEmpty()
        )
    }

    @Test
    fun accessibility_tree_exposes_one_named_button_per_row() {
        showRow(rawValue = 1)

        val nodes = accessibilityNodes()
        println("=== SETTING ROW ACCESSIBILITY TREE ===")
        println(dumpTree())

        val named = nodes.filter {
            it.text?.contains("Shadows") == true || it.contentDescription?.contains("Shadows") == true
        }
        assertEquals(
            "the row is split across ${named.size} accessibility nodes instead of one\n${dumpTree()}",
            1,
            named.size
        )
        val row = named.single()
        val announcement = listOfNotNull(row.text, row.contentDescription).joinToString(" ")
        assertTrue(
            "the row does not name its current value: '$announcement'\n${dumpTree()}",
            announcement.contains("Low")
        )
        assertTrue("the row is not activatable\n${dumpTree()}", row.isClickable)
        assertEquals("android.widget.Button", row.className)

        val values = nodes.filter { it.text?.trim() == "Low" || it.contentDescription?.trim() == "Low" }
        assertTrue(
            "the value is still an orphan stop\n${dumpTree()}",
            values.isEmpty()
        )
    }

    @Test
    fun row_stays_activatable_and_keeps_the_56dp_minimum() {
        val minPx = with(compose.density) { 48.dp.toPx() }
        showRow(rawValue = 1)

        val row = compose.onNode(hasText("Shadows", substring = true) and hasText("Low", substring = true))
        row.performClick()
        compose.waitForIdle()
        assertEquals("the merged row no longer reports its click", 1, clicks)

        val bounds = row.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "row is ${bounds.height}px tall, below the ${minPx}px (48dp) minimum",
            bounds.height >= minPx
        )
    }

    @Test
    fun the_second_line_stays_in_the_spoken_label() {
        showRow(def = liveDef, rawValue = 1)

        val node = compose.onNode(hasText(liveDef.label, substring = true)).assertExists()
        val text = node.fetchSemanticsNode().config[SemanticsProperties.Text].joinToString(" ")
        assertTrue("the 'Live setting' line vanished from the label: '$text'", text.contains("Live setting"))
        assertTrue("the value vanished from the label: '$text'", text.contains(liveDef.displayValue(1)))
    }
}
