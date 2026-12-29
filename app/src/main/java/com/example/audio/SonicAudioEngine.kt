package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.example.model.AudioEngineStatus
import com.example.model.EqState
import com.example.model.IsoFrequencies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

private const val TAG = "SonicAudioEngine"
private const val GLOBAL_SESSION_ID = 0
private const val EFFECT_PRIORITY = 0

/**
 * Manages system-wide audio processing on audio session 0 using Android's
 * DynamicsProcessing API (API 28+) with graceful fallback to Equalizer/BassBoost
 * and optional 3D spatialization via Virtualizer + system Spatializer status.
 */
class SonicAudioEngine(private val context: Context) {

    private var dynamicsProcessing: DynamicsProcessing? = null
    private var fallbackEqualizer: Equalizer? = null
    private var fallbackBassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    private var isInitialized = false
    private val lock = Any()

    private val _status = MutableStateFlow<AudioEngineStatus>(
        AudioEngineStatus.Unavailable("Initializing audio engine…")
    )
    val status: StateFlow<AudioEngineStatus> = _status.asStateFlow()

    /** Pre-computed monotonically increasing upper cutoff frequencies for 31 ISO bands. */
    private val cutoffFrequencies: FloatArray = FloatArray(IsoFrequencies.BAND_COUNT) { idx ->
        val freqs = IsoFrequencies.frequenciesHz
        if (idx < freqs.lastIndex) {
            sqrt(freqs[idx] * freqs[idx + 1])
        } else {
            20000f
        }
    }

