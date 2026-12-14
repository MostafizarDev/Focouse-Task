package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FixedScreenHeader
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

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.moreHubTitle,
            leadingIcon = Icons.Default.Apps,
            titleBlockBox = true,
            trailing = {
                StatusPill(text = "v${BuildConfig.VERSION_NAME}", accent = palette.tealPrimary)
            }
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                HubMenuCard(
                    title = strings.hubRewards,
                    badge = "${state.availableEntertainmentMinutes}m",
                    icon = Icons.Default.EmojiEvents,
                    accent = palette.amberWarning,
                    testTag = "hub_proof_rewards_card",
                    onClick = onOpenProofRewards
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubCoach,
                    badge = state.settings.coachLanguage.label,
                    icon = Icons.Default.Psychology,
                    accent = palette.tealPrimary,
                    testTag = "hub_ai_headmaster_card",
                    onClick = onOpenAiHeadmaster
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubReports,
                    badge = "${state.focusScore.totalScore}/100",
                    icon = Icons.Default.BarChart,
                    accent = palette.blueSecondary,
                    testTag = "hub_reports_card",
                    onClick = onOpenReports
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubSettings,
                    badge = state.settings.uiLanguage.label,
                    icon = Icons.Default.Settings,
                    accent = palette.emeraldSuccess,
                    testTag = "hub_settings_card",
                    onClick = onOpenSettings
                )
            }
            item {
                HubMenuCard(
                    title = strings.hubHelp,
                    badge = "Guide",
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
    badge: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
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
            CompactIconBadge(icon = icon, accent = accent, sizeDp = 44, iconSizeDp = 24)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            StatusPill(text = badge, accent = accent)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = accent)
        }
    }
}
