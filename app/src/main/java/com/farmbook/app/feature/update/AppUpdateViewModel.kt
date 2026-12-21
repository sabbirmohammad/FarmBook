package com.farmbook.app.feature.update

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.data.worker.WorkScheduler
import com.farmbook.app.domain.formulas.AppUpdateEvaluator
import com.farmbook.app.domain.model.AppUpdateDownloadState
import com.farmbook.app.domain.model.AppUpdateInfo
import com.farmbook.app.domain.model.AppUpdatePreferences
import com.farmbook.app.domain.repository.AppUpdateRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class UpdateUiFlags(
    val showPromptSheet: Boolean = false,
    val showProgressSheet: Boolean = false,
    val showPermissionSheet: Boolean = false,
    val pendingInstallPath: String? = null
)

data class AppUpdateUiState(
    val installedVersionCode: Int = 1,
    val installedVersionName: String = "0.1.0",
    val prefs: AppUpdatePreferences = AppUpdatePreferences(),
    val downloadState: AppUpdateDownloadState = AppUpdateDownloadState.Idle,
    val availableUpdate: AppUpdateInfo? = null,
    val showPromptSheet: Boolean = false,
    val showProgressSheet: Boolean = false,
    val showPermissionSheet: Boolean = false
)

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val updateRepository: AppUpdateRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private var launchCheckStarted = false
    private val flags = MutableStateFlow(UpdateUiFlags())

    val uiState: StateFlow<AppUpdateUiState> = combine(
        preferencesRepository.preferences,
        updateRepository.state,
        flags
    ) { userPrefs, dlState, uiFlags ->
        val updatePrefs = userPrefs.appUpdate
        val liveAvailable = (dlState as? AppUpdateDownloadState.Available)?.info
        val cachedAvailable = updatePrefs.cachedAvailable?.takeIf { cached ->
            AppUpdateEvaluator.isUpdateAvailable(
                currentVersionCode = updateRepository.installedVersionCode,
                currentVersionName = updateRepository.installedVersionName,
                candidateCode = cached.versionCode,
                candidateName = cached.versionName
            )
        }
        AppUpdateUiState(
            installedVersionCode = updateRepository.installedVersionCode,
            installedVersionName = updateRepository.installedVersionName,
            prefs = updatePrefs,
            downloadState = dlState,
            availableUpdate = liveAvailable ?: cachedAvailable,
            showPromptSheet = uiFlags.showPromptSheet,
            showProgressSheet = uiFlags.showProgressSheet,
            showPermissionSheet = uiFlags.showPermissionSheet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUpdateUiState(
            installedVersionCode = updateRepository.installedVersionCode,
            installedVersionName = updateRepository.installedVersionName
        )
    )

    fun triggerStartupCheck(onboardingCompleted: Boolean, autoCheckEnabled: Boolean) {
        if (launchCheckStarted || !onboardingCompleted || !autoCheckEnabled) return
        launchCheckStarted = true
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first().appUpdate
            when (val result = updateRepository.checkForUpdates(manual = false)) {
                is AppUpdateDownloadState.Available -> {
                    if (result.info.versionCode > prefs.dismissedVersionCode) {
                        flags.update { it.copy(showPromptSheet = true) }
                    }
                }

                else -> Unit
            }
        }
    }

    fun checkNow(onUpToDate: () -> Unit) {
        flags.update { it.copy(showProgressSheet = true, showPromptSheet = false) }
        viewModelScope.launch {
            when (updateRepository.checkForUpdates(manual = true)) {
                is AppUpdateDownloadState.Available -> {
                    flags.update { it.copy(showProgressSheet = false, showPromptSheet = true) }
                }

                is AppUpdateDownloadState.UpToDate -> {
                    flags.update { it.copy(showProgressSheet = false) }
                    onUpToDate()
                }

                else -> Unit
            }
        }
    }

    fun openPromptOrCheck(onUpToDate: () -> Unit) {
        if (uiState.value.availableUpdate != null) {
            flags.update { it.copy(showPromptSheet = true) }
        } else {
            checkNow(onUpToDate)
        }
    }

    fun downloadAndInstall(info: AppUpdateInfo) {
        flags.update { it.copy(showPromptSheet = false, showProgressSheet = true) }
        viewModelScope.launch {
            val outcome = updateRepository.downloadAndVerifyUpdate(info)
            if (outcome is AppUpdateDownloadState.ReadyToInstall) {
                if (updateRepository.canRequestPackageInstalls()) {
                    flags.update { it.copy(showProgressSheet = false, pendingInstallPath = null) }
                    updateRepository.launchApkInstaller(outcome.apkPath)
                } else {
                    flags.update {
                        it.copy(
                            showProgressSheet = false,
                            showPermissionSheet = true,
                            pendingInstallPath = outcome.apkPath
                        )
                    }
                }
            }
        }
    }

    fun resumePendingInstallIfPermitted() {
        val path = flags.value.pendingInstallPath ?: return
        if (!updateRepository.canRequestPackageInstalls()) return
        flags.update { it.copy(showPermissionSheet = false, pendingInstallPath = null) }
        updateRepository.launchApkInstaller(path)
    }

    fun openUnknownSourcesSettings() {
        updateRepository.openUnknownSourcesSettings()
    }

    fun dismissPermissionSheet() {
        flags.update { it.copy(showPermissionSheet = false, pendingInstallPath = null) }
    }

    fun dismissPromptSheet(info: AppUpdateInfo) {
        flags.update { it.copy(showPromptSheet = false) }
        updateRepository.dismissUpdateBanner(info.versionCode)
    }

    fun dismissProgressSheet() {
        flags.update { it.copy(showProgressSheet = false) }
        updateRepository.resetTransientState()
    }

    fun setUpdatePreferences(autoCheckEnabled: Boolean, anyNetworkEnabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateAppUpdateSettings(autoCheckEnabled, anyNetworkEnabled)
            WorkScheduler.syncAppUpdateSchedule(context, autoCheckEnabled, anyNetworkEnabled)
        }
    }
}
