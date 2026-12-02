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

    @Insert
    suspend fun insert(entry: EntryEntity): Long

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
