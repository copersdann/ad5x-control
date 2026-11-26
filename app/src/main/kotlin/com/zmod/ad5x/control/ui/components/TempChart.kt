package com.zmod.ad5x.control.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.zmod.ad5x.control.data.TempSample

/** Simple two-series line chart (no external chart library). */
@Composable
fun TempChart(samples: List<TempSample>, modifier: Modifier = Modifier) {
    if (samples.size < 2) return
    val maxTemp = maxOf(260.0, samples.maxOf { maxOf(it.nozzle, it.bed) } + 10.0)
    val nozzleColor = Color(0xFFE53935)
    val bedColor = Color(0xFF1E88E5)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // grid
        for (i in 1..3) {
            val y = h * i / 4f
            drawLine(Color.Gray.copy(alpha = 0.25f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        fun drawSeries(get: (TempSample) -> Double, color: Color) {
            for (i in 1 until samples.size) {
                val x0 = w * (i - 1).toFloat() / (samples.size - 1)
                val x1 = w * i.toFloat() / (samples.size - 1)
                val y0 = h - (h * (get(samples[i - 1]) / maxTemp).toFloat().coerceIn(0f, 1f))
                val y1 = h - (h * (get(samples[i]) / maxTemp).toFloat().coerceIn(0f, 1f))
                drawLine(color, Offset(x0, y0), Offset(x1, y1), strokeWidth = 3f)
            }
        }
        drawSeries({ it.bed }, bedColor)
        drawSeries({ it.nozzle }, nozzleColor)
    }
}
