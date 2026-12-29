package com.mukhammadsodikh.uz.qalam

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.*
import java.time.temporal.TemporalAdjusters
import java.util.*
import kotlinx.serialization.Serializable

fun id() = UUID.randomUUID().toString()

// Uzbek keyboards use several visually similar apostrophes. Never rewrite the saved text.
private val apostrophe = Regex("[‘’ʻʼ'\\x60]")
internal fun String.containsTerm(query: String): Boolean {
    val term = query.trim()
    if (contains(term, ignoreCase = true)) return true
    if (!apostrophe.containsMatchIn(this) && !apostrophe.containsMatchIn(term)) return false
    val simplified = term.replace(apostrophe, "")
    return simplified.isNotBlank() && replace(apostrophe, "").contains(simplified, ignoreCase = true)
}

fun now() = System.currentTimeMillis()

// Match the minute shown by the picker, even when it opens halfway through a minute.
internal fun defaultReminder(at: Long): Long = Math.floorDiv(at, 60_000L) * 60_000L + 3_600_000L

fun Long.local() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

fun LocalDateTime.millis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun LocalDate.millis() = atStartOfDay().millis()

val zero: BigDecimal = BigDecimal.ZERO
val one: BigDecimal = BigDecimal.ONE

fun String.num(): BigDecimal =
    if (length <= 64 && !contains('e', true)) replace(',', '.').toBigDecimalOrNull() ?: zero
    else zero

fun BigDecimal.plain(): String = stripTrailingZeros().toPlainString()

fun String.valid(positive: Boolean = true) =
    matches(Regex("""-?\d{1,15}([.,]\d{1,12})?""")) && (!positive || num() > zero)

fun digits(code: String): Int =
    runCatching { Currency.getInstance(code).defaultFractionDigits }
        .getOrDefault(2)
        .let { if (it < 0) 2 else it }

fun String.money(code: String, positive: Boolean = true) =
    valid(positive) && num().stripTrailingZeros().scale() <= digits(code)

const val EXPENSE = "expense"
const val INCOME = "earn"
const val TRANSFER = "transfer"
val categories =
    listOf(
        "food",
        "transport",
        "shopping",
        "bills",
        "health",
        "fun",
        "edu",
        "home",
        "other",
        "salary",
        "gift",
    )
val intervals = listOf("once", "dailyRepeat", "weekly", "monthly", "yearly")
const val SYSTEM_LANGUAGE = "system"
val languageNames =
    linkedMapOf(
        "en" to "English",
        "uz" to "O‘zbekcha",
        "ru" to "Русский",
        "es" to "Español",
        "de" to "Deutsch",
        "fr" to "Français",
        "it" to "Italiano",
        "pt" to "Português",
        "zh" to "中文",
        "ja" to "日本語",
        "ko" to "한국어",
        "ar" to "العربية",
        "hi" to "हिन्दी",
        "tr" to "Türkçe",
        "id" to "Bahasa Indonesia",
        "pl" to "Polski",
        "uk" to "Українська",
        "nl" to "Nederlands",
        "vi" to "Tiếng Việt",
        "th" to "ไทย",
        "bn" to "বাংলা",
    )
val currencyCodes by lazy {
    (listOf(
            "EUR",
            "USD",
            "GBP",
            "JPY",
            "CNY",
            "RUB",
            "INR",
            "AED",
            "CHF",
            "CAD",
            "AUD",
            "XCG",
            "ZWG",
            "SLE",
            "VED",
        ) + Currency.getAvailableCurrencies().map { it.currencyCode }.sorted())
        .distinct()
        .filterNot { it in listOf("XXX", "XTS") }
}

@Serializable
data class Prefs(
    val language: String = SYSTEM_LANGUAGE,
    val theme: String = "system",
    val base: String = "EUR",
    val mode: String = "full",
    val accent: Int = 0,
    val scale: Float = 1f,
    val contrast: Boolean = false,
    val animate: Boolean = true,
    val hide: Boolean = false,
    val lock: Boolean = false,
    val secure: Boolean = false,
    val blocks: List<String> = listOf("month", "recent", "fromNotes", "upcoming"),
    val hidden: Set<String> = emptySet(),
    val quiet: Boolean = false,
    val start: Int = 22,
    val end: Int = 8,
    val tone: String = "dawn",
    val notify: Boolean = true,
    val sunday: Boolean = false,
    val defaultAccount: String = "",
    val sort: String = "newest",
)

@Serializable
data class Item(
    val id: String = id(),
    val text: String = "",
    val price: String = "",
    val checked: Boolean = false,
)

@Serializable data class Attachment(val key: String, val name: String, val mime: String)

