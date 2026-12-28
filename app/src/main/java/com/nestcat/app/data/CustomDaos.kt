package com.nestcat.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomStickerDao {

    @Query("SELECT * FROM custom_stickers ORDER BY createdAt ASC")
    fun all(): Flow<List<CustomStickerEntity>>

    @Query("SELECT * FROM custom_stickers ORDER BY createdAt ASC")
    suspend fun allOnce(): List<CustomStickerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CustomStickerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CustomStickerEntity>)

    @Query("DELETE FROM custom_stickers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM custom_stickers")
    suspend fun clear()
}

@Dao
interface CustomPaperDao {

    @Query("SELECT * FROM custom_papers ORDER BY createdAt ASC")
    fun all(): Flow<List<CustomPaperEntity>>

    @Query("SELECT * FROM custom_papers ORDER BY createdAt ASC")
    suspend fun allOnce(): List<CustomPaperEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CustomPaperEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CustomPaperEntity>)

    @Query("DELETE FROM custom_papers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM custom_papers")
    suspend fun clear()
}

@Dao
interface SyncTombstoneDao {

    @Query("SELECT * FROM sync_tombstones")
    suspend fun allOnce(): List<SyncTombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SyncTombstoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SyncTombstoneEntity>)

    @Query("DELETE FROM sync_tombstones WHERE syncId = :syncId")
    suspend fun deleteById(syncId: String)

    @Query("DELETE FROM sync_tombstones")
    suspend fun clear()
}
