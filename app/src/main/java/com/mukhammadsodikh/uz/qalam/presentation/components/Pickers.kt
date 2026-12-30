package com.mukhammadsodikh.uz.qalam.presentation.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.domain.model.containsTerm
import com.mukhammadsodikh.uz.qalam.domain.model.currencyCodes
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import java.time.*
import java.util.Currency

@Composable
fun Ui.Pick(
    key: String,
    s: String,
    values: List<String>,
    icon: String = "list",
    label: (String) -> String = { t(it) },
    optionIcon: ((String) -> String)? = null,
    change: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Panel(pad = 10, gap = 0) { Cell(optionIcon?.invoke(s) ?: icon, t(key), label(s)) { open = true } }
    if (open)
        Dialog(onDismissRequest = { open = false }) {
            var query by remember { mutableStateOf("") }
            Panel(m = Modifier.heightIn(max = 570.dp)) {
                Line {
                    Tx(t(key), 19, true, m = Modifier.weight(1f))
                    Round("x", "close") { open = false }
                }
                if (values.size > 7) Field(query, "search") { query = it }
                val term = query.trim()
                val filtered = values.filter {
                    term.isEmpty() || label(it).containsTerm(term) || it.contains(term, true)
                }
                LazyColumn(Modifier.weight(1f, false)) {
                    if (filtered.isEmpty()) item { Tx(t("nothing"), c = sub) }
                    items(filtered) { item ->
                        Line(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    change(item)
                                    open = false
                                }
                                .padding(9.dp, 14.dp)
                        ) {
                            optionIcon?.let {
                                val symbol = it(item)
                                Badge(symbol, categoryTint(symbol), 34)
                            }
                            Tx(
                                label(item),
                                15,
                                s == item,
                                if (s == item) link else fg,
                                Modifier.weight(1f),
                            )
                            if (s == item) Glyph("check", link)
                        }
                    }
                }
            }
        }
}

@Composable
fun Ui.CurrencyField(value: String, key: String = "currency", set: (String) -> Unit) {
    Pick(
        key,
        value,
        currencyCodes,
        "coins",
        { code ->
            code +
                "   " +
                runCatching { Currency.getInstance(code).getDisplayName(locale) }.getOrDefault("")
        },
        change = set,
    )
}

@Composable
fun Ui.DateField(value: Long, key: String = "date", time: Boolean = true, change: (Long) -> Unit) {
    val f = value.local()
    Line {
        Box(Modifier.weight(1f)) {
            Panel(
                pad = 12,
                click = {
                    DatePickerDialog(
                            a,
                            { _, y, m, d ->
                                change(LocalDate.of(y, m + 1, d).atTime(f.toLocalTime()).millis())
                            },
                            f.year,
                            f.monthValue - 1,
                            f.dayOfMonth,
                        )
                        .show()
                },
            ) {
                Line {
                    Glyph("calendar", link)
                    Tx(t(key), 13, c = sub)
                }
                Tx(date(value), 15, true)
            }
        }
        if (time)
            Box(Modifier.weight(.72f)) {
                Panel(
                    pad = 12,
                    click = {
                        TimePickerDialog(
                                a,
                                { _, h, m ->
                                    change(
                                        f.withHour(h)
                                            .withMinute(m)
                                            .withSecond(0)
                                            .withNano(0)
                                            .millis()
                                    )
                                },
                                f.hour,
                                f.minute,
                                true,
                            )
                            .show()
                    },
                ) {
                    Line {
                        Glyph("clock", link)
                        Tx(t("time"), 13, c = sub)
                    }
                    Tx(date(value, "HH:mm"), 15, true)
                }
            }
    }
}
