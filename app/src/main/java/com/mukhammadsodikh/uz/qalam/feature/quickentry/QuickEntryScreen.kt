package com.mukhammadsodikh.uz.qalam.feature.quickentry

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.quickentry.Draft
import com.mukhammadsodikh.uz.qalam.domain.quickentry.parseQuick
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.DeliveryStatus
import com.mukhammadsodikh.uz.qalam.presentation.components.Dictate
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Form
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.categoryIcon
import com.mukhammadsodikh.uz.qalam.presentation.components.reminderAccess
import com.mukhammadsodikh.uz.qalam.presentation.state.finishEditor

@Composable
fun Ui.Quick() {
    var text by rememberSaveable { mutableStateOf("") }
    val draft =
        remember(text, p.base, p.mode) {
            if (p.mode == "notebook")
                Draft(emptyList(), listOf(Note(body = text, currency = p.base)))
            else parseQuick(text, p.base)
        }
    val list =
        remember(draft, d) {
            draft.entries.map { e ->
                e.copy(
                    rate = if (e.currency != p.base) d.rate(e.currency)?.plain().orEmpty() else "",
                    account =
                        d.account(p.defaultAccount)
                            ?.takeIf { it.currency == e.currency && p.mode == "full" }
                            ?.id
                            .orEmpty(),
                )
            }
        }
    val duplicates =
        list.any { d.similar(it) } ||
            list.distinctBy { Triple(it.title, it.amount, it.currency) }.size != list.size
    var confirm by remember { mutableStateOf(false) }
    fun save() {
        if (b.page.key != "quick") return
        if (p.notify && draft.notes.any { it.reminder > 0 }) a.notifyPermission()
        b.commit(d.copy(entries = list + d.entries, notes = draft.notes + d.notes))
        b.finishEditor()
    }
    if (confirm) Confirm("duplicate", dismiss = { confirm = false }) { save() }
    Form("quick", text.isNotBlank()) {
        Field(text, "text", lines = 4) { text = it }
        Tx(t("quickHint"), 14, c = sub)
        Dictate { text += if (text.isBlank()) it else "\n" + it }
        if (text.isNotBlank()) {
            Section("preview")
            Panel {
                list.forEach { e ->
                    Cell(
                        categoryIcon(e.category),
                        e.title,
                        t(e.type) + " · " + cat(e.category),
                        tail = fmt(e.amount.num(), e.currency, false),
                    )
                }
                draft.notes.forEach { n ->
                    Cell(
                        "notebooktext",
                        label(n),
                        if (n.reminder > 0) date(n.reminder, "d MMM, HH:mm") else t("note"),
                    )
                }
            }
            draft.notes.map { it.reminder }.filter { it > 0 }.minOrNull()?.let {
                DeliveryStatus(reminderAccess(), it)
            }
            if (list.any { d.factor(it) == null }) Tx(t("rateHint"), 13, c = sub)
            Action("confirm", "check") {
                if (draft.notes.any { it.reminder != 0L && it.reminder <= now() })
                    b.notice = "future"
                else if (list.isEmpty() && draft.notes.isEmpty()) invalid()
                else if (duplicates) confirm = true else save()
            }
        }
    }
}
