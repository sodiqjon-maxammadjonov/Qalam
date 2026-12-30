package com.mukhammadsodikh.uz.qalam

import android.app.Application
import android.util.Log
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.data.rates.FrankfurterRepository
import com.mukhammadsodikh.uz.qalam.data.repository.LocalLedgerRepository
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.repository.ExchangeRateRepository
import com.mukhammadsodikh.uz.qalam.domain.repository.LedgerRepository
import com.mukhammadsodikh.uz.qalam.platform.notifications.Inbox
import com.mukhammadsodikh.uz.qalam.platform.notifications.schedule
import com.mukhammadsodikh.uz.qalam.storage.Store
import kotlinx.coroutines.*

class SumoriApp : Application() {
    var launched = false
    internal val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Construct both disk-backed services on first use by the IO dispatcher.
    internal val inboxProvider = lazy { Inbox(this) }
    internal val inbox by inboxProvider
    private val storeProvider = lazy { Store(this) }
    private val store by storeProvider

    internal val repository: LedgerRepository by lazy {
        LocalLedgerRepository(storeProvider, io, ::scheduleSafely)
    }
    internal val exchangeRates: ExchangeRateRepository = FrankfurterRepository()

    fun refreshAlerts() {
        runCatching { synchronized(store) { scheduleSafely(store.forReminders()) } }
            .onFailure { Log.w(AppConfig.name(this), "Cannot refresh reminders", it) }
    }

    private fun scheduleSafely(data: Ledger) {
        try {
            schedule(this, data)
        } catch (e: RuntimeException) {
            Log.w(AppConfig.name(this), "Unable to schedule reminders", e)
        }
    }
}
