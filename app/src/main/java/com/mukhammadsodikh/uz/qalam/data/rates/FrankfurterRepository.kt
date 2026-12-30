package com.mukhammadsodikh.uz.qalam.data.rates

import com.mukhammadsodikh.uz.qalam.data.serialization.getStringOrNumber
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.one
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.repository.ExchangeRateRepository
import com.mukhammadsodikh.uz.qalam.domain.repository.RateQuote
import java.math.RoundingMode
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal class FrankfurterRepository : ExchangeRateRepository {
    override suspend fun latest(): RateQuote = withContext(Dispatchers.IO) {
        val c = URL("https://api.frankfurter.dev/v1/latest?base=EUR").openConnection()
        c.connectTimeout = 10000
        c.readTimeout = 12000
        val obj = JSONObject(c.getInputStream().bufferedReader().use { it.readText() })
        require(obj.getString("base") == "EUR")
        val r = obj.getJSONObject("rates")
        val rates =
            r.keys().asSequence().associateWith {
                one.divide(r.getStringOrNumber(it).num(), 12, RoundingMode.HALF_UP).plain()
            }
        RateQuote(mapOf("EUR" to "1") + rates, obj.getString("date"))
    }
}
