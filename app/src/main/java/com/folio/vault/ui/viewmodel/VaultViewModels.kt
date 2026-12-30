package com.folio.vault.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.folio.vault.FolioApplication
import com.folio.vault.data.local.FileCategory
import com.folio.vault.data.local.FolderColor
import com.folio.vault.data.local.SortDirection
import com.folio.vault.data.local.SortField
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.data.local.ViewMode
import com.folio.vault.data.local.fileCategory
import com.folio.vault.data.repository.AppSettings
import com.folio.vault.data.repository.FolioRepository
import com.folio.vault.data.repository.ImportProgress
import com.folio.vault.data.repository.SettingsDataStore
import com.folio.vault.data.sync.CloudSyncProvider
import com.folio.vault.data.sync.EncryptedUploadTestReport
import com.folio.vault.data.sync.SyncStatus
import com.folio.vault.data.sync.VaultBackupEncryptor
import com.folio.vault.ui.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class BrowseUiState(
    val folderId: String? = null,
    val currentFolder: VaultItemEntity? = null,
    val breadcrumbs: List<VaultItemEntity> = emptyList(),
    val items: List<VaultItemEntity> = emptyList(),
    val allActiveFolders: List<VaultItemEntity> = emptyList(),
    val activeSiblingNames: List<String> = emptyList(),
    val searchQuery: String = "",
    val searchAllVault: Boolean = false,
    val viewMode: ViewMode = ViewMode.GRID,
    val sortField: SortField = SortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASCENDING,
    val isSelectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val trashCount: Int = 0
)

data class FavouritesUiState(
    val items: List<VaultItemEntity> = emptyList(),
    val allActiveFolders: List<VaultItemEntity> = emptyList(),
    val searchQuery: String = "",
    val viewMode: ViewMode = ViewMode.GRID,
    val sortField: SortField = SortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASCENDING,
    val isSelectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet()
)

data class TrashUiState(
    val trashRoots: List<VaultItemEntity> = emptyList(),
    val totalItemCount: Int = 0,
    val totalBytes: Long = 0L
)

data class StorageStats(
    val vaultSizeBytes: Long = 0L,
    val thumbnailCacheBytes: Long = 0L,
    val trashCount: Int = 0,
    val trashSizeBytes: Long = 0L
)

sealed interface PreviewContentState {
    data object Loading : PreviewContentState
    data class MissingOrCorrupt(val message: String) : PreviewContentState
    data class Image(val file: File) : PreviewContentState
    data class Pdf(val file: File) : PreviewContentState
    data class Text(val content: String, val isTruncated: Boolean) : PreviewContentState
    data class Media(val file: File, val isVideo: Boolean) : PreviewContentState
    data class Unsupported(val item: VaultItemEntity) : PreviewContentState
}

/**
 * Shared activity-scoped coordinator for settings, file import progress, notices, storage stats,
 * cloud sync stub, and biometric app lock state.
 */
