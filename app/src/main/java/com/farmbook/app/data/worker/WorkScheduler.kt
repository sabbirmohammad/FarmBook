package com.farmbook.app.data.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.farmbook.app.domain.repository.BackupSchedule
import java.util.concurrent.TimeUnit

object WorkScheduler {
    private const val REMINDER_WORK_NAME = "farmbook_daily_reminders"
    private const val BACKUP_WORK_NAME = "farmbook_scheduled_backup"
    private const val UPDATE_WORK_NAME = "farmbook_github_update_check"

    fun syncReminderSchedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(REMINDER_WORK_NAME)
            return
        }
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .build()
        wm.enqueueUniquePeriodicWork(
            REMINDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            req
        )
    }

    fun syncBackupSchedule(context: Context, schedule: BackupSchedule, wifiOnly: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (schedule == BackupSchedule.OFF) {
            wm.cancelUniqueWork(BACKUP_WORK_NAME)
            return
        }
        val intervalDays = if (schedule == BackupSchedule.WEEKLY) 7L else 1L
        val netType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(netType)
            .setRequiresBatteryNotLow(true)
            .build()
        val req = PeriodicWorkRequestBuilder<BackupWorker>(intervalDays, TimeUnit.DAYS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            req
        )
    }

    fun syncAppUpdateSchedule(context: Context, autoCheckEnabled: Boolean, anyNetworkEnabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!autoCheckEnabled) {
            wm.cancelUniqueWork(UPDATE_WORK_NAME)
            return
        }
        val netType = if (anyNetworkEnabled) NetworkType.CONNECTED else NetworkType.UNMETERED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(netType)
            .build()
        val req = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            UPDATE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            req
        )
    }
}
