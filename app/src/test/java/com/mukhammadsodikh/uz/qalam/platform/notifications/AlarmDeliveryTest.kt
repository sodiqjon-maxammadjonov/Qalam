package com.mukhammadsodikh.uz.qalam.platform.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.SumoriApp
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.design.darkNoteColors
import com.mukhammadsodikh.uz.qalam.core.design.noteColors
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.domain.model.Item
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.now
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SumoriApp::class)
class AlarmDeliveryTest {
    @Test
    fun deletionSurvivesRefreshAndAllowsNextReminder() {
        val app = RuntimeEnvironment.getApplication() as SumoriApp
        val at = now()
        val note = Note(reminder = at - 1000)
        val data = Ledger(notes = listOf(note))
        schedule(app, data)
        app.inbox.delete(setOf(app.inbox.rows.value.single().item.key))
        schedule(app, data)
        assertTrue(Inbox(app).rows.value.isEmpty())
        assertTrue(app.getSystemService(NotificationManager::class.java).activeNotifications.isEmpty())
        val next = data.copy(notes = listOf(note.copy(reminder = at)))
        schedule(app, next)
        assertEquals(at, app.inbox.rows.value.single().item.time)
    }

    @Test
    fun launcherKeepsItsDayBackgroundAndCardsHaveDistinctNightColors() {
        val app = RuntimeEnvironment.getApplication() as SumoriApp
        val values = java.util.Properties().apply {
            java.io.File("../config/app.properties").reader().use { load(it) }
        }
        assertEquals(values.getProperty("name"), AppConfig.name(app))
        assertEquals(values.getProperty("versionName"), AppConfig.versionName(app))
        assertEquals(values.getProperty("telegramUrl"), AppConfig.telegramUrl(app))
        assertTrue(AppConfig.versionCode(app) > 0)
        for (mode in listOf(16, 32)) {
            val config = android.content.res.Configuration(app.resources.configuration)
            config.uiMode = mode
            val context = app.createConfigurationContext(config)
            val icon = context.getDrawable(R.mipmap.ic_launcher) as android.graphics.drawable.AdaptiveIconDrawable
            assertEquals(0xFFFFF2D6.toInt(), (icon.background as android.graphics.drawable.ColorDrawable).color)
            assertEquals(AppConfig.name(app), context.getString(R.string.app_name))
            assertTrue(Words(context, "uz")("widgetHint").contains(AppConfig.name(app)))
        }
        assertEquals(noteColors.size, darkNoteColors.distinct().size)
    }

    @Test
    fun exactAccessReplacesTheFallbackAndDisablingCancelsIt() {
        val app = RuntimeEnvironment.getApplication() as SumoriApp
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        val first = now() + 3_600_000L
        val second = first + 3_600_000L
        val data = Ledger(notes = listOf(Note(reminder = second), Note(reminder = first)))
        fun scheduled() = alarms.scheduledAlarms.filter { it.triggerAtMs in setOf(first, second) }

        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        schedule(app, data)
        val fallback = scheduled().single()
        assertTrue(fallback.isAllowWhileIdle)
        assertEquals(first, fallback.triggerAtMs)
        assertNotEquals(0L, fallback.windowLengthMs)

        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        schedule(app, data)
        assertEquals(0L, scheduled().single().windowLengthMs)
        schedule(app, data.copy(notes = data.notes.take(1)))
        assertEquals(second, scheduled().single().triggerAtMs)
        schedule(app, data.copy(prefs = Prefs(notify = false)))
        assertTrue(scheduled().isEmpty())
    }

    @Test
    fun denialKeepsInboxAndRegrantDoesNotReplayReadItems() {
        val app = RuntimeEnvironment.getApplication() as SumoriApp
        val manager = app.getSystemService(NotificationManager::class.java)
        val at = now() - 3_000
        val data = Ledger(notes = listOf(Note(reminder = at), Note(reminder = at - 5_000)))
        shadowOf(manager).setNotificationsEnabled(false)
        schedule(app, data)
        val rows = app.inbox.rows.value
        assertEquals(2, rows.size)
        assertTrue(manager.activeNotifications.isEmpty())
        app.inbox.markRead(rows.last().item.key)
        shadowOf(manager).setNotificationsEnabled(true)
        schedule(app, data)
        assertEquals(rows.first().item.key, manager.activeNotifications.single().tag)
        schedule(app, data)
        assertEquals(1, manager.activeNotifications.size)
        schedule(app, data.copy(prefs = Prefs(secure = true)))
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun expandedChecklistOnlyListsOpenTasksAndRedactsThePublicVersion() {
        val app = RuntimeEnvironment.getApplication() as SumoriApp
        val manager = app.getSystemService(NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(true)
        val note = Note(
            title = "Xaridlar",
            reminder = now() - 3_000,
            tasks = listOf(Item(text = "Sut", checked = true), Item(text = "Non")),
        )
        schedule(app, Ledger(notes = listOf(note), prefs = Prefs(language = "uz")))
        val posted = manager.activeNotifications.single().notification
        val lines = posted.extras.getCharSequenceArray(android.app.Notification.EXTRA_TEXT_LINES)!!
        assertEquals("☐  Non", lines.single().toString())
        assertFalse(posted.publicVersion.extras.containsKey(android.app.Notification.EXTRA_TEXT_LINES))
        assertEquals(AppConfig.name(app), posted.publicVersion.extras.getString(android.app.Notification.EXTRA_TITLE))
    }
}
