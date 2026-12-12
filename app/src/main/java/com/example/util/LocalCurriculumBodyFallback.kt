package com.example.util

import com.example.model.SmartCurriculumLesson
import com.example.model.SmartCurriculumUnit

internal object LocalCurriculumBodyFallback {
    private val inlineUnitRx = Regex("(?:الفصل|الوحدة|Unit|Chapter|Module|Unité|Chapitre|بەش)\\s*(?:الأول|الأولى|الثاني|الثانية|الثالث|الثالثة|الرابع|الرابعة|الخامس|الخامسة|السادس|السادسة|السابع|السابعة|الثامن|الثامنة|[0-9٠-٩]+)", RegexOption.IGNORE_CASE)
    private val inlineLessonRx = Regex("(?:الدرس|سورة|الحديث|Lesson|Topic|Leçon|وانە)\\s*(?:الأول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر|[0-9٠-٩]+|\\S+)", RegexOption.IGNORE_CASE)

    fun buildFromBodyHeadings(bodyPages: List<CachedPageResult>): List<SmartCurriculumUnit> {
        val units = mutableListOf<SmartCurriculumUnit>()
        var uTitle = ""; var uStart = 0
        val lessons = mutableListOf<Triple<String, Int, CachedPageResult>>()
        val seen = mutableSetOf<String>()
        fun flush() {
            if (uTitle.isBlank() && lessons.isEmpty()) return
            val ui = units.size
            val sPg = if (uStart > 0) uStart else (lessons.firstOrNull()?.second ?: 0)
            val ePg = lessons.lastOrNull()?.second ?: sPg
            val built = lessons.mapIndexed { li, (lt, lp, pg) ->
                val nxt = lessons.getOrNull(li + 1)?.second
                val le = if (nxt != null && nxt > lp) nxt - 1 else lp
                SmartCurriculumLesson(
                    id = "ls_${ui + 1}_${li + 1}", title = lt, orderIndex = li,
                    estimatedPeriods = (le - lp + 1).coerceIn(1, 3), startPage = lp, endPage = le,
                    needsReview = lt.length < 5, reviewNote = if (lt.length < 5) "عنوان مختصر — يرجى المراجعة" else "",
                    hasTables = pg.hasTable, hasImages = pg.hasImage, hasEquations = pg.hasEquation
                )
            }
            units.add(SmartCurriculumUnit(
                id = "un_${ui + 1}", title = uTitle.ifBlank { "قسم بحاجة لتسمية ومراجعة (ص $sPg)" },
                orderIndex = ui, startPage = sPg, endPage = ePg,
                needsReview = uTitle.isBlank() || built.isEmpty(), lessons = built
            ))
            lessons.clear()
        }
        for (pg in bodyPages) {
            val top = pg.text.lines().take(24).map { it.trim() }.filter { it.length in 4..90 && !LocalArabicTextHelper.isNoise(it) }
            val uLn = top.firstOrNull { val n = LocalArabicTextHelper.normalize(it); (n.startsWith("الفصل ") || n.startsWith("الوحده ") || n.startsWith("الباب ") || n.startsWith("unit ") || n.startsWith("chapter ") || n.startsWith("module ") || inlineUnitRx.containsMatchIn(it)) && it.length <= 75 }
            if (uLn != null && seen.add("U:${LocalArabicTextHelper.normalize(uLn)}")) { flush(); uTitle = uLn; uStart = pg.pageNumber; continue }
            val lLn = top.firstOrNull { val n = LocalArabicTextHelper.normalize(it); (n.startsWith("الدرس ") || n.startsWith("lesson ") || n.startsWith("سوره ") || n.startsWith("الحديث ") || LocalArabicTextHelper.lessonHeaderRegex.matches(it) || inlineLessonRx.containsMatchIn(it)) && it.length <= 85 }
            if (lLn != null && seen.add("L:${LocalArabicTextHelper.normalize(lLn)}")) lessons.add(Triple(lLn, pg.pageNumber, pg))
        }
        flush()
        if (units.isNotEmpty() || bodyPages.isEmpty()) return units
        val chunks = bodyPages.chunked(16)
        return chunks.mapIndexed { ci, grp ->
            val sp = grp.first().pageNumber; val ep = grp.last().pageNumber
            val headings = grp.mapNotNull { p -> p.detectedHeading.takeIf { it.length >= 4 && !LocalArabicTextHelper.isNoise(it) }?.let { it to p } }.distinctBy { LocalArabicTextHelper.normalize(it.first) }.take(8)
            val ls = if (headings.isNotEmpty()) headings.mapIndexed { li, (h, p) -> SmartCurriculumLesson("ls_${ci + 1}_${li + 1}", h, li, 2, p.pageNumber, p.pageNumber, true, "مستخرج من عنوان الصفحة — يرجى المراجعة", p.hasTable, p.hasImage, p.hasEquation) }
            else listOf(SmartCurriculumLesson("ls_${ci + 1}_1", "موضوع الصفحات $sp – $ep (بحاجة لتسمية)", 0, 2, sp, ep, true, "كتاب مصوّر بدون فهرس نصي — يرجى تسمية الدرس"))
            SmartCurriculumUnit("un_${ci + 1}", "قسم الصفحات $sp – $ep (بحاجة لمراجعة وتسمية)", ci, ls, sp, ep, true)
        }
    }
}
