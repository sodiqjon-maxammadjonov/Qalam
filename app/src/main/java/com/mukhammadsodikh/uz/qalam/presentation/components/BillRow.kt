package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.runtime.*
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.core.design.purple
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.BillRow(bill: Bill, preview: Boolean = false) {
    val overdue = !preview && bill.date < today.millis()
    Cell(
        "calendarclock",
        bill.name,
        listOfNotNull(
            if (preview) t("planned") else if (overdue) t("overdue") else null,
            date(bill.date, "d MMM, HH:mm"),
            t(bill.repeat).takeUnless { bill.repeat == "once" },
        ).joinToString(" · "),
        if (overdue) orange else purple,
        fmt(bill.amount.num(), bill.currency),
        click = if (preview) null else ({ go("bill", bill.id) }),
    )
}
