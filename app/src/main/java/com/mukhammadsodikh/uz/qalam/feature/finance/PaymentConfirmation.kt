package com.mukhammadsodikh.uz.qalam.feature.finance

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.confirmBill
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.paymentDraft
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Pick
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.accountName
import com.mukhammadsodikh.uz.qalam.presentation.state.Page

@Composable
internal fun Ui.PaymentConfirmation(bill: Bill, page: Page, dismiss: () -> Unit) {
    val draft = remember(bill) { d.paymentDraft(bill) }
    var source by remember(bill) { mutableStateOf(draft.account) }
    val choices = remember(d.accounts, bill.currency) {
        d.accounts.filter { it.currency == bill.currency }.map { it.id }
    }
    val account = d.account(source)
    val amount = bill.amount.num()
    val next = remember(bill) { bill.next() }
    Dialog(onDismissRequest = dismiss) {
        Panel(Modifier.verticalScroll(rememberScrollState()), gap = 12) {
            Line(Modifier.fillMaxWidth()) {
                Tx(bill.name, 19, true, m = Modifier.weight(1f), lines = 3)
                Round("x", "close", action = dismiss)
            }
            Tx(date(bill.date, "d MMM yyyy, HH:mm") + " · " + t(bill.repeat), 14, c = sub)
            Tx("−" + fmt(amount, bill.currency), 26, true, warm)
            if (choices.isNotEmpty() && (p.mode == "full" || source.isNotEmpty())) {
                Pick("account", source, choices, "wallet", ::accountName) { source = it }
            }
            if (account == null) Tx(t("noDebit"), 14, c = warm)
            else {
                val balance = remember(d.entries, account) { d.balance(account) }
                Tx(t("balance") + " · " + fmt(balance, account.currency) + " → " +
                    fmt(balance - amount, account.currency), 15, true, link)
            }
            if (next != null) Tx(t("nextPayment") + " · " + date(next.date, "d MMM yyyy, HH:mm"), 14, c = sub)
            Action("pay", "circlecheck",
                enabled = account != null || p.mode != "full" || choices.isEmpty()) {
                if (b.page != page) return@Action
                val result = b.data.confirmBill(bill, draft.copy(date = now(), account = source))
                dismiss()
                if (result == null) invalid()
                else {
                    b.commit(result)
                    b.back()
                    b.notice = "paid"
                }
            }
            Action("edit", "pencil", secondary = true) {
                if (b.page != page) return@Action
                dismiss()
                b.back()
                go("entry", "bill:" + bill.id, draft.copy(date = now(), account = source))
            }
        }
    }
}
