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
    val style: Int = 0,           // 0 glass, 1 clay, 2 neumorphism, 3 skeuomorphism
    val haptics: Boolean = true,
    val currency: String = "USD",
    val recents: List<String> = emptyList(),
    val budgets: Map<String, Double> = emptyMap()
)

private fun <T> JSONArray?.mapObjects(map: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return List(length()) { i -> map(getJSONObject(i)) }
}

class Store(context: Context) {
    private val dir = context.filesDir
    private val file = File(dir, "qalam_data.json")

    fun load(): Pair<List<Note>, List<Expense>> {
        if (!file.exists()) return emptyList<Note>() to emptyList<Expense>()
        return fromJson(file.readText()) ?: (emptyList<Note>() to emptyList<Expense>())
    }

    fun save(notes: List<Note>, expenses: List<Expense>) {
        val json = toJson(notes, expenses)
        val tmp = File(dir, "qalam_data.tmp")
        tmp.writeText(json)
        if (!tmp.renameTo(file)) {
            file.writeText(json)
            tmp.delete()
        }
    }

    companion object {
        fun toJson(notes: List<Note>, expenses: List<Expense>): String {
            val root = JSONObject()
            root.put("app", "qalam")
            root.put("version", 1)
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
            return root.toString()
        }

        /** Parses a Qalam data/backup string; null when it isn't valid. */
        fun fromJson(text: String): Pair<List<Note>, List<Expense>>? = try {
            val root = JSONObject(text)
            val notes = root.optJSONArray("notes").mapObjects { o ->
                Note(
                    o.getLong("id"), o.optString("title"), o.optString("body"), o.optInt("color"),
                    o.optBoolean("pinned"), o.optLong("created"), o.optLong("updated")
                )
            }
            val expenses = root.optJSONArray("expenses").mapObjects { o ->
                Expense(
                    o.getLong("id"), o.optString("title"), o.getDouble("amount"),
                    o.optString("currency", "USD"), o.optString("cat", "OTHER"), o.optLong("date")
                )
            }
            if (!root.has("notes") && !root.has("expenses")) null else notes to expenses
        } catch (e: Exception) {
            null
        }
    }
}
