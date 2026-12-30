package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.design.Manrope
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.Tx(
    s: String,
    sz: Int = 15,
    bold: Boolean = false,
    c: Color = fg,
    m: Modifier = Modifier,
    lines: Int = Int.MAX_VALUE,
    center: Boolean = false,
) {
    Text(
        s,
        m,
        color = c,
        fontFamily = Manrope,
        fontSize = sz.sp,
        lineHeight = (sz * 1.35).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
}

@Composable
fun Ui.Big(s: String, size: Int = 30, c: Color = fg, m: Modifier = Modifier) {
    androidx.compose.foundation.text.BasicText(
        s,
        m,
        style =
            TextStyle(
                color = c,
                fontFamily = Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = size.sp,
            ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        autoSize =
            androidx.compose.foundation.text.TextAutoSize.StepBased(
                minOf(12, size).sp,
                size.sp,
                1.sp,
            ),
    )
}
