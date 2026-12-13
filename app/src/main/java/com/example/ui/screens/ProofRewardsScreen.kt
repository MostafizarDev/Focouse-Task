package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BlockedAppEntity
import com.example.data.local.UserSettings
import com.example.domain.EntertainmentUnlockState
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProofRewardsScreen(
    state: MainUiState,
    onUseEntertainment: (Int, String) -> Unit,
    onToggleRewardQualifying: (BlockedAppEntity) -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val dateFormat = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.US) }
    val unlockState = state.entertainmentUnlockState
    val dailyCap = state.settings.maxDailyEntertainmentMinutes.coerceAtLeast(1)
    val bankProgress = (state.availableEntertainmentMinutes.toFloat() / dailyCap.toFloat()).coerceIn(0f, 1f)
    val qualifyingApps = remember(state.blockedApps) { state.blockedApps.filter { it.qualifiesForRewardUnlock } }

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
                Text(strings.hubRewards, style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Earn entertainment only after mandatory tasks pass proof checks and within permitted evening hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            // Entertainment Bank & Unlock Gate Card
            item {
                val (cardBg, accent) = when (unlockState) {
                    is EntertainmentUnlockState.Unlocked -> palette.emeraldContainer to palette.emeraldSuccess
                    is EntertainmentUnlockState.Locked -> palette.crimsonContainer to palette.crimsonError
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .testTag("entertainment_bank_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (unlockState is EntertainmentUnlockState.Unlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                    contentDescription = "Entertainment lock status",
                                    tint = accent
                                )
                                Text(
                                    text = if (unlockState is EntertainmentUnlockState.Unlocked) "ENTERTAINMENT UNLOCKED" else "ENTERTAINMENT LOCKED",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${state.availableEntertainmentMinutes}m / ${state.settings.maxDailyEntertainmentMinutes}m cap",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { bankProgress },
                            color = accent,
                            trackColor = palette.outline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        when (unlockState) {
                            is EntertainmentUnlockState.Locked -> {
                                Text(
                                    text = unlockState.reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }
                            is EntertainmentUnlockState.Unlocked -> {
                                Text(
                                    text = "Session limit: max ${unlockState.sessionCapMinutes}m per unlock. Choose a qualifying app to deduct reward minutes:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                                if (qualifyingApps.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        qualifyingApps.forEach { app ->
                                            val spendMin = minOf(10, unlockState.sessionCapMinutes).coerceAtLeast(1)
                                            CommandPrimaryButton(
                                                text = "Use ${spendMin}m on ${app.appLabel}",
                                                onClick = { onUseEntertainment(spendMin, app.appLabel) },
                                                modifier = Modifier.testTag("spend_ent_${app.packageName}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Reward Integrity Rules & Configurable Thresholds
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.card),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = palette.tealPrimary)
                            Text("Reward Conversion & Guardrails", style = MaterialTheme.typography.titleMedium)
                        }
                        val windowDesc = if (state.settings.enforceEntertainmentTimeWindow) {
                            "${state.settings.permittedEntertainmentStartHour}:00–${state.settings.permittedEntertainmentEndHour}:00"
                        } else {
                            "Anytime (after tasks)"
                        }
                        Text(
                            text = "Ratio: ${state.settings.focusMinutesPerRewardBlock}m focus -> ${state.settings.rewardMinutesPerBlock}m reward | Tasks clear bonus: +${state.settings.mandatoryTasksBonusMinutes}m | Window: $windowDesc",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("Strict (60->10m)", 60, 10),
                                Triple("Balanced (45->10m)", 45, 10),
                                Triple("Sprint (30->5m)", 30, 5)
                            ).forEach { (label, focusM, rewM) ->
                                FilterChip(
                                    selected = state.settings.focusMinutesPerRewardBlock == focusM && state.settings.rewardMinutesPerBlock == rewM,
                                    onClick = {
                                        onUpdateSettings {
                                            it.copy(
                                                focusMinutesPerRewardBlock = focusM,
                                                rewardMinutesPerBlock = rewM
                                            )
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daily Cap (${state.settings.maxDailyEntertainmentMinutes}m)", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(30, 45, 60).forEach { cap ->
                                    FilterChip(
                                        selected = state.settings.maxDailyEntertainmentMinutes == cap,
                                        onClick = { onUpdateSettings { it.copy(maxDailyEntertainmentMinutes = cap) } },
                                        label = { Text("${cap}m") }
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Permitted Window", style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = !state.settings.enforceEntertainmentTimeWindow,
                                    onClick = {
                                        onUpdateSettings { it.copy(enforceEntertainmentTimeWindow = false) }
                                    },
                                    label = { Text("Anytime") }
                                )
                                listOf(
                                    "19–22h" to (19 to 22),
                                    "20–22h" to (20 to 22),
                                    "18–21h" to (18 to 21)
                                ).forEach { (lbl, hrs) ->
                                    FilterChip(
                                        selected = state.settings.enforceEntertainmentTimeWindow &&
                                            state.settings.permittedEntertainmentStartHour == hrs.first &&
                                            state.settings.permittedEntertainmentEndHour == hrs.second,
                                        onClick = {
                                            onUpdateSettings {
                                                it.copy(
                                                    enforceEntertainmentTimeWindow = true,
                                                    permittedEntertainmentStartHour = hrs.first,
                                                    permittedEntertainmentEndHour = hrs.second
                                                )
                                            }
                                        },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Integrity invariant: AI cannot grant entertainment time, and duplicate focus session rewards are blocked transactionally.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.amberWarning
                        )
                    }
                }
            }

            // Qualifying Reward Apps
            if (state.blockedApps.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.card),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Apps Eligible for Reward Unlocks", style = MaterialTheme.typography.titleMedium)
                            state.blockedApps.take(6).forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(app.appLabel, style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = app.qualifiesForRewardUnlock,
                                        onCheckedChange = { onToggleRewardQualifying(app) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sub-tab switcher: Proof History | Reward Ledger | Override Audit
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Proof History (${state.proofRecords.size})") },
                        modifier = Modifier.testTag("tab_proof_history")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Reward Ledger (${state.rewardLedger.size})") },
                        modifier = Modifier.testTag("tab_reward_ledger")
                    )
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text("Overrides (${state.emergencyOverrides.size})") },
                        modifier = Modifier.testTag("tab_override_audit")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (state.proofRecords.isEmpty()) {
                        item {
                            EmptyAuditCard("No proof records submitted yet. Complete a task in My Tasks to log auditable evidence.")
                        }
                    } else {
                        items(state.proofRecords, key = { it.id }) { proof ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.card),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = palette.emeraldSuccess, modifier = Modifier.size(18.dp))
                                            Text(proof.taskTitle, style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text(
                                            text = dateFormat.format(Date(proof.submittedAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Text(
                                        text = "Submitted: ${proof.proofTypesSubmitted}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.tealPrimary
                                    )
                                    if (proof.writtenReport.isNotBlank()) {
                                        Text(proof.writtenReport, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (!proof.mediaUriString.isNullOrBlank()) {
                                        AsyncImage(
                                            model = proof.mediaUriString,
                                            contentDescription = "Proof evidence thumbnail for ${proof.taskTitle}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    if (!proof.aiAdvisoryNote.isNullOrBlank()) {
                                        Text(
                                            text = "AI Advisory Note: ${proof.aiAdvisoryNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (state.rewardLedger.isEmpty()) {
                        item {
                            EmptyAuditCard("No reward transactions yet. Finish a focus session or complete all mandatory tasks.")
                        }
                    } else {
                        items(state.rewardLedger, key = { it.id }) { entry ->
                            val isCredit = entry.minutesDelta >= 0
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.card),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.reason, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${entry.sourceType} • ${dateFormat.format(Date(entry.createdAtMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Text(
                                        text = if (isCredit) "+${entry.minutesDelta}m" else "${entry.minutesDelta}m",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCredit) palette.emeraldSuccess else palette.crimsonError,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.emergencyOverrides.isEmpty()) {
                        item {
                            EmptyAuditCard("Zero emergency overrides recorded. Keep your discipline record clean.")
                        }
                    } else {
                        items(state.emergencyOverrides, key = { it.id }) { ov ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.amberContainer.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.crimsonError.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = palette.crimsonError, modifier = Modifier.size(18.dp))
                                        Text("${ov.targetAppLabel} (+${ov.grantedMinutes}m emergency grace)", style = MaterialTheme.typography.titleSmall, color = palette.crimsonError)
                                    }
                                    Text("Reason: ${ov.reason}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "${dateFormat.format(Date(ov.createdAtMillis))} • Deducted 7 discipline pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun EmptyAuditCard(text: String) {
    val palette = LocalFocusPalette.current
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.card),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = palette.blueSecondary)
            Text(text, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}
