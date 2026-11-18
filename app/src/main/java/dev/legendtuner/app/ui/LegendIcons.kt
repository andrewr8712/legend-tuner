package dev.legendtuner.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * App icon set.
 *
 * Anything that exists in `androidx.compose.material.icons` core is exposed from
 * there instead of a hand-copied path, so the glyph geometry and 24dp optical
 * size match Material 3. Only the four navigation glyphs and `Download` (absent
 * from the core set) are drawn locally; `material-icons-extended` stays out of
 * the APK.
 */
object LegendIcons {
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
    /** No core (non-extended) Download glyph exists, so this one stays local. */
    val Download: ImageVector = localIcon(
        "Download",
        "M19,9h-4V3H9v6H5l7,7,7,-7zM5,18v2h14v-2H5z"
    )

    val Settings: ImageVector = Icons.Filled.Settings
    val Warning: ImageVector = Icons.Filled.Warning
    val MoreVert: ImageVector = Icons.Filled.MoreVert
    val Delete: ImageVector = Icons.Filled.Delete

    /** "Restore backup" uses the core Refresh arrow (circular-arrow equivalent). */
    val Restore: ImageVector = Icons.Filled.Refresh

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
}
