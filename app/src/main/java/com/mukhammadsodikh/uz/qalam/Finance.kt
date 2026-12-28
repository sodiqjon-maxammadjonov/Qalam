package com.mukhammadsodikh.uz.qalam

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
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
import java.math.RoundingMode
import java.time.*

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
        d.allowance(today)?.let { daily ->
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

@Composable
fun Ui.BudgetRow(v: Budget) {
    val spent = d.spent(v, today)
    val left = v.limit.num() - spent
    val miss =
        d.transactions(span(v.period, today, p.sunday)).any {
            it.fraction(v.category) > zero && d.factor(it, v.currency) == null
        }
    Panel(click = { go("budget", v.id) }) {
        Cell(
            "chartpie",
            t(v.period) + " · " + if (v.category.isBlank()) t("all") else cat(v.category),
            t(if (left < zero) "over" else "left") + " " + fmt(left.abs(), v.currency),
            if (left < zero) orange else blue,
        )
        Meter(ratio(spent, v.limit.num()), if (left < zero) warm else link)
        Tx(fmt(spent, v.currency) + " / " + fmt(v.limit.num(), v.currency), 14, true)
        if (miss) Tx(t("missing"), 12, c = warm)
    }
}

@Composable
fun Ui.GoalRow(g: Goal) {
    Panel(pad = 0, gap = 0, click = { go("goal", g.id) }) {
        Box(Modifier.fillMaxWidth().heightIn(min = 112.dp)) {
            Art(5, Modifier.matchParentSize())
            Column(
                Modifier.fillMaxWidth(.65f).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Tx(g.name, 19, true, ink, lines = 2)
                Big(fmt(g.saved.num(), g.currency), 22, ink)
            }
        }
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Meter(ratio(g.saved.num(), g.amount.num()), leaf)
            Tx(
                if (g.saved.num() >= g.amount.num()) t("goalReached")
                else t("target") + " · " + fmt(g.amount.num(), g.currency),
                14,
                true,
            )
            if (g.date > 0) Tx(date(g.date), 13, c = sub)
        }
    }
}

@Composable
fun Ui.BillRow(bill: Bill) {
    val overdue = bill.date < today.millis()
    Cell(
        "calendarclock",
        bill.name,
        (if (overdue) t("overdue") + " · " else "") + date(bill.date, "d MMM, HH:mm"),
        if (overdue) orange else purple,
        fmt(bill.amount.num(), bill.currency),
    ) {
        go("bill", bill.id)
    }
}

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
        Head(if (key == "alerts") "reminders" else key) {
            if (add != "") Round("plus", "add", Color.White, accent) { go(add) }
            if (key == "alerts") Round("settings", "settings") { go("notifications") }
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
                                        d.bills.any { it.date.local().toLocalDate() == target }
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
                val bills = d.bills.filter { it.date.local().toLocalDate() == cursor }
                val notes =
                    d.notes.filter {
                        it.active && it.reminder > 0 && it.reminder.local().toLocalDate() == cursor
                    }
                val entries = groups[cursor.dayOfMonth].orEmpty()
                Panel {
                    if (bills.isEmpty() && notes.isEmpty() && entries.isEmpty())
                        Tx(t("empty"), c = sub)
                    bills.forEach { BillRow(it) }
                    notes.forEach { NoteRow(it) }
                    entries.forEach { EntryLine(it) }
                }
            }
            "byCurrency" -> {
                val totals = d.totals()
                val keys = (totals.keys + d.entries.map { it.currency }).sorted()
                if (keys.isEmpty()) Empty("coins", "empty")
                Tx(t("allTime"), 16, true)
                keys.forEach { code ->
                    val items = d.entries.filter { it.currency == code }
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
            "payments",
            "alerts" -> {
                if (p.mode != "notebook")
                    d.bills.sortedBy { it.date }.forEach { bill -> Panel { BillRow(bill) } }
                val reminders =
                    d.notes.filter { it.active && it.reminder > 0 }.sortedBy { it.reminder }
                if (key == "alerts")
                    reminders.forEach { n ->
                        Panel {
                            Tx(date(n.reminder, "d MMM, HH:mm"), 14, true, link)
                            NoteRow(n)
                        }
                    }
                if (d.bills.isEmpty() && key == "alerts" && reminders.isEmpty())
                    Empty("bell", "empty")
                if (key == "payments") Tx(t("billHint"), 14, c = sub)
            }
        }
        if (add != "")
            Action(if (wallet) "newAccount" else if (add == "bill") "newPayment" else add, "plus") {
                go(add, if (key == "calendar") "date:$day" else "")
            }
    }
}

