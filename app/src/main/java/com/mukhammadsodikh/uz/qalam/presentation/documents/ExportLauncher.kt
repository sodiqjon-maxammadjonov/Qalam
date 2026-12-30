package com.mukhammadsodikh.uz.qalam.presentation.documents

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.data.backup.backup
import com.mukhammadsodikh.uz.qalam.data.backup.exportCsv
import com.mukhammadsodikh.uz.qalam.data.backup.exportExcel
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plainText
import com.mukhammadsodikh.uz.qalam.platform.documents.report
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import java.io.File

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
                                "XLSX" -> exportExcel(job.data, out, AppConfig.name(a))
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
                                    report(text, job.format == "PNG", out, AppConfig.name(a))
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
                            .putExtra(Intent.EXTRA_TITLE, "${AppConfig.name(a)}-$today." + format.lowercase())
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
