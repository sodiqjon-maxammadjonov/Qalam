package com.mukhammadsodikh.uz.qalam.feature.notes

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.Manrope
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.core.i18n.title
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Item
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.id
import com.mukhammadsodikh.uz.qalam.domain.model.noteSpending
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plainText
import com.mukhammadsodikh.uz.qalam.domain.model.ratio
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.deleteRecord
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.AttachmentRow
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Chip
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.EntryLine
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Meter
import com.mukhammadsodikh.uz.qalam.presentation.components.Missing
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.styled
import com.mukhammadsodikh.uz.qalam.presentation.documents.rememberExport

@Composable
fun Ui.Read(id: String) {
    val note = d.note(id) ?: return
    if (note.locked && b.decoded != id) {
        PageColumn {
            Head("lockedNote")
            Action("unlock") { a.verify(t) { b.decoded = id } }
        }
        return
    }
    val linked = remember(d.entries, id) { d.linkedEntries(id) }
    val paid = remember(linked) { linked.filter { it.item.isNotEmpty() }.associateBy { it.item } }
    val saveFile = rememberExport()
    var confirm by remember { mutableStateOf(false) }
    if (confirm) Confirm("deleteSure", "delete", { confirm = false }) {
        deleteRecord(d.removeNote(note.id))
        b.back()
    }

    Column(Modifier.fillMaxSize().padding(top = 6.dp)) {
        Head("note") {
            if (note.active) {
                Round(if (note.pinned) "pinoff" else "pin", if (note.pinned) "unpin" else "pin", link) {
                    b.put(note.copy(pinned = !note.pinned))
                }
                Round("pencil", "edit", Color.White, accent) { go("write", id) }
            }
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        ) {
            item(key = "intro") { NoteIntro(note) }
            if (note.tasks.isNotEmpty()) {
                item(key = "progress") {
                    val done = remember(note.tasks) { note.tasks.count { it.checked } }
                    Line(Modifier.padding(top = 22.dp, bottom = 8.dp)) {
                        Tx(t("list"), 16, true, m = Modifier.weight(1f))
                        Tx("$done / ${note.tasks.size}", 14, true, good)
                    }
                    Meter(done.toFloat() / note.tasks.size, good, thickness = 4)
                    Spacer(Modifier.height(6.dp))
                }
                items(note.tasks, key = { "task-" + it.id }, contentType = { "task" }) { task ->
                    TaskLine(note, task, paid[task.id])
                }
            }
            itemsIndexed(note.files, key = { i, file -> "file-" + file.key + "-" + i }) { _, file ->
                AttachmentRow(file)
            }
            if (p.mode != "notebook" && note.active) {
                item(key = "spending") {
                    Spacer(Modifier.height(20.dp))
                    val plan = remember(note.tasks) { note.plan }
                    if (plan > zero || linked.isNotEmpty()) {
                        Section("operations", "add") { go("entry", seed = b.entry(note = id)) }
                        val summary = remember(d, note) { d.noteSpending(note) }
                        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Tx(t("spent") + " · " + fmt(summary.total, note.currency), 16, true)
                            if (plan > zero) {
                                Meter(ratio(summary.total, plan), thickness = 4)
                                Tx(t("planned") + " · " + fmt(plan, note.currency), 14, c = sub)
                            }
                            if (summary.missing) Missing()
                        }
                    } else Action("expense", "plus", secondary = true) {
                        go("entry", seed = b.entry(note = id))
                    }
                }
                items(linked, key = { "entry-" + it.id }, contentType = { "entry" }) { EntryLine(it) }
            }
            item(key = "actions") {
                NoteActions(note, saveFile) {
                    if (note.trash > 0) confirm = true
                    else {
                        deleteRecord(d.copy(notes = d.notes.map { if (it.id == id) it.copy(trash = now()) else it }))
                        b.back()
                    }
                }
            }
        }
    }
}

@Composable
private fun Ui.NoteIntro(note: Note) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (note.cover != 0) Art(note.cover, Modifier.fillMaxWidth().aspectRatio(2.4f).clip(mid))
        if (note.title.isNotBlank()) Tx(note.title, 26, true)
        Tx(
            listOf(date(note.updated, "d MMM yyyy, HH:mm"), note.folder, note.tags)
                .filter { it.isNotBlank() }.joinToString(" · "),
            13, c = sub,
        )
        if (note.body.isNotBlank()) SelectionContainer {
            Text(
                remember(note.body) { styled(note.body) }, modifier = Modifier.padding(vertical = 4.dp),
                fontFamily = Manrope, color = fg, fontSize = 17.sp, lineHeight = 26.sp,
            )
        }
        if (note.reminder > 0) Line(gap = 7) {
            Glyph("bell", warm, 17, t("reminder"))
            Tx(date(note.reminder, "d MMM yyyy, HH:mm"), 14, true, sub)
        }
    }
}

@Composable
private fun Ui.TaskLine(note: Note, task: Item, entry: Entry?) {
    Line(Modifier.fillMaxWidth().heightIn(min = 56.dp), 4) {
        Line(
            Modifier.weight(1f).heightIn(min = 56.dp)
                .toggleable(value = task.checked, enabled = note.active, role = Role.Checkbox) { checked ->
                    val current = b.data.note(note.id)?.takeIf { it.active } ?: return@toggleable
                    b.put(current.copy(tasks = current.tasks.map {
                        if (it.id == task.id) it.copy(checked = checked) else it
                    }))
                },
            12,
        ) {
            Glyph(if (task.checked) "circlecheck" else "circle", if (task.checked) good else sub, 22)
            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                Text(
                    task.text, color = if (task.checked) sub else fg,
                    fontFamily = Manrope, fontSize = 16.sp, lineHeight = 22.sp,
                    textDecoration = if (task.checked) TextDecoration.LineThrough else null,
                )
                if (task.price.isNotBlank() && p.mode != "notebook")
                    Tx(fmt(task.price.num(), note.currency), 13, c = sub)
            }
        }
        if (note.active && p.mode != "notebook") {
            Round(
                if (entry == null) "wallet" else "circlecheck",
                if (entry == null) "pay" else "paid",
                if (entry == null) link else good, Color.Transparent,
            ) {
                if (entry != null) go("entry", entry.id, entry)
                else go("entry", seed = b.entry(note = note.id, item = task))
            }
        }
    }
    HorizontalDivider(Modifier.padding(start = 34.dp), color = sub.copy(if (p.contrast) .4f else .15f))
}

@Composable
private fun Ui.NoteActions(note: Note, export: (String, Note?) -> Unit, remove: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (note.active) {
            HorizontalDivider(color = sub.copy(.18f))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Chip(t("share"), false, "share2") {
                    a.startActivity(Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, note.plainText()), null,
                    ))
                }
                listOf("PDF", "PNG").forEach { format -> Chip(format, false) { export(format, note) } }
            }
            Cell("copy", t("copy"), color = link) {
                b.put(note.copy(id = id(), created = now(), updated = now(), pinned = false, reminder = 0))
                b.back()
            }
            Cell("archive", t("archiveAction"), color = orange) {
                b.put(note.copy(archived = true))
                b.back()
            }
        } else Action("restore", "archiverestore") { b.put(note.copy(archived = false, trash = 0)) }
        Action(if (note.trash > 0) "delete" else "trash", "trash2", secondary = true, act = remove)
    }
}
