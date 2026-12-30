package com.example

import com.example.util.AttendanceUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AttendanceUtilsTest {

    @Test
    fun buildAttendanceId_isDeterministic() {
        assertEquals("ATT_EMP1_2026-12-29", AttendanceUtils.buildAttendanceId("EMP1", "2026-12-29"))
        assertEquals("ATT_EMP1_2026-12-29", AttendanceUtils.buildAttendanceId(" EMP1 ", " 2026-12-29 "))
    }

    @Test
    fun calculateWorkedHours_handlesStandardOvernightAndAbsent() {
        assertEquals(9.5, AttendanceUtils.calculateWorkedHours("PRESENT", "14:00", "23:30"), 0.001)
        assertEquals(8.0, AttendanceUtils.calculateWorkedHours("PRESENT", "17:00", "01:00"), 0.001)
        assertEquals(0.0, AttendanceUtils.calculateWorkedHours("ABSENT", "14:00", "23:30"), 0.001)
        assertEquals(0.0, AttendanceUtils.calculateWorkedHours("PRESENT", "", "23:30"), 0.001)
    }

    @Test
    fun formattingHelpers_workAsExpected() {
        assertEquals("9h 30m", AttendanceUtils.formatDurationFromHours(9.5))
        assertEquals("8h", AttendanceUtils.formatDurationFromHours(8.0))
        assertEquals("45m", AttendanceUtils.formatDurationFromHours(0.75))
        assertEquals("9.50 hrs", AttendanceUtils.formatHoursDecimal(9.5))
        assertEquals("02:05 PM", AttendanceUtils.formatTime12h("14:05"))
        assertEquals("12:00 AM", AttendanceUtils.formatTime12h("00:00"))
        assertEquals("12:30 PM", AttendanceUtils.formatTime12h("12:30"))
        assertEquals("09:05", AttendanceUtils.formatTime24h(9, 5))
        assertNull(AttendanceUtils.parseMinutes("25:00"))
    }

    @Test
    fun dateAndMonthShifting_handlesRollovers() {
        assertEquals("2027-01-01", AttendanceUtils.shiftDateIso("2026-12-31", 1))
        assertEquals("2026-12-31", AttendanceUtils.shiftDateIso("2027-01-01", -1))
        assertEquals("2027-01", AttendanceUtils.shiftMonthKey("2026-12", 1))
        assertEquals("2026-11", AttendanceUtils.shiftMonthKey("2026-12", -1))
    }
}
