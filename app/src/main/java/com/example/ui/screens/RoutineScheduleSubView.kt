package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleBlockEntity
import com.example.domain.DateKeys
import com.example.domain.ScheduleFallbackAdvisor
import com.example.model.TaskCategory
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.PinnedBottomActionDock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState

@Composable
fun RoutineScheduleSubView(
    state: MainUiState,
    onSaveScheduleBlock: (ScheduleBlockEntity, Boolean) -> Boolean,
    onToggleRoutineDoneToday: (ScheduleBlockEntity) -> Unit,
    onTestRoutineVoice: (ScheduleBlockEntity) -> Unit,
    onDeleteScheduleBlock: (Long) -> Unit,
    onCreateFallbackTask: (String, TaskCategory) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var editingBlock by remember { mutableStateOf<ScheduleBlockEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val todayKey = DateKeys.today()
    val totalCount = state.scheduleBlocks.size
    val doneCount = state.scheduleBlocks.count { it.completedDateKey == todayKey }
    val remainingCount = (totalCount - doneCount).coerceAtLeast(0)
    val progressRatio = if (totalCount == 0) 0f else (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val progressPct = (progressRatio * 100).toInt()

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Routine Progress Summary Card
            item {
                CommandGlassCard(
                    borderColor = if (doneCount == totalCount && totalCount > 0) palette.emeraldSuccess.copy(alpha = 0.6f) else palette.tealPrimary.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = palette.tealPrimary)
                            Column {
                                Text(strings.tabRoutine, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$doneCount/$totalCount • $remainingCount ${strings.pendingLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        StatusPill(
                            text = "$progressPct%",
                            accent = if (progressPct == 100) palette.emeraldSuccess else palette.tealPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = if (progressPct == 100) palette.emeraldSuccess else palette.tealPrimary,
                        trackColor = palette.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

        items(state.scheduleBlocks, key = { it.id }) { block ->
            val isDoneToday = block.completedDateKey == todayKey
            val timeLabel = "%02d:%02d – %02d:%02d".format(
                block.startHour, block.startMinute, block.endHour, block.endMinute
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (isDoneToday) palette.emeraldSuccess.copy(alpha = 0.55f) else palette.outline,
                        RoundedCornerShape(14.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = isDoneToday,
                        onCheckedChange = { onToggleRoutineDoneToday(block) },
                        modifier = Modifier.testTag("routine_done_checkbox_${block.id}")
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(15.dp))
                            Text(timeLabel, style = MaterialTheme.typography.labelMedium, color = palette.tealPrimary)
                            Icon(
                                imageVector = if (block.alarmEnabled) Icons.Default.Alarm else Icons.Default.AlarmOff,
                                contentDescription = if (block.alarmEnabled) "Alarm enabled" else "Alarm off",
                                tint = if (block.alarmEnabled) palette.blueSecondary else palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (isDoneToday) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (isDoneToday) palette.emeraldSuccess else palette.textPrimary
                        )
                        Text(
                            text = block.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row {
                            IconButton(onClick = { onTestRoutineVoice(block) }) {
                                Icon(Icons.Default.VolumeUp, contentDescription = "Test voice callout", tint = palette.blueSecondary)
                            }
                            IconButton(onClick = {
                                editingBlock = block
                                showEditor = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit block")
                            }
                            IconButton(onClick = { onDeleteScheduleBlock(block.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete block", tint = palette.crimsonError)
                            }
                        }
                    }
                }
            }
        }

        // Freelancing Fallback Advisor
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.amberWarning.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("High-Value Fallback Tasks", style = MaterialTheme.typography.titleMedium, color = palette.amberWarning)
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
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            CommandTonalButton(
                                text = strings.newTaskBtn,
                                accent = palette.amberWarning,
                                onClick = { onCreateFallbackTask(title, cat) }
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        }

        PinnedBottomActionDock {
            CommandPrimaryButton(
                text = strings.addRoutineBlockBtn,
                icon = Icons.Default.Add,
                onClick = {
                    editingBlock = null
                    showEditor = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_schedule_block_btn")
            )
        }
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
    val palette = LocalFocusPalette.current
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var startHour by remember { mutableStateOf((initial?.startHour ?: 8).toString()) }
    var startMinute by remember { mutableStateOf((initial?.startMinute ?: 0).toString().padStart(2, '0')) }
    var endHour by remember { mutableStateOf((initial?.endHour ?: 9).toString()) }
    var endMinute by remember { mutableStateOf((initial?.endMinute ?: 0).toString().padStart(2, '0')) }
    var alarmEnabled by remember { mutableStateOf(initial?.alarmEnabled ?: true) }
    var conflictDetected by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text(if (initial == null) "Add Routine & Alarm" else "Edit Routine & Alarm") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Routine Title (e.g. Go to Office)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What to do / voice prompt details") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("Start Hr") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMinute,
                        onValueChange = { startMinute = it.filter(Char::isDigit).take(2) },
                        label = { Text("Start Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("End Hr") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endMinute,
                        onValueChange = { endMinute = it.filter(Char::isDigit).take(2) },
                        label = { Text("End Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Alarm & Voice Callout at Start Time", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it })
                }
                if (conflictDetected) {
                    Text(
                        text = "Time overlaps with an existing committed block. Tap 'Overwrite & Save' to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.amberWarning
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val sHr = (startHour.toIntOrNull() ?: 8).coerceIn(0, 23)
                val sMin = (startMinute.toIntOrNull() ?: 0).coerceIn(0, 59)
                val eHr = (endHour.toIntOrNull() ?: (sHr + 1).coerceAtMost(23)).coerceIn(0, 23)
                val eMin = (endMinute.toIntOrNull() ?: 0).coerceIn(0, 59)
                val startTotal = sHr * 60 + sMin
                val endTotal = eHr * 60 + eMin
                val (finalEndHr, finalEndMin) = if (endTotal <= startTotal) {
                    ((startTotal + 30).coerceAtMost(23 * 60 + 59) / 60) to ((startTotal + 30).coerceAtMost(23 * 60 + 59) % 60)
                } else {
                    eHr to eMin
                }
                val block = ScheduleBlockEntity(
                    id = initial?.id ?: 0L,
                    startHour = sHr,
                    startMinute = sMin,
                    endHour = finalEndHr,
                    endMinute = finalEndMin,
                    title = title.ifBlank { "Focus Block" },
                    description = description.ifBlank { "Committed discipline session" },
                    blockType = initial?.blockType ?: "GROWTH",
                    isCommitted = true,
                    sortOrder = initial?.sortOrder ?: sHr,
                    alarmEnabled = alarmEnabled,
                    completedDateKey = initial?.completedDateKey.orEmpty()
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
