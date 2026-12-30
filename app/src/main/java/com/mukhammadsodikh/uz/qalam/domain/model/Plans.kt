package com.mukhammadsodikh.uz.qalam.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Budget(
    val id: String = id(),
    val limit: String = "",
    val currency: String = "EUR",
    val category: String = "",
    val period: String = "month",
)

@Serializable
data class Goal(
    val id: String = id(),
    val name: String = "",
    val amount: String = "",
    val currency: String = "EUR",
    val saved: String = "0",
    val date: Long = 0,
)

@Serializable
data class Bill(
    val id: String = id(),
    val name: String = "",
    val amount: String = "",
    val currency: String = "EUR",
    val date: Long = now(),
    val repeat: String = "monthly",
    val category: String = "bills",
    val account: String = "",
    val anchor: Int = 0,
    val originalMonth: Int = 0,
) {
    fun next(): Bill? = advance(1)

    internal fun advance(periods: Long): Bill? {
        if (periods == 0L) return this
        val d = date.local()
        val day = anchor.takeIf { it > 0 } ?: d.dayOfMonth
        val month = originalMonth.takeIf { it > 0 } ?: d.monthValue
        val next =
            when (repeat) {
                "dailyRepeat" -> d.plusDays(periods)
                "weekly" -> d.plusWeeks(periods)
                "monthly" ->
                    d.withDayOfMonth(1).plusMonths(periods).let {
                        it.withDayOfMonth(minOf(day, it.toLocalDate().lengthOfMonth()))
                    }
                "yearly" ->
                    d.withDayOfMonth(1).plusYears(periods).withMonth(month).let {
                        it.withDayOfMonth(minOf(day, it.toLocalDate().lengthOfMonth()))
                    }
                else -> return null
            }
        return copy(date = next.millis(), anchor = day, originalMonth = month)
    }
}
