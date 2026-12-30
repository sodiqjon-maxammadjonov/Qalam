package com.mukhammadsodikh.uz.qalam.integration

import com.mukhammadsodikh.uz.qalam.data.backup.validate
import com.mukhammadsodikh.uz.qalam.data.serialization.json
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.defaultReminder
import com.mukhammadsodikh.uz.qalam.domain.model.initialLanguage
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.noteSpending
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.reminders.DAY_MS
import com.mukhammadsodikh.uz.qalam.domain.reminders.Delivery
import com.mukhammadsodikh.uz.qalam.domain.reminders.HISTORY_SIZE
import com.mukhammadsodikh.uz.qalam.domain.reminders.Reminder
import com.mukhammadsodikh.uz.qalam.domain.reminders.mergeInbox
import com.mukhammadsodikh.uz.qalam.domain.reminders.nextAlert
import com.mukhammadsodikh.uz.qalam.domain.reminders.quietEnd
import com.mukhammadsodikh.uz.qalam.domain.reminders.reminders
import com.mukhammadsodikh.uz.qalam.feature.statistics.statsGroup
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ReminderTest {
    private val date = LocalDate.of(2028, 2, 1)
    private val at = date.atTime(12, 0).millis()
    private val note = Note(title = "Rent", reminder = at)
    private val bill = Bill(name = "Power", date = at - 90_000)
    private val ledger = Ledger(notes = listOf(note), bills = listOf(bill))

    @Test
    fun onlyActiveRemindersUseDisplayedMinute() {
        val suggested = defaultReminder(at + 59_879)
        assertEquals(at + 3_600_000, suggested)
        val data = ledger.copy(
            notes = listOf(note, note.copy(archived = true), note.copy(trash = 1), Note())
        )
        assertEquals(2, data.reminders().size)
        assertEquals(bill.date, nextAlert(data, at - 120_000))
        assertEquals(at, nextAlert(data, at - 1))
        assertEquals(bill.next()!!.date, nextAlert(data, at))
        assertNull(nextAlert(data.copy(bills = listOf(bill.copy(repeat = "once"))), at))
        assertNull(nextAlert(data.copy(prefs = Prefs(notify = false)), at - 120_000))
        assertEquals(at, nextAlert(data.copy(prefs = Prefs(mode = "notebook")), at - 120_000))
    }

    @Test
    fun quietHoursCollectAllDueAtTheBoundaryOnlyOnce() {
        val prefs = Prefs(quiet = true, start = 22, end = 8)
        val first = date.atTime(23, 30).millis()
        val second = date.plusDays(1).atTime(2, 30).millis()
        val end = date.plusDays(1).atTime(8, 0).millis()
        val items = listOf(Reminder("n-a", first), Reminder("b-b", second))
        assertTrue(mergeInbox(emptyList(), items, prefs, end - 1).isEmpty())
        val delivered = mergeInbox(emptyList(), items, prefs, end)
        assertEquals(listOf(second, first), delivered.map { it.item.time })
        assertEquals(delivered, mergeInbox(delivered, items, prefs, end + 1))
        assertEquals(end, quietEnd(first, prefs))
        assertEquals(end, quietEnd(second, prefs))
        assertEquals(end, quietEnd(end, prefs))
    }

    @Test
    fun historyDoesNotContainNoteTextOrDuplicateOnRefresh() {
        val items = ledger.reminders()
        val first = mergeInbox(emptyList(), items, ledger.prefs, at)
        val encoded = json.encodeToString(first)
        assertFalse(encoded.contains(note.title))
        assertFalse(encoded.contains(bill.name))
        val decoded = json.decodeFromString<List<Delivery>>(encoded)
        assertEquals(first, decoded)
        assertEquals(first, mergeInbox(decoded, items, ledger.prefs, at + 99))
        val read = decoded.map { it.copy(read = true) }
        val newer = Reminder(items[0].source, at + 120_000)
        val update = mergeInbox(read, listOf(newer), ledger.prefs, newer.time)
        assertEquals(2, update.size)
        assertFalse(update.first().read)
        assertTrue(update.last().read)
        assertEquals(newer, update.first().item)
        assertTrue(mergeInbox(update, emptyList(), ledger.prefs, newer.time).isEmpty())
    }

    @Test
    fun disabledAndStaleRemindersAreNotReplayed() {
        val items = ledger.reminders()
        assertTrue(mergeInbox(emptyList(), items, Prefs(notify = false), at).isEmpty())
        assertTrue(mergeInbox(emptyList(), items, Prefs(), at + DAY_MS + 1).isEmpty())
        val many = (1..200).map { Reminder("n-$it", at - it) }
        val first = mergeInbox(emptyList(), many, Prefs(), at)
        assertEquals(HISTORY_SIZE, first.size)
        assertEquals(first, mergeInbox(first, many, Prefs(), at + 1))
    }

    @Test
    fun languageDefaultsAndStatModes() {
        assertEquals("system", Prefs().language)
        assertEquals("uz", initialLanguage("uz-Latn-UZ"))
        assertEquals("ru", initialLanguage("ru_RU"))
        assertEquals("en", initialLanguage("xx"))
        assertEquals("byCategory", statsGroup("flow", "byNote"))
        assertEquals("byCurrency", statsGroup("flow", "byCurrency"))
        assertEquals("byNote", statsGroup("income", "byNote"))
        val selected = Ledger(prefs = Prefs(language = "uz")).validate()
        assertEquals("uz", json.decodeFromString<Ledger>(json.encodeToString(selected)).prefs.language)
        Ledger().validate()
    }

    @Test
    fun missingRatesAreVisibleOnTheCard() {
        val n = note.copy(currency = "RUB")
        val entries = listOf(
            Entry(note = n.id, amount = "120", currency = "RUB"),
            Entry(note = n.id, amount = "5", currency = "USD"),
            Entry(note = "other", amount = "14", currency = "USD")
        )
        val book = Ledger(notes = listOf(n), entries = entries)
        assertTrue(book.noteSpending(n).missing)
        assertEquals("120", book.noteSpending(n).total.plain())
        val converted = book.copy(rates = mapOf("USD" to "89", "RUB" to "1")).noteSpending(n)
        assertFalse(converted.missing)
        assertEquals("565", converted.total.plain())
    }
}
