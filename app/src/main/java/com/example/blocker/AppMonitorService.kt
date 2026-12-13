package com.example.blocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.domain.DateKeys
import com.example.domain.EntertainmentUnlockState
import com.example.domain.RewardIntegrityEngine
import com.example.focus.FocusTimerService
import com.example.model.DisciplineMode
import com.example.model.TaskStatus
import com.example.reminders.DisciplineWatchdogWorker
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
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class AppMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var overlayView: View? = null
    private var windowManager: WindowManager? = null
    private var lastBlockedLaunchTime = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createChannels()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoringAndSelf()
            return START_NOT_STICKY
        }

        val notification = buildMonitorNotification("Strict Discipline Guard Active", "Monitoring distracting apps against your task and schedule rules.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        ensureWatchdogScheduled(this)
        startMonitoringLoop()
        return START_STICKY
    }

    private fun startMonitoringLoop() {
        if (monitorJob?.isActive == true) return
        val db = FocusDatabase.getInstance(this)
        val settingsStore = UserSettingsStore(this)
        val rewardEngine = RewardIntegrityEngine(db)
        val ttsManager = HeadmasterTtsManager.getInstance(this)

        monitorJob = scope.launch {
            while (isActive) {
                val settings = settingsStore.settingsFlow.first()
                val hasUsage = EnforcementHealthEvaluator.hasUsageStatsPermission(this@AppMonitorService)
                val hasOverlay = Settings.canDrawOverlays(this@AppMonitorService)

                if (!hasUsage || !hasOverlay) {
                    updateNotification(
                        "Protection Disabled — Permission Missing",
                        "Grant Usage Access and Overlay permission in Focus Commander to restore app blocking."
                    )
                    removeOverlay()
                    delay(4_000L)
                    continue
                }

                val activeBlocked = db.blockedAppDao().getActiveBlockedAppsOnce()
                val blockedMap = activeBlocked.associateBy { it.packageName }
                val foregroundPkg = UsageStatsHelper.detectCurrentForegroundPackage(this@AppMonitorService)
                val timerActive = FocusTimerService.timerState.value.isRunning

                val shouldEnforceNow = shouldEnforceBlocking(
                    settings = settings,
                    foregroundPkg = foregroundPkg,
                    timerActive = timerActive,
                    blockedPackages = blockedMap.keys
                )

                if (shouldEnforceNow && foregroundPkg != null) {
                    val isTempOverridden = isOverrideGraceActive(foregroundPkg)
                    if (!isTempOverridden) {
                        val tasks = db.taskDao().getAllTasksOnce()
                        val netMinutes = db.proofAndRewardDao().getNetMinutesForDate(DateKeys.today())
                        val unlockState = rewardEngine.evaluateEntertainmentUnlock(tasks, netMinutes, settings)
                        val blockedItem = blockedMap[foregroundPkg]
                        val appLabel = blockedItem?.appLabel ?: foregroundPkg

                        val canSpendReward = !timerActive &&
                            settings.disciplineMode != DisciplineMode.DEEP_FOCUS &&
                            (blockedItem?.qualifiesForRewardUnlock == true) &&
                            unlockState is EntertainmentUnlockState.Unlocked

                        if (!canSpendReward) {
                            val reason = buildBlockReason(timerActive, settings, unlockState)
                            val now = System.currentTimeMillis()
                            if (now - lastBlockedLaunchTime > 4_000L) {
                                lastBlockedLaunchTime = now
                                db.blockedAppDao().incrementBlockCount(foregroundPkg, now)
                                val pendingCount = tasks.count { it.status != TaskStatus.COMPLETED.name }
                                val spoken = OfflineHeadmasterBank.blockingWarning(appLabel, settings.ttsLanguage, pendingCount)
                                ttsManager.speak(spoken, settings)
                            }
                            withContext(Dispatchers.Main) {
                                showOverlayIfNeeded(foregroundPkg, appLabel, reason, pendingCount = tasks.count { it.status != TaskStatus.COMPLETED.name })
                            }
                        } else {
                            withContext(Dispatchers.Main) { removeOverlay() }
                        }
                    } else {
                        withContext(Dispatchers.Main) { removeOverlay() }
                    }
                } else {
                    withContext(Dispatchers.Main) { removeOverlay() }
                }

                val intervalMs = when (settings.disciplineMode) {
                    DisciplineMode.DEEP_FOCUS -> 700L
                    DisciplineMode.STRICT -> 900L
                    DisciplineMode.NORMAL -> 1_400L
                }
                delay(intervalMs)
            }
        }
    }

    private fun shouldEnforceBlocking(
        settings: UserSettings,
        foregroundPkg: String?,
        timerActive: Boolean,
        blockedPackages: Set<String>
    ): Boolean {
        if (foregroundPkg == null) return false
        if (UsageStatsHelper.isEssentialProtectedPackage(this, foregroundPkg)) return false
        if (timerActive && settings.disciplineMode == DisciplineMode.DEEP_FOCUS) {
            // In Deep Focus during an active timer, block any non-essential third-party app.
            return true
        }
        if (!blockedPackages.contains(foregroundPkg)) return false
        if (timerActive) return true
        if (!settings.blockingScheduleEnabled) return settings.disciplineMode == DisciplineMode.STRICT
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return RewardIntegrityEngine.isHourInWindow(hour, settings.blockingStartHour, settings.blockingEndHour)
    }

    private fun buildBlockReason(
        timerActive: Boolean,
        settings: UserSettings,
        unlockState: EntertainmentUnlockState
    ): String {
        return when {
            timerActive && settings.disciplineMode == DisciplineMode.DEEP_FOCUS ->
                "DEEP FOCUS SESSION ACTIVE — Only essential phone/system apps allowed."
            timerActive ->
                "FOCUS TIMER ACTIVE — Distracting app blocked until session ends."
            unlockState is EntertainmentUnlockState.Locked ->
                "LOCKED (${settings.disciplineMode.title}): ${unlockState.reason}"
            else ->
                "Blocked by ${settings.disciplineMode.title} policy."
        }
    }

    private fun showOverlayIfNeeded(
        packageName: String,
        appLabel: String,
        reason: String,
        pendingCount: Int
    ) {
        if (!Settings.canDrawOverlays(this)) return
        if (overlayView != null) return

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F5090F1E"))
            val pad = dp(28)
            setPadding(pad, pad, pad, pad)
        }

        val badge = TextView(this).apply {
            text = "FOCUS COMMANDER • STRICT GUARD"
            setTextColor(Color.parseColor("#EF4444"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "$appLabel is Blocked"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(8))
        }

        val bengaliQuote = TextView(this).apply {
            text = "আবার কি $appLabel দেখতে এসেছ? তোমার $pendingCount টি কাজ এখনো শেষ হয়নি। ফিরে যাও এবং কাজ শুরু করো।"
            setTextColor(Color.parseColor("#2DD4BF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(12))
        }

        val reasonText = TextView(this).apply {
            text = reason
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(24))
        }

        val returnButton = Button(this).apply {
            text = "RETURN TO ASSIGNED TASK"
            setTextColor(Color.parseColor("#090F1E"))
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#14B8A6"))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setOnClickListener {
                removeOverlay()
                val homeIntent = Intent(this@AppMonitorService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_RETURN_TO_TASKS, true)
                }
                startActivity(homeIntent)
            }
        }

        val overrideButton = Button(this).apply {
            text = "Emergency Override (Logged)"
            setTextColor(Color.parseColor("#FCA5A5"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#45121B"))
                cornerRadius = dp(12).toFloat()
                setStroke(2, Color.parseColor("#EF4444"))
            }
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener {
                removeOverlay()
                val overrideIntent = Intent(this@AppMonitorService, BlockedInterstitialActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(BlockedInterstitialActivity.EXTRA_PKG, packageName)
                    putExtra(BlockedInterstitialActivity.EXTRA_LABEL, appLabel)
                    putExtra(BlockedInterstitialActivity.EXTRA_REASON, reason)
                }
                startActivity(overrideIntent)
            }
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, dp(14))
        }

        layout.addView(badge)
        layout.addView(title)
        layout.addView(bengaliQuote)
        layout.addView(reasonText)
        layout.addView(returnButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        layout.addView(spacer)
        layout.addView(overrideButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        )

        runCatching {
            windowManager?.addView(layout, params)
            overlayView = layout
        }.onFailure {
            Log.e(TAG, "Failed to attach overlay window", it)
        }
    }

    private fun removeOverlay() {
        val current = overlayView ?: return
        runCatching { windowManager?.removeViewImmediate(current) }
        overlayView = null
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_monitor_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_monitor_desc)
                }
            )
        }
    }

    private fun buildMonitorNotification(title: String, body: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun updateNotification(title: String, body: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildMonitorNotification(title, body))
    }

    private fun stopMonitoringAndSelf() {
        monitorJob?.cancel()
        removeOverlay()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        WorkManager.getInstance(this).enqueue(
            OneTimeWorkRequestBuilder<DisciplineWatchdogWorker>()
                .setInitialDelay(15, TimeUnit.SECONDS)
                .build()
        )
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        removeOverlay()
        _isRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppMonitorService"
        const val CHANNEL_ID = "focus_commander_monitor"
        const val NOTIFICATION_ID = 4001
        const val ACTION_STOP = "com.example.blocker.STOP_MONITOR"
        const val EXTRA_RETURN_TO_TASKS = "extra_return_to_tasks"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val overrideGraceUntil = ConcurrentHashMap<String, Long>()

        fun grantTemporaryOverride(packageName: String, durationMinutes: Int = 5) {
            overrideGraceUntil[packageName] = System.currentTimeMillis() + durationMinutes * 60_000L
        }

        fun isOverrideGraceActive(packageName: String): Boolean {
            val until = overrideGraceUntil[packageName] ?: return false
            if (System.currentTimeMillis() > until) {
                overrideGraceUntil.remove(packageName)
                return false
            }
            return true
        }

        fun start(context: Context): Result<Unit> = runCatching {
            val intent = Intent(context, AppMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(Intent(context, AppMonitorService::class.java).apply { action = ACTION_STOP })
            }
        }

        fun ensureWatchdogScheduled(context: Context) {
            val request = PeriodicWorkRequestBuilder<DisciplineWatchdogWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "discipline_watchdog",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
