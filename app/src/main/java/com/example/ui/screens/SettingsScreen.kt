package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.VerifiedGeminiModels
import com.example.blocker.EnforcementHealthEvaluator
import com.example.data.local.UserSettings
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.ProofSystemMode
import com.example.model.VoiceGenderPreference
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary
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
    val settings = state.settings
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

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
                Text("Settings & Sync", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "UI Language: English • Default Mode: STRICT • Default Coach Voice: Bengali (বাংলা)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Discipline, Blocking & Proof System Policy
            item {
                SettingsCard(title = "Discipline & Blocking Policy") {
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
                SettingsCard(title = "Headmaster Voice (TextToSpeech)") {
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
                        color = if (state.ttsStatus.bengaliVoiceAvailable) EmeraldSuccess else AmberWarning
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onTestTtsVoice(CoachLanguage.BENGALI) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_bengali_tts_btn")
                        ) {
                            Text("Test বাংলা Voice")
                        }
                        OutlinedButton(
                            onClick = { onTestTtsVoice(CoachLanguage.ENGLISH) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test English")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Android TTS Voice Packs")
                    }
                }
            }

            // Gemini AI Model Selection & Probe
            item {
                SettingsCard(title = "Gemini AI Headmaster Model") {
                    Text("Verified Primary Model", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VerifiedGeminiModels.supported.forEach { model ->
                            FilterChip(
                                selected = settings.primaryGeminiModel == model.id,
                                onClick = { onUpdateSettings { it.copy(primaryGeminiModel = model.id) } },
                                label = { Text("${model.label} (${model.id})") }
                            )
                        }
                    }
                    Button(
                        onClick = { onTestGeminiModel(settings.primaryGeminiModel) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_gemini_model_btn")
                    ) {
                        Text("Test Model Availability (${settings.primaryGeminiModel})")
                    }
                    if (!modelProbeResult.isNullOrBlank()) {
                        Text(modelProbeResult, style = MaterialTheme.typography.bodySmall, color = BlueSecondary)
                    }
                }
            }

            // Permissions Status Checklist
            item {
                SettingsCard(title = "Enforcement Permissions") {
                    val snap = state.enforcementHealth?.snapshot
                    PermStatusLine("Usage Access", snap?.hasUsageAccess == true) {
                        context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context))
                    }
                    PermStatusLine("Display Over Other Apps", snap?.hasOverlayPermission == true) {
                        context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context))
                    }
                    PermStatusLine("Notifications", snap?.hasNotificationPermission == true) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                        }
                    }
                    PermStatusLine("Unrestricted Battery", snap?.isBatteryOptimizationExempt == true) {
                        context.startActivity(EnforcementHealthEvaluator.batteryOptimizationSettingsIntent(context))
                    }
                }
            }

            // Optional Google Sign-In + Cloud Firestore Backup + JSON Export
            item {
                SettingsCard(title = "Cloud Sync (Optional) & Backup") {
                    Text(
                        text = if (syncUserEmail != null) "Signed in: $syncUserEmail" else "Local-first mode (Not signed in to Google)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (syncUserEmail != null) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (syncUserEmail == null) {
                        Button(
                            onClick = onSignInGoogle,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_signin_btn")
                        ) {
                            Text("Sign In with Google for Cloud Backup")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onBackupToCloud,
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Backup Now")
                            }
                            OutlinedButton(
                                onClick = onRestoreFromCloud,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Restore Tasks")
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOutGoogle,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sign Out")
                        }
                    }
                    if (!syncMessage.isNullOrBlank()) {
                        Text(syncMessage, style = MaterialTheme.typography.bodySmall, color = BlueSecondary)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportJsonBackup()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Focus Commander Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Focus Commander JSON Backup"))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_json_backup_btn")
                    ) {
                        Text("Export Local JSON Backup")
                    }
                    Text(
                        text = "Privacy guarantee: Proof photos & screenshots remain stored strictly on-device and are never uploaded to Firestore.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun PermStatusLine(label: String, granted: Boolean, onOpen: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (granted) "Granted" else "Missing",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) EmeraldSuccess else CrimsonError
            )
        }
        OutlinedButton(onClick = onOpen) {
            Text(if (granted) "Inspect" else "Grant")
        }
    }
}
