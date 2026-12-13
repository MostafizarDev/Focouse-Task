package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.blocker.EnforcementHealthEvaluator
import com.example.blocker.PermissionSnapshot
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ProofRecordEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.domain.EntertainmentUnlockState
import com.example.domain.FocusScoreEngine
import com.example.domain.RewardIntegrityEngine
import com.example.domain.TaskCompletionCheck
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.ProofSystemMode
import com.example.model.ProofType
import com.example.model.TaskStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: FocusDatabase
    private lateinit var rewardEngine: RewardIntegrityEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FocusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        rewardEngine = RewardIntegrityEngine(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches Focus Commander`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Focus Commander", appName)
    }

    @Test
    fun `default user settings use STRICT mode and Bengali coach`() = runTest {
        val store = UserSettingsStore(context)
        val defaults = store.settingsFlow.first()
        assertEquals(DisciplineMode.STRICT, defaults.disciplineMode)
        assertEquals(CoachLanguage.BENGALI, defaults.coachLanguage)
        assertEquals(CoachLanguage.BENGALI, defaults.ttsLanguage)
        assertEquals(BlockingLevel.MAXIMUM_SUPPORTED, defaults.blockingLevel)
        assertEquals(ProofSystemMode.MIXED, defaults.proofSystemMode)
    }

    @Test
    fun `mandatory task cannot complete without proof and completes after proof`() = runTest {
        val task = TaskEntity(
            title = "Ship Website Landing Page",
            deadlineMillis = System.currentTimeMillis() + 3_600_000L,
            isMandatory = true,
            requireScreenshotProof = true,
            requireWrittenReport = true,
            requireManualConfirm = true
        )
        val taskId = db.taskDao().insertTask(task)
        val savedTask = db.taskDao().getTaskById(taskId)!!

        val beforeCheck = rewardEngine.validateTaskCompletion(savedTask)
        assertTrue(beforeCheck is TaskCompletionCheck.MissingRequirements)

        val proof = ProofRecordEntity(
            taskId = taskId,
            taskTitle = savedTask.title,
            proofTypesSubmitted = "${ProofType.SCREENSHOT.name},${ProofType.WRITTEN_REPORT.name},${ProofType.MANUAL_CONFIRMATION.name}",
            writtenReport = "Deployed responsive landing page and verified links.",
            mediaUriString = "content://media/picker/screenshot_1.png",
            manualConfirmed = true
        )
        val submitResult = rewardEngine.submitProofAndAttemptCompletion(proof, savedTask)
        assertTrue(submitResult.getOrDefault(false))

        val completedTask = db.taskDao().getTaskById(taskId)!!
        assertEquals(TaskStatus.COMPLETED.name, completedTask.status)
    }

    @Test
    fun `focus session reward cannot be credited twice`() = runTest {
        val sessionId = db.focusSessionDao().insertSession(
            FocusSessionEntity(
                taskTitle = "Kotlin Architecture Study",
                plannedMinutes = 60,
                actualFocusedSeconds = 3600L,
                completed = true,
                interrupted = false,
                rewardGranted = false
            )
        )
        val settings = UserSettings(focusMinutesPerRewardBlock = 60, rewardMinutesPerBlock = 10, maxDailyEntertainmentMinutes = 45)
        val firstCredit = rewardEngine.creditFocusSessionReward(sessionId, settings)
        val secondCredit = rewardEngine.creditFocusSessionReward(sessionId, settings)

        assertEquals(10, firstCredit.getOrNull())
        assertEquals(0, secondCredit.getOrNull())
    }

    @Test
    fun `entertainment remains locked when mandatory task incomplete`() {
        val incompleteMandatory = TaskEntity(
            id = 1L,
            title = "Mandatory Office Report",
            deadlineMillis = System.currentTimeMillis() + 3_600_000L,
            isMandatory = true,
            status = TaskStatus.PENDING.name
        )
        val state = rewardEngine.evaluateEntertainmentUnlock(
            tasks = listOf(incompleteMandatory),
            netMinutesToday = 20,
            settings = UserSettings(permittedEntertainmentStartHour = 19, permittedEntertainmentEndHour = 22),
            currentHour = 20
        )
        assertTrue(state is EntertainmentUnlockState.Locked)
    }

    @Test
    fun `enforcement health reports 3 distinct states honestly`() {
        val disabled = EnforcementHealthEvaluator.evaluate(
            PermissionSnapshot(
                hasUsageAccess = false,
                hasOverlayPermission = false,
                hasNotificationPermission = true,
                isBatteryOptimizationExempt = true,
                isMonitorServiceRunning = false,
                isDeviceOwner = false,
                manufacturer = "Google",
                isAggressiveOem = false,
                oemGuidance = ""
            ),
            protectionExpected = true
        )
        assertEquals(EnforcementHealthState.PROTECTION_DISABLED, disabled.state)

        val degraded = EnforcementHealthEvaluator.evaluate(
            PermissionSnapshot(
                hasUsageAccess = true,
                hasOverlayPermission = true,
                hasNotificationPermission = true,
                isBatteryOptimizationExempt = false,
                isMonitorServiceRunning = true,
                isDeviceOwner = false,
                manufacturer = "Xiaomi",
                isAggressiveOem = true,
                oemGuidance = "Enable Autostart"
            ),
            protectionExpected = true
        )
        assertEquals(EnforcementHealthState.PROTECTION_DEGRADED, degraded.state)

        val active = EnforcementHealthEvaluator.evaluate(
            PermissionSnapshot(
                hasUsageAccess = true,
                hasOverlayPermission = true,
                hasNotificationPermission = true,
                isBatteryOptimizationExempt = true,
                isMonitorServiceRunning = true,
                isDeviceOwner = false,
                manufacturer = "Google",
                isAggressiveOem = false,
                oemGuidance = ""
            ),
            protectionExpected = true
        )
        assertEquals(EnforcementHealthState.PROTECTION_ACTIVE, active.state)
    }

    @Test
    fun `focus score penalizes emergency overrides and excessive social usage`() {
        val breakdown = FocusScoreEngine.compute(
            tasks = listOf(
                TaskEntity(title = "Task 1", deadlineMillis = 1L, status = TaskStatus.COMPLETED.name, isMandatory = true)
            ),
            todayFocusMinutes = 180,
            dailyFocusGoalMinutes = 180,
            socialMediaMinutes = 45,
            todayOverridesCount = 2,
            hasTodayDailyLog = true
        )
        assertEquals(45, breakdown.taskCompletionPoints)
        assertEquals(35, breakdown.focusTimePoints)
        assertTrue(breakdown.overridePenalty > 0)
        assertTrue(breakdown.socialPenalty > 0)
        assertFalse(breakdown.totalScore == 100)
    }

    @Test
    fun `MainActivity launches cleanly without runtime crash`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }
}
