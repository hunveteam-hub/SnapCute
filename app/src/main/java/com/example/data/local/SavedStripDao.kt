package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedStripDao {
    @Query("SELECT * FROM saved_strips ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedStripEntity>>

    @Query("SELECT * FROM saved_strips WHERE layoutId = :layoutId ORDER BY createdAt DESC")
    fun observeByLayout(layoutId: String): Flow<List<SavedStripEntity>>

    @Query("SELECT * FROM saved_strips WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavedStripEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedStripEntity): Long

    @Update
    suspend fun update(entity: SavedStripEntity)

    @Query("DELETE FROM saved_strips WHERE id = :id")
    suspend fun deleteById(id: Long)
}
