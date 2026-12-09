package com.banyatimer.app

import android.app.Activity
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private class SessionStore(activity: Activity) : SQLiteOpenHelper(activity, "banyatimer.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE sessions(id INTEGER PRIMARY KEY AUTOINCREMENT, started_at INTEGER NOT NULL, heat_minutes INTEGER NOT NULL, rest_minutes INTEGER NOT NULL, rounds INTEGER NOT NULL, completed_rounds INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun save(started: Long, heat: Int, rest: Int, rounds: Int, completed: Int) {
        writableDatabase.execSQL("INSERT INTO sessions(started_at,heat_minutes,rest_minutes,rounds,completed_rounds) VALUES(?,?,?,?,?)", arrayOf(started, heat, rest, rounds, completed))
    }
    fun recent(): List<String> {
        val rows = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT started_at,heat_minutes,rest_minutes,rounds,completed_rounds FROM sessions ORDER BY started_at DESC LIMIT 20", null).use { c ->
            while (c.moveToNext()) {
                val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(c.getLong(0)))
                rows += "$date · ${c.getInt(4)}/${c.getInt(3)} rounds · ${c.getInt(1)}+ ${c.getInt(2)} min"
            }
        }
        return rows
    }
}

class MainActivity : Activity() {
    private val ru get() = Locale.getDefault().language == "ru"
    private fun tr(en: String, russian: String) = if (ru) russian else en
    private lateinit var timerLabel: TextView
    private lateinit var phaseLabel: TextView
    private lateinit var statusLabel: TextView
    private lateinit var historyLabel: TextView
    private lateinit var store: SessionStore
    private var timer: CountDownTimer? = null
    private var running = false
    private var inHeat = true
    private var round = 1
    private var startedAt = 0L
    private var remainingMs = 0L
    private var heatMinutes = 10
    private var restMinutes = 5
    private var rounds = 3
    private lateinit var heatInput: EditText
    private lateinit var restInput: EditText
    private lateinit var roundsInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SessionStore(this)
        val prefs = getSharedPreferences("banyatimer_settings", MODE_PRIVATE)
        heatMinutes = prefs.getInt("heat_minutes", 10).coerceIn(1, 60)
        restMinutes = prefs.getInt("rest_minutes", 5).coerceIn(1, 60)
        rounds = prefs.getInt("rounds", 3).coerceIn(1, 12)
        buildScreen()
        updateTimer(heatMinutes * 60_000L)
        refreshHistory()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            setBackgroundColor(0xFFFFF8F0.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        content.addView(TextView(this).apply { text = tr("BanyaTimer", "БаняТаймер"); textSize = 30f; setTextColor(0xFF5D3024.toInt()); gravity = Gravity.CENTER; setPadding(0, 8, 0, 4) })
        content.addView(TextView(this).apply { text = tr("A calmer, safer session rhythm", "Спокойный ритм банного сеанса"); textSize = 15f; gravity = Gravity.CENTER; setTextColor(0xFF755B50.toInt()) })
        phaseLabel = TextView(this).apply { textSize = 20f; gravity = Gravity.CENTER; setPadding(0, 26, 0, 4); setTextColor(0xFF8A432D.toInt()) }
        content.addView(phaseLabel)
        timerLabel = TextView(this).apply { textSize = 54f; gravity = Gravity.CENTER; setPadding(0, 4, 0, 18); setTextColor(0xFF38251F.toInt()) }
        content.addView(timerLabel)
        statusLabel = TextView(this).apply { textSize = 16f; gravity = Gravity.CENTER; setPadding(0, 0, 0, 14); setTextColor(0xFF755B50.toInt()) }
        content.addView(statusLabel)

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        controls.addView(actionButton(tr("Start", "Старт")) { startTimer() })
        controls.addView(actionButton(tr("Pause", "Пауза")) { pauseTimer() })
        controls.addView(actionButton(tr("Reset", "Сброс")) { resetTimer() })
        content.addView(controls)

        content.addView(sectionTitle(tr("Session setup", "Настройки сеанса")))
        heatInput = numberInput(tr("Heat minutes", "Минуты в парной"), heatMinutes.toString())
        restInput = numberInput(tr("Rest minutes", "Минуты отдыха"), restMinutes.toString())
        roundsInput = numberInput(tr("Rounds", "Заходы"), rounds.toString())
        content.addView(heatInput)
        content.addView(restInput)
        content.addView(roundsInput)
        content.addView(actionButton(tr("Apply settings", "Применить настройки")) { applySettings() })
        content.addView(sectionTitle(tr("Hydration", "Вода и восстановление")))
        content.addView(TextView(this).apply {
            text = tr("Use each rest interval to cool down and drink water. Avoid alcohol; leave the steam room if you feel unwell.", "Во время отдыха охладитесь и выпейте воды. Избегайте алкоголя; выйдите из парной, если почувствуете недомогание.")
            textSize = 15f
            setTextColor(0xFF604A41.toInt())
            setPadding(4, 4, 4, 12)
        })
        content.addView(sectionTitle(tr("Recent sessions", "Последние сеансы")))
        historyLabel = TextView(this).apply { textSize = 14f; setTextColor(0xFF604A41.toInt()); setPadding(4, 4, 4, 20) }
        content.addView(historyLabel)
    }

