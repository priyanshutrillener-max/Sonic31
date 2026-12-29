package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PresetEntity
import com.example.model.AudioEngineStatus
import com.example.ui.components.DeletePresetDialog
import com.example.ui.components.RenamePresetDialog
import com.example.ui.components.SavePresetDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.EffectsScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSlate
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PeakAmber
import com.example.ui.theme.SignalMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

enum class SonicTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val routeTag: String
) {
    EQ("EQ", Icons.Rounded.Equalizer, Icons.Outlined.Equalizer, "tab_eq"),
    FX("FX", Icons.Rounded.Tune, Icons.Outlined.Tune, "tab_fx"),
    AI("AI Tune", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "tab_ai"),
    PRESETS("Presets", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "tab_presets")
}

@Composable
fun Sonic31App(viewModel: SonicViewModel) {
    val context = LocalContext.current
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()
    val serviceRunning by viewModel.serviceRunning.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(SonicTab.EQ) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PresetEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<PresetEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startBackgroundService()
        } else {
            // Still allow starting foreground service gracefully on systems where notification permission was denied
            viewModel.startBackgroundService()
        }
    }

    val startServiceWithPermissionCheck: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                viewModel.startBackgroundService()
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.startBackgroundService()
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    // Back handler returns secondary tabs to primary EQ tab cleanly
    if (currentTab != SonicTab.EQ) {
        BackHandler {
            currentTab = SonicTab.EQ
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = VoidBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                SonicTopBar(
                    isEnabled = eqState.isEnabled,
                    engineStatus = engineStatus,
                    onToggleMaster = viewModel::toggleMasterEnabled
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        SonicTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan.copy(alpha = 0.14f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.routeTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        SonicTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan.copy(alpha = 0.14f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.routeTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (currentTab == SonicTab.EQ) 1100.dp else 720.dp)

                    when (currentTab) {
                        SonicTab.EQ -> EqualizerScreen(
                            eqState = eqState,
                            presets = presets,
                            canUndo = canUndo,
                            onBandDragStart = viewModel::captureUndoBeforeDrag,
                            onBandGainChange = { idx, gain -> viewModel.updateBandGain(idx, gain) },
                            onSelectPreset = viewModel::applyPreset,
                            onUndo = viewModel::undo,
                            onFlatten = viewModel::flattenBands,
                            onInvert = viewModel::invertBands,
                            onOpenSaveDialog = { showSaveDialog = true },
                            modifier = contentModifier
                        )
                        SonicTab.FX -> EffectsScreen(
                            eqState = eqState,
                            engineStatus = engineStatus,
                            serviceRunning = serviceRunning,
                            onPreAmpChange = viewModel::updatePreAmp,
                            onBassBoostChange = viewModel::updateBassBoost,
                            onTrebleBoostChange = viewModel::updateTrebleBoost,
                            onToggleLimiter = viewModel::toggleLimiter,
                            onToggleSpatial = viewModel::toggleSpatial,
                            onSpatialIntensityChange = viewModel::updateSpatialIntensity,
                            onToggleBackgroundService = { enable ->
                                if (enable) startServiceWithPermissionCheck()
                                else viewModel.stopBackgroundService()
                            },
                            modifier = contentModifier
                        )
                        SonicTab.AI -> AiAssistantScreen(
                            uiState = aiUiState,
                            messages = aiMessages,
                            onSendPrompt = { prompt -> viewModel.requestAiTune(prompt, autoApply = true) },
                            onApplyMessage = viewModel::applyAiMessage,
                            onSaveMessage = viewModel::saveAiMessageToPresets,
                            onClearError = viewModel::clearAiError,
                            modifier = contentModifier
                        )
                        SonicTab.PRESETS -> PresetsScreen(
                            presets = presets,
                            activePresetName = eqState.activePresetName,
                            onApplyPreset = { preset ->
                                viewModel.applyPreset(preset)
                            },
                            onSaveCurrentClick = { showSaveDialog = true },
                            onRenameClick = { renameTarget = it },
                            onDeleteClick = { deleteTarget = it },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SavePresetDialog(
            initialName = "",
            onDismiss = { showSaveDialog = false },
            onSave = { name, desc ->
                viewModel.saveCurrentAsPreset(name, desc)
                showSaveDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        RenamePresetDialog(
            currentName = target.name,
            onDismiss = { renameTarget = null },
            onRename = { newName ->
                viewModel.renameCustomPreset(target.id, newName)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        DeletePresetDialog(
            presetName = target.name,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteCustomPreset(target)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun SonicTopBar(
    isEnabled: Boolean,
    engineStatus: AudioEngineStatus,
    onToggleMaster: () -> Unit
) {
    val statusColor = when {
        !isEnabled -> TextMuted
        engineStatus is AudioEngineStatus.ActiveGlobal -> SignalMint
        engineStatus is AudioEngineStatus.Fallback -> PeakAmber
        else -> TextSecondary
    }
    val statusLabel = when {
        !isEnabled -> "BYPASS"
        engineStatus is AudioEngineStatus.ActiveGlobal -> "GLOBAL ACTIVE"
        engineStatus is AudioEngineStatus.Fallback -> "FALLBACK"
        else -> "READY"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Brand emblem matching app icon vibe
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(NeonCyan, ElectricViolet)))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = VoidBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Sonic31",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = statusColor
                                )
                            }
                        }
                    }
                    Text(
                        text = "31-Band ISO Graphic Equalizer",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            IconButton(
                onClick = onToggleMaster,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isEnabled) NeonCyan.copy(alpha = 0.16f) else CardSlate)
                    .testTag("master_power_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = if (isEnabled) "Bypass equalizer" else "Enable equalizer",
                    tint = if (isEnabled) NeonCyan else TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(1.dp)
                .background(BorderSubtle)
        )
    }
}
