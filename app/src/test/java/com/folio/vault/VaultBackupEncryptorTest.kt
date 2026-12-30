package com.folio.vault

import com.folio.vault.data.sync.VaultBackupEncryptor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class VaultBackupEncryptorTest {

    @Test
    fun encryptDecrypt_roundTripsPayloadAccurately() {
        val plaintext = "Top-secret Folio vault document: 1234567890!".toByteArray(Charsets.UTF_8)
        val passphrase = "strong-vault-passphrase".toCharArray()

        val encrypted = VaultBackupEncryptor.encrypt(plaintext, passphrase)
        assertTrue(encrypted.size > plaintext.size)
        assertFalse(String(encrypted, Charsets.ISO_8859_1).contains("Top-secret Folio"))
        assertEquals("FOLIOE2E", String(encrypted, 0, 8, Charsets.US_ASCII))

        val decrypted = VaultBackupEncryptor.decrypt(encrypted, passphrase)
        assertArrayEquals(plaintext, decrypted)
    }

    @Test
    fun encrypt_usesUniqueSaltAndIvPerRun() {
        val plaintext = "Identical content".toByteArray(Charsets.UTF_8)
        val passphrase = "same-passphrase".toCharArray()

        val enc1 = VaultBackupEncryptor.encrypt(plaintext, passphrase)
        val enc2 = VaultBackupEncryptor.encrypt(plaintext, passphrase)
        assertFalse(enc1.contentEquals(enc2))
    }

    @Test
    fun decrypt_rejectsWrongPassphraseAndTamperedCiphertext() {
        val plaintext = "Confidential contract".toByteArray(Charsets.UTF_8)
        val encrypted = VaultBackupEncryptor.encrypt(plaintext, "correct-horse".toCharArray())

        val wrongResult = runCatching {
            VaultBackupEncryptor.decrypt(encrypted, "wrong-battery".toCharArray())
        }
        assertTrue(wrongResult.isFailure)

        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0x01).toByte()
        val tamperedResult = runCatching {
            VaultBackupEncryptor.decrypt(tampered, "correct-horse".toCharArray())
        }
        assertTrue(tamperedResult.isFailure)
    }

    @Test
    fun streamEncryptDecrypt_handlesEmptyAndMultiChunkFiles() {
        val passphrase = "stream-pass".toCharArray()

        // Empty 0-byte file
        val emptyEnc = VaultBackupEncryptor.encrypt(ByteArray(0), passphrase)
        val emptyDec = VaultBackupEncryptor.decrypt(emptyEnc, passphrase)
        assertEquals(0, emptyDec.size)

        // Multi-chunk (~25 KB) binary payload
        val large = ByteArray(25 * 1024) { (it % 251).toByte() }
        val encOut = ByteArrayOutputStream()
        val written = VaultBackupEncryptor.encryptStream(ByteArrayInputStream(large), encOut, passphrase)
        assertEquals(large.size.toLong(), written)

        val decOut = ByteArrayOutputStream()
        val restored = VaultBackupEncryptor.decryptStream(
            ByteArrayInputStream(encOut.toByteArray()),
            decOut,
            passphrase
        )
        assertEquals(large.size.toLong(), restored)
        assertArrayEquals(large, decOut.toByteArray())
    }
}
