package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.DateKeys
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import java.util.Calendar

@Composable
fun MorningMotivationCard(
    state: MainUiState,
    nowMillis: Long,
    onPlayMotivation: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
    val (bnQuote, enQuote) = remember(dayOfYear) { OfflineHeadmasterBank.dailyMotivationPair(dayOfYear) }

    val greeting = when (state.settings.uiLanguage) {
        UiLanguage.ENGLISH -> when {
            hour < 12 -> "Good Morning!"
            hour < 17 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
        UiLanguage.BANGLA -> when {
            hour < 12 -> "শুভ সকাল!"
            hour < 17 -> "শুভ দুপুর!"
            else -> "শুভ সন্ধ্যা!"
        }
        UiLanguage.BANGLISH -> when {
            hour < 12 -> "Shubho Sokal!"
            hour < 17 -> "Shubho Dupur!"
            else -> "Shubho Sondhya!"
        }
    }

    val rankLabel = when {
        state.focusScore.totalScore >= 85 && state.streakDays >= 7 -> "Grandmaster"
        state.focusScore.totalScore >= 70 -> "Commander"
        state.focusScore.totalScore >= 45 -> "Disciplined"
        else -> "Recruit"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.card),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.tealPrimary.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .testTag("morning_motivation_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.amberWarning)
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(text = "Rank: $rankLabel", accent = palette.tealPrimary)
            }
            Text(
                text = if (state.settings.uiLanguage == UiLanguage.ENGLISH) enQuote else bnQuote,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
            if (state.settings.uiLanguage != UiLanguage.BANGLA) {
                Text(
                    text = if (state.settings.uiLanguage == UiLanguage.ENGLISH) bnQuote else enQuote,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            CommandTonalButton(
                text = strings.listenMotivation,
                icon = Icons.Default.VolumeUp,
                accent = palette.tealPrimary,
                onClick = onPlayMotivation,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("play_motivation_btn")
            )
        }
    }
}

@Composable
fun DailyRoutineProgressCard(
    blocks: List<ScheduleBlockEntity>,
    activeBlock: ScheduleBlockEntity?,
    onOpenRoutineClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val todayKey = DateKeys.today()
    val totalCount = blocks.size
    val doneCount = blocks.count { it.completedDateKey == todayKey }
    val remainingCount = (totalCount - doneCount).coerceAtLeast(0)
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

    CommandGlassCard(
        onClick = onOpenRoutineClick,
        borderColor = palette.blueSecondary.copy(alpha = 0.4f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_routine_progress_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Alarm, contentDescription = null, tint = palette.blueSecondary)
                Text(
                    text = strings.dailyRoutineAlarms,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = if (totalCount == 0) "0%" else "${(progress * 100).toInt()}% ${strings.doneLabel}",
                accent = if (remainingCount == 0 && totalCount > 0) palette.emeraldSuccess else palette.blueSecondary
            )
        }
        Text(
            text = if (totalCount == 0) {
                "Tap to set your daily routine & voice wake-up alarms."
            } else {
                "$doneCount of $totalCount routine blocks done • $remainingCount remaining today"
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        if (totalCount > 0) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = if (remainingCount == 0) palette.emeraldSuccess else palette.blueSecondary,
                trackColor = palette.outline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
        if (activeBlock != null) {
            Text(
                text = "Current slot: ${activeBlock.title} (%02d:%02d–%02d:%02d)".format(
                    activeBlock.startHour,
                    activeBlock.startMinute,
                    activeBlock.endHour,
                    activeBlock.endMinute
                ),
                style = MaterialTheme.typography.labelSmall,
                color = palette.tealPrimary
            )
        }
    }
}
