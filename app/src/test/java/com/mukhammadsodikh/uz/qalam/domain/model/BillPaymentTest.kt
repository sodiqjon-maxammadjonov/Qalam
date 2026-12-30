package com.mukhammadsodikh.uz.qalam.domain.model

import com.mukhammadsodikh.uz.qalam.domain.reminders.nextAlert
import com.mukhammadsodikh.uz.qalam.domain.reminders.reminders
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class BillPaymentTest {
    private val due = LocalDate.of(2028, 1, 31).atTime(10, 15).millis()
    private val wallet = Account(name = "Card", opening = "125", currency = "USD")
    private val bill = Bill(name = "Internet", date = due, amount = "25", currency = "USD")
    private val data = Ledger(
        prefs = Prefs(base = "USD", defaultAccount = wallet.id, notify = true),
        accounts = listOf(wallet), bills = listOf(bill),
    )

    @Test
    fun confirmationDebitsOneAccountAndAdvancesOneOccurrence() {
        val expense = data.paymentDraft(bill, due)
        assertEquals(wallet.id, expense.account)
        assertEquals("125", data.balance(wallet).plain())
        val paid = requireNotNull(data.confirmBill(bill, expense))
        assertEquals("100", paid.balance(wallet).plain())
        assertEquals(EXPENSE, paid.entries.single().type)
        assertEquals(bill.category, paid.entries.single().category)
        val next = LocalDate.of(2028, 2, 29).atTime(10, 15).millis()
        assertEquals(next, nextAlert(paid, due))
        assertEquals(31, paid.bills.single().next()!!.date.local().dayOfMonth)
        assertNull(paid.confirmBill(bill, data.paymentDraft(bill, due)))
        assertNull(paid.confirmBill(paid.bills.single(), expense))
        assertNull(data.confirmBill(bill.copy(amount = "27"), expense))
    }

    @Test
    fun onceEndsAndWeeklyKeepsTheTime() {
        for (repeat in listOf("once", "weekly", "dailyRepeat", "yearly")) {
            val current = bill.copy(repeat = repeat)
            val book = data.copy(bills = listOf(current))
            val paid = requireNotNull(book.confirmBill(current, book.paymentDraft(current, due)))
            val expected = when (repeat) {
                "weekly" -> due.local().plusWeeks(1)
                "dailyRepeat" -> due.local().plusDays(1)
                "yearly" -> due.local().plusYears(1)
                else -> null
            }
            assertEquals(expected?.millis(), nextAlert(paid, due))
            assertEquals(if (repeat == "once") 0 else 1, paid.bills.size)
        }
    }

    @Test
    fun avoidsAmbiguousAccountsAndInvalidDebits() {
        val other = Account(currency = "USD")
        val book = data.copy(prefs = Prefs(), accounts = listOf(wallet, other))
        assertEquals("", book.paymentDraft(bill).account)
        assertEquals(wallet.id, book.paymentDraft(bill.copy(account = wallet.id)).account)
        val entry = data.paymentDraft(bill)
        assertNull(data.confirmBill(bill, entry.copy(account = "absent")))
        assertNull(data.confirmBill(bill, entry.copy(currency = "EUR")))
        assertNull(data.confirmBill(bill, entry.copy(type = INCOME)))
        assertNull(data.confirmBill(bill, entry.copy(amount = "-1")))
        assertNull(data.copy(bills = emptyList()).confirmBill(bill, entry))
    }

    @Test
    fun unpaidSubscriptionKeepsRemindingWithoutDebiting() {
        val march = LocalDate.of(2028, 3, 31).atTime(10, 15).millis()
        assertEquals(march, nextAlert(data, march - 1))
        assertEquals(march, data.reminders(march).single().time)
        assertEquals(LocalDate.of(2028, 4, 30).atTime(10, 15).millis(), nextAlert(data, march))
        assertEquals(due, data.bills.single().date)
        assertTrue(data.entries.isEmpty())
        val quiet = data.copy(prefs = data.prefs.copy(quiet = true, start = 10, end = 12))
        assertEquals(march.local().withHour(12).withMinute(0).millis(), nextAlert(quiet, march))
    }

    @Test
    fun calendarProjectsMonthEndsAndWeeklyDatesWithoutPosting() {
        val feb = LocalDate.of(2028, 2, 1)
        assertEquals(29, bill.inMonth(feb).single().date.local().dayOfMonth)
        assertEquals(31, bill.inMonth(feb.plusMonths(1)).single().date.local().dayOfMonth)
        assertTrue(bill.inMonth(feb.minusMonths(2)).isEmpty())
        assertTrue(bill.copy(repeat = "once").inMonth(feb).isEmpty())
        assertTrue(bill.copy(repeat = "yearly").inMonth(feb).isEmpty())
        assertEquals(29, bill.copy(repeat = "dailyRepeat").inMonth(feb).size)
        assertEquals(listOf(7, 14, 21, 28), bill.copy(repeat = "weekly").inMonth(feb)
            .map { it.date.local().dayOfMonth })
        assertTrue(data.entries.isEmpty())
    }
}
