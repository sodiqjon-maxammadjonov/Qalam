package com.mukhammadsodikh.uz.qalam.feature.quickentry

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.core.design.purple
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel

@Composable
fun Ui.Add() {
    PageColumn {
        Head("add")
        Panel(pad = 0, click = { go("quick") }) {
            Art(2, Modifier.fillMaxWidth().height(125.dp))
            Box(Modifier.padding(horizontal = 16.dp, vertical = 9.dp)) {
                Cell("sparkles", t("quick"), t("quickHint")) { go("quick") }
            }
        }
        Panel {
            Cell("penline", t("newNote")) { go("write") }
            Cell("listchecks", t("list"), color = orange) { go("write", "list") }
        }
        if (p.mode != "notebook")
            Panel {
                Cell("arrowupright", t("expense"), color = orange) { go("entry", seed = b.entry()) }
                Cell("arrowdownleft", t("earn"), color = leaf) {
                    go("entry", seed = b.entry(INCOME))
                }
                if (p.mode == "full")
                    Cell("arrowleftright", t("transfer"), color = purple) {
                        go("entry", seed = b.entry(TRANSFER))
                    }
                Cell("scanline", t("receipt")) { go("entry", "scan", b.entry()) }
                Cell("calendarclock", t("newPayment")) { go("bill") }
            }
    }
}
