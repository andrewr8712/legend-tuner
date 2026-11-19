package dev.legendtuner.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Three keys store a value the shipped choice lists did not offer: the battery-saver frame caps of
 * Medieval II and XCOM 2 store `20` fps, and Tomb Raider stores `75` % in two of its four presets.
 *
 * The fix is deliberately per-key. `commonFrameRates` and `fpsChoices()` are shared by every cap in
 * all 18 catalogues, so a broader list would offer `20` on caps whose game never wrote it; the four
 * battery keys use `batteryFpsChoices()` instead and the Tomb Raider control gains one token.
 */
class GameWrittenValueChoicesTest {

    /** Battery-saver caps per title, with the value the committed fixture stores for each key. */
    private val batteryCaps = linkedMapOf(
        "medieval-2-total-war" to mapOf("IdleFPS_battery" to "20", "ResponsiveFPS_battery" to "30"),
        "xcom-2" to mapOf("IdleFPS_battery" to "20", "NonIdleFPS_battery" to "30")
    )

    private val fixtures = mapOf(
        "medieval-2-total-war" to "medieval-2-total-war-preferences-sample.xml",
        "xcom-2" to "xcom-2-preferences-sample.xml",
        "tomb-raider" to "tomb-raider-preferences-sample.xml"
    )

    private fun title(id: String) = FeralTitles.ALL.first { it.id == id }

    private fun load(id: String): ConfigDocument {
        val name = fixtures.getValue(id)
        val bytes = javaClass.classLoader!!.getResourceAsStream(name)?.readBytes()
            ?: error("Missing test fixture $name")
        return ConfigDocument.parse(bytes)
    }

    private fun isFpsList(control: Control) =
        control.choices.isNotEmpty() && control.choices.all { Regex("^\\d+ fps$").matches(it.label) }

    private fun storedToken(id: String, key: String): String {
        val title = title(id)
        val catalog = title.titleCatalog!!
        val control = catalog.find(key) ?: error("$id has no $key control")
        return TitleCatalogEngine.token(load(id), title.valueRoot!!, catalog, control)
            ?: error("$id $key is absent from the fixture")
    }

    @Test
    fun batterySaverCapsOfferTwentyAndSelectTheStoredValue() {
        batteryCaps.forEach { (id, keys) ->
            val catalog = title(id).titleCatalog!!
            keys.forEach { (key, stored) ->
                val control = catalog.find(key) ?: error("$id has no $key control")
                assertTrue(
                    "$id $key must offer 20 fps",
                    control.choices.any { it.token == "20" && it.label == "20 fps" }
                )
                assertEquals(
                    "$id $key keeps the shared list after the extra token",
                    listOf(ControlChoice("20", "20 fps")) + fpsChoices(),
                    control.choices
                )
                assertEquals("$id $key stored token", stored, storedToken(id, key))
                assertEquals(
                    "$id $key must select exactly one row",
                    1,
                    control.choices.count { it.token.equals(stored, ignoreCase = true) }
                )
            }
            // Battery-saver caps stay CHOICE; nothing became a stepper or a slider.
            keys.keys.forEach { key ->
                assertEquals("$id $key kind", ControlKind.CHOICE, catalog.find(key)!!.kind)
            }
        }
    }

    @Test
    fun onlyTheFourBatteryCapsOfferTwenty() {
        assertEquals("shared frame-rate floor", 24, commonFrameRates.first())
        assertTrue("fpsChoices must not offer 20", fpsChoices().none { it.token == "20" })
        assertEquals("fpsChoices count", commonFrameRates.size, fpsChoices().size)

        val offering = mutableListOf<String>()
        FeralTitles.ALL.forEach { title ->
            val catalog = title.titleCatalog ?: return@forEach
            catalog.controls.filter(::isFpsList).forEach { control ->
                if (control.choices.any { it.token == "20" }) {
                    offering += "${title.id}/${catalog.keyFor(control)}"
                }
            }
        }

        assertEquals(
            "controls offering 20 fps",
            listOf(
                "medieval-2-total-war/IdleFPS_battery",
                "medieval-2-total-war/ResponsiveFPS_battery",
                "xcom-2/IdleFPS_battery",
                "xcom-2/NonIdleFPS_battery"
            ),
            offering.sorted()
        )
    }

    @Test
    fun tombRaiderPresetScaleOffersSeventyFiveInEveryPreset() {
        val title = title("tomb-raider")
        val base = title.titleCatalog!!
        val control = base.find("OptimisationResolutionMultiplier")
            ?: error("Tomb Raider has no OptimisationResolutionMultiplier control")

        assertEquals("preset render scale kind", ControlKind.CHOICE, control.kind)
        assertEquals(
            "preset render scale choices",
            listOf("50", "60", "70", "75", "80", "90", "100"),
            control.choices.map { it.token }
        )
        assertEquals(
            "75 % label",
            "75%",
            control.choices.first { it.token == "75" }.label
        )

        // The game writes 75 in two of the four preset blocks and 100 / 50 in the others.
        val stored = base.families.associate { family ->
            val catalog = base.withFamily(family)
            family.id to TitleCatalogEngine.token(load("tomb-raider"), title.valueRoot!!, catalog, control)
        }
        assertEquals(
            mapOf("battery" to "75", "graphics" to "100", "performance" to "75", "performance-plus" to "50"),
            stored
        )
        stored.values.forEach { token ->
            assertEquals(
                "stored $token must select exactly one row",
                1,
                control.choices.count { it.token.equals(token, ignoreCase = true) }
            )
        }
    }

    @Test
    fun guidedControlCountPerTitleIsUnchanged() {
        val counts = listOf("medieval-2-total-war", "xcom-2", "tomb-raider").associateWith { id ->
            title(id).titleCatalog!!.controls.size
        }
        assertEquals(
            "no controls added or removed by the per-key value fix",
            mapOf("medieval-2-total-war" to 24, "xcom-2" to 25, "tomb-raider" to 24),
            counts
        )
    }
}
