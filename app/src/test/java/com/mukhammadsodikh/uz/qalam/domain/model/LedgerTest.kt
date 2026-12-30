package com.mukhammadsodikh.uz.qalam.domain.model

import com.mukhammadsodikh.uz.qalam.data.backup.exportCsv
import com.mukhammadsodikh.uz.qalam.data.backup.parseCsv
import com.mukhammadsodikh.uz.qalam.data.backup.seal
import com.mukhammadsodikh.uz.qalam.data.backup.unseal
import com.mukhammadsodikh.uz.qalam.domain.quickentry.calculate
import com.mukhammadsodikh.uz.qalam.domain.quickentry.parseQuick
import com.mukhammadsodikh.uz.qalam.domain.reminders.quietEnd
import java.io.ByteArrayOutputStream
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class LedgerTest {
    private val first = LocalDate.of(2028, 1, 31)
    private val time = first.atTime(9, 15).millis()
    private val base = Account(name = "Cash", opening = "125.55")
    private val usd = Account(name = "Dollar", currency = "USD")
    private val tx = Entry(title = "Tea", date = time, amount = "2.10", account = base.id)
    private val book = Ledger(ready = true, accounts = listOf(base, usd))

    @Test
    fun transferUsesOriginalAndTargetAmounts() {
        val e =
            Entry(
                type = TRANSFER,
                amount = "10",
                received = "11.17",
                account = base.id,
                to = usd.id,
                fee = "0.35",
            )
        val d = book.post(e)
        assertEquals("115.2", d.balance(base).plain())
        assertEquals("11.17", d.balance(usd).plain())
        assertEquals("0.35", d.entries.single().cost.plain())
        assertEquals(zero, e.earning)
    }

    @Test
    fun repeatSaveIsIdempotent() {
        val updated = book.post(tx).post(tx.copy(amount = "2.11"))
        assertEquals(1, updated.entries.size)
        assertEquals("123.44", updated.balance(base).plain())
        assertTrue(book.post(tx).similar(tx.copy(id = id(), amount = "2.1")))
    }

    @Test
    fun monthlyAndLeapYearAnchors() {
        val next = Bill(date = time).next()!!
        assertEquals(29, next.date.local().dayOfMonth)
        assertEquals(31, next.next()!!.date.local().dayOfMonth)
        val leap = Bill(date = next.date, repeat = "yearly")
        assertEquals(28, leap.next()!!.date.local().dayOfMonth)
        assertEquals(
            29,
            generateSequence(leap) { it.next() }.drop(4).first().date.local().dayOfMonth,
        )
        assertNull(Bill(repeat = "once").next())
    }

    @Test
    fun onePaymentOnlyMovesOneBill() {
        val bill = Bill(amount = "2.10", date = time)
        val b = book.copy(bills = listOf(bill)).post(tx, bill.id)
        assertEquals(2, b.bills.single().date.local().monthValue)
        assertEquals(b, b.post(tx, bill.id))
        assertEquals(b.bills, b.post(tx.copy(amount = "2.11"), bill.id).bills)
        assertEquals(3, b.post(tx.copy(id = id()), bill.id).bills.single().date.local().monthValue)
        assertEquals(1, b.entries.size)
    }

    @Test
    fun currenciesAreNeverImplicitlyAdded() {
        val foreign = tx.copy(currency = "USD", amount = "9", account = usd.id)
        assertNull(book.factor(foreign))
        val current = book.copy(rates = mapOf("EUR" to "1", "USD" to "0.91"))
        assertEquals("0.91", current.factor(foreign)!!.plain())
        assertEquals("0.8", current.factor(foreign.copy(rate = "0.8"))!!.plain())
        assertEquals(one, current.factor(foreign, "USD"))
    }

    @Test
    fun allowanceIncludesTodayAndUpcomingRepeats() {
        val b =
            book
                .copy(
                    budgets = listOf(Budget(limit = "52.10")),
                    bills = listOf(Bill(amount = "20", date = time)),
                )
                .post(tx)
        assertEquals("30.00", b.allowance(first).toString())
        assertEquals("0.96", b.allowance(first.withDayOfMonth(1)).toString())
        assertNull(b.post(tx.copy(currency = "GBP")).allowance(first))
        assertEquals(
            "0",
            b.copy(bills = listOf(Bill(amount = "60", date = time))).allowance(first)!!.plain(),
        )
    }

    @Test
    fun rangeIsHalfOpen() {
        val b = book.post(tx).post(tx.copy(id = id(), date = first.plusDays(1).millis()))
        assertEquals(1, b.transactions(span("month", first)).size)
        assertEquals(7, span("week", first).days.toInt())
        assertEquals(29, span("month", first.plusMonths(1)).days.toInt())
    }

    @Test
    fun paidChecklistKeepsExpenseAfterRemovingNote() {
        val i = Item(price = "12")
        val n = Note(tasks = listOf(i))
        val b = book.copy(notes = listOf(n)).post(tx.copy(note = n.id, item = i.id))
        assertTrue(b.notes.single().tasks.first().checked)
        val result = b.removeNote(n.id)
        assertEquals("", result.entries.single().note)
        assertEquals("123.45", result.balance(base).plain())
    }

    @Test
    fun splitDoesNotDuplicateAmount() {
        val e = tx.copy(category = "food", category2 = "transport", part = "0.35")
        assertEquals("1.75", e.fraction("food").plain())
        assertEquals("0.35", e.fraction("transport").plain())
        assertEquals("2.1", e.fraction().plain())
    }

    @Test
    fun calculationAndMinorUnits() {
        assertEquals("12.5", calculate("10+5×2÷4")?.plain())
        assertNull(calculate("1/0"))
        assertNull(calculate("10+"))
        assertTrue("2,01".money("USD"))
        assertFalse("2.01".money("JPY"))
        assertTrue("2.001".money("KWD"))
        assertFalse("1e10".valid())
        assertFalse("-23".money("EUR"))
    }

    @Test
    fun quickMixedLine() {
        val p =
            parseQuick(
                "Такси 12,50 €, обед 18 €, завтра в 9 забрать ключи",
                "USD",
                first.atStartOfDay(),
            )
        assertEquals(2, p.entries.size)
        assertEquals("12.5", p.entries.first().amount)
        assertEquals("EUR", p.entries.last().currency)
        assertEquals("food", p.entries.last().category)
        assertEquals(first.plusDays(1).atTime(9, 0), p.notes.single().reminder.local())
        assertEquals("USD", parseQuick("Coffee $3.50", "EUR").entries.single().currency)
    }

    @Test
    fun encryptedContainerDetectsTampering() {
        val bytes = seal("test passphrase", "note".toByteArray())
        assertEquals("note", unseal("test passphrase", bytes).decodeToString())
        assertTrue(runCatching { unseal("wrong pass", bytes) }.isFailure)
        bytes[bytes.lastIndex] = 1.toByte().let { (it.toInt() xor bytes.last().toInt()).toByte() }
        assertTrue(runCatching { unseal("test passphrase", bytes) }.isFailure)
    }

    @Test
    fun csvEscapesQuotedMultilineAndDeduplicates() {
        val record = tx.copy(title = "=A1,\"abc\"", memo = "first\nsecond")
        val out = ByteArrayOutputStream()
        exportCsv(book.post(record), out)
        val text = out.toString("UTF-8")
        val d = parseCsv(text, book)
        assertEquals(record.title, d.entries.single().title)
        assertEquals(record.memo, d.entries.single().memo)
        assertEquals(1, parseCsv(text, d).entries.size)
    }

    @Test
    fun quietHoursIncludeMidnight() {
        val p = Prefs(quiet = true, start = 22, end = 8)
        val next = first.plusDays(1).atTime(8, 0)
        assertEquals(next, quietEnd(first.atTime(23, 5).millis(), p).local())
        assertEquals(next, quietEnd(first.plusDays(1).atTime(3, 5).millis(), p).local())
        assertEquals(time, quietEnd(time, p))
    }
}
