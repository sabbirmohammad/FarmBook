package com.farmbook.app.data.update

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.farmbook.app.BuildConfig
import com.farmbook.app.domain.formulas.AppUpdateEvaluator
import com.farmbook.app.domain.model.AppUpdateErrorReason
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

internal class HttpStatusException(val code: Int) : IOException("HTTP $code")
internal class UntrustedRedirectException : IOException("Untrusted redirect URL")

internal object GitHubUpdateNetworkClient {
    const val HTTP_NOT_FOUND = 404
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 6
    private const val HTTP_OK_MIN = 200
    private const val HTTP_OK_MAX = 299
    private const val HTTP_FORBIDDEN = 403
    private const val HTTP_TOO_MANY_REQUESTS = 429
    private const val HTTP_TOO_MANY_REDIRECTS = 310
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

    fun mapHttpError(code: Int): AppUpdateErrorReason = when (code) {
        HTTP_FORBIDDEN, HTTP_TOO_MANY_REQUESTS -> AppUpdateErrorReason.RATE_LIMITED
        else -> AppUpdateErrorReason.SERVER_UNREACHABLE
    }

    fun readStringFromGitHub(url: String, acceptHeader: String): String {
        val conn = openGitHubConnection(url, acceptHeader)
        return try {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun openGitHubConnection(startUrl: String, acceptHeader: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS) {
            val conn = connectSingleHop(currentUrl, acceptHeader)
            val code = conn.responseCode
            if (code in REDIRECT_CODES) {
                currentUrl = resolveRedirectLocation(conn, code, currentUrl)
            } else {
                if (code in HTTP_OK_MIN..HTTP_OK_MAX) return conn
                conn.disconnect()
                throw HttpStatusException(code)
            }
        }
        throw HttpStatusException(HTTP_TOO_MANY_REDIRECTS)
    }

    private fun connectSingleHop(url: String, acceptHeader: String): HttpURLConnection {
        if (!AppUpdateEvaluator.isTrustedGitHubHttpsUrl(url)) {
            throw UntrustedRedirectException()
        }
        return (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", acceptHeader)
            setRequestProperty("User-Agent", "FarmBook-Android/${BuildConfig.VERSION_NAME}")
        }
    }

    private fun resolveRedirectLocation(conn: HttpURLConnection, code: Int, currentUrl: String): String {
        val location = conn.getHeaderField("Location").orEmpty()
        conn.disconnect()
        if (location.isBlank()) throw HttpStatusException(code)
        return URI(currentUrl).resolve(location).toString()
    }

    fun hasActiveNetwork(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun isMeteredConnection(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        return cm.isActiveNetworkMetered
    }

    fun isValidAppArchive(context: Context, apkFile: File): Boolean {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }
        return pkgInfo?.packageName == context.packageName
    }

    fun cleanupOldApks(dir: File) {
        dir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".apk") || file.name.endsWith(".part"))) {
                file.delete()
            }
        }
    }
}
