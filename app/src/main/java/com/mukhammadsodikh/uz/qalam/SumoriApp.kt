package com.mukhammadsodikh.uz.qalam

import android.app.Application
import androidx.compose.runtime.*
import com.mukhammadsodikh.uz.qalam.storage.Store
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel

class SumoriApp : Application() {
    var launched = false
    val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pending = AtomicReference<Ledger?>()
    private val writes = Channel<Ledger>(Channel.CONFLATED)
    internal val inbox by lazy { Inbox(this) }
    internal val store by lazy { Store(this) }
    var writeError by mutableStateOf(false)

    internal fun enqueue(value: Ledger) {
        pending.set(value)
        writes.trySend(value)
    }

    // An Activity can be recreated while the writer is still committing an edit.
    internal fun loadForUi(): Ledger = synchronized(store) { pending.get() ?: store.load() }

    fun refreshAlerts() {
        runCatching { synchronized(store) { scheduleSafely(store.forReminders()) } }
            .onFailure { android.util.Log.w(BuildConfig.APP_NAME, "Cannot refresh reminders", it) }
    }

    fun scheduleSafely(data: Ledger) {
        try {
            schedule(this, data)
        } catch (e: RuntimeException) {
            android.util.Log.w(BuildConfig.APP_NAME, "Unable to schedule reminders", e)
        }
    }

    override fun onCreate() {
        super.onCreate()
        io.launch {
            for (data in writes) {
                val ok =
                    runCatching {
                            synchronized(store) {
                                val remindersChanged = store.save(data)
                                pending.compareAndSet(data, null)
                                if (remindersChanged) scheduleSafely(data)
                            }
                        }
                        .isSuccess
                withContext(Dispatchers.Main) { writeError = !ok }
            }
        }
    }
}
