package com.mukhammadsodikh.uz.qalam.domain.reminders

import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.millis

fun nextAlert(data: Ledger, after: Long): Long? =
    if (!data.prefs.notify) null else data.reminders(after, upcoming = true).deadline(data.prefs, after)

internal fun List<Reminder>.deadline(p: Prefs, after: Long): Long? {
    if (!p.notify) return null
    return asSequence()
        .map { quietEnd(it.time, p) }
        .filter { it > after }
        .minOrNull()
}

fun quietEnd(millis: Long, p: Prefs): Long {
    if (!p.quiet || p.start == p.end || millis == 0L) return millis
    val time = millis.local()
    val quiet =
        if (p.start < p.end) time.hour in p.start until p.end
        else time.hour >= p.start || time.hour < p.end
    if (!quiet) return millis
    return time.toLocalDate().plusDays(if (time.hour >= p.end) 1 else 0).atTime(p.end, 0).millis()
}

val sounds = listOf("dawn", "glass", "keys", "paper", "dew", "stars", "maple", "mist", "silent")
