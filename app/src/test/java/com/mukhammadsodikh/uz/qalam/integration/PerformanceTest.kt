package com.mukhammadsodikh.uz.qalam.integration

import com.mukhammadsodikh.uz.qalam.domain.history.HistoryFilter
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.Span
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.domain.model.cashFlow
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.recentEntries
import com.mukhammadsodikh.uz.qalam.storage.reconcile
import com.mukhammadsodikh.uz.qalam.storage.withoutExpiredTrash
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PerformanceTest {
    @Test
    fun prependingOneRecordDoesNotRewriteFiftyThousandPositions() {
        val records = List(50_000) { it.toString() }
        val positions = LongArray(records.size) { (records.size - it).toLong() }
        val next = reconcile(records, positions, listOf("new") + records,
            { it }, ::Pair, { assertEquals(listOf("new" to 50_001L), it) }, { fail("Unexpected delete") })
        assertArrayEquals(positions, next.copyOfRange(1, next.size))
    }

    @Test
    fun movingDeletingAndEditingItemsPreservesTheirExactOrder() {
        val random = Random(53)
        var previous = emptyList<Pair<String, Int>>()
        var positions = LongArray(0)
        val disk = mutableMapOf<String, Pair<Int, Long>>()
        repeat(75) {
            val current = List(80) { it.toString() to random.nextInt(3) }
                .shuffled(random).take(random.nextInt(81))
            positions = reconcile(previous, positions, current, { it.first },
                { item, position -> item.first to (item.second to position) },
                { rows -> disk.putAll(rows) }, { rows -> rows.forEach { disk.remove(it.first) } })
            val sorted = disk.entries.sortedByDescending { it.value.second }
            assertEquals(current, sorted.map { it.key to it.value.first })
            assertEquals(current.size, positions.distinct().size)
            previous = current
        }
    }

    @Test
    fun recentEntriesKeepStableOrderWhenDatesAreEqual() {
        val entries = List(700) { Entry(id = it.toString(), date = (it % 9).toLong()) }
        for (size in listOf(0, 1, 2, 3, 5, 37, 700)) {
            val values = entries.take(size)
            assertEquals(values.sortedByDescending { it.date }.take(3), values.recentEntries())
        }
    }

    @Test
    fun cashFlowAccountsForTransferFeesAndMissingRatesWithinThePeriod() {
        val book = Ledger(prefs = Prefs(base = "RUB"), entries = listOf(
            Entry(type = INCOME, amount = "110", currency = "RUB", date = 10),
            Entry(amount = "12", currency = "EUR", base = "RUB", rate = "94.50", date = 13),
            Entry(type = TRANSFER, amount = "850", fee = "7", currency = "RUB", date = 14),
            Entry(amount = "50", currency = "USD", date = 15),
        ))
        val result = book.cashFlow(Span(10, 15))
        assertEquals(0, result.income.compareTo("110".num()))
        assertEquals(0, result.expenses.compareTo("1141".num()))
        assertFalse(result.missing)
        assertTrue(book.cashFlow(Span(10, 16)).missing)
    }

    @Test
    fun searchRespectsNotePrivacyLocaleAndNumericOrder() = runBlocking {
        val visible = Note(title = "Yo‘l")
        val small = Entry(amount = "9", category = "transport", date = 12)
        val large = Entry(amount = "150", title = "Yo‘l haqi", date = 15)
        val book = Ledger(notes = listOf(visible, Note(title = "Yo‘l", locked = true),
            Note(title = "Yo‘l", trash = 8)), entries = listOf(small, large, large.copy(date = 20)))
        val filter = HistoryFilter(true, "all", "all", "all", Span(10, 20), "larger")
        val found = filter.find(book, " YO'L ", mapOf("transport" to "Yo‘l"))
        assertEquals(listOf(visible), found.notes)
        assertEquals(listOf(large, small), found.entries)
    }

    @Test
    fun expiredTrashUnlinksExpensesAndPreservesCurrentNotes() {
        val expired = Note(trash = 40)
        val recent = Note(trash = 41)
        val live = Note()
        val expense = Entry(note = expired.id, item = "bread", amount = "20")
        val linked = Entry(note = live.id)
        val book = Ledger(notes = listOf(expired, recent, live), entries = listOf(expense, linked))
        val cleaned = book.withoutExpiredTrash(40)
        assertEquals(listOf(recent, live), cleaned.notes)
        assertEquals(listOf(expense.copy(note = "", item = ""), linked), cleaned.entries)
        assertSame(cleaned, cleaned.withoutExpiredTrash(40))
    }
}
