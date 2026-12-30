package com.mukhammadsodikh.uz.qalam.presentation

import android.graphics.Bitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.mukhammadsodikh.uz.qalam.MainActivity
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.SumoriApp
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.design.blue
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.core.i18n.title
import com.mukhammadsodikh.uz.qalam.data.backup.backup
import com.mukhammadsodikh.uz.qalam.data.backup.exportExcel
import com.mukhammadsodikh.uz.qalam.data.backup.restore
import com.mukhammadsodikh.uz.qalam.data.media.media
import com.mukhammadsodikh.uz.qalam.domain.model.Account
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.Budget
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Goal
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.Item
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.id
import com.mukhammadsodikh.uz.qalam.domain.model.millis
import com.mukhammadsodikh.uz.qalam.domain.model.now
import com.mukhammadsodikh.uz.qalam.domain.reminders.sounds
import com.mukhammadsodikh.uz.qalam.platform.notifications.Inbox
import com.mukhammadsodikh.uz.qalam.platform.notifications.notificationChannel
import com.mukhammadsodikh.uz.qalam.platform.notifications.soundUri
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
    private val app get() = compose.activity.application as SumoriApp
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
            b.commit(Ledger(prefs = Prefs(language = "ru", base = "RUB")))
        }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
    }

    @Test
    fun selectMessagesAndDeleteOnlyTheirDeliveries() {
        loaded()
        val at = now()
        val notes = List(3) { Note(title = "Xabar $it", reminder = at - 1000L * (it + 1)) }
        compose.runOnIdle {
            b.commit(Ledger(ready = true, prefs = Prefs(language = "uz"), notes = notes))
            b.go("alerts")
        }
        compose.waitUntil(20_000) { app.inbox.rows.value.size == 3 }
        compose.onNodeWithText("Xabar 0").performTouchInput { longClick() }
        compose.onNodeWithText("Xabar 1").performClick()
        compose.onNodeWithText("2 / 3").assertExists()
        shot("alerts-selection")
        compose.onNodeWithContentDescription("O‘chirish").performClick()
        compose.onNodeWithText("O‘chirish").performClick()
        compose.runOnIdle {
            assertEquals(notes, b.data.notes)
            assertEquals(notes.last().id, app.inbox.rows.value.single().item.id)
        }
        compose.onNodeWithText("Xabar 2").performTouchInput { longClick() }
        compose.onNodeWithContentDescription("Hammasini o‘qilgan deb belgilash").performClick()
        compose.runOnIdle { assertTrue(app.inbox.rows.value.single().read) }
        compose.onNodeWithText("Qaytarish").performClick()
        compose.runOnIdle {
            assertEquals(3, app.inbox.rows.value.size)
            assertTrue(app.inbox.rows.value.single { it.item.id == notes.last().id }.read)
            assertEquals(2, app.inbox.rows.value.count { !it.read })
            assertEquals(app.inbox.rows.value, Inbox(app).rows.value)
        }
    }

    @Test
    fun categorySymbolsCanBeAddedAndChanged() {
        loaded()
        compose.runOnIdle {
            b.commit(Ledger(ready = true, prefs = Prefs(language = "uz", theme = "dark")))
            b.go("categories")
        }
        compose.onNodeWithText("Yangi toifa").performTextInput("Kafe")
        compose.onNodeWithContentDescription("Oziq-ovqat").performClick()
        compose.onNodeWithText("Qo‘shish").performClick()
        compose.runOnIdle {
            assertEquals(listOf("Kafe"), b.data.custom)
            assertEquals("utensils", b.p.categoryIcons["Kafe"])
        }
        shot("categories-uz")
        compose.onNodeWithContentDescription("Tahrirlash").performClick()
        compose.onNode(hasContentDescription("Sovg‘alar") and hasAnyAncestor(isDialog())).performClick()
        compose.runOnIdle { assertEquals("gift", b.p.categoryIcons["Kafe"]) }
        compose.onNodeWithContentDescription("O‘chirish").performClick()
        compose.runOnIdle {
            assertTrue(b.p.categoryIcons.isEmpty())
            assertTrue(b.data.custom.isEmpty())
        }
        compose.onNodeWithText("O‘chirildi").assertExists()
        shot("undo-category")
        compose.onNodeWithText("Qaytarish").performClick()
        compose.runOnIdle {
            assertEquals(listOf("Kafe"), b.data.custom)
            assertEquals("gift", b.p.categoryIcons["Kafe"])
        }
    }

    @Test
    fun paymentReviewDoesNotDebitUntilConfirmed() {
        loaded()
        val wallet = Account(name = "Karta", opening = "250000", currency = "UZS")
        val bill = Bill(name = "Internet", date = now() + 3600000, amount = "55000", currency = "UZS")
        compose.runOnIdle {
            b.commit(Ledger(ready = true, prefs = Prefs(language = "uz", base = "UZS",
                defaultAccount = wallet.id), accounts = listOf(wallet), bills = listOf(bill)))
            b.go("bill", bill.id)
        }
        compose.onNodeWithText("To‘lovni tasdiqlash").performClick()
        compose.onNodeWithText("Karta · UZS").assertExists()
        compose.runOnIdle { assertTrue(b.data.entries.isEmpty()) }
        compose.onNodeWithText("Xarajatni yozish").performClick()
        compose.runOnIdle {
            assertEquals(1, b.data.entries.size)
            assertEquals("195000", b.data.balance(wallet).toPlainString())
            assertEquals(bill.next(), b.data.bills.single())
        }
    }

    @Test
    fun undoExpenseRestoresBalanceAndRefundLink() {
        loaded()
        val wallet = Account(name = "Karta", opening = "250000", currency = "UZS")
        val expense = Entry(title = "Yo‘l", currency = "UZS", account = wallet.id, amount = "55000")
        val refund = Entry(title = "Qaytim", type = INCOME, currency = "UZS", account = wallet.id,
            amount = "5000", refundOf = expense.id)
        val before = Ledger(ready = true, prefs = Prefs(language = "uz", base = "UZS"),
            accounts = listOf(wallet), entries = listOf(refund, expense))
        compose.runOnIdle {
            b.commit(before)
            b.go("entry", expense.id, expense)
        }
        compose.onNodeWithContentDescription("O‘chirish").performClick()
        compose.onNodeWithText("O‘chirish").performClick()
        compose.runOnIdle {
            assertEquals("", b.data.entries.single().refundOf)
            assertEquals("255000", b.data.balance(wallet).toPlainString())
        }
        compose.onNodeWithText("Qaytarish").performClick()
        compose.runOnIdle {
            assertEquals(before, b.data)
            assertEquals("200000", b.data.balance(wallet).toPlainString())
        }
    }

    @Test
    fun licenseScreenSeparatesAppRightsFromIconLicense() {
        loaded()
        compose.runOnIdle {
            b.commit(Ledger(ready = true, prefs = Prefs(language = "uz")))
            b.go("about")
        }
        compose.onNodeWithText("Litsenziyalar").performScrollTo().performClick()
        shot("licenses-uz")
        compose.onNodeWithText(AppConfig.name(app)).performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("All rights reserved", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Yopish").performClick()
        compose.onNodeWithText("Phosphor Icons").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Permission is hereby granted", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun telegramButtonOpensConfiguredChannelWithoutPrintingTheUrl() {
        loaded()
        compose.runOnIdle {
            b.commit(Ledger(ready = true, prefs = Prefs(language = "uz")))
            b.go("settings")
        }
        compose.onNodeWithText("Kanalni ochish").performScrollTo()
        compose.onNodeWithText(AppConfig.telegramUrl(app)).assertDoesNotExist()
        shot("telegram-uz")
        compose.onNodeWithText("Kanalni ochish").performClick()
        compose.runOnIdle {
            val intent = org.robolectric.Shadows.shadowOf(compose.activity).nextStartedActivity
            assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
            assertEquals(AppConfig.telegramUrl(app), intent.dataString)
        }
    }

    @Test
    fun walkthrough() {
        loaded()
        shot("welcome")
        compose.onNodeWithText("Начать").performScrollTo().performClick()
        compose.onNodeWithText(AppConfig.name(app)).assertExists()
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
        val rubles = sample.copy(
            prefs = sample.prefs.copy(base = "RUB"),
            notes = sample.notes.map { it.copy(currency = "RUB") },
            accounts = sample.accounts.map { it.copy(currency = "RUB") },
            entries = sample.entries.map { it.copy(currency = "RUB", base = "RUB") },
            goals = sample.goals.map { it.copy(currency = "RUB") },
            budgets = sample.budgets.map { it.copy(currency = "RUB") },
            bills = sample.bills.map { it.copy(currency = "RUB") },
        )
        compose.runOnIdle { b.commit(rubles) }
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
        compose.runOnIdle { b.root("notes") }
        shot("notes-night")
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
        c.media(file.key).writeText(AppConfig.name(app))
        val db = sample.copy(notes = listOf(n.copy(files = listOf(file))))
        backup(c, db, "example pass", export)
        val restored = restore(c, "example pass", export.toByteArray().inputStream())
        assertEquals(AppConfig.name(app), c.media(restored.notes[0].files[0].key).readText())
        val xlsx = ByteArrayOutputStream()
        exportExcel(sample, xlsx, AppConfig.name(app))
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
            b.commit(Ledger(ready = true, prefs = Prefs(language = "ru", base = "RUB", scale = 1.3f)))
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

    @Test
    fun notificationCenterAndChecklist() {
        loaded()
        val at = now()
        val list = Note(
            title = "Xaridlar",
            currency = "UZS",
            reminder = at - 55_000,
            tasks = listOf(
                Item(text = "Sut", checked = true),
                Item(text = "Non"),
                Item(text = "Taksi", price = "25000"),
            ),
        )
        val book = Ledger(
            ready = true,
            prefs = Prefs(language = "uz", base = "UZS"),
            notes = listOf(
                list,
                Note(title = "Shaxsiy", locked = true, reminder = at - 60_000),
                Note(title = "Kitobni qaytarish", reminder = at + 3_600_000),
            ),
            bills = listOf(Bill(name = "Internet", date = at - 65_000, amount = "55000", currency = "UZS")),
        )
        compose.runOnIdle { b.commit(book) }
        compose.waitUntil(20_000) { app.inbox.rows.value.size == 3 }
        compose.onNodeWithContentDescription("Bildirishnomalar").performClick()
        shot("alerts-uz")
        compose.onNodeWithText("Shaxsiy").assertDoesNotExist()
        compose.onNodeWithText("Xaridlar").performClick()
        compose.runOnIdle {
            assertEquals(2, app.inbox.rows.value.count { !it.read })
            assertTrue(app.inbox.rows.value.single { it.item.id == list.id }.read)
            b.back()
        }
        compose.onNodeWithText("Hammasini o‘qilgan deb belgilash").performClick()
        compose.runOnIdle {
            assertTrue(app.inbox.rows.value.all { it.read })
            assertTrue(Inbox(app).rows.value.all { it.read })
        }
        compose.onNodeWithText("Rejalashtirilgan · 2").performClick()
        compose.onNodeWithText("Kitobni qaytarish").assertExists()
        compose.onNodeWithText("Internet").assertExists()
        compose.runOnIdle { assertTrue(b.data.entries.isEmpty()) }
        shot("scheduled-uz")
        compose.onNodeWithText("Kelganlar").performClick()
        compose.onNodeWithText("Xaridlar").performClick()
        shot("checklist-uz")
        compose.onNodeWithText("Non").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(b.data.note(list.id)!!.tasks[1].checked)
            assertTrue(b.data.entries.isEmpty())
            b.pref(b.p.copy(theme = "dark"))
        }
        shot("checklist-dark")
        compose.onAllNodesWithContentDescription("Xarajatni yozish")[2].performClick()
        compose.runOnIdle {
            assertEquals("entry", b.page.key)
            assertEquals(list.tasks[2].id, b.page.seed?.item)
            assertEquals("25000", b.page.seed?.amount)
            assertEquals("UZS", b.page.seed?.currency)
            assertTrue(b.data.entries.isEmpty())
        }
        compose.onNodeWithContentDescription("Saqlash").performClick()
        compose.runOnIdle {
            assertEquals(list.id, b.data.entries.single().note)
            assertTrue(b.data.note(list.id)!!.tasks[2].checked)
        }
        compose.onNodeWithContentDescription("To‘landi").performClick()
        compose.runOnIdle {
            assertEquals(b.data.entries.single().id, b.page.seed?.id)
        }
    }

    @Test
    fun channelsUseBrandAndPrivateContent() {
        loaded()
        val nm = app.getSystemService(android.app.NotificationManager::class.java)
        val note = Note(title = "Private title", locked = true, reminder = now() - 10_000)
        val book = Ledger(ready = true, notes = listOf(note))
        val t = Words(app, "en")
        val key = notificationChannel(app, t, "silent")
        assertNull(nm.getNotificationChannel(key).sound)
        val channel = notificationChannel(app, t, "dawn")
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH,
            nm.getNotificationChannel(channel).importance)
        compose.runOnIdle { b.commit(book) }
        compose.waitUntil(20_000) { app.inbox.rows.value.any { it.item.id == note.id } }
        app.refreshAlerts()
        val event = app.inbox.rows.value.single()
        assertFalse(event.read)
        assertFalse(event.item.title(book, t).contains(note.title))
        val posted = nm.activeNotifications.single { it.tag == event.item.key }.notification
        assertEquals(blue.toArgb(), posted.color)
        assertEquals(R.drawable.ic_notification, posted.smallIcon.resId)
        assertNotNull(posted.getLargeIcon())
        assertNotNull(posted.publicVersion)
        assertFalse(posted.extras.getString(android.app.Notification.EXTRA_TITLE) == note.title)
        app.inbox.markRead(event.item.key)
        app.refreshAlerts()
        assertTrue(nm.activeNotifications.none { it.tag == event.item.key })
    }

    @Test
    fun reminderSettingsShowPermissionAndEffectiveTime() {
        loaded()
        val manager = app.getSystemService(android.app.NotificationManager::class.java)
        org.robolectric.Shadows.shadowOf(manager).setNotificationsEnabled(true)
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val tomorrow = LocalDate.now().plusDays(1)
        val prefs = Prefs(language = "uz", base = "UZS", quiet = true, start = 22, end = 8)
        val data = Ledger(ready = true, prefs = prefs,
            notes = listOf(Note(title = "Yo‘l", reminder = tomorrow.atTime(5, 0).millis())))
        compose.runOnIdle {
            b.commit(data)
            b.go("settings")
        }
        compose.onNodeWithText("Aniq vaqtga ruxsat berish").performClick()
        compose.onNodeWithText("Aniq vaqtga ruxsat berish").assertExists()
        compose.onNodeWithText(", 08:00", substring = true).assertExists()
        shot("timing-uz")
        compose.runOnIdle { b.root() }
        compose.waitForIdle()
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        compose.runOnIdle { b.go("notifications") }
        compose.onNodeWithText("Aniq vaqtdagi eslatmalar yoqilgan").assertExists()
        shot("timing-enabled-uz")
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-hdpi")
    fun longChecklistCanBeReadAndEditedAtLargeFontSize() {
        loaded()
        val note = Note(title = "Ремонт", tasks = List(1_000) { Item(text = "Пункт $it") })
        compose.runOnIdle {
            b.commit(Ledger(ready = true, notes = listOf(note),
                prefs = Prefs(language = "ru", theme = "dark", mode = "notebook", scale = 1.3f)))
            b.go("read", note.id)
        }
        compose.onNodeWithText("Пункт 999").assertDoesNotExist()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(1001)
        compose.onNodeWithText("Пункт 999").performClick()
        compose.runOnIdle { assertTrue(b.data.notes.single().tasks.last().checked) }
        compose.onNodeWithContentDescription("Изменить").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(1000)
        compose.onNodeWithText("Пункт 999").performTextReplacement("Последний пункт")
        compose.onNodeWithContentDescription("Сохранить").performClick()
        compose.runOnIdle {
            val tasks = b.data.notes.single().tasks
            assertEquals(1_000, tasks.size)
            assertEquals("Последний пункт", tasks.last().text)
            assertTrue(tasks.last().checked)
            assertEquals(note.tasks.first(), tasks.first())
        }
    }

    @Test
    fun shortCardsDoNotWaitForTheirTallNeighbor() {
        loaded()
        val at = now()
        val sample = listOf(
            Note(title = "Планы на неделю", pinned = true,
                body = "Главное — завершить важные задачи и оставить время для отдыха.",
                folder = "Личное", tags = "планы, неделя", reminder = at + 3_600_000,
                tasks = listOf(Item(text = "Подвести итоги месяца", checked = true),
                    Item(text = "Подготовить презентацию"), Item(text = "Запланировать январь"))),
            Note(title = "Идеи для нового проекта", pinned = true, cover = 1,
                body = "Минималистичный интерфейс, понятная навигация и полезные функции.",
                tasks = listOf(Item(text = "Собрать референсы", checked = true),
                    Item(text = "Сделать прототип"))),
            Note(title = "Идея"),
            Note(title = "Книги на январь", cover = 5, body = "Выделить время на чтение."),
            Note(title = "Покупки к Новому году", cover = 2,
                tasks = listOf(Item(text = "Мандарины"), Item(text = "Подарки"))),
        ).mapIndexed { index, note -> note.copy(updated = at - index, currency = "RUB") }
        compose.runOnIdle {
            b.commit(Ledger(ready = true, notes = sample,
                prefs = Prefs(language = "ru", theme = "dark", base = "RUB")))
            b.root("notes")
        }
        shot("notes-staggered")
        compose.onNodeWithText("1/3").assertExists()
        fun bounds(title: String) = compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        val tall = bounds(sample[1].title)
        val short = bounds(sample[2].title)
        val next = bounds(sample[3].title)
        assertTrue("The short lane must not wait for the other card", next.top < tall.bottom)
        assertTrue("Cards must not overlap", next.top >= short.bottom)
        assertEquals(short.left, next.left, 1f)
        compose.onNodeWithText(sample[3].title).performClick()
        compose.runOnIdle {
            assertEquals(sample[3].id, b.page.ref)
            b.back()
            b.go("read", sample[0].id)
        }
        shot("note-dark-ru")
        compose.onNodeWithText("1 / 3").assertExists()
        compose.onNodeWithText("Запланировать январь").performClick()
        compose.onNodeWithText("2 / 3").assertExists()
        compose.runOnIdle {
            assertTrue(b.data.note(sample[0].id)!!.tasks.last().checked)
            assertTrue(b.data.entries.isEmpty())
        }
    }
}
