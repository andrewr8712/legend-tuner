package dev.legendtuner.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import dev.legendtuner.app.AppState
import dev.legendtuner.app.access.GamePaths
import dev.legendtuner.app.ui.theme.Amber
import dev.legendtuner.app.ui.theme.AmberWash
import dev.legendtuner.app.ui.theme.Bg
import dev.legendtuner.app.ui.theme.BgElevated
import dev.legendtuner.app.ui.theme.Dim
import dev.legendtuner.app.ui.theme.Ink
import dev.legendtuner.app.ui.theme.Lime
import dev.legendtuner.app.ui.theme.Line
import dev.legendtuner.app.ui.theme.LineSoft
import dev.legendtuner.app.ui.theme.Muted
import dev.legendtuner.app.ui.theme.Surface
import dev.legendtuner.app.ui.theme.SurfaceHigh
import dev.legendtuner.app.ui.theme.SurfaceHighest

/**
 * Bottom clearance for the content of a scrollable column.
 *
 * At the maximum scroll offset the last row must sit a whole line above the
 * viewport fold. With the old 26dp tail, font_scale 2.0 left the tail row of
 * both the Setup column and the Access sheet body touching the fold, so its
 * last glyph row was sheared (A11Y-FS-2). One `bodySmall` line-height at the
 * current font scale is the floor: at 1.0 / 1.3 that is below 26dp, so the
 * value is unchanged there and only grows on large text scales.
 *
 * Both containers are already inside `WindowInsets.safeDrawing`, so the fold
 * itself is above the gesture bar — this is scroll-end clearance, not an inset.
 */
@Composable
private fun scrollTailClearance(): Dp {
    val line = with(LocalDensity.current) {
        MaterialTheme.typography.bodySmall.lineHeight.toDp()
    }
    return maxOf(26.dp, line)
}

