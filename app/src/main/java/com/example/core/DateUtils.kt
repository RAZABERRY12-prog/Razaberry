package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val shortDisplayFormat get() = SimpleDateFormat("EEE, d MMM", Locale.US)
    private val fullDisplayFormat get() = SimpleDateFormat("EEEE, d MMM yyyy", Locale.US)
    private val monthDayFormat get() = SimpleDateFormat("d MMM", Locale.US)
    private val dayLabelFormat get() = SimpleDateFormat("EEE", Locale.US)

    fun todayIso(): String = isoFormat.format(Date())

    fun addDaysIso(baseIso: String, days: Int): String {
        val cal = parseIsoToCalendar(baseIso)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return isoFormat.format(cal.time)
    }

    fun daysBetween(startIso: String, endIso: String): Int {
        val start = parseIsoToCalendar(startIso).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = parseIsoToCalendar(endIso).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = end.timeInMillis - start.timeInMillis
        return (diffMs / (1000L * 60L * 60L * 24L)).toInt()
    }

    fun formatShortDisplay(iso: String): String =
        runCatching { shortDisplayFormat.format(parseIsoToCalendar(iso).time) }.getOrDefault(iso)

    fun formatFullDisplay(iso: String): String =
        runCatching { fullDisplayFormat.format(parseIsoToCalendar(iso).time) }.getOrDefault(iso)

    fun formatMonthDay(iso: String): String =
        runCatching { monthDayFormat.format(parseIsoToCalendar(iso).time) }.getOrDefault(iso)

    fun dayOfWeekShort(iso: String): String =
        runCatching { dayLabelFormat.format(parseIsoToCalendar(iso).time) }.getOrDefault("Mon")

    fun dayOfWeekIndexMondayZero(iso: String): Int {
        val cal = parseIsoToCalendar(iso)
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

    fun dayNumber(iso: String): Int = parseIsoToCalendar(iso).get(Calendar.DAY_OF_MONTH)

    fun parseIsoToCalendar(iso: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { isoFormat.parse(iso) }.getOrNull()
        if (parsed != null) cal.time = parsed
        return cal
    }

    fun toIso(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return isoFormat.format(cal.time)
    }

    fun parseTimeToMinutes(hhmm: String, fallback: Int = 420): Int {
        val clean = hhmm.trim()
        val parts = clean.split(":")
        if (parts.size != 2) return fallback
        val h = parts[0].filter { it.isDigit() }.toIntOrNull() ?: return fallback
        val m = parts[1].filter { it.isDigit() }.toIntOrNull() ?: return fallback
        val adjustedH = if (clean.contains("PM", ignoreCase = true) && h < 12) h + 12
        else if (clean.contains("AM", ignoreCase = true) && h == 12) 0
        else h
        return (adjustedH.coerceIn(0, 23) * 60) + m.coerceIn(0, 59)
    }

    fun formatMinutes12h(totalMinutes: Int): String {
        val safe = ((totalMinutes % 1440) + 1440) % 1440
        val h24 = safe / 60
        val m = safe % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun formatMinutes24h(totalMinutes: Int): String {
        val safe = ((totalMinutes % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
    }

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun greetingForNow(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night focus"
        }
    }

    fun formatDuration(minutes: Int): String {
        return when {
            minutes < 60 -> "${minutes}m"
            minutes % 60 == 0 -> "${minutes / 60}h"
            else -> "${minutes / 60}h ${minutes % 60}m"
        }
    }

    fun computeRank(totalXp: Int): String = when {
        totalXp >= 3000 -> "Solar Architect"
        totalXp >= 2000 -> "Ember Master"
        totalXp >= 1200 -> "Blaze Tactician"
        totalXp >= 700 -> "Flame Builder"
        totalXp >= 300 -> "Spark Sprinter"
        else -> "Rising Ember"
    }
}
