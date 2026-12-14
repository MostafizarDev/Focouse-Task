package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.model.TaskCategory
import com.example.model.TaskPriority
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
fun TasksScreen(
    state: MainUiState,
    pendingProofTask: TaskEntity?,
    onDismissProofSheet: () -> Unit,
    onSaveTask: (
        existingId: Long?,
        title: String,
        description: String,
        category: TaskCategory,
        priority: TaskPriority,
        deadlineMillis: Long,
        estimatedMinutes: Int,
        recurrence: String,
        isMandatory: Boolean,
        requirePhoto: Boolean,
        requireScreenshot: Boolean,
        requireWritten: Boolean,
        requireFocusSession: Boolean,
        requireManualConfirm: Boolean,
        reminderIntervalMinutes: Int
    ) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onUpdateStatus: (TaskEntity, TaskStatus) -> Unit,
    onAddSubtask: (Long, String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit,
    onSubmitProof: (TaskEntity, String, Uri?, Uri?, Boolean, String?) -> Unit,
    onRequestAiAdvisory: suspend (String, String, Uri) -> Result<String>,
    onStartFocusForTask: (TaskEntity) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var showIncompleteOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var expandedTaskId by remember { mutableStateOf<Long?>(null) }

    val filteredTasks = remember(state.tasks, selectedCategory, showIncompleteOnly, searchQuery) {
        state.tasks.filter { task ->
            val catOk = selectedCategory == null || task.category == selectedCategory!!.name
            val statusOk = !showIncompleteOnly || task.status != TaskStatus.COMPLETED.name
            val searchOk = searchQuery.isBlank() ||
                task.title.contains(searchQuery, ignoreCase = true) ||
                task.description.contains(searchQuery, ignoreCase = true)
            catOk && statusOk && searchOk
        }
    }

    val pendingCount = state.tasks.count { it.status != TaskStatus.COMPLETED.name }
    val doneCount = state.tasks.count { it.status == TaskStatus.COMPLETED.name }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = strings.myTasksTitle,
            leadingIcon = Icons.Default.Checklist,
            titleBlockBox = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconTagChip(
                        icon = Icons.Default.HourglassTop,
                        label = "$pendingCount",
                        accent = palette.amberWarning
                    )
                    IconTagChip(
                        icon = Icons.Default.CheckCircle,
                        label = "$doneCount",
                        accent = palette.emeraldSuccess
                    )
                    FilterChip(
                        selected = showIncompleteOnly,
                        onClick = { showIncompleteOnly = !showIncompleteOnly },
                        label = { Text(if (showIncompleteOnly) strings.pendingLabel else strings.allFilterLabel) }
                    )
                }
            },
            bottomContent = {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchTasksHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("${strings.allFilterLabel} (${state.tasks.size})") }
                    )
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) }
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
            if (filteredTasks.isEmpty()) {
                item {
                    CommandGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactIconBadge(icon = Icons.Default.CheckCircle, accent = palette.tealPrimary, sizeDp = 48, iconSizeDp = 28)
                            Text(strings.noTasksLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    SwipeableTaskCard(
                        task = task,
                        subtasks = state.subtasksByTask[task.id].orEmpty(),
                        expanded = expandedTaskId == task.id,
                        onToggleExpand = {
                            expandedTaskId = if (expandedTaskId == task.id) null else task.id
                        },
                        onEdit = {
                            editingTask = task
                            showCreateEditor = true
                        },
                        onDelete = { onDeleteTask(task.id) },
                        onStatusChange = { status -> onUpdateStatus(task, status) },
                        onStartFocus = { onStartFocusForTask(task) },
                        onAddSubtask = { title -> onAddSubtask(task.id, title) },
                        onToggleSubtask = onToggleSubtask,
                        onDeleteSubtask = onDeleteSubtask
                    )
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }

        PinnedBottomActionDock {
            CommandPrimaryButton(
                text = strings.newTaskBtn,
                icon = Icons.Default.Add,
                onClick = {
                    editingTask = null
                    showCreateEditor = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_task_fab")
            )
        }
    }

    if (showCreateEditor) {
        TaskEditorSheet(
            initial = editingTask,
            onDismiss = { showCreateEditor = false },
            onSave = { title, desc, cat, prio, deadline, estMin, rec, mand, photo, shot, written, focusReq, confirmReq, remMin ->
                onSaveTask(
                    editingTask?.id,
                    title, desc, cat, prio, deadline, estMin, rec, mand,
                    photo, shot, written, focusReq, confirmReq, remMin
                )
                showCreateEditor = false
            }
        )
    }

    if (pendingProofTask != null) {
        val existingProofs = remember(state.proofRecords, pendingProofTask.id) {
            state.proofRecords.filter { it.taskId == pendingProofTask.id }
        }
        val completedSessions = remember(state.sessions, pendingProofTask.id, pendingProofTask.title, pendingProofTask.createdAtMillis) {
            state.sessions.filter {
                it.completed && !it.interrupted &&
                    (it.taskId == pendingProofTask.id || it.taskTitle.equals(pendingProofTask.title, ignoreCase = true)) &&
                    it.startedAtMillis >= pendingProofTask.createdAtMillis - 60_000L
            }
        }
        ProofSubmissionSheet(
            task = pendingProofTask,
            existingProofs = existingProofs,
            completedSessions = completedSessions,
            onDismiss = onDismissProofSheet,
            onStartFocusForTask = { onStartFocusForTask(pendingProofTask) },
            onSubmit = { report, photo, shot, confirmed, aiNote ->
                onSubmitProof(pendingProofTask, report, photo, shot, confirmed, aiNote)
            },
            onRequestAiAdvisory = onRequestAiAdvisory
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskCard(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (TaskStatus) -> Unit,
    onStartFocus: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val isCompleted = task.status == TaskStatus.COMPLETED.name

    if (isCompleted) {
        TaskCardItem(
            task = task,
            subtasks = subtasks,
            expanded = expanded,
            onToggleExpand = onToggleExpand,
            onEdit = onEdit,
            onDelete = onDelete,
            onStatusChange = onStatusChange,
            onStartFocus = onStartFocus,
            onAddSubtask = onAddSubtask,
            onToggleSubtask = onToggleSubtask,
            onDeleteSubtask = onDeleteSubtask
        )
        return
    }

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStartFocus()
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStatusChange(TaskStatus.COMPLETED)
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false // Spring back cleanly without removing the card
        }
    )

    SwipeToDismissBox(
        state = swipeState,
        backgroundContent = {
            val dir = swipeState.dismissDirection
            val bgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> palette.tealPrimary.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.EndToStart -> palette.emeraldSuccess.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val align = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = align
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = strings.swipeFocusLabel, tint = palette.tealPrimary)
                        Text(strings.swipeFocusLabel, style = MaterialTheme.typography.titleSmall, color = palette.tealPrimary, fontWeight = FontWeight.Bold)
                    }
                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.swipeVerifyLabel, style = MaterialTheme.typography.titleSmall, color = palette.emeraldSuccess, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.Verified, contentDescription = strings.swipeVerifyLabel, tint = palette.emeraldSuccess)
                    }
                }
            }
        }
    ) {
        TaskCardItem(
            task = task,
            subtasks = subtasks,
            expanded = expanded,
            onToggleExpand = onToggleExpand,
            onEdit = onEdit,
            onDelete = onDelete,
            onStatusChange = onStatusChange,
            onStartFocus = onStartFocus,
            onAddSubtask = onAddSubtask,
            onToggleSubtask = onToggleSubtask,
            onDeleteSubtask = onDeleteSubtask
        )
    }
}

