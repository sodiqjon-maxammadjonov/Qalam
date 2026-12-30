package com.mukhammadsodikh.uz.qalam.feature.finance

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.one
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.valid
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.CurrencyField
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import java.math.RoundingMode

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
