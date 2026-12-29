package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SonicAppContainer
import com.example.audio.SonicAudioService
import com.example.data.PresetEntity
import com.example.model.AiPresetResponse
import com.example.model.AudioEngineStatus
import com.example.model.EqState
import com.example.model.IsoFrequencies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SonicViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data object Streaming : AiUiState
    data class Error(val message: String, val lastPrompt: String) : AiUiState
}

data class AiTuneMessage(
    val id: Long = System.nanoTime(),
    val userPrompt: String,
    val preset: AiPresetResponse,
    val isApplied: Boolean = false,
    val isSaved: Boolean = false
)

class SonicViewModel(application: Application) : AndroidViewModel(application) {
    private val container = SonicAppContainer.getInstance(application)
    private val appContext = application.applicationContext

    private val _eqState = MutableStateFlow(container.preferences.loadEqState())
    val eqState: StateFlow<EqState> = _eqState.asStateFlow()

    private val undoStack = ArrayDeque<EqState>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    val presets: StateFlow<List<PresetEntity>> = container.presetRepository.allPresets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val engineStatus: StateFlow<AudioEngineStatus> = container.audioEngine.status
    val serviceRunning: StateFlow<Boolean> = SonicAudioService.isRunning

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiTuneMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiTuneMessage>> = _aiMessages.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        container.audioEngine.initialize()
        container.audioEngine.applyState(_eqState.value)

        viewModelScope.launch {
            container.presetRepository.ensureBuiltInsSeeded()
        }

