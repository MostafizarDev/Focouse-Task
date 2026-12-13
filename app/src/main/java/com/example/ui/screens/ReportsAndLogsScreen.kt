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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.DateKeys
import com.example.domain.ScheduleFallbackAdvisor
import com.example.model.TaskCategory
import com.example.model.TaskStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MainUiState

@Composable
fun ReportsAndLogsScreen(
    state: MainUiState,
    onSaveDailyLog: (String, String, Int, Int, String) -> Unit,
    onSaveScheduleBlock: (ScheduleBlockEntity, Boolean) -> Boolean,
    onDeleteScheduleBlock: (Long) -> Unit,
    onCreateFallbackTask: (String, TaskCategory) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Text("Reports, Log & Schedule", style = MaterialTheme.typography.headlineLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("Analytics") },
                    modifier = Modifier.testTag("reports_tab_analytics")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("Daily 5-Pt Log") },
                    modifier = Modifier.testTag("reports_tab_daily_log")
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    label = { Text("Daily Schedule") },
                    modifier = Modifier.testTag("reports_tab_schedule")
                )
            }

            when (activeTab) {
                0 -> AnalyticsSubView(state = state)
                1 -> DailyLogSubView(state = state, onSaveDailyLog = onSaveDailyLog)
                else -> DailyScheduleSubView(
                    state = state,
                    onSaveScheduleBlock = onSaveScheduleBlock,
                    onDeleteScheduleBlock = onDeleteScheduleBlock,
                    onCreateFallbackTask = onCreateFallbackTask
                )
            }
        }
    }
}

