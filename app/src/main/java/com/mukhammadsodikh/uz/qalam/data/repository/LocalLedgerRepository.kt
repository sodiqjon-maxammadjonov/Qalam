package com.mukhammadsodikh.uz.qalam.data.repository

import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.repository.LedgerRepository
import com.mukhammadsodikh.uz.qalam.storage.Store
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * One writer for the application lifetime. A recreated screen must see any edit still
 * waiting for its Room transaction. The store also serializes alarm reads with writes.
 */
internal class LocalLedgerRepository(
    storeProvider: Lazy<Store>,
    scope: CoroutineScope,
    private val onRemindersChanged: (Ledger) -> Unit,
) : LedgerRepository {
    private val store by storeProvider
    private val pending = AtomicReference<Ledger?>()
    private val writes = Channel<Ledger>(Channel.CONFLATED)
    private val failed = MutableStateFlow(false)
    override val writeError = failed.asStateFlow()

    override suspend fun load(): Ledger = withContext(Dispatchers.IO) {
        synchronized(store) { pending.get() ?: store.load() }
    }

    override fun save(value: Ledger) {
        pending.set(value)
        writes.trySend(value)
    }

    override fun dismissWriteError() {
        failed.value = false
    }

    init {
        scope.launch(Dispatchers.IO) {
            for (data in writes) {
                try {
                    synchronized(store) {
                        val changed = store.save(data)
                        pending.compareAndSet(data, null)
                        if (changed) onRemindersChanged(data)
                    }
                    failed.value = false
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failed.value = true
                }
            }
        }
    }
}
