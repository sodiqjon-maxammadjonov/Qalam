package com.mukhammadsodikh.uz.qalam.core.design

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.R

@Composable
fun Glyph(name: String, color: Color = ink, size: Int = 21, label: String? = null) {
    val mirror =
        LocalLayoutDirection.current == LayoutDirection.Rtl &&
            name in listOf("chevronleft", "chevronright", "arrowleft", "arrowright")
    Icon(
        painterResource(glyphs[name] ?: R.drawable.ic_circle),
        label,
        Modifier.size(size.dp).scale(if (mirror) -1f else 1f, 1f),
        tint = color,
    )
}
