package com.farmbook.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * JSON manifest attached to GitHub Releases (`version.json`) for fast, rate-limit-free update checks
 * over any mobile data or Wi-Fi network without dedicated server IPs.
 */
@Serializable
data class AppUpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val apkUrl: String,
    val sha256: String? = null,
    val sizeBytes: Long? = null,
    val changelog: String = "",
    val publishedAt: String? = null,
    val minSdk: Int = 26
)

@Serializable
data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList()
)

@Serializable
data class GitHubReleaseAsset(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = ""
)

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val apkUrl: String,
    val sha256: String?,
    val sizeBytes: Long?,
    val changelog: String,
    val publishedAt: String?
)

data class AppUpdatePreferences(
    val autoCheckEnabled: Boolean = true,
    val anyNetworkEnabled: Boolean = true,
    val lastCheckAtMillis: Long? = null,
    val dismissedVersionCode: Int = 0,
    val cachedAvailable: AppUpdateInfo? = null
)

enum class AppUpdateErrorReason {
    NO_NETWORK,
    RATE_LIMITED,
    SERVER_UNREACHABLE,
    INVALID_MANIFEST,
    UNTRUSTED_URL,
    CHECKSUM_MISMATCH,
    DOWNLOAD_FAILED,
    CORRUPT_APK,
    INSTALL_FAILED
}

sealed interface AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState
    data object Checking : AppUpdateDownloadState
    data class UpToDate(val checkedAtMillis: Long) : AppUpdateDownloadState
    data class Available(val info: AppUpdateInfo) : AppUpdateDownloadState
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateDownloadState

    data class ReadyToInstall(val info: AppUpdateInfo, val apkPath: String) : AppUpdateDownloadState
    data class Error(val reason: AppUpdateErrorReason, val info: AppUpdateInfo? = null) : AppUpdateDownloadState
}
