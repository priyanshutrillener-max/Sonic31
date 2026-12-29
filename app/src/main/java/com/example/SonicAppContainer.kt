package com.example

import android.content.Context
import com.example.ai.GeminiPresetTuner
import com.example.audio.SonicAudioEngine
import com.example.data.PresetDatabase
import com.example.data.PresetRepository
import com.example.data.SonicPreferences
import com.example.model.EqState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class SonicAppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext

    val preferences = SonicPreferences(appContext)
    val audioEngine = SonicAudioEngine(appContext)
    private val database = PresetDatabase.getInstance(appContext)
    val presetRepository = PresetRepository(database.presetDao())
    val aiTuner = GeminiPresetTuner()

    private val _externalStateUpdates = MutableSharedFlow<EqState>(extraBufferCapacity = 4)
    val externalStateUpdates: SharedFlow<EqState> = _externalStateUpdates.asSharedFlow()

    fun notifyExternalStateChange(state: EqState) {
        _externalStateUpdates.tryEmit(state)
    }

    companion object {
        @Volatile
        private var instance: SonicAppContainer? = null

        fun getInstance(context: Context): SonicAppContainer {
            return instance ?: synchronized(this) {
                instance ?: SonicAppContainer(context).also { instance = it }
            }
        }
    }
}
