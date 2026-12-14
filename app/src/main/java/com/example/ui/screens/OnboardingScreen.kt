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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.CompactIconBadge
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_natural_focus_banner_1797160570264),
                        contentDescription = "FOCUS MASTER banner",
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
                        StatusPill(text = "STRICT DISCIPLINE", accent = Color.White)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_focus_master_icon_1797180881458),
                                contentDescription = "FOCUS MASTER Icon",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            )
                            Text(
                                text = "FOCUS MASTER",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Instant Language & Color Theme Switcher
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactIconBadge(icon = Icons.Default.Translate, accent = palette.tealPrimary, sizeDp = 32, iconSizeDp = 18)
                        Text(strings.onboardingLanguageTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        CompactIconBadge(icon = Icons.Default.Palette, accent = palette.blueSecondary, sizeDp = 32, iconSizeDp = 18)
                        Text(strings.onboardingThemeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        CompactIconBadge(icon = Icons.Default.Security, accent = palette.amberWarning, sizeDp = 32, iconSizeDp = 18)
                        Text(strings.permissionsSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    val snap = healthReport?.snapshot
                    PermissionActionRow(
                        icon = Icons.Default.QueryStats,
                        label = strings.permUsageAccess,
                        granted = snap?.hasUsageAccess == true,
                        testTag = "grant_usage_access_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.usageAccessSettingsIntent(context))
                        }
                    )
                    PermissionActionRow(
                        icon = Icons.Default.Layers,
                        label = strings.permOverlay,
                        granted = snap?.hasOverlayPermission == true,
                        testTag = "grant_overlay_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context))
                        }
                    )
                    PermissionActionRow(
                        icon = Icons.Default.Notifications,
                        label = strings.permNotifications,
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
                        icon = Icons.Default.BatteryChargingFull,
                        label = strings.permBattery,
                        granted = snap?.isBatteryOptimizationExempt == true,
                        testTag = "grant_battery_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))
            }

            com.example.ui.components.PinnedBottomActionDock {
                CommandPrimaryButton(
                    text = strings.onboardingConfirmBtn,
                    icon = Icons.Default.VerifiedUser,
                    onClick = onConfirmStrictActivation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("confirm_strict_onboarding_btn")
                )
            }
        }
    }
}

@Composable
private fun PermissionActionRow(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val accent = if (granted) palette.emeraldSuccess else palette.amberWarning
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
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Icon(icon, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = palette.textPrimary)
        }
        CommandTonalButton(
            text = if (granted) strings.permOk else strings.permGrant,
            accent = if (granted) palette.emeraldSuccess else palette.blueSecondary,
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        )
    }
}
