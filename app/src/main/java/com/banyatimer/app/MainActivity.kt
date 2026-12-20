package com.banyatimer.app

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.os.Build
import android.widget.Switch
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import android.os.CountDownTimer
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Gravity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal class SessionStore(context: android.content.Context) : SQLiteOpenHelper(context.applicationContext, "banyatimer.db", null, SessionDatabaseMigrations.VERSION) {
    private val contextForStorage = context.applicationContext
    private val observationCipher = SecureLocalStorage(
        context.applicationContext.getSharedPreferences("banyatimer_secure", android.content.Context.MODE_PRIVATE),
        "banyatimer.observations.v1"
    )

    init { migratePlaintextObservations() }

    private fun migratePlaintextObservations() {
        val pending = mutableListOf<Pair<Long, String>>()
        readableDatabase.rawQuery("SELECT id,value_text FROM session_observations", null).use { cursor ->
            while (cursor.moveToNext()) {
                val value = cursor.getString(1)
                if (!observationCipher.isEncryptedValue(value)) pending += cursor.getLong(0) to value
            }
        }
        if (pending.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            pending.forEach { (id, value) ->
                val encrypted = observationCipher.encryptValue(value)
                val values = android.content.ContentValues().apply { put("value_text", encrypted) }
                check(db.update("session_observations", values, "id = ?", arrayOf(id.toString())) == 1) {
                    "A journal entry changed during secure migration; existing data was preserved."
                }
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    private fun observationValue(stored: String): String =
        if (observationCipher.isEncryptedValue(stored)) observationCipher.decryptValue(stored) else stored

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE sessions(id INTEGER PRIMARY KEY AUTOINCREMENT, started_at INTEGER NOT NULL, heat_minutes INTEGER NOT NULL, rest_minutes INTEGER NOT NULL, rounds INTEGER NOT NULL, completed_rounds INTEGER NOT NULL, completion_key TEXT)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_sessions_completion_key ON sessions(completion_key)")
        db.execSQL("CREATE TABLE IF NOT EXISTS session_observations (id INTEGER PRIMARY KEY AUTOINCREMENT, session_started_at INTEGER, recorded_at INTEGER NOT NULL, kind TEXT NOT NULL, value_text TEXT NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_observations_session_time ON session_observations(session_started_at, recorded_at DESC)")
        db.execSQL("CREATE TABLE IF NOT EXISTS session_round_events (id INTEGER PRIMARY KEY AUTOINCREMENT, event_key TEXT NOT NULL UNIQUE, session_started_at INTEGER NOT NULL, round_number INTEGER NOT NULL, phase TEXT NOT NULL, outcome TEXT NOT NULL, occurred_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_round_events_session_time ON session_round_events(session_started_at, occurred_at)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // SQLiteOpenHelper wraps this sequence in a transaction; migrations are additive.
        SessionDatabaseMigrations.statements(oldVersion, newVersion).forEach { statement -> db.execSQL(statement) }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Refuse destructive downgrade behaviour rather than silently deleting user history.
        throw IllegalStateException("Database downgrade from $oldVersion to $newVersion is not supported")
    }
    fun save(started: Long, heat: Int, rest: Int, rounds: Int, completed: Int, completionKey: String): Boolean {
        require(completionKey.isNotBlank()) { "A stable completion key is required" }
        val values = android.content.ContentValues().apply {
            put("started_at", started)
            put("heat_minutes", heat)
            put("rest_minutes", rest)
            put("rounds", rounds)
            put("completed_rounds", completed)
            put("completion_key", completionKey)
        }
        return writableDatabase.insertWithOnConflict(
            "sessions", null, values, SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }
    fun recordObservation(sessionStartedAt: Long?, kind: String, value: String, source: String) {
        require(kind.isNotBlank() && value.isNotBlank() && source.isNotBlank())
        val values = android.content.ContentValues().apply {
            if (sessionStartedAt != null && sessionStartedAt > 0L) put("session_started_at", sessionStartedAt) else putNull("session_started_at")
            put("recorded_at", System.currentTimeMillis())
            put("kind", kind)
            put("value_text", observationCipher.encryptValue(value))
            put("source", source)
        }
        writableDatabase.insertOrThrow("session_observations", null, values)
    }
    fun temperatureIntelligenceSummary(russian: Boolean = false): String {
        val samples = mutableListOf<TemperatureSample>()
        readableDatabase.rawQuery(
            "SELECT recorded_at,value_text FROM session_observations WHERE kind = 'temperature' ORDER BY recorded_at DESC LIMIT 100",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val text = observationValue(cursor.getString(1))
                val match = Regex("[-+]?(?:\\d+(?:[.,]\\d*)?|[.,]\\d+)").find(text) ?: continue
                val value = match.value.replace(',', '.').toFloatOrNull() ?: continue
                if (value.isFinite() && value in -30f..100f) samples += TemperatureSample(cursor.getLong(0), value)
            }
        }
        return TemperatureIntelligence.summarize(samples, russian)
    }

    fun latestTemperatureReading(): TemperatureReading? {
        readableDatabase.rawQuery(
            "SELECT recorded_at,value_text,source FROM session_observations WHERE kind = 'temperature' ORDER BY recorded_at DESC LIMIT 20",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val raw = observationValue(cursor.getString(1))
                val match = Regex("[-+]?(?:\\d+(?:[.,]\\d*)?|[.,]\\d+)").find(raw) ?: continue
                val value = match.value.replace(',', '.').toFloatOrNull() ?: continue
                if (value.isFinite() && value in -30f..100f) {
                    return TemperatureReading(cursor.getLong(0), value, cursor.getString(2))
                }
            }
        }
        return null
    }

    fun latestTemperatureCelsius(): Float? = latestTemperatureReading()?.celsius

    fun latestTemperatureReadingContext(russian: Boolean = false): String {
        val reading = latestTemperatureReading()
        val freshness = TemperatureReadingPolicy.freshness(reading, System.currentTimeMillis())
        val source = reading?.let { TemperatureReadingPolicy.sourceLabel(it.source, russian) }
            ?: TemperatureReadingPolicy.sourceLabel("", russian)
        return TemperatureReadingPolicy.freshnessLabel(freshness, russian) +
            (if (reading != null) " · " + source else "")
    }

    fun recentObservations(): List<String> {
        val rows = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT recorded_at,kind,value_text,source FROM session_observations ORDER BY recorded_at DESC LIMIT 12", null).use { c ->
            while (c.moveToNext()) {
                val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(c.getLong(0)))
                rows += date + " · " + c.getString(1) + ": " + observationValue(c.getString(2)) + " (" + c.getString(3) + ")"
            }
        }
        return rows
    }
    fun recent(filter: String = ""): List<String> {
        val rows = mutableListOf<String>()
        val query = filter.trim().lowercase(Locale.ROOT)
        val pattern = "%$query%"
        readableDatabase.rawQuery(
            "SELECT started_at,heat_minutes,rest_minutes,rounds,completed_rounds FROM sessions " +
                "WHERE (? = '' OR CAST(started_at AS TEXT) LIKE ? OR " +
                "lower(date(started_at / 1000, 'unixepoch', 'localtime')) LIKE ? OR " +
                "CAST(rounds AS TEXT) LIKE ? OR CAST(completed_rounds AS TEXT) LIKE ?) " +
                "ORDER BY started_at DESC LIMIT 100",
            arrayOf(query, pattern, pattern, pattern, pattern)
        ).use { c ->
            while (c.moveToNext()) {
                val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(c.getLong(0)))
                rows += "$date · ${c.getInt(4)}/${c.getInt(3)} rounds · ${c.getInt(1)}+ ${c.getInt(2)} min"
            }
        }
        return rows
    }
    fun recentSessionChoices(): List<Pair<Long, String>> {
        val choices = mutableListOf<Pair<Long, String>>()
        readableDatabase.rawQuery(
            "SELECT started_at, heat_minutes, rest_minutes, rounds, completed_rounds FROM sessions ORDER BY started_at DESC LIMIT 100",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val startedAt = cursor.getLong(0)
                val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(startedAt))
                val label = "$date · ${cursor.getInt(4)}/${cursor.getInt(3)} rounds · ${cursor.getInt(1)}+ ${cursor.getInt(2)} min"
                choices += startedAt to label
            }
        }
        return choices
    }
    fun sessionsForDay(startEpochMs: Long, endEpochMs: Long): List<String> {
        val rows = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT started_at, completed_rounds, rounds FROM sessions WHERE started_at >= ? AND started_at < ? ORDER BY started_at", arrayOf(startEpochMs.toString(), endEpochMs.toString())).use { cur ->
            while (cur.moveToNext()) {
                val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(cur.getLong(0)))
                rows += time + " · " + cur.getInt(1) + "/" + cur.getInt(2) + " rounds"
            }
        }
        return rows
    }
    fun calendarDays(): List<String> {
        val rows = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT strftime('%Y-%m-%d', started_at / 1000, 'unixepoch', 'localtime'), COUNT(*) FROM sessions GROUP BY 1 ORDER BY 1 DESC LIMIT 90",
            null
        ).use { c -> while (c.moveToNext()) rows += "${c.getString(0)} · ${c.getInt(1)} sessions" }
        return rows
    }
    /** Aggregates a selected local-calendar month without changing saved session records. */
    fun calendarMonthSummary(startEpochMs: Long, endEpochMs: Long): CalendarMonthSummary {
        require(startEpochMs >= 0L && endEpochMs > startEpochMs)
        val totals = readableDatabase.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM(completed_rounds),0), COALESCE(SUM((heat_minutes + rest_minutes) * rounds),0), COUNT(DISTINCT strftime('%Y-%m-%d', started_at / 1000, 'unixepoch', 'localtime')) FROM sessions WHERE started_at >= ? AND started_at < ?",
            arrayOf(startEpochMs.toString(), endEpochMs.toString())
        ).use { c ->
            if (c.moveToFirst()) longArrayOf(c.getLong(0), c.getLong(1), c.getLong(2), c.getLong(3))
            else longArrayOf(0L, 0L, 0L, 0L)
        }
        val busiestDaySessions = readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM sessions WHERE started_at >= ? AND started_at < ? GROUP BY strftime('%Y-%m-%d', started_at / 1000, 'unixepoch', 'localtime') ORDER BY COUNT(*) DESC LIMIT 1",
            arrayOf(startEpochMs.toString(), endEpochMs.toString())
        ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
        return CalendarMonthSummary(totals[0], totals[1], totals[2], totals[3], busiestDaySessions)
    }
    /** Aggregates a half-open, user-local calendar period using parameterized epoch bounds. */
    fun periodSummary(startEpochMs: Long, endEpochMs: Long): SessionPeriodSummary {
        require(startEpochMs >= 0L && endEpochMs > startEpochMs)
        return readableDatabase.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM(completed_rounds),0), COALESCE(SUM((heat_minutes + rest_minutes) * rounds),0) FROM sessions WHERE started_at >= ? AND started_at < ?",
            arrayOf(startEpochMs.toString(), endEpochMs.toString())
        ).use { c ->
            if (c.moveToFirst()) SessionPeriodSummary(c.getLong(0), c.getLong(1), c.getLong(2))
            else SessionPeriodSummary(0L, 0L, 0L)
        }
    }
    fun analytics(russian: Boolean = false): String {
        val db = readableDatabase
        fun scalar(sql: String, args: Array<String>? = null): Long =
            db.rawQuery(sql, args).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
        val now = System.currentTimeMillis()
        val week = now - 7L * 24L * 60L * 60L * 1000L
        val month = now - 30L * 24L * 60L * 60L * 1000L
        val total = scalar("SELECT COUNT(*) FROM sessions")
        val rounds = scalar("SELECT COALESCE(SUM(completed_rounds),0) FROM sessions")
        val weekly = scalar("SELECT COUNT(*) FROM sessions WHERE started_at >= ?", arrayOf(week.toString()))
        val monthly = scalar("SELECT COUNT(*) FROM sessions WHERE started_at >= ?", arrayOf(month.toString()))
        val planned = scalar("SELECT COALESCE(SUM((heat_minutes + rest_minutes) * rounds),0) FROM sessions")
        val weeklyMinutes = scalar("SELECT COALESCE(SUM((heat_minutes + rest_minutes) * rounds),0) FROM sessions WHERE started_at >= ?", arrayOf(week.toString()))
        val monthlyMinutes = scalar("SELECT COALESCE(SUM((heat_minutes + rest_minutes) * rounds),0) FROM sessions WHERE started_at >= ?", arrayOf(month.toString()))
        val locale = if (russian) Locale.forLanguageTag("ru") else Locale.ENGLISH
        val averageRounds = SessionStatisticsFormatter.average(rounds, total, locale)
        val averagePlannedMinutes = SessionStatisticsFormatter.average(planned, total, locale)
        val calendarWeekStart = java.util.Calendar.getInstance(locale).apply {
            set(java.util.Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val calendarWeekEnd = (calendarWeekStart.clone() as java.util.Calendar).apply { add(java.util.Calendar.WEEK_OF_YEAR, 1) }
        val calendarMonthStart = java.util.Calendar.getInstance(locale).apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val calendarMonthEnd = (calendarMonthStart.clone() as java.util.Calendar).apply { add(java.util.Calendar.MONTH, 1) }
        val currentWeek = periodSummary(calendarWeekStart.timeInMillis, calendarWeekEnd.timeInMillis)
        val currentMonth = periodSummary(calendarMonthStart.timeInMillis, calendarMonthEnd.timeInMillis)
        return if (russian) {
            "Статистика сеансов\nВсего сеансов: $total\nЗавершённые заходы: $rounds\nСреднее число заходов: $averageRounds\nСреднее плановое время сеанса: $averagePlannedMinutes мин\nПлановое время всего: $planned мин\nЗа 7 дней: $weekly сеансов · $weeklyMinutes мин\nЗа 30 дней: $monthly сеансов · $monthlyMinutes мин\nТекущая календарная неделя: ${currentWeek.sessions} сеансов · ${currentWeek.plannedMinutes} мин\nТекущий календарный месяц: ${currentMonth.sessions} сеансов · ${currentMonth.plannedMinutes} мин"
        } else {
            "Session statistics\nTotal sessions: $total\nCompleted rounds: $rounds\nAverage rounds per session: $averageRounds\nAverage planned time per session: $averagePlannedMinutes min\nTotal planned time: $planned min\nLast 7 days: $weekly sessions · $weeklyMinutes min\nLast 30 days: $monthly sessions · $monthlyMinutes min\nCurrent calendar week: ${currentWeek.sessions} sessions · ${currentWeek.plannedMinutes} min\nCurrent calendar month: ${currentMonth.sessions} sessions · ${currentMonth.plannedMinutes} min"
        }
    }
    fun recordRoundEvent(sessionStartedAt: Long, round: Int, phase: String, outcome: String, occurredAt: Long = System.currentTimeMillis()) {
        require(sessionStartedAt > 0L && round in 1..12 && phase in setOf("heat", "rest") && outcome in setOf("completed", "skipped"))
        val values = android.content.ContentValues().apply {
            put("event_key", "$sessionStartedAt:$round:$phase")
            put("session_started_at", sessionStartedAt); put("round_number", round)
            put("phase", phase); put("outcome", outcome); put("occurred_at", occurredAt)
        }
        writableDatabase.insertWithOnConflict("session_round_events", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun completionStats(sessionStartedAt: Long): SessionCompletionStats {
        require(sessionStartedAt > 0L)
        val observations = readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM session_observations WHERE session_started_at = ?",
            arrayOf(sessionStartedAt.toString())
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        val events = readableDatabase.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM(CASE WHEN outcome = 'completed' THEN 1 ELSE 0 END), 0), COALESCE(SUM(CASE WHEN outcome = 'skipped' THEN 1 ELSE 0 END), 0) FROM session_round_events WHERE session_started_at = ?",
            arrayOf(sessionStartedAt.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) Triple(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2))
            else Triple(0, 0, 0)
        }
        return SessionCompletionStats(observations, events.first, events.second, events.third)
    }
    fun recordElapsedEvents(state: SessionState, nowEpochMs: Long) {
        if (!state.isRunning || state.startedAtEpochMs <= 0L || state.deadlineEpochMs <= 0L) return
        var round = state.currentRound
        var heat = state.isHeat
        var deadline = state.deadlineEpochMs
        while (deadline <= nowEpochMs) {
            recordRoundEvent(state.startedAtEpochMs, round, if (heat) "heat" else "rest", "completed", deadline)
            if (state.customPhases.isNotEmpty()) {
                if (round < state.customPhases.size) {
                    round += 1
                    val phase = state.customPhases[round - 1]
                    heat = phase.type == CustomPhaseType.HEAT
                    deadline += phase.minutes * 60_000L
                } else break
            } else if (heat) {
                heat = false
                deadline += state.restMinutes * 60_000L
            } else if (round < state.rounds) {
                round += 1
                heat = true
                deadline += state.heatMinutes * 60_000L
            } else break
        }
    }
    fun roundHistory(russian: Boolean = false): List<String> {
        val rows = mutableListOf<String>()
        val locale = if (russian) Locale.forLanguageTag("ru") else Locale.ENGLISH
        val dateFormat = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
        readableDatabase.rawQuery("SELECT occurred_at,round_number,phase,outcome FROM session_round_events ORDER BY occurred_at DESC LIMIT 60", null).use { c ->
            while (c.moveToNext()) {
                val date = dateFormat.format(Date(c.getLong(0)))
                rows += SessionRoundHistoryFormatter.format(date, c.getInt(1), c.getString(2), c.getString(3), russian)
            }
        }
        return rows
    }
    fun sessionReport(russian: Boolean = false): String {
        val db = readableDatabase
        fun scalar(sql: String): Long = db.rawQuery(sql, null).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
        val total = scalar("SELECT COUNT(*) FROM sessions")
        val completedRounds = scalar("SELECT COALESCE(SUM(completed_rounds),0) FROM sessions")
        val events = scalar("SELECT COUNT(*) FROM session_round_events")
        val observations = scalar("SELECT COUNT(*) FROM session_observations")
        val plannedMinutes = scalar("SELECT COALESCE(SUM((heat_minutes + rest_minutes) * rounds),0) FROM sessions")
        val averageRounds = SessionStatisticsFormatter.average(completedRounds, total, if (russian) Locale.forLanguageTag("ru") else Locale.ENGLISH)
        val latest = db.rawQuery("SELECT started_at,completed_rounds,rounds FROM sessions ORDER BY started_at DESC LIMIT 1", null).use { c ->
            if (c.moveToFirst()) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, if (russian) Locale.forLanguageTag("ru") else Locale.ENGLISH).format(Date(c.getLong(0))) + " · " + c.getInt(1) + "/" + c.getInt(2) + if (russian) " заходов" else " rounds" else "—"
        }
        return if (russian) {
            "Отчёт о сеансах\nСеансов: $total\nЗавершённых заходов: $completedRounds\nСреднее число заходов: $averageRounds\nПлановое время: $plannedMinutes мин\nСобытий этапов: $events\nЗаписей журнала: $observations\nПоследний сеанс: $latest"
        } else {
            "Session report\nSessions: $total\nCompleted rounds: $completedRounds\nAverage rounds per session: $averageRounds\nPlanned time: $plannedMinutes min\nRecorded phase events: $events\nJournal entries: $observations\nLatest session: $latest"
        }
    }
    fun personalRecords(russian: Boolean = false): String {
        val db = readableDatabase
        fun best(sql: String): Pair<Long, Long>? = db.rawQuery(sql, null).use { c ->
            if (c.moveToFirst() && !c.isNull(1)) c.getLong(0) to c.getLong(1) else null
        }
        val dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM, if (russian) Locale.forLanguageTag("ru") else Locale.ENGLISH)
        fun display(record: Pair<Long, Long>?): String = record?.let { "${it.first} · ${dateFormat.format(Date(it.second))}" } ?: "—"
        val rounds = best("SELECT completed_rounds,started_at FROM sessions ORDER BY completed_rounds DESC, started_at ASC LIMIT 1")
        val heat = best("SELECT heat_minutes,started_at FROM sessions ORDER BY heat_minutes DESC, started_at ASC LIMIT 1")
        val rest = best("SELECT rest_minutes,started_at FROM sessions ORDER BY rest_minutes DESC, started_at ASC LIMIT 1")
        val planned = best("SELECT (heat_minutes + rest_minutes) * rounds,started_at FROM sessions ORDER BY (heat_minutes + rest_minutes) * rounds DESC, started_at ASC LIMIT 1")
        val dailyRecord = db.rawQuery(
            "SELECT COALESCE(SUM(completed_rounds),0), COUNT(*), MIN(started_at) FROM sessions GROUP BY strftime('%Y-%m-%d', started_at / 1000, 'unixepoch', 'localtime') ORDER BY SUM(completed_rounds) DESC, MIN(started_at) ASC LIMIT 1",
            null
        ).use { c ->
            if (c.moveToFirst()) DailyPersonalRecord(c.getLong(0), c.getLong(1), c.getLong(2)) else null
        }
        val dailyDate = dailyRecord?.let { dateFormat.format(Date(it.dayStartEpochMs)) } ?: "—"
        val dailySummary = DailyPersonalRecordFormatter.format(dailyRecord, dailyDate, russian)
        return if (russian) {
            "Личные рекорды\nБольше всего завершённых заходов: ${display(rounds)}\nСамая длинная парная: ${display(heat)} мин\nСамый длинный отдых: ${display(rest)} мин\nСамое продолжительное плановое время: ${display(planned)} мин\nБольше всего заходов за день: $dailySummary"
        } else {
            "Personal records\nMost completed rounds: ${display(rounds)}\nLongest configured heat: ${display(heat)} min\nLongest configured rest: ${display(rest)} min\nMost planned session time: ${display(planned)} min\nMost completed rounds in one day: $dailySummary"
        }
    }
    fun compareRecentSessions(russian: Boolean = false): String {
        val rows = mutableListOf<SessionComparisonSnapshot>()
        readableDatabase.rawQuery(
            "SELECT started_at, completed_rounds, rounds, heat_minutes, rest_minutes FROM sessions ORDER BY started_at DESC LIMIT 2",
            null
        ).use { cur ->
            while (cur.moveToNext()) rows += SessionComparisonSnapshot(
                startedAtEpochMs = cur.getLong(0),
                completedRounds = cur.getInt(1),
                plannedRounds = cur.getInt(2),
                heatMinutes = cur.getInt(3),
                restMinutes = cur.getInt(4)
            )
        }
        if (rows.size < 2) return if (russian) "Для сравнения запишите как минимум два завершённых сеанса." else "Record at least two completed sessions to compare them."
        return SessionComparisonFormatter.format(rows[0], rows[1], russian)
    }
    /** Returns recent saved sessions for explicit, user-selected comparisons. */
    fun sessionComparisonCandidates(limit: Int = 50): List<SessionComparisonSnapshot> {
        require(limit in 2..100)
        val rows = mutableListOf<SessionComparisonSnapshot>()
        readableDatabase.rawQuery(
            "SELECT started_at, completed_rounds, rounds, heat_minutes, rest_minutes FROM sessions ORDER BY started_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { cur ->
            while (cur.moveToNext()) rows += SessionComparisonSnapshot(
                startedAtEpochMs = cur.getLong(0),
                completedRounds = cur.getInt(1),
                plannedRounds = cur.getInt(2),
                heatMinutes = cur.getInt(3),
                restMinutes = cur.getInt(4)
            )
        }
        return rows
    }

    /** Compares two explicitly selected records; IDs are bound parameters, never SQL fragments. */
    fun compareSessions(firstStartedAt: Long, secondStartedAt: Long, russian: Boolean = false): String {
        if (firstStartedAt <= 0L || secondStartedAt <= 0L || firstStartedAt == secondStartedAt) {
            return if (russian) "Выберите два разных сохранённых сеанса." else "Choose two different saved sessions."
        }
        fun find(startedAt: Long): SessionComparisonSnapshot? =
            readableDatabase.rawQuery(
                "SELECT started_at, completed_rounds, rounds, heat_minutes, rest_minutes FROM sessions WHERE started_at = ? LIMIT 1",
                arrayOf(startedAt.toString())
            ).use { cur ->
                if (!cur.moveToFirst()) null else SessionComparisonSnapshot(
                    cur.getLong(0), cur.getInt(1), cur.getInt(2), cur.getInt(3), cur.getInt(4)
                )
            }
        val first = find(firstStartedAt)
        val second = find(secondStartedAt)
        if (first == null || second == null) {
            return if (russian) "Один из выбранных сеансов больше не найден." else "One of the selected sessions could not be found."
        }
        return SessionComparisonFormatter.formatSelected(first, second, russian)
    }

    /** Produces a focused report for one locally stored session and its linked records. */
    fun sessionReport(startedAtEpochMs: Long, russian: Boolean): String {
        if (startedAtEpochMs <= 0L) return if (russian) "Выбранный сеанс недоступен." else "The selected session is unavailable."
        val session = readableDatabase.rawQuery(
            "SELECT started_at, heat_minutes, rest_minutes, rounds, completed_rounds FROM sessions WHERE started_at = ? LIMIT 1",
            arrayOf(startedAtEpochMs.toString())
        ).use { cur ->
            if (!cur.moveToFirst()) null else longArrayOf(cur.getLong(0), cur.getInt(1).toLong(), cur.getInt(2).toLong(), cur.getInt(3).toLong(), cur.getInt(4).toLong())
        } ?: return if (russian) "Выбранный сеанс не найден." else "The selected session was not found."
        fun count(table: String): Long = readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $table WHERE session_started_at = ?",
            arrayOf(startedAtEpochMs.toString())
        ).use { cur -> if (cur.moveToFirst()) cur.getLong(0) else 0L }
        val plannedMinutes = (session[1] + session[2]).toLong() * session[3]
        val date = DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM, DateFormat.SHORT,
            if (russian) Locale.forLanguageTag("ru") else Locale.ENGLISH
        ).format(Date(session[0].toLong()))
        val events = count("session_round_events")
        val observations = count("session_observations")
        return if (russian) {
            "Отчёт о выбранном сеансе\nДата: $date\nПарная / отдых: ${session[1]}/${session[2]} мин\nЗавершённые заходы: ${session[4]} из ${session[3]}\nПлановое время: $plannedMinutes мин\nСобытий этапов: $events\nЗаписей журнала: $observations"
        } else {
            "Selected session report\nDate: $date\nHeat / rest: ${session[1]}/${session[2]} min\nCompleted rounds: ${session[4]} of ${session[3]}\nPlanned time: $plannedMinutes min\nPhase events: $events\nJournal entries: $observations"
        }
    }

    fun integrityReport(russian: Boolean = false, activeSessionStartedAt: Long? = null): String {
        val db = readableDatabase
        fun count(sql: String, args: Array<String>? = null): Long = db.rawQuery(sql, args).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
        val sqliteResult = db.rawQuery("PRAGMA integrity_check", null).use { c -> if (c.moveToFirst()) c.getString(0) else "No result" }
        val invalidSessions = count("SELECT COUNT(*) FROM sessions WHERE started_at <= 0 OR heat_minutes NOT BETWEEN 1 AND 60 OR rest_minutes NOT BETWEEN 1 AND 60 OR rounds NOT BETWEEN 1 AND 12 OR completed_rounds NOT BETWEEN 0 AND rounds")
        val invalidObservations = count("SELECT COUNT(*) FROM session_observations WHERE recorded_at <= 0 OR TRIM(kind) = '' OR TRIM(source) = '' OR TRIM(value_text) = '' OR (session_started_at IS NOT NULL AND session_started_at <= 0)")
        val invalidEvents = count("SELECT COUNT(*) FROM session_round_events WHERE session_started_at <= 0 OR round_number NOT BETWEEN 1 AND 12 OR phase NOT IN ('heat','rest') OR outcome NOT IN ('completed','skipped') OR occurred_at <= 0 OR event_key != (CAST(session_started_at AS TEXT) || ':' || CAST(round_number AS TEXT) || ':' || phase)")
        val orphanEvents = if (activeSessionStartedAt != null && activeSessionStartedAt > 0L) {
            count("SELECT COUNT(*) FROM session_round_events e WHERE e.session_started_at != ? AND NOT EXISTS (SELECT 1 FROM sessions s WHERE s.started_at=e.session_started_at)", arrayOf(activeSessionStartedAt.toString()))
        } else count("SELECT COUNT(*) FROM session_round_events e WHERE NOT EXISTS (SELECT 1 FROM sessions s WHERE s.started_at=e.session_started_at)")
        var plaintextObservations = 0L
        var unreadableEncryptedObservations = 0L
        db.rawQuery("SELECT value_text FROM session_observations", null).use { c ->
            while (c.moveToNext()) {
                val stored = c.getString(0)
                if (!observationCipher.isEncryptedValue(stored)) plaintextObservations++
                else try { observationCipher.decryptValue(stored) } catch (_: Exception) { unreadableEncryptedObservations++ }
            }
        }
        return DatabaseIntegrityPolicy.format(
            DatabaseIntegritySnapshot(sqliteResult, invalidSessions, invalidObservations, invalidEvents,
                orphanEvents, plaintextObservations, unreadableEncryptedObservations),
            russian
        )
    }
    fun storageUsage(russian: Boolean = false): String {
        readableDatabase
        val databaseFile = contextForStorage.getDatabasePath("banyatimer.db")
        val databaseBytes = databaseFile.length().coerceAtLeast(0L)
        val walBytes = java.io.File(databaseFile.path + "-wal").length().coerceAtLeast(0L)
        val shmBytes = java.io.File(databaseFile.path + "-shm").length().coerceAtLeast(0L)
        fun directoryBytes(directory: java.io.File): Long = if (!directory.exists()) 0L else
            directory.walkTopDown().filter { it.isFile }.fold(0L) { total, file ->
                val size = file.length().coerceAtLeast(0L)
                if (Long.MAX_VALUE - total < size) Long.MAX_VALUE else total + size
            }
        val preferencesBytes = directoryBytes(java.io.File(contextForStorage.applicationInfo.dataDir, "shared_prefs"))
        val filesBytes = directoryBytes(contextForStorage.filesDir)
        val cacheBytes = directoryBytes(contextForStorage.cacheDir)
        val totalBytes = StorageUsagePolicy.totalAppDataBytes(databaseBytes, walBytes, shmBytes, preferencesBytes, filesBytes, cacheBytes)
        val databaseTotalBytes = StorageUsagePolicy.totalBytes(databaseBytes, walBytes, shmBytes)
        val pages = readableDatabase.rawQuery("PRAGMA page_count", null).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
        val pageSize = readableDatabase.rawQuery("PRAGMA page_size", null).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
        val availableBytes = android.os.StatFs(contextForStorage.filesDir.absolutePath).availableBytes
        fun size(bytes: Long): String = StorageUsagePolicy.formatBytes(bytes)
        return if (russian) {
            "Локальное хранилище приложения\nБаза данных: ${size(databaseBytes)}\nЖурнал WAL: ${size(walBytes)}\nОбщая память SHM: ${size(shmBytes)}\nВсего файлов БД: ${size(databaseTotalBytes)}\nНастройки: ${size(preferencesBytes)}\nФайлы приложения: ${size(filesBytes)}\nКэш: ${size(cacheBytes)}\nОбщий объём учтённых данных: ${size(totalBytes)}\nСтраницы SQLite: $pages × ${size(pageSize)}\nСвободно на разделе данных: ${size(availableBytes)}"
        } else {
            "Local app storage\nDatabase: ${size(databaseBytes)}\nWAL journal: ${size(walBytes)}\nShared-memory file: ${size(shmBytes)}\nDatabase files total: ${size(databaseTotalBytes)}\nPreferences: ${size(preferencesBytes)}\nApp files: ${size(filesBytes)}\nCache: ${size(cacheBytes)}\nTotal accounted data: ${size(totalBytes)}\nSQLite pages: $pages × ${size(pageSize)}\nAvailable on data partition: ${size(availableBytes)}"
        }
    }
    fun backupData(): String {
        val db = readableDatabase
        val root = org.json.JSONObject().put("schema_version", 1).put("app_version", "1.0.0")
        val sessions = org.json.JSONArray()
        db.rawQuery("SELECT started_at,heat_minutes,rest_minutes,rounds,completed_rounds,completion_key FROM sessions ORDER BY started_at", null).use { cur ->
            while (cur.moveToNext()) sessions.put(org.json.JSONObject()
                .put("started_at", cur.getLong(0)).put("heat_minutes", cur.getInt(1))
                .put("rest_minutes", cur.getInt(2)).put("rounds", cur.getInt(3))
                .put("completed_rounds", cur.getInt(4)).put("completion_key", if (cur.isNull(5)) org.json.JSONObject.NULL else cur.getString(5)))
        }
        val observations = org.json.JSONArray()
        db.rawQuery("SELECT session_started_at,recorded_at,kind,value_text,source FROM session_observations ORDER BY recorded_at", null).use { cur ->
            while (cur.moveToNext()) observations.put(org.json.JSONObject()
                .put("session_started_at", if (cur.isNull(0)) org.json.JSONObject.NULL else cur.getLong(0))
                .put("recorded_at", cur.getLong(1)).put("kind", cur.getString(2))
                .put("value", observationValue(cur.getString(3))).put("source", cur.getString(4)))
        }
        val events = org.json.JSONArray()
        db.rawQuery("SELECT event_key,session_started_at,round_number,phase,outcome,occurred_at FROM session_round_events ORDER BY occurred_at", null).use { cur ->
            while (cur.moveToNext()) events.put(org.json.JSONObject()
                .put("event_key", cur.getString(0)).put("session_started_at", cur.getLong(1))
                .put("round_number", cur.getInt(2)).put("phase", cur.getString(3))
                .put("outcome", cur.getString(4)).put("occurred_at", cur.getLong(5)))
        }
        root.put("sessions", sessions).put("observations", observations).put("round_events", events)
        return root.toString(2)
    }
    fun restoreBackup(payload: String): String {
        require(payload.length <= 5 * 1024 * 1024) { "Backup exceeds the 5 MB safety limit" }
        val root = org.json.JSONObject(payload)
        BackupValidationPolicy.validateEnvelope(
            root.optInt("schema_version", -1),
            root.optString("app_version", "")
        )
        val sessions = root.getJSONArray("sessions")
        val observations = root.getJSONArray("observations")
        val events = root.getJSONArray("round_events")
        require(sessions.length() <= 100000 && observations.length() <= 100000 && events.length() <= 200000) { "Backup contains too many records" }
        val sessionRows = ArrayList<android.content.ContentValues>()
        val observationRows = ArrayList<android.content.ContentValues>()
        val eventRows = ArrayList<android.content.ContentValues>()
        val sessionStartTimes = mutableSetOf<Long>()
        val completionKeys = mutableSetOf<String>()
        val eventKeys = mutableSetOf<String>()
        for (i in 0 until sessions.length()) {
            val item = sessions.getJSONObject(i)
            val started = item.getLong("started_at")
            val heat = item.getInt("heat_minutes"); val rest = item.getInt("rest_minutes")
            val rounds = item.getInt("rounds"); val completed = item.getInt("completed_rounds")
            val completionKey = if (item.isNull("completion_key")) null else item.optString("completion_key")
            require(heat in 1..60 && rest in 1..60 && rounds in 1..12 && completed in 0..rounds) { "Invalid session record at index $i" }
            BackupValidationPolicy.acceptSessionStart(started, sessionStartTimes)
            BackupValidationPolicy.acceptCompletionKey(completionKey, completionKeys)
            sessionRows += android.content.ContentValues().apply {
                put("started_at", started); put("heat_minutes", heat); put("rest_minutes", rest)
                put("rounds", rounds); put("completed_rounds", completed)
                if (completionKey == null) putNull("completion_key") else put("completion_key", completionKey)
            }
        }
        for (i in 0 until observations.length()) {
            val item = observations.getJSONObject(i)
            val recorded = item.getLong("recorded_at")
            val sessionStartedAt = if (item.isNull("session_started_at")) null else item.getLong("session_started_at")
            val kind = item.getString("kind"); val value = item.getString("value"); val source = item.getString("source")
            try {
                BackupValidationPolicy.validateObservationRecord(recorded, kind, value, source)
            } catch (error: IllegalArgumentException) {
                throw IllegalArgumentException("Invalid observation record at index $i: ${error.message}", error)
            }
            BackupValidationPolicy.validateObservationSessionReference(sessionStartedAt, sessionStartTimes)
            observationRows += android.content.ContentValues().apply {
                if (sessionStartedAt == null) putNull("session_started_at") else put("session_started_at", sessionStartedAt)
                put("recorded_at", recorded); put("kind", kind); put("value_text", observationCipher.encryptValue(value)); put("source", source)
            }
        }
        for (i in 0 until events.length()) {
            val item = events.getJSONObject(i)
            val started = item.getLong("session_started_at"); val round = item.getInt("round_number")
            val phase = item.getString("phase"); val outcome = item.getString("outcome")
            val key = item.getString("event_key"); val occurred = item.getLong("occurred_at")
            try {
                BackupValidationPolicy.validateRoundEventOutcome(outcome, occurred)
            } catch (error: IllegalArgumentException) {
                throw IllegalArgumentException("Invalid round event at index $i: ${error.message}", error)
            }
            BackupValidationPolicy.validateFieldLength(key, 128, "Round event key")
            BackupValidationPolicy.acceptRoundEvent(key, started, round, phase, eventKeys, sessionStartTimes)
            eventRows += android.content.ContentValues().apply {
                put("event_key", key); put("session_started_at", started); put("round_number", round)
                put("phase", phase); put("outcome", outcome); put("occurred_at", occurred)
            }
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("session_round_events", null, null); db.delete("session_observations", null, null); db.delete("sessions", null, null)
            sessionRows.forEach { db.insertOrThrow("sessions", null, it) }
            observationRows.forEach { db.insertOrThrow("session_observations", null, it) }
            eventRows.forEach { db.insertOrThrow("session_round_events", null, it) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        return "Restored ${sessionRows.size} sessions, ${observationRows.size} journal entries and ${eventRows.size} phase events."
    }
    fun deleteSession(startedAt: Long): Boolean {
        require(startedAt > 0L) { "Session timestamp must be positive" }
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.delete("session_round_events", "session_started_at = ?", arrayOf(startedAt.toString()))
            db.delete("session_observations", "session_started_at = ?", arrayOf(startedAt.toString()))
            val deleted = db.delete("sessions", "started_at = ?", arrayOf(startedAt.toString()))
            db.setTransactionSuccessful()
            deleted > 0
        } finally {
            db.endTransaction()
        }
    }
    fun clearHistory() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("session_round_events", null, null); db.delete("session_observations", null, null); db.delete("sessions", null, null)
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun exportData(json: Boolean): String {
        val db = readableDatabase
        val sessions = mutableListOf<List<String>>()
        db.rawQuery("SELECT started_at,heat_minutes,rest_minutes,rounds,completed_rounds,COALESCE(completion_key,'') FROM sessions ORDER BY started_at", null).use { c ->
            while (c.moveToNext()) sessions += (0..5).map { c.getString(it) }
        }
        val observations = mutableListOf<List<String>>()
        db.rawQuery("SELECT session_started_at,recorded_at,kind,value_text,source FROM session_observations ORDER BY recorded_at", null).use { c ->
            while (c.moveToNext()) observations += (0..4).map { if (c.isNull(it)) "" else if (it == 3) observationValue(c.getString(it)) else c.getString(it) }
        }
        val roundEvents = mutableListOf<List<String>>()
        db.rawQuery("SELECT event_key,session_started_at,round_number,phase,outcome,occurred_at FROM session_round_events ORDER BY occurred_at", null).use { c ->
            while (c.moveToNext()) roundEvents += (0..5).map { c.getString(it) }
        }
        return if (json) SessionExportFormatter.json(sessions, observations, roundEvents)
        else SessionExportFormatter.csv(sessions, observations, roundEvents)
    }
}

