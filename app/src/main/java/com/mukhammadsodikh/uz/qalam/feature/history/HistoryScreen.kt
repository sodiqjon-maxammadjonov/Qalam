package com.mukhammadsodikh.uz.qalam.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.domain.history.HistoryFilter
import com.mukhammadsodikh.uz.qalam.domain.history.HistoryResults
import com.mukhammadsodikh.uz.qalam.domain.model.EXPENSE
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.Span
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.domain.model.categories
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.span
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.DateField
import com.mukhammadsodikh.uz.qalam.presentation.components.Empty
import com.mukhammadsodikh.uz.qalam.presentation.components.EntryLine
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.NoteRow
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Pick
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.categoryIcon
import com.mukhammadsodikh.uz.qalam.presentation.state.Page
import kotlinx.coroutines.*

@Composable
fun Ui.History(page: Page) {
    var q by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(page.ref.ifBlank { "all" }) }
    var currency by rememberSaveable { mutableStateOf("all") }
    var category by rememberSaveable { mutableStateOf("all") }
    var current by rememberSaveable { mutableStateOf("allTime") }
    var sort by rememberSaveable { mutableStateOf("newest") }
    var start by rememberSaveable { mutableLongStateOf(today.withDayOfMonth(1).millis()) }
    var end by rememberSaveable { mutableLongStateOf(today.millis()) }
    var filters by rememberSaveable { mutableStateOf(false) }
    val book = d
    val labels = remember(t) { categories.associateWith { t(it) } }
    val period = when (current) {
        "allTime" -> Span(Long.MIN_VALUE, Long.MAX_VALUE)
        "range" -> Span(start, end.local().toLocalDate().plusDays(1).millis())
        else -> span(current, today, p.sunday)
    }
    val filter = HistoryFilter(page.key == "search", mode, currency, category, period, sort)
    // Keep typed text responsive and discard obsolete computations if the query changes.
    var results by remember(book, filter, labels, q) { mutableStateOf<HistoryResults?>(null) }
    LaunchedEffect(book, filter, labels, q) {
        val query = q
        results = withContext(Dispatchers.Default) { filter.find(book, query, labels) }
    }
    val notes = results?.notes.orEmpty()
    val entries = results?.entries.orEmpty()
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Head(page.key) {
                Round("slidershorizontal", "filter", if (filters) link else fg) {
                    filters = !filters
                }
            }
            Field(q, "searchHint") { q = it }
            Spacer(Modifier.height(12.dp))
            if (p.mode != "notebook")
                Tabs(
                    listOf("all") +
                        (if (page.key == "search") listOf("notes") else emptyList()) +
                        listOf(EXPENSE, INCOME, TRANSFER),
                    mode,
                ) {
                    mode = it
                }
        }
        if (filters && p.mode != "notebook")
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Tabs(listOf("allTime", "day", "week", "month", "year", "range"), current) {
                        current = it
                    }
                    if (current == "range") {
                        DateField(start, "from", false) { start = it }
                        DateField(end, "to", false) { end = it }
                    }
                    Pick(
                        "currency",
                        currency,
                        remember(book.entries) { listOf("all") + book.entries.map { it.currency }.distinct() },
                        "coins",
                    ) {
                        currency = it
                    }
                    Pick(
                        "category",
                        category,
                        listOf("all") + categories + d.custom,
                        "tags",
                        { if (it == "all") t("all") else cat(it) },
                        optionIcon = ::categoryIcon,
                    ) {
                        category = it
                    }
                    Tabs(listOf("newest", "oldest", "larger"), sort) { sort = it }
                }
            }
        if (results == null) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        else if (notes.isEmpty() && entries.isEmpty()) item { Empty("search", "nothing") }
        items(notes, { "n" + it.id }) { Panel(pad = 12) { NoteRow(it) } }
        items(entries, { "t" + it.id }) { Panel(pad = 10) { EntryLine(it) } }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
