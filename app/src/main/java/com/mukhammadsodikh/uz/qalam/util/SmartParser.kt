package com.mukhammadsodikh.uz.qalam.util

import java.util.Currency

/** Turns free text like "taksi 25k uzs" into amount + currency + title + category. */
object SmartParser {
    data class Result(val amount: Double?, val currency: String?, val title: String, val category: Cat?)

    private val numRx = Regex(
        """(\d{1,3}(?:[ \u00A0,]\d{3})+(?:\.\d+)?|\d+(?:[.,]\d+)?)(?:\s?(k|к|ming|тыс|mln|млн|m)(?![\p{L}]))?""",
        RegexOption.IGNORE_CASE
    )
    private val groupedRx = Regex("""^\d{1,3}(?:[ ,]\d{3})+(?:\.\d+)?$""")
    private val tokenRx = Regex("""[\p{L}\u0024\u20AC\u20BD\u20B8\u00A3\u00A5'\u2019\u02BB\u02BC]+""")

    private val iso: Set<String> by lazy { Currency.getAvailableCurrencies().map { it.currencyCode }.toSet() }

    private val alias = mapOf(
        "$" to "USD", "usd" to "USD", "dollar" to "USD", "dollor" to "USD", "доллар" to "USD", "долл" to "USD", "бакс" to "USD",
        "€" to "EUR", "eur" to "EUR", "euro" to "EUR", "евро" to "EUR",
        "₽" to "RUB", "rub" to "RUB", "руб" to "RUB", "рубль" to "RUB", "рублей" to "RUB", "rubl" to "RUB",
        "uzs" to "UZS", "sum" to "UZS", "so'm" to "UZS", "som" to "UZS", "сум" to "UZS", "сўм" to "UZS",
        "₸" to "KZT", "kzt" to "KZT", "тенге" to "KZT", "tenge" to "KZT",
        "£" to "GBP", "gbp" to "GBP", "¥" to "JPY", "cny" to "CNY", "yuan" to "CNY", "юань" to "CNY",
        "лира" to "TRY", "lira" to "TRY"
    )

    private fun multiplier(unit: String): Double = when (unit.lowercase()) {
        "k", "к", "ming", "тыс" -> 1_000.0
        "m", "mln", "млн" -> 1_000_000.0
        else -> 1.0
    }

    private fun toNumber(raw: String): Double {
        val s = raw.replace("\u00A0", " ")
        return if (groupedRx.matches(s)) s.replace(" ", "").replace(",", "").toDouble()
        else s.replace(',', '.').toDouble()
    }

    fun parse(input: String): Result {
        val text = input.trim()
        if (text.isEmpty()) return Result(null, null, "", null)

        var amount: Double? = null
        var rest = text
        val m = numRx.findAll(text).lastOrNull()
        if (m != null) {
            amount = toNumber(m.groupValues[1]) * multiplier(m.groupValues[2])
            rest = text.removeRange(m.range)
        }

        var currency: String? = null
        var curToken: String? = null
        for (t in tokenRx.findAll(rest)) {
            val norm = t.value.lowercase().replace('\u2019', '\'').replace('\u02BB', '\'').replace('\u02BC', '\'')
            val code = alias[norm]
                ?: if (t.value.length == 3 && t.value == t.value.uppercase() && t.value in iso) t.value else null
            if (code != null) {
                currency = code
                curToken = t.value
                break
            }
        }
        if (curToken != null) rest = rest.replaceFirst(curToken, "")

        val title = rest.replace(Regex("""\s+"""), " ").trim().trim('-', ':', ',', '.', '·', '–').trim()
        val low = text.lowercase()
        val cat = Cat.entries.firstOrNull { c -> c != Cat.OTHER && c.keys.any { low.contains(it) } }
        return Result(amount, currency, title, cat)
    }
}
