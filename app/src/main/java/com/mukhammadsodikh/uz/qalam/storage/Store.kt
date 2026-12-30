package com.mukhammadsodikh.uz.qalam.storage

import android.content.Context
import android.util.AtomicFile
import com.mukhammadsodikh.uz.qalam.data.migration.mergeQalam
import com.mukhammadsodikh.uz.qalam.data.migration.readQalam
import com.mukhammadsodikh.uz.qalam.data.serialization.json
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.SYSTEM_LANGUAGE
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.reminders.DAY_MS
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit

/** Process-wide owner. All calls are serialized on the application's IO dispatcher. */
internal class Store(
    private val context: Context,
    private val db: SumoriDatabase = SumoriDatabase.open(context),
) {
    private val dao by lazy { db.ledger() }
    private var durable: Snapshot? = null

    @Synchronized
    fun load(): Ledger {
        val current = snapshot().data
        val cleaned = current.withoutExpiredTrash(now() - TimeUnit.DAYS.toMillis(30))
        if (cleaned !== current) save(cleaned)
        collectUnusedMedia(cleaned)
        return cleaned
    }

    // Publish the in-memory baseline only after commit, never from inside the transaction.
    private fun snapshot(): Snapshot {
        durable?.let { return it }
        val state = db.runInTransaction(Callable {
            val header = dao.settings()
            if (header != null) Snapshot.read(dao, header)
            else {
                val source = importExistingData()
                Snapshot.insert(dao, source)
                val restored = Snapshot.read(dao, checkNotNull(dao.settings()))
                check(restored.data == source) { "Imported data does not match the source" }
                restored
            }
        })
        durable = state
        return state
    }

    /** Returns whether the notification schedule or its displayed content may have changed. */
    @Synchronized
    fun save(value: Ledger): Boolean {
        val old = snapshot()
        val previous = old.data
        if (previous === value) return false
        durable = db.runInTransaction(Callable { old.write(dao, value) })
        return previous.notes !== value.notes || previous.bills !== value.bills ||
            previous.prefs != value.prefs
    }

    @Synchronized
    fun forReminders(): Ledger {
        durable?.let { return it.data }
        return db.runInTransaction(Callable {
            dao.settings()?.ledger()?.let { settings ->
                settings.copy(
                    notes = dao.reminderNotes().map { it.value },
                    bills = if (settings.prefs.mode == "notebook") emptyList()
                        else dao.reminderBills().map { it.value },
                )
            }
        }) ?: load()
    }

    // The presence of the settings row is the migration marker. It is committed atomically
    // with all tables. A failed import can be retried without modifying the source files.
    private fun importExistingData(): Ledger {
        val file = File(context.filesDir, "sumori-v1.json")
        val existing = file.exists() || File(file.path + ".bak").exists()
        val current = if (existing)
            json.decodeFromString<Ledger>(AtomicFile(file).readFully().decodeToString())
        else Ledger()
        require(current.schema == 1)
        val marker = context.getSharedPreferences("sumori_upgrades", Context.MODE_PRIVATE)
        if (current.importedQalam || marker.getBoolean("qalam_v1", false)) return current
        val qalam = context.readQalam(SYSTEM_LANGUAGE) ?: return current
        return if (existing) current.mergeQalam(qalam) else qalam
    }

    private fun collectUnusedMedia(data: Ledger) {
        val files = File(context.filesDir, "sumori-media").listFiles() ?: return
        if (files.isEmpty()) return
        val keys = data.attachments().mapTo(hashSetOf()) { it.key }
        val cutoff = now() - DAY_MS
        files.filter { it.name !in keys && it.lastModified() < cutoff }.forEach { it.delete() }
    }
}

internal fun Ledger.withoutExpiredTrash(cutoff: Long): Ledger {
    val expired = notes.asSequence().filter { it.trash in 1..cutoff }.map { it.id }.toHashSet()
    if (expired.isEmpty()) return this
    return copy(
        notes = notes.filterNot { it.id in expired },
        entries = entries.map { if (it.note in expired) it.copy(note = "", item = "") else it },
    )
}
