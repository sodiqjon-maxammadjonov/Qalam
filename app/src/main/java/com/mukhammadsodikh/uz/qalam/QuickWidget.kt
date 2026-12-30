package com.mukhammadsodikh.uz.qalam

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.domain.model.SYSTEM_LANGUAGE
import com.mukhammadsodikh.uz.qalam.platform.notifications.shortcut

class QuickWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val v = RemoteViews(c.packageName, R.layout.widget)
        val t = Words(c, SYSTEM_LANGUAGE)
        val descriptions = listOf(AppConfig.name(c), t("note"), t("expense"), t("quick"))
        listOf(R.id.action0, R.id.action1, R.id.action2, R.id.action3).forEachIndexed { index, id ->
            v.setOnClickPendingIntent(
                id,
                shortcut(c, listOf("today", "write", "entry", "quick")[index], index),
            )
            v.setContentDescription(id, descriptions[index])
        }
        manager.updateAppWidget(ids, v)
    }
}
