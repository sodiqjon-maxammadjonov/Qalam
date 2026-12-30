package com.mukhammadsodikh.uz.qalam.feature.notes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.darkNoteColors
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.noteColors
import com.mukhammadsodikh.uz.qalam.data.media.importFile
import com.mukhammadsodikh.uz.qalam.data.media.media
import com.mukhammadsodikh.uz.qalam.domain.model.Item
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.defaultReminder
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.undoDraft
import com.mukhammadsodikh.uz.qalam.presentation.reinsert
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.AttachmentRow
import com.mukhammadsodikh.uz.qalam.presentation.components.Chip
import com.mukhammadsodikh.uz.qalam.presentation.components.CurrencyField
import com.mukhammadsodikh.uz.qalam.presentation.components.DateField
import com.mukhammadsodikh.uz.qalam.presentation.components.DeliveryStatus
import com.mukhammadsodikh.uz.qalam.presentation.components.Dictate
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.FormFrame
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Swatches
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.Toggle
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.reminderAccess
import com.mukhammadsodikh.uz.qalam.presentation.documents.DocumentPicker
import com.mukhammadsodikh.uz.qalam.presentation.documents.imageRequest
import com.mukhammadsodikh.uz.qalam.presentation.editState
import com.mukhammadsodikh.uz.qalam.presentation.state.Page
import com.mukhammadsodikh.uz.qalam.presentation.state.finishEditor

@Composable
fun Ui.Write(page: Page) {
    val initial = remember {
        d.note(page.ref)
            ?: Note(
                currency = p.base,
                color = 5,
                tasks = if (page.ref == "list") listOf(Item()) else emptyList(),
            )
    }
    var n by editState(page, "note", initial)
    val gallery =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            b.handoff = false
            if (uri != null)
                b.work({ importFile(a, uri) }, "attachHint") { n = n.copy(files = n.files + it) }
        }
    val media =
        rememberLauncherForActivityResult(DocumentPicker()) { uri ->
            b.handoff = false
            if (uri != null)
                b.work({ importFile(a, uri) }, "attachHint") { n = n.copy(files = n.files + it) }
        }
    fun save() {
        if (b.page != page) return
        val tasks = n.tasks.filter { it.text.isNotBlank() || it.price.isNotBlank() }
        when {
            n.title.isBlank() && n.body.isBlank() && tasks.isEmpty() && n.files.isEmpty() ->
                invalid()
            tasks.any {
                it.text.isBlank() || it.price.isNotBlank() && !it.price.money(n.currency)
            } -> invalid()
            n.reminder != initial.reminder && n.reminder > 0 && n.reminder <= now() ->
                b.notice = "future"
            else -> {
                if (p.notify && n.reminder > now() && n.reminder != initial.reminder) a.notifyPermission()
                if (n.locked) b.decoded = n.id
                b.put(
                    n.copy(
                        tasks = tasks,
                        title = n.title.trim(),
                        folder = n.folder.trim(),
                        updated = now(),
                    )
                )
                b.finishEditor()
            }
        }
    }
    FormFrame(if (d.note(n.id) == null) "newNote" else "edit", n != initial, ::save) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            item(key = "text") {
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    if (n.cover > 0) Art(n.cover, Modifier.fillMaxWidth().height(137.dp).clip(corners))
                    Field(n.title, "title") { n = n.copy(title = it) }
                    Field(n.body, "text", lines = 4) { n = n.copy(body = it) }
                    Tx(t("notesHint"), 13, c = sub)
                    Dictate { n = n.copy(body = (n.body + " " + it).trim()) }
                    if (n.tasks.isNotEmpty()) {
                        Section("list")
                        if (p.mode != "notebook") CurrencyField(n.currency) { n = n.copy(currency = it) }
                    }
                }
            }
            items(n.tasks, key = { "task-" + it.id }, contentType = { "task" }) { item ->
                fun replace(new: Item) {
                    n = n.copy(tasks = n.tasks.map { if (it.id == item.id) new else it })
                }
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    HorizontalDivider(color = sub.copy(.16f))
                    Line(gap = 3) {
                        Checkbox(item.checked, { replace(item.copy(checked = it)) })
                        Field(item.text, "task", Modifier.weight(1f)) {
                            replace(item.copy(text = it))
                        }
                        Round("x", "remove") {
                            val index = n.tasks.indexOf(item)
                            n = n.copy(tasks = n.tasks - item)
                            undoDraft { n = n.copy(tasks = n.tasks.reinsert(index, item)) }
                        }
                    }
                    if (p.mode != "notebook")
                        Field(item.price, t("price") + " · " + n.currency, decimal = true) {
                            replace(item.copy(price = it))
                        }
                }
            }
            item(key = "add") {
                Action("addTask", "plus", secondary = true) { n = n.copy(tasks = n.tasks + Item()) }
            }
            itemsIndexed(n.files, key = { i, file -> "file-" + file.key + "-" + i }) { index, file ->
                AttachmentRow(file) {
                    n = n.copy(files = n.files.toMutableList().apply { removeAt(index) })
                    undoDraft { n = n.copy(files = n.files.reinsert(index, file)) }
                }
            }
            item(key = "options") {
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Action("gallery", "image", secondary = true) {
                        b.handoff = true
                        runCatching { gallery.launch(imageRequest()) }
                            .onFailure {
                                b.handoff = false
                                b.notice = "error"
                            }
                    }
                    Action("attachment", "paperclip", secondary = true) {
                        b.handoff = true
                        runCatching { media.launch(arrayOf("application/*", "audio/*", "text/*", "video/*")) }
                            .onFailure {
                                b.handoff = false
                                b.notice = "error"
                            }
                    }
                    Tx(t("attachHint"), 12, c = sub)
                    Field(n.folder, "folder") { n = n.copy(folder = it) }
                    val folders = remember(d.notes) { d.notes.folders() }
                    if (folders.isNotEmpty()) Tabs(folders, n.folder, { it }) { n = n.copy(folder = it) }
                    Field(n.tags, "tags") { n = n.copy(tags = it) }
                    Panel {
                        Toggle("pin", n.pinned) { n = n.copy(pinned = it) }
                        Toggle("noteLock", n.locked) { v ->
                            a.verify(t) {
                                n = n.copy(locked = v)
                                if (v) b.decoded = n.id
                            }
                        }
                        Toggle("reminder", n.reminder > 0) {
                            n = n.copy(reminder = if (it) defaultReminder(now()) else 0)
                        }
                    }
                    if (n.reminder > 0) {
                        DateField(n.reminder) { n = n.copy(reminder = it) }
                        DeliveryStatus(reminderAccess(), n.reminder)
                    }
                    Section("cover")
                    Line(Modifier.horizontalScroll(rememberScrollState())) {
                        Chip(t("none"), n.cover == 0) { n = n.copy(cover = 0) }
                        for (i in 1..5) Art(
                            i,
                            Modifier.size(104.dp, 64.dp)
                                .clip(mid)
                                .clickable { n = n.copy(cover = i) }
                                .border(
                                    if (n.cover == i) 3.dp else 0.dp,
                                    if (n.cover == i) link else Color.Transparent,
                                    mid,
                                ),
                        )
                    }
                    if (n.cover == 0) {
                        Section("color")
                        Swatches(if (dark) darkNoteColors else noteColors, n.color) { n = n.copy(color = it) }
                    }
                    Action("save", "check", act = ::save)
                }
            }
        }
    }
}
