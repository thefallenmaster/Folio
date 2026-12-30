package com.folio.vault

import android.content.Context
import com.folio.vault.data.local.FileVaultStorageManager
import com.folio.vault.data.local.FolioDatabase
import com.folio.vault.data.local.ThumbnailGenerator
import com.folio.vault.data.repository.FolioRepository
import com.folio.vault.data.repository.SettingsDataStore
import com.folio.vault.data.sync.CloudSyncProvider
import com.folio.vault.data.sync.GoogleDriveSyncStub

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: FolioDatabase by lazy {
        FolioDatabase.getInstance(appContext)
    }

    val storageManager: FileVaultStorageManager by lazy {
        FileVaultStorageManager(appContext)
    }

    val thumbnailGenerator: ThumbnailGenerator by lazy {
        ThumbnailGenerator(appContext, storageManager)
    }

    val repository: FolioRepository by lazy {
        FolioRepository(
            dao = database.vaultDao(),
            storageManager = storageManager,
            thumbnailGenerator = thumbnailGenerator
        )
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val cloudSyncProvider: CloudSyncProvider by lazy {
        GoogleDriveSyncStub()
    }
}