@Composable
fun SetupScreen(
    state: AppState,
    wide: Boolean,
    onConnectRoot: () -> Unit,
    onConnectShizuku: () -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenShizuku: () -> Unit,
    onPickManual: () -> Unit,
    onConnectDirect: () -> Unit
) {
    val installed = state.titleStatuses
        .firstOrNull { it.title.id == state.activeTitle?.id }
        ?.installed
        ?: state.gameInstalled
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = if (wide) 52.dp else 22.dp,
                top = 26.dp,
                end = if (wide) 52.dp else 22.dp,
                bottom = scrollTailClearance()
            )
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    "CONFIG TUNER",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Ink
                )
                Text(
                    "FERAL CONFIG EDITOR",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = Lime
                )
            }
            StatusChip(if (installed) "Game installed" else "Game not detected", lime = installed)
        }
        Spacer(Modifier.height(30.dp))
        Text(
            "LET'S FIND\nYOUR CONFIG.",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = if (wide) 64.sp else 48.sp),
            color = Ink
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Config Tuner edits ${state.activeLabel}'s own preferences file. On Android 11 and newer, normal apps cannot read another app's Android/data folder, so choose a privileged or manual route.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 17.sp),
            color = Muted,
            modifier = Modifier.widthIn(max = 720.dp)
        )
        if (!installed) {
            Spacer(Modifier.height(10.dp))
            Text(
                "${state.activeLabel} is not installed on this device. Tap Manual file to open a preferences file from a backup or another device — edits save straight back to it.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 17.sp),
                color = Amber,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Surface(
            color = BgElevated,
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(1.dp, LineSoft),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "/Android/data/${state.activeTitle?.packageName ?: "…"}/files/feral_app_support/preferences",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                                        lineHeight = 13.sp
                ),
                color = Muted,
                modifier = Modifier.padding(12.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        // At font_scale 2.0 the two-column lane leaves each route card ~430 dp against
        // a doubled type ramp, which broke "Shizuku" inside the word (A11Y-FS-5). The
        // grid stacks on large text or a narrow window the same way the dashboard
        // tiles do (A11Y-FS-4); the type is never shrunk.
        BoxWithConstraints {
            val stacked = setupGridStacks(
                wide = wide,
                contentWidth = maxWidth,
                fontScale = LocalDensity.current.fontScale
            )
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RootCard(state, onConnectRoot)
                    ShizukuCard(state, onConnectShizuku, onRequestShizuku, onOpenShizuku)
                    ManualCard(onPickManual)
                    DirectCard(state, onConnectDirect)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RootCard(state, onConnectRoot)
                        ShizukuCard(state, onConnectShizuku, onRequestShizuku, onOpenShizuku)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ManualCard(onPickManual)
                        DirectCard(state, onConnectDirect)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Surface(
            color = AmberWash,
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.dp, Amber.copy(alpha = 0.17f))
        ) {
            Text(
                "Before you edit: fully close ${state.activeLabel}. The game rewrites preferences when it exits. If the game is installed on a microSD card, connect with Root or Shizuku so the app can scan every volume.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 14.sp),
                color = Color(0xFFC7B99F),
                modifier = Modifier.padding(13.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "NO INTERNET PERMISSION · NO ANALYTICS · UNOFFICIAL FAN TOOL",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = Dim
        )
        Spacer(Modifier.height(26.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessSheet(
    state: AppState,
    onDismiss: () -> Unit,
    onConnectRoot: () -> Unit,
    onConnectShizuku: () -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenShizuku: () -> Unit,
    onPickManual: () -> Unit,
    onConnectDirect: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface,
        contentColor = Ink,
        // Reserve the navigation bar / cutout at the sheet's bottom edge so the
        // scroll viewport never slides under the system bar.
        contentWindowInsets = {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        }
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    // Bound the sheet body so the scroll viewport has a finite
                    // height; without this the column measures to its full
                    // content height and the tail is clipped past the screen.
                    .fillMaxHeight(0.92f)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ACCESS & CONNECTION",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                        color = Lime
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = dismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close access options", tint = Muted)
                    }
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp)
                        .padding(bottom = scrollTailClearance())
                ) {
                    Spacer(Modifier.height(5.dp))
                    Text("Choose a route", style = MaterialTheme.typography.headlineLarge, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Changing access does not change your config. The next connection reloads from disk.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(16.dp))
                    RootCard(state, onConnectRoot)
                    Spacer(Modifier.height(10.dp))
                    ShizukuCard(state, onConnectShizuku, onRequestShizuku, onOpenShizuku)
                    Spacer(Modifier.height(10.dp))
                    ManualCard(onPickManual)
                    Spacer(Modifier.height(10.dp))
                    DirectCard(state, onConnectDirect)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "The app stores a local backup before every write. It has no network permission.",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
                        color = Dim
                    )
                }
            }
        }
    }
}

@Composable
private fun RootCard(state: AppState, onConnect: () -> Unit) {
    AccessCard(
        index = "01",
        title = "Root",
        subtitle = if (state.rootDetected) "su detected · authorize once" else "No su binary detected",
        status = if (state.rootDetected) "AVAILABLE" else "NOT DETECTED",
        statusLime = state.rootDetected,
        icon = "⌘",
        activate = onConnect,
        enabled = state.rootDetected && !state.connecting
    )
}

@Composable
private fun ShizukuCard(
    state: AppState,
    onConnect: () -> Unit,
    onRequest: () -> Unit,
    onOpenShizuku: () -> Unit
) {
    val status = when {
        !state.shizukuInstalled -> "NOT INSTALLED"
        !state.shizukuRunning -> "NOT RUNNING"
        !state.shizukuHasPermission -> "PERMISSION NEEDED"
        else -> "READY"
    }
    val subtitle = when {
        !state.shizukuInstalled -> "Install Shizuku to use the shell route"
        !state.shizukuRunning -> "Open Shizuku and start it with wireless debugging"
        !state.shizukuHasPermission -> "Grant Config Tuner access inside Shizuku"
        else -> "Binder running · shell UID 2000"
    }
    val onClick: () -> Unit = when {
        !state.shizukuInstalled -> onOpenShizuku
        !state.shizukuRunning -> onOpenShizuku
        !state.shizukuHasPermission -> onRequest
        else -> onConnect
    }
    AccessCard(
        index = "02",
        title = "Shizuku",
        subtitle = subtitle,
        status = status,
        statusLime = status == "READY",
        icon = "⌁",
        activate = onClick,
        enabled = !state.connecting
    )
}

