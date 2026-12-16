package com.mukhammadsodikh.uz.qalam

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mukhammadsodikh.uz.qalam.data.MainViewModel
import com.mukhammadsodikh.uz.qalam.data.Settings
import com.mukhammadsodikh.uz.qalam.i18n.L
import com.mukhammadsodikh.uz.qalam.i18n.t
import com.mukhammadsodikh.uz.qalam.ui.components.CollapsedBarBackground
import com.mukhammadsodikh.uz.qalam.ui.components.FloatingTabs
import com.mukhammadsodikh.uz.qalam.ui.components.GlassCircleButton
import com.mukhammadsodikh.uz.qalam.ui.components.GlassToast
import com.mukhammadsodikh.uz.qalam.ui.components.LargeTitleBar
import com.mukhammadsodikh.uz.qalam.ui.components.SplashOverlay
import com.mukhammadsodikh.uz.qalam.ui.components.TabItem
import com.mukhammadsodikh.uz.qalam.ui.components.Wallpaper
import com.mukhammadsodikh.uz.qalam.ui.screens.BudgetSheet
import com.mukhammadsodikh.uz.qalam.ui.screens.ExpenseEditorSheet
import com.mukhammadsodikh.uz.qalam.ui.screens.ExpensesScreen
import com.mukhammadsodikh.uz.qalam.ui.screens.NoteEditorSheet
import com.mukhammadsodikh.uz.qalam.ui.screens.NotesScreen
import com.mukhammadsodikh.uz.qalam.ui.screens.SettingsSheet
import com.mukhammadsodikh.uz.qalam.ui.screens.StatsScreen
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.ui.theme.QalamTheme
import kotlinx.coroutines.delay

private const val NONE = -2L
private const val NEW = -1L

private data class ToastData(val id: Long, val message: String, val action: String? = null, val onAction: (() -> Unit)? = null)

