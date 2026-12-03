package dev.legendtuner.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verification probe (task t_518f1e8b): Saints Row: The Third stores its active preset selector at
 * Setup/GameOptions/GfxMobilePreset as a string (`battery` / `graphics` / `performance`), but the
 * shipped catalogue configures no FamilySelector. This probe runs the exact engine calls the editor
 * UI uses (activeFamilyId / family / value / display / write) so the report is production behaviour,
 * not a re-implementation.
 */
class SRowSelectorProbe {

    private val out = StringBuilder()
    private val SETUP = listOf(
        "HKEY_CURRENT_USER", "Software", "Feral Interactive", "Saints Row The Third", "Setup"
    )
    private val GAME_OPTIONS = SETUP + "GameOptions"

    private fun fixtureBytes(): ByteArray =
        javaClass.classLoader!!.getResourceAsStream("saintsrow3-preferences-sample.xml")!!.readBytes()

    private fun load(): ConfigDocument = ConfigDocument.parse(fixtureBytes())

    /** Copy of the fixture with the stored selector set to [token]. */
    private fun withSelector(token: String): ConfigDocument {
        val bytes = fixtureBytes().toString(Charsets.UTF_8)
        val patched = bytes.replace(
            "<value name=\"GfxMobilePreset\" type=\"string\">graphics</value>",
            "<value name=\"GfxMobilePreset\" type=\"string\">$token</value>"
        )
        if (token != "graphics") check(patched != bytes) { "selector substitution did not apply" }
        return ConfigDocument.parse(patched.toByteArray(Charsets.UTF_8))
    }

