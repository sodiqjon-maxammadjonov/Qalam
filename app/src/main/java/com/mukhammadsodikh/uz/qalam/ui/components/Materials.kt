package com.mukhammadsodikh.uz.qalam.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.ui.theme.DesignStyle
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.ui.theme.IosColors
import kotlin.math.max

/*
 * Four surface languages. Every card, button, field and bar in the app goes through
 * cardSurface / insetSurface / thumbSurface / glass, so changing Settings > Design
 * restyles the whole app at once.
 *
 *  GLASS  frosted, translucent, bright rim          (Liquid-Glass-like)
 *  CLAY   solid, chunky, inner highlight + inner shade + tinted outer shadow
 *  NEU    surface colour == background, one light + one dark outer shadow
 *  SKEU   real materials: paper, brushed metal, bevels, stitching
 */

/** Soft blurred-looking shadow from stacked translucent rounded rects (works on every API level). */
fun Modifier.softShadow(color: Color, dx: Dp, dy: Dp, spread: Dp, shape: Shape, alpha: Float, steps: Int = 9): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val r = (outline as? Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f
    val sp = spread.toPx()
    val ox = dx.toPx()
    val oy = dy.toPx()
    for (k in 0 until steps) {
        val outer = (k + 1f) / steps
        val inner = k.toFloat() / steps
        val a = alpha * ((1f - inner) * (1f - inner) - (1f - outer) * (1f - outer))
        val infl = sp * outer
        drawRoundRect(
            color = color.copy(alpha = a.coerceIn(0f, 1f)),
            topLeft = Offset(ox - infl, oy - infl),
            size = Size(size.width + 2 * infl, size.height + 2 * infl),
            cornerRadius = CornerRadius(r + infl)
        )
    }
}

/* ------------------------------------------------------------------ neumorphism */

fun Modifier.neuRaised(shape: Shape, c: IosColors, depth: Dp = 8.dp, fill: Brush? = null): Modifier =
    this
        .softShadow(c.shadowDark, depth * 0.7f, depth * 0.7f, depth * 1.8f, shape, if (c.dark) 0.85f else 0.62f)
        .softShadow(c.shadowLight, -depth * 0.7f, -depth * 0.7f, depth * 1.8f, shape, if (c.dark) 0.45f else 0.95f)
        .clip(shape)
        .background(
            fill ?: Brush.linearGradient(
                listOf(lerp(c.card, Color.White, if (c.dark) 0.04f else 0.38f), lerp(c.card, c.shadowDark, if (c.dark) 0.25f else 0.10f))
            )
        )

fun Modifier.neuInset(shape: Shape, c: IosColors, base: Color? = null): Modifier =
    this
        .clip(shape)
        .background(base ?: c.card)
        .drawBehind {
            drawRect(
                Brush.linearGradient(
                    listOf(
                        c.shadowDark.copy(alpha = if (c.dark) 0.70f else 0.38f),
                        Color.Transparent,
                        c.shadowLight.copy(alpha = if (c.dark) 0.30f else 0.85f)
                    ),
                    start = Offset.Zero, end = Offset(size.width, size.height)
                )
            )
        }

/* ------------------------------------------------------------------ claymorphism */

fun Modifier.clayPuff(shape: Shape, base: Color, c: IosColors, lift: Dp = 10.dp): Modifier =
    this
        .softShadow(lerp(c.shadowDark, base, 0.35f), 0.dp, lift * 0.7f, lift * 1.9f, shape, if (c.dark) 0.7f else 0.5f)
        .clip(shape)
        .background(Brush.linearGradient(listOf(lerp(base, Color.White, if (c.dark) 0.16f else 0.30f), base, lerp(base, c.shadowDark, 0.22f))))
        .drawBehind {
            val m = max(size.width, size.height)
            // inner highlight, top-left
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = if (c.dark) 0.30f else 0.62f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.16f), radius = m * 0.55f
                )
            )
            // inner shade, bottom-right
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, c.shadowDark.copy(alpha = 0.24f)),
                    start = Offset(size.width * 0.40f, size.height * 0.40f), end = Offset(size.width, size.height)
                )
            )
        }
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = if (c.dark) 0.35f else 0.8f), Color.Transparent)), shape)

fun Modifier.clayInset(shape: Shape, c: IosColors, base: Color? = null): Modifier =
    this
        .clip(shape)
        .background(base ?: lerp(c.bg, c.shadowDark, if (c.dark) 0.35f else 0.10f))
        .drawBehind {
            drawRect(
                Brush.linearGradient(
                    listOf(c.shadowDark.copy(alpha = if (c.dark) 0.5f else 0.22f), Color.Transparent),
                    start = Offset.Zero, end = Offset(size.width * 0.6f, size.height * 0.9f)
                )
            )
        }

/* ------------------------------------------------------------------ skeuomorphism */

