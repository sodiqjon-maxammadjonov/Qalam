package com.mukhammadsodikh.uz.qalam.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.runtime.*
import androidx.compose.ui.*
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.data.backup.importBackup
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.documents.DocumentPicker
import com.mukhammadsodikh.uz.qalam.presentation.documents.rememberExport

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
            val format = mode
            if (uri != null)
                b.work(
                    { a.importBackup(uri, format, password, initial) },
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
