package com.farmbook.app.data.backup

import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic helpers for `.farmbook` AES-256-GCM passphrase protection, SHA-256 checksums,
 * and PIN hashing, plus 7-daily + 4-weekly backup retention calculation.
 */
object FarmbookCrypto {
    private val MAGIC_HEADER =
        byteArrayOf(
            'F'.code.toByte(),
            'B'.code.toByte(),
            'E'.code.toByte(),
            'N'.code.toByte(),
            'C'.code.toByte(),
            '1'.code.toByte()
        )
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val PBKDF2_ITERATIONS = 65_536

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun hashPin(pin: String): String = sha256Hex("farmbook_pin_v1:$pin".toByteArray(Charsets.UTF_8))

    fun isEncryptedEnvelope(file: File): Boolean {
        if (!file.exists() || file.length() < MAGIC_HEADER.size) return false
        val header = ByteArray(MAGIC_HEADER.size)
        file.inputStream().use { it.read(header) }
        return header.contentEquals(MAGIC_HEADER)
    }

    fun encryptFile(inputFile: File, outputFile: File, passphrase: String) {
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(rng::nextBytes)
        val iv = ByteArray(IV_BYTES).also(rng::nextBytes)
        val key = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        }
        val plaintext = inputFile.readBytes()
        val ciphertext = cipher.doFinal(plaintext)

        outputFile.outputStream().use { out ->
            out.write(MAGIC_HEADER)
            out.write(salt)
            out.write(iv)
            out.write(ciphertext)
        }
    }

    fun decryptFile(inputFile: File, outputFile: File, passphrase: String) {
        val allBytes = inputFile.readBytes()
        validateEncryptedEnvelope(allBytes)
        val saltEnd = MAGIC_HEADER.size + SALT_BYTES
        val ivEnd = saltEnd + IV_BYTES
        val salt = allBytes.copyOfRange(MAGIC_HEADER.size, saltEnd)
        val iv = allBytes.copyOfRange(saltEnd, ivEnd)
        val ciphertext = allBytes.copyOfRange(ivEnd, allBytes.size)
        val key = deriveAesKey(passphrase, salt)

        val plaintext = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            }
            cipher.doFinal(ciphertext)
        } catch (e: AEADBadTagException) {
            throw BackupException(BackupFailureReason.WRONG_PASSPHRASE, "Incorrect backup passphrase", e)
        }
        outputFile.writeBytes(plaintext)
    }

    private fun validateEncryptedEnvelope(allBytes: ByteArray) {
        val minSize = MAGIC_HEADER.size + SALT_BYTES + IV_BYTES + 16
        val validHeader = allBytes.size >= minSize &&
            allBytes.copyOfRange(0, MAGIC_HEADER.size).contentEquals(MAGIC_HEADER)
        if (!validHeader) {
            throw BackupException(BackupFailureReason.DAMAGED_FILE, "Invalid or truncated encrypted backup file")
        }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}

object BackupRetentionPolicy {
    /**
     * Retains the latest [dailyKeep] backups grouped by UTC day plus the latest [weeklyKeep] grouped by week,
     * returning older [BackupInfo] entries that can be pruned safely.
     */
    fun backupsToDelete(backups: List<BackupInfo>, dailyKeep: Int = 7, weeklyKeep: Int = 4): List<BackupInfo> {
        if (backups.size <= dailyKeep) return emptyList()
        val sortedDesc = backups.sortedByDescending { it.createdAtMillis }
        val keptIds = mutableSetOf<String>()
        val weekFields = WeekFields.ISO

        sortedDesc.groupBy { info ->
            Instant.ofEpochMilli(info.createdAtMillis).atOffset(ZoneOffset.UTC).toLocalDate()
        }.values.take(dailyKeep).forEach { dayGroup ->
            keptIds.add(dayGroup.first().id)
        }

        sortedDesc.groupBy { info ->
            val date = Instant.ofEpochMilli(info.createdAtMillis).atOffset(ZoneOffset.UTC).toLocalDate()
            date.get(weekFields.weekBasedYear()) to date.get(weekFields.weekOfWeekBasedYear())
        }.values.take(weeklyKeep).forEach { weekGroup ->
            keptIds.add(weekGroup.first().id)
        }

        return sortedDesc.filterNot { it.id in keptIds }
    }
}
