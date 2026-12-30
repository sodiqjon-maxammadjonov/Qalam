package com.mukhammadsodikh.uz.qalam.domain.rates

import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.repository.RateQuote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MergeRatesTest {
    private val quote = RateQuote(mapOf("EUR" to "1", "USD" to "0.9"), "2026-03-20")

    @Test
    fun firstUpdateUsesProviderValuesAndDate() {
        val updated = requireNotNull(Ledger().withRates(quote))
        assertEquals(quote.rates, updated.rates)
        assertEquals(quote.date, updated.ratesDate)
    }

    @Test
    fun manualRatesAreConvertedThroughTheSharedCurrency() {
        val original = Ledger(rates = mapOf("USD" to "1", "UZS" to "0.00008"))
        val updated = requireNotNull(original.withRates(quote))
        assertEquals("0.000072", updated.rates["UZS"])
        assertEquals("0.9", updated.rates["USD"])
        assertEquals("0.00008", original.rates["UZS"])
    }

    @Test
    fun unrelatedCurrenciesCannotBeMerged() {
        assertNull(Ledger(rates = mapOf("UZS" to "1")).withRates(quote))
    }
}
