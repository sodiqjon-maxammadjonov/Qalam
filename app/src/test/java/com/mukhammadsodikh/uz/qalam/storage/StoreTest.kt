package com.mukhammadsodikh.uz.qalam.storage

import android.app.Application
import android.content.Context
import com.mukhammadsodikh.uz.qalam.data.serialization.json
import com.mukhammadsodikh.uz.qalam.domain.model.Account
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.Budget
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Goal
import com.mukhammadsodikh.uz.qalam.domain.model.Item
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.ReceiptLine
import com.mukhammadsodikh.uz.qalam.domain.model.id
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.reminders.reminders
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class StoreTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val source get() = File(context.filesDir, "sumori-v1.json")

    private fun <T> open(action: (Store, SumoriDatabase) -> T): T {
        val db = SumoriDatabase.open(context)
        return try { action(Store(context, db), db) } finally { db.close() }
    }

    private fun sample(): Ledger {
        val attachment = Attachment(id(), "Yo‘l.jpg", "image/jpeg")
        val item = Item(text = "Non", checked = true, price = "4000")
        val account = Account(name = "Naqd", currency = "UZS")
        val note = Note(title = "Yo‘l", files = listOf(attachment), tasks = listOf(item),
            reminder = now() + 60_000, locked = true, currency = "UZS")
        val tx = Entry(title = "Non", amount = "4000.00", currency = "UZS", account = account.id,
            note = note.id, item = item.id, receipt = attachment,
            receiptItems = listOf(ReceiptLine("Non", "4000")))
        return Ledger(
            ready = true, prefs = Prefs(base = "UZS", language = "uz", hidden = setOf("recent"),
                categoryIcons = mapOf("Оила" to "house")),
            accounts = listOf(account), entries = listOf(tx, Entry(amount = "0.01")),
            notes = listOf(note, Note(title = "No alarm"), Note(archived = true, reminder = now())),
            budgets = listOf(Budget(limit = "7000")), goals = listOf(Goal(amount = "250.70")),
            bills = listOf(Bill(amount = "125", date = now() + 3_600_000)),
            custom = listOf("Оила"), rates = mapOf("EUR" to "1", "UZS" to "0.0000734"),
            ratesDate = "2026-11-01",
        )
    }

    @Test
    fun migrationRoundTripsAllFieldsOnlyOnceAndKeepsSource() = runBlocking(Dispatchers.IO) {
        val original = sample()
        val raw = json.encodeToString(original)
        source.writeText(raw)
        val edited = original.copy(entries = original.entries.reversed(),
            notes = original.notes.take(1), goals = emptyList(), prefs = original.prefs.copy(scale = 1.1f))
        open { store, _ ->
            assertEquals(original, store.load())
            store.save(edited)
        }
        assertEquals(raw, source.readText())
        open { store, _ ->
            val alerts = store.forReminders()
            assertTrue(alerts.entries.isEmpty())
            assertEquals(edited.reminders(), alerts.reminders())
            assertEquals(edited, store.load())
        }
    }

    @Test
    fun mergesQalamWithSumoriAndDoesNotResurrectDeletedNotes() = runBlocking(Dispatchers.IO) {
        val old = File(context.filesDir, "qalam_data.json")
        old.writeText("""{"notes":[{"id":7,"title":"Qalam","updated":3}],"expenses":[]}""")
        File(source.path + ".bak").writeText(json.encodeToString(Ledger(notes = listOf(Note(title = "New")))))
        open { store, _ ->
            val merged = store.load()
            assertEquals(listOf("New", "Qalam"), merged.notes.map { it.title })
            assertTrue(merged.importedQalam)
            store.save(merged.copy(notes = emptyList()))
            Unit
        }
        open { store, _ -> assertTrue(store.load().notes.isEmpty()) }
    }

    @Test
    fun badImportsLeaveNoPartialRowsAndCanBeRetried() = runBlocking(Dispatchers.IO) {
        val book = sample()
        source.writeText("{broken")
        open { store, db ->
            assertThrows(IllegalArgumentException::class.java) { store.load() }
            assertNull(db.ledger().settings())
            source.writeText(json.encodeToString(book.copy(accounts = book.accounts + book.accounts)))
            assertThrows(IllegalArgumentException::class.java) { store.load() }
            assertNull(db.ledger().settings())
            assertTrue(db.ledger().notes().isEmpty())
            assertTrue(db.ledger().entries().isEmpty())
            source.writeText(json.encodeToString(book))
            assertEquals(book, store.load())
        }
    }

    @Test
    fun onlyChangedRowsAreWrittenAndFailedSavesDoNotAdvanceBaseline() = runBlocking(Dispatchers.IO) {
        val book = sample()
        val expense = Entry(amount = "12.30")
        val next = book.post(expense)
        open { store, db ->
            store.load()
            store.save(book)
            val sql = db.openHelper.writableDatabase
            sql.execSQL("CREATE TRIGGER keep_entries BEFORE UPDATE ON entries BEGIN SELECT RAISE(ABORT, 'unexpected rewrite'); END")
            sql.execSQL("CREATE TRIGGER keep_notes BEFORE UPDATE ON notes BEGIN SELECT RAISE(ABORT, 'unexpected rewrite'); END")
            assertFalse(store.save(next))
            assertEquals(3, db.ledger().entries().size)
            val changed = next.copy(prefs = next.prefs.copy(language = "ru"),
                notes = next.notes.map { it.copy(title = "Changed") })
            assertThrows(RuntimeException::class.java) { store.save(changed) }
            assertEquals(next, store.load())
            assertEquals("uz", db.ledger().settings()!!.prefs.language)
            sql.execSQL("DROP TRIGGER keep_notes")
            store.save(changed)
            assertEquals(changed, store.load())
        }
        open { store, _ ->
            val loaded = store.load()
            assertEquals("ru", loaded.prefs.language)
            assertEquals(next.entries, loaded.entries)
            assertTrue(loaded.notes.all { it.title == "Changed" })
        }
    }
}
