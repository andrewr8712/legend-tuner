package dev.legendtuner.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/**
 * Guards the M3 dark scheme and shape scale as a *contract*, not a list of literals.
 *
 * The failure this locks down: leaving `surfaceContainer*`, `secondaryContainer` or
 * `inverseSurface` unset makes Material components silently fall back to the stock
 * Material baseline containers, so every component has to paint its own background
 * again. Asserting "differs from `darkColorScheme()` defaults" fails loudly if a role
 * is dropped, and still passes when a designer retunes the brand palette.
 *
 * `LegendColors` is a file-private top-level val in Theme.kt and this branch owns only
 * test sources, so the scheme is read reflectively from the generated `ThemeKt` holder.
 * The lookup is by type, not by name, so renaming the val keeps this test working.
 */
class SchemeTest {

    private val scheme: ColorScheme = themeScheme()
    private val baseline: ColorScheme = darkColorScheme()

    private fun hex(color: Color): String = "#%08X".format(color.toArgb())

    private fun contrast(foreground: Color, background: Color): Float {
        val a = foreground.luminance()
        val b = background.luminance()
        return (max(a, b) + 0.05f) / (min(a, b) + 0.05f)
    }

    @Test
    fun `tonal surface roles leave the material baseline`() {
        val roles = mapOf(
            "surfaceContainerLowest" to (scheme.surfaceContainerLowest to baseline.surfaceContainerLowest),
            "surfaceContainerLow" to (scheme.surfaceContainerLow to baseline.surfaceContainerLow),
            "surfaceContainer" to (scheme.surfaceContainer to baseline.surfaceContainer),
            "surfaceContainerHigh" to (scheme.surfaceContainerHigh to baseline.surfaceContainerHigh),
            "surfaceContainerHighest" to (scheme.surfaceContainerHighest to baseline.surfaceContainerHighest),
            "surfaceBright" to (scheme.surfaceBright to baseline.surfaceBright),
            "surfaceDim" to (scheme.surfaceDim to baseline.surfaceDim),
            "secondaryContainer" to (scheme.secondaryContainer to baseline.secondaryContainer),
            "primaryContainer" to (scheme.primaryContainer to baseline.primaryContainer),
            "tertiaryContainer" to (scheme.tertiaryContainer to baseline.tertiaryContainer),
            "inverseSurface" to (scheme.inverseSurface to baseline.inverseSurface),
            "inversePrimary" to (scheme.inversePrimary to baseline.inversePrimary)
        )

        roles.forEach { (name, pair) ->
            val (actual, fallback) = pair
            assertNotEquals(
                "$name still equals the Material baseline ${hex(fallback)}; " +
                    "Material components will paint the stock container instead of the brand one",
                hex(fallback),
                hex(actual)
            )
        }
    }

    @Test
    fun `the surface container ladder is ordered and distinct`() {
        val ladder = listOf(
            "surfaceContainerLowest" to scheme.surfaceContainerLowest,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest
        )

        ladder.zipWithNext().forEach { (low, high) ->
            assertNotEquals(
                "${high.first} and ${low.first} are the same tone (${hex(low.second)})",
                hex(low.second),
                hex(high.second)
            )
            assertTrue(
                "${high.first} (${hex(high.second)}) must be lighter than " +
                    "${low.first} (${hex(low.second)}) in a dark scheme",
                high.second.luminance() > low.second.luminance()
            )
        }
    }

