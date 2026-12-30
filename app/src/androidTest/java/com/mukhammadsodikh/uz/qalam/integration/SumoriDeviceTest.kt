package com.mukhammadsodikh.uz.qalam.integration

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.domain.reminders.sounds
import com.mukhammadsodikh.uz.qalam.platform.notifications.soundUri
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SumoriDeviceTest {
    @Test
    fun installedApplicationIncludesItsBrandTranslationsAndSounds() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.mukhammadsodikh.uz.qalam", app.packageName)
        assertNotNull(app.getDrawable(R.drawable.ic_notification))
        assertEquals("Kelganlar", Words(app, "uz")("inbox"))
        assertEquals("en", Words(app, "xx").language)
        for (tone in sounds.filterNot { it == "silent" }) {
            val uri = soundUri(app, tone)
            assertTrue(tone, app.contentResolver.openInputStream(uri)!!.use { it.read() >= 0 })
        }
    }
}
