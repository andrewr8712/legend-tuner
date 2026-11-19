package dev.legendtuner.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Enforces the contract between `docs/catalogues/<title>.md` and the Kotlin catalogues.
 *
 * A doc table row is **guided** iff none of its cells starts with the literal token
 * `Not guided — ` (em dash, one space either side). Guided rows promise a shipped [Control];
 * rows carrying the token are registry inventory the app reads but does not edit, and are exempt.
 *
 * Two directions are checked:
 *  - forward: every [Control] of every catalogue reachable from [FeralTitles.ALL] is named by a
 *    row in that title's doc (the legacy GRID Legends [SettingsCatalog] path is excluded);
 *  - reverse: in the four reconciled docs, every guided row resolves to a control, so a row cannot
 *    advertise a control the app does not ship.
 *
 * The reverse direction is limited to [reconciled] until the other docs are normalised; see
 * [PENDING_DOC_NORMALISATION]. Nothing here touches production code or the doc content.
 *
 * Caveat worth knowing: Markdown is not a Gradle task input, so `:app:testDebugUnitTest` can come
 * back FROM-CACHE as green after a doc-only edit. Run with `--rerun-tasks` after changing a doc
 * (or in CI) or the cached result will hide the very drift this test exists to catch.
 */
class CatalogueDocConformanceTest {

    /** The marker that demotes a table row from "shipped control" to "registry inventory". */
    private val notGuidedToken = "Not guided — "

    /**
     * Doc file per catalogue title id. Several ids share one Kotlin catalogue
     * ([RomeTotalWarCatalog] backs three titles) but each title keeps its own doc.
     * GRID Legends is absent on purpose: it is the legacy `SettingsCatalog` path, not a
     * [TitleCatalog], so the forward rule does not apply to it.
     */
    private val docByTitleId = mapOf(
        "grid-autosport" to "grid-autosport.md",
        "alien-isolation" to "alien-isolation.md",
        "saints-row-3" to "saints-row-the-third.md",
        "napoleon" to "napoleon-total-war.md",
        "empire-total-war" to "total-war-empire.md",
        "rome-total-war" to "rome-total-war.md",
        "medieval-2-total-war" to "medieval-2-total-war.md",
        "rome-alexander" to "rome-alexander.md",
        "rome-barbarian-invasion" to "rome-barbarian-invasion.md",
        "xcom-2" to "xcom-2.md",
        "tropico-3" to "tropico-3.md",
        "hitman-blood-money" to "hitman-blood-money.md",
        "lara-croft-gol" to "lara-croft-guardian-of-light.md",
        "lara-croft-too" to "lara-croft-temple-of-osiris.md",
        "company-of-heroes" to "company-of-heroes.md",
        "tomb-raider" to "tomb-raider.md",
        "hitman-absolution" to "hitman-absolution.md",
        "railroads" to "sid-meiers-railroads.md"
    )

    /** Docs whose guided rows have been reconciled against their catalogue; the reverse rule covers these. */
    private val reconciled = setOf(
        "grid-autosport.md",
        "alien-isolation.md",
        "napoleon-total-war.md",
        "saints-row-the-third.md"
    )

    /**
     * Every other catalogue doc. The reverse rule extends to these once their guided/registry rows
     * are normalised to the same convention; until then the forward rule still covers them.
     * Listed explicitly so that deleting or renaming one fails this test loudly instead of
     * silently shrinking what is checked.
     */
    private val pendingDocNormalisation = listOf(
        "company-of-heroes.md",
        "hitman-absolution.md",
        "hitman-blood-money.md",
        "lara-croft-guardian-of-light.md",
        "lara-croft-temple-of-osiris.md",
        "medieval-2-total-war.md",
        "rome-alexander.md",
        "rome-barbarian-invasion.md",
        "rome-total-war.md",
        "sid-meiers-railroads.md",
        "tomb-raider.md",
        "total-war-empire.md",
        "tropico-3.md",
        "xcom-2.md"
    )

