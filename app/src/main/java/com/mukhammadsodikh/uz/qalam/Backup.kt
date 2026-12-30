package com.mukhammadsodikh.uz.qalam

import android.content.Context
import java.io.*
import java.security.SecureRandom
import java.time.*
import java.util.zip.*
import javax.crypto.*
import javax.crypto.spec.*

private val magic = "SUMORI01".toByteArray()
private const val maxData = 24 * 1024 * 1024
private const val maxFile = 12 * 1024 * 1024
private const val maxTotal = 160 * 1024 * 1024

private fun key(password: String, salt: ByteArray): SecretKey {
    require(password.length >= 8)
    val spec = PBEKeySpec(password.toCharArray(), salt, 210000, 256)
    return try {
        SecretKeySpec(
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,
            "AES",
        )
    } finally {
        spec.clearPassword()
    }
}

fun seal(password: String, payload: ByteArray): ByteArray {
    val rng = SecureRandom()
    val salt = ByteArray(16).also(rng::nextBytes)
    val iv = ByteArray(12).also(rng::nextBytes)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
    cipher.updateAAD(magic)
    return magic + salt + iv + cipher.doFinal(payload)
}

fun unseal(password: String, bytes: ByteArray): ByteArray {
    require(bytes.size >= 52 && bytes.copyOfRange(0, 8).contentEquals(magic))
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(
        Cipher.DECRYPT_MODE,
        key(password, bytes.copyOfRange(8, 24)),
        GCMParameterSpec(128, bytes, 24, 12),
    )
    cipher.updateAAD(magic)
    return cipher.doFinal(bytes, 36, bytes.size - 36)
}

