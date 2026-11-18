package dev.legendtuner.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Full M3 dark scheme. The tonal surface roles matter as much as the brand
 * colours: Material components (NavigationBar indicators, tabs, sheets, dialogs,
 * menu surfaces) read `surfaceContainer*`, `secondaryContainer` and
 * `inverseSurface` directly. When those are unset the scheme falls back to the
 * Material baseline containers, which is why every component here previously had
 * to paint its own background colour instead of being themed.
 */
private val LegendColors = darkColorScheme(
    primary = Lime,
    onPrimary = Color(0xFF11150B),
    primaryContainer = Color(0xFF242B20),
    onPrimaryContainer = Lime,
    inversePrimary = Color(0xFF3B4A16),
    secondary = LimeDim,
    onSecondary = Color(0xFF11150B),
    secondaryContainer = Color(0xFF2A3224),
    onSecondaryContainer = Lime,
    tertiary = Amber,
    onTertiary = Color(0xFF1A1205),
    tertiaryContainer = Color(0xFF33260F),
    onTertiaryContainer = Amber,
    background = Bg,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = Muted,
    surfaceTint = Lime,
    inverseSurface = Ink,
    inverseOnSurface = Color(0xFF11150B),
    error = Red,
    onError = Color(0xFF1A0908),
    errorContainer = Color(0xFF3A1512),
    onErrorContainer = Color(0xFFFFD9D6),
    outline = Line,
    outlineVariant = LineSoft,
    scrim = Color(0xFF000000),
    surfaceBright = SurfaceHighest,
    surfaceDim = Bg,
    surfaceContainerLowest = Bg,
    surfaceContainerLow = BgElevated,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest
)

@Composable
fun LegendTunerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LegendColors,
        typography = LegendTypography,
        shapes = LegendShapes,
        content = content
    )
}
