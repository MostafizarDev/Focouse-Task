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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary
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
    onSafelyDeactivateDeviceOwner: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showDeviceOwnerConfirm by remember { mutableStateOf(false) }

    val blockedMap = remember(state.blockedApps) { state.blockedApps.associateBy { it.packageName } }
    val displayApps = remember(installedApps, state.blockedApps, searchQuery) {
        val merged = buildList {
            state.blockedApps.forEach { b ->
                add(InstalledLauncherApp(b.packageName, b.appLabel, true))
            }
            installedApps.forEach { app ->
                if (blockedMap[app.packageName] == null) add(app)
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
        EnforcementHealthState.PROTECTION_ACTIVE -> EmeraldContainer to EmeraldSuccess
        EnforcementHealthState.PROTECTION_DEGRADED -> AmberContainer to AmberWarning
        EnforcementHealthState.PROTECTION_DISABLED -> CrimsonContainer to CrimsonError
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
                    Text("App Blocker", style = MaterialTheme.typography.headlineLarge)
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
                        .border(1.dp, badgeFg.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .testTag("enforcement_health_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(healthState.badgeText, style = MaterialTheme.typography.titleLarge, color = badgeFg, fontWeight = FontWeight.Bold)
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
                            Button(
                                onClick = { onToggleMonitorService(!state.isMonitorRunning) },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier.testTag("toggle_monitor_service_btn")
                            ) {
                                Text(if (state.isMonitorRunning) "Stop Guard" else "Start Guard")
                            }
                            if (health?.snapshot?.hasUsageAccess == false) {
                                OutlinedButton(onClick = { context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context)) }) {
                                    Text("Usage Access")
                                }
                            }
                            if (health?.snapshot?.hasOverlayPermission == false) {
                                OutlinedButton(onClick = { context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context)) }) {
                                    Text("Overlay")
                                }
                            }
                        }
                        if (health?.snapshot?.isBatteryOptimizationExempt == false) {
                            OutlinedButton(
                                onClick = { context.startActivity(EnforcementHealthEvaluator.batteryOptimizationSettingsIntent(context)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Disable Battery Optimization (Recommended)")
                            }
                        }
                    }
                }
            }

            // Discipline Mode Switcher
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Optional Advanced Device Owner Mode
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = AmberWarning)
                            Text("Optional Device Owner & Lock Task Mode", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = deviceOwnerEligibility.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                Button(
                                    onClick = { showDeviceOwnerConfirm = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                                ) {
                                    Text(if (state.settings.deviceOwnerConfirmed) "Suspend Blocked Apps" else "Confirm & Enable")
                                }
                                OutlinedButton(
                                    onClick = { (context as? Activity)?.let { DeviceOwnerController.startDeepFocusLockTask(it) } }
                                ) {
                                    Text("Enter Lock Task")
                                }
                            }
                            OutlinedButton(
                                onClick = onSafelyDeactivateDeviceOwner,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Safely Deactivate Device Owner")
                            }
                        }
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
                val isBlocked = blockedMap[app.packageName]?.isBlocked == true
                val blockCount = blockedMap[app.packageName]?.blockCount ?: 0
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (isBlocked) CrimsonError.copy(alpha = 0.45f) else NavyOutline, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = if (isBlocked) CrimsonError else TealPrimary)
                                Text(app.label, style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "${app.packageName} • Blocked $blockCount times",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
            containerColor = NavyCard,
            title = { Text("Confirm Device Owner Enforcement") },
            text = {
                Text(
                    "Back up your data before enabling Device Owner policies. Suspending apps hides them during restricted periods, and Lock Task Mode keeps Focus Commander pinned until exited. Emergency power options remain accessible."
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
