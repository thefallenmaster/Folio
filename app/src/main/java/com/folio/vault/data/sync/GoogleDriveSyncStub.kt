package com.folio.vault.data.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline-safe stub for future Google Drive REST API v3 encrypted backup integration.
 * Keeps UI and Settings decoupled via [CloudSyncProvider] without requiring Google Play Services,
 * OAuth credentials, or network permissions.
 */
class GoogleDriveSyncStub : CloudSyncProvider {
    override val providerName: String = "Google Drive"
    override val isAvailable: Boolean = false

    private val _syncStatus = MutableStateFlow<SyncStatus>(
        SyncStatus.Unavailable("Google Drive Sync is coming soon.")
    )
    override val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    override suspend fun triggerSync(): Result<Unit> {
        return Result.failure(
            UnsupportedOperationException("Google Drive Sync is not available in this offline release.")
        )
    }

    override suspend fun disconnect() {
        _syncStatus.value = SyncStatus.Unavailable("Google Drive Sync is coming soon.")
    }
}
