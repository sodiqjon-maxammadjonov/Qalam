package com.mukhammadsodikh.uz.qalam.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.feature.backup.DataScreen
import com.mukhammadsodikh.uz.qalam.feature.finance.Collection
import com.mukhammadsodikh.uz.qalam.feature.finance.Money
import com.mukhammadsodikh.uz.qalam.feature.finance.PlanEditor
import com.mukhammadsodikh.uz.qalam.feature.finance.Rates
import com.mukhammadsodikh.uz.qalam.feature.history.History
import com.mukhammadsodikh.uz.qalam.feature.home.Today
import com.mukhammadsodikh.uz.qalam.feature.notes.Notes
import com.mukhammadsodikh.uz.qalam.feature.notes.Read
import com.mukhammadsodikh.uz.qalam.feature.notes.Write
import com.mukhammadsodikh.uz.qalam.feature.notifications.NotificationCenter
import com.mukhammadsodikh.uz.qalam.feature.quickentry.Add
import com.mukhammadsodikh.uz.qalam.feature.quickentry.Quick
import com.mukhammadsodikh.uz.qalam.feature.settings.Settings
import com.mukhammadsodikh.uz.qalam.feature.statistics.Stats
import com.mukhammadsodikh.uz.qalam.feature.transactions.EntryEditor
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.UndoBar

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
        UndoBar(Modifier.align(Alignment.BottomCenter).widthIn(max = 540.dp)
            .padding(bottom = if (root) dockHeight else 0.dp))
    }
}
