package com.mukhammadsodikh.uz.qalam.platform.notifications

import android.app.*
import android.content.*
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.toBitmap
import com.mukhammadsodikh.uz.qalam.AlarmReceiver
import com.mukhammadsodikh.uz.qalam.MainActivity
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.SumoriApp
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.core.i18n.formatAmount
import com.mukhammadsodikh.uz.qalam.core.i18n.title
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.valid
import com.mukhammadsodikh.uz.qalam.domain.reminders.DAY_MS
import com.mukhammadsodikh.uz.qalam.domain.reminders.Reminder
import com.mukhammadsodikh.uz.qalam.domain.reminders.deadline
import com.mukhammadsodikh.uz.qalam.domain.reminders.quietEnd
import com.mukhammadsodikh.uz.qalam.domain.reminders.reminders
import com.mukhammadsodikh.uz.qalam.domain.reminders.sounds

fun soundUri(c: Context, k: String) =
    android.net.Uri.parse("android.resource://${c.packageName}/raw/tone_${k}")

fun notificationChannel(c: Context, t: Words, key: String): String {
    val tone = key.takeIf { it in sounds } ?: "dawn"
    val importance = if (tone == "silent") NotificationManager.IMPORTANCE_LOW
        else NotificationManager.IMPORTANCE_HIGH
    val channel =
        NotificationChannel(
            "sumori.reminders.$tone",
            t("reminders") + " · " + t(tone),
            importance,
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

private fun notificationIntent(c: Context, item: Reminder): PendingIntent =
    PendingIntent.getActivity(
        c, NOTIFICATION_ID,
        Intent(c, MainActivity::class.java)
            .setAction("sumori.open." + item.key)
            .putExtra("open", "alerts")
            .putExtra("delivery", item.key)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

private fun deliver(c: Context, d: Ledger, at: Long, items: List<Reminder>, inbox: Inbox) {
    val nm = c.getSystemService(NotificationManager::class.java)
    val p = d.prefs
    val sent = c.getSharedPreferences("sent_alerts", Context.MODE_PRIVATE)
    val current = items.associate { it.source to it.time }
    val edit = sent.edit()
    for ((key, time) in sent.all) {
        if (time != current[key]) {
            edit.remove(key)
            nm.cancel("$key@$time", NOTIFICATION_ID)
            nm.cancel(key, NOTIFICATION_ID) // Previous versions tagged by source only.
        }
    }
    val due = inbox.rows.value.filter {
        !it.read && current[it.item.source] == it.item.time &&
            quietEnd(it.item.time, p) in (at - DAY_MS)..at &&
            sent.getLong(it.item.source, 0L) != it.item.time
    }
    if (p.notify && due.isNotEmpty() && nm.areNotificationsEnabled()) {
        val t = Words(c, p.language)
        val channel = notificationChannel(c, t, p.tone)
        if (nm.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE) {
            val color = palette.getOrElse(p.accent) { blue }.toArgb()
            val logo = requireNotNull(c.getDrawable(R.drawable.launcher_bird)).toBitmap(144, 144)
            for ((item) in due.asReversed()) {
                val note = if (item.bill) null else d.note(item.id)
                val hidden = p.lock || p.secure || p.hide || note?.locked == true
                val label = if (hidden) t(item.kind) else item.title(d, t)
                val body = t(if (item.bill) "billAlert" else "noteAlert")
                val tasks = if (hidden) emptyList() else note?.tasks.orEmpty()
                val bill = if (!hidden && item.bill) d.bills.find { it.id == item.id } else null
                val text = when {
                    tasks.isNotEmpty() -> t("list") + " · " + tasks.count { it.checked } + " / " + tasks.size
                    bill != null && bill.amount.valid() ->
                        formatAmount(bill.amount.num(), bill.currency, t.locale) + " · " + body
                    else -> body
                }
                val pending = tasks.filterNot { it.checked }.take(3)
                val style: NotificationCompat.Style =
                    if (pending.isEmpty()) NotificationCompat.BigTextStyle().bigText(text)
                    else NotificationCompat.InboxStyle().also { lines ->
                        lines.setBigContentTitle(label)
                        pending.forEach { lines.addLine("☐  " + it.text.take(120)) }
                        lines.setSummaryText(text)
                    }
                val public = NotificationCompat.Builder(c, channel)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setColor(color)
                    .setContentTitle(AppConfig.name)
                    .setContentText(t(item.kind))
                    .build()
                val notification =
                    NotificationCompat.Builder(c, channel)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setLargeIcon(logo)
                        .setColor(color)
                        .setContentTitle(label)
                        .setContentText(text)
                        .setStyle(style)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setOnlyAlertOnce(true)
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setPublicVersion(public)
                        .setContentIntent(notificationIntent(c, item))
                        .build()
                try {
                    // A read action can arrive while a batch of reminders is being built.
                    synchronized(inbox) {
                        if (inbox.rows.value.any { it.item == item && !it.read }) {
                            nm.notify(item.key, NOTIFICATION_ID, notification)
                            edit.putLong(item.source, item.time)
                        }
                    }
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
    val items = d.reminders()
    val next = items.deadline(d.prefs, at)
    val pending =
        PendingIntent.getBroadcast(
            c,
            10,
            Intent(c, AlarmReceiver::class.java).setAction(ALERT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    // Failure to register tomorrow's alarm must not discard one that's due now.
    try {
        if (next == null) alarm.cancel(pending)
        else if (c.hasExactAccess()) {
            try {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
            } catch (_: SecurityException) {
                // Permission can be revoked between checking and setting the alarm.
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
            }
        } else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
    } catch (e: RuntimeException) {
        android.util.Log.w(AppConfig.name, "Unable to register the next reminder", e)
    }
    val inbox = (c.applicationContext as SumoriApp).inbox
    inbox.refresh(d, items, at)
    deliver(c, d, at, items, inbox)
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
