package com.mukhammadsodikh.uz.qalam.core.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.domain.model.ACCENT_COUNT

val Manrope = FontFamily(Font(R.font.manrope), Font(R.font.manrope_bold, FontWeight.Bold))
val ink = Color(0xFF13213B)
val blue = Color(0xFF2552EC)
val leaf = Color(0xFF09856B)
val orange = Color(0xFFDB582C)
val purple = Color(0xFF7956D9)
val palette = listOf(blue, orange, leaf, purple, Color(0xFFBB7500), Color(0xFF357CA4))
    .also { check(it.size == ACCENT_COUNT) }
val noteColors =
    listOf(
        Color(0xFFFFF1C7),
        Color(0xFFDBF5EA),
        Color(0xFFEAE6FF),
        Color(0xFFFFE6DF),
        Color(0xFFDCEEFF),
        Color(0xFFFFFDFC),
    )
// Keep the same stored color index in both themes.
internal val darkNoteColors = listOf(
    Color(0xFF493A1B), Color(0xFF143D36), Color(0xFF362C54),
    Color(0xFF4D2B2C), Color(0xFF1B3756), Color(0xFF19253D),
)

val corners = RoundedCornerShape(24.dp)
val mid = RoundedCornerShape(16.dp)

fun blend(a: Color, b: Color, x: Float) = androidx.compose.ui.graphics.lerp(a, b, x)
