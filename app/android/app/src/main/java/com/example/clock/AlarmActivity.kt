package com.example.clock

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.ScrollView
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
    private var exactAlarmButton: Button? = null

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

    override fun onResume() {
        super.onResume()
        updateExactAlarmButton()
    }

    private fun createInterface() {

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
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
            setPadding(0, dp(10), 0, dp(10))
        }

        labelInput = EditText(this).apply {
            hint = "Название будильника"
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            exactAlarmButton = Button(this).apply {
                text = "Разрешить точные будильники"
                setOnClickListener { openExactAlarmSettings() }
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
        exactAlarmButton?.let { layout.addView(it) }
        layout.addView(setButton)
        layout.addView(cancelButton)

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            addView(layout)
        }
        setContentView(scrollView)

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

            val savedLabel = prefs.getString("alarm_label", "")?.trim().orEmpty()
            val labelText = if (savedLabel.isBlank()) "" else " — $savedLabel"
            "Будильник сохранён: ${String.format(Locale.getDefault(), "%02d:%02d", prefs.getInt("hour", 8), prefs.getInt("minute", 0))}$labelText"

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

        AlarmScheduler.cancel(this, AlarmScheduler.SNOOZE_REQUEST_CODE)
        dismissAlarmNotification()
        val exactScheduled = AlarmScheduler.scheduleAt(this, calendar.timeInMillis)
        val message = if (exactScheduled) {
            "Будильник установлен"
        } else {
            "Будильник установлен. Без разрешения Android может сработать с задержкой."
        }

        Toast.makeText(
            this,
            message,
            if (exactScheduled) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
        ).show()

        updateStatus()
    }


    private fun cancelAlarm() {
        prefs.edit().putBoolean("enabled", false).apply()
        AlarmScheduler.cancel(this)
        AlarmScheduler.cancel(this, AlarmScheduler.SNOOZE_REQUEST_CODE)
        dismissAlarmNotification()

        Toast.makeText(
            this,
            "Будильник отменён",
            Toast.LENGTH_SHORT
        ).show()

        updateStatus()
    }

    private fun dismissAlarmNotification() {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(100)
    }

    private fun updateExactAlarmButton() {
        val button = exactAlarmButton ?: return
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        val exactAccessGranted = alarmManager.canScheduleExactAlarms()
        button.text = if (exactAccessGranted) {
            "Точные будильники разрешены"
        } else {
            "Разрешить точные будильники"
        }

        if (prefs.getBoolean("enabled", false)) {
            // Recreate the saved alarm after returning from Settings. If exact access
            // is unavailable, AlarmScheduler automatically uses the inexact fallback.
            AlarmScheduler.scheduleNextDaily(
                this,
                prefs.getInt("hour", 8),
                prefs.getInt("minute", 0)
            )
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        if (alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Точные будильники уже разрешены", Toast.LENGTH_SHORT).show()
            return
        }

        val requestIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:$packageName")
        }
        try {
            startActivity(requestIntent)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            })
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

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