    @Test
    fun `on colours carry at least 4_5 to 1 contrast against their containers`() {
        val pairs = listOf(
            Triple("onPrimary", scheme.onPrimary, scheme.primary),
            Triple("onPrimary/primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer),
            Triple("onSecondary", scheme.onSecondary, scheme.secondary),
            Triple("onSecondary/secondaryContainer", scheme.onSecondaryContainer, scheme.secondaryContainer),
            Triple("onTertiary", scheme.onTertiary, scheme.tertiary),
            Triple("onTertiary/tertiaryContainer", scheme.onTertiaryContainer, scheme.tertiaryContainer),
            Triple("onSurface", scheme.onSurface, scheme.surface),
            Triple("onBackground", scheme.onBackground, scheme.background),
            Triple("onSurfaceVariant", scheme.onSurfaceVariant, scheme.surfaceVariant),
            Triple("onError", scheme.onError, scheme.error),
            Triple("inverseOnSurface", scheme.inverseOnSurface, scheme.inverseSurface)
        )

        pairs.forEach { (name, foreground, background) ->
            val ratio = contrast(foreground, background)
            assertTrue(
                "$name (${hex(foreground)}) on (${hex(background)}) is %.2f:1, below the 4.5:1 text minimum"
                    .format(ratio),
                ratio >= 4.5f
            )
        }
    }

    /**
     * WCAG 2.1 SC 1.4.11 (non-text contrast): the outline tones carry the entire
     * "this is a control" signal for unfilled buttons — a `GhostButton` fill is
     * 1.05:1 against its container — so they must clear 3:1 on every surface tier
     * a control can sit on. Locks the regression that shipped #272D24/#20251F at
     * 1.30:1 and 1.18:1.
     */
    @Test
    fun `non-text boundary roles clear the 3 to 1 floor on every surface tier`() {
        val tiers = listOf(
            "surfaceContainerLowest" to scheme.surfaceContainerLowest,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest,
            "background" to scheme.background,
            "surface" to scheme.surface
        )
        val roles = listOf("outline" to scheme.outline, "outlineVariant" to scheme.outlineVariant)

        roles.forEach { (role, color) ->
            tiers.forEach { (tierName, tier) ->
                val ratio = contrast(color, tier)
                assertTrue(
                    "$role (${hex(color)}) on $tierName (${hex(tier)}) is %.2f:1, below the 3:1 "
                        .format(ratio) + "non-text minimum — a border or divider at this tone is not a visible boundary",
                    ratio >= 3.0f
                )
            }
        }
    }

    /** The two boundary tones must stay distinguishable so a divider never reads as a control outline. */
    @Test
    fun `outline is the stronger of the two boundary tones`() {
        assertTrue(
            "outline (${hex(scheme.outline)}) must be lighter than outlineVariant (${hex(scheme.outlineVariant)})",
            scheme.outline.luminance() > scheme.outlineVariant.luminance()
        )
    }

    /**
     * WCAG 2.2 SC 1.4.3 (contrast, minimum): [Dim] carries active small information —
     * footer helpers, stored-key lines, group counts, "Not stored in this file" — so it
     * is normal text and needs 4.5:1 on every tier it can sit on. It shipped at #5E675D,
     * which measured 3.13:1 on surface and 3.40:1 on background at 11-13sp.
     *
     * Disabled labels are exempt and use [DimOff], which is deliberately still dark:
     * sharing one tone between "quiet" and "off" is what hid the failure.
     */
    @Test
    fun `quiet metadata tone clears the 4_5 to 1 text floor on every surface tier`() {
        val tiers = listOf(
            "background" to scheme.background,
            "surface" to scheme.surface,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest
        )

        tiers.forEach { (tierName, tier) ->
            val ratio = contrast(Dim, tier)
            assertTrue(
                "Dim (${hex(Dim)}) on $tierName (${hex(tier)}) is %.2f:1, below the 4.5:1 text minimum"
                    .format(ratio),
                ratio >= 4.5f
            )
        }
    }

    /** [Dim] is the quiet *active* tone and must stay legible above the disabled tone. */
    @Test
    fun `dim is lighter than the disabled tone`() {
        assertTrue(
            "Dim (${hex(Dim)}) must be lighter than DimOff (${hex(DimOff)})",
            Dim.luminance() > DimOff.luminance()
        )
    }

    @Test
    fun `shape scale exposes five roles in ascending corner order`() {
        val density = Density(1f)
        val probe = Size(200f, 200f)

        val radii = listOf(
            "extraSmall" to LegendShapes.extraSmall,
            "small" to LegendShapes.small,
            "medium" to LegendShapes.medium,
            "large" to LegendShapes.large,
            "extraLarge" to LegendShapes.extraLarge
        ).map { (name, shape) -> name to cornerRadius(name, shape, probe, density) }

        radii.forEach { (name, radius) ->
            assertTrue("$name must have a positive corner radius, was ${radius}px", radius > 0f)
        }
        radii.zipWithNext().forEach { (smaller, larger) ->
            assertTrue(
                "${larger.first} (${larger.second}px) must be a larger corner than " +
                    "${smaller.first} (${smaller.second}px)",
                larger.second > smaller.second
            )
        }
    }

    @Test
    fun `shape roles are symmetric rounded corners`() {
        val density = Density(1f)
        val probe = Size(200f, 200f)

        listOf(LegendShapes.extraSmall, LegendShapes.small, LegendShapes.medium, LegendShapes.large, LegendShapes.extraLarge)
            .forEach { shape ->
                val rounded = shape as? RoundedCornerShape
                    ?: throw AssertionError("shape scale must use RoundedCornerShape, was ${shape::class.java.name}")
                val topStart = rounded.topStart.toPx(probe, density)
                assertEquals("topEnd must match topStart", topStart, rounded.topEnd.toPx(probe, density), 0.01f)
                assertEquals("bottomEnd must match topStart", topStart, rounded.bottomEnd.toPx(probe, density), 0.01f)
                assertEquals("bottomStart must match topStart", topStart, rounded.bottomStart.toPx(probe, density), 0.01f)
            }
    }

    private fun cornerRadius(name: String, shape: Shape, probe: Size, density: Density): Float {
        val rounded = shape as? RoundedCornerShape
            ?: throw AssertionError("$name must be a RoundedCornerShape, was ${shape::class.java.name}")
        return rounded.topStart.toPx(probe, density)
    }

    private companion object {
        /**
         * `LegendColors` is `private` at file scope in Theme.kt; a test in the same package
         * still cannot see it, so read the generated static holder. Selecting by type keeps
         * this working if the val is renamed.
         */
        fun themeScheme(): ColorScheme {
            val holder = Class.forName("dev.legendtuner.app.ui.theme.ThemeKt")
            val field = holder.declaredFields.firstOrNull {
                ColorScheme::class.java.isAssignableFrom(it.type)
            } ?: throw AssertionError(
                "ThemeKt exposes no ColorScheme field; the theme no longer builds one static dark scheme"
            )
            field.isAccessible = true
            return field.get(null) as ColorScheme
        }
    }
}
