package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TaskEntity
import com.example.focus.FocusAmbientSoundPlayer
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
    val haptic = LocalHapticFeedback.current
    val isRainPlaying by FocusAmbientSoundPlayer.isPlaying.collectAsStateWithLifecycle()

    val presetMinutes = listOf(25, 45, 60, 90)
    var selectedMinutes by remember { mutableStateOf(25) }
    var customMinutesText by remember { mutableStateOf("") }
    var breakMinutesText by remember { mutableStateOf("5") }
    val pendingTasks = remember(state.tasks) { state.tasks.filter { it.status != TaskStatus.COMPLETED.name } }
    var selectedTaskId by remember(pendingTasks) {
        mutableStateOf(
            pendingTasks.firstOrNull { it.requireFocusSession }?.id ?: pendingTasks.firstOrNull()?.id
        )
    }

    val timer = state.timer
    val totalSec = if (timer.isBreakPhase) {
        (timer.breakRemainingSeconds.coerceAtLeast(1))
    } else {
        (timer.plannedMinutes * 60).coerceAtLeast(1)
    }
    val remaining = if (timer.isBreakPhase) timer.breakRemainingSeconds else timer.remainingSeconds
    val targetProgress = if (timer.isRunning || timer.isBreakPhase) {
        (remaining.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 350),
        label = "focus_arc_progress"
    )

    val displaySec = if (timer.isRunning || timer.isBreakPhase) remaining else (customMinutesText.toIntOrNull() ?: selectedMinutes) * 60
    val formattedClock = "%02d:%02d".format(displaySec / 60, displaySec % 60)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.focusTitle,
            leadingIcon = Icons.Default.Timer,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = isRainPlaying,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            FocusAmbientSoundPlayer.toggle()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isRainPlaying) Icons.Default.GraphicEq else Icons.Default.MusicOff,
                                contentDescription = strings.focusRainOff,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (isRainPlaying) strings.focusRainOn else strings.focusRainOff,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("focus_ambient_sound_toggle")
                    )
                    StatusPill(
                        text = when {
                            timer.isBreakPhase -> "BREAK"
                            timer.isPaused -> "PAUSED"
                            timer.isRunning -> "ACTIVE"
                            else -> "READY"
                        },
                        accent = when {
                            timer.isBreakPhase -> palette.emeraldSuccess
                            timer.isPaused -> palette.amberWarning
                            timer.isRunning -> palette.tealPrimary
                            else -> palette.blueSecondary
                        }
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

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
                        if (timer.isRunning && timer.taskTitle.isNotBlank()) {
                            IconTagChip(
                                icon = Icons.Default.Bolt,
                                label = timer.taskTitle.take(28),
                                accent = palette.tealPrimary
                            )
                        }

                        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(palette.outline, 0f, 360f, false, style = stroke)
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        if (timer.isBreakPhase) listOf(palette.emeraldSuccess, palette.tealPrimary, palette.emeraldSuccess)
                                        else if (timer.isPaused) listOf(palette.amberWarning, palette.crimsonError, palette.amberWarning)
                                        else listOf(palette.tealPrimary, palette.blueSecondary, palette.tealPrimary)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = animatedProgress * 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formattedClock,
                                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                                if (timer.isRunning) {
                                    Text(
                                        text = "${timer.actualFocusedSeconds / 60}m ${timer.actualFocusedSeconds % 60}s",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = palette.tealPrimary
                                    )
                                }
                            }
                        }

                        if (timer.lastRewardEarnedMinutes != null && timer.isBreakPhase) {
                            IconTagChip(
                                icon = Icons.Default.EmojiEvents,
                                label = "+${timer.lastRewardEarnedMinutes}m",
                                accent = palette.emeraldSuccess
                            )
                        }

                        if (!timer.isRunning && !timer.isBreakPhase) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("25/5", Icons.Default.Timer, 25 to "5"),
                                    Triple("50/10", Icons.Default.Bolt, 50 to "10"),
                                    Triple("90/15", Icons.Default.LocalFireDepartment, 90 to "15")
                                ).forEach { (label, icon, minsPair) ->
                                    val (fMin, bMin) = minsPair
                                    FilterChip(
                                        selected = customMinutesText.isBlank() && selectedMinutes == fMin && breakMinutesText == bMin,
                                        onClick = {
                                            selectedMinutes = fMin
                                            breakMinutesText = bMin
                                            customMinutesText = ""
                                        },
                                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(label) }
                                    )
                                }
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
                                    label = { Text(strings.focusMinutesLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = breakMinutesText,
                                    onValueChange = { breakMinutesText = it.filter(Char::isDigit).take(2) },
                                    label = { Text(strings.breakMinutesLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (pendingTasks.isNotEmpty()) {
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
                                            leadingIcon = if (t.requireFocusSession) {
                                                { Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(t.title.take(22), maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.sessions.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(strings.focusHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusPill(text = "${state.sessions.size}", accent = palette.blueSecondary)
                    }
                }

                items(state.sessions.take(15), key = { it.id }) { session ->
                    val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date(session.startedAtMillis))
                    val accent = if (session.completed) palette.emeraldSuccess else palette.crimsonError
                    CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                    icon = if (session.completed) Icons.Default.CheckCircle else Icons.Default.Close,
                                    accent = accent,
                                    sizeDp = 34,
                                    iconSizeDp = 18
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(session.taskTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                            }
                            StatusPill(
                                text = "${session.actualFocusedSeconds / 60}m",
                                accent = accent
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }

        PinnedBottomActionDock {
            if (!timer.isRunning && !timer.isBreakPhase) {
                CommandPrimaryButton(
                    text = strings.startSessionBtn,
                    icon = Icons.Default.PlayArrow,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val chosen = (customMinutesText.toIntOrNull() ?: selectedMinutes).coerceIn(1, 240)
                        val brk = (breakMinutesText.toIntOrNull() ?: 5).coerceIn(1, 30)
                        val task = pendingTasks.firstOrNull { it.id == selectedTaskId }
                        onStartFocus(task, chosen, brk)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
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
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            FocusAmbientSoundPlayer.stop()
                            onEnd()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_timer_end_button")
                    )
                }
            }
        }
    }
}
