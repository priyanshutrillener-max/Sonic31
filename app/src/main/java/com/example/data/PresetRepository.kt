package com.example.data

import com.example.model.BuiltInPresets
import com.example.model.EqState
import com.example.model.IsoFrequencies
import kotlinx.coroutines.flow.Flow

class PresetRepository(private val presetDao: PresetDao) {
    val allPresets: Flow<List<PresetEntity>> = presetDao.observeAll()

    suspend fun ensureBuiltInsSeeded() {
        if (presetDao.countBuiltIn() >= BuiltInPresets.all.size) return
        val entities = BuiltInPresets.all.mapIndexed { idx, seed ->
            PresetEntity(
                name = seed.name,
                description = seed.description,
                bandsEncoded = IsoFrequencies.encodeBands(seed.bands),
                bassBoost = seed.bassBoost,
                trebleBoost = seed.trebleBoost,
                preAmpDb = seed.preAmpDb,
                spatialEnabled = seed.spatialEnabled,
                isBuiltIn = true,
                createdAt = (BuiltInPresets.all.size - idx).toLong()
            )
        }
        presetDao.insertAll(entities)
    }

    suspend fun saveCustomPreset(
        name: String,
        description: String,
        state: EqState
    ): Long {
        val cleanName = name.trim().take(40).ifBlank { "Custom Curve" }
        val entity = PresetEntity(
            name = cleanName,
            description = description.trim().ifBlank { "Custom 31-band curve" },
            bandsEncoded = IsoFrequencies.encodeBands(state.bands),
            bassBoost = state.bassBoost.coerceIn(0f, 1f),
            trebleBoost = state.trebleBoost.coerceIn(0f, 1f),
            preAmpDb = state.preAmpDb.coerceIn(-12f, 12f),
            spatialEnabled = state.spatialEnabled,
            isBuiltIn = false,
            createdAt = System.currentTimeMillis()
        )
        return presetDao.insert(entity)
    }

    suspend fun renameCustomPreset(id: Int, newName: String) {
        val trimmed = newName.trim().take(40)
        if (trimmed.isNotEmpty()) {
            presetDao.renamePreset(id, trimmed)
        }
    }

    suspend fun deleteCustomPreset(id: Int) {
        presetDao.deleteCustomPreset(id)
    }
}
