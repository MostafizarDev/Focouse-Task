package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.IconTagChip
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
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
        UiLanguage.BANGLA -> when {
            hour < 12 -> "শুভ সকাল"
            hour < 17 -> "শুভ দুপুর"
            else -> "শুভ সন্ধ্যা"
        }
        UiLanguage.BANGLISH -> when {
            hour < 12 -> "শুভ সকাল! Good Morning"
            hour < 17 -> "শুভ দুপুর! Focus Time"
            else -> "শুভ সন্ধ্যা! Evening Review"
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
            .border(1.dp, palette.tealPrimary.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
            .testTag("morning_motivation_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompactIconBadge(
                icon = Icons.Default.AutoAwesome,
                accent = palette.amberWarning,
                sizeDp = 42,
                iconSizeDp = 22
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusPill(
                        text = rankLabel,
                        accent = palette.tealPrimary,
                        icon = Icons.Default.MilitaryTech
                    )
                }
                Text(
                    text = if (state.settings.uiLanguage == UiLanguage.ENGLISH) enQuote else bnQuote,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = palette.tealContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("play_motivation_btn")
            ) {
                IconButton(
                    onClick = onPlayMotivation,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = strings.listenMotivation,
                        tint = palette.tealPrimary
                    )
                }
            }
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
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
    val accent = if (doneCount == totalCount && totalCount > 0) palette.emeraldSuccess else palette.blueSecondary

    CommandGlassCard(
        onClick = onOpenRoutineClick,
        borderColor = accent.copy(alpha = 0.38f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_routine_progress_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactIconBadge(
                icon = Icons.Default.Alarm,
                accent = accent,
                sizeDp = 38,
                iconSizeDp = 20
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.dailyRoutineAlarms,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        text = "$doneCount/$totalCount",
                        accent = accent
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = palette.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
        if (activeBlock != null) {
            IconTagChip(
                icon = Icons.Default.Schedule,
                label = "${activeBlock.title} • %02d:%02d–%02d:%02d".format(
                    activeBlock.startHour,
                    activeBlock.startMinute,
                    activeBlock.endHour,
                    activeBlock.endMinute
                ),
                accent = palette.tealPrimary
            )
        }
    }
}
