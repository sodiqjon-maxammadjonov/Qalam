package com.mukhammadsodikh.uz.qalam.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.data.Expense
import com.mukhammadsodikh.uz.qalam.i18n.L
import com.mukhammadsodikh.uz.qalam.i18n.LocalLang
import com.mukhammadsodikh.uz.qalam.i18n.Str
import com.mukhammadsodikh.uz.qalam.i18n.t
import com.mukhammadsodikh.uz.qalam.ui.components.CountUp
import com.mukhammadsodikh.uz.qalam.ui.components.EmptyHint
import com.mukhammadsodikh.uz.qalam.ui.components.GroupedCard
import com.mukhammadsodikh.uz.qalam.ui.components.Hairline
import com.mukhammadsodikh.uz.qalam.ui.components.IosIconSquare
import com.mukhammadsodikh.uz.qalam.ui.components.IosSegmented
import com.mukhammadsodikh.uz.qalam.ui.components.SectionLabel
import com.mukhammadsodikh.uz.qalam.ui.components.T
import com.mukhammadsodikh.uz.qalam.ui.components.Txt
import com.mukhammadsodikh.uz.qalam.ui.components.bounceClick
import com.mukhammadsodikh.uz.qalam.ui.components.headerSpace
import com.mukhammadsodikh.uz.qalam.ui.components.cardSurface
import com.mukhammadsodikh.uz.qalam.ui.components.plainClick
import com.mukhammadsodikh.uz.qalam.ui.components.staggerIn
import com.mukhammadsodikh.uz.qalam.ui.components.rememberTick
import com.mukhammadsodikh.uz.qalam.ui.components.tilt3d
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.util.Cat
import com.mukhammadsodikh.uz.qalam.util.Fmt
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private data class Span(val start: LocalDate, val end: LocalDate, val label: String)

private fun spanOf(period: Int, offset: Int, today: LocalDate, locale: Locale): Span = when (period) {
    0 -> {
        val d = today.plusDays(offset.toLong())
        Span(d, d.plusDays(1), d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)))
    }
    1 -> {
        val ym = YearMonth.from(today).plusMonths(offset.toLong())
        Span(ym.atDay(1), ym.plusMonths(1).atDay(1), ym.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)))
    }
    else -> {
        val y = today.year + offset
        Span(LocalDate.of(y, 1, 1), LocalDate.of(y + 1, 1, 1), y.toString())
    }
}

private fun inSpan(list: List<Expense>, s: Span): List<Expense> =
    list.filter { val d = Fmt.localDate(it.date); !d.isBefore(s.start) && d.isBefore(s.end) }

