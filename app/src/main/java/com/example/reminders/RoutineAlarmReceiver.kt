package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.coach.HeadmasterTtsManager
import com.example.coach.OfflineHeadmasterBank
import com.example.data.local.DisciplineNotificationEntity
import com.example.data.local.FocusDatabase
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.UserSettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class RoutineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val blockId = intent.getLongExtra(EXTRA_BLOCK_ID, -1L)
        if (blockId <= 0L) return

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Scheduled Routine"
        val description = intent.getStringExtra(EXTRA_DESC) ?: "Stay disciplined and begin your block."
        val startHour = intent.getIntExtra(EXTRA_HOUR, 8)
        val startMinute = intent.getIntExtra(EXTRA_MINUTE, 0)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = FocusDatabase.getInstance(context)
                val settings = UserSettingsStore(context).settingsFlow.first()
                val speech = OfflineHeadmasterBank.routineAlarmCallout(
                    title = title,
                    description = description,
                    hour = startHour,
                    minute = startMinute,
                    language = settings.ttsLanguage
                )

                val timeStr = "%02d:%02d".format(startHour, startMinute)
                db.dailyLogAndScheduleDao().insertNotification(
                    DisciplineNotificationEntity(
                        title = "Routine Alarm ($timeStr): $title",
                        message = speech,
                        type = "ROUTINE_ALARM"
                    )
                )

                postRoutineAlarmNotification(
                    context = context,
                    notificationId = (6000 + (blockId % 500)).toInt(),
                    title = "⏰ $timeStr — $title",
                    body = speech
                )

                if (settings.ttsEnabled) {
                    HeadmasterTtsManager.getInstance(context)
                        .speak(speech, settings, forceBypassCooldown = true)
                }

                // Reschedule all enabled blocks for the next occurrence
                val blocks = db.dailyLogAndScheduleDao().getScheduleBlocksOnce()
                RoutineAlarmScheduler.rescheduleAll(context, blocks)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postRoutineAlarmNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Routine Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Time-based alarms and spoken prompts for your committed daily routine."
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(alarmSound)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        nm.notify(notificationId, notification)
    }

    companion object {
        const val CHANNEL_ID = "focus_master_routine_alarms"
        const val EXTRA_BLOCK_ID = "extra_block_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DESC = "extra_desc"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
    }
}

object RoutineAlarmScheduler {

    fun rescheduleAll(context: Context, blocks: List<ScheduleBlockEntity>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        blocks.forEach { block ->
            val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
                putExtra(RoutineAlarmReceiver.EXTRA_BLOCK_ID, block.id)
                putExtra(RoutineAlarmReceiver.EXTRA_TITLE, block.title)
                putExtra(RoutineAlarmReceiver.EXTRA_DESC, block.description)
                putExtra(RoutineAlarmReceiver.EXTRA_HOUR, block.startHour)
                putExtra(RoutineAlarmReceiver.EXTRA_MINUTE, block.startMinute)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (9000 + (block.id % 1000)).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)

            if (block.alarmEnabled && block.id > 0L) {
                val triggerAt = nextTriggerMillis(block.startHour, block.startMinute)
                runCatching {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }
            }
        }
    }

    fun cancelBlockAlarm(context: Context, blockId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, RoutineAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (9000 + (blockId % 1000)).toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
    }

    fun nextTriggerMillis(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
