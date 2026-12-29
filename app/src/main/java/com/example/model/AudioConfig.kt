package com.example.model

import kotlin.math.roundToInt

object IsoFrequencies {
    const val BAND_COUNT = 31
    const val MIN_GAIN_DB = -12.0f
    const val MAX_GAIN_DB = 12.0f

    val frequenciesHz: List<Float> = listOf(
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f,
        125f, 160f, 200f, 250f, 315f, 400f, 500f, 630f,
        800f, 1000f, 1250f, 1600f, 2000f, 2500f, 3150f, 4000f,
        5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
    )

    val labels: List<String> = listOf(
        "20", "25", "31.5", "40", "50", "63", "80", "100",
        "125", "160", "200", "250", "315", "400", "500", "630",
        "800", "1k", "1.25k", "1.6k", "2k", "2.5k", "3.15k", "4k",
        "5k", "6.3k", "8k", "10k", "12.5k", "16k", "20k"
    )

    fun flatBands(): List<Float> = List(BAND_COUNT) { 0f }

    fun clampGain(value: Float): Float =
        ((value.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)) * 10f).roundToInt() / 10f

    fun normalizeBands(raw: List<Float>): List<Float> {
        if (raw.size == BAND_COUNT) return raw.map { clampGain(it) }
        return List(BAND_COUNT) { index ->
            raw.getOrNull(index)?.let { clampGain(it) } ?: 0f
        }
    }

    fun formatDb(gainDb: Float): String {
        val rounded = (gainDb * 10f).roundToInt() / 10f
        return if (rounded > 0f) {
            "+%.1f".format(rounded)
        } else {
            "%.1f".format(rounded)
        }
    }

    fun encodeBands(bands: List<Float>): String =
        normalizeBands(bands).joinToString(",") { "%.1f".format(it) }

    fun decodeBands(encoded: String): List<Float> {
        if (encoded.isBlank()) return flatBands()
        val parsed = encoded.split(",").mapNotNull { it.trim().toFloatOrNull() }
        return normalizeBands(parsed)
    }

    /** Quick-jump region anchors for 31-band scrolling */
    data class BandRegion(val label: String, val startIndex: Int)

    val regions = listOf(
        BandRegion("SUB", 0),      // 20-63 Hz
        BandRegion("BASS", 6),     // 80-200 Hz
        BandRegion("MID", 13),     // 400-1.25k Hz
        BandRegion("PRES", 19),    // 1.6k-5k Hz
        BandRegion("AIR", 25)      // 6.3k-20k Hz
    )
}

data class EqState(
    val isEnabled: Boolean = true,
    val bands: List<Float> = IsoFrequencies.flatBands(),
    val preAmpDb: Float = 0f,
    val bassBoost: Float = 0f,
    val trebleBoost: Float = 0f,
    val limiterEnabled: Boolean = true,
    val spatialEnabled: Boolean = false,
    val spatialIntensity: Float = 0.55f,
    val activePresetName: String = "Flat"
)

data class PresetSeed(
    val name: String,
    val description: String,
    val bands: List<Float>,
    val bassBoost: Float,
    val trebleBoost: Float,
    val spatialEnabled: Boolean,
    val preAmpDb: Float = 0f
)

