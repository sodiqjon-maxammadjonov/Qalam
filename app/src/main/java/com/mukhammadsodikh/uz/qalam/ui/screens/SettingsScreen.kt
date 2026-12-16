package com.mukhammadsodikh.uz.qalam.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.data.Expense
import com.mukhammadsodikh.uz.qalam.data.Note
import com.mukhammadsodikh.uz.qalam.data.Settings
import com.mukhammadsodikh.uz.qalam.data.Store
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
import com.mukhammadsodikh.uz.qalam.ui.components.cardSurface
import com.mukhammadsodikh.uz.qalam.ui.components.glass
import com.mukhammadsodikh.uz.qalam.ui.components.insetSurface
import com.mukhammadsodikh.uz.qalam.ui.components.plainClick
import com.mukhammadsodikh.uz.qalam.ui.components.rememberTick
import com.mukhammadsodikh.uz.qalam.ui.components.staggerIn
import com.mukhammadsodikh.uz.qalam.ui.components.thumbSurface
import com.mukhammadsodikh.uz.qalam.ui.theme.Accents
import com.mukhammadsodikh.uz.qalam.ui.theme.DesignStyle
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.ui.theme.LocalIos
import com.mukhammadsodikh.uz.qalam.ui.theme.iosColorsFor
import com.mukhammadsodikh.uz.qalam.util.Share

@Composable
private fun Row3(icon: ImageVector, color: Color, title: String, subtitle: String? = null, trailing: @Composable () -> Unit) {
    val c = Ios.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        IosIconSquare(icon, color, 32.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Txt(title, T.body, c.label, maxLines = 1)
            if (subtitle != null) Txt(subtitle, T.footnote, c.label2, maxLines = 2)
        }
        trailing()
    }
}

@Composable
private fun Chevron() {
    Icon(Icons.Rounded.ChevronRight, null, tint = Ios.colors.label3)
}

@Composable
fun SettingsSheet(
    s: Settings,
    notes: List<Note>,
    expenses: List<Expense>,
    onChange: ((Settings) -> Settings) -> Unit,
    onPickCurrency: (String) -> Unit,
    onImport: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val c = Ios.colors
    val tick = rememberTick()
    val ctx = LocalContext.current
    var pickCurrency by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImport(uri)
    }

    IosSheet(onDismiss = onDismiss) { close ->
        SheetBar(title = L.settings.t(), left = null, onLeft = {}, right = L.done.t(), onRight = close)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 28.dp)) {
            HeroHeader(Modifier.staggerIn(0))

            Column(Modifier.staggerIn(1)) {
                SectionLabel(L.design.t())
                StylePicker(s.style, s.accent) { i -> onChange { it.copy(style = i) } }
                Txt(L.designHint.t(), T.footnote, c.label2, Modifier.padding(horizontal = 32.dp, vertical = 8.dp))
            }

            Column(Modifier.staggerIn(2)) {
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
            }

            Column(Modifier.staggerIn(3)) {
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
            }

            Column(Modifier.staggerIn(4)) {
                SectionLabel(L.currency.t())
                GroupedCard {
                    Box(Modifier.bounceClick { pickCurrency = true }) {
                        Row3(Icons.Rounded.Payments, Color(0xFF30D158), L.lastCurrency.t()) {
                            Txt(s.currency, T.body, c.label2)
                            Chevron()
                        }
                    }
                    Hairline(58.dp)
                    Row3(Icons.Rounded.Vibration, Color(0xFFFF9F0A), L.haptics.t()) {
                        IosSwitch(s.haptics) { v -> onChange { it.copy(haptics = v) } }
                    }
                }
            }

            Column(Modifier.staggerIn(5)) {
                SectionLabel(L.data.t())
                GroupedCard {
                    Box(Modifier.bounceClick { exportOpen = true }) {
                        Row3(Icons.Rounded.CloudUpload, Color(0xFF0A84FF), L.exportTitle.t(), L.exportCsvTitle.t() + " · " + L.exportJsonTitle.t()) { Chevron() }
                    }
                    Hairline(58.dp)
                    Box(
                        Modifier.bounceClick {
                            importLauncher.launch(
                                arrayOf("text/csv", "text/comma-separated-values", "application/csv", "application/vnd.ms-excel", "application/json")
                            )
                        }
                    ) {
                        Row3(Icons.Rounded.CloudDownload, Color(0xFFFF9F0A), L.importTitle.t(), L.importSub.t()) { Chevron() }
                    }
                }
                Txt(L.importHint.t(), T.footnote, c.label2, Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp))
            }

            Column(Modifier.staggerIn(6)) {
                SectionLabel(L.about.t())
                GroupedCard {
                    Column(Modifier.padding(16.dp)) {
                        Txt("Qalam 2.1", T.headline, c.label)
                        Spacer(Modifier.height(4.dp))
                        Txt(L.aboutText.t(), T.subhead, c.label2)
                    }
                }
            }
        }
    }

    if (exportOpen) {
        ExportSheet(
            onCsv = { Share.csvFile(ctx, expenses) },
            onJson = { Share.jsonFile(ctx, Store.toJson(notes, expenses)) },
            onDismiss = { exportOpen = false }
        )
    }
    if (pickCurrency) {
        CurrencyPickerSheet(
            selected = s.currency, recents = s.recents,
            onPick = { onPickCurrency(it) },
            onDismiss = { pickCurrency = false }
        )
    }
}

