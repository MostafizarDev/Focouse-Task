package com.example.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.UserSettingsStore
import com.example.domain.RewardIntegrityEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FocusTimerSnapshot(
    val sessionId: Long? = null,
    val taskId: Long? = null,
    val taskTitle: String = "Deep Work Session",
    val plannedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val actualFocusedSeconds: Long = 0L,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isBreakPhase: Boolean = false,
    val breakRemainingSeconds: Int = 0,
    val lastRewardEarnedMinutes: Int? = null
)

class FocusTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L).takeIf { it > 0L }
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Deep Work Session"
                val plannedMinutes = intent.getIntExtra(EXTRA_MINUTES, 25).coerceIn(1, 240)
                val breakMinutes = intent.getIntExtra(EXTRA_BREAK_MINUTES, 5).coerceIn(1, 30)
                startSession(taskId, taskTitle, plannedMinutes, breakMinutes)
            }
            ACTION_PAUSE -> pauseSession()
            ACTION_RESUME -> resumeSession()
            ACTION_END -> endSession(interrupted = true)
            ACTION_SKIP_BREAK -> finishAndStop()
        }
        return START_NOT_STICKY
    }

    private fun startSession(taskId: Long?, taskTitle: String, plannedMinutes: Int, breakMinutes: Int) {
        val db = FocusDatabase.getInstance(this)
        val notification = buildNotification("Focus: $taskTitle", "$plannedMinutes:00 remaining")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        scope.launch {
            val sessionId = db.focusSessionDao().insertSession(
                FocusSessionEntity(
                    taskId = taskId,
                    taskTitle = taskTitle,
                    plannedMinutes = plannedMinutes,
                    breakMinutes = breakMinutes,
                    startedAtMillis = System.currentTimeMillis()
                )
            )
            _timerState.value = FocusTimerSnapshot(
                sessionId = sessionId,
                taskId = taskId,
                taskTitle = taskTitle,
                plannedMinutes = plannedMinutes,
                remainingSeconds = plannedMinutes * 60,
                actualFocusedSeconds = 0L,
                isRunning = true,
                isPaused = false,
                isBreakPhase = false,
                breakRemainingSeconds = breakMinutes * 60,
                lastRewardEarnedMinutes = null
            )
            runTickLoop(breakMinutes)
        }
    }

    private fun runTickLoop(breakMinutes: Int) {
        tickJob?.cancel()
        val db = FocusDatabase.getInstance(this)
        val settingsStore = UserSettingsStore(this)
        val rewardEngine = RewardIntegrityEngine(db)

        tickJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                val cur = _timerState.value
                if (!cur.isRunning && !cur.isBreakPhase) break

                if (cur.isBreakPhase) {
                    val nextBreak = (cur.breakRemainingSeconds - 1).coerceAtLeast(0)
                    _timerState.value = cur.copy(breakRemainingSeconds = nextBreak)
                    updateNotification("Break Timer", formatTime(nextBreak))
                    if (nextBreak == 0) {
                        finishAndStop()
                        break
                    }
                    continue
                }

                if (cur.isPaused) {
                    // Paused time is NEVER counted as actualFocusedSeconds.
                    continue
                }

                val nextRemaining = (cur.remainingSeconds - 1).coerceAtLeast(0)
                val nextFocused = cur.actualFocusedSeconds + 1L
                _timerState.value = cur.copy(
                    remainingSeconds = nextRemaining,
                    actualFocusedSeconds = nextFocused
                )

                if (nextRemaining % 300 == 0 || nextRemaining == 0) {
                    updateNotification("Focus: ${cur.taskTitle}", "${formatTime(nextRemaining)} left")
                }

                if (nextRemaining == 0) {
                    val sessionId = cur.sessionId
                    var earned = 0
                    if (sessionId != null) {
                        val existing = db.focusSessionDao().getById(sessionId)
                        if (existing != null) {
                            db.focusSessionDao().updateSession(
                                existing.copy(
                                    actualFocusedSeconds = nextFocused,
                                    endedAtMillis = System.currentTimeMillis(),
                                    completed = true,
                                    interrupted = false
                                )
                            )
                            val settings = settingsStore.settingsFlow.first()
                            earned = rewardEngine.creditFocusSessionReward(sessionId, settings).getOrDefault(0)
                        }
                    }
                    _timerState.value = cur.copy(
                        remainingSeconds = 0,
                        actualFocusedSeconds = nextFocused,
                        isRunning = false,
                        isPaused = false,
                        isBreakPhase = true,
                        breakRemainingSeconds = breakMinutes * 60,
                        lastRewardEarnedMinutes = earned
                    )
                    updateNotification(
                        "Focus Complete! +${earned}m Earned",
                        "Break started (${breakMinutes}m). Remember: confirm task completion with proof."
                    )
                }
            }
        }
    }

    private fun pauseSession() {
        val cur = _timerState.value
        if (!cur.isRunning || cur.isPaused) return
        _timerState.value = cur.copy(isPaused = true)
        updateNotification("Focus Paused: ${cur.taskTitle}", "${formatTime(cur.remainingSeconds)} left (paused time excluded)")
    }

    private fun resumeSession() {
        val cur = _timerState.value
        if (!cur.isRunning || !cur.isPaused) return
        _timerState.value = cur.copy(isPaused = false)
        updateNotification("Focus: ${cur.taskTitle}", "${formatTime(cur.remainingSeconds)} remaining")
    }

    private fun endSession(interrupted: Boolean) {
        val cur = _timerState.value
        val db = FocusDatabase.getInstance(this)
        tickJob?.cancel()
        scope.launch {
            val sessionId = cur.sessionId
            if (sessionId != null && !cur.isBreakPhase) {
                val existing = db.focusSessionDao().getById(sessionId)
                if (existing != null && !existing.completed) {
                    db.focusSessionDao().updateSession(
                        existing.copy(
                            actualFocusedSeconds = cur.actualFocusedSeconds,
                            endedAtMillis = System.currentTimeMillis(),
                            completed = false,
                            interrupted = interrupted,
                            interruptionReason = if (interrupted) "Ended before timer completion" else null
                        )
                    )
                }
            }
            finishAndStop()
        }
    }

    private fun finishAndStop() {
        tickJob?.cancel()
        _timerState.value = FocusTimerSnapshot()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun formatTime(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return "%02d:%02d".format(m, s)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_focus_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_focus_desc)
                }
            )
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val intent = PendingIntent.getActivity(
            this,
            202,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setContentIntent(intent)
            .build()
    }

    private fun updateNotification(title: String, body: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(title, body))
    }

    override fun onDestroy() {
        tickJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "focus_commander_timer"
        const val NOTIFICATION_ID = 4002
        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_END = "ACTION_END"
        const val ACTION_SKIP_BREAK = "ACTION_SKIP_BREAK"
        const val EXTRA_TASK_ID = "EXTRA_TASK_ID"
        const val EXTRA_TASK_TITLE = "EXTRA_TASK_TITLE"
        const val EXTRA_MINUTES = "EXTRA_MINUTES"
        const val EXTRA_BREAK_MINUTES = "EXTRA_BREAK_MINUTES"

        private val _timerState = MutableStateFlow(FocusTimerSnapshot())
        val timerState: StateFlow<FocusTimerSnapshot> = _timerState.asStateFlow()

        fun start(context: Context, taskId: Long?, taskTitle: String, minutes: Int, breakMinutes: Int = 5) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TASK_ID, taskId ?: -1L)
                putExtra(EXTRA_TASK_TITLE, taskTitle)
                putExtra(EXTRA_MINUTES, minutes)
                putExtra(EXTRA_BREAK_MINUTES, breakMinutes)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendAction(context: Context, action: String) {
            runCatching {
                context.startService(Intent(context, FocusTimerService::class.java).apply { this.action = action })
            }
        }
    }
}
