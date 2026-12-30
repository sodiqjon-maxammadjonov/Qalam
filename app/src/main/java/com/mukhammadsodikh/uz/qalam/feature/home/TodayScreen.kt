package com.mukhammadsodikh.uz.qalam.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.recentEntries
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Badge
import com.mukhammadsodikh.uz.qalam.presentation.components.BillRow
import com.mukhammadsodikh.uz.qalam.presentation.components.Brand
import com.mukhammadsodikh.uz.qalam.presentation.components.Empty
import com.mukhammadsodikh.uz.qalam.presentation.components.EntryLine
import com.mukhammadsodikh.uz.qalam.presentation.components.Hero
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.MonthTile
import com.mukhammadsodikh.uz.qalam.presentation.components.NoteRow
import com.mukhammadsodikh.uz.qalam.presentation.components.NotificationBell
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx

@Composable
fun Ui.Today() {
    val notesOnly = p.mode == "notebook"
    PageColumn {
        Line(Modifier.fillMaxWidth(), 4) {
            Box(Modifier.weight(1f)) { Brand() }
            Round("search", "search") { go("search") }
            NotificationBell()
            Round("settings", "settings") { go("settings") }
        }
        Hero(notes = notesOnly)
        p.blocks
            .filterNot { it in p.hidden }
            .forEach { key ->
                when (key) {
                    "month" -> if (!notesOnly) MonthTile()
                    "recent" ->
                        if (!notesOnly) {
                            val recent =
                                remember(d.entries) { d.entries.recentEntries() }
                            Section(key, "viewAll") { go("history") }
                            if (recent.isEmpty())
                                Empty("wallet", "firstTx", "expense") {
                                    go("entry", seed = b.entry())
                                }
                            else Panel(gap = 1, pad = 12) { recent.forEach { EntryLine(it) } }
                        }
                    "fromNotes" -> {
                        val notes =
                            remember(d) {
                                d.notes
                                    .filter { it.active }
                                    .sortedWith(
                                        compareByDescending<Note> { it.pinned }
                                            .thenByDescending { it.updated }
                                    )
                                    .take(if (notesOnly) 4 else 2)
                            }
                        Section(key, "all") { b.root("notes") }
                        if (notes.isEmpty())
                            Panel(pad = 0, click = { go("write") }) {
                                Art(2, Modifier.fillMaxWidth().height(104.dp))
                                Line(Modifier.padding(14.dp)) {
                                    Tx(t("firstNote"), 14, true, m = Modifier.weight(1f))
                                    Badge("plus")
                                }
                            }
                        else Panel(gap = 5, pad = 12) { notes.forEach { NoteRow(it) } }
                    }
                    "upcoming" ->
                        if (d.bills.isNotEmpty() && !notesOnly) {
                            Section(key, "calendar") { go("calendar") }
                            Panel { d.bills.sortedBy { it.date }.take(3).forEach { BillRow(it) } }
                        }
                }
            }
    }
}