@Composable
private fun AnalyticsSubView(state: MainUiState) {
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

        // Transparent Focus Score Breakdown
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Focus Score Breakdown", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${score.totalScore} / 100",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TealPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    ScoreRow("Tasks Completed (max 45)", score.taskCompletionPoints, 45, TealPrimary)
                    ScoreRow("Focus Time (max 35)", score.focusTimePoints, 35, BlueSecondary)
                    ScoreRow("Discipline & Daily Log (max 20)", score.disciplinePoints, 20, EmeraldSuccess)
                    Text(score.explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Compose Canvas Chart: Focus vs Social Minutes
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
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
                                color = TealPrimary,
                                topLeft = Offset(xCenter - barWidth - 2f, size.height - focusH),
                                size = Size(barWidth, focusH.coerceAtLeast(3f)),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            drawRoundRect(
                                color = CrimsonError,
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
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    val totalFocusPeriod = chartPoints.sumOf { it.second }
                    val totalSocialPeriod = chartPoints.sumOf { it.third }
                    Text(
                        text = "Period totals: ${totalFocusPeriod}m focused • ${totalSocialPeriod}m social media • Streak ${state.streakDays}d",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Discipline Metrics", style = MaterialTheme.typography.titleMedium)
                    Text("Tasks Completed: $totalCompletedTasks / ${state.tasks.size} (Overdue: $overdueTasks)", style = MaterialTheme.typography.bodySmall)
                    Text("Today's Rewards Balance: ${state.availableEntertainmentMinutes}m", style = MaterialTheme.typography.bodySmall)
                    Text("Emergency Overrides Logged: ${state.emergencyOverrides.size}", style = MaterialTheme.typography.bodySmall, color = if (state.emergencyOverrides.isEmpty()) EmeraldSuccess else CrimsonError)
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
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
                    Button(
                        onClick = {
                            onSaveDailyLog(
                                completed,
                                failed,
                                socialMin.toIntOrNull() ?: 0,
                                focusedMin.toIntOrNull() ?: 0,
                                improve
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_daily_log_btn")
                    ) {
                        Text("Save Daily Progress Log", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (state.dailyLogs.isNotEmpty()) {
            item { Text("Past Accountability Logs", style = MaterialTheme.typography.titleMedium) }
            items(state.dailyLogs, key = { it.dateKey }) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.dateKey, style = MaterialTheme.typography.titleSmall, color = TealPrimary)
                            Text("Score: ${log.focusScoreSnapshot}/100", style = MaterialTheme.typography.labelMedium, color = BlueSecondary)
                        }
                        if (log.completedToday.isNotBlank()) Text("Done: ${log.completedToday}", style = MaterialTheme.typography.bodySmall)
                        if (log.improveTomorrow.isNotBlank()) Text("Next: ${log.improveTomorrow}", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                        Text(
                            text = "Focused ${log.focusedWorkMinutes}m • Social ${log.socialMediaWastedMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun DailyScheduleSubView(
    state: MainUiState,
    onSaveScheduleBlock: (ScheduleBlockEntity, Boolean) -> Boolean,
    onDeleteScheduleBlock: (Long) -> Unit,
    onCreateFallbackTask: (String, TaskCategory) -> Unit
) {
    var editingBlock by remember { mutableStateOf<ScheduleBlockEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Committed Daily Routine", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = {
                        editingBlock = null
                        showEditor = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.testTag("add_schedule_block_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Add Block")
                }
            }
        }

        items(state.scheduleBlocks, key = { it.id }) { block ->
            val timeLabel = "%02d:%02d – %02d:%02d".format(block.startHour, block.startMinute, block.endHour, block.endMinute)
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                            Text(timeLabel, style = MaterialTheme.typography.labelMedium, color = TealPrimary)
                        }
                        Text(block.title, style = MaterialTheme.typography.titleSmall)
                        Text(block.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row {
                        IconButton(onClick = {
                            editingBlock = block
                            showEditor = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit block")
                        }
                        IconButton(onClick = { onDeleteScheduleBlock(block.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete block", tint = CrimsonError)
                        }
                    }
                }
            }
        }

        // Freelancing Fallback Advisor
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AmberWarning.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Freelancing Unavailable Today? High-Value Alternatives", style = MaterialTheme.typography.titleMedium, color = AmberWarning)
                    ScheduleFallbackAdvisor.freelancingUnavailableAlternatives.forEach { (title, desc) ->
                        val cat = when (title) {
                            "Website Development", "Portfolio Development" -> TaskCategory.WEBSITE_DEVELOPMENT
                            "English Practice" -> TaskCategory.ENGLISH_LEARNING
                            else -> TaskCategory.SKILL_DEVELOPMENT
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleSmall)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { onCreateFallbackTask(title, cat) }) {
                                Text("Add Task")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showEditor) {
        ScheduleBlockEditorDialog(
            initial = editingBlock,
            onDismiss = { showEditor = false },
            onSave = { block, allowOverwrite ->
                if (onSaveScheduleBlock(block, allowOverwrite)) {
                    showEditor = false
                    true
                } else {
                    false
                }
            }
        )
    }
}

@Composable
private fun ScheduleBlockEditorDialog(
    initial: ScheduleBlockEntity?,
    onDismiss: () -> Unit,
    onSave: (ScheduleBlockEntity, Boolean) -> Boolean
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var startHour by remember { mutableStateOf((initial?.startHour ?: 19).toString()) }
    var endHour by remember { mutableStateOf((initial?.endHour ?: 20).toString()) }
    var conflictDetected by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = { Text(if (initial == null) "Add Schedule Block" else "Edit Schedule Block") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Block Title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("Start Hr (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("End Hr (1-24)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (conflictDetected) {
                    Text(
                        text = "Time overlaps with an existing committed block. Tap 'Overwrite & Save' to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWarning
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val sHr = (startHour.toIntOrNull() ?: 19).coerceIn(0, 23)
                val eHr = (endHour.toIntOrNull() ?: (sHr + 1)).coerceIn(sHr + 1, 24)
                val block = ScheduleBlockEntity(
                    id = initial?.id ?: 0L,
                    startHour = sHr,
                    startMinute = initial?.startMinute ?: 0,
                    endHour = eHr,
                    endMinute = initial?.endMinute ?: 0,
                    title = title.ifBlank { "Focus Block" },
                    description = description.ifBlank { "Committed discipline session" },
                    blockType = initial?.blockType ?: "GROWTH",
                    isCommitted = true,
                    sortOrder = initial?.sortOrder ?: sHr
                )
                val saved = onSave(block, conflictDetected)
                if (!saved) conflictDetected = true
            }) {
                Text(if (conflictDetected) "Overwrite & Save" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
