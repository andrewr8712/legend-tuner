package dev.legendtuner.app.ui

import dev.legendtuner.app.data.ConfigDocument
import dev.legendtuner.app.data.Control
import dev.legendtuner.app.data.ControlChoice
import dev.legendtuner.app.data.ControlKind
import dev.legendtuner.app.data.FeralTitles
import dev.legendtuner.app.data.TitleCatalog
import dev.legendtuner.app.data.TitleCatalogEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The choice sheet must explain a stored value that no menu option offers. Alien: Isolation
 * stores `MaxFramesPerSecond=33` against the shipped frame ladder (30/60/120 style) — a value
 * the game itself wrote, so the sheet reports it instead of showing an option set with nothing
 * selected. Values that do match a choice must never be flagged, or every normal sheet grows a
 * spurious row.
 */
class OffListChoiceTest {

    private fun load(name: String): ConfigDocument {
        val bytes = javaClass.classLoader!!.getResourceAsStream(name)?.readBytes()
            ?: error("Missing test fixture $name")
        return ConfigDocument.parse(bytes)
    }

    private fun alien(): Triple<TitleCatalog, List<String>, ConfigDocument> {
        val title = FeralTitles.ALL.first { it.id == "alien-isolation" }
        return Triple(
            title.titleCatalog!!,
            title.valueRoot!!,
            load("alien-isolation-preferences-sample.xml")
        )
    }

    @Test
    fun alienStoredFpsCapIsReportedAsOffList() {
        val (catalog, root, doc) = alien()
        val control = catalog.find("MaxFramesPerSecond")
        assertNotNull("Alien must expose the engine frame cap", control)
        val token = TitleCatalogEngine.token(doc, root, catalog, control!!)
        assertEquals("33", token)
        assertEquals("33", offListCurrent(control, token))
    }

    @Test
    fun storedValueThatMatchesAChoiceIsNotReported() {
        val (catalog, root, doc) = alien()
        val control = catalog.find("FixedScreenHeight")!!
        val token = TitleCatalogEngine.token(doc, root, catalog, control)
        assertEquals("1080", token)
        assertNull(offListCurrent(control, token))
    }

    @Test
    fun absentValueIsNotReported() {
        val opened = Control("ScreenH", "Render height", "", "Display", ControlKind.CHOICE, choices = listOf(ControlChoice("1080", "1080 px")))
        assertNull(offListCurrent(opened, null))
        // A control with no choices never carries an option-set row to explain.
        val readOnly = Control("FixedScreenHeight", "Render height", "", "Display", ControlKind.READONLY)
        assertNull(offListCurrent(readOnly, "1080"))
    }

    @Test
    fun invertedKeysAreComparedInTheSpaceTheUserSees() {
        val inverted = Control(
            key = "DisablePostFx",
            label = "Post effects",
            description = "",
            group = "Image",
            kind = ControlKind.CHOICE,
            choices = listOf(ControlChoice("0", "On"), ControlChoice("1", "Off")),
            invert = true
        )
        // Stored 0 == logically "on", which the catalogue offers -> no row.
        assertNull(offListCurrent(inverted, "0"))
        // Stored 2 keeps its own token through flip() -> off-list, reported as 2.
        assertEquals("2", offListCurrent(inverted, "2"))
    }

    @Test
    fun everyCatalogueValueIsEitherOfferedOrExplained() {
        // No fixture may report an off-list value that the catalogue actually offers, and no
        // offered value may be reported. Matched by the same case-insensitive rule the sheet uses.
        FeralTitles.ALL.filter { it.titleCatalog != null }.forEach { title ->
            val catalog = title.titleCatalog!!
            val root = title.valueRoot!!
            val file = when (title.id) {
                "alien-isolation" -> "alien-isolation-preferences-sample.xml"
                "grid-autosport" -> "grid-autosport-preferences-sample.xml"
                "saints-row-3" -> "saintsrow3-preferences-sample.xml"
                "hitman-blood-money" -> "hitman-blood-money-preferences-sample.xml"
                "lara-croft-gol" -> "lara-croft-gol-preferences-sample.xml"
                "lara-croft-too" -> "lara-croft-too-preferences-sample.xml"
                "empire-total-war" -> "total-war-empire-preferences-sample.xml"
                "tropico-3" -> "tropico-3-preferences-sample.xml"
                "rome-total-war" -> "rome-total-war-preferences-sample.xml"
                "medieval-2-total-war" -> "medieval-2-total-war-preferences-sample.xml"
                "rome-barbarian-invasion" -> "rome-barbarian-invasion-preferences-sample.xml"
                "rome-alexander" -> "rome-alexander-preferences-sample.xml"
                "xcom-2" -> "xcom-2-preferences-sample.xml"
                "napoleon" -> "napoleon-preferences-sample.xml"
                "tomb-raider" -> "tomb-raider-preferences-sample.xml"
                "hitman-absolution" -> "hitman-absolution-preferences-sample.xml"
                "company-of-heroes" -> "company-of-heroes-preferences-sample.xml"
                "railroads" -> "railroads-preferences-sample.xml"
                else -> null
            } ?: return@forEach
            val doc = load(file)
            catalog.controls.filter { it.choices.isNotEmpty() }.forEach { control ->
                val token = TitleCatalogEngine.token(doc, root, catalog, control) ?: return@forEach
                val offered = control.choices.any { it.token.equals(control.effectiveToken(token), ignoreCase = true) }
                assertEquals(
                    "${title.id}/${control.key} token=$token",
                    !offered,
                    offListCurrent(control, token) != null
                )
            }
        }
    }
}
