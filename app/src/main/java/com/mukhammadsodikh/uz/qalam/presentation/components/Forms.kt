package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Manrope
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.Field(
    s: String,
    key: String,
    m: Modifier = Modifier,
    decimal: Boolean = false,
    lines: Int = 1,
    change: (String) -> Unit,
) {
    OutlinedTextField(
        s,
        change,
        m.fillMaxWidth(),
        label = { Tx(t(key), 13, c = sub) },
        singleLine = lines == 1,
        minLines = lines,
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    when {
                        decimal -> KeyboardType.Decimal
                        else -> KeyboardType.Text
                    },
                capitalization =
                    if (decimal) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
            ),
        shape = mid,
        textStyle =
            TextStyle(fontFamily = Manrope, fontSize = 16.sp, lineHeight = 23.sp, color = fg),
        colors =
            OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = sub.copy(.32f),
                focusedBorderColor = link,
                focusedContainerColor = card,
                unfocusedContainerColor = card,
            ),
    )
}

@Composable
fun Ui.Head(
    title: String,
    back: Boolean = true,
    exit: () -> Unit = { b.back() },
    actions: @Composable RowScope.() -> Unit = {},
) {
    Line(Modifier.fillMaxWidth().padding(vertical = 3.dp), 7) {
        if (back) Round("arrowleft", "back", action = exit)
        Tx(t(title), if (back) 21 else 29, true, m = Modifier.weight(1f), lines = 3)
        actions()
    }
}

@Composable
fun Ui.Confirm(question: String, yes: String = "confirm", dismiss: () -> Unit, accept: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Tx(t(question), 19, true) },
        confirmButton = {
            TextButton(
                onClick = {
                    dismiss()
                    accept()
                }
            ) {
                Tx(t(yes), 15, true, link)
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Tx(t("cancel"), c = sub) } },
    )
}

@Composable
internal fun Ui.FormFrame(
    title: String,
    dirty: Boolean,
    save: (() -> Unit)? = null,
    remove: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val exit: () -> Unit = { if (dirty) query = "discard" else b.back() }
    BackHandler { exit() }
    if (query != "")
        Confirm(
            query,
            if (query == "discard") "leave" else "delete",
            { query = "" },
            if (query == "discard") {
                { b.back() }
            } else {
                {
                    remove?.invoke()
                    b.back()
                }
            },
        )
    Column(Modifier.fillMaxSize()) {
        Head(title, exit = exit) {
            if (remove != null) Round("trash2", "delete", warm) { query = "deleteSure" }
            if (save != null) Round("check", "save", Color.White, accent, save)
        }
        content()
    }
}

@Composable
fun Ui.Form(
    title: String,
    dirty: Boolean,
    save: (() -> Unit)? = null,
    remove: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FormFrame(title, dirty, save, remove) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            content()
            if (save != null) Action("save", "check", act = save)
            Spacer(Modifier.height(20.dp))
        }
    }
}
