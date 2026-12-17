package com.contoh.alarmbaterai

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("alarm", Context.MODE_PRIVATE)
        if (prefs.getBoolean("enabled", false)) BatteryService.start(context)
    }
}
