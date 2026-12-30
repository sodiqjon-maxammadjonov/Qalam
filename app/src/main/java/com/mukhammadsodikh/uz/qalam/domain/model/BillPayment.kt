package com.mukhammadsodikh.uz.qalam.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun Ledger.paymentAccount(currency: String): Account? {
    if (prefs.mode != "full") return null
    return account(prefs.defaultAccount)?.takeIf { it.currency == currency }
        ?: accounts.singleOrNull { it.currency == currency }
}

internal fun Ledger.paymentDraft(bill: Bill, paidAt: Long = now()): Entry {
    val source = if (bill.account.isEmpty()) paymentAccount(bill.currency) else account(bill.account)
    return Entry(
        title = bill.name,
        amount = bill.amount,
        currency = bill.currency,
        account = source?.takeIf { it.currency == bill.currency }?.id.orEmpty(),
        category = bill.category,
        base = prefs.base,
        rate = if (bill.currency == prefs.base) "" else rate(bill.currency)?.plain().orEmpty(),
        date = paidAt,
    )
}

/** Compare the whole occurrence, including its due date, before posting the expense. */
internal fun Ledger.confirmBill(expected: Bill, expense: Entry): Ledger? {
    if (expected !in bills || expense.type != EXPENSE || !expense.amount.money(expense.currency)) return null
    if (entries.any { it.id == expense.id }) return null
    if (expense.account.isNotBlank() && account(expense.account)?.currency != expense.currency) return null
    return post(expense, expected.id)
}

/** Find the current cycle in constant time without settling unpaid bills. */
internal fun Bill.currentCycle(at: Long): Bill {
    if (date >= at || repeat == "once") return this
    val first = date.local().toLocalDate()
    val target = at.local().toLocalDate()
    val periods = when (repeat) {
        "dailyRepeat" -> ChronoUnit.DAYS.between(first, target)
        "weekly" -> ChronoUnit.WEEKS.between(first, target)
        "monthly" -> ChronoUnit.MONTHS.between(first.withDayOfMonth(1), target.withDayOfMonth(1))
        "yearly" -> (target.year - first.year).toLong()
        else -> return this
    }
    if (periods <= 0) return this
    val candidate = advance(periods) ?: return this
    return if (candidate.date <= at) candidate else advance(periods - 1) ?: this
}

internal fun Bill.inMonth(month: LocalDate): List<Bill> {
    val start = month.withDayOfMonth(1)
    val from = start.millis()
    val until = start.plusMonths(1).millis()
    return generateSequence(currentCycle(from)) { it.next() }
        .takeWhile { it.date < until }
        .filter { it.date >= from }
        .toList()
}
