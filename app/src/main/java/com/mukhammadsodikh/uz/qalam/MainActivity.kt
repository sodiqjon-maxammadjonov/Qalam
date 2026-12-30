package com.mukhammadsodikh.uz.qalam

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.time.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    val book by viewModels<Book>()
    private var auth = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) open(intent)
        val cold = !book.context.launched && savedInstanceState == null && book.pendingAction.isEmpty()
        book.context.launched = true
        val launch =
            if (cold && android.animation.ValueAnimator.areAnimatorsEnabled()) SplashHandoff()
            else null
        if (launch != null) splash.setOnExitAnimationListener { launch.attach(it) }
        setContent {
            Box {
                if (book.loaded || book.error || launch == null) Sumori(book)
                if (launch != null) Flight(book, launch)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (book.loaded) book.context.io.launch { book.context.refreshAlerts() }
    }

    private fun open(intent: Intent) {
        book.pendingAction = intent.getStringExtra("open").orEmpty()
        book.pendingDelivery = intent.getStringExtra("delivery").orEmpty()
        book.session++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !auth && !book.handoff) {
            if (book.p.lock || book.decoded.isNotEmpty()) book.unlocked = false
        }
    }

    fun verify(t: Words, onSuccess: () -> Unit) {
        val flags =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (
            BiometricManager.from(this).canAuthenticate(flags) != BiometricManager.BIOMETRIC_SUCCESS
        ) {
            book.notice = "lockError"
            return
        }
        auth = true
        val prompt =
            BiometricPrompt(
                this,
                ContextCompat.getMainExecutor(this),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        auth = false
                        onSuccess()
                    }

                    override fun onAuthenticationError(code: Int, message: CharSequence) {
                        auth = false
                    }
                },
            )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(BuildConfig.APP_NAME)
                .setSubtitle(t("unlock"))
                .setAllowedAuthenticators(flags)
                .build()
        )
    }

    fun canRequestNotifications() =
        android.os.Build.VERSION.SDK_INT >= 33 &&
            (!getPreferences(MODE_PRIVATE).getBoolean("asked_notifications", false) ||
                shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS))

    fun notifyPermission() {
        if (
            android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED && canRequestNotifications()
        ) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("asked_notifications", true).apply()
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 991)
        }
    }
}

@Composable
fun MainActivity.Sumori(b: Book) {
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
                    b.context.refreshAlerts()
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
                    if (key.isNotEmpty()) b.context.inbox.markRead(key)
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
                    if (b.context.writeError)
                        Confirm("error", "retry", { b.context.writeError = false }) { b.commit(d) }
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

@Composable
fun Ui.Welcome() {
    PageColumn {
        Brand()
        Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2.15f).clip(corners))
        Tx(t("hello"), 26, true)
        Tx(t("intro"), 15, c = sub)
        LanguagePicker()
        Pick("mode", p.mode, listOf("full", "simple", "notebook"), "layoutdashboard") {
            b.pref(p.copy(mode = it))
        }
        if (p.mode != "notebook") CurrencyField(p.base, "base") { b.pref(p.copy(base = it)) }
        Action("start", "arrowright") { b.begin(t("cash")) }
    }
}

@Composable
fun Ui.Brand() {
    Line(gap = 5) {
        Image(painterResource(R.drawable.swallow), null, Modifier.size(39.dp))
        Big(BuildConfig.APP_NAME, 27, fg, Modifier.weight(1f, false))
    }
}

