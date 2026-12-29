package com.example.ai

import android.util.Log
import com.example.model.AiPresetResponse
import com.example.model.IsoFrequencies
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiPresetTuner"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiPresetTuner {

    private val presetSchema = Schema.obj(
        properties = mapOf(
            "preset_name" to Schema.string(
                description = "Short, evocative preset title (2-4 words)."
            ),
            "description" to Schema.string(
                description = "Concise acoustic summary explaining why this 31-band curve fits the user's request."
            ),
            "bands" to Schema.array(
                items = Schema.double(
                    description = "Gain in dB between -12.0 and +12.0."
                ),
                description = "Exactly 31 float gain values in dB for ISO 1/3-octave frequencies in exact order: 20, 25, 31.5, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400, 500, 630, 800, 1k, 1.25k, 1.6k, 2k, 2.5k, 3.15k, 4k, 5k, 6.3k, 8k, 10k, 12.5k, 16k, 20k Hz."
            ),
            "bass_boost" to Schema.double(
                description = "Bass boost intensity float from 0.0 to 1.0."
            ),
            "spatial_sound" to Schema.boolean(
                description = "True to enable 3D spatial sound/virtualizer, false otherwise."
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are Sonic31's master acoustic mastering engineer. " +
                "Given a user's listening goal, craft a musical, phase-coherent, smooth 31-band ISO graphic equalizer preset. " +
                "The 'bands' array MUST contain EXACTLY 31 numbers from -12.0 to +12.0 corresponding to: " +
                "20, 25, 31.5, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400, 500, 630, 800, " +
                "1k, 1.25k, 1.6k, 2k, 2.5k, 3.15k, 4k, 5k, 6.3k, 8k, 10k, 12.5k, 16k, 20k Hz. " +
                "Keep transitions between adjacent bands smooth and avoid harsh spikes unless requested. " +
                "Keep bass_boost between 0.0 and 1.0. Set spatial_sound true for immersive/wide/cinematic/gaming/club requests."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = presetSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generatePreset(
        userPrompt: String,
        onPartialProgress: () -> Unit = {}
    ): AiPresetResponse {
        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            var emittedProgress = false
            model.generateContentStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    if (!emittedProgress) {
                        emittedProgress = true
                        onPartialProgress()
                    }
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        val json = JSONObject(rawJson)
        val presetName = json.getString("preset_name").trim().ifBlank { "AI Tuned Curve" }
        val description = json.getString("description").trim()
        val bandsArray = json.getJSONArray("bands")
        val rawBands = (0 until bandsArray.length()).map { idx ->
            bandsArray.getDouble(idx).toFloat()
        }
        val normalizedBands = IsoFrequencies.normalizeBands(rawBands)
        val bassBoost = json.optDouble("bass_boost", 0.0).toFloat().coerceIn(0f, 1f)
        val spatialSound = json.optBoolean("spatial_sound", false)

        return AiPresetResponse(
            presetName = presetName,
            description = description,
            bands = normalizedBands,
            bassBoost = bassBoost,
            spatialSound = spatialSound
        )
    }
}
