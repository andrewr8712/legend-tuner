package dev.legendtuner.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.legendtuner.app.access.AccessMode
import dev.legendtuner.app.data.SettingDef
import dev.legendtuner.app.data.SettingScope
import dev.legendtuner.app.data.SettingType
import dev.legendtuner.app.ui.theme.Amber
import dev.legendtuner.app.ui.theme.Bg
import dev.legendtuner.app.ui.theme.Dim
import dev.legendtuner.app.ui.theme.Ink
import dev.legendtuner.app.ui.theme.Lime
import dev.legendtuner.app.ui.theme.Line
import dev.legendtuner.app.ui.theme.LineSoft
import dev.legendtuner.app.ui.theme.Muted
import dev.legendtuner.app.ui.theme.SurfaceHigh

enum class AppDestination(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", LegendIcons.Dashboard),
    EDITOR("Graphics", LegendIcons.Tune),
    BACKUPS("Backups", LegendIcons.Backups),
    RAW("Raw XML", LegendIcons.Code)
}

@Composable
fun LegendBackground(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0D09), Bg, Color(0xFF050705))
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Lime.copy(alpha = 0.065f), Color.Transparent),
                    center = Offset(size.width * 0.42f, -size.height * 0.18f),
                    radius = size.width * 0.62f
                )
            )
            val step = 44.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.016f), Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.016f), Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
        }
        content()
    }
}

