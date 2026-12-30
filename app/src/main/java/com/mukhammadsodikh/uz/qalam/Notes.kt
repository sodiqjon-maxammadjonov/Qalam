package com.mukhammadsodikh.uz.qalam

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider
import java.io.File
import java.time.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun Context.media(key: String): File {
    require(key.matches(Regex("[0-9a-fA-F-]{36}")))
    return File(File(filesDir, "sumori-media").apply { mkdirs() }, key)
}

fun importFile(c: Context, uri: Uri): Attachment {
    val cr = c.contentResolver
    val mime = cr.getType(uri) ?: "application/octet-stream"
    val name =
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: BuildConfig.APP_NAME
    val key = id()
    val f = c.media(key)
    try {
        cr.openInputStream(uri)!!.use { input ->
            f.outputStream().use { output ->
                val buf = ByteArray(16384)
                var size = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    size += n
                    require(size <= 12 * 1024 * 1024)
                    output.write(buf, 0, n)
                }
            }
        }
    } catch (e: Exception) {
        f.delete()
        throw e
    }
    return Attachment(key, name, mime)
}

fun Ui.viewFile(file: Attachment) {
    runCatching {
            val uri = FileProvider.getUriForFile(a, a.packageName + ".files", a.media(file.key))
            a.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, file.mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        }
        .onFailure { b.notice = "error" }
}

@Composable
fun Ui.AttachmentRow(file: Attachment, remove: (() -> Unit)? = null) {
    val image by
        produceState<ImageBitmap?>(initialValue = null, file.key) {
            if (file.mime.startsWith("image/"))
                value =
                    withContext(Dispatchers.IO) {
                        runCatching {
                                val path = a.media(file.key).path
                                val opt =
                                    android.graphics.BitmapFactory.Options().apply {
                                        inJustDecodeBounds = true
                                    }
                                android.graphics.BitmapFactory.decodeFile(path, opt)
                                opt.inJustDecodeBounds = false
                                while (
                                    maxOf(opt.outWidth, opt.outHeight) / opt.inSampleSize > 900
                                ) opt.inSampleSize *= 2
                                android.graphics.BitmapFactory.decodeFile(path, opt)
                                    ?.asImageBitmap()
                            }
                            .getOrNull()
                    }
        }
    Column(
        press(Modifier.fillMaxWidth().clip(mid)) { viewFile(file) }.padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        image?.let {
            Image(
                it,
                null,
                Modifier.fillMaxWidth().heightIn(max = 230.dp).clip(mid),
                contentScale = ContentScale.Crop,
            )
        }
        Line {
            Badge(if (file.mime.startsWith("audio/")) "audiolines" else "paperclip", purple)
            Tx(file.name, 14, true, m = Modifier.weight(1f), lines = 2)
            if (remove != null) Round("x", "remove", action = remove)
            else Glyph("chevronright", sub, 18)
        }
    }
}

@Composable
fun Ui.Dictate(result: (String) -> Unit) {
    val voice =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            b.handoff = false
            it.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.let(result)
        }
    Action("voice", "mic", secondary = true) {
        runCatching {
                b.handoff = true
                voice.launch(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                        )
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, t.language)
                        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                )
            }
            .onFailure {
                b.handoff = false
                b.notice = "error"
            }
    }
}

fun Ui.open(n: Note) {
    if (n.locked)
        a.verify(t) {
            b.decoded = n.id
            go("read", n.id)
        }
    else go("read", n.id)
}

@Composable
fun Ui.NoteRow(n: Note) {
    Line(press(Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(mid)) { open(n) }.padding(4.dp)) {
        if (!n.locked && n.cover != 0) Art(n.cover, Modifier.size(69.dp, 60.dp).clip(mid))
        else
            Badge(
                if (n.locked) "lock" else if (n.tasks.isEmpty()) "notebooktext" else "listchecks",
                palette.getOrElse(n.color) { link },
                45,
            )
        Column(Modifier.weight(1f)) {
            Tx(if (n.locked) t("lockedNote") else label(n), 16, true, lines = 2)
            Tx(
                if (n.locked) t("private")
                else
                    listOf(
                            date(n.updated, "d MMM"),
                            n.folder,
                            if (n.tasks.isNotEmpty())
                                "${n.tasks.count { it.checked }}/${n.tasks.size}"
                            else "",
                        )
                        .filter { it != "" }
                        .joinToString(" · "),
                12,
                c = sub,
                lines = 1,
            )
            if (!n.locked && p.mode != "notebook") {
                val plan = remember(n.tasks) { n.plan }
                if (plan > zero) Tx(fmt(plan, n.currency), 13, true, link)
            }
        }
        if (n.pinned) Glyph("pin", link, 16)
        Glyph("chevronright", sub, 18)
    }
}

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

