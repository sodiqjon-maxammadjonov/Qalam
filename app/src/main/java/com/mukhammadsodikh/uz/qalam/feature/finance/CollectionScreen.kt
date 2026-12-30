package com.mukhammadsodikh.uz.qalam.feature.finance

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.purple
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.inMonth
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.shift
import com.mukhammadsodikh.uz.qalam.domain.model.span
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Big
import com.mukhammadsodikh.uz.qalam.presentation.components.BillRow
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Empty
import com.mukhammadsodikh.uz.qalam.presentation.components.EntryLine
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.NoteRow
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.PeriodNavigation
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.press

@Composable
fun Ui.Collection(key: String) {
    val wallet = key == "accounts"
    val add =
        when (key) {
            "accounts" -> "account"
            "budgets" -> "budget"
            "goals" -> "goal"
            "payments",
            "calendar" -> "bill"
            else -> ""
        }
    var day by rememberSaveable { mutableLongStateOf(today.millis()) }
    val cursor = day.local().toLocalDate()
    PageColumn {
        Head(key) {
            if (add != "") Round("plus", "add", Color.White, accent) { go(add) }
        }
        when (key) {
            "accounts" -> {
                Art(4, Modifier.fillMaxWidth().aspectRatio(2.7f).clip(corners))
                Tx(t("balanceHint"), 14, c = sub)
                d.accounts.forEach { acc ->
                    Panel(click = { go("account", acc.id) }) {
                        Cell(
                            if (acc.kind == "card") "creditcard" else "banknote",
                            acc.name,
                            acc.currency,
                            if (acc.kind == "card") blue else leaf,
                        )
                        Big(fmt(d.balance(acc), acc.currency), 25)
                        if (p.defaultAccount == acc.id) Tx(t("defaultAccount"), 13, c = link)
                        if (acc.exclude) Tx(t("exclude"), 13, c = sub)
                    }
                }
                if (d.accounts.size == 1) Tx(t("emptyAccount"), 13, c = sub)
            }
            "budgets" -> d.budgets.forEach { BudgetRow(it) }
            "goals" -> {
                if (d.goals.isEmpty()) Art(5, Modifier.fillMaxWidth().aspectRatio(2f).clip(corners))
                d.goals.forEach { GoalRow(it) }
            }
            "owed" -> {
                val owed = d.entries.filter { it.owed.num() > zero }
                if (owed.isEmpty()) Empty("handcoins", "empty")
                owed.forEach { e ->
                    val refund = d.entries.firstOrNull { it.refundOf == e.id }
                    Panel {
                        Cell(
                            "users",
                            e.person.ifBlank { e.title.ifBlank { t("owed") } },
                            date(e.date),
                            purple,
                            fmt(e.owed.num(), e.currency),
                        ) {
                            go("entry", e.id, e)
                        }
                        if (refund == null)
                            Action("settle", "arrowdownleft") {
                                go(
                                    "entry",
                                    seed =
                                        Entry(
                                            type = INCOME,
                                            amount = e.owed,
                                            person = e.person,
                                            currency = e.currency,
                                            account = e.account,
                                            title = t("repaid") + " · " + e.person,
                                            base = p.base,
                                            refundOf = e.id,
                                        ),
                                )
                            }
                        else
                            Cell(
                                "check",
                                t("repaid"),
                                date(refund.date),
                                leaf,
                                fmt(refund.amount.num(), refund.currency),
                            ) {
                                go("entry", refund.id, refund)
                            }
                    }
                }
            }
            "calendar" -> {
                PeriodNavigation(
                    month(cursor),
                    { day = cursor.minusMonths(1).millis() },
                    { day = cursor.plusMonths(1).millis() },
                )
                val start = cursor.withDayOfMonth(1)
                val shift = (start.dayOfWeek.value - (if (p.sunday) 0 else 1)) % 7
                val range = span("month", cursor)
                val currentBills = remember(d.bills) { d.bills.associateBy { it.id } }
                val calendarBills = remember(d.bills, start) {
                    d.bills.flatMap { it.inMonth(start) }.sortedBy { it.date }
                        .groupBy { it.date.local().toLocalDate() }
                }
                val calendarNotes = remember(d.notes, range) {
                    d.notes.filter { it.active && it.reminder > 0 && it.reminder in range.start until range.end }
                        .groupBy { it.reminder.local().toLocalDate() }
                }
                val groups =
                    remember(d, range) {
                        d.transactions(range).groupBy { it.date.local().dayOfMonth }
                    }
                Panel(pad = 10, gap = 4) {
                    Row {
                        for (i in 0..6) Tx(
                            date(
                                start.minusDays(shift.toLong()).plusDays(i.toLong()).millis(),
                                "EE",
                            ),
                            11,
                            true,
                            sub,
                            Modifier.weight(1f),
                            center = true,
                        )
                    }
                    for (week in 0 until ((shift + cursor.lengthOfMonth() + 6) / 7)) Row {
                        repeat(7) { i ->
                            val n = week * 7 + i - shift + 1
                            if (n !in 1..cursor.lengthOfMonth()) Spacer(Modifier.weight(1f))
                            else {
                                val target = cursor.withDayOfMonth(n)
                                val selected = cursor.dayOfMonth == n
                                val marked =
                                    groups.containsKey(n) ||
                                        target in calendarBills || target in calendarNotes
                                Column(
                                    press(
                                            Modifier.weight(1f)
                                                .clip(mid)
                                                .background(
                                                    if (selected) accent else Color.Transparent
                                                )
                                        ) {
                                            day = target.millis()
                                        }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Tx(n.toString(), 14, true, if (selected) Color.White else fg)
                                    Box(
                                        Modifier.size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (marked) Color(0xFFFF9061) else Color.Transparent
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
                Section(date(day))
                val bills = calendarBills[cursor].orEmpty()
                val notes = calendarNotes[cursor].orEmpty()
                val entries = groups[cursor.dayOfMonth].orEmpty()
                Panel {
                    if (bills.isEmpty() && notes.isEmpty() && entries.isEmpty())
                        Tx(t("empty"), c = sub)
                    bills.forEach { BillRow(it, preview = currentBills[it.id] != it) }
                    notes.forEach { NoteRow(it) }
                    entries.forEach { EntryLine(it) }
                }
            }
            "byCurrency" -> {
                val totals = d.totals()
                val byCurrency = remember(d.entries) { d.entries.groupBy { it.currency } }
                val keys = (totals.keys + byCurrency.keys).sorted()
                if (keys.isEmpty()) Empty("coins", "empty")
                Tx(t("allTime"), 16, true)
                keys.forEach { code ->
                    val items = byCurrency[code].orEmpty()
                    Panel {
                        Tx(code, 21, true)
                        if (totals.containsKey(code))
                            Tx(t("balance") + " · " + fmt(totals.getValue(code), code))
                        Tx(t("expenses") + " · " + fmt(items.sumOf { it.cost }, code))
                        Tx(t("income") + " · " + fmt(items.sumOf { it.earning }, code))
                    }
                }
                Action("exchange", "coins") { go("exchange") }
            }
            "payments" -> {
                if (p.mode != "notebook")
                    d.bills.sortedBy { it.date }.forEach { bill -> Panel { BillRow(bill) } }
                Tx(t("billHint"), 14, c = sub)
            }
        }
        if (add != "")
            Action(if (wallet) "newAccount" else if (add == "bill") "newPayment" else add, "plus") {
                go(add, if (key == "calendar") "date:$day" else "")
            }
    }
}
