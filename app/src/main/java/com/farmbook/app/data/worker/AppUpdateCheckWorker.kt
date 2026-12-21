package com.farmbook.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.farmbook.app.R
import com.farmbook.app.domain.formulas.ReminderTarget
import com.farmbook.app.domain.model.AppUpdateDownloadState
import com.farmbook.app.domain.repository.AppUpdateRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class AppUpdateCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val preferencesRepository: UserPreferencesRepository,
    private val appUpdateRepository: AppUpdateRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = preferencesRepository.preferences.first()
        if (!prefs.appUpdate.autoCheckEnabled) return Result.success()

        val result = appUpdateRepository.checkForUpdates(manual = false)
        if (result is AppUpdateDownloadState.Available) {
            val info = result.info
            val shouldNotify = info.versionCode > prefs.appUpdate.dismissedVersionCode &&
                FarmNotificationHelper.hasNotificationPermission(applicationContext)
            if (shouldNotify) {
                FarmNotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = FarmNotificationHelper.CHANNEL_UPDATES,
                    notificationId = UPDATE_NOTIFICATION_ID,
                    title = applicationContext.getString(R.string.update_notif_title_fmt, info.versionName),
                    body = info.changelog.ifBlank { applicationContext.getString(R.string.update_notif_body_default) },
                    target = ReminderTarget.APP_UPDATE
                )
            }
        }
        return Result.success()
    }

    private companion object {
        const val UPDATE_NOTIFICATION_ID = 4401
    }
}
