package com.farmbook.app.data.backup

import com.farmbook.app.BuildConfig
import com.farmbook.app.domain.backup.BackupAccount
import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import com.farmbook.app.domain.backup.BackupProvider
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Abstraction for acquiring an OAuth2 access token with `https://www.googleapis.com/auth/drive.appdata`
 * scope via Credential Manager + AuthorizationClient (kept clean so tests and offline builds compile cleanly).
 */
interface GoogleDriveAuthGateway {
    fun hasOAuthClientConfig(): Boolean
    suspend fun getConnectedAccount(): BackupAccount?
    suspend fun requestSignIn(): Result<BackupAccount>
    suspend fun getAccessToken(): Result<String>
    suspend fun signOut()
}

@Singleton
class DefaultGoogleDriveAuthGateway @Inject constructor() : GoogleDriveAuthGateway {
    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedAccount: BackupAccount? = null

    override fun hasOAuthClientConfig(): Boolean =
        BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank() || BuildConfig.GOOGLE_ANDROID_CLIENT_ID.isNotBlank()

    override suspend fun getConnectedAccount(): BackupAccount? = cachedAccount

    override suspend fun requestSignIn(): Result<BackupAccount> {
        if (!hasOAuthClientConfig()) {
            return Result.failure(
                BackupException(
                    BackupFailureReason.DRIVE_OAUTH_NOT_CONFIGURED,
                    "Google Cloud OAuth client IDs are not set in local.properties"
                )
            )
        }
        return Result.failure(
            BackupException(
                BackupFailureReason.DRIVE_OAUTH_NOT_CONFIGURED,
                "Google Play Sign-In library requires owner approval & SHA-1 registration"
            )
        )
    }

    override suspend fun getAccessToken(): Result<String> {
        val tok = cachedToken
        return if (!tok.isNullOrBlank()) {
            Result.success(tok)
        } else {
            Result.failure(
                BackupException(
                    BackupFailureReason.DRIVE_OAUTH_NOT_CONFIGURED,
                    "No Google Drive OAuth token available"
                )
            )
        }
    }

    override suspend fun signOut() {
        cachedToken = null
        cachedAccount = null
    }
}

/**
 * Google Drive REST API v3 provider backed by `appDataFolder` with resumable uploads.
 */
@Singleton
class DriveAppDataBackupProvider @Inject constructor(private val authGateway: GoogleDriveAuthGateway) : BackupProvider {

    override suspend fun signIn(): Result<BackupAccount> = authGateway.requestSignIn()

    override suspend fun upload(file: File, onProgress: (Float) -> Unit): Result<BackupInfo> =
        withContext(Dispatchers.IO) {
            val token = authGateway.getAccessToken().getOrElse { return@withContext Result.failure(it) }
            try {
                onProgress(0.05f)
                val sessionUri = initiateResumableSession(token, file)
                val responseJson = uploadChunksResumable(token, sessionUri, file, onProgress)
                val info = parseDriveFileObject(responseJson)
                enforceRetention()
                Result.success(info)
            } catch (e: IOException) {
                Result.failure(mapIoError(e))
            } catch (e: BackupException) {
                Result.failure(e)
            }
        }

