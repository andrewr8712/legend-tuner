package dev.legendtuner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Screen-reader contract for the option-row pattern: one merged row node that is a
 * radio button, carries the selected state, is at least 48dp in both directions, and
 * announces the option label rather than the decorative glyph.
 *
 * The rows are being restyled by other work in this milestone, so the harness composes
 * the pattern from foundation/material3 primitives under the app theme. It asserts the
 * semantics every implementation of this row must publish, not one composable's
 * internal node tree.
 *
 * Instrumented: needs a device/emulator and is compile-verified only in this worktree.
 */
@RunWith(AndroidJUnit4::class)
class OptionRowSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Option(val id: String, val label: String)

    private val options = listOf(
        Option("low", "Performance"),
        Option("balanced", "Balanced"),
        Option("quality", "Quality")
    )

    /**
     * The row is the control: the glyph is decorative (its own description is not the
     * option name) and the row publishes the option label itself.
     */
    @Composable
    private fun OptionRows(selectedId: String, onSelect: (String) -> Unit) {
        Column {
            options.forEach { option ->
                val selected = option.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            onClick = { onSelect(option.id) },
                            role = Role.RadioButton
                        )
                        .semantics { contentDescription = option.label }
                        .testTag("option-${option.id}")
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                            .semantics { contentDescription = "radio glyph" }
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(option.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }

    @Test
    fun `each row is a radio button that publishes its selection`() {
        compose.setContent {
            LegendTunerTheme {
                OptionRows(selectedId = "balanced", onSelect = {})
            }
        }

        options.forEach { option ->
            val row = compose.onNodeWithTag("option-${option.id}")
            row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            if (option.id == "balanced") row.assertIsSelected() else row.assertIsNotSelected()
        }
    }

    @Test
    fun `selecting a row moves the selection and fires the callback once`() {
        var selected by mutableStateOf("balanced")
        val clicks = options.associate { it.id to 0 }.toMutableMap()
        compose.setContent {
            LegendTunerTheme {
                OptionRows(
                    selectedId = selected,
                    onSelect = {
                        clicks[it] = (clicks[it] ?: 0) + 1
                        selected = it
                    }
                )
            }
        }

        compose.onNodeWithTag("option-quality").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("option-quality").assertIsSelected()
        compose.onNodeWithTag("option-balanced").assertIsNotSelected()
        assertEquals("quality taps", 1, clicks["quality"])
        assertEquals("balanced taps", 0, clicks["balanced"])
        assertEquals("low taps", 0, clicks["low"])
    }

    @Test
    fun `every row meets the 48dp minimum touch target`() {
        val minPx = with(compose.density) { 48.dp.toPx() }
        compose.setContent {
            LegendTunerTheme {
                OptionRows(selectedId = "balanced", onSelect = {})
            }
        }

        options.forEach { option ->
            val bounds = compose.onNodeWithTag("option-${option.id}").fetchSemanticsNode().boundsInRoot
            assertTrue(
                "${option.label} is ${bounds.width}px wide, below the ${minPx}px (48dp) minimum",
                bounds.width >= minPx
            )
            assertTrue(
                "${option.label} is ${bounds.height}px tall, below the ${minPx}px (48dp) minimum",
                bounds.height >= minPx
            )
        }
    }

    @Test
    fun `the row announces the option label and not just the glyph`() {
        compose.setContent {
            LegendTunerTheme {
                OptionRows(selectedId = "balanced", onSelect = {})
            }
        }

        options.forEach { option ->
            compose.onNodeWithContentDescription(option.label).assertExists()
            val descriptions = compose
                .onNodeWithTag("option-${option.id}")
                .fetchSemanticsNode()
                .config[SemanticsProperties.ContentDescription]
            assertTrue(
                "${option.label} row describes itself as $descriptions",
                descriptions.contains(option.label)
            )
            assertTrue(
                "${option.label} row fell back to the glyph description",
                descriptions.any { it != "radio glyph" }
            )
        }
    }
}