    @Test
    fun probeStoredSelectorMapping() {
        val title = FeralTitles.ALL.first { it.id == "saints-row-3" }
        val base = title.titleCatalog!!
        val root = title.valueRoot!!
        val doc = load()

        out.append("=== saints-row-3 selector probe\n")
        out.append("root=${root.joinToString("/")}\n")
        out.append("stored selector raw=${doc.value(GAME_OPTIONS, "GfxMobilePreset")?.text}\n")
        out.append("stored selector type=${doc.value(GAME_OPTIONS, "GfxMobilePreset")?.type}\n")
        out.append("families=${base.families.map { it.id to it.pathSuffix.joinToString("/") }}\n")
        out.append("familySelector=${base.familySelector}\n")

        // A. Stored selector is present in the file but unread by the catalogue.
        assertEquals("graphics", doc.value(GAME_OPTIONS, "GfxMobilePreset")?.text?.trim())
        assertNull("no FamilySelector is configured for Saints Row", base.familySelector)
        assertNull("activeFamilyId cannot reflect the stored selector", base.activeFamilyId(doc))

        // B. Selection falls back to the first family (UI: catalog.family(activeFamilyId)).
        val fallback = base.family(base.activeFamilyId(doc))
        out.append("fallback family=${fallback?.id} suffix=${fallback?.pathSuffix}\n")
        assertEquals("graphics", fallback?.id)
        assertEquals(listOf("GraphicsPreset"), fallback?.pathSuffix)

        // C. Same fallback for a file whose selector says battery or performance.
        for (token in listOf("battery", "performance")) {
            val other = withSelector(token)
            val activeId = base.activeFamilyId(other)
            val shown = base.family(activeId)
            val tabIndex = base.families.indexOfFirst { it.id == shown?.id }.coerceAtLeast(0)
            out.append(
                "selector=$token -> activeFamilyId=${activeId ?: "<null>"} " +
                    "tabIndex=$tabIndex tabLabel=${base.families[tabIndex].label} " +
                    "block=${base.families[tabIndex].pathSuffix}\n"
            )
            assertNull("selector $token is not mapped", activeId)
            assertEquals("graphics", shown?.id)
            assertEquals(0, tabIndex)
        }

        // D. Write path: editing a value inside a tab touches only that block, never the selector.
        val perf = base.withFamily(base.family("performance"))
        val sslr = base.find("GfxSSLR")!!
        val edited = withSelector("battery")
        assertTrue(TitleCatalogEngine.write(edited, root, perf, sslr, "off"))
        out.append(
            "write via performance tab -> path=" +
                TitleCatalogEngine.targetPath(root, perf, sslr).drop(root.size).joinToString("/") +
                " value=" + TitleCatalogEngine.value(edited, root, perf, sslr)?.text +
                " selectorAfter=" + edited.value(GAME_OPTIONS, "GfxMobilePreset")?.text + "\n"
        )
        assertEquals("off", TitleCatalogEngine.value(edited, root, perf, sslr)?.text)
        assertEquals("battery", edited.value(GAME_OPTIONS, "GfxMobilePreset")?.text)

        // E. The selector key is not exposed as an editable control anywhere in the catalogue.
        out.append("catalogue exposes GfxMobilePreset control=${base.find("GfxMobilePreset") != null}\n")
        assertNull("selector key is not an editor control", base.find("GfxMobilePreset"))

        // F. Re-measure "all three blocks resolve 22/22 controls" from the parent report.
        val total = base.controls.size
        for (fam in base.families) {
            val cat = base.withFamily(fam)
            val missing = base.controls
                .filter { TitleCatalogEngine.value(doc, root, cat, it) == null }
                .map { it.key }
            val displayed = base.controls.count { TitleCatalogEngine.display(doc, root, cat, it).isNotBlank() }
            out.append(
                "family=${fam.id} valueLookups=${total - missing.size}/$total " +
                    "displayRows=$displayed/$total unresolved=${missing}\n"
            )
        }
        val res = base.find("Resolution")!!
        out.append(
            "Resolution control: rawKey=${res.key} storedScreenW=${doc.value(root, "ScreenW")?.text} " +
                "storedScreenH=${doc.value(root, "ScreenH")?.text} " +
                "display=${TitleCatalogEngine.display(doc, root, base.withFamily(base.family("battery")), res)}\n"
        )

        // G. Storage coverage: stored block keys with no catalogue control, per block.
        val raw = fixtureBytes().toString(Charsets.UTF_8)
        val blocks = listOf("BatterySaverPreset", "GraphicsPreset", "PerformancePreset")
        val catalogBlockKeys = base.controls
            .filter { !it.ignoreFamilyPath && it.absolutePath == null }
            .map { base.keyFor(it) }
        for (b in blocks) {
            val keys = Regex("<value name=\"([A-Za-z0-9_]+)\"")
                .findAll(raw.substringAfter("<key name=\"$b\">").substringBefore("</key>"))
                .map { it.groupValues[1] }.toList()
            out.append(
                "block=$b storedValues=${keys.size} catalogBlockControls=${catalogBlockKeys.size} " +
                    "storedNotExposed=${keys.filter { it !in catalogBlockKeys }} " +
                    "exposedNotStored=${catalogBlockKeys.filter { it !in keys }}\n"
            )
            assertEquals(23, keys.size)
        }
        out.append("catalogBlockControls=${catalogBlockKeys.sorted()}\n")

        // H. Counterfactual: a direct string-token selector maps the three documented values.
        val mapped = base.copy(
            familySelector = FamilySelector(
                absolutePath = GAME_OPTIONS,
                key = "GfxMobilePreset",
                tokens = mapOf(
                    "battery" to "battery",
                    "graphics" to "graphics",
                    "performance" to "performance"
                )
            )
        )
        val expectedSuffix = mapOf(
            "battery" to listOf("BatterySaverPreset"),
            "graphics" to listOf("GraphicsPreset"),
            "performance" to listOf("PerformancePreset")
        )
        for (token in listOf("battery", "graphics", "performance")) {
            val candidate = withSelector(token)
            val id = mapped.activeFamilyId(candidate)
            val cat = mapped.withFamily(mapped.family(id))
            out.append(
                "counterfactual selector=$token -> family=$id suffix=${mapped.family(id)?.pathSuffix} " +
                    "resolved=${mapped.controls.count { TitleCatalogEngine.value(candidate, root, cat, it) != null }}/$total\n"
            )
            assertEquals(token, id)
            assertEquals(expectedSuffix[token], mapped.family(id)?.pathSuffix)
        }
        assertNull("unknown selector value maps to no family", mapped.activeFamilyId(withSelector("high")))

        println(out)
    }
}
