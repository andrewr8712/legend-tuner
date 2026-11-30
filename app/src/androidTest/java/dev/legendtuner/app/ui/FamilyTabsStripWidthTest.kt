package dev.legendtuner.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.legendtuner.app.AppState
import dev.legendtuner.app.LoadedConfig
import dev.legendtuner.app.access.AccessMode
import dev.legendtuner.app.access.FileAccess
import dev.legendtuner.app.access.LocatedFile
import dev.legendtuner.app.data.ConfigDocument
import dev.legendtuner.app.data.Control
import dev.legendtuner.app.data.ControlChoice
import dev.legendtuner.app.data.ControlKind
import dev.legendtuner.app.data.FeralTitle
import dev.legendtuner.app.data.PresetFamily
import dev.legendtuner.app.data.TitleCatalog
import dev.legendtuner.app.ui.theme.LegendTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Temporary geometry probe (t_7b9f29d4): measures the FamilyTabs strip at the widths the
 * board cares about and prints px/dp so the numbers can be quoted in the handoff.
 */
@RunWith(AndroidJUnit4::class)
class FamilyTabsStripWidthTest {

    @get:Rule
    val compose = createComposeRule()

    private val title = FeralTitle(id = "t", label = "GRID Autosport", packageName = "com.example.test")
    private val root = listOf("HKEY_CURRENT_USER", "Software", "Test", "Setup")

    private fun catalog() = TitleCatalog(
        groups = listOf("IMAGE QUALITY", "SCENE DETAIL"),
        controls = listOf(
            Control(
                key = "Resolution",
                label = "Screen resolution",
                description = "Stored output width and height.",
                group = "IMAGE QUALITY",
                kind = ControlKind.RESOLUTION,
                choices = listOf(ControlChoice("1280x800", "1280 × 800"))
            ),
            Control(
                key = "Shadow",
                label = "Shadow detail",
                description = "Shadow map resolution.",
                group = "SCENE DETAIL",
                kind = ControlKind.CHOICE,
                choices = listOf(ControlChoice("1", "High"))
            )
        ),
        families = listOf(
            PresetFamily("graphics", "Graphics"),
            PresetFamily("battery", "Battery saver"),
            PresetFamily("performance", "Performance")
        )
    )

    private val document = ConfigDocument.parse(
        """
        <registry>
          <key name="HKEY_CURRENT_USER">
            <key name="Software">
              <key name="Test">
                <key name="Setup">
                  <value name="ScreenW" type="integer">1280</value>
                  <value name="ScreenH" type="integer">800</value>
                  <value name="Shadow" type="string">1</value>
                </key>
              </key>
            </key>
          </key>
        </registry>
        """.trimIndent()
    )

    private fun state() = AppState(
        loading = false,
        config = LoadedConfig(document, FakeAccess, FakeAccess.file, document.serialize()),
        activeTitle = title,
        titleStatuses = emptyList(),
        dirty = true
    )

    private fun measure(width: Int, docked: Boolean, twoCols: Boolean): List<FloatArray> {
        var family by mutableStateOf<String?>("graphics")
        var picked = -1
        compose.setContent {
            LegendTunerTheme {
                Box(Modifier.requiredSize(width.dp, 866.dp)) {
                    TitleEditorScreen(
                        state = state(),
                        catalog = catalog(),
                        root = root,
                        activeFamilyId = family,
                        dockedInspector = docked,
                        twoColumns = twoCols,
                        onSelect = {},
                        onUpdate = { _, _ -> },
                        onSelectFamily = { id -> picked = listOf("graphics", "battery", "performance").indexOf(id); family = id },
                        onSave = {},
                        onDiscard = {},
                        onOpenAccess = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        val bounds = (0..2).map { i ->
            val b = compose.onNodeWithTag("family-tab-$i").getUnclippedBoundsInRoot()
            floatArrayOf(b.left.value, b.right.value, width - b.right.value - b.left.value)
        }
        val editor = compose.onNodeWithTag("editor").getUnclippedBoundsInRoot()
        val stripLeft = bounds.minOf { it[0] }
        val stripRight = bounds.maxOf { it[1] }
        val columnCentre = (editor.left.value + editor.right.value) / 2
        println(
            "PROBE width=${width}dp editor=${"%.1f".format(editor.left.value)}..${"%.1f".format(editor.right.value)} " +
                "strip=${"%.1f".format(stripLeft)}..${"%.1f".format(stripRight)} " +
                "stripWidth=${"%.1f".format(stripRight - stripLeft)}dp " +
                "centre=${"%.1f".format((stripLeft + stripRight) / 2)}dp " +
                "columnCentre=${"%.1f".format(columnCentre)}dp " +
                "offset=${"%.1f".format((stripLeft + stripRight) / 2 - columnCentre)}dp " +
                "tabs=${bounds.map { "%.1f".format(it[1] - it[0]) }}"
        )
        // Selection still swaps families.
        compose.onNodeWithTag("family-tab-2").performClick()
        compose.waitForIdle()
        assertEquals(2, picked)
        return bounds
    }

    @Test
    fun wide_1385dp_strip_is_bounded_and_centred() {
        val b = measure(1385, docked = true, twoCols = true)
        val strip = b.maxOf { it[1] } - b.minOf { it[0] }
        assertTrue("strip $strip dp must stay under 620dp", strip <= 620f)
        val editor = compose.onNodeWithTag("editor").getUnclippedBoundsInRoot()
        val offset = kotlin.math.abs(
            (b.minOf { it[0] } + b.maxOf { it[1] }) / 2 - (editor.left.value + editor.right.value) / 2
        )
        assertTrue("strip centre off the column centre by $offset dp", offset <= 16f)
    }

    @Test
    fun portrait_866dp_still_fills() {
        val b = measure(866, docked = false, twoCols = false)
        val strip = b.maxOf { it[1] } - b.minOf { it[0] }
        println("PROBE portrait866 fill=${"%.1f".format(strip)}dp column=${866 - 2 * 16}dp")
        assertTrue("strip $strip dp must fill the 16dp-padded column", strip >= 866f - 2 * 16f - 1f)
    }

    @Test
    fun compact_588dp_still_fills() {
        val b = measure(588, docked = false, twoCols = true)
        val strip = b.maxOf { it[1] } - b.minOf { it[0] }
        println("PROBE compact588 fill=${"%.1f".format(strip)}dp column=${588 - 2 * 24}dp")
        assertTrue("strip $strip dp must fill the 24dp-padded column", strip >= 588f - 2 * 24f - 1f)
    }

    private object FakeAccess : FileAccess {
        override val mode = AccessMode.MANUAL
        val file = LocatedFile("test://preferences", "preferences.xml", "Manual file", 1L, 0L)
        override suspend fun locate() = file
        override suspend fun read(path: String) = ByteArray(0)
        override suspend fun write(path: String, bytes: ByteArray) = Unit
        override suspend fun forceStop() = false
    }
}
