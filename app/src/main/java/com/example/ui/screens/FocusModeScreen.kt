package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.model.TaskStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FocusModeScreen(
    state: MainUiState,
    onStartFocus: (TaskEntity?, Int, Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: () -> Unit,
    onSkipBreak: () -> Unit
) {
    val presetMinutes = listOf(25, 45, 60, 90)
    var selectedMinutes by remember { mutableStateOf(25) }
    var customMinutesText by remember { mutableStateOf("") }
    var breakMinutesText by remember { mutableStateOf("5") }
    val pendingTasks = remember(state.tasks) { state.tasks.filter { it.status != TaskStatus.COMPLETED.name } }
    var selectedTaskId by remember(pendingTasks) { mutableStateOf(pendingTasks.firstOrNull()?.id) }

    val timer = state.timer
    val totalSec = if (timer.isBreakPhase) {
        (timer.breakRemainingSeconds.coerceAtLeast(1))
    } else {
        (timer.plannedMinutes * 60).coerceAtLeast(1)
    }
    val remaining = if (timer.isBreakPhase) timer.breakRemainingSeconds else timer.remainingSeconds
    val progress = if (timer.isRunning || timer.isBreakPhase) {
        (remaining.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    } else 1f

    val displaySec = if (timer.isRunning || timer.isBreakPhase) remaining else (customMinutesText.toIntOrNull() ?: selectedMinutes) * 60
    val formattedClock = "%02d:%02d".format(displaySec / 60, displaySec % 60)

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
                Text("Focus Mode", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Paused seconds are never counted as focus credit. Ending a timer never auto-completes tasks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = when {
                                timer.isBreakPhase -> "BREAK TIMER"
                                timer.isPaused -> "SESSION PAUSED (NOT COUNTED)"
                                timer.isRunning -> "ACTIVE FOCUS: ${timer.taskTitle}"
                                else -> "READY TO FOCUS"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                timer.isBreakPhase -> EmeraldSuccess
                                timer.isPaused -> AmberWarning
                                timer.isRunning -> TealPrimary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )

                        Box(modifier = Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(NavyOutline, 0f, 360f, false, style = stroke)
                                drawArc(
                                    color = if (timer.isBreakPhase) EmeraldSuccess else if (timer.isPaused) AmberWarning else TealPrimary,
                                    startAngle = -90f,
                                    sweepAngle = progress * 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formattedClock, style = MaterialTheme.typography.displayLarge)
                                if (timer.isRunning) {
                                    Text(
                                        text = "Focused: ${timer.actualFocusedSeconds / 60}m ${timer.actualFocusedSeconds % 60}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (timer.lastRewardEarnedMinutes != null && timer.isBreakPhase) {
                            Text(
                                text = "Focus completed! +${timer.lastRewardEarnedMinutes}m added to Entertainment Bank.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSuccess
                            )
                        }

                        if (!timer.isRunning && !timer.isBreakPhase) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetMinutes.forEach { mins ->
                                    FilterChip(
                                        selected = customMinutesText.isBlank() && selectedMinutes == mins,
                                        onClick = {
                                            selectedMinutes = mins
                                            customMinutesText = ""
                                        },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = customMinutesText,
                                    onValueChange = { customMinutesText = it.filter(Char::isDigit).take(3) },
                                    label = { Text("Custom (min)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = breakMinutesText,
                                    onValueChange = { breakMinutesText = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Break (min)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (pendingTasks.isNotEmpty()) {
                                Text("Associate Task", style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.Start))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pendingTasks.forEach { t ->
                                        FilterChip(
                                            selected = selectedTaskId == t.id,
                                            onClick = { selectedTaskId = t.id },
                                            label = { Text(t.title.take(26)) }
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val chosen = (customMinutesText.toIntOrNull() ?: selectedMinutes).coerceIn(1, 240)
                                    val brk = (breakMinutesText.toIntOrNull() ?: 5).coerceIn(1, 30)
                                    val task = pendingTasks.firstOrNull { it.id == selectedTaskId }
                                    onStartFocus(task, chosen, brk)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("focus_timer_start_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Start Focus Session", fontWeight = FontWeight.Bold)
                            }
                        } else if (timer.isBreakPhase) {
                            OutlinedButton(
                                onClick = onSkipBreak,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("End Break")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = if (timer.isPaused) onResume else onPause,
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberWarning),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("focus_timer_pause_resume_button")
                                ) {
                                    Icon(if (timer.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                                    Spacer(Modifier.size(6.dp))
                                    Text(if (timer.isPaused) "Resume" else "Pause")
                                }
                                OutlinedButton(
                                    onClick = onEnd,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("focus_timer_end_button")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null)
                                    Spacer(Modifier.size(6.dp))
                                    Text("End Early")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Session History (${state.sessions.size})", style = MaterialTheme.typography.titleLarge)
            }

            items(state.sessions.take(20), key = { it.id }) { session ->
                val timeStr = SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(session.startedAtMillis))
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NavyOutline, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.taskTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "$timeStr • Focused: ${session.actualFocusedSeconds / 60}m / ${session.plannedMinutes}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = when {
                                session.completed && session.rewardGranted -> "COMPLETED"
                                session.completed -> "DONE"
                                session.interrupted -> "INTERRUPTED"
                                else -> "ACTIVE"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (session.completed) EmeraldSuccess else CrimsonError
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
