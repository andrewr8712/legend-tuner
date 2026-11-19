package dev.legendtuner.app.ui

import dev.legendtuner.app.data.ConfigDocument
import dev.legendtuner.app.data.FeralTitles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The note under the family tabs must match what the file stores. "Not exposed" is only true for a
 * title that ships no selector; Saints Row ships `Setup/GameOptions/GfxMobilePreset`, so it may
 * only ever show the read-only fallback note.
 */
class TitleEditorNoticeTest {

    private val legacy =
        "The active in-game profile is not exposed for this title; these tabs edit the stored preset blocks."

    private fun doc(fixture: String): ConfigDocument {
        val bytes = javaClass.classLoader!!.getResourceAsStream(fixture)?.readBytes()
            ?: error("Missing test fixture $fixture")
        return ConfigDocument.parse(bytes)
    }

    private fun catalog(id: String) = FeralTitles.ALL.first { it.id == id }.titleCatalog!!

    @Test
    fun saintsRowWithAStoredProfileShowsNoNote() {
        assertNull(presetNoticeFor(catalog("saints-row-3"), doc("saintsrow3-preferences-sample.xml")))
    }

    @Test
    fun saintsRowWithAnUnknownStoredProfileExplainsTheFallback() {
        val doc = doc("saintsrow3-preferences-sample.xml")
        val selector = catalog("saints-row-3").familySelector
        assertNotNull("Saints Row must ship a read-only selector", selector)
        assertTrue(doc.setValue(selector!!.absolutePath, selector.key, "custom"))

        val note = presetNoticeFor(catalog("saints-row-3"), doc)
        assertNotNull("an unrecognised profile must be explained", note)
        assertFalse("must not claim the profile is hidden", note!!.contains("not exposed"))
        assertTrue(note, note.contains("\"custom\""))
        assertTrue(note, note.contains("is not one of the known preset blocks"))
        assertTrue(note, note.contains("Graphics is shown by default"))
    }

    @Test
    fun titlesWithoutASelectorKeepTheOriginalNote() {
        mapOf(
            "hitman-blood-money" to "hitman-blood-money-preferences-sample.xml",
            "lara-croft-gol" to "lara-croft-gol-preferences-sample.xml",
            "lara-croft-too" to "lara-croft-too-preferences-sample.xml"
        ).forEach { (id, fixture) ->
            val catalog = catalog(id)
            assertNull("$id must ship no selector", catalog.familySelector)
            assertEquals("$id note", legacy, presetNoticeFor(catalog, doc(fixture)))
        }
    }
}
