package dev.legendtuner.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression cover for Hitman: Absolution's Setup-level controls. The stored file keeps one copy of
 * ResolutionScalingMultiplier, IdleFPS and ResponsiveFPS per preset family, all under Setup; the
 * catalogue must address those copies, because the engine refuses to read or write an absent key.
 */
class HitmanCatalogTest {

    private val fixture = "hitman-absolution-preferences-sample.xml"

    private fun load(name: String): ConfigDocument {
        val bytes = javaClass.classLoader!!.getResourceAsStream(name)?.readBytes()
            ?: error("Missing test fixture $name")
        return ConfigDocument.parse(bytes)
    }

    private fun title() = FeralTitles.ALL.first { it.id == "hitman-absolution" }

    private fun text(doc: ConfigDocument, root: List<String>, catalog: TitleCatalog, key: String): String? {
        val control = catalog.find(key) ?: error("Hitman catalogue has no $key control")
        return TitleCatalogEngine.value(doc, root, catalog, control)?.text?.trim()
    }

    @Test
    fun setupControlsResolveInsideEveryPresetFamily() {
        val title = title()
        val base = title.titleCatalog!!
        val root = title.valueRoot!!
        val doc = load(fixture)

        // battery / framerate / graphics as stored in the committed device fixture.
        val expected = mapOf(
            "battery" to Triple("30", "30", "1.000000"),
            "framerate" to Triple("40", "60", "1.000000"),
            "graphics" to Triple("30", "40", "1.000000")
        )

        expected.forEach { (familyId, values) ->
            val catalog = base.withFamily(base.family(familyId))
            assertEquals("$familyId IdleFPS", values.first, text(doc, root, catalog, "IdleFPS"))
            assertEquals("$familyId ResponsiveFPS", values.second, text(doc, root, catalog, "ResponsiveFPS"))
            assertEquals(
                "$familyId ResolutionScalingMultiplier",
                values.third,
                text(doc, root, catalog, "ResolutionScalingMultiplier")
            )
            // Every resolved target must sit under Setup, not the title root.
            listOf("IdleFPS", "ResponsiveFPS", "ResolutionScalingMultiplier").forEach { key ->
                val control = catalog.find(key)!!
                val path = TitleCatalogEngine.targetPath(root, catalog, control)
                assertEquals("$familyId $key path", "Setup", path.drop(root.size).joinToString("/"))
                assertEquals("$familyId $key key", "${key}_$familyId", catalog.keyFor(control))
            }
        }
    }

    @Test
    fun setupControlsWriteToTheirOwnFamilyCopy() {
        val title = title()
        val base = title.titleCatalog!!
        val root = title.valueRoot!!
        val doc = load(fixture)
        val catalog = base.withFamily(base.family("graphics"))

        val writes = mapOf(
            "IdleFPS" to "60",
            "ResponsiveFPS" to "72",
            "ResolutionScalingMultiplier" to "0.800000"
        )
        writes.forEach { (key, value) ->
            val control = catalog.find(key)!!
            assertTrue("$key is not writable", TitleCatalogEngine.write(doc, root, catalog, control, value))
            assertEquals("$key after write", value, text(doc, root, catalog, key))
        }

        // The write must not spill into the battery or framerate copies.
        val battery = base.withFamily(base.family("battery"))
        assertEquals("battery IdleFPS", "30", text(doc, root, battery, "IdleFPS"))
        assertEquals("battery ResponsiveFPS", "30", text(doc, root, battery, "ResponsiveFPS"))
        val framerate = base.withFamily(base.family("framerate"))
        assertEquals("framerate IdleFPS", "40", text(doc, root, framerate, "IdleFPS"))
        assertEquals("framerate ResponsiveFPS", "60", text(doc, root, framerate, "ResponsiveFPS"))
    }

    @Test
    fun everyHitmanControlResolvesAgainstTheStoredFile() {
        val title = title()
        val base = title.titleCatalog!!
        val root = title.valueRoot!!
        val doc = load(fixture)

        (listOf<String?>(null) + base.families.map { it.id }).forEach { familyId ->
            val catalog = base.withFamily(base.family(familyId))
            catalog.controls.forEach { control ->
                val path = TitleCatalogEngine.targetPath(root, catalog, control)
                if (control.kind == ControlKind.RESOLUTION) {
                    assertNotNull(
                        "${control.key} width missing at ${path.joinToString("/")}",
                        doc.value(path, control.widthKey)
                    )
                    assertNotNull(
                        "${control.key} height missing at ${path.joinToString("/")}",
                        doc.value(path, control.heightKey)
                    )
                } else {
                    assertNotNull(
                        "${control.key} -> ${catalog.keyFor(control)} missing at ${path.joinToString("/")} (family $familyId)",
                        doc.value(path, catalog.keyFor(control))
                    )
                }
            }
        }
    }
}
