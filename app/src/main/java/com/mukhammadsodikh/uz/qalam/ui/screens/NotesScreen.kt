package com.mukhammadsodikh.uz.qalam.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mukhammadsodikh.uz.qalam.data.Note
import com.mukhammadsodikh.uz.qalam.i18n.L
import com.mukhammadsodikh.uz.qalam.i18n.LocalLang
import com.mukhammadsodikh.uz.qalam.i18n.t
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.mukhammadsodikh.uz.qalam.ui.components.cardSurface
import com.mukhammadsodikh.uz.qalam.ui.theme.DesignStyle
import com.mukhammadsodikh.uz.qalam.ui.components.EmptyHint
import com.mukhammadsodikh.uz.qalam.ui.components.IosInput
import com.mukhammadsodikh.uz.qalam.ui.components.T
import com.mukhammadsodikh.uz.qalam.ui.components.Txt
import com.mukhammadsodikh.uz.qalam.ui.components.headerSpace
import com.mukhammadsodikh.uz.qalam.ui.components.tilt3d
import com.mukhammadsodikh.uz.qalam.ui.theme.Ios
import com.mukhammadsodikh.uz.qalam.ui.theme.NoteTints
import com.mukhammadsodikh.uz.qalam.util.Fmt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun NotesScreen(
    notes: List<Note>,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (Note) -> Unit,
    onPin: (Note) -> Unit,
    onCollapse: (Boolean) -> Unit
) {
    val state = rememberLazyStaggeredGridState()
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 30 }
            .distinctUntilChanged().collect { onCollapse(it) }
    }
    val list = remember(notes, query) {
        val q = query.trim()
        notes.filter { q.isEmpty() || it.title.contains(q, true) || it.body.contains(q, true) }
            .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updated })
    }
    LazyVerticalStaggeredGrid(
        state = state,
        columns = StaggeredGridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = headerSpace(), bottom = 150.dp),
        verticalItemSpacing = 12.dp,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "search", span = StaggeredGridItemSpan.FullLine) {
            IosInput(query, onQuery, L.searchNotes.t(), Modifier.padding(bottom = 4.dp), leading = Icons.Rounded.Search, clearable = true)
        }
        if (list.isEmpty()) {
            item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                EmptyHint(
                    Icons.Rounded.StickyNote2,
                    if (notes.isEmpty()) L.emptyNotesTitle.t() else L.noResults.t(),
                    if (notes.isEmpty()) L.emptyNotesHint.t() else ""
                )
            }
        } else {
            itemsIndexed(list, key = { _, n -> n.id }) { i, n ->
                NoteCard(n, i, Modifier.animateItem(), onClick = { onOpen(n) }, onLongClick = { onPin(n) })
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(n: Note, index: Int, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val c = Ios.colors
    val lang = LocalLang.current
    val raw = NoteTints[n.color.coerceIn(0, NoteTints.lastIndex)]
    val tinted = raw.isSpecified
    val tint = if (tinted) raw else c.accent

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(10) * 45L)
        shown = true
    }
    val a by animateFloatAsState(if (shown) 1f else 0f, spring(dampingRatio = 0.75f, stiffness = 170f), label = "in")
    val shape = RoundedCornerShape(24.dp)
    val first = n.body.trim().lineSequence().firstOrNull().orEmpty()
    val head = n.title.ifBlank { first }
    val body = if (n.title.isBlank()) n.body.trim().lineSequence().drop(1).joinToString("\n").trim() else n.body.trim()

    Column(
        modifier
            .graphicsLayer {
                alpha = a
                translationY = (1f - a) * 70f
                scaleX = 0.94f + 0.06f * a
                scaleY = 0.94f + 0.06f * a
            }
            .tilt3d(6f, 0.97f)
            .cardSurface(shape, if (tinted) tint else Color.Unspecified)
            .then(
                if (c.style == DesignStyle.SKEU) Modifier.drawBehind {
                    // ruled paper with a red margin
                    val lc = (if (c.dark) Color.White else Color(0xFF3A6EA5)).copy(alpha = if (c.dark) 0.10f else 0.22f)
                    var y = 46.dp.toPx()
                    while (y < size.height - 6.dp.toPx()) {
                        drawLine(lc, Offset(0f, y), Offset(size.width, y), 1f)
                        y += 20.dp.toPx()
                    }
                    drawLine(Color(0xFFE05B5B).copy(alpha = if (c.dark) 0.30f else 0.45f), Offset(10.dp.toPx(), 0f), Offset(10.dp.toPx(), size.height), 1.2f)
                } else Modifier
            )
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClick = onClick, onLongClick = onLongClick
            )
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Txt(head.ifBlank { L.untitled.t() }, T.headline, c.label, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (n.pinned) {
                Icon(Icons.Rounded.PushPin, null, tint = tint, modifier = Modifier.padding(start = 6.dp, top = 2.dp).size(16.dp))
            }
        }
        if (body.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Txt(body, T.subhead, c.label2, maxLines = 7, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        Txt(Fmt.shortDate(n.updated, lang), T.caption, c.label3)
    }
}
