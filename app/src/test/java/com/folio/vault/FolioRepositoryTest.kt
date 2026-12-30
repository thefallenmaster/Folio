package com.folio.vault

import com.folio.vault.data.local.FileVaultStorageManager
import com.folio.vault.data.local.FolderColor
import com.folio.vault.data.local.ThumbnailGenerator
import com.folio.vault.data.local.VaultDao
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.data.repository.CircularFolderMoveException
import com.folio.vault.data.repository.DuplicateNameException
import com.folio.vault.data.repository.FolioRepository
import com.folio.vault.data.sync.GoogleDriveSyncStub
import com.folio.vault.data.sync.SyncStatus
import com.folio.vault.ui.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class FolioRepositoryTest {

    private lateinit var tempRoot: File
    private lateinit var vaultDir: File
    private lateinit var shareDir: File
    private lateinit var thumbsDir: File
    private lateinit var storageManager: FileVaultStorageManager
    private lateinit var thumbnailGenerator: ThumbnailGenerator
    private lateinit var fakeDao: FakeVaultDao
    private lateinit var repository: FolioRepository

    @Before
    fun setUp() {
        tempRoot = Files.createTempDirectory("folio_test_").toFile()
        vaultDir = File(tempRoot, "folio_vault").apply { mkdirs() }
        shareDir = File(tempRoot, "folio_share").apply { mkdirs() }
        thumbsDir = File(tempRoot, "folio_thumbs").apply { mkdirs() }
        storageManager = FileVaultStorageManager(null, vaultDir, shareDir)
        thumbnailGenerator = ThumbnailGenerator(storageManager, thumbsDir)
        fakeDao = FakeVaultDao()
        repository = FolioRepository(fakeDao, storageManager, thumbnailGenerator)
    }

    @After
    fun tearDown() {
        tempRoot.deleteRecursively()
    }

    @Test
    fun createFolder_validatesEmptyIllegalAndDuplicateNames() = runTest {
        assertTrue(repository.createFolder("   ", null).isFailure)
        assertTrue(repository.createFolder("bad/name", null).isFailure)
        assertTrue(repository.createFolder("..", null).isFailure)

        val first = repository.createFolder("Tax Docs", null, FolderColor.AMBER).getOrThrow()
        assertEquals("Tax Docs", first.name)
        assertEquals(FolderColor.AMBER.name, first.colorTag)

        val duplicateResult = repository.createFolder("tax docs", null, autoRenameOnCollision = false)
        assertTrue(duplicateResult.isFailure)
        val exc = duplicateResult.exceptionOrNull() as DuplicateNameException
        assertEquals("tax docs 2", exc.suggestedName)

        val autoResolved = repository.createFolder("tax docs", null, autoRenameOnCollision = true).getOrThrow()
        assertEquals("tax docs 2", autoResolved.name)
    }

    @Test
    fun createQuickNote_storesOpaqueBinaryFileInPrivateVault() = runTest {
        val note = repository.createQuickNote("Secrets", "Line 1\nLine 2", null).getOrThrow()
        assertEquals("Secrets.txt", note.name)
        val storageKey = note.storageKey
        assertNotNull(storageKey)
        assertTrue(storageKey!!.startsWith("vault_"))
        assertTrue(storageKey.endsWith(".bin"))

        val storedFile = repository.resolveVaultFile(note)!!
        assertTrue(storedFile.exists())
        assertEquals("Line 1\nLine 2", storedFile.readText())
        assertEquals(storedFile.length(), repository.calculateVaultStorageBytes())
    }

    @Test
    fun circularFolderMoveAndCopyAreRejected() = runTest {
        val parent = repository.createFolder("Parent", null).getOrThrow()
        val child = repository.createFolder("Child", parent.id).getOrThrow()
        val grandChild = repository.createFolder("GrandChild", child.id).getOrThrow()

        val moveSelf = repository.moveItems(listOf(parent.id), parent.id)
        assertTrue(moveSelf.exceptionOrNull() is CircularFolderMoveException)

        val moveIntoChild = repository.moveItems(listOf(parent.id), child.id)
        assertTrue(moveIntoChild.exceptionOrNull() is CircularFolderMoveException)

        val moveIntoGrandChild = repository.moveItems(listOf(parent.id), grandChild.id)
        assertTrue(moveIntoGrandChild.exceptionOrNull() is CircularFolderMoveException)

        val copyIntoGrandChild = repository.copyItems(listOf(parent.id), grandChild.id)
        assertTrue(copyIntoGrandChild.exceptionOrNull() is CircularFolderMoveException)
    }

    @Test
    fun copyFile_duplicatesPhysicalBytesUnderNewStorageKey() = runTest {
        val folder = repository.createFolder("Work", null).getOrThrow()
        val note = repository.createQuickNote("Contract", "Confidential terms", null).getOrThrow()

        repository.copyItems(listOf(note.id), folder.id).getOrThrow()

        val copiedItems = fakeDao.getActiveChildren(folder.id)
        assertEquals(1, copiedItems.size)
        val copy = copiedItems.first()
        assertEquals("Contract.txt", copy.name)
        assertNotEquals(note.id, copy.id)
        assertNotEquals(note.storageKey, copy.storageKey)

        // Permanently delete original; copied bytes must remain intact
        repository.moveToTrash(listOf(note.id)).getOrThrow()
        repository.deletePermanently(listOf(note.id)).getOrThrow()

        assertFalse(repository.resolveVaultFile(note)!!.exists())
        val copyFile = repository.resolveVaultFile(copy)!!
        assertTrue(copyFile.exists())
        assertEquals("Confidential terms", copyFile.readText())
    }

    @Test
    fun trashAndRestore_restoresToOriginalParentOrRootWhenParentDeleted() = runTest {
        val folder = repository.createFolder("Archive", null).getOrThrow()
        val note = repository.createQuickNote("Invoice", "Amount: 100", folder.id).getOrThrow()

        // Trash folder (recursively trashes note)
        repository.moveToTrash(listOf(folder.id)).getOrThrow()
        assertTrue(fakeDao.getById(folder.id)!!.isTrashed)
        assertTrue(fakeDao.getById(note.id)!!.isTrashed)
        assertEquals(1, fakeDao.getTrashRootsOnce().size)

        // Restore folder -> both folder and nested note are active again
        repository.restoreFromTrash(listOf(folder.id)).getOrThrow()
        assertFalse(fakeDao.getById(folder.id)!!.isTrashed)
        assertFalse(fakeDao.getById(note.id)!!.isTrashed)
        assertEquals(folder.id, fakeDao.getById(note.id)!!.parentId)

        // Trash note alone, then delete parent folder permanently -> restoring note falls back to root
        repository.moveToTrash(listOf(note.id)).getOrThrow()
        repository.moveToTrash(listOf(folder.id)).getOrThrow()
        repository.deletePermanently(listOf(folder.id)).getOrThrow()

        repository.restoreFromTrash(listOf(note.id)).getOrThrow()
        val restoredNote = fakeDao.getById(note.id)!!
        assertFalse(restoredNote.isTrashed)
        assertNull(restoredNote.parentId)
    }

    @Test
    fun permanentDelete_removesDatabaseRowsPhysicalBytesAndThumbnails() = runTest {
        val note = repository.createQuickNote("Ephemeral", "Sensitive payload", null).getOrThrow()
        val thumbFile = File(thumbsDir, "${note.id}.jpg").apply { writeText("fake-thumb") }
        val vaultFile = repository.resolveVaultFile(note)!!

        assertTrue(vaultFile.exists())
        assertTrue(thumbFile.exists())

        repository.moveToTrash(listOf(note.id)).getOrThrow()
        repository.emptyTrash().getOrThrow()

        assertNull(fakeDao.getById(note.id))
        assertFalse(vaultFile.exists())
        assertFalse(thumbFile.exists())
        assertEquals(0L, repository.calculateVaultStorageBytes())
    }

    @Test(expected = IllegalArgumentException::class)
    fun resolveVaultFile_rejectsPathTraversal() {
        storageManager.resolveVaultFile("../outside.txt")
    }

    @Test
    fun googleDriveSyncStub_behavesSafelyOffline() = runTest {
        val stub = GoogleDriveSyncStub()
        assertFalse(stub.isAvailable)
        assertTrue(stub.syncStatus.value is SyncStatus.Unavailable)
        assertTrue(stub.triggerSync().isFailure)
        stub.disconnect()
        assertTrue(stub.syncStatus.value is SyncStatus.Unavailable)
    }

    @Test
    fun formatters_formatBytesCorrectly() {
        assertEquals("0 B", Formatters.formatBytes(0))
        assertEquals("512 B", Formatters.formatBytes(512))
        assertEquals("1.5 KB", Formatters.formatBytes(1536))
    }

    private class FakeVaultDao : VaultDao {
        private val items = linkedMapOf<String, VaultItemEntity>()
        private val state = MutableStateFlow<List<VaultItemEntity>>(emptyList())

        private fun emit() {
            state.value = items.values.toList()
        }

        fun getTrashRootsOnce(): List<VaultItemEntity> =
            items.values.filter { it.isTrashed && it.parentId == null }

        override fun observeItemsInFolder(parentId: String?): Flow<List<VaultItemEntity>> =
            state.map { list -> list.filter { !it.isTrashed && it.parentId == parentId } }

        override fun observeAllActiveItems(): Flow<List<VaultItemEntity>> =
            state.map { list -> list.filter { !it.isTrashed } }

        override fun observeAllActiveFolders(): Flow<List<VaultItemEntity>> =
            state.map { list -> list.filter { !it.isTrashed && it.isFolder } }

        override fun observeFavourites(): Flow<List<VaultItemEntity>> =
            state.map { list -> list.filter { !it.isTrashed && it.isFavourite } }

        override fun observeTrashRoots(): Flow<List<VaultItemEntity>> =
            state.map { list -> list.filter { it.isTrashed && it.parentId == null } }

        override fun observeAllTrashed(): Flow<List<VaultItemEntity>> =
            state.map { list -> list.filter { it.isTrashed } }

        override suspend fun getById(id: String): VaultItemEntity? = items[id]

        override suspend fun getByIds(ids: List<String>): List<VaultItemEntity> =
            ids.mapNotNull { items[it] }

        override suspend fun getActiveChildren(parentId: String): List<VaultItemEntity> =
            items.values.filter { !it.isTrashed && it.parentId == parentId }

        override suspend fun getTrashedChildren(parentId: String): List<VaultItemEntity> =
            items.values.filter { it.isTrashed && it.parentId == parentId }

        override suspend fun getActiveSiblingNames(parentId: String?): List<String> =
            items.values.filter { !it.isTrashed && it.parentId == parentId }.map { it.name }

        override suspend fun getAllTrashedOnce(): List<VaultItemEntity> =
            items.values.filter { it.isTrashed }

        override suspend fun insert(item: VaultItemEntity) {
            items[item.id] = item
            emit()
        }

        override suspend fun insertAll(items: List<VaultItemEntity>) {
            items.forEach { this.items[it.id] = it }
            emit()
        }

        override suspend fun update(item: VaultItemEntity) {
            items[item.id] = item
            emit()
        }

        override suspend fun updateAll(items: List<VaultItemEntity>) {
            items.forEach { this.items[it.id] = it }
            emit()
        }

        override suspend fun deleteByIds(ids: List<String>) {
            ids.forEach { items.remove(it) }
            emit()
        }
    }
}
