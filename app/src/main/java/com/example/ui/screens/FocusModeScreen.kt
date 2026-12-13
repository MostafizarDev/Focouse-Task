package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.model.TaskStatus
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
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
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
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
                Text(strings.focusTitle, style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Paused seconds never earn focus credit. Ending early logs an interruption.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            item {
                CommandGlassCard(
                    borderColor = if (timer.isRunning) palette.tealPrimary.copy(alpha = 0.55f) else palette.outline,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StatusPill(
                            text = when {
                                timer.isBreakPhase -> "BREAK TIMER ACTIVE"
                                timer.isPaused -> "SESSION PAUSED (EXCLUDED)"
                                timer.isRunning -> "ACTIVE FOCUS: ${timer.taskTitle.take(26)}"
                                else -> "READY TO COMMAND"
                            },
                            accent = when {
                                timer.isBreakPhase -> palette.emeraldSuccess
                                timer.isPaused -> palette.amberWarning
                                timer.isRunning -> palette.tealPrimary
                                else -> palette.blueSecondary
                            }
                        )

                        Box(modifier = Modifier.size(204.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(palette.outline, 0f, 360f, false, style = stroke)
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        if (timer.isBreakPhase) listOf(palette.emeraldSuccess, palette.tealPrimary, palette.emeraldSuccess)
                                        else if (timer.isPaused) listOf(palette.amberWarning, palette.crimsonError, palette.amberWarning)
                                        else listOf(palette.tealPrimary, palette.blueSecondary, palette.tealPrimary)
                                    ),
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
                                        color = palette.tealPrimary
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.canvas.copy(alpha = 0.65f))
                                .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "আজকের ফোকাসই ভবিষ্যৎ • Zero distractions until 00:00",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }

                        if (timer.lastRewardEarnedMinutes != null && timer.isBreakPhase) {
                            Text(
                                text = "Focus completed! +${timer.lastRewardEarnedMinutes}m added to Entertainment Bank.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.emeraldSuccess
                            )
                        }

                        if (!timer.isRunning && !timer.isBreakPhase) {
                            // Session environment presets
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("Pomodoro (25/5)", 25, "5"),
                                    Triple("Deep Sprint (50/10)", 50, "10"),
                                    Triple("Monk Block (90/15)", 90, "15")
                                ).forEach { (label, fMin, bMin) ->
                                    FilterChip(
                                        selected = customMinutesText.isBlank() && selectedMinutes == fMin && breakMinutesText == bMin,
                                        onClick = {
                                            selectedMinutes = fMin
                                            breakMinutesText = bMin
                                            customMinutesText = ""
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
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

                            CommandPrimaryButton(
                                text = strings.startSessionBtn,
                                icon = Icons.Default.PlayArrow,
                                onClick = {
                                    val chosen = (customMinutesText.toIntOrNull() ?: selectedMinutes).coerceIn(1, 240)
                                    val brk = (breakMinutesText.toIntOrNull() ?: 5).coerceIn(1, 30)
                                    val task = pendingTasks.firstOrNull { it.id == selectedTaskId }
                                    onStartFocus(task, chosen, brk)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("focus_timer_start_button")
                            )
                        } else if (timer.isBreakPhase) {
                            CommandTonalButton(
                                text = strings.skipBreakBtn,
                                accent = palette.emeraldSuccess,
                                onClick = onSkipBreak,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CommandTonalButton(
                                    text = if (timer.isPaused) strings.resumeBtn else strings.pauseBtn,
                                    icon = if (timer.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    accent = palette.amberWarning,
                                    onClick = if (timer.isPaused) onResume else onPause,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("focus_timer_pause_resume_button")
                                )
                                CommandTonalButton(
                                    text = strings.endBtn,
                                    icon = Icons.Default.Stop,
                                    accent = palette.crimsonError,
                                    onClick = onEnd,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("focus_timer_end_button")
                                )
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
                CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.taskTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "$timeStr • Focused: ${session.actualFocusedSeconds / 60}m / ${session.plannedMinutes}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        StatusPill(
                            text = when {
                                session.completed && session.rewardGranted -> "REWARDED"
                                session.completed -> "DONE"
                                session.interrupted -> "INTERRUPTED"
                                else -> "ACTIVE"
                            },
                            accent = if (session.completed) palette.emeraldSuccess else palette.crimsonError
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
