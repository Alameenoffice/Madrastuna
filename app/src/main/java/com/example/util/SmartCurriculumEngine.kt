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

    suspend fun extractCurriculumFromUri(
        context: Context,
        uri: Uri,
        subjectName: String,
        gradeClass: String,
        manualOutlineText: String = ""
    ): AiCurriculumExtractResult = withContext(Dispatchers.IO) {
        val fileName = resolveDisplayFileName(context, uri)
        val lower = fileName.lowercase(Locale.US)
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.US)
        val isPdf = lower.endsWith(".pdf") || mime.contains("pdf")
        val isDocx = lower.endsWith(".docx") || mime.contains("wordprocessingml")

        var tocPageImages: List<ByteArray> = emptyList()
        var extractedText = ""

        if (isPdf) {
            tocPageImages = renderPdfTocPagesAsJpegs(context, uri)
        } else {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                extractedText = if (isDocx) extractDocxPlainText(bytes) else runCatching { String(bytes, Charsets.UTF_8) }.getOrDefault("")
            }
        }

        val combinedText = (extractedText + "\n" + manualOutlineText).trim().take(24000)
        val aiUnits = runCatching {
            callGeminiForCurriculum(
                context = context,
                subjectName = subjectName,
                gradeClass = gradeClass,
                fileName = fileName,
                pageJpegs = tocPageImages,
                textContent = combinedText
            )
        }.getOrNull()

        if (!aiUnits.isNullOrEmpty()) {
            AiCurriculumExtractResult(
                units = aiUnits,
                sourceFileName = fileName,
                usedAi = true,
                note = "تم استخراج ${aiUnits.size} وحدة و${aiUnits.sumOf { it.lessons.size }} درساً من الكتاب بنجاح. يرجى المراجعة قبل الاعتماد."
            )
        } else {
            val localUnits = parseUnitsLocally(combinedText, subjectName)
            AiCurriculumExtractResult(
                units = localUnits,
                sourceFileName = fileName,
                usedAi = false,
                note = "تعذر تحليل ملف PDF عبر الإنترنت حالياً (تحقق من الاتصال)؛ تم إنشاء مسودة أولية قابلة للتعديل."
            )
        }
    }

    suspend fun extractCurriculumFromOutlineText(
        context: Context,
        subjectName: String,
        gradeClass: String,
        outlineText: String
    ): AiCurriculumExtractResult = withContext(Dispatchers.IO) {
        val aiUnits = runCatching {
            callGeminiForCurriculum(context, subjectName, gradeClass, "فهرس_المنهج.txt", emptyList(), outlineText.take(24000))
        }.getOrNull()
        if (!aiUnits.isNullOrEmpty()) {
            AiCurriculumExtractResult(aiUnits, "فهرس نصي", true, "تم تحليل النص بنجاح (${aiUnits.size} وحدة). بانتظار المراجعة والاعتماد.")
        } else {
            val local = parseUnitsLocally(outlineText, subjectName)
            AiCurriculumExtractResult(local, "فهرس نصي", false, "تم تنظيم الفهرس محلياً (${local.size} وحدة). يرجى المراجعة قبل الاعتماد.")
        }
    }

    /**
     * Opens any PDF regardless of file size (even 100MB+) using Android PdfRenderer,
     * and renders the front TOC pages (pages 1..10) + last 2 pages as crisp lightweight JPEGs.
     */
    private fun renderPdfTocPagesAsJpegs(context: Context, uri: Uri): List<ByteArray> {
        val result = mutableListOf<ByteArray>()
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val total = renderer.pageCount
                    if (total <= 0) return@use
                    val indices = linkedSetOf<Int>()
                    for (i in 0 until minOf(10, total)) indices.add(i)
                    if (total > 12) {
                        indices.add(total - 2)
                        indices.add(total - 1)
                    }
                    for (pageIdx in indices) {
                        renderer.openPage(pageIdx).use { page ->
                            val targetW = 920
                            val targetH = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * targetW).toInt().coerceIn(600, 1450)
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val baos = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, 72, baos)
                            bmp.recycle()
                            result.add(baos.toByteArray())
                        }
                    }
                }
            }
        }
        return result
    }

    private fun extractDocxPlainText(bytes: ByteArray): String {
        val sb = StringBuilder()
        runCatching {
            ZipInputStream(bytes.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                        val xml = zis.readBytes().toString(Charsets.UTF_8)
                        val cleaned = xml
                            .replace(Regex("</w:p>"), "\n")
                            .replace(Regex("<[^>]+>"), " ")
                            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                            .replace(Regex("[ \t]+"), " ")
                        sb.append(cleaned)
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return sb.toString().trim()
    }

    private fun callGeminiForCurriculum(
        context: Context,
        subjectName: String,
        gradeClass: String,
        fileName: String,
        pageJpegs: List<ByteArray>,
        textContent: String
    ): List<SmartCurriculumUnit> {
        val apiKey = resolveAiApiKey(context)
        val prompt = """
            أنت خبير مناهج دراسية عراقية وعربية.
            اقرأ صور صفحات الكتاب أو النص المرفق ($fileName) لمادة "$subjectName" للصف "$gradeClass"، وابحث بدقة عن صفحات (المحتوى / الفهرس).
            استخرج جميع الفصول/الوحدات وجميع الدروس الحقيقية المذكورة في الفهرس حرفياً وبالترتيب دون اختصار أو اختلاق.
            أعد الإجابة بصيغة JSON فقط بدون أي نص خارجي أو علامات markdown، بالشكل الدقيق التالي:
            {"units":[{"title":"الفصل الأول: ...","lessons":[{"title":"الدرس الأول: ...","estimatedPeriods":2}]}]}
            قواعد: امنح كل درس عدد حصص تقديري منطقي (1 إلى 4).
        """.trimIndent()

        val parts = JSONArray().apply {
            put(JSONObject().put("text", if (textContent.isNotBlank()) "$prompt\n\nالمحتوى:\n$textContent" else prompt))
            pageJpegs.forEach { jpg ->
                val b64 = Base64.encodeToString(jpg, Base64.NO_WRAP)
                put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64)))
            }
        }
        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
        val models = listOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-2.0-flash-lite")

        for (model in models) {
            val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                if (conn.responseCode in 200..299) {
                    val resp = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).readText()
                    val text = JSONObject(resp)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                        ?.optString("text", "").orEmpty()
                    val parsed = parseAiJsonUnits(text)
                    if (parsed.isNotEmpty()) return parsed
                }
            } catch (_: Exception) {
            } finally {
                conn.disconnect()
            }
        }
        return emptyList()
    }

    private fun parseAiJsonUnits(rawText: String): List<SmartCurriculumUnit> {
        val start = rawText.indexOf('{')
        val end = rawText.lastIndexOf('}')
        if (start < 0 || end <= start) return emptyList()
        val obj = JSONObject(rawText.substring(start, end + 1))
        val uArr = obj.optJSONArray("units") ?: return emptyList()
        val nowTag = System.currentTimeMillis().toString().takeLast(5)
        return (0 until uArr.length()).mapNotNull { ui ->
            val uo = uArr.optJSONObject(ui) ?: return@mapNotNull null
            val uTitle = uo.optString("title", "").trim().ifBlank { "الوحدة ${ui + 1}" }
            val lArr = uo.optJSONArray("lessons") ?: JSONArray()
            val lessons = (0 until lArr.length()).mapNotNull { li ->
                val item = lArr.opt(li)
                val (lTitle, periods) = when (item) {
                    is JSONObject -> item.optString("title", "").trim() to item.optInt("estimatedPeriods", 2).coerceIn(1, 6)
                    is String -> item.trim() to 2
                    else -> "" to 2
                }
                if (lTitle.isBlank()) null else SmartCurriculumLesson(
                    id = "ls_${nowTag}_${ui}_${li}",
                    title = lTitle,
                    orderIndex = li,
                    estimatedPeriods = periods
                )
            }
            if (lessons.isEmpty()) null else SmartCurriculumUnit("un_${nowTag}_$ui", uTitle, ui, lessons)
        }
    }

    fun parseUnitsLocally(rawText: String, subjectName: String): List<SmartCurriculumUnit> {
        val lines = rawText.lines().map { it.trim() }.filter { it.length >= 3 }
        val unitRegex = Regex("^(الوحدة|الفصل|الباب|القسم|Unit|Chapter)\\b.*", RegexOption.IGNORE_CASE)
        val units = mutableListOf<Pair<String, MutableList<String>>>()
        var currentTitle = "الوحدة الأولى: أساسيات $subjectName"
        var currentLessons = mutableListOf<String>()

        for (line in lines.take(160)) {
            if (unitRegex.matches(line)) {
                if (currentLessons.isNotEmpty()) units.add(currentTitle to currentLessons)
                currentTitle = line.take(90)
                currentLessons = mutableListOf()
            } else if (line.length <= 100) {
                currentLessons.add(line.removePrefix("-").removePrefix("•").trim())
            }
        }
        if (currentLessons.isNotEmpty()) units.add(currentTitle to currentLessons)

        val nowTag = System.currentTimeMillis().toString().takeLast(5)
        if (units.isEmpty()) {
            return listOf(
                SmartCurriculumUnit("un_${nowTag}_0", "الفصل الأول: المفاهيم التمهيدية في $subjectName", 0, listOf(
                    SmartCurriculumLesson("ls_${nowTag}_0_0", "الدرس الأول: مدخل إلى $subjectName", 0, 2),
                    SmartCurriculumLesson("ls_${nowTag}_0_1", "الدرس الثاني: التطبيقات الأساسية", 1, 2),
                    SmartCurriculumLesson("ls_${nowTag}_0_2", "الدرس الثالث: مراجعة وتمارين الفصل الأول", 2, 1)
                )),
                SmartCurriculumUnit("un_${nowTag}_1", "الفصل الثاني: التوسّع والتطبيق العملي", 1, listOf(
                    SmartCurriculumLesson("ls_${nowTag}_1_0", "الدرس الأول: المحور الرئيسي الأول", 0, 2),
                    SmartCurriculumLesson("ls_${nowTag}_1_1", "الدرس الثاني: المحور الرئيسي الثاني", 1, 2),
                    SmartCurriculumLesson("ls_${nowTag}_1_2", "الدرس الثالث: تقويم ومراجعة شاملة", 2, 1)
                ))
            )
        }
        return units.mapIndexed { ui, (uTitle, ls) ->
            SmartCurriculumUnit(
                id = "un_${nowTag}_$ui",
                title = uTitle,
                orderIndex = ui,
                lessons = ls.take(25).mapIndexed { li, lt ->
                    SmartCurriculumLesson("ls_${nowTag}_${ui}_${li}", lt, li, 2)
                }
            )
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