@Composable
private fun ExportSheet(onCsv: () -> Unit, onJson: () -> Unit, onDismiss: () -> Unit) {
    val c = Ios.colors
    IosSheet(onDismiss = onDismiss, heightFraction = 0.55f) { close ->
        SheetBar(L.exportTitle.t(), L.cancelAction.t(), close, null, {})
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(top = 8.dp, bottom = 16.dp)) {
            GroupedCard {
                Box(Modifier.bounceClick { onCsv(); close() }) {
                    Row3(Icons.Rounded.IosShare, Color(0xFF30D158), L.exportCsvTitle.t(), L.exportCsvSub.t()) { Chevron() }
                }
                Hairline(58.dp)
                Box(Modifier.bounceClick { onJson(); close() }) {
                    Row3(Icons.Rounded.CloudUpload, Color(0xFF0A84FF), L.exportJsonTitle.t(), L.exportJsonSub.t()) { Chevron() }
                }
            }
            Txt(L.exportAction.t(), T.footnote, c.label2, Modifier.padding(horizontal = 32.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun HeroHeader(modifier: Modifier) {
    val c = Ios.colors
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).cardSurface(RoundedCornerShape(26.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(58.dp).glass(RoundedCornerShape(17.dp), 10.dp, c.accent, 0.9f), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Edit, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.padding(start = 14.dp)) {
            Txt("Qalam", T.title2, c.label)
            Txt(L.splashTag.t(), T.subhead, c.label2)
        }
    }
}

/* ------------------------------------------------------------------ design style picker */

@Composable
private fun StylePicker(selected: Int, accentIdx: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Glassmorphism", "Claymorphism", "Neumorphism", "Skeuomorphism")
    val descs = listOf(L.styleGlassDesc, L.styleClayDesc, L.styleNeuDesc, L.styleSkeuDesc)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        listOf(listOf(0, 1), listOf(2, 3)).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { i ->
                    StyleTile(i, selected == i, accentIdx, names[i], descs[i].t(), Modifier.weight(1f)) { onSelect(i) }
                }
            }
        }
    }
}

/** A real mini-render of the style: the tile re-provides the colours of that style to its content. */
@Composable
private fun StyleTile(index: Int, selected: Boolean, accentIdx: Int, name: String, desc: String, modifier: Modifier, onClick: () -> Unit) {
    val cur = Ios.colors
    val style = DesignStyle.entries[index]
    val pv = remember(cur.dark, accentIdx, style) { iosColorsFor(cur.dark, accentIdx, style) }
    val tick = rememberTick()
    val sc by animateFloatAsState(if (selected) 1f else 0.96f, spring(dampingRatio = 0.6f, stiffness = 300f), label = "tile")
    val shape = RoundedCornerShape(22.dp)
    Column(modifier.graphicsLayer { scaleX = sc; scaleY = sc }.bounceClick { tick(); onClick() }) {
        Box(
            Modifier.fillMaxWidth().height(108.dp).clip(shape).background(pv.bg)
                .then(
                    if (style == DesignStyle.GLASS) Modifier.drawBehind {
                        drawCircle(
                            Brush.radialGradient(listOf(pv.accent.copy(alpha = 0.5f), Color.Transparent), center = Offset(size.width * 0.2f, size.height * 0.1f), radius = size.width * 0.9f),
                            radius = size.width * 0.9f, center = Offset(size.width * 0.2f, size.height * 0.1f)
                        )
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xFFBF5AF2).copy(alpha = 0.4f), Color.Transparent), center = Offset(size.width, size.height), radius = size.width * 0.8f),
                            radius = size.width * 0.8f, center = Offset(size.width, size.height)
                        )
                    } else Modifier
                )
                .border(if (selected) 2.5.dp else 0.8.dp, if (selected) cur.accent else cur.separator, shape)
        ) {
            CompositionLocalProvider(LocalIos provides pv) {
                Box(Modifier.align(Alignment.TopStart).padding(12.dp).width(84.dp).height(44.dp).cardSurface(RoundedCornerShape(12.dp)).padding(8.dp)) {
                    Column {
                        Box(Modifier.width(44.dp).height(6.dp).clip(CircleShape).background(pv.label2))
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.width(58.dp).height(5.dp).clip(CircleShape).background(pv.label3))
                    }
                }
                Box(Modifier.align(Alignment.TopEnd).padding(12.dp).size(34.dp).glass(CircleShape, 6.dp, pv.accent))
                Box(Modifier.align(Alignment.BottomStart).padding(12.dp).width(42.dp).height(24.dp).insetSurface(CircleShape).padding(2.dp)) {
                    Box(Modifier.align(Alignment.CenterEnd).size(20.dp).thumbSurface(CircleShape))
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(12.dp).width(66.dp).height(24.dp).glass(CircleShape, 5.dp))
            }
        }
        Row(Modifier.padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt(name, T.subheadSemi, cur.label, maxLines = 1)
                Txt(desc, T.caption, cur.label2, maxLines = 1)
            }
            if (selected) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(cur.accent), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
