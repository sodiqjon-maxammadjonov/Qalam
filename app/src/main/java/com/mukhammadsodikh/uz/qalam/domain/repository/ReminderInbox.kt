package com.mukhammadsodikh.uz.qalam.domain.repository

import com.mukhammadsodikh.uz.qalam.domain.reminders.Delivery
import kotlinx.coroutines.flow.StateFlow

internal interface ReminderInbox {
    val rows: StateFlow<List<Delivery>>
    fun markRead(key: String? = null)
    fun delete(keys: Set<String>): List<Delivery>
    fun restore(removed: List<Delivery>)
}