object BuiltInPresets {
    val all: List<PresetSeed> = listOf(
        PresetSeed(
            name = "Flat",
            description = "Transparent reference response across all 31 ISO bands.",
            bands = IsoFrequencies.flatBands(),
            bassBoost = 0f,
            trebleBoost = 0f,
            spatialEnabled = false
        ),
        PresetSeed(
            name = "Bass Boost",
            description = "Rich sub-bass weight and punchy kick without muddying mids.",
            bands = listOf(
                4.5f, 5.5f, 6.2f, 6.5f, 6.0f, 5.2f, 4.2f, 3.2f,
                2.0f, 1.0f, 0.2f, -0.5f, -0.5f, 0f, 0f, 0f,
                0f, 0f, 0f, 0.2f, 0.5f, 0.6f, 0.8f, 1.0f,
                1.0f, 0.8f, 0.5f, 0.3f, 0f, 0f, 0f
            ),
            bassBoost = 0.55f,
            trebleBoost = 0.1f,
            spatialEnabled = false,
            preAmpDb = -2.0f
        ),
        PresetSeed(
            name = "Vocal Clarity",
            description = "Clean low-end trim with forward midrange presence for podcasts and singers.",
            bands = listOf(
                -4.0f, -3.5f, -3.0f, -2.5f, -2.0f, -1.5f, -1.0f, -0.5f,
                -0.8f, -1.0f, -1.2f, -1.0f, -0.5f, 0.0f, 0.8f, 1.5f,
                2.2f, 3.0f, 3.6f, 4.0f, 4.2f, 4.0f, 3.6f, 3.0f,
                2.2f, 1.5f, 1.0f, 0.5f, 0.0f, -0.5f, -1.0f
            ),
            bassBoost = 0f,
            trebleBoost = 0.15f,
            spatialEnabled = false,
            preAmpDb = -1.0f
        ),
        PresetSeed(
            name = "Rock",
            description = "Tight driving low-end, scooped lower mids, and electric guitar bite.",
            bands = listOf(
                2.0f, 2.5f, 3.2f, 3.8f, 4.2f, 4.0f, 3.2f, 2.4f,
                1.2f, 0.2f, -0.8f, -1.5f, -2.0f, -2.2f, -1.8f, -1.0f,
                0.0f, 0.8f, 1.5f, 2.4f, 3.0f, 3.6f, 4.0f, 3.8f,
                3.2f, 2.8f, 2.4f, 2.0f, 1.8f, 1.5f, 1.2f
            ),
            bassBoost = 0.25f,
            trebleBoost = 0.25f,
            spatialEnabled = false,
            preAmpDb = -1.5f
        ),
        PresetSeed(
            name = "Phonk/EDM",
            description = "Deep 808 slam, crisp cowbell transient sparkle, and wide club soundstage.",
            bands = listOf(
                6.0f, 6.8f, 7.2f, 7.0f, 6.2f, 5.2f, 4.0f, 2.8f,
                1.5f, 0.2f, -1.0f, -1.8f, -2.2f, -2.0f, -1.2f, -0.5f,
                0.5f, 1.2f, 2.0f, 2.8f, 3.5f, 4.2f, 4.6f, 4.8f,
                4.5f, 4.2f, 4.0f, 4.2f, 4.5f, 4.0f, 3.5f
            ),
            bassBoost = 0.75f,
            trebleBoost = 0.45f,
            spatialEnabled = true,
            preAmpDb = -3.0f
        ),
        PresetSeed(
            name = "Gaming",
            description = "Pinpoint footsteps, crisp directional cues, and restrained boominess.",
            bands = listOf(
                -2.0f, -1.5f, -1.0f, 0.0f, 1.0f, 1.8f, 2.0f, 1.5f,
                0.5f, -0.5f, -1.5f, -2.0f, -2.0f, -1.5f, -0.5f, 0.5f,
                1.5f, 2.2f, 3.0f, 3.8f, 4.5f, 5.0f, 5.2f, 4.8f,
                4.2f, 3.5f, 3.0f, 2.5f, 2.0f, 1.5f, 1.0f
            ),
            bassBoost = 0.15f,
            trebleBoost = 0.35f,
            spatialEnabled = true,
            preAmpDb = -1.5f
        )
    )
}

data class AiPresetResponse(
    val presetName: String,
    val description: String,
    val bands: List<Float>,
    val bassBoost: Float,
    val spatialSound: Boolean
)

sealed interface AudioEngineStatus {
    data class ActiveGlobal(
        val engineName: String,
        val spatialCapability: String
    ) : AudioEngineStatus

    data class Fallback(
        val engineName: String,
        val reason: String,
        val spatialCapability: String
    ) : AudioEngineStatus

    data class Unavailable(
        val reason: String
    ) : AudioEngineStatus
}
