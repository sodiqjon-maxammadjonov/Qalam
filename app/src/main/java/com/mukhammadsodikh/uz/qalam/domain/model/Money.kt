package com.mukhammadsodikh.uz.qalam.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Currency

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

fun ratio(a: BigDecimal, b: BigDecimal) =
    if (b <= zero) 0f else a.divide(b, 5, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