    fun initialize() {
        synchronized(lock) {
            if (isInitialized) return
            val spatialInfo = inspectSpatializerCapability()

            // Attach Virtualizer for optional 3D widening on global session 0
            virtualizer = tryCreateVirtualizer()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val dp = tryCreateDynamicsProcessing()
                if (dp != null) {
                    dynamicsProcessing = dp
                    isInitialized = true
                    _status.value = AudioEngineStatus.ActiveGlobal(
                        engineName = "DynamicsProcessing · 31-Band · Session 0",
                        spatialCapability = spatialInfo
                    )
                    Log.i(TAG, "DynamicsProcessing attached globally on session 0.")
                    return
                }
            }

            // Fallback path for API < 28 or restricted global DynamicsProcessing devices
            val eq = tryCreateFallbackEqualizer()
            val bb = tryCreateFallbackBassBoost()
            if (eq != null) {
                fallbackEqualizer = eq
                fallbackBassBoost = bb
                isInitialized = true
                val reason = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                    "Requires Android 9+ for 31-band DynamicsProcessing"
                } else {
                    "Global DynamicsProcessing unavailable on this audio HAL"
                }
                _status.value = AudioEngineStatus.Fallback(
                    engineName = "Legacy Equalizer · ${eq.numberOfBands}-Band · Session 0",
                    reason = reason,
                    spatialCapability = spatialInfo
                )
                Log.w(TAG, "Using fallback Equalizer: $reason")
            } else {
                _status.value = AudioEngineStatus.Unavailable(
                    reason = "Device audio HAL does not permit global session-0 audio effects"
                )
                Log.e(TAG, "No global audio effect API could attach on session 0.")
            }
        }
    }

    private fun tryCreateDynamicsProcessing(): DynamicsProcessing? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            val builder = DynamicsProcessing.Config.Builder(
                /* variant = */ DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                /* channelCount = */ 2,
                /* preEqInUse = */ true,
                /* preEqBandCount = */ IsoFrequencies.BAND_COUNT,
                /* mbcInUse = */ false,
                /* mbcBandCount = */ 0,
                /* postEqInUse = */ false,
                /* postEqBandCount = */ 0,
                /* limiterInUse = */ true
            )
            val config = builder.build()
            DynamicsProcessing(EFFECT_PRIORITY, GLOBAL_SESSION_ID, config).also { dp ->
                // Seed cutoff frequencies once during init
                for (band in 0 until IsoFrequencies.BAND_COUNT) {
                    val eqBand = DynamicsProcessing.EqBand(true, cutoffFrequencies[band], 0f)
                    dp.setPreEqBandAllChannelsTo(band, eqBand)
                }
                val limiter = DynamicsProcessing.Limiter(
                    /* inUse = */ true,
                    /* enabled = */ true,
                    /* linkGroup = */ 0,
                    /* attackTime = */ 1.0f,
                    /* releaseTime = */ 60.0f,
                    /* ratio = */ 10.0f,
                    /* threshold = */ -0.5f,
                    /* postGain = */ 0.0f
                )
                dp.setLimiterAllChannelsTo(limiter)
                dp.enabled = true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize global DynamicsProcessing", e)
            null
        }
    }

    private fun tryCreateFallbackEqualizer(): Equalizer? = try {
        Equalizer(EFFECT_PRIORITY, GLOBAL_SESSION_ID).also { it.enabled = true }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to initialize fallback Equalizer", e)
        null
    }

    private fun tryCreateFallbackBassBoost(): BassBoost? = try {
        BassBoost(EFFECT_PRIORITY, GLOBAL_SESSION_ID).also {
            if (it.strengthSupported) it.enabled = true
        }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to initialize fallback BassBoost", e)
        null
    }

    private fun tryCreateVirtualizer(): Virtualizer? = try {
        Virtualizer(EFFECT_PRIORITY, GLOBAL_SESSION_ID).also {
            it.enabled = false
        }
    } catch (e: Exception) {
        Log.w(TAG, "Virtualizer unavailable on session 0", e)
        null
    }

    private fun inspectSpatializerCapability(): String {
        val virtualizerReady = virtualizer != null
        val systemSpatializer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
            try {
                val am = context.getSystemService(AudioManager::class.java)
                val sp = am?.spatializer
                when {
                    sp == null -> null
                    sp.isAvailable && sp.isEnabled -> "System Spatializer active"
                    sp.isAvailable -> "System Spatializer available (off in OS)"
                    else -> "System Spatializer not supported"
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to query Spatializer", e)
                null
            }
        } else {
            null
        }
        return when {
            systemSpatializer != null && virtualizerReady -> "$systemSpatializer · Virtualizer ready"
            systemSpatializer != null -> systemSpatializer
            virtualizerReady -> "3D Virtualizer ready · Session 0"
            else -> "No hardware spatializer reported"
        }
    }

    fun applyState(state: EqState) {
        synchronized(lock) {
            if (!isInitialized) initialize()

            val effectiveBands = computeEffectiveBands(state)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dynamicsProcessing?.let { dp ->
                    try {
                        dp.enabled = state.isEnabled
                        dp.setInputGainAllChannelsTo(if (state.isEnabled) state.preAmpDb else 0f)
                        for (band in 0 until IsoFrequencies.BAND_COUNT) {
                            val gain = if (state.isEnabled) effectiveBands[band] else 0f
                            val eqBand = DynamicsProcessing.EqBand(
                                /* enabled = */ state.isEnabled,
                                /* cutoffFrequency = */ cutoffFrequencies[band],
                                /* gain = */ gain
                            )
                            dp.setPreEqBandAllChannelsTo(band, eqBand)
                        }
                        val limiter = DynamicsProcessing.Limiter(
                            /* inUse = */ true,
                            /* enabled = */ state.isEnabled && state.limiterEnabled,
                            /* linkGroup = */ 0,
                            /* attackTime = */ 1.0f,
                            /* releaseTime = */ 60.0f,
                            /* ratio = */ 10.0f,
                            /* threshold = */ -0.5f,
                            /* postGain = */ 0.0f
                        )
                        dp.setLimiterAllChannelsTo(limiter)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error updating DynamicsProcessing parameters", e)
                    }
                }
            }

            // Update fallback equalizer if DynamicsProcessing is not active
            if (dynamicsProcessing == null) {
                fallbackEqualizer?.let { eq ->
                    try {
                        eq.enabled = state.isEnabled
                        val bandCount = eq.numberOfBands.toInt()
                        val minLevel = eq.bandLevelRange[0].toFloat()
                        val maxLevel = eq.bandLevelRange[1].toFloat()
                        for (b in 0 until bandCount) {
                            val centerHz = eq.getCenterFreq(b.toShort()) / 1000f
                            val mappedGain = sampleGainAtFrequency(effectiveBands, centerHz)
                            val millibels = (mappedGain * 100f)
                                .coerceIn(minLevel, maxLevel)
                                .toInt()
                                .toShort()
                            eq.setBandLevel(b.toShort(), if (state.isEnabled) millibels else 0)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error updating fallback Equalizer", e)
                    }
                }
                fallbackBassBoost?.let { bb ->
                    try {
                        if (bb.strengthSupported) {
                            val strength = ((state.bassBoost.coerceIn(0f, 1f)) * 1000f).toInt().toShort()
                            bb.setStrength(if (state.isEnabled) strength else 0)
                            bb.enabled = state.isEnabled && strength > 0
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error updating fallback BassBoost", e)
                    }
                }
            }

            // Optional 3D Virtualizer
            virtualizer?.let { v ->
                try {
                    val active = state.isEnabled && state.spatialEnabled
                    v.enabled = active
                    if (v.strengthSupported) {
                        val strength = (state.spatialIntensity.coerceIn(0f, 1f) * 1000f).toInt().toShort()
                        v.setStrength(if (active) strength else 0)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error updating Virtualizer", e)
                }
            }
        }
    }

    /**
     * Blends user 31-band curve with smooth low-shelf Bass Boost and high-shelf Treble macro controls
     * so both controls shape the actual DynamicsProcessing filterbank cleanly.
     */
    private fun computeEffectiveBands(state: EqState): List<Float> {
        val bassDb = state.bassBoost.coerceIn(0f, 1f) * 6.0f
        val trebleDb = state.trebleBoost.coerceIn(0f, 1f) * 5.0f
        return List(IsoFrequencies.BAND_COUNT) { idx ->
            val base = state.bands.getOrElse(idx) { 0f }
            val freq = IsoFrequencies.frequenciesHz[idx]
            val logF = ln(freq.toDouble())
            // Low shelf roll-off centered around 120 Hz
            val bassWeight = if (bassDb > 0f) {
                (1.0 / (1.0 + exp((logF - ln(120.0)) * 2.2))).toFloat()
            } else 0f
            // High shelf roll-on centered around 6000 Hz
            val trebleWeight = if (trebleDb > 0f) {
                (1.0 / (1.0 + exp((ln(5500.0) - logF) * 2.0))).toFloat()
            } else 0f
            (base + bassDb * bassWeight + trebleDb * trebleWeight).coerceIn(-15f, 15f)
        }
    }

    private fun sampleGainAtFrequency(bands: List<Float>, targetHz: Float): Float {
        val freqs = IsoFrequencies.frequenciesHz
        if (targetHz <= freqs.first()) return bands.first()
        if (targetHz >= freqs.last()) return bands.last()
        var bestIdx = 0
        var bestDiff = Float.MAX_VALUE
        for (i in freqs.indices) {
            val diff = kotlin.math.abs(ln(freqs[i]) - ln(targetHz))
            if (diff < bestDiff) {
                bestDiff = diff
                bestIdx = i
            }
        }
        return bands[bestIdx]
    }

    fun release() {
        synchronized(lock) {
            runCatching { dynamicsProcessing?.release() }
            runCatching { fallbackEqualizer?.release() }
            runCatching { fallbackBassBoost?.release() }
            runCatching { virtualizer?.release() }
            dynamicsProcessing = null
            fallbackEqualizer = null
            fallbackBassBoost = null
            virtualizer = null
            isInitialized = false
        }
    }
}
