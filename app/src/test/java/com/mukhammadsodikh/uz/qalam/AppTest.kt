package com.mukhammadsodikh.uz.qalam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.io.*
import java.time.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h900dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    val b
        get() = compose.activity.book

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        val dir = System.getProperty("sumori.shots") ?: return
        val bitmap =
            compose.runOnIdle {
                val view = compose.activity.window.decorView
                Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                    view.draw(android.graphics.Canvas(it))
                }
            }
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun loaded() {
        compose.waitUntil(20000) { b.loaded }
        compose.runOnIdle {
            b.root()
            b.commit(Ledger(prefs = Prefs(language = "ru")))
        }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
    }

    @Test
    fun walkthrough() {
        loaded()
        shot("welcome")
        compose.onNodeWithText("Начать").performScrollTo().performClick()
        compose.onNodeWithText("Sumori").assertExists()
        compose.onNodeWithContentDescription("Добавить").performClick()
        compose.onNodeWithText("Новая заметка").performClick()
        compose.onNodeWithText("Заголовок").performTextInput("Nord")
        compose.onNodeWithContentDescription("Сохранить").performClick()
        compose.onNodeWithText("Nord").assertExists()
        compose.onNodeWithText("Nord").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.runOnIdle {
            assertEquals(1, b.data.notes.size)
            assertEquals("today", b.page.key)
        }
    }

    @Test
    fun viewsAndSounds() {
        loaded()
        val a = Account(name = "Карта", opening = "1920")
        val n =
            Note(
                title = "Уикенд у моря",
                folder = "Поездки",
                pinned = true,
                cover = 1,
                tasks =
                    listOf(
                        Item(text = "Билеты", price = "162", checked = true),
                        Item(text = "Отель", price = "275"),
                    ),
            )
        val sample =
            Ledger(
                ready = true,
                prefs = Prefs(language = "ru"),
                accounts = listOf(a, Account(name = "Наличные", opening = "350")),
                notes =
                    listOf(
                        n,
                        Note(
                            title = "Покупки",
                            tasks = listOf(Item(text = "Молоко"), Item(text = "Яблоки")),
                        ),
                        Note(
                            title = "Рабочее место",
                            cover = 2,
                            body = "Собрать идеи для кабинета",
                        ),
                        Note(title = "На выходных", color = 1, body = "Прогулка у маяка"),
                        Note(title = "Новый проект", color = 2, body = "Наброски интерфейса"),
                    ),
                entries =
                    listOf(
                        Entry(
                            title = "Кафе у моря",
                            category = "food",
                            amount = "18.50",
                            account = a.id,
                            note = n.id,
                        ),
                        Entry(
                            title = "Такси",
                            amount = "12.50",
                            category = "transport",
                            account = a.id,
                        ),
                        Entry(
                            title = "Билеты",
                            amount = "162",
                            category = "transport",
                            account = a.id,
                            note = n.id,
                            item = n.tasks.first().id,
                        ),
                        Entry(title = "Аренда", amount = "640", category = "home", account = a.id),
                        Entry(
                            title = "Зарплата",
                            type = INCOME,
                            amount = "3200",
                            account = a.id,
                            category = "salary",
                        ),
                    ),
                budgets = listOf(Budget(limit = "1600")),
                bills = listOf(Bill(name = "Интернет", amount = "36", date = now() + 3600000)),
                goals = listOf(Goal(name = "Новый ноутбук", amount = "1800", saved = "740")),
            )
        compose.runOnIdle { b.commit(sample) }
        shot("today")
        for (tab in listOf("notes", "money", "stats")) {
            compose.runOnIdle { b.root(tab) }
            shot(tab)
        }
        for (k in listOf("settings", "notifications", "write", "entry", "calendar", "data")) {
            compose.runOnIdle {
                b.root()
                b.go(k)
            }
            shot(k)
        }
        compose.runOnIdle {
            b.root()
            b.pref(b.p.copy(theme = "dark"))
        }
        shot("night")
        val c = compose.activity
        for (sound in sounds.dropLast(1)) {
            val uri = soundUri(c, sound)
            assertTrue(c.contentResolver.openInputStream(uri)!!.use { it.readBytes().size } > 1500)
            val name = notificationChannel(c, Words(c, "ru"), sound)
            val nm = c.getSystemService(android.app.NotificationManager::class.java)
            assertEquals(uri, nm.getNotificationChannel(name).sound)
        }
        val export = ByteArrayOutputStream()
        val file = Attachment(id(), "Note.txt", "text/plain")
        c.media(file.key).writeText("Sumori")
        val db = sample.copy(notes = listOf(n.copy(files = listOf(file))))
        backup(c, db, "example pass", export)
        val restored = restore(c, "example pass", export.toByteArray().inputStream())
        assertEquals("Sumori", c.media(restored.notes[0].files[0].key).readText())
        val xlsx = ByteArrayOutputStream()
        exportExcel(sample, xlsx)
        assertTrue(xlsx.size() > 500)
        System.getProperty("sumori.shots")?.let { dir ->
            File(dir, "test.xlsx").writeBytes(xlsx.toByteArray())
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-hdpi")
    fun compactAndLargeType() {
        loaded()
        compose.runOnIdle {
            b.commit(Ledger(ready = true, prefs = Prefs(language = "ru", scale = 1.3f)))
        }
        shot("compact")
        compose.onNodeWithText("Заметки").performClick()
        compose.onNodeWithText("Новая заметка").performScrollTo().assertExists()
        compose.runOnIdle {
            b.pref(b.p.copy(language = "ar"))
            b.root("today")
        }
        shot("arabic")
    }
}
