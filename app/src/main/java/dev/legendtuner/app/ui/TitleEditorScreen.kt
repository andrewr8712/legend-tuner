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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import dev.legendtuner.app.AppState
import dev.legendtuner.app.data.Control
import dev.legendtuner.app.data.ControlKind
import dev.legendtuner.app.data.TitleCatalog
import dev.legendtuner.app.data.TitleCatalogEngine
import dev.legendtuner.app.ui.theme.Amber
import dev.legendtuner.app.ui.theme.BgElevated
import dev.legendtuner.app.ui.theme.Dim
import dev.legendtuner.app.ui.theme.Ink
import dev.legendtuner.app.ui.theme.Lime
import dev.legendtuner.app.ui.theme.Line
import dev.legendtuner.app.ui.theme.LineSoft
import dev.legendtuner.app.ui.theme.Muted
import dev.legendtuner.app.ui.theme.Surface
import dev.legendtuner.app.ui.theme.SurfaceHigh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleEditorScreen(
    state: AppState,
    catalog: TitleCatalog,
    root: List<String>,
    activeFamilyId: String?,
    dockedInspector: Boolean,
    twoColumns: Boolean,
    onSelect: (String?) -> Unit,
    onUpdate: (Control, String) -> Unit,
    onSelectFamily: (String) -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onOpenAccess: () -> Unit
) {
    val config = state.config ?: return
    val doc = config.document
    val activeCatalog = catalog.withFamily(catalog.family(activeFamilyId))
    val selected = state.selectedSettingKey?.let(activeCatalog::find)

    Column(
        Modifier
            .fillMaxSize()
            .testTag("editor")
            .padding(horizontal = if (twoColumns) 24.dp else 16.dp)
    ) {
        PageHeader(
            crumb = "Config Tuner / ${state.activeLabel}",
            title = "Settings",
            subtitle = "Editing the values ${state.activeLabel} loads on next launch",
            mode = state.accessMode,
            onSettings = onOpenAccess,
            actions = {
                if (state.dirty) {
                    Text(
                        "UNSAVED",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = Amber,
                        modifier = Modifier
                            .border(1.dp, Amber.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                    GhostButton("Discard", onDiscard, tag = "discard")
                }
                LegendButton(
                    text = if (state.saving) "Saving…" else "Save changes",
                    onClick = onSave,
                    tag = "save",
                    enabled = !state.saving && !state.restoring && !state.connecting && state.dirty
                )
            }
        )
        Spacer(Modifier.height(12.dp))

        if (catalog.families.size > 1) {
            val active = catalog.family(activeFamilyId)
            val selectedIndex = catalog.families.indexOfFirst { it.id == active?.id }.coerceAtLeast(0)
            FamilyTabs(
                labels = catalog.families.map { it.label },
                selectedIndex = selectedIndex,
                onSelect = { index -> onSelectFamily(catalog.families[index].id) }
            )
            Spacer(Modifier.height(12.dp))
            if (catalog.familySelector == null) {
                Text(
                    "The active in-game profile is not exposed for this title; these tabs edit the stored preset blocks.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber
                )
                Spacer(Modifier.height(10.dp))
            }
        } else {
            Spacer(Modifier.height(2.dp))
        }

        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            ) {
                if (twoColumns) {
                    val half = (catalog.groups.size + 1) / 2
                    Row(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            catalog.groups.take(half).forEach { group ->
                                GroupCard(group, activeCatalog, doc, root, state.revision, onSelect)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            catalog.groups.drop(half).forEach { group ->
                                GroupCard(group, activeCatalog, doc, root, state.revision, onSelect)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        catalog.groups.forEach { group ->
                            GroupCard(group, activeCatalog, doc, root, state.revision, onSelect)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (state.dirty) "UNSAVED CHANGES" else "ALL CHANGES SAVED",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = if (state.dirty) Amber else Dim
                    )
                    Text(
                        "BACKUP BEFORE EVERY WRITE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = Dim
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            if (dockedInspector) {
                ControlInspector(
                    control = selected,
                    catalog = activeCatalog,
                    doc = doc,
                    root = root,
                    revision = state.revision,
                    onUpdate = onUpdate,
                    onClose = { onSelect(null) },
                    modifier = Modifier.width(356.dp).fillMaxHeight()
                )
            }
        }
    }

    val sheetControl = selected
    if (!dockedInspector && sheetControl != null) {
        // Mirrors the access sheet in AccessScreens.kt: default drag handle,
        // controlled state, safeDrawing insets and a 48dp labelled close button.
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        val dismiss: () -> Unit = {
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                if (!sheetState.isVisible) onSelect(null)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { onSelect(null) },
            sheetState = sheetState,
            containerColor = Surface,
            contentColor = Ink,
            contentWindowInsets = {
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            }
        ) {
            // The sheet body is sized by its content and 0.92 of the space the sheet is
            // given is a MAXIMUM, never a fixed size: a two-option control gets a short
            // sheet with no dead band, while a long option list clamps here and scrolls
            // inside the inspector's own scroll container.
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                val capHeight = if (maxHeight.value.isFinite()) {
                    maxHeight * 0.92f
                } else {
                    // Defensive: BoxWithConstraints should always be bounded inside the
                    // sheet. Fall back to the window height rather than no cap at all.
                    with(LocalConfiguration.current) { screenHeightDp.dp * 0.92f }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        // 0.92 is the ceiling for the body, not its size.
                        .heightIn(max = capHeight)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "SETTING DETAILS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                            color = Lime
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = dismiss, modifier = Modifier.size(48.dp)) {
                            Icon(
                                LegendIcons.Close,
                                contentDescription = "Close setting details",
                                tint = Muted
                            )
                        }
                    }
                    CappedToContentHeight {
                        ControlInspector(
                            control = sheetControl,
                            catalog = activeCatalog,
                            doc = doc,
                            root = root,
                            revision = state.revision,
                            onUpdate = onUpdate,
                            onClose = dismiss,
                            modifier = Modifier.fillMaxWidth(),
                            embedded = true,
                            showInlineClose = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gives [content] the height it needs and never more.
 *
 * The embedded [ControlInspector] wraps its body in `Column(fillMaxSize())` around a
 * `weight(1f)` scroll viewport, so it takes whatever height it is measured with: placed
 * directly in the sheet with `weight(1f)` it swallowed the whole 0.92 cap even for a
 * two-option control, leaving the option list stranded in a full-height viewport. Asking
 * the child for its max intrinsic height first tells us what it actually contains
 * (`verticalScroll` forwards intrinsics to its content), and the real measure call then
 * bounds the child to exactly that — so the inner scroll viewport is content-sized, needs
 * no scrolling, and only starts scrolling once the sheet's cap is reached.
 *
 * The intrinsic pass is a second measurement of this small subtree on layout; it is
 * bounded by the option count (≤ a couple of dozen rows), not by content length.
 */
@Composable
internal fun CappedToContentHeight(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val child = measurables.first()
        val wanted = child.maxIntrinsicHeight(constraints.maxWidth)
        val height = wanted.coerceIn(0, constraints.maxHeight)
        val placeable = child.measure(
            Constraints(
                minWidth = constraints.minWidth,
                maxWidth = constraints.maxWidth,
                minHeight = 0,
                maxHeight = height
            )
        )
        layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }
}

@Composable
private fun GroupCard(
    group: String,
    catalog: TitleCatalog,
    doc: dev.legendtuner.app.data.ConfigDocument,
    root: List<String>,
    revision: Int,
    onSelect: (String) -> Unit
) {
    val controls = catalog.controlsFor(group)
    Panel(Modifier.fillMaxWidth()) {
        // At font_scale 2.0 the heading and its count no longer fit one line: both keep
        // their intrinsic width, the spacer collapses to zero and they draw over each
        // other ("IMAGE QUALITYSETTING / S"). Large text stacks them instead of
        // shrinking the labels, and normal text keeps the single row.
        BoxWithConstraints {
            val stacked = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.7f
            val heading = @Composable {
                Text(
                    group.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                    color = Muted
                )
            }
            val count = @Composable {
                Text(
                    "${controls.size} SETTINGS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = Dim
                )
            }
            if (stacked) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    heading()
                    count()
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    heading()
                    Spacer(Modifier.weight(1f))
                    count()
                }
            }
        }
        DividerLine()
        controls.forEachIndexed { index, control ->
            val exists = remember(doc, root, catalog, control, revision) {
                if (control.kind == ControlKind.RESOLUTION) {
                    TitleCatalogEngine.resolutionToken(doc, root, catalog, control) != null
                } else {
                    TitleCatalogEngine.value(doc, root, catalog, control) != null
                }
            }
            val value = remember(doc, root, catalog, control, revision) {
                TitleCatalogEngine.display(doc, root, catalog, control)
            }
            ControlRow(
                control = control,
                value = value,
                hasKey = exists,
                onClick = { onSelect(control.key) }
            )
            if (index != controls.lastIndex) DividerLine(Modifier.padding(start = 15.dp))
        }
    }
}

@Composable
private fun ControlRow(
    control: Control,
    value: String,
    hasKey: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (hasKey) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(control.label, style = MaterialTheme.typography.bodyMedium, color = if (hasKey) Ink else Dim)
                if (control.note != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Amber))
                }
            }
            if (!hasKey) {
                Text(
                    "Not stored in this file",
                    style = MaterialTheme.typography.labelSmall,
                    color = Dim
                )
            }
        }
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = if (hasKey) Muted else Dim
        )
        if (hasKey) {
            Spacer(Modifier.width(6.dp))
            Text("›", color = Dim, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ControlInspector(
    control: Control?,
    catalog: TitleCatalog,
    doc: dev.legendtuner.app.data.ConfigDocument,
    root: List<String>,
    revision: Int,
    onUpdate: (Control, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** Drawn directly inside a modal sheet: no panel chrome, no second scrim edge. */
    embedded: Boolean = false,
    /** The sheet chrome owns its own 48dp close button; the docked panel does not. */
    showInlineClose: Boolean = true
) {
    Surface(
        modifier = modifier,
        color = if (embedded) Color.Transparent else BgElevated,
        shape = if (embedded) RectangleShape else MaterialTheme.shapes.large,
        border = if (embedded) null else BorderStroke(1.dp, Line)
    ) {
        if (control == null) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "SELECT A SETTING",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = Dim
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Tap any row to see what it changes, what each option costs, and to write it.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = Muted
                )
            }
            return@Surface
        }

        // The XML document is edited in place, so its identity is stable across edits.
        val current = remember(doc, root, catalog, control, revision) {
            if (control.kind == ControlKind.RESOLUTION) {
                TitleCatalogEngine.resolutionToken(doc, root, catalog, control)
            } else {
                TitleCatalogEngine.token(doc, root, catalog, control)
            }
        }
        val raw = remember(doc, root, catalog, control, revision) {
            TitleCatalogEngine.value(doc, root, catalog, control)?.text?.trim()
        }
        val exists = if (control.kind == ControlKind.RESOLUTION) current != null else raw != null
        val effectiveCurrent = control.effectiveToken(current)
        val ladder = control.triple && exists && current == null

        // The stored key/value block is the tail of the panel. If it rides inside the
        // scrolling body it ends up sheared at the fold at large font scales (2.0),
        // which reads as truncated text. In the docked panel it is pinned below the
        // scroll viewport instead, so it is always rendered whole; the options above
        // keep the full remaining height and stay scrollable.
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 18.dp,
                        top = 18.dp,
                        end = 18.dp,
                        bottom = if (embedded) 18.dp else 0.dp
                    )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${control.group.uppercase()} · ${stateCased(control.kind)}",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = Lime
                    )
                    Spacer(Modifier.weight(1f))
                    if (showInlineClose) {
                        // The icon's own contentDescription does not reach the node TalkBack
                        // focuses in the docked panel: the exported clickable View carries no
                        // text and no content-desc and has a zero-bounds Button child, so it
                        // announces "double-tap to activate" only (measured on API 37). The
                        // button publishes the name and role on its own node instead, and
                        // re-publishes the click action because clearAndSetSemantics drops the
                        // merged clickable's semantics. Taps still go through IconButton's
                        // clickable, so closing behaviour is unchanged.
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(48.dp)
                                .clearAndSetSemantics {
                                    contentDescription = "Close setting details"
                                    role = Role.Button
                                    onClick {
                                        onClose()
                                        true
                                    }
                                }
                        ) {
                            Icon(LegendIcons.Close, contentDescription = null, tint = Dim)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(control.label, style = MaterialTheme.typography.headlineMedium, color = Ink)
                Spacer(Modifier.height(8.dp))
                Text(
                    control.description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = Muted
                )
                Spacer(Modifier.height(16.dp))

                if (!exists) {
                    Notice(
                        "This title does not store a value for this setting on this device. Config Tuner will not create one."
                    )
                } else if (ladder) {
                    Text(
                        raw ?: "—",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                    Spacer(Modifier.height(10.dp))
                    Notice(
                        "This key stores three different values — a preset ladder, not one number. Editing it here would corrupt the ladder, so it stays read-only."
                    )
                } else {
                    when (control.kind) {
                        ControlKind.STEPPER -> Stepper(control, current, onUpdate)
                        ControlKind.READONLY -> Text(
                            current ?: "—",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                        else -> {
                            // A stored token outside the menu options leaves every row
                            // unselected, which reads as a broken control. Say what the
                            // file holds first; the row is read-only by construction
                            // (no onClick, no selectable) so it can never write.
                            val offList = if (exists) offListCurrent(control, current) else null
                            if (offList != null) {
                                Text(
                                    "Current: $offList — not one of the game's menu options. " +
                                        "Nothing is written until you choose one.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = Amber,
                                    modifier = Modifier.testTag("off-list-current")
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                            control.choices.forEach { choice ->
                                ChoiceRow(
                                    label = choice.label,
                                    selected = choice.token.equals(effectiveCurrent, ignoreCase = true),
                                    onClick = { onUpdate(control, choice.token) }
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }

                control.note?.let { note ->
                    Spacer(Modifier.height(12.dp))
                    Notice(note)
                }

                if (embedded) {
                    // Inside the compact sheet the whole panel is one scroll surface,
                    // so the block keeps its place at the end of the body.
                    StoredFootprint(
                        control = control,
                        catalog = catalog,
                        current = current,
                        exists = exists,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                } else {
                    // Breathing room so the last option row can be scrolled clear of
                    // the pinned footer rather than hugging it at the fold.
                    Spacer(Modifier.height(18.dp))
                }
            }

            if (!embedded) {
                DividerLine()
                StoredFootprint(
                    control = control,
                    catalog = catalog,
                    current = current,
                    exists = exists,
                    modifier = Modifier.padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = 12.dp,
                        bottom = 12.dp
                    )
                )
            }
        }
    }
}

/**
 * The read-only "what the file actually holds" tail: the registry key and its stored
 * token. Rendered whole — never split across a scroll fold.
 */
@Composable
private fun StoredFootprint(
    control: Control,
    catalog: TitleCatalog,
    current: String?,
    exists: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            "Stored key: ${
                if (control.kind == ControlKind.RESOLUTION) "${control.widthKey} / ${control.heightKey}"
                else catalog.keyFor(control)
            }",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.2.sp
            ),
            color = Dim
        )
        if (exists) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Stored value: ${current ?: "—"}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = Dim
            )
        }
    }
}

private fun stateCased(kind: ControlKind): String = when (kind) {
    ControlKind.TOGGLE -> "TOGGLE"
    ControlKind.CHOICE -> "OPTIONS"
    ControlKind.STEPPER -> "VALUE"
    ControlKind.RESOLUTION -> "RESOLUTION"
    ControlKind.READONLY -> "READ ONLY"
}

/** Widest the peer-view tab strip is allowed to get before it stops reading as one control. */
private val TabStripMaxWidth = 600.dp

/**
 * Column width at which the equal-width strip stops filling and takes [TabStripMaxWidth].
 * 840dp is the large-window breakpoint: below it the column is a compact/medium pane, where
 * a full-width strip is the right affordance.
 */
private val TabStripBoundMinWidth = 840.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FamilyTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    // At font_scale 2.0 an equal-width tab is narrower than "Performance cache", and the
    // single-line ellipsis hid the preset name the tab exists to show. Large text gets a
    // two-line label and the intrinsic-width scrolling row, so the full name is always
    // readable; normal text keeps the equal-width peer-view switcher unchanged.
    val largeText = LocalDensity.current.fontScale >= 1.7f
    // Selection is expressed through the scheme, not a hand-mixed lime border:
    // the label takes onSecondaryContainer and the 3dp indicator secondaryContainer
    // (the M3 tab indicator token set), over the surface container used by the screen.
    val indicator: @Composable TabIndicatorScope.() -> Unit = {
        TabRowDefaults.SecondaryIndicator(
            Modifier.tabIndicatorOffset(selectedIndex),
            color = scheme.secondaryContainer
        )
    }
    val tabs: @Composable () -> Unit = {
        labels.forEachIndexed { index, label ->
            Tab(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("family-tab-$index"),
                selectedContentColor = scheme.onSecondaryContainer,
                unselectedContentColor = scheme.onSurfaceVariant,
                text = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = if (largeText) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
    val divider: @Composable () -> Unit = { HorizontalDivider(color = scheme.outlineVariant) }

    // Equal-width primary tabs read as a peer-view switcher while there are few
    // families; beyond three they need their intrinsic width, or a 400dp phone
    // clips every label, so switch to the scrolling variant.
    if (labels.size <= 3 && !largeText) {
        // A strip that fills an expanded window gives each family ~450dp, which reads as
        // three buttons rather than a peer-view switcher. Past the column width at which
        // the equal-width row would itself exceed the bound, keep the M3 bounded-content
        // width and centre the strip; narrower columns (tablet portrait, a 600dp window)
        // still fill, which is what a small window needs.
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val bounded = maxWidth >= TabStripBoundMinWidth
            PrimaryTabRow(
                selectedTabIndex = selectedIndex,
                modifier = if (bounded) Modifier.widthIn(max = TabStripMaxWidth) else Modifier,
                containerColor = scheme.surface,
                contentColor = scheme.onSurfaceVariant,
                indicator = indicator,
                divider = divider,
                tabs = tabs
            )
        }
    } else {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedIndex,
            containerColor = scheme.surface,
            contentColor = scheme.onSurfaceVariant,
            edgePadding = 16.dp,
            indicator = indicator,
            divider = divider,
            tabs = tabs
        )
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    // One accessibility node per row, carrying the label *and* the selection state.
    // Modifier.selectable on the Surface exports the radio state but leaves the label in a
    // child text node (measured on API 37: focusable, checkable, text=""), so the row takes
    // its own semantics and the Surface stays the visual container. clearAndSetSemantics
    // replaces the clickable node's semantics, so the activation action is re-published.
    Box(
        Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                text = AnnotatedString(label)
                this.selected = selected
                role = Role.RadioButton
                onClick { onClick(); true }
            }
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = if (selected) Lime.copy(alpha = 0.06f) else Color.Transparent,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, if (selected) Lime.copy(alpha = 0.35f) else LineSoft)
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .border(1.dp, if (selected) Lime else Line, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) Box(Modifier.size(6.dp).clip(CircleShape).background(Lime))
                }
                Spacer(Modifier.width(10.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium, color = if (selected) Ink else Muted)
            }
        }
    }
}

@Composable
private fun Stepper(control: Control, current: String?, onUpdate: (Control, String) -> Unit) {
    val value = current?.trim()?.toIntOrNull() ?: control.min
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GhostButton("−", onClick = { onUpdate(control, (value - 1).coerceAtLeast(control.min).toString()) })
        Text(
            "$value${control.suffix}",
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.width(90.dp)
        )
        GhostButton("+", onClick = { onUpdate(control, (value + 1).coerceAtMost(control.max).toString()) })
    }
}

@Composable
private fun Notice(text: String) {
    Surface(
        color = SurfaceHigh,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Amber.copy(alpha = 0.18f))
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 14.sp),
            color = Color(0xFFC7B99F),
            modifier = Modifier.padding(11.dp)
        )
    }
}
