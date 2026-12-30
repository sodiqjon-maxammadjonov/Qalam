package com.mukhammadsodikh.uz.qalam.domain.model

import java.math.BigDecimal
import java.time.LocalDate

internal fun accountChanges(entries: List<Entry>): Map<String, BigDecimal> {
    val result = mutableMapOf<String, BigDecimal>()
    fun add(key: String, delta: BigDecimal) {
        result[key] = (result[key] ?: zero) + delta
    }
    for (entry in entries) {
        if (entry.account.isNotEmpty()) {
            val delta = if (entry.type == INCOME) entry.amount.num()
                else -(entry.amount.num() + entry.fee.num())
            add(entry.account, delta)
        }
        if (entry.to.isNotEmpty() && entry.to != entry.account) add(entry.to, entry.received.num())
    }
    return result
}

internal data class Spending(val total: BigDecimal, val missing: Boolean)

internal fun Ledger.noteSpending(note: Note): Spending =
    spending(linkedEntries(note.id), note.currency) { it.cost }

internal fun Ledger.budgetUsage(b: Budget, today: LocalDate): Spending {
    val period = span(b.period, today, prefs.sunday)
    return spending(entries, b.currency) { e ->
        if (e.date in period.start until period.end) e.fraction(b.category) else zero
    }
}

private inline fun Ledger.spending(
    source: List<Entry>,
    currency: String,
    amount: (Entry) -> BigDecimal,
): Spending {
    var total = zero
    var missing = false
    for (entry in source) {
        val value = amount(entry)
        if (value.signum() == 0) continue
        val rate = factor(entry, currency)
        if (rate == null) missing = true else total += value * rate
    }
    return Spending(total, missing)
}

internal data class CashFlow(val income: BigDecimal, val expenses: BigDecimal, val missing: Boolean)

internal fun Ledger.cashFlow(period: Span): CashFlow {
    var income = zero
    var expenses = zero
    var missing = false
    for (entry in entries) {
        if (entry.date !in period.start until period.end) continue
        val rate = factor(entry)
        if (rate == null) missing = true
        else if (entry.type == INCOME) income += entry.earning * rate
        else expenses += entry.cost * rate
    }
    return CashFlow(income, expenses, missing)
}

// A bounded, stable top-three selection. Equal dates retain their original order.
internal fun List<Entry>.recentEntries(): List<Entry> {
    val result = ArrayList<Entry>(4)
    for (entry in this) {
        if (result.size == 3 && entry.date <= result.last().date) continue
        var slot = result.size
        while (slot > 0 && result[slot - 1].date < entry.date) slot--
        result.add(slot, entry)
        if (result.size > 3) result.removeAt(3)
    }
    return result
}
