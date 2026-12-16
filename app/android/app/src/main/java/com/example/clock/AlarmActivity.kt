
package com.example.clock

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

class AlarmActivity : AppCompatActivity() {

    private var selectedHour = 8
    private var selectedMinute = 0

    private lateinit var timeText: TextView
    private lateinit var statusText: TextView
    private lateinit var ringtoneText: TextView
    private lateinit var labelInput: EditText

    private val prefs by lazy {
        getSharedPreferences("alarm_settings", Context.MODE_PRIVATE)
    }

    private val ringtonePicker =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) {
                    result.data?.getParcelableExtra(
                        RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                        Uri::class.java
                    )
                } else {
                    @Suppress("DEPRECATION")
                    result.data?.getParcelableExtra(
                        RingtoneManager.EXTRA_RINGTONE_PICKED_URI
                    )
                }

                if (uri != null) {
                    prefs.edit()
                        .putString("ringtone_uri", uri.toString())
                        .apply()

                    updateRingtoneText()

                    Toast.makeText(
                        this,
                        "Мелодия сохранена",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    private val notificationPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (!granted) {
                Toast.makeText(
                    this,
                    "Разрешение на уведомления не предоставлено",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        selectedHour = prefs.getInt("hour", 8)
        selectedMinute = prefs.getInt("minute", 0)

        createInterface()
        updateStatus()
        updateRingtoneText()
        requestNotificationPermission()
    }

    private fun createInterface() {

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Будильник"
            textSize = 28f
        }

        timeText = TextView(this).apply {
            textSize = 36f
            setPadding(0, 40, 0, 20)
        }

        statusText = TextView(this).apply {
            textSize = 16f
            setPadding(0, 10, 0, 20)
        }

        ringtoneText = TextView(this).apply {
            textSize = 16f
            setPadding(0, 10, 0, 10)
        }

        labelInput = EditText(this).apply {
            hint = "Название будильника (например, Work)"
            setSingleLine(true)
            setText(prefs.getString("alarm_label", ""))
        }

        val vibrationSwitch = Switch(this).apply {
            text = "Вибрация будильника"
            isChecked = prefs.getBoolean("vibration_enabled", true)

            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit()
                    .putBoolean("vibration_enabled", isChecked)
                    .apply()

                val message = if (isChecked) {
                    "Вибрация включена"
                } else {
                    "Вибрация выключена"
                }

                Toast.makeText(
                    this@AlarmActivity,
                    message,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val chooseButton = Button(this).apply {
            text = "Выбрать время"
            setOnClickListener {
                showTimePicker()
            }
        }

        val ringtoneButton = Button(this).apply {
            text = "Выбрать мелодию"
            setOnClickListener {
                chooseRingtone()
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
        layout.addView(timeText)
        layout.addView(statusText)
        layout.addView(ringtoneText)
        layout.addView(labelInput)
        layout.addView(vibrationSwitch)
        layout.addView(chooseButton)
        layout.addView(ringtoneButton)
        layout.addView(setButton)
        layout.addView(cancelButton)

        setContentView(layout)

        updateTimeText()
    }

    private fun showTimePicker() {

        TimePickerDialog(
            this,
            { _, hour, minute ->

                selectedHour = hour
                selectedMinute = minute

                updateTimeText()
            },
            selectedHour,
            selectedMinute,
            true
        ).show()
    }

    private fun chooseRingtone() {

        val currentUri = prefs.getString("ringtone_uri", null)

        val intent = Intent(
            RingtoneManager.ACTION_RINGTONE_PICKER
        ).apply {

            putExtra(
                RingtoneManager.EXTRA_RINGTONE_TYPE,
                RingtoneManager.TYPE_ALARM
            )

            putExtra(
                RingtoneManager.EXTRA_RINGTONE_TITLE,
                "Выбери мелодию будильника"
            )

            putExtra(
                RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,
                true
            )

            putExtra(
                RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,
                false
            )

            putExtra(
                RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                currentUri?.let { Uri.parse(it) }
            )
        }

        ringtonePicker.launch(intent)
    }

    private fun updateRingtoneText() {

        val uri = prefs.getString("ringtone_uri", null)

        ringtoneText.text = if (uri == null) {
            "Мелодия: стандартная"
        } else {
            val ringtone = RingtoneManager.getRingtone(
                this,
                Uri.parse(uri)
            )

            "Мелодия: ${ringtone?.getTitle(this) ?: "Выбрана"}"
        }
    }

    private fun updateTimeText() {

        timeText.text = String.format(
            Locale.getDefault(),
            "%02d:%02d",
            selectedHour,
            selectedMinute
        )
    }

    private fun updateStatus() {

        val enabled = prefs.getBoolean("enabled", false)

        statusText.text = if (enabled) {
            "Будильник сохранён: ${
                String.format(
                    Locale.getDefault(),
                    "%02d:%02d",
                    prefs.getInt("hour", 8),
                    prefs.getInt("minute", 0)
                )
            }"
        } else {
            "Будильник не установлен"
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

        prefs.edit()
            .putInt("hour", selectedHour)
            .putInt("minute", selectedMinute)
            .putString("alarm_label", labelInput.text.toString().trim())
            .putBoolean("enabled", true)
            .apply()

        scheduleAlarm(calendar.timeInMillis)

        Toast.makeText(
            this,
            "Будильник установлен",
            Toast.LENGTH_SHORT
        ).show()

        updateStatus()
    }

    private fun scheduleAlarm(timeInMillis: Long) {

        val alarmManager =
            getSystemService(ALARM_SERVICE) as AlarmManager

        val intent = Intent(
            this,
            AlarmReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            200,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            timeInMillis,
            pendingIntent
        )
    }

    private fun cancelAlarm() {

        val alarmManager =
            getSystemService(ALARM_SERVICE) as AlarmManager

        val intent = Intent(
            this,
            AlarmReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            200,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()

        prefs.edit()
            .putBoolean("enabled", false)
            .apply()

        Toast.makeText(
            this,
            "Будильник отменён",
            Toast.LENGTH_SHORT
        ).show()

        updateStatus()
    }

    private fun requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }
}
