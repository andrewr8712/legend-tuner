package dev.legendtuner.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression cover for Saints Row's read-only profile selector.
 *
 * `Setup/GameOptions/GfxMobilePreset` names the preset block the game is running. The catalogue
 * reads it to pre-select the family tab and never writes it — switching tabs is an in-app view
 * switch only. The committed TB520FU fixture stores `graphics`.
 */
class SaintsRowCatalogTest {

    private val fixture = "saintsrow3-preferences-sample.xml"
    private val selectorPath = listOf(
        "HKEY_CURRENT_USER", "Software", "Feral Interactive", "Saints Row The Third",
        "Setup", "GameOptions"
    )
    private val selectorKey = "GfxMobilePreset"

    private fun bytes(): ByteArray =
        javaClass.classLoader!!.getResourceAsStream(fixture)?.readBytes()
            ?: error("Missing test fixture $fixture")

    private fun load(): ConfigDocument = ConfigDocument.parse(bytes())

    /** The fixture with the given marker line removed, for "value absent" cases. */
    private fun loadWithout(marker: String): ConfigDocument {
        val stripped = bytes().toString(Charsets.UTF_8)
            .lines()
            .filterNot { marker in it }
            .joinToString("\n")
        return ConfigDocument.parse(stripped.toByteArray(Charsets.UTF_8))
    }

    private fun title() = FeralTitles.ALL.first { it.id == "saints-row-3" }

    private fun catalog() = title().titleCatalog!!

    private fun storedSelector(doc: ConfigDocument): String? =
        doc.value(selectorPath, selectorKey)?.text?.trim()

    @Test
    fun storedSelectorNamesTheGraphicsBlock() {
        val doc = load()
        assertEquals("graphics", storedSelector(doc))
        assertEquals("graphics", catalog().activeFamilyId(doc))
    }

    @Test
    fun everyStoredTokenSelectsItsFamily() {
        val base = catalog()
        listOf("battery", "graphics", "performance").forEach { token ->
            val doc = load()
            assertTrue("could not store $token in the selector", doc.setValue(selectorPath, selectorKey, token))
            assertEquals(token, base.activeFamilyId(doc))
            assertEquals(token, base.family(base.activeFamilyId(doc))?.id)
        }
    }

    @Test
    fun unknownTokenFallsBackToGraphics() {
        val base = catalog()
        val doc = load()
        assertTrue(doc.setValue(selectorPath, selectorKey, "custom"))
        assertNull("an unknown token must not name a family", base.activeFamilyId(doc))
        assertEquals("graphics", base.family(null)?.id)
    }

    @Test
    fun absentSelectorValueFallsBackToGraphics() {
        val base = catalog()
        val doc = loadWithout("name=\"$selectorKey\"")
        assertNull("fixture still stores a selector value", storedSelector(doc))
        assertNull(base.activeFamilyId(doc))
        assertEquals("graphics", base.family(null)?.id)
    }

    @Test
    fun writingABlockControlNeverTouchesTheSelector() {
        val base = catalog()
        val root = title().valueRoot!!
        base.families.forEach { family ->
            val doc = load()
            val catalog = base.withFamily(family)
            val control = catalog.find("GfxShadow")
            assertNotNull("Saints Row must expose GfxShadow", control)
            assertTrue(
                "${family.id} GfxShadow is not writable",
                TitleCatalogEngine.write(doc, root, catalog, control!!, "high")
            )
            assertEquals("${family.id} GfxShadow after write", "high", TitleCatalogEngine.token(doc, root, catalog, control))
            assertEquals("$family write changed the stored profile", "graphics", storedSelector(doc))
            assertEquals("graphics", base.activeFamilyId(doc))
        }
    }

    @Test
    fun everyFamilyResolvesEveryControl() {
        val base = catalog()
        val root = title().valueRoot!!
        val doc = load()

        assertEquals("Saints Row ships three preset families", 3, base.families.size)
        val blockControls = base.controls.filter { it.absolutePath == null && !it.ignoreFamilyPath }
        // The 17 controls whose values live inside the preset block. The rest of the catalogue is
        // two Setup-level display controls and three absolute Setup/GameOptions and MotionAim keys,
        // which resolve the same way from every family.
        assertEquals("block controls in the Saints Row catalogue", 17, blockControls.size)

        base.families.forEach { family ->
            val catalog = base.withFamily(family)
            assertEquals("family ${family.id} path", listOf(family.pathSuffix.last()), catalog.familyPathSuffix)
            blockControls.forEach { control ->
                assertEquals(
                    "${family.id} ${control.key} must resolve inside Setup/${family.pathSuffix.last()}",
                    root + family.pathSuffix,
                    TitleCatalogEngine.targetPath(root, catalog, control)
                )
                assertNotNull(
                    "${family.id} ${control.key} -> ${catalog.keyFor(control)} missing",
                    doc.value(root + family.pathSuffix, catalog.keyFor(control))
                )
            }
            catalog.controls.forEach { control ->
                val path = TitleCatalogEngine.targetPath(root, catalog, control)
                if (control.kind == ControlKind.RESOLUTION) {
                    assertNotNull("${family.id} ${control.key} width", doc.value(path, control.widthKey))
                    assertNotNull("${family.id} ${control.key} height", doc.value(path, control.heightKey))
                } else {
                    assertNotNull(
                        "${family.id} ${control.key} -> ${catalog.keyFor(control)} missing at ${path.joinToString("/")}",
                        doc.value(path, catalog.keyFor(control))
                    )
                }
            }
        }
    }
}
