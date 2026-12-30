package com.mukhammadsodikh.uz.qalam.data.migration

import android.content.Context
import com.mukhammadsodikh.uz.qalam.data.serialization.getStringOrNumber
import com.mukhammadsodikh.uz.qalam.domain.model.Budget
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.categories
import com.mukhammadsodikh.uz.qalam.domain.model.languageNames
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import java.io.File
import org.json.JSONObject

fun legacy(raw: String, p: Prefs = Prefs(), limits: String = ""): Ledger {
    val root = JSONObject(raw)
    require(
        root.optString("app", "qalam") == "qalam" &&
            root.optInt("version", 1) == 1 &&
            !root.has("schema") &&
            (root.has("expenses") || root.has("notes"))
    )
    fun <T> read(name: String, prefix: String, block: (JSONObject, String) -> T): List<T> {
        if (!root.has(name)) return emptyList()
        val data = root.getJSONArray(name)
        val seen = mutableMapOf<Long, Int>()
        return List(data.length()) {
            val item = data.getJSONObject(it)
            val key = item.getLong("id")
            val index = seen.getOrDefault(key, 0)
            seen[key] = index + 1
            block(item, prefix + key + if (index == 0) "" else "-$index")
        }
    }
    val notes =
        read("notes", "n") { n, key ->
            val created = n.optLong("created", now())
            Note(
                id = key,
                title = n.optString("title"),
                body = n.optString("body"),
                pinned = n.optBoolean("pinned"),
                color = n.optInt("color").coerceIn(0, 5),
                currency = p.base,
                created = created,
                updated = n.optLong("updated", created),
            )
        }
    val entries =
        read("expenses", "x") { e, key ->
            Entry(
                id = key,
                title = e.optString("title"),
                amount = e.getStringOrNumber("amount"),
                currency = e.optString("currency", p.base).uppercase(),
                date = e.getLong("date"),
                base = p.base,
                category = e.optString("cat").lowercase().takeIf { it in categories } ?: "other",
            )
        }
    val budgets =
        limits
            .split(';')
            .mapNotNull { s ->
                val code = s.substringBefore(':').uppercase()
                val n = s.substringAfter(':').toBigDecimalOrNull()
                if (code.length == 3 && n != null && n > zero)
                    Budget(id = "qalam-$code", currency = code, limit = n.plain())
                else null
            }
            .distinctBy { it.id }
    return Ledger(
        ready = true,
        prefs = p,
        notes = notes,
        entries = entries,
        budgets = budgets,
        importedQalam = true,
    )
}

fun Ledger.mergeQalam(old: Ledger) =
    copy(
        ready = true,
        importedQalam = true,
        notes = (notes + old.notes).distinctBy { it.id },
        entries = (entries + old.entries).distinctBy { it.id },
        budgets =
            (budgets +
                    old.budgets.filter { x ->
                        budgets.none {
                            it.period == x.period &&
                                it.currency == x.currency &&
                                it.category == x.category
                        }
                    })
                .distinctBy { it.id },
    )

internal fun Context.readQalam(language: String): Ledger? {
    val files =
        listOf("qalam_data.json", "qalam_data.tmp").map { File(filesDir, it) }.filter { it.isFile }
    val opts = getSharedPreferences("qalam_prefs", Context.MODE_PRIVATE)
    if (files.isEmpty() && opts.all.isEmpty()) return null
    val p =
        Prefs(
            language = opts.getString("lang", null)?.takeIf { it in languageNames } ?: language,
            theme =
                listOf("system", "light", "dark", "dark").getOrElse(opts.getInt("theme", 0)) {
                    "system"
                },
            accent = opts.getInt("accent", 0).coerceIn(0, 5),
            base = opts.getString("currency", "USD") ?: "USD",
            mode = "simple",
        )
    val budgets = opts.getString("budgets", "").orEmpty()
    if (files.isEmpty()) return legacy("""{"notes":[],"expenses":[]}""", p, budgets)
    for (file in files) {
        try {
            return legacy(file.readText(), p, budgets)
        } catch (e: Exception) {
            if (file == files.last()) throw e
        }
    }
    return null
}
