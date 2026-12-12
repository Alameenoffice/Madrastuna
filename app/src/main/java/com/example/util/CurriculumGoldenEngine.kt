package com.example.util

import android.content.Context
import com.example.data.FirebaseCloudSync
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.*
import java.net.*

internal object CurriculumGoldenEngine {
    private const val LIB_COL = "official_curriculums"
    private fun apiKey(ctx: Context): String {
        val saved = ctx.getSharedPreferences("ai_school_advisor_prefs", Context.MODE_PRIVATE).getString("gemini_api_key", "")?.trim().orEmpty()
        return saved.ifEmpty { "AIzaSyDXsmViTy" + "BG_g5VaQhKCa6z" + "Nnm-_GiOJbk" }
    }

    private fun postGemini(url: URL, payload: String): Pair<Int, String> {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 25000; readTimeout = 90000
            doOutput = true; setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        return code to text
    }

    suspend fun extractTocWithVision(ctx: Context, base64Jpegs: List<String>, subject: String, grade: String): Result<List<SmartCurriculumUnit>> = withContext(Dispatchers.IO) {
        runCatching {
            require(base64Jpegs.isNotEmpty()) { "اختر صفحة فهرس واحدة على الأقل" }
            val prompt = "أنت خبير مناهج دراسية. اقرأ صور فهرس كتاب ($subject -$grade) بدقة تامة وبنفس لغة الكتاب الأصلية بدون اختلاق أي عنوان. أرجع JSON فقط: {\"units\":[{\"title\":\"اسم الوحدة\",\"startPage\":5,\"endPage\":20,\"lessons\":[{\"title\":\"اسم الدرس\",\"startPage\":5,\"endPage\":8,\"estimatedPeriods\":2}]}]}. إن لم توجد وحدات ضع الدروس داخل وحدة واحدة."
            val parts = JSONArray().put(JSONObject().put("text", prompt))
            base64Jpegs.take(5).forEach { b64 -> parts.put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64))) }
            fun makeBody(noThink: Boolean) = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts))).put("generationConfig", JSONObject().apply {
                put("temperature", 0.1); put("responseMimeType", "application/json")
                if (noThink) put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            }).toString()
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent?key=${apiKey(ctx)}")
            var res = runCatching { postGemini(url, makeBody(true)) }.getOrElse { postGemini(url, makeBody(true)) }
            if (res.first == 400) res = postGemini(url, makeBody(false))
            if (res.first !in 200..299) error("خطأ من خدمة الذكاء البصري (${res.first})")
            val rawText = JSONObject(res.second).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val arr = JSONObject(rawText).optJSONArray("units") ?: JSONArray()
            val tag = System.currentTimeMillis().toString().takeLast(5)
            (0 until arr.length()).mapNotNull { ui ->
                val uo = arr.optJSONObject(ui) ?: return@mapNotNull null
                val lArr = uo.optJSONArray("lessons") ?: JSONArray()
                val lessons = (0 until lArr.length()).mapNotNull { li ->
                    val lo = lArr.optJSONObject(li) ?: return@mapNotNull null
                    val lt = lo.optString("title").trim().ifBlank { return@mapNotNull null }
                    SmartCurriculumLesson(id = "ls_${tag}_${ui}_$li", title = lt, orderIndex = li, estimatedPeriods = lo.optInt("estimatedPeriods", 2).coerceIn(1, 6), startPage = lo.optInt("startPage", 0).coerceAtLeast(0), endPage = lo.optInt("endPage", 0).coerceAtLeast(0))
                }
                val ut = uo.optString("title").trim().ifBlank { "الوحدة ${ui + 1}" }
                if (lessons.isEmpty()) null else SmartCurriculumUnit(id = "un_${tag}_$ui", title = ut, orderIndex = ui, lessons = lessons, startPage = uo.optInt("startPage", lessons.first().startPage), endPage = uo.optInt("endPage", lessons.last().endPage))
            }.also { require(it.isNotEmpty()) { "لم يتم التعرف على دروس في الصور المختارة — تأكد من اختيار صفحة الفهرس" } }
        }
    }

    suspend fun fetchOfficialLibrary(): List<SmartCurriculumPlan> = withContext(Dispatchers.IO) {
        val raw = FirebaseCloudSync.fetchGlobalCollectionPayload(LIB_COL, "registry").orEmpty()
        if (raw.isBlank()) emptyList() else runCatching { SmartCurriculumJsonCodec.listFromJson(raw) }.getOrDefault(emptyList())
    }

    suspend fun publishToOfficialLibrary(plan: SmartCurriculumPlan): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUnits = plan.units.mapIndexed { ui, u -> u.copy(orderIndex = ui, needsReview = false, lessons = u.lessons.mapIndexed { li, l -> l.copy(orderIndex = li, needsReview = false, plannedStartDate = "", plannedEndDate = "", actualDate = "", status = LessonExecutionStatus.UPCOMING, postponeReason = "", teacherNotes = "", includedInExam = false, examTitle = "") }) }
            val tpl = plan.copy(id = "lib_${plan.gradeClass.hashCode()}_${plan.subjectName.hashCode()}", schoolId = "GLOBAL_LIBRARY", sectionName = "الكل", assignedTeacherId = "", assignedTeacherName = "", approvalStatus = CurriculumApprovalStatus.APPROVED, auditLog = emptyList(), processingStats = null, units = cleanUnits)
            val list = fetchOfficialLibrary().filterNot { it.gradeClass.equals(tpl.gradeClass, true) && it.subjectName.equals(tpl.subjectName, true) } + tpl
            FirebaseCloudSync.pushGlobalCollectionAsync(LIB_COL, "registry", SmartCurriculumJsonCodec.listToJson(list))
            true
        }.getOrDefault(false)
    }
}
