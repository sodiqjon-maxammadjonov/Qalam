package com.mukhammadsodikh.uz.qalam.data.backup

import android.content.Context
import android.net.Uri
import com.mukhammadsodikh.uz.qalam.data.migration.legacy
import com.mukhammadsodikh.uz.qalam.data.migration.mergeQalam
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger

/** Read a candidate snapshot on the IO dispatcher. Only the user's confirmation commits it. */
internal fun Context.importBackup(uri: Uri, format: String, password: String, initial: Ledger): Ledger =
    requireNotNull(contentResolver.openInputStream(uri)).use { input ->
        when (format) {
            "CSV" -> parseCsv(input.bounded(12 * 1024 * 1024).decodeToString(), initial)
            "Qalam" -> {
                val text = input.bounded(32 * 1024 * 1024).decodeToString()
                initial.mergeQalam(legacy(text, initial.prefs))
            }
            "SUMORI" -> restore(this, password, input)
            else -> error("Unsupported import format")
        }
    }
