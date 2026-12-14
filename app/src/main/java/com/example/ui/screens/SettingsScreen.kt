package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.VerifiedGeminiModels
import com.example.blocker.EnforcementHealthEvaluator
import com.example.data.local.UserSettings
import com.example.model.AppThemeStyle
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.ProofSystemMode
import com.example.model.UiLanguage
import com.example.model.VoiceGenderPreference
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.FixedScreenHeader
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.ui.theme.paletteFor
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: MainUiState,
    modelProbeResult: String?,
    syncUserEmail: String?,
    syncMessage: String?,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onTestTtsVoice: (CoachLanguage) -> Unit,
    onTestGeminiModel: (String) -> Unit,
    onRefreshPermissions: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onBackupToCloud: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onExportJsonBackup: suspend () -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val settings = state.settings
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.settingsTitle,
            subtitle = "${settings.uiLanguage.label} • ${settings.appThemeStyle.label} • ${settings.disciplineMode.title}",
            leadingIcon = Icons.Default.Settings,
            titleBlockBox = true
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            // Theme & Language Selection
            item {
                SettingsCard(title = strings.appearanceThemeSection) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(18.dp))
                        Text(strings.uiLanguageLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.uiLanguage == lang,
                                onClick = { onUpdateSettings { it.copy(uiLanguage = lang) } },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("settings_lang_${lang.name}")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(18.dp))
                        Text(strings.colorThemeLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeStyle.entries.forEach { theme ->
                            val preview = paletteFor(theme)
                            FilterChip(
                                selected = settings.appThemeStyle == theme,
                                onClick = { onUpdateSettings { it.copy(appThemeStyle = theme) } },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(preview.tealPrimary)
                                            .border(1.5.dp, preview.canvas, CircleShape)
                                    )
                                },
                                label = { Text(theme.label) },
                                modifier = Modifier.testTag("settings_theme_${theme.name}")
                            )
                        }
                    }
                }
            }

            // Discipline, Blocking & Proof System Policy
            item {
                SettingsCard(title = strings.disciplinePolicySection) {
                    Text("Discipline Mode", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DisciplineMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.disciplineMode == mode,
                                onClick = { onUpdateSettings { it.copy(disciplineMode = mode) } },
                                label = { Text(mode.title.removeSuffix(" Mode")) }
                            )
                        }
                    }
                    Text("Blocking Level", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BlockingLevel.entries.forEach { level ->
                            FilterChip(
                                selected = settings.blockingLevel == level,
                                onClick = { onUpdateSettings { it.copy(blockingLevel = level) } },
                                label = { Text(level.label) }
                            )
                        }
                    }
                    Text("Proof System", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProofSystemMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.proofSystemMode == mode,
                                onClick = { onUpdateSettings { it.copy(proofSystemMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Blocking Schedule (${settings.blockingStartHour}:00–${settings.blockingEndHour}:00)", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = settings.blockingScheduleEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(blockingScheduleEnabled = enabled) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Protect WhatsApp & Urgent Messaging", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.allowEssentialCommunicationApps,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(allowEssentialCommunicationApps = enabled) } }
                        )
                    }
                    Text("Repeat Reminder Interval (${settings.repeatReminderIntervalMinutes}m)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = settings.repeatReminderIntervalMinutes == mins,
                                onClick = { onUpdateSettings { it.copy(repeatReminderIntervalMinutes = mins) } },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                }
            }

            // Headmaster Bilingual Voice (TTS) Settings
            item {
                SettingsCard(title = strings.headmasterVoiceSection) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Spoken Interventions", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.ttsEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(ttsEnabled = enabled) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Good Morning & Motivation Voice", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.autoMorningBriefingEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoMorningBriefingEnabled = enabled) } },
                            modifier = Modifier.testTag("auto_morning_briefing_switch")
                        )
                    }
                    Text("Coach & Voice Language", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoachLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.ttsLanguage == lang,
                                onClick = { onUpdateSettings { it.copy(ttsLanguage = lang, coachLanguage = lang) } },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                    Text("Voice Preference", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceGenderPreference.entries.forEach { pref ->
                            FilterChip(
                                selected = settings.ttsGenderPreference == pref,
                                onClick = { onUpdateSettings { it.copy(ttsGenderPreference = pref) } },
                                label = { Text(pref.label) }
                            )
                        }
                    }
                    Text("Speech Speed: ${"%.1fx".format(settings.ttsSpeechRate)}", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.ttsSpeechRate,
                        onValueChange = { rate -> onUpdateSettings { it.copy(ttsSpeechRate = rate) } },
                        valueRange = 0.6f..1.5f
                    )
                    Text("Voice Volume: ${(settings.ttsVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.ttsVolume,
                        onValueChange = { vol -> onUpdateSettings { it.copy(ttsVolume = vol) } },
                        valueRange = 0.2f..1.0f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quiet Hours (${settings.quietHoursStartHour}:00–${settings.quietHoursEndHour}:00)", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = settings.quietHoursEnabled,
                            onCheckedChange = { q -> onUpdateSettings { it.copy(quietHoursEnabled = q) } }
                        )
                    }
                    Text(
                        text = state.ttsStatus.statusDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.ttsStatus.bengaliVoiceAvailable) palette.emeraldSuccess else palette.amberWarning
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommandTonalButton(
                            text = strings.settingsTestBanglaVoice,
                            accent = palette.tealPrimary,
                            onClick = { onTestTtsVoice(CoachLanguage.BENGALI) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_bengali_tts_btn")
                        )
                        CommandTonalButton(
                            text = strings.settingsTestEnglishVoice,
                            accent = palette.blueSecondary,
                            onClick = { onTestTtsVoice(CoachLanguage.ENGLISH) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CommandTonalButton(
                        text = strings.settingsVoicePacksBtn,
                        accent = palette.blueSecondary,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Gemini AI Model Selection & Probe
            item {
                SettingsCard(title = "Gemini AI Model") {
                    Text("Primary Model", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VerifiedGeminiModels.supported.forEach { model ->
                            FilterChip(
                                selected = settings.primaryGeminiModel == model.id,
                                onClick = { onUpdateSettings { it.copy(primaryGeminiModel = model.id) } },
                                label = { Text("${model.label} (${model.id})") }
                            )
                        }
                    }
                    CommandPrimaryButton(
                        text = "Test (${settings.primaryGeminiModel})",
                        onClick = { onTestGeminiModel(settings.primaryGeminiModel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_gemini_model_btn")
                    )
                    if (!modelProbeResult.isNullOrBlank()) {
                        Text(modelProbeResult, style = MaterialTheme.typography.bodySmall, color = palette.blueSecondary)
                    }
                }
            }

            // Permissions Status Checklist
            item {
                SettingsCard(title = strings.permissionsSection) {
                    val snap = state.enforcementHealth?.snapshot
                    PermStatusLine(strings.permUsageAccess, snap?.hasUsageAccess == true) {
                        context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context))
                    }
                    PermStatusLine(strings.permOverlay, snap?.hasOverlayPermission == true) {
                        context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context))
                    }
                    PermStatusLine(strings.permNotifications, snap?.hasNotificationPermission == true) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                        }
                    }
                    PermStatusLine(strings.permBattery, snap?.isBatteryOptimizationExempt == true) {
                        context.startActivity(EnforcementHealthEvaluator.batteryOptimizationSettingsIntent(context))
                    }
                }
            }

            // Optional Google Sign-In + Cloud Firestore Backup + JSON Export
            item {
                SettingsCard(title = strings.cloudSyncSection) {
                    Text(
                        text = syncUserEmail ?: "-",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (syncUserEmail != null) palette.emeraldSuccess else palette.textSecondary
                    )
                    if (syncUserEmail == null) {
                        CommandPrimaryButton(
                            text = strings.settingsGoogleSignInBtn,
                            onClick = onSignInGoogle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_signin_btn")
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CommandPrimaryButton(
                                text = strings.settingsBackupNowBtn,
                                onClick = onBackupToCloud,
                                modifier = Modifier.weight(1f)
                            )
                            CommandTonalButton(
                                text = strings.settingsRestoreBtn,
                                accent = palette.blueSecondary,
                                onClick = onRestoreFromCloud,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CommandTonalButton(
                            text = strings.settingsSignOutBtn,
                            accent = palette.crimsonError,
                            onClick = onSignOutGoogle,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (!syncMessage.isNullOrBlank()) {
                        Text(syncMessage, style = MaterialTheme.typography.bodySmall, color = palette.blueSecondary)
                    }
                    CommandTonalButton(
                        text = strings.settingsExportJsonBtn,
                        accent = palette.blueSecondary,
                        onClick = {
                            scope.launch {
                                val json = onExportJsonBackup()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "FOCUS MASTER Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.settingsExportJsonBtn))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_json_backup_btn")
                    )
                    Text(
                        text = strings.settingsPrivacyNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun PermStatusLine(label: String, granted: Boolean, onOpen: () -> Unit) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (granted) strings.permGranted else strings.permMissing,
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) palette.emeraldSuccess else palette.crimsonError
            )
        }
        CommandTonalButton(
            text = if (granted) strings.permInspect else strings.permGrant,
            accent = if (granted) palette.emeraldSuccess else palette.amberWarning,
            onClick = onOpen
        )
    }
}
