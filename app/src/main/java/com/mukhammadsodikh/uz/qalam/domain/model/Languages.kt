package com.mukhammadsodikh.uz.qalam.domain.model

const val SYSTEM_LANGUAGE = "system"
val languageNames =
    linkedMapOf(
        "en" to "English",
        "uz" to "O‘zbekcha",
        "ru" to "Русский",
        "es" to "Español",
        "de" to "Deutsch",
        "fr" to "Français",
        "it" to "Italiano",
        "pt" to "Português",
        "zh" to "中文",
        "ja" to "日本語",
        "ko" to "한국어",
        "ar" to "العربية",
        "hi" to "हिन्दी",
        "tr" to "Türkçe",
        "id" to "Bahasa Indonesia",
        "pl" to "Polski",
        "uk" to "Українська",
        "nl" to "Nederlands",
        "vi" to "Tiếng Việt",
        "th" to "ไทย",
        "bn" to "বাংলা",
    )

fun initialLanguage(code: String) = code.substringBefore('-').substringBefore('_').lowercase().takeIf { it in languageNames } ?: "en"
