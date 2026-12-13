package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.blocker.AppMonitorService
import com.example.blocker.EnforcementHealthEvaluator
import com.example.coach.HeadmasterTtsManager
import com.example.data.local.DisciplineNotificationEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettingsStore
import com.example.domain.DateKeys
import com.example.domain.RewardIntegrityEngine
import com.example.model.DisciplineMode
import com.example.model.EnforcementHealthState
import com.example.model.TaskStatus
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class SmartReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = FocusDatabase.getInstance(applicationContext)
        val settings = UserSettingsStore(applicationContext).settingsFlow.first()
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        if (settings.quietHoursEnabled &&
            RewardIntegrityEngine.isHourInWindow(hour, settings.quietHoursStartHour, settings.quietHoursEndHour)
        ) {
            return Result.success()
        }

        val tasks = db.taskDao().getAllTasksOnce()
        val activeTasks = tasks.filter {
            it.status != TaskStatus.COMPLETED.name && it.status != TaskStatus.PAUSED.name
        }

        // Update overdue tasks automatically without marking anything completed.
        activeTasks.filter { it.deadlineMillis < now && it.status != TaskStatus.OVERDUE.name }.forEach { task ->
            db.taskDao().updateTask(task.copy(status = TaskStatus.OVERDUE.name, updatedAtMillis = now))
        }

        val overdue = activeTasks.filter { it.deadlineMillis < now }
        val approaching = activeTasks.filter { it.deadlineMillis in now..(now + 60 * 60_000L) }
        val todayLog = db.dailyLogAndScheduleDao().getDailyLog(DateKeys.today())

        val alertTitle: String?
        val alertBody: String?
        val alertType: String

        when {
            overdue.isNotEmpty() -> {
                alertTitle = "${overdue.size} Overdue Task(s) — Strict Reminder"
                alertBody = "Complete '${overdue.first().title}' with proof. আর পাঁচ মিনিট নয়!"
                alertType = "OVERDUE"
            }
            approaching.isNotEmpty() -> {
                alertTitle = "Deadline Approaching: ${approaching.first().title}"
                alertBody = "Less than 60 minutes left. Start Focus Mode now."
                alertType = "DEADLINE"
            }
            hour >= 22 && todayLog == null -> {
                alertTitle = "Daily Progress Review Pending"
                alertBody = "Complete your 5-question Daily Progress Log before sleep."
                alertType = "DAILY_REVIEW"
            }
            activeTasks.any { it.isMandatory } && hour in 9..21 -> {
                val next = activeTasks.first { it.isMandatory }
                alertTitle = "Mandatory Task Unfinished"
                alertBody = "${next.title} is still pending. Complete work before entertainment."
                alertType = "MANDATORY"
            }
            else -> {
                alertTitle = null
                alertBody = null
                alertType = "NONE"
            }
        }

        if (alertTitle != null && alertBody != null) {
            db.dailyLogAndScheduleDao().insertNotification(
                DisciplineNotificationEntity(
                    title = alertTitle,
                    message = alertBody,
                    type = alertType,
                    taskId = overdue.firstOrNull()?.id ?: approaching.firstOrNull()?.id
                )
            )
            postNotification(applicationContext, 5101, alertTitle, alertBody)
            if (settings.disciplineMode == DisciplineMode.STRICT) {
                HeadmasterTtsManager.getInstance(applicationContext).speak(alertBody, settings)
            }
        }

        return Result.success()
    }

    private fun postNotification(context: Context, id: Int, title: String, body: String) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.channel_reminder_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.channel_reminder_desc)
                }
            )
        }
        val openIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        nm.notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "focus_commander_reminders"
    }
}

class DisciplineWatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = UserSettingsStore(applicationContext).settingsFlow.first()
        if (!settings.onboardingConfirmed) return Result.success()

        val snapshot = EnforcementHealthEvaluator.captureSnapshot(
            applicationContext,
            AppMonitorService.isRunning.value
        )
        val report = EnforcementHealthEvaluator.evaluate(snapshot, protectionExpected = true)

        if (report.state != EnforcementHealthState.PROTECTION_ACTIVE && !AppMonitorService.isRunning.value) {
            val started = AppMonitorService.start(applicationContext)
            if (started.isFailure) {
                val nm = applicationContext.getSystemService(NotificationManager::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    nm.createNotificationChannel(
                        NotificationChannel(
                            SmartReminderWorker.CHANNEL_ID,
                            applicationContext.getString(R.string.channel_reminder_name),
                            NotificationManager.IMPORTANCE_HIGH
                        )
                    )
                }
                if (NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
                    val intent = PendingIntent.getActivity(
                        applicationContext,
                        5202,
                        Intent(applicationContext, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    val notification = NotificationCompat.Builder(applicationContext, SmartReminderWorker.CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_alert)
                        .setContentTitle(report.headline)
                        .setContentText(report.issues.firstOrNull() ?: report.summary)
                        .setAutoCancel(true)
                        .setContentIntent(intent)
                        .build()
                    nm.notify(5202, notification)
                }
            }
        }
        return Result.success()
    }
}

object ReminderScheduler {
    fun scheduleAll(context: Context, intervalMinutes: Int) {
        val repeatMins = intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<SmartReminderWorker>(repeatMins, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "focus_commander_smart_reminders",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
