@file:OptIn(ExperimentalFoundationApi::class)

package com.mukhammadsodikh.uz.qalam.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.ui.theme.DesignStyle
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.ui.theme.LocalHaptics
import com.mukhammadsodikh.uz.qalam.util.Fmt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ---------------------------------------------------------------- typography (Inter ~ SF Pro) */

object Inter {
    val family = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold)
    )
}

object T {
    private fun s(size: Int, w: FontWeight, ls: Double, lh: Int) = TextStyle(
        fontFamily = Inter.family, fontWeight = w, fontSize = size.sp, letterSpacing = ls.sp, lineHeight = lh.sp
    )

    val display = s(44, FontWeight.Bold, -1.3, 50)
    val largeTitle = s(34, FontWeight.Bold, -0.9, 40)
    val title1 = s(28, FontWeight.Bold, -0.7, 34)
    val title2 = s(22, FontWeight.SemiBold, -0.5, 28)
    val title3 = s(20, FontWeight.SemiBold, -0.4, 25)
    val headline = s(17, FontWeight.SemiBold, -0.35, 22)
    val body = s(17, FontWeight.Normal, -0.35, 22)
    val callout = s(16, FontWeight.Normal, -0.3, 21)
    val subhead = s(15, FontWeight.Normal, -0.25, 20)
    val subheadSemi = s(15, FontWeight.SemiBold, -0.25, 20)
    val footnote = s(13, FontWeight.Normal, -0.1, 18)
    val footnoteSemi = s(13, FontWeight.SemiBold, -0.1, 18)
    val caption = s(12, FontWeight.Normal, 0.0, 16)
    val tab = s(10, FontWeight.Medium, 0.0, 12)
}

@Composable
fun Txt(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    align: TextAlign = TextAlign.Unspecified
) {
    BasicText(text, modifier, style = style.copy(color = color, textAlign = align), overflow = overflow, maxLines = maxLines)
}

/* ---------------------------------------------------------------- feedback & gestures */

@Composable
fun rememberTick(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val on = LocalHaptics.current
    return remember(haptic, on) {
        {
            if (on) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
}

/** Springy press-down scale, no ripple: the iOS feel. */
fun Modifier.bounceClick(onLongClick: (() -> Unit)? = null, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.55f, stiffness = 520f), label = "press")
    graphicsLayer { scaleX = s; scaleY = s }
        .combinedClickable(interactionSource = src, indication = null, onLongClick = onLongClick, onClick = onClick)
}

/** Click without any visual feedback. */
fun Modifier.plainClick(onClick: () -> Unit): Modifier = composed {
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
}

/** Finger-following 3D tilt with a springy press scale. Never consumes touches. */
fun Modifier.tilt3d(maxDegrees: Float = 9f, pressScale: Float = 0.97f): Modifier = composed {
    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    val scl = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val slop = with(LocalDensity.current) { 48.dp.toPx() }
    val spec = spring<Float>(dampingRatio = 0.55f, stiffness = 260f)
    Modifier
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val w = size.width.toFloat().coerceAtLeast(1f)
                val h = size.height.toFloat().coerceAtLeast(1f)
                fun aim(p: Offset) {
                    val nx = ((p.x / w) - 0.5f) * 2f
                    val ny = ((p.y / h) - 0.5f) * 2f
                    scope.launch { rotY.animateTo((nx * maxDegrees).coerceIn(-maxDegrees, maxDegrees), spec) }
                    scope.launch { rotX.animateTo((-ny * maxDegrees).coerceIn(-maxDegrees, maxDegrees), spec) }
                }
                fun release() {
                    scope.launch { rotX.animateTo(0f, spec) }
                    scope.launch { rotY.animateTo(0f, spec) }
                    scope.launch { scl.animateTo(1f, spec) }
                }
                scope.launch { scl.animateTo(pressScale, spec) }
                aim(down.position)
                var tracking = true
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val c = event.changes.firstOrNull() ?: break
                    if (!c.pressed) break
                    if (tracking) {
                        if ((c.position - down.position).getDistance() > slop) {
                            tracking = false
                            release()
                        } else {
                            aim(c.position)
                        }
                    }
                }
                release()
            }
        }
        .graphicsLayer {
            rotationX = rotX.value
            rotationY = rotY.value
            scaleX = scl.value
            scaleY = scl.value
            cameraDistance = 14f * density
        }
}

/* ---------------------------------------------------------------- materials */

/**
 * Liquid-glass look for the floating control layer: dimmed translucent body,
 * specular sheen, light rim and a soft shadow. Use only on bars, buttons, sheets, toasts.
 */
