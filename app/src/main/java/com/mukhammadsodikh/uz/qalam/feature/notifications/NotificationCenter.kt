package com.mukhammadsodikh.uz.qalam.feature.notifications

import android.app.NotificationManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.i18n.title
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.reminders.Reminder
import com.mukhammadsodikh.uz.qalam.domain.reminders.quietEnd
import com.mukhammadsodikh.uz.qalam.domain.reminders.reminders
import com.mukhammadsodikh.uz.qalam.platform.notifications.hasExactAccess
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.offerUndo
import com.mukhammadsodikh.uz.qalam.presentation.components.Badge
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.Empty
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.open

@Composable
fun Ui.NotificationCenter() {
    val inbox = b.inbox
    val received by inbox.rows.collectAsStateWithLifecycle()
    val unread = received.count { !it.read }
    var tab by rememberSaveable { mutableStateOf("inbox") }
    var selection by remember { mutableStateOf(emptySet<String>()) }
    var confirm by remember { mutableStateOf(false) }
    fun clearSelection() {
        selection = emptySet()
        confirm = false
    }
    fun toggle(key: String) {
        selection = if (key in selection) selection - key else selection + key
    }
    LaunchedEffect(received) {
        selection = selection.intersect(received.map { it.item.key }.toSet())
        if (selection.isEmpty()) confirm = false
    }
    BackHandler(enabled = selection.isNotEmpty()) { clearSelection() }
    if (confirm) Confirm("deleteSure", "delete", { confirm = false }) {
        val removed = inbox.delete(selection)
        val snapshot = b.data
        if (removed.isNotEmpty()) offerUndo({ b.data === snapshot }) { inbox.restore(removed) }
        clearSelection()
    }
    val scroll = rememberLazyListState()
    val manager = a.getSystemService(NotificationManager::class.java)
    var exact by remember { mutableStateOf(a.hasExactAccess()) }
    var allowed by remember { mutableStateOf(manager.areNotificationsEnabled()) }
    var clock by remember { mutableLongStateOf(now()) }
    LifecycleResumeEffect(p.tone) {
        exact = a.hasExactAccess()
        allowed = manager.areNotificationsEnabled() &&
            manager.getNotificationChannel("sumori.reminders." + p.tone)?.importance !=
                NotificationManager.IMPORTANCE_NONE
        clock = now()
        onPauseOrDispose {}
    }
    val scheduled = remember(d, clock, received) {
        val arrived = received.mapTo(hashSetOf()) { it.item.key }
        val at = maxOf(clock, received.firstOrNull()?.received ?: clock)
        d.reminders(at, upcoming = true).filter { it.key !in arrived && quietEnd(it.time, p) > at }
            .sortedBy { quietEnd(it.time, p) }
    }
    val selected = b.selectedAlert
    LaunchedEffect(selected) {
        if (selected.isNotEmpty()) tab = "inbox"
    }
    LaunchedEffect(tab, selected) {
        val index = if (tab == "inbox") received.indexOfFirst { it.item.key == selected } else -1
        scroll.scrollToItem(index.coerceAtLeast(0))
    }
    Column(Modifier.fillMaxSize().padding(top = 6.dp)) {
        if (selection.isNotEmpty()) Line(Modifier.fillMaxWidth()) {
            Round("x", "cancel") { clearSelection() }
            Glyph("circlecheck", link, 20)
            Tx("${selection.size} / ${received.size}", 17, true, m = Modifier.weight(1f))
            if (unread > 0) Round("checkcheck", "markAllRead", link) {
                inbox.markRead()
                clearSelection()
            }
            Round("trash2", "delete", warm) { confirm = true }
        } else Head("notifications") { Round("settings", "settings") { go("notifications") } }
        Spacer(Modifier.height(9.dp))
        Tabs(listOf("inbox", "scheduled"), tab, { k ->
            val count = if (k == "inbox") unread else scheduled.size
            t(k) + if (count > 0) " · $count" else ""
        }) {
            clearSelection()
            tab = it
            b.selectedAlert = ""
        }
        LazyColumn(
            state = scroll,
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val warning = when {
                !p.notify -> "alertsOff"
                !allowed -> "allowAlerts"
                !exact -> "exactHint"
                else -> null
            }
            if (warning != null) item {
                Panel(color = warm.copy(alpha = .09f), pad = 13, click = { go("notifications") }) {
                    Line {
                        Glyph("info", warm)
                        Tx(t(warning), 14, true, warm, Modifier.weight(1f))
                        Glyph("chevronright", warm, 17)
                    }
                }
            }
            if (tab == "inbox") {
                if (received.isEmpty()) item { Empty("bell", "emptyInbox") }
                if (unread > 0 && selection.isEmpty()) item {
                    Line(Modifier.fillMaxWidth()) {
                        Tx(t("unread") + " · " + unread, 14, true, link, Modifier.weight(1f))
                        Line(Modifier.weight(1.35f).clip(mid).clickable { inbox.markRead() }
                            .heightIn(min = 48.dp).padding(horizontal = 6.dp), 6) {
                            Glyph("checkcheck", link, 18)
                            Tx(t("markAllRead"), 14, true, link)
                        }
                    }
                }
                items(received, key = { it.item.key }) { row ->
                    val key = row.item.key
                    MessageRow(row.item, row.received, !row.read, selected == key,
                        choosing = selection.isNotEmpty(), checked = key in selection,
                        onToggle = { toggle(key) }) {
                        inbox.markRead(row.item.key)
                        b.selectedAlert = ""
                    }
                }
            } else {
                if (scheduled.isEmpty()) item { Empty("calendarclock", "emptyScheduled") }
                items(scheduled, key = { it.key }) { item ->
                    MessageRow(item, quietEnd(item.time, p), false, false, planned = true) {}
                }
            }
        }
    }
}