@Composable
fun Ui.PlanEditor(page: Page) {
    val id = page.ref
    val key = page.key
    val account = d.account(id)
    val goal = d.goals.find { it.id == id }
    val bill = d.bills.find { it.id == id }
    val budget = d.budgets.find { it.id == id }
    val initialA = remember { account ?: Account(currency = p.base) }
    val initialG = remember { goal ?: Goal(currency = p.base) }
    val initialB = remember { budget ?: Budget(currency = p.base) }
    val initialP = remember {
        bill
            ?: Bill(
                currency = p.base,
                date =
                    if (id.startsWith("date:")) id.drop(5).toLong() + 36000000 else now() + 86400000,
            )
    }
    var acc by editState(page, "acc", initialA)
    var g by editState(page, "g", initialG)
    var lim by editState(page, "lim", initialB)
    var pay by editState(page, "pay", initialP)
    var default by remember {
        mutableStateOf(if (account == null) d.accounts.isEmpty() else p.defaultAccount == id)
    }
    var add by remember { mutableStateOf("") }
    val used =
        account != null &&
            (d.entries.any { it.account == id || it.to == id } || d.bills.any { it.account == id })
    val changed =
        acc != initialA ||
            g != initialG ||
            lim != initialB ||
            pay != initialP ||
            add.isNotBlank() ||
            (account != null && default != (p.defaultAccount == id))
    val remove: (() -> Unit)? =
        when {
            account != null && !used -> {
                {
                    b.commit(
                        d.copy(
                            accounts = d.accounts - account,
                            prefs =
                                p.copy(
                                    defaultAccount =
                                        p.defaultAccount.takeUnless { it == id }.orEmpty()
                                ),
                        )
                    )
                }
            }
            goal != null -> {
                { b.commit(d.copy(goals = d.goals - goal)) }
            }
            bill != null -> {
                { b.commit(d.copy(bills = d.bills - bill)) }
            }
            budget != null -> {
                { b.commit(d.copy(budgets = d.budgets - budget)) }
            }
            else -> null
        }
    fun save() {
        if (b.page != page) return
        val result =
            when (key) {
                "account" -> {
                    if (acc.name.isBlank() || !acc.opening.money(acc.currency, false))
                        return invalid()
                    val primary =
                        if (default) acc.id
                        else p.defaultAccount.takeUnless { it == acc.id }.orEmpty()
                    d.copy(
                        accounts = d.accounts.filterNot { it.id == acc.id } + acc,
                        prefs = p.copy(defaultAccount = primary),
                    )
                }
                "goal" -> {
                    if (
                        g.name.isBlank() ||
                            !g.amount.money(g.currency) ||
                            !g.saved.money(g.currency, false) ||
                            g.saved.num() < zero ||
                            add.isNotBlank() && !add.money(g.currency)
                    )
                        return invalid()
                    d.copy(
                        goals =
                            d.goals.filterNot { it.id == g.id } +
                                g.copy(saved = (g.saved.num() + add.num()).plain())
                    )
                }
                "budget" -> {
                    if (
                        !lim.limit.money(lim.currency) ||
                            d.budgets.any {
                                it.id != lim.id &&
                                    it.currency == lim.currency &&
                                    it.period == lim.period &&
                                    it.category == lim.category
                            }
                    )
                        return invalid()
                    d.copy(budgets = d.budgets.filterNot { it.id == lim.id } + lim)
                }
                else -> {
                    if (pay.name.isBlank() || !pay.amount.money(pay.currency)) return invalid()
                    if (pay.date > now()) a.notifyPermission()
                    d.copy(bills = d.bills.filterNot { it.id == pay.id } + pay)
                }
            }
        b.commit(result)
        b.finishEditor()
    }
    Form(if (key == "bill") "payment" else key, changed, ::save, remove) {
        when (key) {
            "account" -> {
                Art(4, Modifier.fillMaxWidth().height(135.dp).clip(corners))
                Tabs(listOf("cash", "card"), acc.kind) { acc = acc.copy(kind = it) }
                Field(acc.name, "name") { acc = acc.copy(name = it) }
                Field(acc.opening, "opening", decimal = true) { acc = acc.copy(opening = it) }
                if (!used) CurrencyField(acc.currency) { acc = acc.copy(currency = it) }
                else Tx(acc.currency + " · " + t("inUse"), 13, c = sub)
                Panel {
                    Toggle("defaultAccount", default) { default = it }
                    Toggle("exclude", acc.exclude) { acc = acc.copy(exclude = it) }
                }
            }
            "goal" -> {
                Art(5, Modifier.fillMaxWidth().height(140.dp).clip(corners))
                Field(g.name, "name") { g = g.copy(name = it) }
                CurrencyField(g.currency) { g = g.copy(currency = it) }
                Field(g.amount, "target", decimal = true) { g = g.copy(amount = it) }
                Field(g.saved, "progress", decimal = true) { g = g.copy(saved = it) }
                if (goal != null) Field(add, "contribute", decimal = true) { add = it }
                Meter(ratio(g.saved.num() + add.num(), g.amount.num()), leaf)
                Toggle("due", g.date > 0) {
                    g = g.copy(date = if (it) today.plusMonths(1).millis() else 0)
                }
                if (g.date > 0) DateField(g.date, "due", false) { g = g.copy(date = it) }
                Tx(t("goalHint"), 14, c = sub)
            }
            "budget" -> {
                Field(lim.limit, "limit", decimal = true) { lim = lim.copy(limit = it) }
                Tabs(listOf("week", "month", "year"), lim.period) { lim = lim.copy(period = it) }
                CategoryPick(lim.category, true) { lim = lim.copy(category = it) }
                CurrencyField(lim.currency) { lim = lim.copy(currency = it) }
                Tx(t("dailyHint"), 14, c = sub)
            }
            else -> {
                if (bill != null)
                    Action("payNow", "circlecheck", enabled = !changed) {
                        b.back()
                        go(
                            "entry",
                            "bill:" + bill.id,
                            Entry(
                                title = bill.name,
                                amount = bill.amount,
                                currency = bill.currency,
                                account = bill.account,
                                category = bill.category,
                                base = p.base,
                            ),
                        )
                    }
                Field(pay.name, "name") { pay = pay.copy(name = it) }
                Field(pay.amount, "amount", decimal = true) { pay = pay.copy(amount = it) }
                if (p.mode == "full" || pay.account != "")
                    AccountPick("account", pay.account) {
                        pay =
                            pay.copy(
                                account = it,
                                currency = d.account(it)?.currency ?: pay.currency,
                            )
                    }
                if (pay.account == "") CurrencyField(pay.currency) { pay = pay.copy(currency = it) }
                CategoryPick(pay.category) { pay = pay.copy(category = it) }
                DateField(pay.date, "due") {
                    pay = pay.copy(date = it, anchor = 0, originalMonth = 0)
                }
                Pick("repeat", pay.repeat, intervals, "repeat") { pay = pay.copy(repeat = it) }
                Tx(t("billHint"), 14, c = sub)
            }
        }
    }
}

