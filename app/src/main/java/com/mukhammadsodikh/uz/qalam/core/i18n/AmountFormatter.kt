package com.mukhammadsodikh.uz.qalam.core.i18n

import com.mukhammadsodikh.uz.qalam.domain.model.digits
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

internal fun formatAmount(n: BigDecimal, code: String, locale: Locale): String {
    val f = NumberFormat.getNumberInstance(locale)
    f.maximumFractionDigits = digits(code)
    f.roundingMode = RoundingMode.HALF_UP
    val symbol =
        when (code) {
            "EUR" -> "€"
            "USD" -> "$"
            "RUB" -> "₽"
            "JPY" -> "¥"
            "GBP" -> "£"
            "INR" -> "₹"
            else -> code
        }
    return f.format(n) + "\u00A0" + symbol
}
