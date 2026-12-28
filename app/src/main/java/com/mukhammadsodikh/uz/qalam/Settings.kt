package com.mukhammadsodikh.uz.qalam

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.*

@Composable
fun Ui.Settings(k: String) {
    PageColumn {
        Head(k)
        when (k) {
            "settings" -> {
                Pick(
                    "language",
                    p.language,
                    languageNames.keys.toList(),
                    "languages",
                    { languageNames[it].orEmpty() },
                ) {
                    b.pref(p.copy(language = it))
                }
                Pick("mode", p.mode, listOf("full", "simple", "notebook"), "layoutdashboard") {
                    b.pref(p.copy(mode = it))
                }
                if (p.mode != "notebook")
                    CurrencyField(p.base, "base") { b.pref(p.copy(base = it)) }
                Panel(gap = 1) {
                    Cell("palette", t("appearance"), t(p.theme), purple) { go("appearance") }
                    Cell("layoutdashboard", t("dashboard"), color = orange) { go("dashboard") }
                    Cell(
                        "bell",
                        t("notifications"),
                        if (p.notify) t(p.tone) else t("silent"),
                        leaf,
                    ) {
                        go("notifications")
                    }
                    Cell("shieldcheck", t("private"), color = blue) { go("private") }
                }
                if (p.mode != "notebook")
                    Panel(gap = 1) {
                        Cell("tags", t("categories"), color = orange) { go("categories") }
                        Cell("coins", t("exchange"), d.ratesDate, blue) { go("exchange") }
                        Cell(
                            "calendar",
                            t("startWeek"),
                            t(if (p.sunday) "sunday" else "monday"),
                            purple,
                        ) {
                            b.pref(p.copy(sunday = !p.sunday))
                        }
                    }
                Panel(gap = 1) {
                    Cell("database", t("backup"), t("import") + " · " + t("export"), blue) {
                        go("data")
                    }
                    Cell("shieldcheck", t("policy"), color = purple) { go("policy") }
                    Cell("info", t("about"), "Sumori 3.0.0", leaf) { go("about") }
                }
            }
            "appearance" -> {
                Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2f).clip(corners))
                Section("theme")
                Tabs(listOf("system", "light", "dark"), p.theme) { b.pref(p.copy(theme = it)) }
                Section("accent")
                Swatches(palette, p.accent) { b.pref(p.copy(accent = it)) }
                Panel {
                    Toggle("animations", p.animate) { b.pref(p.copy(animate = it)) }
                    Toggle("contrast", p.contrast) { b.pref(p.copy(contrast = it)) }
                    Tx(t("scale") + " · " + (p.scale * 100).toInt() + "%", 15, true)
                    Tabs(
                        listOf("90", "100", "110", "120", "130"),
                        (p.scale * 100).toInt().toString(),
                        { it + "%" },
                    ) {
                        b.pref(p.copy(scale = it.toFloat() / 100))
                    }
                }
            }
            "dashboard" -> {
                p.blocks.forEachIndexed { index, name ->
                    Panel {
                        Toggle(name, name !in p.hidden) { v ->
                            b.pref(p.copy(hidden = if (v) p.hidden - name else p.hidden + name))
                        }
                        Line {
                            fun swap(i: Int) {
                                val list = p.blocks.toMutableList()
                                java.util.Collections.swap(list, index, i)
                                b.pref(p.copy(blocks = list))
                            }
                            if (index != 0) Round("arrowup", "moveUp", link, bg) { swap(index - 1) }
                            if (index < p.blocks.lastIndex)
                                Round("arrowdown", "moveDown", link, bg) { swap(index + 1) }
                        }
                    }
                }
                Action("default", secondary = true) {
                    b.pref(p.copy(blocks = Prefs().blocks, hidden = emptySet()))
                }
            }
            "private" -> {
                Panel {
                    Toggle("hide", p.hide) { b.pref(p.copy(hide = it)) }
                    Toggle("secure", p.secure) { b.pref(p.copy(secure = it)) }
                    Toggle("lock", p.lock, "lockHint") { enable ->
                        a.verify(t) { b.pref(p.copy(lock = enable)) }
                    }
                }
                Tx(t("offline"), 14, c = sub)
            }
            "notifications" -> Notifications()
            "policy" -> {
                Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2.8f).clip(corners))
                Panel {
                    Cell("shieldcheck", t("onDevice"), t("policyLocal"), leaf)
                    Cell("scanline", t("permissions"), t("policyCamera"), blue)
                    Cell("coins", t("connections"), t("policyNet"), purple)
                    Cell("database", t("backup"), t("policyExport"), orange)
                }
            }
            "categories" -> {
                var value by rememberSaveable { mutableStateOf("") }
                Field(value, "newCategory") { value = it }
                Action("add", "plus") {
                    val title = value.trim()
                    if (
                        title.isEmpty() ||
                            title in d.custom ||
                            title in categories ||
                            title in categories.map { t(it) } ||
                            title == "all"
                    )
                        invalid()
                    else {
                        b.commit(d.copy(custom = d.custom + title))
                        value = ""
                    }
                }
                Panel {
                    d.custom.forEach { category ->
                        Line {
                            Tx(category, 15, true, m = Modifier.weight(1f))
                            Round("trash2", "delete", warm) {
                                if (
                                    d.entries.any {
                                        it.category == category || it.category2 == category
                                    } ||
                                        d.budgets.any { it.category == category } ||
                                        d.bills.any { it.category == category }
                                )
                                    b.notice = "inUse"
                                else b.commit(d.copy(custom = d.custom - category))
                            }
                        }
                    }
                    categories.forEachIndexed { i, key ->
                        Cell(iconFor(key), cat(key), color = palette[i % 6])
                    }
                }
            }
            "about" -> {
                Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2f).clip(corners))
                Brand()
                Tx(t("version") + " 3.0.0")
                Tx(t("offline"), 14, c = sub)
                Panel {
                    Cell("layoutdashboard", t("widget"), t("widgetHint"))
                    Cell("wallet", t("balance"), t("balanceHint"), leaf)
                    Cell("sparkles", t("quick"), t("quickHint"), orange)
                    Cell("coins", t("exchange"), "Frankfurter · api.frankfurter.dev", purple)
                    Cell("info", "Manrope · Lucide", "SIL OFL 1.1 · ISC / MIT")
                }
            }
        }
    }
}

