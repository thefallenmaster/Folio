package com.folio.vault.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    @Query(
        """
        SELECT * FROM vault_items
        WHERE isTrashed = 0
          AND ((:parentId IS NULL AND parentId IS NULL) OR parentId = :parentId)
        ORDER BY isFolder DESC, name COLLATE NOCASE ASC
        """
    )
    fun observeItemsInFolder(parentId: String?): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 0 ORDER BY isFolder DESC, name COLLATE NOCASE ASC")
    fun observeAllActiveItems(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 0 AND isFolder = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeAllActiveFolders(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 0 AND isFavourite = 1 ORDER BY isFolder DESC, updatedAt DESC")
    fun observeFavourites(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 1 AND parentId IS NULL ORDER BY trashedAt DESC")
    fun observeTrashRoots(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 1")
    fun observeAllTrashed(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VaultItemEntity?

    @Query("SELECT * FROM vault_items WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 0 AND parentId = :parentId")
    suspend fun getActiveChildren(parentId: String): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 1 AND parentId = :parentId")
    suspend fun getTrashedChildren(parentId: String): List<VaultItemEntity>

    @Query(
        """
        SELECT name FROM vault_items
        WHERE isTrashed = 0
          AND ((:parentId IS NULL AND parentId IS NULL) OR parentId = :parentId)
        """
    )
    suspend fun getActiveSiblingNames(parentId: String?): List<String>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 1")
    suspend fun getAllTrashedOnce(): List<VaultItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VaultItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VaultItemEntity>)

    @Update
    suspend fun update(item: VaultItemEntity)

    @Update
    suspend fun updateAll(items: List<VaultItemEntity>)

    @Query("DELETE FROM vault_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
