package com.mukhammadsodikh.uz.qalam.data.backup

import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.domain.model.EXPENSE
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.domain.model.currencyCodes
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.valid
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import java.io.*
import java.time.*
import java.util.zip.*
import javax.crypto.*
import javax.crypto.spec.*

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
            """<workbook xmlns="$sheet" xmlns:r="$rel"><sheets><sheet name="${AppConfig.name}" sheetId="1" r:id="rId1"/></sheets></workbook>""",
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
