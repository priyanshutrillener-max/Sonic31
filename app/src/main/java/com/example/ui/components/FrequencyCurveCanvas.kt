package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IsoFrequencies
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextMuted

@Composable
fun FrequencyResponseCurve(
    bands: List<Float>,
    isEnabled: Boolean,
    highlightedBandIndex: Int?,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val animatedGains = List(IsoFrequencies.BAND_COUNT) { idx ->
        val target = bands.getOrElse(idx) { 0f }
        val animated by animateFloatAsState(
            targetValue = if (isEnabled) target else 0f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
            label = "curve_band_$idx"
        )
        animated
    }

    val gridLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 9.sp,
            color = TextMuted
        )
    }

    val freqMarks = remember {
        listOf(0 to "20", 7 to "100", 14 to "500", 20 to "2k", 26 to "8k", 30 to "20k")
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val leftPad = 28.dp.toPx()
        val rightPad = 8.dp.toPx()
        val topPad = 12.dp.toPx()
        val bottomPad = 18.dp.toPx()
        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val zeroY = topPad + plotH * 0.5f

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        val dbLines = listOf(12f to "+12", 6f to "+6", 0f to "0", -6f to "-6", -12f to "-12")

        dbLines.forEach { (db, label) ->
            val y = topPad + plotH * (1f - (db + 12f) / 24f)
            val isZero = db == 0f
            drawLine(
                color = if (isZero) BorderSubtle.copy(alpha = 0.95f) else BorderSubtle.copy(alpha = 0.5f),
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = if (isZero) 1.2.dp.toPx() else 0.75.dp.toPx(),
                pathEffect = if (isZero) null else dashEffect
            )
            drawText(
                textMeasurer = textMeasurer,
                text = label,
                topLeft = Offset(0f, y - 6.dp.toPx()),
                style = gridLabelStyle
            )
        }

        freqMarks.forEach { (idx, label) ->
            val x = leftPad + (idx.toFloat() / (IsoFrequencies.BAND_COUNT - 1)) * plotW
            drawLine(
                color = BorderSubtle.copy(alpha = 0.35f),
                start = Offset(x, topPad),
                end = Offset(x, topPad + plotH),
                strokeWidth = 0.6.dp.toPx()
            )
            val textX = (x - 10.dp.toPx()).coerceIn(leftPad, size.width - rightPad - 22.dp.toPx())
            drawText(
                textMeasurer = textMeasurer,
                text = label,
                topLeft = Offset(textX, topPad + plotH + 4.dp.toPx()),
                style = gridLabelStyle
            )
        }

        val points = animatedGains.mapIndexed { idx, gain ->
            val x = leftPad + (idx.toFloat() / (IsoFrequencies.BAND_COUNT - 1)) * plotW
            val norm = ((gain.coerceIn(-12f, 12f)) + 12f) / 24f
            val y = topPad + plotH * (1f - norm)
            Offset(x, y)
        }

        if (points.size >= 2) {
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) * 0.5f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, zeroY)
                lineTo(points.first().x, zeroY)
                close()
            }

            val activeAlpha = if (isEnabled) 1f else 0.35f
            val strokeBrush = Brush.horizontalGradient(
                colors = listOf(
                    NeonCyan.copy(alpha = activeAlpha),
                    Color(0xFF5CE1FF).copy(alpha = activeAlpha),
                    ElectricViolet.copy(alpha = activeAlpha)
                ),
                startX = leftPad,
                endX = size.width - rightPad
            )

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.22f * activeAlpha),
                        ElectricViolet.copy(alpha = 0.04f * activeAlpha),
                        Color.Transparent
                    ),
                    startY = topPad,
                    endY = topPad + plotH
                )
            )

            // Soft outer neon glow
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.28f * activeAlpha),
                        ElectricViolet.copy(alpha = 0.28f * activeAlpha)
                    ),
                    startX = leftPad,
                    endX = size.width - rightPad
                ),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )

            // Crisp core line
            drawPath(
                path = linePath,
                brush = strokeBrush,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Highlight active dragged band
        if (highlightedBandIndex != null && highlightedBandIndex in points.indices) {
            val pt = points[highlightedBandIndex]
            drawLine(
                color = NeonCyan.copy(alpha = 0.55f),
                start = Offset(pt.x, topPad),
                end = Offset(pt.x, topPad + plotH),
                strokeWidth = 1.dp.toPx()
            )
            drawCircle(
                color = NeonCyan.copy(alpha = 0.3f),
                radius = 10.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = NeonCyan,
                radius = 4.5.dp.toPx(),
                center = pt
            )
        }
    }
}

@Composable
fun MiniCurvePreview(
    bands: List<Float>,
    isActive: Boolean = false,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(42.dp)
) {
    val normalized = remember(bands) { IsoFrequencies.normalizeBands(bands) }
    Canvas(modifier = modifier) {
        val pad = 4.dp.toPx()
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)
        val zeroY = pad + h * 0.5f

        drawLine(
            color = BorderSubtle.copy(alpha = 0.7f),
            start = Offset(pad, zeroY),
            end = Offset(size.width - pad, zeroY),
            strokeWidth = 0.8.dp.toPx()
        )

        val points = normalized.mapIndexed { idx, gain ->
            val x = pad + (idx.toFloat() / (IsoFrequencies.BAND_COUNT - 1)) * w
            val norm = (gain + 12f) / 24f
            val y = pad + h * (1f - norm)
            Offset(x, y)
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) * 0.5f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(path)
            lineTo(points.last().x, zeroY)
            lineTo(points.first().x, zeroY)
            close()
        }

        val alpha = if (isActive) 1f else 0.72f
        drawPath(
            path = fillPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    NeonCyan.copy(alpha = 0.22f * alpha),
                    ElectricViolet.copy(alpha = 0.20f * alpha)
                )
            )
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    NeonCyan.copy(alpha = alpha),
                    ElectricViolet.copy(alpha = alpha)
                )
            ),
            style = Stroke(width = if (isActive) 2.dp.toPx() else 1.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
