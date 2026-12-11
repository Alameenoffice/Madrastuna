package com.example.util

internal data class TocEntry(val title: String, val isUnit: Boolean, val printedPage: Int, val tocSourcePage: Int)
internal data class TocParseResult(val tocPageNumbers: Set<Int>, val entries: List<TocEntry>, val rawTocLines: List<String>)

internal object LocalCurriculumTocExtractor {
    fun extractTrailingPage(line: String): Pair<String, Int> {
        val normDigits = line.map { when (it) { '٠'->'0';'١'->'1';'٢'->'2';'٣'->'3';'٤'->'4';'٥'->'5';'٦'->'6';'٧'->'7';'٨'->'8';'٩'->'9'; else->it } }.joinToString("")
        val m = Regex("^(.+?)[.\\s…\\-–]{2,}(\\d{1,3})\\s*$").find(normDigits) ?: Regex("^(.+?)\\s+(\\d{1,3})\\s*$").find(normDigits)
        if (m != null) {
            val t = m.groupValues[1].trim().trimEnd('.', '…', '-', '–', ':')
            val p = m.groupValues[2].toIntOrNull() ?: 0
            val n = LocalArabicTextHelper.normalize(t)
            val mathEnd = listOf("حتي", "العدد", "الاعداد", "العددان", "باضافه", "بتكوين", "الوراء").any { n.endsWith(it) } || t.endsWith("،") || t.endsWith(",")
            if (!mathEnd && t.length >= 4 && p in 1..600) return t to p
        }
        return line.trim() to 0
    }

    fun extractToc(pages: List<CachedPageResult>, totalPages: Int): TocParseResult {
        val cands = pages.filter { it.pageNumber <= minOf(18, totalPages) || it.pageNumber >= (totalPages - 8).coerceAtLeast(1) }
        val tocPages = cands.filter { p ->
            val n = LocalArabicTextHelper.normalize(p.text)
            val hdr = n.contains("المحتوي") || n.contains("الفهرس") || n.contains("المحتويات") || n.contains("contents") || n.contains("sommaire") || n.contains("ناوه روك")
            val chCnt = p.text.lines().count { val t = it.trim(); t.length >= 6 && (LocalArabicTextHelper.normalize(t).startsWith("الفصل ") || LocalArabicTextHelper.normalize(t).startsWith("الوحده ")) }
            hdr || chCnt >= 2
        }.sortedBy { it.pageNumber }
        if (tocPages.isEmpty()) return TocParseResult(emptySet(), emptyList(), emptyList())

        val entries = mutableListOf<TocEntry>(); val rawLines = mutableListOf<String>(); val seen = mutableSetOf<String>()
        for (p in tocPages) {
            var inside = false
            for (ln in p.text.lines()) {
                val c = ln.trim().trimStart('•', '-', '–', '*', '·', '▪').trim()
                if (c.length !in 4..95 || LocalArabicTextHelper.isNoise(c)) continue
                rawLines.add("ص${p.pageNumber}: $c")
                val n = LocalArabicTextHelper.normalize(c)
                val isU = (n.startsWith("الفصل ") || n.startsWith("الوحده ") || n.startsWith("الباب ") || n.startsWith("المحور ") || n.startsWith("unit ") || n.startsWith("chapter ") || n.startsWith("module ") || n.startsWith("unite ") || n.startsWith("chapitre ") || n.startsWith("به ش")) && LocalArabicTextHelper.unitHeaderRegex.matches(c)
                if (isU) {
                    inside = true; val (tc, pg) = extractTrailingPage(c)
                    if (seen.add("U:${LocalArabicTextHelper.normalize(tc)}")) entries.add(TocEntry(tc, true, pg, p.pageNumber))
                } else if (inside && c.split(Regex("\\s+")).size <= 13) {
                    val (tc, pg) = extractTrailingPage(c)
                    if (tc.length >= 4 && seen.add("L:${entries.lastOrNull { it.isUnit }?.title.orEmpty()}:${LocalArabicTextHelper.normalize(tc)}")) {
                        entries.add(TocEntry(tc, false, pg, p.pageNumber))
                    }
                }
            }
        }
        return TocParseResult(tocPages.map { it.pageNumber }.toSet(), entries, rawLines)
    }
}
