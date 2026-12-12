package com.example.util

import java.text.Normalizer

internal object LocalArabicTextHelper {
    val unitHeaderRegex = Regex("^(?:الفصل|الوحدة|الوحدة\\s+الدراسية|الباب|المحور|القسم|Unit|Chapter|Module|Section|Unité|Chapitre|بەش|بەشی)\\s*(?:الأول|الاول|الأولى|الاولى|الثاني|الثانية|الثالث|الثالثة|الرابع|الرابعة|الخامس|الخامسة|السادس|السادسة|السابع|السابعة|الثامن|الثامنة|التاسع|التاسعة|العاشر|العاشرة|الحادي\\s+عشر|الثاني\\s+عشر|[0-9٠-٩]+)?\\s*[:\\-–—]?\\s*.*", RegexOption.IGNORE_CASE)
    val lessonHeaderRegex = Regex("^(?:الدرس|الموضوع|سورة|الحديث|نشاط|خطة\\s+حل\\s+المسألة|Lesson|Topic|Leçon|وانە|وانەی)\\s*(?:الأول|الاول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر|[0-9٠-٩]+)?\\s*[:\\-–—]?\\s*.*", RegexOption.IGNORE_CASE)

    fun sanitize(raw: String): String {
        val norm = Normalizer.normalize(raw, Normalizer.Form.NFKC)
            .replace("األ", "الأ").replace("اإل", "الإ").replace("اآل", "الآ")
            .replace(Regex("[\\uFFFD\\u0000\\u001A\\uE000-\\uF8FF\\u200B-\\u200F\\uFEFF]"), "")
        return norm.replace("\r\n", "\n").replace("\r", "\n").replace(Regex("[ \\t]+"), " ")
            .lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    fun normalize(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) when (ch) {
            in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
            'أ', 'إ', 'آ' -> sb.append('ا'); 'ة' -> sb.append('ه'); 'ى' -> sb.append('ي')
            '٠' -> sb.append('0'); '١' -> sb.append('1'); '٢' -> sb.append('2'); '٣' -> sb.append('3'); '٤' -> sb.append('4')
            '٥' -> sb.append('5'); '٦' -> sb.append('6'); '٧' -> sb.append('7'); '٨' -> sb.append('8'); '٩' -> sb.append('9')
            else -> sb.append(ch.lowercaseChar())
        }
        return sb.toString().replace(Regex("[^\\u0600-\\u06FFa-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    fun shouldRunOcr(text: String): Boolean {
        if (text.length < 30) return true
        val arabic = text.count { it in '\u0600'..'\u06FF' }
        val latin = text.count { it in 'a'..'z' || it in 'A'..'Z' }
        if (arabic < 18 && latin < 24) return true
        val toks = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (toks.size >= 8 && toks.count { it.length == 1 && it[0] in '\u0621'..'\u064A' && it != "و" }.toFloat() / toks.size > 0.28f) return true
        return false
    }

    fun detectHeading(text: String): String {
        val ls = text.lines().map { it.trim() }.filter { it.length in 4..85 && !isNoise(it) }
        val keyPrefixes = listOf("الفصل", "الوحده", "الدرس", "المحتوي", "الفهرس", "سوره", "الحديث", "unit", "chapter", "lesson", "contents")
        return (ls.firstOrNull { val n = normalize(it); keyPrefixes.any { k -> n.startsWith(k) } } ?: ls.firstOrNull().orEmpty()).take(70)
    }

    fun hasTable(text: String): Boolean = text.lines().count { it.contains("|") || it.contains("\t") } >= 2 || text.contains("جدول")
    fun hasEquation(text: String): Boolean = Regex("[0-9٠-٩]+\\s*[+=\\-×÷<>]\\s*[0-9٠-٩]+").containsMatchIn(text)
    fun isNoise(line: String): Boolean {
        val t = line.trim(); if (t.length < 3) return true
        val n = normalize(t); if (n.isBlank() || n.all { it.isDigit() || it.isWhitespace() }) return true
        return listOf("المحتوي", "المحتويات", "الفهرس", "فهرس الكتاب", "صفحه", "الصفحه", "سوف نتعلم في هذا الفصل", "الاختبار القبلي", "مراجعه الفصل", "اختبار الفصل", "وزاره التربيه", "جمهوريه العراق", "المديريه العامه للمناهج", "يوزع مجانا").any { n == it || (n.length < 26 && n.startsWith(it)) }
    }
}
