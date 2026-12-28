package com.mukhammadsodikh.uz.qalam

import android.app.*
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.launch

fun nextAlert(data: Ledger, after: Long): Long? {
    if (!data.prefs.notify) return null
    return (data.notes.filter { it.active }.map { it.reminder } + data.bills.map { it.date })
        .map { quietEnd(it, data.prefs) }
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

fun soundUri(c: Context, k: String) =
    android.net.Uri.parse("android.resource://${c.packageName}/raw/tone_${k}")

fun notificationChannel(c: Context, t: Words, key: String): String {
    val tone = key.takeIf { it in sounds } ?: "dawn"
    val channel =
        NotificationChannel(
            "sumori.reminders.$tone",
            t("reminders") + " · " + t(tone),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
    val attr =
        android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    channel.setSound(if (tone == "silent") null else soundUri(c, tone), attr)
    c.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    return channel.id
}

private const val ALERT = "sumori.reminder"

fun schedule(c: Context, d: Ledger) {
    val alarm = c.getSystemService(AlarmManager::class.java)
    val next = nextAlert(d, now())
    val intent = Intent(c, AlarmReceiver::class.java).setAction(ALERT).putExtra("at", next ?: 0L)
    val pending =
        PendingIntent.getBroadcast(
            c,
            10,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    if (next == null) alarm.cancel(pending)
    else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
}

fun shortcut(c: Context, action: String, n: Int): PendingIntent =
    PendingIntent.getActivity(
        c,
        n,
        Intent(c, MainActivity::class.java)
            .putExtra("open", action)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val token = goAsync()
        val app = c.applicationContext as SumoriApp
        app.io.launch {
            try {
                val d = app.store.load()
                val word = Words(c, d.prefs.language)
                if (i.action == ALERT && d.prefs.notify) {
                    val nm = c.getSystemService(NotificationManager::class.java)
                    val channel = notificationChannel(c, word, d.prefs.tone)
                    val time = i.getLongExtra("at", now())
                    val items =
                        d.notes
                            .filter {
                                it.active &&
                                    it.reminder != 0L &&
                                    quietEnd(it.reminder, d.prefs) in time..now()
                            }
                            .map {
                                it.id to
                                    if (it.locked || d.prefs.lock) word("reminder")
                                    else it.title.ifBlank { word("note") }
                            } +
                            d.bills
                                .filter { quietEnd(it.date, d.prefs) in time..now() }
                                .map {
                                    it.id to
                                        if (d.prefs.lock) word("payment")
                                        else word("morning") + " · " + it.name
                                }
                    for ((id, title) in items.take(12)) {
                        val notification =
                            NotificationCompat.Builder(c, channel)
                                .setSmallIcon(R.drawable.ic_bell)
                                .setContentTitle("Sumori")
                                .setContentText(title)
                                .setAutoCancel(true)
                                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                                .setContentIntent(shortcut(c, "alerts", 40))
                                .build()
                        if (nm.areNotificationsEnabled()) nm.notify(id.hashCode(), notification)
                    }
                }
                schedule(c, d)
            } finally {
                token.finish()
            }
        }
    }
}

class QuickWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val v = RemoteViews(c.packageName, R.layout.widget)
        listOf(R.id.action0, R.id.action1, R.id.action2, R.id.action3).forEachIndexed { index, id ->
            v.setOnClickPendingIntent(
                id,
                shortcut(c, listOf("today", "write", "entry", "quick")[index], index),
            )
            v.setContentDescription(id, listOf("Sumori", "Note", "Expense", "Quick entry")[index])
        }
        manager.updateAppWidget(ids, v)
    }
}
