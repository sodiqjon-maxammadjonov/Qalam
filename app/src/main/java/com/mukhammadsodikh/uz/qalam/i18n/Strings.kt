package com.mukhammadsodikh.uz.qalam.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalLang = staticCompositionLocalOf { "uz" }

class Str(private val uz: String, private val ru: String, private val en: String) {
    fun get(lang: String): String = when (lang) {
        "ru" -> ru
        "en" -> en
        else -> uz
    }
}

@Composable
fun Str.t(): String = get(LocalLang.current)

object L {
    val notes = Str("Qaydlar", "Заметки", "Notes")
    val expenses = Str("Xarajatlar", "Расходы", "Spending")
    val stats = Str("Statistika", "Статистика", "Insights")
    val settings = Str("Sozlamalar", "Настройки", "Settings")
    val searchNotes = Str("Qaydlardan qidirish", "Поиск по заметкам", "Search notes")
    val emptyNotesTitle = Str("Hali qayd yo'q", "Пока нет заметок", "No notes yet")
    val emptyNotesHint = Str("Pastdagi + tugmasi bilan birinchi qaydni yarating", "Нажмите +, чтобы создать первую заметку", "Tap + to write your first note")
    val noResults = Str("Hech narsa topilmadi", "Ничего не найдено", "Nothing found")
    val noteTitle = Str("Sarlavha", "Заголовок", "Title")
    val noteBody = Str("Yozishni boshlang…", "Начните писать…", "Start writing…")
    val untitled = Str("Nomsiz qayd", "Без названия", "Untitled")
    val pin = Str("Mahkamlash", "Закрепить", "Pin")
    val share = Str("Ulashish", "Поделиться", "Share")
    val delete = Str("O'chirish", "Удалить", "Delete")
    val done = Str("Tayyor", "Готово", "Done")
    val undo = Str("Qaytarish", "Вернуть", "Undo")
    val noteDeleted = Str("Qayd o'chirildi", "Заметка удалена", "Note deleted")
    val expenseDeleted = Str("Xarajat o'chirildi", "Расход удалён", "Expense deleted")
    val words = Str("so'z", "слов", "words")
    val addAsExpense = Str("Xarajatga qo'shish", "Добавить в расходы", "Add to spending")
    val addedExpense = Str("Xarajatlarga qo'shildi", "Добавлено в расходы", "Added to spending")
    val newExpense = Str("Yangi xarajat", "Новый расход", "New expense")
    val editExpense = Str("Xarajatni tahrirlash", "Изменить расход", "Edit expense")
    val smartHint = Str("Tez yozing: taksi 25k uzs", "Пишите быстро: такси 25к руб", "Type fast: taxi 25k usd")
    val amount = Str("Summa", "Сумма", "Amount")
    val category = Str("Kategoriya", "Категория", "Category")
    val date = Str("Sana", "Дата", "Date")
    val save = Str("Saqlash", "Сохранить", "Save")
    val cancel = Str("Bekor qilish", "Отмена", "Cancel")
    val ok = Str("OK", "OK", "OK")
    val today = Str("Bugun", "Сегодня", "Today")
    val yesterday = Str("Kecha", "Вчера", "Yesterday")
    val thisMonth = Str("Shu oydagi xarajat", "Расходы за месяц", "Spent this month")
    val noExpenses = Str("Hali xarajat yo'q", "Расходов пока нет", "No spending yet")
    val noExpensesHint = Str("Masalan: «non 8000» yoki «taksi 25k uzs»", "Например: «хлеб 80» или «такси 250 руб»", "Try: “coffee 4.5 usd” or “taxi 25k uzs”")
    val currency = Str("Valyuta", "Валюта", "Currency")
    val searchCurrency = Str("Valyutani qidiring (USD, so'm, euro…)", "Найдите валюту (USD, рубль, евро…)", "Search currency (USD, dollar, euro…)")
    val recentCurrencies = Str("Oxirgi ishlatilganlar", "Недавно использованные", "Recently used")
    val allCurrencies = Str("Barcha valyutalar", "Все валюты", "All currencies")
    val day = Str("Kun", "День", "Day")
    val month = Str("Oy", "Месяц", "Month")
    val year = Str("Yil", "Год", "Year")
    val count = Str("Soni", "Кол-во", "Count")
    val avgPerDay = Str("O'rtacha / kun", "В среднем / день", "Avg / day")
    val biggest = Str("Eng katta", "Крупнейший", "Biggest")
    val byCategory = Str("Kategoriyalar bo'yicha", "По категориям", "By category")
    val trend = Str("Dinamika", "Динамика", "Trend")
    val noDataPeriod = Str("Bu davrda xarajat yo'q", "За этот период расходов нет", "No spending in this period")
    val language = Str("Til", "Язык", "Language")
    val theme = Str("Mavzu", "Тема", "Theme")
    val themeSystem = Str("Tizim", "Системная", "System")
    val themeLight = Str("Yorug'", "Светлая", "Light")
    val themeDark = Str("Qorong'u", "Тёмная", "Dark")
    val themeAmoled = Str("AMOLED", "AMOLED", "AMOLED")
    val dynamicColor = Str("Dinamik rang (Material You)", "Динамические цвета (Material You)", "Dynamic color (Material You)")
    val accent = Str("Urg'u rangi", "Акцентный цвет", "Accent color")
    val lastCurrency = Str("Joriy valyuta (oxirgi ishlatilgan)", "Текущая валюта (последняя)", "Current currency (last used)")
    val haptics = Str("Tebranish effektlari", "Виброотклик", "Haptic feedback")
    val about = Str("Ilova haqida", "О приложении", "About")
    val aboutText = Str(
        "Qalam: qaydlar va xarajatlar bir joyda. Internet kerak emas, ma'lumotlar telefoningizda qoladi.",
        "Qalam: заметки и расходы в одном месте. Интернет не нужен, данные остаются на телефоне.",
        "Qalam keeps notes and spending in one place. No internet needed; your data stays on this phone."
    )

