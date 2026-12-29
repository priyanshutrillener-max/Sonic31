package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY isBuiltIn DESC, createdAt DESC")
    fun observeAll(): Flow<List<PresetEntity>>

    @Query("SELECT COUNT(*) FROM presets WHERE isBuiltIn = 1")
    suspend fun countBuiltIn(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: PresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<PresetEntity>)

    @Update
    suspend fun update(preset: PresetEntity)

    @Query("UPDATE presets SET name = :newName WHERE id = :id AND isBuiltIn = 0")
    suspend fun renamePreset(id: Int, newName: String)

    @Query("DELETE FROM presets WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomPreset(id: Int)
}
