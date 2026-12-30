package com.mukhammadsodikh.uz.qalam.platform.notifications

import android.app.NotificationManager
import android.content.Context
import com.mukhammadsodikh.uz.qalam.data.serialization.json
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.reminders.Delivery
import com.mukhammadsodikh.uz.qalam.domain.reminders.HISTORY_SIZE
import com.mukhammadsodikh.uz.qalam.domain.reminders.Reminder
import com.mukhammadsodikh.uz.qalam.domain.reminders.mergeInbox
import com.mukhammadsodikh.uz.qalam.domain.repository.ReminderInbox
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal const val NOTIFICATION_ID = 40

/** A receiver can arrive while a Compose editor holds an older ledger snapshot. Keep the
 * device's read receipts out of ledger writes and out of exported backups. */
internal class Inbox(private val c: Context) : ReminderInbox {
    private val storage = c.getSharedPreferences("reminder_inbox", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        runCatching { json.decodeFromString<List<Delivery>>(storage.getString("rows", null) ?: "[]") }
            .getOrDefault(emptyList())
    )
    override val rows = state.asStateFlow()
    private val manager get() = c.getSystemService(NotificationManager::class.java)

    private fun save(updated: List<Delivery>) {
        if (updated == state.value) return
        storage.edit().putString("rows", json.encodeToString(updated)).apply()
        state.value = updated
    }

    // A due reminder is eligible for another refresh for a day. Suppress only the
    // deleted occurrence, so rescheduling the same note still delivers a new message.
    @Synchronized
    override fun delete(keys: Set<String>): List<Delivery> {
        val removed = state.value.filter { it.item.key in keys }
        if (removed.isEmpty()) return emptyList()
        val updated = state.value.filterNot { it.item.key in keys }
        val dismissed = storage.getStringSet("dismissed", emptySet()).orEmpty() +
            removed.map { it.item.key }
        storage.edit().putStringSet("dismissed", dismissed)
            .putString("rows", json.encodeToString(updated)).apply()
        state.value = updated
        removed.forEach { manager.cancel(it.item.key, NOTIFICATION_ID) }
        return removed
    }

    @Synchronized
    override fun restore(removed: List<Delivery>) {
        if (removed.isEmpty()) return
        val keys = removed.mapTo(hashSetOf()) { it.item.key }
        val dismissed = storage.getStringSet("dismissed", emptySet()).orEmpty() - keys
        // Keep new deliveries and changes to other messages made while the bar was visible.
        val updated = (state.value + removed).distinctBy { it.item.key }
            .sortedWith(compareByDescending<Delivery> { it.received }.thenByDescending { it.item.time })
            .take(HISTORY_SIZE)
        storage.edit().putStringSet("dismissed", dismissed)
            .putString("rows", json.encodeToString(updated)).apply()
        state.value = updated
    }

    @Synchronized
    override fun markRead(key: String?) {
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
