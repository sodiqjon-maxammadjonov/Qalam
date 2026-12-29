package com.mukhammadsodikh.uz.qalam

import kotlinx.serialization.json.Json
import org.json.JSONObject

val json = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
}

fun JSONObject.getStringOrNumber(k: String) = get(k).toString().toBigDecimal().plain()
