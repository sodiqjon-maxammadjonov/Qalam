package com.mukhammadsodikh.uz.qalam.domain.quickentry

import com.mukhammadsodikh.uz.qalam.domain.model.EXPENSE
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.currencyCodes
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import java.time.LocalDateTime

fun guessCategory(text: String) =
    when {
        Regex(
                "такси|метро|билет|автобус|taxi|taksi|avtobus|metro|poyezd|uber|bus |train|fuel",
                RegexOption.IGNORE_CASE,
            )
            .containsMatchIn(text) -> "transport"
        Regex(
                "обед|ужин|завтрак|кафе|кофе|магазин|пицц|tushlik|nonushta|ovqat|qahva|lunch|coffee|cafe|dinner|grocery|pizza",
                RegexOption.IGNORE_CASE,
            )
            .containsMatchIn(text) -> "food"
        Regex("интернет|связь|подписк|internet|mobile|service", RegexOption.IGNORE_CASE)
            .containsMatchIn(text) -> "bills"
        Regex("аптек|врач|лекарств|dorixona|shifokor|pharmacy|doctor", RegexOption.IGNORE_CASE)
            .containsMatchIn(text) -> "health"
        Regex("зарплат|oylik|maosh|salary", RegexOption.IGNORE_CASE).containsMatchIn(text) ->
            "salary"
        else -> "other"
    }

data class Draft(val entries: List<Entry>, val notes: List<Note>)

fun parseQuick(text: String, base: String, time: LocalDateTime = LocalDateTime.now()): Draft {
    val entries = mutableListOf<Entry>()
    val notes = mutableListOf<Note>()
    val symbols =
        mapOf(
            "₽" to "RUB",
            "руб" to "RUB",
            "$" to "USD",
            "€" to "EUR",
            "£" to "GBP",
            "¥" to "JPY",
            "₹" to "INR",
        )
    val reminder =
        Regex(
            """(?i)^(завтра|tomorrow|сегодня|today|ertaga|bugun)(?:\s+(?:в|at|soat))?\s+(\d{1,2})(?::(\d\d))?(?:\s*da)?\s+(.+)"""
        )
    val expense =
        Regex(
            """(?i)^(.+?)\s+([+−-]?)\s*([€£¥$₹₽]?)\s*(\d{1,15}(?:[.,]\d+)?)\s*([a-z]{3}|руб|so[‘’ʻʼ'\x60]m|[€£¥$₹₽])?$"""
        )
    for (line in
        text.split(Regex("""[;\n]|,(?!\d)""")).map { it.trim() }.filter { it.isNotEmpty() }) {
        val r = reminder.matchEntire(line)?.groupValues
        val m = expense.matchEntire(line)?.groupValues
        if (r != null && r[2].toInt() < 24 && (r[3].toIntOrNull() ?: 0) < 60) {
            val due =
                time
                    .toLocalDate()
                    .plusDays(
                        if (r[1].lowercase() in listOf("tomorrow", "завтра", "ertaga")) 1 else 0
                    )
                    .atTime(r[2].toInt(), r[3].toIntOrNull() ?: 0)
            notes += Note(title = r[4], currency = base, reminder = due.millis())
        } else if (m != null) {
            val sym = m[5].ifBlank { m[3] }
            val code =
                if (sym.lowercase().startsWith("so") && sym.length == 4) "UZS"
                else symbols[sym.lowercase()] ?: sym.uppercase().ifBlank { base }
            val cat = guessCategory(m[1])
            if (code in currencyCodes && m[4].money(code))
                entries +=
                    Entry(
                        title = m[1],
                        amount = m[4].num().plain(),
                        currency = code,
                        base = base,
                        category = cat,
                        type = if (m[2] == "+" || cat == "salary" && m[2] == "") INCOME else EXPENSE,
                    )
            else notes += Note(title = line, currency = base)
        } else notes += Note(title = line, currency = base)
    }
    return Draft(entries, notes)
}

// Simple calculator with operator precedence. Never evaluates scripts.
