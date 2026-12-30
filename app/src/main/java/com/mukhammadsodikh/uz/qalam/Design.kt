package com.mukhammadsodikh.uz.qalam

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import org.json.JSONObject

val Manrope = FontFamily(Font(R.font.manrope), Font(R.font.manrope_bold, FontWeight.Bold))
val ink = Color(0xFF13213B)
val blue = Color(0xFF2552EC)
val leaf = Color(0xFF09856B)
val orange = Color(0xFFDB582C)
val purple = Color(0xFF7956D9)
val palette = listOf(blue, orange, leaf, purple, Color(0xFFBB7500), Color(0xFF357CA4))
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

class Words(private val c: Context, lang: String) {
    val language = initialLanguage(
        if (lang == SYSTEM_LANGUAGE) c.resources.configuration.locales[0].language else lang
    )
    val locale = Locale.forLanguageTag(language)

    private fun read(code: String) =
        JSONObject(c.assets.open("i18n/$code.json").bufferedReader().use {
            it.readText().replace("{appName}", BuildConfig.APP_NAME)
        })

    private val map = runCatching { read(language) }.getOrElse { read("en") }

    private val fallback by lazy { read("en") }

    operator fun invoke(key: String) =
        if (map.has(key)) map.getString(key) else fallback.optString(key, key)
}

internal fun formatAmount(n: BigDecimal, code: String, locale: Locale): String {
    val f = NumberFormat.getNumberInstance(locale)
    f.maximumFractionDigits = digits(code)
    f.roundingMode = RoundingMode.HALF_UP
    val symbol =
        when (code) {
            "EUR" -> "€"
            "USD" -> "$"
            "RUB" -> "₽"
            "JPY" -> "¥"
            "GBP" -> "£"
            "INR" -> "₹"
            else -> code
        }
    return f.format(n) + "\u00A0" + symbol
}

class Ui(
    val a: MainActivity,
    val b: Book,
    val t: Words,
    val dark: Boolean,
    val today: LocalDate,
    ledger: State<Ledger>,
) {
    val d by ledger

    val p
        get() = d.prefs

    val accent
        get() = palette.getOrElse(p.accent) { blue }

    val bg = if (dark) Color(0xFF0D1526) else Color(0xFFF5F7FC)
    val card = if (dark) Color(0xFF19253D) else Color.White
    val fg = if (dark) Color(0xFFF6F8FF) else ink
    val sub
        get() = if (p.contrast) fg else if (dark) Color(0xFFB4C0DB) else Color(0xFF606F89)

    val link
        get() = if (dark) blend(accent, Color.White, .45f) else accent

    val warm
        get() = if (dark) Color(0xFFFFA280) else orange

    val good
        get() = if (dark) Color(0xFF57D9BC) else leaf

    val locale = t.locale

    fun date(v: Long, format: String = "d MMM yyyy") =
        v.local().format(DateTimeFormatter.ofPattern(format, locale))

    fun month(day: LocalDate = today) =
        date(day.millis(), "LLLL yyyy").replaceFirstChar { it.titlecase(locale) }

    fun fmt(n: BigDecimal, code: String = p.base, private: Boolean = true): String {
        if (private && p.hide) return "••••"
        return formatAmount(n, code, locale)
    }

    fun cat(key: String) = if (key in categories) t(key) else key

    fun label(note: Note?) =
        when {
            note == null -> t("none")
            note.locked && b.decoded != note.id -> t("lockedNote")
            else ->
                note.title.ifBlank {
                    note.body.lineSequence().first().take(55).ifBlank { t("untitled") }
                }
        }

    fun go(page: String, ref: String = "", seed: Entry? = null) = b.go(page, ref, seed)

    fun invalid() {
        b.notice = "invalid"
    }
}

fun blend(a: Color, b: Color, x: Float) = androidx.compose.ui.graphics.lerp(a, b, x)

@Composable
@Suppress("UNCHECKED_CAST")
fun <T> Ui.editState(page: Page, name: String, initial: T): MutableState<T> =
    remember(page.visit, name) {
        b.editors.getOrPut(page.visit + ":" + name) { mutableStateOf(initial) } as MutableState<T>
    }

private val decodeLock = Any()
private val covers = android.util.LruCache<Int, ImageBitmap>(3)

fun coverArt(context: Context, id: Int): ImageBitmap =
    synchronized(decodeLock) {
        covers.get(id)
            ?: android.graphics.BitmapFactory.decodeResource(context.resources, id)
                .asImageBitmap()
                .also {
                    it.prepareToDraw()
                    covers.put(id, it)
                }
    }

