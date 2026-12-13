package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.blocker.EnforcementHealthEvaluator
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette

@Composable
fun HelpAndAboutScreen() {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current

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
                        Text(strings.helpTitle, style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = strings.helpSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    StatusPill(text = "v${BuildConfig.VERSION_NAME}", accent = palette.tealPrimary)
                }
            }

            // Total Guideline
            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.tealPrimary)
                        Text("Complete App Guideline", style = MaterialTheme.typography.titleLarge)
                    }

                    GuideStep(
                        icon = Icons.Default.BatteryChargingFull,
                        title = "1. Permissions & Battery Setup (Important)",
                        body = "Grant Usage Access and Display Over Other Apps in App Blocker. If you cannot find FOCUS MASTER in the Battery Optimization list, tap 'Open App Info → Battery' and select 'Unrestricted' (or switch the battery list dropdown from 'Not optimized' to 'All apps')."
                    )
                    HorizontalDivider(color = palette.outline)
                    GuideStep(
                        icon = Icons.Default.Shield,
                        title = "2. App Blocker, Bank Safety & Emergency Override",
                        body = "ONLY the apps you toggle ON in App Blocker are restricted. All Banking & MFS apps (UCB, City Bank, Dutch-Bangla / NexusPay, bKash, Nagad, etc.) and ChatGPT / Gmail / WhatsApp stay safe. On any blocked screen, tapping 'Emergency Override (Logged)' lets you write a brief reason for a logged 5-minute emergency unlock."
                    )
                    HorizontalDivider(color = palette.outline)
                    GuideStep(
                        icon = Icons.Default.Alarm,
                        title = "3. Daily Routine, Alarms & Progress",
                        body = "Open More → Progress Reports & Log → Daily Routine & Alarms to schedule your day with exact hours and minutes. When an alarm time arrives, FOCUS MASTER rings and speaks your Bengali/English instruction."
                    )
                    HorizontalDivider(color = palette.outline)
                    GuideStep(
                        icon = Icons.Default.CheckCircle,
                        title = "4. Tasks, Proof & Reward Unlock",
                        body = "Complete tasks with proof (screenshot, camera photo, written report, or completed Focus Session) to earn entertainment minutes. Check the Proof Checklist inside Verify to see each required proof item clearly."
                    )
                    HorizontalDivider(color = palette.outline)
                    GuideStep(
                        icon = Icons.Default.Security,
                        title = "5. Themes, Languages & Modes",
                        body = "• Switch between 5 Color Themes (Midnight Commander, Ocean Slate, Forest Night, Natural Daylight, Warm Sunrise) and English / বাংলা / Banglish UI anytime in More → Settings.\n• Modes: Normal (Focus Timer only), Mid/Strict (Proof-gated), Hard/Deep Focus (Strictest guard)."
                    )

                    CommandTonalButton(
                        text = "Open App Info → Battery Settings",
                        icon = Icons.Default.BatteryChargingFull,
                        accent = palette.tealPrimary,
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // About, Version & Developer Name
            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = palette.blueSecondary)
                        Text("About & Developer", style = MaterialTheme.typography.titleLarge)
                    }
                    AboutInfoRow("Application", "FOCUS MASTER")
                    AboutInfoRow("Version", "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                    AboutInfoRow("Developer", "Focus Master Studio")
                    AboutInfoRow("Core Philosophy", "Responsibility First, Entertainment Later")
                    AboutInfoRow("Privacy Guarantee", "Zero access to banking apps; proof media stays strictly on-device")
                }
            }

            // Update History
            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = palette.amberWarning)
                        Text("Update History", style = MaterialTheme.typography.titleLarge)
                    }
                    ChangelogEntry(
                        version = "v2.1.0 (Current)",
                        accent = palette.emeraldSuccess,
                        notes = "• 5 selectable color themes (Midnight Commander, Ocean Slate, Forest Night, Natural Daylight, Warm Sunrise).\n" +
                            "• Full Bangla (বাংলা), English & Banglish UI language selector across onboarding, dashboard, blocker, and settings.\n" +
                            "• Persistent screenshot proof upload fix + live Proof Checklist & quick Start Focus shortcut.\n" +
                            "• Working in-overlay Emergency Override (5-minute logged unlock) for Realme & Android devices.\n" +
                            "• Redesigned Dashboard & header spacing so pills and buttons never wrap or truncate."
                    )
                    HorizontalDivider(color = palette.outline)
                    ChangelogEntry(
                        version = "v2.0.0",
                        accent = palette.tealPrimary,
                        notes = "• Simple natural FOCUS MASTER launcher logo & bank/MFS exclusions (UCB, City Bank, Dutch-Bangla, bKash, Nagad).\n" +
                            "• Custom Daily Routine alarms with spoken prompts, Daily Good Morning motivation, and per-app usage report."
                    )
                    HorizontalDivider(color = palette.outline)
                    ChangelogEntry(
                        version = "v1.2.0",
                        accent = palette.blueSecondary,
                        notes = "• WhatsApp & urgent messaging protection across Focus & Deep Focus."
                    )
                    HorizontalDivider(color = palette.outline)
                    ChangelogEntry(
                        version = "v1.0.0",
                        accent = palette.amberWarning,
                        notes = "• Initial release with Strict Discipline Mode, UsageStats + Overlay guard, Proof System, and AI Headmaster."
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun GuideStep(icon: ImageVector, title: String, body: String) {
    val palette = LocalFocusPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.padding(top = 2.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.6f))
    }
}

@Composable
private fun ChangelogEntry(version: String, accent: Color, notes: String) {
    val palette = LocalFocusPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusPill(text = version, accent = accent)
        Text(notes, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    }
}
