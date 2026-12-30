package com.mukhammadsodikh.uz.qalam.integration

import com.mukhammadsodikh.uz.qalam.data.backup.validate
import com.mukhammadsodikh.uz.qalam.data.migration.legacy
import com.mukhammadsodikh.uz.qalam.data.migration.mergeQalam
import com.mukhammadsodikh.uz.qalam.data.serialization.json
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.initialLanguage
import com.mukhammadsodikh.uz.qalam.domain.model.local
import com.mukhammadsodikh.uz.qalam.domain.quickentry.parseQuick
import com.mukhammadsodikh.uz.qalam.domain.receipts.bestReceipt
import com.mukhammadsodikh.uz.qalam.domain.receipts.fiscalReceipt
import com.mukhammadsodikh.uz.qalam.domain.receipts.parseReceipt
import com.mukhammadsodikh.uz.qalam.domain.receipts.suggestedTotal
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class UpgradeTest {
    @Test
    fun oldDataIsMergedOnceAndSurvivesRestore() {
        val old =
            legacy(
                """{"app":"qalam","version":1,"notes":[{"id":7,"title":"Qayd","body":"Body","pinned":true,"color":2,"created":10,"updated":20}],"expenses":[{"id":42,"title":"Такси","amount":53.88,"currency":"RUB","cat":"TRANSPORT","date":1234}]}""",
                Prefs(language = "uz", mode = "simple"),
                "USD:35.0;EUR:12",
            )
        val merged = Ledger(notes = listOf(Note(title = "New"))).mergeQalam(old).mergeQalam(old)
        val restored = json.decodeFromString<Ledger>(json.encodeToString(merged)).validate()
        assertTrue(restored.importedQalam)
        assertEquals(2, restored.notes.size)
        assertTrue(restored.notes.last().pinned)
        assertEquals(20L, restored.notes.last().updated)
        assertEquals("53.88", restored.entries.single().amount)
        assertEquals("RUB", restored.entries.single().currency)
        assertEquals("transport", restored.entries.single().category)
        assertEquals(listOf("35", "12"), restored.budgets.map { it.limit })
    }

    @Test
    fun uzbekAndFallback() {
        assertEquals("uz", initialLanguage("uz"))
        assertEquals("en", initialLanguage("xx"))
        val t = LocalDateTime.of(2026, 12, 24, 16, 30)
        val draft = parseQuick("Taksi 25000 so‘m, ertaga soat 9 da kalitni olish", "EUR", t)
        assertEquals("UZS", draft.entries.single().currency)
        assertEquals("transport", draft.entries.single().category)
        assertEquals(
            t.toLocalDate().plusDays(1).atTime(9, 0),
            draft.notes.single().reminder.local(),
        )
    }

    @Test
    fun russianProductsAndPayment() {
        val a =
            parseReceipt(
                "Молоко 2 x 45,90 =91,80\nХлеб пшеничный\n1 х 40,20 =40,20\nСКИДКА -12,00\nИТОГ =120,00 ₽\nНДС 10% 12.00\nНАЛИЧНЫМИ 500.00\nСДАЧА 380.00"
            )
        assertEquals(listOf("Молоко", "Хлеб пшеничный"), a.rows.map { it.name })
        assertEquals("2", a.rows.first().quantity)
        assertEquals("120", a.total)
        assertEquals("12", a.discount)
        assertTrue(a.matches(a.total))
        assertEquals("RUB", a.currency)
    }

    @Test
    fun internationalReceipts() {
        val a = parseReceipt("Olma 2 x 5000\nNon 3 000 so‘m\nJAMI 13 000 UZS")
        assertEquals(listOf("10000", "3000"), a.rows.map { it.amount })
        assertEquals("13000", a.total)
        assertEquals("UZS", a.currency)
        val b =
            parseReceipt("Bread 3.25\nBread 3.25\nSubtotal 6.50\nTax 0.45\nTOTAL\n6.95\nCash 10.00")
        assertEquals(2, b.rows.size)
        assertEquals("6.95", b.total)
        assertTrue(bestReceipt(listOf(b), null).warning)
        assertEquals("1234.56", suggestedTotal("TOTAL €1.234,56"))
        assertEquals("", suggestedTotal("12.02.2026 19:25\nИНН 2341234523\nCASH 100.00"))
    }

    @Test
    fun fiscalTotalWinsButKeepsReviewWarning() {
        val qr = fiscalReceipt("t=20261224T1425&s=10.10&fn=1234567890123456&i=102&fp=301&n=1")
        assertNotNull(qr)
        assertNull(fiscalReceipt("https://example.com/?s=4"))
        val a =
            bestReceipt(
                listOf(
                    parseReceipt("Хлеб 18.10\nИТОГ 18.10"),
                    parseReceipt("Хлеб 10.10\nИТОГ 10.10"),
                ),
                qr,
            )
        assertEquals("10.1", a.total)
        assertTrue(a.matches(a.total))
        assertTrue(a.warning)
        assertEquals(14, qr!!.time.local().hour)
    }

    @Test
    fun spacedDecimalsFromThermalReceiptOcr() {
        val text =
            """КАССОВЫЙ ЧЕК — ПРИХОД
МОЛОКО 2.5% 2 x 89,90 =179, 80
ЯБЛОКИ 0,540 кг x 140,00 =75,60
ХЛЕБ РЖАНОЙ =54,60
СКИДКА -10,00
итог =300,00
НАЛИЧНЫМИ 500,00
СДАЧА 200,00"""
        val receipt = parseReceipt(text)
        assertEquals(listOf("179.8", "75.6", "54.6"), receipt.rows.map { it.amount })
        assertEquals("300", receipt.total)
        assertTrue(receipt.matches(receipt.total))
    }

    @Test
    fun currencyAndDiscountLabelsUseUnicodeBoundaries() {
        val rubles = parseReceipt("Сыр 250,00\nСКИДКА: -10,00\nИТОГО 240,00 руб.")
        assertEquals("RUB", rubles.currency)
        assertEquals("10", rubles.discount)
        assertTrue(rubles.matches("240"))
        val sums = parseReceipt("Olma 2 x 5000\nCHEGIRMA -1000\nJAMI 9000 сум")
        assertEquals("UZS", sums.currency)
        assertTrue(sums.matches("9000"))
        assertEquals("UZS", parseReceipt("Jami 7000 soʼm").currency)
        assertEquals("", parseReceipt("Рубашка 200\nСумка 160\nИтого 360").currency)
    }

    @Test
    fun uzbekSearchAndQuickEntryWorkWithDifferentKeyboards() {
        val note = Note(title = "Yo‘l xarajatlari")
        assertTrue(note.matches("YO'L"))
        assertTrue(note.matches("yol"))
        assertFalse(note.copy(locked = true).matches("Yoʻl"))
        assertTrue(Entry(memo = "Toʼlov").matches("to‘lov"))
        assertEquals("UZS", parseQuick("Non 7000 soʼm", "USD").entries.single().currency)
    }
}