internal fun Modifier.glassBody(
    shape: Shape,
    elevation: Dp,
    tint: Color,
    tintStrength: Float
): Modifier = composed {
    val c = Ios.colors
    val top = if (tint.isSpecified) lerp(c.glassTop, tint, tintStrength) else c.glassTop
    val bottom = if (tint.isSpecified) lerp(c.glassBottom, tint.copy(alpha = 0.85f), tintStrength) else c.glassBottom
    val rim = if (c.dark) 0.5f else 0.95f
    this
        .shadow(elevation, shape, ambientColor = Color.Black.copy(alpha = 0.20f), spotColor = Color.Black.copy(alpha = 0.26f))
        .clip(shape)
        .background(c.bg.copy(alpha = if (tint.isSpecified) 0.0f else 0.62f))
        .background(Brush.verticalGradient(listOf(top, bottom)))
        .drawBehind {
            drawRect(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = if (c.dark) 0.18f else 0.50f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.65f, size.height * 0.75f)
                )
            )
        }
        .border(
            0.8.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = rim), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = rim * 0.55f))),
            shape
        )
}

/** Backdrop. Glass: drifting colour wash. Clay: pastel blobs. Neumorphism: flat. Skeuomorphism: linen + vignette. */
@Composable
fun Wallpaper(modifier: Modifier = Modifier) {
    val c = Ios.colors
    val t = rememberInfiniteTransition(label = "wallpaper")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(1f, 0f, infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    when (c.style) {
        DesignStyle.GLASS -> {
            val purple = if (c.dark) Color(0xFFBF5AF2) else Color(0xFFAF52DE)
            val teal = if (c.dark) Color(0xFF40C8E0) else Color(0xFF30B0C7)
            val strength = if (c.dark) 0.40f else 0.26f
            Canvas(modifier.fillMaxSize().background(c.bg)) {
                fun blob(color: Color, cx: Float, cy: Float, r: Float) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(color.copy(alpha = strength), Color.Transparent), center = Offset(cx, cy), radius = r),
                        radius = r, center = Offset(cx, cy)
                    )
                }
                blob(c.accent, size.width * (0.05f + 0.55f * a), size.height * (0.04f + 0.14f * b), size.width * 0.95f)
                blob(purple, size.width * (0.98f - 0.45f * b), size.height * (0.42f + 0.10f * a), size.width * 0.80f)
                blob(teal, size.width * (0.15f + 0.35f * a), size.height * (0.95f - 0.10f * b), size.width * 0.85f)
            }
        }
        DesignStyle.CLAY -> {
            val pink = Color(0xFFFF8FB8)
            val sun = Color(0xFFFFD36B)
            val strength = if (c.dark) 0.28f else 0.50f
            Canvas(modifier.fillMaxSize().background(c.bg)) {
                fun blob(color: Color, cx: Float, cy: Float, r: Float) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(color.copy(alpha = strength), Color.Transparent), center = Offset(cx, cy), radius = r),
                        radius = r, center = Offset(cx, cy)
                    )
                }
                blob(c.accent, size.width * (0.10f + 0.40f * a), size.height * (0.08f + 0.10f * b), size.width * 0.80f)
                blob(pink, size.width * (0.95f - 0.35f * b), size.height * (0.50f + 0.08f * a), size.width * 0.70f)
                blob(sun, size.width * (0.20f + 0.30f * b), size.height * (0.98f - 0.08f * a), size.width * 0.75f)
            }
        }
        DesignStyle.NEU -> Box(modifier.fillMaxSize().background(c.bg))
        DesignStyle.SKEU -> Canvas(modifier.fillMaxSize().background(c.bg)) {
            val step = 5.dp.toPx()
            val line = (if (c.dark) Color.White else Color.Black).copy(alpha = 0.035f)
            var x = -size.height
            while (x < size.width) {
                drawLine(line, Offset(x, 0f), Offset(x + size.height, size.height), 1f)
                x += step
            }
            x = 0f
            while (x < size.width + size.height) {
                drawLine(line, Offset(x, 0f), Offset(x - size.height, size.height), 1f)
                x += step
            }
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = if (c.dark) 0.40f else 0.20f)),
                    center = Offset(size.width / 2f, size.height / 2f), radius = maxOf(size.width, size.height) * 0.78f
                )
            )
        }
    }
}

/* ---------------------------------------------------------------- controls */

