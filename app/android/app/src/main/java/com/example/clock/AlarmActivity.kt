
package com.example.clock

import android.Manifest
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class AlarmActivity : AppCompatActivity() {

    private var selectedHour = 7
    private var selectedMinute = 0

    private lateinit var alarmText: TextView

    private val notificationPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                Toast.makeText(
                    this,
                    "Разрешение на уведомления получено",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Уведомления отключены. Разрешение можно выдать в настройках.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createNotificationChannel()
        requestNotificationPermission()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            setPadding(40, 60, 40, 40)
        }

        val title = TextView(this).apply {
            text = "БУДИЛЬНИК"
            textSize = 28f
            gravity = android.view.Gravity.CENTER
        }

        alarmText = TextView(this).apply {
            text = "Будильник не установлен"
            textSize = 22f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 40, 0, 40)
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
                            "Выбрано время: %02d:%02d",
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

        layout.addView(title)
        layout.addView(alarmText)
        layout.addView(chooseButton)
        layout.addView(setButton)
        layout.addView(cancelButton)

        setContentView(layout)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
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

        val pendingIntent = android.app.PendingIntent.getBroadcast(
            this,
            100,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                    android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager =
            getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )

        alarmText.text = String.format(
            "Будильник установлен на %02d:%02d",
            selectedHour,
            selectedMinute
        )

        Toast.makeText(
            this,
            "Будильник установлен",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun cancelAlarm() {
        val intent = Intent(this, AlarmReceiver::class.java)

        val pendingIntent = android.app.PendingIntent.getBroadcast(
            this,
            100,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                    android.app.PendingIntent.FLAG_IMMUTABLE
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
            val channel = android.app.NotificationChannel(
                "clock_alarm",
                "Будильник",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Уведомления приложения Clock"
            }

            val manager =
                getSystemService(
                    android.app.NotificationManager::class.java
                )

            manager.createNotificationChannel(channel)
        }
    }
}
