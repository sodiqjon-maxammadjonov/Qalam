package com.mukhammadsodikh.uz.qalam.platform.documents

import android.graphics.Bitmap
import android.graphics.Canvas as PaperCanvas
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.*
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.ink
import java.io.OutputStream

private fun layout(body: String, w: Int, font: Float): StaticLayout {
    val paint =
        TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            textSize = font
        }
    return StaticLayout.Builder.obtain(body, 0, body.length, paint, w)
        .setLineSpacing(font * .3f, 1f)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .build()
}

private fun header(c: PaperCanvas, font: Float) {
    c.drawText(
        AppConfig.name,
        font * 2,
        font * 2.9f,
        TextPaint(1).apply {
            textSize = font * 1.35f
            color = blue.toArgb()
            isFakeBoldText = true
        },
    )
}

fun report(body: String, png: Boolean, out: OutputStream) {
    if (png) {
        val text = layout(body, 948, 36f)
        require(text.height <= 7650)
        val bitmap =
            Bitmap.createBitmap(1080, maxOf(550, text.height + 290), Bitmap.Config.ARGB_8888)
        try {
            val canvas = PaperCanvas(bitmap)
            canvas.drawColor(0xFFFFF2D6.toInt())
            header(canvas, 36f)
            canvas.translate(66f, 169f)
            text.draw(canvas)
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        } finally {
            bitmap.recycle()
        }
    } else {
        val text = layout(body, 523, 12f)
        val pdf = PdfDocument()
        try {
            var start = 0
            var page = 0
            while (start < text.lineCount) {
                val top = text.getLineTop(start)
                var end = start + 1
                while (end < text.lineCount && text.getLineBottom(end) - top < 740) end++
                val current = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++page).create())
                val canvas = current.canvas
                header(canvas, 14f)
                canvas.translate(36f, 68f)
                canvas.clipRect(0, 0, 523, text.getLineBottom(end - 1) - top)
                canvas.translate(0f, -top.toFloat())
                text.draw(canvas)
                pdf.finishPage(current)
                start = end
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }
}
