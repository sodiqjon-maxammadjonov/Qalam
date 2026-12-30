package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.runtime.*
import androidx.compose.ui.platform.*
import com.mukhammadsodikh.uz.qalam.domain.model.SYSTEM_LANGUAGE
import com.mukhammadsodikh.uz.qalam.domain.model.initialLanguage
import com.mukhammadsodikh.uz.qalam.domain.model.languageNames
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.LanguagePicker() {
    val system = initialLanguage(LocalConfiguration.current.locales[0].language)
    Pick(
        "language",
        p.language,
        listOf(SYSTEM_LANGUAGE) + languageNames.keys,
        "languages",
        { if (it == SYSTEM_LANGUAGE) t("system") + " · " + languageNames[system]
          else languageNames[it].orEmpty() },
    ) { b.pref(p.copy(language = it)) }
}
