package com.mukhammadsodikh.uz.qalam.feature.finance

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.domain.model.Account
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.Budget
import com.mukhammadsodikh.uz.qalam.domain.model.paymentAccount
import com.mukhammadsodikh.uz.qalam.domain.model.Goal
import com.mukhammadsodikh.uz.qalam.domain.model.intervals
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.ratio
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.deleteRecord
import com.mukhammadsodikh.uz.qalam.presentation.components.AccountPick
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.CategoryPick
import com.mukhammadsodikh.uz.qalam.presentation.components.CurrencyField
import com.mukhammadsodikh.uz.qalam.presentation.components.DateField
import com.mukhammadsodikh.uz.qalam.presentation.components.DeliveryStatus
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Form
import com.mukhammadsodikh.uz.qalam.presentation.components.Meter
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Pick
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.Toggle
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.reminderAccess
import com.mukhammadsodikh.uz.qalam.presentation.editState
import com.mukhammadsodikh.uz.qalam.presentation.state.Page
import com.mukhammadsodikh.uz.qalam.presentation.state.finishEditor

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
        val source = d.paymentAccount(p.base)
        bill
            ?: Bill(
                account = source?.id.orEmpty(),
                currency = p.base,
                date =
                    if (id.startsWith("date:"))
                        id.drop(5).toLong().local().toLocalDate().atTime(10, 0).millis()
                    else now().local().plusDays(1).withSecond(0).withNano(0).millis(),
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
                    deleteRecord(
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
                { deleteRecord(d.copy(goals = d.goals - goal)) }
            }
            bill != null -> {
                { deleteRecord(d.copy(bills = d.bills - bill)) }
            }
            budget != null -> {
                { deleteRecord(d.copy(budgets = d.budgets - budget)) }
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
                    if (pay.name.isBlank() || !pay.amount.money(pay.currency) ||
                        (pay.account.isNotBlank() && d.account(pay.account)?.currency != pay.currency)
                    ) return invalid()
                    if (p.notify && pay.date > now()) a.notifyPermission()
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
                if (bill != null) {
                    var confirm by remember(bill) { mutableStateOf(false) }
                    Action("payNow", "circlecheck", enabled = !changed) { confirm = true }
                    if (confirm) PaymentConfirmation(bill, page) { confirm = false }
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
                DeliveryStatus(reminderAccess(), pay.date)
                Pick("repeat", pay.repeat, intervals, "repeat") { pay = pay.copy(repeat = it) }
                pay.next()?.let { Tx(t("nextPayment") + " · " + date(it.date, "d MMM yyyy, HH:mm"), 14, true, link) }
                Tx(t("billHint"), 14, c = sub)
            }
        }
    }
}
