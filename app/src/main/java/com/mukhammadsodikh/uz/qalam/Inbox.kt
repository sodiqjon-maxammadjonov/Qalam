package com.mukhammadsodikh.uz.qalam

import android.app.NotificationManager
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

// References only. Resolve titles through the current ledger so locking a note also hides old alerts.
@Serializable
internal data class Reminder(val source: String, val time: Long) {
    val key get() = "$source@$time"
    val bill get() = source.startsWith("b-")
    val id get() = source.drop(2)
    val kind get() = if (bill) "payment" else "reminder"

    fun title(d: Ledger, t: Words): String {
        if (bill) return d.bills.find { it.id == id }?.name?.ifBlank { null } ?: t(kind)
        val note = d.note(id) ?: return t(kind)
        if (note.locked) return t("lockedNote")
        return note.title.ifBlank { note.body.lineSequence().firstOrNull().orEmpty() }
            .ifBlank { t(kind) }.take(160)
    }
}

@Serializable
internal data class Delivery(val item: Reminder, val received: Long, val read: Boolean = false)

internal fun Ledger.reminders(): List<Reminder> = buildList {
    for (n in notes) if (n.active && n.reminder > 0) add(Reminder("n-" + n.id, n.reminder))
    if (prefs.mode != "notebook")
        for (bill in bills) if (bill.date > 0) add(Reminder("b-" + bill.id, bill.date))
}

internal const val HISTORY_SIZE = 150
internal const val DAY_MS = 86_400_000L
internal const val NOTIFICATION_ID = 40

internal fun mergeInbox(
    previous: List<Delivery>,
    items: List<Reminder>,
    prefs: Prefs,
    at: Long,
    dismissed: Set<String> = emptySet(),
): List<Delivery> {
    val sources = items.mapTo(hashSetOf()) { it.source }
    val kept = previous.filter { it.item.source in sources }
    if (!prefs.notify) return kept
    val known = kept.mapTo(hashSetOf()) { it.item.key }
    // Bound the *candidate* window first. Otherwise older rows evicted at capacity
    // become new unread messages again on the next refresh.
    val incoming = items.filter { quietEnd(it.time, prefs) in (at - DAY_MS)..at }
        .sortedByDescending { it.time }
        .take(HISTORY_SIZE)
        .filterNot { it.key in known || it.key in dismissed }
        .map { Delivery(it, at) }
    return (incoming + kept).sortedByDescending { it.received }.take(HISTORY_SIZE)
}

/** A receiver can arrive while a Compose editor holds an older ledger snapshot. Keep the
 * device's read receipts out of ledger writes and out of exported backups. */
internal class Inbox(private val c: Context) {
    private val storage = c.getSharedPreferences("reminder_inbox", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        runCatching { json.decodeFromString<List<Delivery>>(storage.getString("rows", null) ?: "[]") }
            .getOrDefault(emptyList())
    )
    val rows = state.asStateFlow()
    private val manager get() = c.getSystemService(NotificationManager::class.java)

    private fun save(updated: List<Delivery>) {
        if (updated == state.value) return
        storage.edit().putString("rows", json.encodeToString(updated)).apply()
        state.value = updated
    }

    // A due reminder is eligible for another refresh for a day. Suppress only the
    // deleted occurrence, so rescheduling the same note still delivers a new message.
    @Synchronized
    fun delete(keys: Set<String>) {
        val removed = state.value.filter { it.item.key in keys }
        if (removed.isEmpty()) return
        val updated = state.value.filterNot { it.item.key in keys }
        val dismissed = storage.getStringSet("dismissed", emptySet()).orEmpty() +
            removed.map { it.item.key }
        storage.edit().putStringSet("dismissed", dismissed)
            .putString("rows", json.encodeToString(updated)).apply()
        state.value = updated
        removed.forEach { manager.cancel(it.item.key, NOTIFICATION_ID) }
    }

    @Synchronized
    fun markRead(key: String? = null) {
        save(state.value.map {
            if (!it.read && (key == null || it.item.key == key)) {
                manager.cancel(it.item.key, NOTIFICATION_ID)
                it.copy(read = true)
            } else it
        })
    }

    @Synchronized
    fun refresh(d: Ledger, items: List<Reminder>, at: Long) {
        val prefs = d.prefs
        val wasEnabled = storage.getBoolean("enabled", true)
        val dismissed = storage.getStringSet("dismissed", emptySet()).orEmpty()
        val active = if (dismissed.isEmpty()) dismissed else
            items.mapNotNullTo(hashSetOf()) { it.key.takeIf(dismissed::contains) }
        if (active != dismissed) storage.edit().putStringSet("dismissed", active).apply()
        val updated = mergeInbox(state.value, items, prefs, at, active)
        val wasProtected = storage.getBoolean("private", false)
        val protect = prefs.lock || prefs.secure || prefs.hide
        val locked = d.notes.filter { it.locked }.mapTo(hashSetOf()) { "n-" + it.id }
        val wasLocked = storage.getStringSet("locked", emptySet()).orEmpty()
        val retained = updated.mapTo(hashSetOf()) { it.item.key }
        for (row in state.value) {
            val item = row.item
            if (!row.read && (
                (wasEnabled && !prefs.notify) || item.key !in retained ||
                    (!wasProtected && protect) ||
                    (item.source in locked && item.source !in wasLocked)
            )) manager.cancel(item.key, NOTIFICATION_ID)
        }
        if (wasProtected != protect || wasLocked != locked || wasEnabled != prefs.notify)
            storage.edit().putBoolean("private", protect).putStringSet("locked", locked)
                .putBoolean("enabled", prefs.notify).apply()
        save(updated)
    }
}
