package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.runtime.*
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.core.design.purple
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.presentation.Ui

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