class VaultSharedViewModel(
    private val repository: FolioRepository,
    private val settingsDataStore: SettingsDataStore,
    val cloudSyncProvider: CloudSyncProvider
) : ViewModel() {

    val appSettings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val syncStatus: StateFlow<SyncStatus> = cloudSyncProvider.syncStatus

    private val _importProgress = MutableStateFlow<ImportProgress?>(null)
    val importProgress: StateFlow<ImportProgress?> = _importProgress.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _notices = Channel<String>(Channel.BUFFERED)
    val notices = _notices.receiveAsFlow()

    private var importJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeAllTrashed().collect { trashed ->
                val vaultBytes = repository.calculateVaultStorageBytes()
                val cacheBytes = repository.calculateThumbnailCacheBytes()
                _storageStats.value = StorageStats(
                    vaultSizeBytes = vaultBytes,
                    thumbnailCacheBytes = cacheBytes,
                    trashCount = trashed.size,
                    trashSizeBytes = trashed.filter { !it.isFolder }.sumOf { it.sizeBytes }
                )
            }
        }
        viewModelScope.launch {
            repository.observeAllActiveItems().collect {
                refreshStorageStats()
            }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val current = _storageStats.value
            _storageStats.value = current.copy(
                vaultSizeBytes = repository.calculateVaultStorageBytes(),
                thumbnailCacheBytes = repository.calculateThumbnailCacheBytes()
            )
        }
    }

    fun markUnlocked() {
        _isUnlocked.value = true
    }

    fun lockIfEnabled() {
        if (appSettings.value.appLockEnabled) {
            _isUnlocked.value = false
        }
    }

    fun postNotice(message: String) {
        _notices.trySend(message)
    }

    fun importFiles(uris: List<Uri>, targetParentId: String?) {
        if (uris.isEmpty()) return
        importJob?.cancel()
        importJob = viewModelScope.launch {
            try {
                val result = repository.importFiles(uris, targetParentId) { progress ->
                    _importProgress.value = progress
                }
                _importProgress.value = null
                refreshStorageStats()

                val count = result.importedItems.size
                val failed = result.failedFileNames.size
                val notice = when {
                    count > 0 && failed == 0 -> {
                        val noun = if (count == 1) "1 file" else "$count files"
                        "Imported $noun to Folio. Originals remain on your device until you delete them manually."
                    }
                    count > 0 && failed > 0 -> {
                        "Imported $count files ($failed failed). Originals remain on your device until deleted manually."
                    }
                    else -> "Could not import selected files."
                }
                postNotice(notice)
            } catch (_: Throwable) {
                _importProgress.value = null
                postNotice("Import cancelled. Temporary files were cleaned up.")
            }
        }
    }

    fun cancelImport() {
        importJob?.cancel()
        _importProgress.value = null
    }

    suspend fun prepareShareUri(item: VaultItemEntity): Uri? {
        return repository.prepareShareUri(item)
    }

    fun setThemeMode(mode: com.folio.vault.data.local.ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun setDefaultViewMode(mode: ViewMode) {
        viewModelScope.launch { settingsDataStore.setDefaultViewMode(mode) }
    }

    fun setHideInAppSwitcher(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setHideInAppSwitcher(enabled) }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAppLockEnabled(enabled)
            if (enabled) _isUnlocked.value = true
        }
    }

    fun clearThumbnailCache() {
        viewModelScope.launch {
            val freed = repository.clearThumbnailCache()
            refreshStorageStats()
            postNotice("Cleared thumbnail cache (${Formatters.formatBytes(freed)} freed).")
        }
    }

    /**
     * Runs a real local AES-256-GCM streaming encrypt -> authenticate -> decrypt round-trip test
     * against current vault files (or a sample payload if the vault is empty) and cleans up all
     * temporary ciphertext files immediately.
     */
    suspend fun runEncryptedDriveDryRunTest(passphrase: String): Result<EncryptedUploadTestReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(passphrase.length >= 6) { "Enter a test passphrase of at least 6 characters." }
                val startedAt = System.currentTimeMillis()
                val chars = passphrase.toCharArray()
                val wrongChars = ("$passphrase!wrong").toCharArray()

                val activeFiles = repository.observeAllActiveItems().first()
                    .filter { !it.isFolder && it.storageKey != null }
                    .mapNotNull { item -> repository.resolveVaultFile(item)?.takeIf { it.exists() } }

                var totalPlain = 0L
                var totalEncrypted = 0L
                var sampleHash = ""
                var allRoundTripOk = true
                var wrongKeyRejected = false
                val usedSample = activeFiles.isEmpty()

                val tempDir = kotlin.io.path.createTempDirectory("folio_enc_test_").toFile()
                try {
                    if (usedSample) {
                        val samplePlain = "Folio encrypted Google Drive backup dry-run payload".toByteArray(Charsets.UTF_8)
                        val encrypted = VaultBackupEncryptor.encrypt(samplePlain, chars)
                        val decrypted = VaultBackupEncryptor.decrypt(encrypted, chars)
                        totalPlain = samplePlain.size.toLong()
                        totalEncrypted = encrypted.size.toLong()
                        sampleHash = VaultBackupEncryptor.sha256Hex(encrypted)
                        allRoundTripOk = decrypted.contentEquals(samplePlain)
                        wrongKeyRejected = runCatching {
                            VaultBackupEncryptor.decrypt(encrypted, wrongChars)
                        }.isFailure
                    } else {
                        for ((index, sourceFile) in activeFiles.withIndex()) {
                            val encFile = File(tempDir, "item_$index.enc")
                            val plainHash = sourceFile.inputStream().use { VaultBackupEncryptor.sha256Hex(it) }
                            val plainBytes = sourceFile.inputStream().use { input ->
                                encFile.outputStream().use { output ->
                                    VaultBackupEncryptor.encryptStream(input, output, chars)
                                }
                            }
                            totalPlain += plainBytes
                            totalEncrypted += encFile.length()

                            if (index == 0) {
                                sampleHash = encFile.inputStream().use { VaultBackupEncryptor.sha256Hex(it) }
                                wrongKeyRejected = runCatching {
                                    encFile.inputStream().use { input ->
                                        VaultBackupEncryptor.decryptStream(
                                            input,
                                            java.io.ByteArrayOutputStream(),
                                            wrongChars
                                        )
                                    }
                                }.isFailure
                            }

                            val decFile = File(tempDir, "item_$index.dec")
                            encFile.inputStream().use { input ->
                                decFile.outputStream().use { output ->
                                    VaultBackupEncryptor.decryptStream(input, output, chars)
                                }
                            }
                            val decHash = decFile.inputStream().use { VaultBackupEncryptor.sha256Hex(it) }
                            if (decHash != plainHash) allRoundTripOk = false
                            encFile.delete()
                            decFile.delete()
                        }
                    }
                } finally {
                    tempDir.deleteRecursively()
                    chars.fill('\u0000')
                    wrongChars.fill('\u0000')
                }

                EncryptedUploadTestReport(
                    fileCount = if (usedSample) 1 else activeFiles.size,
                    totalPlainBytes = totalPlain,
                    totalEncryptedBytes = totalEncrypted,
                    sampleCipherSha256 = sampleHash,
                    roundTripVerified = allRoundTripOk,
                    wrongPassphraseRejected = wrongKeyRejected,
                    durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
                    usedSamplePayload = usedSample
                )
            }
        }
}

