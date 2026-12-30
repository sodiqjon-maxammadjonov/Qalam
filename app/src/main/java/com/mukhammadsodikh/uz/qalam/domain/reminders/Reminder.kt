package com.mukhammadsodikh.uz.qalam.domain.reminders

import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.currentCycle
import kotlinx.serialization.Serializable

// References only. Resolve titles through the current ledger so locking a note also hides old alerts.
@Serializable
internal data class Reminder(val source: String, val time: Long) {
    val key get() = "$source@$time"
    val bill get() = source.startsWith("b-")
    val id get() = source.drop(2)
    val kind get() = if (bill) "payment" else "reminder"
}

@Serializable
internal data class Delivery(val item: Reminder, val received: Long, val read: Boolean = false)

internal fun Ledger.reminders(at: Long? = null, upcoming: Boolean = false): List<Reminder> = buildList {
    for (n in notes) if (n.active && n.reminder > 0) add(Reminder("n-" + n.id, n.reminder))
    if (prefs.mode == "notebook") return@buildList
    for (bill in bills) {
        if (bill.date <= 0) continue
        val cycle = if (at == null) bill else bill.currentCycle(at)
        val due = if (upcoming && at != null && quietEnd(cycle.date, prefs) <= at)
            cycle.next() ?: continue
        else cycle
        add(Reminder("b-" + bill.id, due.date))
    }
}

internal const val HISTORY_SIZE = 150
internal const val DAY_MS = 86_400_000L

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
