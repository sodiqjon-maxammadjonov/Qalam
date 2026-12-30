package com.mukhammadsodikh.uz.qalam.feature.splash

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import kotlin.math.*

/** A single frame clock drives the bird, the folds and the opening in the paper. */
internal class FlightScene(
    private val w: Float,
    private val h: Float,
    private val dp: Float,
    private val icon: IconFrame,
    font: Typeface,
    private val night: Boolean = false,
    private val systemNight: Boolean = night,
) {
    private val size = min(w, h)
    private val reach = hypot(w, h)
    private val initialUnit = icon.side / 78f
    private val restingUnit = min(initialUnit, size / 58f)
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND }
    private val lettering =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = font
            textAlign = Paint.Align.CENTER
            textSize = minOf(dp * 36f, size * .105f)
            letterSpacing = -.043f
            color = if (night) 0xffeef3ff.toInt() else 0xff102c70.toInt()
        }
    private val sky =
        LinearGradient(
            0f,
            0f,
            0f,
            h,
            if (night) intArrayOf(0xff0d1526.toInt(), 0xff192b4d.toInt(), 0xff122653.toInt())
            else intArrayOf(0xffffe6c6.toInt(), 0xfffffaf1.toInt(), 0xffffe9cf.toInt()),
            floatArrayOf(0f, .52f, 1f),
            Shader.TileMode.CLAMP,
        )
    private val halo = RadialGradient(0f, 0f, 1f, 0x55ff9969, 0x00ff9969, Shader.TileMode.CLAMP)
    private val ridges =
        arrayOf(
            ridge(.21f, .31f, .08f, .18f),
            ridge(.13f, .065f, .27f, .12f),
            ridge(.058f, .034f, .17f, .08f),
        )
    private val tones =
        if (night) intArrayOf(0xff445e9a.toInt(), 0xff263f7c.toInt(), 0xff14213f.toInt())
        else intArrayOf(0xffffd4a9.toInt(), 0xffb7c9fa.toInt(), 0xff6d8ded.toInt())
    private val fold = Path()
    private val seam = Path()
    private val body =
        Path().apply {
            moveTo(11f, 41f)
            lineTo(25f, 24f)
            lineTo(36f, 17f)
            lineTo(43f, 17f)
            lineTo(34f, 21f)
            lineTo(29f, 28f)
            lineTo(21f, 29f)
            close()
        }
    private val glint =
        Path().apply {
            moveTo(23f, 29f)
            lineTo(34f, 21f)
            lineTo(29f, 28f)
            close()
        }
    // Fixed edge texture. Its fibres travel with the paper instead of flickering between frames.
    private val edges =
        FloatArray(145) { i ->
            val s = i / 144f
            sin(PI * s).toFloat().pow(.81f)
        }
    private val fibres =
        FloatArray(145) { i ->
            (sin(i * 1.73f) * .65f + sin(i * 3.71f) * .44f + sin(i * .51f) * .53f) * dp
        }

    private fun ridge(start: Float, a: Float, b: Float, end: Float) =
        Path().apply {
            val depth = min(h, 1.8f * w)
            moveTo(0f, h - depth * start)
            cubicTo(w * .37f, h - depth * a, w * .64f, h - depth * b, w, h - depth * end)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

    private fun color(rgb: Int, amount: Float = 1f) {
        brush.shader = null
        brush.style = Paint.Style.FILL
        brush.color = rgb
        brush.alpha = (255 * amount).roundToInt().coerceIn(0, 255)
    }

    fun draw(canvas: Canvas, t: Float) {
        if (t >= 1f) return
        val rise = ease(t, 0f, .34f)
        val takeoff = ease(t, .365f, 1f)
        val dip = sin(PI * ease(t, .25f, .53f)).toFloat()
        val u = mix(initialUnit, restingUnit, rise)
        val anchorX = mix(icon.x, w * .5f, rise)
        val anchorY = mix(icon.y, h * .5f, rise)
        val unit = u * (1f - .62f * takeoff)
        val bow = 4f * takeoff * (1f - takeoff)
        val bx = mix(anchorX, w + reach * .11f, takeoff) - dip * 6f * u - size * .105f * bow
        val by =
            mix(anchorY - 7f * u * rise, -reach * .10f, takeoff) +
                dip * 2.5f * u +
                size * .06f * bow
        val opening = ease(t, .412f, .997f)
        val state = canvas.save()
        if (opening > 0f) {
            openPaper(bx - unit * 9f, by + unit * 8f, opening)
            canvas.clipOutPath(seam)
        }
        canvas.drawColor(if (systemNight) 0xff0d1526.toInt() else 0xfffff2d6.toInt())
        if (rise > 0f) {
            color(0xffffffff.toInt(), rise)
            brush.shader = sky
            canvas.drawRect(0f, 0f, w, h, brush)
            for (i in 0..2) {
                val layer = canvas.save()
                val height = ease(t, .015f * i, .42f + .04f * i)
                canvas.translate(0f, (1f - height) * h * .26f)
                color(tones[i], height * .85f)
                canvas.drawPath(ridges[i], brush)
                canvas.restoreToCount(layer)
            }
        }
        val sx = anchorX + 12f * u
        val sy = anchorY - (12f + 6f * rise) * u
        val glow = canvas.save()
        canvas.translate(sx, sy)
        canvas.scale(u * 45f, u * 45f)
        color(0xffffffff.toInt(), rise)
        brush.shader = halo
        canvas.drawCircle(0f, 0f, 1f, brush)
        canvas.restoreToCount(glow)
        color(0xffff8756.toInt())
        canvas.drawCircle(sx, sy, 9f * u, brush)
        if (rise in 0.001f..0.999f) {
            color(0xffffa26e.toInt(), .30f * sin(rise * PI).toFloat())
            brush.style = Paint.Style.STROKE
            brush.strokeWidth = .8f * dp
            canvas.drawCircle(sx, sy, u * (9f + 13f * rise), brush)
        }
        val appear = ease(t, .10f, .32f)
        lettering.alpha = (255f * appear * (1f - ease(t, .41f, .59f))).roundToInt()
        val baseline =
            min(h - lettering.textSize * .52f, anchorY + 20f * u + lettering.textSize * .72f)
        if (lettering.alpha > 0)
            canvas.drawText(AppConfig.name, anchorX, baseline + (1 - appear) * 14f * dp, lettering)
        canvas.restoreToCount(state)
        if (opening > 0f) {
            val amount = ease(opening, 0f, .04f) * (1f - ease(opening, .85f, 1f))
            rim(canvas, 0xff142346.toInt(), amount * .18f, 13f)
            rim(canvas, if (night) 0xff4569bb.toInt() else 0xffffdab2.toInt(), amount, 6f)
            rim(canvas, if (night) 0xff96c2ff.toInt() else 0xfffffcf3.toInt(), amount, 2.5f)
        }
        val wing =
            flap(t, .065f, .455f) * .66f + flap(t, .455f, .89f)
        val angle = -6f * rise + 7f * dip - 15f * bow
        bird(canvas, bx, by, unit, wing, angle)
    }

    /** The leading edge follows the tail. The two sides of the sheet part behind it. */
    private fun openPaper(x: Float, y: Float, f: Float) {
        seam.rewind()
        val tipX = x + reach * .16f * f * f
        val tipY = y - reach * .16f * f * f
        val rearX = mix(tipX, -reach * .55f, f)
        val rearY = mix(tipY, h + reach * .55f, f)
        val dx = tipX - rearX
        val dy = tipY - rearY
        val d = hypot(dx, dy).coerceAtLeast(.001f)
        val nx = -dy / d
        val ny = dx / d
        val width = reach * .91f * f
        val grain = min(1f, f * 13f)
        seam.moveTo(tipX, tipY)
        for (i in 1..144) {
            val s = i / 144f
            val offset = edges[i] * (width * (.79f + .24f * s) + grain * fibres[i])
            seam.lineTo(tipX - dx * s + nx * offset, tipY - dy * s + ny * offset)
        }
        for (i in 143 downTo 0) {
            val s = i / 144f
            val offset = edges[i] * (width * (.92f - .12f * s) + grain * fibres[144 - i])
            seam.lineTo(tipX - dx * s - nx * offset, tipY - dy * s - ny * offset)
        }
        seam.close()
    }

    private fun rim(c: Canvas, rgb: Int, opacity: Float, thickness: Float) {
        color(rgb, opacity)
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = thickness * dp
        c.drawPath(seam, brush)
    }

    private fun bird(c: Canvas, x: Float, y: Float, u: Float, wing: Float, angle: Float) {
        val state = c.save()
        c.translate(x, y)
        c.rotate(angle)
        c.scale(u, u)
        c.translate(-22f, -22f)
        triangle(c, 0xff638dff.toInt(), 5f - 3f * wing, 10f + 13f * wing, 29f, 22f, 17f, 26f)
        triangle(c, 0xff1438ae.toInt(), 1f, 34f + 3f * wing, 31f, 16f, 24f, 29f)
        triangle(c, 0xff2a56f0.toInt(), 13f - 10f * wing, 1f + 17f * wing, 36f, 22f, 25f, 26f)
        color(0xff102c8f.toInt())
        c.drawPath(body, brush)
        color(0xff80baff.toInt())
        c.drawPath(glint, brush)
        c.restoreToCount(state)
    }

    private fun triangle(
        c: Canvas,
        rgb: Int,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
        cx: Float,
        cy: Float,
    ) {
        fold.rewind()
        fold.moveTo(ax, ay)
        fold.lineTo(bx, by)
        fold.lineTo(cx, cy)
        fold.close()
        color(rgb)
        c.drawPath(fold, brush)
    }

    private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun ease(t: Float, from: Float, to: Float): Float {
        val x = ((t - from) / (to - from)).coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    private fun flap(t: Float, from: Float, to: Float) = sin(PI * ease(t, from, to)).toFloat()
}
