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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.EntertainmentUnlockState
import com.example.model.EnforcementHealthState
import com.example.model.TaskStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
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
    onOpenReportsClick: () -> Unit
) {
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
    val totalTasks = state.tasks.size
    val completedTasks = state.tasks.count { it.status == TaskStatus.COMPLETED.name }
    val remainingTasks = totalTasks - completedTasks
    val completionPct = if (totalTasks == 0) 0 else ((completedTasks * 100f) / totalTasks).toInt()
    val nextTask = state.tasks.firstOrNull { it.status != TaskStatus.COMPLETED.name }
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

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "FOCUS COMMANDER",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ModePill(text = state.settings.disciplineMode.title)
                }
            }

            // Enforcement Health Status Banner
            item {
                val health = state.enforcementHealth
                val healthState = health?.state ?: EnforcementHealthState.PROTECTION_DISABLED
                val (bg, fg) = when (healthState) {
                    EnforcementHealthState.PROTECTION_ACTIVE -> EmeraldContainer to EmeraldSuccess
                    EnforcementHealthState.PROTECTION_DEGRADED -> AmberContainer to AmberWarning
                    EnforcementHealthState.PROTECTION_DISABLED -> CrimsonContainer to CrimsonError
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = bg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, fg.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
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
                            Text(healthState.badgeText, style = MaterialTheme.typography.labelLarge, color = fg)
                            Text(
                                text = health?.issues?.firstOrNull() ?: health?.summary ?: "Tap to inspect blocker permissions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Hero Command Card with Completion Ring + START FOCUS
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(20.dp))
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_command_banner_1797142056385),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.22f,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                            drawArc(
                                                color = NavyOutline,
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = stroke
                                            )
                                            drawArc(
                                                color = TealPrimary,
                                                startAngle = -90f,
                                                sweepAngle = (completionPct / 100f) * 360f,
                                                useCenter = false,
                                                style = stroke
                                            )
                                        }
                                        Text(
                                            text = "$completionPct%",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Daily Completion", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "$completedTasks of $totalTasks tasks done • $remainingTasks left",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Focus Score: ${state.focusScore.totalScore}/100",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BlueSecondary
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onStartFocusClick,
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("start_focus_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = if (state.timer.isRunning) "RESUME ACTIVE FOCUS" else "START FOCUS",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4-Metric Bento Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Focus Today",
                        value = "${state.todayFocusMinutes}m",
                        subtitle = "Goal: ${state.settings.dailyFocusGoalMinutes}m",
                        accent = TealPrimary,
                        icon = Icons.Default.Timer,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsClick
                    )
                    MetricCard(
                        title = "Social Usage",
                        value = "${state.todaySocialMinutes}m",
                        subtitle = if (state.enforcementHealth?.snapshot?.hasUsageAccess == true) "Real UsageStats" else "Grant Usage Access",
                        accent = if (state.todaySocialMinutes > 30) CrimsonError else BlueSecondary,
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
                        title = "Current Streak",
                        value = "${state.streakDays}d",
                        subtitle = "Consistency days",
                        accent = EmeraldSuccess,
                        icon = Icons.Default.LocalFireDepartment,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReportsClick
                    )
                    val entLabel = when (state.entertainmentUnlockState) {
                        is EntertainmentUnlockState.Unlocked -> "${state.availableEntertainmentMinutes}m Ready"
                        is EntertainmentUnlockState.Locked -> "Locked (${state.availableEntertainmentMinutes}m)"
                    }
                    MetricCard(
                        title = "Entertainment",
                        value = entLabel,
                        subtitle = "Proof & Rewards",
                        accent = if (state.entertainmentUnlockState is EntertainmentUnlockState.Unlocked) EmeraldSuccess else AmberWarning,
                        icon = Icons.Default.Bolt,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRewardsClick
                    )
                }
            }

            // Next Task & Deadline
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
                        .clickable { onOpenTasksClick() }
                        .testTag("next_task_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("NEXT PRIORITY TASK", style = MaterialTheme.typography.labelMedium, color = TealPrimary)
                            if (nextTask?.isMandatory == true) {
                                Text("MANDATORY", style = MaterialTheme.typography.labelSmall, color = CrimsonError)
                            }
                        }
                        if (nextTask != null) {
                            Text(nextTask.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Deadline: ${deadlineFormatter.format(Date(nextTask.deadlineMillis))} • Est ${nextTask.estimatedMinutes}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                                Text("All tasks completed! Add a growth task in My Tasks.", style = MaterialTheme.typography.bodyMedium)
                            }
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
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
                            .clickable { onOpenHeadmasterClick() }
                            .testTag("dashboard_ai_coach_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = TealPrimary)
                            Text("AI Headmaster", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "বাংলা ও English strict coaching",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
                            .clickable { onOpenReportsClick() }
                            .testTag("dashboard_daily_review_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.RateReview, contentDescription = null, tint = BlueSecondary)
                            Text("Daily Log & Schedule", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${state.scheduleBlocks.size} blocks • 5-pt review",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ModePill(text: String) {
    Surface(
        color = CrimsonContainer,
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, CrimsonError.copy(alpha = 0.5f), RoundedCornerShape(50))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = CrimsonError,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        modifier = modifier
            .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
