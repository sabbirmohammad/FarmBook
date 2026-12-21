package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.AppUpdateDownloadState
import com.farmbook.app.domain.model.AppUpdateInfo
import kotlinx.coroutines.flow.StateFlow

interface AppUpdateRepository {
    val state: StateFlow<AppUpdateDownloadState>
    val installedVersionCode: Int
    val installedVersionName: String

    suspend fun checkForUpdates(manual: Boolean): AppUpdateDownloadState
    suspend fun downloadAndVerifyUpdate(info: AppUpdateInfo): AppUpdateDownloadState
    fun canRequestPackageInstalls(): Boolean
    fun launchApkInstaller(apkPath: String): Boolean
    fun openUnknownSourcesSettings(): Boolean
    fun dismissUpdateBanner(versionCode: Int)
    fun resetTransientState()
}
