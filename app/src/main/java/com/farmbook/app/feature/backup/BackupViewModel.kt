package com.farmbook.app.feature.backup

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.data.backup.FarmbookArchiveManager
import com.farmbook.app.data.backup.GoogleDriveAuthGateway
import com.farmbook.app.data.worker.WorkScheduler
import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import com.farmbook.app.domain.backup.BackupManifest
import com.farmbook.app.domain.backup.BackupProvider
import com.farmbook.app.domain.backup.RestorePreview
import com.farmbook.app.domain.repository.BackupPreferences
import com.farmbook.app.domain.repository.BackupSchedule
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BackupUiState(
    val isLoading: Boolean = true,
    val backupPrefs: BackupPreferences = BackupPreferences(),
    val hasOAuthConfig: Boolean = false,
    val estimatedSizeBytes: Long = 0L,
    val inProgress: Boolean = false,
    val progress: Float = 0f,
    val cloudBackups: List<BackupInfo> = emptyList(),
    val pendingRestorePreview: RestorePreview? = null,
    val pendingRestoreFile: File? = null,
    val errorReason: BackupFailureReason? = null,
    val messageRes: Int? = null
)

private data class BackupOperationState(
    val inProgress: Boolean = false,
    val progress: Float = 0f,
    val cloudBackups: List<BackupInfo> = emptyList(),
    val pendingPreview: RestorePreview? = null,
    val pendingFile: File? = null,
    val errorReason: BackupFailureReason? = null,
    val messageRes: Int? = null
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val archiveManager: FarmbookArchiveManager,
    private val backupProvider: BackupProvider,
    private val authGateway: GoogleDriveAuthGateway,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val opState = MutableStateFlow(BackupOperationState())
    private val estimatedBytes = MutableStateFlow(0L)
    private var activeJob: Job? = null

    val uiState: StateFlow<BackupUiState> = combine(
        preferencesRepository.preferences,
        opState,
        estimatedBytes
    ) { prefs, op, estBytes ->
        BackupUiState(
            isLoading = false,
            backupPrefs = prefs.backup,
            hasOAuthConfig = authGateway.hasOAuthClientConfig(),
            estimatedSizeBytes = estBytes,
            inProgress = op.inProgress,
            progress = op.progress,
            cloudBackups = op.cloudBackups,
            pendingRestorePreview = op.pendingPreview,
            pendingRestoreFile = op.pendingFile,
            errorReason = op.errorReason,
            messageRes = op.messageRes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupUiState(isLoading = true)
    )

    init {
        refreshEstimate(true)
    }

    fun refreshEstimate(includePhotos: Boolean) {
        viewModelScope.launch {
            estimatedBytes.value = archiveManager.estimateBackupSizeBytes(includePhotos)
        }
    }

    fun connectDrive() {
        viewModelScope.launch {
            opState.value = opState.value.copy(errorReason = null)
            val res = backupProvider.signIn()
            res.onSuccess { account ->
                preferencesRepository.setBackupAccountEmail(account.email)
                refreshCloudBackups()
            }.onFailure { err ->
                opState.value = opState.value.copy(errorReason = mapReason(err))
            }
        }
    }

    fun disconnectDrive() {
        viewModelScope.launch {
            backupProvider.signOut()
            preferencesRepository.setBackupAccountEmail(null)
            opState.value = opState.value.copy(cloudBackups = emptyList())
        }
    }

    fun refreshCloudBackups() {
        viewModelScope.launch {
            val list = backupProvider.list()
            list.onSuccess { items ->
                opState.value = opState.value.copy(cloudBackups = items, errorReason = null)
            }.onFailure { err ->
                opState.value = opState.value.copy(errorReason = mapReason(err))
            }
        }
    }

    fun updateSettings(
        schedule: BackupSchedule = uiState.value.backupPrefs.schedule,
        wifiOnly: Boolean = uiState.value.backupPrefs.wifiOnly,
        includePhotos: Boolean = uiState.value.backupPrefs.includePhotos,
        passphraseEnabled: Boolean = uiState.value.backupPrefs.passphraseEnabled
    ) {
        viewModelScope.launch {
            preferencesRepository.updateBackupSettings(schedule, wifiOnly, includePhotos, passphraseEnabled)
            WorkScheduler.syncBackupSchedule(context, schedule, wifiOnly)
            refreshEstimate(includePhotos)
        }
    }

    fun backUpNow(passphrase: String?) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            opState.value = opState.value.copy(inProgress = true, progress = 0.05f, errorReason = null)
            val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
            val archiveFile = File(backupDir, "farmbook_${System.currentTimeMillis()}.farmbook")
            val effectivePass = if (uiState.value.backupPrefs.passphraseEnabled) passphrase else null
            val expRes = archiveManager.exportArchive(
                outputFile = archiveFile,
                includePhotos = uiState.value.backupPrefs.includePhotos,
                passphrase = effectivePass,
                onProgress = { p -> opState.value = opState.value.copy(progress = p * 0.5f) }
            )
            if (expRes.isFailure) {
                opState.value =
                    opState.value.copy(inProgress = false, errorReason = mapReason(expRes.exceptionOrNull()))
                return@launch
            }
            val manifest = expRes.getOrThrow()
            val upRes = backupProvider.upload(archiveFile) { p ->
                opState.value = opState.value.copy(progress = 0.5f + p * 0.5f)
            }
            upRes.onSuccess {
                val recLabel = formatRecordCountLabel(manifest.recordCount)
                preferencesRepository.recordBackupOutcome(
                    atMillis = System.currentTimeMillis(),
                    sizeBytes = archiveFile.length(),
                    status = context.getString(R.string.backup_status_drive_fmt, recLabel),
                    resetFailures = true
                )
                opState.value = opState.value.copy(inProgress = false, progress = 1f)
                refreshCloudBackups()
            }.onFailure { err ->
                preferencesRepository.incrementBackupFailures()
                opState.value = opState.value.copy(inProgress = false, errorReason = mapReason(err))
            }
        }
    }

    fun cancelActiveBackup() {
        activeJob?.cancel()
        opState.value = opState.value.copy(inProgress = false, progress = 0f)
    }

    fun exportToDeviceUri(uri: Uri, passphrase: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            opState.value = opState.value.copy(inProgress = true, progress = 0.1f, errorReason = null)
            val tmpFile = File(context.cacheDir, "export_${System.currentTimeMillis()}.farmbook")
            val effectivePass = if (uiState.value.backupPrefs.passphraseEnabled) passphrase else null
            val exp = archiveManager.exportArchive(tmpFile, uiState.value.backupPrefs.includePhotos, effectivePass)
            exp.onSuccess { manifest ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        tmpFile.inputStream().use { it.copyTo(out) }
                    }
                }.onSuccess {
                    val recLabel = formatRecordCountLabel(manifest.recordCount)
                    preferencesRepository.recordBackupOutcome(
                        atMillis = System.currentTimeMillis(),
                        sizeBytes = tmpFile.length(),
                        status = context.getString(R.string.backup_status_device_fmt, recLabel),
                        resetFailures = true
                    )
                    opState.value = opState.value.copy(inProgress = false, progress = 1f)
                    onDone()
                }.onFailure { err ->
                    opState.value = opState.value.copy(inProgress = false, errorReason = mapReason(err))
                }
                tmpFile.delete()
            }.onFailure { err ->
                opState.value = opState.value.copy(inProgress = false, errorReason = mapReason(err))
                tmpFile.delete()
            }
        }
    }

    fun prepareRestoreFromUri(uri: Uri, passphrase: String?) {
        viewModelScope.launch {
            opState.value = opState.value.copy(inProgress = true, errorReason = null)
            val tmp = File(context.cacheDir, "import_${System.currentTimeMillis()}.farmbook")
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { input.copyTo(it) }
                }
            }
            if (copied.isFailure) {
                tmp.delete()
                opState.value = opState.value.copy(inProgress = false, errorReason = BackupFailureReason.DAMAGED_FILE)
                return@launch
            }
            inspectBackupFile(tmp, passphrase)
        }
    }

    fun prepareRestoreFromCloud(backupId: String, passphrase: String?) {
        viewModelScope.launch {
            opState.value = opState.value.copy(inProgress = true, progress = 0.05f, errorReason = null)
            val tmp = File(context.cacheDir, "cloud_restore_${System.currentTimeMillis()}.farmbook")
            val dl = backupProvider.download(backupId, tmp) { p ->
                opState.value = opState.value.copy(progress = p)
            }
            dl.onSuccess {
                inspectBackupFile(tmp, passphrase)
            }.onFailure { err ->
                tmp.delete()
                opState.value = opState.value.copy(inProgress = false, errorReason = mapReason(err))
            }
        }
    }

    fun confirmRestore(passphrase: String?, onRestored: (BackupManifest) -> Unit) {
        val target = opState.value.pendingFile ?: return
        viewModelScope.launch {
            opState.value = opState.value.copy(inProgress = true, errorReason = null)
            val res = archiveManager.restoreFromArchive(target, passphrase)
            target.delete()
            opState.value = opState.value.copy(inProgress = false, pendingPreview = null, pendingFile = null)
            res.onSuccess(onRestored).onFailure { err ->
                opState.value = opState.value.copy(errorReason = mapReason(err))
            }
        }
    }

    fun dismissRestoreConfirm() {
        opState.value.pendingFile?.delete()
        opState.value = opState.value.copy(pendingPreview = null, pendingFile = null)
    }

    fun deleteCloudBackup(id: String) {
        viewModelScope.launch {
            backupProvider.delete(id).onSuccess { refreshCloudBackups() }
        }
    }

    fun clearError() {
        opState.value = opState.value.copy(errorReason = null)
    }

    private suspend fun inspectBackupFile(file: File, passphrase: String?) {
        val preview = archiveManager.inspectArchive(file, passphrase)
        preview.onSuccess { p ->
            opState.value = opState.value.copy(inProgress = false, pendingPreview = p, pendingFile = file)
        }.onFailure { err ->
            file.delete()
            opState.value = opState.value.copy(inProgress = false, errorReason = mapReason(err))
        }
    }

    private suspend fun formatRecordCountLabel(count: Int): String {
        val prefs = preferencesRepository.preferences.first()
        val isBangla = context.resources.configuration.locales[0]?.language == "bn"
        val cfg = prefs.toFormatConfig(isBangla)
        val countStr = AppFormatter.formatNumber(count, decimals = 0, config = cfg)
        return context.resources.getQuantityString(R.plurals.plural_records_count, count, countStr)
    }

    private fun mapReason(err: Throwable?): BackupFailureReason =
        (err as? BackupException)?.reason ?: BackupFailureReason.UNKNOWN
}
