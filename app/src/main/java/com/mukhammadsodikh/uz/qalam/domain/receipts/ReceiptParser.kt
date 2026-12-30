package com.mukhammadsodikh.uz.qalam.domain.receipts

import com.mukhammadsodikh.uz.qalam.domain.model.ReceiptLine
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.valid
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

data class FiscalReceipt(val total: String, val time: Long)

fun fiscalReceipt(payload: String): FiscalReceipt? {
    // Only read the structured fields of the Russian fiscal format. Never open a QR link.
    if (payload.length !in 30..512 || "://" in payload) return null
    val pairs =
        payload.trim().split('&').map { it.substringBefore('=') to it.substringAfter('=', "") }
    val fields = pairs.toMap()
    if (pairs.size != fields.size || fields["n"] != "1") return null
    if (!fields["fn"].orEmpty().matches(Regex("""\d{16}"""))) return null
    if (listOf("i", "fp").any { !fields[it].orEmpty().matches(Regex("""\d{1,12}""")) }) return null
    val sum = fields["s"].orEmpty()
    if (!sum.money("RUB")) return null
    val time =
        runCatching {
                val format =
                    DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmm[ss]")
                        .withResolverStyle(ResolverStyle.STRICT)
                LocalDateTime.parse(fields.getValue("t"), format).millis()
            }
            .getOrNull() ?: return null
    return FiscalReceipt(sum.num().plain(), time)
}

data class ParsedReceipt(
    val rows: List<ReceiptLine>,
    val total: String,
    val printed: Boolean,
    val text: String,
    val currency: String = "",
    val discount: String = "",
    val fiscal: FiscalReceipt? = null,
    val warning: Boolean = false,
    val faint: Boolean = false,
) {
    val sum
        get() = rows.sumOf { it.amount.num() }

    fun matches(amount: String) =
        rows.isNotEmpty() &&
            amount.valid() &&
            (sum.compareTo(amount.num()) == 0 ||
                (sum - discount.num()).compareTo(amount.num()) == 0)

    fun score(target: String): Int {
        val consistent = matches(target)
        val qty =
            rows.count {
                it.quantity.isNotEmpty() &&
                    (it.quantity.num() * it.unitPrice.num() - it.amount.num()).abs() <=
                        BigDecimal("0.01")
            }
        return (if (consistent) 100 else 0) +
            (if (printed) 15 else 0) +
            (if (printed && total.num().compareTo(target.num()) == 0) 10 else 0) +
            (if (!consistent && target.valid() && sum > target.num()) -8 else 0) +
            rows.size.coerceAtMost(24) +
            qty.coerceAtMost(8)
    }
}

fun bestReceipt(options: List<ParsedReceipt>, fiscal: FiscalReceipt?): ParsedReceipt {
    val verified =
        options.filter { it.printed && it.matches(it.total) }.maxByOrNull { it.rows.size }
    val target =
        fiscal?.total
            ?: verified?.total
            ?: options
                .filter { it.printed }
                .groupingBy { it.total }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                .orEmpty()
    val winner = options.maxBy { it.score(target) }
    val total = target.ifBlank { winner.total }
    val conflict = options.any { it.printed && it.total != total }
    return winner.copy(
        total = total,
        printed = target.isNotEmpty(),
        fiscal = fiscal,
        currency = if (fiscal != null) "RUB" else winner.currency,
        warning = conflict || (winner.rows.isNotEmpty() && !winner.matches(total)),
    )
}

// Normalize only the numeric context. In product names O and 0 are distinct.
private val decimalGap = Regex("""(?<=\d)\s*([.,])\s+(?=\d{1,2}(?:\s|$|[₽€£]))""")
private val decimalZeros = Regex("""(?<=\d[.,])[oOОо]{1,2}(?=\s|$|[₽€£])""")
private val grand =
    Regex(
        """^[^\p{L}\d]*(?:итого?(?:\s+к\s+оплате)?|к\s*оплате|всего\s+к\s+оплате|grand\s*total|total(?:\s+due)?|amount\s+due|jami|umumiy|to[‘’ʻ']lov|gesamt|suma|montant|yakuniy)(?![\p{L}])""",
        RegexOption.IGNORE_CASE,
    )
private val service =
    Regex(
        """(?:^|\s)(?:subtotal|sub.total|подытог|итого\s+скид|цена\s+за|кол-во|наименован|единиц|ооо\s|документ|торговый зал|номер смены|касса(?![\p{L}\d_])|организация|магазин\s*№|терминал|телефон|адр\.|адм\.|фискальн|промежут|скидк|сумма|оплат|безнал|налич|сдача|карт[аоы]|возврат|ндс|инн|зн\s|ккт|кассир|кассов|приход|чек|фд\s|фн\s|фпд|адрес|смена|итоговая\s+скидка|бонус|покупок|балл|спасибо|скидок|tax\b|vat\b|cash\b|payment|credit|visa|mastercard|change\b|card\b|discount|receipt|thank|tel\b|www\.|chek|soliq|naqd|qaytim|chegirma|qqs|karta|plastik)""",
        RegexOption.IGNORE_CASE,
    )
