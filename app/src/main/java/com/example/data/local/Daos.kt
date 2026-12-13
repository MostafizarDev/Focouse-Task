package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END ASC, isMandatory DESC, deadlineMillis ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
    fun observeSubtasksForTask(taskId: Long): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC, id ASC")
    fun observeAllSubtasks(): Flow<List<SubtaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtask(subtask: SubtaskEntity): Long

    @Update
    suspend fun updateSubtask(subtask: SubtaskEntity)

    @Query("DELETE FROM subtasks WHERE id = :subtaskId")
    suspend fun deleteSubtaskById(subtaskId: Long)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FocusSessionEntity?

    @Query("SELECT * FROM focus_sessions WHERE taskId = :taskId AND completed = 1")
    suspend fun getCompletedSessionsForTask(taskId: Long): List<FocusSessionEntity>

    @Query("SELECT * FROM focus_sessions WHERE completed = 1 AND interrupted = 0")
    suspend fun getAllCompletedSessionsOnce(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Update
    suspend fun updateSession(session: FocusSessionEntity)

    @Query("UPDATE focus_sessions SET rewardGranted = 1 WHERE id = :sessionId AND rewardGranted = 0")
    suspend fun markRewardGrantedAtomically(sessionId: Long): Int
}

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY isBlocked DESC, appLabel ASC")
    fun observeBlockedApps(): Flow<List<BlockedAppEntity>>

    @Query("SELECT * FROM blocked_apps WHERE isBlocked = 1")
    suspend fun getActiveBlockedAppsOnce(): List<BlockedAppEntity>

    @Query("SELECT * FROM blocked_apps WHERE packageName = :pkg LIMIT 1")
    suspend fun getBlockedApp(pkg: String): BlockedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedApp(app: BlockedAppEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(apps: List<BlockedAppEntity>)

    @Query("UPDATE blocked_apps SET blockCount = blockCount + 1, lastBlockedAtMillis = :timestamp WHERE packageName = :pkg")
    suspend fun incrementBlockCount(pkg: String, timestamp: Long)

    @Query("DELETE FROM blocked_apps WHERE packageName = :pkg")
    suspend fun removeBlockedApp(pkg: String)

    @Query("UPDATE blocked_apps SET isBlocked = 0")
    suspend fun clearAllBlockedApps()
}

@Dao
interface AppUsageDao {
    @Query("SELECT * FROM app_usage_records WHERE dateKey = :dateKey ORDER BY foregroundMinutes DESC")
    fun observeUsageForDate(dateKey: String): Flow<List<AppUsageRecordEntity>>

    @Query("SELECT * FROM app_usage_records ORDER BY recordedAtMillis DESC")
    fun observeAllUsage(): Flow<List<AppUsageRecordEntity>>

    @Query("DELETE FROM app_usage_records WHERE dateKey = :dateKey")
    suspend fun deleteForDate(dateKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<AppUsageRecordEntity>)

    @Transaction
    suspend fun replaceForDate(dateKey: String, records: List<AppUsageRecordEntity>) {
        deleteForDate(dateKey)
        if (records.isNotEmpty()) insertAll(records)
    }
}

@Dao
interface ProofAndRewardDao {
    @Query("SELECT * FROM proof_records ORDER BY submittedAtMillis DESC")
    fun observeProofRecords(): Flow<List<ProofRecordEntity>>

    @Query("SELECT * FROM proof_records WHERE taskId = :taskId ORDER BY submittedAtMillis DESC")
    suspend fun getProofsForTask(taskId: Long): List<ProofRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProof(proof: ProofRecordEntity): Long

    @Query("SELECT * FROM rewards_ledger ORDER BY createdAtMillis DESC")
    fun observeRewardLedger(): Flow<List<RewardLedgerEntity>>

    @Query("SELECT COALESCE(SUM(minutesDelta), 0) FROM rewards_ledger WHERE dateKey = :dateKey")
    suspend fun getNetMinutesForDate(dateKey: String): Int

    @Query("SELECT COALESCE(SUM(minutesDelta), 0) FROM rewards_ledger WHERE dateKey = :dateKey AND minutesDelta > 0")
    suspend fun getEarnedMinutesForDate(dateKey: String): Int

    @Query("SELECT COUNT(*) FROM rewards_ledger WHERE dateKey = :dateKey AND sourceType = :sourceType")
    suspend fun countSourceEntriesForDate(dateKey: String, sourceType: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewardEntry(entry: RewardLedgerEntity): Long

    @Query("SELECT * FROM emergency_overrides ORDER BY createdAtMillis DESC")
    fun observeEmergencyOverrides(): Flow<List<EmergencyOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyOverride(entry: EmergencyOverrideEntity): Long
}

@Dao
interface DailyLogAndScheduleDao {
    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC")
    fun observeDailyLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC")
    suspend fun getAllDailyLogsOnce(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyLog(dateKey: String): DailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Query("SELECT * FROM schedule_blocks ORDER BY sortOrder ASC, startHour ASC, startMinute ASC")
    fun observeScheduleBlocks(): Flow<List<ScheduleBlockEntity>>

    @Query("SELECT * FROM schedule_blocks ORDER BY sortOrder ASC, startHour ASC, startMinute ASC")
    suspend fun getScheduleBlocksOnce(): List<ScheduleBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleBlock(block: ScheduleBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleBlocks(blocks: List<ScheduleBlockEntity>)

    @Update
    suspend fun updateScheduleBlock(block: ScheduleBlockEntity)

    @Query("DELETE FROM schedule_blocks WHERE id = :id")
    suspend fun deleteScheduleBlock(id: Long)

    @Query("SELECT * FROM notifications ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeNotifications(): Flow<List<DisciplineNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: DisciplineNotificationEntity): Long

    @Query("UPDATE notifications SET dismissed = 1 WHERE id = :id")
    suspend fun dismissNotification(id: Long)
}
