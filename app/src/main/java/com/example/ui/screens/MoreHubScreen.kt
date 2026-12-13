package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MainUiState

@Composable
fun MoreHubScreen(
    state: MainUiState,
    onOpenProofRewards: () -> Unit,
    onOpenAiHeadmaster: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit
) {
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
                Text("Command Modules", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Proof & Rewards, AI Headmaster, Progress Reports & Schedule, and Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                HubMenuCard(
                    title = "Proof & Rewards",
                    subtitle = "${state.availableEntertainmentMinutes}m earned today • ${state.proofRecords.size} proofs logged",
                    icon = Icons.Default.EmojiEvents,
                    accent = AmberWarning,
                    testTag = "hub_proof_rewards_card",
                    onClick = onOpenProofRewards
                )
            }
            item {
                HubMenuCard(
                    title = "AI Headmaster",
                    subtitle = "Coach: ${state.settings.coachLanguage.label} • Voice TTS & Gemini",
                    icon = Icons.Default.Psychology,
                    accent = TealPrimary,
                    testTag = "hub_ai_headmaster_card",
                    onClick = onOpenAiHeadmaster
                )
            }
            item {
                HubMenuCard(
                    title = "Progress Reports & Daily Log",
                    subtitle = "Focus Score ${state.focusScore.totalScore}/100 • Daily Schedule • Charts",
                    icon = Icons.Default.BarChart,
                    accent = BlueSecondary,
                    testTag = "hub_reports_card",
                    onClick = onOpenReports
                )
            }
            item {
                HubMenuCard(
                    title = "Settings & Cloud Sync",
                    subtitle = "${state.settings.disciplineMode.title} • Permissions • Backup",
                    icon = Icons.Default.Settings,
                    accent = EmeraldSuccess,
                    testTag = "hub_settings_card",
                    onClick = onOpenSettings
                )
            }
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
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