class MainActivity : Activity() {
    private val settingsPrefs by lazy { getSharedPreferences("banyatimer_settings", MODE_PRIVATE) }
    private val ru get() = LanguagePreferencePolicy.isRussian(settingsPrefs.getString("language", null), Locale.getDefault())
    private val themeName get() = settingsPrefs.getString("theme", "light") ?: "light"
    private val darkTheme get() = themeName == "dark"
    private val accentColor get() = when (themeName) { "dark" -> 0xFFFFB36B.toInt(); "forest" -> 0xFF476451.toInt(); else -> 0xFF8A432D.toInt() }
    private val primaryTextColor get() = if (darkTheme) 0xFFF4E9E0.toInt() else if (themeName == "forest") 0xFF20372A.toInt() else 0xFF38251F.toInt()
    private val secondaryTextColor get() = if (darkTheme) 0xFFD0BFB2.toInt() else if (themeName == "forest") 0xFF476451.toInt() else 0xFF755B50.toInt()
    private val backgroundColor get() = if (darkTheme) 0xFF211B18.toInt() else if (themeName == "forest") 0xFFF0F6EC.toInt() else 0xFFFFF8F0.toInt()
    private fun tr(en: String, russian: String) = if (ru) russian else en
    private fun trFormat(en: String, russian: String, vararg args: Any): String = String.format(if (ru) java.util.Locale.forLanguageTag("ru-RU") else java.util.Locale.ENGLISH, if (ru) russian else en, *args)
    private fun formatNumber(value: Int): String = NumberFormat.getIntegerInstance(if (ru) Locale.forLanguageTag("ru-RU") else Locale.ENGLISH).format(value)
    private lateinit var timerLabel: TextView
    private lateinit var phaseLabel: TextView
    private lateinit var statusLabel: TextView
    private lateinit var historyLabel: TextView
    private lateinit var store: SessionStore
    private var timer: CountDownTimer? = null
    private var sessionState = SessionClock.create(10, 5, 3)
    private var activePage = "home"
    private var heatMinutes = 10
    private var restMinutes = 5
    private var rounds = 3
    private lateinit var heatInput: EditText
    private lateinit var restInput: EditText
    private lateinit var roundsInput: EditText
    private lateinit var temperatureInput: EditText
    private lateinit var humidityInput: EditText
    private lateinit var notesInput: EditText
    private var ambientListener: SensorEventListener? = null
    private var bleThermometerClient: BleTemperatureClient? = null
    private val BLE_PERMISSION_REQUEST = 5104
    private var pendingExport: String? = null
    private lateinit var heatLabelInput: EditText
    private lateinit var restLabelInput: EditText
    private val EXPORT_REQUEST = 6101
    private val RESTORE_REQUEST = 6102
    private val RINGTONE_REQUEST = 6103

