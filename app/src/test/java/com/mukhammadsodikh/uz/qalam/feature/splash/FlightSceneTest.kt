package com.mukhammadsodikh.uz.qalam.feature.splash

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FlightSceneTest {
    @Test
    fun followsSystemBoundsAndUncoversTheDashboard() {
        for ((w, h, frame) in
            listOf(
                Triple(1080, 2400, IconFrame(540f, 1200f, 780f)),
                Triple(640, 960, IconFrame(298f, 448f, 510f)),
                Triple(1280, 600, IconFrame(640f, 300f, 540f)),
            )) {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val scene =
                FlightScene(
                    w.toFloat(),
                    h.toFloat(),
                    frame.side / 288f,
                    frame,
                    Typeface.DEFAULT_BOLD,
                    appName = "Test",
                )
            val dashboard = Color.rgb(13, 21, 38)
            val samples = IntArray(w * h)
            var previous = 0
            for (step in listOf(0, 5, 8, 10, 12, 14, 16, 19, 20)) {
                bitmap.eraseColor(dashboard)
                scene.draw(canvas, step / 20f)
                bitmap.getPixels(samples, 0, w, 0, 0, w, h)
                val revealed = samples.count { it == dashboard }
                if (step == 0) {
                    val u = frame.side / 78f
                    assertEquals(0, revealed)
                    assertEquals(
                        0xffff8756.toInt(),
                        bitmap.getPixel((frame.x + 12 * u).toInt(), (frame.y - 12 * u).toInt()),
                    )
                    val left =
                        samples.indices
                            .filter { samples[it] == 0xff1438ae.toInt() }
                            .minOf { it % w }
                    assertEquals((frame.x - 21 * u).toDouble(), left.toDouble(), 6.0)
                }
                assertTrue("Revealed area reversed at $w x $h / $step", revealed >= previous)
                if (step == 12) assertTrue(revealed in 1 until w * h)
                if (step >= 19) assertEquals(w * h, revealed)
                previous = revealed
                System.getProperty("sumori.flightFrames")?.let { dir ->
                    File(dir, "${w}-$step.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
            }
            bitmap.recycle()
        }
    }
}
