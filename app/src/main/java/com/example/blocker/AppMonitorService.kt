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
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettings
import com.example.data.local.UserSettingsStore
import com.example.domain.DateKeys
import com.example.domain.EntertainmentUnlockState
import com.example.domain.RewardIntegrityEngine
import com.example.focus.FocusTimerService
import com.example.model.DisciplineMode
import com.example.model.TaskStatus
import com.example.model.UiLanguage
import com.example.reminders.DisciplineWatchdogWorker
import com.example.ui.theme.paletteFor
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
    private var lastObservedForegroundPkg: String? = null
    private var activeRewardPkg: String? = null
    private var activeRewardLastTickMs: Long = 0L
    private var activeRewardAccumulatedMs: Long = 0L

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
                        "Grant Usage Access and Overlay permission in Focus Master to restore app blocking."
                    )
                    removeOverlay()
                    delay(4_000L)
                    continue
                }

                val activeBlocked = db.blockedAppDao().getActiveBlockedAppsOnce()
                val blockedMap = activeBlocked.associateBy { it.packageName }
                val foregroundPkg = UsageStatsHelper.detectCurrentForegroundPackage(
                    this@AppMonitorService,
                    fallbackPkg = lastObservedForegroundPkg
                )
                lastObservedForegroundPkg = foregroundPkg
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
                            resetRewardTimer()
                            val reason = buildBlockReason(timerActive, settings, unlockState)
                            val pendingCount = tasks.count { it.status != TaskStatus.COMPLETED.name }
                            val now = System.currentTimeMillis()
                            if (now - lastBlockedLaunchTime > 4_000L) {
                                lastBlockedLaunchTime = now
                                db.blockedAppDao().incrementBlockCount(foregroundPkg, now)
                                val spoken = OfflineHeadmasterBank.blockingWarning(
                                    appLabel = appLabel,
                                    language = settings.ttsLanguage,
                                    pendingCount = pendingCount,
                                    totalTaskCount = tasks.size,
                                    timerActive = timerActive
                                )
                                ttsManager.speak(spoken, settings)
                            }
                            withContext(Dispatchers.Main) {
                                showOverlayIfNeeded(
                                    packageName = foregroundPkg,
                                    appLabel = appLabel,
                                    reason = reason,
                                    pendingCount = pendingCount,
                                    totalTaskCount = tasks.size,
                                    timerActive = timerActive,
                                    settings = settings
                                )
                            }
                        } else {
                            trackAndDeductRewardUsage(foregroundPkg, appLabel, rewardEngine)
                            withContext(Dispatchers.Main) { removeOverlay() }
                        }
                    } else {
                        resetRewardTimer()
                        withContext(Dispatchers.Main) { removeOverlay() }
                    }
                } else {
                    resetRewardTimer()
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

    private fun resetRewardTimer() {
        activeRewardPkg = null
        activeRewardLastTickMs = 0L
        activeRewardAccumulatedMs = 0L
    }

    private suspend fun trackAndDeductRewardUsage(
        packageName: String,
        appLabel: String,
        rewardEngine: RewardIntegrityEngine
    ) {
        val now = System.currentTimeMillis()
        if (activeRewardPkg != packageName) {
            activeRewardPkg = packageName
            activeRewardLastTickMs = now
            activeRewardAccumulatedMs = 0L
            return
        }
        val delta = (now - activeRewardLastTickMs).coerceIn(0L, 5_000L)
        activeRewardLastTickMs = now
        activeRewardAccumulatedMs += delta
        if (activeRewardAccumulatedMs >= 60_000L) {
            val minsToDeduct = (activeRewardAccumulatedMs / 60_000L).toInt()
            activeRewardAccumulatedMs %= 60_000L
            rewardEngine.consumeEntertainmentMinutes(minsToDeduct, appLabel)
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
        if (UsageStatsHelper.isBankOrFinancialApp(this, foregroundPkg)) return false
        if (settings.allowEssentialCommunicationApps && UsageStatsHelper.isEssentialCommunicationPackage(foregroundPkg)) {
            return false
        }
        // Strict rule: ONLY apps explicitly blocked by the user are restricted.
        // Productive tools like ChatGPT, Gmail, Docs, etc. are never blocked unless manually blocked.
        if (!blockedPackages.contains(foregroundPkg)) return false
        if (timerActive) return true
        if (settings.disciplineMode == DisciplineMode.DEEP_FOCUS) return true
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
                "HARD MODE FOCUS ACTIVE — Selected distracting apps stay strictly locked."
            timerActive ->
                "FOCUS TIMER ACTIVE — Selected distracting app blocked until session ends."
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
        pendingCount: Int,
        totalTaskCount: Int,
        timerActive: Boolean,
        settings: UserSettings
    ) {
        if (!Settings.canDrawOverlays(this)) return
        if (overlayView != null) return

        val palette = paletteFor(settings.appThemeStyle)
        val canvasColor = palette.canvas.toArgb()
        val cardColor = palette.card.toArgb()
        val outlineColor = palette.outline.toArgb()
        val textPrimaryColor = palette.textPrimary.toArgb()
        val textSecondaryColor = palette.textSecondary.toArgb()
        val tealColor = palette.tealPrimary.toArgb()
        val crimsonColor = palette.crimsonError.toArgb()
        val crimsonBgColor = palette.crimsonContainer.toArgb()
        val onAccentColor = palette.onPrimaryAccent.toArgb()

        val rootFrame = FrameLayout(this).apply {
            setBackgroundColor(canvasColor)
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.action == android.view.KeyEvent.ACTION_UP) {
                    navigateToHomeScreen()
                    true
                } else {
                    false
                }
            }
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pad = dp(24)
            setPadding(pad, pad, pad, pad)
        }

        val mainPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(22).toFloat()
                setStroke(2, outlineColor)
            }
            val p = dp(22)
            setPadding(p, p, p, p)
        }

        val overridePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(22).toFloat()
                setStroke(2, crimsonColor)
            }
            val p = dp(22)
            setPadding(p, p, p, p)
        }

        val badge = TextView(this).apply {
            text = "FOCUS MASTER • DISCIPLINE GUARD"
            setTextColor(crimsonColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val blockedTitle = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "$appLabel এখন ব্লক করা আছে"
            UiLanguage.BANGLISH -> "$appLabel Ekhon Block Kora Ache"
            UiLanguage.ENGLISH -> "$appLabel is Blocked"
        }

        val title = TextView(this).apply {
            text = blockedTitle
            setTextColor(textPrimaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(8))
        }

        val messageBody = when (settings.uiLanguage) {
            UiLanguage.ENGLISH -> when {
                timerActive -> "Focus Session is running! $appLabel stays locked until your timer finishes."
                pendingCount > 0 -> "Stay on mission! You still have $pendingCount pending task(s). Complete your task first."
                totalTaskCount == 0 -> "No tasks added or focus minutes earned today. Start a Focus Session or add a task first."
                else -> "Daily tasks complete, but entertainment minutes or permitted window rules currently lock $appLabel."
            }
            UiLanguage.BANGLISH -> when {
                timerActive -> "Ekhon Focus Session cholche! Timer shesh na howa porjonto $appLabel lock thakbe."
                pendingCount > 0 -> "Abar ki $appLabel khulcho? Tomar ekhono $pendingCount ti kaj baki ache. Age kaj shesh koro!"
                totalTaskCount == 0 -> "Aj ekhono kono kaj add kora hoyni o Focus minute joma hoyni. Age Focus shuru koro!"
                else -> "Kaj shesh, kintu binodon somoy ba minute shesh hoyeche. Focus Master-e check koro."
            }
            UiLanguage.BANGLA -> when {
                timerActive -> "এখন Focus Session চলছে! টাইমার শেষ না হওয়া পর্যন্ত $appLabel বন্ধ থাকবে।"
                pendingCount > 0 -> "আবার কি $appLabel দেখতে এসেছ? তোমার $pendingCount টি কাজ এখনো বাকি। ফিরে যাও এবং কাজ শুরু করো।"
                totalTaskCount == 0 -> "আজ এখনো কোনো কাজ যোগ করা হয়নি এবং Focus মিনিট জমা হয়নি। আগে কাজ শেষ করো অথবা Focus Session চালাও।"
                else -> "সব কাজ শেষ, তবে এখন বিনোদন ব্যবহারের সময় বা অর্জিত মিনিট পূর্ণ হয়নি। Focus Master-এ অবস্থা দেখো।"
            }
        }

        val motivationText = TextView(this).apply {
            text = messageBody
            setTextColor(tealColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(10))
        }

        val reasonText = TextView(this).apply {
            text = reason
            setTextColor(textSecondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }

        val returnBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "কাজে ফিরে যান (FOCUS MASTER)"
            UiLanguage.BANGLISH -> "KAJE FIRE JAN (FOCUS MASTER)"
            UiLanguage.ENGLISH -> "RETURN TO ASSIGNED TASK"
        }

        val returnButton = Button(this).apply {
            text = returnBtnLabel
            setTextColor(onAccentColor)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(tealColor)
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setOnClickListener {
                removeOverlay()
                val homeIntent = Intent(this@AppMonitorService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_RETURN_TO_TASKS, true)
                }
                val pi = PendingIntent.getActivity(
                    this@AppMonitorService,
                    202,
                    homeIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                runCatching { pi.send() }.onFailure { runCatching { startActivity(homeIntent) } }
            }
        }

        val overrideBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "জরুরি আনলক (৫ মিনিট • লগ হবে)"
            UiLanguage.BANGLISH -> "Emergency Override (5 Min • Logged)"
            UiLanguage.ENGLISH -> "Emergency Override (Logged)"
        }

        val overrideButton = Button(this).apply {
            text = overrideBtnLabel
            setTextColor(crimsonColor)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(crimsonBgColor)
                cornerRadius = dp(12).toFloat()
                setStroke(2, crimsonColor)
            }
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener {
                mainPanel.visibility = View.GONE
                overridePanel.visibility = View.VISIBLE
            }
        }

        val homeBtnLabel = when (settings.uiLanguage) {
            UiLanguage.BANGLA -> "হোম স্ক্রিনে বের হয়ে যান"
            UiLanguage.BANGLISH -> "Phone Home Screen-e Jan"
            UiLanguage.ENGLISH -> "Exit to Phone Home Screen"
        }

        val homeButton = Button(this).apply {
            text = homeBtnLabel
            setTextColor(textSecondaryColor)
            background = GradientDrawable().apply {
                setColor(canvasColor)
                cornerRadius = dp(12).toFloat()
                setStroke(1, outlineColor)
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { navigateToHomeScreen() }
        }

        mainPanel.addView(badge)
        mainPanel.addView(title)
        mainPanel.addView(motivationText)
        mainPanel.addView(reasonText)
        mainPanel.addView(returnButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        mainPanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(12)) })
        mainPanel.addView(overrideButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        mainPanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(10)) })
        mainPanel.addView(homeButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Embedded Emergency Override Panel (bypasses OEM Background Activity Launch blocks)
        val overrideTitle = TextView(this).apply {
            text = when (settings.uiLanguage) {
                UiLanguage.BANGLA -> "জরুরি আনলক (৫ মিনিট)"
                UiLanguage.BANGLISH -> "Emergency Override (5 Min Unlock)"
                UiLanguage.ENGLISH -> "Emergency Override (5-Min Unlock)"
            }
            setTextColor(crimsonColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }

        val overrideDesc = TextView(this).apply {
            text = when (settings.uiLanguage) {
                UiLanguage.BANGLA -> "সত্যিকারের জরুরি কাজ থাকলে নিচে কারণ লিখুন (কমপক্ষে ৮ অক্ষর)। $appLabel ৫ মিনিটের জন্য আনলক হবে এবং স্থায়ী লগে রেকর্ড হবে।"
                UiLanguage.BANGLISH -> "Joruri dorkar thakle niche karon likhun (kompokkhe 8 okkhor). $appLabel 5 minute-er jonno khulbe ebong permanent log-e thakbe."
                UiLanguage.ENGLISH -> "Grants 5 minutes of emergency access to $appLabel. Your reason is permanently recorded in Discipline Audit Logs and reduces Focus Score."
            }
            setTextColor(textSecondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(14))
        }

        val reasonInput = EditText(this).apply {
            hint = when (settings.uiLanguage) {
                UiLanguage.BANGLA -> "জরুরি কারণ লিখুন (কমপক্ষে ৮ অক্ষর)..."
                UiLanguage.BANGLISH -> "Joruri karon likhun (8+ okkhor)..."
                UiLanguage.ENGLISH -> "Enter honest reason (min 8 chars)..."
            }
            setTextColor(textPrimaryColor)
            setHintTextColor(textSecondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            minLines = 2
            background = GradientDrawable().apply {
                setColor(canvasColor)
                cornerRadius = dp(12).toFloat()
                setStroke(2, outlineColor)
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        val errorNotice = TextView(this).apply {
            setTextColor(crimsonColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            visibility = View.GONE
            setPadding(0, dp(6), 0, dp(6))
        }

        val confirmOverrideBtn = Button(this).apply {
            text = when (settings.uiLanguage) {
                UiLanguage.BANGLA -> "লগ করে ৫ মিনিট আনলক করুন"
                UiLanguage.BANGLISH -> "Log Kore 5 Min Unlock Korun"
                UiLanguage.ENGLISH -> "Confirm 5-Min Emergency Unlock"
            }
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(crimsonColor)
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setOnClickListener {
                val input = reasonInput.text?.toString()?.trim().orEmpty()
                if (input.length < 8) {
                    errorNotice.text = when (settings.uiLanguage) {
                        UiLanguage.BANGLA -> "কমপক্ষে ৮ অক্ষরের পরিষ্কার কারণ লিখুন।"
                        UiLanguage.BANGLISH -> "Kompokkhe 8 okkhor-er karon likhun."
                        UiLanguage.ENGLISH -> "Please write an honest reason (at least 8 characters)."
                    }
                    errorNotice.visibility = View.VISIBLE
                } else {
                    grantTemporaryOverride(packageName, 5)
                    scope.launch {
                        FocusDatabase.getInstance(this@AppMonitorService)
                            .proofAndRewardDao()
                            .insertEmergencyOverride(
                                EmergencyOverrideEntity(
                                    targetPackageName = packageName,
                                    targetAppLabel = appLabel,
                                    reason = input,
                                    grantedMinutes = 5
                                )
                            )
                    }
                    removeOverlay()
                }
            }
        }

        val backOverrideBtn = Button(this).apply {
            text = when (settings.uiLanguage) {
                UiLanguage.BANGLA -> "পেছনে যান"
                UiLanguage.BANGLISH -> "Back Korun"
                UiLanguage.ENGLISH -> "Back"
            }
            setTextColor(textSecondaryColor)
            background = GradientDrawable().apply {
                setColor(canvasColor)
                cornerRadius = dp(12).toFloat()
                setStroke(1, outlineColor)
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener {
                errorNotice.visibility = View.GONE
                overridePanel.visibility = View.GONE
                mainPanel.visibility = View.VISIBLE
            }
        }

        overridePanel.addView(overrideTitle)
        overridePanel.addView(overrideDesc)
        overridePanel.addView(reasonInput, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        overridePanel.addView(errorNotice)
        overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(12)) })
        overridePanel.addView(confirmOverrideBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        overridePanel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(10)) })
        overridePanel.addView(backOverrideBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        container.addView(mainPanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        container.addView(overridePanel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        scrollView.addView(container, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        rootFrame.addView(scrollView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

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
        ).apply {
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        runCatching {
            windowManager?.addView(rootFrame, params)
            overlayView = rootFrame
        }.onFailure {
            Log.e(TAG, "Failed to attach overlay window", it)
        }
    }

    private fun navigateToHomeScreen() {
        removeOverlay()
        lastObservedForegroundPkg = null
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { startActivity(homeIntent) }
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
