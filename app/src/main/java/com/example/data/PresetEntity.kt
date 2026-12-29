package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.IsoFrequencies

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val bandsEncoded: String,
    val bassBoost: Float,
    val trebleBoost: Float = 0f,
    val preAmpDb: Float = 0f,
    val spatialEnabled: Boolean,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun decodedBands(): List<Float> = IsoFrequencies.decodeBands(bandsEncoded)
}
