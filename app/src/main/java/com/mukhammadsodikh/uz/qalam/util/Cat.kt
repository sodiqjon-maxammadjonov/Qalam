package com.mukhammadsodikh.uz.qalam.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.mukhammadsodikh.uz.qalam.i18n.Str

enum class Cat(val icon: ImageVector, val color: Color, val label: Str) {
    FOOD(
        Icons.Rounded.Restaurant, Color(0xFFFF9F0A), Str("Ovqat", "Еда", "Food")
    ),
    TRANSPORT(
        Icons.Rounded.DirectionsCar, Color(0xFF0A84FF), Str("Transport", "Транспорт", "Transport")
    ),
    SHOPPING(
        Icons.Rounded.ShoppingBag, Color(0xFFFF375F), Str("Xaridlar", "Покупки", "Shopping")
    ),
    BILLS(
        Icons.Rounded.ReceiptLong, Color(0xFFBF5AF2), Str("To'lovlar", "Счета", "Bills")
    ),
    HEALTH(
        Icons.Rounded.MedicalServices, Color(0xFF30D158), Str("Salomatlik", "Здоровье", "Health")
    ),
    FUN(
        Icons.Rounded.SportsEsports, Color(0xFFFFD60A), Str("Ko'ngilochar", "Развлечения", "Fun")
    ),
    EDU(
        Icons.Rounded.School, Color(0xFF40C8E0), Str("Ta'lim", "Учёба", "Education")
    ),
    OTHER(
        Icons.Rounded.MoreHoriz, Color(0xFF8E8E93), Str("Boshqa", "Другое", "Other")
    );

    companion object {
        fun from(name: String): Cat = entries.firstOrNull { it.name == name } ?: OTHER
    }
}
