package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.domain.model.categories
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.EntryLine(e: Entry) {
    val k = if (e.type == TRANSFER) "transfer" else e.category
    val color =
        when (k) {
            "food" -> orange
            "transport" -> blue
            "salary" -> leaf
            else -> palette[(categories.indexOf(k) + 6) % 6]
        }
    Line(
        press(Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(mid)) { go("entry", e.id, e) }
            .padding(vertical = 4.dp),
        9,
    ) {
        val icon = if (e.type == TRANSFER) "arrowleftright" else categoryIcon(k)
        Badge(icon, if (k in p.categoryIcons) categoryTint(icon) else color, 41)
        Column(Modifier.weight(1f)) {
            Tx(e.title.ifBlank { cat(k) }, 15, true, lines = 2)
            Tx(
                listOf(cat(k), date(e.date, "d MMM, HH:mm")).distinct().joinToString(" · "),
                12,
                c = sub,
                lines = 2,
            )
        }
        Column(Modifier.weight(.8f), horizontalAlignment = Alignment.End) {
            Big(
                (when (e.type) {
                    INCOME -> "+"
                    TRANSFER -> "↔ "
                    else -> "−"
                }) + fmt(e.amount.num(), e.currency),
                16,
                if (e.type == INCOME) good else fg,
            )
            val text = if (e.type == TRANSFER) d.account(e.to)?.name else d.account(e.account)?.name
            if (text != null) Tx(text, 12, c = sub, lines = 1)
        }
    }
}
