package com.jlsw.calorietracker.data.sensor

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class FastingNotificationScheduler(private val context: Context) {

    fun scheduleCompletion(delayMs: Long, planName: String) {
        val safeDelay = delayMs.coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<FastingReminderWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(FastingReminderWorker.KEY_PLAN_NAME to planName))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "fasting_complete_reminder"
    }
}
