package dev.legendtuner.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Stylised per-title marks for the picker rows.
 *
 * Original geometric silhouettes, not the publishers' key art: Feral's cover art is copyrighted
 * and does not belong in an unofficial fan tool. Drawing a mark per title costs no assets, stays
 * sharp at any size, and inherits the theme tint the same way [LegendIcons] does.
 *
 * The set was redrawn by an image-generation model against the constraints in
 * `company/tickets/` (single colour, legible at 26 dp, no trademarks); the paths below are those
 * deliverables, unmodified.
 *
 * **Every path carries cut-outs and therefore needs [PathFillType.EvenOdd].** Compose defaults to
 * NonZero, under which the shield loses its chevron and the flag loses its chequers — both
 * collapse into plain blobs. This was verified by rendering the same path both ways; the SVGs all
 * declare `fill-rule="evenodd"`, so the flag here is not cosmetic.
 *
 * A title without an entry falls back to its monogram, so adding a title never renders blank.
 */
object TitleIcons {

    private val byId: Map<String, ImageVector> by lazy {
        mapOf(
            "alien-isolation" to glyph(
                "AlienIsolation",
                "M2.5 14.5L6 11.6L9 11.4L11 6L15.3 2.3L18.5 3L14.7 6.1L13.1 10.4 L16.3 6.8L20.7 5.7L22 7.5L17.8 9.1L15.6 12.2L19.2 10.7L22 11.4 L22 13.5L19.2 13.3L14.9 16L13.2 18.5L9.5 20.1L6.2 21.2L3.8 18.4 L8.6 16.6L8.4 14.3L6.8 14.2L4 16.5Z"
            ),
            "company-of-heroes" to glyph(
                "CompanyOfHeroes",
                "M12 2.5L21 6V12.3C21 17 17.2 20 12 22C6.8 20 3 17 3 12.3V6Z M6.8 11.4L12 8L17.2 11.4V14.5L12 11.2L6.8 14.5Z"
            ),
            "empire-total-war" to glyph(
                "EmpireTotalWar",
                "M2 15.7H18.8L22 13.8L20.2 18.4L17.8 20.5H5.7L3.2 18.5Z M4.9 8.1L8.1 7.1Q9.5 10.1 8.6 13.6H3.7Q4.9 11.1 4.9 8.1Z M10.2 5L14.1 3.8Q16 8.5 14.8 13.6H10.3Q11.5 9.4 10.2 5Z M16.7 7.7L19.3 6.9Q20.6 9.2 20.3 12.3L18.3 13.6H16.7Q17.4 10.5 16.7 7.7Z"
            ),
            "grid-autosport" to glyph(
                "GridAutosport",
                "M2 17A10 10 0 0 1 22 17H19.5A7.5 7.5 0 0 0 4.5 17Z M9 16.7A2.4 2.4 0 0 1 11.6 14.3L17 10.6L13.5 16.7 A2.3 2.3 0 0 1 9 16.7Z"
            ),
            "grid-legends" to glyph(
                "GridLegends",
                "M3 3H5.5V4.1C10 1.3 15.6 6.5 21 3.5V14 C15.6 17 10 11.8 5.5 14.6V21.5H3Z M7.4 5.4H10.4V8.4H7.4Z M10.4 8.4L13.4 8.9V11.9L10.4 11.4Z M13.4 5.9L16.4 6.4V9.4L13.4 8.9Z M16.4 9.4L19.4 8.8V11.8L16.4 12.4Z"
            ),
            "hitman-absolution" to glyph(
                "HitmanAbsolution",
                "M3.5 3.5H10V6H6V10H3.5Z M14 3.5H20.5V10H18V6H14Z M3.5 14H6V18H10V20.5H3.5Z M18 14H20.5V20.5H14V18H18Z M12 10.3A1.7 1.7 0 1 1 12 13.7A1.7 1.7 0 1 1 12 10.3Z"
            ),
            "hitman-blood-money" to glyph(
                "HitmanBloodMoney",
                "M3 4H5.6V20H3Z M7.7 4H9.2V20H7.7Z M11.2 4H14.7V20H11.2Z M16.7 4H18.3V20H16.7Z M20.1 4H22V20H20.1Z"
            ),
            "lara-croft-gol" to glyph(
                "LaraCroftGol",
                "M7 10C7 7.4 9.8 6.9 9.6 4.1C11.1 4.7 12 5.9 12.2 7.1 C13.8 5.7 14.2 3.9 13.7 2C17.5 4.3 19.1 7.2 18 10.1 C17.5 11.5 16.2 12.4 14.7 12.4H10.1C8.4 12.4 7 11.6 7 10Z M6.8 14.2H18L16.6 16.8H13.8V22H10.9V16.8H8.2Z"
            ),
            "lara-croft-too" to glyph(
                "LaraCroftToo",
                "M12 2.2C15.1 2.2 17.2 4.4 17.2 7.1C17.2 9 16.4 10.2 15 11.1 H19V14H13.5V22H10.5V14H5V11.1H9C7.6 10.2 6.8 9 6.8 7.1 C6.8 4.4 8.9 2.2 12 2.2Z M12 4.9C10.6 4.9 9.7 5.8 9.7 7.1C9.7 8.7 10.8 9.5 12 10.2 C13.2 9.5 14.3 8.7 14.3 7.1C14.3 5.8 13.4 4.9 12 4.9Z"
            ),
            "medieval-2-total-war" to glyph(
                "Medieval2TotalWar",
                "M3 5H7V8.5H10V5H14V8.5H17V5H21V12L19.5 13.5V20H14.6 V16.7A2.6 2.6 0 0 0 9.4 16.7V20H4.5V13.5L3 12Z"
            ),
            "napoleon" to glyph(
                "Napoleon",
                "M2 11L6.1 12.6L8.7 7.5Q12 4.1 15.3 7.5L17.9 12.6L22 11 L21.1 15.5Q20.8 18.4 12 19Q3.2 18.4 2.9 15.5Z M5.8 14.8Q12 16.5 18.2 14.8L17.8 16.3Q12 18 6.2 16.3Z"
            ),
            "railroads" to glyph(
                "Railroads",
                "M2 5H10V7.2H9.1V10H16V7.5L15.2 6.4V5.1H19.1V6.4L18.3 7.5V10H19.4 L21 11.6V14.3L22 16.5H19.4C19.6 18.7 18 20.6 15.8 20.6 C13.6 20.6 12 18.7 12.2 16.5H10.4C10.6 18.7 8.9 20.6 6.7 20.6 C4.5 20.6 2.8 18.7 3 16.5H2V13.8H3.1V7.2H2Z M5.1 7.5H7.1V10H5.1Z M6.7 15.4A1.5 1.5 0 1 1 6.7 18.4A1.5 1.5 0 1 1 6.7 15.4Z M15.8 15.4A1.5 1.5 0 1 1 15.8 18.4A1.5 1.5 0 1 1 15.8 15.4Z"
            ),
            "rome-alexander" to glyph(
                "RomeAlexander",
                "M3.7 13.1C3 7.3 7.5 2.9 13.1 2.8C16 2.7 18.8 3.8 20.5 5.5 L17.2 6C18.9 7.2 19.9 9 19.9 11.4L21.1 14.2L18.3 14.9L17.6 18.9 L14.3 21.1L11.5 17.8L6.4 18.7L5.2 14.1Z M6.4 12.5C7 8.5 10.2 5.9 14.7 6.1L13.7 7.7C10.8 7.4 8.5 9.4 7.8 12.1Z M13.3 11.1L18.2 10.6L18.1 12.1L14.2 13.2Z"
            ),
            "rome-barbarian-invasion" to glyph(
                "RomeBarbarianInvasion",
                "M3.2 19.9L12.7 9.8L11.5 8.3L10 8.8L8.4 7L12.5 3L14.3 4.6 C15.9 4.9 17.6 4.3 18.7 3C21.2 5.8 22 9 21.1 12.2 L19.9 14.4C18.4 12.5 16.7 11.9 14.9 11.9L5.6 22Z"
            ),
            "rome-total-war" to glyph(
                "RomeTotalWar",
                "M10.9 21.8C5.1 20.8 2.4 17.6 2.2 13L4.9 14.5 C3.5 13 3.2 10.6 3.6 8.1L6.1 10.1C5.5 8 6.3 5.7 8.3 3.5 C9.2 6.1 9.1 8 7.5 10.5L9.1 9.7C9.5 12.2 8.4 14.5 6.8 15.8 L9.2 15.2C9.1 17 8.8 17.8 8.1 18.5Q10 19.5 12 19.8 Q14 19.5 15.9 18.5C15.2 17.8 14.9 17 14.8 15.2L17.2 15.8 C15.6 14.5 14.5 12.2 14.9 9.7L16.5 10.5C14.9 8 14.8 6.1 15.7 3.5 C17.7 5.7 18.5 8 17.9 10.1L20.4 8.1C20.8 10.6 20.5 13 19.1 14.5 L21.8 13C21.6 17.6 18.9 20.8 13.1 21.8L12 21.1Z"
            ),
            "saints-row-3" to glyph(
                "SaintsRow3",
                "M2.5 7.3L7.6 10.7L12 4L16.4 10.7L21.5 7.3L19.7 15.7H4.3Z M4.8 18H19.2V20.5H4.8Z"
            ),
            "tomb-raider" to glyph(
                "TombRaider",
                "M9.4 4H14.6V7.6H17V11.2H19.3V14.8H21.6V20H2.4V14.8H4.7 V11.2H7V7.6H9.4Z M10.1 14.9H13.9V20H10.1Z"
            ),
            "tropico-3" to glyph(
                "Tropico3",
                "M7.2 21.5C7.4 16.5 8.8 12.5 11.2 9.1C8.1 8.6 5.3 9.6 2.3 12.2 C2.6 7.6 6.4 4.5 11.6 6.5C12.5 3.6 16.6 2.4 19.7 3.7 C17.2 4.8 15.6 6.3 15.2 7.6C19.3 7.6 21.6 10 21.8 13.6 C19.1 11.4 16.4 10.5 13.8 10.6C11.7 14.1 11 17.8 11 21.5Z"
            ),
            "xcom-2" to glyph(
                "Xcom2",
                "M2 13.2C2 11.5 4.3 10.5 6.2 10C6.9 6.4 9.1 4.8 12 4.8 C14.9 4.8 17.1 6.4 17.8 10C19.7 10.5 22 11.5 22 13.2 C22 16 17.9 18.2 12 18.2S2 16 2 13.2Z M8.2 9.7H15.8Q14.9 7 12 7Q9.1 7 8.2 9.7Z M5.5 13.2H8V15H5.5Z M10.75 13.2H13.25V15H10.75Z M16 13.2H18.5V15H16Z"
            ),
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
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(Color.Black)
        ).build()
    }
}