fun Modifier.paperCard(shape: Shape, c: IosColors, base: Color = c.card): Modifier =
    this
        .softShadow(Color.Black, 0.dp, 3.dp, 9.dp, shape, if (c.dark) 0.6f else 0.36f)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(lerp(base, Color.White, if (c.dark) 0.06f else 0.25f), base, lerp(base, c.shadowDark, 0.10f))))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.dark) 0.18f else 0.85f), c.shadowDark.copy(alpha = 0.35f))), shape)

fun Modifier.skeuButton(shape: Shape, base: Color, c: IosColors, lift: Dp = 8.dp): Modifier =
    this
        .softShadow(Color.Black, 0.dp, lift * 0.4f, lift * 1.1f, shape, 0.45f)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(lerp(base, Color.White, 0.35f), base, lerp(base, Color.Black, 0.22f))))
        .drawBehind {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.04f)),
                    startY = 0f, endY = size.height * 0.55f
                ),
                size = Size(size.width, size.height * 0.55f)
            )
        }
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.35f))), shape)

fun Modifier.skeuInset(shape: Shape, c: IosColors, base: Color? = null): Modifier =
    this
        .clip(shape)
        .background(base ?: lerp(c.card, c.shadowDark, if (c.dark) 0.35f else 0.14f))
        .drawBehind {
            drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent), startY = 0f, endY = size.height * 0.45f))
        }
        .border(1.dp, Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.30f), Color.White.copy(alpha = if (c.dark) 0.15f else 0.55f))), shape)

/* ------------------------------------------------------------------ style-aware API */

/** Content surface: cards, groups, tiles. `tint` colours the surface (notes, categories). */
fun Modifier.cardSurface(shape: Shape, tint: Color = Color.Unspecified): Modifier = composed {
    val c = Ios.colors
    when (c.style) {
        DesignStyle.GLASS -> {
            val base = this
                .softShadow(Color.Black, 0.dp, 2.dp, 8.dp, shape, if (c.dark) 0f else 0.10f)
                .clip(shape)
                .background(c.card)
            if (tint.isSpecified) base
                .background(tint.copy(alpha = if (c.dark) 0.20f else 0.16f))
                .border(0.6.dp, tint.copy(alpha = 0.30f), shape)
            else base
        }
        DesignStyle.NEU -> this.neuRaised(
            shape, c, 7.dp,
            if (tint.isSpecified) Brush.linearGradient(listOf(lerp(c.card, tint, 0.22f), lerp(c.card, tint, 0.12f))) else null
        )
        DesignStyle.CLAY -> this.clayPuff(shape, if (tint.isSpecified) lerp(c.card, tint, if (c.dark) 0.45f else 0.38f) else c.card, c, 9.dp)
        DesignStyle.SKEU -> this.paperCard(shape, c, if (tint.isSpecified) lerp(c.card, tint, 0.30f) else c.card)
    }
}

/** Sunken surface: text fields, tracks, search bars. */
fun Modifier.insetSurface(shape: Shape, base: Color? = null): Modifier = composed {
    val c = Ios.colors
    when (c.style) {
        DesignStyle.GLASS -> this.clip(shape).background(base ?: c.fill)
        DesignStyle.NEU -> this.neuInset(shape, c, base)
        DesignStyle.CLAY -> this.clayInset(shape, c, base)
        DesignStyle.SKEU -> this.skeuInset(shape, c, base)
    }
}

/** Raised knob that sits on an inset track (switch thumb, segment thumb). */
fun Modifier.thumbSurface(shape: Shape): Modifier = composed {
    val c = Ios.colors
    when (c.style) {
        DesignStyle.GLASS -> this
            .shadow(2.dp, shape)
            .clip(shape)
            .background(if (c.dark) Color(0xFF636366) else Color.White)
        else -> this.glass(shape, 5.dp)
    }
}

/** Floating control layer: bars, buttons, pills, toasts. `tint` makes it a coloured (primary) control. */
fun Modifier.glass(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    elevation: Dp = 14.dp,
    tint: Color = Color.Unspecified,
    tintStrength: Float = 0.8f
): Modifier = composed {
    val c = Ios.colors
    when (c.style) {
        DesignStyle.GLASS -> this.glassBody(shape, elevation, tint, tintStrength)
        DesignStyle.NEU -> this.neuRaised(
            shape, c, (elevation * 0.55f).coerceAtLeast(3.dp),
            if (tint.isSpecified) Brush.linearGradient(listOf(lerp(tint, Color.White, 0.14f), lerp(tint, Color.Black, 0.14f))) else null
        )
        DesignStyle.CLAY -> this.clayPuff(shape, if (tint.isSpecified) tint else c.card, c, elevation)
        DesignStyle.SKEU -> this.skeuButton(
            shape, if (tint.isSpecified) tint else if (c.dark) Color(0xFF4A423B) else Color(0xFFD9D6CF), c, elevation
        )
    }
}
