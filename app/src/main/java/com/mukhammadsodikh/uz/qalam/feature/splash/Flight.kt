package com.mukhammadsodikh.uz.qalam.feature.splash

import android.animation.ValueAnimator
import android.graphics.RectF
import android.view.View
import android.widget.ImageView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.presentation.state.AppViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Bounds of the full 78 × 78 launcher vector, including its transparent margins. */
internal data class IconFrame(val x: Float, val y: Float, val side: Float)

/** The system keeps its own surface until the same logo has been drawn behind it. */
internal class SplashHandoff {
    private val arrived = CompletableDeferred<Unit>()
    private var provider: SplashScreenViewProvider? = null
    private var released = false

    fun attach(screen: SplashScreenViewProvider) {
        if (released) {
            screen.remove()
            return
        }
        provider = screen
        arrived.complete(Unit)
    }

    suspend fun measure(host: View): IconFrame? {
        // Some launchers bypass the exit callback when there is no starting window.
        withTimeoutOrNull(220L) { arrived.await() } ?: return null
        val icon = runCatching { provider?.iconView }.getOrNull() ?: return null
        if (icon.width <= 0 || icon.height <= 0) return null
        val bounds = RectF(0f, 0f, icon.width.toFloat(), icon.height.toFloat())
        if (icon is ImageView) {
            icon.drawable?.let { image ->
                val drawable = RectF(image.bounds)
                icon.imageMatrix.mapRect(drawable)
                drawable.offset(icon.paddingLeft.toFloat(), icon.paddingTop.toFloat())
                if (!drawable.isEmpty) bounds.set(drawable)
            }
        }
        val origin = IntArray(2)
        val root = IntArray(2)
        icon.getLocationOnScreen(origin)
        host.getLocationOnScreen(root)
        val side = minOf(bounds.width() * icon.scaleX, bounds.height() * icon.scaleY)
        if (side <= 0f || !side.isFinite()) return null
        return IconFrame(
            origin[0] - root[0] + bounds.centerX() * icon.scaleX,
            origin[1] - root[1] + bounds.centerY() * icon.scaleY,
            side,
        )
    }

    fun release() {
        released = true
        val previous = provider
        provider = null
        previous?.remove()
    }
}

@Composable
internal fun Flight(book: AppViewModel, handoff: SplashHandoff) {
    var finished by remember { mutableStateOf(false) }
    if (finished) return
    val host = LocalView.current
    val systemNight = androidx.compose.foundation.isSystemInDarkTheme()
    val night = when (book.p.theme) {
        "dark" -> true
        "light" -> false
        else -> systemNight
    }
    val progress = remember { Animatable(0f) }
    var frame by remember { mutableStateOf<IconFrame?>(null) }
    DisposableEffect(handoff) { onDispose { handoff.release() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { finished = true }
    // Give input back to the dashboard as the last corner clears the screen.
    val covering by remember { derivedStateOf { progress.value < .825f } }
    BackHandler(enabled = covering) { finished = true }

    LaunchedEffect(handoff) {
        try {
            frame = handoff.measure(host)
            // Submit the measured first frame before removing Android's launch view.
            withFrameNanos {}
            withFrameNanos {}
            handoff.release()
            snapshotFlow { book.loaded || book.error }.first { it }
            if (!book.error && book.p.animate && ValueAnimator.areAnimatorsEnabled()) {
                // Start after the dashboard has been laid out, not while decoding artwork.
                withFrameNanos {}
                progress.animateTo(1f, tween(980, easing = LinearEasing))
            }
        } finally {
            handoff.release()
            finished = true
        }
    }
    val touches =
        if (covering)
            Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
        else Modifier
    Spacer(
        Modifier.fillMaxSize()
            .then(touches)
            .graphicsLayer {}
            .drawWithCache {
                val measured = frame
                val initial =
                    measured?.takeIf { it.x in 0f..size.width && it.y in 0f..size.height }
                        ?: IconFrame(size.width * .5f, size.height * .5f, 288f * density)
                val scene =
                    FlightScene(
                        size.width,
                        size.height,
                        density,
                        initial,
                        host.resources.getFont(R.font.manrope_bold),
                        host.resources.getString(R.string.app_name),
                        night = night,
                        systemNight = systemNight,
                    )
                onDrawBehind { scene.draw(drawContext.canvas.nativeCanvas, progress.value) }
            }
    )
}
