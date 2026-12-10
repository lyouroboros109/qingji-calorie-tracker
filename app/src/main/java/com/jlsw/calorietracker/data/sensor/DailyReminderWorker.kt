package com.jlsw.calorietracker.data.sensor

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jlsw.calorietracker.CalorieTrackerApp
import com.jlsw.calorietracker.MainActivity
import com.jlsw.calorietracker.R

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE) ?: return Result.success()
        val title = inputData.getString(KEY_TITLE) ?: "轻记提醒"
        val body = inputData.getString(KEY_BODY) ?: "记得记录一下哦"
        val notifId = inputData.getInt(KEY_NOTIF_ID, 4100)

        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (granted) {
            ensureChannel()
            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                notifId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            runCatching {
                NotificationManagerCompat.from(applicationContext).notify(notifId, notification)
            }
        }

        // Re-schedule next occurrence cleanly based on latest saved preferences
        val app = applicationContext as? CalorieTrackerApp
        if (app != null) {
            val prefs = app.container.healthRepository.getProfileOnce()
            val scheduler = app.container.reminderScheduler
            if (type.startsWith("meal_")) {
                scheduler.syncMealReminders(
                    enabled = prefs.mealReminderEnabled,
                    breakfastTime = prefs.breakfastTime,
                    lunchTime = prefs.lunchTime,
                    dinnerTime = prefs.dinnerTime
                )
            } else if (type == TYPE_WATER) {
                scheduler.syncWaterReminder(enabled = prefs.waterReminderEnabled)
            }
        }
        return Result.success()
    }

    private fun ensureChannel() {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "饮食与饮水提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "三餐记餐与白天定时喝水本地提醒"
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "daily_health_reminders"
        const val KEY_TYPE = "reminder_type"
        const val KEY_TITLE = "reminder_title"
        const val KEY_BODY = "reminder_body"
        const val KEY_NOTIF_ID = "reminder_notif_id"
        const val TYPE_WATER = "water_daytime"
    }
}