    /**
     * Forward-rule exemptions, title id -> (exact missing keys, one-line reason).
     *
     * The map is asserted exactly, in both directions: an unexpected missing key fails, and so does
     * an allowance that no longer describes reality. That keeps this from decaying into a blanket
     * skip. Nothing inside [reconciled] may appear here — a guided title's drift is a defect.
     */
    private val knownForwardGaps: Map<String, Pair<Set<String>, String>> = mapOf(
        // The two ROME side-releases ship the shared RomeTotalWarCatalog but their docs deliberately
        // delegate the inventory to rome-total-war.md instead of repeating the table.
        "rome-alexander" to (
            romeVariantKeys() to "doc delegates the 24-control inventory to rome-total-war.md"
            ),
        "rome-barbarian-invasion" to (
            romeVariantKeys() to "doc delegates the 24-control inventory to rome-total-war.md"
            ),
        // Hitman: Blood Money's doc documents the preset families and the triple problem but has no
        // Display table, so the render-height control is not named anywhere in it.
        "hitman-blood-money" to (
            setOf("FixedScreenHeight") to "doc has no Display table; the render-height control has no doc row"
            )
    )

    /** The 24 controls [RomeTotalWarCatalog] gives all three ROME titles. */
    private fun romeVariantKeys(): Set<String> = setOf(
        "BattleMaxFramesPerSecond", "CampaignMaxFramesPerSecond", "FixedScreenHeight", "FullScreen",
        "MainMenuFPS", "MaxFramesPerSecond", "RenderUnderNotch", "Resolution",
        "feral_aa_quality", "feral_battle_map_shadows", "feral_building_quality",
        "feral_campaign_map_shadows", "feral_campaign_terrain_pixel_density",
        "feral_detailed_unit_shadows", "feral_effect_quality", "feral_grass_quality",
        "feral_show_ai_movements", "feral_smoke_dust", "feral_terrain_quality", "feral_unit_quality",
        "feral_unit_size", "feral_unit_size_massive_enabled", "feral_use_unit_shaders",
        "feral_vegetation_quality"
    )

    // ---------------------------------------------------------------- rules

    @Test
    fun docsDirectoryIsReachableAndComplete() {
        val docs = docsDir()
        println("test working dir: ${File("").absoluteFile.canonicalPath}")
        println("docs dir: ${docs.canonicalPath}")

        assertTrue(
            "docs/catalogues must exist; run the tests from the repo (Gradle test working dir is" +
                " the app module, so the root is resolved by walking up)",
            docs.isDirectory
        )

        // Every catalogue title must have a doc, and every doc must exist on disk.
        FeralTitles.ALL.filter { it.titleCatalog != null }.forEach { title ->
            assertEquals(
                "${title.id} has no entry in docByTitleId, so the forward rule would skip it",
                true,
                docByTitleId.containsKey(title.id)
            )
        }
        docByTitleId.forEach { (id, name) ->
            val file = File(docs, name)
            assertTrue("doc for $id is missing: ${file.path}", file.isFile)
        }

        // The reverse rule's target set and the pending list must tile the whole catalogue folder.
        assertTrue(
            "a reconciled doc is also listed as pending normalisation",
            reconciled.intersect(pendingDocNormalisation.toSet()).isEmpty()
        )
        val onDisk = docs.listFiles { f -> f.isFile && f.name.endsWith(".md") && f.name != "README.md" }!!
            .map { it.name }
            .toSet()
        assertEquals(
            "the four reconciled docs plus the pending list must cover every catalogue doc" +
                " (README excluded); missing: ${onDisk - reconciled - pendingDocNormalisation.toSet()}",
            onDisk,
            reconciled + pendingDocNormalisation.toSet()
        )
    }

