package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var showIncompleteOnly by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var expandedTaskId by remember { mutableStateOf<Long?>(null) }

    val filteredTasks = remember(state.tasks, selectedCategory, showIncompleteOnly) {
        state.tasks.filter { task ->
            val catOk = selectedCategory == null || task.category == selectedCategory!!.name
            val statusOk = !showIncompleteOnly || task.status != TaskStatus.COMPLETED.name
            catOk && statusOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showCreateEditor = true
                },
                containerColor = TealPrimary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_task_fab")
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
                    Text("My Tasks", style = MaterialTheme.typography.headlineLarge)
                    FilterChip(
                        selected = showIncompleteOnly,
                        onClick = { showIncompleteOnly = !showIncompleteOnly },
                        label = { Text(if (showIncompleteOnly) "Incomplete Only" else "All Statuses") }
                    )
                }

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
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                            .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(40.dp))
                            Text("No tasks match this filter", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Tap + to add an Office Work, Website Development, Freelancing, or English Learning task.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
        ProofSubmissionSheet(
            task = pendingProofTask,
            onDismiss = onDismissProofSheet,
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
    val status = TaskStatus.entries.firstOrNull { it.name == task.status } ?: TaskStatus.PENDING
    val category = TaskCategory.entries.firstOrNull { it.name == task.category } ?: TaskCategory.OTHER
    val priority = TaskPriority.entries.firstOrNull { it.name == task.priority } ?: TaskPriority.MEDIUM
    val statusColor = when (status) {
        TaskStatus.COMPLETED -> EmeraldSuccess
        TaskStatus.OVERDUE -> CrimsonError
        TaskStatus.IN_PROGRESS -> TealPrimary
        TaskStatus.PAUSED -> AmberWarning
        TaskStatus.PENDING -> BlueSecondary
    }
    val deadlineStr = remember(task.deadlineMillis) {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(task.deadlineMillis))
    }
    var newSubtaskTitle by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (task.isMandatory && status != TaskStatus.COMPLETED) CrimsonError.copy(alpha = 0.55f) else NavyOutline,
                RoundedCornerShape(16.dp)
            )
            .testTag("task_item_card_${task.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(status.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = statusColor)
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(category.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (task.isMandatory) {
                        Text("• MANDATORY", style = MaterialTheme.typography.labelSmall, color = CrimsonError)
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = CrimsonError, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Text(task.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (task.description.isNotBlank()) {
                Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Text(
                text = "Priority: ${priority.label} • Est: ${task.estimatedMinutes}m • Due: $deadlineStr",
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
                    text = "Required Proof: ${proofLabels.joinToString(" + ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberWarning
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (status != TaskStatus.COMPLETED) {
                    Button(
                        onClick = onStartFocus,
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Focus", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onStatusChange(TaskStatus.COMPLETED) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("complete_task_btn_${task.id}")
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Complete", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onStatusChange(TaskStatus.PENDING) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reopen Task")
                    }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
    initial: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (
        String, String, TaskCategory, TaskPriority, Long, Int, String,
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Int
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember {
        mutableStateOf(TaskCategory.entries.firstOrNull { it.name == initial?.category } ?: TaskCategory.OFFICE_WORK)
    }
    var priority by remember {
        mutableStateOf(TaskPriority.entries.firstOrNull { it.name == initial?.priority } ?: TaskPriority.HIGH)
    }
    var hoursFromNow by remember { mutableStateOf(4) }
    var estimatedMinutes by remember { mutableStateOf(initial?.estimatedMinutes?.toString() ?: "45") }
    var recurrence by remember { mutableStateOf(initial?.recurrence ?: RecurrenceType.NONE.name) }
    var isMandatory by remember { mutableStateOf(initial?.isMandatory ?: true) }
    var requirePhoto by remember { mutableStateOf(initial?.requirePhotoProof ?: false) }
    var requireScreenshot by remember { mutableStateOf(initial?.requireScreenshotProof ?: true) }
    var requireWritten by remember { mutableStateOf(initial?.requireWrittenReport ?: true) }
    var requireFocus by remember { mutableStateOf(initial?.requireFocusSession ?: false) }
    var requireConfirm by remember { mutableStateOf(initial?.requireManualConfirm ?: true) }
    var reminderInterval by remember { mutableStateOf(initial?.reminderIntervalMinutes?.toString() ?: "30") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = NavyCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Create Disciplined Task" else "Edit Task",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Acceptance Criteria") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Category", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                }
            }
            Text("Priority & Recurrence", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskPriority.entries.forEach { prio ->
                    FilterChip(selected = priority == prio, onClick = { priority = prio }, label = { Text(prio.label) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RecurrenceType.entries.forEach { rec ->
                    FilterChip(selected = recurrence == rec.name, onClick = { recurrence = rec.name }, label = { Text(rec.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = estimatedMinutes,
                    onValueChange = { estimatedMinutes = it.filter(Char::isDigit) },
                    label = { Text("Est. Min") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = reminderInterval,
                    onValueChange = { reminderInterval = it.filter(Char::isDigit) },
                    label = { Text("Remind (m)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Deadline Preset", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(2 to "+2h", 4 to "+4h", 8 to "+8h", 24 to "Tomorrow").forEach { (h, label) ->
                    FilterChip(selected = hoursFromNow == h, onClick = { hoursFromNow = h }, label = { Text(label) })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mandatory Daily Task", style = MaterialTheme.typography.titleSmall)
                    Text("Blocks entertainment unlock until completed with proof.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = isMandatory, onCheckedChange = { isMandatory = it })
            }
            Text("Mixed Proof Requirements", style = MaterialTheme.typography.titleSmall)
            ProofToggle("Screenshot Upload", requireScreenshot) { requireScreenshot = it }
            ProofToggle("Photo Evidence", requirePhoto) { requirePhoto = it }
            ProofToggle("Written Completion Report (10+ chars)", requireWritten) { requireWritten = it }
            ProofToggle("Completed Focus Session", requireFocus) { requireFocus = it }
            ProofToggle("Explicit Manual Confirmation", requireConfirm) { requireConfirm = it }

            Button(
                onClick = {
                    val deadline = initial?.deadlineMillis ?: (System.currentTimeMillis() + hoursFromNow * 3_600_000L)
                    onSave(
                        title,
                        description,
                        category,
                        priority,
                        deadline,
                        estimatedMinutes.toIntOrNull() ?: 45,
                        recurrence,
                        isMandatory,
                        requirePhoto,
                        requireScreenshot,
                        requireWritten,
                        requireFocus,
                        requireConfirm,
                        reminderInterval.toIntOrNull() ?: 30
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_task_button")
            ) {
                Text("Save Task", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProofToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ProofSubmissionSheet(
    task: TaskEntity,
    onDismiss: () -> Unit,
    onSubmit: (String, Uri?, Uri?, Boolean, String?) -> Unit,
    onRequestAiAdvisory: suspend (String, String, Uri) -> Result<String>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var writtenReport by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var screenshotUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var confirmed by remember { mutableStateOf(false) }
    var aiAdvisory by remember { mutableStateOf<String?>(null) }
    var aiLoading by remember { mutableStateOf(false) }

    // Play-compliant zero-permission Android Photo Picker
    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) screenshotUri = uri }

    // Play-compliant zero-permission Camera capture via FileProvider
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) photoUri = pendingCameraUri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = { Text("Proof Required: ${task.title}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Mandatory or proof-configured tasks cannot be completed without auditable evidence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberWarning
                )
                if (task.requireScreenshotProof || !task.requirePhotoProof) {
                    OutlinedButton(
                        onClick = {
                            screenshotPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_screenshot_button")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (screenshotUri == null) "Upload Screenshot (Photo Picker)" else "Screenshot Attached ✓")
                    }
                }
                if (task.requirePhotoProof) {
                    OutlinedButton(
                        onClick = {
                            val dir = File(context.filesDir, "proofs").apply { mkdirs() }
                            val file = File(dir, "proof_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("take_photo_proof_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (photoUri == null) "Capture Photo Evidence" else "Photo Captured ✓")
                    }
                }
                val previewUri = screenshotUri ?: photoUri
                if (previewUri != null) {
                    AsyncImage(
                        model = previewUri,
                        contentDescription = "Attached proof preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    OutlinedButton(
                        onClick = {
                            aiLoading = true
                            scope.launch {
                                val res = onRequestAiAdvisory(task.title, writtenReport, previewUri)
                                aiAdvisory = res.fold(
                                    onSuccess = { it },
                                    onFailure = { "Advisory unavailable: ${it.localizedMessage}" }
                                )
                                aiLoading = false
                            }
                        },
                        enabled = !aiLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (aiLoading) "Reviewing..." else "Optional AI Advisory Check (Not Proof)")
                    }
                    if (aiAdvisory != null) {
                        Text(
                            text = "AI Advisory (never guarantees completion): $aiAdvisory",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedTextField(
                    value = writtenReport,
                    onValueChange = { writtenReport = it },
                    label = { Text("Written Completion Report (10+ chars)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("proof_report_input")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = confirmed,
                        onCheckedChange = { confirmed = it },
                        modifier = Modifier.testTag("proof_manual_confirm_checkbox")
                    )
                    Text("I honestly confirm I completed this work.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(writtenReport, photoUri, screenshotUri, confirmed, aiAdvisory) },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier.testTag("submit_proof_button")
            ) {
                Text("Submit Proof")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
