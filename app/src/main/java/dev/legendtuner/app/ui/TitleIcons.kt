package dev.legendtuner.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Stylised per-title marks for the picker rows.
 *
 * These replace the two-letter monogram. They are **original geometric silhouettes**, not the
 * publishers' key art: Feral's cover art is copyrighted and does not belong in an unofficial
 * fan tool, and drawing a mark per title costs no assets, stays sharp at any size, and inherits
 * the theme tint the same way [LegendIcons] does.
 *
 * Each glyph is a single-colour silhouette on a 24-unit grid, legible at 24-38 dp: a racing
 * flag for GRID, a gauge for Autosport, a bicorne for NAPOLEON, an ankh for Temple of Osiris.
 * A title without an entry falls back to its monogram, so adding a title never renders blank.
 */
object TitleIcons {

    private val byId: Map<String, ImageVector> by lazy {
        mapOf(
            // --- GRID ------------------------------------------------------------
            "grid-legends" to glyph(
                "GridLegends",
                "M5,2h2v20H5zM8,4c2,1 4,-1 6,0s4,1 6,0v7c-2,1 -4,-1 -6,0s-4,1 -6,0z"
            ),
            "grid-autosport" to glyph(
                "GridAutosport",
                "M3,19a9,9 0 0,1 18,0h-3a6,6 0 0,0 -12,0zM10,19l6,-8 2,2z"
            ),
            // --- horror ----------------------------------------------------------
            "alien-isolation" to glyph(
                "AlienIsolation",
                // Elongated skull: narrow crowned top, wide jaw - reads as a head at 16 dp,
                // where a round silhouette just looks like a dot.
                "M12,2c1.6,0 2.6,1.6 2.6,3.4V8c2.4,1 4,3.2 4,6 0,4.2 -2.9,8 -6.6,8S5.4,18.2 5.4,14c0,-2.8 1.6,-5 4,-6V5.4C9.4,3.6 10.4,2 12,2z" +
                    "M5.5,12l-3.5,2.5 3.5,1zM18.5,12l3.5,2.5 -3.5,1z"
            ),
            // --- open world ------------------------------------------------------
            "saints-row-3" to glyph(
                "SaintsRow",
                "M3,17h18l-2,-9 -4,5 -3,-7 -3,7 -4,-5z"
            ),
            "tropico-3" to glyph(
                "Tropico",
                "M11,21c0,-5 0,-8 2,-11l2,1c-2,3 -2,6 -2,10z" +
                    "M13,9c2,-3 5,-3 7,-1 -2,1 -5,2 -7,2zM13,9c-2,-3 -5,-3 -7,-1 2,1 5,2 7,2z" +
                    "M13,8c0,-3 2,-5 4,-4 0,3 -2,4 -4,4z"
            ),
            // --- historical strategy ---------------------------------------------
            "napoleon" to glyph(
                "Napoleon",
                "M2,15c3,-7 17,-7 20,0 -6,3 -14,3 -20,0zM12,2l1.5,7h-3z"
            ),
            "empire-total-war" to glyph(
                "Empire",
                "M3,16h18l-2,4H5zM11,4h2v12h-2zM12,5v5h-5c0,-3 2,-5 5,-5zM12,5v5h5c0,-3 -2,-5 -5,-5z"
            ),
            "rome-total-war" to glyph(
                "Rome",
                // A Roman column: base, fluted shaft, capital.
                "M5,19h14v3H5zM7,5h10v2H7zM8,7h2v12H8zM14,7h2v12h-2zM11,7h2v12h-2z"
            ),
            "medieval-2-total-war" to glyph(
                "Medieval",
                "M4,20V9h2V6h3v3h2V6h3v3h2V6h3v3h2v11h-5v-4a2,2 0 0,0 -4,0v4z"
            ),
            "rome-alexander" to glyph(
                "Alexander",
                "M19,3l2,2 -9,9 -2,-2zM7,11a5,5 0 1,0 0,10a5,5 0 1,0 0,-10z"
            ),
            "rome-barbarian-invasion" to glyph(
                "Barbarian",
                "M4,21l8,-8 2.5,2.5 -8,8z" +
                    "M13,2.5c5,0 9,4 9,9 -5.5,0 -9,-3.5 -9,-9z" +
                    "M13,2.5c-1.5,2.5 -1.5,6 0,9 1.5,-2.5 1.5,-6.5 0,-9z"
            ),
            // --- shooters --------------------------------------------------------
            "xcom-2" to glyph(
                "Xcom",
                "M2,12c0,-2 4.5,-3.5 10,-3.5S22,10 22,12s-4.5,3.5 -10,3.5S2,14 2,12z" +
                    "M8,9a4,3 0 0,1 8,0z"
            ),
            "hitman-blood-money" to glyph(
                "HitmanBloodMoney",
                "M4,5h2v14H4zM8,5h1v14H8zM11,5h3v14h-3zM16,5h1v14h-1zM19,5h2v14h-2z"
            ),
            "hitman-absolution" to glyph(
                "HitmanAbsolution",
                "M4,4h6v1.5H5.5V10H4zM14,4h6v6h-1.5V5.5H14zM4,14h1.5v4.5H10V20H4z" +
                    "M18.5,14H20v6h-6v-1.5h4.5zM11,11h2v2h-2z"
            ),
            // --- Lara ------------------------------------------------------------
            "tomb-raider" to glyph(
                "TombRaider",
                "M3,20L12,4l9,16zM2,22h20v-1.5H2z"
            ),
            "lara-croft-gol" to glyph(
                "LaraCroftGol",
                "M12,2c2.6,3.4 4,5 4,7.5a4,4 0 0,1 -8,0C8,7 9.4,5.4 12,2z" +
                    "M7.5,10.5h9v2h-9zM11,13h2v9h-2z"
            ),
            "lara-croft-too" to glyph(
                "LaraCroftToo",
                "M12,3a3,3 0 1,0 0,6a3,3 0 1,0 0,-6zM7,10h10v2H7zM11,12h2v9h-2z"
            ),
            // --- strategy / misc -------------------------------------------------
            "company-of-heroes" to glyph(
                "CompanyOfHeroes",
                "M12,3l8,3v6c0,5 -4,8 -8,9 -4,-1 -8,-4 -8,-9V6z"
            ),
            "railroads" to glyph(
                "Railroads",
                "M3,17h18v3H3zM5,9h10v8H5zM15,6h4v11h-4zM7,5h3v4H7zM8,19a2,2 0 1,0 0,4a2,2 0 1,0 0,-4z" +
                    "M16,19a2,2 0 1,0 0,4a2,2 0 1,0 0,-4z"
            )
        )
    }

    /** Null means "no mark yet" — the caller draws the monogram instead. */
    fun forTitle(id: String): ImageVector? = byId[id]

    private fun glyph(name: String, pathData: String): ImageVector {
        val nodes = PathParser().parsePathString(pathData).toNodes()
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = nodes,
            fill = SolidColor(Color.Black)
        ).build()
    }
}
