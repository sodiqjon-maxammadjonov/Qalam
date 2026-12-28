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

fun Context.hasExactAccess(): Boolean =
    android.os.Build.VERSION.SDK_INT < 31 ||
        getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private data class Due(
    val key: String,
    val time: Long,
    val privateTitle: String,
    val title: String,
)

private fun deliver(c: Context, d: Ledger, at: Long) {
    val nm = c.getSystemService(NotificationManager::class.java)
    if (!nm.areNotificationsEnabled()) return
    val p = d.prefs
    val sent = c.getSharedPreferences("sent_alerts", Context.MODE_PRIVATE)
    val items =
        d.notes
            .filter { it.active && it.reminder > 0 }
            .map { Due("n-" + it.id, it.reminder, "reminder", if (it.locked) "" else it.title) } +
            d.bills.map { Due("b-" + it.id, it.date, "payment", it.name) }
    val current = items.mapTo(hashSetOf()) { it.key }
    val edit = sent.edit()
    sent.all.keys.filterNot { it in current }.forEach { edit.remove(it) }
    val due =
        items.filter {
            quietEnd(it.time, p) in (at - 86400000L)..at && sent.getLong(it.key, 0L) != it.time
        }
    if (due.isNotEmpty()) {
        val t = Words(c, p.language)
        val channel = notificationChannel(c, t, p.tone)
        if (nm.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE) {
            for (item in due) {
                val title = if (p.lock || item.title.isBlank()) t(item.privateTitle) else item.title
                val notification =
                    NotificationCompat.Builder(c, channel)
                        .setSmallIcon(R.drawable.ic_bell)
                        .setContentTitle("Sumori")
                        .setContentText(title)
                        .setAutoCancel(true)
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setContentIntent(shortcut(c, "alerts", 40))
                        .build()
                try {
                    nm.notify(item.key, 40, notification)
                    edit.putLong(item.key, item.time)
                } catch (_: SecurityException) {
                    break
                }
            }
        }
    }
    edit.commit()
}

@Synchronized
fun schedule(c: Context, d: Ledger) {
    val alarm = c.getSystemService(AlarmManager::class.java)
    val at = now()
    val next = nextAlert(d, at)
    val pending =
        PendingIntent.getBroadcast(
            c,
            10,
            Intent(c, AlarmReceiver::class.java).setAction(ALERT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    if (next == null) alarm.cancel(pending)
    else
        try {
            if (c.hasExactAccess())
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
            else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        } catch (_: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        }
    if (d.prefs.notify) deliver(c, d, at)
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
                app.refreshAlerts()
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
