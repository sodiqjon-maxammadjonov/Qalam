package com.mukhammadsodikh.uz.qalam.core.config

import android.content.Context
import com.mukhammadsodikh.uz.qalam.R

/** Android resources and the manifest share the same config/app.properties values. */
internal object AppConfig {
    const val COPYRIGHT = "© 2026 sodiqjon-maxammadjonov"

    fun name(context: Context): String = context.getString(R.string.app_name)
    fun versionName(context: Context): String = context.getString(R.string.app_version_name)
    fun versionCode(context: Context): Int = context.resources.getInteger(R.integer.app_version_code)
    fun telegramUrl(context: Context): String = context.getString(R.string.telegram_channel_url)
}
