package com.folio.vault.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vault_items",
    indices = [
        Index(value = ["parentId"]),
        Index(value = ["isTrashed"]),
        Index(value = ["isFavourite"])
    ]
)
data class VaultItemEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val parentId: String? = null,
    val isFolder: Boolean,
    val storageKey: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val colorTag: String? = null,
    val isFavourite: Boolean = false,
    val isTrashed: Boolean = false,
    val originalParentId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val trashedAt: Long? = null
)
