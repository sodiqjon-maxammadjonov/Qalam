package com.mukhammadsodikh.uz.qalam.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Notice(val name: String, val license: String, val file: String)

private fun licenseList(appName: String) = listOf(
    Notice(appName, AppConfig.COPYRIGHT, "Sumori.txt"),
    Notice("Phosphor Icons", "MIT", "Phosphor.txt"),
    Notice("Manrope", "SIL Open Font License 1.1", "Manrope.txt"),
    Notice("Tesseract · tessdata_fast · ZXing", "Apache License 2.0", "Tessdata-Apache-2.0.txt"),
    Notice("Lucide", "ISC · MIT", "Lucide.txt"),
)

@Composable
internal fun Ui.Licenses() {
    var selected by rememberSaveable { mutableStateOf("") }
    val notices = remember { licenseList(AppConfig.name(a)) }
    val owner = notices.first()
    Panel {
        Cell("shieldcheck", owner.name, owner.license) { selected = owner.file }
    }
    Panel(gap = 4) {
        notices.drop(1).forEach { notice ->
            Cell("filetext", notice.name, notice.license) { selected = notice.file }
        }
    }
    val notice = notices.find { it.file == selected } ?: return
    Dialog(onDismissRequest = { selected = "" }) {
        val content by produceState<String?>(null, notice.file) {
            value = withContext(Dispatchers.IO) {
                try {
                    a.assets.open("licenses/" + notice.file).bufferedReader().use { it.readText() }
                } catch (_: java.io.IOException) {
                    t("error")
                }
            }
        }
        Panel(m = Modifier.fillMaxHeight(.85f)) {
            Line {
                Tx(notice.name, 17, true, m = Modifier.weight(1f))
                Round("x", "close") { selected = "" }
            }
            Box(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 8.dp)) {
                SelectionContainer { Tx(content ?: "…", 14) }
            }
        }
    }
}
