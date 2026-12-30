package com.mukhammadsodikh.uz.qalam.domain.model

import kotlinx.serialization.Serializable

// Stable range stored by the original backup format.
internal const val ACCENT_COUNT = 6

@Serializable
data class Prefs(
    val language: String = SYSTEM_LANGUAGE,
    val theme: String = "system",
    val base: String = "EUR",
    val mode: String = "full",
    val accent: Int = 0,
    val scale: Float = 1f,
    val contrast: Boolean = false,
    val animate: Boolean = true,
    val hide: Boolean = false,
    val lock: Boolean = false,
    val secure: Boolean = false,
    val blocks: List<String> = listOf("month", "recent", "fromNotes", "upcoming"),
    val hidden: Set<String> = emptySet(),
    val quiet: Boolean = false,
    val start: Int = 22,
    val end: Int = 8,
    val tone: String = "dawn",
    val notify: Boolean = true,
    val sunday: Boolean = false,
    val defaultAccount: String = "",
    val sort: String = "newest",
    val categoryIcons: Map<String, String> = emptyMap(),
)
