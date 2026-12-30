package com.mukhammadsodikh.uz.qalam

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

// Only finance-related symbols. Persist stable icon names, never indexes or resource IDs.
internal val categorySymbols = linkedMapOf(
    "shoppingbag" to "shopping", "utensils" to "food", "car" to "transport", "house" to "home",
    "receipttext" to "bills", "heartpulse" to "health", "graduationcap" to "edu", "gamepad2" to "fun",
    "briefcasebusiness" to "salary", "gift" to "gift", "piggybank" to "goal", "banknote" to "cash",
)

internal fun Ui.categoryIcon(name: String): String {
    if (name.isBlank() || name == "all") return "tags"
    if (name in categories) return iconFor(name)
    return p.categoryIcons[name]?.takeIf { it in categorySymbols } ?: "tags"
}

internal fun categoryTint(icon: String) =
    palette[categorySymbols.keys.indexOf(icon).coerceAtLeast(0) % palette.size]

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
                    else b.commit(d.copy(custom = d.custom - name,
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