@Composable
private fun Ui.MessageRow(
    item: Reminder,
    time: Long,
    unread: Boolean,
    selected: Boolean,
    planned: Boolean = false,
    choosing: Boolean = false,
    checked: Boolean = false,
    onToggle: (() -> Unit)? = null,
    onOpen: () -> Unit,
) {
    val bill = if (item.bill && p.mode != "notebook") d.bills.find { it.id == item.id } else null
    val currentBill = bill?.takeIf { it.date <= item.time }
    val color = if (item.bill) warm else link
    val highlighted = unread || selected
    val status = t(if (planned) "scheduled" else if (unread) "unread" else "readStatus")
    val stamp = if (time.local().toLocalDate() == today) t("today") + " · " + date(time, "HH:mm")
        else date(time, "d MMM, HH:mm")
    val background = when {
        checked -> blend(card, link, .21f)
        highlighted -> blend(card, color, if (dark) .11f else .06f)
        else -> card
    }
    Panel(
        m = Modifier.clip(corners).semantics {
            stateDescription = status
            if (choosing) this.selected = checked
        }.combinedClickable(
            onLongClick = onToggle,
            onClick = {
                if (choosing) onToggle?.invoke()
                else {
                    onOpen()
                    if (item.bill) {
                        if (currentBill != null) go("bill", currentBill.id)
                        else if (p.mode != "notebook") go("payments")
                    } else d.note(item.id)?.takeIf { it.active }?.let { open(it) }
                }
            },
        ),
        color = background,
    ) {
        Line(Modifier.fillMaxWidth(), 12) {
            if (choosing) Glyph(if (checked) "circlecheck" else "circle", link, 26)
            else Badge(if (item.bill) "wallet" else "notebooktext", color, 44)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Tx(t(item.kind), 13, true, color)
                Tx(item.title(d, t), 17, highlighted, lines = 3)
                if (currentBill != null) {
                    Tx(fmt(currentBill.amount.num(), currentBill.currency) + " · " + t(currentBill.repeat),
                        14, true, color)
                }
                Tx(stamp, 13, c = sub)
                if (planned && time != item.time)
                    Tx(t("quiet") + " · " + date(item.time, "d MMM, HH:mm"), 13, c = warm)
            }
            if (unread) Box(Modifier.size(10.dp).clip(CircleShape).background(link))
            else Glyph(if (planned) "clock" else "checkcheck", sub, 18)
        }
    }
}
