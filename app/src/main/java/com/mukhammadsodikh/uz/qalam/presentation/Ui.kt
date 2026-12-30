package com.mukhammadsodikh.uz.qalam.presentation

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import com.mukhammadsodikh.uz.qalam.MainActivity
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.core.i18n.formatAmount
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.categories
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.presentation.state.AppViewModel
import java.math.BigDecimal
import java.time.*
import java.time.format.DateTimeFormatter

class Ui(
    val a: MainActivity,
    val b: AppViewModel,
    val t: Words,
    val dark: Boolean,
    val today: LocalDate,
    ledger: State<Ledger>,
) {
    internal var undo by mutableStateOf<UndoRequest?>(null)
    val d by ledger

    val p
        get() = d.prefs

    val accent
        get() = palette.getOrElse(p.accent) { blue }

    val bg = if (dark) Color(0xFF0D1526) else Color(0xFFF5F7FC)
    val card = if (dark) Color(0xFF19253D) else Color.White
    val fg = if (dark) Color(0xFFF6F8FF) else ink
    val sub
        get() = if (p.contrast) fg else if (dark) Color(0xFFB4C0DB) else Color(0xFF606F89)

    val link
        get() = if (dark) blend(accent, Color.White, .45f) else accent

    val warm
        get() = if (dark) Color(0xFFFFA280) else orange

    val good
        get() = if (dark) Color(0xFF57D9BC) else leaf

    val locale = t.locale

    fun date(v: Long, format: String = "d MMM yyyy") =
        v.local().format(DateTimeFormatter.ofPattern(format, locale))

    fun month(day: LocalDate = today) =
        date(day.millis(), "LLLL yyyy").replaceFirstChar { it.titlecase(locale) }

    fun fmt(n: BigDecimal, code: String = p.base, private: Boolean = true): String {
        if (private && p.hide) return "••••"
        return formatAmount(n, code, locale)
    }

    fun cat(key: String) = if (key in categories) t(key) else key

    fun label(note: Note?) =
        when {
            note == null -> t("none")
            note.locked && b.decoded != note.id -> t("lockedNote")
            else ->
                note.title.ifBlank {
                    note.body.lineSequence().first().take(55).ifBlank { t("untitled") }
                }
        }

    fun go(page: String, ref: String = "", seed: Entry? = null) = b.go(page, ref, seed)

    fun invalid() {
        b.notice = "invalid"
    }
}
