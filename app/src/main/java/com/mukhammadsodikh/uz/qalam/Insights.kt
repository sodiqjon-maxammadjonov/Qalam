package com.mukhammadsodikh.uz.qalam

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.*

@Composable
fun Ui.PeriodNavigation(label: String, prev: () -> Unit, next: () -> Unit) {
    Line {
        Round("chevronleft", "previous", action = prev)
        Tx(label, 16, true, m = Modifier.weight(1f), center = true)
        Round("chevronright", "next", action = next)
    }
}

internal fun statsGroup(metric: String, preferred: String): String =
    if (metric == "flow" && preferred == "byNote") "byCategory" else preferred

@Composable
fun Ui.Stats() {
    var period by rememberSaveable { mutableStateOf("month") }
    var delta by rememberSaveable { mutableLongStateOf(0) }
    var metric by rememberSaveable { mutableStateOf("expenses") }
    var preference by rememberSaveable { mutableStateOf("byCategory") }
    val group = statsGroup(metric, preference)
    val current = today.shift(period, delta)
    val span = span(period, current, p.sunday)
    val previous = span(period, current.shift(period, -1), p.sunday)
    val list = remember(d, span) { d.transactions(span) }
    val income = metric == "income"
    val net = metric == "flow"
    fun number(e: Entry) =
        when (metric) {
            "flow" -> e.earning - e.cost
            "income" -> e.earning
            else -> e.cost
        }
    val total = remember(d, span, metric) { list.sumOf { number(it) * (d.factor(it) ?: zero) } }
    val previousList = remember(d, previous) { d.transactions(previous) }
    val prev = remember(d, previous, metric) { previousList.sumOf { number(it) * (d.factor(it) ?: zero) } }
    val incomplete = remember(d, span, previous, metric) {
        (list.asSequence() + previousList.asSequence()).any {
            number(it).signum() != 0 && d.factor(it) == null
        }
    }
    val diff = total - prev
    val entries =
        remember(list, group, metric, d) {
            val amounts = mutableMapOf<String, BigDecimal>()
            fun add(k: String, v: BigDecimal) {
                amounts[k] = (amounts[k] ?: zero) + v
            }
            for (e in list) {
                val rate = d.factor(e)
                val value = if (net) e.earning + e.cost else number(e)
                if (value <= zero) continue
                if (group == "byCurrency") {
                    add(e.currency, number(e))
                    continue
                }
                if (rate == null) continue
                when {
                    net -> add(if (e.type == INCOME) "income" else "expenses", value * rate)
                    group == "byNote" -> add(e.note, value * rate)
                    else -> {
                        val part = e.part.num()
                        add(e.category, (value - part) * rate)
                        if (part > zero) add(e.category2, part * rate)
                    }
                }
            }
            amounts.entries.sortedByDescending { it.value }
        }
    val groupedTotal = remember(entries) { entries.sumOf { it.value } }
    val rangeTitle =
        when (period) {
            "month" -> month(current)
            "year" -> current.year.toString()
            "week" -> date(span.start, "d MMM") + " – " + date(span.end - 1)
            else -> date(span.start)
        }
    val elapsed =
        if (delta == 0L) today.toEpochDay() - span.start.local().toLocalDate().toEpochDay() + 1
        else span.days
    val avg = total.divide(elapsed.toBigDecimal(), 6, RoundingMode.HALF_UP)
    PageColumn {
        Head("stats", false) { Round("download", "export") { go("data") } }
        Tabs(listOf("day", "week", "month", "year"), period) {
            period = it
            delta = 0
        }
        PeriodNavigation(rangeTitle, { delta-- }, { delta++ })
        Tabs(listOf("expenses", "income", "flow"), metric) { metric = it }
        Panel {
            Tx(t(metric), 15, c = sub)
            Big(fmt(total), 31)
            if (list.isEmpty()) Tx(t("firstTx"), 14, c = sub)
            else if (list.any { d.factor(it) == null }) Missing()
            if (entries.isNotEmpty() && group != "byCurrency") {
                val values = entries.map { it.value }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val legend: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            entries.take(6).forEachIndexed { index, row ->
                                val label =
                                    when {
                                        net -> t(row.key)
                                        group == "byNote" -> label(d.note(row.key))
                                        else -> cat(row.key)
                                    }
                                Line(Modifier.fillMaxWidth(), 6) {
                                    Box(
                                        Modifier.size(9.dp)
                                            .clip(CircleShape)
                                            .background(palette[index % 6])
                                    )
                                    Tx(label, 13, true, m = Modifier.weight(1f), lines = 2)
                                    Box(Modifier.weight(.85f)) { Big(fmt(row.value), 14) }
                                }
                            }
                        }
                    }
                    if (maxWidth < 325.dp || LocalDensity.current.fontScale > 1.2f)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(15.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Donut(values, Modifier.size(145.dp))
                            legend()
                        }
                    else
                        Line(gap = 17) {
                            Donut(values, Modifier.fillMaxWidth(.39f).aspectRatio(1f))
                            Box(Modifier.weight(1f)) { legend() }
                        }
                }
            }
        }
        if (list.isNotEmpty()) {
            val groups =
                if (net) listOf("byCategory", "byCurrency")
                else listOf("byCategory", "byCurrency", "byNote")
            Tabs(groups, group) { preference = it }
            Panel {
                entries.forEachIndexed { i, row ->
                    val label =
                        when {
                            group == "byCurrency" -> row.key
                            net -> t(row.key)
                            group == "byNote" -> label(d.note(row.key))
                            else -> cat(row.key)
                        }
                    Line {
                        if (group == "byCategory" && !net)
                            Glyph(categoryIcon(row.key), if (dark) link else palette[i % 6], 19)
                        Tx(label, 14, true, m = Modifier.weight(1f), lines = 2)
                        Box(Modifier.weight(1f, false)) {
                            Big(fmt(row.value, if (group == "byCurrency") row.key else p.base), 15)
                        }
                    }
                    if (group != "byCurrency")
                        Meter(ratio(row.value, groupedTotal), palette[i % 6])
                }
            }
        }
        Section("compare")
        Panel {
            val series =
                remember(list, metric, d, period, span) {
                    val slots =
                        when (period) {
                            "year" -> 12
                            "month" -> current.lengthOfMonth()
                            "week" -> 7
                            else -> 24
                        }
                    val sums = MutableList(slots) { zero }
                    list.forEach { e ->
                        val date = e.date.local()
                        val i =
                            when (period) {
                                "year" -> date.monthValue - 1
                                "week" ->
                                    (date.toLocalDate().toEpochDay() -
                                            span.start.local().toLocalDate().toEpochDay())
                                        .toInt()
                                "month" -> date.dayOfMonth - 1
                                else -> date.hour
                            }
                        sums[i] += number(e) * (d.factor(e) ?: zero)
                    }
                    sums
                }
            val max = series.maxOf { it.abs() }
            Row(
                Modifier.fillMaxWidth().height(107.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                series.forEach { n ->
                    Box(
                        Modifier.weight(1f)
                            .fillMaxHeight(ratio(n.abs(), max).coerceAtLeast(.035f))
                            .clip(CircleShape)
                            .background(
                                when {
                                    n < zero -> warm
                                    n > zero -> link
                                    else -> sub.copy(.22f)
                                }
                            )
                    )
                }
            }
            Line {
                Tx(
                    date(span.start, if (period == "day") "HH:mm" else "d MMM"),
                    12,
                    c = sub,
                    m = Modifier.weight(1f),
                )
                Tx(date(span.end - 1, if (period == "day") "HH:mm" else "d MMM"), 12, c = sub)
            }
            if (incomplete) Missing()
            fun compareText() = (if (diff > zero) "+" else "") + fmt(diff)
            Cell(
                "clock",
                t("previous"),
                date(previous.start, "d MMM") + " – " + date(previous.end - 1, "d MMM"),
                purple,
                fmt(prev),
            )
            Cell(
                "chartline",
                t("difference"),
                color = if (diff >= zero) blue else orange,
                tail = compareText(),
            )
            Cell("chartcolumn", t("average"), color = leaf, tail = fmt(avg))
            if (period == "month" && delta == 0L) {
                Cell(
                    "trendingup",
                    t("forecast"),
                    t("forecastHint"),
                    orange,
                    fmt(avg * span.days.toBigDecimal()),
                )
            }
        }
        val created = d.notes.filter { it.trash == 0L && it.created in span.start until span.end }
        val tasks = created.filterNot { it.locked }.flatMap { it.tasks }
        Panel {
            Cell("notebooktext", t("notesCount"), tail = created.size.toString())
            Cell(
                "listchecks",
                t("completed"),
                color = leaf,
                tail = "${tasks.count { it.checked }} / ${tasks.size}",
            )
            Cell("wallet", t("operations"), color = purple, tail = list.size.toString())
        }
    }
}

@Composable
fun Ui.Donut(list: List<BigDecimal>, m: Modifier) {
    var start by remember(list) { mutableStateOf(false) }
    LaunchedEffect(list) { start = true }
    val f by
        animateFloatAsState(
            if (start) 1f else 0f,
            tween(if (p.animate) 580 else 0),
            label = "donut",
        )
    val angles =
        remember(list) {
            val sum = list.sumOf { it }
            FloatArray(list.size) { ratio(list[it], sum) * 360f }
        }
    Box(m, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val width = size.minDimension * .115f
            var angle = -105f
            val stroke = Stroke(width)
            angles.forEachIndexed { i, angleSize ->
                val sweep = angleSize * f
                drawArc(
                    palette[i % 6],
                    angle,
                    (sweep - if (list.size == 1) 0f else 2f).coerceAtLeast(0f),
                    false,
                    Offset(width / 2, width / 2),
                    Size(size.width - width, size.height - width),
                    style = stroke,
                )
                angle += sweep
            }
        }
        Glyph("chartpie", link, 30)
    }
}
