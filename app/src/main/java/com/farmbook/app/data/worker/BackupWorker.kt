package com.farmbook.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.data.backup.FarmbookArchiveManager
import com.farmbook.app.domain.backup.BackupProvider
import com.farmbook.app.domain.formulas.ReminderTarget
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first

@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val archiveManager: FarmbookArchiveManager,
    private val backupProvider: BackupProvider,
    private val farmRepository: FarmRepository,
    private val preferencesRepository: UserPreferencesRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = preferencesRepository.preferences.first()
        if (prefs.backup.passphraseEnabled) {
            preferencesRepository.recordBackupOutcome(
                atMillis = System.currentTimeMillis(),
                sizeBytes = 0L,
                status = applicationContext.getString(R.string.backup_passphrase_auto_skip),
                resetFailures = false
            )
            return Result.success()
        }
        val backupDir = File(applicationContext.filesDir, "backups").apply { mkdirs() }
        val file = File(backupDir, "auto_${System.currentTimeMillis()}.farmbook")
        val exported = archiveManager.exportArchive(
            outputFile = file,
            includePhotos = prefs.backup.includePhotos,
            passphrase = null
        )
        val manifest = exported.getOrElse {
            return handleFailure(prefs.backup.failureCount)
        }
        val uploadResult = backupProvider.upload(file) {}
        return if (uploadResult.isSuccess) {
            val isBangla = applicationContext.resources.configuration.locales[0]?.language == "bn"
            val cfg = prefs.toFormatConfig(isBangla)
            val countStr = AppFormatter.formatNumber(manifest.recordCount, decimals = 0, config = cfg)
            val recLabel = applicationContext.resources.getQuantityString(
                R.plurals.plural_records_count,
                manifest.recordCount,
                countStr
            )
            preferencesRepository.recordBackupOutcome(
                atMillis = System.currentTimeMillis(),
                sizeBytes = file.length(),
                status = applicationContext.getString(R.string.backup_status_auto_ok_fmt, recLabel),
                resetFailures = true
            )
            Result.success()
        } else {
            handleFailure(prefs.backup.failureCount)
        }
    }

    private suspend fun handleFailure(previousFailures: Int): Result {
        preferencesRepository.incrementBackupFailures()
        val count = previousFailures + 1
        if (count >= 3) {
            farmRepository.saveTask(
                TaskItem(
                    title = applicationContext.getString(R.string.backup_failed_task_title),
                    dueAt = LocalDate.now(),
                    source = TaskSource.AUTO,
                    ruleKey = "backup_failed_3x"
                )
            )
            FarmNotificationHelper.postNotification(
                context = applicationContext,
                channelId = FarmNotificationHelper.CHANNEL_BACKUP,
                notificationId = 2001,
                title = applicationContext.getString(R.string.backup_failed_notif_title),
                body = applicationContext.getString(R.string.backup_failed_notif_body),
                target = ReminderTarget.TODAY
            )
        }
        return Result.retry()
    }
}
