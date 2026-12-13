package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ProofType
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: String = TaskCategory.OFFICE_WORK.name,
    val priority: String = TaskPriority.HIGH.name,
    val status: String = TaskStatus.PENDING.name,
    val startTimeMillis: Long? = null,
    val deadlineMillis: Long,
    val estimatedMinutes: Int = 45,
    val recurrence: String = RecurrenceType.NONE.name,
    val isMandatory: Boolean = false,
    val requirePhotoProof: Boolean = false,
    val requireScreenshotProof: Boolean = false,
    val requireWrittenReport: Boolean = true,
    val requireFocusSession: Boolean = false,
    val requireManualConfirm: Boolean = true,
    val reminderIntervalMinutes: Int = 30,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val title: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long? = null,
    val taskTitle: String = "Deep Work Session",
    val plannedMinutes: Int,
    val actualFocusedSeconds: Long = 0L,
    val breakMinutes: Int = 5,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val endedAtMillis: Long? = null,
    val completed: Boolean = false,
    val interrupted: Boolean = false,
    val interruptionReason: String? = null,
    val rewardGranted: Boolean = false
)

@Entity(tableName = "app_usage_records")
data class AppUsageRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val packageName: String,
    val appLabel: String,
    val foregroundMinutes: Int,
    val isSocialOrEntertainment: Boolean = false,
    val recordedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val categoryLabel: String = "Distraction",
    val isBlocked: Boolean = true,
    val qualifiesForRewardUnlock: Boolean = true,
    val dailyLimitMinutes: Int = 15,
    val blockCount: Int = 0,
    val lastBlockedAtMillis: Long? = null
)

@Entity(tableName = "proof_records")
data class ProofRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val taskTitle: String,
    val proofTypesSubmitted: String,
    val writtenReport: String = "",
    val mediaUriString: String? = null,
    val proofTypePrimary: String = ProofType.WRITTEN_REPORT.name,
    val focusSessionId: Long? = null,
    val aiAdvisoryNote: String? = null,
    val manualConfirmed: Boolean = false,
    val submittedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "rewards_ledger")
data class RewardLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val minutesDelta: Int,
    val reason: String,
    val sourceType: String,
    val sourceRefId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val dateKey: String,
    val completedToday: String,
    val failedToComplete: String,
    val socialMediaWastedMinutes: Int,
    val focusedWorkMinutes: Int,
    val improveTomorrow: String,
    val focusScoreSnapshot: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class DisciplineNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val message: String,
    val type: String,
    val taskId: Long? = null,
    val dismissed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "schedule_blocks")
data class ScheduleBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val title: String,
    val description: String,
    val blockType: String,
    val isCommitted: Boolean = true,
    val sortOrder: Int = 0,
    val alarmEnabled: Boolean = true,
    val completedDateKey: String = ""
)

@Entity(tableName = "emergency_overrides")
data class EmergencyOverrideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val targetPackageName: String,
    val targetAppLabel: String,
    val reason: String,
    val grantedMinutes: Int = 5,
    val createdAtMillis: Long = System.currentTimeMillis()
)
