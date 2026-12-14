package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.DateKeys
import com.example.model.TaskCategory
import com.example.model.TaskStatus
import com.example.reports.ScoreCardGenerator
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.FixedSegmentedTabBar
import com.example.ui.components.InstalledAppIconBadge
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.launch

@Composable
fun ReportsAndLogsScreen(
    state: MainUiState,
    initialTab: Int = 0,
    onSaveDailyLog: (String, String, Int, Int, String) -> Unit,
    onSaveScheduleBlock: (ScheduleBlockEntity, Boolean) -> Boolean,
    onToggleRoutineDoneToday: (ScheduleBlockEntity) -> Unit,
    onTestRoutineVoice: (ScheduleBlockEntity) -> Unit,
    onDeleteScheduleBlock: (Long) -> Unit,
    onRefreshUsage: () -> Unit,
    onCreateFallbackTask: (String, TaskCategory) -> Unit
) {
    val strings = LocalAppStrings.current
    var activeTab by remember { mutableIntStateOf(initialTab) }
    androidx.compose.runtime.LaunchedEffect(initialTab) {
        activeTab = initialTab
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.reportsTitle,
            leadingIcon = Icons.Default.BarChart,
            titleBlockBox = true,
            bottomContent = {
                FixedSegmentedTabBar(
                    tabs = listOf(strings.tabAnalytics, strings.tabDailyLog, strings.tabRoutine),
                    icons = listOf(Icons.Default.BarChart, Icons.Default.Edit, Icons.Default.Add),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it },
                    testTags = listOf("reports_tab_analytics", "reports_tab_daily_log", "reports_tab_schedule")
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            when (activeTab) {
                0 -> AnalyticsSubView(state = state, onRefreshUsage = onRefreshUsage)
                1 -> DailyLogSubView(state = state, onSaveDailyLog = onSaveDailyLog)
                else -> RoutineScheduleSubView(
                    state = state,
                    onSaveScheduleBlock = onSaveScheduleBlock,
                    onToggleRoutineDoneToday = onToggleRoutineDoneToday,
                    onTestRoutineVoice = onTestRoutineVoice,
                    onDeleteScheduleBlock = onDeleteScheduleBlock,
                    onCreateFallbackTask = onCreateFallbackTask
                )
            }
        }
    }
}

