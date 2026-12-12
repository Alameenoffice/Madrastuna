package com.example.util

import android.app.DatePickerDialog
import android.content.Context
import java.util.*

internal object IraqiAcademicCalendar {
    fun defaultTermDates(academicYear: String): Pair<String, String> {
        val cal = Calendar.getInstance()
        val fallback = if (cal.get(Calendar.MONTH) >= Calendar.AUGUST) cal.get(Calendar.YEAR) else cal.get(Calendar.YEAR) - 1
        val y = Regex("20\\d{2}").find(academicYear)?.value?.toIntOrNull() ?: fallback
        return "$y-10-01" to "${y + 1}-05-01"
    }

    fun officialHolidays(startIso: String, endIso: String): List<Pair<String, String>> {
        val y1 = startIso.take(4).toIntOrNull() ?: 2026
        val y2 = (endIso.take(4).toIntOrNull() ?: (y1 + 1)).coerceAtLeast(y1)
        val out = mutableListOf<Pair<String, String>>()
        for (y in y1..y2) {
            out += listOf(
                "$y-01-01" to "رأس السنة الميلادية", "$y-01-06" to "عيد الجيش العراقي",
                "$y-03-21" to "عيد نوروز", "$y-05-01" to "عيد العمال العالمي",
                "$y-10-03" to "العيد الوطني العراقي", "$y-12-10" to "يوم النصر العراقي", "$y-12-25" to "عيد الميلاد المجيد"
            )
        }
        val islamic = listOf(
            "2026-03-20" to "عيد الفطر", "2026-03-21" to "عيد الفطر", "2026-03-22" to "عيد الفطر",
            "2026-05-27" to "عيد الأضحى", "2026-05-28" to "عيد الأضحى", "2026-05-29" to "عيد الأضحى",
            "2027-03-09" to "عيد الفطر", "2027-03-10" to "عيد الفطر", "2027-03-11" to "عيد الفطر",
            "2027-05-16" to "عيد الأضحى", "2027-05-17" to "عيد الأضحى", "2027-05-18" to "عيد الأضحى",
            "2028-02-27" to "عيد الفطر", "2028-02-28" to "عيد الفطر", "2028-02-29" to "عيد الفطر"
        )
        return (out + islamic).filter { it.first in startIso..endIso }.distinctBy { it.first }.sortedBy { it.first }
    }

    fun officialHolidayDates(startIso: String, endIso: String): Set<String> = officialHolidays(startIso, endIso).map { it.first }.toSet()

    fun pickDate(ctx: Context, currentIso: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val p = currentIso.split("-")
        val y = p.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val m = ((p.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1).coerceIn(0, 11)
        val d = (p.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)).coerceIn(1, 31)
        DatePickerDialog(ctx, { _, yy, mm, dd -> onPicked(String.format(Locale.US, "%04d-%02d-%02d", yy, mm + 1, dd)) }, y, m, d).show()
    }
}
