package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AudioEngineStatus
import com.example.model.EqState
import com.example.model.IsoFrequencies
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSlate
import com.example.ui.theme.ClipRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PeakAmber
import com.example.ui.theme.SignalMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun EffectsScreen(
    eqState: EqState,
    engineStatus: AudioEngineStatus,
    serviceRunning: Boolean,
    onPreAmpChange: (Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onTrebleBoostChange: (Float) -> Unit,
    onToggleLimiter: () -> Unit,
    onToggleSpatial: () -> Unit,
    onSpatialIntensityChange: (Float) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. System-Wide Audio Engine & Persistent Service Card
        item {
            EngineStatusCard(
                engineStatus = engineStatus,
                serviceRunning = serviceRunning,
                onToggleService = onToggleBackgroundService
            )
        }

        // 2. Pre-Amp Gain Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, BorderGlass),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconBadge(icon = Icons.Rounded.Tune, tint = NeonCyan)
                            Column {
                                Text(
                                    text = "Pre-Amp Gain",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (eqState.preAmpDb > 4f) "Watch speaker headroom" else "Input stage trim (-12 to +12 dB)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (eqState.preAmpDb > 4f) PeakAmber else TextMuted
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${IsoFrequencies.formatDb(eqState.preAmpDb)} dB",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (eqState.preAmpDb > 4f) PeakAmber else NeonCyan
                            )
                            TextButton(
                                onClick = { onPreAmpChange(0f) },
                                modifier = Modifier.testTag("preamp_reset_button")
                            ) {
                                Text("0 dB", color = TextSecondary)
                            }
                        }
                    }

                    Slider(
                        value = eqState.preAmpDb,
                        onValueChange = onPreAmpChange,
                        valueRange = -12f..12f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = if (eqState.preAmpDb > 4f) PeakAmber else NeonCyan,
                            inactiveTrackColor = CardSlate
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preamp_slider")
                    )
                }
            }
        }

        // 3. Bass Boost & Treble Contour Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, BorderGlass),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconBadge(icon = Icons.Rounded.Speaker, tint = ElectricViolet)
                        Column {
                            Text(
                                text = "Tone Contour",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Smooth shelving boosts blended into the 31-band mix",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }

                    // Bass Boost
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Bass Boost",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${(eqState.bassBoost * 100).toInt()}% (+${"%.1f".format(eqState.bassBoost * 6f)} dB shelf)",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                        Slider(
                            value = eqState.bassBoost,
                            onValueChange = onBassBoostChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan,
                                inactiveTrackColor = CardSlate
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bass_boost_slider")
                        )
                    }

                    // Treble Boost
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Treble / Air",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${(eqState.trebleBoost * 100).toInt()}% (+${"%.1f".format(eqState.trebleBoost * 5f)} dB shelf)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricViolet
                            )
                        }
                        Slider(
                            value = eqState.trebleBoost,
                            onValueChange = onTrebleBoostChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricViolet,
                                activeTrackColor = ElectricViolet,
                                inactiveTrackColor = CardSlate
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("treble_boost_slider")
                        )
                    }
                }
            }
        }

        // 4. 3D Spatial Sound / Virtualizer Card
        item {
            val spatialCapability = when (engineStatus) {
                is AudioEngineStatus.ActiveGlobal -> engineStatus.spatialCapability
                is AudioEngineStatus.Fallback -> engineStatus.spatialCapability
                is AudioEngineStatus.Unavailable -> "Hardware capability unavailable"
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(
                    1.dp,
                    if (eqState.spatialEnabled) SignalMint.copy(alpha = 0.65f) else BorderGlass
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconBadge(icon = Icons.Rounded.SurroundSound, tint = SignalMint)
                            Column {
                                Text(
                                    text = "3D Spatial Sound",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = spatialCapability,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                        Switch(
                            checked = eqState.spatialEnabled,
                            onCheckedChange = { onToggleSpatial() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidBlack,
                                checkedTrackColor = SignalMint,
                                uncheckedTrackColor = CardSlate
                            ),
                            modifier = Modifier.testTag("spatial_toggle_switch")
                        )
                    }

                    SpatialFieldVisualizer(
                        active = eqState.spatialEnabled && eqState.isEnabled,
                        intensity = eqState.spatialIntensity,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Virtualizer Intensity",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (eqState.spatialEnabled) TextPrimary else TextMuted
                            )
                            Text(
                                text = "${(eqState.spatialIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (eqState.spatialEnabled) SignalMint else TextMuted
                            )
                        }
                        Slider(
                            value = eqState.spatialIntensity,
                            onValueChange = onSpatialIntensityChange,
                            enabled = eqState.spatialEnabled,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = SignalMint,
                                activeTrackColor = SignalMint,
                                inactiveTrackColor = CardSlate
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spatial_intensity_slider")
                        )
                    }
                }
            }
        }

        // 5. Brickwall Limiter Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(
                    1.dp,
                    if (eqState.limiterEnabled) NeonCyan.copy(alpha = 0.45f) else BorderSubtle
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconBadge(icon = Icons.Rounded.Shield, tint = NeonCyan)
                        Column {
                            Text(
                                text = "Brickwall Limiter",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Threshold -0.5 dB · Ratio 10:1 · 1 ms attack",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                    Switch(
                        checked = eqState.limiterEnabled,
                        onCheckedChange = { onToggleLimiter() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidBlack,
                            checkedTrackColor = NeonCyan,
                            uncheckedTrackColor = CardSlate
                        ),
                        modifier = Modifier.testTag("limiter_toggle_switch")
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun EngineStatusCard(
    engineStatus: AudioEngineStatus,
    serviceRunning: Boolean,
    onToggleService: (Boolean) -> Unit
) {
    val (dotColor, title, subtitle) = when (engineStatus) {
        is AudioEngineStatus.ActiveGlobal -> Triple(
            SignalMint,
            engineStatus.engineName,
            "Active across YouTube, Spotify & system output"
        )
        is AudioEngineStatus.Fallback -> Triple(
            PeakAmber,
            engineStatus.engineName,
            engineStatus.reason
        )
        is AudioEngineStatus.Unavailable -> Triple(
            ClipRed,
            "Audio Engine Unavailable",
            engineStatus.reason
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconBadge(icon = Icons.Rounded.GraphicEq, tint = dotColor)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSlate.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (serviceRunning) NeonCyan else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Keep Active in Background",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (serviceRunning) "Persistent notification running" else "Tap to keep EQ alive when screen is off",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
                Switch(
                    checked = serviceRunning,
                    onCheckedChange = onToggleService,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = VoidBlack,
                        checkedTrackColor = NeonCyan,
                        uncheckedTrackColor = ObsidianSurface
                    ),
                    modifier = Modifier.testTag("background_service_switch")
                )
            }
        }
    }
}

@Composable
private fun SpatialFieldVisualizer(
    active: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spatial_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardSlate.copy(alpha = 0.45f))
    ) {
        val center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f)
        val maxRadius = (size.height * 0.46f) + (intensity * size.width * 0.14f)

        val ringCount = 3
        for (i in 0 until ringCount) {
            val phase = if (active) (pulse + i.toFloat() / ringCount) % 1f else (i + 1).toFloat() / (ringCount + 1)
            val r = maxRadius * phase
            val alpha = if (active) (1f - phase) * (0.28f + intensity * 0.48f) else 0.14f
            drawCircle(
                brush = Brush.horizontalGradient(
                    colors = listOf(SignalMint.copy(alpha = alpha), NeonCyan.copy(alpha = alpha))
                ),
                radius = r,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
        drawCircle(
            color = if (active) SignalMint else TextMuted,
            radius = 6.dp.toPx(),
            center = center
        )
    }
}

@Composable
private fun IconBadge(icon: ImageVector, tint: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}