@Composable
fun GlassCircleButton(icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 40.dp, tint: Color = Color.Unspecified, iconTint: Color = Color.Unspecified) {
    val c = Ios.colors
    val tick = rememberTick()
    Box(
        modifier.size(size).bounceClick { tick(); onClick() }.glass(CircleShape, 10.dp, tint),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (iconTint.isSpecified) iconTint else c.label, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun IosButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, filled: Boolean = true, color: Color = Color.Unspecified) {
    val c = Ios.colors
    val tick = rememberTick()
    val base = if (color.isSpecified) color else c.accent
    val bg = SolidColor(base.copy(alpha = 0.15f))
    Box(
        modifier
            .height(52.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .then(if (enabled) Modifier.bounceClick { tick(); onClick() } else Modifier)
            .then(
                when {
                    filled -> Modifier.glass(CircleShape, 10.dp, base, 0.92f)
                    c.style == DesignStyle.GLASS -> Modifier.clip(CircleShape).background(bg)
                    else -> Modifier.glass(CircleShape, 8.dp)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Txt(text, T.headline, if (filled) Color.White else base, Modifier.padding(horizontal = 28.dp), maxLines = 1)
    }
}

@Composable
fun IosInput(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    leadingTint: Color = Color.Unspecified,
    clearable: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val c = Ios.colors
    Row(
        modifier.fillMaxWidth().height(46.dp).insetSurface(shape).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Icon(leading, null, tint = if (leadingTint.isSpecified) leadingTint else c.label2, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Txt(hint, T.body, c.label3, maxLines = 1)
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = T.body.copy(color = c.label), cursorBrush = SolidColor(c.accent),
                keyboardOptions = keyboardOptions, modifier = Modifier.fillMaxWidth()
            )
        }
        if (clearable) {
            AnimatedVisibility(value.isNotEmpty(), enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                Icon(Icons.Rounded.Cancel, null, tint = c.label3, modifier = Modifier.size(20.dp).plainClick { onChange("") })
            }
        }
    }
}

@Composable
fun IosSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Ios.colors
    val tick = rememberTick()
    val x by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "switch")
    val off = if (c.style == DesignStyle.GLASS) Color(0x52787880) else null
    val track = if (off != null) lerp(off, c.green, x.coerceIn(0f, 1f)) else null
    Box(
        Modifier.width(51.dp).height(31.dp)
            .insetSurface(CircleShape, track)
            .then(if (track == null && checked) Modifier.background(c.green.copy(alpha = 0.55f * x.coerceIn(0f, 1f))) else Modifier)
            .plainClick { tick(); onChange(!checked) }.padding(2.dp)
    ) {
        Box(Modifier.offset(x = (20f * x).dp).size(27.dp).thumbSurface(CircleShape))
    }
}

@Composable
fun IosSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val tick = rememberTick()
    BoxWithConstraints(modifier.height(38.dp).insetSurface(RoundedCornerShape(11.dp)).padding(2.dp)) {
        val w = maxWidth / options.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.8f, stiffness = 520f), label = "segment")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().thumbSurface(RoundedCornerShape(9.dp))
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, o ->
                Box(Modifier.weight(1f).fillMaxHeight().plainClick { tick(); onSelect(i) }, contentAlignment = Alignment.Center) {
                    Txt(o, if (i == selected) T.footnoteSemi else T.footnote, c.label, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun IosIconSquare(icon: ImageVector, color: Color, size: Dp = 32.dp) {
    val st = Ios.colors.style
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.22f), color)))
            .then(
                when (st) {
                    DesignStyle.CLAY -> Modifier.drawBehind {
                        drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), center = Offset(this.size.width * 0.28f, this.size.height * 0.2f), radius = this.size.width * 0.8f))
                        drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)), start = Offset(this.size.width * 0.4f, this.size.height * 0.4f), end = Offset(this.size.width, this.size.height)))
                    }
                    DesignStyle.SKEU -> Modifier.drawBehind {
                        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent), startY = 0f, endY = this.size.height * 0.5f), size = androidx.compose.ui.geometry.Size(this.size.width, this.size.height * 0.5f))
                    }.border(0.8.dp, Color.Black.copy(alpha = 0.28f), RoundedCornerShape(size * 0.28f))
                    else -> Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.58f))
    }
}

/* ---------------------------------------------------------------- layout helpers */

@Composable
fun GroupedCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).cardSurface(RoundedCornerShape(22.dp)),
        content = content
    )
}

@Composable
fun Hairline(startInset: Dp = 16.dp) {
    Box(Modifier.fillMaxWidth().padding(start = startInset).height(0.5.dp).background(Ios.colors.separator))
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Txt(text, T.footnote, Ios.colors.label2, modifier.padding(start = 32.dp, end = 32.dp, top = 22.dp, bottom = 7.dp))
}

@Composable
fun EmptyHint(icon: ImageVector, title: String, hint: String, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val s = remember { Animatable(0.5f) }
    LaunchedEffect(Unit) { s.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 200f)) }
    Column(modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(88.dp).graphicsLayer { scaleX = s.value; scaleY = s.value }
                .clip(CircleShape).background(c.accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = c.accent, modifier = Modifier.size(42.dp)) }
        Spacer(Modifier.height(18.dp))
        Txt(title, T.title3, c.label, align = TextAlign.Center)
        if (hint.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Txt(hint, T.subhead, c.label2, align = TextAlign.Center)
        }
    }
}

/** Number that counts up whenever its value changes. */
@Composable
fun CountUp(value: Double, code: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(value) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    Txt(Fmt.money(value * progress.value, code), style, color, modifier, maxLines = 1)
}

/** Fade + rise + tiny scale, delayed by `index`: sections glide in one after another. */
fun Modifier.staggerIn(index: Int, stepMs: Long = 55L): Modifier = composed {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * stepMs)
        shown = true
    }
    val a by animateFloatAsState(if (shown) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 160f), label = "stagger")
    graphicsLayer {
        alpha = a.coerceIn(0f, 1f)
        translationY = (1f - a) * 46f
        val sc = 0.96f + 0.04f * a
        scaleX = sc
        scaleY = sc
    }
}
