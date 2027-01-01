package com.farmbook.app.data.backup

import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic helpers for `.farmbook` AES-256-GCM passphrase protection, SHA-256 checksums,
 * salted PBKDF2 PIN hashing, plus 7-daily + 4-weekly backup retention calculation.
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
    private const val PIN_PBKDF2_ITERATIONS = 10_000
    private const val IO_BUFFER_BYTES = 8192

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(IO_BUFFER_BYTES)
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

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val derived = derivePinKey(pin, salt)
        return "v2:${salt.toHex()}:${derived.toHex()}"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        if (storedHash.startsWith("v2:")) return verifyV2Pin(pin, storedHash)
        val legacyExpected = sha256Hex("farmbook_pin_v1:$pin".toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(
            legacyExpected.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun verifyV2Pin(pin: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        val salt = if (parts.size == 3) hexToBytes(parts[1]) else null
        val expected = if (parts.size == 3) hexToBytes(parts[2]) else null
        return if (salt == null || expected == null) {
            false
        } else {
            MessageDigest.isEqual(derivePinKey(pin, salt), expected)
        }
    }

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
        outputFile.outputStream().use { rawOut ->
            rawOut.write(MAGIC_HEADER)
            rawOut.write(salt)
            rawOut.write(iv)
            CipherOutputStream(rawOut, cipher).use { cipherOut ->
                inputFile.inputStream().use { input ->
                    input.copyTo(cipherOut, IO_BUFFER_BYTES)
                }
            }
        }
    }

    fun decryptFile(inputFile: File, outputFile: File, passphrase: String) {
        validateEncryptedEnvelopeFile(inputFile)
        try {
            inputFile.inputStream().use { rawIn ->
                streamDecrypt(rawIn, outputFile, passphrase)
            }
        } catch (e: AEADBadTagException) {
            outputFile.delete()
            throw BackupException(BackupFailureReason.WRONG_PASSPHRASE, "Incorrect backup passphrase", e)
        } catch (e: IOException) {
            outputFile.delete()
            throw mapDecryptIoException(e)
        }
    }

    private fun streamDecrypt(rawIn: java.io.InputStream, outputFile: File, passphrase: String) {
        val header = ByteArray(MAGIC_HEADER.size)
        val salt = ByteArray(SALT_BYTES)
        val iv = ByteArray(IV_BYTES)
        if (readFully(rawIn, header) < MAGIC_HEADER.size ||
            readFully(rawIn, salt) < SALT_BYTES ||
            readFully(rawIn, iv) < IV_BYTES
        ) {
            throw BackupException(BackupFailureReason.DAMAGED_FILE, "Truncated encrypted backup header")
        }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        }
        CipherInputStream(rawIn, cipher).use { cipherIn ->
            outputFile.outputStream().use { out ->
                cipherIn.copyTo(out, IO_BUFFER_BYTES)
            }
        }
    }

    private fun mapDecryptIoException(e: IOException): Throwable {
        val hasBadTag = generateSequence<Throwable>(e) { it.cause }.any { it is AEADBadTagException }
        return if (hasBadTag) {
            BackupException(BackupFailureReason.WRONG_PASSPHRASE, "Incorrect backup passphrase", e)
        } else {
            e
        }
    }

    private fun validateEncryptedEnvelopeFile(file: File) {
        val minSize = (MAGIC_HEADER.size + SALT_BYTES + IV_BYTES + 16).toLong()
        if (!file.exists() || file.length() < minSize || !isEncryptedEnvelope(file)) {
            throw BackupException(BackupFailureReason.DAMAGED_FILE, "Invalid or truncated encrypted backup file")
        }
    }

    private fun readFully(input: java.io.InputStream, dest: ByteArray): Int {
        var total = 0
        while (total < dest.size) {
            val n = input.read(dest, total, dest.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(bytes, "AES")
    }

    private fun derivePinKey(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PIN_PBKDF2_ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return runCatching {
            ByteArray(hex.length / 2) { idx ->
                hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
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
