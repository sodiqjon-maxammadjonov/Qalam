package com.mukhammadsodikh.uz.qalam.domain.history

import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Span
import com.mukhammadsodikh.uz.qalam.domain.model.containsTerm
import com.mukhammadsodikh.uz.qalam.domain.model.num
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class HistoryResults(val notes: List<Note>, val entries: List<Entry>)

internal data class HistoryFilter(
    val search: Boolean,
    val mode: String,
    val currency: String,
    val category: String,
    val period: Span,
    val sort: String,
) {
    suspend fun find(book: Ledger, query: String, labels: Map<String, String>): HistoryResults {
        val job = currentCoroutineContext()
        val term = query.trim()
        val notes = if (search && (mode == "all" || mode == "notes"))
            book.notes.filterIndexed { index, note ->
                if (index % 256 == 0) job.ensureActive()
                note.trash == 0L && note.matches(term)
            }
        else emptyList()
        if (book.prefs.mode == "notebook" || mode == "notes") return HistoryResults(notes, emptyList())

        val found = book.entries.filterIndexed { index, e ->
            if (index % 256 == 0) job.ensureActive()
            e.date in period.start until period.end &&
                (mode == "all" || mode == e.type) &&
                (currency == "all" || currency == e.currency) &&
                (category == "all" || category == e.category || category == e.category2) &&
                (term.isEmpty() || e.matches(term) ||
                    (labels[e.category] ?: e.category).containsTerm(term) ||
                    book.account(e.account)?.name?.containsTerm(term) == true)
        }
        job.ensureActive()
        val ordered = when (sort) {
            "oldest" -> found.sortedBy { it.date }
            "larger" -> found.map { it to it.amount.num() }.sortedByDescending { it.second }.map { it.first }
            else -> found.sortedByDescending { it.date }
        }
        return HistoryResults(notes, ordered)
    }
}
