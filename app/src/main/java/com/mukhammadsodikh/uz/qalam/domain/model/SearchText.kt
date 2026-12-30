package com.mukhammadsodikh.uz.qalam.domain.model

// Uzbek keyboards use several visually similar apostrophes. Never rewrite the saved text.
private val apostrophe = Regex("[‘’ʻʼ'\\x60]")
internal fun String.containsTerm(query: String): Boolean {
    val term = query.trim()
    if (contains(term, ignoreCase = true)) return true
    if (!apostrophe.containsMatchIn(this) && !apostrophe.containsMatchIn(term)) return false
    val simplified = term.replace(apostrophe, "")
    return simplified.isNotBlank() && replace(apostrophe, "").contains(simplified, ignoreCase = true)
}
