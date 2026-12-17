package com.farmbook.app.domain.backup

import java.io.File
import kotlinx.serialization.Serializable

enum class BackupFailureReason {
    NO_NETWORK,
    DRIVE_FULL,
    SIGN_IN_CANCELLED,
    WRONG_PASSPHRASE,
    NEWER_SCHEMA_VERSION,
    DAMAGED_FILE,
    DRIVE_OAUTH_NOT_CONFIGURED,
    UNKNOWN
}

class BackupException(val reason: BackupFailureReason, override val message: String, cause: Throwable? = null) :
    Exception(message, cause)

data class BackupAccount(val email: String, val displayName: String? = null)

data class BackupInfo(
    val id: String,
    val name: String,
    val createdAtMillis: Long,
    val sizeBytes: Long,
    val deviceName: String,
    val farmCount: Int = 0,
    val recordCount: Int = 0
)

@Serializable
data class BackupSettingsSnapshot(
    val displayCurrency: String = "BDT",
    val usdToBdtRate: Double? = null,
    val usdRateUpdatedAtMillis: Long? = null,
    val languageTag: String = "system",
    val digitStyle: String = "AUTO",
    val weightUnit: String = "KG",
    val lengthUnit: String = "CM",
    val areaUnit: String = "DECIMAL",
    val temperatureUnit: String = "CELSIUS",
    val eggUnit: String = "PIECE",
    val feedUnit: String = "KG",
    val maundKg: Double = 40.0,
    val bighaDecimals: Double = 33.0,
    val eggTrayCount: Int = 30,
    val feedBagKg: Double = 50.0
)

@Serializable
data class BackupManifest(
    val formatVersion: Int = 1,
    val appVersion: String,
    val schemaVersion: Int,
    val createdAtMillis: Long,
    val deviceName: String,
    val encrypted: Boolean,
    val dbSha256: String,
    val farmCount: Int,
    val projectCount: Int,
    val recordCount: Int,
    val tableCounts: Map<String, Int> = emptyMap(),
    val mediaHashes: Map<String, String> = emptyMap(),
    val settings: BackupSettingsSnapshot? = null
)

data class RestorePreview(val manifest: BackupManifest, val dbFile: File, val mediaDir: File)