    override suspend fun list(): Result<List<BackupInfo>> = withContext(Dispatchers.IO) {
        val token = authGateway.getAccessToken().getOrElse { return@withContext Result.failure(it) }
        try {
            val endpoint = "https://www.googleapis.com/drive/v3/files" +
                "?spaces=appDataFolder&fields=files(id,name,size,createdTime,appProperties)" +
                "&orderBy=createdTime%20desc"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $token")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(mapHttpError(code))
            }
            val body = conn.inputStream.bufferedReader().readText()
            val arr = JSONObject(body).optJSONArray("files") ?: JSONArray()
            val items = (0 until arr.length()).map { idx -> parseDriveFileObject(arr.getJSONObject(idx)) }
            Result.success(items)
        } catch (e: IOException) {
            Result.failure(mapIoError(e))
        }
    }

    override suspend fun download(id: String, to: File, onProgress: (Float) -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            val token = authGateway.getAccessToken().getOrElse { return@withContext Result.failure(it) }
            try {
                val url = URL("https://www.googleapis.com/drive/v3/files/$id?alt=media")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(mapHttpError(conn.responseCode))
                }
                val total = conn.contentLengthLong.coerceAtLeast(1L)
                var copied = 0L
                to.parentFile?.mkdirs()
                conn.inputStream.use { input ->
                    to.outputStream().use { out ->
                        val buf = ByteArray(16_384)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            out.write(buf, 0, read)
                            copied += read
                            onProgress((copied.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                onProgress(1.0f)
                Result.success(Unit)
            } catch (e: IOException) {
                Result.failure(mapIoError(e))
            }
        }

    override suspend fun delete(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        val token = authGateway.getAccessToken().getOrElse { return@withContext Result.failure(it) }
        try {
            val conn = (
                URL(
                    "https://www.googleapis.com/drive/v3/files/$id"
                ).openConnection() as HttpURLConnection
                ).apply {
                requestMethod = "DELETE"
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (conn.responseCode in 200..299 || conn.responseCode == 204) {
                Result.success(Unit)
            } else {
                Result.failure(mapHttpError(conn.responseCode))
            }
        } catch (e: IOException) {
            Result.failure(mapIoError(e))
        }
    }

    override suspend fun signOut() {
        authGateway.signOut()
    }

    private fun initiateResumableSession(token: String, file: File): String {
        val meta = JSONObject().apply {
            put("name", file.name)
            put("parents", JSONArray().put("appDataFolder"))
        }
        val url = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Upload-Content-Type", "application/octet-stream")
            setRequestProperty("X-Upload-Content-Length", file.length().toString())
        }
        conn.outputStream.use { it.write(meta.toString().toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode !in 200..299) throw mapHttpError(conn.responseCode)
        return conn.getHeaderField("Location")
            ?: throw BackupException(BackupFailureReason.UNKNOWN, "Missing Drive upload session URL")
    }

    private fun uploadChunksResumable(
        token: String,
        sessionUri: String,
        file: File,
        onProgress: (Float) -> Unit
    ): JSONObject {
        val conn = (URL(sessionUri).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            doOutput = true
            setFixedLengthStreamingMode(file.length())
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        streamFileToConnection(file, conn, onProgress)
        if (conn.responseCode !in 200..299) throw mapHttpError(conn.responseCode)
        onProgress(1.0f)
        return JSONObject(conn.inputStream.bufferedReader().readText())
    }

    private fun streamFileToConnection(file: File, conn: HttpURLConnection, onProgress: (Float) -> Unit) {
        val total = file.length().coerceAtLeast(1L)
        var sent = 0L
        file.inputStream().use { input ->
            conn.outputStream.use { out ->
                copyWithProgress(input, out, total, onProgress) { bytes -> sent = bytes }
            }
        }
    }

    private fun copyWithProgress(
        input: java.io.InputStream,
        out: java.io.OutputStream,
        total: Long,
        onProgress: (Float) -> Unit,
        onSentUpdate: (Long) -> Unit
    ) {
        val buf = ByteArray(32_768)
        var sent = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            out.write(buf, 0, read)
            sent += read
            onSentUpdate(sent)
            onProgress((sent.toFloat() / total).coerceIn(0.05f, 0.98f))
        }
    }

    private suspend fun enforceRetention() {
        val current = list().getOrNull().orEmpty()
        BackupRetentionPolicy.backupsToDelete(current).forEach { old ->
            runCatching { delete(old.id) }
        }
    }

    private fun parseDriveFileObject(obj: JSONObject): BackupInfo {
        val createdIso = obj.optString("createdTime", "")
        val millis = runCatching { Instant.parse(createdIso).toEpochMilli() }.getOrElse { System.currentTimeMillis() }
        val props = obj.optJSONObject("appProperties")
        return BackupInfo(
            id = obj.optString("id"),
            name = obj.optString("name", "backup.farmbook"),
            createdAtMillis = millis,
            sizeBytes = obj.optLong("size", 0L),
            deviceName = props?.optString("deviceName") ?: "Android",
            farmCount = props?.optInt("farmCount", 0) ?: 0,
            recordCount = props?.optInt("recordCount", 0) ?: 0
        )
    }

    private fun mapHttpError(code: Int): BackupException = when (code) {
        403, 507 -> BackupException(BackupFailureReason.DRIVE_FULL, "Google Drive storage full ($code)")
        401 -> BackupException(BackupFailureReason.SIGN_IN_CANCELLED, "Google authorization expired")
        else -> BackupException(BackupFailureReason.UNKNOWN, "Drive server error ($code)")
    }

    private fun mapIoError(e: IOException): BackupException =
        BackupException(BackupFailureReason.NO_NETWORK, e.message ?: "Network error", e)
}
