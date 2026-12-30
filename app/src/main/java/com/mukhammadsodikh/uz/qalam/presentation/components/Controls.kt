package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.press(m: Modifier = Modifier, action: (() -> Unit)?): Modifier {
    if (action == null) return m
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (down && p.animate) .966f else 1f,
            spring(stiffness = 740f),
            label = "press",
        )
    return m.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            source,
            LocalIndication.current,
            role = androidx.compose.ui.semantics.Role.Button,
            onClick = action,
        )
}

@Composable
fun Ui.Panel(
    m: Modifier = Modifier,
    color: Color = card,
    pad: Int = 16,
    gap: Int = 10,
    click: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val surface = m.fillMaxWidth().clip(corners).background(color)
    val outlined = if (p.contrast) surface.border(1.dp, sub.copy(.48f), corners) else surface
    Column(
        press(outlined, click).padding(pad.dp),
        verticalArrangement = Arrangement.spacedBy(gap.dp),
        content = content,
    )
}

@Composable
fun Line(m: Modifier = Modifier, gap: Int = 10, content: @Composable RowScope.() -> Unit) {
    Row(
        m,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap.dp),
        content = content,
    )
}

@Composable
fun Ui.Round(icon: String, key: String, tint: Color = fg, fill: Color = card, action: () -> Unit) {
    Box(
        press(Modifier.size(48.dp).clip(CircleShape).background(fill), action),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(icon, tint, 21, t(key))
    }
}

@Composable
fun Ui.Badge(icon: String, color: Color = blue, size: Int = 40) {
    Box(
        Modifier.size(size.dp)
            .clip(RoundedCornerShape((size * .36f).dp))
            .background(if (dark) blend(card, color, .18f) else blend(color, Color.White, .88f)),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (dark) blend(color, Color.White, .44f) else blend(color, ink, .12f)
        Glyph(icon, tint, (size * .56f).toInt())
    }
}

@Composable
fun Ui.Action(
    key: String,
    icon: String = "",
    m: Modifier = Modifier,
    secondary: Boolean = false,
    enabled: Boolean = true,
    act: () -> Unit,
) {
    val col = if (secondary) link else Color.White
    Row(
        press(
                m.fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .alpha(if (enabled) 1f else .45f)
                    .clip(mid)
                    .background(if (secondary) link.copy(.11f) else accent),
                if (enabled) act else null,
            )
            .padding(10.dp, 11.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != "") Glyph(icon, col, 20)
        Tx(t(key), 15, true, col, center = true)
    }
}

@Composable
fun Ui.Chip(s: String, selected: Boolean = false, icon: String = "", action: () -> Unit) {
    val color = if (selected) bg else fg
    Line(
        press(
                Modifier.heightIn(min = 42.dp)
                    .clip(CircleShape)
                    .background(if (selected) fg else card),
                action,
            )
            .padding(15.dp, 9.dp),
        6,
    ) {
        if (icon != "") Glyph(icon, color, 16)
        Tx(s, 13, true, color, lines = 1)
    }
}

@Composable
fun Ui.Tabs(
    list: List<String>,
    value: String,
    label: (String) -> String = { t(it) },
    choose: (String) -> Unit,
) {
    val state = rememberScrollState()
    Line(Modifier.fillMaxWidth().horizontalScroll(state), 7) {
        list.forEach { k -> Chip(label(k), value == k) { choose(k) } }
    }
}

@Composable
fun Ui.Section(s: String, more: String = "", action: () -> Unit = {}) {
    Line(Modifier.fillMaxWidth().padding(top = 3.dp)) {
        Tx(t(s), 19, true, m = Modifier.weight(1f))
        if (more != "")
            Tx(
                t(more),
                13,
                true,
                link,
                press(Modifier.heightIn(min = 34.dp), action).padding(vertical = 7.dp),
            )
    }
}

@Composable
fun Ui.Cell(
    icon: String,
    title: String,
    detail: String = "",
    color: Color = accent,
    tail: String = "",
    click: (() -> Unit)? = null,
) {
    Line(
        press(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(mid), click)
            .padding(vertical = 5.dp)
    ) {
        Badge(icon, color)
        Column(Modifier.weight(1f)) {
            Tx(title, 15, true, lines = 3)
            if (detail.isNotBlank()) Tx(detail, 13, c = sub)
        }
        if (tail.isNotBlank())
            Box(Modifier.weight(.73f, false)) { Tx(tail, 14, true, link, lines = 2) }
        if (click != null) Glyph("chevronright", sub, 17)
    }
}

@Composable
fun Ui.Toggle(key: String, value: Boolean, detail: String = "", onChange: (Boolean) -> Unit) {
    Line(Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Column(Modifier.weight(1f)) {
            Tx(t(key), 15, true)
            if (detail != "") Tx(t(detail), 13, c = sub)
        }
        Switch(value, onCheckedChange = onChange)
    }
}
