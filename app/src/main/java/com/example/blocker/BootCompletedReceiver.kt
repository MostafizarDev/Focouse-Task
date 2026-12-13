package com.example.blocker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.local.FocusDatabase
import com.example.data.local.UserSettingsStore
import com.example.reminders.ReminderScheduler
import com.example.reminders.RoutineAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = UserSettingsStore(context).settingsFlow.first()
                ReminderScheduler.scheduleAll(context, settings.repeatReminderIntervalMinutes)
                val blocks = FocusDatabase.getInstance(context).dailyLogAndScheduleDao().getScheduleBlocksOnce()
                RoutineAlarmScheduler.rescheduleAll(context, blocks)
                AppMonitorService.ensureWatchdogScheduled(context)

                val result = AppMonitorService.start(context)
                if (result.isFailure) {
                    // Android 15+ may block background FGS start from BOOT_COMPLETED;
                    // never silently fail—notify user so PROTECTION DEGRADED is transparent.
                    Log.w(TAG, "Reboot FGS restart blocked by OS restriction", result.exceptionOrNull())
                    postRebootResumeNotification(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postRebootResumeNotification(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val channelId = "focus_commander_reboot_recovery"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Protection Recovery",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val tapIntent = PendingIntent.getActivity(
            context,
            309,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Protection Paused After Reboot")
            .setContentText("Tap to resume Strict Mode app blocking (Android background restriction).")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()
        nm.notify(3090, notification)
    }

    companion object {
        private const val TAG = "BootCompletedReceiver"
    }
}
