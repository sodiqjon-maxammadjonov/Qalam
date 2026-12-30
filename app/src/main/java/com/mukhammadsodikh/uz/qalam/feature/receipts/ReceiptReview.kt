package com.mukhammadsodikh.uz.qalam.feature.receipts

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.core.design.leaf
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.model.ReceiptLine
import com.mukhammadsodikh.uz.qalam.domain.model.digits
import com.mukhammadsodikh.uz.qalam.domain.model.money
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.plain
import com.mukhammadsodikh.uz.qalam.domain.model.valid
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.undoDraft
import com.mukhammadsodikh.uz.qalam.presentation.reinsert
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.AttachmentRow
import com.mukhammadsodikh.uz.qalam.presentation.components.Cell
import com.mukhammadsodikh.uz.qalam.presentation.components.Confirm
import com.mukhammadsodikh.uz.qalam.presentation.components.CurrencyField
import com.mukhammadsodikh.uz.qalam.presentation.components.DateField
import com.mukhammadsodikh.uz.qalam.presentation.components.Field
import com.mukhammadsodikh.uz.qalam.presentation.components.Head
import com.mukhammadsodikh.uz.qalam.presentation.components.Line
import com.mukhammadsodikh.uz.qalam.presentation.components.Panel
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import kotlinx.coroutines.launch

data class ReceiptDraft(
    val file: Attachment,
    val rows: List<ReceiptLine>,
    val total: String,
    val title: String,
    val currency: String,
    val raw: String = "",
    val printed: Boolean = true,
    val date: Long = now(),
    val discount: String = "",
    val fiscal: String? = null,
    val warning: Boolean = false,
    val faint: Boolean = false,
)

