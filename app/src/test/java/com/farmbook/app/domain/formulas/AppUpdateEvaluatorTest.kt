package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.AppUpdateManifest
import com.farmbook.app.domain.model.GitHubReleaseAsset
import com.farmbook.app.domain.model.GitHubReleaseResponse
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppUpdateEvaluatorTest {

    @Test
    fun versionComparisonDetectsNewerVersionCodeAndSemverAcrossNetworks() {
        assertTrue(AppUpdateEvaluator.isUpdateAvailable(1, "0.1.0", 101, "0.1.1"))
        assertTrue(AppUpdateEvaluator.isUpdateAvailable(101, "0.1.1", 102, "0.1.2"))
        assertTrue(AppUpdateEvaluator.isUpdateAvailable(101, "0.1.1", 101, "0.1.2"))
        assertFalse(AppUpdateEvaluator.isUpdateAvailable(102, "0.1.2", 102, "0.1.2"))
        assertFalse(AppUpdateEvaluator.isUpdateAvailable(105, "0.1.5", 104, "0.1.9"))
        assertFalse(AppUpdateEvaluator.isUpdateAvailable(101, "0.1.1", 102, "0.1.2", minSdk = 35, deviceSdk = 26))
    }

    @Test
    fun urlTrustAllowsGitHubCdnsOnAnyNetworkAndRejectsDedicatedIpsAndHttp() {
        assertTrue(
            AppUpdateEvaluator.isTrustedGitHubHttpsUrl(
                "https://github.com/sabbirmohammad/FarmBook/releases/latest/download/version.json"
            )
        )
        assertTrue(
            AppUpdateEvaluator.isTrustedGitHubHttpsUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-123/FarmBook.apk"
            )
        )
        assertTrue(
            AppUpdateEvaluator.isTrustedGitHubHttpsUrl(
                "https://release-assets.githubusercontent.com/asset.apk"
            )
        )
        assertFalse(AppUpdateEvaluator.isTrustedGitHubHttpsUrl("http://github.com/sabbirmohammad/FarmBook"))
        assertFalse(AppUpdateEvaluator.isTrustedGitHubHttpsUrl("https://192.168.1.50/FarmBook.apk"))
        assertFalse(AppUpdateEvaluator.isTrustedGitHubHttpsUrl("https://10.0.2.2/version.json"))
        assertFalse(AppUpdateEvaluator.isTrustedGitHubHttpsUrl("https://evil.example.com/FarmBook.apk"))
    }

    @Test
    fun manifestAndReleaseFallbackConversionValidateAssetsCleanly() {
        val manifest = AppUpdateManifest(
            versionCode = 102,
            versionName = "0.1.2",
            tagName = "v0.1.2",
            apkUrl = "https://github.com/sabbirmohammad/FarmBook/releases/download/v0.1.2/FarmBook-v0.1.2.apk",
            sha256 = "abc123",
            sizeBytes = 5_200_000L,
            changelog = "Bangla PDF fix"
        )
        val info = AppUpdateEvaluator.toUpdateInfo(manifest)
        assertNotNull(info)
        assertEquals("v0.1.2", info?.tagName)
        assertEquals("abc123", info?.sha256)

        val badManifest = manifest.copy(apkUrl = "https://192.168.0.10/FarmBook.apk")
        assertNull(AppUpdateEvaluator.toUpdateInfo(badManifest))

        val releaseBase = "https://github.com/sabbirmohammad/FarmBook/releases/download/v0.1.3/"
        val release = GitHubReleaseResponse(
            tagName = "v0.1.3",
            body = "Auto update support",
            assets = listOf(
                GitHubReleaseAsset(
                    name = "version.json",
                    browserDownloadUrl = "${releaseBase}version.json",
                    size = 320L
                ),
                GitHubReleaseAsset(
                    name = "FarmBook-v0.1.3.apk",
                    browserDownloadUrl = "${releaseBase}FarmBook-v0.1.3.apk",
                    size = 5_400_000L
                )
            )
        )
        val fromRelease = AppUpdateEvaluator.toUpdateInfoFromRelease(release, fallbackVersionCode = 103)
        assertNotNull(fromRelease)
        assertEquals("0.1.3", fromRelease?.versionName)
        assertTrue(fromRelease?.apkUrl?.endsWith(".apk") == true)
    }
}
