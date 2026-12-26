package com.homegoods.tracker.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SyncStatus(
    val isConfigured: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long? = null,
    val message: String = "Offline-only mode. Sync can be connected later."
)

/**
 * Abstraction for optional cloud or LAN sync between phones later.
 * All Room entities already carry uuid, updatedAt, isSynced, and isDeleted.
 */
interface SyncGateway {
    val status: Flow<SyncStatus>
    suspend fun syncNow(): Result<SyncStatus>
}

class OfflineOnlySyncGateway : SyncGateway {
    private val _status = MutableStateFlow(SyncStatus())
    override val status: Flow<SyncStatus> = _status.asStateFlow()

    override suspend fun syncNow(): Result<SyncStatus> {
        val current = SyncStatus(
            isConfigured = false,
            isSyncing = false,
            lastSyncedAt = null,
            message = "All data is saved safely on this phone. Cloud sync is ready to plug in when needed."
        )
        _status.value = current
        return Result.success(current)
    }
}
