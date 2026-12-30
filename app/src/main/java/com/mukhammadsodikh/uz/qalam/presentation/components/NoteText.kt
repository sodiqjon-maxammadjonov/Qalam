package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.runtime.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*

fun styled(text: String) = buildAnnotatedString {
    var last = 0
    Regex("""(\*{1,2})([^*\n]+)\1""").findAll(text).forEach { match ->
        append(text.substring(last, match.range.first))
        withStyle(
            if (match.groupValues[1] == "**") SpanStyle(fontWeight = FontWeight.Bold)
            else SpanStyle(fontStyle = FontStyle.Italic)
        ) {
            append(match.groupValues[2])
        }
        last = match.range.last + 1
    }
    append(text.drop(last))
}
