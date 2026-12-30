package com.mukhammadsodikh.uz.qalam.presentation.components

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.reminders.quietEnd
import com.mukhammadsodikh.uz.qalam.platform.notifications.hasExactAccess
import com.mukhammadsodikh.uz.qalam.platform.notifications.notificationChannel
import com.mukhammadsodikh.uz.qalam.presentation.Ui

internal data class ReminderAccess(
    val allowed: Boolean,
    val blocked: Boolean,
    val muted: Boolean,
    val exact: Boolean,
) {
    fun problem(prefs: Prefs): String? = when {
        !prefs.notify -> "alertsOff"
        !allowed -> "allowAlerts"
        blocked -> "mutedChannel"
        !exact -> "allowExact"
        else -> null
    }
}

@Composable
internal fun Ui.reminderAccess(): ReminderAccess {
    fun inspect(): ReminderAccess {
        val manager = a.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel("sumori.reminders." + p.tone)
        val blocked = channel?.importance == NotificationManager.IMPORTANCE_NONE
        return ReminderAccess(
            manager.areNotificationsEnabled(),
            blocked,
            blocked || (p.tone != "silent" && channel != null && channel.sound == null),
            a.hasExactAccess(),
        )
    }
    var access by remember(p.tone, p.notify) { mutableStateOf(inspect()) }
    LifecycleResumeEffect(p.tone, p.notify) {
        access = inspect()
        onPauseOrDispose {}
    }
    return access
}

internal fun Ui.channelSettings() {
    runCatching {
        a.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, notificationChannel(a, t, p.tone)))
    }.onFailure { b.notice = "error" }
}

internal fun Ui.resolveReminderAccess(problem: String) {
    when (problem) {
        "alertsOff" -> go("notifications")
        "mutedChannel" -> channelSettings()
        "allowAlerts" -> {
            if (a.canRequestNotifications()) a.notifyPermission()
            else runCatching {
                a.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName))
            }.onFailure { b.notice = "error" }
        }
        "allowExact" -> if (android.os.Build.VERSION.SDK_INT >= 31) {
            val uri = Uri.fromParts("package", a.packageName, null)
            runCatching { a.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, uri)) }
                .recoverCatching { a.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)) }
                .onFailure { b.notice = "error" }
        }
    }
}

@Composable
internal fun Ui.DeliveryStatus(access: ReminderAccess, requested: Long?, settings: Boolean = false) {
    val problem = access.problem(p)
    val effective = requested?.let { quietEnd(it, p) }
    val shifted = effective != requested
    val color = if (problem != null || shifted) warm else good
    val explanation = when (problem) {
        "allowExact" -> "exactHint"
        "allowAlerts" -> "permission"
        null -> "exactOn"
        else -> problem
    }
    val status = @Composable {
        Line(Modifier.fillMaxWidth()) {
            Glyph(if (problem != null || shifted) "clock" else "circlecheck", color, 21)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Tx(t(explanation), 14, true, fg)
                if (p.notify && effective != null && (shifted || settings)) {
                    val label = t(if (shifted) "quiet" else "next")
                    Tx(label + " · " + date(effective, "d MMM, HH:mm"), 14, true, link)
                }
            }
        }
        if (problem != null) {
            Spacer(Modifier.height(6.dp))
            Action(
                if (problem == "allowExact" || problem == "allowAlerts") problem else "settings",
                if (problem == "allowExact") "clock" else "bell",
            ) { resolveReminderAccess(problem) }
        }
    }
    if (settings) Column(Modifier.padding(vertical = 6.dp)) { status() }
    else Panel(pad = 13, gap = 2, color = blend(card, color, .07f)) { status() }
}
