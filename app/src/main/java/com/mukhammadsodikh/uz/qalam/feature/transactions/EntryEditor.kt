package com.mukhammadsodikh.uz.qalam.feature.transactions

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.domain.model.EXPENSE
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.domain.model.confirmBill
import com.mukhammadsodikh.uz.qalam.domain.model.digits
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.valid
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.domain.quickentry.guessCategory
import com.mukhammadsodikh.uz.qalam.feature.receipts.ReceiptCamera
import com.mukhammadsodikh.uz.qalam.feature.receipts.ReceiptDraft
import com.mukhammadsodikh.uz.qalam.feature.receipts.ReceiptReview
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.deleteRecord
import com.mukhammadsodikh.uz.qalam.presentation.undoDraft
import com.mukhammadsodikh.uz.qalam.presentation.components.AccountPick
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.AttachmentRow
import com.mukhammadsodikh.uz.qalam.presentation.components.CategoryPick
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.CurrencyField
import com.mukhammadsodikh.uz.qalam.presentation.components.DateField
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Form
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Pick
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.Toggle
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.editState
import com.mukhammadsodikh.uz.qalam.presentation.state.Page
import com.mukhammadsodikh.uz.qalam.presentation.state.finishEditor
import java.math.RoundingMode

@Composable
fun Ui.EntryEditor(page: Page) {
    val initial = remember { page.seed ?: b.entry() }
    val editing = remember { d.entries.any { it.id == initial.id } }
    val billId = page.ref.takeIf { it.startsWith("bill:") }?.substringAfter(':').orEmpty()
    val expectedBill = remember(page) {
        if (billId.isEmpty()) null else b.data.bills.find { it.id == billId }
    }
    val lockedType =
        billId != "" ||
            initial.refundOf != "" ||
            initial.item != "" ||
            d.entries.any { it.refundOf == initial.id }
    var e by editState(page, "entry", initial)
    var calc by remember { mutableStateOf(false) }
    var split by editState(page, "split", e.owed.num() > zero)
    var count by remember { mutableStateOf("2") }
    var splitCat by editState(page, "part", e.part.num() > zero)
    var duplicate by remember { mutableStateOf(false) }
    var manual by editState<String?>(page, "rate", null)
    var scanner by editState(page, "scanner", page.ref == "scan")
    var review by editState<ReceiptDraft?>(page, "receiptReview", null)
    val draft = review
    if (draft != null) {
        ReceiptReview(
            draft,
            { review = null },
            {
                review = null
                scanner = true
            },
        ) { changed ->
            if (e.currency != changed.currency) manual = null
            e =
                e.copy(
                    title = changed.title,
                    amount = changed.total,
                    currency = changed.currency,
                    date = changed.date,
                    receiptDiscount = changed.discount,
                    account =
                        e.account.takeIf { d.account(it)?.currency == changed.currency }.orEmpty(),
                    receipt = changed.file,
                    receiptItems = changed.rows,
                    rate = if (changed.currency == e.currency) e.rate else "",
                )
            review = null
        }
        return
    }
    if (scanner) {
        ReceiptCamera(
            e.currency,
            close = {
                scanner = false
                if (page.ref == "scan" && e == initial) b.back()
            },
        ) { file, parsed ->
            review =
                ReceiptDraft(
                    file,
                    parsed.rows,
                    parsed.total.ifBlank { e.amount },
                    e.title,
                    parsed.currency.ifBlank { e.currency },
                    parsed.text,
                    parsed.printed,
                    parsed.fiscal?.time ?: e.date,
                    parsed.discount,
                    parsed.fiscal?.total,
                    parsed.warning,
                    parsed.faint,
                )
            scanner = false
        }
        return
    }
    val transfer = e.type == TRANSFER
    val fx = e.currency != p.base
    val rate =
        manual
            ?: if (e.base == p.base && e.rate != "") e.rate
            else d.rate(e.currency)?.plain().orEmpty()
    val dest = d.account(e.to)
    val same = dest?.currency == e.currency
    fun save(force: Boolean = false) {
        if (b.page != page) return
        val amount = e.amount.trim().replace(',', '.')
        val fee = if (transfer) e.fee.ifBlank { "0" } else "0"
        val received = if (same) amount else e.received
        val acc = d.account(e.account)
        val invalidTransfer =
            transfer &&
                (acc == null ||
                    dest == null ||
                    e.account == e.to ||
                    !received.money(dest.currency) ||
                    !fee.money(e.currency, false) ||
                    fee.num() < zero)
        val owed = if (split && e.type == EXPENSE) e.owed else ""
        val second = if (splitCat && e.type == EXPENSE) e.part else ""
        if (
            !amount.money(e.currency) ||
                invalidTransfer ||
                (acc != null && acc.currency != e.currency) ||
                (fx && rate.isNotBlank() && !rate.valid()) ||
                e.date.local().toLocalDate().isAfter(today) ||
                (e.type == EXPENSE &&
                    split &&
                    (!owed.money(e.currency) || owed.num() > amount.num())) ||
                (e.type == EXPENSE &&
                    splitCat &&
                    (!second.money(e.currency) ||
                        second.num() >= amount.num() ||
                        e.category2 == e.category ||
                        e.category2 == ""))
        ) {
            invalid()
            return
        }
        val entry =
            e.copy(
                title = e.title.trim(),
                amount = amount.num().plain(),
                rate = if (fx) rate.replace(',', '.') else "",
                base = p.base,
                to = if (transfer) e.to else "",
                received = if (transfer) received.num().plain() else "",
                fee = fee.num().plain(),
                category = if (transfer) "bills" else e.category,
                owed = owed,
                part = second,
                category2 = if (second != "") e.category2 else "",
                person = if (owed == "") "" else e.person,
            )
        if (!force && !editing && d.similar(entry)) {
            duplicate = true
            return
        }
        val updated = if (billId.isEmpty()) b.data.post(entry)
            else expectedBill?.let { b.data.confirmBill(it, entry) } ?: return invalid()
        b.commit(updated)
        b.finishEditor()
    }
    if (calc) Calculator(e.currency, { calc = false }) { e = e.copy(amount = it) }
    if (duplicate) Confirm("duplicate", dismiss = { duplicate = false }) { save(true) }
    val remove: (() -> Unit)? =
        if (!editing) null
        else {
            {
                deleteRecord(
                    d.copy(
                        entries =
                            d.entries
                                .filterNot { it.id == initial.id }
                                .map {
                                    if (it.refundOf == initial.id) it.copy(refundOf = "") else it
                                }
                    )
                )
            }
        }
    Form(if (editing) "edit" else e.type, e != initial, { save() }, remove) {
        if (!lockedType)
            Tabs(
                listOf(EXPENSE, INCOME) + (if (p.mode == "full") listOf(TRANSFER) else emptyList()),
                e.type,
            ) { type ->
                e = e.copy(type = type, category = if (type == INCOME) "salary" else "other")
            }
        Panel {
            Line {
                Field(
                    e.amount,
                    t("amount") + " · " + e.currency,
                    Modifier.weight(1f),
                    decimal = true,
                ) {
                    e = e.copy(amount = it)
                }
                Round("calculator", "calculator", link, link.copy(.1f)) { calc = true }
            }
            if (fx && rate.valid() && e.amount.valid())
                Tx("≈ " + fmt(e.amount.num() * rate.num(), p.base, false), 16, true, link)
        }
        if (p.mode == "full" || e.account.isNotBlank() || transfer) {
            if (transfer && d.accounts.size < 2) Tx(t("emptyAccount"), 14, c = warm)
            AccountPick(if (transfer) "source" else "account", e.account, !transfer) { account ->
                val code = d.account(account)?.currency ?: e.currency
                if (code != e.currency) manual = null
                e =
                    e.copy(
                        account = account,
                        currency = code,
                        to = e.to.takeIf { it != account }.orEmpty(),
                        rate = if (code == e.currency) e.rate else "",
                    )
            }
        }
        if (billId.isNotEmpty() && e.account.isBlank()) Tx(t("noDebit"), 14, c = warm)
        if (!transfer)
            CurrencyField(e.currency) { code ->
                manual = null
                val account =
                    d.account(e.account)?.takeIf { it.currency == code }
                        ?: d.accounts.singleOrNull { it.currency == code && p.mode == "full" }
                e =
                    e.copy(
                        currency = code,
                        account = account?.id.orEmpty(),
                        rate = "",
                        base = p.base,
                    )
            }
        if (transfer) {
            AccountPick("destination", e.to, false, e.account) { e = e.copy(to = it) }
            if (!same && dest != null)
                Field(e.received, t("received") + " · " + dest.currency, decimal = true) {
                    e = e.copy(received = it)
                }
            Field(e.fee, t("fee") + " · " + e.currency, decimal = true) { e = e.copy(fee = it) }
        }
        if (fx) {
            Field(rate, "1 " + e.currency + " → " + p.base, decimal = true) {
                manual = it
                e = e.copy(rate = it, base = p.base)
            }
            Tx(t("rateHint"), 13, c = sub)
        }
        Field(e.title, "name") { title ->
            e =
                e.copy(
                    title = title,
                    category =
                        if (
                            e.type == EXPENSE &&
                                (e.category == "other" || e.category == guessCategory(e.title))
                        )
                            guessCategory(title)
                        else e.category,
                )
        }
        if (!transfer) CategoryPick(e.category) { e = e.copy(category = it) }
        DateField(e.date) { e = e.copy(date = it) }
        if (e.item == "" && !transfer && d.notes.any { it.active }) {
            Pick(
                "link",
                e.note,
                listOf("") + d.notes.filter { it.active }.map { it.id },
                "notebooktext",
                { label(d.note(it)) },
            ) {
                e = e.copy(note = it)
            }
        }
        if (e.type == EXPENSE) {
            Panel {
                Toggle("categorySplit", splitCat) { splitCat = it }
                if (splitCat) {
                    CategoryPick(e.category2, skip = e.category, key = "categorySplit") {
                        e = e.copy(category2 = it)
                    }
                    Field(e.part, "part", decimal = true) { e = e.copy(part = it) }
                }
                Toggle("split", split) { split = it }
                if (split) {
                    Field(count, "people", decimal = true) { count = it }
                    val persons = count.toIntOrNull() ?: 0
                    if (persons in 2..999 && e.amount.money(e.currency)) {
                        val each =
                            e.amount
                                .num()
                                .divide(
                                    persons.toBigDecimal(),
                                    digits(e.currency),
                                    RoundingMode.DOWN,
                                )
                        val owed = each * (persons - 1).toBigDecimal()
                        Tx(t("perPerson") + " · " + fmt(each, e.currency, false))
                        Tx(t("me") + " · " + fmt(e.amount.num() - owed, e.currency, false))
                        Action("apply", secondary = true) { e = e.copy(owed = owed.plain()) }
                    }
                    Field(e.person, "person") { e = e.copy(person = it) }
                    Field(e.owed, "shareAmount", decimal = true) { e = e.copy(owed = it) }
                }
            }
        }
        Field(e.memo, "memo", lines = 2) { e = e.copy(memo = it) }
        if (!transfer) Action("receipt", "scanline", secondary = true) { scanner = true }
        e.receipt?.let { receipt ->
            Panel {
                Cell(
                    "list",
                    t("reviewItems"),
                    "${e.receiptItems.size} · ${e.amount} ${e.currency}",
                    leaf,
                ) {
                    review =
                        ReceiptDraft(
                            receipt,
                            e.receiptItems,
                            e.amount,
                            e.title,
                            e.currency,
                            date = e.date,
                            discount = e.receiptDiscount,
                        )
                }
                e.receiptItems.take(4).forEach { line ->
                    Line {
                        Tx(line.name, 14, m = Modifier.weight(1f))
                        Tx(line.amount, 14, true)
                    }
                }
            }
            AttachmentRow(receipt) {
                val rows = e.receiptItems
                val discount = e.receiptDiscount
                e = e.copy(receipt = null, receiptItems = emptyList(), receiptDiscount = "")
                undoDraft {
                    if (e.receipt == null) e = e.copy(receipt = receipt, receiptItems = rows, receiptDiscount = discount)
                }
            }
        }
    }
}
