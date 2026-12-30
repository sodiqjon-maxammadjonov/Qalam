package com.mukhammadsodikh.uz.qalam.feature.welcome

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Brand
import com.mukhammadsodikh.uz.qalam.presentation.components.CurrencyField
import com.mukhammadsodikh.uz.qalam.presentation.components.LanguagePicker
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Pick
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx

@Composable
fun Ui.Welcome() {
    PageColumn {
        Brand()
        Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2.15f).clip(corners))
        Tx(t("hello"), 26, true)
        Tx(t("intro"), 15, c = sub)
        LanguagePicker()
        Pick("mode", p.mode, listOf("full", "simple", "notebook"), "layoutdashboard") {
            b.pref(p.copy(mode = it))
        }
        if (p.mode != "notebook") CurrencyField(p.base, "base") { b.pref(p.copy(base = it)) }
        Action("start", "arrowright") { b.begin(t("cash")) }
    }
}
