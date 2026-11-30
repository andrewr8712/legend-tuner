package dev.legendtuner.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * App icon set — every glyph is local.
 *
 * `androidx.compose.material.icons` was deprecated with material3 1.4.0: Google stopped
 * publishing it and removed it from the Material 3 release, so using it means depending on
 * an unmaintained library — and, since 1.4.0, declaring that dependency by hand (see
 * `f93cf27`, which only did so to unblock the BOM bump).
 *
 * The glyphs below are **Material Symbols** (Outlined — the library's default style),
 * embedded as path data from the SVGs at `fonts.gstatic.com/icons`. Nothing here needs a
 * dependency beyond `compose-ui`, and `material-icons-extended` never enters the APK.
 *
 * Two coordinate systems live here on purpose: the older hand-drawn glyphs use a 24-unit
 * grid, while Material Symbols are authored on a 960-unit grid with y running from -960 to
 * 0. [symbol] applies that scale and offset, so every call site stays 24dp and unaware.
 */
object LegendIcons {
    // --- hand-drawn on a 24-unit grid -------------------------------------------
    val Dashboard: ImageVector = localIcon(
        "Dashboard",
        "M3,13h8V3H3v10zM3,21h8v-6H3v6zM13,21h8V11h-8v10zM13,3v6h8V3h-8z"
    )
    val Tune: ImageVector = localIcon(
        "Tune",
        "M3,17v2h6v-2H3zM3,5v2h10V5H3zM13,21v-2h8v-2h-8v-2h-2v6h2zM7,9v2H3v2h4v2h2V9H7zM21,13v-2H11v2h10zM15,9h2V7h4V5h-4V3h-2v6z"
    )
    val Backups: ImageVector = localIcon(
        "Backups",
        "M19,12v7H5v-7H3v7c0,1.1,0.9,2,2,2h14c1.1,0,2-0.9,2-2v-7h-2zM13,12V4h-2v8H8l4,4,4-4h-3z"
    )
    val Code: ImageVector = localIcon(
        "Code",
        "M9.4,16.6L4.8,12l4.6,-4.6L8,6l-6,6,6,6,1.4,-1.4zM14.6,16.6l4.6,-4.6,-4.6,-4.6L16,6l6,6,-6,6,-1.4,-1.4z"
    )
    val Download: ImageVector = localIcon(
        "Download",
        "M19,9h-4V3H9v6H5l7,7,7,-7zM5,18v2h14v-2H5z"
    )

    // --- Material Symbols (Outlined) --------------------------------------------
    val Settings: ImageVector = symbol("Settings", "m370-80-16-128q-13-5-24.5-12T307-235l-119 50L78-375l103-78q-1-7-1-13.5v-27q0-6.5 1-13.5L78-585l110-190 119 50q11-8 23-15t24-12l16-128h220l16 128q13 5 24.5 12t22.5 15l119-50 110 190-103 78q1 7 1 13.5v27q0 6.5-2 13.5l103 78-110 190-118-50q-11 8-23 15t-24 12L590-80H370Zm70-80h79l14-106q31-8 57.5-23.5T639-327l99 41 39-68-86-65q5-14 7-29.5t2-31.5q0-16-2-31.5t-7-29.5l86-65-39-68-99 42q-22-23-48.5-38.5T533-694l-13-106h-79l-14 106q-31 8-57.5 23.5T321-633l-99-41-39 68 86 64q-5 15-7 30t-2 32q0 16 2 31t7 30l-86 65 39 68 99-42q22 23 48.5 38.5T427-266l13 106Zm42-180q58 0 99-41t41-99q0-58-41-99t-99-41q-59 0-99.5 41T342-480q0 58 40.5 99t99.5 41Zm-2-140Z")
    val Warning: ImageVector = symbol("Warning", "m40-120 440-760 440 760H40Zm138-80h604L480-720 178-200Zm330.5-51.5Q520-263 520-280t-11.5-28.5Q497-320 480-320t-28.5 11.5Q440-297 440-280t11.5 28.5Q463-240 480-240t28.5-11.5ZM440-360h80v-200h-80v200Zm40-100Z")
    val MoreVert: ImageVector = symbol("MoreVert", "M480-160q-33 0-56.5-23.5T400-240q0-33 23.5-56.5T480-320q33 0 56.5 23.5T560-240q0 33-23.5 56.5T480-160Zm0-240q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-23.5 56.5T480-400Zm0-240q-33 0-56.5-23.5T400-720q0-33 23.5-56.5T480-800q33 0 56.5 23.5T560-720q0 33-23.5 56.5T480-640Z")
    val Delete: ImageVector = symbol("Delete", "M280-120q-33 0-56.5-23.5T200-200v-520h-40v-80h200v-40h240v40h200v80h-40v520q0 33-23.5 56.5T680-120H280Zm400-600H280v520h400v-520ZM360-280h80v-360h-80v360Zm160 0h80v-360h-80v360ZM280-720v520-520Z")

    /** "Restore backup" uses the circular refresh arrow. */
    val Restore: ImageVector = symbol("Restore", "M480-160q-134 0-227-93t-93-227q0-134 93-227t227-93q69 0 132 28.5T720-690v-110h80v280H520v-80h168q-32-56-87.5-88T480-720q-100 0-170 70t-70 170q0 100 70 170t170 70q77 0 139-44t87-116h84q-28 106-114 173t-196 67Z")

    val Close: ImageVector = symbol("Close", "m256-200-56-56 224-224-224-224 56-56 224 224 224-224 56 56-224 224 224 224-56 56-224-224-224 224Z")

    /** Chevron; mirrors in RTL, which the app supports (`supportsRtl="true"`). */
    val KeyboardArrowRight: ImageVector =
        symbol("KeyboardArrowRight", "M504-480 320-664l56-56 240 240-240 240-56-56 184-184Z", autoMirror = true)

    private fun localIcon(name: String, pathData: String): ImageVector {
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

    /**
     * A Material Symbols glyph: 960-unit grid, y in -960..0.
     *
     * The group transform is scale-then-translate, so `y * (24/960) + 24` maps the glyph's
     * -960..0 band onto 0..24 and `x * (24/960)` maps 0..960 onto 0..24.
     */
    private fun symbol(name: String, pathData: String, autoMirror: Boolean = false): ImageVector {
        val nodes = PathParser().parsePathString(pathData).toNodes()
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        ).addGroup(
            scaleX = 24f / 960f,
            scaleY = 24f / 960f,
            translationY = 24f
        ).addPath(
            pathData = nodes,
            fill = SolidColor(Color.Black)
        ).clearGroup().build()
    }
}