@Composable
fun QalamApp(vm: MainViewModel, launchAction: String? = null, onActionHandled: () -> Unit = {}) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    QalamTheme(settings) { Root(vm, settings, launchAction, onActionHandled) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Root(vm: MainViewModel, s: Settings, launchAction: String?, onActionHandled: () -> Unit) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val c = Ios.colors

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var collapsed by remember { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var noteSheet by rememberSaveable { mutableLongStateOf(NONE) }
    var expSheet by rememberSaveable { mutableLongStateOf(NONE) }
    var budgetFor by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var splash by rememberSaveable { mutableStateOf(true) }

    var toast by remember { mutableStateOf<ToastData?>(null) }
    var toastShown by remember { mutableStateOf(false) }
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(3600)
            toastShown = false
        }
    }
    LaunchedEffect(tab) { collapsed = false }

    // App shortcuts (long-press the icon) open the right editor straight away.
    LaunchedEffect(launchAction) {
        when (launchAction) {
            "com.mukhammadsodikh.uz.qalam.NEW_EXPENSE" -> { tab = 1; expSheet = NEW; splash = false }
            "com.mukhammadsodikh.uz.qalam.NEW_NOTE" -> { tab = 0; noteSheet = NEW; splash = false }
        }
        if (launchAction != null) onActionHandled()
    }
    val ctx = LocalContext.current
    val backupOk = L.backupDone.t()
    val backupBad = L.backupFail.t()
    val restoreOk = L.restoreDone.t()
    val restoreBad = L.restoreFail.t()
    val dupLabel = L.dupSkipped.t()
    val reveal = remember { Animatable(0f) }
    var firstStyle by remember { mutableStateOf(true) }
    LaunchedEffect(s.style) {
        if (firstStyle) firstStyle = false
        else {
            reveal.snapTo(1f)
            reveal.animateTo(0f, tween(600))
        }
    }
    val collapseP by animateFloatAsState(if (collapsed) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 320f), label = "collapse")
    val cap by animateDpAsState(if (tab == 0) 980.dp else 720.dp, spring(stiffness = 300f), label = "cap")

    val undoLabel = L.undo.t()
    val noteDeletedMsg = L.noteDeleted.t()
    val expDeletedMsg = L.expenseDeleted.t()
    val addedMsg = L.addedExpense.t()

    fun show(message: String, action: String? = null, onAction: (() -> Unit)? = null) {
        toast = ToastData(System.nanoTime(), message, action, onAction)
        toastShown = true
    }

    val tabs = listOf(
        TabItem(Icons.Outlined.StickyNote2, Icons.Rounded.StickyNote2, L.notes.t()),
        TabItem(Icons.Outlined.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet, L.expenses.t()),
        TabItem(Icons.Outlined.BarChart, Icons.Rounded.BarChart, L.stats.t())
    )

    Box(Modifier.fillMaxSize()) {
        Wallpaper()
        CollapsedBarBackground(collapseP, Modifier.align(Alignment.TopCenter))
        Box(
            Modifier.align(Alignment.Center).widthIn(max = cap).fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        ) {

        AnimatedContent(
            targetState = tab,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(140)) },
            label = "tabs"
        ) { t ->
            when (t) {
                0 -> NotesScreen(
                    notes = notes, query = query, onQuery = { query = it },
                    onOpen = { noteSheet = it.id },
                    onPin = { vm.togglePin(it.id) },
                    onCollapse = { collapsed = it }
                )
                1 -> ExpensesScreen(
                    expenses = expenses, currentCurrency = s.currency, budgets = s.budgets,
                    onOpen = { expSheet = it.id },
                    onDelete = { e ->
                        vm.deleteExpense(e.id)
                        show(expDeletedMsg, undoLabel) { vm.saveExpense(e) }
                    },
                    onCollapse = { collapsed = it }
                )
                else -> StatsScreen(
                    expenses = expenses, currentCurrency = s.currency, budgets = s.budgets,
                    onEditBudget = { budgetFor = it },
                    onCollapse = { collapsed = it }
                )
            }
        }

        LargeTitleBar(
            title = tabs[tab].label, progress = collapseP,
            onSettings = { settingsOpen = true },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Row(
            Modifier.align(Alignment.BottomCenter).widthIn(max = 520.dp).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FloatingTabs(tab, { tab = it }, tabs, collapsed, Modifier.weight(1f))
            AnimatedVisibility(
                visible = tab != 2,
                enter = fadeIn() + scaleIn() + expandHorizontally(),
                exit = fadeOut() + scaleOut() + shrinkHorizontally()
            ) {
                Row {
                    Spacer(Modifier.width(10.dp))
                    GlassCircleButton(
                        Icons.Rounded.Add, { if (tab == 0) noteSheet = NEW else expSheet = NEW },
                        size = 62.dp, tint = c.accent, iconTint = Color.White
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = toastShown,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp)
        ) {
            toast?.let { t -> GlassToast(t.message, t.action, { t.onAction?.invoke(); toastShown = false }) }
        }
        }

        // soft wipe whenever the design style changes
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = reveal.value }.background(c.bg))

        if (settingsOpen) {
            SettingsSheet(
                s = s, notes = notes, expenses = expenses,
                onChange = { vm.updateSettings(it) },
                onPickCurrency = { vm.touchCurrency(it) },
                onImport = { uri ->
                    vm.importFrom(ctx.contentResolver, uri) { r ->
                        show(
                            if (r == null) restoreBad
                            else restoreOk + " " + r.added + (if (r.skipped > 0) " · " + r.skipped + " " + dupLabel else "")
                        )
                    }
                },
                onDismiss = { settingsOpen = false }
            )
        }

        if (noteSheet != NONE) {
            NoteEditorSheet(
                initial = notes.firstOrNull { it.id == noteSheet },
                currentCurrency = s.currency,
                onSave = { vm.saveNote(it) },
                onDelete = { n ->
                    vm.deleteNote(n.id)
                    show(noteDeletedMsg, undoLabel) { vm.saveNote(n) }
                },
                onAddExpense = { e ->
                    vm.saveExpense(e)
                    vm.touchCurrency(e.currency)
                    show(addedMsg)
                },
                onDismiss = { noteSheet = NONE }
            )
        }

        if (expSheet != NONE) {
            ExpenseEditorSheet(
                initial = expenses.firstOrNull { it.id == expSheet },
                currentCurrency = s.currency,
                recents = s.recents,
                history = expenses,
                onSave = { vm.saveExpense(it); vm.touchCurrency(it.currency) },
                onDelete = { e ->
                    vm.deleteExpense(e.id)
                    show(expDeletedMsg, undoLabel) { vm.saveExpense(e) }
                },
                onDismiss = { expSheet = NONE }
            )
        }

        budgetFor?.let { code ->
            BudgetSheet(
                code = code, current = s.budgets[code],
                onSave = { vm.setBudget(code, it) },
                onDismiss = { budgetFor = null }
            )
        }

        if (splash) SplashOverlay { splash = false }
    }
}
