package com.example.util

internal data class TocEntry(val title: String, val isUnit: Boolean, val printedPage: Int, val tocSourcePage: Int)
internal data class TocParseResult(val tocPageNumbers: Set<Int>, val entries: List<TocEntry>, val rawTocLines: List<String>)

internal object LocalCurriculumTocExtractor {
    private fun toAsciiDigits(s: String) = s.map { when (it) { '٠'->'0';'١'->'1';'٢'->'2';'٣'->'3';'٤'->'4';'٥'->'5';'٦'->'6';'٧'->'7';'٨'->'8';'٩'->'9'; else->it } }.joinToString("")

    fun extractTrailingPage(line: String): Pair<String, Int> {
        val d = toAsciiDigits(line).trim()
        Regex("^(\\d{1,3})\\s*[-–—]\\s*(\\d{1,3})\\s+(.{4,})$").find(d)?.let { m ->
            val a = m.groupValues[1].toIntOrNull() ?: 0; val b = m.groupValues[2].toIntOrNull() ?: 0; val t = m.groupValues[3].trim()
            if (minOf(a, b) in 1..600) return t to minOf(a, b)
        }
        Regex("^(.{4,}?)[.\\s…]+(\\d{1,3})\\s*[-–—]\\s*(\\d{1,3})\\s*$").find(d)?.let { m ->
            val a = m.groupValues[2].toIntOrNull() ?: 0; val b = m.groupValues[3].toIntOrNull() ?: 0; val t = m.groupValues[1].trim().trimEnd('.', '…', '-', '–', ':')
            if (minOf(a, b) in 1..600) return t to minOf(a, b)
        }
        val m = Regex("^(.+?)[.\\s…\\-–]{2,}(\\d{1,3})\\s*$").find(d) ?: Regex("^(.+?)\\s+(\\d{1,3})\\s*$").find(d)
        if (m != null) {
            val t = m.groupValues[1].trim().trimEnd('.', '…', '-', '–', ':')
            val p = m.groupValues[2].toIntOrNull() ?: 0
            val n = LocalArabicTextHelper.normalize(t)
            val mathEnd = listOf("حتي", "العدد", "الاعداد", "العددان", "باضافه", "بتكوين", "الوراء").any { n.endsWith(it) } || t.endsWith("،") || t.endsWith(",")
            if (!mathEnd && t.length >= 4 && p in 1..600) return t to p
        }
        Regex("^(\\d{1,3})\\s+([^\\d].{3,})$").find(d)?.let { l ->
            val p = l.groupValues[1].toIntOrNull() ?: 0; val t = l.groupValues[2].trim()
            if (p in 1..600 && !t.startsWith("-") && !t.startsWith("–")) return t to p
        }
        return line.trim() to 0
    }

    private fun isUnitTitle(c: String): Boolean {
        val n = LocalArabicTextHelper.normalize(c)
        return (n.startsWith("الفصل ") || n.startsWith("الوحده ") || n.startsWith("الباب ") || n.startsWith("المحور ") ||
            n.startsWith("unit ") || n.startsWith("chapter ") || n.startsWith("module ") || n.startsWith("unite ") || n.startsWith("chapitre ") || n.startsWith("به ش")) &&
            LocalArabicTextHelper.unitHeaderRegex.matches(c)
    }

    fun extractToc(pages: List<CachedPageResult>, totalPages: Int): TocParseResult {
        val cands = pages.filter { it.pageNumber <= minOf(18, totalPages) || it.pageNumber >= (totalPages - 8).coerceAtLeast(1) }
        val tocPages = cands.filter { p ->
            val n = LocalArabicTextHelper.normalize(p.text)
            val hdr = n.contains("المحتوي") || n.contains("الفهرس") || n.contains("المحتويات") || n.contains("contents") || n.contains("sommaire") || n.contains("ناوه روك")
            val chCnt = p.text.lines().count { val (t, _) = extractTrailingPage(it.trim()); val nt = LocalArabicTextHelper.normalize(t); t.length >= 5 && (nt.startsWith("الفصل ") || nt.startsWith("الوحده ") || nt.startsWith("الدرس ") || nt.startsWith("unit ") || nt.startsWith("chapter ") || nt.startsWith("lesson ")) }
            val numCnt = p.text.lines().count { val (t, pg) = extractTrailingPage(it.trim()); t.length >= 5 && pg in 1..totalPages }
            hdr || chCnt >= 2 || numCnt >= 5
        }.sortedBy { it.pageNumber }
        if (tocPages.isEmpty()) return TocParseResult(emptySet(), emptyList(), emptyList())

        val entries = mutableListOf<TocEntry>(); val rawLines = mutableListOf<String>(); val seen = mutableSetOf<String>()
        for (p in tocPages) {
            var inside = false
            for (ln in p.text.lines()) {
                val c = ln.trim().trimStart('•', '-', '–', '*', '·', '▪').trim()
                if (c.length !in 4..110 || LocalArabicTextHelper.isNoise(c)) continue
                rawLines.add("ص${p.pageNumber}: $c")
                val (tc, pg) = extractTrailingPage(c)
                if (tc.length < 4 || LocalArabicTextHelper.isNoise(tc)) continue
                val isU = isUnitTitle(tc)
                val isL = LocalArabicTextHelper.lessonHeaderRegex.matches(tc)
                if (isU) {
                    inside = true
                    if (seen.add("U:${LocalArabicTextHelper.normalize(tc)}")) entries.add(TocEntry(tc, true, pg, p.pageNumber))
                } else if ((inside || isL || pg in 1..totalPages) && tc.split(Regex("\\s+")).size <= 14) {
                    inside = true
                    if (seen.add("L:${entries.lastOrNull { it.isUnit }?.title.orEmpty()}:${LocalArabicTextHelper.normalize(tc)}")) {
                        entries.add(TocEntry(tc, false, pg, p.pageNumber))
                    }
                }
            }
        }
        return TocParseResult(tocPages.map { it.pageNumber }.toSet(), entries, rawLines)
    }
}