        // Sync UI immediately if the user toggles Bypass from the Foreground Service notification
        viewModelScope.launch {
            container.externalStateUpdates.collect { externalState ->
                _eqState.value = externalState
            }
        }
    }

    private fun pushUndoSnapshot() {
        if (undoStack.size >= 20) undoStack.removeFirst()
        undoStack.addLast(_eqState.value)
        _canUndo.value = undoStack.isNotEmpty()
    }

    private fun commitEqState(newState: EqState, updateNotification: Boolean = false) {
        _eqState.value = newState
        container.preferences.saveEqState(newState)
        container.audioEngine.applyState(newState)
        if (updateNotification) {
            SonicAudioService.updateNotification(appContext)
        }
    }

    fun startBackgroundService() {
        runCatching { SonicAudioService.start(appContext) }
            .onFailure { Log.w(TAG, "Unable to start foreground service", it) }
    }

    fun stopBackgroundService() {
        SonicAudioService.stop(appContext)
    }

    fun toggleMasterEnabled() {
        val current = _eqState.value
        val next = current.copy(isEnabled = !current.isEnabled)
        commitEqState(next, updateNotification = true)
    }

    fun updateBandGain(index: Int, gainDb: Float, recordUndo: Boolean = false) {
        if (index !in 0 until IsoFrequencies.BAND_COUNT) return
        if (recordUndo) pushUndoSnapshot()
        val current = _eqState.value
        val clamped = IsoFrequencies.clampGain(gainDb)
        if (current.bands[index] == clamped) return
        val updatedBands = current.bands.toMutableList().apply { set(index, clamped) }
        commitEqState(
            current.copy(bands = updatedBands, activePresetName = "Custom"),
            updateNotification = current.activePresetName != "Custom"
        )
    }

    fun captureUndoBeforeDrag() {
        pushUndoSnapshot()
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        commitEqState(prev, updateNotification = true)
    }

    fun flattenBands() {
        pushUndoSnapshot()
        commitEqState(
            _eqState.value.copy(
                bands = IsoFrequencies.flatBands(),
                activePresetName = "Flat"
            ),
            updateNotification = true
        )
        _toastMessage.value = "All 31 bands reset to 0.0 dB"
    }

    fun invertBands() {
        pushUndoSnapshot()
        val current = _eqState.value
        val inverted = current.bands.map { IsoFrequencies.clampGain(-it) }
        commitEqState(
            current.copy(bands = inverted, activePresetName = "Inverted"),
            updateNotification = true
        )
    }

    fun updatePreAmp(db: Float) {
        val clamped = ((db.coerceIn(-12f, 12f)) * 10f).toInt() / 10f
        commitEqState(_eqState.value.copy(preAmpDb = clamped))
    }

    fun updateBassBoost(amount: Float) {
        commitEqState(_eqState.value.copy(bassBoost = amount.coerceIn(0f, 1f)))
    }

    fun updateTrebleBoost(amount: Float) {
        commitEqState(_eqState.value.copy(trebleBoost = amount.coerceIn(0f, 1f)))
    }

    fun toggleLimiter() {
        val current = _eqState.value
        commitEqState(current.copy(limiterEnabled = !current.limiterEnabled))
    }

    fun toggleSpatial() {
        val current = _eqState.value
        commitEqState(
            current.copy(spatialEnabled = !current.spatialEnabled),
            updateNotification = true
        )
    }

    fun updateSpatialIntensity(intensity: Float) {
        commitEqState(_eqState.value.copy(spatialIntensity = intensity.coerceIn(0f, 1f)))
    }

    fun applyPreset(preset: PresetEntity) {
        pushUndoSnapshot()
        val next = _eqState.value.copy(
            isEnabled = true,
            bands = preset.decodedBands(),
            bassBoost = preset.bassBoost.coerceIn(0f, 1f),
            trebleBoost = preset.trebleBoost.coerceIn(0f, 1f),
            preAmpDb = preset.preAmpDb.coerceIn(-12f, 12f),
            spatialEnabled = preset.spatialEnabled,
            activePresetName = preset.name
        )
        commitEqState(next, updateNotification = true)
        _toastMessage.value = "Applied \"${preset.name}\""
    }

    fun saveCurrentAsPreset(name: String, description: String = "Custom 31-band curve") {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "Custom Curve" }
            container.presetRepository.saveCustomPreset(cleanName, description, _eqState.value)
            commitEqState(_eqState.value.copy(activePresetName = cleanName), updateNotification = true)
            _toastMessage.value = "Saved \"$cleanName\""
        }
    }

    fun renameCustomPreset(id: Int, newName: String) {
        viewModelScope.launch {
            val clean = newName.trim()
            if (clean.isEmpty()) return@launch
            container.presetRepository.renameCustomPreset(id, clean)
            _toastMessage.value = "Renamed to \"$clean\""
        }
    }

    fun deleteCustomPreset(preset: PresetEntity) {
        viewModelScope.launch {
            container.presetRepository.deleteCustomPreset(preset.id)
            _toastMessage.value = "Deleted \"${preset.name}\""
        }
    }

    fun requestAiTune(prompt: String, autoApply: Boolean = true) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        if (_aiUiState.value is AiUiState.Loading || _aiUiState.value is AiUiState.Streaming) return

        viewModelScope.launch {
            _aiUiState.value = AiUiState.Loading
            try {
                val result = container.aiTuner.generatePreset(
                    userPrompt = trimmed,
                    onPartialProgress = {
                        _aiUiState.value = AiUiState.Streaming
                    }
                )
                if (autoApply) {
                    applyAiPresetInternal(result)
                }
                val entry = AiTuneMessage(
                    userPrompt = trimmed,
                    preset = result,
                    isApplied = autoApply
                )
                _aiMessages.value = _aiMessages.value + entry
                _aiUiState.value = AiUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI preset tuning timed out", e)
                _aiUiState.value = AiUiState.Error(
                    message = "Request timed out. Please try again.",
                    lastPrompt = trimmed
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI preset tuning failed", e)
                _aiUiState.value = AiUiState.Error(
                    message = e.localizedMessage ?: "Failed to generate AI EQ curve.",
                    lastPrompt = trimmed
                )
            }
        }
    }

    private fun applyAiPresetInternal(preset: AiPresetResponse) {
        pushUndoSnapshot()
        val maxBoost = preset.bands.maxOrNull() ?: 0f
        // Automatically tuck pre-amp slightly if AI pushes big positive peaks to preserve headroom
        val smartPreAmp = if (maxBoost > 4.5f) {
            -((maxBoost - 3.5f).coerceAtMost(5.0f))
        } else {
            0f
        }
        val next = _eqState.value.copy(
            isEnabled = true,
            bands = IsoFrequencies.normalizeBands(preset.bands),
            bassBoost = preset.bassBoost.coerceIn(0f, 1f),
            preAmpDb = ((smartPreAmp * 10f).toInt() / 10f),
            spatialEnabled = preset.spatialSound,
            activePresetName = preset.presetName
        )
        commitEqState(next, updateNotification = true)
    }

    fun applyAiMessage(messageId: Long) {
        val target = _aiMessages.value.find { it.id == messageId } ?: return
        applyAiPresetInternal(target.preset)
        _aiMessages.value = _aiMessages.value.map { msg ->
            msg.copy(isApplied = msg.id == messageId)
        }
        _toastMessage.value = "Applied AI preset \"${target.preset.presetName}\""
    }

    fun saveAiMessageToPresets(messageId: Long) {
        val target = _aiMessages.value.find { it.id == messageId } ?: return
        viewModelScope.launch {
            val stateFromAi = _eqState.value.copy(
                bands = IsoFrequencies.normalizeBands(target.preset.bands),
                bassBoost = target.preset.bassBoost.coerceIn(0f, 1f),
                spatialEnabled = target.preset.spatialSound,
                activePresetName = target.preset.presetName
            )
            container.presetRepository.saveCustomPreset(
                name = target.preset.presetName,
                description = target.preset.description,
                state = stateFromAi
            )
            _aiMessages.value = _aiMessages.value.map { msg ->
                if (msg.id == messageId) msg.copy(isSaved = true) else msg
            }
            _toastMessage.value = "Saved \"${target.preset.presetName}\" to Presets"
        }
    }

    fun clearAiError() {
        if (_aiUiState.value is AiUiState.Error) {
            _aiUiState.value = AiUiState.Idle
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }
}