@Composable
fun Ui.Notifications() {
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf("") }
    fun stop() {
        player?.release()
        player = null
        playing = ""
    }
    fun preview(k: String) {
        stop()
        if (k == "silent") return
        if (
            a.getSystemService(android.media.AudioManager::class.java)
                .getStreamVolume(android.media.AudioManager.STREAM_MUSIC) == 0
        )
            b.notice = "muted"
        runCatching {
                val current = MediaPlayer()
                player = current
                current.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                val res =
                    when (k) {
                        "dawn" -> R.raw.tone_dawn
                        "glass" -> R.raw.tone_glass
                        "keys" -> R.raw.tone_keys
                        "paper" -> R.raw.tone_paper
                        "dew" -> R.raw.tone_dew
                        "stars" -> R.raw.tone_stars
                        "maple" -> R.raw.tone_maple
                        else -> R.raw.tone_mist
                    }
                a.resources.openRawResourceFd(res).use { fd ->
                    current.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                }
                current.setOnPreparedListener { if (player === it) it.start() }
                current.setOnCompletionListener { if (player == it) stop() }
                current.setOnErrorListener { failed, _, _ ->
                    if (player === failed) stop()
                    b.notice = "error"
                    true
                }
                playing = k
                current.prepareAsync()
            }
            .onFailure {
                stop()
                b.notice = "error"
            }
    }
    val manager = a.getSystemService(android.app.NotificationManager::class.java)
    var allowed by remember { mutableStateOf(manager.areNotificationsEnabled()) }
    var exact by remember { mutableStateOf(a.hasExactAccess()) }
    var mutedChannel by remember { mutableStateOf(false) }
    fun refreshChannel() {
        allowed = manager.areNotificationsEnabled()
        exact = a.hasExactAccess()
        val channel = manager.getNotificationChannel(notificationChannel(a, t, p.tone))
        mutedChannel =
            channel?.importance == android.app.NotificationManager.IMPORTANCE_NONE ||
                (p.tone != "silent" && channel?.sound == null)
    }
    LaunchedEffect(p.tone) { refreshChannel() }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        refreshChannel()
        onPauseOrDispose { stop() }
    }
    Panel {
        Toggle("notifications", p.notify) { v ->
            if (v) a.notifyPermission()
            b.pref(p.copy(notify = v))
        }
        if (p.notify && !allowed)
            Action("allowAlerts", "bell") {
                if (
                    android.os.Build.VERSION.SDK_INT >= 33 &&
                        a.shouldShowRequestPermissionRationale(
                            android.Manifest.permission.POST_NOTIFICATIONS
                        )
                )
                    a.notifyPermission()
                else
                    runCatching {
                            a.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName)
                            )
                        }
                        .onFailure { b.notice = "error" }
            }
        if (p.notify && allowed && mutedChannel)
            Cell("bell", t("mutedChannel"), t(p.tone), warm) {
                runCatching {
                        a.startActivity(
                            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName)
                                .putExtra(
                                    Settings.EXTRA_CHANNEL_ID,
                                    notificationChannel(a, t, p.tone),
                                )
                        )
                    }
                    .onFailure { b.notice = "error" }
            }
        if (p.notify && !exact && android.os.Build.VERSION.SDK_INT >= 31)
            Cell("clock", t("exact"), t("exactHint"), orange) {
                runCatching {
                        a.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                android.net.Uri.parse("package:${a.packageName}"),
                            )
                        )
                    }
                    .onFailure { b.notice = "error" }
            }
        Toggle("quiet", p.quiet) { b.pref(p.copy(quiet = it)) }
        if (p.quiet) {
            val hours = (0..23).map { it.toString() }
            val label: (String) -> String = { "%02d:00".format(it.toInt()) }
            Pick("startTime", p.start.toString(), hours - p.end.toString(), "moon", label) {
                b.pref(p.copy(start = it.toInt()))
            }
            Pick("endTime", p.end.toString(), hours - p.start.toString(), "sun", label) {
                b.pref(p.copy(end = it.toInt()))
            }
        }
        Cell("settings", t("system"), t("notifications")) {
            runCatching {
                    a.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName)
                    )
                }
                .onFailure { b.notice = "error" }
        }
    }
    Section("sound")
    Tx(t("soundHint"), 14, c = sub)
    Panel(gap = 5, pad = 12) {
        sounds.forEachIndexed { i, k ->
            val selected = p.tone == k
            Line(
                press(
                        Modifier.fillMaxWidth()
                            .clip(mid)
                            .background(if (selected) link.copy(.085f) else Color.Transparent)
                    ) {
                        preview(k)
                        b.pref(p.copy(tone = k))
                    }
                    .padding(7.dp),
                8,
            ) {
                if (k != "silent")
                    Round(
                        if (k == playing) "square" else "audiolines",
                        "listen",
                        palette[i % 6],
                        blend(palette[i % 6], Color.White, .86f),
                    ) {
                        if (k == playing) stop() else preview(k)
                    }
                else Badge("moon", purple, 46)
                Tx(t(k), 15, true, if (selected) link else fg, Modifier.weight(1f))
                if (k == playing && p.animate) {
                    val transition = rememberInfiniteTransition(label = "preview")
                    val h by
                        transition.animateFloat(
                            .25f,
                            1f,
                            infiniteRepeatable(tween(265), RepeatMode.Reverse),
                            label = "sound",
                        )
                    Line(gap = 3) {
                        repeat(5) { j ->
                            Box(
                                Modifier.size(
                                        3.dp,
                                        (6 + 16 * (if (j % 2 == 0) h else 1.25f - h)).dp,
                                    )
                                    .clip(CircleShape)
                                    .background(link)
                            )
                        }
                    }
                }
                RadioButton(selected, onClick = null)
            }
        }
    }
}
