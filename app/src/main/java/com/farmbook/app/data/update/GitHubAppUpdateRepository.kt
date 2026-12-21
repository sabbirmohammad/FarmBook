package com.farmbook.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.farmbook.app.BuildConfig
import com.farmbook.app.data.backup.FarmbookCrypto
import com.farmbook.app.domain.formulas.AppUpdateEvaluator
import com.farmbook.app.domain.model.AppUpdateDownloadState
import com.farmbook.app.domain.model.AppUpdateErrorReason
import com.farmbook.app.domain.model.AppUpdateInfo
import com.farmbook.app.domain.model.AppUpdateManifest
import com.farmbook.app.domain.model.GitHubReleaseResponse
import com.farmbook.app.domain.repository.AppUpdateRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Singleton
class GitHubAppUpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository
) : AppUpdateRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val _state = MutableStateFlow<AppUpdateDownloadState>(AppUpdateDownloadState.Idle)

    override val state: StateFlow<AppUpdateDownloadState> = _state.asStateFlow()
    override val installedVersionCode: Int = BuildConfig.VERSION_CODE
    override val installedVersionName: String = BuildConfig.VERSION_NAME

    override suspend fun checkForUpdates(manual: Boolean): AppUpdateDownloadState = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first().appUpdate
        val initialError = validateNetworkEligibility(manual, prefs.anyNetworkEnabled)
        if (initialError != null) {
            return@withContext emitError(initialError)
        }

        _state.value = AppUpdateDownloadState.Checking
        val now = System.currentTimeMillis()
        when (val result = fetchRemoteUpdateInfo()) {
            is FetchOutcome.Found -> handleFetchedCandidate(now, result.info)
            is FetchOutcome.NoReleasePublished -> handleUpToDate(now)
            is FetchOutcome.Failed -> emitError(result.reason)
        }
    }

    override suspend fun downloadAndVerifyUpdate(info: AppUpdateInfo): AppUpdateDownloadState =
        withContext(Dispatchers.IO) {
            if (!GitHubUpdateNetworkClient.hasActiveNetwork(context)) {
                return@withContext emitError(AppUpdateErrorReason.NO_NETWORK, info)
            }
            if (!AppUpdateEvaluator.isTrustedGitHubHttpsUrl(info.apkUrl)) {
                return@withContext emitError(AppUpdateErrorReason.UNTRUSTED_URL, info)
            }

            val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
            GitHubUpdateNetworkClient.cleanupOldApks(updatesDir)
            val partFile = File(updatesDir, "farmbook-update.apk.part")
            val finalFile = File(updatesDir, "farmbook-v${info.versionCode}.apk")
            downloadToFile(info, partFile)
                ?: return@withContext _state.value

            verifyAndFinalizeApk(info, partFile, finalFile)
        }

    override fun canRequestPackageInstalls(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
    } else {
        true
    }

    override fun launchApkInstaller(apkPath: String): Boolean {
        val apkFile = File(apkPath)
        if (!apkFile.exists() || !canRequestPackageInstalls()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            _state.value = AppUpdateDownloadState.Error(AppUpdateErrorReason.INSTALL_FAILED)
            false
        }
    }

    override fun openUnknownSourcesSettings(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    override fun dismissUpdateBanner(versionCode: Int) {
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            preferencesRepository.recordAppUpdateState(dismissedVersionCode = versionCode)
        }
    }

    override fun resetTransientState() {
        if (_state.value !is AppUpdateDownloadState.Downloading) {
            _state.value = AppUpdateDownloadState.Idle
        }
    }

    private suspend fun handleFetchedCandidate(now: Long, info: AppUpdateInfo): AppUpdateDownloadState {
        val isNewer = AppUpdateEvaluator.isUpdateAvailable(
            currentVersionCode = installedVersionCode,
            currentVersionName = installedVersionName,
            candidateCode = info.versionCode,
            candidateName = info.versionName,
            deviceSdk = Build.VERSION.SDK_INT
        )
        return if (isNewer) {
            preferencesRepository.recordAppUpdateState(checkedAtMillis = now, availableInfo = info)
            AppUpdateDownloadState.Available(info).also { _state.value = it }
        } else {
            handleUpToDate(now)
        }
    }

    private suspend fun handleUpToDate(now: Long): AppUpdateDownloadState {
        preferencesRepository.recordAppUpdateState(checkedAtMillis = now, clearAvailable = true)
        return AppUpdateDownloadState.UpToDate(now).also { _state.value = it }
    }

    private fun emitError(reason: AppUpdateErrorReason, info: AppUpdateInfo? = null): AppUpdateDownloadState =
        AppUpdateDownloadState.Error(reason, info).also { _state.value = it }

    private fun validateNetworkEligibility(manual: Boolean, anyNetworkEnabled: Boolean): AppUpdateErrorReason? {
        if (!GitHubUpdateNetworkClient.hasActiveNetwork(context)) return AppUpdateErrorReason.NO_NETWORK
        if (!manual && !anyNetworkEnabled && GitHubUpdateNetworkClient.isMeteredConnection(context)) {
            return AppUpdateErrorReason.NO_NETWORK
        }
        return null
    }

    private sealed interface FetchOutcome {
        data class Found(val info: AppUpdateInfo) : FetchOutcome
        data object NoReleasePublished : FetchOutcome
        data class Failed(val reason: AppUpdateErrorReason) : FetchOutcome
    }

    private fun fetchRemoteUpdateInfo(): FetchOutcome {
        val owner = BuildConfig.GITHUB_UPDATE_OWNER
        val repo = BuildConfig.GITHUB_UPDATE_REPO
        val manifestUrl = "https://github.com/$owner/$repo/releases/latest/download/version.json"
        val apiUrl = "https://api.github.com/repos/$owner/$repo/releases/latest"

        val cdnResult = fetchJsonManifest(manifestUrl)
        if (cdnResult != null) return cdnResult

        return fetchGitHubApiRelease(apiUrl)
    }

    private fun fetchJsonManifest(url: String): FetchOutcome? = try {
        val body = GitHubUpdateNetworkClient.readStringFromGitHub(url, "application/json")
        val manifest = json.decodeFromString(AppUpdateManifest.serializer(), body)
        val info = AppUpdateEvaluator.toUpdateInfo(manifest)
            ?: return FetchOutcome.Failed(AppUpdateErrorReason.INVALID_MANIFEST)
        FetchOutcome.Found(info)
    } catch (e: HttpStatusException) {
        if (e.code == GitHubUpdateNetworkClient.HTTP_NOT_FOUND) {
            null
        } else {
            FetchOutcome.Failed(GitHubUpdateNetworkClient.mapHttpError(e.code))
        }
    } catch (_: SerializationException) {
        FetchOutcome.Failed(AppUpdateErrorReason.INVALID_MANIFEST)
    } catch (_: UntrustedRedirectException) {
        FetchOutcome.Failed(AppUpdateErrorReason.UNTRUSTED_URL)
    } catch (_: IOException) {
        null
    }

    private fun fetchGitHubApiRelease(apiUrl: String): FetchOutcome = try {
        val body = GitHubUpdateNetworkClient.readStringFromGitHub(apiUrl, "application/vnd.github+json")
        val release = json.decodeFromString(GitHubReleaseResponse.serializer(), body)
        val remoteName = release.tagName.trim().removePrefix("v").removePrefix("V")
        val syntheticCode = if (AppUpdateEvaluator.compareVersionNames(remoteName, installedVersionName) > 0) {
            installedVersionCode + 1
        } else {
            installedVersionCode
        }
        val info = AppUpdateEvaluator.toUpdateInfoFromRelease(release, fallbackVersionCode = syntheticCode)
            ?: return FetchOutcome.NoReleasePublished
        FetchOutcome.Found(info)
    } catch (e: HttpStatusException) {
        if (e.code == GitHubUpdateNetworkClient.HTTP_NOT_FOUND) {
            FetchOutcome.NoReleasePublished
        } else {
            FetchOutcome.Failed(GitHubUpdateNetworkClient.mapHttpError(e.code))
        }
    } catch (_: SerializationException) {
        FetchOutcome.Failed(AppUpdateErrorReason.INVALID_MANIFEST)
    } catch (_: UntrustedRedirectException) {
        FetchOutcome.Failed(AppUpdateErrorReason.UNTRUSTED_URL)
    } catch (_: IOException) {
        FetchOutcome.Failed(AppUpdateErrorReason.SERVER_UNREACHABLE)
    }

    private fun downloadToFile(info: AppUpdateInfo, partFile: File): File? = try {
        val conn = GitHubUpdateNetworkClient.openGitHubConnection(info.apkUrl, "*/*")
        try {
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: info.sizeBytes ?: -1L
            streamDownload(conn, partFile, info, total)
        } finally {
            conn.disconnect()
        }
        partFile
    } catch (_: UntrustedRedirectException) {
        partFile.delete()
        emitError(AppUpdateErrorReason.UNTRUSTED_URL, info)
        null
    } catch (_: IOException) {
        partFile.delete()
        emitError(AppUpdateErrorReason.DOWNLOAD_FAILED, info)
        null
    }

    private fun streamDownload(conn: HttpURLConnection, partFile: File, info: AppUpdateInfo, totalBytes: Long) {
        _state.value = AppUpdateDownloadState.Downloading(info, 0f, 0L, totalBytes)
        conn.inputStream.use { input ->
            FileOutputStream(partFile).use { output ->
                copyStreamWithProgress(input, output, info, totalBytes)
            }
        }
    }

    private fun copyStreamWithProgress(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        info: AppUpdateInfo,
        totalBytes: Long
    ) {
        val buffer = ByteArray(16 * 1024)
        var downloaded = 0L
        var lastEmitAt = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, read)
            downloaded += read
            val now = System.currentTimeMillis()
            if (now - lastEmitAt >= PROGRESS_THROTTLE_MS || read < buffer.size) {
                val frac = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                _state.value = AppUpdateDownloadState.Downloading(info, frac, downloaded, totalBytes)
                lastEmitAt = now
            }
        }
    }

    private fun verifyAndFinalizeApk(info: AppUpdateInfo, partFile: File, finalFile: File): AppUpdateDownloadState {
        val expectedSha = info.sha256
        if (!expectedSha.isNullOrBlank()) {
            val actualSha = FarmbookCrypto.sha256Hex(partFile)
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                partFile.delete()
                return emitError(AppUpdateErrorReason.CHECKSUM_MISMATCH, info)
            }
        }
        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }
        if (!GitHubUpdateNetworkClient.isValidAppArchive(context, finalFile)) {
            finalFile.delete()
            return emitError(AppUpdateErrorReason.CORRUPT_APK, info)
        }
        return AppUpdateDownloadState.ReadyToInstall(info, finalFile.absolutePath).also { _state.value = it }
    }

    private companion object {
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        const val PROGRESS_THROTTLE_MS = 120L
    }
}
