package com.mukhammadsodikh.uz.qalam.feature.settings

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.core.design.purple
import com.mukhammadsodikh.uz.qalam.data.media.media
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.reminders.nextAlert
import com.mukhammadsodikh.uz.qalam.domain.reminders.sounds
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Badge
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.DeliveryStatus
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Pick
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Toggle
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.channelSettings
import com.mukhammadsodikh.uz.qalam.presentation.components.press
import com.mukhammadsodikh.uz.qalam.presentation.components.reminderAccess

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
    val access = reminderAccess()
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        onPauseOrDispose { stop() }
    }
    Panel(gap = 4) {
        Toggle("notifications", p.notify) { v ->
            if (v) a.notifyPermission()
            b.pref(p.copy(notify = v))
        }
        if (p.notify) {
            val rows by b.inbox.rows.collectAsStateWithLifecycle()
            val next = remember(d, rows, access) { nextAlert(d, now()) }
            DeliveryStatus(access, next, settings = true)
        }
    }
    Panel {
        if (p.notify && access.allowed)
            Cell(
                "bell",
                t(if (access.muted) "mutedChannel" else "sound"),
                t(p.tone) + " · Android",
                if (access.muted) warm else link,
            ) { channelSettings() }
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
