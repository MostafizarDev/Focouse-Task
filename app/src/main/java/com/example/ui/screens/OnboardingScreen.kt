package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.EnforcementHealthReport
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary

@Composable
fun OnboardingScreen(
    healthReport: EnforcementHealthReport?,
    onRefreshPermissions: () -> Unit,
    onConfirmStrictActivation: () -> Unit
) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                    .height(160.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_command_banner_1797142056385),
                    contentDescription = "Focus Commander command banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "FOCUS COMMANDER",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "RESPONSIBILITY FIRST, ENTERTAINMENT LATER",
                        style = MaterialTheme.typography.labelMedium,
                        color = TealPrimary
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = TealPrimary)
                        Text("Default Strict Discipline Profile", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Confirm your starting rules (editable anytime in Settings):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ProfileBullet("Discipline Mode", "STRICT (Mandatory tasks & proof-gated unlocks)")
                    ProfileBullet("UI Language", "English")
                    ProfileBullet("AI Headmaster & Voice", "Bengali (বাংলা) default + English bilingual support")
                    ProfileBullet("App Blocking Level", "MAXIMUM supported (UsageStats + Overlay guard)")
                    ProfileBullet("Proof System", "MIXED (Screenshot/Photo + Written Report + Confirm)")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = AmberWarning)
                        Text("Special Android Permissions", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Standard Android app blocking requires Usage Access and Display Over Other Apps. Without them, Focus Commander honestly reports PROTECTION DISABLED instead of pretending apps are blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        label = "2. Display Over Other Apps (blocking screen)",
                        granted = snap?.hasOverlayPermission == true,
                        testTag = "grant_overlay_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.overlaySettingsIntent(context))
                        }
                    )
                    PermissionActionRow(
                        label = "3. Notifications (reminders & persistent guard)",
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
                        label = "4. Battery Unrestricted (reduce background kills)",
                        granted = snap?.isBatteryOptimizationExempt == true,
                        testTag = "grant_battery_btn",
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.batteryOptimizationSettingsIntent(context))
                        }
                    )
                }
            }

            Button(
                onClick = onConfirmStrictActivation,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_strict_onboarding_btn")
            ) {
                Text(
                    text = "Confirm & Enable STRICT Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ProfileBullet(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PermissionActionRow(
    label: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (granted) EmeraldSuccess else AmberWarning,
                modifier = Modifier.size(18.dp)
            )
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Text(if (granted) "Granted" else "Open", style = MaterialTheme.typography.labelLarge)
        }
    }
}
