package com.mukhammadsodikh.uz.qalam.util

import com.mukhammadsodikh.uz.qalam.data.Expense
import java.util.Currency

/**
 * Turns free text such as "taksi 25k uzs" into amount + currency + title + category.
 * Works across Uzbek (Latin/Cyrillic), Russian and English, tolerates typos, and learns
 * from the user's own past expenses (same word -> same category).
 */
object SmartParser {
    data class Result(val amount: Double?, val currency: String?, val title: String, val category: Cat?)

    /* ------------------------------------------------------------ number + currency */

    private val numRx = Regex(
        """(\d{1,3}(?:[ \u00A0,]\d{3})+(?:\.\d+)?|\d{1,3}(?:\.\d{3}){2,}|\d+(?:[.,]\d+)?)(?:\s?(k|к|ming|тыс|mln|млн|m)(?![\p{L}]))?""",
        RegexOption.IGNORE_CASE
    )
    private val groupedA = Regex("""^\d{1,3}(?:[ ,]\d{3})+(?:\.\d+)?$""")
    private val groupedB = Regex("""^\d{1,3}(?:\.\d{3}){2,}$""")
    private val tokenRx = Regex("""[\p{L}\u0024\u20AC\u20BD\u20B8\u00A3\u00A5'\u2019\u02BB\u02BC]+""")

    private val iso: Set<String> by lazy { Currency.getAvailableCurrencies().map { it.currencyCode }.toSet() }

    private fun multiplier(unit: String): Double = when (unit.lowercase()) {
        "k", "к", "ming", "тыс" -> 1_000.0
        "m", "mln", "млн" -> 1_000_000.0
        else -> 1.0
    }

    private fun toNumber(raw: String): Double {
        val s = raw.replace("\u00A0", " ")
        return when {
            groupedA.matches(s) -> s.replace(" ", "").replace(",", "").toDouble()
            groupedB.matches(s) -> s.replace(".", "").toDouble()
            else -> s.replace(',', '.').toDouble()
        }
    }

    private fun normApos(s: String) = s.lowercase().replace('\u2019', '\'').replace('\u02BB', '\'').replace('\u02BC', '\'')

    /* ------------------------------------------------------------ phonetic folding */

    private val cyr = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e", 'ж' to "j", 'з' to "z", 'и' to "i",
        'й' to "i", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t",
        'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "z", 'ч' to "C", 'ш' to "S", 'щ' to "S", 'ъ' to "", 'ы' to "i", 'ь' to "",
        'э' to "e", 'ю' to "yu", 'я' to "ya", 'ў' to "o", 'қ' to "k", 'ғ' to "g", 'ҳ' to "h", 'ї' to "i", 'є' to "e", 'і' to "i"
    )

    /** Same sound -> same letters: "kofe", "coffee", "кофе" all fold to the same word. */
    fun fold(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw.lowercase()) sb.append(cyr[ch] ?: ch.toString())
        var s = sb.toString()
        s = s.replace(Regex("[\u02BB\u02BC\u2019`\u00B4]"), "'")
        s = s.replace("o'", "o").replace("g'", "g").replace("'", "")
        s = s.replace("sh", "S").replace("ch", "C").replace("kh", "h").replace("ph", "f").replace("ts", "z")
        s = s.replace('x', 'h').replace('q', 'k').replace('w', 'v').replace('c', 'k').replace('y', 'i')
        s = s.replace(Regex("(.)\\1+"), "$1")
        return s
    }

    private fun dist(a: String, b: String, limit: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > limit) return limit + 1
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                val c = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + c)
            }
            prev = cur
        }
        return prev[b.length]
    }

    private val wordRx = Regex("""[\p{L}']+""")

    private val keyIndex: List<Pair<String, Cat>> by lazy {
        Lexicon.words.flatMap { (cat, blob) ->
            blob.split(Regex("""\s+""")).filter { it.length >= 2 }.map { fold(it) to cat }
        }.distinct()
    }

    private fun tokens(text: String): List<String> =
        wordRx.findAll(text).map { fold(it.value) }.filter { it.length >= 3 }.toList()

    /** Score of one folded token against the keyword bank, per category. */
    private fun scoreToken(t: String, into: MutableMap<Cat, Double>) {
        val lim = if (t.length >= 8) 2 else 1
        for ((k, cat) in keyIndex) {
            val s = when {
                t == k -> 3.0
                k.length >= 4 && t.startsWith(k) -> 2.5
                t.length >= 5 && k.startsWith(t) -> 1.4
                t.length >= 4 && k.length >= 4 && dist(t, k, lim) <= lim -> 2.0
                else -> 0.0
            }
            if (s > 0) into[cat] = (into[cat] ?: 0.0) + s
        }
    }

    /** Past expenses teach the parser: a word you filed under a category before wins next time. */
    private fun scoreHistory(toks: List<String>, history: List<Expense>, into: MutableMap<Cat, Double>) {
        if (history.isEmpty() || toks.isEmpty()) return
        val set = toks.toSet()
        val seen = HashMap<Cat, Int>()
        for (e in history) {
            if (e.title.isBlank()) continue
            if (tokens(e.title).any { it in set }) {
                val c = Cat.from(e.cat)
                seen[c] = (seen[c] ?: 0) + 1
            }
        }
        for ((cat, n) in seen) into[cat] = (into[cat] ?: 0.0) + 4.0 + 1.5 * minOf(n, 5)
    }

    fun guessCategory(text: String, history: List<Expense> = emptyList()): Cat? {
        val toks = tokens(text)
        if (toks.isEmpty()) return null
        val scores = HashMap<Cat, Double>()
        toks.forEach { scoreToken(it, scores) }
        scoreHistory(toks, history, scores)
        val best = scores.entries.filter { it.key != Cat.OTHER }.maxByOrNull { it.value } ?: return null
        return if (best.value >= 1.4) best.key else null
    }

    /* ------------------------------------------------------------ parse */

    fun parse(input: String, history: List<Expense> = emptyList()): Result {
        val text = input.trim()
        if (text.isEmpty()) return Result(null, null, "", null)

        var amount: Double? = null
        var rest = text
        val m = numRx.findAll(text).lastOrNull()
        if (m != null) {
            amount = toNumber(m.groupValues[1]) * multiplier(m.groupValues[2])
            rest = text.removeRange(m.range)
        }

        // currency: known words anywhere, or any ISO code (even lowercase) right next to the amount
        var currency: String? = null
        var curToken: String? = null
        for (t in tokenRx.findAll(text)) {
            if (m != null && t.range.first >= m.range.first && t.range.last <= m.range.last) continue
            val norm = normApos(t.value)
            var code = Lexicon.currencies[norm]
            if (code == null && t.value.length == 3) {
                val upper = t.value.uppercase()
                val typedUpper = t.value == upper
                val adjacent = m != null && (
                    (t.range.first > m.range.last && text.substring(m.range.last + 1, t.range.first).isBlank()) ||
                    (t.range.last < m.range.first && text.substring(t.range.last + 1, m.range.first).isBlank())
                )
                if (upper in iso && (typedUpper || adjacent)) code = upper
            }
            if (code != null) {
                currency = code
                curToken = t.value
                break
            }
        }
        if (curToken != null) rest = rest.replaceFirst(curToken, "")

        val title = rest.replace(Regex("""\s+"""), " ").trim().trim('-', ':', ',', '.', '·', '–').trim()
        return Result(amount, currency, title, guessCategory(title.ifBlank { text }, history))
    }
}