    private val sessionPrefs by lazy { getSharedPreferences("banyatimer_session", MODE_PRIVATE) }
    private var launchDialog: Dialog? = null
    private var launchCountdown: android.os.CountDownTimer? = null
    private val secureSessionStorage by lazy { SecureLocalStorage(sessionPrefs, "banyatimer.session.state.v1") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureSystemBars()
        store = SessionStore(this)
        val prefs = settingsPrefs
        heatMinutes = prefs.getInt("heat_minutes", 10).coerceIn(1, 60)
        restMinutes = prefs.getInt("rest_minutes", 5).coerceIn(1, 60)
        rounds = prefs.getInt("rounds", 3).coerceIn(1, 12)
        sessionState = loadSessionState()
        buildScreen()
        refreshHistory()
        restoreTimer()
        showLaunchScreen()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    /**
     * Keep the app edge-to-edge while preserving safe, tappable content bounds.
     * Android 15 enforces edge-to-edge for targetSdk 35, so the root view must
     * consume system-bar and display-cutout insets rather than relying on the theme.
     */
    private fun configureSystemBars() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }

        var systemUiFlags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        if (!darkTheme) {
            systemUiFlags = systemUiFlags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= 26) {
                systemUiFlags = systemUiFlags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = systemUiFlags
    }

    private val surfaceColor: Int
        get() = if (darkTheme) 0xFF302722.toInt() else 0xFFFFFFFF.toInt()

