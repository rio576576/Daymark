package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val shortLabelFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    private val compactDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("MM/dd", Locale.US)

    private val dayLetterFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEEEE", Locale.getDefault())

    private val fullDisplayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())

    private val monthYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    private val logTimeFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())

    fun todayIso(): String = isoFormat.format(Date())

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun shiftYearMonth(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    /**
     * Returns 42 cells (or 35) for a Sunday-first calendar grid. Null means padding outside month.
     */
    fun monthGridDates(year: Int, monthZeroBased: Int): List<String?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val result = mutableListOf<String?>()
        repeat(firstDayOffset) { result.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            result.add(isoFormat.format(cal.time))
        }
        while (result.size % 7 != 0) {
            result.add(null)
        }
        return result
    }

    fun dayNumberOf(isoDate: String): Int {
        return isoDate.substringAfterLast("-").toIntOrNull() ?: 1
    }

    fun offsetDays(isoDate: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.time = runCatching { isoFormat.parse(isoDate) }.getOrNull() ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return isoFormat.format(cal.time)
    }

    fun lastNDates(count: Int): List<String> {
        val today = todayIso()
        return (count - 1 downTo 0).map { offsetDays(today, -it) }
    }

    /**
     * Always returns the 7 ISO dates of the current week ordered Monday -> Sunday.
     */
    fun currentWeekDatesMonToSun(): List<String> {
        val today = todayIso()
        val mondayOffset = -weekdayIndexMonBased(today)
        val monday = offsetDays(today, mondayOffset)
        return (0..6).map { offsetDays(monday, it) }
    }

    fun daysFromToday(isoDate: String): Int {
        val todayMs = toEpochMillis(todayIso())
        val targetMs = toEpochMillis(isoDate)
        return ((targetMs - todayMs) / (1000.0 * 60 * 60 * 24)).roundToInt()
    }

    fun formatCountdown(isoDate: String): String {
        return when (val delta = daysFromToday(isoDate)) {
            0 -> "Today"
            1 -> "Tomorrow"
            -1 -> "Yesterday"
            in 2..365 -> "In $delta d"
            else -> if (delta < 0) "${-delta}d ago" else formatShortLabel(isoDate)
        }
    }

    fun formatShortLabel(isoDate: String): String {
        return when (isoDate) {
            todayIso() -> "Today"
            offsetDays(todayIso(), -1) -> "Yesterday"
            offsetDays(todayIso(), 1) -> "Tomorrow"
            else -> runCatching {
                shortLabelFormat.format(isoFormat.parse(isoDate) ?: return isoDate)
            }.getOrDefault(isoDate)
        }
    }

    fun formatFullDate(isoDate: String): String {
        return runCatching {
            fullDisplayFormat.format(isoFormat.parse(isoDate) ?: return isoDate)
        }.getOrDefault(isoDate)
    }

    fun formatCompactDay(isoDate: String): String {
        return runCatching {
            compactDayFormat.format(isoFormat.parse(isoDate) ?: return isoDate)
        }.getOrDefault(isoDate)
    }

    fun formatDayInitial(isoDate: String): String {
        return runCatching {
            dayLetterFormat.format(isoFormat.parse(isoDate) ?: return "D")
        }.getOrDefault("D")
    }

    /**
     * Bit index 0=Mon, 1=Tue, ..., 6=Sun
     */
    fun weekdayIndexMonBased(isoDate: String): Int {
        val cal = Calendar.getInstance()
        cal.time = runCatching { isoFormat.parse(isoDate) }.getOrNull() ?: Date()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }

    fun formatTime12h(hour24: Int, minute: Int): String {
        val period = if (hour24 >= 12) "PM" else "AM"
        val h = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", h, minute, period)
    }

    fun isNowAtOrAfter(hour24: Int, minute: Int): Boolean {
        val now = Calendar.getInstance()
        val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return nowMins >= (hour24 * 60 + minute)
    }

    fun toEpochMillis(isoDate: String): Long {
        return runCatching {
            isoFormat.parse(isoDate)?.time ?: System.currentTimeMillis()
        }.getOrDefault(System.currentTimeMillis())
    }

    fun fromEpochMillisUtc(millis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = millis
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    fun formatLogTimestamp(epochMs: Long): String {
        return if (epochMs <= 0L) "Never" else logTimeFormat.format(Date(epochMs))
    }
}