@Composable
fun NavRail(
    selected: AppDestination,
    mode: AccessMode?,
    monogram: String,
    destinations: List<AppDestination>,
    onMonogramClick: () -> Unit,
    onSelect: (AppDestination) -> Unit,
    editorLabel: String = "Graphics",
    modifier: Modifier = Modifier
) {
    val colors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val labels = destinations.map { if (it == AppDestination.EDITOR) editorLabel else it.label }
    val itemStyle = MaterialTheme.typography.labelMedium
    val status = mode?.label?.uppercase() ?: "SETUP"
    val statusStyle = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val horizontalPadding = 8.dp
    val textWidth = with(density) {
        val statusPx = textMeasurer.measure(status, statusStyle, softWrap = false, maxLines = 1).size.width
        val itemsPx = labels.maxOfOrNull { label ->
            textMeasurer.measure(label, itemStyle, softWrap = false, maxLines = 1).size.width
        } ?: 0
        (maxOf(statusPx, itemsPx) + 2 * horizontalPadding.roundToPx()).toDp()
    }

    BoxWithConstraints(modifier.fillMaxHeight()) {
        // Keep the Material rail's 80dp baseline, but supply an explicit width for
        // scaled text. Cap growth on narrow windows so the screen keeps most of its width.
        val minRailWidth = 80.dp
        val maxRailWidth = maxOf(minRailWidth, maxWidth / 3).coerceAtMost(maxWidth)
        val railWidth = maxOf(minRailWidth, textWidth).coerceAtMost(maxRailWidth)
        val labelWidth = with(density) {
            (railWidth.roundToPx() - 2 * horizontalPadding.roundToPx()).coerceAtLeast(0).toDp()
        }
        val labelModifier = Modifier.padding(horizontal = horizontalPadding)
            .widthIn(max = labelWidth)
        NavigationRail(
            modifier = Modifier.width(railWidth).fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            // The shell already applies chromeInsets() to the whole window.
            windowInsets = WindowInsets(0, 0, 0, 0),
            header = {
                Box(
                    Modifier
                        .padding(top = 8.dp, bottom = 4.dp)
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onMonogramClick)
                        .semantics {
                            contentDescription = "Choose another game"
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        monogram,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        ) {
            destinations.forEachIndexed { index, destination ->
                val active = destination == selected
                NavigationRailItem(
                    modifier = Modifier.fillMaxWidth(),
                    selected = active,
                    onClick = { onSelect(destination) },
                    icon = {
                        // The item label carries the name for accessibility.
                        Icon(destination.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    },
                    label = {
                        Text(
                            labels[index],
                            modifier = labelModifier,
                            style = itemStyle,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = colors
                )
            }
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (mode != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                )
                Text(
                    status,
                    style = statusStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = labelModifier
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
    }
}

/**
 * Container height of the Material3 [NavigationBar] used by [CompactNav].
 * App.kt offsets the snackbar by this so the two cannot drift apart again.
 */
val CompactNavHeight: Dp = 80.dp

@Composable
fun CompactNav(
    selected: AppDestination,
    destinations: List<AppDestination>,
    onSelect: (AppDestination) -> Unit,
    editorLabel: String = "Graphics",
    modifier: Modifier = Modifier
) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    // NavigationBar is 80dp tall with a 32dp indicator and labelMedium labels.
    NavigationBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        destinations.forEach { destination ->
            val label = if (destination == AppDestination.EDITOR) editorLabel else destination.label
            NavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = {
                    Icon(destination.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                },
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = colors
            )
        }
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        color = color,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun PageHeader(
    crumb: String,
    title: String,
    subtitle: String? = null,
    mode: AccessMode?,
    onSettings: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(Modifier.fillMaxWidth()) {
        // The crumb takes the weight, not the gap after it: unweighted, it was
        // measured first and claimed its full intrinsic width, so the mode chip
        // and the Access button were left with the crumbs (46px for the whole
        // "Access" label at font scale 2.0). Weighted, the trailing controls
        // measure at their natural size and the crumb wraps inside what is
        // left. heightIn, not height: a fixed 30dp row cannot grow with the
        // scaled label.
        Row(
            Modifier.fillMaxWidth().heightIn(min = 30.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                crumb.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = Dim,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            if (mode != null) {
                ModeChip(mode)
                Spacer(Modifier.width(8.dp))
            }
            Surface(
                onClick = onSettings,
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(LegendIcons.Settings, null, tint = Muted, modifier = Modifier.size(16.dp))
                    Text(
                        "Access",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineLarge, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                actions()
            }
        }
    }
}

@Composable
fun ModeChip(mode: AccessMode) {
    Row(
        Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(Lime.copy(alpha = 0.07f))
            .border(1.dp, Lime.copy(alpha = 0.28f), MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(Lime))
        Text(
            mode.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = Lime,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun StatusChip(text: String, lime: Boolean = true) {
    Row(
        Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(if (lime) Lime.copy(alpha = 0.07f) else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                1.dp,
                if (lime) Lime.copy(alpha = 0.26f) else MaterialTheme.colorScheme.outline,
                MaterialTheme.shapes.extraSmall
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (lime) Box(Modifier.size(4.dp).clip(CircleShape).background(Lime))
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
            color = if (lime) Lime else Muted
        )
    }
}

@Composable
fun LegendButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        color = if (enabled) Lime else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (icon != null) Icon(icon, null, tint = Color(0xFF11150B), modifier = Modifier.size(15.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Color(0xFF11150B) else Dim
            )
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) Icon(icon, null, tint = if (enabled) Muted else Dim, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = if (enabled) Muted else Dim)
        }
    }
}

@Composable
fun DividerLine(modifier: Modifier = Modifier, color: Color = LineSoft) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun SectionTitle(text: String, trailing: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
            color = Muted
        )
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp), color = Dim)
        }
    }
}

@Composable
fun SettingRow(
    def: SettingDef,
    rawValue: Int?,
    capped: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            // M3 list-item minimum height; the row still grows with text scaling.
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(def.label, style = MaterialTheme.typography.bodyMedium, color = Ink)
                if (capped) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Amber))
                }
            }
            if (def.scope != SettingScope.PRESET) {
                Text(
                    if (def.scope == SettingScope.SETUP) "Setup · live" else "Live setting",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                    color = Dim
                )
            }
        }
        Text(
            def.displayValue(rawValue),
            style = MaterialTheme.typography.labelLarge,
            color = if (def.type == SettingType.LEVEL && (rawValue ?: 0) >= 2) Lime else Muted
        )
        Spacer(Modifier.width(7.dp))
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun PerformanceBars(cost: Int, max: Int = 5) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(max) { index ->
            Box(
                Modifier
                    .width(23.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (index < cost) Lime else MaterialTheme.colorScheme.surfaceContainerHighest)
            )
        }
    }
}

fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024f)
    else -> "$bytes B"
}

fun formatRefresh(hz: Int): String = if (hz > 0) "$hz Hz" else "—"
