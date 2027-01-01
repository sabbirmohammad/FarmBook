package com.farmbook.app.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.graphics.scale
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.farmbook.app.BuildConfig
import com.farmbook.app.core.common.format.DigitStylePreference
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupManifest
import com.farmbook.app.domain.backup.BackupSettingsSnapshot
import com.farmbook.app.domain.backup.RestorePreview
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.security.GeneralSecurityException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Singleton
class FarmbookArchiveManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: FarmBookDatabase,
    private val preferencesRepository: UserPreferencesRepository?
) {
    constructor(context: Context, database: FarmBookDatabase) : this(context, database, null)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun estimateBackupSizeBytes(includePhotos: Boolean): Long = withContext(Dispatchers.IO) {
        val dbBytes = context.getDatabasePath(FarmBookDatabase.DB_NAME).length()
        val mediaBytes = if (includePhotos) {
            mediaDirectory().walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else {
            0L
        }
        (dbBytes + mediaBytes / 2L).coerceAtLeast(4096L)
    }

    suspend fun exportArchive(
        outputFile: File,
        includePhotos: Boolean,
        passphrase: String?,
        onProgress: (Float) -> Unit = {}
    ): Result<BackupManifest> = withContext(Dispatchers.IO) {
        val workDir = Files.createTempDirectory("fb_export_").toFile()
        try {
            onProgress(0.1f)
            checkpointWal()
            val dbSource = context.getDatabasePath(FarmBookDatabase.DB_NAME)
            val snapshotDb = File(workDir, FarmBookDatabase.DB_NAME)
            dbSource.copyTo(snapshotDb, overwrite = true)

            onProgress(0.3f)
            val counts = readTableCounts(snapshotDb)
            val sha256 = FarmbookCrypto.sha256Hex(snapshotDb)
            val stagedMedia = mutableMapOf<String, File>()
            val mediaHashes = mutableMapOf<String, String>()
            if (includePhotos) {
                stageCompressedMedia(workDir, stagedMedia, mediaHashes)
            }

            onProgress(0.6f)
            val settingsSnapshot = readCurrentSettingsSnapshot()
            val manifest = BackupManifest(
                appVersion = BuildConfig.VERSION_NAME,
                schemaVersion = FarmBookDatabase.SCHEMA_VERSION,
                createdAtMillis = System.currentTimeMillis(),
                deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                encrypted = !passphrase.isNullOrBlank(),
                dbSha256 = sha256,
                farmCount = counts["farms"] ?: 0,
                projectCount = counts["projects"] ?: 0,
                recordCount = counts.values.sum(),
                tableCounts = counts,
                mediaHashes = mediaHashes,
                settings = settingsSnapshot
            )
            val rawZip = File(workDir, "raw.zip")
            writeZipArchive(rawZip, manifest, snapshotDb, stagedMedia)

            onProgress(0.85f)
            outputFile.parentFile?.mkdirs()
            if (!passphrase.isNullOrBlank()) {
                FarmbookCrypto.encryptFile(rawZip, outputFile, passphrase)
            } else {
                rawZip.copyTo(outputFile, overwrite = true)
            }
            onProgress(1.0f)
            Result.success(manifest)
        } catch (e: BackupException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(BackupException(BackupFailureReason.UNKNOWN, e.message ?: "Backup failed", e))
        } catch (e: GeneralSecurityException) {
            Result.failure(BackupException(BackupFailureReason.UNKNOWN, e.message ?: "Backup failed", e))
        } catch (e: SQLiteException) {
            Result.failure(BackupException(BackupFailureReason.UNKNOWN, e.message ?: "Backup failed", e))
        } finally {
            workDir.deleteRecursively()
        }
    }

    suspend fun inspectArchive(archiveFile: File, passphrase: String?): Result<RestorePreview> =
        withContext(Dispatchers.IO) {
            val workDir = Files.createTempDirectory("fb_inspect_").toFile()
            try {
                val preview = extractAndValidate(archiveFile, passphrase, workDir)
                Result.success(preview)
            } catch (e: BackupException) {
                workDir.deleteRecursively()
                Result.failure(e)
            } catch (e: IOException) {
                workDir.deleteRecursively()
                Result.failure(BackupException(BackupFailureReason.DAMAGED_FILE, e.message ?: "Corrupted backup", e))
            } catch (e: SerializationException) {
                workDir.deleteRecursively()
                Result.failure(BackupException(BackupFailureReason.DAMAGED_FILE, e.message ?: "Invalid manifest", e))
            } catch (e: SQLiteException) {
                workDir.deleteRecursively()
                Result.failure(BackupException(BackupFailureReason.DAMAGED_FILE, e.message ?: "Corrupted DB", e))
            }
        }

    suspend fun restoreFromArchive(archiveFile: File, passphrase: String?): Result<BackupManifest> =
        withContext(Dispatchers.IO) {
            val workDir = Files.createTempDirectory("fb_restore_").toFile()
            val rollbackFile = File(context.cacheDir, "farmbook.db.rollback")
            var swappedDb = false
            try {
                val preview = extractAndValidate(archiveFile, passphrase, workDir)
                checkpointWal()
                context.getDatabasePath(FarmBookDatabase.DB_NAME).copyTo(rollbackFile, overwrite = true)
                swappedDb = true
                swapTablesAtomically(preview.dbFile)
                copyRestoredMedia(preview.mediaDir)
                applyRestoredSettingsSnapshot(preview.manifest.settings)
                database.invalidationTracker.refreshVersionsAsync()
                Result.success(preview.manifest)
            } catch (e: BackupException) {
                if (swappedDb) restoreRollback(rollbackFile)
                Result.failure(e)
            } catch (e: IOException) {
                if (swappedDb) restoreRollback(rollbackFile)
                Result.failure(BackupException(BackupFailureReason.DAMAGED_FILE, e.message ?: "Restore failed", e))
            } catch (e: SerializationException) {
                if (swappedDb) restoreRollback(rollbackFile)
                Result.failure(BackupException(BackupFailureReason.DAMAGED_FILE, e.message ?: "Invalid manifest", e))
            } catch (e: SQLiteException) {
                if (swappedDb) restoreRollback(rollbackFile)
                Result.failure(BackupException(BackupFailureReason.DAMAGED_FILE, e.message ?: "Restore DB error", e))
            } finally {
                rollbackFile.delete()
                workDir.deleteRecursively()
            }
        }

    private fun extractAndValidate(archiveFile: File, passphrase: String?, workDir: File): RestorePreview {
        val zipFile = decryptIfNeeded(archiveFile, passphrase, workDir)
        val extractDir = File(workDir, "unzipped").apply { mkdirs() }
        unzipSafely(zipFile, extractDir)

        val manifestFile = File(extractDir, "manifest.json")
        val dbFile = File(extractDir, FarmBookDatabase.DB_NAME)
        if (!manifestFile.exists() || !dbFile.exists()) {
            throw BackupException(BackupFailureReason.DAMAGED_FILE, "Missing manifest or database in archive")
        }
        val manifest = verifyManifestAndSchema(manifestFile, dbFile)
        val mediaDir = File(extractDir, "media")
        verifyMediaHashes(manifest, mediaDir)
        validateAndMigrateTempDb(dbFile)
        return RestorePreview(manifest = manifest, dbFile = dbFile, mediaDir = mediaDir)
    }

    private fun verifyMediaHashes(manifest: BackupManifest, mediaDir: File) {
        manifest.mediaHashes.forEach { (relPath, expectedSha) ->
            val mediaFile = File(mediaDir, relPath)
            if (!mediaFile.exists() || !FarmbookCrypto.sha256Hex(mediaFile).equals(expectedSha, ignoreCase = true)) {
                throw BackupException(BackupFailureReason.DAMAGED_FILE, "Media checksum mismatch for $relPath")
            }
        }
    }

    private fun restoreRollback(rollbackFile: File) {
        if (!rollbackFile.exists()) return
        runCatching {
            checkpointWal()
            swapTablesAtomically(rollbackFile)
            database.invalidationTracker.refreshVersionsAsync()
        }
    }

    private fun decryptIfNeeded(archiveFile: File, passphrase: String?, workDir: File): File {
        if (!FarmbookCrypto.isEncryptedEnvelope(archiveFile)) return archiveFile
        if (passphrase.isNullOrBlank()) {
            throw BackupException(BackupFailureReason.WRONG_PASSPHRASE, "Passphrase required")
        }
        return File(workDir, "decrypted.zip").also { dec ->
            FarmbookCrypto.decryptFile(archiveFile, dec, passphrase)
        }
    }

    private fun verifyManifestAndSchema(manifestFile: File, dbFile: File): BackupManifest {
        val manifest = json.decodeFromString<BackupManifest>(manifestFile.readText())
        val actualHash = FarmbookCrypto.sha256Hex(dbFile)
        if (!actualHash.equals(manifest.dbSha256, ignoreCase = true)) {
            throw BackupException(BackupFailureReason.DAMAGED_FILE, "Database checksum mismatch")
        }
        if (manifest.schemaVersion > FarmBookDatabase.SCHEMA_VERSION) {
            throw BackupException(
                BackupFailureReason.NEWER_SCHEMA_VERSION,
                "Update FarmBook to restore this backup."
            )
        }
        return manifest
    }

    private fun validateAndMigrateTempDb(tempDb: File) {
        SQLiteDatabase.openDatabase(tempDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { sq ->
            sq.rawQuery("PRAGMA integrity_check", null).use { c ->
                val result = if (c.moveToFirst()) c.getString(0) else ""
                if (!result.equals("ok", ignoreCase = true)) {
                    throw BackupException(BackupFailureReason.DAMAGED_FILE, "SQLite integrity check failed")
                }
            }
        }
        val cfg = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(tempDb.absolutePath)
            .callback(
                object : SupportSQLiteOpenHelper.Callback(FarmBookDatabase.SCHEMA_VERSION) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        if (oldVersion < 2 && newVersion >= 2) DatabaseMigrations.MIGRATION_1_2.migrate(db)
                        if (oldVersion < 3 && newVersion >= 3) DatabaseMigrations.MIGRATION_2_3.migrate(db)
                        if (oldVersion < 4 && newVersion >= 4) DatabaseMigrations.MIGRATION_3_4.migrate(db)
                        if (oldVersion < 5 && newVersion >= 5) DatabaseMigrations.MIGRATION_4_5.migrate(db)
                        if (oldVersion < 6 && newVersion >= 6) DatabaseMigrations.MIGRATION_5_6.migrate(db)
                        if (oldVersion < 7 && newVersion >= 7) DatabaseMigrations.MIGRATION_6_7.migrate(db)
                    }
                }
            )
            .build()
        FrameworkSQLiteOpenHelperFactory().create(cfg).use { helper ->
            helper.writableDatabase.query("SELECT count(*) FROM farms").use { it.moveToFirst() }
        }
    }

    private fun swapTablesAtomically(tempDb: File) {
        val db = database.openHelper.writableDatabase
        db.execSQL("PRAGMA foreign_keys = OFF")
        db.execSQL("ATTACH DATABASE '${tempDb.absolutePath.replace("'", "''")}' AS restore_src")
        try {
            val mainTables = queryUserTables(db, "main")
            val srcTables = queryUserTables(db, "restore_src").toSet()
            val commonTables = mainTables.filter { it in srcTables }

            db.beginTransaction()
            try {
                copyCommonTableRows(db, commonTables)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            runCatching { db.execSQL("DETACH DATABASE restore_src") }
            runCatching { db.execSQL("PRAGMA foreign_keys = ON") }
        }
    }

    private fun copyCommonTableRows(db: SupportSQLiteDatabase, commonTables: List<String>) {
        commonTables.forEach { table -> db.execSQL("DELETE FROM main.`$table`") }
        commonTables.forEach { table ->
            val cols = commonColumns(db, table)
            if (cols.isNotEmpty()) {
                val colSql = cols.joinToString(", ") { "`$it`" }
                db.execSQL("INSERT INTO main.`$table` ($colSql) SELECT $colSql FROM restore_src.`$table`")
            }
        }
    }

    private fun queryUserTables(db: SupportSQLiteDatabase, schema: String): List<String> {
        val ignored = setOf("android_metadata", "room_master_table")
        val tables = mutableListOf<String>()
        db.query("SELECT name FROM $schema.sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(0)
                    if (name !in ignored) tables.add(name)
                }
            }
        return tables
    }

    private fun commonColumns(db: SupportSQLiteDatabase, table: String): List<String> {
        val mainCols = mutableSetOf<String>()
        val srcCols = mutableSetOf<String>()
        db.query("PRAGMA main.table_info(`$table`)").use { c ->
            while (c.moveToNext()) mainCols.add(c.getString(1))
        }
        db.query("PRAGMA restore_src.table_info(`$table`)").use { c ->
            while (c.moveToNext()) srcCols.add(c.getString(1))
        }
        return mainCols.filter { it in srcCols }
    }

    private fun checkpointWal() {
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { c ->
            c.moveToFirst()
        }
    }

    private suspend fun readCurrentSettingsSnapshot(): BackupSettingsSnapshot? {
        val prefs = preferencesRepository?.preferences?.firstOrNull() ?: return null
        return BackupSettingsSnapshot(
            displayCurrency = prefs.displayCurrency.code,
            usdToBdtRate = prefs.usdToBdtRate,
            usdRateUpdatedAtMillis = prefs.usdRateUpdatedAtMillis,
            languageTag = prefs.languageTag,
            digitStyle = prefs.digitStyle.name,
            weightUnit = prefs.weightUnit.name,
            lengthUnit = prefs.lengthUnit.name,
            areaUnit = prefs.areaUnit.name,
            temperatureUnit = prefs.temperatureUnit.name,
            eggUnit = prefs.eggUnit.name,
            feedUnit = prefs.feedUnit.name,
            maundKg = prefs.maundKg,
            bighaDecimals = prefs.bighaDecimals,
            eggTrayCount = prefs.eggTrayCount,
            feedBagKg = prefs.feedBagKg
        )
    }

    private suspend fun applyRestoredSettingsSnapshot(snapshot: BackupSettingsSnapshot?) {
        val repo = preferencesRepository ?: return
        if (snapshot == null) return
        repo.setLanguageTag(snapshot.languageTag)
        val digitStyle = runCatching { DigitStylePreference.valueOf(snapshot.digitStyle) }
            .getOrDefault(DigitStylePreference.AUTO)
        repo.setDigitStyle(digitStyle)
        val currency = DisplayCurrency.fromCode(snapshot.displayCurrency)
        repo.setDisplayCurrencyAndRate(currency, snapshot.usdToBdtRate, snapshot.usdRateUpdatedAtMillis)
        repo.setUnitsAndCurrency(
            currencyCode = currency.code,
            weightUnit = runCatching { WeightUnit.valueOf(snapshot.weightUnit) }.getOrDefault(WeightUnit.KG),
            areaUnit = runCatching { AreaUnit.valueOf(snapshot.areaUnit) }.getOrDefault(AreaUnit.DECIMAL),
            lengthUnit = runCatching { LengthUnit.valueOf(snapshot.lengthUnit) }.getOrDefault(LengthUnit.CM),
            temperatureUnit = runCatching {
                TemperatureUnit.valueOf(snapshot.temperatureUnit)
            }.getOrDefault(TemperatureUnit.CELSIUS)
        )
        repo.setLocalConversionSettings(
            eggUnit = runCatching { EggUnit.valueOf(snapshot.eggUnit) }.getOrDefault(EggUnit.PIECE),
            feedUnit = runCatching { FeedUnit.valueOf(snapshot.feedUnit) }.getOrDefault(FeedUnit.KG),
            maundKg = snapshot.maundKg,
            bighaDecimals = snapshot.bighaDecimals,
            eggTrayCount = snapshot.eggTrayCount,
            feedBagKg = snapshot.feedBagKg
        )
    }

    private fun readTableCounts(dbFile: File): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            val tables = mutableListOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'", null)
                .use { c -> while (c.moveToNext()) tables.add(c.getString(0)) }
            tables.filter { it != "android_metadata" && it != "room_master_table" }.forEach { tbl ->
                counts[tbl] = querySingleTableCount(db, tbl)
            }
        }
        return counts
    }

    private fun querySingleTableCount(db: SQLiteDatabase, table: String): Int =
        db.rawQuery("SELECT count(*) FROM `$table`", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    private fun mediaDirectory(): File = File(context.filesDir, "media").apply { mkdirs() }

    private fun stageCompressedMedia(
        workDir: File,
        stagedFiles: MutableMap<String, File>,
        mediaHashes: MutableMap<String, String>
    ) {
        val seenHashes = mutableSetOf<String>()
        val stageDir = File(workDir, "media_stage").apply { mkdirs() }
        mediaDirectory().walkTopDown().filter { it.isFile }.forEach { file ->
            val outFile = File(stageDir, file.name)
            compressImageIfNeeded(file, outFile)
            val hash = FarmbookCrypto.sha256Hex(outFile)
            if (seenHashes.add(hash)) {
                stagedFiles[file.name] = outFile
                mediaHashes[file.name] = hash
            }
        }
    }

    private fun compressImageIfNeeded(src: File, dst: File) {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(src.absolutePath, opts)
        val maxDim = maxOf(opts.outWidth, opts.outHeight)
        if (maxDim <= 0) {
            src.copyTo(dst, overwrite = true)
            return
        }
        var sample = 1
        while (maxDim / sample > MAX_IMAGE_EDGE_PX) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeFile(src.absolutePath, decodeOpts)
        if (bmp == null) {
            src.copyTo(dst, overwrite = true)
            return
        }
        try {
            val scale = (MAX_IMAGE_EDGE_PX.toFloat() / maxOf(bmp.width, bmp.height)).coerceAtMost(1f)
            val finalBmp = if (scale < 1f) {
                bmp.scale((bmp.width * scale).toInt(), (bmp.height * scale).toInt())
            } else {
                bmp
            }
            FileOutputStream(dst).use { out -> finalBmp.compress(Bitmap.CompressFormat.JPEG, 85, out) }
            if (finalBmp !== bmp) finalBmp.recycle()
        } finally {
            bmp.recycle()
        }
    }

    private fun copyRestoredMedia(restoredMediaDir: File) {
        if (!restoredMediaDir.exists()) return
        val dest = mediaDirectory()
        restoredMediaDir.walkTopDown().filter { it.isFile }.forEach { src ->
            src.copyTo(File(dest, src.name), overwrite = true)
        }
    }

    private fun writeZipArchive(
        zipOutFile: File,
        manifest: BackupManifest,
        dbFile: File,
        mediaFiles: Map<String, File>
    ) {
        ZipOutputStream(FileOutputStream(zipOutFile)).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(json.encodeToString(BackupManifest.serializer(), manifest).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry(FarmBookDatabase.DB_NAME))
            dbFile.inputStream().use { it.copyTo(zos) }
            zos.closeEntry()

            mediaFiles.forEach { (name, file) ->
                zos.putNextEntry(ZipEntry("media/$name"))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

    private companion object {
        const val MAX_IMAGE_EDGE_PX = 1600
    }
}

private fun unzipSafely(zipFile: File, targetDir: File) {
    val canonicalRoot = targetDir.canonicalPath
    ZipInputStream(zipFile.inputStream()).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            extractSingleZipEntry(zis, entry, targetDir, canonicalRoot)
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
}

private fun extractSingleZipEntry(zis: ZipInputStream, entry: ZipEntry, targetDir: File, canonicalRoot: String) {
    val out = File(targetDir, entry.name)
    if (!out.canonicalPath.startsWith(canonicalRoot)) {
        throw BackupException(BackupFailureReason.DAMAGED_FILE, "Invalid archive path")
    }
    if (entry.isDirectory) {
        out.mkdirs()
        return
    }
    out.parentFile?.mkdirs()
    FileOutputStream(out).use { fos -> zis.copyTo(fos) }
}
