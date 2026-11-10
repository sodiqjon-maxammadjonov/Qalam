package com.mukhammadsodikh.uz.qalam.util

import com.mukhammadsodikh.uz.qalam.data.Expense
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** CSV export + tolerant CSV import for spending. */
object Export {
    private fun esc(s: String): String = "\"" + s.replace("\"", "\"\"") + "\""
    private val zone get() = ZoneId.systemDefault()

    /** UTF-8 with BOM so Excel and Google Sheets show Cyrillic and Uzbek letters correctly. */
    fun csv(expenses: List<Expense>): String {
        val f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val sb = StringBuilder("\uFEFFdate,title,category,amount,currency\n")
        expenses.sortedBy { it.date }.forEach { e ->
            sb.append(Instant.ofEpochMilli(e.date).atZone(zone).format(f)).append(',')
                .append(esc(e.title)).append(',').append(e.cat).append(',')
                .append(Fmt.plain(e.amount)).append(',').append(e.currency).append('\n')
        }
        return sb.toString()
    }

    /** Same minute + title + amount + currency + category = same expense. */
    fun dupKey(e: Expense): String =
        "${e.date / 60_000}|${e.title.trim().lowercase()}|${Fmt.plain(e.amount)}|${e.currency}|${e.cat}"

    private fun splitCsv(text: String, delim: Char): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                quoted && ch == '"' && i + 1 < text.length && text[i + 1] == '"' -> { cell.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                !quoted && ch == delim -> { row.add(cell.toString()); cell.clear() }
                !quoted && (ch == '\n' || ch == '\r') -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row.add(cell.toString()); cell.clear()
                    if (row.any { it.isNotBlank() }) rows.add(row)
                    row = ArrayList()
                }
                else -> cell.append(ch)
            }
            i++
        }
        row.add(cell.toString())
        if (row.any { it.isNotBlank() }) rows.add(row)
        return rows
    }

    private fun parseAmount(raw: String): Double? {
        var s = raw.trim().replace("\u00A0", "").replace(" ", "")
        s = if (s.contains(',') && s.contains('.')) s.replace(",", "") else s.replace(',', '.')
        return s.toDoubleOrNull()
    }

    private val dateTimes = listOf("yyyy-MM-dd HH:mm", "yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd HH:mm:ss", "dd.MM.yyyy HH:mm", "dd/MM/yyyy HH:mm")
    private val dates = listOf("yyyy-MM-dd", "dd.MM.yyyy", "dd/MM/yyyy", "MM/dd/yyyy")

    private fun parseDate(raw: String?): Long? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return null
        if (s.length >= 10 && s.all { it.isDigit() }) return s.toLongOrNull()?.let { if (s.length == 10) it * 1000 else it }
        for (p in dateTimes) try {
            return LocalDateTime.parse(s, DateTimeFormatter.ofPattern(p)).atZone(zone).toInstant().toEpochMilli()
        } catch (e: Exception) { }
        for (p in dates) try {
            return LocalDate.parse(s, DateTimeFormatter.ofPattern(p)).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        } catch (e: Exception) { }
        return null
    }

    /**
     * Reads a CSV exported by Qalam (or a similar sheet): comma or semicolon separated,
     * header optional. Returns null when the text doesn't look like spending data at all.
     */
    fun parseCsv(raw: String): List<Expense>? {
        val text = raw.removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return null
        val first = text.lineSequence().first()
        val delim = if (first.count { it == ';' } > first.count { it == ',' }) ';' else ','
        val rows = splitCsv(text, delim)
        if (rows.isEmpty()) return null
        val head = rows[0].map { it.trim().lowercase() }
        val known = setOf("date", "title", "category", "amount", "currency", "sana", "summa", "name", "sum")
        val hasHeader = head.any { it in known }
        fun idx(def: Int, vararg names: String): Int {
            if (!hasHeader) return def
            val i = head.indexOfFirst { it in names }
            return if (i >= 0) i else def
        }
        val iDate = idx(0, "date", "sana")
        val iTitle = idx(1, "title", "name")
        val iCat = idx(2, "category", "cat")
        val iAmt = idx(3, "amount", "sum", "summa")
        val iCur = idx(4, "currency", "cur")

        var seq = System.currentTimeMillis()
        val out = ArrayList<Expense>()
        for (r in if (hasHeader) rows.drop(1) else rows) {
            val amt = r.getOrNull(iAmt)?.let { parseAmount(it) } ?: continue
            if (amt <= 0.0) continue
            val title = r.getOrNull(iTitle)?.trim().orEmpty()
            val cur = r.getOrNull(iCur)?.trim()?.uppercase()?.takeIf { it.length == 3 } ?: "USD"
            val catRaw = r.getOrNull(iCat)?.trim().orEmpty()
            val cat = Cat.entries.firstOrNull { it.name.equals(catRaw, true) }?.name
                ?: SmartParser.guessCategory("$catRaw $title")?.name ?: "OTHER"
            out.add(Expense(seq++, title, amt, cur, cat, parseDate(r.getOrNull(iDate)) ?: System.currentTimeMillis()))
        }
        return if (out.isEmpty() && !hasHeader) null else out
    }
}
