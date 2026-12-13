package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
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
    val pendingMandatory = state.tasks.filter { it.isMandatory && it.status != TaskStatus.COMPLETED.name }
    val nextTask = state.tasks.firstOrNull { it.status != TaskStatus.COMPLETED.name }
    val latestAlert = state.notifications.firstOrNull { !it.dismissed }
    val deadlineFormatter = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.US) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(6.dp)) }

            // Executive Header (clean spacing, never overlaps or wraps)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FOCUS MASTER",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                    val modeColor = when (state.settings.disciplineMode) {
                        DisciplineMode.STRICT -> palette.crimsonError
                        DisciplineMode.DEEP_FOCUS -> palette.amberWarning
                        DisciplineMode.NORMAL -> palette.tealPrimary
                    }
                    val modeShort = when (state.settings.disciplineMode) {
                        DisciplineMode.NORMAL -> "NORMAL"
                        DisciplineMode.STRICT -> "MID"
                        DisciplineMode.DEEP_FOCUS -> "HARD"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(
                            text = modeShort,
                            accent = modeColor,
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
            }

            // Active Focus Live Pill if Timer is running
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
                                Icon(Icons.Default.Timer, contentDescription = null, tint = palette.tealPrimary)
                                Column {
                                    Text(
                                        text = if (state.timer.isBreakPhase) "BREAK ACTIVE" else if (state.timer.isPaused) "FOCUS PAUSED" else "LIVE FOCUS SESSION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.tealPrimary
                                    )
                                    Text(state.timer.taskTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(clock, style = MaterialTheme.typography.headlineMedium, color = palette.tealPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Enforcement Health Status Banner
            item {
                val health = state.enforcementHealth
                val healthState = health?.state ?: EnforcementHealthState.PROTECTION_DISABLED
                val (bg, fg) = when (healthState) {
                    EnforcementHealthState.PROTECTION_ACTIVE -> palette.emeraldContainer to palette.emeraldSuccess
                    EnforcementHealthState.PROTECTION_DEGRADED -> palette.amberContainer to palette.amberWarning
                    EnforcementHealthState.PROTECTION_DISABLED -> palette.crimsonContainer to palette.crimsonError
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = bg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, fg.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .clickable { onOpenBlockerClick() }
                        .testTag("dashboard_health_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (healthState == EnforcementHealthState.PROTECTION_ACTIVE) Icons.Default.VerifiedUser else Icons.Default.WarningAmber,
                            contentDescription = "Enforcement health",
                            tint = fg
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(healthState.badgeText, style = MaterialTheme.typography.labelLarge, color = fg, fontWeight = FontWeight.Bold)
                            Text(
                                text = health?.issues?.firstOrNull() ?: health?.summary ?: "Tap to inspect blocker permissions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Hero Command Card (Midnight Commander / Selected Theme style)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.card),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.tealPrimary.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_natural_focus_banner_1797160570264),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = if (palette.isDark) 0.14f else 0.22f,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(palette.card.copy(alpha = 0.84f), palette.card.copy(alpha = 0.96f))
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                        drawArc(
                                            color = palette.outline,
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                        drawArc(
                                            brush = Brush.sweepGradient(listOf(palette.tealPrimary, palette.blueSecondary, palette.tealPrimary)),
                                            startAngle = -90f,
                                            sweepAngle = (completionPct / 100f) * 360f,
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
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(strings.dailyExecution, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text(
                                        text = "$completedTasks/$totalTasks ${strings.doneLabel} • $remainingTasks ${strings.pendingLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    Text(
                                        text = "Focus Score: ${state.focusScore.totalScore}/100",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.tealPrimary
                                    )
                                    LinearProgressIndicator(
                                        progress = { (state.focusScore.totalScore / 100f).coerceIn(0f, 1f) },
                                        color = palette.tealPrimary,
                                        trackColor = palette.outline,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }

                            if (activeScheduleBlock != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.canvas.copy(alpha = 0.65f))
                                        .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                                        .clickable { onOpenReportsClick() }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Now: ${activeScheduleBlock.title} (%02d:%02d–%02d:%02d)".format(
                                            activeScheduleBlock.startHour,
                                            activeScheduleBlock.startMinute,
                                            activeScheduleBlock.endHour,
                                            activeScheduleBlock.endMinute
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }

                            CommandPrimaryButton(
                                text = if (state.timer.isRunning) strings.resumeFocus else strings.startFocus,
                                icon = Icons.Default.PlayArrow,
                                onClick = onStartFocusClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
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
            }

            // Daily Good Morning & Motivation Briefing Card
            item {
                MorningMotivationCard(
                    state = state,
                    nowMillis = nowMillis,
                    onPlayMotivation = onPlayDailyMotivation
                )
            }

            // Unread Discipline Notification Alert (if any)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(latestAlert.title, style = MaterialTheme.typography.labelLarge, color = palette.amberWarning)
                                Text(latestAlert.message, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDismissAlert(latestAlert.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss alert")
                            }
                        }
                    }
                }
            }

            // Daily Routine Progress & Alarms Card
            item {
                DailyRoutineProgressCard(
                    blocks = state.scheduleBlocks,
                    activeBlock = activeScheduleBlock,
                    onOpenRoutineClick = onOpenRoutineClick
                )
            }

            // 4-Metric Bento Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = strings.focusToday,
                        value = "${state.todayFocusMinutes}m",
                        subtitle = "Goal: ${state.settings.dailyFocusGoalMinutes}m",
                        accent = palette.tealPrimary,
                        icon = Icons.Default.Timer,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsClick
                    )
                    MetricCard(
                        title = strings.socialUsage,
                        value = "${state.todaySocialMinutes}m",
                        subtitle = if (state.enforcementHealth?.snapshot?.hasUsageAccess == true) "Live UsageStats" else "Grant Usage Access",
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
                    MetricCard(
                        title = strings.currentStreak,
                        value = "${state.streakDays}d",
                        subtitle = "Discipline days",
                        accent = palette.emeraldSuccess,
                        icon = Icons.Default.LocalFireDepartment,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsClick
                    )
                    val entLabel = when (state.entertainmentUnlockState) {
                        is EntertainmentUnlockState.Unlocked -> "${state.availableEntertainmentMinutes}m Ready"
                        is EntertainmentUnlockState.Locked -> "Locked (${state.availableEntertainmentMinutes}m)"
                    }
                    MetricCard(
                        title = strings.entertainment,
                        value = entLabel,
                        subtitle = strings.hubRewards,
                        accent = if (state.entertainmentUnlockState is EntertainmentUnlockState.Unlocked) palette.emeraldSuccess else palette.amberWarning,
                        icon = Icons.Default.Bolt,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRewardsClick
                    )
                }
            }

            // Next Priority & Mandatory Queue
            item {
                CommandGlassCard(
                    onClick = onOpenTasksClick,
                    borderColor = if (nextTask?.isMandatory == true) palette.crimsonError.copy(alpha = 0.45f) else palette.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_task_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.nextPriorityTask, style = MaterialTheme.typography.labelMedium, color = palette.tealPrimary)
                        if (nextTask?.isMandatory == true) {
                            StatusPill(text = strings.mandatoryBadge, accent = palette.crimsonError)
                        }
                    }
                    if (nextTask != null) {
                        Text(nextTask.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Due: ${deadlineFormatter.format(Date(nextTask.deadlineMillis))} • Est ${nextTask.estimatedMinutes}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        if (pendingMandatory.size > 1) {
                            Text(
                                text = "+ ${pendingMandatory.size - 1} more mandatory task(s) blocking entertainment",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.amberWarning
                            )
                        }
                        CommandTonalButton(
                            text = strings.startTaskFocus,
                            icon = Icons.Default.PlayArrow,
                            accent = palette.tealPrimary,
                            onClick = { onQuickStartTaskFocus(nextTask) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.emeraldSuccess)
                            Text(strings.allTasksDone, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Quick Actions: AI Headmaster & Daily Progress Review / Schedule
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
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = palette.tealPrimary)
                        Text(strings.hubCoach, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "বাংলা ও English strict coaching",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    CommandGlassCard(
                        onClick = onOpenReportsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_daily_review_card")
                    ) {
                        Icon(Icons.Default.RateReview, contentDescription = null, tint = palette.blueSecondary)
                        Text(strings.tabRoutine, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${state.scheduleBlocks.size} blocks • 5-pt review",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
