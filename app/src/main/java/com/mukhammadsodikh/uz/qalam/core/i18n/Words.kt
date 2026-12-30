package com.mukhammadsodikh.uz.qalam.core.i18n

import android.content.Context
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.SYSTEM_LANGUAGE
import com.mukhammadsodikh.uz.qalam.domain.model.initialLanguage
import com.mukhammadsodikh.uz.qalam.domain.reminders.Reminder
import java.util.Locale
import org.json.JSONObject

class Words(private val c: Context, lang: String) {
    val language = initialLanguage(
        if (lang == SYSTEM_LANGUAGE) c.resources.configuration.locales[0].language else lang
    )
    val locale = Locale.forLanguageTag(language)

    private fun read(code: String) =
        JSONObject(c.assets.open("i18n/$code.json").bufferedReader().use {
            it.readText().replace("{appName}", AppConfig.name(c))
        })

    private val map = runCatching { read(language) }.getOrElse { read("en") }

    private val fallback by lazy { read("en") }

    operator fun invoke(key: String) =
        if (map.has(key)) map.getString(key) else fallback.optString(key, key)
}

internal fun Reminder.title(d: Ledger, t: Words): String {
    if (bill) return d.bills.find { it.id == id }?.name?.ifBlank { null } ?: t(kind)
    val note = d.note(id) ?: return t(kind)
    if (note.locked) return t("lockedNote")
    return note.title.ifBlank { note.body.lineSequence().firstOrNull().orEmpty() }
        .ifBlank { t(kind) }.take(160)
}
