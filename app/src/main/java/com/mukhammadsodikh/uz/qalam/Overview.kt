package com.mukhammadsodikh.uz.qalam

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.*

fun iconFor(key: String) =
    when (key) {
        "food" -> "utensils"
        "transport" -> "car"
        "shopping" -> "shoppingbag"
        "bills",
        "payments" -> "receipttext"
        "health" -> "heartpulse"
        "fun" -> "gamepad2"
        "edu" -> "graduationcap"
        "home" -> "house"
        "salary" -> "briefcasebusiness"
        "gift" -> "gift"
        "transfer" -> "arrowleftright"
        "goals" -> "target"
        "accounts" -> "wallet"
        "budgets" -> "chartpie"
        "exchange" -> "coins"
        "owed" -> "handcoins"
        "history" -> "clock"
        "calendar" -> "calendardays"
        else -> "circleellipsis"
    }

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

@Composable
fun Ui.Today() {
    val notesOnly = p.mode == "notebook"
    PageColumn {
        Line(Modifier.fillMaxWidth(), 4) {
            Box(Modifier.weight(1f)) { Brand() }
            Round("search", "search") { go("search") }
            NotificationBell()
            Round("settings", "settings") { go("settings") }
        }
        Hero(notes = notesOnly)
        p.blocks
            .filterNot { it in p.hidden }
            .forEach { key ->
                when (key) {
                    "month" -> if (!notesOnly) MonthTile()
                    "recent" ->
                        if (!notesOnly) {
                            val recent =
                                remember(d.entries) { d.entries.recentEntries() }
                            Section(key, "viewAll") { go("history") }
                            if (recent.isEmpty())
                                Empty("wallet", "firstTx", "expense") {
                                    go("entry", seed = b.entry())
                                }
                            else Panel(gap = 1, pad = 12) { recent.forEach { EntryLine(it) } }
                        }
                    "fromNotes" -> {
                        val notes =
                            remember(d) {
                                d.notes
                                    .filter { it.active }
                                    .sortedWith(
                                        compareByDescending<Note> { it.pinned }
                                            .thenByDescending { it.updated }
                                    )
                                    .take(if (notesOnly) 4 else 2)
                            }
                        Section(key, "all") { b.root("notes") }
                        if (notes.isEmpty())
                            Panel(pad = 0, click = { go("write") }) {
                                Art(2, Modifier.fillMaxWidth().height(104.dp))
                                Line(Modifier.padding(14.dp)) {
                                    Tx(t("firstNote"), 14, true, m = Modifier.weight(1f))
                                    Badge("plus")
                                }
                            }
                        else Panel(gap = 5, pad = 12) { notes.forEach { NoteRow(it) } }
                    }
                    "upcoming" ->
                        if (d.bills.isNotEmpty() && !notesOnly) {
                            Section(key, "calendar") { go("calendar") }
                            Panel { d.bills.sortedBy { it.date }.take(3).forEach { BillRow(it) } }
                        }
                }
            }
    }
}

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

fun Book.finishEditor() {
    back()
    if (page.key == "add") back()
}

@Composable
fun Ui.Quick() {
    var text by rememberSaveable { mutableStateOf("") }
    val draft =
        remember(text, p.base, p.mode) {
            if (p.mode == "notebook")
                Draft(emptyList(), listOf(Note(body = text, currency = p.base)))
            else parseQuick(text, p.base)
        }
    val list =
        remember(draft, d) {
            draft.entries.map { e ->
                e.copy(
                    rate = if (e.currency != p.base) d.rate(e.currency)?.plain().orEmpty() else "",
                    account =
                        d.account(p.defaultAccount)
                            ?.takeIf { it.currency == e.currency && p.mode == "full" }
                            ?.id
                            .orEmpty(),
                )
            }
        }
    val duplicates =
        list.any { d.similar(it) } ||
            list.distinctBy { Triple(it.title, it.amount, it.currency) }.size != list.size
    var confirm by remember { mutableStateOf(false) }
    fun save() {
        if (b.page.key != "quick") return
        if (p.notify && draft.notes.any { it.reminder > 0 }) a.notifyPermission()
        b.commit(d.copy(entries = list + d.entries, notes = draft.notes + d.notes))
        b.finishEditor()
    }
    if (confirm) Confirm("duplicate", dismiss = { confirm = false }) { save() }
    Form("quick", text.isNotBlank()) {
        Field(text, "text", lines = 4) { text = it }
        Tx(t("quickHint"), 14, c = sub)
        Dictate { text += if (text.isBlank()) it else "\n" + it }
        if (text.isNotBlank()) {
            Section("preview")
            Panel {
                list.forEach { e ->
                    Cell(
                        categoryIcon(e.category),
                        e.title,
                        t(e.type) + " · " + cat(e.category),
                        tail = fmt(e.amount.num(), e.currency, false),
                    )
                }
                draft.notes.forEach { n ->
                    Cell(
                        "notebooktext",
                        label(n),
                        if (n.reminder > 0) date(n.reminder, "d MMM, HH:mm") else t("note"),
                    )
                }
            }
            draft.notes.map { it.reminder }.filter { it > 0 }.minOrNull()?.let {
                DeliveryStatus(reminderAccess(), it)
            }
            if (list.any { d.factor(it) == null }) Tx(t("rateHint"), 13, c = sub)
            Action("confirm", "check") {
                if (draft.notes.any { it.reminder != 0L && it.reminder <= now() })
                    b.notice = "future"
                else if (list.isEmpty() && draft.notes.isEmpty()) invalid()
                else if (duplicates) confirm = true else save()
            }
        }
    }
}
