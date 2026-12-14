package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TaskEntity
import com.example.domain.EntertainmentUnlockState
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.TaskStatus
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.IconTagChip
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: MainUiState,
    onStartFocusClick: () -> Unit,
    onOpenTasksClick: () -> Unit,
    onOpenBlockerClick: () -> Unit,
    onOpenRewardsClick: () -> Unit,
    onOpenHeadmasterClick: () -> Unit,
    onOpenReportsClick: () -> Unit,
    onOpenHelpClick: () -> Unit = {},
    onOpenRoutineClick: () -> Unit = onOpenReportsClick,
    onPlayDailyMotivation: () -> Unit = {},
    onQuickStartTaskFocus: (TaskEntity) -> Unit = { onStartFocusClick() },
    onDismissAlert: (Long) -> Unit = {}
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val dateStr = remember(nowMillis) {
        SimpleDateFormat("EEE, MMM dd • hh:mm a", Locale.US).format(Date(nowMillis))
    }
    val activeScheduleBlock = remember(nowMillis, state.scheduleBlocks) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minsOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        state.scheduleBlocks.firstOrNull { blk ->
            val start = blk.startHour * 60 + blk.startMinute
            val end = blk.endHour * 60 + blk.endMinute
            minsOfDay in start until end
        }
    }

    val totalTasks = state.tasks.size
    val completedTasks = state.tasks.count { it.status == TaskStatus.COMPLETED.name }
    val remainingTasks = totalTasks - completedTasks
    val completionPct = if (totalTasks == 0) 0 else ((completedTasks * 100f) / totalTasks).toInt()
    val nextTask = state.tasks.firstOrNull { it.status != TaskStatus.COMPLETED.name }
    val latestAlert = state.notifications.firstOrNull { !it.dismissed }
    val deadlineFormatter = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    val modeColor = when (state.settings.disciplineMode) {
        DisciplineMode.STRICT -> palette.crimsonError
        DisciplineMode.DEEP_FOCUS -> palette.amberWarning
        DisciplineMode.NORMAL -> palette.tealPrimary
    }
    val modeShort = when (state.settings.disciplineMode) {
        DisciplineMode.NORMAL -> "NORMAL"
        DisciplineMode.STRICT -> "STRICT"
        DisciplineMode.DEEP_FOCUS -> "HARD"
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = "FOCUS MASTER",
            subtitle = dateStr,
            leadingDrawableRes = R.drawable.ic_focus_master_icon_1797180881458,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StatusPill(
                        text = modeShort,
                        accent = modeColor,
                        icon = Icons.Default.Shield,
                        modifier = Modifier.clickable { onOpenBlockerClick() }
                    )
                    IconButton(
                        onClick = onOpenHelpClick,
                        modifier = Modifier.testTag("dashboard_help_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Help,
                            contentDescription = strings.helpTitle,
                            tint = palette.tealPrimary
                        )
                    }
                }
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

            // Active Focus Live Pill
            if (state.timer.isRunning || state.timer.isBreakPhase) {
                item {
                    val rem = if (state.timer.isBreakPhase) state.timer.breakRemainingSeconds else state.timer.remainingSeconds
                    val clock = "%02d:%02d".format(rem / 60, rem % 60)
                    CommandGlassCard(
                        borderColor = palette.tealPrimary.copy(alpha = 0.7f),
                        onClick = onStartFocusClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompactIconBadge(
                                    icon = Icons.Default.Timer,
                                    accent = palette.tealPrimary,
                                    sizeDp = 38,
                                    iconSizeDp = 20
                                )
                                Text(
                                    text = state.timer.taskTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = clock,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.tealPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Sleek Single-Row Enforcement Shield Bar
            item {
                val healthState = state.enforcementHealth?.state ?: EnforcementHealthState.PROTECTION_DISABLED
                val (bg, fg) = when (healthState) {
                    EnforcementHealthState.PROTECTION_ACTIVE -> palette.emeraldContainer to palette.emeraldSuccess
                    EnforcementHealthState.PROTECTION_DEGRADED -> palette.amberContainer to palette.amberWarning
                    EnforcementHealthState.PROTECTION_DISABLED -> palette.crimsonContainer to palette.crimsonError
                }
                val shortLabel = when (healthState) {
                    EnforcementHealthState.PROTECTION_ACTIVE -> "ACTIVE"
                    EnforcementHealthState.PROTECTION_DEGRADED -> "DEGRADED"
                    EnforcementHealthState.PROTECTION_DISABLED -> "OFF"
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = bg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, fg.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .clickable { onOpenBlockerClick() }
                        .testTag("dashboard_health_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (healthState == EnforcementHealthState.PROTECTION_ACTIVE) Icons.Default.VerifiedUser else Icons.Default.WarningAmber,
                                contentDescription = "Enforcement health",
                                tint = fg,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.appBlockerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(text = shortLabel, accent = fg)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Visual Hero Progress Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.card),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.tealPrimary.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_natural_focus_banner_1797160570264),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = if (palette.isDark) 0.14f else 0.2f,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(palette.card.copy(alpha = 0.85f), palette.card.copy(alpha = 0.96f))
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                val animatedSweep by animateFloatAsState(
                                    targetValue = (completionPct / 100f) * 360f,
                                    animationSpec = tween(durationMillis = 550),
                                    label = "dash_completion_sweep"
                                )
                                val animatedScoreBar by animateFloatAsState(
                                    targetValue = (state.focusScore.totalScore / 100f).coerceIn(0f, 1f),
                                    animationSpec = tween(durationMillis = 550),
                                    label = "dash_score_bar"
                                )
                                Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                        drawArc(palette.outline, 0f, 360f, false, style = stroke)
                                        drawArc(
                                            brush = Brush.sweepGradient(listOf(palette.tealPrimary, palette.blueSecondary, palette.tealPrimary)),
                                            startAngle = -90f,
                                            sweepAngle = animatedSweep,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                    Text(
                                        text = "$completionPct%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(strings.dailyExecution, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        IconTagChip(
                                            icon = Icons.Default.Bolt,
                                            label = "${state.focusScore.totalScore}/100",
                                            accent = palette.tealPrimary
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconTagChip(
                                            icon = Icons.Default.CheckCircle,
                                            label = "$completedTasks ${strings.doneLabel}",
                                            accent = palette.emeraldSuccess
                                        )
                                        IconTagChip(
                                            icon = Icons.Default.HourglassTop,
                                            label = "$remainingTasks ${strings.pendingLabel}",
                                            accent = palette.amberWarning
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { animatedScoreBar },
                                        color = palette.tealPrimary,
                                        trackColor = palette.outline,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Icon-First Morning Motivation Card
            item {
                MorningMotivationCard(
                    state = state,
                    nowMillis = nowMillis,
                    onPlayMotivation = onPlayDailyMotivation
                )
            }

            // Alert (only when present)
            if (latestAlert != null) {
                item {
                    CommandGlassCard(
                        borderColor = palette.amberWarning.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.amberWarning)
                            Text(
                                text = latestAlert.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.amberWarning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDismissAlert(latestAlert.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss alert")
                            }
                        }
                    }
                }
            }

            // Routine Progress Bar Card
            item {
                DailyRoutineProgressCard(
                    blocks = state.scheduleBlocks,
                    activeBlock = activeScheduleBlock,
                    onOpenRoutineClick = onOpenRoutineClick
                )
            }

            // 4-Metric Visual Icon Bento Grid (No Text Clutter)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconMetricTile(
                        title = strings.focusToday,
                        value = "${state.todayFocusMinutes}m",
                        accent = palette.tealPrimary,
                        icon = Icons.Default.Timer,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsClick
                    )
                    IconMetricTile(
                        title = strings.socialUsage,
                        value = "${state.todaySocialMinutes}m",
                        accent = if (state.todaySocialMinutes > 30) palette.crimsonError else palette.blueSecondary,
                        icon = Icons.Default.Shield,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBlockerClick
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconMetricTile(
                        title = strings.currentStreak,
                        value = "${state.streakDays}d",
                        accent = palette.emeraldSuccess,
                        icon = Icons.Default.LocalFireDepartment,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsClick
                    )
                    val isUnlocked = state.entertainmentUnlockState is EntertainmentUnlockState.Unlocked
                    IconMetricTile(
                        title = strings.entertainment,
                        value = "${state.availableEntertainmentMinutes}m",
                        accent = if (isUnlocked) palette.emeraldSuccess else palette.amberWarning,
                        icon = if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRewardsClick
                    )
                }
            }

            // Compact Next Priority Task Card
            item {
                CommandGlassCard(
                    onClick = onOpenTasksClick,
                    borderColor = if (nextTask?.isMandatory == true) palette.crimsonError.copy(alpha = 0.45f) else palette.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_task_card")
                ) {
                    if (nextTask != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactIconBadge(
                                icon = Icons.Default.Checklist,
                                accent = if (nextTask.isMandatory) palette.crimsonError else palette.tealPrimary,
                                sizeDp = 42,
                                iconSizeDp = 22
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = nextTask.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (nextTask.isMandatory) {
                                        StatusPill(text = strings.mandatoryBadge, accent = palette.crimsonError)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconTagChip(
                                        icon = Icons.Default.Schedule,
                                        label = deadlineFormatter.format(Date(nextTask.deadlineMillis)),
                                        accent = palette.textSecondary
                                    )
                                    IconTagChip(
                                        icon = Icons.Default.Timer,
                                        label = "${nextTask.estimatedMinutes}m",
                                        accent = palette.blueSecondary
                                    )
                                }
                            }
                            Surface(
                                color = palette.tealPrimary,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { onQuickStartTaskFocus(nextTask) }
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = strings.startTaskFocus,
                                        tint = palette.onPrimaryAccent
                                    )
                                }
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompactIconBadge(icon = Icons.Default.CheckCircle, accent = palette.emeraldSuccess)
                            Text(strings.allTasksDone, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Sleek 2-Tile Icon Shortcuts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CommandGlassCard(
                        onClick = onOpenHeadmasterClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_ai_coach_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompactIconBadge(icon = Icons.Default.Psychology, accent = palette.tealPrimary, sizeDp = 38, iconSizeDp = 20)
                            Text(strings.hubCoach, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    CommandGlassCard(
                        onClick = onOpenReportsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_daily_review_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompactIconBadge(icon = Icons.Default.RateReview, accent = palette.blueSecondary, sizeDp = 38, iconSizeDp = 20)
                            Text(strings.tabRoutine, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }

        // Fixed Bottom Quick-Command Dock
        PinnedBottomActionDock {
            CommandPrimaryButton(
                text = if (state.timer.isRunning) strings.resumeFocus else strings.startFocus,
                icon = Icons.Default.PlayArrow,
                onClick = onStartFocusClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("start_focus_button")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CommandTonalButton(
                    text = strings.tasksShort,
                    icon = Icons.Default.Checklist,
                    accent = palette.blueSecondary,
                    onClick = onOpenTasksClick,
                    modifier = Modifier.weight(1f)
                )
                CommandTonalButton(
                    text = strings.coachShort,
                    icon = Icons.Default.Psychology,
                    accent = palette.tealPrimary,
                    onClick = onOpenHeadmasterClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun IconMetricTile(
    title: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    CommandGlassCard(
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.28f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactIconBadge(icon = icon, accent = accent, sizeDp = 40, iconSizeDp = 22)
            Column(modifier = Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(title, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
