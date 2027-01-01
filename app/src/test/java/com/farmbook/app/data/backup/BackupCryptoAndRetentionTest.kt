package com.farmbook.app.data.backup

import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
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
    fun `streaming encryption handles large payloads and rejects truncated ciphertext without leaving output`() {
        val dir = Files.createTempDirectory("fb_stream_test").toFile()
        try {
            val bytes = ByteArray(160 * 1024) { idx -> (idx * 31 % 251).toByte() }
            val plain = File(dir, "large.bin").apply { writeBytes(bytes) }
            val enc = File(dir, "large.farmbook")
            val dec = File(dir, "large_dec.bin")

            FarmbookCrypto.encryptFile(plain, enc, "large-secret")
            FarmbookCrypto.decryptFile(enc, dec, "large-secret")
            assertArrayEquals(bytes, dec.readBytes())

            val truncated = File(dir, "trunc.farmbook").apply {
                val full = enc.readBytes()
                writeBytes(full.copyOf((full.size / 2).coerceAtLeast(16)))
            }
            val partialOut = File(dir, "should_not_exist.bin")
            assertThrows(BackupException::class.java) {
                FarmbookCrypto.decryptFile(truncated, partialOut, "large-secret")
            }
            assertFalse(partialOut.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `pin hashing uses per-call salted PBKDF2 and verifies legacy v1 pins`() {
        val h1 = FarmbookCrypto.hashPin("2468")
        val h2 = FarmbookCrypto.hashPin("2468")
        assertTrue(h1.startsWith("v2:"))
        assertNotEquals(h1, h2)
        assertTrue(FarmbookCrypto.verifyPin("2468", h1))
        assertFalse(FarmbookCrypto.verifyPin("1357", h1))
        val legacyHash = FarmbookCrypto.sha256Hex("farmbook_pin_v1:2468".toByteArray(Charsets.UTF_8))
        assertTrue(FarmbookCrypto.verifyPin("2468", legacyHash))
        assertFalse(FarmbookCrypto.verifyPin("1357", legacyHash))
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
