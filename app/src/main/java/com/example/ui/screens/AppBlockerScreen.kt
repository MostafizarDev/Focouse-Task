package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState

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
    var searchQuery by remember { mutableStateOf("") }
    var showDeviceOwnerConfirm by remember { mutableStateOf(false) }

    val blockedMap = remember(state.blockedApps) { state.blockedApps.associateBy { it.packageName } }
    val totalBlockedAttempts = remember(state.blockedApps) { state.blockedApps.sumOf { it.blockCount } }
    val displayApps = remember(installedApps, state.blockedApps, searchQuery) {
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
        if (searchQuery.isBlank()) merged
        else merged.filter {
            it.label.contains(searchQuery, ignoreCase = true) || it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    val health = state.enforcementHealth
    val healthState = health?.state ?: EnforcementHealthState.PROTECTION_DISABLED
    val (badgeBg, badgeFg) = when (healthState) {
        EnforcementHealthState.PROTECTION_ACTIVE -> palette.emeraldContainer to palette.emeraldSuccess
        EnforcementHealthState.PROTECTION_DEGRADED -> palette.amberContainer to palette.amberWarning
        EnforcementHealthState.PROTECTION_DISABLED -> palette.crimsonContainer to palette.crimsonError
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(6.dp)) }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.appBlockerTitle, style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = "${state.blockedApps.count { it.isBlocked }} blocked apps • $totalBlockedAttempts launches intercepted",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(onClick = onRefreshHealth, modifier = Modifier.testTag("refresh_blocker_health_btn")) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh status")
                    }
                }
            }

            // 3-State Enforcement Health Dashboard
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = badgeBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, badgeFg.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .testTag("enforcement_health_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatusPill(text = healthState.badgeText, accent = badgeFg)
                        Text(
                            text = health?.summary ?: "Checking permissions and service state...",
                            style = MaterialTheme.typography.bodySmall
                        )
                        health?.issues?.forEach { issue ->
                            Text("• $issue", style = MaterialTheme.typography.bodySmall, color = badgeFg)
                        }
                        if (health?.snapshot?.isAggressiveOem == true) {
                            Text(
                                text = "OEM Guidance (${health.snapshot.manufacturer}): ${health.snapshot.oemGuidance}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CommandPrimaryButton(
                                text = if (state.isMonitorRunning) strings.stopGuard else strings.startGuard,
                                icon = Icons.Default.Shield,
                                onClick = { onToggleMonitorService(!state.isMonitorRunning) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("toggle_monitor_service_btn")
                            )
                            if (health?.snapshot?.hasUsageAccess == false) {
                                CommandTonalButton(
                                    text = "Usage Access",
                                    accent = palette.amberWarning,
                                    onClick = { context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context)) }
                                )
                            }
                            if (health?.snapshot?.hasOverlayPermission == false) {
                                CommandTonalButton(
                                    text = "Overlay",
                                    accent = palette.amberWarning,
                                    onClick = { context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context)) }
                                )
                            }
                        }
                        if (health?.snapshot?.isBatteryOptimizationExempt == false) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CommandTonalButton(
                                        text = "App Info → Battery (Easiest)",
                                        accent = palette.tealPrimary,
                                        onClick = { context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context)) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("open_app_info_battery_btn")
                                    )
                                    CommandTonalButton(
                                        text = "All Apps Battery List",
                                        accent = palette.blueSecondary,
                                        onClick = { context.startActivity(EnforcementHealthEvaluator.batteryOptimizationSettingsIntent(context)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = "Tip: Tap 'App Info → Battery → Unrestricted'. If you use 'All Apps Battery List', switch the top dropdown from 'Not optimized' to 'All apps' to find FOCUS MASTER.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // One-Tap Block All Social Distractions + Discipline Mode
            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Discipline Mode", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DisciplineMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.settings.disciplineMode == mode,
                                onClick = { onUpdateSettings { it.copy(disciplineMode = mode) } },
                                label = { Text(mode.title.removeSuffix(" Mode")) }
                            )
                        }
                    }
                    Text(
                        text = state.settings.disciplineMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = strings.bankWorkSafetyNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.emeraldSuccess
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Protect WhatsApp & Urgent Messaging", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Keep WhatsApp accessible for important messages even during Focus & Deep Focus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = state.settings.allowEssentialCommunicationApps,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(allowEssentialCommunicationApps = enabled) }
                            },
                            modifier = Modifier.testTag("protect_whatsapp_switch")
                        )
                    }
                    CommandTonalButton(
                        text = strings.lockSocialDefaults,
                        icon = Icons.Default.Lock,
                        accent = palette.crimsonError,
                        onClick = onBlockAllSocialDistractions,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.blockedApps.any { it.isBlocked }) {
                        CommandTonalButton(
                            text = strings.unblockAll,
                            accent = palette.blueSecondary,
                            onClick = onClearAllBlockedApps,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_all_blocked_apps_btn")
                        )
                    }
                }
            }

            // Optional Advanced Device Owner Mode
            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = palette.amberWarning)
                        Text("Optional Device Owner & Lock Task Mode", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = deviceOwnerEligibility.statusNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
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
                                text = if (state.settings.deviceOwnerConfirmed) "Suspend Blocked Apps" else "Confirm & Enable",
                                onClick = { showDeviceOwnerConfirm = true },
                                modifier = Modifier.weight(1f)
                            )
                            CommandTonalButton(
                                text = "Enter Lock Task",
                                accent = palette.blueSecondary,
                                onClick = { (context as? Activity)?.let { DeviceOwnerController.startDeepFocusLockTask(it) } }
                            )
                        }
                        CommandTonalButton(
                            text = "Safely Deactivate Device Owner",
                            accent = palette.crimsonError,
                            onClick = onSafelyDeactivateDeviceOwner,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Installed App Picker
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search installed apps to block (Facebook, YouTube, Instagram, TikTok...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(displayApps, key = { it.packageName }) { app ->
                val isProtectedMsg = state.settings.allowEssentialCommunicationApps &&
                    com.example.blocker.UsageStatsHelper.isEssentialCommunicationPackage(app.packageName)
                val isBlocked = !isProtectedMsg && blockedMap[app.packageName]?.isBlocked == true
                val blockCount = blockedMap[app.packageName]?.blockCount ?: 0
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = when {
                                        isProtectedMsg -> palette.emeraldSuccess
                                        isBlocked -> palette.crimsonError
                                        else -> palette.tealPrimary
                                    }
                                )
                                Text(app.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = if (isProtectedMsg) {
                                    "${app.packageName} • Protected for urgent messages"
                                } else {
                                    "${app.packageName} • Blocked $blockCount times"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isProtectedMsg) palette.emeraldSuccess else palette.textSecondary
                            )
                        }
                        Switch(
                            checked = isBlocked,
                            onCheckedChange = { onToggleBlockedApp(app.packageName, app.label, isBlocked) },
                            modifier = Modifier.testTag("block_switch_${app.packageName}")
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showDeviceOwnerConfirm) {
        AlertDialog(
            onDismissRequest = { showDeviceOwnerConfirm = false },
            containerColor = palette.card,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Confirm Device Owner Enforcement") },
            text = {
                Text(
                    "Back up your data before enabling Device Owner policies. Suspending apps hides them during restricted periods, and Lock Task Mode keeps Focus Master pinned until exited. Emergency power options remain accessible."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showDeviceOwnerConfirm = false
                    onUpdateSettings { it.copy(deviceOwnerConfirmed = true) }
                    val blockedPkgs = state.blockedApps.filter { it.isBlocked }.map { it.packageName }
                    DeviceOwnerController.setPackagesSuspended(context, blockedPkgs, true)
                }) {
                    Text("Confirm & Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeviceOwnerConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
