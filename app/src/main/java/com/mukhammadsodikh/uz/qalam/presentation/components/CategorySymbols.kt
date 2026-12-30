package com.mukhammadsodikh.uz.qalam.presentation.components

import com.mukhammadsodikh.uz.qalam.core.design.palette
import com.mukhammadsodikh.uz.qalam.domain.model.categories
import com.mukhammadsodikh.uz.qalam.presentation.Ui

// Only finance-related symbols. Persist stable icon names, never indexes or resource IDs.
internal val categorySymbols = linkedMapOf(
    "shoppingbag" to "shopping", "utensils" to "food", "car" to "transport", "house" to "home",
    "receipttext" to "bills", "heartpulse" to "health", "graduationcap" to "edu", "gamepad2" to "fun",
    "briefcasebusiness" to "salary", "gift" to "gift", "piggybank" to "goal", "banknote" to "cash",
)

internal fun Ui.categoryIcon(name: String): String {
    if (name.isBlank() || name == "all") return "tags"
    if (name in categories) return iconFor(name)
    return p.categoryIcons[name]?.takeIf { it in categorySymbols } ?: "tags"
}

internal fun categoryTint(icon: String) =
    palette[categorySymbols.keys.indexOf(icon).coerceAtLeast(0) % palette.size]
