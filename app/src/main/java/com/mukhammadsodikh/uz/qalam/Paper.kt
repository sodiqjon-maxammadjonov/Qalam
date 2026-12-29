package com.mukhammadsodikh.uz.qalam

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

// Very light paper tooth. One small texture is shared across the grid, regardless of note length.
private val fibres by lazy {
    val random = kotlin.random.Random(137)
    val pixels = IntArray(96 * 96) {
        (random.nextInt(7) shl 24) or (if (random.nextBoolean()) 0xffffff else 0x17274a)
    }
    val tile = android.graphics.Bitmap.createBitmap(
        pixels, 96, 96, android.graphics.Bitmap.Config.ARGB_8888
    ).asImageBitmap()
    ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}

internal fun Ui.sheet(base: Modifier, color: Color, paper: Boolean): Modifier {
    // Transparent callouts retain their tint without a dark elevation layer underneath.
    if (color.alpha < .95f) return base.clip(corners).background(color)
    val shade = if (dark) Color.Black else Color(0xff344a88)
    val top = blend(color, Color.White, if (dark) .037f else .14f)
    val lower = blend(color, shade, if (dark) .066f else .021f)
    val edge = if (dark) Color.White.copy(.082f) else ink.copy(.045f)
    return base
        .shadow(if (paper) 9.dp else 4.dp, corners, clip = false,
            ambientColor = shade, spotColor = shade)
        .clip(corners)
        .background(Brush.verticalGradient(listOf(top, lower)))
        .then(if (paper) Modifier.background(fibres) else Modifier)
        .border(if (p.contrast) 1.dp else .7.dp, if (p.contrast) sub.copy(.48f) else edge, corners)
}

// A curled corner belongs to the paper, outside the label's text bounds.
internal fun Modifier.foldedCorner(color: Color) = drawWithCache {
    val r = 28.dp.toPx()
    val x = size.width - r
    val crease = Path().apply {
        moveTo(x, 0f)
        lineTo(size.width, r)
        lineTo(x + r * .34f, r)
        quadraticTo(x, r, x, r * .64f)
        close()
    }
    val curl = Brush.linearGradient(
        listOf(blend(color, Color.White, .46f), color, blend(color, ink, .15f)),
        start = Offset(x, r), end = Offset(size.width, 0f)
    )
    val shade = Brush.radialGradient(listOf(ink.copy(.19f), Color.Transparent),
        center = Offset(x + .22f * r, .8f * r), radius = r * .82f)
    onDrawWithContent {
        drawContent()
        drawCircle(shade, radius = r * .82f, center = Offset(x + .22f * r, .8f * r))
        drawPath(crease, curl)
    }
}

