package com.mukhammadsodikh.uz.qalam.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.rounded.Search
import com.mukhammadsodikh.uz.qalam.ui.components.IosInput
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.data.Expense
import com.mukhammadsodikh.uz.qalam.i18n.L
import com.mukhammadsodikh.uz.qalam.i18n.LocalLang
import com.mukhammadsodikh.uz.qalam.i18n.t
import com.mukhammadsodikh.uz.qalam.ui.components.CountUp
import com.mukhammadsodikh.uz.qalam.ui.components.EmptyHint
import com.mukhammadsodikh.uz.qalam.ui.components.GroupedCard
import com.mukhammadsodikh.uz.qalam.ui.components.Hairline
import com.mukhammadsodikh.uz.qalam.ui.components.IosIconSquare
import com.mukhammadsodikh.uz.qalam.ui.components.T
import com.mukhammadsodikh.uz.qalam.ui.components.Txt
import com.mukhammadsodikh.uz.qalam.ui.components.headerSpace
import com.mukhammadsodikh.uz.qalam.ui.components.plainClick
import com.mukhammadsodikh.uz.qalam.ui.components.softShadow
import com.mukhammadsodikh.uz.qalam.ui.components.staggerIn
import com.mukhammadsodikh.uz.qalam.ui.theme.DesignStyle
import com.mukhammadsodikh.uz.qalam.ui.components.rememberTick
import com.mukhammadsodikh.uz.qalam.ui.components.tilt3d
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.util.Cat
import com.mukhammadsodikh.uz.qalam.util.Fmt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private fun sums(list: List<Expense>): List<Pair<String, Double>> =
    list.groupBy { it.currency }.map { (c, l) -> c to l.sumOf { it.amount } }.sortedByDescending { it.second }

@Composable
fun ExpensesScreen(
    expenses: List<Expense>,
    currentCurrency: String,
    budgets: Map<String, Double>,
    onOpen: (Expense) -> Unit,
    onDelete: (Expense) -> Unit,
    onCollapse: (Boolean) -> Unit
) {
    val lang = LocalLang.current
    val c = Ios.colors
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val state = rememberLazyListState()
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 30 }
            .distinctUntilChanged().collect { onCollapse(it) }
    }

    val monthSums = remember(expenses) { sums(expenses.filter { YearMonth.from(Fmt.localDate(it.date)) == ym }) }
    val todaySums = remember(expenses) { sums(expenses.filter { Fmt.localDate(it.date) == today }) }
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(expenses, query, lang) {
        val q = query.trim()
        val shown = if (q.isEmpty()) expenses else expenses.filter {
            it.title.contains(q, true) || Cat.from(it.cat).label.get(lang).contains(q, true) ||
                Fmt.plain(it.amount).contains(q) || it.currency.contains(q, true)
        }
        shown.sortedByDescending { it.date }.groupBy { Fmt.localDate(it.date) }.toList()
    }
    val todayLabel = L.today.t()
    val yesterdayLabel = L.yesterday.t()

    LazyColumn(
        Modifier.fillMaxSize(), state = state,
        contentPadding = PaddingValues(top = headerSpace(), bottom = 150.dp)
    ) {
        item(key = "hero") {
            val main = monthSums.firstOrNull()?.first ?: currentCurrency
            HeroCard(monthSums, todaySums, currentCurrency, budgets[main])
        }
        if (expenses.isNotEmpty()) {
            item(key = "search") {
                IosInput(
                    query, { query = it }, L.searchSpending.t(),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp), leading = Icons.Rounded.Search, clearable = true
                )
            }
        }
        if (groups.isEmpty()) {
            item(key = "empty") {
                if (expenses.isEmpty()) EmptyHint(Icons.Rounded.AccountBalanceWallet, L.noExpenses.t(), L.noExpensesHint.t(), Modifier.padding(top = 24.dp))
                else EmptyHint(Icons.Rounded.Search, L.noResults.t(), "", Modifier.padding(top = 24.dp))
            }
        }
        groups.forEachIndexed { gi, (date, list) ->
            item(key = "g" + date.toString()) {
                val label = when (date) {
                    today -> todayLabel
                    today.minusDays(1) -> yesterdayLabel
                    else -> Fmt.dateOf(date, lang)
                }
                Column(Modifier.fillMaxWidth().staggerIn(gi.coerceAtMost(6), 40L)) {
                    Row(Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 22.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(label, T.footnoteSemi, c.label2, Modifier.weight(1f), maxLines = 1)
                        Txt(
                            sums(list).joinToString("  ·  ") { Fmt.money(it.second, it.first) },
                            T.footnote, c.label2, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    GroupedCard {
                        list.forEachIndexed { i, e ->
                            if (i > 0) Hairline(62.dp)
                            SwipeToDelete(onDelete = { onDelete(e) }) { ExpenseRow(e) { onOpen(e) } }
                        }
                    }
                }
            }
        }
    }
}

