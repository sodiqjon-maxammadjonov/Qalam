package com.mukhammadsodikh.uz.qalam.presentation.navigation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.Manrope
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.press

@Composable
fun Ui.Dock() {
    val entries =
        if (p.mode == "notebook") listOf("today", "notes", "+", "search", "settings")
        else listOf("today", "notes", "+", "money", "stats")
    val icons =
        listOf(
            "house",
            "notebooktext",
            "plus",
            if (p.mode == "notebook") "search" else "wallet",
            if (p.mode == "notebook") "settings" else "chartnoaxescombined",
        )
    Row(
        Modifier.fillMaxWidth().background(card).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entries.forEachIndexed { index, item ->
            val active = item == b.tab
            if (index == 2)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val shape = RoundedCornerShape(21.dp)
                    Box(
                        press(
                            Modifier.size(56.dp)
                                .shadow(9.dp, shape, ambientColor = blue, spotColor = accent)
                                .clip(shape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(blend(accent, Color.White, .14f), accent)
                                    )
                                )
                        ) {
                            go("add")
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph("plus", Color.White, 29, t("add"))
                    }
                }
            else
                Column(
                    press(Modifier.weight(1f).heightIn(min = 58.dp).clip(mid)) {
                        if (item in listOf("search", "settings")) go(item) else b.root(item)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.clip(CircleShape)
                            .background(if (active) link.copy(.1f) else Color.Transparent)
                            .padding(10.dp, 4.dp)
                    ) {
                        Glyph(icons[index], if (active) link else sub, 21)
                    }
                    androidx.compose.foundation.text.BasicText(
                        t(item),
                        style =
                            androidx.compose.ui.text.TextStyle(
                                fontFamily = Manrope,
                                color = if (active) link else sub,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                            ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize =
                            androidx.compose.foundation.text.TextAutoSize.StepBased(
                                8.sp,
                                11.sp,
                                .5.sp,
                            ),
                    )
                }
        }
    }
}