@Composable
fun Ui.Rates() {
    var code by rememberSaveable { mutableStateOf(if (p.base == "USD") "EUR" else "USD") }
    var value by rememberSaveable(code) { mutableStateOf(d.rate(code)?.plain().orEmpty()) }
    var confirm by remember { mutableStateOf(false) }
    if (confirm) Confirm("network", dismiss = { confirm = false }) { b.updateRates() }
    PageColumn {
        Head("exchange")
        Tx(t("rateHint"), 14, c = sub)
        if (d.ratesDate != "") Tx(t("asOf") + " · " + d.ratesDate, 14, true, link)
        Action("refresh", "refreshcw") { confirm = true }
        Section("manual")
        CurrencyField(code) { code = it }
        Field(value, "1 $code → " + p.base, decimal = true) { value = it }
        Action("save", "check") {
            if (!value.valid() || code == p.base) invalid()
            else {
                val f =
                    d.rates[p.base]?.num()
                        ?: d.rates[code]?.num()?.divide(value.num(), 12, RoundingMode.HALF_UP)
                        ?: one
                if (f <= zero || (d.rates.isNotEmpty() && code !in d.rates && p.base !in d.rates)) {
                    b.notice = "noRates"
                    return@Action
                }
                val rates = d.rates + (p.base to f.plain()) + (code to (value.num() * f).plain())
                b.commit(d.copy(rates = rates))
                b.notice = "saved"
            }
        }
        Panel {
            d.rates.keys
                .sorted()
                .filter { it != p.base }
                .forEach { k ->
                    Cell("coins", "1 $k", "", tail = (d.rate(k)?.plain() ?: "—") + " " + p.base) {
                        code = k
                        value = d.rate(k)?.plain().orEmpty()
                    }
                }
        }
    }
}
