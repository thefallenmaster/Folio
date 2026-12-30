package com.folio.vault.data.sync

import kotlinx.coroutines.flow.StateFlow

sealed interface SyncStatus {
    data object Disconnected : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val lastSyncedAt: Long) : SyncStatus
    data class Unavailable(val reason: String) : SyncStatus
}

interface CloudSyncProvider {
    val providerName: String
    val isAvailable: Boolean
    val syncStatus: StateFlow<SyncStatus>

    suspend fun triggerSync(): Result<Unit>
    suspend fun disconnect()
}
