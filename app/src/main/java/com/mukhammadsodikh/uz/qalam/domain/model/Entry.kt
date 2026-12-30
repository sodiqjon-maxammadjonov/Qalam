package com.mukhammadsodikh.uz.qalam.domain.model

import java.math.BigDecimal
import kotlinx.serialization.Serializable

@Serializable
data class Account(
    val id: String = id(),
    val name: String = "",
    val currency: String = "EUR",
    val opening: String = "0",
    val kind: String = "cash",
    val exclude: Boolean = false,
)

@Serializable
data class Entry(
    val id: String = id(),
    val title: String = "",
    val type: String = EXPENSE,
    val amount: String = "",
    val currency: String = "EUR",
    val date: Long = now(),
    val category: String = "other",
    val memo: String = "",
    val account: String = "",
    val to: String = "",
    val received: String = "",
    val fee: String = "",
    val note: String = "",
    val item: String = "",
    val rate: String = "",
    val base: String = "EUR",
    val person: String = "",
    val owed: String = "",
    val refundOf: String = "",
    val category2: String = "",
    val part: String = "",
    val receipt: Attachment? = null,
    val receiptItems: List<ReceiptLine> = emptyList(),
    val receiptDiscount: String = "",
) {
    val cost
        get() =
            when (type) {
                INCOME -> zero
                TRANSFER -> fee.num()
                else -> amount.num()
            }

    val earning
        get() = if (type == INCOME) amount.num() else zero

    fun matches(q: String) =
        q.isBlank() || receiptItems.any { it.name.containsTerm(q) } ||
            listOf(title, memo, amount, currency, person).any { it.containsTerm(q) }

    fun fraction(cat: String = ""): BigDecimal =
        when (cat) {
            "" -> cost
            category -> cost - part.num()
            category2 -> part.num()
            else -> zero
        }
}
