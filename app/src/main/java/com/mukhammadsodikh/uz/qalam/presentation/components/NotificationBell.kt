package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mukhammadsodikh.uz.qalam.core.design.blend
import com.mukhammadsodikh.uz.qalam.core.design.ink
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.NotificationBell() {
    val alerts by b.inbox.rows.collectAsStateWithLifecycle()
    val unread = alerts.count { !it.read }
    Box {
        Round("bell", "notifications", if (unread > 0) link else fg) { go("alerts") }
        if (unread > 0) {
            val label = t("unread") + " · " + unread
            Box(
                Modifier.align(Alignment.TopEnd).clip(CircleShape).background(blend(accent, ink, .24f))
                    .sizeIn(minWidth = 19.dp, minHeight = 19.dp)
                    .padding(horizontal = 4.dp)
                    .clearAndSetSemantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) { Tx(if (unread > 99) "99+" else unread.toString(), 11, true, Color.White) }
        }
    }
}
