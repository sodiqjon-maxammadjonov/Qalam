package com.mukhammadsodikh.uz.qalam.feature.finance

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Badge
import com.mukhammadsodikh.uz.qalam.presentation.components.BillRow
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Empty
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.Hero
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.MonthTile
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.iconFor
import com.mukhammadsodikh.uz.qalam.presentation.components.press

@Composable
fun Ui.Money() {
    PageColumn {
        Head("money", false) {
            Round("calendar", "calendar") { go("calendar") }
            Round("settings", "settings") { go("settings") }
        }
        if (p.mode == "full") Hero(money = true) else MonthTile()
        Panel(pad = 10) {
            Row(Modifier.fillMaxWidth()) {
                val shortcuts =
                    listOf(
                        if (p.mode == "full") "transfer" else "expense",
                        "payments",
                        "goals",
                        "history",
                    )
                shortcuts.forEachIndexed { index, k ->
                    Column(
                        press(Modifier.weight(1f).clip(mid)) {
                                if (index == 0) {
                                    if (k == TRANSFER && d.accounts.size < 2) go("accounts")
                                    else go("entry", seed = b.entry(k))
                                } else go(k)
                            }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Badge(if (k == "expense") "arrowupright" else iconFor(k), palette[index])
                        Tx(t(k), 12, true, center = true)
                    }
                }
            }
        }
        Section("budgets", "all") { go("budgets") }
        if (d.budgets.isEmpty()) Empty("chartpie", "noBudget", "budget") { go("budget") }
        d.budgets.take(2).forEach { BudgetRow(it) }
        remember(d, today) { d.allowance(today) }?.let { daily ->
            Panel(color = link.copy(.1f)) {
                Line {
                    Glyph("sparkles", link)
                    Tx(t("daily") + " · " + fmt(daily), 17, true, link)
                }
                Tx(t("dailyHint"), 13, c = sub)
            }
        }
        if (d.bills.isNotEmpty()) {
            Section("upcoming", "calendar") { go("calendar") }
            Panel { d.bills.sortedBy { it.date }.take(3).forEach { BillRow(it) } }
        }
        if (d.goals.isNotEmpty()) GoalRow(d.goals.first())
        Panel(gap = 1) {
            (listOf("budgets", "goals", "payments", "owed", "exchange", "byCurrency") +
                    if (p.mode == "full") listOf("accounts") else emptyList())
                .forEachIndexed { i, k ->
                    Cell(
                        if (k == "byCurrency") "coins" else iconFor(k),
                        t(k),
                        color = palette[i % 6],
                    ) {
                        go(k)
                    }
                }
        }
    }
}