@Composable
fun Art(which: Int, mod: Modifier) {
    val context = LocalContext.current
    val resource =
        when (which) {
            1,
            2,
            3 -> R.drawable.journal
            4,
            5 -> R.drawable.paper
            else -> R.drawable.day
        }
    var image by remember(resource) { mutableStateOf(covers.get(resource)) }
    val img = image
    if (img == null) {
        LaunchedEffect(resource) {
            image =
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    coverArt(context.applicationContext, resource)
                }
        }
        Spacer(mod.background(if (which == 3) ink else noteColors[0]))
        return
    }
    val count =
        when (which) {
            1,
            2,
            3 -> 3
            4,
            5 -> 2
            else -> 1
        }
    val start =
        when (which) {
            2,
            5 -> 1
            3 -> 2
            else -> 0
        }
    val painter =
        remember(img, which) {
            BitmapPainter(
                img,
                IntOffset(0, img.height / count * start + 3),
                IntSize(img.width, img.height / count - 6),
            )
        }
    Image(
        painter,
        null,
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) mod.scale(-1f, 1f) else mod,
        contentScale = ContentScale.Crop,
    )
}

@Composable
fun Glyph(name: String, color: Color = ink, size: Int = 21, label: String? = null) {
    val mirror =
        LocalLayoutDirection.current == LayoutDirection.Rtl &&
            name in listOf("chevronleft", "chevronright", "arrowleft", "arrowright")
    Icon(
        painterResource(glyphs[name] ?: R.drawable.ic_circle),
        label,
        Modifier.size(size.dp).scale(if (mirror) -1f else 1f, 1f),
        tint = color,
    )
}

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

@Composable
fun Ui.press(m: Modifier = Modifier, action: (() -> Unit)?): Modifier {
    if (action == null) return m
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (down && p.animate) .966f else 1f,
            spring(stiffness = 740f),
            label = "press",
        )
    return m.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            source,
            LocalIndication.current,
            role = androidx.compose.ui.semantics.Role.Button,
            onClick = action,
        )
}

@Composable
fun Ui.Panel(
    m: Modifier = Modifier,
    color: Color = card,
    pad: Int = 16,
    gap: Int = 10,
    click: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val surface = m.fillMaxWidth().clip(corners).background(color)
    val outlined = if (p.contrast) surface.border(1.dp, sub.copy(.48f), corners) else surface
    Column(
        press(outlined, click).padding(pad.dp),
        verticalArrangement = Arrangement.spacedBy(gap.dp),
        content = content,
    )
}

@Composable
fun Line(m: Modifier = Modifier, gap: Int = 10, content: @Composable RowScope.() -> Unit) {
    Row(
        m,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap.dp),
        content = content,
    )
}

@Composable
fun Ui.Round(icon: String, key: String, tint: Color = fg, fill: Color = card, action: () -> Unit) {
    Box(
        press(Modifier.size(48.dp).clip(CircleShape).background(fill), action),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(icon, tint, 21, t(key))
    }
}

@Composable
fun Ui.Badge(icon: String, color: Color = blue, size: Int = 40) {
    Box(
        Modifier.size(size.dp)
            .clip(RoundedCornerShape((size * .36f).dp))
            .background(if (dark) blend(card, color, .18f) else blend(color, Color.White, .88f)),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (dark) blend(color, Color.White, .44f) else blend(color, ink, .12f)
        Glyph(icon, tint, (size * .56f).toInt())
    }
}

@Composable
fun Ui.Action(
    key: String,
    icon: String = "",
    m: Modifier = Modifier,
    secondary: Boolean = false,
    enabled: Boolean = true,
    act: () -> Unit,
) {
    val col = if (secondary) link else Color.White
    Row(
        press(
                m.fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .alpha(if (enabled) 1f else .45f)
                    .clip(mid)
                    .background(if (secondary) link.copy(.11f) else accent),
                if (enabled) act else null,
            )
            .padding(10.dp, 11.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != "") Glyph(icon, col, 20)
        Tx(t(key), 15, true, col, center = true)
    }
}

@Composable
fun Ui.Chip(s: String, selected: Boolean = false, icon: String = "", action: () -> Unit) {
    val color = if (selected) bg else fg
    Line(
        press(
                Modifier.heightIn(min = 42.dp)
                    .clip(CircleShape)
                    .background(if (selected) fg else card),
                action,
            )
            .padding(15.dp, 9.dp),
        6,
    ) {
        if (icon != "") Glyph(icon, color, 16)
        Tx(s, 13, true, color, lines = 1)
    }
}

