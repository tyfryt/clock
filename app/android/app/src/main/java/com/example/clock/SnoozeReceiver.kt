package com.example.clock

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SnoozeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences("alarm_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) return

        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(100)

        val snoozeAt = System.currentTimeMillis() + 5 * 60 * 1000L
        AlarmScheduler.scheduleAt(
            context = context,
            triggerAtMillis = snoozeAt,
            requestCode = AlarmScheduler.SNOOZE_REQUEST_CODE
        )
    }
}