@Composable
private fun TaskCardItem(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (TaskStatus) -> Unit,
    onStartFocus: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit
) {
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val status = TaskStatus.entries.firstOrNull { it.name == task.status } ?: TaskStatus.PENDING
    val statusColor = when (status) {
        TaskStatus.COMPLETED -> palette.emeraldSuccess
        TaskStatus.OVERDUE -> palette.crimsonError
        TaskStatus.IN_PROGRESS -> palette.tealPrimary
        TaskStatus.PAUSED -> palette.amberWarning
        TaskStatus.PENDING -> palette.blueSecondary
    }
    val deadlineStr = remember(task.deadlineMillis) {
        SimpleDateFormat("hh:mm a", Locale.US).format(Date(task.deadlineMillis))
    }
    var newSubtaskTitle by remember { mutableStateOf("") }

    CommandGlassCard(
        borderColor = if (task.isMandatory && status != TaskStatus.COMPLETED) palette.crimsonError.copy(alpha = 0.55f) else statusColor.copy(alpha = 0.28f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_card_${task.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactIconBadge(
                    icon = if (status == TaskStatus.COMPLETED) Icons.Default.CheckCircle else if (task.isMandatory) Icons.Default.Lock else Icons.Default.Checklist,
                    accent = if (task.isMandatory && status != TaskStatus.COMPLETED) palette.crimsonError else statusColor,
                    sizeDp = 36,
                    iconSizeDp = 19
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = palette.crimsonError, modifier = Modifier.size(18.dp))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(text = status.label.uppercase(), accent = statusColor)
            IconTagChip(icon = Icons.Default.Timer, label = "${task.estimatedMinutes}m", accent = palette.tealPrimary)
            IconTagChip(icon = Icons.Default.Schedule, label = deadlineStr, accent = palette.textSecondary)
            if (task.isMandatory) {
                StatusPill(text = strings.mandatoryBadge, accent = palette.crimsonError, icon = Icons.Default.Lock)
            }
        }

        val proofIcons = buildList<Pair<ImageVector, String>> {
            if (task.requireScreenshotProof) add(Icons.Default.Image to strings.proofItemScreenshot)
            if (task.requirePhotoProof) add(Icons.Default.PhotoCamera to strings.proofItemPhoto)
            if (task.requireWrittenReport) add(Icons.Default.Description to strings.proofItemReport)
            if (task.requireFocusSession) add(Icons.Default.Timer to strings.proofItemFocusSession)
            if (task.requireManualConfirm) add(Icons.Default.TaskAlt to strings.proofItemManualConfirm)
        }
        if (proofIcons.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(15.dp))
                proofIcons.forEach { (icon, desc) ->
                    MiniProofIconChip(icon = icon, contentDesc = desc, accent = palette.amberWarning)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (status != TaskStatus.COMPLETED) {
                CommandPrimaryButton(
                    text = strings.focusBtn,
                    icon = Icons.Default.PlayArrow,
                    onClick = onStartFocus,
                    modifier = Modifier.weight(1f)
                )
                CommandTonalButton(
                    text = strings.verifyBtn,
                    icon = Icons.Default.Verified,
                    accent = palette.emeraldSuccess,
                    onClick = { onStatusChange(TaskStatus.COMPLETED) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("complete_task_btn_${task.id}")
                )
            } else {
                CommandTonalButton(
                    text = strings.reopenTask,
                    accent = palette.blueSecondary,
                    onClick = { onStatusChange(TaskStatus.PENDING) },
                    modifier = Modifier.weight(1f)
                )
            }
            IconButton(onClick = onToggleExpand, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expand subtasks"
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TaskStatus.IN_PROGRESS, TaskStatus.PAUSED, TaskStatus.PENDING).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { onStatusChange(st) },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Subtasks (${subtasks.count { it.isDone }}/${subtasks.size})", style = MaterialTheme.typography.titleSmall)
                subtasks.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = sub.isDone, onCheckedChange = { onToggleSubtask(sub) })
                        Text(sub.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { onDeleteSubtask(sub.id) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete subtask", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newSubtaskTitle,
                        onValueChange = { newSubtaskTitle = it },
                        label = { Text("Subtask") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        onAddSubtask(newSubtaskTitle)
                        newSubtaskTitle = ""
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add subtask")
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniProofIconChip(
    icon: ImageVector,
    contentDesc: String,
    accent: Color
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(shape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
    }
}