@Composable
fun Ui.Tabs(
    list: List<String>,
    value: String,
    label: (String) -> String = { t(it) },
    choose: (String) -> Unit,
) {
    val state = rememberScrollState()
    Line(Modifier.fillMaxWidth().horizontalScroll(state), 7) {
        list.forEach { k -> Chip(label(k), value == k) { choose(k) } }
    }
}

@Composable
fun Ui.Section(s: String, more: String = "", action: () -> Unit = {}) {
    Line(Modifier.fillMaxWidth().padding(top = 3.dp)) {
        Tx(t(s), 19, true, m = Modifier.weight(1f))
        if (more != "")
            Tx(
                t(more),
                13,
                true,
                link,
                press(Modifier.heightIn(min = 34.dp), action).padding(vertical = 7.dp),
            )
    }
}

@Composable
fun Ui.Cell(
    icon: String,
    title: String,
    detail: String = "",
    color: Color = accent,
    tail: String = "",
    click: (() -> Unit)? = null,
) {
    Line(
        press(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(mid), click)
            .padding(vertical = 5.dp)
    ) {
        Badge(icon, color)
        Column(Modifier.weight(1f)) {
            Tx(title, 15, true, lines = 3)
            if (detail.isNotBlank()) Tx(detail, 13, c = sub)
        }
        if (tail.isNotBlank())
            Box(Modifier.weight(.73f, false)) { Tx(tail, 14, true, link, lines = 2) }
        if (click != null) Glyph("chevronright", sub, 17)
    }
}

@Composable
fun Ui.Toggle(key: String, value: Boolean, detail: String = "", onChange: (Boolean) -> Unit) {
    Line(Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Column(Modifier.weight(1f)) {
            Tx(t(key), 15, true)
            if (detail != "") Tx(t(detail), 13, c = sub)
        }
        Switch(value, onCheckedChange = onChange)
    }
}

@Composable
fun Ui.Field(
    s: String,
    key: String,
    m: Modifier = Modifier,
    decimal: Boolean = false,
    lines: Int = 1,
    change: (String) -> Unit,
) {
    OutlinedTextField(
        s,
        change,
        m.fillMaxWidth(),
        label = { Tx(t(key), 13, c = sub) },
        singleLine = lines == 1,
        minLines = lines,
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    when {
                        decimal -> KeyboardType.Decimal
                        else -> KeyboardType.Text
                    },
                capitalization =
                    if (decimal) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
            ),
        shape = mid,
        textStyle =
            TextStyle(fontFamily = Manrope, fontSize = 16.sp, lineHeight = 23.sp, color = fg),
        colors =
            OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = sub.copy(.32f),
                focusedBorderColor = link,
                focusedContainerColor = card,
                unfocusedContainerColor = card,
            ),
    )
}

@Composable
fun Ui.Head(
    title: String,
    back: Boolean = true,
    exit: () -> Unit = { b.back() },
    actions: @Composable RowScope.() -> Unit = {},
) {
    Line(Modifier.fillMaxWidth().padding(vertical = 3.dp), 7) {
        if (back) Round("arrowleft", "back", action = exit)
        Tx(t(title), if (back) 21 else 29, true, m = Modifier.weight(1f), lines = 3)
        actions()
    }
}

@Composable
fun Ui.Confirm(question: String, yes: String = "confirm", dismiss: () -> Unit, accept: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Tx(t(question), 19, true) },
        confirmButton = {
            TextButton(
                onClick = {
                    dismiss()
                    accept()
                }
            ) {
                Tx(t(yes), 15, true, link)
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Tx(t("cancel"), c = sub) } },
    )
}

@Composable
internal fun Ui.FormFrame(
    title: String,
    dirty: Boolean,
    save: (() -> Unit)? = null,
    remove: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val exit: () -> Unit = { if (dirty) query = "discard" else b.back() }
    BackHandler { exit() }
    if (query != "")
        Confirm(
            query,
            if (query == "discard") "leave" else "delete",
            { query = "" },
            if (query == "discard") {
                { b.back() }
            } else {
                {
                    remove?.invoke()
                    b.back()
                }
            },
        )
    Column(Modifier.fillMaxSize()) {
        Head(title, exit = exit) {
            if (remove != null) Round("trash2", "delete", warm) { query = "deleteSure" }
            if (save != null) Round("check", "save", Color.White, accent, save)
        }
        content()
    }
}

