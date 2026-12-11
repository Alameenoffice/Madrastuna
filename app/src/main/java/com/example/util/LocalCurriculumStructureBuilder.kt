package com.example.util

import com.example.model.SmartCurriculumLesson
import com.example.model.SmartCurriculumUnit
import com.example.model.TocComparisonItem

internal data class StructureBuildResult(val units: List<SmartCurriculumUnit>, val tocComparison: List<TocComparisonItem>)

internal object LocalCurriculumStructureBuilder {
    private val prefixStrip = Regex("^(?:الفصل|الوحدة|الباب|الدرس)\\s+(?:الأول|الاول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر|[0-9٠-٩]+)\\s*[:\\-–]?")

    fun build(orderedPages: List<CachedPageResult>, toc: TocParseResult, totalPages: Int): StructureBuildResult {
        val body = orderedPages.filter { it.pageNumber !in toc.tocPageNumbers }
        if (toc.entries.none { it.isUnit }) return StructureBuildResult(LocalCurriculumBodyFallback.buildFromBodyHeadings(body), emptyList())
        val normBody = body.associate { it.pageNumber to LocalArabicTextHelper.normalize(it.text) }
        fun findPage(title: String, minP: Int, maxP: Int, isLesson: Boolean): Int {
            val q = LocalArabicTextHelper.normalize(title.replace(prefixStrip, ""))
            val words = q.split(" ").filter { it.length >= 2 }; if (words.isEmpty()) return 0
            var bestP = 0; var bestS = 0
            for (p in body) {
                if (p.pageNumber !in minP..maxP) continue
                val pn = normBody[p.pageNumber].orEmpty(); if (pn.isBlank()) continue
                var s = if (q.length >= 5 && pn.contains(q)) 100 else { val r = words.count { pn.contains(it) }.toFloat() / words.size; if (r >= 0.65f) (r * 70).toInt() else 0 }
                if (s > 0 && isLesson && pn.contains("الدرس")) s += 15
                if (s > 0 && !isLesson && (pn.contains("الفصل") || pn.contains("سوف نتعلم"))) s += 20
                if (s > bestS) { bestS = s; bestP = p.pageNumber }
            }
            return if (bestS >= 55) bestP else 0
        }
        val rawUnits = mutableListOf<Pair<TocEntry, MutableList<TocEntry>>>()
        toc.entries.forEach { if (it.isUnit) rawUnits.add(it to mutableListOf()) else rawUnits.lastOrNull()?.second?.add(it) }
        val cmp = mutableListOf<TocComparisonItem>()
        var uCur = (toc.tocPageNumbers.maxOrNull() ?: 1) + 1
        val uStarts = rawUnits.map { (u, _) ->
            val f = findPage(u.title, uCur, totalPages, false); val r = if (f > 0) f else if (u.printedPage in 1..totalPages) u.printedPage else 0
            if (r > 0) uCur = r; cmp.add(TocComparisonItem(u.title, if (f > 0) u.title else "", f > 0, u.printedPage, r, "UNIT")); r
        }
        val units = rawUnits.mapIndexed { ui, (u, lList) ->
            val us = uStarts[ui]; val nxtU = uStarts.drop(ui + 1).firstOrNull { it > 0 } ?: (totalPages + 1)
            val ue = if (us > 0) (nxtU - 1).coerceIn(us, totalPages) else 0
            var lCur = if (us > 0) us else ((toc.tocPageNumbers.maxOrNull() ?: 1) + 1); val maxP = if (ue > 0) ue else totalPages
            val lStarts = lList.map { l ->
                val f = findPage(l.title, lCur, maxP, true); val r = if (f > 0) f else if (l.printedPage in 1..totalPages) l.printedPage else 0
                if (r > 0) lCur = r; cmp.add(TocComparisonItem(l.title, if (f > 0) l.title else "", f > 0, l.printedPage, r, "LESSON")); r to (f > 0)
            }
            val lessons = lList.mapIndexed { li, l ->
                val (ls, ok) = lStarts[li]; val nxtL = lStarts.drop(li + 1).firstOrNull { it.first > 0 }?.first ?: (if (ue > 0) ue + 1 else 0)
                val le = if (ls > 0 && nxtL > ls) (nxtL - 1).coerceAtMost(totalPages) else ls
                val sl = if (ls > 0 && le >= ls) body.filter { it.pageNumber in ls..le } else emptyList()
                SmartCurriculumLesson(id = "ls_${ui + 1}_${li + 1}", title = l.title, orderIndex = li, estimatedPeriods = if (ls > 0 && le - ls >= 4) 3 else if (ls > 0 && le > ls) 2 else 1, startPage = ls, endPage = le, needsReview = !ok && ls == 0, reviewNote = if (!ok && ls == 0) "لم يتم تأكيد الصفحة تلقائياً" else "", hasTables = sl.any { it.hasTable }, hasImages = sl.any { it.hasImage }, hasEquations = sl.any { it.hasEquation })
            }
            SmartCurriculumUnit(id = "un_${ui + 1}", title = u.title, orderIndex = ui, startPage = us, endPage = ue, needsReview = us == 0 || lessons.isEmpty(), lessons = lessons)
        }
        return StructureBuildResult(units, cmp)
    }
}