fun InputStream.bounded(max: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (true) {
        val n = read(buf)
        if (n < 0) break
        require(out.size() + n <= max)
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

private fun ZipOutputStream.part(name: String, bytes: ByteArray) {
    putNextEntry(ZipEntry(name))
    write(bytes)
    closeEntry()
}

// Every part has its own salt, IV and authentication tag. Attachment identity is checked inside the
// sealed data.
fun backup(c: Context, d: Ledger, password: String, out: OutputStream) {
    val body = json.encodeToString(d).encodeToByteArray()
    val files = d.attachments()
    require(body.size <= maxData && files.sumOf { c.media(it.key).length() } <= maxTotal)
    ZipOutputStream(out).use { zip ->
        zip.setLevel(0)
        zip.part("book", seal(password, body))
        files.forEachIndexed { index, f ->
            val content = c.media(f.key).inputStream().use { it.bounded(maxFile) }
            zip.part("media/$index", seal(password, f.key.encodeToByteArray() + content))
        }
    }
}

fun Ledger.validate(): Ledger {
    require(
        schema == 1 &&
            (prefs.language == SYSTEM_LANGUAGE || prefs.language in languageNames) &&
            prefs.scale in .8f..1.5f &&
            prefs.tone in sounds
    )
    require(
        prefs.base in currencyCodes &&
            prefs.mode in setOf("full", "simple", "notebook") &&
            prefs.accent in palette.indices
    )
    require(prefs.start in 0..23 && prefs.end in 0..23)
    fun ids(keys: List<String>) {
        require(keys.size == keys.distinct().size && keys.none { it.isBlank() })
    }
    ids(notes.map { it.id })
    ids(entries.map { it.id })
    entries.forEach { entry ->
        ids(entry.receiptItems.map { it.id })
        require(entry.receiptItems.all { it.amount.valid() })
    }
    ids(accounts.map { it.id })
    ids(bills.map { it.id })
    ids(budgets.map { it.id })
    ids(goals.map { it.id })
    require(
        notes.all {
            it.color in 0..5 &&
                it.cover in 0..5 &&
                it.tasks.distinctBy { task -> task.id }.size == it.tasks.size
        }
    )
    require(accounts.all { it.currency in currencyCodes && it.opening.valid(false) })
    require(
        entries.all {
            it.amount.valid() &&
                it.currency in currencyCodes &&
                it.type in setOf(INCOME, EXPENSE, TRANSFER) &&
                (it.account == "" || account(it.account)?.currency == it.currency) &&
                (it.type != TRANSFER ||
                    it.received.valid() &&
                        it.account != "" &&
                        it.account != it.to &&
                        account(it.to) != null)
        }
    )
    require(
        bills.all {
            it.repeat in intervals &&
                it.amount.valid() &&
                it.anchor in 0..31 &&
                it.originalMonth in 0..12
        }
    )
    require(rates.values.all { it.num() > zero })
    return this
}

fun restore(c: Context, password: String, input: InputStream): Ledger {
    val fresh = mutableListOf<File>()
    try {
        return ZipInputStream(input).use { zip ->
            require(zip.nextEntry?.name == "book")
            val payload = unseal(password, zip.bounded(maxData + 64))
            val d = json.decodeFromString<Ledger>(payload.decodeToString()).validate()
            val oldFiles = d.attachments()
            val mapping = mutableMapOf<String, String>()
            var total = 0L
            oldFiles.forEachIndexed { index, f ->
                require(zip.nextEntry?.name == "media/$index" && f.key.length == 36)
                val bytes = unseal(password, zip.bounded(maxFile + 100))
                require(bytes.copyOfRange(0, 36).decodeToString() == f.key)
                total += bytes.size - 36
                require(total <= maxTotal)
                val new = id()
                val dest = c.media(new)
                fresh += dest
                dest.outputStream().use { it.write(bytes, 36, bytes.size - 36) }
                mapping[f.key] = new
            }
            fun remap(file: Attachment) = file.copy(key = mapping.getValue(file.key))
            d.copy(
                notes = d.notes.map { it.copy(files = it.files.map(::remap)) },
                entries = d.entries.map { it.copy(receipt = it.receipt?.let(::remap)) },
            )
        }
    } catch (e: Exception) {
        fresh.forEach { it.delete() }
        throw e
    }
}

private val headers =
    listOf(
        "date",
        "type",
        "name",
        "amount",
        "currency",
        "category",
        "account",
        "to",
        "received",
        "fee",
        "memo",
        "base",
        "rate",
        "category2",
        "part",
        "owed",
        "person",
    )

fun Ledger.rows() = sequence {
    yield(headers)
    for (e in entries.sortedByDescending { it.date }) yield(
        listOf(
            e.date.local().toString(),
            e.type,
            e.title,
            e.amount,
            e.currency,
            e.category,
            account(e.account)?.name.orEmpty(),
            account(e.to)?.name.orEmpty(),
            e.received,
            e.fee,
            e.memo,
            e.base,
            e.rate,
            e.category2,
            e.part,
            e.owed,
            e.person,
        )
    )
}

fun exportCsv(d: Ledger, out: OutputStream) {
    out.bufferedWriter().use { w ->
        w.write("\uFEFF")
        d.rows().forEach { row ->
            w.write(
                row.joinToString(",") { value ->
                    val safe =
                        if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$value"
                        else value
                    "\"" + safe.replace("\"", "\"\"") + "\""
                }
            )
            w.write("\r\n")
        }
    }
}

fun parseCsv(raw: String, d: Ledger): Ledger {
    val cells = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    var quoted = false
    val current = StringBuilder()
    val s = raw.removePrefix("\uFEFF").replace("\r\n", "\n") + "\n"
    var i = 0
    while (i < s.length) {
        val c = s[i++]
        when {
            c == '"' && quoted && s.getOrNull(i) == '"' -> {
                current.append('"')
                i++
            }
            c == '"' -> quoted = !quoted
            !quoted && c in listOf(',', '\n') -> {
                row += current.toString()
                current.clear()
                if (c == '\n') {
                    if (row.size > 1) cells += row
                    row = mutableListOf()
                    require(cells.size <= 50001)
                }
            }
            else -> current.append(c)
        }
    }
    require(!quoted && cells.first() == headers && cells.size > 1)
    val entries =
        cells.drop(1).map { r ->
            require(r.size == headers.size)
            fun account(name: String) = d.accounts.singleOrNull { it.name == name }
            val account = account(r[6])?.takeIf { it.currency == r[4] }
            val dest = account(r[7])
            require(
                r[1] != TRANSFER ||
                    (account != null &&
                        dest != null &&
                        dest.id != account.id &&
                        r[8].money(dest.currency))
            )
            require(
                r[1] in listOf(EXPENSE, INCOME, TRANSFER) &&
                    r[3].money(r[4]) &&
                    r[4] in currencyCodes
            )
            require(r[9].isBlank() || r[9].money(r[4], false) && r[9].num() >= zero)
            require(
                r[14].isBlank() ||
                    r[14].money(r[4]) && r[14].num() < r[3].num() && r[13].isNotEmpty()
            )
            fun original(v: String) =
                if (
                    v.startsWith("'") &&
                        v.drop(1).trimStart().firstOrNull() in listOf('=', '+', '-', '@')
                )
                    v.drop(1)
                else v
            Entry(
                date = LocalDateTime.parse(r[0]).millis(),
                type = r[1],
                title = original(r[2]),
                amount = r[3],
                currency = r[4],
                category = r[5],
                account = account?.id.orEmpty(),
                to = if (r[1] == TRANSFER) dest!!.id else "",
                received = r[8],
                fee = r[9],
                memo = original(r[10]),
                base = r[11],
                rate = r[12],
                category2 = r[13],
                part = r[14],
                owed = r[15],
                person = original(r[16]),
            )
        }
    val known =
        d.entries
            .map { it.copy(id = "", receipt = null, note = "", item = "", refundOf = "") }
            .toSet()
    return d.copy(entries = entries.filterNot { it.copy(id = "") in known } + d.entries)
}

fun exportExcel(d: Ledger, out: OutputStream) {
    ZipOutputStream(out).use { zip ->
        fun xml(path: String, content: String) = zip.part(path, content.encodeToByteArray())
        val ns = "http://schemas.openxmlformats.org"
        val rel = "$ns/officeDocument/2006/relationships"
        val sheet = "$ns/spreadsheetml/2006/main"
        fun link(path: String, type: String, target: String) =
            xml(
                path,
                """<Relationships xmlns="$ns/package/2006/relationships"><Relationship Id="rId1" Type="$rel/$type" Target="$target"/></Relationships>""",
            )
        xml(
            "[Content_Types].xml",
            """<Types xmlns="$ns/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""",
        )
        link("_rels/.rels", "officeDocument", "xl/workbook.xml")
        link("xl/_rels/workbook.xml.rels", "worksheet", "worksheets/sheet1.xml")
        xml(
            "xl/workbook.xml",
            """<workbook xmlns="$sheet" xmlns:r="$rel"><sheets><sheet name="${BuildConfig.APP_NAME}" sheetId="1" r:id="rId1"/></sheets></workbook>""",
        )
        zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
        val writer = zip.bufferedWriter()
        writer.write(
            """<worksheet xmlns="$sheet"><cols><col min="1" max="17" width="21" customWidth="1"/></cols><sheetData>"""
        )
        for ((i, row) in d.rows().withIndex()) {
            writer.write("<row>")
            row.forEachIndexed { idx, v ->
                if (i > 0 && idx in listOf(3, 8, 9, 12, 14, 15) && v.valid(false))
                    writer.write("<c><v>${v.num().plain()}</v></c>")
                else
                    writer.write(
                        """<c t="inlineStr"><is><t>${android.text.TextUtils.htmlEncode(v.filter { it>=' ' || it=='\n' })}</t></is></c>"""
                    )
            }
            writer.write("</row>")
        }
        writer.write("</sheetData></worksheet>")
        writer.flush()
        zip.closeEntry()
    }
}
