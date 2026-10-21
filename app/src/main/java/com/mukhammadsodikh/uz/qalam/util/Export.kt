package com.mukhammadsodikh.uz.qalam.util

import com.mukhammadsodikh.uz.qalam.data.Expense
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Export {
    private fun esc(s: String): String = "\"" + s.replace("\"", "\"\"") + "\""

    fun csv(expenses: List<Expense>): String {
        val f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val zone = ZoneId.systemDefault()
        val sb = StringBuilder("date,title,category,amount,currency\n")
        expenses.sortedBy { it.date }.forEach { e ->
            sb.append(Instant.ofEpochMilli(e.date).atZone(zone).format(f)).append(',')
                .append(esc(e.title)).append(',').append(e.cat).append(',')
                .append(Fmt.plain(e.amount)).append(',').append(e.currency).append('\n')
        }
        return sb.toString()
    }
}
