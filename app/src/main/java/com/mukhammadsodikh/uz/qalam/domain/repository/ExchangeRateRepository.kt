package com.mukhammadsodikh.uz.qalam.domain.repository

internal data class RateQuote(val rates: Map<String, String>, val date: String)

internal fun interface ExchangeRateRepository {
    suspend fun latest(): RateQuote
}
