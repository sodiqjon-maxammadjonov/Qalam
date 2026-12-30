package com.mukhammadsodikh.uz.qalam.feature.settings

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.press

@Composable
internal fun Ui.TelegramChannel() {
    val colors = if (dark) listOf(Color(0xFF103C63), Color(0xFF1F356D))
        else listOf(Color(0xFF086BA6), Color(0xFF2652AF))
    Line(
        press(Modifier.fillMaxWidth().clip(corners).background(Brush.linearGradient(colors))) {
            val channel = android.net.Uri.parse(AppConfig.telegramUrl(a))
            try {
                a.startActivity(Intent(Intent.ACTION_VIEW, channel))
            } catch (_: android.content.ActivityNotFoundException) {
                b.notice = "error"
            } catch (_: SecurityException) {
                b.notice = "error"
            }
        }.padding(16.dp),
        14,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF209DD9)),
            contentAlignment = Alignment.Center,
        ) { Glyph("telegram", Color.White, 29) }
        Column(Modifier.weight(1f)) {
            Tx("Telegram", 18, true, Color.White)
            Tx(t("openChannel"), 14, c = Color(0xFFE0F4FF))
        }
        Glyph("arrowupright", Color.White, 23)
    }
}
