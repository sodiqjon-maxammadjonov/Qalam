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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.mukhammadsodikh.uz.qalam.data.Settings
import com.mukhammadsodikh.uz.qalam.i18n.LocalLang

/** The four surface languages the whole app can be drawn in. */
enum class DesignStyle { GLASS, CLAY, NEU, SKEU }

/** Apple-style semantic colours: one token set, light + dark, per design style. */
@Immutable
class IosColors(
    val style: DesignStyle,
    val shadowLight: Color,
    val shadowDark: Color,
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

fun iosColorsFor(dark: Boolean, accentIndex: Int, style: DesignStyle): IosColors {
    val i = accentIndex.coerceIn(0, AccentDark.lastIndex)
    val accent = if (dark) AccentDark[i] else AccentLight[i]
    val red = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
    val green = if (dark) Color(0xFF30D158) else Color(0xFF34C759)
    val orange = if (dark) Color(0xFFFF9F0A) else Color(0xFFFF9500)
    return when (style) {
        DesignStyle.GLASS -> if (dark) IosColors(
            style, Color.White, Color.Black, true,
            bg = Color(0xFF07070B), card = Color(0xFF1C1C1E), sheet = Color(0xF21C1C1E),
            label = Color.White, label2 = Color(0x99EBEBF5), label3 = Color(0x4DEBEBF5),
            separator = Color(0x59545458), fill = Color(0x5C787880),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.16f), glassBottom = Color.White.copy(alpha = 0.06f)
        ) else IosColors(
            style, Color.White, Color.Black, false,
            bg = Color(0xFFF2F2F7), card = Color.White, sheet = Color(0xF5F2F2F7),
            label = Color.Black, label2 = Color(0x993C3C43), label3 = Color(0x4D3C3C43),
            separator = Color(0x4A3C3C43), fill = Color(0x33787880),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.80f), glassBottom = Color.White.copy(alpha = 0.50f)
        )
        // Soft UI: surface colour == background colour; depth only from a light and a dark shadow.
        DesignStyle.NEU -> if (dark) IosColors(
            style, Color(0xFF3A3F49), Color(0xFF111316), true,
            bg = Color(0xFF25282E), card = Color(0xFF25282E), sheet = Color(0xF525282E),
            label = Color(0xFFE9ECF2), label2 = Color(0x99E9ECF2), label3 = Color(0x59E9ECF2),
            separator = Color(0x1FFFFFFF), fill = Color(0x14FFFFFF),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.06f), glassBottom = Color.White.copy(alpha = 0.02f)
        ) else IosColors(
            style, Color.White, Color(0xFFA3ADBD), false,
            bg = Color(0xFFE6EAF0), card = Color(0xFFE6EAF0), sheet = Color(0xF5E6EAF0),
            label = Color(0xFF2D3340), label2 = Color(0x992D3340), label3 = Color(0x592D3340),
            separator = Color(0x1F2D3340), fill = Color(0x142D3340),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.5f), glassBottom = Color.White.copy(alpha = 0.2f)
        )
        // Clay: bright, solid, chunky, toy-like; tinted shadows.
        DesignStyle.CLAY -> if (dark) IosColors(
            style, Color(0xFF4A4577), Color(0xFF0E0C1C), true,
            bg = Color(0xFF1C1A2E), card = Color(0xFF2B2848), sheet = Color(0xF2262342),
            label = Color(0xFFF4F0FF), label2 = Color(0x99F4F0FF), label3 = Color(0x59F4F0FF),
            separator = Color(0x1FFFFFFF), fill = Color(0x1AFFFFFF),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.12f), glassBottom = Color.White.copy(alpha = 0.05f)
        ) else IosColors(
            style, Color.White, lerp(Color(0xFF8E86C8), accent, 0.35f), false,
            bg = lerp(Color(0xFFF5F1FF), accent, 0.12f), card = Color.White, sheet = Color(0xF7F8F5FF),
            label = Color(0xFF2B2540), label2 = Color(0xA62B2540), label3 = Color(0x662B2540),
            separator = Color(0x1F2B2540), fill = Color(0x1A5A4FCF),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.8f), glassBottom = Color.White.copy(alpha = 0.5f)
        )
        // Skeuomorphic: linen, paper, brushed metal, real shading.
        DesignStyle.SKEU -> if (dark) IosColors(
            style, Color(0xFF5A4B3E), Color.Black, true,
            bg = Color(0xFF2A211B), card = Color(0xFF3B3128), sheet = Color(0xF233291F),
            label = Color(0xFFF4EAD6), label2 = Color(0xA6F4EAD6), label3 = Color(0x66F4EAD6),
            separator = Color(0x1FFFFFFF), fill = Color(0x1AFFFFFF),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.12f), glassBottom = Color.White.copy(alpha = 0.04f)
        ) else IosColors(
            style, Color.White, Color(0xFF6B5A44), false,
            bg = Color(0xFFD8D2C4), card = Color(0xFFFBF6E6), sheet = Color(0xF5EFE9D8),
            label = Color(0xFF2E2419), label2 = Color(0xA62E2419), label3 = Color(0x662E2419),
            separator = Color(0x262E2419), fill = Color(0x1A2E2419),
            accent = accent, red = red, green = green, orange = orange,
            glassTop = Color.White.copy(alpha = 0.7f), glassBottom = Color.White.copy(alpha = 0.4f)
        )
    }
}

@Composable
fun QalamTheme(s: Settings, content: @Composable () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    val dark = when (s.theme) {
        1 -> false
        2, 3 -> true
        else -> sysDark
    }
    val style = DesignStyle.entries[s.style.coerceIn(0, DesignStyle.entries.lastIndex)]
    val colors = iosColorsFor(dark, s.accent, style)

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
