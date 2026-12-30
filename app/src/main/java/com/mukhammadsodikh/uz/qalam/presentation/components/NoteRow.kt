package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.presentation.Ui

fun Ui.open(n: Note) {
    if (n.locked)
        a.verify(t) {
            b.decoded = n.id
            go("read", n.id)
        }
    else go("read", n.id)
}

@Composable
fun Ui.NoteRow(n: Note) {
    Line(press(Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(mid)) { open(n) }.padding(4.dp)) {
        if (!n.locked && n.cover != 0) Art(n.cover, Modifier.size(69.dp, 60.dp).clip(mid))
        else
            Badge(
                if (n.locked) "lock" else if (n.tasks.isEmpty()) "notebooktext" else "listchecks",
                palette.getOrElse(n.color) { link },
                45,
            )
        Column(Modifier.weight(1f)) {
            Tx(if (n.locked) t("lockedNote") else label(n), 16, true, lines = 2)
            Tx(
                if (n.locked) t("private")
                else
                    listOf(
                            date(n.updated, "d MMM"),
                            n.folder,
                            if (n.tasks.isNotEmpty())
                                "${n.tasks.count { it.checked }}/${n.tasks.size}"
                            else "",
                        )
                        .filter { it != "" }
                        .joinToString(" · "),
                12,
                c = sub,
                lines = 1,
            )
            if (!n.locked && p.mode != "notebook") {
                val plan = remember(n.tasks) { n.plan }
                if (plan > zero) Tx(fmt(plan, n.currency), 13, true, link)
            }
        }
        if (n.pinned) Glyph("pin", link, 16)
        Glyph("chevronright", sub, 18)
    }
}
