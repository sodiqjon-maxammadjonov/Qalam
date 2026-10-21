package com.mukhammadsodikh.uz.qalam.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.mukhammadsodikh.uz.qalam.data.Settings
import com.mukhammadsodikh.uz.qalam.i18n.LocalLang

/** Apple-style semantic colours: one token set, light + dark. */
@Immutable
class IosColors(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val sheet: Color,
    val label: Color,
    val label2: Color,
    val label3: Color,
    val separator: Color,
    val fill: Color,
    val accent: Color,
    val red: Color,
    val green: Color,
    val orange: Color,
    val glassTop: Color,
    val glassBottom: Color
)

val LocalIos = staticCompositionLocalOf<IosColors> { error("IosColors not provided") }
val LocalHaptics = staticCompositionLocalOf { true }

object Ios {
    val colors: IosColors
        @Composable @ReadOnlyComposable get() = LocalIos.current
}

private val AccentDark = listOf(0xFF0A84FF, 0xFFBF5AF2, 0xFFFF375F, 0xFFFF9F0A, 0xFF30D158, 0xFF40C8E0).map { Color(it) }
private val AccentLight = listOf(0xFF007AFF, 0xFFAF52DE, 0xFFFF2D55, 0xFFFF9500, 0xFF34C759, 0xFF30B0C7).map { Color(it) }

/** Swatches shown in Settings (dark variants look best on swatches). */
val Accents: List<Color> = AccentDark

/** Note tints; index 0 means "no tint". */
val NoteTints: List<Color> = listOf(
    Color.Unspecified,
    Color(0xFFFF453A), Color(0xFFFF9F0A), Color(0xFFFFD60A), Color(0xFF30D158),
    Color(0xFF64D2FF), Color(0xFF0A84FF), Color(0xFFBF5AF2)
)

private fun iosColors(dark: Boolean, accentIndex: Int): IosColors {
    val i = accentIndex.coerceIn(0, AccentDark.lastIndex)
    return if (dark) IosColors(
        dark = true,
        bg = Color(0xFF07070B), card = Color(0xFF1C1C1E), sheet = Color(0xF21C1C1E),
        label = Color.White, label2 = Color(0x99EBEBF5), label3 = Color(0x4DEBEBF5),
        separator = Color(0x59545458), fill = Color(0x5C787880),
        accent = AccentDark[i], red = Color(0xFFFF453A), green = Color(0xFF30D158), orange = Color(0xFFFF9F0A),
        glassTop = Color.White.copy(alpha = 0.16f), glassBottom = Color.White.copy(alpha = 0.06f)
    ) else IosColors(
        dark = false,
        bg = Color(0xFFF2F2F7), card = Color.White, sheet = Color(0xF5F2F2F7),
        label = Color.Black, label2 = Color(0x993C3C43), label3 = Color(0x4D3C3C43),
        separator = Color(0x4A3C3C43), fill = Color(0x33787880),
        accent = AccentLight[i], red = Color(0xFFFF3B30), green = Color(0xFF34C759), orange = Color(0xFFFF9500),
        glassTop = Color.White.copy(alpha = 0.80f), glassBottom = Color.White.copy(alpha = 0.50f)
    )
}

@Composable
fun QalamTheme(s: Settings, content: @Composable () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    val dark = when (s.theme) {
        1 -> false
        2, 3 -> true
        else -> sysDark
    }
    val colors = iosColors(dark, s.accent)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val c = WindowCompat.getInsetsController(window, view)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(
        LocalIos provides colors,
        LocalLang provides s.lang,
        LocalHaptics provides s.haptics,
        content = content
    )
}
