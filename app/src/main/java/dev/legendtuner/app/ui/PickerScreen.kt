package dev.legendtuner.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.legendtuner.app.AppState
import dev.legendtuner.app.TitleStatus
import dev.legendtuner.app.data.FeralTitle
import dev.legendtuner.app.ui.theme.Amber
import dev.legendtuner.app.ui.theme.Dim
import dev.legendtuner.app.ui.theme.Ink
import dev.legendtuner.app.ui.theme.Lime
import dev.legendtuner.app.ui.theme.Muted

@Composable
fun PickerScreen(
    state: AppState,
    wide: Boolean,
    onOpenTitle: (FeralTitle) -> Unit,
    onOpenMissing: (FeralTitle) -> Unit,
    onOpenFile: () -> Unit,
    onOpenAccess: () -> Unit,
    onRefresh: () -> Unit
) {
    val installed = state.titleStatuses.filter { it.installed }
    // Compact cards need more horizontal room; a phone reads better as one full-width row.
    val columns = if (wide) 3 else 1

    Column(
        Modifier
            .fillMaxSize()
            .testTag("picker")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (wide) 28.dp else 18.dp, vertical = 20.dp)
    ) {
        // At font_scale 2.0 on a phone the status and Access chips take their intrinsic width
        // first and the weighted title column is left about one character, so "CONFIG TUNER"
        // rendered as CO/NF/IG/TU/NE/R (TICKET-0023). Stacking above LARGE_TEXT_FONT_SCALE gives the
        // title the full width and puts the chips underneath. Below that threshold the row is the
        // original weighted layout, unchanged, so the tablet at 1.0/1.3 does not move - a shared
        // two-up helper would have dropped the title's weight and shifted the right-aligned chips.
        if (LocalDensity.current.fontScale >= LARGE_TEXT_FONT_SCALE) {
            Column(Modifier.fillMaxWidth()) {
                PickerHeaderTitle(Modifier)
                Spacer(Modifier.height(10.dp))
                PickerAccessActions(state, onOpenAccess)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                PickerHeaderTitle(Modifier.weight(1f))
                PickerAccessActions(state, onOpenAccess)
            }
        }

        Spacer(Modifier.height(26.dp))
        // Same failure as the title above at 2.0: the label, the count and the Refresh button in
        // one row rendered as "0" over "DETECTED TITLESinstalle / d". At large text the label takes
        // its own line and the count keeps the row with the button.
        val largeTextHeader = LocalDensity.current.fontScale >= LARGE_TEXT_FONT_SCALE
        if (largeTextHeader) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "DETECTED TITLES",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                    color = Muted
                )
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${installed.size} installed",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                        color = Dim,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.weight(1f))
                    GhostButton("Refresh", onRefresh)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "DETECTED TITLES",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                    color = Muted
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${installed.size} installed",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = Dim
                )
                Spacer(Modifier.width(10.dp))
                GhostButton("Refresh", onRefresh)
            }
        }
        Spacer(Modifier.height(12.dp))

        if (state.titleStatuses.isEmpty()) {
            Panel(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Lime, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Looking for installed Feral titles…", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        } else if (installed.isEmpty()) {
            Panel(Modifier.fillMaxWidth().testTag("empty-state")) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No supported titles found", style = MaterialTheme.typography.headlineSmall, color = Ink)
                    Text(
                        "Install a supported Feral game and launch it once, or open a preferences file you already have.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(4.dp))
                    GhostButton("Open a preferences file", onOpenFile, tag = "empty-open-file")
                }
            }
        } else {
            installed.chunked(columns).forEach { rowItems ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { status ->
                        TitleCard(status, Modifier.weight(1f)) { onOpenTitle(status.title) }
                    }
                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        val missing = state.titleStatuses.filter { !it.installed }
        if (missing.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                "ALSO SUPPORTED",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                color = Muted
            )
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    missing.forEachIndexed { index, status ->
                        // One accessibility stop per row, as on the title cards: the ListItem is
                        // layout + touch only, and the Box above it owns the name and the role.
                        // clearAndSetSemantics silences the monogram, the headline, the supporting
                        // line and the NOT INSTALLED pill so they stop being separate stops.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clearAndSetSemantics {
                                    // Title before status, per the reading order of the row.
                                    text = AnnotatedString("${status.title.label}, not installed")
                                    role = Role.Button
                                    this[SemanticsProperties.TestTag] = "missing-${status.title.id}"
                                    // No pointer clickable is dropped here, but the exported node
                                    // still needs ACTION_CLICK for TalkBack to activate the row.
                                    onClick { onOpenMissing(status.title); true }
                                }
                        ) {
                            ListItem(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMissing(status.title) },
                                leadingContent = {
                                    TitleBadge(
                                        title = status.title,
                                        size = 26.dp,
                                        glyphSize = 16.dp,
                                        fontSize = 10.sp,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        shape = MaterialTheme.shapes.extraSmall
                                    )
                                },
                                headlineContent = {
                                    Text(
                                        status.title.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                supportingContent = {
                                    // Secondary body copy, not a hairline: `outline` (#272D24) reads 1.37:1
                                    // on this card's surfaceContainerLow (#0C0F0B), far under the 4.5:1
                                    // WCAG 1.4.3 floor. onSurfaceVariant (#98A092) is the secondary text
                                    // token used elsewhere in the picker and measures 7.14:1 here.
                                    Text(
                                        "Not installed · tap to open a saved file",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingContent = { StatusChip("Not installed", lime = false) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                        }
                        if (index != missing.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 53.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Card(
            onClick = onOpenFile,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("open-file"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            MaterialTheme.shapes.extraSmall
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "Open a preferences file…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Local only · no network permission · every write is backed up and verified",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = Dim
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun TitleCard(status: TitleStatus, modifier: Modifier, onClick: () -> Unit) {
    val ready = status.readable
    val title = status.title
    val scheme = MaterialTheme.colorScheme
    val detail = when {
        title.titleCatalog != null -> "${title.titleCatalog.controls.size} controls"
        title.legacyGuided -> "Guided + raw XML"
        else -> "Raw XML"
    }

    // One TalkBack stop per card: the Card keeps the surface, the border and the ripple; the Box
    // above it owns the semantics. A description on the Card's own modifier is not enough - the
    // badge, the status pill, the title, the supporting line and the chevron each exported their
    // own node (measured: 5 stops per card, status spoken before the title, and the description
    // overrode the visible pill so an installed title was indistinguishable by name).
    // clearAndSetSemantics on a *parent* node silences all of them, and the name reads
    // title-then-status so the announcement matches the card's reading order.
    Box(
        modifier
            .heightIn(min = 64.dp)
            .clearAndSetSemantics {
                text = AnnotatedString(
                    buildString {
                        append(title.label)
                        append(", detected, ")
                        append(if (ready) "ready" else "installed, setup needed")
                        append(", ")
                        append(detail)
                    }
                )
                role = Role.Button
                this[SemanticsProperties.TestTag] = "title-${title.id}"
                // The card is activated by this node under TalkBack, so it must carry ACTION_CLICK.
                onClick { onClick(); true }
            }
    ) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLow),
            border = BorderStroke(
                1.dp,
                if (ready) scheme.primary.copy(alpha = 0.38f) else scheme.outlineVariant
            )
        ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TitleBadge(
                title = title,
                size = 38.dp,
                glyphSize = 24.dp,
                fontSize = 15.sp,
                tint = if (ready) scheme.primary else scheme.onSurfaceVariant,
                borderColor = if (ready) scheme.primary else scheme.outlineVariant,
                shape = MaterialTheme.shapes.small
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(if (ready) "Ready" else "Installed", lime = ready)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        detail,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                        color = scheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text("›", color = scheme.outline, fontSize = 17.sp)
        }
        }
    }
}

@Composable
fun GenericDashboardScreen(
    state: AppState,
    wide: Boolean,
    onEdit: () -> Unit,
    onRaw: () -> Unit,
    onBackups: () -> Unit,
    onOpenAccess: () -> Unit,
    onChooseGame: () -> Unit
) {
    val config = state.config ?: return
    val doc = config.document
    val catalog = state.activeTitle?.titleCatalog
    val version = doc.value(state.activeTitle?.registryRoot?.dropLast(1) ?: emptyList(), "GameVersionString")?.text
        ?: doc.value(state.activeTitle?.registryRoot?.dropLast(1) ?: emptyList(), "GameInstallVersionString")?.text
        ?: state.activeLabel
    val values = doc.allValues().size

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (wide) 26.dp else 18.dp)
    ) {
        PageHeader(
            crumb = "Config Tuner / ${state.activeLabel}",
            title = state.activeLabel,
            subtitle = config.file.displayPath,
            mode = state.accessMode,
            onSettings = onOpenAccess,
            actions = { StatusChip("Registry file") }
        )
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Text("GAME", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp), color = Lime)
                        Spacer(Modifier.height(8.dp))
                        Text(version, style = MaterialTheme.typography.headlineMedium, color = Ink, maxLines = 2)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "$values values · ${formatSize(config.file.size)} · ${config.file.volumeLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (catalog != null) {
                                "${catalog.controls.size} settings are editable with plain-language controls. Raw XML stays available for anything the catalogue does not cover."
                            } else {
                                "The guided editor for this title is not built yet. Browse the whole registry in Raw XML; writes are backed up and verified like GRID Legends."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                            color = Muted
                        )
                    }
                }
                // Three tiles in one row is fine at normal text, but at font_scale 2.0
                // the row is narrower than "Backups"/"snapshots" and both break
                // mid-word. Stack them instead of shrinking the type (A11Y-FS-4).
                BoxWithConstraints {
                    val stacked = maxWidth < 520.dp || LocalDensity.current.fontScale >= 1.7f
                    if (stacked) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (catalog != null) {
                                ActionTile("Edit settings", "${catalog.controls.size} controls", LegendIcons.Tune, Modifier.fillMaxWidth(), onEdit)
                            }
                            ActionTile("Raw XML", "$values values", LegendIcons.Code, Modifier.fillMaxWidth(), onRaw)
                            ActionTile("Backups", "${state.backups.size} snapshots", LegendIcons.Backups, Modifier.fillMaxWidth(), onBackups)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (catalog != null) {
                                ActionTile("Edit settings", "${catalog.controls.size} controls", LegendIcons.Tune, Modifier.weight(1f), onEdit)
                            }
                            ActionTile("Raw XML", "$values values", LegendIcons.Code, Modifier.weight(1f), onRaw)
                            ActionTile("Backups", "${state.backups.size} snapshots", LegendIcons.Backups, Modifier.weight(1f), onBackups)
                        }
                    }
                }
            }
            Column(Modifier.weight(0.75f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("FILE", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp), color = Dim)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            config.file.displayPath,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 13.sp),
                            color = Muted
                        )
                    }
                }
                GhostButton("Choose another game", onChooseGame, Modifier.fillMaxWidth())
            }
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            color = dev.legendtuner.app.ui.theme.AmberWash,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Amber.copy(alpha = 0.18f))
        ) {
            Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                androidx.compose.material3.Icon(
                    LegendIcons.Warning, null, tint = Amber, modifier = Modifier.size(15.dp)
                )
                Text(
                    "Close the game before saving. ${state.activeLabel} can rewrite this file when it exits, which may undo your changes.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 14.sp),
                    color = Color(0xFFC7B99F)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

/**
 * A title's mark: the stylised [TitleIcons] glyph when one exists, otherwise the monogram.
 *
 * The glyph is decorative — contentDescription is null on purpose, because the surrounding row
 * already exports exactly one named stop (the a11y contract from 365394d). Adding a second
 * label here would make TalkBack announce the badge separately from the row it belongs to.
 */
@Composable
private fun TitleBadge(
    title: FeralTitle,
    size: Dp,
    glyphSize: Dp,
    fontSize: TextUnit,
    tint: Color,
    borderColor: Color,
    shape: Shape
) {
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        val art = TitleIcons.forTitle(title.id)
        if (art != null) {
            Icon(art, contentDescription = null, tint = tint, modifier = Modifier.size(glyphSize))
        } else {
            Text(
                title.monogram,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = fontSize),
                color = tint
            )
        }
    }
}

/** Title block of the picker header; the caller decides whether it takes a weighted share. */
@Composable
private fun PickerHeaderTitle(modifier: Modifier) {
    Column(modifier) {
        Text(
            "CONFIG TUNER",
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp, letterSpacing = 0.5.sp),
            color = Ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Feral runtime settings · read, verify, write",
            style = MaterialTheme.typography.bodySmall,
            color = Muted
        )
    }
}

/** Access status chip and its button, kept as one unit so stacking cannot separate them. */
@Composable
private fun PickerAccessActions(state: AppState, onOpenAccess: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusChip(
            state.accessMode?.label ?: "No access",
            lime = state.accessMode != null
        )
        GhostButton("Access", onOpenAccess)
    }
}
