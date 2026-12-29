package com.example.data

import android.content.Context
import com.example.model.EqState
import com.example.model.IsoFrequencies

private const val PREFS_NAME = "sonic31_eq_state"
private const val KEY_ENABLED = "eq_enabled"
private const val KEY_BANDS = "eq_bands"
private const val KEY_PREAMP = "eq_preamp"
private const val KEY_BASS = "eq_bass_boost"
private const val KEY_TREBLE = "eq_treble_boost"
private const val KEY_LIMITER = "eq_limiter"
private const val KEY_SPATIAL = "eq_spatial_enabled"
private const val KEY_SPATIAL_INTENSITY = "eq_spatial_intensity"
private const val KEY_ACTIVE_PRESET = "eq_active_preset"

class SonicPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadEqState(): EqState {
        val bandsRaw = prefs.getString(KEY_BANDS, "").orEmpty()
        return EqState(
            isEnabled = prefs.getBoolean(KEY_ENABLED, true),
            bands = IsoFrequencies.decodeBands(bandsRaw),
            preAmpDb = prefs.getFloat(KEY_PREAMP, 0f).coerceIn(-12f, 12f),
            bassBoost = prefs.getFloat(KEY_BASS, 0f).coerceIn(0f, 1f),
            trebleBoost = prefs.getFloat(KEY_TREBLE, 0f).coerceIn(0f, 1f),
            limiterEnabled = prefs.getBoolean(KEY_LIMITER, true),
            spatialEnabled = prefs.getBoolean(KEY_SPATIAL, false),
            spatialIntensity = prefs.getFloat(KEY_SPATIAL_INTENSITY, 0.55f).coerceIn(0f, 1f),
            activePresetName = prefs.getString(KEY_ACTIVE_PRESET, "Flat") ?: "Flat"
        )
    }

    fun saveEqState(state: EqState) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, state.isEnabled)
            .putString(KEY_BANDS, IsoFrequencies.encodeBands(state.bands))
            .putFloat(KEY_PREAMP, state.preAmpDb)
            .putFloat(KEY_BASS, state.bassBoost)
            .putFloat(KEY_TREBLE, state.trebleBoost)
            .putBoolean(KEY_LIMITER, state.limiterEnabled)
            .putBoolean(KEY_SPATIAL, state.spatialEnabled)
            .putFloat(KEY_SPATIAL_INTENSITY, state.spatialIntensity)
            .putString(KEY_ACTIVE_PRESET, state.activePresetName)
            .apply()
    }
}
