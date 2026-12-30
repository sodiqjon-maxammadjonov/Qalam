package com.mukhammadsodikh.uz.qalam.feature.statistics

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.domain.model.ratio
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import java.math.BigDecimal

@Composable
fun Ui.Donut(list: List<BigDecimal>, m: Modifier) {
    var start by remember(list) { mutableStateOf(false) }
    LaunchedEffect(list) { start = true }
    val f by
        animateFloatAsState(
            if (start) 1f else 0f,
            tween(if (p.animate) 580 else 0),
            label = "donut",
        )
    val angles =
        remember(list) {
            val sum = list.sumOf { it }
            FloatArray(list.size) { ratio(list[it], sum) * 360f }
        }
    Box(m, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val width = size.minDimension * .115f
            var angle = -105f
            val stroke = Stroke(width)
            angles.forEachIndexed { i, angleSize ->
                val sweep = angleSize * f
                drawArc(
                    palette[i % 6],
                    angle,
                    (sweep - if (list.size == 1) 0f else 2f).coerceAtLeast(0f),
                    false,
                    Offset(width / 2, width / 2),
                    Size(size.width - width, size.height - width),
                    style = stroke,
                )
                angle += sweep
            }
        }
        Glyph("chartpie", link, 30)
    }
}