@Serializable
data class Note(
    val id: String = id(),
    val title: String = "",
    val body: String = "",
    val created: Long = now(),
    val updated: Long = created,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val trash: Long = 0,
    val locked: Boolean = false,
    val folder: String = "",
    val tags: String = "",
    val color: Int = 0,
    val cover: Int = 0,
    val currency: String = "EUR",
    val tasks: List<Item> = emptyList(),
    val files: List<Attachment> = emptyList(),
    val reminder: Long = 0,
) {
    val active
        get() = !archived && trash == 0L

    val plan
        get() = tasks.sumOf { it.price.num() }

    fun matches(q: String) =
        locked && q.isBlank() ||
            !locked &&
                (listOf(title, body, folder, tags) + tasks.map { it.text }).any {
                    it.containsTerm(q)
                }
}

@Serializable
data class Account(
    val id: String = id(),
    val name: String = "",
    val currency: String = "EUR",
    val opening: String = "0",
    val kind: String = "cash",
    val exclude: Boolean = false,
)

@Serializable
data class Entry(
    val id: String = id(),
    val title: String = "",
    val type: String = EXPENSE,
    val amount: String = "",
    val currency: String = "EUR",
    val date: Long = now(),
    val category: String = "other",
    val memo: String = "",
    val account: String = "",
    val to: String = "",
    val received: String = "",
    val fee: String = "",
    val note: String = "",
    val item: String = "",
    val rate: String = "",
    val base: String = "EUR",
    val person: String = "",
    val owed: String = "",
    val refundOf: String = "",
    val category2: String = "",
    val part: String = "",
    val receipt: Attachment? = null,
    val receiptItems: List<ReceiptLine> = emptyList(),
    val receiptDiscount: String = "",
) {
    val cost
        get() =
            when (type) {
                INCOME -> zero
                TRANSFER -> fee.num()
                else -> amount.num()
            }

    val earning
        get() = if (type == INCOME) amount.num() else zero

    fun matches(q: String) =
        receiptItems.any { it.name.containsTerm(q) } ||
            listOf(title, memo, amount, currency, person).any { it.containsTerm(q) }

    fun fraction(cat: String = ""): BigDecimal =
        when (cat) {
            "" -> cost
            category -> cost - part.num()
            category2 -> part.num()
            else -> zero
        }
}

@Serializable
data class Budget(
    val id: String = id(),
    val limit: String = "",
    val currency: String = "EUR",
    val category: String = "",
    val period: String = "month",
)

@Serializable
data class Goal(
    val id: String = id(),
    val name: String = "",
    val amount: String = "",
    val currency: String = "EUR",
    val saved: String = "0",
    val date: Long = 0,
)

@Serializable
data class Bill(
    val id: String = id(),
    val name: String = "",
    val amount: String = "",
    val currency: String = "EUR",
    val date: Long = now(),
    val repeat: String = "monthly",
    val category: String = "bills",
    val account: String = "",
    val anchor: Int = 0,
    val originalMonth: Int = 0,
) {
    fun next(): Bill? {
        val d = date.local()
        val day = anchor.takeIf { it > 0 } ?: d.dayOfMonth
        val month = originalMonth.takeIf { it > 0 } ?: d.monthValue
        val next =
            when (repeat) {
                "dailyRepeat" -> d.plusDays(1)
                "weekly" -> d.plusWeeks(1)
                "monthly" ->
                    d.withDayOfMonth(1).plusMonths(1).let {
                        it.withDayOfMonth(minOf(day, it.toLocalDate().lengthOfMonth()))
                    }
                "yearly" ->
                    d.withDayOfMonth(1).plusYears(1).withMonth(month).let {
                        it.withDayOfMonth(minOf(day, it.toLocalDate().lengthOfMonth()))
                    }
                else -> return null
            }
        return copy(date = next.millis(), anchor = day, originalMonth = month)
    }
}

