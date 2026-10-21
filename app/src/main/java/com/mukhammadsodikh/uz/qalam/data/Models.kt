package com.mukhammadsodikh.uz.qalam.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Note(
    val id: Long,
    val title: String,
    val body: String,
    val color: Int,
    val pinned: Boolean,
    val created: Long,
    val updated: Long
)

data class Expense(
    val id: Long,
    val title: String,
    val amount: Double,
    val currency: String,
    val cat: String,
    val date: Long
)

data class Settings(
    val lang: String = "uz",
    val theme: Int = 0,          // 0 system, 1 light, 2 dark, 3 amoled
    val dynamic: Boolean = false,
    val accent: Int = 0,
    val haptics: Boolean = true,
    val currency: String = "USD",
    val recents: List<String> = emptyList(),
    val budgets: Map<String, Double> = emptyMap()
)

class Store(context: Context) {
    private val dir = context.filesDir
    private val file = File(dir, "qalam_data.json")

    private fun <T> JSONArray?.toList(map: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return List(length()) { i -> map(getJSONObject(i)) }
    }

    fun load(): Pair<List<Note>, List<Expense>> {
        if (!file.exists()) return emptyList<Note>() to emptyList<Expense>()
        return try {
            val root = JSONObject(file.readText())
            val notes = root.optJSONArray("notes").toList { o ->
                Note(
                    o.getLong("id"), o.optString("title"), o.optString("body"), o.optInt("color"),
                    o.optBoolean("pinned"), o.optLong("created"), o.optLong("updated")
                )
            }
            val expenses = root.optJSONArray("expenses").toList { o ->
                Expense(
                    o.getLong("id"), o.optString("title"), o.getDouble("amount"),
                    o.optString("currency", "USD"), o.optString("cat", "OTHER"), o.optLong("date")
                )
            }
            notes to expenses
        } catch (e: Exception) {
            emptyList<Note>() to emptyList<Expense>()
        }
    }

    fun save(notes: List<Note>, expenses: List<Expense>) {
        val root = JSONObject()
        root.put("notes", JSONArray().apply {
            notes.forEach { n ->
                put(
                    JSONObject().put("id", n.id).put("title", n.title).put("body", n.body)
                        .put("color", n.color).put("pinned", n.pinned)
                        .put("created", n.created).put("updated", n.updated)
                )
            }
        })
        root.put("expenses", JSONArray().apply {
            expenses.forEach { e ->
                put(
                    JSONObject().put("id", e.id).put("title", e.title).put("amount", e.amount)
                        .put("currency", e.currency).put("cat", e.cat).put("date", e.date)
                )
            }
        })
        val tmp = File(dir, "qalam_data.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(root.toString())
            tmp.delete()
        }
    }
}
