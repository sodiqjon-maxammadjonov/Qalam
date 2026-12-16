package com.mukhammadsodikh.uz.qalam.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.data.Expense
import com.mukhammadsodikh.uz.qalam.data.Note
import com.mukhammadsodikh.uz.qalam.i18n.L
import com.mukhammadsodikh.uz.qalam.i18n.LocalLang
import com.mukhammadsodikh.uz.qalam.i18n.t
import com.mukhammadsodikh.uz.qalam.ui.components.IosButton
import com.mukhammadsodikh.uz.qalam.ui.components.IosInput
import com.mukhammadsodikh.uz.qalam.ui.components.IosIconSquare
import com.mukhammadsodikh.uz.qalam.ui.components.IosSheet
import com.mukhammadsodikh.uz.qalam.ui.components.SheetBar
import com.mukhammadsodikh.uz.qalam.ui.components.T
import com.mukhammadsodikh.uz.qalam.ui.components.Txt
import com.mukhammadsodikh.uz.qalam.ui.components.bounceClick
import com.mukhammadsodikh.uz.qalam.ui.components.cardSurface
import com.mukhammadsodikh.uz.qalam.ui.components.glass
import com.mukhammadsodikh.uz.qalam.ui.components.plainClick
import com.mukhammadsodikh.uz.qalam.ui.components.rememberTick
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.ui.theme.NoteTints
import com.mukhammadsodikh.uz.qalam.util.Cat
import com.mukhammadsodikh.uz.qalam.util.Fmt
import com.mukhammadsodikh.uz.qalam.util.SmartParser
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.util.Currency
import java.util.Locale

