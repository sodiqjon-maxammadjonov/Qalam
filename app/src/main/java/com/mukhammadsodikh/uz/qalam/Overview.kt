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
        Badge(iconFor(k), color, 41)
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
    val totals = remember(d) { d.totals() }
    val period = remember(d, today) { d.transactions(span("month", today)) }
    val value =
        if (simple) period.sumOf { (it.earning - it.cost) * (d.factor(it) ?: zero) }
        else totals.entries.sumOf { it.value * (d.rate(it.key) ?: zero) }
    val incomplete =
        if (simple) period.any { d.factor(it) == null } else totals.keys.any { d.rate(it) == null }
    val night = dark && !money
    val text = if (night) Color.White else ink
    val shape = RoundedCornerShape(27.dp)
    Box(
        press(Modifier.fillMaxWidth().heightIn(min = 181.dp).clip(shape)) {
            if (notes) go("write") else if (simple) go("history") else go("accounts")
        }
    ) {
        Art(if (money) 4 else if (night) 3 else 0, Modifier.matchParentSize())
        if (locale.language == "ar" || p.contrast)
            Box(
                Modifier.matchParentSize()
                    .background(if (night) ink.copy(.54f) else Color.White.copy(.65f))
            )
        Column(
            Modifier.fillMaxWidth(if (notes) .68f else .65f)
                .padding(start = 19.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (notes) {
                Tx(date(today.millis(), "EEEE, d MMMM"), 14, true, text)
                Tx("${d.notes.count { it.active }} · " + t("notes"), 25, true, text)
            } else {
                Line(gap = 1) {
                    Tx(
                        t(if (simple) "flow" else "balance"),
                        14,
                        true,
                        text,
                        Modifier.weight(1f, false),
                    )
                    Round(
                        if (p.hide) "eyeoff" else "eye",
                        if (p.hide) "show" else "hide",
                        text,
                        Color.Transparent,
                    ) {
                        b.pref(p.copy(hide = !p.hide))
                    }
                }
                Big(fmt(value), 34, text)
            }
            Spacer(Modifier.height(4.dp))
            Line(
                Modifier.clip(CircleShape).background(Color.White.copy(.79f)).padding(12.dp, 8.dp),
                5,
            ) {
                Tx(
                    when {
                        notes -> t("newNote")
                        simple -> month().substringBeforeLast(" ")
                        else -> t("accounts") + " · " + d.accounts.size
                    },
                    13,
                    true,
                    ink,
                    Modifier.weight(1f, false),
                    lines = 2,
                )
                Glyph("chevronright", ink, 14)
            }
        }
    }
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
    val list = remember(d, today) { d.transactions(span("month", today)) }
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
                    val n =
                        list.sumOf {
                            (if (expense) it.cost else it.earning) * (d.factor(it) ?: zero)
                        }
                    Big(fmt(n), 21)
                }
            }
        }
        if (list.any { d.factor(it) == null }) Tx(t("missing"), 12, c = warm)
    }
}

@Composable
fun Ui.Today() {
    val notesOnly = p.mode == "notebook"
    PageColumn {
        Line(Modifier.fillMaxWidth(), 4) {
            Box(Modifier.weight(1f)) { Brand() }
            Round("search", "search") { go("search") }
            Round(
                "bell",
                "reminders",
                if (d.notes.any { it.reminder > 0 } || d.bills.isNotEmpty()) link else fg,
            ) {
                go("alerts")
            }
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
                                remember(d) { d.entries.sortedByDescending { it.date }.take(3) }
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
        if (draft.notes.any { it.reminder > 0 }) a.notifyPermission()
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
                        iconFor(e.category),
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

@Composable
fun Ui.History(page: Page) {
    var q by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(page.ref.ifBlank { "all" }) }
    var currency by rememberSaveable { mutableStateOf("all") }
    var category by rememberSaveable { mutableStateOf("all") }
    var current by rememberSaveable { mutableStateOf("allTime") }
    var sort by rememberSaveable { mutableStateOf("newest") }
    var start by rememberSaveable { mutableLongStateOf(today.withDayOfMonth(1).millis()) }
    var end by rememberSaveable { mutableLongStateOf(today.millis()) }
    var filters by rememberSaveable { mutableStateOf(false) }
    val notes =
        remember(d, q, mode) {
            if (page.key == "search" && mode in listOf("all", "notes"))
                d.notes.filter { it.trash == 0L && it.matches(q) }
            else emptyList()
        }
    val entries =
        remember(d, q, mode, currency, category, current, start, end, sort, today) {
            if (p.mode == "notebook") emptyList()
            else {
                val period =
                    when (current) {
                        "allTime" -> Span(Long.MIN_VALUE, Long.MAX_VALUE)
                        "range" -> Span(start, end.local().toLocalDate().plusDays(1).millis())
                        else -> span(current, today, p.sunday)
                    }
                val found =
                    d.transactions(period).filter {
                        (mode == "all" || mode == it.type) &&
                            (currency == "all" || currency == it.currency) &&
                            (category == "all" ||
                                it.category == category ||
                                it.category2 == category) &&
                            (it.matches(q) ||
                                cat(it.category).contains(q, true) ||
                                d.account(it.account)?.name?.contains(q, true) == true)
                    }
                when (sort) {
                    "oldest" -> found.sortedBy { it.date }
                    "larger" -> found.sortedByDescending { it.amount.num() }
                    else -> found.sortedByDescending { it.date }
                }
            }
        }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Head(page.key) {
                Round("slidershorizontal", "filter", if (filters) link else fg) {
                    filters = !filters
                }
            }
            Field(q, "searchHint") { q = it }
            Spacer(Modifier.height(12.dp))
            if (p.mode != "notebook")
                Tabs(
                    listOf("all") +
                        (if (page.key == "search") listOf("notes") else emptyList()) +
                        listOf(EXPENSE, INCOME, TRANSFER),
                    mode,
                ) {
                    mode = it
                }
        }
        if (filters && p.mode != "notebook")
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Tabs(listOf("allTime", "day", "week", "month", "year", "range"), current) {
                        current = it
                    }
                    if (current == "range") {
                        DateField(start, "from", false) { start = it }
                        DateField(end, "to", false) { end = it }
                    }
                    Pick(
                        "currency",
                        currency,
                        listOf("all") + d.entries.map { it.currency }.distinct(),
                        "coins",
                    ) {
                        currency = it
                    }
                    Pick(
                        "category",
                        category,
                        listOf("all") + categories + d.custom,
                        "tags",
                        { if (it == "all") t("all") else cat(it) },
                    ) {
                        category = it
                    }
                    Tabs(listOf("newest", "oldest", "larger"), sort) { sort = it }
                }
            }
        if (notes.isEmpty() && entries.isEmpty()) item { Empty("search", "nothing") }
        items(notes, { "n" + it.id }) { Panel(pad = 12) { NoteRow(it) } }
        items(entries, { "t" + it.id }) { Panel(pad = 10) { EntryLine(it) } }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
