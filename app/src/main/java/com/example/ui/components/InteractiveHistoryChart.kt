package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HistoricalPoint
import com.example.data.model.RateFormatters
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.MonoTabularLabel
import com.example.ui.theme.MonoTabularMedium
import kotlin.math.roundToInt

@Composable
fun InteractiveHistoryChart(
    points: List<HistoricalPoint>,
    isPositive: Boolean,
    quoteCode: String,
    onScrubPointChanged: (HistoricalPoint?) -> Unit,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current
    val strokeColor = if (isPositive) omniColors.gain else omniColors.loss
    val gridColor = omniColors.hairlineBorder
    var activeIndex by remember(points) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Active scrub tooltip bar (prevents finger occlusion over the line)
        val scrubbed = activeIndex?.let { points.getOrNull(it) }
        if (scrubbed != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = omniColors.cardElevated,
                border = BorderStroke(1.dp, strokeColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = scrubbed.label,
                        style = MonoTabularLabel,
                        color = omniColors.textMuted
                    )
                    Text(
                        text = "${RateFormatters.formatRate(scrubbed.rate)} $quoteCode",
                        style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                        color = strokeColor
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Touch & drag chart to inspect historical ticks",
                    style = MaterialTheme.typography.bodySmall,
                    color = omniColors.textMuted
                )
                if (points.isNotEmpty()) {
                    Text(
                        text = "${points.first().label} → ${points.last().label}",
                        style = MonoTabularLabel,
                        color = omniColors.textMuted
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        detectTapGestures(
                            onPress = { offset ->
                                if (points.size >= 2) {
                                    val idx = ((offset.x / size.width) * (points.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, points.lastIndex)
                                    activeIndex = idx
                                    onScrubPointChanged(points[idx])
                                    tryAwaitRelease()
                                    activeIndex = null
                                    onScrubPointChanged(null)
                                }
                            }
                        )
                    }
                    .pointerInput(points) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (points.size >= 2) {
                                    val idx = ((offset.x / size.width) * (points.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, points.lastIndex)
                                    activeIndex = idx
                                    onScrubPointChanged(points[idx])
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (points.size >= 2) {
                                    val idx = ((change.position.x / size.width) * (points.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, points.lastIndex)
                                    activeIndex = idx
                                    onScrubPointChanged(points[idx])
                                }
                            },
                            onDragEnd = {
                                activeIndex = null
                                onScrubPointChanged(null)
                            },
                            onDragCancel = {
                                activeIndex = null
                                onScrubPointChanged(null)
                            }
                        )
                    }
            ) {
                if (points.size < 2) return@Canvas

                val minVal = points.minOf { it.rate }
                val maxVal = points.maxOf { it.rate }
                val range = (maxVal - minVal).takeIf { it > 0.0 } ?: (maxVal * 0.01).coerceAtLeast(0.0001)

                val w = size.width
                val h = size.height
                val padTop = 14.dp.toPx()
                val padBottom = 14.dp.toPx()
                val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

                // Horizontal institutional dashed grid lines
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                for (step in 0..3) {
                    val y = padTop + (usableH * step / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.55f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                val coords = points.mapIndexed { i, p ->
                    val x = (i.toFloat() / (points.size - 1)) * w
                    val norm = ((p.rate - minVal) / range).toFloat()
                    val y = padTop + usableH - (norm * usableH)
                    Offset(x, y)
                }

                val linePath = Path()
                val areaPath = Path()
                coords.forEachIndexed { idx, pt ->
                    if (idx == 0) {
                        linePath.moveTo(pt.x, pt.y)
                        areaPath.moveTo(pt.x, h)
                        areaPath.lineTo(pt.x, pt.y)
                    } else {
                        val prev = coords[idx - 1]
                        val midX = (prev.x + pt.x) / 2f
                        linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                        areaPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    }
                }
                areaPath.lineTo(coords.last().x, h)
                areaPath.close()

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(strokeColor.copy(alpha = 0.30f), Color.Transparent)
                    )
                )

                drawPath(
                    path = linePath,
                    color = strokeColor,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Active scrub crosshair & glowing marker
                val selIdx = activeIndex
                if (selIdx != null && selIdx in coords.indices) {
                    val pt = coords[selIdx]
                    drawLine(
                        color = omniColors.accentCyan.copy(alpha = 0.7f),
                        start = Offset(pt.x, 0f),
                        end = Offset(pt.x, h),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                    drawCircle(
                        color = strokeColor.copy(alpha = 0.25f),
                        radius = 12.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = strokeColor,
                        radius = 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
    }
}
