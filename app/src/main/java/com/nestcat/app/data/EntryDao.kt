package com.nestcat.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Query("SELECT * FROM entries WHERE dateKey = :dateKey ORDER BY createdAt ASC")
    fun entriesForDate(dateKey: String): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries ORDER BY dateKey DESC, createdAt ASC")
    fun allEntries(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun byId(id: Long): EntryEntity?

    @Query("SELECT * FROM entries ORDER BY createdAt ASC LIMIT 1")
    suspend fun firstEntry(): EntryEntity?

    @Query("SELECT * FROM entries ORDER BY updatedAt ASC")
    suspend fun allEntriesOnce(): List<EntryEntity>

    @Query("SELECT * FROM entries WHERE syncId = :syncId LIMIT 1")
    suspend fun bySyncId(syncId: String): EntryEntity?

    /** 老数据补 syncId(每次启动幂等执行) */
    @Query("UPDATE entries SET syncId = lower(hex(randomblob(16))) WHERE syncId = ''")
    suspend fun backfillSyncIds()

    @Query("DELETE FROM entries WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("SELECT COUNT(*) FROM entries")
    suspend fun count(): Int

    @Insert
    suspend fun insert(entry: EntryEntity): Long

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM entries")
    suspend fun clearAll()
}
