package com.farmbook.app.domain.backup

import java.io.File

/**
 * Abstract cloud backup provider keeping Google Drive appDataFolder decoupled from UI and archive logic.
 */
interface BackupProvider {
    suspend fun signIn(): Result<BackupAccount>
    suspend fun upload(file: File, onProgress: (Float) -> Unit): Result<BackupInfo>
    suspend fun list(): Result<List<BackupInfo>>
    suspend fun download(id: String, to: File, onProgress: (Float) -> Unit): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
    suspend fun signOut()
}
