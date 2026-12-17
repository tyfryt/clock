
package com.example.clock

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MainActivity : AppCompatActivity() {

    private lateinit var clockView: ClockView
    private lateinit var digitalTime: TextView
    private lateinit var dateText: TextView
    private lateinit var stopwatchText: TextView
    private lateinit var lapsContainer: LinearLayout
    private lateinit var root: LinearLayout
    private lateinit var startButton: Button
    private lateinit var themeButton: Button
    private lateinit var formatButton: Button
    private lateinit var title: TextView

    private var digitalMode = false
    private var themeIndex = 0
    private var use24HourFormat = true

    private val preferences by lazy {
        getSharedPreferences("clock_settings", MODE_PRIVATE)
    }

    private val themes = listOf(
        intArrayOf(Color.rgb(25, 30, 45), Color.WHITE, Color.CYAN),
        intArrayOf(Color.WHITE, Color.BLACK, Color.BLUE),
        intArrayOf(Color.rgb(15, 50, 80), Color.WHITE, Color.CYAN),
        intArrayOf(Color.rgb(25, 65, 45), Color.WHITE, Color.GREEN),
        intArrayOf(Color.rgb(100, 45, 35), Color.WHITE, Color.YELLOW)
    )

    private val themeNames = listOf(
        "Темная", "Светлая", "Океан", "Лес", "Закат"
    )

    private val handler = Handler(Looper.getMainLooper())

    private var stopwatchRunning = false
    private var stopwatchStart = 0L
    private var elapsedTime = 0L
    private var lapNumber = 0
    private var lastLapTime = 0L

    private val clockUpdater = object : Runnable {
        override fun run() {
            val now = Date()

            val timePattern = if (use24HourFormat) {
                "HH:mm:ss"
            } else {
                "hh:mm:ss a"
            }

            digitalTime.text =
                SimpleDateFormat(timePattern, Locale.getDefault()).format(now)

            dateText.text =
                SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(now)

            clockView.invalidate()
            handler.postDelayed(this, 1000)
        }
    }

    private val stopwatchUpdater = object : Runnable {
        override fun run() {
            if (stopwatchRunning) {
                val current = elapsedTime +
                        (System.currentTimeMillis() - stopwatchStart)

                stopwatchText.text = formatStopwatch(current)
                handler.postDelayed(this, 30)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Загружаем сохранённые настройки
        themeIndex = preferences.getInt("theme_index", 0)
        use24HourFormat = preferences.getBoolean("24_hour_format", true)

        if (themeIndex !in themes.indices) {
            themeIndex = 0
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 24)
            setBackgroundColor(themes[themeIndex][0])
        }

        title = TextView(this).apply {
            text = "CLOCK"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(themes[themeIndex][1])
            typeface = Typeface.DEFAULT_BOLD
        }

        dateText = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(themes[themeIndex][1])
        }

        clockView = ClockView(this).apply {
            setColors(
                themes[themeIndex][0],
                themes[themeIndex][1],
                themes[themeIndex][2]
            )
        }

        digitalTime = TextView(this).apply {
            textSize = 38f
            gravity = Gravity.CENTER
            setTextColor(themes[themeIndex][1])
            visibility = View.GONE
        }

        // Переключение аналоговых и цифровых часов
        val modeButton = Button(this).apply {
            text = "Переключить режим"

            setOnClickListener {
                digitalMode = !digitalMode

                clockView.visibility =
                    if (digitalMode) View.GONE else View.VISIBLE

                digitalTime.visibility =
                    if (digitalMode) View.VISIBLE else View.GONE
            }
        }

        // Переключение цветовых тем
        themeButton = Button(this).apply {
            setOnClickListener {
                themeIndex = (themeIndex + 1) % themes.size
                saveSettings()
                applyTheme()
            }
        }

        // Переключение формата времени
        formatButton = Button(this).apply {
            setOnClickListener {
                use24HourFormat = !use24HourFormat
                saveSettings()
                updateFormatButton()
                updateClockText()
            }
        }

        updateFormatButton()

        // Кнопка будильника
        val alarmButton = Button(this).apply {
            text = "Будильник"

            setOnClickListener {
                startActivity(
                    Intent(this@MainActivity, AlarmActivity::class.java)
                )
            }
        }

        // Секундомер
        val stopwatchTitle = TextView(this).apply {
            text = "Секундомер"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(themes[themeIndex][1])
        }

        stopwatchText = TextView(this).apply {
            text = "00:00.00"
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(themes[themeIndex][1])
        }

        startButton = Button(this).apply {
            text = "Старт"

            setOnClickListener {
                if (!stopwatchRunning) {
                    stopwatchStart = System.currentTimeMillis()
                    stopwatchRunning = true
                    handler.post(stopwatchUpdater)
                    text = "Пауза"
                } else {
                    elapsedTime +=
                        System.currentTimeMillis() - stopwatchStart

                    stopwatchRunning = false
                    handler.removeCallbacks(stopwatchUpdater)
                    text = "Продолжить"
                }
            }
        }

        // Запись круга
        val lapButton = Button(this).apply {
            text = "Круг"

            setOnClickListener {
                if (stopwatchRunning) {
                    lapNumber++

                    val currentTime = elapsedTime +
                            (System.currentTimeMillis() - stopwatchStart)
                    val lapTime = currentTime - lastLapTime
                    lastLapTime = currentTime

                    val lapText = TextView(this@MainActivity).apply {
                        text = "Круг $lapNumber — ${formatStopwatch(lapTime)} (всего: ${formatStopwatch(currentTime)})"
                        textSize = 18f
                        setTextColor(themes[themeIndex][1])
                        setPadding(8, 8, 8, 8)
                    }

                    lapsContainer.addView(lapText)
                }
            }
        }

        // Сброс секундомера
        val resetButton = Button(this).apply {
            text = "Сброс"

            setOnClickListener {
                stopwatchRunning = false
                handler.removeCallbacks(stopwatchUpdater)

                elapsedTime = 0L
                lapNumber = 0
                lastLapTime = 0L

                stopwatchText.text = "00:00.00"
                startButton.text = "Старт"

                lapsContainer.removeAllViews()
            }
        }

        lapsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Размещение элементов
        root.addView(title)
        root.addView(dateText)

        root.addView(
            clockView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                550
            )
        )

        root.addView(digitalTime)
        root.addView(modeButton)
        root.addView(themeButton)
        root.addView(formatButton)
        root.addView(alarmButton)
        root.addView(stopwatchTitle)
        root.addView(stopwatchText)
        root.addView(startButton)
        root.addView(lapButton)
        root.addView(resetButton)
        root.addView(lapsContainer)

        val scrollView = ScrollView(this)
        scrollView.addView(root)

        setContentView(scrollView)

        applyTheme()
        updateClockText()

        handler.post(clockUpdater)
    }

    // Сохранение настроек
    private fun saveSettings() {
        preferences.edit()
            .putInt("theme_index", themeIndex)
            .putBoolean("24_hour_format", use24HourFormat)
            .apply()
    }

    // Обновление подписи кнопки формата
    private fun updateFormatButton() {
        formatButton.text = if (use24HourFormat) {
            "Формат времени: 24 часа"
        } else {
            "Формат времени: 12 часов"
        }
    }

    // Обновление цифрового времени
    private fun updateClockText() {
        val pattern = if (use24HourFormat) {
            "HH:mm:ss"
        } else {
            "hh:mm:ss a"
        }

        digitalTime.text =
            SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
    }

    // Применение выбранной темы
    private fun applyTheme() {
        val theme = themes[themeIndex]

        root.setBackgroundColor(theme[0])
        title.setTextColor(theme[1])
        dateText.setTextColor(theme[1])
        digitalTime.setTextColor(theme[1])
        stopwatchText.setTextColor(theme[1])

        themeButton.text = "Цветовая тема: ${themeNames[themeIndex]}"

        clockView.setColors(theme[0], theme[1], theme[2])

        for (i in 0 until lapsContainer.childCount) {
            val child = lapsContainer.getChildAt(i)
            if (child is TextView) {
                child.setTextColor(theme[1])
            }
        }
    }

    // Формат секундомера
    private fun formatStopwatch(time: Long): String {
        val minutes = time / 60000
        val seconds = (time / 1000) % 60
        val hundredths = (time % 1000) / 10

        return String.format(
            Locale.getDefault(),
            "%02d:%02d.%02d",
            minutes,
            seconds,
            hundredths
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(clockUpdater)
        handler.removeCallbacks(stopwatchUpdater)
    }

    // Отрисовка аналоговых часов
    inner class ClockView(context: android.content.Context) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var backgroundColor = Color.rgb(25, 30, 45)
        private var textColor = Color.WHITE
        private var accentColor = Color.CYAN

        fun setColors(background: Int, text: Int, accent: Int) {
            backgroundColor = background
            textColor = text
            accentColor = accent
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val size = min(width, height).toFloat()
            val centerX = width / 2f
            val centerY = height / 2f
            val radius = size * 0.42f

            canvas.drawColor(backgroundColor)

            paint.color = textColor
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 5f

            canvas.drawCircle(centerX, centerY, radius, paint)

            // Деления циферблата
            for (i in 0 until 60) {
                val angle = Math.toRadians(i * 6.0 - 90)

                val outer = radius * 0.92f
                val inner = if (i % 5 == 0) {
                    radius * 0.82f
                } else {
                    radius * 0.88f
                }

                val x1 = centerX + cos(angle).toFloat() * inner
                val y1 = centerY + sin(angle).toFloat() * inner
                val x2 = centerX + cos(angle).toFloat() * outer
                val y2 = centerY + sin(angle).toFloat() * outer

                paint.strokeWidth = if (i % 5 == 0) 5f else 2f
                canvas.drawLine(x1, y1, x2, y2, paint)
            }

            // Цифры на циферблате
            paint.style = Paint.Style.FILL
            paint.textSize = radius * 0.13f
            paint.textAlign = Paint.Align.CENTER

            for (i in 1..12) {
                val angle = Math.toRadians(i * 30.0 - 90)

                val x = centerX + cos(angle).toFloat() * radius * 0.70f
                val y = centerY + sin(angle).toFloat() * radius * 0.70f

                canvas.drawText(
                    i.toString(),
                    x,
                    y + paint.textSize / 3,
                    paint
                )
            }

            val calendar = Calendar.getInstance()

            val hour = calendar.get(Calendar.HOUR)
            val minute = calendar.get(Calendar.MINUTE)
            val second = calendar.get(Calendar.SECOND)

            val secondAngle = Math.toRadians(second * 6.0 - 90)

            val minuteAngle = Math.toRadians(
                minute * 6.0 + second * 0.1 - 90
            )

            val hourAngle = Math.toRadians(
                hour * 30.0 + minute * 0.5 - 90
            )

            // Часовая стрелка
            drawHand(
                canvas, centerX, centerY,
                hourAngle, radius * 0.48f, 9f, textColor
            )

            // Минутная стрелка
            drawHand(
                canvas, centerX, centerY,
                minuteAngle, radius * 0.68f, 6f, textColor
            )

            // Секундная стрелка
            drawHand(
                canvas, centerX, centerY,
                secondAngle, radius * 0.78f, 3f, accentColor
            )

            paint.color = accentColor
            paint.style = Paint.Style.FILL
            canvas.drawCircle(centerX, centerY, 9f, paint)
        }

        private fun drawHand(
            canvas: Canvas,
            x: Float,
            y: Float,
            angle: Double,
            length: Float,
            thickness: Float,
            color: Int
        ) {
            paint.color = color
            paint.strokeWidth = thickness
            paint.strokeCap = Paint.Cap.ROUND

            val endX = x + cos(angle).toFloat() * length
            val endY = y + sin(angle).toFloat() * length

            canvas.drawLine(x, y, endX, endY, paint)
        }
    }
}