// The two sheets are decorative. Keep the text, hit areas and scroll coordinates upright.
// Draw behind the content rather than allocating textures the full height of a long list.
@Composable
internal fun Ui.PaperStack(enabled: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val layers = if (!enabled) Modifier else Modifier.drawWithCache {
        val width = size.width
        val height = size.height
        val inset = 11.dp.toPx()
        val sheetSize = Size(width - inset * 2f, height - 34.dp.toPx())
        val origin = Offset(inset, 17.dp.toPx())
        // Limit the projected overhang on tall lists and on wide tablet windows.
        val tilt = minOf(4.7f, 960.dp.toPx() / height, 1380.dp.toPx() / width)
        val mint = if (dark) Color(0xff23584f) else Color(0xffa4deca)
        val cream = if (dark) Color(0xff665035) else Color(0xffffefb9)
        val shade = if (dark) Color.Black else ink
        val radius = CornerRadius(3.dp.toPx())
        val gradients = listOf(mint, cream).map { color ->
            Brush.linearGradient(listOf(blend(color, Color.White, .12f), color,
                blend(color, shade, .05f)), Offset.Zero, Offset(width, height))
        }
        onDrawBehind {
            gradients.forEachIndexed { index, gradient ->
                rotate(if (index == 0) -tilt else tilt * .84f) {
                    for (i in 1..4) {
                        val r = i * 1.15.dp.toPx()
                        drawRoundRect(shade.copy(alpha = if (dark) .043f else .017f),
                            origin + Offset(-r, 4.dp.toPx() - r),
                            Size(sheetSize.width + 2 * r, sheetSize.height + 2 * r),
                            CornerRadius(radius.x + r))
                    }
                    drawRoundRect(gradient, origin, sheetSize, radius)
                    drawRoundRect(fibres, origin, sheetSize, radius)
                }
            }
        }
    }.padding(horizontal = 12.dp, vertical = 29.dp)
    Column(Modifier.fillMaxWidth().then(layers),
        verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
}

@Composable
internal fun Ui.Checklist(note: Note, linked: List<Entry>) {
    val paid = remember(linked) { linked.filter { it.item.isNotEmpty() }.associateBy { it.item } }
    val done = note.tasks.count { it.checked }
    Panel(paper = true, pad = 12, gap = 0) {
        Line(Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
            Box(Modifier.weight(1f)) { Meter(done.toFloat() / note.tasks.size, good) }
            Tx("$done / ${note.tasks.size}", 13, true, good)
        }
        note.tasks.forEachIndexed { index, item ->
            key(item.id) {
                if (index > 0) Box(Modifier.fillMaxWidth().padding(start = 52.dp, end = 12.dp)
                    .height(.7.dp).background(sub.copy(if (p.contrast) .32f else .12f)))
                TaskLine(note, item, paid[item.id])
            }
        }
    }
}

@Composable
private fun Ui.TaskLine(note: Note, item: Item, entry: Entry?) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val lift by animateFloatAsState(
        if (pressed) 1f else 0f, tween(if (p.animate) 140 else 0), label = "rowLift"
    )
    val checked by animateFloatAsState(
        if (item.checked) 1f else 0f, tween(if (p.animate) 220 else 0), label = "rowCheck"
    )
    Line(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .graphicsLayer {
                scaleX = 1f + lift * .024f
                scaleY = 1f + lift * .024f
                shadowElevation = lift * 9.dp.toPx()
                shape = mid
            }
            .clip(mid)
            .background(blend(card, good, checked * .06f).copy(alpha = maxOf(checked, lift))),
        0,
    ) {
        // One accessible checkbox target per row. The wallet remains a separate action.
        Line(
            Modifier.weight(1f).heightIn(min = 56.dp)
                .toggleable(
                    value = item.checked, enabled = note.active, role = Role.Checkbox,
                    interactionSource = source, indication = null,
                ) { value ->
                    val current = b.data.note(note.id)?.takeIf { it.active } ?: return@toggleable
                    b.put(current.copy(tasks = current.tasks.map {
                        if (it.id == item.id) it.copy(checked = value) else it
                    }))
                },
            4,
        ) {
            Checkbox(
                checked = item.checked,
                onCheckedChange = null,
                modifier = Modifier.size(48.dp),
                enabled = note.active,
                colors = CheckboxDefaults.colors(
                    checkedColor = if (dark) link else accent,
                    checkmarkColor = if (dark) ink else Color.White,
                    uncheckedColor = sub,
                ),
            )
            Column(Modifier.weight(1f).padding(vertical = 9.dp)) {
                Tx(item.text, 15, true)
                if (item.price.isNotBlank() && p.mode != "notebook")
                    Tx(fmt(item.price.num(), note.currency), 13, c = sub)
            }
        }
        if (note.active && p.mode != "notebook") {
            val tint = if (entry == null) link else good
            Round(
                if (entry == null) "wallet" else "circlecheck",
                if (entry == null) "pay" else "paid",
                tint, tint.copy(.07f),
            ) {
                if (entry != null) go("entry", entry.id, entry)
                else go("entry", seed = b.entry(note = note.id, item = item))
            }
        }
    }
}