    @Test
    fun everyControlHasADocRowInItsTitleDoc() {
        val docs = docsDir()
        val failures = linkedMapOf<String, MutableSet<String>>()

        FeralTitles.ALL.filter { it.titleCatalog != null }.forEach { title ->
            val catalog = title.titleCatalog!!
            val docName = docByTitleId.getValue(title.id)
            val documented = documentedNames(File(docs, docName))
            // A doc with no key table (rome-alexander/rome-barbarian-invasion delegate to
            // rome-total-war.md) yields an empty set, so every control surfaces as missing and has
            // to be justified in knownForwardGaps. Nothing can pass vacuously: silence here means a
            // complete, exactly-asserted allowance.
            val missing = catalog.controls
                .filterNot { isDocumented(it, documented) }
                .map { it.key }
                .toSet()
            if (missing.isNotEmpty()) failures[title.id] = missing.toMutableSet()
        }

        knownForwardGaps.forEach { (id, gap) ->
            assertTrue(
                "$id is a reconciled title; guided drift there is a defect, not an allowance",
                docByTitleId.getValue(id) !in reconciled
            )
            assertTrue("$id allowance has no reason", gap.second.isNotBlank())
        }

        val unexpected = mutableListOf<String>()
        failures.forEach { (id, missing) ->
            val allowed = knownForwardGaps[id]?.first ?: emptySet()
            (missing - allowed).sorted().forEach { unexpected += "$id -> $it" }
        }
        val stale = mutableListOf<String>()
        knownForwardGaps.forEach { (id, gap) ->
            val missing = failures[id] ?: emptySet()
            (gap.first - missing).sorted().forEach { stale += "$id -> $it (${gap.second})" }
        }

        assertEquals(
            "controls with no row in their title's doc:\n" + unexpected.joinToString("\n"),
            emptyList<String>(),
            unexpected
        )
        assertEquals(
            "stale KNOWN_FORWARD_GAPS entries (the key is documented now):\n" + stale.joinToString("\n"),
            emptyList<String>(),
            stale
        )
    }

    @Test
    fun everyGuidedRowInAReconciledDocResolvesToAControl() {
        val docs = docsDir()
        val problems = mutableListOf<String>()

        reconciled.sorted().forEach { docName ->
            val title = FeralTitles.ALL.first {
                it.titleCatalog != null && docByTitleId[it.id] == docName
            }
            val catalog = title.titleCatalog!!
            val resolvable = resolvableNames(catalog)
            val rows = keyRows(File(docs, docName))
            assertTrue("$docName: no key table parsed", rows.isNotEmpty())

            rows.filter { it.guided && !it.wildcard }.forEach { row ->
                // A wildcard summary row (`FramerateManager* keys`) documents a family of values the
                // catalogue resolves individually, so it is neither a control nor a promise; it is
                // skipped instead of being demanded as one.
                if (row.keys.isEmpty()) {
                    problems += "$docName:${row.line}: guided row names no backticked key: ${row.keyCell}"
                    return@forEach
                }
                row.keys.filterNot { it in resolvable }.forEach { key ->
                    problems += "$docName:${row.line}: row marks `$key` guided but ${title.id}" +
                        " ships no such control"
                }
            }
        }

        assertEquals(
            "guided doc rows with no matching control:\n" + problems.joinToString("\n"),
            emptyList<String>(),
            problems
        )
    }

    // ------------------------------------------------------------- parsing

    /** One parsed inventory-table row; [guided] is resolved at parse time. */
    private data class Row(
        val line: Int,
        val cells: List<String>,
        val keyCell: String,
        val guided: Boolean,
        val wildcard: Boolean,
        val keys: List<String>
    )

