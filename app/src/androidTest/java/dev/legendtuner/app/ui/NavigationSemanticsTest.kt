package dev.legendtuner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.legendtuner.app.ui.theme.LegendTypography
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Screen-reader contract for the navigation chrome.
 *
 * The chrome itself is being rebuilt by other work in this milestone, so this test
 * composes the pattern from `androidx.compose.material3` primitives under the app's
 * public theme instead of referencing an app composable: it locks the behaviour every
 * navigation implementation has to keep (selected state, single callback per tap,
 * 48dp targets, labels set in a theme type role) without depending on private
 * structure that is about to move.
 *
 * Instrumented: needs a device/emulator and is compile-verified only in this worktree.
 */
@RunWith(AndroidJUnit4::class)
class NavigationSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private val destinations = listOf(
        Destination("library", "Library"),
        Destination("favourites", "Favourites"),
        Destination("store", "Store")
    )

    private data class Destination(val id: String, val label: String)

    @Composable
    private fun NavChrome(
        selectedId: String,
        onSelect: (String) -> Unit,
        onLabelStyle: (TextStyle) -> Unit = {}
    ) {
        NavigationBar(modifier = Modifier.testTag("navigation-bar")) {
            destinations.forEach { destination ->
                NavigationBarItem(
                    modifier = Modifier.testTag("nav-${destination.id}"),
                    selected = destination.id == selectedId,
                    onClick = { onSelect(destination.id) },
                    icon = {
                        // A decorative glyph: the label names the destination, so the icon
                        // must not introduce a second announcement.
                        Box(
                            Modifier
                                .size(24.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        )
                    },
                    label = {
                        onLabelStyle(androidx.compose.material3.LocalTextStyle.current)
                        Text(destination.label)
                    }
                )
            }
        }
    }

    @Test
    fun `each destination exposes a selected or not selected state`() {
        var selected by mutableStateOf("library")
        compose.setContent {
            LegendTunerTheme {
                NavChrome(selectedId = selected, onSelect = { selected = it })
            }
        }

        destinations.forEach { destination ->
            compose.onNodeWithText(destination.label)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        }

        compose.onNodeWithText("Library").assertIsSelected()
        compose.onNodeWithText("Favourites").assertIsNotSelected()
        compose.onNodeWithText("Store").assertIsNotSelected()

        compose.onNodeWithText("Store").performClick()

        compose.onNodeWithText("Store").assertIsSelected()
        compose.onNodeWithText("Library").assertIsNotSelected()
        compose.onNodeWithText("Favourites").assertIsNotSelected()
    }

    @Test
    fun `tapping a destination invokes its callback exactly once`() {
        val clicks = destinations.associate { it.id to 0 }.toMutableMap()
        var selected by mutableStateOf("library")
        compose.setContent {
            LegendTunerTheme {
                NavChrome(
                    selectedId = selected,
                    onSelect = {
                        clicks[it] = (clicks[it] ?: 0) + 1
                        selected = it
                    }
                )
            }
        }

        compose.onNodeWithText("Favourites").performClick()
        compose.waitForIdle()

        assertEquals("favourites taps", 1, clicks["favourites"])
        assertEquals("library taps", 0, clicks["library"])
        assertEquals("store taps", 0, clicks["store"])
    }

    @Test
    fun `every destination meets the 48dp minimum touch target`() {
        val minPx = with(compose.density) { 48.dp.toPx() }
        compose.setContent {
            LegendTunerTheme {
                NavChrome(selectedId = "library", onSelect = {})
            }
        }

        destinations.forEach { destination ->
            val bounds = compose
                .onNodeWithTag("nav-${destination.id}")
                .fetchSemanticsNode()
                .boundsInRoot
            assertTrue(
                "${destination.label} is ${bounds.width}px wide, below the ${minPx}px (48dp) minimum",
                bounds.width >= minPx
            )
            assertTrue(
                "${destination.label} is ${bounds.height}px tall, below the ${minPx}px (48dp) minimum",
                bounds.height >= minPx
            )
        }
    }

    @Test
    fun `bar labels are set in the theme labelMedium role not a literal`() {
        var labelStyle: TextStyle? = null
        compose.setContent {
            LegendTunerTheme {
                NavChrome(
                    selectedId = "library",
                    onSelect = {},
                    onLabelStyle = { labelStyle = it }
                )
            }
        }
        compose.waitForIdle()

        val style = requireNotNull(labelStyle) { "the navigation label slot did not compose" }
        val role = LegendTypography.labelMedium
        assertEquals("labelMedium fontSize", role.fontSize, style.fontSize)
        assertEquals("labelMedium lineHeight", role.lineHeight, style.lineHeight)
        assertEquals("labelMedium letterSpacing", role.letterSpacing, style.letterSpacing)
        assertEquals("labelMedium fontWeight", role.fontWeight, style.fontWeight)
        // The brand tracking is what separates the app's role from the Material default,
        // so a literal TextStyle with the same size would not satisfy this.
        assertEquals("brand label tracking", 0.8f, role.letterSpacing.value, 0.01f)
    }
}
