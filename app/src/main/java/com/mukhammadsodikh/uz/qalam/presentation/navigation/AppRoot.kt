package com.mukhammadsodikh.uz.qalam.presentation.navigation

import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.mukhammadsodikh.uz.qalam.MainActivity
import com.mukhammadsodikh.uz.qalam.SumoriApp
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.reminders.nextAlert
import com.mukhammadsodikh.uz.qalam.feature.welcome.Welcome
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.state.AppViewModel
import java.time.*
import kotlinx.coroutines.delay

@Composable
fun MainActivity.Sumori(b: AppViewModel) {
    val ledger = b.ledger.collectAsStateWithLifecycle()
    val p = ledger.value.prefs
    val words = remember(p.language, LocalConfiguration.current.locales) { Words(this, p.language) }
    val dark =
        when (p.theme) {
            "dark" -> true
            "light" -> false
            else -> isSystemInDarkTheme()
        }
    var today by remember { mutableStateOf(LocalDate.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = ZonedDateTime.now()
                today = now.toLocalDate()
                val midnight = today.plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1L))
            }
        }
    }
    // Android may batch inexact alarms. While visible, also wake on the next deadline.
    LaunchedEffect(owner, ledger.value, b.loaded) {
        if (!b.loaded) return@LaunchedEffect
        val current = ledger.value
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                while (true) {
                    val at = now()
                    val next = nextAlert(current, at) ?: break
                    delay(next - at)
                    (application as SumoriApp).refreshAlerts()
                }
            }
        }
    }
    val ui = remember(dark, words, today, ledger) { Ui(this, b, words, dark, today, ledger) }
    val protect = p.secure || p.lock || b.decoded.isNotEmpty() || b.page.key == "data"
    DisposableEffect(dark, protect) {
        val style = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
        enableEdgeToEdge(style, style)
        val secure = WindowManager.LayoutParams.FLAG_SECURE
        if (protect) window.addFlags(secure) else window.clearFlags(secure)
        onDispose {}
    }
    LaunchedEffect(b.notice) {
        if (b.notice != "") {
            Toast.makeText(this@Sumori, words(b.notice), Toast.LENGTH_SHORT).show()
            b.notice = ""
        }
    }
    LaunchedEffect(b.loaded, b.session, b.unlocked, ledger.value.ready) {
        if (
            b.unlocked &&
                b.loaded &&
                ledger.value.ready &&
                b.pendingAction.isNotEmpty() &&
                (b.stack.isEmpty() || b.pendingAction == "alerts")
        ) {
            when (val k = b.pendingAction) {
                "today" -> b.root()
                "quick",
                "write" -> b.go(k)
                "alerts" -> {
                    val key = b.pendingDelivery
                    if (key.isNotEmpty()) b.inbox.markRead(key)
                    b.selectedAlert = key
                    b.go(k)
                    b.pendingDelivery = ""
                }
                "entry" -> if (p.mode != "notebook") b.go(k, seed = b.entry()) else b.go("write")
            }
            b.pendingAction = ""
        }
    }
    val den = LocalDensity.current
    val focus = LocalFocusManager.current
    val scheme =
        if (dark)
            darkColorScheme(
                primary = ui.link,
                surface = ui.card,
                background = ui.bg,
                onSurface = ui.fg,
            )
        else
            lightColorScheme(
                primary = ui.accent,
                surface = ui.card,
                background = ui.bg,
                onSurface = ink,
            )
    CompositionLocalProvider(
        LocalDensity provides Density(den.density, den.fontScale * p.scale),
        LocalLayoutDirection provides
            if (words.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialTheme(colorScheme = scheme) {
            Box(
                Modifier.fillMaxSize()
                    .background(ui.bg)
                    .safeDrawingPadding()
                    .imePadding()
                    .pointerInput(Unit) { detectTapGestures(onTap = { focus.clearFocus() }) },
                contentAlignment = Alignment.Center,
            ) {
                with(ui) {
                    when {
                        b.error ->
                            Panel {
                                Tx(t("storageError"))
                                Action("retry") { b.load() }
                            }
                        !b.loaded -> CircularProgressIndicator()
                        !b.unlocked ->
                            Panel {
                                Art(3, Modifier.fillMaxWidth().aspectRatio(2f).clip(corners))
                                Action("unlock", "lock") { verify(t) { b.unlocked = true } }
                            }
                        !ledger.value.ready ->
                            Box(Modifier.widthIn(max = 620.dp).padding(horizontal = 20.dp)) {
                                Welcome()
                            }
                        else -> Shell()
                    }
                    if (b.writeError.collectAsStateWithLifecycle().value)
                        Confirm("error", "retry", b::dismissWriteError) { b.commit(d) }
                    if (b.busy) {
                        BackHandler {}
                        Box(
                            Modifier.fillMaxSize().background(bg.copy(.72f)).clickable {},
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}
