package com.mukhammadsodikh.uz.qalam

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val token = goAsync()
        val app = c.applicationContext as SumoriApp
        app.io.launch {
            try {
                app.refreshAlerts()
            } finally {
                token.finish()
            }
        }
    }
}
