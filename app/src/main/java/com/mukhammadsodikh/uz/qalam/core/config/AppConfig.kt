package com.mukhammadsodikh.uz.qalam.core.config

import com.mukhammadsodikh.uz.qalam.BuildConfig

/** Shared app metadata. Gradle supplies the build-specific values from config/app.properties. */
internal object AppConfig {
    const val COPYRIGHT = "© 2026 sodiqjon-maxammadjonov"

    val name: String = BuildConfig.APP_NAME
    val versionName: String = BuildConfig.VERSION_NAME
    val versionCode: Int = BuildConfig.VERSION_CODE
    val telegramUrl: String = BuildConfig.TELEGRAM_URL
}
