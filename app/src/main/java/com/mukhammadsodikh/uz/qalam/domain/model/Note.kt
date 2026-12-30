package com.mukhammadsodikh.uz.qalam.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Item(
    val id: String = id(),
    val text: String = "",
    val price: String = "",
    val checked: Boolean = false,
)

@Serializable data class Attachment(val key: String, val name: String, val mime: String)

@Serializable
data class Note(
    val id: String = id(),
    val title: String = "",
    val body: String = "",
    val created: Long = now(),
    val updated: Long = created,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val trash: Long = 0,
    val locked: Boolean = false,
    val folder: String = "",
    val tags: String = "",
    val color: Int = 0,
    val cover: Int = 0,
    val currency: String = "EUR",
    val tasks: List<Item> = emptyList(),
    val files: List<Attachment> = emptyList(),
    val reminder: Long = 0,
) {
    val active
        get() = !archived && trash == 0L

    val plan
        get() = tasks.sumOf { it.price.num() }

    fun matches(q: String) =
        q.isBlank() ||
            !locked &&
                (listOf(title, body, folder, tags) + tasks.map { it.text }).any {
                    it.containsTerm(q)
                }
}

fun Note.plainText() =
    (listOf(title, body) +
            tasks.map {
                (if (it.checked) "☑ " else "☐ ") +
                    it.text +
                    " " +
                    if (it.price != "") it.price + " " + currency else ""
            } +
            tags)
        .filter { it.isNotBlank() }
        .joinToString("\n")
