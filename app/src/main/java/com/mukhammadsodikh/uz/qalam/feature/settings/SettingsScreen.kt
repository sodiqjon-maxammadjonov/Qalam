package com.mukhammadsodikh.uz.qalam.feature.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.core.design.orange
import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.core.design.purple
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Brand
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.CurrencyField
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.LanguagePicker
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.PageColumn
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Pick
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Section
import com.mukhammadsodikh.uz.qalam.presentation.components.Swatches
import com.mukhammadsodikh.uz.qalam.presentation.components.Tabs
import com.mukhammadsodikh.uz.qalam.presentation.components.Toggle
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.components.reminderAccess

@Composable
fun Ui.Settings(k: String) {
    PageColumn {
        Head(k)
        when (k) {
            "settings" -> {
                val access = reminderAccess()
                val warning = access.problem(p)
                Panel(color = if (warning == null) card else blend(card, warm, .085f), pad = 12) {
                    Cell(
                        if (warning == null) "bell" else "clock",
                        t("notifications"),
                        if (warning == null) t("exactOn") + " · " + t(p.tone) else t(warning),
                        if (warning == null) good else warm,
                    ) { go("notifications") }
                }
                LanguagePicker()
                Pick("mode", p.mode, listOf("full", "simple", "notebook"), "layoutdashboard") {
                    b.pref(p.copy(mode = it))
                }
                if (p.mode != "notebook")
                    CurrencyField(p.base, "base") { b.pref(p.copy(base = it)) }
                Panel(gap = 1) {
                    Cell("palette", t("appearance"), t(p.theme), purple) { go("appearance") }
                    Cell("layoutdashboard", t("dashboard"), color = orange) { go("dashboard") }
                    Cell("shieldcheck", t("private"), color = blue) { go("private") }
                }
                if (p.mode != "notebook")
                    Panel(gap = 1) {
                        Cell("tags", t("categories"), color = orange) { go("categories") }
                        Cell("coins", t("exchange"), d.ratesDate, blue) { go("exchange") }
                        Cell(
                            "calendar",
                            t("startWeek"),
                            t(if (p.sunday) "sunday" else "monday"),
                            purple,
                        ) {
                            b.pref(p.copy(sunday = !p.sunday))
                        }
                    }
                Panel(gap = 1) {
                    Cell("database", t("backup"), t("import") + " · " + t("export"), blue) {
                        go("data")
                    }
                    Cell("shieldcheck", t("policy"), color = purple) { go("policy") }
                    Cell("info", t("about"), "${AppConfig.name(a)} ${AppConfig.versionName(a)}", leaf) { go("about") }
                }
                TelegramChannel()
            }
            "appearance" -> {
                Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2f).clip(corners))
                Section("theme")
                Tabs(listOf("system", "light", "dark"), p.theme) { b.pref(p.copy(theme = it)) }
                Section("accent")
                Swatches(palette, p.accent) { b.pref(p.copy(accent = it)) }
                Panel {
                    Toggle("animations", p.animate) { b.pref(p.copy(animate = it)) }
                    Toggle("contrast", p.contrast) { b.pref(p.copy(contrast = it)) }
                    Tx(t("scale") + " · " + (p.scale * 100).toInt() + "%", 15, true)
                    Tabs(
                        listOf("90", "100", "110", "120", "130"),
                        (p.scale * 100).toInt().toString(),
                        { it + "%" },
                    ) {
                        b.pref(p.copy(scale = it.toFloat() / 100))
                    }
                }
            }
            "dashboard" -> {
                p.blocks.forEachIndexed { index, name ->
                    Panel {
                        Toggle(name, name !in p.hidden) { v ->
                            b.pref(p.copy(hidden = if (v) p.hidden - name else p.hidden + name))
                        }
                        Line {
                            fun swap(i: Int) {
                                val list = p.blocks.toMutableList()
                                java.util.Collections.swap(list, index, i)
                                b.pref(p.copy(blocks = list))
                            }
                            if (index != 0) Round("arrowup", "moveUp", link, bg) { swap(index - 1) }
                            if (index < p.blocks.lastIndex)
                                Round("arrowdown", "moveDown", link, bg) { swap(index + 1) }
                        }
                    }
                }
                Action("default", secondary = true) {
                    b.pref(p.copy(blocks = Prefs().blocks, hidden = emptySet()))
                }
            }
            "private" -> {
                Panel {
                    Toggle("hide", p.hide) { b.pref(p.copy(hide = it)) }
                    Toggle("secure", p.secure) { b.pref(p.copy(secure = it)) }
                    Toggle("lock", p.lock, "lockHint") { enable ->
                        a.verify(t) { b.pref(p.copy(lock = enable)) }
                    }
                }
                Tx(t("offline"), 14, c = sub)
            }
            "notifications" -> Notifications()
            "policy" -> {
                Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2.8f).clip(corners))
                Panel {
                    Cell("shieldcheck", t("onDevice"), t("policyLocal"), leaf)
                    Cell("scanline", t("permissions"), t("policyCamera"), blue)
                    Cell("coins", t("connections"), t("policyNet"), purple)
                    Cell("database", t("backup"), t("policyExport"), orange)
                }
            }
            "categories" -> CategorySettings()
            "licenses" -> Licenses()
            "about" -> {
                Art(if (dark) 3 else 0, Modifier.fillMaxWidth().aspectRatio(2f).clip(corners))
                Brand()
                Tx(t("version") + " " + AppConfig.versionName(a))
                Tx(t("offline"), 14, c = sub)
                Panel {
                    Cell("layoutdashboard", t("widget"), t("widgetHint"))
                    Cell("wallet", t("balance"), t("balanceHint"), leaf)
                    Cell("sparkles", t("quick"), t("quickHint"), orange)
                    Cell("coins", t("exchange"), "Frankfurter · api.frankfurter.dev", purple)
                    Cell("shieldcheck", t("licenses"), AppConfig.COPYRIGHT) { go("licenses") }
                }
            }
        }
    }
}
