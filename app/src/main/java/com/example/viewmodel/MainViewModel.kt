package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiHeadmasterRepository
import com.example.blocker.AppMonitorService
import com.example.blocker.DeviceOwnerController
import com.example.blocker.DeviceOwnerEligibility
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.EnforcementHealthReport
import com.example.blocker.InstalledLauncherApp
import com.example.blocker.UsageStatsHelper
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.coach.TtsStatus
import com.example.data.local.AppUsageRecordEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DisciplineNotificationEntity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ProofRecordEntity
import com.example.data.local.RewardLedgerEntity
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.domain.DateKeys
import com.example.domain.EntertainmentUnlockState
import com.example.domain.FocusScoreBreakdown
import com.example.domain.FocusScoreEngine
import com.example.domain.RewardIntegrityEngine
import com.example.domain.ScheduleFallbackAdvisor
import com.example.domain.TaskCompletionCheck
import com.example.focus.FocusTimerService
import com.example.focus.FocusTimerSnapshot
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.ProofType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.reminders.ReminderScheduler
import com.example.reminders.RoutineAlarmScheduler
import com.example.sync.CloudSyncRepository
import com.example.ui.i18n.stringsFor
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class CoachMessage(
    val id: Long = System.currentTimeMillis(),
    val isUser: Boolean,
    val text: String,
    val isOfflineFallback: Boolean = false
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val text: String) : CoachUiState
    data class Success(val text: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val tasks: List<TaskEntity> = emptyList(),
    val subtasksByTask: Map<Long, List<SubtaskEntity>> = emptyMap(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val blockedApps: List<BlockedAppEntity> = emptyList(),
    val todayUsage: List<AppUsageRecordEntity> = emptyList(),
    val allUsage: List<AppUsageRecordEntity> = emptyList(),
    val proofRecords: List<ProofRecordEntity> = emptyList(),
    val rewardLedger: List<RewardLedgerEntity> = emptyList(),
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val scheduleBlocks: List<ScheduleBlockEntity> = emptyList(),
    val emergencyOverrides: List<EmergencyOverrideEntity> = emptyList(),
    val notifications: List<DisciplineNotificationEntity> = emptyList(),
    val timer: FocusTimerSnapshot = FocusTimerSnapshot(),
    val isMonitorRunning: Boolean = false,
    val enforcementHealth: EnforcementHealthReport? = null,
    val ttsStatus: TtsStatus = TtsStatus(),
    val focusScore: FocusScoreBreakdown = FocusScoreBreakdown(0, 0, 0, 0, 0, 0, ""),
    val streakDays: Int = 0,
    val todayFocusMinutes: Int = 0,
    val todaySocialMinutes: Int = 0,
    val availableEntertainmentMinutes: Int = 0,
    val entertainmentUnlockState: EntertainmentUnlockState = EntertainmentUnlockState.Locked("No focus earned", 0)
)

class MainViewModel(
    private val appContext: Context,
    private val db: FocusDatabase,
    private val settingsStore: UserSettingsStore,
    private val rewardEngine: RewardIntegrityEngine,
    private val aiRepo: AiHeadmasterRepository,
    private val cloudSync: CloudSyncRepository,
    private val ttsManager: HeadmasterTtsManager
) : ViewModel() {

    private val _installedApps = MutableStateFlow<List<InstalledLauncherApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledLauncherApp>> = _installedApps.asStateFlow()

    private val _enforcementHealth = MutableStateFlow<EnforcementHealthReport?>(null)
    private val _deviceOwnerEligibility = MutableStateFlow(DeviceOwnerController.checkEligibility(appContext))
    val deviceOwnerEligibility: StateFlow<DeviceOwnerEligibility> = _deviceOwnerEligibility.asStateFlow()

    private val _coachMessages = MutableStateFlow(
        listOf(
            CoachMessage(
                isUser = false,
                text = "আবার কি সময় নষ্ট করবে, নাকি আজ শৃঙ্খলার সাথে কাজ শেষ করবে? প্রথমে আজকের বাধ্যতামূলক কাজগুলো শেষ করো, তারপর বিনোদন।",
                isOfflineFallback = true
            )
        )
    )
    val coachMessages: StateFlow<List<CoachMessage>> = _coachMessages.asStateFlow()

    private val _coachUiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachUiState: StateFlow<CoachUiState> = _coachUiState.asStateFlow()

    private val _modelProbeResult = MutableStateFlow<String?>(null)
    val modelProbeResult: StateFlow<String?> = _modelProbeResult.asStateFlow()

    private val _syncUserEmail = MutableStateFlow(Firebase.auth.currentUser?.email)
    val syncUserEmail: StateFlow<String?> = _syncUserEmail.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _pendingProofTask = MutableStateFlow<TaskEntity?>(null)
    val pendingProofTask: StateFlow<TaskEntity?> = _pendingProofTask.asStateFlow()

    private val coreA = combine(
        settingsStore.settingsFlow,
        db.taskDao().observeAllTasks(),
        db.taskDao().observeAllSubtasks(),
        db.focusSessionDao().observeAllSessions(),
        db.blockedAppDao().observeBlockedApps()
    ) { settings, tasks, subtasks, sessions, blockedApps ->
        CoreBundleA(settings, tasks, subtasks, sessions, blockedApps)
    }

    private val coreB = combine(
        db.appUsageDao().observeUsageForDate(DateKeys.today()),
        db.appUsageDao().observeAllUsage(),
        db.proofAndRewardDao().observeProofRecords(),
        db.proofAndRewardDao().observeRewardLedger(),
        db.dailyLogAndScheduleDao().observeDailyLogs()
    ) { todayUsage, allUsage, proofs, ledger, logs ->
        CoreBundleB(todayUsage, allUsage, proofs, ledger, logs)
    }

    private val coreC = combine(
        db.dailyLogAndScheduleDao().observeScheduleBlocks(),
        db.proofAndRewardDao().observeEmergencyOverrides(),
        db.dailyLogAndScheduleDao().observeNotifications(),
        FocusTimerService.timerState,
        AppMonitorService.isRunning
    ) { schedule, overrides, notifications, timer, monitorRunning ->
        CoreBundleC(schedule, overrides, notifications, timer, monitorRunning)
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreA,
        coreB,
        coreC,
        _enforcementHealth,
        ttsManager.status
    ) { a, b, c, health, ttsStatus ->
        val currentDayKey = DateKeys.today()
        val todaySessions = a.sessions.filter { DateKeys.fromMillis(it.startedAtMillis) == currentDayKey }
        val todayFocusMinutes = (todaySessions.sumOf { it.actualFocusedSeconds } / 60L).toInt()
        val todaySocialMinutes = b.todayUsage.filter { it.isSocialOrEntertainment }.sumOf { it.foregroundMinutes }
        val todayOverrides = FocusScoreEngine.countOverridesForDate(c.overrides, currentDayKey)
        val hasTodayLog = b.logs.any { it.dateKey == currentDayKey }
        val focusScore = FocusScoreEngine.compute(
            tasks = a.tasks,
            todayFocusMinutes = todayFocusMinutes,
            dailyFocusGoalMinutes = a.settings.dailyFocusGoalMinutes,
            socialMediaMinutes = todaySocialMinutes,
            todayOverridesCount = todayOverrides,
            hasTodayDailyLog = hasTodayLog
        )
        val netRewardToday = b.ledger
            .filter { it.dateKey == currentDayKey }
            .sumOf { it.minutesDelta }
            .coerceAtLeast(0)
        val unlockState = rewardEngine.evaluateEntertainmentUnlock(a.tasks, netRewardToday, a.settings)
        val streak = FocusScoreEngine.calculateStreakDays(b.logs, a.sessions)

        MainUiState(
            settings = a.settings,
            tasks = a.tasks,
            subtasksByTask = a.subtasks.groupBy { it.taskId },
            sessions = a.sessions,
            blockedApps = a.blockedApps,
            todayUsage = b.todayUsage,
            allUsage = b.allUsage,
            proofRecords = b.proofs,
            rewardLedger = b.ledger,
            dailyLogs = b.logs,
            scheduleBlocks = c.schedule,
            emergencyOverrides = c.overrides,
            notifications = c.notifications,
            timer = c.timer,
            isMonitorRunning = c.monitorRunning,
            enforcementHealth = health,
            ttsStatus = ttsStatus,
            focusScore = focusScore,
            streakDays = streak,
            todayFocusMinutes = todayFocusMinutes,
            todaySocialMinutes = todaySocialMinutes,
            availableEntertainmentMinutes = netRewardToday,
            entertainmentUnlockState = unlockState
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), MainUiState())

    init {
        refreshSystemState()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun dismissProofSheet() {
        _pendingProofTask.value = null
    }

    fun openProofSheet(task: TaskEntity) {
        _pendingProofTask.value = task
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            val snapshot = EnforcementHealthEvaluator.captureSnapshot(appContext, AppMonitorService.isRunning.value)
            val settings = uiState.value.settings
            val expected = settings.onboardingConfirmed && (settings.blockingScheduleEnabled || settings.disciplineMode != DisciplineMode.NORMAL)
            _enforcementHealth.value = EnforcementHealthEvaluator.evaluate(snapshot, expected)
            _deviceOwnerEligibility.value = DeviceOwnerController.checkEligibility(appContext)
            _syncUserEmail.value = cloudSync.currentUser()?.email

            val apps = withContext(Dispatchers.IO) {
                db.blockedAppDao().getActiveBlockedAppsOnce()
                    .filter { UsageStatsHelper.isBankOrFinancialApp(appContext, it.packageName, it.appLabel) }
                    .forEach { db.blockedAppDao().removeBlockedApp(it.packageName) }
                UsageStatsHelper.getInstalledLaunchableApps(appContext)
            }
            _installedApps.value = apps

            val blocks = withContext(Dispatchers.IO) {
                db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
            }
            RoutineAlarmScheduler.rescheduleAll(appContext, blocks)

            refreshTodayUsage()
            checkMorningBriefingIfDue()
        }
    }

    fun checkMorningBriefingIfDue() {
        viewModelScope.launch {
            val settings = settingsStore.settingsFlow.first()
            if (!settings.onboardingConfirmed || !settings.autoMorningBriefingEnabled) return@launch
            val today = DateKeys.today()
            if (settings.lastMorningGreetingDateKey == today) return@launch

            val cal = java.util.Calendar.getInstance()
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
            settingsStore.update { it.copy(lastMorningGreetingDateKey = today) }

            val state = uiState.value
            val pending = state.tasks.count { it.status != TaskStatus.COMPLETED.name }
            val speech = OfflineHeadmasterBank.buildMorningGreetingSpeech(
                language = settings.ttsLanguage,
                pendingTasks = pending,
                streakDays = state.streakDays,
                dayIndex = dayOfYear,
                hour = hour
            )
            if (settings.ttsEnabled) {
                ttsManager.speak(speech, settings)
            }
        }
    }

    fun playDailyMotivationNow() {
        val state = uiState.value
        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val pending = state.tasks.count { it.status != TaskStatus.COMPLETED.name }
        val speech = OfflineHeadmasterBank.buildMorningGreetingSpeech(
            language = state.settings.ttsLanguage,
            pendingTasks = pending,
            streakDays = state.streakDays,
            dayIndex = dayOfYear,
            hour = hour
        )
        val spoke = ttsManager.speak(speech, state.settings.copy(ttsEnabled = true), forceBypassCooldown = true)
        if (!spoke) {
            _toastMessage.value = "Speech engine initializing. Try again in a moment."
        }
    }

    fun refreshTodayUsage() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!EnforcementHealthEvaluator.hasUsageStatsPermission(appContext)) return@launch
            val blockedPkgs = db.blockedAppDao().getActiveBlockedAppsOnce().map { it.packageName }.toSet()
            val records = UsageStatsHelper.queryTodayAppUsage(appContext, blockedPkgs)
            db.appUsageDao().replaceForDate(DateKeys.today(), records)
        }
    }

    fun confirmOnboardingStrict() {
        viewModelScope.launch {
            settingsStore.confirmOnboardingStrictDefaults()
            ReminderScheduler.scheduleAll(appContext, uiState.value.settings.repeatReminderIntervalMinutes)
            val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
            RoutineAlarmScheduler.rescheduleAll(appContext, blocks)
            val startRes = AppMonitorService.start(appContext)
            if (startRes.isFailure) {
                _toastMessage.value = "Strict Mode enabled. Grant permissions in App Blocker to activate guard."
            } else {
                _toastMessage.value = "Strict Mode activated with Bengali Headmaster voice."
            }
            refreshSystemState()
        }
    }

    fun toggleMonitorService(start: Boolean) {
        viewModelScope.launch {
            if (start) {
                val res = AppMonitorService.start(appContext)
                if (res.isFailure) {
                    _toastMessage.value = "Unable to start Monitor Service: ${res.exceptionOrNull()?.localizedMessage}"
                }
            } else {
                AppMonitorService.stop(appContext)
            }
            refreshSystemState()
        }
    }

    fun saveTask(
        existingId: Long?,
        title: String,
        description: String,
        category: TaskCategory,
        priority: TaskPriority,
        deadlineMillis: Long,
        estimatedMinutes: Int,
        recurrenceName: String,
        isMandatory: Boolean,
        requirePhoto: Boolean,
        requireScreenshot: Boolean,
        requireWritten: Boolean,
        requireFocusSession: Boolean,
        requireManualConfirm: Boolean,
        reminderIntervalMinutes: Int
    ) {
        if (title.isBlank()) {
            _toastMessage.value = "Task title cannot be empty."
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = existingId?.let { db.taskDao().getTaskById(it) }
            val entity = TaskEntity(
                id = existing?.id ?: 0L,
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                priority = priority.name,
                status = existing?.status ?: TaskStatus.PENDING.name,
                startTimeMillis = existing?.startTimeMillis ?: now,
                deadlineMillis = deadlineMillis,
                estimatedMinutes = estimatedMinutes.coerceIn(5, 480),
                recurrence = recurrenceName,
                isMandatory = isMandatory,
                requirePhotoProof = requirePhoto,
                requireScreenshotProof = requireScreenshot,
                requireWrittenReport = requireWritten,
                requireFocusSession = requireFocusSession,
                requireManualConfirm = requireManualConfirm,
                reminderIntervalMinutes = reminderIntervalMinutes.coerceIn(10, 240),
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
                completedAtMillis = existing?.completedAtMillis
            )
            db.taskDao().insertTask(entity)
            _toastMessage.value = if (existing == null) "Task created." else "Task updated."
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            db.taskDao().deleteTaskById(taskId)
            _toastMessage.value = "Task deleted."
        }
    }

    fun updateTaskStatus(task: TaskEntity, targetStatus: TaskStatus) {
        if (targetStatus == TaskStatus.COMPLETED) {
            attemptCompleteTask(task)
            return
        }
        viewModelScope.launch {
            db.taskDao().updateTask(
                task.copy(
                    status = targetStatus.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun attemptCompleteTask(task: TaskEntity) {
        viewModelScope.launch {
            when (val check = rewardEngine.validateTaskCompletion(task)) {
                is TaskCompletionCheck.Ready -> {
                    val now = System.currentTimeMillis()
                    db.taskDao().updateTask(
                        task.copy(
                            status = TaskStatus.COMPLETED.name,
                            completedAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                    val bonus = rewardEngine.evaluateAndGrantMandatoryDailyBonus(uiState.value.settings)
                    _toastMessage.value = if (bonus > 0) {
                        "Task completed! +${bonus}m mandatory completion bonus earned."
                    } else {
                        "Task marked completed."
                    }
                }
                is TaskCompletionCheck.MissingRequirements -> {
                    _pendingProofTask.value = task
                    val strings = stringsFor(uiState.value.settings.uiLanguage)
                    val localizedMissing = localizeMissingProofReasons(check.missing, strings)
                    _toastMessage.value = "${strings.proofSavedMissingPrefix} ${localizedMissing.joinToString(", ")}"
                }
            }
        }
    }

    private fun localizeMissingProofReasons(
        raw: List<String>,
        strings: com.example.ui.i18n.AppStrings
    ): List<String> = raw.map { item ->
        when {
            item.contains("Photo", ignoreCase = true) -> strings.proofItemPhoto
            item.contains("Screenshot", ignoreCase = true) -> strings.proofItemScreenshot
            item.contains("Written", ignoreCase = true) -> strings.proofItemReport
            item.contains("Focus Session", ignoreCase = true) -> strings.proofItemFocusSession
            item.contains("Manual", ignoreCase = true) -> strings.proofItemManualConfirm
            else -> item
        }
    }

    fun submitProofForTask(
        task: TaskEntity,
        writtenReport: String,
        photoUri: Uri?,
        screenshotUri: Uri?,
        manualConfirmed: Boolean,
        aiAdvisoryNote: String?
    ) {
        viewModelScope.launch {
            val effectiveScreenshot = screenshotUri ?: if (task.requireScreenshotProof && !task.requirePhotoProof) photoUri else null
            val effectivePhoto = photoUri ?: if (task.requirePhotoProof && !task.requireScreenshotProof) screenshotUri else null
            val types = buildList {
                if (effectivePhoto != null) add(ProofType.PHOTO.name)
                if (effectiveScreenshot != null) add(ProofType.SCREENSHOT.name)
                if (writtenReport.trim().length >= 10) add(ProofType.WRITTEN_REPORT.name)
                if (manualConfirmed) add(ProofType.MANUAL_CONFIRMATION.name)
            }
            val completedById = db.focusSessionDao().getCompletedSessionsForTask(task.id)
            val completedSessions = if (completedById.isNotEmpty()) {
                completedById
            } else {
                uiState.value.sessions.filter {
                    it.completed && !it.interrupted &&
                        (it.taskId == task.id || it.taskTitle.equals(task.title, ignoreCase = true)) &&
                        it.startedAtMillis >= task.createdAtMillis - 60_000L
                }
            }
            val allTypes = if (completedSessions.isNotEmpty()) types + ProofType.FOCUS_SESSION.name else types

            val record = ProofRecordEntity(
                taskId = task.id,
                taskTitle = task.title,
                proofTypesSubmitted = allTypes.joinToString(","),
                writtenReport = writtenReport.trim(),
                mediaUriString = (effectiveScreenshot ?: effectivePhoto)?.toString(),
                proofTypePrimary = allTypes.firstOrNull() ?: ProofType.WRITTEN_REPORT.name,
                focusSessionId = completedSessions.firstOrNull()?.id,
                aiAdvisoryNote = aiAdvisoryNote,
                manualConfirmed = manualConfirmed
            )

            val result = rewardEngine.submitProofAndAttemptCompletion(record, task)
            val completed = result.getOrDefault(false)
            val strings = stringsFor(uiState.value.settings.uiLanguage)
            if (completed) {
                val bonus = rewardEngine.evaluateAndGrantMandatoryDailyBonus(uiState.value.settings)
                _pendingProofTask.value = null
                _toastMessage.value = if (bonus > 0) {
                    "${strings.proofSuccessToast} (+${bonus}m)"
                } else {
                    strings.proofSuccessToast
                }
            } else {
                val check = rewardEngine.validateTaskCompletion(task)
                val missingList = (check as? TaskCompletionCheck.MissingRequirements)?.missing.orEmpty()
                val localized = localizeMissingProofReasons(missingList, strings)
                _toastMessage.value = "${strings.proofSavedMissingPrefix} ${localized.joinToString(", ")}"
            }
        }
    }

    suspend fun requestAiAdvisoryOnProofImage(taskTitle: String, note: String, uri: Uri): Result<String> {
        val settings = uiState.value.settings
        if (settings.offlineCoachOnly) {
            return Result.failure(IllegalStateException("Offline-only Coach mode is enabled in Settings."))
        }
        val bitmap = withContext(Dispatchers.IO) {
            appContext.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } ?: return Result.failure(IllegalStateException("Unable to decode selected image."))
        return aiRepo.reviewProofImageAdvisory(
            taskTitle = taskTitle,
            note = note,
            bitmap = bitmap,
            primaryModelId = settings.primaryGeminiModel,
            fallbackModelId = settings.fallbackGeminiModel,
            language = settings.coachLanguage
        )
    }

    fun addSubtask(taskId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.taskDao().insertSubtask(SubtaskEntity(taskId = taskId, title = title.trim()))
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            db.taskDao().updateSubtask(subtask.copy(isDone = !subtask.isDone))
        }
    }

    fun deleteSubtask(subtaskId: Long) {
        viewModelScope.launch {
            db.taskDao().deleteSubtaskById(subtaskId)
        }
    }

    fun startFocusSession(task: TaskEntity?, minutes: Int, breakMinutes: Int = 5) {
        FocusTimerService.start(
            context = appContext,
            taskId = task?.id,
            taskTitle = task?.title ?: "Deep Focus Work",
            minutes = minutes,
            breakMinutes = breakMinutes
        )
        if (uiState.value.settings.disciplineMode != DisciplineMode.NORMAL) {
            AppMonitorService.start(appContext)
        }
    }

    fun pauseFocus() = FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_PAUSE)
    fun resumeFocus() = FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_RESUME)
    fun endFocus() = FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_END)
    fun skipBreak() = FocusTimerService.sendAction(appContext, FocusTimerService.ACTION_SKIP_BREAK)

    fun toggleBlockedApp(pkg: String, label: String, currentlyBlocked: Boolean) {
        viewModelScope.launch {
            if (!currentlyBlocked && UsageStatsHelper.isBankOrFinancialApp(appContext, pkg, label)) {
                _toastMessage.value = "$label is a banking/financial app and is permanently excluded for your security."
                return@launch
            }
            if (!currentlyBlocked &&
                uiState.value.settings.allowEssentialCommunicationApps &&
                UsageStatsHelper.isEssentialCommunicationPackage(pkg)
            ) {
                _toastMessage.value = "$label is protected for urgent messages. Turn off 'Protect WhatsApp & Urgent Messaging' first if you really want to block it."
                return@launch
            }
            val existing = db.blockedAppDao().getBlockedApp(pkg)
            db.blockedAppDao().upsertBlockedApp(
                existing?.copy(isBlocked = !currentlyBlocked, appLabel = label)
                    ?: BlockedAppEntity(packageName = pkg, appLabel = label, isBlocked = !currentlyBlocked)
            )
            if (uiState.value.settings.deviceOwnerConfirmed && _deviceOwnerEligibility.value.isDeviceOwner) {
                DeviceOwnerController.setPackagesSuspended(appContext, listOf(pkg), !currentlyBlocked)
            }
        }
    }

    fun clearAllBlockedApps() {
        viewModelScope.launch {
            val previouslyBlocked = db.blockedAppDao().getActiveBlockedAppsOnce().map { it.packageName }
            db.blockedAppDao().clearAllBlockedApps()
            if (previouslyBlocked.isNotEmpty() &&
                uiState.value.settings.deviceOwnerConfirmed &&
                _deviceOwnerEligibility.value.isDeviceOwner
            ) {
                DeviceOwnerController.setPackagesSuspended(appContext, previouslyBlocked, false)
            }
            _toastMessage.value = "All app blocks cleared. Switch ON only the apps you want blocked."
        }
    }

    fun blockAllDefaultDistractions() {
        viewModelScope.launch {
            val defaults = FocusDatabase.defaultWatchlistApps()
            defaults.forEach { defaultApp ->
                val existing = db.blockedAppDao().getBlockedApp(defaultApp.packageName)
                db.blockedAppDao().upsertBlockedApp(
                    existing?.copy(isBlocked = true) ?: defaultApp.copy(isBlocked = true)
                )
            }
            if (uiState.value.settings.deviceOwnerConfirmed && _deviceOwnerEligibility.value.isDeviceOwner) {
                DeviceOwnerController.setPackagesSuspended(appContext, defaults.map { it.packageName }, true)
            }
            _toastMessage.value = "All major social media & short-video apps are now blocked."
        }
    }

    fun toggleRewardQualifying(app: BlockedAppEntity) {
        viewModelScope.launch {
            db.blockedAppDao().upsertBlockedApp(app.copy(qualifiesForRewardUnlock = !app.qualifiesForRewardUnlock))
        }
    }

    fun useEntertainmentTime(minutes: Int, appLabel: String) {
        viewModelScope.launch {
            val unlock = uiState.value.entertainmentUnlockState
            if (unlock is EntertainmentUnlockState.Locked) {
                _toastMessage.value = "Locked: ${unlock.reason}"
                return@launch
            }
            rewardEngine.consumeEntertainmentMinutes(minutes, appLabel).onSuccess { used ->
                _toastMessage.value = if (used > 0) "Used ${used}m entertainment on $appLabel." else "No minutes left."
            }
        }
    }

    fun sendCoachMessage(prompt: String, speakReply: Boolean = false) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        val settings = uiState.value.settings
        val state = uiState.value
        val contextSummary = buildString {
            append("Mode=${settings.disciplineMode.name}, FocusToday=${state.todayFocusMinutes}m/${settings.dailyFocusGoalMinutes}m, ")
            append("SocialToday=${state.todaySocialMinutes}m, PendingTasks=${state.tasks.count { it.status != TaskStatus.COMPLETED.name }}, ")
            append("MandatoryPending=${state.tasks.count { it.isMandatory && it.status != TaskStatus.COMPLETED.name }}, ")
            append("FocusScore=${state.focusScore.totalScore}/100, Streak=${state.streakDays}d.")
        }
        _coachMessages.value = _coachMessages.value + CoachMessage(isUser = true, text = clean)

        if (settings.offlineCoachOnly) {
            val reply = OfflineHeadmasterBank.buildOfflineDirective(
                language = settings.coachLanguage,
                tasks = state.tasks,
                todayFocusMinutes = state.todayFocusMinutes,
                socialMinutes = state.todaySocialMinutes,
                focusScore = state.focusScore.totalScore
            )
            _coachMessages.value = _coachMessages.value + CoachMessage(isUser = false, text = reply, isOfflineFallback = true)
            _coachUiState.value = CoachUiState.Success(reply)
            if (speakReply) ttsManager.speak(reply, settings, forceBypassCooldown = true)
            return
        }

        viewModelScope.launch {
            _coachUiState.value = CoachUiState.Loading
            var finalReply = ""
            try {
                aiRepo.streamDirective(
                    prompt = "User metrics: [$contextSummary]\nUser message: $clean",
                    primaryModelId = settings.primaryGeminiModel,
                    fallbackModelId = settings.fallbackGeminiModel,
                    language = settings.coachLanguage
                ).collect { streamed ->
                    finalReply = streamed
                    _coachUiState.value = CoachUiState.Streaming(streamed)
                }
                _coachMessages.value = _coachMessages.value + CoachMessage(isUser = false, text = finalReply, isOfflineFallback = false)
                _coachUiState.value = CoachUiState.Success(finalReply)
                if (speakReply) ttsManager.speak(finalReply, settings, forceBypassCooldown = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Gemini coach error", e)
                val offline = OfflineHeadmasterBank.buildOfflineDirective(
                    language = settings.coachLanguage,
                    tasks = state.tasks,
                    todayFocusMinutes = state.todayFocusMinutes,
                    socialMinutes = state.todaySocialMinutes,
                    focusScore = state.focusScore.totalScore
                )
                _coachMessages.value = _coachMessages.value + CoachMessage(
                    isUser = false,
                    text = offline,
                    isOfflineFallback = true
                )
                _coachUiState.value = CoachUiState.Error(
                    "Gemini unavailable (${e.localizedMessage ?: "network/App Check"}). Switched to Offline Headmaster."
                )
                if (speakReply) ttsManager.speak(offline, settings, forceBypassCooldown = true)
            }
        }
    }

    fun speakText(text: String) {
        val spoke = ttsManager.speak(text, uiState.value.settings, forceBypassCooldown = true)
        if (!spoke) {
            _toastMessage.value = "Speech engine unavailable or blocked by quiet hours / phone call."
        }
    }

    fun testTtsVoice(language: CoachLanguage) {
        val sample = when (language) {
            CoachLanguage.BENGALI -> "মনোযোগ দাও। আগে তোমার বাধ্যতামূলক কাজ শেষ করো, তারপর বিনোদন।"
            CoachLanguage.ENGLISH -> "Focus Master active. Finish your mandatory responsibility first, entertainment later."
            CoachLanguage.BILINGUAL -> "মনোযোগ দাও। Responsibility first, entertainment later."
        }
        val testSettings = uiState.value.settings.copy(ttsEnabled = true, ttsLanguage = language)
        val spoke = ttsManager.speak(sample, testSettings, forceBypassCooldown = true)
        if (!spoke) {
            _toastMessage.value = "Speech engine not ready or unavailable on this device."
        }
    }

    fun stopSpeaking() = ttsManager.stop()

    fun testGeminiModel(modelId: String) {
        viewModelScope.launch {
            _modelProbeResult.value = "Testing $modelId..."
            val res = aiRepo.probeModelAvailability(modelId)
            _modelProbeResult.value = res.fold(
                onSuccess = { "Verified: $it" },
                onFailure = { "Unavailable / Error: ${it.localizedMessage}" }
            )
        }
    }

    fun saveDailyLog(
        completedToday: String,
        failedToComplete: String,
        socialMinutes: Int,
        focusedMinutes: Int,
        improveTomorrow: String
    ) {
        viewModelScope.launch {
            val log = DailyLogEntity(
                dateKey = DateKeys.today(),
                completedToday = completedToday.trim(),
                failedToComplete = failedToComplete.trim(),
                socialMediaWastedMinutes = socialMinutes.coerceAtLeast(0),
                focusedWorkMinutes = focusedMinutes.coerceAtLeast(0),
                improveTomorrow = improveTomorrow.trim(),
                focusScoreSnapshot = uiState.value.focusScore.totalScore
            )
            db.dailyLogAndScheduleDao().upsertDailyLog(log)
            if (cloudSync.currentUser() != null && uiState.value.settings.cloudSyncEnabled) {
                cloudSync.backupDailyLogToCloud(log)
            }
            _toastMessage.value = "Daily Progress Log saved."
        }
    }

    fun saveScheduleBlock(block: ScheduleBlockEntity, allowOverwriteConflict: Boolean): Boolean {
        val startTotal = block.startHour * 60 + block.startMinute
        val endTotal = block.endHour * 60 + block.endMinute
        val conflict = ScheduleFallbackAdvisor.hasScheduleConflict(
            existingBlocks = uiState.value.scheduleBlocks,
            startMinutesOfDay = startTotal,
            endMinutesOfDay = endTotal,
            ignoreBlockId = block.id.takeIf { it > 0L }
        )
        if (conflict != null && !allowOverwriteConflict) {
            _toastMessage.value = "Conflicts with '${conflict.title}'. Confirm to overwrite."
            return false
        }
        viewModelScope.launch {
            db.dailyLogAndScheduleDao().insertScheduleBlock(block)
            val allBlocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
            RoutineAlarmScheduler.rescheduleAll(appContext, allBlocks)
            _toastMessage.value = if (block.alarmEnabled) {
                "Routine saved & alarm scheduled for %02d:%02d.".format(block.startHour, block.startMinute)
            } else {
                "Routine block saved."
            }
        }
        return true
    }

    fun toggleRoutineBlockCompletedToday(block: ScheduleBlockEntity) {
        viewModelScope.launch {
            val today = DateKeys.today()
            val nextDate = if (block.completedDateKey == today) "" else today
            db.dailyLogAndScheduleDao().updateScheduleBlock(block.copy(completedDateKey = nextDate))
        }
    }

    fun testRoutineVoiceAlarm(block: ScheduleBlockEntity) {
        val settings = uiState.value.settings
        val callout = OfflineHeadmasterBank.routineAlarmCallout(
            title = block.title,
            description = block.description,
            hour = block.startHour,
            minute = block.startMinute,
            language = settings.ttsLanguage
        )
        val spoke = ttsManager.speak(callout, settings.copy(ttsEnabled = true), forceBypassCooldown = true)
        _toastMessage.value = if (spoke) {
            "Speaking routine prompt for '${block.title}'..."
        } else {
            callout
        }
    }

    fun deleteScheduleBlock(id: Long) {
        viewModelScope.launch {
            RoutineAlarmScheduler.cancelBlockAlarm(appContext, id)
            db.dailyLogAndScheduleDao().deleteScheduleBlock(id)
        }
    }

    fun dismissNotification(id: Long) {
        viewModelScope.launch {
            db.dailyLogAndScheduleDao().dismissNotification(id)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
            val updated = settingsStore.settingsFlow.first()
            ReminderScheduler.scheduleAll(appContext, updated.repeatReminderIntervalMinutes)
        }
    }

    fun signInForCloudSync(context: Context) {
        viewModelScope.launch {
            _syncMessage.value = "Signing in with Google..."
            cloudSync.interactiveSignIn(context).fold(
                onSuccess = { user ->
                    _syncUserEmail.value = user.email ?: user.uid
                    settingsStore.update { it.copy(cloudSyncEnabled = true) }
                    _syncMessage.value = "Signed in as ${user.email ?: user.uid}"
                },
                onFailure = { e ->
                    _syncMessage.value = e.localizedMessage ?: "Sign-in cancelled or failed"
                }
            )
        }
    }

    fun signOutCloudSync(context: Context) {
        viewModelScope.launch {
            cloudSync.signOut(context)
            _syncUserEmail.value = null
            settingsStore.update { it.copy(cloudSyncEnabled = false) }
            _syncMessage.value = "Signed out of Cloud Sync."
        }
    }

    fun backupToCloud() {
        viewModelScope.launch {
            _syncMessage.value = "Backing up tasks & logs..."
            cloudSync.backupLocalDataToCloud(db).fold(
                onSuccess = { count ->
                    uiState.value.dailyLogs.firstOrNull { it.dateKey == DateKeys.today() }?.let {
                        cloudSync.backupDailyLogToCloud(it)
                    }
                    settingsStore.update { it.copy(lastCloudSyncAtMillis = System.currentTimeMillis()) }
                    _syncMessage.value = "Backed up $count tasks to Cloud Firestore."
                },
                onFailure = { e ->
                    _syncMessage.value = "Backup failed: ${e.localizedMessage}"
                }
            )
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            _syncMessage.value = "Restoring tasks from Cloud Firestore..."
            cloudSync.restoreTasksFromCloud(db).fold(
                onSuccess = { count ->
                    _syncMessage.value = "Restored $count task(s) from Cloud Firestore."
                },
                onFailure = { e ->
                    _syncMessage.value = "Restore failed: ${e.localizedMessage}"
                }
            )
        }
    }

    fun safelyDeactivateDeviceOwner() {
        DeviceOwnerController.safelyClearDeviceOwner(appContext).fold(
            onSuccess = {
                viewModelScope.launch { settingsStore.update { it.copy(deviceOwnerConfirmed = false) } }
                _toastMessage.value = "Device Owner privilege safely cleared."
                refreshSystemState()
            },
            onFailure = { e ->
                _toastMessage.value = e.localizedMessage ?: "Not currently Device Owner."
            }
        )
    }

    suspend fun exportLocalJsonBackup(): String = withContext(Dispatchers.IO) {
        val state = uiState.value
        val root = JSONObject().apply {
            put("exportedAt", System.currentTimeMillis())
            put("disciplineMode", state.settings.disciplineMode.name)
            put("tasks", JSONArray().apply {
                state.tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("category", t.category)
                        put("status", t.status)
                        put("mandatory", t.isMandatory)
                        put("deadlineMillis", t.deadlineMillis)
                    })
                }
            })
            put("dailyLogs", JSONArray().apply {
                state.dailyLogs.forEach { l ->
                    put(JSONObject().apply {
                        put("dateKey", l.dateKey)
                        put("completedToday", l.completedToday)
                        put("focusedWorkMinutes", l.focusedWorkMinutes)
                        put("socialMediaWastedMinutes", l.socialMediaWastedMinutes)
                        put("focusScoreSnapshot", l.focusScoreSnapshot)
                    })
                }
            })
            put("emergencyOverrides", JSONArray().apply {
                state.emergencyOverrides.forEach { o ->
                    put(JSONObject().apply {
                        put("targetApp", o.targetAppLabel)
                        put("reason", o.reason)
                        put("timestamp", o.createdAtMillis)
                    })
                }
            })
        }
        root.toString(2)
    }

    private data class CoreBundleA(
        val settings: UserSettings,
        val tasks: List<TaskEntity>,
        val subtasks: List<SubtaskEntity>,
        val sessions: List<FocusSessionEntity>,
        val blockedApps: List<BlockedAppEntity>
    )

    private data class CoreBundleB(
        val todayUsage: List<AppUsageRecordEntity>,
        val allUsage: List<AppUsageRecordEntity>,
        val proofs: List<ProofRecordEntity>,
        val ledger: List<RewardLedgerEntity>,
        val logs: List<DailyLogEntity>
    )

    private data class CoreBundleC(
        val schedule: List<ScheduleBlockEntity>,
        val overrides: List<EmergencyOverrideEntity>,
        val notifications: List<DisciplineNotificationEntity>,
        val timer: FocusTimerSnapshot,
        val monitorRunning: Boolean
    )

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val ctx = application.applicationContext
                val db = FocusDatabase.getInstance(ctx)
                MainViewModel(
                    appContext = ctx,
                    db = db,
                    settingsStore = UserSettingsStore(ctx),
                    rewardEngine = RewardIntegrityEngine(db),
                    aiRepo = AiHeadmasterRepository(),
                    cloudSync = CloudSyncRepository(ctx),
                    ttsManager = HeadmasterTtsManager.getInstance(ctx)
                )
            }
        }
    }
}