@Composable
fun Ui.ReceiptReview(
    initial: ReceiptDraft,
    close: () -> Unit,
    retake: () -> Unit,
    accept: (ReceiptDraft) -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var raw by remember { mutableStateOf(false) }
    var again by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var mismatch by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val sum =
        remember(draft.rows, draft.discount) {
            draft.rows.sumOf { it.amount.num() } - draft.discount.num()
        }
    val different = draft.rows.isNotEmpty() && sum.compareTo(draft.total.num()) != 0
    fun leave() {
        if (draft != initial || initial.raw.isNotEmpty()) confirm = true else close()
    }
    BackHandler { leave() }
    if (again) Confirm("discard", "retake", { again = false }, retake)
    if (confirm) Confirm("discard", "leave", { confirm = false }, close)
    fun finish() {
        accept(
            draft.copy(
                rows =
                    draft.rows.map {
                        it.copy(name = it.name.trim(), amount = it.amount.num().plain())
                    }
            )
        )
    }
    if (mismatch) Confirm("diffConfirm", "apply", { mismatch = false }) { finish() }
    Column(Modifier.fillMaxSize()) {
        Head("reviewItems", exit = { leave() }) {
            Round("scanline", "retake", link) { if (draft != initial) again = true else retake() }
        }
        LazyColumn(
            Modifier.weight(1f),
            state = list,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item("summary") {
                Panel {
                    Tx(
                        t(
                            if (draft.rows.isEmpty() && draft.total.isBlank()) "noRead"
                            else "checkScan"
                        ),
                        14,
                        true,
                        link,
                    )
                    if (draft.fiscal != null)
                        Cell("shieldcheck", t("fiscal"), "${draft.fiscal} RUB", leaf)
                    if (draft.warning) Tx(t("ocrConflict"), 14, true, warm)
                    if (draft.faint) Tx(t("softPhoto"), 14, true, warm)
                    Line {
                        Tx(draft.currency, 17, true, link)
                        Tx(date(draft.date, "d MMM yyyy, HH:mm"), 14, c = sub)
                    }
                    Field(
                        draft.total,
                        if (draft.printed) "receiptTotal" else "amount",
                        decimal = true,
                    ) {
                        draft = draft.copy(total = it)
                    }
                    if (draft.rows.isNotEmpty()) {
                        if (draft.discount.isNotEmpty() || different)
                            Field(draft.discount, "discount", decimal = true) {
                                draft = draft.copy(discount = it)
                            }
                        Tx(
                            t("itemSum") + " · " + sum.plain() + " " + draft.currency,
                            15,
                            true,
                            if (different) warm else leaf,
                        )
                        if (different)
                            Action("useSum", secondary = true) {
                                draft = draft.copy(total = sum.plain())
                            }
                    }
                }
            }
            item("items") { Tx(t("itemsFound") + " · " + draft.rows.size, 18, true) }
            itemsIndexed(draft.rows, key = { _, row -> row.id }) { index, row ->
                val anim = remember { Animatable(if (p.animate && index < 8) 0f else 1f) }
                LaunchedEffect(row.id) {
                    if (anim.value < 1)
                        anim.animateTo(1f, tween(340, index * 55, FastOutSlowInEasing))
                }
                fun replace(line: ReceiptLine) {
                    draft = draft.copy(rows = draft.rows.map { if (it.id == line.id) line else it })
                }
                Panel(
                    Modifier.animateItem().graphicsLayer {
                        alpha = anim.value
                        translationY = (1f - anim.value) * 24.dp.toPx()
                    },
                    pad = 12,
                    gap = 6,
                ) {
                    Line {
                        Tx((index + 1).toString().padStart(2, '0'), 13, true, link)
                        Field(row.name, "itemName", Modifier.weight(1f)) {
                            replace(row.copy(name = it))
                        }
                        Round("trash2", "delete", warm) {
                            draft = draft.copy(rows = draft.rows.filterNot { it.id == row.id })
                            undoDraft { draft = draft.copy(rows = draft.rows.reinsert(index, row)) }
                        }
                    }
                    if (row.quantity.isNotEmpty() || row.unitPrice.isNotEmpty()) {
                        fun update(q: String, price: String) {
                            val total =
                                if (q.valid() && price.valid())
                                    (q.num() * price.num())
                                        .setScale(
                                            digits(draft.currency).coerceIn(0, 4),
                                            java.math.RoundingMode.HALF_UP,
                                        )
                                        .plain()
                                else row.amount
                            replace(row.copy(quantity = q, unitPrice = price, amount = total))
                        }
                        Line {
                            Field(row.quantity, "count", Modifier.weight(1f), decimal = true) {
                                update(it, row.unitPrice)
                            }
                            Tx("×", 16, true, link)
                            Field(row.unitPrice, "price", Modifier.weight(1f), decimal = true) {
                                update(row.quantity, it)
                            }
                        }
                    }
                    Field(row.amount, "amount", decimal = true) { replace(row.copy(amount = it)) }
                }
            }
            item("add") {
                Action("addTask", "plus", secondary = true) {
                    draft = draft.copy(rows = draft.rows + ReceiptLine())
                    scope.launch { list.animateScrollToItem(draft.rows.size + 1) }
                }
            }
            item("details") {
                Panel {
                    Field(draft.title, "title") { draft = draft.copy(title = it) }
                    CurrencyField(draft.currency) { draft = draft.copy(currency = it) }
                    DateField(draft.date) { draft = draft.copy(date = it) }
                }
            }
            item("photo") { AttachmentRow(draft.file) }
            if (draft.raw.isNotBlank())
                item("raw") {
                    Panel {
                        Cell("list", t("rawText")) { raw = !raw }
                        if (raw) Tx(draft.raw.take(10000), 13, c = sub)
                    }
                }
        }
        Spacer(Modifier.height(6.dp))
        Action("applyReceipt", "check") {
            if (
                !draft.total.money(draft.currency) ||
                    (draft.discount.isNotEmpty() && !draft.discount.money(draft.currency)) ||
                    draft.rows.any { it.name.isBlank() || !it.amount.money(draft.currency) }
            )
                invalid()
            else if (
                different ||
                    (draft.fiscal != null &&
                        draft.total.num().compareTo(draft.fiscal.orEmpty().num()) != 0)
            )
                mismatch = true
            else finish()
        }
    }
}