class BrowseViewModel(
    private val repository: FolioRepository,
    private val settingsDataStore: SettingsDataStore,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val folderId: String? = savedStateHandle.get<String>("folderId")?.takeIf { it.isNotBlank() }

    private val _searchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_SEARCH) ?: "")
    private val _searchAllVault = MutableStateFlow(false)
    private val _isSelectionMode = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _breadcrumbs = MutableStateFlow<List<VaultItemEntity>>(emptyList())
    private val _currentFolder = MutableStateFlow<VaultItemEntity?>(null)

    private val folderItemsFlow = repository.observeItemsInFolder(folderId)
    private val allActiveFlow = repository.observeAllActiveItems()
    private val allFoldersFlow = repository.observeAllActiveFolders()
    private val trashRootsFlow = repository.observeTrashRoots()

    init {
        viewModelScope.launch {
            allFoldersFlow.collect {
                _currentFolder.value = folderId?.let { repository.getItem(it) }
                _breadcrumbs.value = repository.buildBreadcrumbs(folderId)
            }
        }
    }

    private val filterControlsFlow = combine(
        _searchQuery,
        _searchAllVault,
        _isSelectionMode,
        _selectedIds
    ) { query, allVault, selMode, selIds ->
        FilterControls(query, allVault, selMode, selIds)
    }

    private val dataFlow = combine(
        folderItemsFlow,
        allActiveFlow,
        allFoldersFlow,
        trashRootsFlow,
        _breadcrumbs
    ) { folderItems, allActive, allFolders, trashRoots, crumbs ->
        BrowseDataBundle(folderItems, allActive, allFolders, trashRoots.size, crumbs)
    }

    val uiState: StateFlow<BrowseUiState> = combine(
        dataFlow,
        filterControlsFlow,
        settingsDataStore.settingsFlow,
        _currentFolder
    ) { data, controls, settings, currentFolder ->
        val baseList = if (controls.searchQuery.isNotBlank() && controls.searchAllVault) {
            data.allActive
        } else {
            data.folderItems
        }

        val filtered = if (controls.searchQuery.isBlank()) {
            baseList
        } else {
            val q = controls.searchQuery.trim()
            baseList.filter { it.name.contains(q, ignoreCase = true) }
        }

        val sorted = Formatters.sortItems(filtered, settings.sortField, settings.sortDirection)
        val validSelection = controls.selectedIds.intersect(sorted.map { it.id }.toSet())

        BrowseUiState(
            folderId = folderId,
            currentFolder = currentFolder,
            breadcrumbs = data.breadcrumbs,
            items = sorted,
            allActiveFolders = data.allFolders,
            activeSiblingNames = data.folderItems.map { it.name },
            searchQuery = controls.searchQuery,
            searchAllVault = controls.searchAllVault,
            viewMode = settings.defaultViewMode,
            sortField = settings.sortField,
            sortDirection = settings.sortDirection,
            isSelectionMode = controls.isSelectionMode,
            selectedIds = validSelection,
            trashCount = data.trashCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowseUiState(folderId = folderId))

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        savedStateHandle[KEY_SEARCH] = query
    }

    fun onToggleSearchScope(allVault: Boolean) {
        _searchAllVault.value = allVault
    }

    fun setViewMode(mode: ViewMode) {
        viewModelScope.launch { settingsDataStore.setDefaultViewMode(mode) }
    }

    fun setSort(field: SortField, direction: SortDirection) {
        viewModelScope.launch { settingsDataStore.setSort(field, direction) }
    }

    fun enterSelectionMode(initialId: String? = null) {
        _isSelectionMode.value = true
        _selectedIds.value = initialId?.let { setOf(it) } ?: emptySet()
    }

    fun exitSelectionMode() {
        _isSelectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun toggleSelect(id: String) {
        val current = _selectedIds.value.toMutableSet()
        if (!current.add(id)) current.remove(id)
        _selectedIds.value = current
    }

    fun selectAll() {
        _selectedIds.value = uiState.value.items.map { it.id }.toSet()
    }

    suspend fun loadThumbnail(item: VaultItemEntity): File? = repository.getOrGenerateThumbnail(item)

    suspend fun getVirtualPath(item: VaultItemEntity): String = repository.buildVirtualPath(item)

    fun createFolder(name: String, colorTag: FolderColor, onResult: (Result<VaultItemEntity>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.createFolder(name, folderId, colorTag))
        }
    }

    fun createQuickNote(title: String, content: String, onResult: (Result<VaultItemEntity>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.createQuickNote(title, content, folderId))
        }
    }

    fun renameItem(id: String, newName: String, onResult: (Result<VaultItemEntity>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.renameItem(id, newName))
        }
    }

    fun updateFolderColor(id: String, color: FolderColor) {
        viewModelScope.launch {
            repository.updateFolderColor(id, color)
        }
    }

    fun toggleFavourite(ids: List<String>, makeFavourite: Boolean? = null) {
        viewModelScope.launch {
            repository.toggleFavourite(ids, makeFavourite)
        }
    }

    fun moveItems(ids: List<String>, targetParentId: String?, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.moveItems(ids, targetParentId)
            if (res.isSuccess) exitSelectionMode()
            onResult(res)
        }
    }

    fun copyItems(ids: List<String>, targetParentId: String?, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.copyItems(ids, targetParentId)
            if (res.isSuccess) exitSelectionMode()
            onResult(res)
        }
    }

    fun moveToTrash(ids: List<String>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.moveToTrash(ids)
            exitSelectionMode()
            onDone()
        }
    }

    private data class FilterControls(
        val searchQuery: String,
        val searchAllVault: Boolean,
        val isSelectionMode: Boolean,
        val selectedIds: Set<String>
    )

    private data class BrowseDataBundle(
        val folderItems: List<VaultItemEntity>,
        val allActive: List<VaultItemEntity>,
        val allFolders: List<VaultItemEntity>,
        val trashCount: Int,
        val breadcrumbs: List<VaultItemEntity>
    )

    companion object {
        private const val KEY_SEARCH = "browse_search_query"
    }
}

