package com.mukhammadsodikh.uz.qalam.feature.notes

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.darkNoteColors
import com.mukhammadsodikh.uz.qalam.core.design.noteColors
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.noteSpending
import com.mukhammadsodikh.uz.qalam.domain.model.ratio
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Meter
import com.mukhammadsodikh.uz.qalam.presentation.components.Missing
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.open

@Composable
internal fun Ui.NoteCard(n: Note, featured: Boolean) {
    val lock = n.locked
    val swatch = noteColors.getOrElse(n.color) { card }
    val surface = when {
        n.cover > 0 || lock -> card
        dark -> darkNoteColors.getOrElse(n.color) { card }
        else -> blend(card, swatch, .60f)
    }
    Panel(color = surface, pad = 0, gap = 0, click = { open(n) }) {
        if (n.cover > 0 && !lock)
            Art(n.cover, Modifier.fillMaxWidth().height(if (featured) 125.dp else 91.dp))
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Line(gap = 6) {
                Tx(
                    if (lock) t("lockedNote") else label(n),
                    if (featured) 19 else 16,
                    true,
                    m = Modifier.weight(1f),
                    lines = 3,
                )
                if (!lock && n.active && n.reminder > 0) Glyph("bell", warm, 16, t("reminder"))
                if (n.pinned || lock) Glyph(if (lock) "lock" else "pin", link, 16)
            }
            if (!lock) {
                if (n.body.isNotBlank() && n.title.isNotBlank()) Tx(n.body, 14, c = sub, lines = 3)
                n.tasks.take(if (featured) 2 else 4).forEach { item ->
                    Line(gap = 6) {
                        Glyph(
                            if (item.checked) "circlecheck" else "circle",
                            if (item.checked) good else sub,
                            16,
                        )
                        Tx(item.text, 13, c = if (item.checked) sub else fg, lines = 2)
                    }
                }
                if (n.files.isNotEmpty())
                    Line {
                        Glyph("paperclip", link, 16)
                        Tx(n.files.first().name, 12, c = sub, lines = 1)
                    }
                val plan = remember(n.tasks, p.mode) { if (p.mode == "notebook") zero else n.plan }
                if (plan > zero) {
                    val summary = remember(d, n) { d.noteSpending(n) }
                    Meter(ratio(summary.total, plan), thickness = 5)
                    Tx(fmt(summary.total, n.currency) + " / " + fmt(plan, n.currency), 13, true, link)
                    if (summary.missing) Missing()
                }
                Line(gap = 5) {
                    Tx(
                        listOf(n.folder, date(n.updated, "d MMM"))
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        12, c = sub, m = Modifier.weight(1f), lines = 1,
                    )
                    if (n.tasks.isNotEmpty()) {
                        val done = remember(n.tasks) { n.tasks.count { it.checked } }
                        Tx("$done/${n.tasks.size}", 12, true, if (done > 0) good else sub, lines = 1)
                    }
                }
            }
        }
    }
}
