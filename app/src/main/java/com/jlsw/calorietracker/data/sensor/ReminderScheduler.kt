package com.jlsw.calorietracker.data.sensor

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    fun syncMealReminders(
        enabled: Boolean,
        breakfastTime: String,
        lunchTime: String,
        dinnerTime: String
    ) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_BREAKFAST)
            wm.cancelUniqueWork(WORK_LUNCH)
            wm.cancelUniqueWork(WORK_DINNER)
            return
        }
        scheduleDailyTime(
            workName = WORK_BREAKFAST,
            type = "meal_breakfast",
            hhmm = breakfastTime,
            title = "早餐时间到",
            body = "拍张照或顺手记一下早餐，开启元气一天",
            notifId = 4101
        )
        scheduleDailyTime(
            workName = WORK_LUNCH,
            type = "meal_lunch",
            hhmm = lunchTime,
            title = "午餐记一笔",
            body = "吃完午饭别忘了记录热量哦",
            notifId = 4102
        )
        scheduleDailyTime(
            workName = WORK_DINNER,
            type = "meal_dinner",
            hhmm = dinnerTime,
            title = "晚餐提醒",
            body = "记录晚餐，看看今天还剩多少热量预算",
            notifId = 4103
        )
    }

    fun syncWaterReminder(enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_WATER)
            return
        }
        val delayMs = computeNextWaterSlotDelayMs(LocalDateTime.now())
        val req = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    DailyReminderWorker.KEY_TYPE to DailyReminderWorker.TYPE_WATER,
                    DailyReminderWorker.KEY_TITLE to "该喝水啦",
                    DailyReminderWorker.KEY_BODY to "补充 250ml 水分，保持身体代谢活力",
                    DailyReminderWorker.KEY_NOTIF_ID to 4110
                )
            )
            .build()
        wm.enqueueUniqueWork(WORK_WATER, ExistingWorkPolicy.REPLACE, req)
    }

    private fun scheduleDailyTime(
        workName: String,
        type: String,
        hhmm: String,
        title: String,
        body: String,
        notifId: Int
    ) {
        val target = parseLocalTime(hhmm) ?: return
        val now = LocalDateTime.now()
        var next = now.with(target).withSecond(0).withNano(0)
        if (!next.isAfter(now.plusMinutes(1))) {
            next = next.plusDays(1)
        }
        val delayMs = Duration.between(now, next).toMillis().coerceAtLeast(60_000L)
        val req = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    DailyReminderWorker.KEY_TYPE to type,
                    DailyReminderWorker.KEY_TITLE to title,
                    DailyReminderWorker.KEY_BODY to body,
                    DailyReminderWorker.KEY_NOTIF_ID to notifId
                )
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, req)
    }

    private fun parseLocalTime(hhmm: String): LocalTime? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val m = parts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
        return LocalTime.of(h, m)
    }

    private fun computeNextWaterSlotDelayMs(now: LocalDateTime): Long {
        val slots = listOf(9, 11, 13, 15, 17, 19, 21)
        val todayNext = slots
            .map { now.withHour(it).withMinute(0).withSecond(0).withNano(0) }
            .firstOrNull { it.isAfter(now.plusMinutes(5)) }
        val target = todayNext ?: now.plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0)
        return Duration.between(now, target).toMillis().coerceAtLeast(60_000L)
    }

    companion object {
        private const val WORK_BREAKFAST = "meal_reminder_breakfast"
        private const val WORK_LUNCH = "meal_reminder_lunch"
        private const val WORK_DINNER = "meal_reminder_dinner"
        private const val WORK_WATER = "water_reminder_daytime"
    }
}