class FavouritesViewModel(
    private val repository: FolioRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _isSelectionMode = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<FavouritesUiState> = combine(
        repository.observeFavourites(),
        repository.observeAllActiveFolders(),
        settingsDataStore.settingsFlow,
        _searchQuery,
        _isSelectionMode,
        _selectedIds
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val favs = arr[0] as List<VaultItemEntity>
        @Suppress("UNCHECKED_CAST")
        val folders = arr[1] as List<VaultItemEntity>
        val settings = arr[2] as AppSettings
        val query = arr[3] as String
        val selMode = arr[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val selIds = arr[5] as Set<String>

        val filtered = if (query.isBlank()) favs else favs.filter { it.name.contains(query.trim(), ignoreCase = true) }
        val sorted = Formatters.sortItems(filtered, settings.sortField, settings.sortDirection)
        val validSelection = selIds.intersect(sorted.map { it.id }.toSet())

        FavouritesUiState(
            items = sorted,
            allActiveFolders = folders,
            searchQuery = query,
            viewMode = settings.defaultViewMode,
            sortField = settings.sortField,
            sortDirection = settings.sortDirection,
            isSelectionMode = selMode,
            selectedIds = validSelection
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FavouritesUiState())

    fun onSearchQueryChange(q: String) {
        _searchQuery.value = q
    }

    fun setViewMode(mode: ViewMode) {
        viewModelScope.launch { settingsDataStore.setDefaultViewMode(mode) }
    }

    fun setSort(field: SortField, direction: SortDirection) {
        viewModelScope.launch { settingsDataStore.setSort(field, direction) }
    }

    fun enterSelectionMode(initialId: String? = null) {
        _isSelectionMode.value = true
        _selectedIds.value = initialId?.let { setOf(it) } ?: emptySet()
    }

    fun exitSelectionMode() {
        _isSelectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun toggleSelect(id: String) {
        val next = _selectedIds.value.toMutableSet()
        if (!next.add(id)) next.remove(id)
        _selectedIds.value = next
    }

    fun selectAll() {
        _selectedIds.value = uiState.value.items.map { it.id }.toSet()
    }

    suspend fun loadThumbnail(item: VaultItemEntity): File? = repository.getOrGenerateThumbnail(item)

    suspend fun getVirtualPath(item: VaultItemEntity): String = repository.buildVirtualPath(item)

    fun toggleFavourite(ids: List<String>, makeFavourite: Boolean? = null) {
        viewModelScope.launch { repository.toggleFavourite(ids, makeFavourite) }
    }

    fun renameItem(id: String, newName: String, onResult: (Result<VaultItemEntity>) -> Unit) {
        viewModelScope.launch { onResult(repository.renameItem(id, newName)) }
    }

    fun updateFolderColor(id: String, color: FolderColor) {
        viewModelScope.launch { repository.updateFolderColor(id, color) }
    }

    fun moveItems(ids: List<String>, targetParentId: String?, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.moveItems(ids, targetParentId)
            if (res.isSuccess) exitSelectionMode()
            onResult(res)
        }
    }

    fun copyItems(ids: List<String>, targetParentId: String?, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.copyItems(ids, targetParentId)
            if (res.isSuccess) exitSelectionMode()
            onResult(res)
        }
    }

    fun moveToTrash(ids: List<String>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.moveToTrash(ids)
            exitSelectionMode()
            onDone()
        }
    }
}

