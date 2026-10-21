package com.mukhammadsodikh.uz.qalam.util

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale

object Fmt {
    private val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '\u00A0' }

    fun money(amount: Double, code: String): String {
        val digits = try {
            Currency.getInstance(code).defaultFractionDigits
        } catch (e: Exception) {
            2
        }
        val df = DecimalFormat(if (digits > 0) "#,##0.##" else "#,##0", symbols)
        return df.format(amount) + "\u00A0" + code
    }

    fun plain(a: Double): String = BigDecimal.valueOf(a).stripTrailingZeros().toPlainString()

    fun localDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

    fun date(ms: Long, lang: String): String =
        localDate(ms).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag(lang)))

    fun dateOf(d: LocalDate, lang: String): String =
        d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag(lang)))

    fun shortDate(ms: Long, lang: String): String =
        localDate(ms).format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag(lang)))

    fun time(ms: Long): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
}
