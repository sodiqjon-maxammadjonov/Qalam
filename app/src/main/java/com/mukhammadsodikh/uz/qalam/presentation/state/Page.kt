package com.mukhammadsodikh.uz.qalam.presentation.state

import com.mukhammadsodikh.uz.qalam.domain.model.Entry

data class Page(
    val key: String,
    val ref: String = "",
    val seed: Entry? = null,
    val visit: String = "",
)
