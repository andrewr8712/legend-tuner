package dev.legendtuner.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.legendtuner.app.AppViewModel
import dev.legendtuner.app.data.SettingGroup
import dev.legendtuner.app.data.SettingsCatalog
import dev.legendtuner.app.ui.theme.Ink
import dev.legendtuner.app.ui.theme.Lime
import dev.legendtuner.app.ui.theme.Muted
import dev.legendtuner.app.ui.theme.Red
import dev.legendtuner.app.ui.theme.SurfaceHigh

private enum class LeaveTarget { DASHBOARD, PICKER }

/**
 * App chrome insets: system bars, navigation bar and the display cutout the
 * theme opts into (`windowLayoutInDisplayCutoutMode=shortEdges`). The IME is
 * deliberately excluded so editors can apply `imePadding()` themselves instead
 * of the whole window shifting when the keyboard opens.
 */
@Composable
private fun chromeInsets(): WindowInsets = WindowInsets.safeDrawing
    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top + WindowInsetsSides.Bottom)
    .exclude(WindowInsets.ime)

@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun LegendTunerApp(
    viewModel: AppViewModel,
    onRequestShizuku: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    var destination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var pendingLeave by remember { mutableStateOf<LeaveTarget?>(null) }

    val leave: (LeaveTarget) -> Unit = { target ->
        if (state.dirty) {
            pendingLeave = target
        } else {
            when (target) {
                LeaveTarget.DASHBOARD -> destination = AppDestination.DASHBOARD
                LeaveTarget.PICKER -> viewModel.backToPicker()
            }
        }
    }

    BackHandler(
        enabled = (state.config == null && state.activeTitle != null) ||
            (state.config != null && destination != AppDestination.DASHBOARD) ||
            state.dirty
    ) {
        when {
            state.config == null -> viewModel.backToPicker()
            state.dirty -> pendingLeave = LeaveTarget.DASHBOARD
            destination != AppDestination.DASHBOARD -> destination = AppDestination.DASHBOARD
        }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        viewModel.importManual(uri)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        viewModel.exportCopy(uri)
    }
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) viewModel.connectDirect()
    }

    val pickManual: () -> Unit = { openLauncher.launch(DocumentIntents.openPreferences()) }
    val exportCopy: () -> Unit = { exportLauncher.launch(DocumentIntents.createExport()) }
    val connectDirect: () -> Unit = {
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            storagePermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        } else {
            viewModel.connectDirect()
        }
    }

    val selectDestination: (AppDestination) -> Unit = { next ->
        when (next) {
            AppDestination.RAW -> viewModel.openRawXml()
            AppDestination.BACKUPS -> viewModel.refreshBackups()
            else -> Unit
        }
        destination = next
    }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    LaunchedEffect(state.activeTitle?.id) { destination = AppDestination.DASHBOARD }
    LaunchedEffect(state.message?.id) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message.text,
            duration = if (message.error) SnackbarDuration.Long else SnackbarDuration.Short
        )
        viewModel.clearMessage()
    }

    LegendBackground {
        Box(
            Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        event.isCtrlPressed && event.key == Key.S -> {
                            if (destination == AppDestination.RAW) {
                                if (viewModel.applyRawXml()) viewModel.save(applyPreset = false)
                            } else {
                                viewModel.save()
                            }
                            true
                        }
                        event.key == Key.Escape -> {
                            viewModel.selectSetting(null)
                            true
                        }
                        else -> false
                    }
                }
        ) {
            // Window-size classes replace the old BoxWithConstraints `maxWidth` checks, so
            // rotation, multi-window and foldable hinges are answered by the platform.
            // `currentWindowAdaptiveInfoV2` supersedes this call but needs adaptive 1.3.0
            // (Kotlin 2.1 metadata); see the adaptive note on the board.
            val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
            val layout = appWindowLayout(
                widthSizeClass = windowSizeClass.windowWidthSizeClass,
                windowWidth = currentWindowDpSize().width
            )
            val compact = layout.compact
            val twoColumns = layout.twoColumns
            val dockedInspector = layout.dockedInspector
            val setupWide = layout.setupWide

            if (state.loading) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(chromeInsets())) {
                    LoadingScreen()
                }
            } else if (state.config == null && state.activeTitle == null) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(chromeInsets())) {
                    PickerScreen(
                        state = state,
                        wide = twoColumns,
                        onOpenTitle = viewModel::openTitle,
                        onOpenMissing = viewModel::openMissingTitle,
                        onOpenFile = pickManual,
                        onOpenAccess = viewModel::openAccessSheet,
                        onRefresh = viewModel::refreshTitleStatuses
                    )
                }
            } else if (state.config == null) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(chromeInsets())) {
                    SetupScreen(
                        state = state,
                        wide = setupWide,
                        onConnectRoot = viewModel::connectRoot,
                        onConnectShizuku = viewModel::connectShizuku,
                        onRequestShizuku = onRequestShizuku,
                        onOpenShizuku = viewModel::openShizuku,
                        onPickManual = pickManual,
                        onConnectDirect = connectDirect
                    )
                }
            } else {
                val destinations = when {
                    state.activeTitle?.titleCatalog != null -> listOf(
                        AppDestination.DASHBOARD, AppDestination.EDITOR,
                        AppDestination.BACKUPS, AppDestination.RAW
                    )
                    state.activeTitle?.legacyGuided == true -> AppDestination.entries.toList()
                    else -> listOf(AppDestination.DASHBOARD, AppDestination.RAW, AppDestination.BACKUPS)
                }
                Row(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(chromeInsets())
                ) {
                    if (!compact) {
                        NavRail(
                            selected = destination,
                            mode = state.accessMode,
                            monogram = state.activeTitle?.monogram ?: "CT",
                            destinations = destinations,
                            onMonogramClick = { leave(LeaveTarget.PICKER) },
                            onSelect = selectDestination,
                            editorLabel = if (state.activeTitle?.titleCatalog != null) "Settings" else "Graphics"
                        )
                    }
                    Column(Modifier.weight(1f).fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            when (destination) {
                                AppDestination.DASHBOARD -> if (state.activeTitle?.legacyGuided == true) {
                                    DashboardScreen(
                                        state = state,
                                        wide = twoColumns,
                                        onEdit = {
                                            viewModel.selectSetting(null)
                                            destination = AppDestination.EDITOR
                                        },
                                        onBackups = { selectDestination(AppDestination.BACKUPS) },
                                        onRaw = { selectDestination(AppDestination.RAW) },
                                        onOpenAccess = viewModel::openAccessSheet,
                                        onQuickTune = { group ->
                                            viewModel.selectSetting(SettingsCatalog.forGroup(group).firstOrNull()?.key)
                                            destination = AppDestination.EDITOR
                                        }
                                    )
                                } else {
                                    GenericDashboardScreen(
                                        state = state,
                                        wide = twoColumns,
                                        onEdit = {
                                            viewModel.selectSetting(null)
                                            destination = AppDestination.EDITOR
                                        },
                                        onRaw = { selectDestination(AppDestination.RAW) },
                                        onBackups = { selectDestination(AppDestination.BACKUPS) },
                                        onOpenAccess = viewModel::openAccessSheet,
                                        onChooseGame = { leave(LeaveTarget.PICKER) }
                                    )
                                }
                                AppDestination.EDITOR -> {
                                    val title = state.activeTitle
                                    val valueRoot = title?.valueRoot
                                    if (title?.titleCatalog != null && valueRoot != null) {
                                        TitleEditorScreen(
                                            state = state,
                                            catalog = title.titleCatalog,
                                            root = valueRoot,
                                            activeFamilyId = state.activeFamilyId,
                                            dockedInspector = dockedInspector,
                                            twoColumns = twoColumns,
                                            onSelect = viewModel::selectSetting,
                                            onUpdate = viewModel::updateTitleControl,
                                            onSelectFamily = viewModel::selectFamily,
                                            onSave = { viewModel.save(applyPreset = false) },
                                            onDiscard = viewModel::discardChanges,
                                            onOpenAccess = viewModel::openAccessSheet
                                        )
                                    } else {
                                        EditorScreen(
                                            state = state,
                                            dockedInspector = dockedInspector,
                                            twoColumns = twoColumns,
                                            onSelectPreset = viewModel::selectPreset,
                                            onSelectSetting = viewModel::selectSetting,
                                            onUpdate = viewModel::updateSetting,
                                            onSave = { viewModel.save() },
                                            onDiscard = viewModel::discardChanges,
                                            onOpenAccess = viewModel::openAccessSheet,
                                            onForceStop = viewModel::forceStopGame,
                                            onReload = viewModel::refreshAccess
                                        )
                                    }
                                }
                                AppDestination.BACKUPS -> BackupsScreen(
                                    state = state,
                                    onRestore = viewModel::restoreBackup,
                                    onDelete = viewModel::deleteBackup,
                                    onExport = exportCopy,
                                    onOpenAccess = viewModel::openAccessSheet
                                )
                                AppDestination.RAW -> RawXmlScreen(
                                    state = state,
                                    onTextChange = viewModel::updateRawXml,
                                    onApply = { viewModel.applyRawXml() },
                                    onSave = {
                                        if (viewModel.applyRawXml()) viewModel.save(applyPreset = false)
                                    },
                                    onReload = {
                                        viewModel.openRawXml()
                                        viewModel.refreshAccess()
                                    },
                                    onOpenAccess = viewModel::openAccessSheet
                                )
                            }
                        }
                        if (compact) {
                            CompactNav(
                                selected = destination,
                                destinations = destinations,
                                onSelect = selectDestination,
                                editorLabel = if (state.activeTitle?.titleCatalog != null) "Settings" else "Graphics"
                            )
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // Keep the snackbar clear of the compact bottom navigation bar.
                    .padding(bottom = if (compact) CompactNavHeight else 0.dp)
                    .windowInsetsPadding(chromeInsets())
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = dev.legendtuner.app.ui.theme.SurfaceHigh,
                    contentColor = Ink,
                    actionColor = Lime
                )
            }

            pendingLeave?.let { target ->
                AlertDialog(
                    onDismissRequest = { pendingLeave = null },
                    containerColor = SurfaceHigh,
                    titleContentColor = Ink,
                    textContentColor = Muted,
                    title = { Text("Discard unsaved changes?") },
                    text = {
                        Text(
                            "You have edits that have not been written to the config. " +
                                "Leaving now will discard this draft."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.discardChanges()
                                pendingLeave = null
                                when (target) {
                                    LeaveTarget.DASHBOARD -> destination = AppDestination.DASHBOARD
                                    LeaveTarget.PICKER -> viewModel.backToPicker()
                                }
                            }
                        ) { Text("Discard", color = Red) }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingLeave = null }) { Text("Keep editing", color = Lime) }
                    }
                )
            }

            if (state.showAccessSheet) {
                AccessSheet(
                    state = state,
                    onDismiss = viewModel::closeAccessSheet,
                    onConnectRoot = viewModel::connectRoot,
                    onConnectShizuku = viewModel::connectShizuku,
                    onRequestShizuku = onRequestShizuku,
                    onOpenShizuku = viewModel::openShizuku,
                    onPickManual = pickManual,
                    onConnectDirect = connectDirect
                )
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CONFIG TUNER", style = MaterialTheme.typography.headlineLarge, color = Ink)
            Text(
                "READING CONFIG",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                color = Muted
            )
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(color = Lime, strokeWidth = 2.dp)
        }
    }
}
