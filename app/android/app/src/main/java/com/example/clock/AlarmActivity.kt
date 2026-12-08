
package com.example.clock

import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class AlarmActivity : Activity() {

    private var selectedHour = 7
    private var selectedMinute = 0

    private lateinit var alarmText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createNotificationChannel()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }

        alarmText = TextView(this).apply {
            text = "Будильник не установлен"
            textSize = 24f
            setPadding(0, 20, 0, 40)
        }

        val chooseButton = Button(this).apply {
            text = "Выбрать время"
            setOnClickListener {
                TimePickerDialog(
                    this@AlarmActivity,
                    { _, hour, minute ->
                        selectedHour = hour
                        selectedMinute = minute

                        alarmText.text = String.format(
                            "Будильник: %02d:%02d",
                            hour,
                            minute
                        )
                    },
                    selectedHour,
                    selectedMinute,
                    true
                ).show()
            }
        }

        val setButton = Button(this).apply {
            text = "Установить будильник"
            setOnClickListener {
                setAlarm()
            }
        }

        val cancelButton = Button(this).apply {
            text = "Отменить будильник"
            setOnClickListener {
                cancelAlarm()
            }
        }

        layout.addView(alarmText)
        layout.addView(chooseButton)
        layout.addView(setButton)
        layout.addView(cancelButton)

        setContentView(layout)
    }

    private fun setAlarm() {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(this, AlarmReceiver::class.java)

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager =
            getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )

        Toast.makeText(
            this,
            "Будильник установлен",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun cancelAlarm() {
        val intent = Intent(this, AlarmReceiver::class.java)

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager =
            getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.cancel(pendingIntent)

        alarmText.text = "Будильник отменён"

        Toast.makeText(
            this,
            "Будильник отменён",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "clock_alarm",
                "Будильник",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Уведомления будильника"
            }

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }
}
