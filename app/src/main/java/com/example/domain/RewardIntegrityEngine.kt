package com.example.domain

import androidx.room.withTransaction
import com.example.data.local.FocusDatabase
import com.example.data.local.ProofRecordEntity
import com.example.data.local.RewardLedgerEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserSettings
import com.example.model.ProofType
import com.example.model.TaskStatus
import java.util.Calendar

sealed interface TaskCompletionCheck {
    data object Ready : TaskCompletionCheck
    data class MissingRequirements(val missing: List<String>) : TaskCompletionCheck
}

sealed interface EntertainmentUnlockState {
    data class Unlocked(val availableMinutes: Int, val sessionCapMinutes: Int) : EntertainmentUnlockState
    data class Locked(val reason: String, val availableMinutes: Int) : EntertainmentUnlockState
}

class RewardIntegrityEngine(private val db: FocusDatabase) {

    suspend fun validateTaskCompletion(task: TaskEntity): TaskCompletionCheck {
        val proofs = db.proofAndRewardDao().getProofsForTask(task.id)
        val completedSessions = db.focusSessionDao().getCompletedSessionsForTask(task.id)
        val missing = mutableListOf<String>()

        if (task.requirePhotoProof && proofs.none { it.proofTypesSubmitted.contains(ProofType.PHOTO.name) && !it.mediaUriString.isNullOrBlank() }) {
            missing.add("Photo evidence required")
        }
        if (task.requireScreenshotProof && proofs.none { it.proofTypesSubmitted.contains(ProofType.SCREENSHOT.name) && !it.mediaUriString.isNullOrBlank() }) {
            missing.add("Screenshot upload required")
        }
        if (task.requireWrittenReport && proofs.none { it.proofTypesSubmitted.contains(ProofType.WRITTEN_REPORT.name) && it.writtenReport.trim().length >= 10 }) {
            missing.add("Written completion report (10+ chars) required")
        }
        if (task.requireFocusSession && completedSessions.isEmpty() && proofs.none { it.proofTypesSubmitted.contains(ProofType.FOCUS_SESSION.name) }) {
            missing.add("Completed Focus Session required")
        }
        if (task.requireManualConfirm && proofs.none { it.manualConfirmed }) {
            missing.add("Explicit manual confirmation required")
        }
        if (task.isMandatory && proofs.isEmpty()) {
            missing.add("Mandatory task requires verified proof submission")
        }

        return if (missing.isEmpty()) TaskCompletionCheck.Ready else TaskCompletionCheck.MissingRequirements(missing)
    }

