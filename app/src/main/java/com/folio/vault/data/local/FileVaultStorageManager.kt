package com.folio.vault.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext

data class StoredFileResult(
    val storageKey: String,
    val sizeBytes: Long
)

data class ImportedSourceMetadata(
    val displayName: String,
    val mimeType: String,
    val reportedSize: Long?
)

class FileVaultStorageManager internal constructor(
    private val context: Context?,
    private val vaultDir: File,
    private val shareCacheDir: File
) {
    constructor(context: Context) : this(
        context = context,
        vaultDir = File(context.filesDir, VAULT_DIR_NAME).apply { mkdirs() },
        shareCacheDir = File(context.cacheDir, SHARE_DIR_NAME).apply { mkdirs() }
    )

    init {
        vaultDir.mkdirs()
        shareCacheDir.mkdirs()
    }

    /**
     * Streams a source [Uri] into an opaque `vault_<uuid>.bin` file inside private app storage
     * using an 8192-byte buffer, writing to a temp file first and atomically renaming on success.
     */
    suspend fun importFromUri(
        uri: Uri,
        onBytesCopied: (Long) -> Unit = {}
    ): StoredFileResult = withContext(Dispatchers.IO) {
        vaultDir.mkdirs()
        val tempFile = File(vaultDir, "tmp_${UUID.randomUUID()}.part")
        val storageKey = "vault_${UUID.randomUUID()}.bin"
        val targetFile = File(vaultDir, storageKey)

        try {
            var totalBytes = 0L
            val resolver = requireNotNull(context?.contentResolver) {
                "Android Context is required to import SAF URIs."
            }
            resolver.openInputStream(uri)?.use { rawInput ->
                BufferedInputStream(rawInput, BUFFER_SIZE).use { input ->
                    BufferedOutputStream(FileOutputStream(tempFile), BUFFER_SIZE).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            totalBytes += read
                            onBytesCopied(totalBytes)
                        }
                        output.flush()
                    }
                }
            } ?: throw IOException("Unable to open selected document stream.")

            moveAtomically(tempFile, targetFile)
            StoredFileResult(storageKey = storageKey, sizeBytes = totalBytes)
        } catch (t: Throwable) {
            tempFile.delete()
            if (targetFile.exists()) targetFile.delete()
            throw t
        }
    }

    /**
     * Writes UTF-8 text content directly into a new opaque vault file (used for Quick Notes).
     */
    suspend fun writeTextFile(content: String): StoredFileResult = withContext(Dispatchers.IO) {
        vaultDir.mkdirs()
        val tempFile = File(vaultDir, "tmp_${UUID.randomUUID()}.part")
        val storageKey = "vault_${UUID.randomUUID()}.bin"
        val targetFile = File(vaultDir, storageKey)

        try {
            val bytes = content.toByteArray(Charsets.UTF_8)
            BufferedOutputStream(FileOutputStream(tempFile), BUFFER_SIZE).use { output ->
                output.write(bytes)
                output.flush()
            }
            moveAtomically(tempFile, targetFile)
            StoredFileResult(storageKey = storageKey, sizeBytes = bytes.size.toLong())
        } catch (t: Throwable) {
            tempFile.delete()
            if (targetFile.exists()) targetFile.delete()
            throw t
        }
    }

    /**
     * Duplicates an existing vault file under a fresh opaque UUID key (used for Copy).
     */
    suspend fun duplicateVaultFile(sourceStorageKey: String): StoredFileResult = withContext(Dispatchers.IO) {
        val sourceFile = resolveVaultFile(sourceStorageKey)
        if (!sourceFile.exists()) {
            throw IOException("Source vault file is missing or corrupted.")
        }
        vaultDir.mkdirs()
        val tempFile = File(vaultDir, "tmp_${UUID.randomUUID()}.part")
        val newStorageKey = "vault_${UUID.randomUUID()}.bin"
        val targetFile = File(vaultDir, newStorageKey)

        try {
            var totalBytes = 0L
            BufferedInputStream(FileInputStream(sourceFile), BUFFER_SIZE).use { input ->
                BufferedOutputStream(FileOutputStream(tempFile), BUFFER_SIZE).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            }
            moveAtomically(tempFile, targetFile)
            StoredFileResult(storageKey = newStorageKey, sizeBytes = totalBytes)
        } catch (t: Throwable) {
            tempFile.delete()
            if (targetFile.exists()) targetFile.delete()
            throw t
        }
    }

    /**
     * Overwrites an existing vault file safely (used if editing a note or recovering).
     */
    suspend fun overwriteTextFile(storageKey: String, content: String): Long = withContext(Dispatchers.IO) {
        vaultDir.mkdirs()
        val tempFile = File(vaultDir, "tmp_${UUID.randomUUID()}.part")
        val targetFile = resolveVaultFile(storageKey)
        try {
            val bytes = content.toByteArray(Charsets.UTF_8)
            BufferedOutputStream(FileOutputStream(tempFile), BUFFER_SIZE).use { output ->
                output.write(bytes)
                output.flush()
            }
            moveAtomically(tempFile, targetFile)
            bytes.size.toLong()
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
    }

    fun resolveVaultFile(storageKey: String): File {
        val candidate = File(vaultDir, storageKey)
        val canonicalVault = vaultDir.canonicalPath
        val canonicalCandidate = candidate.canonicalPath
        require(canonicalCandidate.startsWith(canonicalVault + File.separator)) {
            "Invalid storage key path traversal attempt."
        }
        return candidate
    }

    suspend fun deleteVaultFile(storageKey: String?): Boolean = withContext(Dispatchers.IO) {
        if (storageKey.isNullOrBlank()) return@withContext false
        val file = runCatching { resolveVaultFile(storageKey) }.getOrNull() ?: return@withContext false
        if (file.exists()) file.delete() else false
    }

    suspend fun calculateVaultSizeBytes(): Long = withContext(Dispatchers.IO) {
        if (!vaultDir.exists()) return@withContext 0L
        vaultDir.walkTopDown()
            .filter { it.isFile && !it.name.endsWith(".part") }
            .sumOf { it.length() }
    }

    suspend fun cleanupOrphanTempFiles() = withContext(Dispatchers.IO) {
        vaultDir.listFiles { file -> file.isFile && file.name.endsWith(".part") }
            ?.forEach { it.delete() }
        clearShareCache()
    }

    suspend fun clearShareCache() = withContext(Dispatchers.IO) {
        if (shareCacheDir.exists()) {
            shareCacheDir.listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    /**
     * Stages a temporary private cache copy with the item's display name and exposes it ONLY
     * via FileProvider content:// URI when the user explicitly selects Share or Open With.
     */
    suspend fun prepareShareUri(item: VaultItemEntity): Uri? = withContext(Dispatchers.IO) {
        val storageKey = item.storageKey ?: return@withContext null
        val source = resolveVaultFile(storageKey)
        if (!source.exists()) return@withContext null

        shareCacheDir.mkdirs()
        val exportFolder = File(shareCacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        val safeName = sanitizeFilename(item.name)
        val stagedFile = File(exportFolder, safeName)

        BufferedInputStream(FileInputStream(source), BUFFER_SIZE).use { input ->
            BufferedOutputStream(FileOutputStream(stagedFile), BUFFER_SIZE).use { output ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
        }

        val ctx = requireNotNull(context) { "Android Context is required to prepare FileProvider URI." }
        FileProvider.getUriForFile(
            ctx,
            "${ctx.packageName}.fileprovider",
            stagedFile
        )
    }

    fun readUriMetadata(uri: Uri): ImportedSourceMetadata {
        val resolver = requireNotNull(context?.contentResolver) {
            "Android Context is required to read URI metadata."
        }
        var displayName: String? = null
        var size: Long? = null

        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) displayName = cursor.getString(nameIndex)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }

        val resolvedName = sanitizeFilename(
            displayName?.takeIf { it.isNotBlank() } ?: "Imported_${System.currentTimeMillis()}"
        )
        val ext = resolvedName.substringAfterLast('.', "").lowercase()
        val resolvedMime = resolver.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"

        return ImportedSourceMetadata(
            displayName = resolvedName,
            mimeType = resolvedMime,
            reportedSize = size
        )
    }

    private fun moveAtomically(source: File, destination: File) {
        try {
            Files.move(
                source.toPath(),
                destination.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: Exception) {
            if (!source.renameTo(destination)) {
                throw IOException("Failed to finalize file inside private vault.")
            }
        }
    }

    companion object {
        const val BUFFER_SIZE = 8192
        private const val VAULT_DIR_NAME = "folio_vault"
        private const val SHARE_DIR_NAME = "folio_share"

        fun sanitizeFilename(raw: String): String {
            val trimmed = raw.trim().replace(Regex("[/\\\\\\u0000]"), "_")
            return if (trimmed.isBlank() || trimmed == "." || trimmed == "..") {
                "Untitled"
            } else {
                trimmed
            }
        }
    }
}
