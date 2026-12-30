package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

object AttendanceUtils {
    const val STATUS_PRESENT = "PRESENT"
    const val STATUS_ABSENT = "ABSENT"

    private val isoDateFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val displayDateFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    }
    private val shortDateFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM", Locale.US)
    }
    private val monthDisplayFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    }
    private val monthKeyFmt: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    }
    private val time24Regex = Regex("^(\\d{1,2}):(\\d{2})$")

    fun buildAttendanceId(employeeId: String, dateIso: String): String =
        "ATT_${employeeId.trim()}_${dateIso.trim()}"

    fun parseMinutes(hhmm: String): Int? {
        val m = time24Regex.matchEntire(hhmm.trim()) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || min !in 0..59) return null
        return h * 60 + min
    }

    /**
     * Calculates worked hours between checkInTime ("HH:mm") and checkOutTime ("HH:mm").
     * Supports overnight shifts (e.g. 17:00 to 01:00 = 8.0 hours).
     */
    fun calculateWorkedHours(status: String, checkInTime: String, checkOutTime: String): Double {
        if (!status.equals(STATUS_PRESENT, ignoreCase = true)) return 0.0
        val inMin = parseMinutes(checkInTime) ?: return 0.0
        val outMin = parseMinutes(checkOutTime) ?: return 0.0
        var diff = outMin - inMin
        if (diff < 0) diff += 24 * 60
        return ((diff / 60.0) * 100.0).roundToInt() / 100.0
    }

    fun formatDurationFromHours(hours: Double): String {
        val totalMinutes = (hours * 60.0).roundToInt().coerceAtLeast(0)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatHoursDecimal(hours: Double): String =
        String.format(Locale.US, "%.2f hrs", hours.coerceAtLeast(0.0))

    fun formatTime12h(hhmm: String): String {
        val mins = parseMinutes(hhmm) ?: return "--:--"
        val h24 = mins / 60
        val m = mins % 60
        val amPm = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%02d:%02d %s", h12, m, amPm)
    }

    fun formatTime24h(hourOfDay: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hourOfDay.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun shiftDateIso(dateIso: String, deltaDays: Int): String {
        val parsed = runCatching { isoDateFmt.get()?.parse(dateIso) }.getOrNull() ?: return dateIso
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return isoDateFmt.get()?.format(cal.time) ?: dateIso
    }

    fun formatDisplayDate(dateIso: String): String {
        val parsed = runCatching { isoDateFmt.get()?.parse(dateIso) }.getOrNull() ?: return dateIso
        return displayDateFmt.get()?.format(parsed) ?: dateIso
    }

    fun formatShortDate(dateIso: String): String {
        val parsed = runCatching { isoDateFmt.get()?.parse(dateIso) }.getOrNull() ?: return dateIso
        return shortDateFmt.get()?.format(parsed) ?: dateIso
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val fmt = monthKeyFmt.get() ?: return monthKey
        val parsed = runCatching { fmt.parse(monthKey) }.getOrNull() ?: return monthKey
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.MONTH, deltaMonths)
        }
        return fmt.format(cal.time)
    }

    fun formatMonthLabel(monthKey: String): String {
        val fmt = monthKeyFmt.get() ?: return monthKey
        val parsed = runCatching { fmt.parse(monthKey) }.getOrNull() ?: return monthKey
        return monthDisplayFmt.get()?.format(parsed) ?: monthKey
    }
}
