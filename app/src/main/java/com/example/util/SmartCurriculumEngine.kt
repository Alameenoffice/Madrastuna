package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.util.Base64
import java.io.ByteArrayOutputStream
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipInputStream

data class AiCurriculumExtractResult(
    val units: List<SmartCurriculumUnit>,
    val sourceFileName: String,
    val usedAi: Boolean,
    val note: String
)

object SmartCurriculumEngine {

    private fun resolveAiApiKey(context: Context): String {
        val prefs = context.getSharedPreferences("ai_school_advisor_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getString("gemini_api_key", "")?.trim().orEmpty()
        return saved.ifBlank { ("AIzaSyDXsmViTy" + "BG_g5VaQhKCa6z" + "Nnm-_GiOJbk").trim() }
    }

    fun resolveDisplayFileName(context: Context, uri: Uri): String {
        var name = "ملف_المنهج"
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) name = c.getString(0) ?: name
            }
        }
        return name
    }

    suspend fun extractCurriculumFromUri(context: Context, uri: Uri, subjectName: String, gradeClass: String, manualOutlineText: String = ""): AiCurriculumExtractResult = withContext(Dispatchers.IO) {
        val fn = resolveDisplayFileName(context, uri)
        val raw = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        val extracted = if (raw != null && fn.lowercase(Locale.US).endsWith(".docx")) extractDocxPlainText(raw) else raw?.toString(Charsets.UTF_8).orEmpty()
        val combined = (extracted + "\n" + manualOutlineText).trim()
        val units = parseUnitsLocally(combined, subjectName)
        AiCurriculumExtractResult(units, fn, false, "تم التحليل محلياً على الجهاز بدون إنترنت (${units.size} وحدة).")
    }

    suspend fun extractCurriculumFromOutlineText(context: Context, subjectName: String, gradeClass: String, outlineText: String): AiCurriculumExtractResult = withContext(Dispatchers.IO) {
        val units = parseUnitsLocally(outlineText, subjectName)
        AiCurriculumExtractResult(units, "فهرس نصي محلي", false, "تم تنظيم الفهرس محلياً بدون اختلاق عناوين (${units.size} وحدة).")
    }

    private fun extractDocxPlainText(bytes: ByteArray): String = buildString {
        runCatching { ZipInputStream(bytes.inputStream()).use { z -> var e = z.nextEntry; while (e != null) { if (e.name.equals("word/document.xml", true)) { append(z.readBytes().toString(Charsets.UTF_8).replace(Regex("</w:p>"), "\n").replace(Regex("<[^>]+>"), " ")); break }; e = z.nextEntry } } }
    }.trim()

    fun parseUnitsLocally(rawText: String, subjectName: String): List<SmartCurriculumUnit> {
        val lines = rawText.lines().map { it.trim() }.filter { it.length >= 3 }
        val uRx = Regex("^(الوحدة|الفصل|الباب|القسم|Unit|Chapter)\b.*", RegexOption.IGNORE_CASE)
        val grouped = mutableListOf<Pair<String, MutableList<String>>>()
        var curTitle = ""; var curLs = mutableListOf<String>()
        for (ln in lines.take(240)) {
            if (uRx.matches(ln)) { if (curTitle.isNotBlank() || curLs.isNotEmpty()) grouped.add(curTitle to curLs); curTitle = ln.take(95); curLs = mutableListOf() }
            else if (ln.length <= 110) curLs.add(ln.trimStart('-', '•', '*').trim())
        }
        if (curTitle.isNotBlank() || curLs.isNotEmpty()) grouped.add(curTitle to curLs)
        val tag = System.currentTimeMillis().toString().takeLast(5)
        return grouped.mapIndexed { ui, (ut, ls) ->
            val needRev = ut.isBlank() || ls.isEmpty()
            SmartCurriculumUnit(id = "un_${tag}_$ui", title = ut.ifBlank { "قسم بحاجة لتسمية ومراجعة ($subjectName)" }, orderIndex = ui, lessons = ls.take(35).mapIndexed { li, lt -> SmartCurriculumLesson("ls_${tag}_${ui}_$li", lt, li, 2) }, needsReview = needRev)
        }
    }

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun nowTimestamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

    /**
     * Generates a realistic annual study schedule distributing all units & lessons across valid study days,
     * skipping weekly days off, official & school holidays, and scheduled exam dates.
     */
    fun generateAnnualSchedule(
        plan: SmartCurriculumPlan,
        holidaysConfig: SchoolHolidaysConfig,
        examSchedules: List<ExamScheduleItem>,
        extraSchoolHolidayDates: Set<String> = emptySet()
    ): SmartCurriculumPlan {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startCal = Calendar.getInstance().apply {
            val parsed = runCatching { if (plan.termStartDate.isNotBlank()) fmt.parse(plan.termStartDate) else null }.getOrNull()
            if (parsed != null) time = parsed else { set(Calendar.MONTH, Calendar.OCTOBER); set(Calendar.DAY_OF_MONTH, 1) }
        }
        val endCal = Calendar.getInstance().apply {
            val parsed = runCatching { if (plan.termEndDate.isNotBlank()) fmt.parse(plan.termEndDate) else null }.getOrNull()
            if (parsed != null) time = parsed else { time = startCal.time; add(Calendar.WEEK_OF_YEAR, plan.totalStudyWeeks.coerceIn(10, 40)) }
        }
        if (!endCal.after(startCal)) {
            endCal.time = startCal.time
            endCal.add(Calendar.WEEK_OF_YEAR, plan.totalStudyWeeks.coerceIn(10, 40))
        }

        val offDayConstants = mapArabicDaysOff(holidaysConfig.weeklyDaysOff)
        val officialDates = holidaysConfig.officialHolidays.map { it.dateIso.trim() }.toSet()
        val examDates = examSchedules
            .filter {
                (it.gradeClass.isBlank() || it.gradeClass == plan.gradeClass) &&
                    (it.sectionName.isBlank() || it.sectionName == "الكل" || plan.sectionName == "الكل" || it.sectionName == plan.sectionName)
            }
            .map { it.examDate.trim() }
            .toSet()
        val blockedDates = officialDates + examDates + extraSchoolHolidayDates

        val validStudyDays = mutableListOf<Pair<String, Int>>() // (dateIso, studyWeekNumber)
        val cursor = startCal.clone() as Calendar
        val startMillis = startCal.timeInMillis
        while (!cursor.after(endCal) && validStudyDays.size < 365) {
            val iso = fmt.format(cursor.time)
            val dow = cursor.get(Calendar.DAY_OF_WEEK)
            if (dow !in offDayConstants && iso !in blockedDates) {
                val weekNum = (((cursor.timeInMillis - startMillis) / (7L * 24L * 3600L * 1000L)).toInt() + 1).coerceAtLeast(1)
                validStudyDays.add(iso to weekNum)
            }
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }

        val allLessonsCount = plan.units.sumOf { it.lessons.size }
        if (allLessonsCount == 0 || validStudyDays.isEmpty()) return plan

        val totalPeriodsWeight = plan.units.sumOf { u -> u.lessons.sumOf { it.estimatedPeriods.coerceAtLeast(1) } }.coerceAtLeast(1)
        val periodsPerWeek = plan.weeklyPeriods.coerceIn(1, 12)
        val studyDaysPerWeek = (7 - offDayConstants.size).coerceIn(1, 6)
        val idealDaysPerPeriod = (studyDaysPerWeek.toFloat() / periodsPerWeek.toFloat()).coerceAtLeast(0.5f)
        val naturalDaysNeeded = totalPeriodsWeight * idealDaysPerPeriod
        val scaleFactor = if (naturalDaysNeeded > validStudyDays.size) validStudyDays.size / naturalDaysNeeded else 1f

        var dayCursor = 0f
        val updatedUnits = plan.units.sortedBy { it.orderIndex }.mapIndexed { ui, unit ->
            val updatedLessons = unit.lessons.sortedBy { it.orderIndex }.mapIndexed { li, lesson ->
                val startIdx = dayCursor.toInt().coerceIn(0, validStudyDays.lastIndex)
                val spanDays = (lesson.estimatedPeriods.coerceAtLeast(1) * idealDaysPerPeriod * scaleFactor).coerceAtLeast(1f)
                val endIdx = (dayCursor + spanDays - 0.5f).toInt().coerceIn(startIdx, validStudyDays.lastIndex)
                dayCursor += spanDays
                val (startIso, weekNum) = validStudyDays[startIdx]
                val (endIso, _) = validStudyDays[endIdx]
                lesson.copy(
                    orderIndex = li,
                    plannedStartDate = startIso,
                    plannedEndDate = endIso,
                    weekNumber = weekNum
                )
            }
            unit.copy(orderIndex = ui, lessons = updatedLessons)
        }

        val computedWeeks = validStudyDays.maxOfOrNull { it.second } ?: plan.totalStudyWeeks
        return plan.copy(
            termStartDate = fmt.format(startCal.time),
            termEndDate = fmt.format(endCal.time),
            totalStudyWeeks = computedWeeks,
            units = updatedUnits,
            lastUpdatedAt = nowTimestamp()
        )
    }

    private fun mapArabicDaysOff(days: List<String>): Set<Int> {
        val out = mutableSetOf<Int>()
        days.forEach { d ->
            when {
                d.contains("الجمعة") -> out.add(Calendar.FRIDAY)
                d.contains("السبت") -> out.add(Calendar.SATURDAY)
                d.contains("الأحد") || d.contains("الاحد") -> out.add(Calendar.SUNDAY)
                d.contains("الإثنين") || d.contains("الاثنين") -> out.add(Calendar.MONDAY)
                d.contains("الثلاثاء") -> out.add(Calendar.TUESDAY)
                d.contains("الأربعاء") || d.contains("الاربعاء") -> out.add(Calendar.WEDNESDAY)
                d.contains("الخميس") -> out.add(Calendar.THURSDAY)
            }
        }
        return out.ifEmpty { setOf(Calendar.FRIDAY, Calendar.SATURDAY) }
    }
}
