package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.Brand() {
    Line(gap = 5) {
        Image(painterResource(R.drawable.swallow), null, Modifier.size(39.dp))
        Big(AppConfig.name(a), 27, fg, Modifier.weight(1f, false))
    }
}