    private fun roundedSurface(fill: Int, stroke: Int = 0x00000000, radiusDp: Float = 18f): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * resources.displayMetrics.density
            setColor(fill)
            if (stroke != 0x00000000) setStroke(dp(1), stroke)
        }

    private fun showLaunchScreen() {
        val dialog = Dialog(this)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(24))
            background = roundedSurface(0xF7FFF8F0.toInt(), 0xFFE4D5C7.toInt(), 28f)
            elevation = dp(8).toFloat()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        panel.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            contentDescription = tr("BanyaTimer logo", "Логотип БаняТаймер")
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            layoutParams = LinearLayout.LayoutParams(dp(148), dp(148)).apply { gravity = Gravity.CENTER; bottomMargin = dp(10) }
        })
        panel.addView(TextView(this).apply {
            text = tr("BanyaTimer", "БаняТаймер")
            textSize = 30f
            setTextColor(0xFF6F3828.toInt())
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        })
        panel.addView(TextView(this).apply {
            text = tr("A calmer, safer session rhythm", "Спокойный ритм банного сеанса")
            textSize = 15f
            setTextColor(0xFF755B50.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(18))
        })
        panel.addView(ImageView(this).apply {
            setImageResource(R.drawable.wcag_22_aa_gold)
            contentDescription = tr("WCAG 2.2 AA accessibility", "Доступность WCAG 2.2 AA")
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            layoutParams = LinearLayout.LayoutParams(dp(112), dp(112)).apply { gravity = Gravity.CENTER; bottomMargin = dp(12) }
        })
        val skipLabel = TextView(this).apply {
            text = tr("Tap anywhere to skip · Opening in 5 seconds", "Коснитесь экрана, чтобы пропустить · Открытие через 5 секунд")
            textSize = 13f
            setTextColor(0xFF6F3828.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(4))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        panel.addView(skipLabel)
        val overlay = FrameLayout(this).apply {
            setBackgroundColor(0xB8211B18.toInt())
            isClickable = true
            isFocusable = true
            contentDescription = tr("BanyaTimer launch screen. Tap anywhere to continue.", "Экран запуска БаняТаймер. Коснитесь в любом месте, чтобы продолжить.")
            setOnClickListener { dialog.dismiss() }
            // Dialog windows have their own decor and do not inherit the Activity's
            // content insets. Keep the launch panel inside this window's safe area.
            setOnApplyWindowInsetsListener { view, insets ->
                val safeInsets = if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() or
                            android.view.WindowInsets.Type.displayCutout()
                    )
                    intArrayOf(bars.left, bars.top, bars.right, bars.bottom)
                } else {
                    @Suppress("DEPRECATION")
                    intArrayOf(
                        insets.systemWindowInsetLeft,
                        insets.systemWindowInsetTop,
                        insets.systemWindowInsetRight,
                        insets.systemWindowInsetBottom
                    )
                }
                view.setPadding(safeInsets[0], safeInsets[1], safeInsets[2], safeInsets[3])
                insets
            }
            addView(panel, FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * 0.88f).toInt().coerceAtMost(dp(440)),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            ))
        }
        dialog.setContentView(overlay)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(false)
        dialog.setOnDismissListener {
            launchCountdown?.cancel()
            launchCountdown = null
            if (launchDialog === dialog) launchDialog = null
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.18f }
        }
        launchDialog = dialog
        launchCountdown = object : android.os.CountDownTimer(5_000L, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = ((millisUntilFinished + 999L) / 1_000L).toInt()
                skipLabel.text = tr(
                    "Tap anywhere to skip · Opening in $seconds seconds",
                    "Коснитесь экрана, чтобы пропустить · Открытие через $seconds сек."
                )
            }
            override fun onFinish() { if (!isFinishing && dialog.isShowing) dialog.dismiss() }
        }.start()
    }

    private fun buildScreen() {
        val largeScreen = AdaptiveLayoutPolicy.isTabletWindow(resources.configuration.smallestScreenWidthDp)
        val baseHorizontalPadding = dp(if (largeScreen) 28 else 16)
        val baseVerticalPadding = dp(if (largeScreen) 24 else 12)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(baseHorizontalPadding, baseVerticalPadding, baseHorizontalPadding, baseVerticalPadding)
            setBackgroundColor(backgroundColor)
            setOnApplyWindowInsetsListener { view, insets ->
                val safeInsets = if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() or
                            android.view.WindowInsets.Type.displayCutout()
                    )
                    intArrayOf(bars.left, bars.top, bars.right, bars.bottom)
                } else {
                    @Suppress("DEPRECATION")
                    intArrayOf(
                        insets.systemWindowInsetLeft,
                        insets.systemWindowInsetTop,
                        insets.systemWindowInsetRight,
                        insets.systemWindowInsetBottom
                    )
                }
                val insetLeft = safeInsets[0]
                val insetTop = safeInsets[1]
                val insetRight = safeInsets[2]
                val insetBottom = safeInsets[3]
                // The background remains edge-to-edge; all app controls stay inside
                // the safe area above the status bar and navigation/gesture bar.
                view.setPadding(
                    baseHorizontalPadding + insetLeft,
                    baseVerticalPadding + insetTop,
                    baseHorizontalPadding + insetRight,
                    baseVerticalPadding + insetBottom
                )
                insets
            }
        }
        val availableWidthDp = AdaptiveLayoutPolicy.contentWidthDp(resources.configuration.screenWidthDp, largeScreen)
        val scrollWidth = if (largeScreen || resources.configuration.screenWidthDp >= 480) availableWidthDp else ViewGroup.LayoutParams.MATCH_PARENT
        fun createPage(): Pair<ScrollView, LinearLayout> {
            val pageContent = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            val pageScroll = ScrollView(this).apply {
                isFillViewport = true
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                addView(pageContent)
            }
            val pageParams = LinearLayout.LayoutParams(
                if (scrollWidth == ViewGroup.LayoutParams.MATCH_PARENT) scrollWidth else (scrollWidth * resources.displayMetrics.density).toInt(),
                0, 1f
            ).apply { gravity = Gravity.CENTER_HORIZONTAL }
            root.addView(pageScroll, pageParams)
            return pageScroll to pageContent
        }
        val homePage = createPage()
        val historyPage = createPage()
        val environmentPage = createPage()
        val settingsPage = createPage()
        if (Build.VERSION.SDK_INT >= 28) {
            homePage.first.accessibilityPaneTitle = tr("Home and timer", "Главная и таймер")
            historyPage.first.accessibilityPaneTitle = tr("History and insights", "История и статистика")
            environmentPage.first.accessibilityPaneTitle = tr("Environment and journal", "Условия и журнал")
            settingsPage.first.accessibilityPaneTitle = tr("Settings and tools", "Настройки и инструменты")
        }
        val pageScrolls = linkedMapOf(
            "home" to homePage.first,
            "history" to historyPage.first,
            "environment" to environmentPage.first,
            "settings" to settingsPage.first
        )
        var content = homePage.second
        val compactNavigation = AdaptiveLayoutPolicy.useCompactNavigation(
            resources.configuration.screenWidthDp,
            resources.configuration.fontScale
        )
        val navBar = LinearLayout(this).apply {
            orientation = if (compactNavigation) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = roundedSurface(surfaceColor, if (darkTheme) 0xFF59483F.toInt() else 0xFFE9DED3.toInt(), 20f)
            elevation = dp(2).toFloat()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        val compactNavRows = if (compactNavigation) listOf(
            LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER },
            LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        ) else emptyList()
        compactNavRows.forEach { row ->
            navBar.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val navButtons = linkedMapOf<String, Button>()
        val navLabels = linkedMapOf(
            "home" to tr("Home", "Главная"),
            "history" to tr("History", "История"),
            "environment" to tr("Environment", "Условия"),
            "settings" to tr("Settings", "Настройки")
        )
        navLabels.entries.forEachIndexed { index, (destination, label) ->
            val button = Button(this).apply {
                text = label
                textSize = 12f
                maxLines = 2
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(6), dp(8), dp(6))
                isAllCaps = false
                minWidth = 0
                minHeight = dp(AdaptiveLayoutPolicy.actionTargetMinHeightDp())
                background = roundedSurface(surfaceColor, 0x00000000, 15f)
                setTextColor(secondaryTextColor)
                contentDescription = label
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                setOnClickListener { activePage = destination; selectPage(destination, pageScrolls, navButtons) }
            }
            navButtons[destination] = button
            val targetRow = if (compactNavigation) compactNavRows[index / 2] else navBar
            targetRow.addView(button, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        // Keep primary navigation at the top of the app content, safely above Android system navigation controls.
        root.addView(navBar, 0, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
        selectPage(activePage, pageScrolls, navButtons)

        content.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            contentDescription = tr("BanyaTimer app logo", "Логотип приложения БаняТаймер")
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            layoutParams = LinearLayout.LayoutParams((112 * resources.displayMetrics.density).toInt(), (112 * resources.displayMetrics.density).toInt()).apply { gravity = Gravity.CENTER; bottomMargin = (4 * resources.displayMetrics.density).toInt() }
        })
        content.addView(TextView(this).apply {
            text = tr("BanyaTimer", "БаняТаймер")
            textSize = 30f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 4)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
        })
        content.addView(TextView(this).apply { text = tr("A calmer, safer session rhythm", "Спокойный ритм банного сеанса"); textSize = 15f; gravity = Gravity.CENTER; setTextColor(secondaryTextColor) })
        phaseLabel = TextView(this).apply {
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(14), dp(8))
            setTextColor(accentColor)
            background = roundedSurface(surfaceColor, if (darkTheme) 0xFF59483F.toInt() else 0xFFE9DED3.toInt(), 20f)
        }
        content.addView(phaseLabel)
        timerLabel = TextView(this).apply {
            val largeCountdown = settingsPrefs.getBoolean("large_countdown", false)
            textSize = if (largeCountdown) 76f else 54f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(18))
            setTextColor(primaryTextColor)
            background = roundedSurface(surfaceColor, if (darkTheme) 0xFF6A5145.toInt() else 0xFFE3D3C5.toInt(), 24f)
            elevation = dp(2).toFloat()
            if (Build.VERSION.SDK_INT >= 26) {
                setAutoSizeTextTypeUniformWithConfiguration(
                    32,
                    if (largeCountdown) 76 else 54,
                    2,
                    android.util.TypedValue.COMPLEX_UNIT_SP
                )
            }
            contentDescription = tr("Session countdown", "Обратный отсчёт сеанса")
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 19) accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_NONE
        }
        content.addView(timerLabel)
        statusLabel = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setTextColor(secondaryTextColor)
            background = roundedSurface(surfaceColor, if (darkTheme) 0xFF59483F.toInt() else 0xFFE9DED3.toInt(), 16f)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 19) accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        root.addView(statusLabel, root.childCount - 1, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        controls.addView(actionButton(tr("Start", "Старт")) { startTimer() })
        controls.addView(actionButton(tr("Pause", "Пауза")) { pauseTimer() })
        controls.addView(actionButton(tr("Reset", "Сброс")) { resetTimer() })
        distributeRow(controls)
        content.addView(controls)
        val sessionActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        sessionActions.addView(actionButton(tr("Skip phase", "Пропустить этап")) { skipCurrentPhase() })
        sessionActions.addView(actionButton(tr("Add round", "Добавить заход")) { addExtraRound() })
        distributeRow(sessionActions)
        content.addView(sessionActions)
        content.addView(actionButton(tr("Quick start", "Быстрый старт")) { startTimer() })

        content.addView(sectionTitle(tr("Session presets", "Пресеты сеанса")))
        val presetActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        presetActions.addView(actionButton(tr("Traditional", "Традиционный")) { applyPreset("traditional", 10, 5, 3) })
        presetActions.addView(actionButton(tr("Gentle", "Мягкий")) { applyPreset("gentle", 6, 4, 2) })
        presetActions.addView(actionButton(tr("Extended", "Расширенный")) { applyPreset("extended", 15, 8, 4) })
        distributeRow(presetActions)
        content.addView(presetActions)
        val savedPresetActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        savedPresetActions.addView(actionButton(tr("Save custom", "Сохранить")) { saveCustomPreset() })
        savedPresetActions.addView(actionButton(tr("Load custom", "Загрузить")) { loadCustomPreset() })
        distributeRow(savedPresetActions)
        content.addView(savedPresetActions)

        content.addView(sectionTitle(tr("Session setup", "Настройки сеанса")))
        heatLabelInput = textInput(tr("Heat phase label (optional)", "Название парной (необязательно)")).apply { setText(settingsPrefs.getString("heat_label", "")) }
        restLabelInput = textInput(tr("Rest phase label (optional)", "Название отдыха (необязательно)")).apply { setText(settingsPrefs.getString("rest_label", "")) }
        content.addView(heatLabelInput); content.addView(restLabelInput)
        content.addView(actionButton(tr("Save phase labels", "Сохранить названия этапов")) {
            val heatLabel = PhaseLabelPolicy.validate(heatLabelInput.text.toString())
            val restLabel = PhaseLabelPolicy.validate(restLabelInput.text.toString())
            if (heatLabel == null || restLabel == null) {
                statusLabel.text = tr(
                    "Labels must be 32 characters or fewer and cannot contain control characters.",
                    "Названия должны содержать не более 32 символов и не могут содержать управляющие символы."
                )
            } else {
                settingsPrefs.edit().putString("heat_label", heatLabel).putString("rest_label", restLabel).apply()
                updateTimer(sessionState.remainingMs)
                statusLabel.text = tr("Phase labels saved.", "Названия этапов сохранены.")
            }
        })
        heatInput = numberInput(tr("Heat minutes", "Минуты в парной"), heatMinutes.toString())
        restInput = numberInput(tr("Rest minutes", "Минуты отдыха"), restMinutes.toString())
        roundsInput = numberInput(tr("Rounds", "Заходы"), rounds.toString())
        content.addView(heatInput)
        content.addView(restInput)
        content.addView(roundsInput)
        content.addView(actionButton(tr("Apply settings", "Применить настройки")) { applySettings() })
        content.addView(sectionTitle(tr("Custom multi-phase session builder", "Конструктор многоэтапного сеанса")))
        val sequenceStore = CustomSessionSequenceStore(settingsPrefs)
        val sequenceNameInput = textInput(tr("Sequence name (up to 32 characters)", "Название последовательности (до 32 символов)"))
        val phaseTypeSpinner = accessibleSpinner(tr("Phase type", "Тип этапа")).apply {
            adapter = themedSpinnerAdapter(listOf(tr("Heat", "Парная"), tr("Rest", "Отдых")))
        }
        val phaseMinutesInput = numberInput(tr("Phase duration (1–60 minutes)", "Длительность этапа (1–60 минут)"), "5")
        val draftPhases = mutableListOf<CustomSessionPhase>()
        val draftLabel = TextView(this).apply {
            textSize = 14f
            setTextColor(secondaryTextColor)
            setPadding(4, 6, 4, 10)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 19) accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        val sequenceSpinner = accessibleSpinner(tr("Saved session sequence", "Сохранённая последовательность"))
        val sequencePreview = TextView(this).apply {
            textSize = 14f
            setTextColor(secondaryTextColor)
            setPadding(4, 6, 4, 10)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 19) accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        fun refreshSequenceChoices() {
            val saved = sequenceStore.all()
            sequenceSpinner.adapter = themedSpinnerAdapter(if (saved.isEmpty()) listOf(tr("No saved sequences", "Нет сохранённых последовательностей")) else saved.map { it.name })
            sequenceSpinner.isEnabled = saved.isNotEmpty()
            sequencePreview.text = saved.firstOrNull()?.preview().orEmpty()
        }
        fun refreshDraft() {
            draftLabel.text = if (draftPhases.isEmpty()) tr(
                "No phases added yet. Start with heat, then alternate rest and heat.",
                "Этапы пока не добавлены. Начните с парной, затем чередуйте отдых и парную."
            ) else draftPhases.mapIndexed { index, phase ->
                "${index + 1}. " + (if (phase.type == CustomPhaseType.HEAT) tr("Heat", "Парная") else tr("Rest", "Отдых")) +
                    " · ${phase.minutes} " + tr("min", "мин")
            }.joinToString("\n")
        }
        content.addView(sequenceNameInput)
        content.addView(phaseTypeSpinner)
        content.addView(phaseMinutesInput)
        content.addView(actionButton(tr("Add phase", "Добавить этап")) {
            try {
                val type = if (phaseTypeSpinner.selectedItemPosition == 0) CustomPhaseType.HEAT else CustomPhaseType.REST
                val minutes = phaseMinutesInput.text.toString().toIntOrNull() ?: throw IllegalArgumentException("Enter a phase duration.")
                require(minutes in 1..60) { "Each phase must be 1–60 minutes." }
                require(draftPhases.size < CustomSessionSequence.MAX_PHASES) { "A sequence can contain at most 12 phases." }
                require(draftPhases.lastOrNull()?.type != type) { "Alternate heat and rest phases." }
                require(draftPhases.isNotEmpty() || type == CustomPhaseType.HEAT) { "Start with a heat phase." }
                draftPhases += CustomSessionPhase(type, minutes)
                refreshDraft()
                phaseMinutesInput.setText("5")
            } catch (_: Exception) {
                statusLabel.text = tr(
                    "Phase not added. Enter 1–60 minutes, start with heat, alternate heat and rest, and use no more than 12 phases. Remove a phase if the sequence is full.",
                    "Этап не добавлен. Укажите 1–60 минут, начните с парной, чередуйте парную и отдых и добавьте не более 12 этапов. Если последовательность заполнена, удалите один этап."
                )
            }
        })
        content.addView(actionButton(tr("Remove last phase", "Удалить последний этап")) {
            if (draftPhases.isNotEmpty()) draftPhases.removeAt(draftPhases.lastIndex)
            refreshDraft()
        })
        content.addView(draftLabel)
        content.addView(actionButton(tr("Save encrypted sequence", "Сохранить зашифрованную последовательность")) {
            try {
                sequenceStore.save(CustomSessionSequence(sequenceNameInput.text.toString().trim(), draftPhases.toList()))
                sequenceNameInput.text.clear()
                draftPhases.clear()
                refreshDraft()
                refreshSequenceChoices()
                statusLabel.text = tr("Custom sequence saved securely on this device.", "Пользовательская последовательность безопасно сохранена на этом устройстве.")
            } catch (error: Exception) {
                statusLabel.text = tr(
                    "Sequence not saved. Use a name of 1–32 characters, add 2–12 alternating heat/rest phases starting with heat, and set each phase to 1–60 minutes. Up to 12 sequences can be saved.",
                    "Последовательность не сохранена. Используйте название длиной 1–32 символа, добавьте 2–12 чередующихся этапов, начиная с парной, и задайте для каждого 1–60 минут. Можно сохранить до 12 последовательностей."
                )
            }
        })
        refreshSequenceChoices()
        sequenceSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) { sequencePreview.text = "" }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                sequencePreview.text = sequenceStore.all().getOrNull(position)?.preview().orEmpty()
            }
        }
        content.addView(sequenceSpinner)
        content.addView(sequencePreview)
        content.addView(actionButton(tr("Use selected sequence", "Использовать выбранную последовательность")) {
            try {
                val sequence = sequenceStore.all().getOrNull(sequenceSpinner.selectedItemPosition)
                    ?: throw IllegalArgumentException("Select a saved sequence first.")
                if (sessionState.isRunning) pauseTimer()
                sessionState = SessionClock.createCustom(sequence)
                heatMinutes = sessionState.heatMinutes
                restMinutes = sessionState.restMinutes
                rounds = sessionState.rounds
                heatInput.setText(formatNumber(heatMinutes))
                restInput.setText(formatNumber(restMinutes))
                roundsInput.setText(formatNumber(rounds))
                sessionPrefs.edit().remove("completion_key").remove("completion_pending").apply()
                persistSessionState()
                updateTimer(sessionState.remainingMs)
                statusLabel.text = tr("Custom sequence ready. Press Start to begin.", "Последовательность готова. Нажмите «Старт».")
            } catch (error: Exception) {
                statusLabel.text = tr(
                    "Sequence could not be applied. Select a valid saved sequence, or save one first if the list is empty.",
                    "Не удалось применить последовательность. Выберите сохранённую последовательность или сначала сохраните её, если список пуст."
                )
            }
        })
        content.addView(actionButton(tr("Delete selected sequence", "Удалить выбранную последовательность")) {
            val sequence = sequenceStore.all().getOrNull(sequenceSpinner.selectedItemPosition)
            if (sequence == null) statusLabel.text = tr("No sequence selected.", "Последовательность не выбрана.")
            else android.app.AlertDialog.Builder(this)
                .setTitle(tr("Delete custom sequence?", "Удалить последовательность?"))
                .setMessage(sequence.name)
                .setNegativeButton(tr("Cancel", "Отмена"), null)
                .setPositiveButton(tr("Delete", "Удалить")) { _, _ ->
                    sequenceStore.delete(sequence.name)
                    refreshSequenceChoices()
                    statusLabel.text = tr("Custom sequence deleted.", "Пользовательская последовательность удалена.")
                }.show()
        })
        content.addView(sectionTitle(tr("Saved session profiles", "Сохранённые профили сеанса")))
        val profileStore = SessionProfileStore(settingsPrefs)
        val profileNameInput = textInput(tr("Profile name (up to 32 characters)", "Название профиля (до 32 символов)"), textSize = 15f)
        val profileSpinner = accessibleSpinner(tr("Saved session profile", "Сохранённый профиль"))
        fun refreshProfileChoices() {
            val names = profileStore.all().map { it.name }
            profileSpinner.adapter = themedSpinnerAdapter(if (names.isEmpty()) listOf(tr("No saved profiles", "Нет сохранённых профилей")) else names)
            profileSpinner.isEnabled = names.isNotEmpty()
        }
        refreshProfileChoices()
        content.addView(profileNameInput)
        content.addView(profileSpinner)
        content.addView(actionButton(tr("Save current profile", "Сохранить профиль")) {
            try {
                val name = profileNameInput.text.toString().trim()
                val heat = heatInput.text.toString().toIntOrNull() ?: throw IllegalArgumentException("Heat minutes are invalid")
                val rest = restInput.text.toString().toIntOrNull() ?: throw IllegalArgumentException("Rest minutes are invalid")
                val count = roundsInput.text.toString().toIntOrNull() ?: throw IllegalArgumentException("Round count is invalid")
                profileStore.save(SessionProfile(name, heat, rest, count))
                refreshProfileChoices()
                profileNameInput.text.clear()
                statusLabel.text = tr("Profile saved on this device.", "Профиль сохранён на этом устройстве.")
            } catch (e: Exception) {
                statusLabel.text = tr(
                    "Profile not saved. Use a name of 1–32 characters, heat/rest durations of 1–60 minutes, and 1–12 rounds. Up to 12 profiles can be saved.",
                    "Профиль не сохранён. Используйте название длиной 1–32 символа, задайте парную/отдых на 1–60 минут и 1–12 заходов. Можно сохранить до 12 профилей."
                )
            }
        })
        content.addView(actionButton(tr("Load selected profile", "Загрузить выбранный профиль")) {
            val profile = profileStore.all().getOrNull(profileSpinner.selectedItemPosition)
            if (profile == null) statusLabel.text = tr("Save a profile first.", "Сначала сохраните профиль.")
            else applyPreset(profile.name, profile.heatMinutes, profile.restMinutes, profile.rounds)
        })
        content.addView(actionButton(tr("Delete selected profile", "Удалить выбранный профиль")) {
            val profile = profileStore.all().getOrNull(profileSpinner.selectedItemPosition)
            if (profile == null) statusLabel.text = tr("No profile selected.", "Профиль не выбран.")
            else android.app.AlertDialog.Builder(this)
                .setTitle(tr("Delete profile?", "Удалить профиль?"))
                .setMessage(profile.name)
                .setNegativeButton(tr("Cancel", "Отмена"), null)
                .setPositiveButton(tr("Delete", "Удалить")) { _, _ ->
                    profileStore.delete(profile.name)
                    refreshProfileChoices()
                    statusLabel.text = tr("Profile deleted.", "Профиль удалён.")
                }.show()
        })
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Guided session prompts", "Подсказки по ходу сеанса")
            isChecked = settingsPrefs.getBoolean("guided_mode", false)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                settingsPrefs.edit().putBoolean("guided_mode", checked).apply()
                statusLabel.text = phaseStatus()
            }
        })
        content = settingsPage.second
        content.addView(sectionTitle(tr("Hydration", "Вода и восстановление")))
        content.addView(TextView(this).apply {
            text = tr("Use each rest interval to cool down and drink water. Avoid alcohol; leave the steam room if you feel unwell.", "Во время отдыха охладитесь и выпейте воды. Избегайте алкоголя; выйдите из парной, если почувствуете недомогание.")
            textSize = 15f
            setTextColor(secondaryTextColor)
            setPadding(4, 4, 4, 12)
        })
        content.addView(sectionTitle(tr("Alerts & reminders", "Сигналы и напоминания")))
        val alertPrefs = getSharedPreferences("banyatimer_alerts", MODE_PRIVATE)
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Background timer notifications", "Уведомления таймера в фоне")
            isChecked = alertPrefs.getBoolean("notifications_enabled", true)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                alertPrefs.edit().putBoolean("notifications_enabled", checked).apply() }
        })
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Cooling break reminders", "Напоминания об охлаждении")
            isChecked = ReminderPreferencesPolicy.isEnabled(
                if (alertPrefs.contains("cooling_reminders_enabled")) alertPrefs.getBoolean("cooling_reminders_enabled", true) else null,
                alertPrefs.getBoolean("reminders_enabled", true)
            )
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                alertPrefs.edit().putBoolean("cooling_reminders_enabled", checked).apply()
            }
        })
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Hydration reminders", "Напоминания о воде")
            isChecked = ReminderPreferencesPolicy.isEnabled(
                if (alertPrefs.contains("hydration_reminders_enabled")) alertPrefs.getBoolean("hydration_reminders_enabled", true) else null,
                alertPrefs.getBoolean("reminders_enabled", true)
            )
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                alertPrefs.edit().putBoolean("hydration_reminders_enabled", checked).apply()
            }
        })
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Sound alerts", "Звуковые сигналы")
            isChecked = alertPrefs.getBoolean("audio_enabled", true)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                alertPrefs.edit().putBoolean("audio_enabled", checked).apply() }
        })
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Vibration alerts", "Вибросигналы")
            isChecked = alertPrefs.getBoolean("vibration_enabled", true)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                alertPrefs.edit().putBoolean("vibration_enabled", checked).apply() }
        })
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Voice announcements", "Голосовые объявления")
            isChecked = alertPrefs.getBoolean("voice_enabled", false)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                alertPrefs.edit().putBoolean("voice_enabled", checked).apply() }
        })
        content.addView(actionButton(tr("Choose notification sound", "Выбрать звук уведомления")) {
            val picker = Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_NOTIFICATION)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, tr("Choose BanyaTimer alert sound", "Выберите звук BanyaTimer"))
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                val existing = alertPrefs.getString("custom_sound_uri", null)
                if (existing != null) putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, android.net.Uri.parse(existing))
            }
            try { startActivityForResult(picker, RINGTONE_REQUEST) }
            catch (_: Exception) { statusLabel.text = tr("The system sound picker is unavailable.", "Системный выбор звука недоступен.") }
        })
        content.addView(actionButton(tr("Use default notification sound", "Использовать стандартный звук")) {
            alertPrefs.edit().remove("custom_sound_uri").apply()
            statusLabel.text = tr("Default notification sound selected.", "Выбран стандартный звук уведомлений.")
        })
        content.addView(actionButton(tr("Notification permission & settings", "Разрешение и настройки уведомлений")) {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 5101)
            } else {
                val settingsIntent = if (Build.VERSION.SDK_INT >= 26) {
                    Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)
                } else {
                    Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName"))
                }
                try { startActivity(settingsIntent) }
                catch (_: Exception) { statusLabel.text = tr("Open Android Settings > Apps > BanyaTimer > Notifications.", "Откройте Настройки Android > Приложения > BanyaTimer > Уведомления.") }
            }
        })
        content.addView(TextView(this).apply {
            text = tr("Android notification-channel settings may override sound or vibration choices. Timer timing continues even when notifications are disabled.", "Настройки каналов уведомлений Android могут переопределять звук и вибрацию. Работа таймера продолжается даже при отключённых уведомлениях.")
            textSize = 12f
            setTextColor(secondaryTextColor)
        })
        content = environmentPage.second
        content.addView(sectionTitle(tr("Session environment & journal", "Условия и журнал сеанса")))
        content.addView(TextView(this).apply { text = tr("Do not keep a phone or tablet in a hot steam room to obtain readings. Use a purpose-built external thermometer for sustained monitoring.", "Не оставляйте телефон или планшет в горячей парной ради измерений. Для постоянного контроля используйте специальный внешний термометр."); textSize = 13f; setTextColor(secondaryTextColor); setPadding(4, 2, 4, 8) })
        temperatureInput = numberInput(tr("Temperature °C", "Температура °C"), "")
        temperatureInput.hint = tr("Temperature °C (manual)", "Температура °C (вручную)")
        content.addView(temperatureInput)
        content.addView(actionButton(tr("Save temperature", "Сохранить температуру")) { saveManualObservation("temperature", temperatureInput, "manual") })
        val sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        val ambientSensor = sensorManager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)
        if (ambientSensor != null) {
            content.addView(actionButton(tr("Read ambient sensor", "Считать датчик температуры")) {
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        sensorManager.unregisterListener(this)
                        ambientListener = null
                        val value = event.values.firstOrNull()
                        if (value == null || !TemperatureReadingPolicy.isValidCelsius(value)) {
                            statusLabel.text = tr(
                                "The built-in sensor returned an invalid or out-of-range value; nothing was saved.",
                                "Встроенный датчик вернул некорректное значение или значение вне диапазона; запись не сохранена."
                            )
                            return
                        }
                        store.recordObservation(sessionState.startedAtEpochMs.takeIf { it > 0L }, "temperature", String.format(Locale.US, "%.1f °C", value), "built-in ambient sensor")
                        statusLabel.text = tr(String.format(Locale.US, "Ambient reading saved: %.1f °C", value), String.format(Locale.US, "Показание сохранено: %.1f °C", value))
                        refreshHistory()
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                ambientListener = listener
                sensorManager.registerListener(listener, ambientSensor, SensorManager.SENSOR_DELAY_NORMAL)
                statusLabel.text = tr("Waiting for ambient sensor…", "Ожидание показаний датчика…")
            })
        } else {
            content.addView(TextView(this).apply { text = tr("No built-in ambient temperature sensor. Manual entry remains available.", "Встроенный датчик температуры воздуха не найден. Ручной ввод доступен."); textSize = 13f })
        }
        content.addView(actionButton(tr("Find Bluetooth thermometer", "Найти Bluetooth-термометр")) {
            startBleThermometerFlow()
        })
        content.addView(TextView(this).apply {
            text = tr(
                "Bluetooth support currently targets thermometers advertising the Bluetooth SIG Environmental Sensing Service (0x181A) and readable Temperature characteristic (0x2A6E). Proprietary devices may not be compatible.",
                "Bluetooth поддерживает термометры со стандартной службой Environmental Sensing (0x181A) и доступной характеристикой Temperature (0x2A6E). Устройства с закрытым протоколом могут быть несовместимы."
            )
            textSize = 12f
            setTextColor(secondaryTextColor)
        })
        content.addView(actionButton(tr("Temperature insights", "Анализ температуры")) {
            statusLabel.text = store.temperatureIntelligenceSummary(ru)
        })
        content.addView(TextView(this).apply {
            text = tr(
                "Insights describe your saved readings only. They are not safety thresholds or medical advice; temperature alone cannot determine whether a session is safe.",
                "Анализ описывает только сохранённые показания. Это не пороговые значения безопасности и не медицинская рекомендация; по одной температуре нельзя определить безопасность сеанса."
            )
            textSize = 12f
            setTextColor(secondaryTextColor)
        })
        val personalRangeTitle = sectionTitle(tr("Your personal reference range (°C)", "Ваш личный ориентировочный диапазон (°C)"))
        content.addView(personalRangeTitle)
        val savedLower = settingsPrefs.getFloat("temperature_reference_lower_c", Float.NaN)
        val savedUpper = settingsPrefs.getFloat("temperature_reference_upper_c", Float.NaN)
        val lowerRangeInput = numberInput(tr("Lower °C", "Нижняя граница °C"), if (savedLower.isFinite()) savedLower.toString() else "")
        val upperRangeInput = numberInput(tr("Upper °C", "Верхняя граница °C"), if (savedUpper.isFinite()) savedUpper.toString() else "")
        val decimalInputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
        lowerRangeInput.inputType = decimalInputType
        upperRangeInput.inputType = decimalInputType
        content.addView(lowerRangeInput)
        content.addView(upperRangeInput)
        content.addView(actionButton(tr("Save personal range", "Сохранить личный диапазон")) {
            val lower = lowerRangeInput.text.toString().trim().replace(',', '.').toFloatOrNull()
            val upper = upperRangeInput.text.toString().trim().replace(',', '.').toFloatOrNull()
            val band = if (lower != null && upper != null) PersonalTemperatureBand(lower, upper) else null
            if (band == null || !band.isValid()) {
                statusLabel.text = tr("Enter two valid values between -30 and 100 °C; lower must be below upper.", "Введите две корректные величины от -30 до 100 °C; нижняя граница должна быть меньше верхней.")
            } else {
                settingsPrefs.edit().putFloat("temperature_reference_lower_c", lower!!).putFloat("temperature_reference_upper_c", upper!!).apply()
                val position = PersonalTemperatureBandPolicy.classify(store.latestTemperatureCelsius(), band)
                statusLabel.text = trFormat("Personal comparison: %1\$s\n%2\$s\nThis compares only with your own reference values; it is not a safety or medical assessment.", "Личное сравнение: %1\$s\n%2\$s\nЭто сравнение только с вашими значениями, а не оценка безопасности или медицинская рекомендация.", PersonalTemperatureBandPolicy.describe(position, ru), store.latestTemperatureReadingContext(ru))
            }
        })
        content.addView(actionButton(tr("Compare latest reading", "Сравнить последнее показание")) {
            val lower = settingsPrefs.getFloat("temperature_reference_lower_c", Float.NaN)
            val upper = settingsPrefs.getFloat("temperature_reference_upper_c", Float.NaN)
            val band = PersonalTemperatureBand(lower, upper)
            val position = PersonalTemperatureBandPolicy.classify(store.latestTemperatureCelsius(), band)
            statusLabel.text = trFormat("%1\$s\n%2\$s\nPersonal comparison only—not a safety assessment or medical advice.", "%1\$s\n%2\$s\nТолько личное сравнение, не оценка безопасности и не медицинская рекомендация.", PersonalTemperatureBandPolicy.describe(position, ru), store.latestTemperatureReadingContext(ru))
        })
        content.addView(actionButton(tr("Clear personal range", "Очистить личный диапазон")) {
            settingsPrefs.edit().remove("temperature_reference_lower_c").remove("temperature_reference_upper_c").apply()
            lowerRangeInput.text.clear()
            upperRangeInput.text.clear()
            statusLabel.text = tr("Personal reference range cleared.", "Личный ориентировочный диапазон очищен.")
        })
        content.addView(TextView(this).apply {
            text = tr(
                "This optional range is defined by you. BanyaTimer does not recommend a temperature range or determine whether conditions are safe.",
                "Этот необязательный диапазон задаёте вы сами. BanyaTimer не рекомендует температурные диапазоны и не определяет безопасность условий."
            )
            textSize = 12f
            setTextColor(secondaryTextColor)
        })
        humidityInput = numberInput(tr("Humidity %", "Влажность %"), "")
        humidityInput.hint = tr("Humidity % (manual)", "Влажность % (вручную)")
        content.addView(humidityInput)
        content.addView(actionButton(tr("Save humidity", "Сохранить влажность")) { saveManualObservation("humidity", humidityInput, "manual") })
        notesInput = textInput(tr("Session notes", "Заметки о сеансе"), singleLine = false, minLines = 2, maxLines = 4, textSize = 15f)
        content.addView(notesInput)
        content.addView(actionButton(tr("Save note", "Сохранить заметку")) {
            val note = notesInput.text.toString().trim()
            if (note.isBlank()) statusLabel.text = tr("Enter a note first.", "Сначала введите заметку.") else {
                store.recordObservation(sessionState.startedAtEpochMs.takeIf { it > 0L }, "note", note.take(2000), "user")
                notesInput.text.clear()
                statusLabel.text = tr("Session note saved.", "Заметка сохранена.")
                refreshHistory()
            }
        })
        content.addView(actionButton(tr("Record venik use", "Отметить использование веника")) {
            store.recordObservation(sessionState.startedAtEpochMs.takeIf { it > 0L }, "venik", "used", "user")
            statusLabel.text = tr("Venik activity recorded.", "Использование веника записано.")
            refreshHistory()
        })
        content = settingsPage.second
        content.addView(sectionTitle(tr("Appearance, language & accessibility", "Внешний вид, язык и доступность")))
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Use Russian language", "Использовать русский язык")
            isChecked = ru
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                settingsPrefs.edit().putString("language", if (checked) "ru" else "en").apply()
                buildScreen(); refreshHistory(); updateTimer(sessionState.remainingMs)
            }
        })
        val themeSpinner = accessibleSpinner(tr("Colour theme", "Цветовая тема"))
        themeSpinner.adapter = themedSpinnerAdapter(listOf(tr("Light", "Светлая"), tr("Dark", "Тёмная"), tr("Forest", "Лесная")))
        themeSpinner.setSelection(when (themeName) { "dark" -> 1; "forest" -> 2; else -> 0 })
        themeSpinner.contentDescription = tr("Colour theme", "Цветовая тема")
        themeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val next = when (position) { 1 -> "dark"; 2 -> "forest"; else -> "light" }
                if (settingsPrefs.getString("theme", "light") != next) {
                    settingsPrefs.edit().putString("theme", next).apply()
                    buildScreen(); refreshHistory(); updateTimer(sessionState.remainingMs)
                }
            }
        }
        content.addView(themeSpinner)
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Large countdown display", "Крупный таймер")
            isChecked = settingsPrefs.getBoolean("large_countdown", false)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                settingsPrefs.edit().putBoolean("large_countdown", checked).apply()
                if (Build.VERSION.SDK_INT >= 26) {
                    timerLabel.setAutoSizeTextTypeUniformWithConfiguration(
                        32,
                        if (checked) 76 else 54,
                        2,
                        android.util.TypedValue.COMPLEX_UNIT_SP
                    )
                } else {
                    timerLabel.textSize = if (checked) 76f else 54f
                }
            }
        })
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Haptic feedback for controls", "Тактильный отклик кнопок")
            isChecked = settingsPrefs.getBoolean("haptics_enabled", true)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                settingsPrefs.edit().putBoolean("haptics_enabled", checked).apply() }
        })
        content.addView(sectionTitle(tr("Display & alert controls", "Экран и громкость сигналов")))
        val displayPrefs = getSharedPreferences("banyatimer_display", MODE_PRIVATE)
        content.addView(Switch(this).apply {
            minHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
            setTextColor(primaryTextColor)
            text = tr("Keep screen awake during a running session", "Не выключать экран во время сеанса")
            isChecked = displayPrefs.getBoolean("keep_awake", true)
            setOnCheckedChangeListener { control, checked ->
                if (settingsPrefs.getBoolean("haptics_enabled", true)) control.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                displayPrefs.edit().putBoolean("keep_awake", checked).apply(); updateKeepScreenOn() }
        })
        val alertVolumePrefs = getSharedPreferences("banyatimer_alerts", MODE_PRIVATE)
        val alertVolumeLabel = TextView(this).apply {
            setTextColor(primaryTextColor)
            textSize = 14f
            contentDescription = tr("BanyaTimer alert volume", "Громкость сигналов BanyaTimer")
        }
        fun renderAlertVolume(value: Int) {
            val safe = AlertVolumePolicy.normalize(value)
            alertVolumeLabel.text = tr("BanyaTimer alert volume: $safe%", "Громкость сигналов BanyaTimer: $safe%")
        }
        val alertVolumeSlider = android.widget.SeekBar(this).apply {
            max = 100
            progress = AlertVolumePolicy.normalize(alertVolumePrefs.getInt("volume_percent", AlertVolumePolicy.DEFAULT_PERCENT))
            contentDescription = tr("Independent BanyaTimer alert volume", "Независимая громкость сигналов BanyaTimer")
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    alertVolumePrefs.edit().putInt("volume_percent", AlertVolumePolicy.normalize(progress)).apply()
                    renderAlertVolume(progress)
                }
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {
                    if (settingsPrefs.getBoolean("haptics_enabled", true)) seekBar?.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                }
            })
        }
        renderAlertVolume(alertVolumeSlider.progress)
        content.addView(alertVolumeLabel)
        content.addView(alertVolumeSlider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        content.addView(actionButton(tr("Test alert volume", "Проверить громкость сигнала")) {
            val uri = alertVolumePrefs.getString("custom_sound_uri", null)?.let { runCatching { android.net.Uri.parse(it) }.getOrNull() }
            TimerAlertAudio.play(this, uri, alertVolumePrefs.getInt("volume_percent", AlertVolumePolicy.DEFAULT_PERCENT))
        })
        content.addView(actionButton(tr("Open Android sound settings", "Открыть настройки звука Android")) {
            try { startActivity(Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)) }
            catch (_: Exception) { statusLabel.text = tr("Open device Settings to adjust system volume.", "Откройте настройки устройства, чтобы изменить системную громкость.") }
        })
        content.addView(TextView(this).apply {
            text = tr("This slider adjusts BanyaTimer's own alert and voice output. Android's system volume, hardware mute and Do Not Disturb can still limit or silence playback.", "Этот ползунок регулирует собственную громкость сигналов и голосовых объявлений BanyaTimer. Системная громкость Android, аппаратное отключение звука и режим «Не беспокоить» по-прежнему могут ограничивать или отключать воспроизведение.")
            textSize = 12f
            setTextColor(secondaryTextColor)
        })
        content.addView(actionButton(tr("Device compatibility report", "Отчёт о совместимости устройства")) { showInfo(tr("Device compatibility", "Совместимость устройства"), DeviceDiagnostics.buildReport(this)) })
        content.addView(actionButton(tr("How does BanyaTimer process your Data?", "Как БаняТаймер обрабатывает ваши данные?")) {
            showInfo(tr("How does BanyaTimer process your Data?", "Как БаняТаймер обрабатывает ваши данные?"), privacyNoticeText())
        })
        content.addView(ImageView(this).apply {
            setImageResource(R.drawable.wcag_22_aa_gold)
            contentDescription = tr(
                "WCAG 2.2 AA reference logo. Owner-led self-assessment is in progress; conformance is not yet claimed.",
                "Логотип стандарта WCAG 2.2 AA. Самооценка владельцем приложения продолжается; соответствие пока не заявляется."
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            layoutParams = LinearLayout.LayoutParams(
                (184 * resources.displayMetrics.density).toInt(),
                (92 * resources.displayMetrics.density).toInt()
            ).apply { gravity = Gravity.CENTER; topMargin = (12 * resources.displayMetrics.density).toInt() }
        })
        content.addView(TextView(this).apply {
            text = tr("WCAG 2.2 AA · owner-led self-assessment in progress", "WCAG 2.2 AA · самооценка владельцем приложения продолжается")
            textSize = 12f
            setTextColor(secondaryTextColor)
            gravity = Gravity.CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        })
        content.addView(actionButton(tr("Accessibility statement · WCAG 2.2 AA", "Заявление о доступности · WCAG 2.2 AA")) {
            showInfo(tr("Accessibility statement", "Заявление о доступности"), accessibilityStatementText())
        })
        content = historyPage.second
        content.addView(sectionTitle(tr("Session statistics", "Статистика сеансов")))
        val analyticsLabel = TextView(this).apply {
            textSize = 14f
            setTextColor(secondaryTextColor)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 19) accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        content.addView(analyticsLabel)
        content.addView(actionButton(tr("Refresh statistics", "Обновить статистику")) { analyticsLabel.text = store.analytics(ru) })
        content.addView(sectionTitle(tr("Recent sessions & calendar", "Последние сеансы и календарь")))
        val calendarLabel = TextView(this).apply { textSize = 13f; setTextColor(secondaryTextColor); text = store.calendarDays().joinToString("\n").ifBlank { tr("No calendar entries yet.", "Записей календаря пока нет.") } }
        content.addView(calendarLabel)
        val monthSummaryLabel = TextView(this).apply {
            textSize = 13f
            setTextColor(secondaryTextColor)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 19) accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        fun updateCalendarMonthSummary(year: Int, month: Int) {
            val start = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.YEAR, year)
                set(java.util.Calendar.MONTH, month)
                set(java.util.Calendar.DAY_OF_MONTH, 1)
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val end = (start.clone() as java.util.Calendar).apply { add(java.util.Calendar.MONTH, 1) }
            val locale = if (ru) Locale.forLanguageTag("ru") else Locale.ENGLISH
            val monthTitle = java.text.SimpleDateFormat("LLLL yyyy", locale).format(start.time)
            monthSummaryLabel.text = monthTitle + "\n" + CalendarMonthSummaryFormatter.format(
                store.calendarMonthSummary(start.timeInMillis, end.timeInMillis), ru
            )
        }
        content.addView(monthSummaryLabel)
        val selectedDayLabel = TextView(this).apply {
            textSize = 13f
            setTextColor(secondaryTextColor)
            text = tr("Select a date to view sessions.", "Выберите дату, чтобы увидеть сеансы.")
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= 19) accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        val monthCalendar = android.widget.CalendarView(this)
        monthCalendar.contentDescription = tr("Session calendar", "Календарь сеансов")
        val today = java.util.Calendar.getInstance()
        updateCalendarMonthSummary(today.get(java.util.Calendar.YEAR), today.get(java.util.Calendar.MONTH))
        monthCalendar.setOnDateChangeListener { _, year, month, day ->
            updateCalendarMonthSummary(year, month)
            val start = java.util.Calendar.getInstance().apply { set(year, month, day, 0, 0, 0); set(java.util.Calendar.MILLISECOND, 0) }
            val end = (start.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, 1) }
            val entries = store.sessionsForDay(start.timeInMillis, end.timeInMillis)
            selectedDayLabel.text = if (entries.isEmpty()) tr("No sessions on this date.", "В этот день сеансов нет.") else entries.joinToString("\n")
        }
        content.addView(monthCalendar)
        content.addView(selectedDayLabel)
        val searchInput = textInput(tr("Search by date (YYYY-MM-DD), timestamp or round count", "Поиск по дате (ГГГГ-ММ-ДД), времени или числу заходов"), textSize = 14f)
        content.addView(searchInput)
        content.addView(actionButton(tr("Search sessions", "Найти сеансы")) {
            refreshHistory(searchInput.text.toString())
            statusLabel.text = tr("Search complete.", "Поиск завершён.")
        })
        val deleteSessionSpinner = accessibleSpinner(tr("Completed session to delete", "Завершённый сеанс для удаления"))
        var deletableSessions = emptyList<Pair<Long, String>>()
        fun refreshDeletableSessions() {
            deletableSessions = store.recentSessionChoices()
            val labels = if (deletableSessions.isEmpty()) {
                listOf(tr("No completed sessions to delete", "Нет завершённых сеансов для удаления"))
            } else deletableSessions.map { it.second }
            deleteSessionSpinner.adapter = themedSpinnerAdapter(labels)
            deleteSessionSpinner.isEnabled = deletableSessions.isNotEmpty()
        }
        refreshDeletableSessions()
        content.addView(deleteSessionSpinner)
        content.addView(actionButton(tr("Delete selected session", "Удалить выбранный сеанс")) {
            val selected = deletableSessions.getOrNull(deleteSessionSpinner.selectedItemPosition)
            if (selected == null) {
                statusLabel.text = tr("No completed session selected.", "Завершённый сеанс не выбран.")
            } else {
                android.app.AlertDialog.Builder(this)
                    .setTitle(tr("Delete this session and its records?", "Удалить этот сеанс и связанные записи?"))
                    .setMessage(selected.second + "\n\n" + tr(
                        "This removes the selected session, its phase events and its journal entries from this device. Export a backup first if needed.",
                        "Будут удалены выбранный сеанс, его события этапов и записи журнала на этом устройстве. При необходимости сначала создайте резервную копию."
                    ))
                    .setNegativeButton(tr("Cancel", "Отмена"), null)
                    .setPositiveButton(tr("Delete", "Удалить")) { _, _ ->
                        if (store.deleteSession(selected.first)) {
                            refreshHistory(searchInput.text.toString())
                            refreshDeletableSessions()
                            statusLabel.text = tr("Session and linked records deleted.", "Сеанс и связанные записи удалены.")
                        } else statusLabel.text = tr("The selected session was not found.", "Выбранный сеанс не найден.")
                    }.show()
            }
        })
        content.addView(actionButton(tr("Export CSV", "Экспорт CSV")) { requestExport("text/csv", "banyatimer-sessions.csv") })
        content.addView(actionButton(tr("Export JSON", "Экспорт JSON")) { requestExport("application/json", "banyatimer-sessions.json") })
        content.addView(actionButton(tr("Create local backup", "Создать локальную резервную копию")) { requestExport("application/json", "banyatimer-backup.json", true) })
        content.addView(actionButton(tr("Restore local backup", "Восстановить резервную копию")) { requestRestore() })
        content.addView(actionButton(tr("Session report", "Отчёт о сеансах")) { showInfo(tr("Session report", "Отчёт о сеансах"), store.sessionReport(ru)) })
        content.addView(actionButton(tr("Report a selected session", "Отчёт по выбранному сеансу")) {
            val candidates = store.sessionComparisonCandidates()
            if (candidates.isEmpty()) {
                showInfo(tr("Session report", "Отчёт о сеансах"), tr("No saved sessions yet.", "Сохранённых сеансов пока нет."))
            } else {
                val dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, if (ru) Locale.forLanguageTag("ru") else Locale.ENGLISH)
                val labels = candidates.map { "${dateFormat.format(Date(it.startedAtEpochMs))} · ${it.completedRounds} " + tr("rounds", "заходов") }
                android.app.AlertDialog.Builder(this)
                    .setTitle(tr("Choose a session", "Выберите сеанс"))
                    .setItems(labels.toTypedArray()) { _, index ->
                        val selected = candidates[index]
                        showInfo(tr("Session report", "Отчёт о сеансах"), store.sessionReport(selected.startedAtEpochMs, ru))
                    }.show()
            }
        })
        content.addView(actionButton(tr("Personal records", "Личные рекорды")) { showInfo(tr("Personal records", "Личные рекорды"), store.personalRecords(ru)) })
        content.addView(actionButton(tr("Compare last two sessions", "Сравнить два последних сеанса")) { showInfo(tr("Session comparison", "Сравнение сеансов"), store.compareRecentSessions(ru)) })
        content.addView(actionButton(tr("Compare selected sessions", "Сравнить выбранные сеансы")) {
            val candidates = store.sessionComparisonCandidates()
            if (candidates.size < 2) {
                showInfo(tr("Session comparison", "Сравнение сеансов"), tr("Record at least two sessions to compare them.", "Запишите как минимум два сеанса для сравнения."))
            } else {
                val dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, if (ru) Locale.forLanguageTag("ru") else Locale.ENGLISH)
                val labels = candidates.map { "${dateFormat.format(Date(it.startedAtEpochMs))} · ${it.completedRounds} " + tr("rounds", "заходов") }
                android.app.AlertDialog.Builder(this)
                    .setTitle(tr("Choose the first session", "Выберите первый сеанс"))
                    .setItems(labels.toTypedArray()) { _, firstIndex ->
                        val remaining = candidates.indices.filter { it != firstIndex }
                        val secondLabels = remaining.map { labels[it] }
                        android.app.AlertDialog.Builder(this)
                            .setTitle(tr("Choose the second session", "Выберите второй сеанс"))
                            .setItems(secondLabels.toTypedArray()) { _, secondIndex ->
                                val first = candidates[firstIndex]
                                val second = candidates[remaining[secondIndex]]
                                showInfo(tr("Session comparison", "Сравнение сеансов"), store.compareSessions(first.startedAtEpochMs, second.startedAtEpochMs, ru))
                            }.show()
                    }.show()
            }
        })
        content.addView(actionButton(tr("Round-by-round history", "История по заходам")) { showInfo(tr("Round-by-round history", "История по заходам"), store.roundHistory(ru).joinToString("\n").ifBlank { tr("No phase events recorded yet.", "События этапов пока не записаны.") }) })
        content.addView(actionButton(tr("Check database integrity", "Проверить целостность базы")) { showInfo(tr("Database integrity", "Целостность базы"), store.integrityReport(ru, sessionState.startedAtEpochMs.takeIf { it > 0L })) })
        content.addView(actionButton(tr("Local storage usage", "Использование памяти")) { showInfo(tr("Local storage", "Локальное хранилище"), store.storageUsage(ru)) })
        content.addView(actionButton(tr("Clear all session data", "Удалить все данные сеансов")) {
            android.app.AlertDialog.Builder(this).setTitle(tr("Clear session data?", "Удалить данные сеансов?"))
                .setMessage(tr("This permanently deletes session history, round events and journal entries on this device. Export a backup first if you need to keep them.", "Это навсегда удалит историю сеансов, события заходов и записи журнала на этом устройстве. Сначала экспортируйте данные, если хотите их сохранить."))
                .setNegativeButton(tr("Cancel", "Отмена"), null)
                .setPositiveButton(tr("Delete", "Удалить")) { _, _ -> store.clearHistory(); refreshHistory(); statusLabel.text = tr("Local session data cleared.", "Локальные данные сеансов удалены.") }.show()
        })
        content.addView(TextView(this).apply { text = tr("Session dates are shown chronologically. Search accepts a date timestamp fragment or round count.", "Даты сеансов показаны в хронологическом порядке. Поиск поддерживает фрагмент временной метки или число заходов."); textSize = 12f; setTextColor(secondaryTextColor) })
        historyLabel = TextView(this).apply {
            textSize = 14f
            setTextColor(secondaryTextColor)
            setPadding(4, 4, 4, 20)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        content.addView(historyLabel)
    }

    private fun selectPage(destination: String, pages: Map<String, ScrollView>, buttons: Map<String, Button>) {
        val selected = if (destination in pages) destination else "home"
        pages.forEach { (name, page) -> page.visibility = if (name == selected) View.VISIBLE else View.GONE }
        buttons.forEach { (name, button) ->
            val isCurrentDestination = name == selected
            button.isSelected = isCurrentDestination
            button.setTextColor(
                if (isCurrentDestination) ThemeContrastPolicy.bestForeground(accentColor, 0xFFFFFFFF.toInt(), backgroundColor)
                else secondaryTextColor
            )
            button.background = RippleDrawable(
                android.content.res.ColorStateList.valueOf(if (darkTheme) 0x446B4537 else 0x334C2B20),
                roundedSurface(if (isCurrentDestination) accentColor else surfaceColor, if (isCurrentDestination) accentColor else 0x00000000, 15f),
                null
            )
            // Selection is communicated through text weight as well as colour and spoken state.
            button.typeface = if (isCurrentDestination) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            button.contentDescription = AccessibilitySemanticsPolicy.navigationContentDescription(
                button.text.toString(),
                isCurrentDestination,
                tr("Selected: ", "Выбрано: ")
            )
            if (Build.VERSION.SDK_INT >= 30) {
                button.stateDescription = AccessibilitySemanticsPolicy.navigationStateDescription(
                    isCurrentDestination,
                    tr("Current section", "Текущий раздел")
                )
            }
        }
    }

    private fun privacyNoticeText(): String = if (ru) """
Как БаняТаймер обрабатывает ваши данные?
Версия приложения: 1.0.0 · Последняя проверка: 13 декабря 2026 г.

Кратко
БаняТаймер работает офлайн и не требует учётной записи. Приложение не содержит рекламы, SDK аналитики или поведенческого отслеживания, не запрашивает разрешение на доступ в Интернет и не отправляет ваши записи владельцу приложения или на удалённый сервер.

Информация, которая может храниться на устройстве
• Настройки таймера, выбранный язык, тема, параметры уведомлений и отображения.
• Профили сеансов, пользовательские последовательности этапов и состояние активного таймера.
• Даты завершённых сеансов, число заходов и события этапов.
• Заметки, записи температуры и влажности, а также сведения об использовании веника.
• Локальные диагностические сведения о версии приложения, характеристиках экрана, состоянии уведомлений и ограничениях фоновой работы.

Локальное хранение и защита
История сеансов, наблюдения и события этапов хранятся в локальной базе SQLite в закрытом хранилище приложения. Общие настройки находятся в закрытых настройках Android. Состояние таймера, сохранённые профили, пользовательские последовательности и введённые значения наблюдений защищаются AES-256-GCM с использованием ключей Android Keystore. Метаданные наблюдений, временные метки, записи завершённых сеансов, события этапов и общие настройки не шифруются отдельным ключом приложения и полагаются на изоляцию Android для приложения. Это не сквозное шифрование.

Разрешения и функции устройства
• Уведомления — необязательные локальные сигналы таймера и напоминания.
• Вибрация — тактильная обратная связь и сигналы, если они включены.
• Bluetooth — разрешения запрашиваются только при запуске вами поиска совместимого внешнего термометра. На Android 6–11 платформа может требовать разрешение местоположения для BLE-сканирования; приложение не использует его для определения или сохранения вашего местоположения.
• Встроенный датчик температуры воздуха используется только при наличии соответствующего датчика на устройстве; разрешение не требуется. Температура батареи или процессора не используется как температура помещения.
• После перезагрузки устройства локальный сигнал таймера восстанавливается.
• Голосовые объявления передают короткий текст этапа и захода выбранному системному движку Android Text-to-Speech. Сетевое поведение этого движка зависит от его собственной реализации и настроек.

Копирование, экспорт, резервное копирование и удаление
Экспорт CSV/JSON и резервное копирование выполняются только по вашему действию через системный выбор файлов Android. После сохранения или передачи экспортированный файл находится вне контроля приложения. Восстановление заменяет текущие записи только после подтверждения и проверки данных. Вы можете удалить всю историю сеансов, отдельный сеанс и связанные с ним записи в приложении. Экспортированные файлы необходимо удалять отдельно. Очистка данных приложения или его удаление удаляет локальные данные приложения.

Срок хранения и контакт
Записи остаются на вашем устройстве до тех пор, пока вы не удалите их, не очистите данные приложения или не удалите приложение.

Разработчик и поддержка
Имя: Er. Tapan Jatakia (C. Eng.)
Электронная почта (Россия): ertapanjatakia@yandex.com
Электронная почта (другие регионы): tapan_ditu_17.20@outlook.com
Телефон: +91 9664332984
Веб-сайт: https://linktr.ee/ertapanjatakia

Контакт по вопросам конфиденциальности
Ответственный за вопросы конфиденциальности: Er. Tapan Jatakia (C. Eng.)
Электронная почта: cyber.litigation.advisor@gmail.com
Телефон: +91 9664332984
Веб-сайт: https://linktr.ee/ertapanjatakia

По вопросам обработки данных или настоящего уведомления свяжитесь с ответственным за вопросы конфиденциальности.
""" .trimIndent() else """
How does BanyaTimer process your Data?
App version: 1.0.0 · Last reviewed: 13 December 2026

In brief
BanyaTimer works offline and does not require an account. The app contains no advertising, analytics SDK or behavioural tracking, does not request Internet permission, and does not send your records to the app owner or a remote server.

Information that may be stored on your device
• Timer settings, selected language, theme, notification and display preferences.
• Session profiles, custom phase sequences and active-timer state.
• Completed-session dates, round counts and phase events.
• Notes, temperature and humidity observations, and venik-use entries.
• Local compatibility diagnostics such as app version, display characteristics, notification state and background-delivery restrictions.

Local storage and protection
Session history, observations and phase events are stored in a local SQLite database in the app-private sandbox. General preferences are held in Android app-private preferences. Active timer state, saved profiles, custom sequences and user-entered observation values are protected with AES-256-GCM using keys held by Android Keystore. Observation metadata, timestamps, completed-session records, phase events and general preferences are not separately encrypted with an app-managed key; they rely on Android's app sandbox. This is not end-to-end encryption.

Permissions and device features
• Notifications are optional local timer and reminder alerts.
• Vibration is used for enabled tactile feedback and alerts.
• Bluetooth permissions are requested only when you start a search for a compatible external thermometer. On Android 6–11, the platform may require location permission for BLE scanning; the app does not use that permission to determine or store your location.
• A built-in ambient-temperature sensor is used only when the device exposes one; no permission is required. Battery/CPU temperature is never treated as room temperature.
• A local timer alarm is re-armed after device reboot.
• Voice announcements send short phase and round text to the Android Text-to-Speech engine selected on your device; that engine's network behaviour depends on its own implementation and settings.

Copying, exports, backups and deletion
CSV/JSON export and backup happen only when you choose them through Android's document picker. Once saved or shared, exported files are outside the app's control. Restore replaces current records only after confirmation and validation. You can delete all session history or an individual session and its linked records in the app. Exported files must be deleted separately. Clearing app data or uninstalling the app removes its local app data.

Retention and contact
Records remain on your device until you delete them, clear app data or uninstall the app.

Developer and support
Name: Er. Tapan Jatakia (C. Eng.)
Email (Russia): ertapanjatakia@yandex.com
Email (other regions): tapan_ditu_17.20@outlook.com
Phone: +91 9664332984
Website: https://linktr.ee/ertapanjatakia

Privacy contact
Privacy contact: Er. Tapan Jatakia (C. Eng.)
Email: cyber.litigation.advisor@gmail.com
Phone: +91 9664332984
Website: https://linktr.ee/ertapanjatakia

For questions about data handling or this notice, contact the privacy contact above.
""".trimIndent()
    private fun accessibilityStatementText(): String = if (ru) """
Заявление о доступности
Приложение: БаняТаймер для Android · Версия 1.0.0
Стандарт оценки: Руководство по доступности веб-контента WCAG 2.2, уровень AA
Дата заявления: 13 декабря 2026 г.

Наше обязательство
Мы стремимся сделать БаняТаймер удобным для людей с различными потребностями в доступности. Доступность является постоянной частью проектирования, разработки и тестирования. WCAG 2.2 уровня AA используется как ориентир для проектирования и оценки. Изображение стандарта является справочным знаком и не означает, что W3C или WAI проверили, одобрили или сертифицировали приложение.

Статус оценки соответствия
Владелец приложения проводит физическую проверку на устройствах и самостоятельную оценку применимых критериев WCAG 2.2 AA. Результаты фиксируются по мере проверки. Заявление о соответствии будет опубликовано только после завершения оценки и документирования результатов для поддерживаемых конфигураций Android и устройств. До этого момента настоящее заявление описывает текущие меры и процесс оценки, но не заявляет о завершённом соответствии или сертификации.

Реализованные меры доступности
• Четыре постоянных основных раздела: Главная, История, Условия и Настройки; навигация расположена внутри приложения отдельно от системной навигации Android.
• Кнопки, переключатели, числовые и текстовые поля, а также элементы выбора имеют минимальную высоту около 52 dp; масштабирование системного текста Android не отключается.
• Поля ввода имеют локализованные подсказки и сохраняют доступные имена после ввода; элементы выбора и навигация предоставляют понятные подписи и объявляют выбранное состояние.
• Основные разделы имеют названия областей доступности на поддерживаемых версиях Android; заголовки разделов размечены семантически.
• Обновления статуса, результаты календаря, предварительный просмотр пользовательских последовательностей и статистика используют ненавязчивые объявления. Завершение поиска объявляется без чтения всего списка истории. При получении фокуса таймер сообщает текущее оставшееся время, не объявляя каждую секунду.
• Автоматические регрессионные тесты контрастности охватывают основной и вторичный текст, а также акцентные цвета встроенных тем.

Тестирование и текущая проверка
Физическая проверка TalkBack, порядка и видимости фокуса, крупного системного текста, альбомной ориентации, планшетных макетов, виджета и плитки быстрых настроек проводится в рамках оценки владельцем приложения. Автоматические тесты контрастности дополняют, но не заменяют практическую проверку. Поведение системных элементов — выбора файлов, Bluetooth, уведомлений и синтеза речи — может различаться в зависимости от версии Android и производителя устройства.

Известные ограничения
Системные интерфейсы Android и сторонние приложения, открываемые для выбора файлов, передачи данных или синтеза речи, контролируются соответствующими платформами и поставщиками. Поведение вспомогательных технологий может различаться в зависимости от версии Android, устройства и используемой функции доступности.

Сообщить о барьере доступности
Пожалуйста, укажите затронутый экран или элемент, шаги воспроизведения, ожидаемый и фактический результат, модель устройства, версию Android, язык и используемую вспомогательную технологию. Не включайте конфиденциальные персональные данные.

Контакт по вопросам доступности
Имя: Er. Tapan Jatakia (C. Eng.)
Электронная почта: cyber.litigation.advisor@gmail.com
Телефон: +91 9664332984
Веб-сайт: https://linktr.ee/ertapanjatakia

Справочный материал
W3C — Руководство по доступности веб-контента (WCAG) 2.2: https://www.w3.org/TR/WCAG22/
""" .trimIndent() else """
Accessibility Statement
App: BanyaTimer for Android · Version 1.0.0
Evaluation standard: Web Content Accessibility Guidelines (WCAG) 2.2, Level AA
Statement date: 13 December 2026

Our commitment
We aim to make BanyaTimer usable by people with different access needs. Accessibility is an ongoing design, engineering and testing activity. We use WCAG 2.2 Level AA as a design and evaluation target. The reference graphic is provided for information; it does not mean that W3C or WAI has reviewed, approved or certified the app.

Conformance assessment status
The app owner is conducting physical-device acceptance testing and an owner-led assessment of applicable WCAG 2.2 AA criteria. Findings are being recorded as the assessment progresses. A conformance claim will be published only after the evaluation has been completed and its results documented across supported Android and device configurations. Until then, this statement describes current measures and the assessment process; it does not claim completed conformance or certification.

Current accessibility measures
• Four persistent primary destinations: Home, History, Environment and Settings. Navigation is positioned within the app content, separately from Android system navigation controls.
• Buttons, switches, numeric/free-form text fields and selection controls have a minimum height of approximately 52 dp; Android system font scaling remains enabled.
• Text fields expose localized hints and retain accessible names after entry; selection controls and navigation expose localized labels and selected state.
• Primary destinations expose named accessibility panes on supported Android versions; section headings are marked semantically.
• Status updates, calendar results, custom-sequence previews and statistics use polite accessibility announcements. Search completion is announced without reading the entire history list. The countdown exposes its current remaining-time value when focused and is not announced every second.
• Automated contrast regression tests cover primary text, secondary text and accent colours in the built-in themes.

Testing and ongoing evaluation
Physical-device checks for TalkBack, logical and visible focus, large system text, landscape orientation, tablet layouts, the app widget and the Quick Settings tile are being conducted as part of the app owner's assessment. Automated contrast tests complement, but do not replace, practical review. System surfaces such as the file picker, Bluetooth, notifications and speech synthesis vary by Android version and device manufacturer.

Known limitations
Android system interfaces and third-party apps opened for file selection, sharing or speech synthesis are controlled by their respective platform providers. Assistive-technology behaviour can vary by Android version, device and accessibility service.

Report an accessibility barrier
Please include the affected screen or control, steps to reproduce, expected and actual results, device model, Android version, language and assistive technology used. Do not include sensitive personal information.

Accessibility contact
Name: Er. Tapan Jatakia (C. Eng.)
Email: cyber.litigation.advisor@gmail.com
Phone: +91 9664332984
Website: https://linktr.ee/ertapanjatakia

Reference
W3C — Web Content Accessibility Guidelines (WCAG) 2.2: https://www.w3.org/TR/WCAG22/
""".trimIndent()
    private fun showInfo(title: String, message: String) {
        android.app.AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton(tr("Close", "Закрыть"), null).show()
    }
    private fun distributeRow(row: LinearLayout) {
        row.gravity = Gravity.CENTER
        row.weightSum = row.childCount.toFloat().coerceAtLeast(1f)
        for (index in 0 until row.childCount) {
            val child = row.getChildAt(index)
            child.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                val margin = dp(4)
                setMargins(margin, margin, margin, margin)
            }
        }
    }

    private fun sectionTitle(text: String) = TextView(this).apply {
        this.text = text
        textSize = 18f
        setTextColor(accentColor)
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        setPadding(dp(14), dp(13), dp(14), dp(13))
        background = roundedSurface(surfaceColor, if (darkTheme) 0xFF59483F.toInt() else 0xFFE9DED3.toInt(), 16f)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(16); bottomMargin = dp(7)
        }
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        if (Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
    }
    private fun themedSpinnerAdapter(items: List<String>) = object : android.widget.ArrayAdapter<String>(
        this,
        android.R.layout.simple_spinner_item,
        items
    ) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
            (super.getView(position, convertView, parent) as TextView).apply {
                setTextColor(primaryTextColor)
                textSize = 16f
            }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
            (super.getDropDownView(position, convertView, parent) as TextView).apply {
                setTextColor(primaryTextColor)
                setBackgroundColor(backgroundColor)
                textSize = 16f
                setPadding(
                    (16 * resources.displayMetrics.density).toInt(),
                    (12 * resources.displayMetrics.density).toInt(),
                    (16 * resources.displayMetrics.density).toInt(),
                    (12 * resources.displayMetrics.density).toInt()
                )
            }
    }

    private fun accessibleSpinner(label: String) = android.widget.Spinner(this).apply {
        minimumHeight = (AdaptiveLayoutPolicy.actionTargetMinHeightDp() * resources.displayMetrics.density).toInt()
        backgroundTintList = android.content.res.ColorStateList.valueOf(accentColor)
        contentDescription = label
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private fun textInput(
        label: String,
        singleLine: Boolean = true,
        minLines: Int = 1,
        maxLines: Int = 1,
        textSize: Float = 16f
    ) = EditText(this).apply {
        hint = label
        // Keep the accessible name available after the hint disappears when text is entered.
        contentDescription = label
        setTextColor(primaryTextColor)
        setHintTextColor(secondaryTextColor)
        this.textSize = textSize
        this.isSingleLine = singleLine
        if (!singleLine) {
            this.minLines = minLines
            this.maxLines = maxLines
        }
        minHeight = dp(AdaptiveLayoutPolicy.actionTargetMinHeightDp())
        setPadding(dp(14), dp(10), dp(14), dp(10))
        background = roundedSurface(surfaceColor, if (darkTheme) 0xFF59483F.toInt() else 0xFFE2D5C9.toInt(), 14f)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private fun numberInput(label: String, value: String) = textInput(label).apply {
        setText(value)
        inputType = android.text.InputType.TYPE_CLASS_NUMBER
        contentDescription = label
    }
    private fun actionButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = 13.5f
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        minHeight = dp(AdaptiveLayoutPolicy.actionTargetMinHeightDp())
        minWidth = 0
        maxLines = 4
        isAllCaps = false
        val normalized = text.lowercase(Locale.ROOT)
        val primaryAction = listOf("start", "quick", "apply", "save", "старт", "примен", "сохран", "начать").any { normalized.contains(it) }
        val fill = if (primaryAction) accentColor else surfaceColor
        val foreground = if (primaryAction) {
            ThemeContrastPolicy.bestForeground(accentColor, 0xFFFFFFFF.toInt(), backgroundColor)
        } else accentColor
        setTextColor(foreground)
        setPadding(dp(14), dp(10), dp(14), dp(10))
        background = RippleDrawable(
            android.content.res.ColorStateList.valueOf(if (darkTheme) 0x446B4537 else 0x334C2B20),
            roundedSurface(fill, if (primaryAction) accentColor else if (darkTheme) 0xFF70584D.toInt() else 0xFFE1D1C3.toInt(), 16f),
            null
        )
        elevation = if (primaryAction) dp(2).toFloat() else 0f
        contentDescription = text
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        setOnClickListener {
            if (settingsPrefs.getBoolean("haptics_enabled", true)) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
            action()
        }
    }

    private fun startBleThermometerFlow() {
        val required = if (Build.VERSION.SDK_INT >= 31) {
            arrayOf("android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT")
        } else {
            arrayOf("android.permission.ACCESS_FINE_LOCATION")
        }
        val missing = required.filter { checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), BLE_PERMISSION_REQUEST)
            statusLabel.text = tr("Bluetooth permission is needed only while searching for an external thermometer.", "Разрешение Bluetooth требуется только при поиске внешнего термометра.")
            return
        }
        bleThermometerClient?.close()
        bleThermometerClient = BleTemperatureClient(
            this,
            onStatus = { message -> if (::statusLabel.isInitialized) statusLabel.text = message },
            onReading = { value, source ->
                store.recordObservation(
                    sessionState.startedAtEpochMs.takeIf { it > 0L },
                    "temperature",
                    String.format(Locale.US, "%.2f °C", value),
                    source
                )
                statusLabel.text = tr(
                    String.format(Locale.US, "Bluetooth temperature saved: %.2f °C", value),
                    String.format(Locale.US, "Показание Bluetooth сохранено: %.2f °C", value)
                )
                refreshHistory()
            }
        ).also { it.start() }
    }

    @Deprecated("Deprecated by Android; retained for API 23–35 compatibility")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == BLE_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) {
                startBleThermometerFlow()
            } else {
                statusLabel.text = tr("Bluetooth permission was not granted. Manual and built-in sensor readings remain available.", "Разрешение Bluetooth не предоставлено. Ручной ввод и встроенный датчик остаются доступными.")
            }
        }
    }

    private fun saveManualObservation(kind: String, input: EditText, source: String) {
        val raw = input.text.toString().trim().replace(',', '.')
        val value = raw.toFloatOrNull()
        val valid = when (kind) { "temperature" -> value != null && value in -30f..100f; "humidity" -> value != null && value in 0f..100f; else -> false }
        if (!valid) {
            statusLabel.text = if (kind == "temperature") tr("Enter a temperature from -30 to 100 °C.", "Введите температуру от -30 до 100 °C.") else tr("Enter humidity from 0 to 100%.", "Введите влажность от 0 до 100%.")
            return
        }
        val unitValue = if (kind == "temperature") raw + " °C" else raw + "%"
        store.recordObservation(sessionState.startedAtEpochMs.takeIf { it > 0L }, kind, unitValue, source)
        input.text.clear()
        statusLabel.text = tr("Reading saved locally.", "Показание сохранено локально.")
        refreshHistory()
    }

    private fun phaseStatus(): String {
        val round = (if (sessionState.customPhases.isNotEmpty()) tr("Phase", "Этап") else tr("Round", "Заход")) + " ${sessionState.currentRound}/${sessionState.rounds}"
        if (!settingsPrefs.getBoolean("guided_mode", false)) return round
        return if (sessionState.isHeat) {
            tr(
                "Guided mode · Heat phase. Keep the session comfortable and leave the steam room if you feel unwell. ",
                "Режим подсказок · Парная. Соблюдайте комфортный для себя ритм и выйдите из парной при недомогании. "
            ) + round
        } else {
            tr(
                "Guided mode · Rest phase. Cool down, hydrate, and continue only when comfortable. ",
                "Режим подсказок · Отдых. Охладитесь, выпейте воды и продолжайте только при хорошем самочувствии. "
            ) + round
        }
    }

    private fun applyPreset(name: String, heat: Int, rest: Int, count: Int) {
        if (sessionState.isRunning) pauseTimer()
        heatMinutes = heat
        restMinutes = rest
        rounds = count
        heatInput.setText(formatNumber(heat))
        restInput.setText(formatNumber(rest))
        roundsInput.setText(formatNumber(count))
        getSharedPreferences("banyatimer_settings", MODE_PRIVATE).edit()
            .putInt("heat_minutes", heat).putInt("rest_minutes", rest).putInt("rounds", count)
            .putString("last_preset", name).apply()
        sessionState = SessionClock.create(heat, rest, count)
        sessionPrefs.edit().remove("completion_key").remove("completion_pending").apply()
        persistSessionState()
        BanyaTimerWidgetProvider.updateAll(this)
        updateTimer(sessionState.remainingMs)
        statusLabel.text = tr("Preset applied.", "Пресет применён.")
    }

    private fun saveCustomPreset() {
        val h = heatInput.text.toString().toIntOrNull()
        val r = restInput.text.toString().toIntOrNull()
        val n = roundsInput.text.toString().toIntOrNull()
        if (h == null || h !in 1..60 || r == null || r !in 1..60 || n == null || n !in 1..12) {
            statusLabel.text = tr("Apply valid settings before saving.", "Перед сохранением задайте корректные параметры.")
            return
        }
        getSharedPreferences("banyatimer_settings", MODE_PRIVATE).edit()
            .putInt("custom_heat", h).putInt("custom_rest", r).putInt("custom_rounds", n)
            .putBoolean("custom_preset_saved", true).apply()
        statusLabel.text = tr("Custom preset saved on this device.", "Пользовательский пресет сохранён на устройстве.")
    }

    private fun loadCustomPreset() {
        val prefs = getSharedPreferences("banyatimer_settings", MODE_PRIVATE)
        if (!prefs.getBoolean("custom_preset_saved", false)) {
            statusLabel.text = tr("Save a custom preset first.", "Сначала сохраните пользовательский пресет.")
            return
        }
        applyPreset("custom", prefs.getInt("custom_heat", 10), prefs.getInt("custom_rest", 5), prefs.getInt("custom_rounds", 3))
    }

    private fun skipCurrentPhase() {
        timer?.cancel()
        timer = null
        val wasRunning = sessionState.isRunning
        sessionState = SessionClock.skipPhase(sessionState, System.currentTimeMillis())
        persistSessionState()
        if (!sessionState.isRunning && sessionState.remainingMs == 0L && sessionState.startedAtEpochMs > 0L) {
            finishSession()
        } else {
            updateTimer(sessionState.remainingMs)
            statusLabel.text = if (settingsPrefs.getBoolean("guided_mode", false)) phaseStatus() else tr("Current phase skipped.", "Текущий этап пропущен.")
            if (wasRunning && sessionState.isRunning) startTicker()
        }
    }

    private fun addExtraRound() {
        try {
            sessionState = SessionClock.addRound(sessionState)
            rounds = sessionState.rounds
            roundsInput.setText(formatNumber(rounds))
            getSharedPreferences("banyatimer_settings", MODE_PRIVATE).edit().putInt("rounds", rounds).apply()
            persistSessionState()
            updateTimer(sessionState.remainingMs)
            statusLabel.text = tr("One round added.", "Добавлен ещё один заход.")
        } catch (_: IllegalArgumentException) {
            statusLabel.text = tr("Maximum of 12 rounds reached.", "Достигнут максимум — 12 заходов.")
        }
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
        sessionState = SessionClock.create(heatMinutes, restMinutes, rounds)
        persistSessionState()
        updateTimer(sessionState.remainingMs)
        statusLabel.text = tr("Settings applied.", "Настройки применены.")
    }

    private fun startTimer() {
        if (sessionState.isRunning) return
        sessionState = SessionClock.start(sessionState, System.currentTimeMillis())
        if (sessionPrefs.getString("completion_key", null).isNullOrBlank()) {
            sessionPrefs.edit().putString("completion_key", UUID.randomUUID().toString()).commit()
        }
        persistSessionState()
        BanyaTimerWidgetProvider.updateAll(this)
        startTicker()
    }

    private fun startTicker() {
        timer?.cancel()
        val remaining = SessionClock.remainingMs(sessionState, System.currentTimeMillis())
        if (remaining <= 0L) {
            sessionState = SessionClock.reconcile(sessionState, System.currentTimeMillis() + 1L)
            persistSessionState()
            if (sessionState.isRunning) startTicker() else finishSession()
            return
        }
        val alarmScheduled = TimerAlarmScheduler.schedule(this, sessionState.deadlineEpochMs)
        timer = object : CountDownTimer(remaining, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                sessionState = sessionState.copy(remainingMs = millisUntilFinished)
                persistSessionState()
                updateTimer(millisUntilFinished)
            }
            override fun onFinish() {
                val reconcileAt = System.currentTimeMillis() + 1L
                store.recordElapsedEvents(sessionState, reconcileAt)
                sessionState = SessionClock.reconcile(sessionState, reconcileAt)
                persistSessionState()
                if (sessionState.isRunning) {
                    TimerAlerts.showPhase(this@MainActivity, sessionState.isHeat, sessionState.currentRound, sessionState.rounds)
                    statusLabel.text = phaseStatus()
                    startTicker()
                } else {
                    finishSession()
                }
            }
        }.start()
        updateTimer(remaining)
        statusLabel.text = if (alarmScheduled) phaseStatus() else tr(
            "Timer is running, but Android could not schedule its background alert. Check device diagnostics.",
            "Таймер работает, но Android не смог запланировать фоновое оповещение. Проверьте диагностику устройства."
        )
    }

    private fun pauseTimer() {
        timer?.cancel()
        timer = null
        TimerAlarmScheduler.cancel(this)
        sessionState = SessionClock.pause(sessionState, System.currentTimeMillis())
        persistSessionState()
        BanyaTimerWidgetProvider.updateAll(this)
        updateTimer(sessionState.remainingMs)
    }

    private fun resetTimer() {
        timer?.cancel()
        timer = null
        TimerAlarmScheduler.cancel(this)
        sessionState = SessionClock.create(heatMinutes, restMinutes, rounds)
        sessionPrefs.edit().remove("completion_key").remove("completion_pending").apply()
        persistSessionState()
        updateTimer(sessionState.remainingMs)
        statusLabel.text = tr("Timer reset.", "Таймер сброшен.")
    }

    private fun restoreTimer() {
        if (sessionPrefs.getBoolean("completion_pending", false)) {
            finishSession()
            return
        }
        if (sessionPrefs.getBoolean("recovery_warning_pending", false)) {
            sessionPrefs.edit().remove("recovery_warning_pending").apply()
            updateTimer(sessionState.remainingMs)
            statusLabel.text = tr(
                "Timer paused because saved timing data was invalid. Please review and resume.",
                "Таймер приостановлен из-за некорректных сохранённых данных. Проверьте и возобновите его."
            )
            return
        }
        val alarmRecoveryWarning = sessionPrefs.getBoolean("alarm_recovery_warning_pending", false)
        if (alarmRecoveryWarning) sessionPrefs.edit().remove("alarm_recovery_warning_pending").apply()
        if (sessionState.isRunning) {
            val before = sessionState
            store.recordElapsedEvents(sessionState, System.currentTimeMillis())
            sessionState = SessionClock.reconcile(sessionState, System.currentTimeMillis())
            persistSessionState()
            if (sessionState.isRunning) {
                statusLabel.text = tr("Timer restored after leaving the app.", "Таймер восстановлен после выхода из приложения.")
                startTicker()
                if (alarmRecoveryWarning) statusLabel.text = tr(
                    "A background timer recovery attempt encountered an issue. The saved countdown is still active; check device diagnostics.",
                    "При восстановлении фонового таймера возникла ошибка. Сохранённый отсчёт активен; проверьте диагностику устройства."
                )
            } else if (before.isRunning && sessionState.remainingMs == 0L) {
                finishSession()
            } else if (before.isRunning) {
                statusLabel.text = tr(
                    "Timer paused because saved timing data was invalid. Please resume.",
                    "Таймер приостановлен из-за некорректных сохранённых данных. Возобновите его."
                )
                updateTimer(sessionState.remainingMs)
            }
        } else {
            updateTimer(sessionState.remainingMs)
            statusLabel.text = if (alarmRecoveryWarning) tr(
                "A background timer recovery attempt encountered an issue. Check device diagnostics.",
                "При восстановлении фонового таймера возникла ошибка. Проверьте диагностику устройства."
            ) else tr("Ready when you are.", "Готов к началу.")
        }
    }

    private fun finishSession() {
        timer?.cancel()
        timer = null
        TimerAlarmScheduler.cancel(this)
        val completed = sessionState
        val elapsedMinutes = if (completed.startedAtEpochMs > 0L) ((System.currentTimeMillis() - completed.startedAtEpochMs).coerceAtLeast(0L) / 60_000L) else 0L
        var completionDetails = ""
        if (completed.startedAtEpochMs > 0L) {
            // Persist intent before SQLite. The unique key makes retries safe after process death.
            sessionPrefs.edit().putBoolean("completion_pending", true).commit()
            val completionKey = sessionPrefs.getString("completion_key", null)
                ?: "legacy-" + completed.startedAtEpochMs
            store.save(
                completed.startedAtEpochMs,
                completed.heatMinutes,
                completed.restMinutes,
                completed.rounds,
                completed.rounds,
                completionKey
            )
            sessionPrefs.edit().remove("completion_pending").remove("completion_key").commit()
            completionDetails = SessionCompletionStatsFormatter.format(
                store.completionStats(completed.startedAtEpochMs),
                LanguagePreferencePolicy.isRussian(settingsPrefs.getString("language", null), Locale.getDefault())
            )
        }
        sessionState = SessionClock.create(heatMinutes, restMinutes, rounds)
        persistSessionState()
        updateTimer(sessionState.remainingMs)
        val completionHeadline = tr("Session complete · " + completed.rounds + " rounds · " + elapsedMinutes + " min elapsed.", "Сеанс завершён · заходов: " + completed.rounds + " · прошло " + elapsedMinutes + " мин.")
        statusLabel.text = if (completionDetails.isBlank()) completionHeadline else "$completionHeadline\n$completionDetails"
        TimerAlerts.showCompleted(this, completed.rounds)
        BanyaTimerWidgetProvider.updateAll(this)
        refreshHistory()
    }

    private fun loadSessionState(): SessionState {
        val encrypted = secureSessionStorage.readString("state_v1")
        if (encrypted != null) {
            return try {
                TimerStateCodec.decode(encrypted)
            } catch (error: Exception) {
                throw IllegalStateException("Encrypted timer state could not be read. Existing data has been preserved.", error)
            }
        }
        val legacy = SessionState(
            heatMinutes = sessionPrefs.getInt("heat_minutes", heatMinutes), restMinutes = sessionPrefs.getInt("rest_minutes", restMinutes),
            rounds = sessionPrefs.getInt("rounds", rounds), currentRound = sessionPrefs.getInt("current_round", 1),
            isHeat = sessionPrefs.getBoolean("is_heat", true), isRunning = sessionPrefs.getBoolean("is_running", false),
            startedAtEpochMs = sessionPrefs.getLong("started_at", 0L), deadlineEpochMs = sessionPrefs.getLong("deadline", 0L),
            remainingMs = sessionPrefs.getLong("remaining_ms", heatMinutes * 60_000L)
        )
        val safe = if (legacy.heatMinutes !in 1..60 || legacy.restMinutes !in 1..60 || legacy.rounds !in 1..12 || legacy.currentRound !in 1..legacy.rounds || legacy.remainingMs < 0L || legacy.deadlineEpochMs < 0L || legacy.startedAtEpochMs < 0L) SessionClock.create(heatMinutes, restMinutes, rounds) else legacy
        writeEncryptedSessionState(safe)
        check(sessionPrefs.edit().remove("heat_minutes").remove("rest_minutes").remove("rounds").remove("current_round").remove("is_heat").remove("is_running").remove("started_at").remove("deadline").remove("remaining_ms").commit()) { "Timer state was encrypted, but its legacy plaintext copy could not be cleared." }
        return safe
    }

    private fun writeEncryptedSessionState(state: SessionState) {
        TimerStatePersistence.save(this, state)
    }

    private fun persistSessionState() { writeEncryptedSessionState(sessionState) }
    private fun updateTimer(ms: Long) {
        val custom = settingsPrefs.getString(if (sessionState.isHeat) "heat_label" else "rest_label", "").orEmpty()
        val phaseName = custom.ifBlank { if (sessionState.isHeat) tr("HEAT", "ПАРНАЯ") else tr("REST", "ОТДЫХ") }
        val phaseCounter = if (sessionState.customPhases.isNotEmpty()) tr("PHASE", "ЭТАП") else tr("ROUND", "ЗАХОД")
        phaseLabel.text = getString(R.string.timer_phase_status, phaseName, phaseCounter, formatNumber(sessionState.currentRound), formatNumber(sessionState.rounds))
        phaseLabel.contentDescription = phaseLabel.text
        timerLabel.text = String.format(Locale.getDefault(), "%02d:%02d", ms / 60_000, (ms / 1000) % 60)
        // Expose the current value when focused without announcing every visual tick.
        timerLabel.contentDescription = AccessibilitySemanticsPolicy.countdownContentDescription(timerLabel.text.toString(), ru)
    }

    private fun refreshHistory(filter: String = "") {
        val items = store.recent(filter)
        val observations = store.recentObservations()
        val sessionsText = if (items.isEmpty()) tr("No matching sessions found.", "Подходящие сеансы не найдены.") else items.joinToString("\n")
        historyLabel.text = if (observations.isEmpty()) sessionsText else trFormat("%1\$s\n\nRecent observations\n%2\$s", "%1\$s\n\nПоследние записи\n%2\$s", sessionsText, observations.joinToString("\n"))
    }
    private fun requestExport(mimeType: String, filename: String, fullBackup: Boolean = false) {
        pendingExport = if (fullBackup) store.backupData() else store.exportData(mimeType == "application/json")
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = mimeType; putExtra(Intent.EXTRA_TITLE, filename) }
        try { startActivityForResult(intent, EXPORT_REQUEST) } catch (_: Exception) { pendingExport = null; statusLabel.text = tr("No compatible document provider is available.", "Нет доступного приложения для сохранения файла.") }
    }
    private fun requestRestore() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
        }
        try { startActivityForResult(intent, RESTORE_REQUEST) }
        catch (_: Exception) { statusLabel.text = tr("No compatible document provider is available.", "Нет доступного приложения для выбора файла.") }
    }

    @Deprecated("Legacy activity result API retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == RINGTONE_REQUEST) {
            if (resultCode == RESULT_OK) {
                @Suppress("DEPRECATION")
                val selected = data?.getParcelableExtra<android.net.Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                val prefs = getSharedPreferences("banyatimer_alerts", MODE_PRIVATE)
                if (selected == null) prefs.edit().remove("custom_sound_uri").apply()
                else prefs.edit().putString("custom_sound_uri", selected.toString()).apply()
                statusLabel.text = tr("Alert sound selection saved. Android may require reopening notification settings for an existing channel.", "Выбор звука сохранён. Для существующего канала может потребоваться повторно открыть настройки уведомлений Android.")
            } else statusLabel.text = tr("Sound selection cancelled.", "Выбор звука отменён.")
        }
        if (requestCode == RESTORE_REQUEST) {
            if (resultCode == RESULT_OK && data?.data != null) {
                try {
                    val payload = contentResolver.openInputStream(data.data!!)?.use { input ->
                        java.io.InputStreamReader(input, Charsets.UTF_8).use { reader ->
                            BackupPayloadReader.read(reader, 5 * 1024 * 1024)
                        }
                    }
                        ?: throw IllegalArgumentException("Could not read selected backup")
                    android.app.AlertDialog.Builder(this)
                        .setTitle(tr("Replace local data?", "Заменить локальные данные?"))
                        .setMessage(tr("Restoring replaces all current sessions, observations and round events. Continue only if you have exported anything you need to keep.", "Восстановление заменит все текущие сеансы, записи и события. Продолжайте, только если сохранили нужные данные."))
                        .setNegativeButton(tr("Cancel", "Отмена"), null)
                        .setPositiveButton(tr("Restore", "Восстановить")) { _, _ ->
                            try { statusLabel.text = store.restoreBackup(payload); refreshHistory() }
                            catch (_: Exception) {
                                statusLabel.text = tr(
                                    "Backup rejected. Select a valid BanyaTimer backup file and check that its data is intact and compatible with this app version.",
                                    "Резервная копия отклонена. Выберите корректную резервную копию BanyaTimer и убедитесь, что данные не повреждены и совместимы с этой версией приложения."
                                )
                            }
                        }.show()
                } catch (_: Exception) {
                    statusLabel.text = tr(
                        "Could not read the backup. Check that the selected file is readable JSON and no larger than 5 MB, then try again.",
                        "Не удалось прочитать резервную копию. Убедитесь, что выбран читаемый файл JSON размером не более 5 МБ, и повторите попытку."
                    )
                }
            } else statusLabel.text = tr("Restore cancelled.", "Восстановление отменено.")
        }
        if (requestCode == EXPORT_REQUEST) {
            val payload = pendingExport; pendingExport = null
            if (resultCode == RESULT_OK && data?.data != null && payload != null) {
                try { contentResolver.openOutputStream(data.data!!)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(payload) }; statusLabel.text = tr("Export saved.", "Экспорт сохранён.") }
                catch (_: Exception) { statusLabel.text = tr("Could not write the export file.", "Не удалось записать файл экспорта.") }
            } else statusLabel.text = tr("Export cancelled.", "Экспорт отменён.")
        }
    }
    private fun updateKeepScreenOn() {
        val enabled = getSharedPreferences("banyatimer_display", MODE_PRIVATE).getBoolean("keep_awake", true)
        if (enabled && sessionState.isRunning) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::statusLabel.isInitialized) {
            buildScreen()
            refreshHistory()
            updateTimer(SessionClock.remainingMs(sessionState, System.currentTimeMillis()))
            statusLabel.text = phaseStatus()
            updateKeepScreenOn()
        }
    }

    override fun onPause() {
        ambientListener?.let { (getSystemService(SENSOR_SERVICE) as SensorManager).unregisterListener(it) }
        ambientListener = null
        bleThermometerClient?.close()
        bleThermometerClient = null
        if (::statusLabel.isInitialized) persistSessionState()
        super.onPause()
    }

    override fun onDestroy() {
        launchCountdown?.cancel()
        launchCountdown = null
        launchDialog?.dismiss()
        launchDialog = null
        timer?.cancel()
        timer = null
        if (::store.isInitialized) {
            persistSessionState()
            store.close()
        }
        super.onDestroy()
    }
}
