package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.Meter(value: Float, color: Color = link, thickness: Int = 9) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fill by
        animateFloatAsState(
            if (shown) value else 0f,
            tween(if (p.animate) 550 else 0),
            label = "progress",
        )
    val track = sub.copy(.14f)
    val motion = p.animate
    Canvas(Modifier.fillMaxWidth().height(thickness.dp)) {
        val fraction = (if (motion) fill else value).coerceIn(0f, 1f)
        val width = size.width * fraction
        val radius = androidx.compose.ui.geometry.CornerRadius(size.height * .5f)
        drawRoundRect(track, cornerRadius = radius)
        val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
        if (width > 0f)
            drawRoundRect(
                color,
                androidx.compose.ui.geometry.Offset(start, 0f),
                androidx.compose.ui.geometry.Size(width, size.height),
                radius,
            )
    }
}

@Composable
fun Ui.Empty(icon: String, s: String, action: String = "", click: () -> Unit = {}) {
    Panel {
        Badge(icon, accent, 46)
        Tx(t(s), 15, c = sub)
        if (action != "") Action(action, "plus", secondary = true, act = click)
    }
}

@Composable
fun Ui.PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        content()
        Spacer(Modifier.height(16.dp))
    }
}