/** Wallet-style card: gradient, sheen, springy 3D tilt, optional budget meter. */
@Composable
private fun HeroCard(month: List<Pair<String, Double>>, todaySums: List<Pair<String, Double>>, currentCurrency: String, budget: Double?) {
    val c = Ios.colors
    val shape = RoundedCornerShape(30.dp)
    val main = month.firstOrNull() ?: (currentCurrency to 0.0)
    val ratio = if (budget != null && budget > 0) (main.second / budget).toFloat() else 0f
    val bar by animateFloatAsState(ratio.coerceIn(0f, 1f), spring(dampingRatio = 0.8f, stiffness = 100f), label = "budget")
    Box(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .heightIn(min = 196.dp)
            .tilt3d(9f, 0.985f)
            .then(
                when (c.style) {
                    DesignStyle.GLASS -> Modifier.shadow(26.dp, shape, ambientColor = c.accent, spotColor = c.accent)
                    DesignStyle.NEU -> Modifier
                        .softShadow(c.shadowDark, 9.dp, 9.dp, 22.dp, shape, 0.6f)
                        .softShadow(c.shadowLight, (-9).dp, (-9).dp, 22.dp, shape, if (c.dark) 0.4f else 0.95f)
                    DesignStyle.CLAY -> Modifier.softShadow(lerp(c.accent, Color.Black, 0.3f), 0.dp, 14.dp, 32.dp, shape, 0.55f)
                    DesignStyle.SKEU -> Modifier.softShadow(Color.Black, 0.dp, 6.dp, 18.dp, shape, 0.5f)
                }
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(lerp(c.accent, Color.White, 0.22f), c.accent, lerp(c.accent, Color.Black, 0.5f))))
            .drawBehind {
                val ring = Stroke(1.2.dp.toPx())
                for (k in 1..4) {
                    drawCircle(Color.White.copy(alpha = 0.10f), radius = size.minDimension * (0.35f + 0.28f * k), center = Offset(size.width * 1.0f, size.height * -0.05f), style = ring)
                }
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                        start = Offset.Zero, end = Offset(size.width * 0.7f, size.height * 0.8f)
                    )
                )
            }
            .drawBehind {
                when (c.style) {
                    DesignStyle.CLAY -> {
                        drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent), center = Offset(size.width * 0.2f, size.height * 0.12f), radius = size.width * 0.7f))
                        drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f)), start = Offset(size.width * 0.4f, size.height * 0.4f), end = Offset(size.width, size.height)))
                    }
                    DesignStyle.SKEU -> {
                        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent), startY = 0f, endY = size.height * 0.45f), size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.45f))
                        drawRoundRect(
                            Color.White.copy(alpha = 0.55f), topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(size.width - 20.dp.toPx(), size.height - 20.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx()),
                            style = Stroke(1.6.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                        )
                    }
                    else -> {}
                }
            }
            .padding(22.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt("Qalam", T.footnoteSemi, Color.White.copy(alpha = 0.85f), Modifier.weight(1f))
                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(22.dp))
            Txt(L.thisMonth.t(), T.footnote, Color.White.copy(alpha = 0.78f))
            Spacer(Modifier.height(2.dp))
            CountUp(main.second, main.first, T.display, Color.White)
            month.drop(1).forEach {
                Txt(Fmt.money(it.second, it.first), T.headline, Color.White.copy(alpha = 0.9f))
            }
            Spacer(Modifier.height(16.dp))
            if (budget != null && budget > 0) {
                Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth(bar.coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(if (ratio > 1f) Color(0xFFFF453A) else Color.White))
                }
                Spacer(Modifier.height(6.dp))
                val remaining = budget - main.second
                Txt(
                    Fmt.money(kotlin.math.abs(remaining), main.first) + " " + (if (remaining >= 0) L.left.t() else L.over.t()),
                    T.footnoteSemi, Color.White.copy(alpha = 0.92f)
                )
            } else {
                val todayText = if (todaySums.isEmpty()) Fmt.money(0.0, main.first) else todaySums.joinToString("  ·  ") { Fmt.money(it.second, it.first) }
                Txt(L.today.t() + "  " + todayText, T.footnoteSemi, Color.White.copy(alpha = 0.92f))
            }
        }
    }
}

@Composable
private fun ExpenseRow(e: Expense, onClick: () -> Unit) {
    val c = Ios.colors
    val cat = Cat.from(e.cat)
    Row(
        Modifier.fillMaxWidth().background(c.card).plainClick(onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconSquare(cat.icon, cat.color, 36.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Txt(e.title.ifBlank { cat.label.t() }, T.body, c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Txt(cat.label.t() + " · " + Fmt.time(e.date), T.footnote, c.label2, maxLines = 1)
        }
        Txt("−" + Fmt.money(e.amount, e.currency), T.headline, c.label, maxLines = 1)
    }
}

/** iOS-style swipe-left-to-delete. */
@Composable
private fun SwipeToDelete(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val c = Ios.colors
    val scope = rememberCoroutineScope()
    val tick = rememberTick()
    val off = remember { Animatable(0f) }
    var w by remember { mutableIntStateOf(1) }
    Box(Modifier.fillMaxWidth().onSizeChanged { w = it.width.coerceAtLeast(1) }) {
        Box(Modifier.matchParentSize().background(c.red), contentAlignment = Alignment.CenterEnd) {
            Icon(
                Icons.Rounded.Delete, null, tint = Color.White,
                modifier = Modifier.padding(end = 26.dp).size(24.dp).graphicsLayer { alpha = (-off.value / 90f).coerceIn(0f, 1f) }
            )
        }
        Box(
            Modifier
                .offset { IntOffset(off.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { d -> scope.launch { off.snapTo((off.value + d).coerceIn(-w.toFloat(), 0f)) } },
                    onDragStopped = { v ->
                        if (off.value < -w * 0.42f || v < -2400f) {
                            off.animateTo(-w.toFloat(), tween(180))
                            tick()
                            onDelete()
                        } else {
                            off.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
                        }
                    }
                )
        ) { content() }
    }
}