@Composable
fun StatsScreen(
    expenses: List<Expense>,
    currentCurrency: String,
    budgets: Map<String, Double>,
    onEditBudget: (String) -> Unit,
    onCollapse: (Boolean) -> Unit
) {
    val c = Ios.colors
    val lang = LocalLang.current
    val locale = remember(lang) { Locale.forLanguageTag(lang) }
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    val scroll = rememberScrollState()
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.value > 30 }.distinctUntilChanged().collect { onCollapse(it) }
    }

    var period by rememberSaveable { mutableIntStateOf(1) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var selBar by remember(period, offset) { mutableIntStateOf(-1) }

    val span = remember(period, offset, lang) { spanOf(period, offset, today, locale) }
    val prevSpan = remember(period, offset, lang) { spanOf(period, offset - 1, today, locale) }
    val inRange = remember(expenses, span) { inSpan(expenses, span) }
    val prevRange = remember(expenses, prevSpan) { inSpan(expenses, prevSpan) }
    val sums = remember(inRange) {
        inRange.groupBy { it.currency }.map { (cur, l) -> cur to l.sumOf { it.amount } }.sortedByDescending { it.second }
    }
    val cur = picked?.takeIf { p -> sums.any { it.first == p } } ?: sums.firstOrNull()?.first ?: currentCurrency
    val items = remember(inRange, cur) { inRange.filter { it.currency == cur } }
    val total = items.sumOf { it.amount }
    val prevTotal = remember(prevRange, cur) { prevRange.filter { it.currency == cur }.sumOf { it.amount } }
    val delta = if (prevTotal > 0.0) ((total - prevTotal) / prevTotal * 100.0).toInt() else null

    val bucketCount = when (period) {
        0 -> 24
        1 -> ChronoUnit.DAYS.between(span.start, span.end).toInt()
        else -> 12
    }
    val buckets = remember(items, period, span) {
        val arr = DoubleArray(bucketCount)
        items.forEach { e ->
            val z = Instant.ofEpochMilli(e.date).atZone(zone)
            val i = when (period) {
                0 -> z.hour
                1 -> z.dayOfMonth - 1
                else -> z.monthValue - 1
            }
            if (i in 0 until bucketCount) arr[i] += e.amount
        }
        arr.toList()
    }
    fun barName(i: Int): String = when (period) {
        0 -> i.toString().padStart(2, '0') + ":00"
        1 -> span.start.plusDays(i.toLong()).format(DateTimeFormatter.ofPattern("d MMM", locale))
        else -> Month.of(i + 1).getDisplayName(TextStyle.FULL_STANDALONE, locale)
    }
    val axis = remember(period, bucketCount, lang) {
        List(bucketCount) { i ->
            when (period) {
                0 -> if (i % 6 == 0) i.toString().padStart(2, '0') else null
                1 -> if (i == 0 || (i + 1) % 7 == 0) (i + 1).toString() else null
                else -> Month.of(i + 1).getDisplayName(TextStyle.SHORT_STANDALONE, locale).take(3)
            }
        }
    }

    val elapsed: Long = when {
        period == 0 -> 1L
        today.isBefore(span.start) -> ChronoUnit.DAYS.between(span.start, span.end)
        today.isBefore(span.end) -> ChronoUnit.DAYS.between(span.start, today) + 1
        else -> ChronoUnit.DAYS.between(span.start, span.end)
    }.coerceAtLeast(1L)
    val avg = total / elapsed
    val daysTotal = ChronoUnit.DAYS.between(span.start, span.end)
    val forecast = if (period == 1 && offset == 0) avg * daysTotal else null
    val byCat = remember(items) {
        items.groupBy { Cat.from(it.cat) }.map { (k, l) -> k to l.sumOf { it.amount } }.sortedByDescending { it.second }
    }
    val spentDays = remember(inRange) { inRange.map { Fmt.localDate(it.date) }.toSet() }
    val noSpend = if (period >= 1) (0 until elapsed.toInt()).count { !spentDays.contains(span.start.plusDays(it.toLong())) } else null
    val budget = budgets[cur]

    Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(top = headerSpace(), bottom = 150.dp)) {
        IosSegmented(
            listOf(L.day.t(), L.month.t(), L.year.t()), period,
            { period = it; offset = 0 },
            Modifier.padding(horizontal = 16.dp)
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val tick = rememberTick()
            Box(Modifier.size(44.dp).bounceClick { tick(); offset-- }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronLeft, null, tint = c.accent)
            }
            AnimatedContent(
                targetState = span.label, modifier = Modifier.weight(1f),
                transitionSpec = { (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) },
                label = "period"
            ) { txt -> Txt(txt, T.headline, c.label, Modifier.fillMaxWidth(), maxLines = 1, align = TextAlign.Center) }
            Box(
                Modifier.size(44.dp).then(if (offset < 0) Modifier.bounceClick { tick(); offset++ } else Modifier),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.ChevronRight, null, tint = if (offset < 0) c.accent else c.label3) }
        }

        if (inRange.isEmpty()) {
            EmptyHint(Icons.Rounded.BarChart, L.noDataPeriod.t(), "", Modifier.padding(top = 40.dp))
        } else {
            // ---- total
            Column(Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Txt(L.totalSpent.t(), T.footnote, c.label2)
                CountUp(total, cur, T.display, c.label)
                if (delta != null) {
                    val up = delta > 0
                    val col = if (up) c.red else c.green
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(
                            (if (up) "▲ " else "▼ ") + kotlin.math.abs(delta) + "%",
                            T.footnoteSemi, col,
                            Modifier.clip(CircleShape).background(col.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                        Txt("  " + L.vsPrev.t(), T.footnote, c.label2, maxLines = 1)
                    }
                }
                if (sums.size > 1) {
                    Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sums.take(6).forEach { (code, _) ->
                            val sel = code == cur
                            val bg by animateColorAsState(if (sel) c.accent else c.fill, label = "pill")
                            Txt(
                                code, T.footnoteSemi, if (sel) Color.White else c.label,
                                Modifier.clip(CircleShape).background(bg).plainClick { picked = code }.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // ---- budget (month view only)
            if (period == 1) {
                Box(Modifier.staggerIn(1)) { BudgetCard(total, budget, cur, offset == 0) { onEditBudget(cur) } }
            }

            // ---- smart insights
            SectionLabel(L.insights.t())
            val tiles = buildList<Triple<androidx.compose.ui.graphics.vector.ImageVector, Pair<Color, String>, String>> {
                if (forecast != null) add(Triple(Icons.Rounded.TrendingUp, c.accent to L.forecast.t(), Fmt.money(forecast, cur)))
                add(Triple(Icons.Rounded.Savings, c.green to (L.avgPerDay.t()), Fmt.money(avg, cur)))
                byCat.firstOrNull()?.let { add(Triple(it.first.icon, it.first.color to L.topCategory.t(), it.first.label.t())) }
                if (noSpend != null) add(Triple(Icons.Rounded.EmojiEvents, c.orange to L.noSpendDays.t(), noSpend.toString()))
                add(Triple(Icons.Rounded.AutoAwesome, Color(0xFFBF5AF2) to L.biggest.t(), Fmt.money(items.maxOfOrNull { it.amount } ?: 0.0, cur)))
            }
            tiles.chunked(2).forEachIndexed { ti, pair ->
                Row(Modifier.staggerIn(2 + ti).padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (icon, meta, value) -> InsightTile(icon, meta.first, meta.second, value, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // ---- trend
            SectionLabel(L.trend.t())
            Column(
                Modifier.staggerIn(5).padding(horizontal = 16.dp).fillMaxWidth().cardSurface(RoundedCornerShape(22.dp)).padding(16.dp)
            ) {
                val head = if (selBar in buckets.indices) barName(selBar) + " · " + Fmt.money(buckets[selBar], cur) else Fmt.money(buckets.maxOrNull() ?: 0.0, cur) + " ↑"
                Txt(head, T.subheadSemi, if (selBar >= 0) c.accent else c.label2, maxLines = 1)
                Spacer(Modifier.height(12.dp))
                BarChart(buckets, axis, selBar) { selBar = if (selBar == it) -1 else it }
            }

            // ---- heatmap (month)
            if (period == 1) {
                SectionLabel(L.heatmap.t())
                Box(Modifier.staggerIn(6)) { Heatmap(span.start, buckets, locale, if (offset == 0) today else null) }
            }

            // ---- donut
            SectionLabel(L.byCategory.t())
            Box(Modifier.staggerIn(7)) { Donut(byCat, cur, total) }
            GroupedCard(Modifier.padding(top = 12.dp)) {
                byCat.forEachIndexed { i, (cat, v) ->
                    if (i > 0) Hairline(62.dp)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        IosIconSquare(cat.icon, cat.color, 34.dp)
                        Txt(cat.label.t(), T.body, c.label, Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1)
                        Column(horizontalAlignment = Alignment.End) {
                            Txt(Fmt.money(v, cur), T.subheadSemi, c.label, maxLines = 1)
                            Txt((v / total * 100).toInt().toString() + "%", T.caption, c.label2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightTile(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, label: String, value: String, modifier: Modifier) {
    val c = Ios.colors
    Column(modifier.cardSurface(RoundedCornerShape(20.dp)).padding(14.dp)) {
        IosIconSquare(icon, color, 30.dp)
        Spacer(Modifier.height(10.dp))
        Txt(label, T.footnote, c.label2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Txt(value, T.headline, c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BudgetCard(total: Double, budget: Double?, code: String, isCurrent: Boolean, onEdit: () -> Unit) {
    val c = Ios.colors
    val tick = rememberTick()
    val ratio = if (budget != null && budget > 0) (total / budget).toFloat() else 0f
    val f by animateFloatAsState(ratio.coerceIn(0f, 1f), spring(dampingRatio = 0.85f, stiffness = 110f), label = "bud")
    val col = when {
        ratio >= 1f -> c.red
        ratio >= 0.8f -> c.orange
        else -> c.green
    }
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
            .cardSurface(RoundedCornerShape(22.dp)).bounceClick { tick(); onEdit() }.padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt(L.budget.t(), T.subheadSemi, c.label, Modifier.weight(1f))
            Txt(if (budget == null) L.setBudget.t() else Fmt.money(budget, code), T.subheadSemi, c.accent, maxLines = 1)
        }
        if (budget != null) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.fill)) {
                Box(Modifier.fillMaxWidth(f.coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(lerp(col, Color.White, 0.25f), col))))
            }
            Spacer(Modifier.height(8.dp))
            val rest = budget - total
            Txt(
                Fmt.money(kotlin.math.abs(rest), code) + " " + (if (rest >= 0) L.left.t() else L.over.t()) + " · " + (ratio * 100).toInt() + "%",
                T.footnote, if (rest >= 0) c.label2 else c.red
            )
        }
    }
}

@Composable
private fun BarChart(values: List<Double>, axis: List<String?>, selected: Int, onSelect: (Int) -> Unit) {
    val c = Ios.colors
    val maxV = (values.maxOrNull() ?: 0.0).coerceAtLeast(1e-9)
    val peak = values.indexOf(values.maxOrNull())
    Box(Modifier.fillMaxWidth().height(150.dp)) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            for (k in 0..3) {
                val y = size.height * k / 3f
                drawLine(c.separator, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.6.dp.toPx())
            }
        }
        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            values.forEachIndexed { i, v ->
                val f by animateFloatAsState((v / maxV).toFloat(), spring(dampingRatio = 0.65f, stiffness = 130f), label = "bar")
                val hot = if (selected >= 0) i == selected else (v > 0 && i == peak)
                Box(Modifier.weight(1f).fillMaxHeight().plainClick { onSelect(i) }, contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(f.coerceIn(0.015f, 1f))
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (hot) Brush.verticalGradient(listOf(lerp(c.accent, Color.White, 0.3f), c.accent))
                                else Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.40f), c.accent.copy(alpha = 0.22f)))
                            )
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth()) {
        axis.forEach { l -> Txt(l.orEmpty(), T.caption, c.label2, Modifier.weight(1f), maxLines = 1, align = TextAlign.Center) }
    }
}

@Composable
private fun Heatmap(start: LocalDate, perDay: List<Double>, locale: Locale, today: LocalDate?) {
    val c = Ios.colors
    val maxV = (perDay.maxOrNull() ?: 0.0).coerceAtLeast(1e-9)
    val lead = start.dayOfWeek.value - 1
    val cells = lead + perDay.size
    val rows = (cells + 6) / 7
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().cardSurface(RoundedCornerShape(22.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (d in 1..7) {
                Txt(DayOfWeek.of(d).getDisplayName(TextStyle.NARROW, locale), T.caption, c.label2, Modifier.weight(1f), align = TextAlign.Center)
            }
        }
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0 until 7) {
                    val idx = r * 7 + col - lead
                    if (idx !in perDay.indices) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val v = perDay[idx]
                        val isToday = today != null && start.plusDays(idx.toLong()) == today
                        val a = if (v <= 0.0) 0f else (0.22f + 0.78f * (v / maxV).toFloat())
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (v <= 0.0) c.fill else c.accent.copy(alpha = a))
                                .then(if (isToday) Modifier.border(1.5.dp, c.label, RoundedCornerShape(9.dp)) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Txt((idx + 1).toString(), T.caption, if (v > 0.0 && a > 0.55f) Color.White else c.label2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Donut(byCat: List<Pair<Cat, Double>>, code: String, total: Double) {
    val c = Ios.colors
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(byCat) {
        sweep.snapTo(0f)
        sweep.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                val stroke = 26.dp.toPx()
                val box = Size(size.width - stroke, size.height - stroke)
                val tl = Offset(stroke / 2f, stroke / 2f)
                drawArc(c.fill, 0f, 360f, false, tl, box, style = Stroke(stroke))
                var start = -90f
                val gap = if (byCat.size > 1) 3f else 0f
                byCat.forEach { (cat, v) ->
                    val full = (v / total).toFloat() * 360f
                    val sw = ((full - gap) * sweep.value).coerceAtLeast(0f)
                    drawArc(cat.color, start, sw, false, tl, box, style = Stroke(stroke, cap = StrokeCap.Round))
                    start += full
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Txt(byCat.firstOrNull()?.first?.label?.t().orEmpty(), T.footnote, c.label2, maxLines = 1)
                Txt(((byCat.firstOrNull()?.second ?: 0.0) / total * 100).toInt().toString() + "%", T.title1, c.label)
            }
        }
    }
}
