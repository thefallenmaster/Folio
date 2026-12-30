package com.folio.vault.data.sync

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedUploadTestReport(
    val fileCount: Int,
    val totalPlainBytes: Long,
    val totalEncryptedBytes: Long,
    val sampleCipherSha256: String,
    val roundTripVerified: Boolean,
    val wrongPassphraseRejected: Boolean,
    val durationMs: Long,
    val usedSamplePayload: Boolean
)

/**
 * Streaming AES-256-GCM envelope encryptor for Folio's end-to-end encrypted Google Drive backups.
 *
 * Envelope format:
 * - 8 bytes magic: "FOLIOE2E"
 * - 1 byte version: 0x01
 * - 16 bytes random PBKDF2 salt
 * - 12 bytes random GCM IV
 * - N bytes AES-256-GCM ciphertext + 16-byte authentication tag
 */
object VaultBackupEncryptor {
    private val MAGIC = "FOLIOE2E".toByteArray(Charsets.US_ASCII)
    private const val VERSION: Byte = 0x01
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val PBKDF2_ITERATIONS = 100_000
    private const val BUFFER_SIZE = 8192

    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: ByteArray, passphrase: CharArray): ByteArray {
        val output = ByteArrayOutputStream(plaintext.size + 64)
        encryptStream(ByteArrayInputStream(plaintext), output, passphrase)
        return output.toByteArray()
    }

    fun decrypt(envelope: ByteArray, passphrase: CharArray): ByteArray {
        val output = ByteArrayOutputStream(envelope.size)
        decryptStream(ByteArrayInputStream(envelope), output, passphrase)
        return output.toByteArray()
    }

    fun encryptStream(
        input: InputStream,
        output: OutputStream,
        passphrase: CharArray
    ): Long {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty." }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))

        output.write(MAGIC)
        output.write(byteArrayOf(VERSION))
        output.write(salt)
        output.write(iv)

        var plainBytesCopied = 0L
        val buffer = ByteArray(BUFFER_SIZE)
        CipherOutputStream(output, cipher).use { cipherOut ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                cipherOut.write(buffer, 0, read)
                plainBytesCopied += read
            }
            cipherOut.flush()
        }
        return plainBytesCopied
    }

    fun decryptStream(
        input: InputStream,
        output: OutputStream,
        passphrase: CharArray
    ): Long {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty." }

        val magic = readExact(input, MAGIC.size)
        if (!magic.contentEquals(MAGIC)) {
            throw IllegalArgumentException("Invalid Folio backup header.")
        }
        val version = input.read()
        if (version != VERSION.toInt()) {
            throw IllegalArgumentException("Unsupported backup envelope version: $version")
        }
        val salt = readExact(input, SALT_BYTES)
        val iv = readExact(input, IV_BYTES)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))

        // Read and authenticate completely via CipherInputStream (throws IOException wrapping AEADBadTagException on tamper/bad key)
        var totalPlain = 0L
        val buffer = ByteArray(BUFFER_SIZE)
        CipherInputStream(input, cipher).use { cipherIn ->
            while (true) {
                val read = cipherIn.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                totalPlain += read
            }
            output.flush()
        }
        return totalPlain
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(input: InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            md.update(buffer, 0, read)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val encoded = factory.generateSecret(spec).encoded
        return try {
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
            encoded.fill(0)
        }
    }

    private fun readExact(input: InputStream, count: Int): ByteArray {
        val result = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(result, offset, count - offset)
            if (read == -1) {
                throw IllegalArgumentException("Unexpected end of encrypted backup stream.")
            }
            offset += read
        }
        return result
    }
}
