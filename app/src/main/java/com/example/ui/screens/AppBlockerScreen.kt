package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.blocker.DeviceOwnerController
import com.example.blocker.DeviceOwnerEligibility
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.InstalledLauncherApp
import com.example.data.local.UserSettings
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.FixedSegmentedTabBar
import com.example.ui.components.IconTagChip
import com.example.ui.components.InstalledAppIconBadge
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.components.StrictGuardUnlockDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState

private data class PendingStrictAction(
    val label: String,
    val action: () -> Unit
)

@Composable
fun AppBlockerScreen(
    state: MainUiState,
    installedApps: List<InstalledLauncherApp>,
    deviceOwnerEligibility: DeviceOwnerEligibility,
    onRefreshHealth: () -> Unit,
    onToggleMonitorService: (Boolean) -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onToggleBlockedApp: (String, String, Boolean) -> Unit,
    onBlockAllSocialDistractions: () -> Unit = {},
    onClearAllBlockedApps: () -> Unit = {},
    onSafelyDeactivateDeviceOwner: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showBlockedOnly by remember { mutableStateOf(false) }
    var showDeviceOwnerConfirm by remember { mutableStateOf(false) }
    var showAdvancedDeviceOwner by remember { mutableStateOf(deviceOwnerEligibility.isDeviceOwner) }
    var pendingStrictAction by remember { mutableStateOf<PendingStrictAction?>(null) }

    val blockedMap = remember(state.blockedApps) { state.blockedApps.associateBy { it.packageName } }
    val blockedCount = remember(state.blockedApps) { state.blockedApps.count { it.isBlocked } }
    val displayApps = remember(installedApps, state.blockedApps, searchQuery, showBlockedOnly) {
        val merged = buildList {
            state.blockedApps.forEach { b ->
                if (!com.example.blocker.UsageStatsHelper.isBankOrFinancialApp(context, b.packageName, b.appLabel)) {
                    add(InstalledLauncherApp(b.packageName, b.appLabel, true))
                }
            }
            installedApps.forEach { app ->
                if (blockedMap[app.packageName] == null &&
                    !com.example.blocker.UsageStatsHelper.isBankOrFinancialApp(context, app.packageName, app.label)
                ) {
                    add(app)
                }
            }
        }
        merged.filter { app ->
            val isBlocked = blockedMap[app.packageName]?.isBlocked == true
            val blockedFilterOk = !showBlockedOnly || isBlocked
            val searchOk = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            blockedFilterOk && searchOk
        }
    }

    val health = state.enforcementHealth
    val healthState = health?.state ?: EnforcementHealthState.PROTECTION_DISABLED
    val (badgeBg, badgeFg) = when (healthState) {
        EnforcementHealthState.PROTECTION_ACTIVE -> palette.emeraldContainer to palette.emeraldSuccess
        EnforcementHealthState.PROTECTION_DEGRADED -> palette.amberContainer to palette.amberWarning
        EnforcementHealthState.PROTECTION_DISABLED -> palette.crimsonContainer to palette.crimsonError
    }
    val strictLockRequired = state.settings.disciplineMode != DisciplineMode.NORMAL

    fun runWithStrictGuard(label: String, action: () -> Unit) {
        if (strictLockRequired) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            pendingStrictAction = PendingStrictAction(label, action)
        } else {
            action()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.appBlockerTitle,
            leadingIcon = Icons.Default.Shield,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StatusPill(
                        text = when (healthState) {
                            EnforcementHealthState.PROTECTION_ACTIVE -> "ACTIVE"
                            EnforcementHealthState.PROTECTION_DEGRADED -> "DEGRADED"
                            EnforcementHealthState.PROTECTION_DISABLED -> "OFF"
                        },
                        accent = badgeFg
                    )
                    IconButton(
                        onClick = onRefreshHealth,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("refresh_blocker_health_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh status")
                    }
                }
            },
            bottomContent = {
                FixedSegmentedTabBar(
                    tabs = listOf("${strings.blockerAppsTab} ($blockedCount)", strings.blockerRulesTab),
                    icons = listOf(Icons.Default.Apps, Icons.Default.Tune),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it }
                )
                if (activeTab == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text(strings.searchTasksHint) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = showBlockedOnly,
                            onClick = { showBlockedOnly = !showBlockedOnly },
                            label = { Text(if (showBlockedOnly) strings.blockerBlockedOnlyLabel else strings.allFilterLabel) }
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            if (activeTab == 0) {
                item {
                    IconTagChip(
                        icon = Icons.Default.VerifiedUser,
                        label = strings.bankWorkSafetyNote,
                        accent = palette.emeraldSuccess
                    )
                }

                if (displayApps.isEmpty()) {
                    item {
                        CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompactIconBadge(icon = Icons.Default.Apps, accent = palette.blueSecondary)
                                Text(strings.blockerNoAppsMatch, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                } else {
                    items(displayApps, key = { it.packageName }) { app ->
                        val isProtectedMsg = state.settings.allowEssentialCommunicationApps &&
                            com.example.blocker.UsageStatsHelper.isEssentialCommunicationPackage(app.packageName)
                        val isBlocked = !isProtectedMsg && blockedMap[app.packageName]?.isBlocked == true
                        val blockCount = blockedMap[app.packageName]?.blockCount ?: 0
                        val itemAccent = when {
                            isProtectedMsg -> palette.emeraldSuccess
                            isBlocked -> palette.crimsonError
                            else -> palette.tealPrimary
                        }
                        CommandGlassCard(
                            borderColor = when {
                                isProtectedMsg -> palette.emeraldSuccess.copy(alpha = 0.45f)
                                isBlocked -> palette.crimsonError.copy(alpha = 0.5f)
                                else -> palette.outline
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InstalledAppIconBadge(
                                        packageName = app.packageName,
                                        contentDescription = app.label,
                                        fallbackIcon = if (isProtectedMsg) Icons.Default.VerifiedUser else if (isBlocked) Icons.Default.Lock else Icons.Default.Shield,
                                        accent = itemAccent,
                                        sizeDp = 38
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isProtectedMsg) {
                                            StatusPill(text = "Safe", accent = palette.emeraldSuccess)
                                        } else if (blockCount > 0) {
                                            StatusPill(text = "${blockCount}x", accent = itemAccent)
                                        }
                                    }
                                }
                                Switch(
                                    checked = isBlocked,
                                    onCheckedChange = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleBlockedApp(app.packageName, app.label, isBlocked)
                                    },
                                    modifier = Modifier.testTag("block_switch_${app.packageName}")
                                )
                            }
                        }
                    }
                }
            } else {
                // Rules & Setup Tab (Icon-First Permissions + Clean Toggles)
                item {
                    val snap = health?.snapshot
                    Card(
                        colors = CardDefaults.cardColors(containerColor = badgeBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, badgeFg.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .testTag("enforcement_health_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = healthState.badgeText,
                                    accent = badgeFg,
                                    icon = if (healthState == EnforcementHealthState.PROTECTION_ACTIVE) Icons.Default.VerifiedUser else Icons.Default.WarningAmber
                                )
                                if (snap?.isAggressiveOem == true) {
                                    IconTagChip(icon = Icons.Default.BatteryChargingFull, label = snap.manufacturer, accent = palette.amberWarning)
                                }
                            }

                            PermissionCheckTile(
                                icon = Icons.Default.QueryStats,
                                label = strings.permUsageAccess,
                                granted = snap?.hasUsageAccess == true,
                                onClick = { context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context)) }
                            )
                            PermissionCheckTile(
                                icon = Icons.Default.Layers,
                                label = strings.permOverlay,
                                granted = snap?.hasOverlayPermission == true,
                                onClick = { context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context)) }
                            )
                            PermissionCheckTile(
                                icon = Icons.Default.Notifications,
                                label = strings.permNotifications,
                                granted = snap?.hasNotificationPermission == true,
                                onClick = { context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context)) }
                            )
                            PermissionCheckTile(
                                icon = Icons.Default.BatteryChargingFull,
                                label = strings.permBattery,
                                granted = snap?.isBatteryOptimizationExempt == true,
                                testTag = "open_app_info_battery_btn",
                                onClick = { context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context)) }
                            )
                        }
                    }
                }

                item {
                    CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompactIconBadge(icon = Icons.Default.Chat, accent = palette.emeraldSuccess)
                                Text(strings.protectWhatsappLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = state.settings.allowEssentialCommunicationApps,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(allowEssentialCommunicationApps = enabled) }
                                },
                                modifier = Modifier.testTag("protect_whatsapp_switch")
                            )
                        }
                    }
                }

                item {
                    CommandGlassCard(
                        onClick = { showAdvancedDeviceOwner = !showAdvancedDeviceOwner },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CompactIconBadge(icon = Icons.Default.AdminPanelSettings, accent = palette.amberWarning)
                                Text(strings.deviceOwnerLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Icon(
                                imageVector = if (showAdvancedDeviceOwner) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                        AnimatedVisibility(visible = showAdvancedDeviceOwner) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = deviceOwnerEligibility.adbProvisionCommand,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("ADB Command", deviceOwnerEligibility.adbProvisionCommand))
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy ADB command")
                                    }
                                }
                                if (deviceOwnerEligibility.isDeviceOwner) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CommandPrimaryButton(
                                            text = if (state.settings.deviceOwnerConfirmed) "Suspend" else "Enable",
                                            onClick = { showDeviceOwnerConfirm = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CommandTonalButton(
                                            text = "Lock Task",
                                            accent = palette.blueSecondary,
                                            onClick = { (context as? Activity)?.let { DeviceOwnerController.startDeepFocusLockTask(it) } },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    CommandTonalButton(
                                        text = "Deactivate",
                                        accent = palette.crimsonError,
                                        onClick = onSafelyDeactivateDeviceOwner,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }

        PinnedBottomActionDock {
            if (activeTab == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(DisciplineMode.NORMAL, "Normal" to Icons.Default.Shield, palette.tealPrimary),
                        Triple(DisciplineMode.STRICT, "Strict" to Icons.Default.Bolt, palette.crimsonError),
                        Triple(DisciplineMode.DEEP_FOCUS, "Hard" to Icons.Default.LocalFireDepartment, palette.amberWarning)
                    ).forEach { (mode, labelIcon, accent) ->
                        val (label, icon) = labelIcon
                        val selected = state.settings.disciplineMode == mode
                        Surface(
                            color = if (selected) accent else palette.card,
                            contentColor = if (selected) palette.onPrimaryAccent else accent,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) accent else accent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    if (mode == DisciplineMode.NORMAL && strictLockRequired) {
                                        runWithStrictGuard("Normal Mode") {
                                            onUpdateSettings { it.copy(disciplineMode = mode) }
                                        }
                                    } else {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSettings { it.copy(disciplineMode = mode) }
                                    }
                                }
                                .testTag("blocker_mode_${label.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommandPrimaryButton(
                    text = if (state.isMonitorRunning) strings.stopGuard else strings.startGuard,
                    icon = Icons.Default.Shield,
                    onClick = {
                        if (state.isMonitorRunning) {
                            runWithStrictGuard(strings.stopGuard) { onToggleMonitorService(false) }
                        } else {
                            onToggleMonitorService(true)
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("toggle_monitor_service_btn")
                )
                if (blockedCount > 0) {
                    CommandTonalButton(
                        text = strings.unblockAll,
                        accent = palette.blueSecondary,
                        onClick = {
                            runWithStrictGuard(strings.unblockAll, onClearAllBlockedApps)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_all_blocked_apps_btn")
                    )
                } else {
                    CommandTonalButton(
                        text = strings.lockSocialDefaults,
                        icon = Icons.Default.Lock,
                        accent = palette.crimsonError,
                        onClick = onBlockAllSocialDistractions,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    StrictGuardUnlockDialog(
        visible = pendingStrictAction != null,
        actionLabel = pendingStrictAction?.label.orEmpty(),
        onUnlocked = {
            val pending = pendingStrictAction
            pendingStrictAction = null
            pending?.action?.invoke()
        },
        onDismiss = { pendingStrictAction = null }
    )

    if (showDeviceOwnerConfirm) {
        AlertDialog(
            onDismissRequest = { showDeviceOwnerConfirm = false },
            containerColor = palette.card,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Device Owner Enforcement") },
            text = { Text("Suspending apps hides them during restricted periods until unlocked.") },
            confirmButton = {
                Button(onClick = {
                    showDeviceOwnerConfirm = false
                    onUpdateSettings { it.copy(deviceOwnerConfirmed = true) }
                    val blockedPkgs = state.blockedApps.filter { it.isBlocked }.map { it.packageName }
                    DeviceOwnerController.setPackagesSuspended(context, blockedPkgs, true)
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeviceOwnerConfirm = false }) { Text(strings.proofCancelBtn) }
            }
        )
    }
}

@Composable
private fun PermissionCheckTile(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val accent = if (granted) palette.emeraldSuccess else palette.amberWarning
    Surface(
        color = palette.card.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = if (granted) "Granted" else "Grant",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
