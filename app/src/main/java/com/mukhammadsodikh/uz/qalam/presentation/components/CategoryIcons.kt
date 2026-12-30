package com.mukhammadsodikh.uz.qalam.presentation.components

fun iconFor(key: String) =
    when (key) {
        "food" -> "utensils"
        "transport" -> "car"
        "shopping" -> "shoppingbag"
        "bills",
        "payments" -> "receipttext"
        "health" -> "heartpulse"
        "fun" -> "gamepad2"
        "edu" -> "graduationcap"
        "home" -> "house"
        "salary" -> "briefcasebusiness"
        "gift" -> "gift"
        "transfer" -> "arrowleftright"
        "goals" -> "target"
        "accounts" -> "wallet"
        "budgets" -> "chartpie"
        "exchange" -> "coins"
        "owed" -> "handcoins"
        "history" -> "clock"
        "calendar" -> "calendardays"
        else -> "circleellipsis"
    }
