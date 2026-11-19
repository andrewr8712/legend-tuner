package dev.legendtuner.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The GRID Autosport fixture stores `off` on exactly four ladder keys — mirrors and ground cover in
 * all three families, anisotropic filtering in the performance cache, particles in the power-saver
 * cache — and never on the other sixteen ladder keys. Every stored ladder token must land on one
 * shipped choice (exactly one selected row), and only those four keys may offer Off.
 */
class GridAutosportOffChoiceTest {

    private val fixture = "grid-autosport-preferences-sample.xml"

    private fun load(): ConfigDocument {
        val bytes = javaClass.classLoader!!.getResourceAsStream(fixture)?.readBytes()
            ?: error("Missing test fixture $fixture")
        return ConfigDocument.parse(bytes)
    }

    private fun title() = FeralTitles.ALL.first { it.id == "grid-autosport" }

    private val offKeys = setOf(
        "gfxconfig_mirrors",
        "gfxconfig_groundCover",
        "gfxconfig_anisotropic_filtering",
        "gfxconfig_particles"
    )

    private fun ladder(catalog: TitleCatalog) =
        catalog.controls.filter { control -> control.choices.any { it.token == "ultralow" } }

    @Test
    fun onlyTheFourObservedKeysOfferOffFirst() {
        val catalog = title().titleCatalog!!
        val ladder = ladder(catalog)
        assertEquals("ladder key count", 20, ladder.size)
        ladder.forEach { control ->
            if (control.key in offKeys) {
                assertEquals("${control.key} first choice", ControlChoice("off", "Off"), control.choices.first())
                assertEquals("${control.key} choice count", 6, control.choices.size)
            } else {
                assertTrue("${control.key} must not offer off", control.choices.none { it.token == "off" })
            }
        }
    }

    @Test
    fun everyStoredLadderTokenResolvesInAllThreeFamilies() {
        val title = title()
        val base = title.titleCatalog!!
        val root = title.valueRoot!!
        val doc = load()
        val ladder = ladder(base)

        val offStores = mutableListOf<String>()
        base.families.forEach { family ->
            val catalog = base.withFamily(family)
            ladder.forEach { control ->
                val token = TitleCatalogEngine.token(doc, root, catalog, control)
                    ?: error("${family.id} ${catalog.keyFor(control)} is absent from the fixture")
                val selected = control.choices.count { it.token.equals(token, ignoreCase = true) }
                assertEquals(
                    "${family.id} ${catalog.keyFor(control)}=$token must select exactly one row",
                    1,
                    selected
                )
                if (token.equals("off", ignoreCase = true)) {
                    offStores += "${family.id}/${control.key}"
                }
            }
        }

        assertEquals(
            "off stores",
            listOf(
                "current/gfxconfig_groundCover",
                "current/gfxconfig_mirrors",
                "high/gfxconfig_anisotropic_filtering",
                "high/gfxconfig_groundCover",
                "high/gfxconfig_mirrors",
                "power/gfxconfig_groundCover",
                "power/gfxconfig_mirrors",
                "power/gfxconfig_particles"
            ),
            offStores.sorted()
        )
    }
}