    val budget = Str("Oylik byudjet", "Месячный бюджет", "Monthly budget")
    val setBudget = Str("Byudjet belgilash", "Задать бюджет", "Set a budget")
    val budgetHint = Str("Shu valyutada oylik limit", "Лимит на месяц в этой валюте", "Monthly limit in this currency")
    val removeBudget = Str("Olib tashlash", "Убрать", "Remove")
    val left = Str("qoldi", "осталось", "left")
    val over = Str("oshib ketdi", "превышено", "over")
    val spentOf = Str("sarflandi", "потрачено", "spent")
    val forecast = Str("Oy oxirigacha prognoz", "Прогноз на месяц", "Month forecast")
    val vsPrev = Str("oldingi davrga nisbatan", "к прошлому периоду", "vs previous period")
    val insights = Str("Aqlli xulosalar", "Умные выводы", "Smart insights")
    val topCategory = Str("Eng ko'p sarf", "Больше всего", "Top spend")
    val noSpendDays = Str("Xarajatsiz kunlar", "Дни без трат", "No-spend days")
    val heatmap = Str("Kunlar xaritasi", "Карта дней", "Daily heatmap")
    val totalSpent = Str("Jami sarflangan", "Всего потрачено", "Total spent")
    val export = Str("Xarajatlarni CSV fayl qilish", "Экспорт расходов в CSV-файл", "Export spending as CSV file")
    val data = Str("Ma'lumotlar", "Данные", "Data")
    val appearance = Str("Ko'rinish", "Оформление", "Appearance")
    val splashTag = Str("Qaydlar va xarajatlar", "Заметки и расходы", "Notes & spending")
    val cancelAction = Str("Bekor", "Отмена", "Cancel")
    val add = Str("Qo'shish", "Добавить", "Add")
    val noBudget = Str("Belgilanmagan", "Не задан", "Not set")
    val perDay = Str("kuniga", "в день", "per day")
    val vsLabel = Str("o'tgan davrga", "к прошлому", "vs last")

    val frequent = Str("Tez qo'shish", "Быстро добавить", "Quick add")
    val searchSpending = Str("Xarajatlardan qidirish", "Поиск по расходам", "Search spending")
    val backup = Str("Hammasini JSON faylga saqlash", "Сохранить всё в JSON-файл", "Back up everything to JSON file")
    val restore = Str("Fayldan import (CSV yoki JSON)", "Импорт из файла (CSV или JSON)", "Import from file (CSV or JSON)")
    val backupDone = Str("Zaxira nusxa saqlandi", "Резервная копия сохранена", "Backup saved")
    val backupFail = Str("Saqlab bo'lmadi", "Не удалось сохранить", "Couldn't save the backup")
    val restoreDone = Str("Qo'shildi", "Добавлено", "Added")
    val restoreFail = Str("Fayl mos kelmadi. Qalam CSV yoki JSON faylini tanlang", "Файл не подходит. Выберите CSV или JSON из Qalam", "Unsupported file. Choose a Qalam CSV or JSON file")
    val items = Str("ta yozuv", "записей", "items")
    val dupSkipped = Str("takroriy o'tkazildi", "дубликатов пропущено", "duplicates skipped")
    val importHint = Str(
        "Import mavjud ma'lumotlarni o'chirmaydi, faqat ularga qo'shadi. Takroriy yozuvlar qayta qo'shilmaydi.",
        "Импорт ничего не удаляет, а только добавляет к текущим данным. Дубликаты не добавляются.",
        "Import never deletes anything; it adds to your current data. Duplicates are skipped."
    )
    val design = Str("Dizayn uslubi", "Стиль дизайна", "Design style")
    val designHint = Str(
        "Butun ilova ko'rinishi bir zumda o'zgaradi.",
        "Весь вид приложения меняется мгновенно.",
        "The whole app changes its look instantly."
    )
    val styleGlassDesc = Str("Shaffof, yengil, yaltiroq", "Прозрачный, лёгкий, блестящий", "Frosted, light, airy")
    val styleClayDesc = Str("Yumshoq, shirin, o'yinchoqdek", "Мягкий, пухлый, игрушечный", "Soft, puffy, playful")
    val styleNeuDesc = Str("Tekis, yumshoq soyalar", "Плоский, мягкие тени", "Flat with soft shadows")
    val styleSkeuDesc = Str("Qog'oz, metall, haqiqiy", "Бумага, металл, реальность", "Paper, metal, real")
    val exportTitle = Str("Eksport", "Экспорт", "Export")
    val exportCsvTitle = Str("Xarajatlar, CSV", "Расходы, CSV", "Spending, CSV")
    val exportCsvSub = Str("Jadval fayli: Excel, Google Sheets", "Табличный файл: Excel, Google Sheets", "Spreadsheet file: Excel, Google Sheets")
    val exportJsonTitle = Str("Hammasi, JSON", "Всё, JSON", "Everything, JSON")
    val exportJsonSub = Str("Qaydlar + xarajatlar, qayta import uchun", "Заметки + расходы, для повторного импорта", "Notes + spending, to import again")
    val importTitle = Str("Fayldan import", "Импорт из файла", "Import from file")
    val importSub = Str("CSV yoki JSON, mavjud ma'lumotga qo'shiladi", "CSV или JSON, добавляется к данным", "CSV or JSON, added to your data")
    val exportAction = Str("Fayl ulashish oynasi ochiladi", "Откроется окно отправки файла", "Opens the file share sheet")
}