class TrashViewModel(
    private val repository: FolioRepository
) : ViewModel() {

    val uiState: StateFlow<TrashUiState> = combine(
        repository.observeTrashRoots(),
        repository.observeAllTrashed()
    ) { roots, allTrashed ->
        TrashUiState(
            trashRoots = roots,
            totalItemCount = allTrashed.size,
            totalBytes = allTrashed.filter { !it.isFolder }.sumOf { it.sizeBytes }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrashUiState())

    suspend fun loadThumbnail(item: VaultItemEntity): File? = repository.getOrGenerateThumbnail(item)

    fun restore(ids: List<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.restoreFromTrash(ids)
            onDone()
        }
    }

    fun deletePermanently(ids: List<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deletePermanently(ids)
            onDone()
        }
    }

    fun emptyTrash(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.emptyTrash()
            onDone()
        }
    }
}

class PreviewViewModel(
    private val repository: FolioRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val itemId: String = checkNotNull(savedStateHandle.get<String>("itemId"))

    private val _item = MutableStateFlow<VaultItemEntity?>(null)
    val item: StateFlow<VaultItemEntity?> = _item.asStateFlow()

    private val _contentState = MutableStateFlow<PreviewContentState>(PreviewContentState.Loading)
    val contentState: StateFlow<PreviewContentState> = _contentState.asStateFlow()

    private val _virtualPath = MutableStateFlow("Folio Vault")
    val virtualPath: StateFlow<String> = _virtualPath.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _contentState.value = PreviewContentState.Loading
            val entity = repository.getItem(itemId)
            _item.value = entity
            if (entity == null) {
                _contentState.value = PreviewContentState.MissingOrCorrupt("This file could not be found in the vault.")
                return@launch
            }
            _virtualPath.value = repository.buildVirtualPath(entity)

            val file = repository.resolveVaultFile(entity)
            if (file == null || !file.exists()) {
                _contentState.value = PreviewContentState.MissingOrCorrupt(
                    "The underlying private file is missing or was removed."
                )
                return@launch
            }

            _contentState.value = when (entity.fileCategory()) {
                FileCategory.IMAGE -> PreviewContentState.Image(file)
                FileCategory.PDF -> PreviewContentState.Pdf(file)
                FileCategory.TEXT -> readTextPreview(file)
                FileCategory.AUDIO -> PreviewContentState.Media(file, isVideo = false)
                FileCategory.VIDEO -> PreviewContentState.Media(file, isVideo = true)
                FileCategory.OTHER, FileCategory.FOLDER -> PreviewContentState.Unsupported(entity)
            }
        }
    }

    private suspend fun readTextPreview(file: File): PreviewContentState = withContext(Dispatchers.IO) {
        runCatching {
            val maxBytes = 512 * 1024 // 512 KB safe inline reader cap
            val length = file.length()
            if (length == 0L) {
                return@runCatching PreviewContentState.Text("", isTruncated = false)
            }
            file.inputStream().bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = CharArray(maxBytes)
                val readCount = reader.read(buffer, 0, maxBytes)
                val text = if (readCount > 0) String(buffer, 0, readCount) else ""
                val hasMore = reader.read() != -1
                PreviewContentState.Text(text, isTruncated = hasMore)
            }
        }.getOrElse {
            PreviewContentState.MissingOrCorrupt("Unable to read text file content.")
        }
    }

    fun toggleFavourite() {
        val current = _item.value ?: return
        viewModelScope.launch {
            repository.toggleFavourite(listOf(current.id))
            _item.value = repository.getItem(current.id)
        }
    }
}

object FolioViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val app = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FolioApplication
        val container = app.container
        val handle = extras.createSavedStateHandle()
        return when {
            modelClass.isAssignableFrom(VaultSharedViewModel::class.java) ->
                VaultSharedViewModel(
                    container.repository,
                    container.settingsDataStore,
                    container.cloudSyncProvider
                ) as T
            modelClass.isAssignableFrom(BrowseViewModel::class.java) ->
                BrowseViewModel(container.repository, container.settingsDataStore, handle) as T
            modelClass.isAssignableFrom(FavouritesViewModel::class.java) ->
                FavouritesViewModel(container.repository, container.settingsDataStore) as T
            modelClass.isAssignableFrom(TrashViewModel::class.java) ->
                TrashViewModel(container.repository) as T
            modelClass.isAssignableFrom(PreviewViewModel::class.java) ->
                PreviewViewModel(container.repository, handle) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
