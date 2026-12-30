package com.mukhammadsodikh.uz.qalam.presentation.navigation

import android.content.res.Configuration
import com.mukhammadsodikh.uz.qalam.R
import com.mukhammadsodikh.uz.qalam.SumoriApp
import com.mukhammadsodikh.uz.qalam.core.design.coverArt
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import kotlinx.coroutines.*

internal suspend fun SumoriApp.prepareStartup(ledger: Ledger) = withContext(Dispatchers.IO) {
    // Decode saved deliveries off the main thread before the first notification bell.
    @Suppress("RETURN_VALUE_NOT_USED")
    inboxProvider.value
    val dark = when (ledger.prefs.theme) {
        "dark" -> true
        "light" -> false
        else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    }
    coverArt(this@prepareStartup, if (dark && ledger.ready) R.drawable.journal else R.drawable.day)
    io.launch {
        refreshAlerts()
        coverArt(this@prepareStartup, R.drawable.journal)
        coverArt(this@prepareStartup, R.drawable.day)
        coverArt(this@prepareStartup, R.drawable.paper)
    }
    Unit
}