private val stamp = Regex("""(?:\d{1,4}[-./]\d{1,2}[-./]\d{2,4}|\d{1,2}:\d\d|https?://)""")
private val tailPrice =
    Regex(
        """(?<![\d.,])(-?(?:\d{1,3}(?:[ ,.'’]\d{3})+|\d{1,12})(?:[,.]\d{1,2})?)\s*(?:₽|р\.?|руб\.?|RUB|USD|EUR|сум|so.m|UZS|€|\x24|£)?\s*[А-ЯA-Z*]?\s*$""",
        RegexOption.IGNORE_CASE,
    )
private val qty =
    Regex(
        """(\d{1,6}(?:[.,]\d{1,3})?)\s*(?:кг|шт\.?|pcs|kg)?\s*[xх×*@]\s*(\d{1,9}(?:[.,]\d{1,2})?)\s*""",
        RegexOption.IGNORE_CASE,
    )
// Java 19+ uses ASCII word boundaries by default. Keep Cyrillic labels consistent with Android.
private val discountLabel =
    Regex("""^(?:скидка|сумма скидки|итого скидка|discount|chegirma)(?![\p{L}\d_])""", RegexOption.IGNORE_CASE)
private val itemIndex = Regex("""^\s*(?:№?\s*\d{1,3}[.)]\s*|\d{8,14}\s+)""")
private val sep = Regex("""[ '’]""")

private fun price(raw: String): String {
    val n = raw.replace(sep, "")
    val dot = n.indexOfLast { it == '.' || it == ',' }
    val value =
        if (dot >= 0 && n.length - dot in 2..3)
            n.take(dot).replace(",", "").replace(".", "") + "." + n.drop(dot + 1)
        else n.replace(",", "").replace(".", "")
    return if (value.valid()) value.num().plain() else ""
}

fun parseReceipt(text: String): ParsedReceipt {
    val rows = mutableListOf<ReceiptLine>()
    var total = ""
    var discount = zero
    var waiting = false
    var prev = ""
    var ended = false
    val normalized = text.replace('\u00a0', ' ').replace('\u202f', ' ').take(64000)
    for (raw in normalized.lineSequence().take(900)) {
        val line =
            raw.trim()
                .take(360)
                .replace(decimalGap) { it.groupValues[1] }
                .replace(decimalZeros) { "0".repeat(it.value.length) }
        if (line.isEmpty()) continue
        val match = tailPrice.find(line)
        var amount = match?.let { price(it.groupValues[1]) }.orEmpty()
        if (discountLabel.containsMatchIn(line)) {
            if (match != null) discount += price(match.groupValues[1].removePrefix("-")).num()
            prev = ""
            continue
        }
        if (
            grand.containsMatchIn(line) &&
                !line.contains("скид", true) &&
                !line.contains("tax", true) &&
                !line.contains("items", true)
        ) {
            if (amount.isNotBlank()) total = amount
            waiting = amount.isEmpty()
            ended = true
            continue
        }
        if (waiting && match != null && line.take(match.range.first).none { it.isLetter() }) {
            total = amount
            waiting = false
            continue
        }
        waiting = false
        if (ended) continue
        if (service.containsMatchIn(line) || stamp.containsMatchIn(line)) {
            prev = ""
            continue
        }
        val pair = qty.find(line)
        if (match == null) {
            if (line.count { it.isLetter() } >= 2) prev = line
            continue
        }
        if (amount.isEmpty()) {
            prev = ""
            continue
        }
        val count = pair?.groupValues?.get(1)?.replace(',', '.').orEmpty()
        val unit = pair?.groupValues?.get(2)?.replace(',', '.').orEmpty()
        if (pair != null && pair.range.last >= match.range.first) {
            amount = (count.num() * unit.num()).setScale(2, java.math.RoundingMode.HALF_UP).plain()
        }
        val head =
            line
                .take(pair?.range?.first ?: match.range.first)
                .trim(' ', '.', '-', '=', ':', '₽', '€', '$', '£', '*')
        val name = head.ifBlank { prev }.replace(itemIndex, "").trim(' ', '.', '-', '=', ':')
        prev = ""
        if (
            name.count { it.isLetter() } < 2 ||
                !amount.valid() ||
                amount.num() > BigDecimal("99999999999")
        )
            continue
        rows += ReceiptLine(name.take(160), amount, quantity = count, unitPrice = unit)
        if (rows.size >= 300) break
    }
    val code =
        when {
            Regex("""₽|(?<![\p{L}_])(?:руб|RUB)(?![\p{L}_])""", RegexOption.IGNORE_CASE).containsMatchIn(normalized) ->
                "RUB"
            Regex("""(?<![\p{L}_])(?:UZS|so[‘’ʻʼ'\x60]m|сум)(?![\p{L}_])""", RegexOption.IGNORE_CASE)
                .containsMatchIn(normalized) -> "UZS"
            "€" in normalized || "EUR" in normalized -> "EUR"
            "USD" in normalized -> "USD"
            else -> ""
        }
    val sum = rows.sumOf { it.amount.num() }
    val reduction =
        discount
            .takeIf {
                it > zero && it < sum && (total.isBlank() || (sum - it).compareTo(total.num()) == 0)
            }
            ?.plain()
            .orEmpty()
    return ParsedReceipt(
        rows,
        total.ifBlank { if (sum > zero) (sum - reduction.num()).plain() else "" },
        total.isNotBlank(),
        normalized,
        code,
        reduction,
    )
}

fun suggestedTotal(text: String) = parseReceipt(text).total
