package com.folio.vault.data.repository

import android.net.Uri
import com.folio.vault.data.local.FileVaultStorageManager
import com.folio.vault.data.local.FolderColor
import com.folio.vault.data.local.ThumbnailGenerator
import com.folio.vault.data.local.VaultDao
import com.folio.vault.data.local.VaultItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ImportProgress(
    val completedCount: Int,
    val totalCount: Int,
    val currentFileName: String,
    val currentFileBytesCopied: Long,
    val currentFileTotalBytes: Long?
)

data class ImportBatchResult(
    val importedItems: List<VaultItemEntity>,
    val failedFileNames: List<String>
)

class DuplicateNameException(
    val suggestedName: String,
    message: String
) : IllegalArgumentException(message)

class CircularFolderMoveException(
    message: String = "A folder cannot be moved or copied into itself or one of its subfolders."
) : IllegalArgumentException(message)

class FolioRepository(
    private val dao: VaultDao,
    private val storageManager: FileVaultStorageManager,
    private val thumbnailGenerator: ThumbnailGenerator
) {
    fun observeItemsInFolder(parentId: String?): Flow<List<VaultItemEntity>> =
        dao.observeItemsInFolder(parentId)

    fun observeAllActiveItems(): Flow<List<VaultItemEntity>> =
        dao.observeAllActiveItems()

    fun observeAllActiveFolders(): Flow<List<VaultItemEntity>> =
        dao.observeAllActiveFolders()

    fun observeFavourites(): Flow<List<VaultItemEntity>> =
        dao.observeFavourites()

    fun observeTrashRoots(): Flow<List<VaultItemEntity>> =
        dao.observeTrashRoots()

    fun observeAllTrashed(): Flow<List<VaultItemEntity>> =
        dao.observeAllTrashed()

    suspend fun getItem(id: String): VaultItemEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun buildBreadcrumbs(folderId: String?): List<VaultItemEntity> = withContext(Dispatchers.IO) {
        if (folderId == null) return@withContext emptyList()
        val chain = mutableListOf<VaultItemEntity>()
        val visited = mutableSetOf<String>()
        var cursorId: String? = folderId
        while (cursorId != null && visited.add(cursorId)) {
            val folder = dao.getById(cursorId) ?: break
            if (!folder.isFolder || folder.isTrashed) break
            chain.add(folder)
            cursorId = folder.parentId
        }
        chain.reversed()
    }

    suspend fun buildVirtualPath(item: VaultItemEntity): String = withContext(Dispatchers.IO) {
        val crumbs = buildBreadcrumbs(item.parentId)
        val parts = listOf("Folio Vault") + crumbs.map { it.name }
        parts.joinToString(" / ")
    }

    fun validateName(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Name cannot be empty."
        if (trimmed == "." || trimmed == "..") return "Name cannot be '.' or '..'."
        if (trimmed.any { it == '/' || it == '\\' || it == '\u0000' }) {
            return "Name cannot contain '/', '\\', or null characters."
        }
        return null
    }

    suspend fun suggestUniqueName(
        candidate: String,
        parentId: String?,
        isFolder: Boolean,
        excludingId: String? = null
    ): String = withContext(Dispatchers.IO) {
        val existingNames = dao.getActiveSiblingNames(parentId)
            .toMutableSet()
        if (excludingId != null) {
            val current = dao.getById(excludingId)
            if (current != null && current.parentId == parentId) {
                existingNames.remove(current.name)
            }
        }
        resolveUniqueName(candidate, existingNames, isFolder)
    }

    suspend fun createFolder(
        rawName: String,
        parentId: String?,
        colorTag: FolderColor? = FolderColor.BLUE,
        autoRenameOnCollision: Boolean = false
    ): Result<VaultItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val validationError = validateName(rawName)
            if (validationError != null) throw IllegalArgumentException(validationError)

            val trimmed = rawName.trim()
            val siblings = dao.getActiveSiblingNames(parentId)
            val hasConflict = siblings.any { it.equals(trimmed, ignoreCase = true) }

            val finalName = if (hasConflict) {
                val suggested = resolveUniqueName(trimmed, siblings, isFolder = true)
                if (!autoRenameOnCollision) {
                    throw DuplicateNameException(
                        suggestedName = suggested,
                        message = "A folder named \"$trimmed\" already exists here."
                    )
                }
                suggested
            } else {
                trimmed
            }

            val now = System.currentTimeMillis()
            val entity = VaultItemEntity(
                id = UUID.randomUUID().toString(),
                name = finalName,
                parentId = parentId,
                isFolder = true,
                storageKey = null,
                mimeType = "inode/directory",
                sizeBytes = 0L,
                colorTag = colorTag?.name,
                isFavourite = false,
                isTrashed = false,
                originalParentId = null,
                createdAt = now,
                updatedAt = now,
                trashedAt = null
            )
            dao.insert(entity)
            entity
        }
    }

    suspend fun createQuickNote(
        rawTitle: String,
        content: String,
        parentId: String?
    ): Result<VaultItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val baseTitle = rawTitle.trim().ifEmpty { "Quick Note" }
            val validationError = validateName(baseTitle)
            if (validationError != null) throw IllegalArgumentException(validationError)

            val withExtension = if (baseTitle.lowercase().endsWith(".txt")) {
                baseTitle
            } else {
                "$baseTitle.txt"
            }

            val siblings = dao.getActiveSiblingNames(parentId)
            val finalName = resolveUniqueName(withExtension, siblings, isFolder = false)
            val stored = storageManager.writeTextFile(content)

            val now = System.currentTimeMillis()
            val entity = VaultItemEntity(
                id = UUID.randomUUID().toString(),
                name = finalName,
                parentId = parentId,
                isFolder = false,
                storageKey = stored.storageKey,
                mimeType = "text/plain",
                sizeBytes = stored.sizeBytes,
                colorTag = null,
                isFavourite = false,
                isTrashed = false,
                originalParentId = null,
                createdAt = now,
                updatedAt = now,
                trashedAt = null
            )
            dao.insert(entity)
            entity
        }
    }

    suspend fun importFiles(
        uris: List<Uri>,
        parentId: String?,
        onProgress: (ImportProgress) -> Unit = {}
    ): ImportBatchResult = withContext(Dispatchers.IO) {
        val imported = mutableListOf<VaultItemEntity>()
        val failed = mutableListOf<String>()
        val siblings = dao.getActiveSiblingNames(parentId).toMutableList()

        uris.forEachIndexed { index, uri ->
            val meta = runCatching { storageManager.readUriMetadata(uri) }.getOrNull()
            val candidateName = meta?.displayName ?: "Imported_${index + 1}"
            val mimeType = meta?.mimeType ?: "application/octet-stream"
            val uniqueName = resolveUniqueName(candidateName, siblings, isFolder = false)

            onProgress(
                ImportProgress(
                    completedCount = index,
                    totalCount = uris.size,
                    currentFileName = uniqueName,
                    currentFileBytesCopied = 0L,
                    currentFileTotalBytes = meta?.reportedSize
                )
            )

            val importResult = runCatching {
                val stored = storageManager.importFromUri(uri) { bytes ->
                    onProgress(
                        ImportProgress(
                            completedCount = index,
                            totalCount = uris.size,
                            currentFileName = uniqueName,
                            currentFileBytesCopied = bytes,
                            currentFileTotalBytes = meta?.reportedSize
                        )
                    )
                }
                val now = System.currentTimeMillis()
                val entity = VaultItemEntity(
                    id = UUID.randomUUID().toString(),
                    name = uniqueName,
                    parentId = parentId,
                    isFolder = false,
                    storageKey = stored.storageKey,
                    mimeType = mimeType,
                    sizeBytes = stored.sizeBytes,
                    colorTag = null,
                    isFavourite = false,
                    isTrashed = false,
                    originalParentId = null,
                    createdAt = now,
                    updatedAt = now,
                    trashedAt = null
                )
                dao.insert(entity)
                siblings.add(uniqueName)
                runCatching { thumbnailGenerator.getOrGenerateThumbnail(entity) }
                entity
            }

            importResult.onSuccess { imported.add(it) }
                .onFailure { failed.add(candidateName) }
        }

        ImportBatchResult(importedItems = imported, failedFileNames = failed)
    }

    suspend fun renameItem(id: String, rawNewName: String): Result<VaultItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val validationError = validateName(rawNewName)
            if (validationError != null) throw IllegalArgumentException(validationError)

            val item = dao.getById(id) ?: throw IllegalStateException("Item no longer exists.")
            val trimmed = rawNewName.trim()
            if (trimmed == item.name) return@runCatching item

            val siblings = dao.getActiveSiblingNames(item.parentId)
                .filterNot { it.equals(item.name, ignoreCase = true) }
            val hasConflict = siblings.any { it.equals(trimmed, ignoreCase = true) }
            if (hasConflict) {
                val suggested = resolveUniqueName(trimmed, siblings, item.isFolder)
                throw DuplicateNameException(
                    suggestedName = suggested,
                    message = "An item named \"$trimmed\" already exists in this folder."
                )
            }

            val updated = item.copy(
                name = trimmed,
                updatedAt = System.currentTimeMillis()
            )
            dao.update(updated)
            updated
        }
    }

    suspend fun updateFolderColor(id: String, colorTag: FolderColor?): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val item = dao.getById(id) ?: return@runCatching
            if (!item.isFolder) return@runCatching
            dao.update(
                item.copy(
                    colorTag = colorTag?.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun toggleFavourite(ids: List<String>, makeFavourite: Boolean? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (ids.isEmpty()) return@runCatching
                val items = dao.getByIds(ids)
                val now = System.currentTimeMillis()
                val updated = items.map { item ->
                    val targetFav = makeFavourite ?: !item.isFavourite
                    item.copy(isFavourite = targetFav, updatedAt = now)
                }
                dao.updateAll(updated)
            }
        }

    suspend fun canMoveInto(sourceIds: List<String>, targetParentId: String?): Boolean =
        withContext(Dispatchers.IO) {
            if (targetParentId == null) return@withContext true
            val targetFolder = dao.getById(targetParentId) ?: return@withContext false
            if (!targetFolder.isFolder || targetFolder.isTrashed) return@withContext false

            val sourceIdSet = sourceIds.toSet()
            if (targetParentId in sourceIdSet) return@withContext false

            val ancestors = collectAncestorIds(targetParentId)
            sourceIdSet.none { it in ancestors }
        }

    suspend fun moveItems(itemIds: List<String>, targetParentId: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (itemIds.isEmpty()) return@runCatching
                if (targetParentId != null) {
                    val targetFolder = dao.getById(targetParentId)
                        ?: throw IllegalArgumentException("Destination folder does not exist.")
                    if (!targetFolder.isFolder || targetFolder.isTrashed) {
                        throw IllegalArgumentException("Destination must be an active folder.")
                    }
                }

                val items = dao.getByIds(itemIds).filter { !it.isTrashed }
                val folderIds = items.filter { it.isFolder }.map { it.id }
                if (!canMoveInto(folderIds, targetParentId)) {
                    throw CircularFolderMoveException()
                }

                val destinationSiblings = dao.getActiveSiblingNames(targetParentId).toMutableList()
                val now = System.currentTimeMillis()
                val updates = mutableListOf<VaultItemEntity>()

                for (item in items) {
                    if (item.parentId == targetParentId) continue
                    val resolvedName = resolveUniqueName(item.name, destinationSiblings, item.isFolder)
                    destinationSiblings.add(resolvedName)
                    updates.add(
                        item.copy(
                            name = resolvedName,
                            parentId = targetParentId,
                            updatedAt = now
                        )
                    )
                }

                if (updates.isNotEmpty()) {
                    dao.updateAll(updates)
                }
            }
        }

    suspend fun copyItems(itemIds: List<String>, targetParentId: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (itemIds.isEmpty()) return@runCatching
                if (targetParentId != null) {
                    val targetFolder = dao.getById(targetParentId)
                        ?: throw IllegalArgumentException("Destination folder does not exist.")
                    if (!targetFolder.isFolder || targetFolder.isTrashed) {
                        throw IllegalArgumentException("Destination must be an active folder.")
                    }
                }

                val items = dao.getByIds(itemIds).filter { !it.isTrashed }
                val folderIds = items.filter { it.isFolder }.map { it.id }
                if (!canMoveInto(folderIds, targetParentId)) {
                    throw CircularFolderMoveException("Cannot copy a folder into itself or one of its subfolders.")
                }

                val destinationSiblings = dao.getActiveSiblingNames(targetParentId).toMutableList()
                for (item in items) {
                    val newName = resolveUniqueName(item.name, destinationSiblings, item.isFolder)
                    destinationSiblings.add(newName)
                    copySubtreeRecursive(item, targetParentId, newName)
                }
            }
        }

    private suspend fun copySubtreeRecursive(
        source: VaultItemEntity,
        newParentId: String?,
        resolvedName: String
    ) {
        val now = System.currentTimeMillis()
        val newId = UUID.randomUUID().toString()
        if (source.isFolder) {
            val folderCopy = source.copy(
                id = newId,
                name = resolvedName,
                parentId = newParentId,
                originalParentId = null,
                isTrashed = false,
                trashedAt = null,
                createdAt = now,
                updatedAt = now
            )
            dao.insert(folderCopy)
            val children = dao.getActiveChildren(source.id)
            for (child in children) {
                copySubtreeRecursive(child, newId, child.name)
            }
        } else {
            val sourceKey = source.storageKey ?: throw IllegalStateException("File has no storage key.")
            val duplicated = storageManager.duplicateVaultFile(sourceKey)
            val fileCopy = source.copy(
                id = newId,
                name = resolvedName,
                parentId = newParentId,
                storageKey = duplicated.storageKey,
                sizeBytes = duplicated.sizeBytes,
                originalParentId = null,
                isTrashed = false,
                trashedAt = null,
                createdAt = now,
                updatedAt = now
            )
            dao.insert(fileCopy)
            runCatching { thumbnailGenerator.getOrGenerateThumbnail(fileCopy) }
        }
    }

    suspend fun moveToTrash(itemIds: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (itemIds.isEmpty()) return@runCatching
            val items = dao.getByIds(itemIds).filter { !it.isTrashed }
            val selectedIds = items.map { it.id }.toSet()

            // Avoid double-trashing a child whose ancestor is also selected
            val topSelected = items.filter { item ->
                val ancestors = collectAncestorIds(item.parentId)
                ancestors.none { it in selectedIds }
            }

            val now = System.currentTimeMillis()
            val updates = mutableListOf<VaultItemEntity>()

            for (rootItem in topSelected) {
                updates.add(
                    rootItem.copy(
                        originalParentId = rootItem.parentId,
                        parentId = null,
                        isTrashed = true,
                        trashedAt = now,
                        updatedAt = now
                    )
                )
                if (rootItem.isFolder) {
                    collectActiveDescendants(rootItem.id).forEach { descendant ->
                        updates.add(
                            descendant.copy(
                                originalParentId = descendant.parentId,
                                isTrashed = true,
                                trashedAt = now,
                                updatedAt = now
                            )
                        )
                    }
                }
            }

            if (updates.isNotEmpty()) {
                dao.updateAll(updates)
            }
        }
    }

    suspend fun restoreFromTrash(trashRootIds: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (trashRootIds.isEmpty()) return@runCatching
            val roots = dao.getByIds(trashRootIds).filter { it.isTrashed }
            val now = System.currentTimeMillis()
            val updates = mutableListOf<VaultItemEntity>()
            val siblingsCache = mutableMapOf<String?, MutableList<String>>()

            for (root in roots) {
                val desiredParentId = root.originalParentId?.let { origId ->
                    val origParent = dao.getById(origId)
                    if (origParent != null && origParent.isFolder && !origParent.isTrashed) origId else null
                }

                val siblings = siblingsCache.getOrPut(desiredParentId) {
                    dao.getActiveSiblingNames(desiredParentId).toMutableList()
                }
                val restoredName = resolveUniqueName(root.name, siblings, root.isFolder)
                siblings.add(restoredName)

                updates.add(
                    root.copy(
                        name = restoredName,
                        parentId = desiredParentId,
                        originalParentId = null,
                        isTrashed = false,
                        trashedAt = null,
                        updatedAt = now
                    )
                )

                if (root.isFolder) {
                    collectTrashedDescendants(root.id).forEach { descendant ->
                        updates.add(
                            descendant.copy(
                                originalParentId = null,
                                isTrashed = false,
                                trashedAt = null,
                                updatedAt = now
                            )
                        )
                    }
                }
            }

            if (updates.isNotEmpty()) {
                dao.updateAll(updates)
            }
        }
    }

    suspend fun deletePermanently(trashRootIds: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (trashRootIds.isEmpty()) return@runCatching
            val roots = dao.getByIds(trashRootIds)
            val allToDelete = mutableListOf<VaultItemEntity>()

            for (root in roots) {
                allToDelete.add(root)
                if (root.isFolder) {
                    allToDelete.addAll(collectTrashedDescendants(root.id))
                }
            }

            val distinctItems = allToDelete.distinctBy { it.id }
            distinctItems.forEach { item ->
                if (!item.isFolder) {
                    storageManager.deleteVaultFile(item.storageKey)
                    thumbnailGenerator.deleteThumbnail(item.id)
                }
            }
            dao.deleteByIds(distinctItems.map { it.id })
        }
    }

    suspend fun emptyTrash(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val allTrashed = dao.getAllTrashedOnce()
            if (allTrashed.isEmpty()) return@runCatching
            allTrashed.forEach { item ->
                if (!item.isFolder) {
                    storageManager.deleteVaultFile(item.storageKey)
                    thumbnailGenerator.deleteThumbnail(item.id)
                }
            }
            dao.deleteByIds(allTrashed.map { it.id })
        }
    }

    fun resolveVaultFile(item: VaultItemEntity): File? {
        val key = item.storageKey ?: return null
        return runCatching { storageManager.resolveVaultFile(key) }.getOrNull()
    }

    suspend fun getOrGenerateThumbnail(item: VaultItemEntity): File? =
        thumbnailGenerator.getOrGenerateThumbnail(item)

    suspend fun prepareShareUri(item: VaultItemEntity): Uri? =
        storageManager.prepareShareUri(item)

    suspend fun calculateVaultStorageBytes(): Long =
        storageManager.calculateVaultSizeBytes()

    suspend fun calculateThumbnailCacheBytes(): Long =
        thumbnailGenerator.calculateCacheSizeBytes()

    suspend fun clearThumbnailCache(): Long =
        thumbnailGenerator.clearAllThumbnails()

    suspend fun cleanupOrphanTempFiles() =
        storageManager.cleanupOrphanTempFiles()

    private suspend fun collectAncestorIds(startParentId: String?): Set<String> {
        val ancestors = mutableSetOf<String>()
        var cursor = startParentId
        while (cursor != null && ancestors.add(cursor)) {
            cursor = dao.getById(cursor)?.parentId
        }
        return ancestors
    }

    private suspend fun collectActiveDescendants(folderId: String): List<VaultItemEntity> {
        val result = mutableListOf<VaultItemEntity>()
        val queue = ArrayDeque<String>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val children = dao.getActiveChildren(current)
            result.addAll(children)
            children.filter { it.isFolder }.forEach { queue.add(it.id) }
        }
        return result
    }

    private suspend fun collectTrashedDescendants(folderId: String): List<VaultItemEntity> {
        val result = mutableListOf<VaultItemEntity>()
        val queue = ArrayDeque<String>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val children = dao.getTrashedChildren(current)
            result.addAll(children)
            children.filter { it.isFolder }.forEach { queue.add(it.id) }
        }
        return result
    }

    companion object {
        fun resolveUniqueName(
            candidate: String,
            existingNames: Collection<String>,
            isFolder: Boolean
        ): String {
            if (existingNames.none { it.equals(candidate, ignoreCase = true) }) {
                return candidate
            }

            val (stem, extension) = if (!isFolder && candidate.contains('.') && !candidate.startsWith('.')) {
                val dotIndex = candidate.lastIndexOf('.')
                candidate.substring(0, dotIndex) to candidate.substring(dotIndex)
            } else {
                candidate to ""
            }

            var index = 2
            while (true) {
                val attempt = "$stem $index$extension"
                if (existingNames.none { it.equals(attempt, ignoreCase = true) }) {
                    return attempt
                }
                index++
            }
        }
    }
}
