package com.mukhammadsodikh.uz.qalam.presentation

import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger

/** Kept only in the active composition. Never save a deleted record in a Bundle. */
internal class UndoRequest(val valid: () -> Boolean, val restore: () -> Unit)

internal fun Ui.offerUndo(valid: () -> Boolean, restore: () -> Unit) {
    undo = UndoRequest(valid, restore)
}

internal fun Ui.deleteRecord(after: Ledger) {
    val before = d
    if (b.data !== before || after == before) return
    b.commit(after)
    // The snapshots share immutable items. Never overwrite an intervening edit.
    offerUndo({ b.data === after }) { b.commit(before) }
}

internal fun Ui.undoDraft(restore: () -> Unit) {
    val page = b.page
    offerUndo({ b.page == page }, restore)
}

internal fun <T> List<T>.reinsert(index: Int, item: T): List<T> =
    toMutableList().apply { add(index.coerceIn(0, size), item) }

@Composable
internal fun Ui.UndoBar(modifier: Modifier) {
    val request = undo ?: return
    key(request) {
        val host = remember { SnackbarHostState() }
        val current = d
        val page = b.page
        LaunchedEffect(current, page) {
            if (undo === request && !request.valid()) undo = null
        }
        LaunchedEffect(host) {
            try {
                val result = host.showSnackbar(
                    message = t("deleted"),
                    actionLabel = t("undo"),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed && undo === request && request.valid()) {
                    request.restore()
                }
            } finally {
                if (undo === request) undo = null
            }
        }
        SnackbarHost(host, modifier) {
            Snackbar(it, shape = mid, containerColor = fg, contentColor = bg,
                actionColor = if (dark) accent else linkOnDark())
        }
    }
}

private fun Ui.linkOnDark() = com.mukhammadsodikh.uz.qalam.core.design.blend(accent, card, .68f)
