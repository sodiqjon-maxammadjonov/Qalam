package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.runtime.*
import com.mukhammadsodikh.uz.qalam.domain.model.categories
import com.mukhammadsodikh.uz.qalam.presentation.Ui

fun Ui.accountName(id: String): String =
    d.account(id)?.let { it.name + " · " + it.currency } ?: t("noAccount")

@Composable
fun Ui.AccountPick(
    key: String,
    id: String,
    optional: Boolean = true,
    skip: String = "",
    set: (String) -> Unit,
) {
    val ids = d.accounts.map { it.id }.filterNot { it == skip }
    Pick(key, id, if (optional) listOf("") + ids else ids, "wallet", ::accountName, change = set)
}

@Composable
fun Ui.CategoryPick(
    s: String,
    all: Boolean = false,
    skip: String = "",
    key: String = "category",
    set: (String) -> Unit,
) {
    val allCategories = (categories + d.custom).filter { it != skip }
    Pick(
        key,
        s,
        if (all) listOf("") + allCategories else allCategories,
        "tags",
        { if (it == "") t("all") else cat(it) },
        optionIcon = ::categoryIcon,
        change = set,
    )
}
