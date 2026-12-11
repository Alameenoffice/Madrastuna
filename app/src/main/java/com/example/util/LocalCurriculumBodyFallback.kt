package com.example.util

import com.example.model.SmartCurriculumLesson
import com.example.model.SmartCurriculumUnit

internal object LocalCurriculumBodyFallback {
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
                id = "un_${ui + 1}", title = uTitle.ifBlank { "قسم غير معنون (يحتاج مراجعة - ص $sPg)" },
                orderIndex = ui, startPage = sPg, endPage = ePg,
                needsReview = uTitle.isBlank() || built.isEmpty(), lessons = built
            ))
            lessons.clear()
        }
        for (pg in bodyPages) {
            val top = pg.text.lines().take(10).map { it.trim() }.filter { it.length >= 4 && !LocalArabicTextHelper.isNoise(it) }
            val uLn = top.firstOrNull { val n = LocalArabicTextHelper.normalize(it); (n.startsWith("الفصل ") || n.startsWith("الوحده ") || n.startsWith("الباب ")) && it.length <= 75 }
            if (uLn != null && seen.add("U:${LocalArabicTextHelper.normalize(uLn)}")) { flush(); uTitle = uLn; uStart = pg.pageNumber; continue }
            val lLn = top.firstOrNull { val n = LocalArabicTextHelper.normalize(it); (n.startsWith("الدرس ") || LocalArabicTextHelper.lessonHeaderRegex.matches(it)) && it.length <= 80 }
            if (lLn != null && seen.add("L:${LocalArabicTextHelper.normalize(lLn)}")) lessons.add(Triple(lLn, pg.pageNumber, pg))
        }
        flush(); return units
    }
}
