package com.mukhammadsodikh.uz.qalam

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
        } ?: "Sumori"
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
    Panel(pad = 12, click = { viewFile(file) }) {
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
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, p.language)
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
                palette[n.color % 6],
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
            if (!n.locked && n.plan > zero && p.mode != "notebook")
                Tx(fmt(n.plan, n.currency), 13, true, link)
        }
        if (n.pinned) Glyph("pin", link, 16)
        Glyph("chevronright", sub, 18)
    }
}

@Composable
fun Ui.Notes() {
    var filter by rememberSaveable { mutableStateOf("all") }
    var folder by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf(false) }
    val folders =
        remember(d.notes) {
            d.notes.filterNot { it.locked }.map { it.folder }.filter { it.isNotBlank() }.distinct()
        }
    val result =
        remember(d, filter, folder) {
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
                                    (n.plan > zero || d.entries.any { it.note == n.id })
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
        val chunks =
            remember(result, count) { result.drop(if (lead != null) 1 else 0).chunked(count) }
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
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
            if (detail)
                item {
                    Tabs(listOf("newest", "oldest", "az"), p.sort) { b.pref(p.copy(sort = it)) }
                }
            if (folders.isNotEmpty())
                item {
                    Line(Modifier.horizontalScroll(rememberScrollState())) {
                        (listOf("") + folders).forEach { f ->
                            Chip(f.ifBlank { t("all") }, f == folder, "folder") { folder = f }
                        }
                    }
                }
            if (filter == "trash") item { Tx(t("trashHint"), 13, c = sub) }
            if (result.isEmpty())
                item {
                    Empty(
                        "notebooktext",
                        if (filter == "all") "firstNote" else "empty",
                        "newNote",
                    ) {
                        go("write")
                    }
                }
            if (lead != null) item { Paper(lead, true) }
            items(chunks, key = { "row-" + it.first().id }, contentType = { "notes" }) { chunk ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    chunk.forEach { n -> Box(Modifier.weight(1f)) { Paper(n, false) } }
                    repeat(count - chunk.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun Ui.Paper(n: Note, featured: Boolean) {
    val lock = n.locked
    val bgPaper =
        if (n.cover != 0 || featured) card
        else if (dark) blend(papers[n.color], card, .86f) else papers[n.color]
    val fold =
        if (n.cover == 0 && !featured)
            Modifier.drawWithContent {
                drawContent()
                val r = 25.dp.toPx()
                val path =
                    Path().apply {
                        moveTo(size.width - r, 0f)
                        lineTo(size.width, r)
                        lineTo(size.width - r, r)
                        close()
                    }
                drawPath(path, ink.copy(.10f))
            }
        else Modifier
    Panel(m = fold.clip(corners), color = bgPaper, pad = 0, gap = 0, click = { open(n) }) {
        if (n.cover > 0 && !lock)
            Art(n.cover, Modifier.fillMaxWidth().height(if (featured) 125.dp else 91.dp))
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Line(gap = 6) {
                if (n.pinned || lock) Glyph(if (lock) "lock" else "pin", link, 16)
                Tx(
                    if (lock) t("lockedNote") else label(n),
                    if (featured) 19 else 16,
                    true,
                    m = Modifier.weight(1f),
                    lines = 3,
                )
            }
            if (!lock) {
                if (n.body.isNotBlank() && n.title.isNotBlank()) Tx(n.body, 14, c = sub, lines = 3)
                n.tasks.take(if (featured) 2 else 4).forEach { item ->
                    Line(gap = 6) {
                        Glyph(
                            if (item.checked) "circlecheck" else "square",
                            if (item.checked) link else sub,
                            16,
                        )
                        Tx(item.text, 13, lines = 2)
                    }
                }
                if (n.files.isNotEmpty())
                    Line {
                        Glyph("paperclip", link, 16)
                        Tx(n.files.first().name, 12, c = sub, lines = 1)
                    }
                if (n.plan > zero && p.mode != "notebook") {
                    val spent =
                        d.entries
                            .filter { it.note == n.id }
                            .sumOf { it.cost * (d.factor(it, n.currency) ?: zero) }
                    Meter(ratio(spent, n.plan))
                    Tx(fmt(spent, n.currency) + " / " + fmt(n.plan, n.currency), 13, true, link)
                }
                Tx(
                    listOf(n.folder, date(n.updated, "d MMM"))
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    12,
                    c = sub,
                    lines = 1,
                )
            }
        }
    }
}

@Composable
fun Ui.Write(page: Page) {
    val initial = remember {
        d.note(page.ref)
            ?: Note(
                currency = p.base,
                cover = if (page.ref == "list") 0 else 1,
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
                if (n.reminder > 0) a.notifyPermission()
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
    Form(if (d.note(n.id) == null) "newNote" else "edit", n != initial, ::save) {
        if (n.cover > 0) Art(n.cover, Modifier.fillMaxWidth().height(137.dp).clip(corners))
        Field(n.title, "title") { n = n.copy(title = it) }
        Field(n.body, "text", lines = 4) { n = n.copy(body = it) }
        Tx(t("notesHint"), 13, c = sub)
        Dictate { n = n.copy(body = (n.body + " " + it).trim()) }
        if (n.tasks.isNotEmpty()) {
            Section("list")
            if (p.mode != "notebook") CurrencyField(n.currency) { n = n.copy(currency = it) }
        }
        n.tasks.forEach { item ->
            key(item.id) {
                fun replace(new: Item) {
                    n = n.copy(tasks = n.tasks.map { if (it.id == item.id) new else it })
                }
                Panel(pad = 9, gap = 5) {
                    Line(gap = 3) {
                        Checkbox(item.checked, { replace(item.copy(checked = it)) })
                        Field(item.text, "task", Modifier.weight(1f)) {
                            replace(item.copy(text = it))
                        }
                        Round("x", "remove") { n = n.copy(tasks = n.tasks - item) }
                    }
                    if (p.mode != "notebook")
                        Field(item.price, t("price") + " · " + n.currency, decimal = true) {
                            replace(item.copy(price = it))
                        }
                }
            }
        }
        Action("addTask", "plus", secondary = true) { n = n.copy(tasks = n.tasks + Item()) }
        n.files.forEach { file -> AttachmentRow(file) { n = n.copy(files = n.files - file) } }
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
        val folders =
            d.notes.filterNot { it.locked }.map { it.folder }.filter { it != "" }.distinct()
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
                n = n.copy(reminder = if (it) now() + 3600000 else 0)
            }
        }
        if (n.reminder > 0) DateField(n.reminder) { n = n.copy(reminder = it) }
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
            Swatches(papers, n.color) { n = n.copy(color = it) }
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

@Composable
fun Ui.Read(id: String) {
    val n = d.note(id) ?: return
    if (n.locked && b.decoded != id) {
        PageColumn {
            Head("lockedNote")
            Action("unlock") { a.verify(t) { b.decoded = id } }
        }
        return
    }
    val linked = d.entries.filter { it.note == id }
    var confirm by remember { mutableStateOf(false) }
    if (confirm)
        Confirm("deleteSure", "delete", { confirm = false }) {
            b.commit(d.removeNote(n.id))
            b.back()
        }
    val saveFile = rememberExport()
    PageColumn {
        Head("note") {
            if (n.active) {
                Round(if (n.pinned) "pinoff" else "pin", if (n.pinned) "unpin" else "pin", link) {
                    b.put(n.copy(pinned = !n.pinned))
                }
                Round("pencil", "edit", Color.White, accent) { go("write", id) }
            }
        }
        if (n.cover != 0) Art(n.cover, Modifier.fillMaxWidth().aspectRatio(2f).clip(corners))
        Panel {
            if (n.title.isNotBlank()) Tx(n.title, 24, true)
            Tx(
                listOf(date(n.updated, "d MMM yyyy, HH:mm"), n.folder, n.tags)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                13,
                c = sub,
            )
            if (n.body.isNotBlank())
                Selection {
                    Text(
                        styled(n.body),
                        fontFamily = Manrope,
                        color = fg,
                        fontSize = 17.sp,
                        lineHeight = 27.sp,
                    )
                }
            if (n.reminder > 0) Cell("bell", date(n.reminder, "d MMM yyyy, HH:mm"), color = orange)
        }
        if (n.tasks.isNotEmpty()) {
            Panel {
                Meter(
                    ratio(n.tasks.count { it.checked }.toBigDecimal(), n.tasks.size.toBigDecimal()),
                    good,
                )
                n.tasks.forEach { item ->
                    val e = linked.firstOrNull { it.item == item.id }
                    Line(Modifier.fillMaxWidth(), 4) {
                        Checkbox(
                            item.checked,
                            if (!n.active) null
                            else
                                { checked ->
                                    b.put(
                                        n.copy(
                                            tasks =
                                                n.tasks.map {
                                                    if (it == item) it.copy(checked = checked)
                                                    else it
                                                }
                                        )
                                    )
                                },
                        )
                        Column(Modifier.weight(1f)) {
                            Tx(item.text, 15, true)
                            if (item.price.isNotBlank() && p.mode != "notebook")
                                Tx(fmt(item.price.num(), n.currency), 13, c = sub)
                        }
                        if (n.active && p.mode != "notebook")
                            Round(
                                if (e == null) "wallet" else "circlecheck",
                                if (e == null) "pay" else "paid",
                                if (e == null) link else good,
                            ) {
                                if (e != null) go("entry", e.id, e)
                                else go("entry", seed = b.entry(note = n.id, item = item))
                            }
                    }
                }
            }
        }
        n.files.forEach { AttachmentRow(it) }
        if (p.mode != "notebook" && n.active) {
            val sum = linked.sumOf { it.cost * (d.factor(it, n.currency) ?: zero) }
            Section("operations", "add") { go("entry", seed = b.entry(note = id)) }
            if (n.plan > zero || linked.isNotEmpty())
                Panel {
                    Tx(t("spent") + " · " + fmt(sum, n.currency), 16, true)
                    if (n.plan > zero) {
                        Meter(ratio(sum, n.plan))
                        Tx(t("planned") + " · " + fmt(n.plan, n.currency), 14, c = sub)
                    }
                    if (linked.any { d.factor(it, n.currency) == null }) Missing()
                    linked.forEach { EntryLine(it) }
                }
        }
        if (n.active) {
            Panel {
                Cell("share2", t("share")) {
                    a.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, n.plainText()),
                            null,
                        )
                    )
                }
                Line {
                    listOf("PDF", "PNG").forEach { format ->
                        Chip(format, false, "download") { saveFile(format, n) }
                    }
                }
                Cell("copy", t("copy"), color = purple) {
                    b.put(
                        n.copy(
                            id = id(),
                            created = now(),
                            updated = now(),
                            pinned = false,
                            reminder = 0,
                        )
                    )
                    b.back()
                }
                Cell("archive", t("archiveAction"), color = orange) {
                    b.put(n.copy(archived = true))
                    b.back()
                }
            }
        } else Action("restore", "archiverestore") { b.put(n.copy(archived = false, trash = 0)) }
        Action(if (n.trash > 0) "delete" else "trash", "trash2", secondary = true) {
            if (n.trash > 0) confirm = true
            else {
                b.put(n.copy(trash = now()))
                b.back()
            }
        }
    }
}

@Composable
private fun Selection(content: @Composable () -> Unit) =
    androidx.compose.foundation.text.selection.SelectionContainer(content = content)