@Composable
private fun IconTap(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(42.dp).bounceClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/* ------------------------------------------------------------------ NOTE EDITOR */

@Composable
fun NoteEditorSheet(
    initial: Note?,
    currentCurrency: String,
    onSave: (Note) -> Unit,
    onDelete: (Note) -> Unit,
    onAddExpense: (Expense) -> Unit,
    onDismiss: () -> Unit
) {
    val c = Ios.colors
    val ctx = LocalContext.current
    val tick = rememberTick()
    val shareLabel = L.share.t()

    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var body by rememberSaveable { mutableStateOf(initial?.body ?: "") }
    var color by rememberSaveable { mutableIntStateOf(initial?.color ?: 0) }
    var pinned by rememberSaveable { mutableStateOf(initial?.pinned ?: false) }
    var finished by remember { mutableStateOf(false) }
    var deleteRequested by remember { mutableStateOf(false) }
    var added by remember { mutableStateOf(setOf<String>()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (initial == null) {
            delay(450)
            runCatching { focus.requestFocus() }
        }
    }

    fun finish() {
        if (finished) return
        finished = true
        if (deleteRequested) {
            if (initial != null) onDelete(initial)
        } else if (title.isBlank() && body.isBlank()) {
            if (initial != null) onDelete(initial)
        } else {
            val now = System.currentTimeMillis()
            val changed = initial == null || initial.title != title.trim() || initial.body != body ||
                initial.color != color || initial.pinned != pinned
            if (changed) {
                onSave(
                    Note(
                        id = initial?.id ?: now, title = title.trim(), body = body, color = color,
                        pinned = pinned, created = initial?.created ?: now, updated = now
                    )
                )
            }
        }
        onDismiss()
    }

    // Smart: a line such as "taksi 25k uzs" can become an expense in one tap.
    val suggestion = remember(body, added) {
        body.lines().asReversed().firstNotNullOfOrNull { line ->
            val r = SmartParser.parse(line)
            if (r.amount != null && r.currency != null && line.trim() !in added) line.trim() to r else null
        }
    }
    val words = remember(body) { body.trim().split(Regex("""\s+""")).count { it.isNotEmpty() } }

    IosSheet(onDismiss = { finish() }) { close ->
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTap(Icons.Rounded.PushPin, if (pinned) c.accent else c.label2) { tick(); pinned = !pinned }
            IconTap(Icons.Rounded.Share, c.label2) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, (title + "\n\n" + body).trim())
                }
                ctx.startActivity(Intent.createChooser(send, shareLabel).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            if (initial != null) IconTap(Icons.Rounded.Delete, c.red) { deleteRequested = true; close() }
            Spacer(Modifier.weight(1f))
            Txt(L.done.t(), T.headline, c.accent, Modifier.bounceClick { tick(); close() }.padding(vertical = 10.dp))
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NoteTints.forEachIndexed { i, tintRaw ->
                val tint = if (tintRaw.isSpecified) tintRaw else c.label3
                val sel = color == i
                val sc by animateFloatAsState(if (sel) 1.15f else 1f, spring(dampingRatio = 0.45f), label = "dot")
                Box(
                    Modifier.size(30.dp).scale(sc).clip(CircleShape).background(tint)
                        .border(if (sel) 2.dp else 0.dp, c.label, CircleShape)
                        .plainClick { tick(); color = i },
                    contentAlignment = Alignment.Center
                ) { if (i == 0) Txt("Aa", T.caption, c.label) }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
            if (title.isEmpty()) Txt(L.noteTitle.t(), T.title1, c.label3)
            BasicTextField(
                value = title, onValueChange = { title = it }, singleLine = true,
                textStyle = T.title1.copy(color = c.label), cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth().focusRequester(focus)
            )
        }
        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp, vertical = 4.dp)) {
            if (body.isEmpty()) Txt(L.noteBody.t(), T.body, c.label3)
            BasicTextField(
                value = body, onValueChange = { body = it },
                textStyle = T.body.copy(color = c.label), cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxSize()
            )
        }
        AnimatedVisibility(suggestion != null, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
            val s = suggestion
            if (s != null) {
                val r = s.second
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        .bounceClick {
                            tick()
                            onAddExpense(
                                Expense(
                                    System.currentTimeMillis(), r.title, r.amount ?: 0.0, r.currency ?: currentCurrency,
                                    (r.category ?: Cat.OTHER).name, System.currentTimeMillis()
                                )
                            )
                            added = added + s.first
                        }
                        .glass(CircleShape, 10.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = c.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Txt(
                        L.addAsExpense.t() + " · " + Fmt.money(r.amount ?: 0.0, r.currency ?: currentCurrency),
                        T.subheadSemi, c.label, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Txt(
            "$words ${L.words.t()} · ${body.length}", T.caption, c.label3,
            Modifier.padding(horizontal = 24.dp, vertical = 10.dp).navigationBarsPadding()
        )
    }
}

/* ------------------------------------------------------------------ EXPENSE EDITOR */

@Composable
fun ExpenseEditorSheet(
    initial: Expense?,
    currentCurrency: String,
    recents: List<String>,
    history: List<Expense>,
    onSave: (Expense) -> Unit,
    onDelete: (Expense) -> Unit,
    onDismiss: () -> Unit
) {
    val c = Ios.colors
    val lang = LocalLang.current
    val tick = rememberTick()
    val zone = remember { ZoneId.systemDefault() }
    val focus = remember { FocusRequester() }

    var smart by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var smartApplied by rememberSaveable { mutableStateOf(false) }
    var amountText by rememberSaveable { mutableStateOf(initial?.let { Fmt.plain(it.amount) } ?: "") }
    var currency by rememberSaveable { mutableStateOf(initial?.currency ?: currentCurrency) }
    var cat by rememberSaveable { mutableStateOf(initial?.let { Cat.from(it.cat) } ?: Cat.FOOD) }
    var dateMs by rememberSaveable { mutableLongStateOf(initial?.date ?: System.currentTimeMillis()) }
    var pickCurrency by remember { mutableStateOf(false) }
    val frequent = remember(history) {
        history.filter { it.title.isNotBlank() }
            .groupBy { it.title.trim().lowercase() }.values
            .map { l -> l.maxByOrNull { it.date }!! to l.size }
            .sortedWith(compareByDescending<Pair<Expense, Int>> { it.second }.thenByDescending { it.first.date })
            .take(8).map { it.first }
    }

    LaunchedEffect(Unit) {
        if (initial == null) {
            delay(450)
            runCatching { focus.requestFocus() }
        }
    }

    val amount = amountText.replace(" ", "").replace(',', '.').toDoubleOrNull()
    val valid = amount != null && amount > 0.0
    val live = remember(smart, history) { SmartParser.parse(smart, history) }

    IosSheet(onDismiss = onDismiss) { close ->
        SheetBar(
            title = if (initial == null) L.newExpense.t() else L.editExpense.t(),
            left = L.cancelAction.t(), onLeft = close,
            right = if (initial == null) L.add.t() else L.save.t(), rightEnabled = valid,
            onRight = {
                val a = amount
                if (a != null) {
                    val title = if (smartApplied) SmartParser.parse(smart).title else smart.trim()
                    onSave(Expense(initial?.id ?: System.currentTimeMillis(), title, a, currency, cat.name, dateMs))
                    close()
                }
            }
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IosInput(
                smart,
                {
                    smart = it
                    val r = SmartParser.parse(it, history)
                    if (r.amount != null) {
                        amountText = Fmt.plain(r.amount)
                        smartApplied = true
                    } else smartApplied = false
                    r.currency?.let { cu -> currency = cu }
                    r.category?.let { ca -> cat = ca }
                },
                L.smartHint.t(), Modifier.focusRequester(focus),
                leading = Icons.Rounded.AutoAwesome, leadingTint = c.accent
            )

            // one-tap repeats of things you add often
            if (initial == null && smart.isEmpty() && frequent.isNotEmpty()) {
                Column {
                    Txt(L.frequent.t(), T.footnote, c.label2, Modifier.padding(start = 4.dp, bottom = 6.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        frequent.forEach { e ->
                            Txt(
                                e.title + " · " + Fmt.money(e.amount, e.currency), T.footnoteSemi, c.label,
                                Modifier.clip(CircleShape).background(c.fill)
                                    .bounceClick {
                                        tick()
                                        smart = e.title
                                        smartApplied = false
                                        amountText = Fmt.plain(e.amount)
                                        currency = e.currency
                                        cat = Cat.from(e.cat)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // big amount + currency pill
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (amountText.isEmpty()) Txt("0", T.display, c.label3, align = TextAlign.Center)
                    BasicTextField(
                        value = amountText,
                        onValueChange = { v -> amountText = v.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' || ch == ' ' } },
                        singleLine = true,
                        textStyle = T.display.copy(color = c.label, textAlign = TextAlign.Center),
                        cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Txt(
                    currency + "  ⌄", T.headline, c.accent,
                    Modifier.bounceClick { tick(); pickCurrency = true }.glass(CircleShape, 8.dp).padding(horizontal = 20.dp, vertical = 9.dp)
                )
                AnimatedVisibility(smartApplied && live.amount != null, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = c.accent, modifier = Modifier.size(14.dp))
                        Txt("  " + Fmt.money(live.amount ?: 0.0, live.currency ?: currency) + " · " + cat.label.t(), T.footnoteSemi, c.label2)
                    }
                }
            }

            // category tiles
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Cat.entries.chunked(4).forEach { rowCats ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowCats.forEach { k ->
                            val sel = cat == k
                            val bg by animateColorAsState(if (sel) k.color.copy(alpha = 0.18f) else c.fill, label = "cat-bg")
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(bg)
                                    .border(if (sel) 1.5.dp else 0.dp, if (sel) k.color else Color.Transparent, RoundedCornerShape(16.dp))
                                    .bounceClick { tick(); cat = k }.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                IosIconSquare(k.icon, k.color, 34.dp)
                                Spacer(Modifier.height(6.dp))
                                Txt(k.label.t(), T.caption, c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // date row
            Row(
                Modifier.fillMaxWidth().cardSurface(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Txt(L.date.t(), T.body, c.label, Modifier.weight(1f))
                Box(Modifier.size(40.dp).bounceClick {
                    tick(); dateMs = Instant.ofEpochMilli(dateMs).atZone(zone).minusDays(1).toInstant().toEpochMilli()
                }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, null, tint = c.accent) }
                Txt(Fmt.date(dateMs, lang), T.subheadSemi, c.label, maxLines = 1)
                Box(Modifier.size(40.dp).bounceClick {
                    tick(); dateMs = Instant.ofEpochMilli(dateMs).atZone(zone).plusDays(1).toInstant().toEpochMilli()
                }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ChevronRight, null, tint = c.accent) }
            }

            if (initial != null) {
                IosButton(L.delete.t(), { onDelete(initial); close() }, Modifier.fillMaxWidth(), filled = false, color = c.red)
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (pickCurrency) {
        CurrencyPickerSheet(
            selected = currency, recents = recents,
            onPick = { currency = it },
            onDismiss = { pickCurrency = false }
        )
    }
}

/* ------------------------------------------------------------------ CURRENCY PICKER */

private data class CurrencyInfo(val code: String, val name: String, val symbol: String)

@Composable
fun CurrencyPickerSheet(selected: String, recents: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val c = Ios.colors
    val lang = LocalLang.current
    var query by remember { mutableStateOf("") }

    val all = remember(lang) {
        val loc = Locale.forLanguageTag(lang)
        Currency.getAvailableCurrencies()
            .map { CurrencyInfo(it.currencyCode, it.getDisplayName(loc), it.getSymbol(loc)) }
            .sortedBy { it.code }
    }
    val q = query.trim().replace('\u2019', '\'').replace('\u02BB', '\'')
    val shown = remember(all, q, recents) {
        val base = if (q.isEmpty()) all else all.filter {
            it.code.contains(q, true) || it.name.replace('\u2019', '\'').replace('\u02BB', '\'').contains(q, true) || it.symbol.contains(q, true)
        }
        base.sortedWith(compareBy<CurrencyInfo> { x -> recents.indexOf(x.code).let { if (it < 0) Int.MAX_VALUE else it } }.thenBy { it.code })
    }
    val recentCount = remember(shown, recents) { shown.count { it.code in recents } }

    IosSheet(onDismiss = onDismiss, heightFraction = 0.9f) { close ->
        SheetBar(title = L.currency.t(), left = L.cancelAction.t(), onLeft = close, right = null, onRight = {})
        IosInput(query, { query = it }, L.searchCurrency.t(), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), leading = Icons.Rounded.Search, clearable = true)
        Box(Modifier.weight(1f).padding(horizontal = 16.dp).cardSurface(RoundedCornerShape(22.dp))) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(shown.size, key = { shown[it].code }) { idx ->
                    val cu = shown[idx]
                    Column {
                        if (q.isEmpty() && idx == 0 && recentCount > 0) Txt(L.recentCurrencies.t(), T.footnoteSemi, c.accent, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp))
                        if (q.isEmpty() && idx == recentCount && recentCount > 0) Txt(L.allCurrencies.t(), T.footnoteSemi, c.accent, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp))
                        Row(
                            Modifier.fillMaxWidth().plainClick { onPick(cu.code); close() }.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(42.dp).clip(CircleShape).background(if (cu.code == selected) c.accent else c.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Txt(cu.symbol.take(3), T.footnoteSemi, if (cu.code == selected) Color.White else c.accent, maxLines = 1)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Txt(cu.code, T.headline, c.label)
                                Txt(cu.name, T.footnote, c.label2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (cu.code == selected) Icon(Icons.Rounded.Check, null, tint = c.accent)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp).navigationBarsPadding())
    }
}

/* ------------------------------------------------------------------ BUDGET */

@Composable
fun BudgetSheet(code: String, current: Double?, onSave: (Double?) -> Unit, onDismiss: () -> Unit) {
    val c = Ios.colors
    var text by rememberSaveable { mutableStateOf(current?.let { Fmt.plain(it) } ?: "") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(450)
        runCatching { focus.requestFocus() }
    }
    val v = text.replace(" ", "").replace(',', '.').toDoubleOrNull()
    IosSheet(onDismiss = onDismiss, heightFraction = 0.55f) { close ->
        SheetBar(
            title = L.budget.t(), left = L.cancelAction.t(), onLeft = close,
            right = L.save.t(), rightEnabled = v != null && v > 0.0,
            onRight = { onSave(v); close() }
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt(L.budgetHint.t(), T.subhead, c.label2, align = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (text.isEmpty()) Txt("0", T.display, c.label3, align = TextAlign.Center)
                BasicTextField(
                    value = text, onValueChange = { s -> text = s.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' || ch == ' ' } },
                    singleLine = true, textStyle = T.display.copy(color = c.label, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(c.accent), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
            }
            Txt(code, T.headline, c.accent, Modifier.padding(top = 6.dp))
            if (current != null) {
                Spacer(Modifier.height(18.dp))
                IosButton(L.removeBudget.t(), { onSave(null); close() }, Modifier.fillMaxWidth(), filled = false, color = c.red)
            }
        }
    }
}