@Composable
private fun ManualCard(onPick: () -> Unit) {
    AccessCard(
        index = "03",
        title = "Manual file",
        subtitle = "Pick a copy with the system picker; save writes back",
        status = "ALWAYS AVAILABLE",
        statusLime = false,
        icon = "▤",
        activate = onPick,
        enabled = true
    )
}

@Composable
private fun DirectCard(state: AppState, onConnect: () -> Unit) {
    val legacy = android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.Q
    val available = state.directAvailable || legacy
    AccessCard(
        index = "04",
        title = "Direct file access",
        subtitle = when {
            state.directAvailable -> "The file is visible to the app"
            legacy -> "Legacy storage route for Android 10 and older"
            else -> "Blocked by Android 11+ scoped storage"
        },
        status = if (state.directAvailable) "AVAILABLE" else if (legacy) "LEGACY" else "UNAVAILABLE",
        statusLime = state.directAvailable,
        icon = "↗",
        activate = onConnect,
        enabled = available
    )
}

@Composable
private fun AccessCard(
    index: String,
    title: String,
    subtitle: String,
    status: String,
    statusLime: Boolean,
    icon: String,
    activate: () -> Unit,
    enabled: Boolean
) {
    val shape = RoundedCornerShape(14.dp)
    // One accessibility stop per card: the glyph, the two-digit ordinal, the
    // sub-line and the chevron are decorative, so the whole card node is cleared
    // and re-published as a single button carrying route name + status.
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = activate)
            .clearAndSetSemantics {
                contentDescription = "$title, ${status.lowercase()}"
                role = Role.Button
                if (enabled) {
                    // clearAndSetSemantics drops the clickable action, so re-publish it.
                    onClick {
                        activate()
                        true
                    }
                } else {
                    disabled()
                }
            },
        color = if (enabled) BgElevated else Surface,
        shape = shape,
        border = BorderStroke(1.dp, if (enabled) Line else LineSoft)
    ) {
        BoxWithConstraints {
            // At font_scale 2.0 a card that keeps the status line beside the label
            // leaves the label column too narrow and breaks route names inside the
            // word (A11Y-FS-5). Under these widths the status moves below the label;
            // the card is unchanged at 1.0 / 1.3 or on a wide column.
            val stacked = accessCardStacks(
                cardWidth = maxWidth,
                fontScale = LocalDensity.current.fontScale
            )
            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (enabled) SurfaceHighest else SurfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(icon, color = if (enabled) Lime else Dim, fontSize = 18.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(index, style = MaterialTheme.typography.labelSmall, color = Dim)
                        Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) Ink else Muted)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Dim)
                    if (stacked) {
                        Spacer(Modifier.height(6.dp))
                        StatusLine(status, statusLime)
                    }
                }
                if (stacked) {
                    Text("›", color = if (enabled) Lime else Dim, fontSize = 19.sp)
                } else {
                    Column(horizontalAlignment = Alignment.End) {
                        StatusLine(status, statusLime)
                        Spacer(Modifier.height(7.dp))
                        Text("›", color = if (enabled) Lime else Dim, fontSize = 19.sp)
                    }
                }
            }
        }
    }
}

/** The dot + uppercase state word shown on every route card. */
@Composable
private fun StatusLine(status: String, statusLime: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (statusLime) Lime else Dim)
        )
        Text(
            status,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
            color = if (statusLime) Lime else Dim
        )
    }
}
