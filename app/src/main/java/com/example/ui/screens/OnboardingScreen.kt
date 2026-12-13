package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.EnforcementHealthReport
import com.example.data.local.UserSettings
import com.example.model.AppThemeStyle
import com.example.model.CoachLanguage
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.ui.theme.paletteFor

@Composable
fun OnboardingScreen(
    settings: UserSettings = UserSettings(),
    healthReport: EnforcementHealthReport?,
    onRefreshPermissions: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit = {},
    onConfirmStrictActivation: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    Surface(
        color = palette.canvas,
        contentColor = palette.textPrimary,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_natural_focus_banner_1797160570264),
                        contentDescription = "FOCUS MASTER natural study desk banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.22f), palette.canvas.copy(alpha = 0.88f))
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(text = "DISCIPLINE & DAILY ROUTINE", accent = Color.White)
                        Column {
                            Text(
                                text = "FOCUS MASTER",
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White
                            )
                            Text(
                                text = "RESPONSIBILITY FIRST, ENTERTAINMENT LATER",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.tealBright
                            )
                        }
                    }
                }

                // Instant Language & Color Theme Switcher
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = palette.tealPrimary)
                        Text(strings.onboardingLanguageTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UiLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.uiLanguage == lang,
                                onClick = {
                                    val syncedCoach = when (lang) {
                                        UiLanguage.ENGLISH -> CoachLanguage.ENGLISH
                                        UiLanguage.BANGLA -> CoachLanguage.BENGALI
                                        UiLanguage.BANGLISH -> CoachLanguage.BILINGUAL
                                    }
                                    onUpdateSettings {
                                        it.copy(
                                            uiLanguage = lang,
                                            coachLanguage = syncedCoach,
                                            ttsLanguage = syncedCoach
                                        )
                                    }
                                },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("onboarding_lang_${lang.name}")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = palette.blueSecondary)
                        Text(strings.onboardingThemeTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                modifier = Modifier.testTag("onboarding_theme_${theme.name}")
                            )
                        }
                    }
                }

                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = palette.tealPrimary)
                        Text("Default Strict Discipline Profile", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Confirm your starting rules (editable anytime in Settings):",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    ProfileBullet("Discipline Mode", "STRICT (Mandatory tasks & proof unlocks)")
                    ProfileBullet("UI Language", settings.uiLanguage.label)
                    ProfileBullet("Color Theme", settings.appThemeStyle.label)
                    ProfileBullet("App Blocking Level", "Selected Apps Only (Banks & Work Safe)")
                    ProfileBullet("Proof System", "MIXED (Screenshot/Photo + Report + Confirm)")
                }

                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = palette.amberWarning)
                        Text(strings.permissionsSection, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Standard Android app blocking requires Usage Access and Display Over Other Apps. Without them, Focus Master honestly reports PROTECTION DISABLED instead of pretending apps are blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    val snap = healthReport?.snapshot
                    PermissionActionRow(
                        label = "1. Usage Access (detect distracting apps)",
                        granted = snap?.hasUsageAccess == true,
                        testTag = "grant_usage_access_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context))
                        }
                    )
                    PermissionActionRow(
                        label = "2. Display Over Other Apps (blocking guard)",
                        granted = snap?.hasOverlayPermission == true,
                        testTag = "grant_overlay_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context))
                        }
                    )
                    PermissionActionRow(
                        label = "3. Notifications (reminders & monitor)",
                        granted = snap?.hasNotificationPermission == true,
                        testTag = "grant_notifications_btn",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                            }
                        }
                    )
                    PermissionActionRow(
                        label = "4. Battery Unrestricted (App Info → Battery)",
                        granted = snap?.isBatteryOptimizationExempt == true,
                        testTag = "grant_battery_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                        }
                    )
                }

                Spacer(Modifier.height(2.dp))
                CommandPrimaryButton(
                    text = strings.onboardingConfirmBtn,
                    icon = Icons.Default.VerifiedUser,
                    onClick = onConfirmStrictActivation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("confirm_strict_onboarding_btn")
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ProfileBullet(label: String, value: String) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun PermissionActionRow(
    label: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (granted) palette.emeraldSuccess else palette.amberWarning,
                modifier = Modifier.size(18.dp)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
        }
        CommandTonalButton(
            text = if (granted) "Granted" else "Grant",
            accent = if (granted) palette.emeraldSuccess else palette.blueSecondary,
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        )
    }
}
