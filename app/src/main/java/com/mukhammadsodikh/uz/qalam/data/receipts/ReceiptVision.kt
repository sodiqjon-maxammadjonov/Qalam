package com.mukhammadsodikh.uz.qalam.data.receipts

import android.graphics.Bitmap
import android.graphics.Matrix
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.mukhammadsodikh.uz.qalam.domain.receipts.FiscalReceipt
import com.mukhammadsodikh.uz.qalam.domain.receipts.fiscalReceipt
import kotlin.math.*

/** A single luminance plane shared by the QR reader and the second OCR pass. */
internal class ReceiptVision(bitmap: Bitmap) {
    private val w = bitmap.width
    private val h = bitmap.height
    private val y = ByteArray(w * h)
    private val block = 40
    private val columns = (w + block - 1) / block
    private val rows = (h + block - 1) / block
    private val background = IntArray(columns * rows)
    val faint: Boolean

    init {
        val row = IntArray(w)
        var edges = 0
        var energy = 0L
        for (j in 0 until h) {
            bitmap.getPixels(row, 0, w, 0, j, w, 1)
            for (i in 0 until w) {
                val pixel = row[i]
                val light =
                    (((pixel ushr 16) and 255) * 77 +
                        ((pixel ushr 8) and 255) * 150 +
                        (pixel and 255) * 29) shr 8
                y[j * w + i] = light.toByte()
                val k = j / block * columns + i / block
                background[k] += light
                if (i > 1 && j > 1 && i % 3 == 0 && j % 3 == 0) {
                    val gradient = abs(light - get(i - 1, j)) + abs(light - get(i, j - 1))
                    if (gradient > 15) {
                        energy += gradient
                        edges++
                    }
                }
            }
        }
        faint = edges < (w * h / 900).coerceAtLeast(5) || energy < edges * 28L || min(w, h) < 460
        for (j in 0 until rows) for (i in 0 until columns) {
            background[j * columns + i] /= min(block, w - i * block) * min(block, h - j * block)
        }
    }

    private fun get(x: Int, line: Int) = y[line * w + x].toInt() and 255

    fun fiscal(): FiscalReceipt? {
        if (w < 32 || h < 32) return null
        val source = PlanarYUVLuminanceSource(y, w, h, 0, 0, w, h, false)
        val reader = QRCodeReader()
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)
        for (part in
            listOf(source, source.crop(0, h / 2, w, h - h / 2), source.crop(0, 0, w, h / 2))) {
            try {
                val value = reader.decode(BinaryBitmap(HybridBinarizer(part)), hints)
                fiscalReceipt(value.text)?.let {
                    return it
                }
            } catch (_: com.google.zxing.ReaderException) {} finally {
                reader.reset()
            }
        }
        return null
    }

    /** Seek the projection that puts the most ink on the same text baselines. */
    private fun skew(): Float {
        val xs = IntArray(24000)
        val ys = IntArray(xs.size)
        var count = 0
        val step = (max(w, h) / 650).coerceAtLeast(2)
        for (j in h / 16 until h - h / 16 step step) {
            for (i in w / 9 until w - w / 9 step step) {
                val avg = background[j / block * columns + i / block]
                if (avg >= 90 && get(i, j) < avg - 52 && count < xs.size) {
                    xs[count] = i
                    ys[count++] = j
                }
            }
        }
        if (count < 200) return 0f
        fun score(angle: Float): Long {
            val slope = tan(angle * PI / 180)
            val bins = IntArray((h + w) / step + 3)
            for (i in 0 until count) bins[((ys[i] + w * .5 - xs[i] * slope) / step).toInt()]++
            return bins.sumOf { it.toLong() * it }
        }
        val baseline = score(0f)
        var best = baseline
        var angle = 0f
        for (i in -16..16) {
            val score = score(i * .5f)
            if (score > best) {
                best = score
                angle = i * .5f
            }
        }
        return if (best > baseline * 1.12) angle else 0f
    }

    /** Local illumination correction keeps pale thermal ink legible under uneven light. */
    fun enhanced(): Bitmap {
        val gray = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val row = IntArray(w)
        for (j in 0 until h) {
            val fy = ((j - block * .5f) / block).coerceIn(0f, (rows - 1).toFloat())
            val j0 = fy.toInt()
            val j1 = min(j0 + 1, rows - 1)
            for (i in 0 until w) {
                val fx = ((i - block * .5f) / block).coerceIn(0f, (columns - 1).toFloat())
                val i0 = fx.toInt()
                val i1 = min(i0 + 1, columns - 1)
                val u = fx - i0
                val v = fy - j0
                val a = background[j0 * columns + i0] * (1 - u) + background[j0 * columns + i1] * u
                val b = background[j1 * columns + i0] * (1 - u) + background[j1 * columns + i1] * u
                val avg = a * (1 - v) + b * v
                val value = (248 + (get(i, j) - avg) * 3.2f).toInt().coerceIn(0, 255)
                row[i] = 0xFF000000.toInt() or (value * 0x010101)
            }
            gray.setPixels(row, 0, w, 0, j, w, 1)
        }
        val angle = skew()
        if (angle == 0f) return gray
        val matrix = Matrix().apply { setRotate(-angle) }
        return Bitmap.createBitmap(gray, 0, 0, w, h, matrix, true).also {
            if (it !== gray) gray.recycle()
        }
    }
}
