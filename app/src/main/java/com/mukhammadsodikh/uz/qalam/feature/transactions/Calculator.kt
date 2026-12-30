package com.mukhammadsodikh.uz.qalam.feature.transactions

import androidx.compose.foundation.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.window.Dialog
import com.mukhammadsodikh.uz.qalam.domain.model.digits
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.domain.quickentry.calculate
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Big
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import java.math.RoundingMode

@Composable
fun Ui.Calculator(code: String, close: () -> Unit, result: (String) -> Unit) {
    var expr by rememberSaveable { mutableStateOf("") }
    val total = calculate(expr)?.setScale(digits(code), RoundingMode.HALF_UP)
    Dialog(onDismissRequest = close) {
        Panel(m = Modifier.verticalScroll(rememberScrollState())) {
            Line {
                Tx(t("calculator"), 18, true, m = Modifier.weight(1f))
                Round("x", "close", action = close)
            }
            Field(expr, "amount") { expr = it }
            Big(total?.plain() ?: "—", 26, link)
            listOf("789÷", "456×", "123-", "0.⌫+").forEach { row ->
                Line {
                    row.forEach { ch ->
                        Action(ch.toString(), m = Modifier.weight(1f), secondary = true) {
                            expr = if (ch == '⌫') expr.dropLast(1) else expr + ch
                        }
                    }
                }
            }
            Action("apply", enabled = total != null && total > zero) {
                total?.let {
                    result(it.plain())
                    close()
                }
            }
        }
    }
}
