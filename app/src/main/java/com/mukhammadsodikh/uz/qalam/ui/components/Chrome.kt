package com.mukhammadsodikh.uz.qalam.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.i18n.L
import com.mukhammadsodikh.uz.qalam.i18n.t
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- large-title bar */

@Composable
fun headerSpace(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 108.dp

/** Full-width backdrop that fades in once the large title has collapsed. */
@Composable
fun CollapsedBarBackground(progress: Float, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier.fillMaxWidth().height(top + 52.dp).graphicsLayer { alpha = progress }) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.97f), c.bg.copy(alpha = 0.82f)))))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(0.5.dp).background(c.separator))
    }
}

@Composable
fun LargeTitleBar(title: String, progress: Float, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val p = progress
    Box(modifier.fillMaxWidth().height(top + 108.dp)) {
        AnimatedContent(
            targetState = title,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "titles"
        ) { t ->
            Box(Modifier.fillMaxWidth().height(top + 108.dp)) {
                Box(Modifier.fillMaxWidth().padding(top = top).height(52.dp).graphicsLayer { alpha = p }, contentAlignment = Alignment.Center) {
                    Txt(t, T.headline, c.label, maxLines = 1)
                }
                Txt(
                    t, T.largeTitle, c.label,
                    Modifier.padding(start = 20.dp, top = top + 54.dp).graphicsLayer {
                        alpha = (1f - p * 1.8f).coerceIn(0f, 1f)
                        translationY = -p * 24f
                    },
                    maxLines = 1
                )
            }
        }
        GlassCircleButton(
            Icons.Outlined.Settings, onSettings,
            Modifier.align(Alignment.TopEnd).padding(top = top + 6.dp, end = 16.dp), size = 40.dp
        )
    }
}

/* ---------------------------------------------------------------- floating tab bar */

data class TabItem(val outlined: ImageVector, val filled: ImageVector, val label: String)

@Composable
fun FloatingTabs(selected: Int, onSelect: (Int) -> Unit, tabs: List<TabItem>, compact: Boolean, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val tick = rememberTick()
    val h by animateDpAsState(if (compact) 50.dp else 62.dp, spring(dampingRatio = 0.8f, stiffness = 400f), label = "tabs-h")
    BoxWithConstraints(modifier.height(h).glass(CircleShape, 22.dp).padding(4.dp)) {
        val w = maxWidth / tabs.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.72f, stiffness = 380f), label = "thumb")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape)
                .background(c.accent.copy(alpha = 0.17f))
                .border(0.6.dp, Color.White.copy(alpha = if (c.dark) 0.25f else 0.7f), CircleShape)
        )
        Row(Modifier.fillMaxSize()) {
            tabs.forEachIndexed { i, tab ->
                val sel = i == selected
                val tint by animateColorAsState(if (sel) c.accent else c.label2, spring(stiffness = 400f), label = "tab-tint")
                Column(
                    Modifier.weight(1f).fillMaxHeight().plainClick { tick(); onSelect(i) },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(if (sel) tab.filled else tab.outlined, null, tint = tint, modifier = Modifier.size(24.dp))
                    AnimatedVisibility(!compact, enter = fadeIn(), exit = fadeOut()) {
                        Txt(tab.label, T.tab, tint, maxLines = 1)
                    }
                }
            }
        }
    }
}

/* ---------------------------------------------------------------- iOS sheet */

@Composable
fun IosSheet(
    onDismiss: () -> Unit,
    heightFraction: Float = 0.93f,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val c = Ios.colors
    val scope = rememberCoroutineScope()
    val hidden = remember { Animatable(1f) } // 1 = fully below the screen, 0 = shown
    var heightPx by remember { mutableIntStateOf(1) }

    fun close() {
        scope.launch {
            hidden.animateTo(1f, spring(dampingRatio = 1f, stiffness = 420f))
            onDismiss()
        }
    }

    LaunchedEffect(Unit) { hidden.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 330f)) }
    BackHandler { close() }

    val shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)
    val topGap = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenH = maxHeight
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f * (1f - hidden.value).coerceIn(0f, 1f)))
                .plainClick { close() }
        )
        // The wrapper rides above the keyboard (imePadding); the sheet shrinks to the space that is left.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().padding(top = topGap),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxWidth()
                    .heightIn(max = screenH * heightFraction).fillMaxHeight()
                    .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
                    .graphicsLayer { translationY = hidden.value * heightPx }
                    .clip(shape)
                    .background(c.sheet)
                    .border(
                        0.8.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.dark) 0.35f else 0.9f), Color.Transparent)),
                        shape
                    )
            ) {
                Box(
                    Modifier.fillMaxWidth().height(28.dp).pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (hidden.value > 0.25f) close()
                                else scope.launch { hidden.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f)) }
                            },
                            onDragCancel = { scope.launch { hidden.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f)) } },
                            onVerticalDrag = { change, dy ->
                                change.consume()
                                scope.launch { hidden.snapTo((hidden.value + dy / heightPx).coerceIn(0f, 1f)) }
                            }
                        )
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(38.dp).height(5.dp).clip(CircleShape).background(c.label3))
                }
                content { close() }
            }
        }
    }
}

/** Standard sheet title row: Cancel · Title · Action. */
@Composable
fun SheetBar(title: String, left: String?, onLeft: () -> Unit, right: String?, onRight: () -> Unit, rightEnabled: Boolean = true) {
    val c = Ios.colors
    val tick = rememberTick()
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (left != null) Txt(left, T.body, c.accent, Modifier.bounceClick { tick(); onLeft() }.padding(vertical = 8.dp), maxLines = 1)
        }
        Txt(title, T.headline, c.label, maxLines = 1, align = TextAlign.Center)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (right != null) {
                Txt(
                    right, T.headline, if (rightEnabled) c.accent else c.label3,
                    (if (rightEnabled) Modifier.bounceClick { tick(); onRight() } else Modifier).padding(vertical = 8.dp),
                    maxLines = 1
                )
            }
        }
    }
}

