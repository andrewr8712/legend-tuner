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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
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
import dev.legendtuner.app.ui.theme.DimOff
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

/**
 * One screen-reader stop for a clickable surface whose content is only text.
 *
 * M3 `Surface(onClick = …)` / `NavigationRailItem` publish a Button/Tab role but no
 * `mergeDescendants`, so every child `Text` is exported as its own accessibility node:
 * TalkBack reads a nameless clickable container and then the label a second time.
 * `clearAndSetSemantics` folds the label into the clickable node and drops the children,
 * which also drops the semantics the component set for itself — so the click action and
 * the disabled state are republished here.
 */
fun Modifier.buttonSemantics(
    label: String,
    enabled: Boolean = true,
    tag: String? = null,
    onClick: () -> Unit
): Modifier = clearAndSetSemantics {
    text = AnnotatedString(label)
    role = Role.Button
    if (!enabled) disabled()
    // A Modifier.testTag() on the caller's chain is dropped from the exported node when
    // the same node clears semantics (measured: onNodeWithTag finds nothing), so tests
    // that drive these buttons hand the tag in explicitly and it is set here.
    if (tag != null) this[SemanticsProperties.TestTag] = tag
    onClick { onClick(); true }
}

/**
 * Destination variant of [buttonSemantics]: a navigation destination has to announce that
 * it is the current one. `Role.Tab` is the role that the platform maps `selected` onto
 * (`isSelected`); a Button role would drop it.
 */
fun Modifier.destinationSemantics(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
): Modifier = clearAndSetSemantics {
    text = AnnotatedString(label)
    role = Role.Tab
    this.selected = selected
    onClick { onClick(); true }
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
    // NavigationRail's own container is 80dp wide and applies the 56x32dp
    // active indicator itself; the monogram header and the access-mode dot are
    // app-specific content slots.
    Box(modifier.fillMaxHeight()) {
        NavigationRail(
            modifier = Modifier.fillMaxHeight(),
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
                        // The monogram glyph itself is not a name: clear the child Text
                        // out of the accessibility tree so this is one "Choose another
                        // game, button" stop rather than a container plus a letter.
                        .clearAndSetSemantics {
                            contentDescription = "Choose another game"
                            role = Role.Button
                            onClick { onMonogramClick(); true }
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
            destinations.forEach { destination ->
                val active = destination == selected
                val label = if (destination == AppDestination.EDITOR) editorLabel else destination.label
                NavigationRailItem(
                    selected = active,
                    onClick = { onSelect(destination) },
                    // One stop named after the visible label, plus "selected" on the
                    // current destination. Without this the item exports a nameless
                    // clickable node and the label as a second stop.
                    modifier = Modifier.destinationSemantics(label, active) { onSelect(destination) },
                    icon = {
                        // The item label carries the name for accessibility.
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
                    mode?.label?.uppercase() ?: "SETUP",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    // The rail is intrinsically sized, so the status must not be
                    // capped to a fixed dp: a 64dp cap could not hold "MANUAL"
                    // at all (61dp at font scale 1.3, ~120dp at 2.0) and Compose
                    // hard-broke the word into MAN/UAL. Left uncapped, the status
                    // measures its own line, the rail grows to match, and words
                    // wrap only at the space.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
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
                modifier = Modifier.destinationSemantics(label, destination == selected) {
                    onSelect(destination)
                },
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
                modifier = Modifier.buttonSemantics("Access", onClick = onSettings),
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
        // At font_scale 2.0 the actions row steals the width the subtitle needs, and the
        // one-line ellipsis turns "Editing the values GRID Autosport loads on next launch"
        // into "Editing the values GRID Autosport loads on …". Large text puts the actions
        // under the title block and lets the subtitle run to two lines; normal text keeps
        // the side-by-side header unchanged.
        BoxWithConstraints {
            val stacked = maxWidth < 520.dp || LocalDensity.current.fontScale >= 1.7f
            val heading = @Composable {
                Column(Modifier.fillMaxWidth()) {
                    Text(title, style = MaterialTheme.typography.headlineLarge, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                            maxLines = if (stacked) 3 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (stacked) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    heading()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        actions()
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) { heading() }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        actions()
                    }
                }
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
    icon: ImageVector? = null,
    tag: String? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.buttonSemantics(text, enabled, tag, onClick),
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
                color = if (enabled) Color(0xFF11150B) else DimOff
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
    enabled: Boolean = true,
    tag: String? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.buttonSemantics(text, enabled, tag, onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) Icon(icon, null, tint = if (enabled) Muted else DimOff, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = if (enabled) Muted else DimOff)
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
    val value = def.displayValue(rawValue)
    // The row's second line is visible text, so it belongs in the spoken label too.
    val scopeHint = when (def.scope) {
        SettingScope.PRESET -> null
        SettingScope.SETUP -> "Setup · live"
        else -> "Live setting"
    }
    Row(
        Modifier
            .fillMaxWidth()
            // M3 list-item minimum height; the row still grows with text scaling.
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            // One screen-reader stop per row: the container carries the label, the current
            // value and the button role, instead of exposing the three sibling Texts (label,
            // value, decorative ›) as separate stops. clearAndSetSemantics drops the children
            // from the semantics tree, so the click action has to be republished here.
            .clearAndSetSemantics {
                text = AnnotatedString(listOfNotNull(def.label, scopeHint, value).joinToString(", "))
                role = Role.Button
                if (capped) stateDescription = "Above the device cap"
                onClick { onClick(); true }
            }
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
