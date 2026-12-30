package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.domain.model.cashFlow
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.span
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.Hero(money: Boolean = false, notes: Boolean = false) {
    val simple = p.mode == "simple"
    val (value, incomplete) =
        remember(d, today, simple, notes) {
            when {
                notes -> zero to false
                simple -> {
                    val flow = d.cashFlow(span("month", today))
                    (flow.income - flow.expenses) to flow.missing
                }
                else -> {
                    val balances = d.totals()
                    balances.entries.sumOf { it.value * (d.rate(it.key) ?: zero) } to
                        balances.keys.any { d.rate(it) == null }
                }
            }
        }
    BalanceCover(
        label =
            if (notes) date(today.millis(), "EEEE, d MMMM")
            else t(if (simple) "flow" else "balance"),
        value = if (notes) "${d.notes.count { it.active }} · " + t("notes") else fmt(value),
        action =
            when {
                notes -> t("newNote")
                simple -> month().substringBeforeLast(" ")
                else -> t("accounts") + " · " + d.accounts.size
            },
        cover =
            when {
                money -> 4
                dark -> 3
                else -> 0
            },
        modifier =
            press(Modifier.shadow(8.dp, RoundedCornerShape(27.dp), spotColor = ink).clip(RoundedCornerShape(27.dp))) {
                if (notes) go("write") else if (simple) go("history") else go("accounts")
            },
        contrast = p.contrast,
        hidden = p.hide,
        toggleDescription = t(if (p.hide) "show" else "hide"),
        onToggle = if (notes) null else ({ b.pref(p.copy(hide = !p.hide)) }),
    )
    if (!notes && incomplete) Missing()
}

@Composable
fun Ui.Missing() {
    Panel(color = warm.copy(.1f), pad = 12, click = { go("byCurrency") }) {
        Tx(t("missing"), 13, true, warm)
    }
}

@Composable
fun Ui.MonthTile() {
    val flow = remember(d, today) { d.cashFlow(span("month", today)) }
    val amount = remember(d, today) { d.allowance(today) }
    Panel(click = { b.root("stats") }) {
        Line(Modifier.fillMaxWidth()) {
            Tx(month(), 15, true, m = Modifier.weight(1f))
            if (amount != null)
                Tx(
                    t("daily") + " " + fmt(amount),
                    12,
                    true,
                    link,
                    Modifier.clip(CircleShape).background(link.copy(.10f)).padding(9.dp, 5.dp),
                )
        }
        Line {
            listOf(false, true).forEach { expense ->
                if (expense) Box(Modifier.height(49.dp).width(1.dp).background(sub.copy(.16f)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Line(gap = 5) {
                        Badge(
                            if (expense) "arrowupright" else "arrowdownleft",
                            if (expense) orange else leaf,
                            26,
                        )
                        Tx(t(if (expense) "expenses" else "income"), 13, c = sub)
                    }
                    val n = if (expense) flow.expenses else flow.income
                    Big(fmt(n), 21)
                }
            }
        }
        if (flow.missing) Tx(t("missing"), 12, c = warm)
    }
}
