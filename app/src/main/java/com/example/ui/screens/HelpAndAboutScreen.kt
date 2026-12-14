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
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette

@Composable
fun HelpAndAboutScreen() {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current

    val stepIcons = listOf(
        Icons.Default.BatteryChargingFull,
        Icons.Default.Shield,
        Icons.Default.Alarm,
        Icons.Default.CheckCircle,
        Icons.Default.Security
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.helpTitle,
            subtitle = strings.helpSubtitle,
            leadingIcon = Icons.Default.Info,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.tealPrimary)
                        Text(strings.helpGuideTitle, style = MaterialTheme.typography.titleLarge)
                    }

                    strings.helpGuideSteps.forEachIndexed { idx, step ->
                        if (idx > 0) HorizontalDivider(color = palette.outline)
                        GuideStep(
                            icon = stepIcons.getOrElse(idx) { Icons.Default.Info },
                            title = step.title,
                            body = step.body
                        )
                    }

                    CommandTonalButton(
                        text = strings.helpBatteryBtn,
                        icon = Icons.Default.BatteryChargingFull,
                        accent = palette.tealPrimary,
                        onClick = {
                            context.startActivity(EnforcementHealthEvaluator.appDetailsSettingsIntent(context))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = palette.blueSecondary)
                        Text(strings.helpAboutTitle, style = MaterialTheme.typography.titleLarge)
                    }
                    AboutInfoRow(strings.helpAboutAppLabel, "FOCUS MASTER")
                    AboutInfoRow(strings.helpAboutVersionLabel, "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                    AboutInfoRow(strings.helpAboutDevLabel, "Focus Master Studio")
                    AboutInfoRow(strings.helpAboutPhilosophyLabel, strings.helpAboutPhilosophyValue)
                    AboutInfoRow(strings.helpAboutPrivacyLabel, strings.helpAboutPrivacyValue)
                }
            }

            item {
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = palette.amberWarning)
                        Text(strings.helpHistoryTitle, style = MaterialTheme.typography.titleLarge)
                    }
                    ChangelogEntry(
                        version = "v${BuildConfig.VERSION_NAME}",
                        accent = palette.emeraldSuccess,
                        notes = strings.helpHistoryCurrentNotes
                    )
                    HorizontalDivider(color = palette.outline)
                    ChangelogEntry(
                        version = "v2.0.0",
                        accent = palette.tealPrimary,
                        notes = strings.helpHistoryPrevNotes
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