@Composable
private fun Ui.NoteCard(n: Note, featured: Boolean) {
    val lock = n.locked
    val swatch = noteColors.getOrElse(n.color) { card }
    val surface = when {
        n.cover > 0 || lock -> card
        dark -> darkNoteColors.getOrElse(n.color) { card }
        else -> blend(card, swatch, .60f)
    }
    Panel(color = surface, pad = 0, gap = 0, click = { open(n) }) {
        if (n.cover > 0 && !lock)
            Art(n.cover, Modifier.fillMaxWidth().height(if (featured) 125.dp else 91.dp))
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Line(gap = 6) {
                Tx(
                    if (lock) t("lockedNote") else label(n),
                    if (featured) 19 else 16,
                    true,
                    m = Modifier.weight(1f),
                    lines = 3,
                )
                if (!lock && n.active && n.reminder > 0) Glyph("bell", warm, 16, t("reminder"))
                if (n.pinned || lock) Glyph(if (lock) "lock" else "pin", link, 16)
            }
            if (!lock) {
                if (n.body.isNotBlank() && n.title.isNotBlank()) Tx(n.body, 14, c = sub, lines = 3)
                n.tasks.take(if (featured) 2 else 4).forEach { item ->
                    Line(gap = 6) {
                        Glyph(
                            if (item.checked) "circlecheck" else "circle",
                            if (item.checked) good else sub,
                            16,
                        )
                        Tx(item.text, 13, c = if (item.checked) sub else fg, lines = 2)
                    }
                }
                if (n.files.isNotEmpty())
                    Line {
                        Glyph("paperclip", link, 16)
                        Tx(n.files.first().name, 12, c = sub, lines = 1)
                    }
                val plan = remember(n.tasks, p.mode) { if (p.mode == "notebook") zero else n.plan }
                if (plan > zero) {
                    val summary = remember(d, n) { d.noteSpending(n) }
                    Meter(ratio(summary.total, plan), thickness = 5)
                    Tx(fmt(summary.total, n.currency) + " / " + fmt(plan, n.currency), 13, true, link)
                    if (summary.missing) Missing()
                }
                Line(gap = 5) {
                    Tx(
                        listOf(n.folder, date(n.updated, "d MMM"))
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        12, c = sub, m = Modifier.weight(1f), lines = 1,
                    )
                    if (n.tasks.isNotEmpty()) {
                        val done = remember(n.tasks) { n.tasks.count { it.checked } }
                        Tx("$done/${n.tasks.size}", 12, true, if (done > 0) good else sub, lines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun Ui.Swatches(list: List<Color>, value: Int, action: (Int) -> Unit) {
    Line(Modifier.horizontalScroll(rememberScrollState())) {
        list.forEachIndexed { index, c ->
            Box(
                Modifier.size(45.dp)
                    .clip(CircleShape)
                    .background(c)
                    .clickable { action(index) }
                    .border(1.dp, sub.copy(.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (index == value) Glyph("check", if (c.luminance() > .5f) ink else Color.White)
            }
        }
    }
}

fun styled(text: String) = buildAnnotatedString {
    var last = 0
    Regex("""(\*{1,2})([^*\n]+)\1""").findAll(text).forEach { match ->
        append(text.substring(last, match.range.first))
        withStyle(
            if (match.groupValues[1] == "**") SpanStyle(fontWeight = FontWeight.Bold)
            else SpanStyle(fontStyle = FontStyle.Italic)
        ) {
            append(match.groupValues[2])
        }
        last = match.range.last + 1
    }
    append(text.drop(last))
}

fun Note.plainText() =
    (listOf(title, body) +
            tasks.map {
                (if (it.checked) "☑ " else "☐ ") +
                    it.text +
                    " " +
                    if (it.price != "") it.price + " " + currency else ""
            } +
            tags)
        .filter { it.isNotBlank() }
        .joinToString("\n")
