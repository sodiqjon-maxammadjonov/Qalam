package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.Swatches(list: List<Color>, value: Int, action: (Int) -> Unit) {
    Line(Modifier.horizontalScroll(rememberScrollState())) {
        list.forEachIndexed { index, c ->
            Box(
                Modifier.size(45.dp)
                    .clip(CircleShape)
                    .background(c)
                    .clickable { action(index) }
                    .border(1.dp, sub.copy(.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (index == value) Glyph("check", if (c.luminance() > .5f) ink else Color.White)
            }
        }
    }
}
