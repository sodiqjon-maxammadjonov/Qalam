package com.mukhammadsodikh.uz.qalam.feature.notes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.span
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Chip
import com.mukhammadsodikh.uz.qalam.presentation.components.Empty
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx

internal fun List<Note>.folders(): List<String> =
    asSequence().filterNot { it.locked }.map { it.folder }.filter { it.isNotBlank() }.distinct().toList()

@Composable
fun Ui.Notes() {
    var filter by rememberSaveable { mutableStateOf("all") }
    var folder by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf(false) }
    val folders = remember(d.notes) { d.notes.folders() }
    val linked = if (filter == "linked") d.entries else null
    val result =
        remember(d.notes, linked, filter, folder, p.sort, t) {
            val sorted =
                d.notes.filter { n ->
                    (folder.isBlank() || !n.locked && n.folder == folder) &&
                        when (filter) {
                            "archive" -> n.archived && n.trash == 0L
                            "trash" -> n.trash > 0
                            "lists" -> n.active && !n.locked && n.tasks.isNotEmpty()
                            "linked" ->
                                n.active &&
                                    !n.locked &&
                                    (n.plan > zero || d.linkedEntries(n.id).isNotEmpty())
                            "pinned" -> n.active && n.pinned
                            else -> n.active
                        }
                }
            (when (p.sort) {
                    "az" -> sorted.sortedBy { label(it) }
                    "oldest" -> sorted.sortedBy { it.updated }
                    else -> sorted.sortedByDescending { it.updated }
                })
                .sortedByDescending { it.pinned }
        }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val count =
            when {
                maxWidth > 650.dp -> 3
                maxWidth < 300.dp || LocalDensity.current.fontScale > 1.3f -> 1
                else -> 2
            }
        val lead = result.firstOrNull()?.takeIf { it.pinned || it.cover > 0 }
        val full = StaggeredGridItemSpan.FullLine
        val start = if (lead == null) 0 else 1
        // Each column advances independently. A one-line note should not leave a hole
        // beneath it just because the adjacent note contains a checklist or long body.
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(count),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalItemSpacing = 12.dp,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            item(key = "heading", span = full) {
                Column {
                    Head("notes", false) {
                        Round("search", "search") { go("search") }
                        Round("slidershorizontal", "filter") { detail = !detail }
                    }
                    Spacer(Modifier.height(9.dp))
                    Tabs(
                        listOf("all", "lists") +
                            (if (p.mode == "notebook") emptyList() else listOf("linked")) +
                            listOf("archive", "trash", "pinned"),
                        filter,
                    ) {
                        filter = it
                        folder = ""
                    }
                }
            }
            if (detail)
                item(key = "sort", span = full) {
                    Tabs(listOf("newest", "oldest", "az"), p.sort) { b.pref(p.copy(sort = it)) }
                }
            if (folders.isNotEmpty())
                item(key = "folders", span = full) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "") { Chip(t("all"), folder.isEmpty(), "folder") { folder = "" } }
                        items(folders.size, key = { folders[it] }) { index ->
                            val name = folders[index]
                            Chip(name, name == folder, "folder") { folder = name }
                        }
                    }
                }
            if (filter == "trash") item(key = "trash", span = full) { Tx(t("trashHint"), 13, c = sub) }
            if (result.isEmpty())
                item(key = "empty", span = full) {
                    Empty(
                        "notebooktext",
                        if (filter == "all") "firstNote" else "empty",
                        "newNote",
                    ) {
                        go("write")
                    }
                }
            if (lead != null) item(key = "note-" + lead.id, span = full) { NoteCard(lead, true) }
            items(
                count = result.size - start,
                key = { "note-" + result[it + start].id },
                contentType = { "note" },
            ) { index ->
                NoteCard(result[index + start], false)
            }
        }
    }
}
