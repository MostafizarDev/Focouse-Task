package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ProofRecordEntity
import com.example.data.local.TaskEntity
import com.example.model.ProofType
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class TaskTemplatePreset(
    val chipLabel: String,
    val title: String,
    val description: String,
    val category: TaskCategory,
    val priority: TaskPriority,
    val estMinutes: Int,
    val requireScreenshot: Boolean,
    val requireFocus: Boolean
)

private val quickTaskTemplates = listOf(
    TaskTemplatePreset("Office Sprint", "Complete Primary Office Deliverable", "Deliver assigned module with tested output.", TaskCategory.OFFICE_WORK, TaskPriority.CRITICAL, 60, true, false),
    TaskTemplatePreset("Website Dev", "Ship Website / Portfolio Update", "Build, verify responsive UI, and commit changes.", TaskCategory.WEBSITE_DEVELOPMENT, TaskPriority.HIGH, 60, true, false),
    TaskTemplatePreset("English 30m", "English Speaking & Writing Drill", "30m active speaking practice + summary notes.", TaskCategory.ENGLISH_LEARNING, TaskPriority.HIGH, 30, false, true),
    TaskTemplatePreset("Freelancing", "Client Proposal / Project Delivery", "Complete client milestone or submit quality bids.", TaskCategory.FREELANCING, TaskPriority.HIGH, 45, true, false)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    initial: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (
        String, String, TaskCategory, TaskPriority, Long, Int, String,
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Int
    ) -> Unit
) {
    val palette = LocalFocusPalette.current
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.description.orEmpty()) }
    var category by rememberSaveable {
        mutableStateOf(TaskCategory.entries.firstOrNull { it.name == initial?.category } ?: TaskCategory.OFFICE_WORK)
    }
    var priority by rememberSaveable {
        mutableStateOf(TaskPriority.entries.firstOrNull { it.name == initial?.priority } ?: TaskPriority.HIGH)
    }
    var hoursFromNow by rememberSaveable { mutableIntStateOf(4) }
    var estimatedMinutes by rememberSaveable { mutableStateOf(initial?.estimatedMinutes?.toString() ?: "45") }
    var recurrence by rememberSaveable { mutableStateOf(initial?.recurrence ?: RecurrenceType.NONE.name) }
    var isMandatory by rememberSaveable { mutableStateOf(initial?.isMandatory ?: true) }
    var requirePhoto by rememberSaveable { mutableStateOf(initial?.requirePhotoProof ?: false) }
    var requireScreenshot by rememberSaveable { mutableStateOf(initial?.requireScreenshotProof ?: true) }
    var requireWritten by rememberSaveable { mutableStateOf(initial?.requireWrittenReport ?: true) }
    var requireFocus by rememberSaveable { mutableStateOf(initial?.requireFocusSession ?: false) }
    var requireConfirm by rememberSaveable { mutableStateOf(initial?.requireManualConfirm ?: true) }
    var reminderInterval by rememberSaveable { mutableStateOf(initial?.reminderIntervalMinutes?.toString() ?: "30") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.card) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Create Disciplined Task" else "Edit Task",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary
            )
            if (initial == null) {
                Text("1-Tap Templates", style = MaterialTheme.typography.labelLarge, color = palette.tealPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTaskTemplates.forEach { tpl ->
                        FilterChip(
                            selected = title == tpl.title,
                            onClick = {
                                title = tpl.title
                                description = tpl.description
                                category = tpl.category
                                priority = tpl.priority
                                estimatedMinutes = tpl.estMinutes.toString()
                                requireScreenshot = tpl.requireScreenshot
                                requireFocus = tpl.requireFocus
                            },
                            label = { Text(tpl.chipLabel) }
                        )
                    }
                }
            }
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

            CommandPrimaryButton(
                text = "Save Task",
                icon = Icons.Default.Verified,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_task_button")
            )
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
    existingProofs: List<ProofRecordEntity> = emptyList(),
    completedSessions: List<FocusSessionEntity> = emptyList(),
    onDismiss: () -> Unit,
    onStartFocusForTask: () -> Unit = {},
    onSubmit: (String, Uri?, Uri?, Boolean, String?) -> Unit,
    onRequestAiAdvisory: suspend (String, String, Uri) -> Result<String>
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var writtenReport by rememberSaveable(task.id) { mutableStateOf("") }
    var photoUriStr by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var screenshotUriStr by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var pendingCameraUriStr by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var confirmed by rememberSaveable(task.id) { mutableStateOf(false) }
    var aiAdvisory by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var aiLoading by rememberSaveable(task.id) { mutableStateOf(false) }

    val photoUri = photoUriStr?.let(Uri::parse)
    val screenshotUri = screenshotUriStr?.let(Uri::parse)

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val persisted = copyUriToProofFile(context, uri, "screenshot") ?: uri
                screenshotUriStr = persisted.toString()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUriStr != null) {
            photoUriStr = pendingCameraUriStr
        }
    }

    val savedHasScreenshot = existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.SCREENSHOT.name) && !it.mediaUriString.isNullOrBlank()
    }
    val savedHasPhoto = existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.PHOTO.name) && !it.mediaUriString.isNullOrBlank()
    }
    val savedHasReport = existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.WRITTEN_REPORT.name) && it.writtenReport.trim().length >= 10
    }
    val savedHasConfirm = existingProofs.any { it.manualConfirmed }
    val hasFocusCompleted = completedSessions.isNotEmpty() || existingProofs.any {
        it.proofTypesSubmitted.contains(ProofType.FOCUS_SESSION.name)
    }

    val screenshotReady = !task.requireScreenshotProof || screenshotUri != null || savedHasScreenshot
    val photoReady = !task.requirePhotoProof || photoUri != null || savedHasPhoto
    val reportReady = !task.requireWrittenReport || writtenReport.trim().length >= 10 || savedHasReport
    val focusReady = !task.requireFocusSession || hasFocusCompleted
    val confirmReady = !task.requireManualConfirm || confirmed || savedHasConfirm

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = { Text("${strings.proofDialogTitle}: ${task.title}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.canvas.copy(alpha = 0.65f))
                        .border(1.dp, palette.outline, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("Proof Checklist", style = MaterialTheme.typography.labelMedium, color = palette.tealPrimary)
                    if (task.requireScreenshotProof) {
                        ProofRequirementRow("Screenshot Upload", screenshotReady)
                    }
                    if (task.requirePhotoProof) {
                        ProofRequirementRow("Camera Photo", photoReady)
                    }
                    if (task.requireWrittenReport) {
                        ProofRequirementRow("Written Report (10+ chars)", reportReady)
                    }
                    if (task.requireFocusSession) {
                        ProofRequirementRow("Completed Focus Session", focusReady)
                    }
                    if (task.requireManualConfirm) {
                        ProofRequirementRow("Manual Confirmation", confirmReady)
                    }
                }

                if (task.requireFocusSession && !focusReady) {
                    CommandTonalButton(
                        text = strings.proofStartFocusNeeded,
                        icon = Icons.Default.PlayArrow,
                        accent = palette.amberWarning,
                        onClick = {
                            onDismiss()
                            onStartFocusForTask()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (task.requireScreenshotProof || !task.requirePhotoProof) {
                    CommandTonalButton(
                        text = if (screenshotUri != null || savedHasScreenshot) strings.proofScreenshotAttached else strings.proofScreenshotBtn,
                        icon = Icons.Default.Image,
                        accent = if (screenshotUri != null || savedHasScreenshot) palette.emeraldSuccess else palette.blueSecondary,
                        onClick = {
                            screenshotPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_screenshot_button")
                    )
                }

                if (task.requirePhotoProof) {
                    CommandTonalButton(
                        text = if (photoUri != null || savedHasPhoto) strings.proofPhotoAttached else strings.proofPhotoBtn,
                        icon = Icons.Default.CameraAlt,
                        accent = if (photoUri != null || savedHasPhoto) palette.emeraldSuccess else palette.blueSecondary,
                        onClick = {
                            val dir = File(context.filesDir, "proofs").apply { mkdirs() }
                            val file = File(dir, "proof_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            pendingCameraUriStr = uri.toString()
                            cameraLauncher.launch(uri)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("take_photo_proof_button")
                    )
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
                    CommandTonalButton(
                        text = if (aiLoading) "Reviewing..." else "AI Advisory Check (Optional)",
                        accent = palette.amberWarning,
                        enabled = !aiLoading,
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (aiAdvisory != null) {
                        Text(
                            text = "AI Advisory (optional): $aiAdvisory",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = writtenReport,
                    onValueChange = { writtenReport = it },
                    label = { Text(strings.proofReportLabel) },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("proof_report_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmed = !confirmed },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = confirmed || savedHasConfirm,
                        onCheckedChange = { confirmed = it },
                        modifier = Modifier.testTag("proof_manual_confirm_checkbox")
                    )
                    Text(strings.proofConfirmText, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            CommandPrimaryButton(
                text = strings.proofSubmitBtn,
                onClick = { onSubmit(writtenReport, photoUri, screenshotUri, confirmed || savedHasConfirm, aiAdvisory) },
                modifier = Modifier.testTag("submit_proof_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.proofCancelBtn) }
        }
    )
}

@Composable
private fun ProofRequirementRow(label: String, satisfied: Boolean) {
    val palette = LocalFocusPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (satisfied) palette.emeraldSuccess else palette.amberWarning,
            modifier = Modifier.height(16.dp)
        )
        Text(
            text = if (satisfied) "$label — Ready" else "$label — Required",
            style = MaterialTheme.typography.labelSmall,
            color = if (satisfied) palette.emeraldSuccess else palette.textSecondary,
            fontWeight = if (satisfied) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

private suspend fun copyUriToProofFile(context: Context, sourceUri: Uri, prefix: String): Uri? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "proofs").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (dest.exists() && dest.length() > 0L) {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
            } else {
                null
            }
        }.getOrNull()
    }
