package com.mukhammadsodikh.uz.qalam

import android.app.NotificationManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun Ui.NotificationBell() {
    val alerts by b.context.inbox.rows.collectAsStateWithLifecycle()
    val unread = alerts.count { !it.read }
    Box {
        Round("bell", "notifications", if (unread > 0) link else fg) { go("alerts") }
        if (unread > 0) {
            val label = t("unread") + " · " + unread
            Box(
                Modifier.align(Alignment.TopEnd).clip(CircleShape).background(blend(accent, ink, .24f))
                    .sizeIn(minWidth = 19.dp, minHeight = 19.dp)
                    .padding(horizontal = 4.dp)
                    .clearAndSetSemantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) { Tx(if (unread > 99) "99+" else unread.toString(), 11, true, Color.White) }
        }
    }
}

@Composable
fun Ui.NotificationCenter() {
    val inbox = b.context.inbox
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
        inbox.delete(selection)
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
        d.reminders().filter { it.key !in arrived && quietEnd(it.time, p) > clock }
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
                        if (p.mode != "notebook" && d.bills.any { it.id == item.id }) go("bill", item.id)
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
                Tx(stamp, 13, c = sub)
                if (planned && time != item.time)
                    Tx(t("quiet") + " · " + date(item.time, "d MMM, HH:mm"), 13, c = warm)
            }
            if (unread) Box(Modifier.size(10.dp).clip(CircleShape).background(link))
            else Glyph(if (planned) "clock" else "checkcheck", sub, 18)
        }
    }
}