    private fun sectionTitle(text: String) = TextView(this).apply { this.text = text; textSize = 19f; setTextColor(0xFF5D3024.toInt()); setPadding(0, 22, 0, 8) }
    private fun numberInput(label: String, value: String) = EditText(this).apply {
        hint = label
        setText(value)
        inputType = android.text.InputType.TYPE_CLASS_NUMBER
        textSize = 16f
        setSingleLine(true)
        contentDescription = label
    }
    private fun actionButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = 13f
        setOnClickListener { action() }
    }

    private fun applySettings() {
        val h = heatInput.text.toString().toIntOrNull()
        val r = restInput.text.toString().toIntOrNull()
        val n = roundsInput.text.toString().toIntOrNull()
        if (h == null || h !in 1..60 || r == null || r !in 1..60 || n == null || n !in 1..12) {
            statusLabel.text = tr("Use 1–60 minutes and 1–12 rounds.", "Укажите 1–60 минут и 1–12 заходов.")
            return
        }
        pauseTimer()
        heatMinutes = h
        restMinutes = r
        rounds = n
        getSharedPreferences("banyatimer_settings", MODE_PRIVATE).edit()
            .putInt("heat_minutes", heatMinutes)
            .putInt("rest_minutes", restMinutes)
            .putInt("rounds", rounds)
            .apply()
        round = 1
        inHeat = true
        updateTimer(heatMinutes * 60_000L)
        statusLabel.text = tr("Settings applied.", "Настройки применены.")
    }

    private fun startTimer() {
        if (running) return
        if (remainingMs <= 0L) remainingMs = (if (inHeat) heatMinutes else restMinutes) * 60_000L
        if (startedAt == 0L) startedAt = System.currentTimeMillis()
        running = true
        timer = object : CountDownTimer(remainingMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                remainingMs = millisUntilFinished
                updateTimer(millisUntilFinished)
            }
            override fun onFinish() {
                running = false
                remainingMs = 0
                if (inHeat) {
                    inHeat = false
                    updateTimer(restMinutes * 60_000L)
                    statusLabel.text = tr("Rest time — hydrate and cool down.", "Время отдыха — выпейте воды и охладитесь.")
                    startTimer()
                } else if (round < rounds) {
                    round++
                    inHeat = true
                    updateTimer(heatMinutes * 60_000L)
                    statusLabel.text = tr("Next heat round is ready.", "Готов следующий заход.")
                    startTimer()
                } else {
                    store.save(startedAt, heatMinutes, restMinutes, rounds, rounds)
                    startedAt = 0L
                    round = 1
                    inHeat = true
                    updateTimer(heatMinutes * 60_000L)
                    statusLabel.text = tr("Session complete. Well done.", "Сеанс завершён. Отлично.")
                    refreshHistory()
                }
            }
        }.start()
        statusLabel.text = tr("Round $round of $rounds", "Заход $round из $rounds")
    }

    private fun pauseTimer() {
        timer?.cancel()
        timer = null
        running = false
    }
    private fun resetTimer() {
        pauseTimer()
        startedAt = 0L
        round = 1
        inHeat = true
        updateTimer(heatMinutes * 60_000L)
        statusLabel.text = tr("Timer reset.", "Таймер сброшен.")
    }
    private fun updateTimer(ms: Long) {
        remainingMs = ms
        phaseLabel.text = tr(if (inHeat) "HEAT · ROUND $round/$rounds" else "REST · ROUND $round/$rounds", if (inHeat) "ПАРНАЯ · ЗАХОД $round/$rounds" else "ОТДЫХ · ЗАХОД $round/$rounds")
        timerLabel.text = String.format(Locale.getDefault(), "%02d:%02d", ms / 60_000, (ms / 1000) % 60)
    }
    private fun refreshHistory() {
        val items = store.recent()
        historyLabel.text = if (items.isEmpty()) tr("Your completed sessions will appear here.", "Завершённые сеансы появятся здесь.") else items.joinToString("\n")
    }
    override fun onDestroy() {
        pauseTimer()
        store.close()
        super.onDestroy()
    }
}
