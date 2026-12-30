package com.mukhammadsodikh.uz.qalam.presentation

import androidx.compose.runtime.*
import com.mukhammadsodikh.uz.qalam.presentation.state.Page

@Composable
@Suppress("UNCHECKED_CAST")
fun <T> Ui.editState(page: Page, name: String, initial: T): MutableState<T> =
    remember(page.visit, name) {
        b.editors.getOrPut(page.visit + ":" + name) { mutableStateOf(initial) } as MutableState<T>
    }
