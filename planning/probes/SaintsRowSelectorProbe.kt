package dev.legendtuner.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Verification probe (not product code): measures what the shipped Saints Row catalogue does with
 * the stored `Setup/GameOptions/GfxMobilePreset` selector, and what an identity token map would do.
 */
class SaintsRowSelectorProbe {

    private fun load(name: String): ConfigDocument {
        val bytes = javaClass.classLoader!!.getResourceAsStream(name)?.readBytes()
            ?: error("Missing test fixture $name")
        return ConfigDocument.parse(bytes)
    }

    private val title get() = FeralTitles.ALL.first { it.id == "saints-row-3" }
    private val catalog get() = title.titleCatalog!!
    private val root get() = title.valueRoot!!
    private val selectorPath get() = root + listOf("GameOptions")

    @Test
    fun storedSelectorAndFamilyBlocks() {
        val doc = load("saintsrow3-preferences-sample.xml")
        val raw = doc.value(selectorPath, "GfxMobilePreset")
        println("PROBE stored selector = ${raw?.text} type=${raw?.type}")
        assertEquals("graphics", raw?.text)

        println("PROBE familySelector configured = ${catalog.familySelector != null}")
        assertNull("no FamilySelector is configured for Saints Row", catalog.familySelector)

        println("PROBE families = " + catalog.families.joinToString { "${it.id}:${it.pathSuffix}" })
        assertEquals(listOf("graphics", "battery", "performance"), catalog.families.map { it.id })

        // Re-measure the parent audit's 22/22 claim per block.
        catalog.families.forEach { fam ->
            val blockPath = root + fam.pathSuffix
            val values = doc.allValues().filter { it.path == blockPath.joinToString("/") }
            val missing = catalog.controls.filter { doc.value(blockPath, it.key) == null }
            println("PROBE block=${fam.id} path=${blockPath.joinToString("/")} values=${values.size} controls=${catalog.controls.size} resolvedHere=${catalog.controls.size - missing.size}")
            println("PROBE   block value names = " + values.joinToString { it.name }.let { it })
            println("PROBE   unresolved at block path = " + missing.joinToString { "${it.key}(abs=${it.absolutePath != null},ignorePath=${it.ignoreFamilyPath})" })
        }
    }

    @Test
    fun currentBehaviourIgnoresStoredSelector() {
        val doc = load("saintsrow3-preferences-sample.xml")

        val activeFromGraphicsFile = catalog.activeFamilyId(doc)
        val tabFromGraphicsFile = catalog.family(activeFromGraphicsFile)?.id
        println("PROBE file=graphics activeFamilyId=$activeFromGraphicsFile shownTab=$tabFromGraphicsFile")
        assertNull(activeFromGraphicsFile)
        assertEquals("graphics", tabFromGraphicsFile)

        // Same file, selector says performance.
        doc.setValue(selectorPath, "GfxMobilePreset", "performance")
        assertEquals("performance", doc.value(selectorPath, "GfxMobilePreset")?.text)
        val activeFromPerformanceFile = catalog.activeFamilyId(doc)
        val tabFromPerformanceFile = catalog.family(activeFromPerformanceFile)?.id
        println("PROBE file=performance activeFamilyId=$activeFromPerformanceFile shownTab=$tabFromPerformanceFile")
        assertNull(activeFromPerformanceFile)
        assertEquals(
            "fallback picks families[0] regardless of the stored selector",
            "graphics",
            tabFromPerformanceFile
        )
    }

    @Test
    fun identityTokenMapResolvesBothFiles() {
        val identity = catalog.copy(
            familySelector = FamilySelector(
                absolutePath = selectorPath,
                key = "GfxMobilePreset",
                tokens = mapOf("battery" to "battery", "graphics" to "graphics", "performance" to "performance")
            )
        )
        val doc = load("saintsrow3-preferences-sample.xml")
        assertEquals("graphics", identity.activeFamilyId(doc))
        assertEquals("Graphics", identity.family(identity.activeFamilyId(doc))?.label)

        listOf("battery", "performance").forEach { token ->
            doc.setValue(selectorPath, "GfxMobilePreset", token)
            val active = identity.activeFamilyId(doc)
            println("PROBE identity token=$token activeFamilyId=$active label=${identity.family(active)?.label}")
            assertEquals(token, active)
        }

        // Undocumented token must not be guessed at.
        doc.setValue(selectorPath, "GfxMobilePreset", "cinematic")
        assertNull(identity.activeFamilyId(doc))
        println("PROBE identity unknown token=cinematic activeFamilyId=null")
    }

    @Test
    fun everyControlResolvesSomewhereInTheFixture() {
        val doc = load("saintsrow3-preferences-sample.xml")
        println("PROBE valueRoot=${root.joinToString("/")}")
        assertEquals(22, catalog.controls.size)
        catalog.families.forEach { fam ->
            val famCatalog = catalog.withFamily(fam)
            val unresolved = catalog.controls.filter { ctl ->
                doc.value(TitleCatalogEngine.targetPath(root, famCatalog, ctl), famCatalog.keyFor(ctl)) == null
            }
            println("PROBE family=${fam.id} unresolvedAcrossAllPaths=${unresolved.joinToString { it.key }}")
            assertNotNull(doc.value(root + fam.pathSuffix, "GfxShadow"))
        }
    }
}
