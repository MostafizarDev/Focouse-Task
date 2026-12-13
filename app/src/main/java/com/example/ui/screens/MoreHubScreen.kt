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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState

@Composable
fun MoreHubScreen(
    state: MainUiState,
    onOpenProofRewards: () -> Unit,
    onOpenAiHeadmaster: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelpAbout: () -> Unit = {}
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(6.dp)) }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.moreHubTitle, style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = strings.moreHubSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    StatusPill(text = "FOCUS MASTER", accent = palette.tealPrimary)
                }
            }

            item {
                HubMenuCard(
                    title = strings.hubRewards,
                    subtitle = "${state.availableEntertainmentMinutes}m earned today • ${state.proofRecords.size} proofs logged",
                    icon = Icons.Default.EmojiEvents,
                    accent = palette.amberWarning,
                    testTag = "hub_proof_rewards_card",
                    onClick = onOpenProofRewards
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubCoach,
                    subtitle = "Coach: ${state.settings.coachLanguage.label} • Voice TTS & Gemini",
                    icon = Icons.Default.Psychology,
                    accent = palette.tealPrimary,
                    testTag = "hub_ai_headmaster_card",
                    onClick = onOpenAiHeadmaster
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubReports,
                    subtitle = "Focus Score ${state.focusScore.totalScore}/100 • Daily Routine Alarms • App Usage",
                    icon = Icons.Default.BarChart,
                    accent = palette.blueSecondary,
                    testTag = "hub_reports_card",
                    onClick = onOpenReports
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubSettings,
                    subtitle = "${state.settings.appThemeStyle.label} • ${state.settings.uiLanguage.label} • Backup",
                    icon = Icons.Default.Settings,
                    accent = palette.emeraldSuccess,
                    testTag = "hub_settings_card",
                    onClick = onOpenSettings
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubHelp,
                    subtitle = "User manual • Version v${BuildConfig.VERSION_NAME} • Focus Master Studio",
                    icon = Icons.Default.MenuBook,
                    accent = palette.tealPrimary,
                    testTag = "hub_help_about_card",
                    onClick = onOpenHelpAbout
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HubMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    CommandGlassCard(
        borderColor = accent.copy(alpha = 0.28f),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = accent)
        }
    }
}
