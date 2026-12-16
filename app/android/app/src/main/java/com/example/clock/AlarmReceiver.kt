
package com.example.clock

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {

        val prefs = context.getSharedPreferences(
            "alarm_settings",
            Context.MODE_PRIVATE
        )

        if (!prefs.getBoolean("enabled", false)) {
            return
        }

        showNotification(context, prefs)

        scheduleNextAlarm(context, prefs)
    }

    private fun showNotification(
        context: Context,
        prefs: android.content.SharedPreferences
    ) {

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val ringtoneString = prefs.getString(
            "ringtone_uri",
            null
        )

        val soundUri = ringtoneString?.let {
            Uri.parse(it)
        } ?: RingtoneManager.getDefaultUri(
            RingtoneManager.TYPE_ALARM
        )

        val vibrationEnabled = prefs.getBoolean(
            "vibration_enabled",
            true
        )

        val channelId =
            "clock_alarm_${soundUri.toString().hashCode()}_${if (vibrationEnabled) "vib" else "silent"}"

        val notificationManager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                channelId,
                "Будильник",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {

                description = "Уведомления будильника"

                setSound(
                    soundUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(
                            AudioAttributes.CONTENT_TYPE_SONIFICATION
                        )
                        .build()
                )

                enableVibration(vibrationEnabled)

                if (vibrationEnabled) {
                    vibrationPattern = longArrayOf(0, 500, 300, 500)
                }
            }

            notificationManager.createNotificationChannel(channel)
        }

        val openIntent = Intent(
            context,
            AlarmActivity::class.java
        )

        val contentIntent = PendingIntent.getActivity(
            context,
            201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(
            context,
            SnoozeReceiver::class.java
        )

        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            203,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val alarmLabel = prefs.getString("alarm_label", "")?.trim().orEmpty()
        val notificationTitle = alarmLabel.ifBlank { "Будильник Clock" }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
                .setSound(soundUri)
                .setDefaults(
                    if (vibrationEnabled) {
                        Notification.DEFAULT_VIBRATE
                    } else {
                        0
                    }
                )
        }

        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(notificationTitle)
            .setContentText("Наступило установленное время!")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .addAction(
                0,
                "Отложить на 5 минут",
                snoozePendingIntent
            )
            .build()

        notificationManager.notify(100, notification)
    }

    private fun scheduleNextAlarm(
        context: Context,
        prefs: android.content.SharedPreferences
    ) {

        val hour = prefs.getInt("hour", 8)
        val minute = prefs.getInt("minute", 0)

        val calendar = Calendar.getInstance().apply {

            add(Calendar.DAY_OF_YEAR, 1)

            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val alarmIntent = Intent(
            context,
            AlarmReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            200,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }
}
