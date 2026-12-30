package com.mukhammadsodikh.uz.qalam.feature.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.domain.model.categories
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.deleteRecord
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Badge
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.categoryIcon
import com.mukhammadsodikh.uz.qalam.presentation.components.categorySymbols
import com.mukhammadsodikh.uz.qalam.presentation.components.categoryTint
import com.mukhammadsodikh.uz.qalam.presentation.components.iconFor

@Composable
private fun Ui.SymbolGrid(current: String, choose: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categorySymbols.keys.chunked(4).forEach { group ->
            Line(Modifier.fillMaxWidth(), 8) {
                for (symbol in group) {
                    val active = current == symbol
                    val tint = categoryTint(symbol)
                    Box(
                        Modifier.weight(1f).height(50.dp).clip(mid)
                            .background(if (active) accent else blend(card, tint, .10f))
                            .selectable(active, role = Role.RadioButton) { choose(symbol) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(symbol, if (active) androidx.compose.ui.graphics.Color.White
                            else if (dark) blend(tint, fg, .48f) else blend(tint, ink, .18f),
                            25, t(categorySymbols.getValue(symbol)))
                    }
                }
            }
        }
    }
}

@Composable
internal fun Ui.CategorySettings() {
    var value by rememberSaveable { mutableStateOf("") }
    var symbol by rememberSaveable { mutableStateOf("shoppingbag") }
    var editing by rememberSaveable { mutableStateOf("") }
    if (editing in d.custom && editing.isNotEmpty()) Dialog(onDismissRequest = { editing = "" }) {
        Panel(m = Modifier.verticalScroll(rememberScrollState())) {
            Tx(editing, 18, true)
            SymbolGrid(categoryIcon(editing)) { icon ->
                b.pref(p.copy(categoryIcons = p.categoryIcons + (editing to icon)))
                editing = ""
            }
            Action("cancel", secondary = true) { editing = "" }
        }
    }
    Field(value, "newCategory") { value = it }
    SymbolGrid(symbol) { symbol = it }
    Action("add", "plus") {
        val title = value.trim()
        if (title.isBlank() || (categories + categories.map { t(it) } + d.custom + "all")
                .any { it.equals(title, ignoreCase = true) }) invalid()
        else {
            b.commit(d.copy(custom = d.custom + title,
                prefs = p.copy(categoryIcons = p.categoryIcons + (title to symbol))))
            value = ""
        }
    }
    Panel(gap = 4) {
        d.custom.forEach { name ->
            val icon = categoryIcon(name)
            Line(Modifier.fillMaxWidth(), 6) {
                Badge(icon, categoryTint(icon))
                Tx(name, 15, true, m = Modifier.weight(1f))
                Round("pencil", "edit", link) { editing = name }
                Round("trash2", "delete", warm) {
                    if (d.entries.any { it.category == name || it.category2 == name } ||
                        d.budgets.any { it.category == name } || d.bills.any { it.category == name })
                        b.notice = "inUse"
                    else deleteRecord(d.copy(custom = d.custom - name,
                        prefs = p.copy(categoryIcons = p.categoryIcons - name)))
                }
            }
        }
        categories.forEach { key ->
            val icon = iconFor(key)
            Cell(icon, cat(key), color = categoryTint(icon))
        }
    }
}
