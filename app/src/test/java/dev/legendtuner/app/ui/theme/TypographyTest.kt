package dev.legendtuner.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the M3 type scale: every role must keep the spec size/line height, and
 * no role may declare a line height shorter than its font size (which is what
 * clipped displayLarge at 64/56).
 */
class TypographyTest {

    private val expected = listOf(
        Triple("displayLarge", 57f, 64f),
        Triple("displayMedium", 45f, 52f),
        Triple("displaySmall", 36f, 44f),
        Triple("headlineLarge", 32f, 40f),
        Triple("headlineMedium", 28f, 36f),
        Triple("headlineSmall", 24f, 32f),
        Triple("titleLarge", 22f, 28f),
        Triple("titleMedium", 16f, 24f),
        Triple("titleSmall", 14f, 20f),
        Triple("bodyLarge", 16f, 24f),
        Triple("bodyMedium", 14f, 20f),
        Triple("bodySmall", 12f, 16f),
        Triple("labelLarge", 14f, 20f),
        Triple("labelMedium", 12f, 16f),
        Triple("labelSmall", 11f, 16f)
    )

    private fun roles(typography: Typography): Map<String, TextStyle> = mapOf(
        "displayLarge" to typography.displayLarge,
        "displayMedium" to typography.displayMedium,
        "displaySmall" to typography.displaySmall,
        "headlineLarge" to typography.headlineLarge,
        "headlineMedium" to typography.headlineMedium,
        "headlineSmall" to typography.headlineSmall,
        "titleLarge" to typography.titleLarge,
        "titleMedium" to typography.titleMedium,
        "titleSmall" to typography.titleSmall,
        "bodyLarge" to typography.bodyLarge,
        "bodyMedium" to typography.bodyMedium,
        "bodySmall" to typography.bodySmall,
        "labelLarge" to typography.labelLarge,
        "labelMedium" to typography.labelMedium,
        "labelSmall" to typography.labelSmall
    )

    @Test
    fun `matches the material 3 spec sizes and line heights`() {
        val actual = roles(LegendTypography)
        expected.forEach { (name, size, lineHeight) ->
            val style = actual.getValue(name)
            assertEquals("$name fontSize", size, style.fontSize.value, 0.01f)
            assertEquals("$name lineHeight", lineHeight, style.lineHeight.value, 0.01f)
        }
    }

    @Test
    fun `no line height is shorter than its font size`() {
        roles(LegendTypography).forEach { (name, style) ->
            assertTrue(
                "$name has lineHeight ${style.lineHeight.value} < fontSize ${style.fontSize.value}",
                style.lineHeight.value >= style.fontSize.value
            )
        }
    }

    @Test
    fun `display and headline roles keep the condensed display face`() {
        val actual = roles(LegendTypography)
        listOf(
            "displayLarge", "displayMedium", "displaySmall",
            "headlineLarge", "headlineMedium", "headlineSmall"
        ).forEach { name ->
            assertEquals("$name family", BarlowCondensed, actual.getValue(name).fontFamily)
        }
        listOf("bodyLarge", "bodyMedium", "bodySmall", "labelLarge", "labelMedium", "labelSmall")
            .forEach { name ->
                assertEquals("$name family", BodyFamily, actual.getValue(name).fontFamily)
            }
    }
}