/* ---------------------------------------------------------------- toast */

@Composable
fun GlassToast(message: String, action: String?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    Row(modifier.glass(CircleShape, 18.dp).padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(message, T.subheadSemi, c.label, maxLines = 1)
        if (action != null) {
            Spacer(Modifier.width(16.dp))
            Txt(action, T.subheadSemi, c.accent, Modifier.bounceClick { onAction() }, maxLines = 1)
        }
    }
}

/* ---------------------------------------------------------------- splash */

/** The Qalam mark, animated: the note is written line by line, the pencil follows, a sparkle pops. */
@Composable
fun SplashOverlay(onDone: () -> Unit) {
    val c = Ios.colors
    val word = "Qalam"
    val tagline = L.splashTag.t()
    val fade = remember { Animatable(0f) }
    val pop = remember { Animatable(0.4f) }
    val ring = remember { Animatable(0f) }
    val write = remember { Animatable(0f) }
    val settle = remember { Animatable(0f) }
    val spark = remember { Animatable(0f) }
    val out = remember { Animatable(1f) }
    var letters by remember { mutableIntStateOf(0) }

    val pencil = remember {
        Path().apply { moveTo(60f, 83f); lineTo(62f, 71.8f); lineTo(75.9f, 52.1f); lineTo(84f, 57.9f); lineTo(70.2f, 77.6f); close() }
    }
    val pencilTip = remember {
        Path().apply { moveTo(60f, 83f); lineTo(62f, 71.8f); lineTo(70.2f, 77.6f); close() }
    }
    val star = remember {
        Path().apply {
            val r = 9f
            val k = 2.4f
            moveTo(0f, -r); quadraticBezierTo(k, -k, r, 0f); quadraticBezierTo(k, k, 0f, r)
            quadraticBezierTo(-k, k, -r, 0f); quadraticBezierTo(-k, -k, 0f, -r); close()
        }
    }

    LaunchedEffect(Unit) {
        launch { fade.animateTo(1f, tween(380)) }
        launch { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 180f)) }
        launch { ring.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) }
        delay(500)
        write.animateTo(3f, tween(1200, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
        launch { settle.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        launch { spark.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 260f)) }
        for (i in 1..word.length) {
            letters = i
            delay(65)
        }
        delay(800)
        out.animateTo(0f, tween(450))
        onDone()
    }

    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = out.value; scaleX = 1f + (1f - out.value) * 0.06f; scaleY = 1f + (1f - out.value) * 0.06f }
            .background(c.bg).plainClick { },
        contentAlignment = Alignment.Center
    ) {
        Wallpaper()
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(c.accent.copy(alpha = 0f), c.accent, Color.White.copy(alpha = 0.9f))),
                        startAngle = -90f, sweepAngle = 360f * ring.value, useCenter = false,
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Box(
                    Modifier.size(118.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = fade.value }
                        .glass(RoundedCornerShape(34.dp), 26.dp, c.accent, 0.9f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val k = size.width / 108f * 1.28f
                        withTransform({
                            translate(size.width / 2f, size.height / 2f)
                            scale(k, k, Offset.Zero)
                            translate(-56.5f, -55f)
                        }) {
                            drawRoundRect(
                                Brush.verticalGradient(listOf(Color.White, Color(0xFFDDE9FF)), startY = 26f, endY = 82f),
                                topLeft = Offset(29f, 26f), size = Size(50f, 56f), cornerRadius = CornerRadius(9f)
                            )
                            val ys = floatArrayOf(42f, 52f, 62f)
                            val lens = floatArrayOf(22f, 30f, 13f)
                            for (i in 0..2) {
                                val p = (write.value - i).coerceIn(0f, 1f)
                                if (p > 0f) drawLine(Color(0xFF0A84FF), Offset(39f, ys[i]), Offset(39f + lens[i] * p, ys[i]), strokeWidth = 4.5f, cap = StrokeCap.Round)
                            }
                            val w = write.value.coerceIn(0f, 3f)
                            val wi = w.coerceAtMost(2.999f).toInt()
                            val fr = w - wi
                            val wx = 39f + lens[wi] * fr
                            val wy = ys[wi]
                            val tx = wx + (60f - wx) * settle.value
                            val ty = wy + (83f - wy) * settle.value
                            translate(tx - 60f, ty - 83f) {
                                drawPath(pencil, Color(0xFFFFB020))
                                drawPath(pencilTip, Color(0xFFFFE2B8))
                            }
                            if (spark.value > 0.01f) {
                                scale(spark.value, spark.value, Offset(80f, 26f)) {
                                    translate(80f, 26f) { drawPath(star, Color(0xFFFFE066)) }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row {
                word.forEachIndexed { i, ch ->
                    val a by animateFloatAsState(if (letters > i) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 300f), label = "letter")
                    Txt(
                        ch.toString(), T.largeTitle, c.label,
                        Modifier.graphicsLayer { alpha = a.coerceIn(0f, 1f); translationY = (1f - a) * 28f }
                    )
                }
            }
            val tagAlpha by animateFloatAsState(if (letters >= word.length) 1f else 0f, tween(500), label = "tag")
            Txt(tagline, T.subhead, c.label2, Modifier.graphicsLayer { alpha = tagAlpha })
        }
    }
}