@Composable
fun Ui.Form(
    title: String,
    dirty: Boolean,
    save: (() -> Unit)? = null,
    remove: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FormFrame(title, dirty, save, remove) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            content()
            if (save != null) Action("save", "check", act = save)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun Ui.Pick(
    key: String,
    s: String,
    values: List<String>,
    icon: String = "list",
    label: (String) -> String = { t(it) },
    optionIcon: ((String) -> String)? = null,
    change: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Panel(pad = 10, gap = 0) { Cell(optionIcon?.invoke(s) ?: icon, t(key), label(s)) { open = true } }
    if (open)
        Dialog(onDismissRequest = { open = false }) {
            var query by remember { mutableStateOf("") }
            Panel(m = Modifier.heightIn(max = 570.dp)) {
                Line {
                    Tx(t(key), 19, true, m = Modifier.weight(1f))
                    Round("x", "close") { open = false }
                }
                if (values.size > 7) Field(query, "search") { query = it }
                val term = query.trim()
                val filtered = values.filter {
                    term.isEmpty() || label(it).containsTerm(term) || it.contains(term, true)
                }
                LazyColumn(Modifier.weight(1f, false)) {
                    if (filtered.isEmpty()) item { Tx(t("nothing"), c = sub) }
                    items(filtered) { item ->
                        Line(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    change(item)
                                    open = false
                                }
                                .padding(9.dp, 14.dp)
                        ) {
                            optionIcon?.let {
                                val symbol = it(item)
                                Badge(symbol, categoryTint(symbol), 34)
                            }
                            Tx(
                                label(item),
                                15,
                                s == item,
                                if (s == item) link else fg,
                                Modifier.weight(1f),
                            )
                            if (s == item) Glyph("check", link)
                        }
                    }
                }
            }
        }
}

@Composable
fun Ui.CurrencyField(value: String, key: String = "currency", set: (String) -> Unit) {
    Pick(
        key,
        value,
        currencyCodes,
        "coins",
        { code ->
            code +
                "   " +
                runCatching { Currency.getInstance(code).getDisplayName(locale) }.getOrDefault("")
        },
        change = set,
    )
}

@Composable
fun Ui.DateField(value: Long, key: String = "date", time: Boolean = true, change: (Long) -> Unit) {
    val f = value.local()
    Line {
        Box(Modifier.weight(1f)) {
            Panel(
                pad = 12,
                click = {
                    DatePickerDialog(
                            a,
                            { _, y, m, d ->
                                change(LocalDate.of(y, m + 1, d).atTime(f.toLocalTime()).millis())
                            },
                            f.year,
                            f.monthValue - 1,
                            f.dayOfMonth,
                        )
                        .show()
                },
            ) {
                Line {
                    Glyph("calendar", link)
                    Tx(t(key), 13, c = sub)
                }
                Tx(date(value), 15, true)
            }
        }
        if (time)
            Box(Modifier.weight(.72f)) {
                Panel(
                    pad = 12,
                    click = {
                        TimePickerDialog(
                                a,
                                { _, h, m ->
                                    change(
                                        f.withHour(h)
                                            .withMinute(m)
                                            .withSecond(0)
                                            .withNano(0)
                                            .millis()
                                    )
                                },
                                f.hour,
                                f.minute,
                                true,
                            )
                            .show()
                    },
                ) {
                    Line {
                        Glyph("clock", link)
                        Tx(t("time"), 13, c = sub)
                    }
                    Tx(date(value, "HH:mm"), 15, true)
                }
            }
    }
}

@Composable
fun Ui.Meter(value: Float, color: Color = link, thickness: Int = 9) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fill by
        animateFloatAsState(
            if (shown) value else 0f,
            tween(if (p.animate) 550 else 0),
            label = "progress",
        )
    val track = sub.copy(.14f)
    val motion = p.animate
    Canvas(Modifier.fillMaxWidth().height(thickness.dp)) {
        val fraction = (if (motion) fill else value).coerceIn(0f, 1f)
        val width = size.width * fraction
        val radius = androidx.compose.ui.geometry.CornerRadius(size.height * .5f)
        drawRoundRect(track, cornerRadius = radius)
        val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
        if (width > 0f)
            drawRoundRect(
                color,
                androidx.compose.ui.geometry.Offset(start, 0f),
                androidx.compose.ui.geometry.Size(width, size.height),
                radius,
            )
    }
}

@Composable
fun Ui.Empty(icon: String, s: String, action: String = "", click: () -> Unit = {}) {
    Panel {
        Badge(icon, accent, 46)
        Tx(t(s), 15, c = sub)
        if (action != "") Action(action, "plus", secondary = true, act = click)
    }
}

@Composable
fun Ui.PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        content()
        Spacer(Modifier.height(16.dp))
    }
}
