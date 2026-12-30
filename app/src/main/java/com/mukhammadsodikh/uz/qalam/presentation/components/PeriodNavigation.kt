package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.runtime.*
import androidx.compose.ui.*
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.PeriodNavigation(label: String, prev: () -> Unit, next: () -> Unit) {
    Line {
        Round("chevronleft", "previous", action = prev)
        Tx(label, 16, true, m = Modifier.weight(1f), center = true)
        Round("chevronright", "next", action = next)
    }
}
