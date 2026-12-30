package com.mukhammadsodikh.uz.qalam.domain.quickentry

import com.mukhammadsodikh.uz.qalam.domain.model.one
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import java.math.BigDecimal
import java.math.RoundingMode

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