@Composable
private fun AnalyticsSubView(
    state: MainUiState,
    onRefreshUsage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var periodDays by remember { mutableIntStateOf(7) }
    val dayKeys = remember(periodDays) { DateKeys.lastNDays(periodDays) }

    val chartPoints = remember(dayKeys, state.sessions, state.allUsage, state.dailyLogs) {
        dayKeys.map { key ->
            val sessionMin = (state.sessions.filter { DateKeys.fromMillis(it.startedAtMillis) == key }
                .sumOf { it.actualFocusedSeconds } / 60L).toInt()
            val logFocus = state.dailyLogs.firstOrNull { it.dateKey == key }?.focusedWorkMinutes ?: 0
            val focusMin = maxOf(sessionMin, logFocus)

            val usageSocial = state.allUsage.filter { it.dateKey == key && it.isSocialOrEntertainment }
                .sumOf { it.foregroundMinutes }
            val logSocial = state.dailyLogs.firstOrNull { it.dateKey == key }?.socialMediaWastedMinutes ?: 0
            val socialMin = maxOf(usageSocial, logSocial)
            Triple(key.takeLast(5), focusMin, socialMin)
        }
    }

    val totalCompletedTasks = state.tasks.count { it.status == TaskStatus.COMPLETED.name }
    val overdueTasks = state.tasks.count { it.status == TaskStatus.OVERDUE.name }
    val score = state.focusScore

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Daily", 7 to "Weekly", 30 to "Monthly").forEach { (days, label) ->
                    FilterChip(
                        selected = periodDays == days,
                        onClick = { periodDays = days },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Transparent Focus Score Breakdown + Share Score Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.scoreBreakdownTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${score.totalScore} / 100",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.tealPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    ScoreRow("${strings.doneLabel} (max 45)", score.taskCompletionPoints, 45, palette.tealPrimary)
                    ScoreRow("${strings.focusToday} (max 35)", score.focusTimePoints, 35, palette.blueSecondary)
                    ScoreRow("Discipline (max 20)", score.disciplinePoints, 20, palette.emeraldSuccess)
                    Text(score.explanation, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    CommandTonalButton(
                        text = strings.shareScoreCardBtn,
                        icon = Icons.Default.Share,
                        accent = palette.tealPrimary,
                        onClick = {
                            scope.launch {
                                ScoreCardGenerator.generateAndShareScoreCard(context, state, strings)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_score_card_btn")
                    )
                }
            }
        }

        // Compose Canvas Chart: Focus vs Social Minutes
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Focus (Teal) vs. Social Media (Red)", style = MaterialTheme.typography.titleMedium)
                    val displayBars = chartPoints.takeLast(7)
                    val maxVal = displayBars.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(30) ?: 60
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val slotWidth = size.width / displayBars.size.coerceAtLeast(1)
                        val barWidth = (slotWidth * 0.28f).coerceAtLeast(6f)
                        displayBars.forEachIndexed { idx, (_, focusM, socialM) ->
                            val xCenter = idx * slotWidth + slotWidth / 2f
                            val focusH = (focusM.toFloat() / maxVal.toFloat()) * (size.height - 16f)
                            val socialH = (socialM.toFloat() / maxVal.toFloat()) * (size.height - 16f)
                            drawRoundRect(
                                color = palette.tealPrimary,
                                topLeft = Offset(xCenter - barWidth - 2f, size.height - focusH),
                                size = Size(barWidth, focusH.coerceAtLeast(3f)),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            drawRoundRect(
                                color = palette.crimsonError,
                                topLeft = Offset(xCenter + 2f, size.height - socialH),
                                size = Size(barWidth, socialH.coerceAtLeast(3f)),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        displayBars.forEach { (lbl, _, _) ->
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    val totalFocusPeriod = chartPoints.sumOf { it.second }
                    val totalSocialPeriod = chartPoints.sumOf { it.third }
                    Text(
                        text = "Period totals: ${totalFocusPeriod}m focused • ${totalSocialPeriod}m social media • Streak ${state.streakDays}d",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        item {
            val routineTotal = state.scheduleBlocks.size
            val routineDone = state.scheduleBlocks.count { it.completedDateKey == DateKeys.today() }
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Overall Daily Summary (What I Did Today)", style = MaterialTheme.typography.titleMedium)
                    Text("Tasks Completed: $totalCompletedTasks / ${state.tasks.size} (Overdue: $overdueTasks)", style = MaterialTheme.typography.bodySmall)
                    Text("Routine Progress: $routineDone / $routineTotal blocks done (${(routineTotal - routineDone).coerceAtLeast(0)} left)", style = MaterialTheme.typography.bodySmall)
                    Text("Productive Focus Today: ${state.todayFocusMinutes}m", style = MaterialTheme.typography.bodySmall, color = palette.tealPrimary)
                    Text("Time Wasted (Social & Video): ${state.todaySocialMinutes}m", style = MaterialTheme.typography.bodySmall, color = if (state.todaySocialMinutes > 15) palette.crimsonError else palette.emeraldSuccess)
                    Text("Today's Rewards Balance: ${state.availableEntertainmentMinutes}m", style = MaterialTheme.typography.bodySmall)
                    Text("Emergency Overrides Logged: ${state.emergencyOverrides.size}", style = MaterialTheme.typography.bodySmall, color = if (state.emergencyOverrides.isEmpty()) palette.emeraldSuccess else palette.crimsonError)
                }
            }
        }

        // Per-App Phone Usage & Time Wasted Breakdown
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.phoneAppUsageTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = strings.phoneAppUsageSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        IconButton(onClick = onRefreshUsage) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh app usage", tint = palette.tealPrimary)
                        }
                    }

                    if (state.todayUsage.isEmpty()) {
                        Text(
                            text = strings.phoneAppUsageEmpty,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    } else {
                        val maxUsageMin = state.todayUsage.maxOfOrNull { it.foregroundMinutes }?.coerceAtLeast(1) ?: 1
                        state.todayUsage.take(15).forEach { app ->
                            val barColor = if (app.isSocialOrEntertainment) palette.crimsonError else palette.blueSecondary
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        InstalledAppIconBadge(
                                            packageName = app.packageName,
                                            contentDescription = app.appLabel,
                                            fallbackIcon = Icons.Default.Apps,
                                            accent = barColor,
                                            sizeDp = 30
                                        )
                                        Text(
                                            text = app.appLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            text = if (app.isSocialOrEntertainment) "SOCIAL" else "APP",
                                            accent = barColor
                                        )
                                        Text(
                                            text = "${app.foregroundMinutes}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = barColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { (app.foregroundMinutes.toFloat() / maxUsageMin.toFloat()).coerceIn(0.05f, 1f) },
                                    color = barColor,
                                    trackColor = palette.outline,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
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

@Composable
private fun ScoreRow(label: String, points: Int, maxPoints: Int, color: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$points/$maxPoints", style = MaterialTheme.typography.labelMedium, color = color)
        }
        LinearProgressIndicator(
            progress = { (points.toFloat() / maxPoints.toFloat()).coerceIn(0f, 1f) },
            color = color,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}

@Composable
private fun DailyLogSubView(
    state: MainUiState,
    onSaveDailyLog: (String, String, Int, Int, String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val todayLog = remember(state.dailyLogs) { state.dailyLogs.firstOrNull { it.dateKey == DateKeys.today() } }
    var completed by remember(todayLog) { mutableStateOf(todayLog?.completedToday.orEmpty()) }
    var failed by remember(todayLog) { mutableStateOf(todayLog?.failedToComplete.orEmpty()) }
    var socialMin by remember(todayLog, state.todaySocialMinutes) {
        mutableStateOf((todayLog?.socialMediaWastedMinutes ?: state.todaySocialMinutes).toString())
    }
    var focusedMin by remember(todayLog, state.todayFocusMinutes) {
        mutableStateOf((todayLog?.focusedWorkMinutes ?: state.todayFocusMinutes).toString())
    }
    var improve by remember(todayLog) { mutableStateOf(todayLog?.improveTomorrow.orEmpty()) }
    var voiceTargetField by remember { mutableIntStateOf(0) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                when (voiceTargetField) {
                    0 -> completed = listOf(completed, spoken).filter { it.isNotBlank() }.joinToString(" ")
                    1 -> failed = listOf(failed, spoken).filter { it.isNotBlank() }.joinToString(" ")
                    else -> improve = listOf(improve, spoken).filter { it.isNotBlank() }.joinToString(" ")
                }
            }
        }
    }

    fun launchVoiceFor(target: Int) {
        voiceTargetField = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            runCatching { speechLauncher.launch(intent) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.card),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Mandatory Nightly 5-Question Accountability", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = completed,
                            onValueChange = { completed = it },
                            label = { Text("1. What did I complete today?") },
                            trailingIcon = {
                                IconButton(onClick = { launchVoiceFor(0) }) {
                                    Icon(Icons.Default.Mic, contentDescription = "Dictate completed work")
                                }
                            },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("log_completed_input")
                        )
                        OutlinedTextField(
                            value = failed,
                            onValueChange = { failed = it },
                            label = { Text("2. What did I fail to complete & why?") },
                            trailingIcon = {
                                IconButton(onClick = { launchVoiceFor(1) }) {
                                    Icon(Icons.Default.Mic, contentDescription = "Dictate failed items")
                                }
                            },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = socialMin,
                                onValueChange = { socialMin = it.filter(Char::isDigit).take(4) },
                                label = { Text("3. Social wasted (m)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = focusedMin,
                                onValueChange = { focusedMin = it.filter(Char::isDigit).take(4) },
                                label = { Text("4. Focused work (m)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = improve,
                            onValueChange = { improve = it },
                            label = { Text("5. What will I improve tomorrow?") },
                            trailingIcon = {
                                IconButton(onClick = { launchVoiceFor(2) }) {
                                    Icon(Icons.Default.Mic, contentDescription = "Dictate tomorrow improvement")
                                }
                            },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("log_improve_input")
                        )
                    }
                }
            }

            if (state.dailyLogs.isNotEmpty()) {
                item { Text("Past Accountability Logs", style = MaterialTheme.typography.titleMedium) }
                items(state.dailyLogs, key = { it.dateKey }) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.card),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.dateKey, style = MaterialTheme.typography.titleSmall, color = palette.tealPrimary)
                                Text("Score: ${log.focusScoreSnapshot}/100", style = MaterialTheme.typography.labelMedium, color = palette.blueSecondary)
                            }
                            if (log.completedToday.isNotBlank()) Text("Done: ${log.completedToday}", style = MaterialTheme.typography.bodySmall)
                            if (log.improveTomorrow.isNotBlank()) Text("Next: ${log.improveTomorrow}", style = MaterialTheme.typography.bodySmall, color = palette.amberWarning)
                            Text(
                                text = "Focused ${log.focusedWorkMinutes}m • Social ${log.socialMediaWastedMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }

        val strings = LocalAppStrings.current
        PinnedBottomActionDock {
            CommandPrimaryButton(
                text = strings.saveDailyLogBtn,
                onClick = {
                    onSaveDailyLog(
                        completed,
                        failed,
                        socialMin.toIntOrNull() ?: 0,
                        focusedMin.toIntOrNull() ?: 0,
                        improve
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_daily_log_btn")
            )
        }
    }
}
