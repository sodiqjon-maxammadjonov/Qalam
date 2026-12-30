package com.mukhammadsodikh.uz.qalam.data.receipts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.googlecode.tesseract.android.TessBaseAPI
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.data.media.media
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.model.id
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.receipts.ParsedReceipt
import com.mukhammadsodikh.uz.qalam.domain.receipts.bestReceipt
import com.mukhammadsodikh.uz.qalam.domain.receipts.parseReceipt
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.*

private fun Context.decodeReceipt(uri: Uri): Bitmap {
    fun stream() = requireNotNull(contentResolver.openInputStream(uri))
    val opts =
        BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inSampleSize = 1
        }
    stream().use { BitmapFactory.decodeStream(it, null, opts) }
    require(opts.outWidth > 0 && opts.outHeight > 0)
    opts.inJustDecodeBounds = false
    val pixels = opts.outWidth.toLong() * opts.outHeight
    while (
        maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 4096 ||
            pixels / opts.inSampleSize / opts.inSampleSize > 5600000L
    ) opts.inSampleSize *= 2
    val exif = runCatching { stream().use { ExifInterface(it) } }.getOrNull()
    val bmp = stream().use { requireNotNull(BitmapFactory.decodeStream(it, null, opts)) }
    val matrix =
        Matrix().apply {
            if (exif?.isFlipped == true) postScale(-1f, 1f)
            postRotate(exif?.rotationDegrees?.toFloat() ?: 0f)
        }
    if (matrix.isIdentity) return bmp
    return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true).also {
        if (it !== bmp) bmp.recycle()
    }
}

@Synchronized
private fun tess(c: Context, bmp: Bitmap, languages: String): String {
    val root = File(c.noBackupFilesDir, "ocr-v1")
    val folder = File(root, "tessdata").apply { mkdirs() }
    for (language in languages.split('+')) {
        val model = File(folder, "$language.traineddata")
        if (!model.isFile) {
            val temp = File(folder, "model.tmp")
            c.assets.open("tessdata/${model.name}").use { input ->
                temp.outputStream().use { input.copyTo(it) }
            }
            check(temp.renameTo(model))
        }
    }
    val api = TessBaseAPI()
    return try {
        check(api.init(root.absolutePath, languages))
        api.setPageSegMode(6)
        api.setImage(bmp)
        api.getUTF8Text().orEmpty()
    } finally {
        api.recycle()
    }
}

// Rejoin columns using the baseline, so detached prices follow their own item.
private suspend fun latin(bmp: Bitmap): String {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    return try {
        val result =
            kotlin.coroutines.suspendCoroutine<com.google.mlkit.vision.text.Text> { cont ->
                recognizer
                    .process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }
        val lines =
            result.textBlocks
                .flatMap { it.lines }
                .filter { it.boundingBox != null }
                .sortedBy { it.boundingBox!!.centerY() }
        val groups = mutableListOf<MutableList<com.google.mlkit.vision.text.Text.Line>>()
        for (line in lines) {
            val box = line.boundingBox!!
            val prev = groups.lastOrNull()?.first()?.boundingBox
            if (
                prev == null ||
                    box.centerY() - prev.centerY() > minOf(prev.height(), box.height()) * .52f
            )
                groups.add(mutableListOf(line))
            else groups.last().add(line)
        }
        groups.joinToString("\n") { group ->
            group.sortedBy { it.boundingBox!!.left }.joinToString(" ") { it.text }
        }
    } finally {
        recognizer.close()
    }
}

suspend fun Context.scanReceipt(
    uri: Uri,
    language: String,
    currency: String,
    preview: (Bitmap) -> Unit,
) =
    withContext(Dispatchers.IO) {
        val bmp = decodeReceipt(uri)
        try {
            val factor = 900f / maxOf(bmp.width, bmp.height)
            val small =
                if (factor >= 1) bmp.copy(Bitmap.Config.ARGB_8888, false)
                else
                    Bitmap.createScaledBitmap(
                        bmp,
                        (bmp.width * factor).toInt().coerceAtLeast(1),
                        (bmp.height * factor).toInt().coerceAtLeast(1),
                        true,
                    )
            withContext(Dispatchers.Main) { preview(small) }
            val vision = ReceiptVision(bmp)
            val fiscal = runCatching { vision.fiscal() }.getOrNull()
            val models =
                when {
                    language == "uz" || currency == "UZS" -> "uzb+rus+eng"
                    language == "ru" || currency == "RUB" || fiscal != null -> "rus+eng"
                    else -> ""
                }
            val candidates = mutableListOf<ParsedReceipt>()
            suspend fun attempt(input: Bitmap, langs: String) {
                currentCoroutineContext().ensureActive()
                val text =
                    try {
                        if (langs.isEmpty()) latin(input) else tess(this@scanReceipt, input, langs)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        ""
                    } catch (_: LinkageError) {
                        ""
                    }
                candidates += parseReceipt(text)
            }
            attempt(bmp, models)
            var parsed = bestReceipt(candidates, fiscal)
            if (!parsed.printed || !parsed.matches(parsed.total) || vision.faint) {
                ensureActive()
                val corrected = vision.enhanced()
                try {
                    attempt(corrected, models)
                    parsed = bestReceipt(candidates, fiscal)
                    if (!parsed.printed || !parsed.matches(parsed.total)) {
                        attempt(corrected, if (models.isEmpty()) "rus+eng" else "")
                        parsed = bestReceipt(candidates, fiscal)
                    }
                } finally {
                    corrected.recycle()
                }
            }
            ensureActive()
            val attachment = Attachment(id(), "${AppConfig.name(this@scanReceipt)}-${now()}.jpg", "image/jpeg")
            media(attachment.key).outputStream().use {
                check(bmp.compress(Bitmap.CompressFormat.JPEG, 90, it))
            }
            attachment to parsed.copy(faint = vision.faint)
        } finally {
            bmp.recycle()
        }
    }
