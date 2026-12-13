package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.model.TaskCategory
import com.example.model.TaskPriority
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
    val overdueCount = state.tasks.count { it.status == TaskStatus.OVERDUE.name }
    val doneCount = state.tasks.count { it.status == TaskStatus.COMPLETED.name }

    Scaffold(
        containerColor = palette.canvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showCreateEditor = true
                },
                containerColor = palette.tealPrimary,
                contentColor = palette.onPrimaryAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(palette.tealPrimary, palette.blueSecondary)))
                    .testTag("add_task_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Task")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.myTasksTitle, style = MaterialTheme.typography.headlineLarge)
                    FilterChip(
                        selected = showIncompleteOnly,
                        onClick = { showIncompleteOnly = !showIncompleteOnly },
                        label = { Text(if (showIncompleteOnly) strings.pendingLabel else "All") }
                    )
                }

                Row(
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(text = "$pendingCount ${strings.pendingLabel}", accent = palette.blueSecondary)
                    if (overdueCount > 0) StatusPill(text = "$overdueCount Overdue", accent = palette.crimsonError)
                    StatusPill(text = "$doneCount ${strings.doneLabel}", accent = palette.emeraldSuccess)
                }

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
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${state.tasks.size})") }
                    )
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                if (filteredTasks.isEmpty()) {
                    CommandGlassCard(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(40.dp))
                            Text("No tasks match this filter", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Tap + to add a task or use a 1-tap preset template.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredTasks, key = { it.id }) { task ->
                            TaskCardItem(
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
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }
            }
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
    val category = TaskCategory.entries.firstOrNull { it.name == task.category } ?: TaskCategory.OTHER
    val priority = TaskPriority.entries.firstOrNull { it.name == task.priority } ?: TaskPriority.MEDIUM
    val statusColor = when (status) {
        TaskStatus.COMPLETED -> palette.emeraldSuccess
        TaskStatus.OVERDUE -> palette.crimsonError
        TaskStatus.IN_PROGRESS -> palette.tealPrimary
        TaskStatus.PAUSED -> palette.amberWarning
        TaskStatus.PENDING -> palette.blueSecondary
    }
    val deadlineStr = remember(task.deadlineMillis) {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(task.deadlineMillis))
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = status.label.uppercase(), accent = statusColor)
                if (task.isMandatory) {
                    StatusPill(text = strings.mandatoryBadge, accent = palette.crimsonError)
                }
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = palette.crimsonError, modifier = Modifier.size(18.dp))
                }
            }
        }

        Text(task.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (task.description.isNotBlank()) {
            Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Text(
            text = "${category.label} • ${priority.label} • ${task.estimatedMinutes}m • $deadlineStr",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val proofLabels = buildList {
            if (task.requireScreenshotProof) add("Screenshot")
            if (task.requirePhotoProof) add("Photo")
            if (task.requireWrittenReport) add("Report")
            if (task.requireFocusSession) add("Focus")
            if (task.requireManualConfirm) add("Confirm")
        }
        if (proofLabels.isNotEmpty()) {
            Text(
                text = "Proof: ${proofLabels.joinToString(" + ")}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.amberWarning
            )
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
            IconButton(onClick = onToggleExpand) {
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
                        IconButton(onClick = { onDeleteSubtask(sub.id) }, modifier = Modifier.size(32.dp)) {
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
                        label = { Text("Add subtask") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        onAddSubtask(newSubtaskTitle)
                        newSubtaskTitle = ""
                    }) {
                        Text("Add")
                    }
                }
            }
        }
    }
}
