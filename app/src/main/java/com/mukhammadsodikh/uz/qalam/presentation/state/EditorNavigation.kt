package com.mukhammadsodikh.uz.qalam.presentation.state

fun AppViewModel.finishEditor() {
    back()
    if (page.key == "add") back()
}
