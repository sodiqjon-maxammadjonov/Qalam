package com.mukhammadsodikh.uz.qalam.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ReceiptLine(
    val name: String = "",
    val amount: String = "",
    val id: String = id(),
    val quantity: String = "",
    val unitPrice: String = "",
)
