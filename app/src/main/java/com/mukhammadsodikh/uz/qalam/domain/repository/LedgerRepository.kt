package com.mukhammadsodikh.uz.qalam.domain.repository

import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import kotlinx.coroutines.flow.StateFlow

/** The editor publishes immutable snapshots. The implementation owns durable writes. */
internal interface LedgerRepository {
    suspend fun load(): Ledger
    fun save(value: Ledger)
    val writeError: StateFlow<Boolean>
    fun dismissWriteError()
}