    suspend fun submitProofAndAttemptCompletion(
        proof: ProofRecordEntity,
        task: TaskEntity
    ): Result<Boolean> {
        return db.withTransaction {
            db.proofAndRewardDao().insertProof(proof)
            val check = validateTaskCompletion(task)
            if (check is TaskCompletionCheck.Ready) {
                val now = System.currentTimeMillis()
                db.taskDao().updateTask(
                    task.copy(
                        status = TaskStatus.COMPLETED.name,
                        completedAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                Result.success(true)
            } else {
                Result.success(false)
            }
        }
    }

    /**
     * Transactional, idempotent focus reward credit.
     * Prevents duplicate rewards for the same FocusSessionEntity and caps daily earned minutes.
     */
    suspend fun creditFocusSessionReward(sessionId: Long, settings: UserSettings): Result<Int> {
        return db.withTransaction {
            val session = db.focusSessionDao().getById(sessionId)
                ?: return@withTransaction Result.failure(IllegalStateException("Focus session not found"))

            if (!session.completed || session.interrupted) {
                return@withTransaction Result.success(0)
            }

            val updatedRows = db.focusSessionDao().markRewardGrantedAtomically(sessionId)
            if (updatedRows == 0) {
                // Already rewarded once; strictly prevent duplicate rewards.
                return@withTransaction Result.success(0)
            }

            val actualMinutes = (session.actualFocusedSeconds / 60L).toInt()
            val minFocusPerBlock = settings.focusMinutesPerRewardBlock.coerceAtLeast(10)
            val rewardPerBlock = settings.rewardMinutesPerBlock.coerceAtLeast(1)
            val rawEarned = (actualMinutes * rewardPerBlock) / minFocusPerBlock
            if (rawEarned <= 0) {
                return@withTransaction Result.success(0)
            }

            val dateKey = DateKeys.fromMillis(session.startedAtMillis)
            val alreadyEarnedToday = db.proofAndRewardDao().getEarnedMinutesForDate(dateKey)
            val remainingCap = (settings.maxDailyEntertainmentMinutes - alreadyEarnedToday).coerceAtLeast(0)
            val granted = rawEarned.coerceAtMost(remainingCap)

            if (granted > 0) {
                db.proofAndRewardDao().insertRewardEntry(
                    RewardLedgerEntity(
                        dateKey = dateKey,
                        minutesDelta = granted,
                        reason = "Completed ${actualMinutes}m focus session: ${session.taskTitle}",
                        sourceType = "FOCUS_SESSION",
                        sourceRefId = sessionId
                    )
                )
            }
            Result.success(granted)
        }
    }

    suspend fun evaluateAndGrantMandatoryDailyBonus(settings: UserSettings): Int {
        val today = DateKeys.today()
        return db.withTransaction {
            val alreadyGranted = db.proofAndRewardDao().countSourceEntriesForDate(today, "MANDATORY_BONUS") > 0
            if (alreadyGranted) return@withTransaction 0

            val tasks = db.taskDao().getAllTasksOnce()
            val mandatoryTasks = tasks.filter { it.isMandatory }
            if (mandatoryTasks.isEmpty()) return@withTransaction 0

            val allDone = mandatoryTasks.all { it.status == TaskStatus.COMPLETED.name }
            if (!allDone) return@withTransaction 0

            val alreadyEarned = db.proofAndRewardDao().getEarnedMinutesForDate(today)
            val remainingCap = (settings.maxDailyEntertainmentMinutes - alreadyEarned).coerceAtLeast(0)
            val bonus = settings.mandatoryTasksBonusMinutes.coerceAtMost(remainingCap)
            if (bonus > 0) {
                db.proofAndRewardDao().insertRewardEntry(
                    RewardLedgerEntity(
                        dateKey = today,
                        minutesDelta = bonus,
                        reason = "All mandatory daily tasks completed with proof",
                        sourceType = "MANDATORY_BONUS"
                    )
                )
            }
            bonus
        }
    }

    suspend fun consumeEntertainmentMinutes(minutes: Int, appLabel: String): Result<Int> {
        if (minutes <= 0) return Result.success(0)
        val today = DateKeys.today()
        return db.withTransaction {
            val balance = db.proofAndRewardDao().getNetMinutesForDate(today).coerceAtLeast(0)
            val deducted = minutes.coerceAtMost(balance)
            if (deducted > 0) {
                db.proofAndRewardDao().insertRewardEntry(
                    RewardLedgerEntity(
                        dateKey = today,
                        minutesDelta = -deducted,
                        reason = "Entertainment session on $appLabel ($deducted min)",
                        sourceType = "ENTERTAINMENT_SPENT"
                    )
                )
            }
            Result.success(deducted)
        }
    }

    fun evaluateEntertainmentUnlock(
        tasks: List<TaskEntity>,
        netMinutesToday: Int,
        settings: UserSettings,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): EntertainmentUnlockState {
        val incompleteMandatory = tasks.filter { it.isMandatory && it.status != TaskStatus.COMPLETED.name }
        if (incompleteMandatory.isNotEmpty()) {
            return EntertainmentUnlockState.Locked(
                reason = "${incompleteMandatory.size} mandatory task(s) still incomplete",
                availableMinutes = netMinutesToday.coerceAtLeast(0)
            )
        }
        val inPermittedHours = isHourInWindow(
            currentHour,
            settings.permittedEntertainmentStartHour,
            settings.permittedEntertainmentEndHour
        )
        if (!inPermittedHours) {
            return EntertainmentUnlockState.Locked(
                reason = "Outside permitted entertainment window (${settings.permittedEntertainmentStartHour}:00–${settings.permittedEntertainmentEndHour}:00)",
                availableMinutes = netMinutesToday.coerceAtLeast(0)
            )
        }
        if (netMinutesToday <= 0) {
            return EntertainmentUnlockState.Locked(
                reason = "0 entertainment minutes earned. Complete focus sessions first.",
                availableMinutes = 0
            )
        }
        return EntertainmentUnlockState.Unlocked(
            availableMinutes = netMinutesToday,
            sessionCapMinutes = minOf(netMinutesToday, settings.maxEntertainmentSessionMinutes)
        )
    }

    companion object {
        fun isHourInWindow(hour: Int, startHour: Int, endHour: Int): Boolean {
            return if (startHour <= endHour) {
                hour in startHour until endHour
            } else {
                hour >= startHour || hour < endHour
            }
        }
    }
}
