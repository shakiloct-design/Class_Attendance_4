package com.example.util

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

object CalendarUtils {

    val MONTH_NAMES: List<String> = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val WEEKDAY_SHORT_SUN_FIRST: List<String> = listOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )

    /** Fixed designation options for Add Student dropdown */
    val FIXED_DESIGNATIONS: List<String> = listOf(
        "Student",
        "Monitor",
        "Head Boy",
        "Head Girl"
    )

    /** Short form written in the exported Excel sheet Des. column */
    fun designationShortForm(designation: String): String {
        return when (designation.trim().lowercase(Locale.US)) {
            "student" -> "STU"
            "monitor" -> "MON"
            "head boy" -> "HB"
            "head girl" -> "HG"
            else -> designation.trim().uppercase(Locale.US).take(4).ifEmpty { "-" }
        }
    }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    /** Returns 1..12 */
    fun currentMonth(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1

    fun yearOptions(): List<Int> {
        val current = currentYear()
        return ((current - 3)..(current + 2)).toList()
    }

    fun monthName(month: Int): String {
        val idx = (month - 1).coerceIn(0, 11)
        return MONTH_NAMES[idx]
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = GregorianCalendar(year, month - 1, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Sunday, 1 for Monday, ..., 6 for Saturday. */
    fun dayOfWeekIndex(year: Int, month: Int, day: Int): Int {
        val cal = GregorianCalendar(year, month - 1, day)
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun isSunday(year: Int, month: Int, day: Int): Boolean {
        val maxDay = daysInMonth(year, month)
        if (day !in 1..maxDay) return false
        return dayOfWeekIndex(year, month, day) == 0
    }

    /**
     * Generates a 7-column calendar matrix (weeks of 7 nullable day numbers, Sunday first)
     * with nulls representing blank/invalid cells before day 1 or after the last day of month.
     */
    fun monthCalendarWeeks(year: Int, month: Int): List<List<Int?>> {
        val totalDays = daysInMonth(year, month)
        val firstOffset = dayOfWeekIndex(year, month, 1)
        val cells = mutableListOf<Int?>()
        repeat(firstOffset) { cells.add(null) }
        for (d in 1..totalDays) {
            cells.add(d)
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells.chunked(7)
    }

    /** Default new month: fill all valid calendar dates with "P" (Present). */
    fun defaultPresentMap(year: Int, month: Int): Map<Int, String> {
        val totalDays = daysInMonth(year, month)
        return (1..totalDays).associateWith { "P" }
    }

    fun halfMonthPresentMap(year: Int, month: Int, firstHalf: Boolean): Map<Int, String> {
        val totalDays = daysInMonth(year, month)
        return (1..totalDays).associateWith { day ->
            if (firstHalf) {
                if (day in 1..15) "P" else ""
            } else {
                if (day >= 16) "P" else ""
            }
        }
    }

    fun blankMonthMap(year: Int, month: Int): Map<Int, String> {
        val totalDays = daysInMonth(year, month)
        return (1..totalDays).associateWith { "" }
    }

    /**
     * Returns attendance contribution toward Total Present:
     * - "P" (case-insensitive) -> 1.0
     * - "H", "HD", "0.5" (case-insensitive) -> 0.5
     * - Everything else ("A", "L", "0", blank, custom note) -> 0.0
     */
    fun attendancePresentWeight(raw: String): Double {
        return when (raw.trim().uppercase(Locale.US)) {
            "P" -> 1.0
            "H", "HD", "0.5" -> 0.5
            else -> 0.0
        }
    }

    fun computeTotalPresent(days: Map<Int, String>, daysInMonth: Int): Double {
        var total = 0.0
        for (day in 1..daysInMonth) {
            total += attendancePresentWeight(days[day].orEmpty())
        }
        return total
    }

    fun parseAdvanceOrNull(raw: String): Double? {
        val trimmed = raw.trim().replace(",", "")
        if (trimmed.isEmpty()) return null
        return trimmed.toDoubleOrNull()?.takeIf { it >= 0.0 }
    }

    fun formatTotalPresent(totalPresent: Double): String {
        return if (totalPresent % 1.0 == 0.0) {
            totalPresent.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", totalPresent)
        }
    }

    fun formatExcelFileName(siteName: String, month: Int, year: Int): String {
        val cleanSite = siteName.trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "Class" }
        val mName = monthName(month)
        return "SchoolAttendance_${cleanSite}_${mName}_${year}.xlsx"
    }
}
