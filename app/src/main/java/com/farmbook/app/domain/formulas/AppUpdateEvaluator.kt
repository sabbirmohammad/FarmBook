package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.AppUpdateInfo
import com.farmbook.app.domain.model.AppUpdateManifest
import com.farmbook.app.domain.model.GitHubReleaseAsset
import com.farmbook.app.domain.model.GitHubReleaseResponse
import java.net.URI
import java.util.Locale

/**
 * Pure version comparison, GitHub release asset selection, and URL trust validation helpers.
 */
object AppUpdateEvaluator {

    private val TRUSTED_GITHUB_HOSTS = setOf(
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "raw.githubusercontent.com",
        "codeload.github.com"
    )

    fun isUpdateAvailable(
        currentVersionCode: Int,
        currentVersionName: String,
        candidateCode: Int,
        candidateName: String,
        minSdk: Int = 26,
        deviceSdk: Int = 26
    ): Boolean {
        if (deviceSdk < minSdk) return false
        if (candidateCode > currentVersionCode) return true
        if (candidateCode < currentVersionCode) return false
        return compareVersionNames(candidateName, currentVersionName) > 0
    }

    fun compareVersionNames(remote: String, current: String): Int {
        val left = parseNumericSegments(remote)
        val right = parseNumericSegments(current)
        val maxLen = maxOf(left.size, right.size)
        for (i in 0 until maxLen) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return l.compareTo(r)
        }
        return 0
    }

    fun isTrustedGitHubHttpsUrl(url: String): Boolean {
        val uri = runCatching { URI(url.trim()) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT)?.trimEnd('.').orEmpty()
        return uri != null &&
            uri.scheme.equals("https", ignoreCase = true) &&
            host.isNotEmpty() &&
            !isNumericIpLiteral(host) &&
            (
                host in TRUSTED_GITHUB_HOSTS ||
                    host.endsWith(".github.com") ||
                    host.endsWith(".githubusercontent.com")
                )
    }

    fun selectApkAsset(assets: List<GitHubReleaseAsset>): GitHubReleaseAsset? = assets.firstOrNull { asset ->
        asset.name.endsWith(".apk", ignoreCase = true) &&
            isTrustedGitHubHttpsUrl(asset.browserDownloadUrl)
    }

    fun toUpdateInfo(manifest: AppUpdateManifest): AppUpdateInfo? {
        if (manifest.versionCode <= 0 || manifest.versionName.isBlank()) return null
        if (!isTrustedGitHubHttpsUrl(manifest.apkUrl)) return null
        return AppUpdateInfo(
            versionCode = manifest.versionCode,
            versionName = manifest.versionName.trim(),
            tagName = manifest.tagName.ifBlank { "v${manifest.versionName.trim()}" },
            apkUrl = manifest.apkUrl.trim(),
            sha256 = manifest.sha256?.trim()?.takeIf { it.isNotEmpty() },
            sizeBytes = manifest.sizeBytes?.takeIf { it > 0L },
            changelog = manifest.changelog.trim(),
            publishedAt = manifest.publishedAt
        )
    }

    fun toUpdateInfoFromRelease(release: GitHubReleaseResponse, fallbackVersionCode: Int): AppUpdateInfo? {
        val asset = selectApkAsset(release.assets) ?: return null
        val versionName = release.tagName.trim().removePrefix("v").removePrefix("V")
            .ifBlank { release.name.trim().ifBlank { "0.0.0" } }
        return AppUpdateInfo(
            versionCode = fallbackVersionCode,
            versionName = versionName,
            tagName = release.tagName.ifBlank { "v$versionName" },
            apkUrl = asset.browserDownloadUrl.trim(),
            sha256 = null,
            sizeBytes = asset.size.takeIf { it > 0L },
            changelog = release.body.trim(),
            publishedAt = release.publishedAt
        )
    }

    private fun parseNumericSegments(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isEmpty()) return listOf(0)
        return cleaned.split('.').map { seg -> parseNonNegativeAsciiInt(seg) }
    }

    private fun parseNonNegativeAsciiInt(raw: String): Int {
        var acc = 0
        for (ch in raw) {
            if (ch !in '0'..'9') break
            val digit = ch - '0'
            acc = if (acc > (Int.MAX_VALUE - digit) / 10) Int.MAX_VALUE else acc * 10 + digit
        }
        return acc
    }

    private fun isNumericIpLiteral(host: String): Boolean {
        if (host.contains(':')) return true
        val parts = host.split('.')
        if (parts.size != 4) return false
        return parts.all { part ->
            part.isNotEmpty() && part.all { it in '0'..'9' } && parseNonNegativeAsciiInt(part) <= 255
        }
    }
}
