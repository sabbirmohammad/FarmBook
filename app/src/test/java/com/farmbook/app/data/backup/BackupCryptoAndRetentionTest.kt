package com.farmbook.app.data.backup

import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BackupCryptoAndRetentionTest {

    @Test
    fun `encryptFile and decryptFile roundtrip and reject wrong passphrase`() {
        val dir = Files.createTempDirectory("fb_crypto_test").toFile()
        try {
            val plain = File(dir, "plain.bin").apply { writeText("FarmBook test payload 12345") }
            val enc = File(dir, "out.farmbook")
            val dec = File(dir, "dec.bin")

            FarmbookCrypto.encryptFile(plain, enc, "secret-pass-99")
            assertTrue(FarmbookCrypto.isEncryptedEnvelope(enc))

            FarmbookCrypto.decryptFile(enc, dec, "secret-pass-99")
            assertEquals("FarmBook test payload 12345", dec.readText())

            val err = assertThrows(BackupException::class.java) {
                FarmbookCrypto.decryptFile(enc, File(dir, "bad.bin"), "wrong-pass")
            }
            assertEquals(BackupFailureReason.WRONG_PASSPHRASE, err.reason)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `retention keeps latest 7 daily and 4 weekly backups`() {
        val base = Instant.parse("2026-06-01T12:00:00Z")
        val backups = (0 until 45).map { daysAgo ->
            BackupInfo(
                id = "b_$daysAgo",
                name = "backup_$daysAgo.farmbook",
                createdAtMillis = base.minus(daysAgo.toLong(), ChronoUnit.DAYS).toEpochMilli(),
                sizeBytes = 1024L,
                deviceName = "Pixel"
            )
        }
        val toDelete = BackupRetentionPolicy.backupsToDelete(backups, dailyKeep = 7, weeklyKeep = 4)
        val keptCount = backups.size - toDelete.size
        // Newest 7 daily backups + older distinct weekly backups up to 4 weeks
        assertTrue(keptCount in 8..11)
        assertTrue(toDelete.none { it.id == "b_0" || it.id == "b_6" })
    }
}
