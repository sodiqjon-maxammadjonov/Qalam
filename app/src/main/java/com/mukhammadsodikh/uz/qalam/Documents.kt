package com.mukhammadsodikh.uz.qalam

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as PaperCanvas
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.io.File
import java.io.OutputStream
import java.time.*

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
        BuildConfig.APP_NAME,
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

private data class Export(val format: String, val n: Note?, val data: Ledger, val password: String)

@Composable
fun Ui.rememberExport(password: String = ""): (String, Note?) -> Unit {
    var request by remember { mutableStateOf<Export?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result
            ->
            b.handoff = false
            val uri = result.data?.data
            val job = request
            request = null
            if (uri != null && job != null && result.resultCode == android.app.Activity.RESULT_OK)
                b.work({
                    val temp = File.createTempFile("report", ".tmp", a.cacheDir)
                    try {
                        temp.outputStream().use { out ->
                            when (job.format) {
                                "SUMORI" -> backup(a, job.data, job.password, out)
                                "CSV" -> exportCsv(job.data, out)
                                "XLSX" -> exportExcel(job.data, out)
                                else -> {
                                    val text =
                                        job.n?.plainText()
                                            ?: (t("operations") +
                                                "\n\n" +
                                                job.data.entries
                                                    .sortedByDescending { it.date }
                                                    .joinToString("\n\n") {
                                                        date(it.date, "d MMM yyyy HH:mm") +
                                                            "    " +
                                                            t(it.type) +
                                                            "    " +
                                                            fmt(
                                                                it.amount.num(),
                                                                it.currency,
                                                                false,
                                                            ) +
                                                            "\n" +
                                                            it.title +
                                                            " · " +
                                                            cat(it.category) +
                                                            "  " +
                                                            it.memo
                                                    })
                                    report(text, job.format == "PNG", out)
                                }
                            }
                        }
                        a.contentResolver.openOutputStream(uri, "wt")!!.use { output ->
                            temp.inputStream().use { it.copyTo(output) }
                        }
                    } finally {
                        temp.delete()
                    }
                }) {
                    b.notice = "saved"
                }
        }
    return { format, n ->
        fun export() {
            val mime =
                when (format) {
                    "PDF" -> "application/pdf"
                    "PNG" -> "image/png"
                    "CSV" -> "text/csv"
                    "XLSX" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    else -> "application/octet-stream"
                }
            request = Export(format, n, d, password)
            b.handoff = true
            runCatching {
                    launcher.launch(
                        Intent(Intent.ACTION_CREATE_DOCUMENT)
                            .startAtDownloads()
                            .addCategory(Intent.CATEGORY_OPENABLE)
                            .setType(mime)
                            .putExtra(Intent.EXTRA_TITLE, "${BuildConfig.APP_NAME}-$today." + format.lowercase())
                    )
                }
                .onFailure {
                    b.handoff = false
                    b.notice = "error"
                }
        }
        if (format == "SUMORI" && password.length < 8) invalid()
        else if (n == null && d.notes.any { it.locked }) a.verify(t) { export() } else export()
    }
}

@Composable
fun Ui.DataScreen() {
    val passwordState = remember { TextFieldState() }
    val password = passwordState.text.toString()
    var mode by remember { mutableStateOf("SUMORI") }
    var pending by remember { mutableStateOf<Ledger?>(null) }
    val export = rememberExport(password)
    val load =
        rememberLauncherForActivityResult(DocumentPicker()) { uri ->
            b.handoff = false
            val initial = d
            if (uri != null)
                b.work(
                    {
                        a.contentResolver.openInputStream(uri)!!.use { input ->
                            when (mode) {
                                "CSV" ->
                                    parseCsv(
                                        input.bounded(12 * 1024 * 1024).decodeToString(),
                                        initial,
                                    )
                                "Qalam" ->
                                    initial.mergeQalam(
                                        legacy(
                                            input.bounded(32 * 1024 * 1024).decodeToString(),
                                            initial.prefs,
                                        )
                                    )
                                else -> restore(a, password, input)
                            }
                        }
                    },
                    "previewError",
                ) {
                    pending = it
                }
        }
    pending?.let { data ->
        val title =
            (if (mode == "SUMORI") t("replace") else t("import")) +
                "\n" +
                t("notes") +
                " · " +
                data.notes.size +
                "\n" +
                t("operations") +
                " · " +
                data.entries.size
        Confirm(title, dismiss = { pending = null }) {
            b.commit(data.copy(prefs = data.prefs.copy(lock = p.lock, secure = p.secure)))
            b.decoded = ""
            b.root()
            b.notice = "saved"
        }
    }
    PageColumn {
        Head("data")
        Section("backup")
        Panel {
            Tx(t("fileHint"), 14, c = sub)
            OutlinedSecureTextField(
                state = passwordState,
                modifier = Modifier.fillMaxWidth(),
                label = { Tx(t("password"), 13, c = sub) },
                shape = mid,
                textObfuscationMode = TextObfuscationMode.Hidden,
            )
            Tx(t("backupHint"), 13, c = sub)
            Action("backup", "lock", enabled = password.length >= 8) { export("SUMORI", null) }
        }
        Section("import")
        Panel {
            Tabs(listOf("SUMORI", "Qalam", "CSV"), mode) { mode = it }
            if (mode == "SUMORI") Tx(t("password"), 13, c = sub)
            Action("import", "upload", enabled = mode != "SUMORI" || password.length >= 8) {
                fun start() {
                    b.handoff = true
                    load.launch(
                        when (mode) {
                            "Qalam" ->
                                arrayOf(
                                    "application/json",
                                    "text/plain",
                                    "application/octet-stream",
                                )
                            "CSV" ->
                                arrayOf(
                                    "text/csv",
                                    "text/plain",
                                    "application/vnd.ms-excel",
                                    "application/octet-stream",
                                )
                            else -> arrayOf("*/*")
                        }
                    )
                }
                if (d.notes.any { it.locked }) a.verify(t) { start() } else start()
            }
        }
        Section("export")
        Panel {
            Tx(t("exportHint"), 14, c = sub)
            for (k in listOf("CSV", "XLSX", "PDF")) Cell(
                if (k == "PDF") "filetext" else "filespreadsheet",
                k,
                color = if (k == "PDF") orange else leaf,
            ) {
                export(k, null)
            }
        }
    }
}

private fun Intent.startAtDownloads(): Intent =
    putExtra(
        android.provider.DocumentsContract.EXTRA_INITIAL_URI,
        android.provider.DocumentsContract.buildRootUri(
            "com.android.providers.downloads.documents",
            "downloads",
        ),
    )

class DocumentPicker : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: android.content.Context, input: Array<String>): Intent =
        super.createIntent(context, input).startAtDownloads()
}
