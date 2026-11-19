package dev.legendtuner.app.ui

import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.legendtuner.app.AppState
import dev.legendtuner.app.TitleStatus
import dev.legendtuner.app.data.FeralTitle
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A11Y-SR-2: each Picker card must be exactly one accessibility stop whose name carries the
 * title and the status word, with the monogram badge, the status pill, the subtitle and the
 * chevron silent.
 *
 * Assertions run against the *Android* accessibility tree (`UiAutomation.rootInActiveWindow`),
 * not the Compose semantics tree: the merged Compose tree already hid the fragments while the
 * device exported five separate nodes per card, so only the exported tree can catch this.
 */
@RunWith(AndroidJUnit4::class)
class PickerCardSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private val readyTitle = FeralTitle(
        id = "ready-title",
        label = "GRID Legends",
        packageName = "com.feralinteractive.grid"
    )
    private val setupTitle = FeralTitle(
        id = "setup-title",
        label = "GRID Autosport",
        packageName = "com.feralinteractive.gridautosport"
    )
    private val missingTitle = FeralTitle(
        id = "missing-title",
        label = "Alien: Isolation",
        packageName = "com.feralinteractive.alienisolation"
    )

    private val state = AppState(
        loading = false,
        titleStatuses = listOf(
            TitleStatus(title = readyTitle, installed = true, readable = true),
            TitleStatus(title = setupTitle, installed = true, readable = false),
            TitleStatus(title = missingTitle, installed = false, readable = false)
        )
    )

    private fun showPicker(onOpenTitle: (FeralTitle) -> Unit = {}, onOpenMissing: (FeralTitle) -> Unit = {}) {
        compose.setContent {
            LegendTunerTheme {
                PickerScreen(
                    state = state,
                    wide = false,
                    onOpenTitle = onOpenTitle,
                    onOpenMissing = onOpenMissing,
                    onOpenFile = {},
                    onOpenAccess = {},
                    onRefresh = {}
                )
            }
        }
        compose.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    }

    private fun exportedNodes(): List<AccessibilityNodeInfo> {
        // Another instrumentation client (a sibling agent's test run on this shared device) can
        // hold the UiAutomation slot for a moment; retry instead of failing the assertion.
        var last: Throwable? = null
        repeat(10) {
            try {
                val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
                assertNotNull("no active window to read the accessibility tree from", root)
                val out = mutableListOf<AccessibilityNodeInfo>()
                fun walk(node: AccessibilityNodeInfo) {
                    out += node
                    for (i in 0 until node.childCount) {
                        node.getChild(i)?.let { walk(it) }
                    }
                }
                walk(root)
                return out
            } catch (e: IllegalStateException) {
                last = e
                Thread.sleep(500)
            }
        }
        val cause = last ?: IllegalStateException("UiAutomation returned no window")
        throw AssertionError("could not read the accessibility tree: ${cause.message}", cause)
    }

    private fun AccessibilityNodeInfo.spoken(): String =
        "${text ?: ""} ${contentDescription ?: ""}".trim()

    @Test
    fun each_title_card_is_one_stop_named_title_then_status() {
        showPicker()
        val nodes = exportedNodes()

        fun cardNodes(label: String) = nodes.filter { it.spoken().contains(label) }

        val ready = cardNodes(readyTitle.label)
        assertEquals("stops naming ${readyTitle.label}: ${ready.map { it.spoken() }}", 1, ready.size)
        val card = ready.single()
        assertEquals("the card must not export child stops", 0, card.childCount)
        assertTrue("card is not clickable: ${card.spoken()}", card.isClickable)
        assertTrue(
            "card name must read title before status: ${card.spoken()}",
            card.spoken().indexOf(readyTitle.label) < card.spoken().indexOf("detected")
        )
        assertTrue("status word missing: ${card.spoken()}", card.spoken().contains("detected"))
        assertTrue("ready state missing: ${card.spoken()}", card.spoken().contains("ready"))

        val setup = cardNodes(setupTitle.label)
        assertEquals("stops naming ${setupTitle.label}: ${setup.map { it.spoken() }}", 1, setup.size)
        assertTrue("setup-needed state missing: ${setup.single().spoken()}", setup.single().spoken().contains("setup needed"))

        val missing = cardNodes(missingTitle.label)
        assertEquals("stops naming ${missingTitle.label}: ${missing.map { it.spoken() }}", 1, missing.size)
        val missingCard = missing.single()
        assertEquals("the row must not export child stops", 0, missingCard.childCount)
        assertTrue("row is not clickable: ${missingCard.spoken()}", missingCard.isClickable)
        assertTrue(
            "row name must read title before status: ${missingCard.spoken()}",
            missingCard.spoken().indexOf(missingTitle.label) < missingCard.spoken().indexOf("not installed")
        )
    }

    @Test
    fun badges_pill_and_chevron_publish_no_text() {
        showPicker()
        val spoken = exportedNodes().map { it.spoken() }

        listOf(readyTitle.monogram, setupTitle.monogram, missingTitle.monogram).forEach { monogram ->
            assertTrue("monogram badge $monogram is its own stop", spoken.none { it == monogram })
        }
        assertTrue("chevron is its own stop", spoken.none { it == "›" })
        assertTrue(
            "the status pill is its own stop: ${spoken.filter { it.contains("NOT INSTALLED") }}",
            spoken.none { it == "NOT INSTALLED" }
        )
        assertTrue(
            "the supporting line is its own stop: ${spoken.filter { it.contains("tap to open") }}",
            spoken.none { it.contains("tap to open") }
        )
    }

    @Test
    fun every_card_still_routes_its_own_file() {
        val opened = mutableListOf<String>()
        val missed = mutableListOf<String>()
        showPicker(
            onOpenTitle = { opened += it.id },
            onOpenMissing = { missed += it.id }
        )

        compose.onNodeWithTag("title-${readyTitle.id}").performClick()
        compose.onNodeWithTag("title-${setupTitle.id}").performClick()
        compose.onNodeWithTag("missing-${missingTitle.id}").performClick()
        compose.waitForIdle()

        assertEquals("installed cards opened", listOf(readyTitle.id, setupTitle.id), opened)
        assertEquals("missing row opened", listOf(missingTitle.id), missed)
    }
}