@Serializable
data class Ledger(
    val schema: Int = 1,
    val importedQalam: Boolean = false,
    val ready: Boolean = false,
    val prefs: Prefs = Prefs(),
    val notes: List<Note> = emptyList(),
    val entries: List<Entry> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val custom: List<String> = emptyList(),
    val rates: Map<String, String> = emptyMap(),
    val ratesDate: String = "",
) {
    fun account(key: String) = accounts.find { it.id == key }

    fun note(key: String) = notes.find { it.id == key }

    fun rate(code: String, target: String = prefs.base): BigDecimal? {
        if (code == target) return one
        val a = rates[code]?.num() ?: return null
        val b = rates[target]?.num() ?: return null
        return if (a > zero && b > zero) a.divide(b, 12, RoundingMode.HALF_UP) else null
    }

    fun factor(e: Entry, target: String = prefs.base): BigDecimal? =
        when {
            e.currency == target -> one
            e.base == target && e.rate.valid() -> e.rate.num()
            else -> rate(e.currency, target)
        }

    fun balance(a: Account): BigDecimal =
        a.opening.num() +
            entries.sumOf {
                when (a.id) {
                    it.account ->
                        if (it.type == INCOME) it.amount.num()
                        else -(it.amount.num() + it.fee.num())
                    it.to -> it.received.num()
                    else -> zero
                }
            }

    fun totals(): Map<String, BigDecimal> =
        accounts
            .filterNot { it.exclude }
            .groupBy { it.currency }
            .mapValues { (_, items) -> items.sumOf { balance(it) } }

    fun transactions(span: Span) = entries.filter { it.date in span.start until span.end }

    fun spent(b: Budget, today: LocalDate): BigDecimal =
        transactions(span(b.period, today, prefs.sunday)).sumOf {
            it.fraction(b.category) * (factor(it, b.currency) ?: zero)
        }

    fun allowance(today: LocalDate): BigDecimal? {
        val b =
            budgets.find {
                it.period == "month" && it.category.isBlank() && it.currency == prefs.base
            } ?: return null
        val month = span("month", today)
        if (transactions(month).any { it.cost > zero && factor(it) == null }) return null
        var available = b.limit.num() - spent(b, today)
        for (bill in bills) {
            var next: Bill? = bill
            var count = 0
            while (next != null && next.date < month.end) {
                val r = rate(next.currency) ?: return null
                available -= next.amount.num() * r
                if (++count > 3700) return null
                next = next.next()
            }
        }
        return available
            .max(zero)
            .divide(
                (today.lengthOfMonth() - today.dayOfMonth + 1).toBigDecimal(),
                digits(b.currency),
                RoundingMode.DOWN,
            )
    }

    fun post(e: Entry, billId: String = ""): Ledger =
        copy(
            entries = listOf(e) + entries.filterNot { it.id == e.id },
            // Retrying a save or editing the same entry must not skip the next due period.
            bills =
                if (billId.isEmpty() || entries.any { it.id == e.id }) bills
                else bills.mapNotNull { if (it.id == billId) it.next() else it },
            notes =
                if (e.item.isBlank()) notes
                else
                    notes.map { n ->
                        if (n.id != e.note) n
                        else
                            n.copy(
                                tasks =
                                    n.tasks.map {
                                        if (it.id == e.item) it.copy(checked = true) else it
                                    }
                            )
                    },
        )

    fun removeNote(key: String) =
        copy(
            notes = notes.filterNot { it.id == key },
            entries = entries.map { if (it.note == key) it.copy(note = "", item = "") else it },
        )

    fun similar(e: Entry) =
        entries.any {
            it.id != e.id &&
                it.type == e.type &&
                it.amount.num().compareTo(e.amount.num()) == 0 &&
                it.currency == e.currency &&
                it.title.equals(e.title, true) &&
                it.date.local().toLocalDate() == e.date.local().toLocalDate()
        }

    fun attachments() =
        (notes.flatMap { it.files } + entries.mapNotNull { it.receipt }).distinctBy { it.key }
}

internal data class NoteSpending(val total: BigDecimal, val missing: Boolean)

internal fun Ledger.noteSpending(note: Note): NoteSpending {
    var total = zero
    var missing = false
    for (entry in entries) {
        if (entry.note != note.id || entry.cost.signum() == 0) continue
        val factor = factor(entry, note.currency)
        if (factor == null) missing = true else total += entry.cost * factor
    }
    return NoteSpending(total, missing)
}

data class Span(val start: Long, val end: Long) {
    val days
        get() = end.local().toLocalDate().toEpochDay() - start.local().toLocalDate().toEpochDay()
}

fun span(unit: String, date: LocalDate, sunday: Boolean = false): Span {
    val start =
        when (unit) {
            "week" ->
                date.with(
                    TemporalAdjusters.previousOrSame(
                        if (sunday) DayOfWeek.SUNDAY else DayOfWeek.MONDAY
                    )
                )
            "month" -> date.withDayOfMonth(1)
            "year" -> date.withDayOfYear(1)
            else -> date
        }
    return Span(start.millis(), start.shift(unit, 1).millis())
}

fun LocalDate.shift(period: String, n: Long) =
    when (period) {
        "week" -> plusWeeks(n)
        "month" -> plusMonths(n)
        "year" -> plusYears(n)
        else -> plusDays(n)
    }

fun ratio(a: BigDecimal, b: BigDecimal) =
    if (b <= zero) 0f else a.divide(b, 5, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)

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
fun calculate(raw: String): BigDecimal? =
    runCatching {
            val s = raw.replace(',', '.').replace(" ", "").replace('×', '*').replace('÷', '/')
            require(
                s.length <= 160 && s.matches(Regex("""-?\d+(?:\.\d+)?(?:[-+*/]\d+(?:\.\d+)?)*"""))
            )
            val tokens =
                Regex("""\d+(?:\.\d+)?|[-+*/]""")
                    .findAll(s.removePrefix("-"))
                    .map { it.value }
                    .toList()
            var total = zero
            var term = tokens[0].toBigDecimal() * (if (s.startsWith('-')) -one else one)
            for (i in 1 until tokens.size step 2) {
                val n = tokens[i + 1].toBigDecimal()
                when (tokens[i]) {
                    "*" -> term *= n
                    "/" -> term = term.divide(n, 12, RoundingMode.HALF_UP)
                    else -> {
                        total += term
                        term = if (tokens[i] == "+") n else -n
                    }
                }
            }
            total + term
        }
        .getOrNull()
