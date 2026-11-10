package com.mukhammadsodikh.uz.qalam.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.data.Expense
import com.mukhammadsodikh.uz.qalam.data.Settings
import com.mukhammadsodikh.uz.qalam.i18n.L
import com.mukhammadsodikh.uz.qalam.i18n.t
import com.mukhammadsodikh.uz.qalam.ui.components.GroupedCard
import com.mukhammadsodikh.uz.qalam.ui.components.Hairline
import com.mukhammadsodikh.uz.qalam.ui.components.IosIconSquare
import com.mukhammadsodikh.uz.qalam.ui.components.IosSegmented
import com.mukhammadsodikh.uz.qalam.ui.components.IosSheet
import com.mukhammadsodikh.uz.qalam.ui.components.IosSwitch
import com.mukhammadsodikh.uz.qalam.ui.components.SectionLabel
import com.mukhammadsodikh.uz.qalam.ui.components.SheetBar
import com.mukhammadsodikh.uz.qalam.ui.components.T
import com.mukhammadsodikh.uz.qalam.ui.components.Txt
import com.mukhammadsodikh.uz.qalam.ui.components.bounceClick
import com.mukhammadsodikh.uz.qalam.ui.components.plainClick
import com.mukhammadsodikh.uz.qalam.ui.components.rememberTick
import com.mukhammadsodikh.uz.qalam.ui.theme.Accents
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.util.Share

@Composable
private fun Row3(icon: ImageVector, color: Color, title: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        IosIconSquare(icon, color, 30.dp)
        Txt(title, T.body, Ios.colors.label, Modifier.weight(1f).padding(start = 12.dp), maxLines = 1)
        trailing()
    }
}

@Composable
fun SettingsSheet(
    s: Settings,
    expenses: List<Expense>,
    onChange: ((Settings) -> Settings) -> Unit,
    onPickCurrency: (String) -> Unit,
    onBackup: (Uri) -> Unit,
    onRestore: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val c = Ios.colors
    val tick = rememberTick()
    val ctx = LocalContext.current
    var pickCurrency by remember { mutableStateOf(false) }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onBackup(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestore(uri)
    }

    IosSheet(onDismiss = onDismiss) { close ->
        SheetBar(title = L.settings.t(), left = null, onLeft = {}, right = L.done.t(), onRight = close)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            SectionLabel(L.language.t())
            GroupedCard {
                Row3(Icons.Rounded.Language, Color(0xFF0A84FF), L.language.t()) {}
                Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                    val codes = listOf("uz", "ru", "en")
                    IosSegmented(
                        listOf("O'zbekcha", "Русский", "English"), codes.indexOf(s.lang).coerceAtLeast(0),
                        { i -> onChange { it.copy(lang = codes[i]) } }, Modifier.fillMaxWidth()
                    )
                }
            }

            SectionLabel(L.appearance.t())
            GroupedCard {
                Row3(Icons.Rounded.Palette, Color(0xFFBF5AF2), L.theme.t()) {}
                Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                    val modes = listOf(0, 1, 2)
                    IosSegmented(
                        listOf(L.themeSystem.t(), L.themeLight.t(), L.themeDark.t()),
                        if (s.theme == 3) 2 else s.theme.coerceIn(0, 2),
                        { i -> onChange { it.copy(theme = modes[i]) } }, Modifier.fillMaxWidth()
                    )
                }
                Hairline()
                Txt(L.accent.t(), T.footnote, c.label2, Modifier.padding(start = 16.dp, top = 12.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Accents.forEachIndexed { i, col ->
                        val sel = s.accent == i
                        val sc by animateFloatAsState(if (sel) 1.12f else 1f, spring(dampingRatio = 0.45f), label = "accent")
                        Box(
                            Modifier.size(40.dp).scale(sc).clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(lerp(col, Color.White, 0.25f), col)))
                                .border(if (sel) 2.5.dp else 0.dp, c.label, CircleShape)
                                .plainClick { tick(); onChange { it.copy(accent = i) } },
                            contentAlignment = Alignment.Center
                        ) { if (sel) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                    }
                }
            }

            SectionLabel(L.currency.t())
            GroupedCard {
                Row3(Icons.Rounded.Payments, Color(0xFF30D158), L.lastCurrency.t()) {
                    Row(Modifier.bounceClick { pickCurrency = true }, verticalAlignment = Alignment.CenterVertically) {
                        Txt(s.currency, T.body, c.label2)
                        Icon(Icons.Rounded.ChevronRight, null, tint = c.label3)
                    }
                }
            }

            SectionLabel(L.haptics.t())
            GroupedCard {
                Row3(Icons.Rounded.Vibration, Color(0xFFFF9F0A), L.haptics.t()) {
                    IosSwitch(s.haptics) { v -> onChange { it.copy(haptics = v) } }
                }
            }

            SectionLabel(L.data.t())
            GroupedCard {
                Box(Modifier.bounceClick { Share.csvFile(ctx, expenses) }) {
                    Row3(Icons.Rounded.IosShare, Color(0xFF0A84FF), L.export.t()) {
                        Icon(Icons.Rounded.ChevronRight, null, tint = c.label3)
                    }
                }
                Hairline(58.dp)
                Box(Modifier.bounceClick { backupLauncher.launch("qalam-backup.json") }) {
                    Row3(Icons.Rounded.CloudUpload, Color(0xFF30D158), L.backup.t()) {
                        Icon(Icons.Rounded.ChevronRight, null, tint = c.label3)
                    }
                }
                Hairline(58.dp)
                Box(Modifier.bounceClick { restoreLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "application/csv", "application/vnd.ms-excel", "application/json")) }) {
                    Row3(Icons.Rounded.CloudDownload, Color(0xFFFF9F0A), L.restore.t()) {
                        Icon(Icons.Rounded.ChevronRight, null, tint = c.label3)
                    }
                }
            }

            Txt(L.importHint.t(), T.footnote, c.label2, Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp))

            SectionLabel(L.about.t())
            GroupedCard {
                Column(Modifier.padding(16.dp)) {
                    Txt("Qalam 1.0", T.headline, c.label)
                    Spacer(Modifier.height(4.dp))
                    Txt(L.aboutText.t(), T.subhead, c.label2)
                }
            }
        }
    }

    if (pickCurrency) {
        CurrencyPickerSheet(
            selected = s.currency, recents = s.recents,
            onPick = { onPickCurrency(it) },
            onDismiss = { pickCurrency = false }
        )
    }
}