    /**
     * Row-level parse of every "key table" in a doc.
     *
     * A table is a key table when one header cell names the value column — `Key`, `Key (live)`,
     * `Registry key` — another is type-ish (`Type`, `Options`, `Observed`, `Range`), and at least
     * one row's key cell actually carries a backticked value. The last condition drops the
     * prose-ish tables that merely count things (`| Prefix | Keys | Preset name key | Observed |`)
     * and the string-lookup tables (`| Key | Text |`), which document game strings and preset
     * prefixes rather than registry values. Tables are buffered until their end so the decision can
     * look at the body, not just the header.
     */
    private fun keyRows(file: File): List<Row> {
        require(file.isFile) { "missing doc: ${file.path}" }
        val rows = mutableListOf<Row>()
        var header: List<String>? = null
        var body = mutableListOf<Pair<Int, List<String>>>()
        var inFence = false

        fun flush() {
            val current = header
            if (current != null) {
                val keyCol = current.indexOfFirst {
                    Regex("\\bkeys?\\b").containsMatchIn(it.lowercase())
                }
                val typeCol = current.indexOfFirst { cell ->
                    val name = cell.lowercase()
                    "type" in name || "option" in name || "observed" in name || "range" in name
                }
                val hasKeys = body.any { (_, cells) ->
                    cells.getOrNull(keyCol)?.contains('`') == true
                }
                if (keyCol >= 0 && typeCol >= 0 && hasKeys) {
                    body.forEach { (line, cells) ->
                        val keyCell = cells.getOrElse(keyCol) { "" }
                        val guided = cells.none { it.startsWith(notGuidedToken) }
                        rows += Row(line, cells, keyCell, guided, keyCell.contains('*'), keysOf(keyCell))
                    }
                }
            }
            body = mutableListOf()
        }

        file.readLines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.startsWith("```")) {
                flush()
                header = null
                inFence = !inFence
                return@forEachIndexed
            }
            if (inFence) return@forEachIndexed
            if (!line.startsWith("|")) {
                flush()
                header = null
                return@forEachIndexed
            }
            val cells = splitCells(line)
            if (cells.isEmpty() || cells.all { isSeparator(it) }) return@forEachIndexed
            if (header == null) header = cells else body += (index + 1) to cells
        }
        flush()
        return rows
    }

    private fun splitCells(line: String): List<String> =
        line.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

    private fun isSeparator(cell: String): Boolean =
        cell.isNotEmpty() && cell.all { it == '-' || it == ':' }

    /**
     * Registry key names named by one key cell.
     *
     * Backticked span = one documented key. A span containing an inner `/` is a path-qualified key
     * (`MotionAimSettings/Enabled`, `GameOptions/VcpEnableGyroControls`), so the last segment is the
     * control name — the catalogue stores the path separately on [Control.absolutePath] or as a
     * linked write. Spans containing `*` are wildcard summaries (`FramerateManager* keys`), not
     * single values, and are skipped.
     *
     * Paired keys (`ScreenW` / `ScreenH`, `GfxIdleFps` / `GfxResponsiveFps`) are separate backticked
     * spans in these docs, so they arrive here as separate names and both must resolve.
     */
    private fun keysOf(cell: String): List<String> =
        Regex("`([^`]+)`").findAll(cell)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() && '*' !in it }
            .map { token -> token.split('/').last().trim() }
            .filter { it.isNotEmpty() }
            .toList()

    /**
     * Names a catalogue accepts in the doc.
     *
     * [ControlKind.RESOLUTION] controls are keyed `Resolution` in Kotlin but own the stored
     * `ScreenW`/`ScreenH` pair, so the doc legitimately names either the control key or the pair.
     * Widening the accepted set to [Control.widthKey]/[Control.heightKey] keeps the resolution
     * control checkable in both directions without inventing a `Resolution` registry value.
     * [ControlKind.READONLY] controls are ordinary keys for this purpose: a read-only control is
     * still a shipped control the doc must name.
     * [Control.linkedWrites] are accepted too: the app writes both keys as one control, and the doc
     * names the pair (Saints Row's `MotionAimSettings/SensitivityX` / `SensitivityY` row) exactly as
     * the catalogue models it.
     */
    private fun resolvableNames(catalog: TitleCatalog): Set<String> {
        val names = mutableSetOf<String>()
        catalog.controls.forEach { control ->
            names += control.key
            if (control.kind == ControlKind.RESOLUTION) {
                names += control.widthKey
                names += control.heightKey
            }
            control.linkedWrites.forEach { names += it.key }
        }
        return names
    }

    /** Names a doc row may use to satisfy a control. */
    private fun isDocumented(control: Control, documented: Set<String>): Boolean = when (control.kind) {
        ControlKind.RESOLUTION ->
            control.key in documented ||
                (control.widthKey in documented && control.heightKey in documented)
        else -> control.key in documented
    }

    /** All names documented by any key-table row, guided or not. */
    private fun documentedNames(file: File): Set<String> = keyRows(file).flatMap { it.keys }.toSet()

    // --------------------------------------------------------------- paths

    /**
     * Gradle runs unit tests with the module directory (`app/`) as the working directory, so
     * `docs/catalogues` is not reachable by a bare relative path. Walk up from the working
     * directory until the catalogue folder is found, and fail rather than return a path that does
     * not exist — a missing directory must never make the rules pass vacuously.
     */
    private fun docsDir(): File {
        var dir: File? = File("").absoluteFile.canonicalFile
        repeat(6) {
            val candidate = dir?.let { File(it, "docs/catalogues") }
            if (candidate != null && candidate.isDirectory) return candidate
            dir = dir?.parentFile
        }
        throw AssertionError(
            "could not locate docs/catalogues from working dir" +
                " ${File("").absoluteFile.canonicalPath}"
        )
    }
}
