package dev.legendtuner.app.ui

import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.legendtuner.app.data.Preset
import dev.legendtuner.app.data.SettingsCatalog
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression: the docked inspector's option rows must publish the chosen option to both the
 * Compose semantics tree and the Android accessibility tree, so TalkBack can announce it.
 *
 * This composes the real [SettingInspector] rather than a harness copy of the row pattern,
 * because the defect lived in the production composable: the row rendered a Material 3
 * `ListItem`, which applies its own `semantics(mergeDescendants = true) {}` *outside* the
 * caller's `Modifier.selectable`, so the row ended up as two nested merge boundaries. Compose
 * still reported `Selected = true` on the outer node, but the accessibility bridge exposed the
 * label as a bare, stateless `TextView` node — measured on the TB520FU as
 * `selected=false checkable=false` — and TalkBack could not say which option was chosen.
 */
@RunWith(AndroidJUnit4::class)
class InspectorOptionRowSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private val fpsDef = SettingsCatalog.find("FramerateLimit")!!

    private fun showInspector(currentValue: Int = 60) {
        compose.setContent {
            LegendTunerTheme {
                Box(Modifier.size(width = 420.dp, height = 900.dp)) {
                    SettingInspector(
                        def = fpsDef,
                        currentValue = currentValue,
                        cap = null,
                        selectedPreset = Preset.GRAPHICS,
                        onApply = {},
                        onClose = {}
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    /** Flattens the real AccessibilityNodeInfo tree the way a screen reader walks it. */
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

    private fun describe(nodes: List<AccessibilityNodeInfo>): String = nodes
        .filter { it.text?.contains("fps") == true || it.contentDescription?.contains("fps") == true }
        .joinToString("\n") {
            "class=${it.className} text='${it.text}' desc='${it.contentDescription}' " +
                "selected=${it.isSelected} checkable=${it.isCheckable} checked=${it.isChecked} " +
                "clickable=${it.isClickable}"
        }

    /** Indented dump of the whole accessibility tree, for triage of a failure. */
    private fun dumpTree(): String {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val root = automation.rootInActiveWindow
        val sb = StringBuilder()
        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 60) return
            val r = android.graphics.Rect()
            node.getBoundsInScreen(r)
            sb.append("  ".repeat(depth))
                .append(node.className)
                .append(" text='").append(node.text).append('\'')
                .append(" desc='").append(node.contentDescription).append('\'')
                .append(" sel=").append(node.isSelected)
                .append(" chk=").append(node.isChecked)
                .append(" clk=").append(node.isClickable)
                .append(" ").append(r.toShortString())
                .append('\n')
            for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1)
        }
        walk(root, 0)
        return sb.toString()
    }

    private fun a11yNodeFor(label: String): AccessibilityNodeInfo? =
        accessibilityNodes().firstOrNull {
            it.text?.contains(label) == true || it.contentDescription?.contains(label) == true
        }

    /** True when the platform reports this node as the chosen one in a radio group. */
    private fun announcesSelection(node: AccessibilityNodeInfo): Boolean =
        node.isSelected || (node.isCheckable && node.isChecked)

    @Test
    fun selected_option_row_is_a_selected_radio_button() {
        showInspector(currentValue = 60)

        compose.onNodeWithText("60 fps")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        compose.onNodeWithText("30 fps").assertIsNotSelected()
        compose.onNodeWithText("120 fps").assertIsNotSelected()
    }

    @Test
    fun option_taps_apply_each_edit_immediately() {
        var fps by mutableIntStateOf(60)
        compose.setContent {
            LegendTunerTheme {
                SettingInspector(
                    def = fpsDef,
                    currentValue = fps,
                    cap = null,
                    selectedPreset = Preset.GRAPHICS,
                    onApply = { fps = it },
                    onClose = {}
                )
            }
        }

        for (option in listOf(30, 60)) {
            compose.onNodeWithText("$option fps").performClick()
            compose.onNodeWithText("$option fps").assertIsSelected()
            compose.runOnIdle { assertEquals(option, fps) }
        }
    }

    @Test
    fun accessibility_tree_reports_the_selected_option() {
        showInspector(currentValue = 60)

        val tree = describe(accessibilityNodes())
        println("=== OPTION ROWS IN THE ACCESSIBILITY TREE ===")
        println(tree)
        println("=== FULL ACCESSIBILITY TREE ===")
        println(dumpTree())
        val selected = a11yNodeFor("60 fps")
        assertTrue("no accessibility node announces 60 fps\n$tree", selected != null)
        assertTrue(
            "the accessibility node for the chosen option does not announce that it is chosen\n$tree",
            announcesSelection(selected!!)
        )
        // One focusable control per row: the node carries the label, the radio role and the
        // state, instead of a bare text node next to an unlabelled clickable node.
        assertEquals("android.widget.RadioButton", selected.className)
        assertTrue(
            "the accessibility node for the chosen option is not exposed as a checkable control\n$tree",
            selected.isCheckable
        )
        listOf("30 fps", "45 fps", "90 fps", "120 fps", "144 fps").forEach { label ->
            val other = a11yNodeFor(label)
            assertTrue("no accessibility node announces $label\n$tree", other != null)
            assertTrue(
                "$label announces itself as the chosen option\n$tree",
                !announcesSelection(other!!)
            )
            // Unchosen rows must stay activatable; the platform drops ACTION_CLICK from a
            // radio that is already checked, where activating it is a no-op anyway.
            assertTrue("$label cannot be activated by a screen reader\n$tree", other.isClickable)
        }
    }

    @Test
    fun tapping_an_option_moves_the_selected_state_to_that_row() {
        showInspector(currentValue = 60)

        compose.onNodeWithText("30 fps").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("30 fps").assertIsSelected()
        compose.onNodeWithText("60 fps").assertIsNotSelected()
    }

    @Test
    fun option_rows_keep_the_48dp_touch_target() {
        val minPx = with(compose.density) { 48.dp.toPx() }
        showInspector(currentValue = 60)

        listOf("30 fps", "60 fps", "120 fps").forEach { label ->
            val bounds = compose.onNodeWithText(label).assertExists().fetchSemanticsNode().boundsInRoot
            assertTrue(
                "$label row is ${bounds.height}px tall, below the ${minPx}px (48dp) minimum",
                bounds.height >= minPx
            )
        }
    }
}
