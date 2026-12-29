package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IsoFrequencies
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CardSlate
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PeakAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlin.math.abs

@Composable
fun VerticalEqFader(
    bandIndex: Int,
    frequencyLabel: String,
    gainDb: Float,
    isEnabled: Boolean,
    isHighlighted: Boolean,
    onDragStart: () -> Unit,
    onGainChange: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    val dbText = IsoFrequencies.formatDb(gainDb)
    val freqFraction = bandIndex.toFloat() / (IsoFrequencies.BAND_COUNT - 1)
    val bandColor = when {
        !isEnabled -> TextMuted
        gainDb > 0.05f -> lerpColor(NeonCyan, ElectricViolet, freqFraction)
        gainDb < -0.05f -> PeakAmber.copy(alpha = 0.85f)
        else -> TextSecondary
    }

    Column(
        modifier = modifier
            .width(48.dp) // Enforce 48dp accessible touch width
            .fillMaxHeight()
            .semantics {
                contentDescription = "$frequencyLabel Hz band, $dbText decibels. Drag vertically to adjust or double tap to reset."
            }
            .testTag("eq_band_$bandIndex"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = dbText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (isHighlighted || abs(gainDb) > 0.05f) FontWeight.Bold else FontWeight.Normal
            ),
            color = when {
                isHighlighted -> NeonCyan
                abs(gainDb) > 0.05f && isEnabled -> TextPrimary
                else -> TextMuted
            },
            maxLines = 1,
            textAlign = TextAlign.Center
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(bandIndex) {
                    detectTapGestures(
                        onDoubleTap = {
                            onDragStart()
                            onGainChange(0f)
                            onDragEnd()
                        },
                        onTap = { offset ->
                            val pad = 12.dp.toPx()
                            val usable = (trackHeightPx - pad * 2f).coerceAtLeast(1f)
                            val norm = 1f - ((offset.y - pad) / usable).coerceIn(0f, 1f)
                            val newGain = IsoFrequencies.MIN_GAIN_DB +
                                norm * (IsoFrequencies.MAX_GAIN_DB - IsoFrequencies.MIN_GAIN_DB)
                            onDragStart()
                            onGainChange(IsoFrequencies.clampGain(newGain))
                            onDragEnd()
                        }
                    )
                }
                .pointerInput(bandIndex) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            onDragStart()
                            val pad = 12.dp.toPx()
                            val usable = (trackHeightPx - pad * 2f).coerceAtLeast(1f)
                            val norm = 1f - ((offset.y - pad) / usable).coerceIn(0f, 1f)
                            val newGain = IsoFrequencies.MIN_GAIN_DB +
                                norm * (IsoFrequencies.MAX_GAIN_DB - IsoFrequencies.MIN_GAIN_DB)
                            onGainChange(IsoFrequencies.clampGain(newGain))
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val pad = 12.dp.toPx()
                            val usable = (trackHeightPx - pad * 2f).coerceAtLeast(1f)
                            val norm = 1f - ((change.position.y - pad) / usable).coerceIn(0f, 1f)
                            val newGain = IsoFrequencies.MIN_GAIN_DB +
                                norm * (IsoFrequencies.MAX_GAIN_DB - IsoFrequencies.MIN_GAIN_DB)
                            onGainChange(IsoFrequencies.clampGain(newGain))
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() }
                    )
                }
        ) {
            val centerX = size.width * 0.5f
            val pad = 12.dp.toPx()
            val usableH = (size.height - pad * 2f).coerceAtLeast(1f)
            val zeroY = pad + usableH * 0.5f
            val norm = ((gainDb.coerceIn(-12f, 12f)) + 12f) / 24f
            val thumbY = pad + usableH * (1f - norm)

            // Precision recessed rail ticks
            val tickSteps = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
            tickSteps.forEach { t ->
                val y = pad + usableH * t
                val isCenter = t == 0.5f
                val tickHalf = if (isCenter) 11.dp.toPx() else 6.dp.toPx()
                drawLine(
                    color = if (isCenter) BorderGlass else BorderGlass.copy(alpha = 0.45f),
                    start = Offset(centerX - tickHalf, y),
                    end = Offset(centerX + tickHalf, y),
                    strokeWidth = if (isCenter) 1.4.dp.toPx() else 0.8.dp.toPx()
                )
            }

            // Track background slot
            val slotW = 6.dp.toPx()
            drawRoundRect(
                color = CardSlate,
                topLeft = Offset(centerX - slotW * 0.5f, pad),
                size = Size(slotW, usableH),
                cornerRadius = CornerRadius(slotW * 0.5f)
            )

            // Bipolar active signal bar from 0 dB center line
            if (abs(thumbY - zeroY) > 1f) {
                val barTop = minOf(thumbY, zeroY)
                val barBottom = maxOf(thumbY, zeroY)
                val alpha = if (isEnabled) 1f else 0.35f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            bandColor.copy(alpha = alpha),
                            bandColor.copy(alpha = 0.55f * alpha)
                        ),
                        startY = barTop,
                        endY = barBottom
                    ),
                    topLeft = Offset(centerX - slotW * 0.5f, barTop),
                    size = Size(slotW, barBottom - barTop),
                    cornerRadius = CornerRadius(slotW * 0.5f)
                )
            }

            // Outer glow ring while dragging
            if (isHighlighted && isEnabled) {
                drawCircle(
                    color = bandColor.copy(alpha = 0.28f),
                    radius = 15.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
            }

            // Hardware thumb cap
            val thumbRadius = if (isHighlighted) 10.5.dp.toPx() else 9.dp.toPx()
            drawCircle(
                color = VoidBlack,
                radius = thumbRadius + 1.5.dp.toPx(),
                center = Offset(centerX, thumbY)
            )
            drawCircle(
                color = if (isEnabled) Color(0xFF233046) else CardSlate,
                radius = thumbRadius,
                center = Offset(centerX, thumbY)
            )
            drawCircle(
                color = if (isHighlighted) NeonCyan else bandColor,
                radius = 4.dp.toPx(),
                center = Offset(centerX, thumbY)
            )
        }

        Text(
            text = frequencyLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isHighlighted) NeonCyan else TextSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 2.dp)
        )
    }
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * f,
        green = start.green + (end.green - start.green) * f,
        blue = start.blue + (end.blue - start.blue) * f,
        alpha = start.alpha + (end.alpha - start.alpha) * f
    )
}
