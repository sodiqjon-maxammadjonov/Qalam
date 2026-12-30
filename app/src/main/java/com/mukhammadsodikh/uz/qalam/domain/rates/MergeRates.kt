package com.mukhammadsodikh.uz.qalam.domain.rates

import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.repository.RateQuote

/** Preserve manual currencies only if the two lists share a reference currency. */
internal fun Ledger.withRates(quote: RateQuote): Ledger? {
    val fresh = quote.rates
    val bridge = fresh.keys.firstOrNull { it in rates }
    if (rates.isNotEmpty() && bridge == null) return null
    val extra = if (bridge == null) emptyMap() else
        rates.filterKeys { it !in fresh }.mapValues { (code, _) ->
            val converted = rate(code, bridge) ?: return null
            (converted * fresh.getValue(bridge).num()).plain()
        }
    return copy(rates = fresh + extra, ratesDate = quote.date)
}