@Composable
fun Ui.Shell() {
    val page = b.page
    val focus = LocalFocusManager.current
    val state = rememberSaveableStateHolder()
    val depth = b.stack.size
    LaunchedEffect(page) { focus.clearFocus() }
    val density = LocalDensity.current
    var dockHeight by remember(density) { mutableStateOf(72.dp) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BackHandler(enabled = depth > 0 || b.tab != "today") { b.back() }
    val root = depth == 0
    Box(Modifier.widthIn(max = 850.dp).fillMaxSize()) {
        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val back = initialState.visit.isNotBlank() && initialState !in b.stack
                    val tabs = initialState.visit.isBlank() && targetState.visit.isBlank()
                    val ms =
                        when {
                            !p.animate -> 0
                            tabs -> 240
                            back -> 290
                            else -> 345
                        }
                    val direction = if (back xor rtl) -1 else 1
                    val curve = CubicBezierEasing(.2f, 0f, .16f, 1f)
                    val enter =
                        fadeIn(tween(ms * 4 / 5, easing = LinearOutSlowInEasing)) +
                            slideInHorizontally(tween(ms, easing = curve)) { width ->
                                if (tabs) 0 else width * direction / (if (back) 14 else 8)
                            }
                    val exit =
                        fadeOut(tween(ms * 2 / 3, easing = FastOutLinearInEasing)) +
                            slideOutHorizontally(tween(ms, easing = curve)) { width ->
                                if (tabs) 0 else -width * direction / (if (back) 8 else 16)
                            }
                    (enter togetherWith exit).using(null)
                },
                label = "screen",
            ) { target ->
                val key = target.key + "_" + target.ref + "_" + target.visit
                DisposableEffect(key) {
                    onDispose {
                        if (target.visit.isNotBlank() && target !in b.stack) state.removeState(key)
                    }
                }
                // Keep both pages at their final height throughout the transition.
                Box(
                    Modifier.fillMaxSize()
                        .padding(bottom = if (target.visit.isBlank()) dockHeight else 0.dp)
                ) {
                    state.SaveableStateProvider(key) {
                        when (target.key) {
                            "today" -> Today()
                            "notes" -> Notes()
                            "money" -> Money()
                            "stats" -> Stats()
                            "search",
                            "history" -> History(target)
                            "add" -> Add()
                            "quick" -> Quick()
                            "write" -> Write(target)
                            "read" -> Read(target.ref)
                            "entry" -> EntryEditor(target)
                            "account",
                            "budget",
                            "goal",
                            "bill" -> PlanEditor(target)
                            "accounts",
                            "budgets",
                            "goals",
                            "payments",
                            "calendar",
                            "owed",
                            "byCurrency" -> Collection(target.key)
                            "alerts" -> NotificationCenter()
                            "exchange" -> Rates()
                            "settings",
                            "appearance",
                            "dashboard",
                            "private",
                            "notifications",
                            "policy",
                            "categories",
                            "licenses",
                            "about" -> Settings(target.key)
                            "data" -> DataScreen()
                        }
                    }
                }
            }
        }
        val dockMs = if (p.animate) 275 else 0
        AnimatedVisibility(
            root,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter =
                slideInVertically(tween(dockMs, easing = LinearOutSlowInEasing)) { it } +
                    fadeIn(tween(dockMs)),
            exit = slideOutVertically(tween(dockMs * 2 / 3)) { it } + fadeOut(tween(dockMs * 2 / 3)),
        ) {
            Box(Modifier.onSizeChanged { dockHeight = with(density) { it.height.toDp() } }) {
                Dock()
            }
        }
    }
}

@Composable
fun Ui.Dock() {
    val entries =
        if (p.mode == "notebook") listOf("today", "notes", "+", "search", "settings")
        else listOf("today", "notes", "+", "money", "stats")
    val icons =
        listOf(
            "house",
            "notebooktext",
            "plus",
            if (p.mode == "notebook") "search" else "wallet",
            if (p.mode == "notebook") "settings" else "chartnoaxescombined",
        )
    Row(
        Modifier.fillMaxWidth().background(card).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entries.forEachIndexed { index, item ->
            val active = item == b.tab
            if (index == 2)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val shape = RoundedCornerShape(21.dp)
                    Box(
                        press(
                            Modifier.size(56.dp)
                                .shadow(9.dp, shape, ambientColor = blue, spotColor = accent)
                                .clip(shape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(blend(accent, Color.White, .14f), accent)
                                    )
                                )
                        ) {
                            go("add")
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph("plus", Color.White, 29, t("add"))
                    }
                }
            else
                Column(
                    press(Modifier.weight(1f).heightIn(min = 58.dp).clip(mid)) {
                        if (item in listOf("search", "settings")) go(item) else b.root(item)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.clip(CircleShape)
                            .background(if (active) link.copy(.1f) else Color.Transparent)
                            .padding(10.dp, 4.dp)
                    ) {
                        Glyph(icons[index], if (active) link else sub, 21)
                    }
                    androidx.compose.foundation.text.BasicText(
                        t(item),
                        style =
                            androidx.compose.ui.text.TextStyle(
                                fontFamily = Manrope,
                                color = if (active) link else sub,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                            ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize =
                            androidx.compose.foundation.text.TextAutoSize.StepBased(
                                8.sp,
                                11.sp,
                                .5.sp,
                            ),
                    )
                }
        }
    }
}
