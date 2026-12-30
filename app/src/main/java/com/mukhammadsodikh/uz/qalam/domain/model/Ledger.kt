package com.mukhammadsodikh.uz.qalam.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class Ledger(
    val schema: Int = 1,
    val importedQalam: Boolean = false,
    val ready: Boolean = false,
    val prefs: Prefs = Prefs(),
    val notes: List<Note> = emptyList(),
    val entries: List<Entry> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val custom: List<String> = emptyList(),
    val rates: Map<String, String> = emptyMap(),
    val ratesDate: String = "",
) {
    // Derived indexes belong to this immutable snapshot and are never serialized.
    private val accountsById by lazy { accounts.associateBy { it.id } }
    private val notesById by lazy { notes.associateBy { it.id } }
    private val linked by lazy {
        entries.asSequence().filter { it.note.isNotEmpty() }.groupBy { it.note }
    }
    private val accountChanges by lazy { accountChanges(entries) }

    fun account(key: String) = accountsById[key]

    fun note(key: String) = notesById[key]

    fun linkedEntries(noteId: String): List<Entry> = linked[noteId].orEmpty()

    fun rate(code: String, target: String = prefs.base): BigDecimal? {
        if (code == target) return one
        val a = rates[code]?.num() ?: return null
        val b = rates[target]?.num() ?: return null
        return if (a > zero && b > zero) a.divide(b, 12, RoundingMode.HALF_UP) else null
    }

    fun factor(e: Entry, target: String = prefs.base): BigDecimal? =
        when {
            e.currency == target -> one
            e.base == target && e.rate.valid() -> e.rate.num()
            else -> rate(e.currency, target)
        }

    fun balance(a: Account): BigDecimal = a.opening.num() + (accountChanges[a.id] ?: zero)

    fun totals(): Map<String, BigDecimal> =
        accounts
            .filterNot { it.exclude }
            .groupBy { it.currency }
            .mapValues { (_, items) -> items.sumOf { balance(it) } }

    fun transactions(span: Span) = entries.filter { it.date in span.start until span.end }

    fun spent(b: Budget, today: LocalDate): BigDecimal = budgetUsage(b, today).total

    fun allowance(today: LocalDate): BigDecimal? {
        val b =
            budgets.find {
                it.period == "month" && it.category.isBlank() && it.currency == prefs.base
            } ?: return null
        val month = span("month", today)
        val usage = budgetUsage(b, today)
        if (usage.missing) return null
        var available = b.limit.num() - usage.total
        for (bill in bills) {
            var next: Bill? = bill
            var count = 0
            while (next != null && next.date < month.end) {
                val r = rate(next.currency) ?: return null
                available -= next.amount.num() * r
                if (++count > 3700) return null
                next = next.next()
            }
        }
        return available
            .max(zero)
            .divide(
                (today.lengthOfMonth() - today.dayOfMonth + 1).toBigDecimal(),
                digits(b.currency),
                RoundingMode.DOWN,
            )
    }

    fun post(e: Entry, billId: String = ""): Ledger =
        copy(
            entries = listOf(e) + entries.filterNot { it.id == e.id },
            // Retrying a save or editing the same entry must not skip the next due period.
            bills =
                if (billId.isEmpty() || entries.any { it.id == e.id }) bills
                else bills.mapNotNull { if (it.id == billId) it.next() else it },
            notes =
                if (e.item.isBlank()) notes
                else
                    notes.map { n ->
                        if (n.id != e.note) n
                        else
                            n.copy(
                                tasks =
                                    n.tasks.map {
                                        if (it.id == e.item) it.copy(checked = true) else it
                                    }
                            )
                    },
        )

    fun removeNote(key: String) =
        copy(
            notes = notes.filterNot { it.id == key },
            entries = entries.map { if (it.note == key) it.copy(note = "", item = "") else it },
        )

    fun similar(e: Entry) =
        entries.any {
            it.id != e.id &&
                it.type == e.type &&
                it.amount.num().compareTo(e.amount.num()) == 0 &&
                it.currency == e.currency &&
                it.title.equals(e.title, true) &&
                it.date.local().toLocalDate() == e.date.local().toLocalDate()
        }

    fun attachments() =
        (notes.flatMap { it.files } + entries.mapNotNull { it.receipt }).distinctBy { it.key }
}
