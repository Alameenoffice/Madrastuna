package com.example.quranoasis

/**
 * فهرس النطق الموحّد لمحطّتي «أدعيتي اليومية» و«أخلاقي الجميلة»:
 * - قاعدة صارمة لا استثناء فيها: لا يضم هذا الفهرس أي آية قرآنية إطلاقاً؛
 *   يقتصر حصراً على الأدعية اليومية، ومعانيها المبسّطة، والمواقف التربوية، وعبارات التشجيع والتوجيه.
 * - كل عبارة هنا مطابقة حرفياً (بنفس التشكيل والمسافات) للنص المرسَل إلى QuranSpokenAudioPlayer
 *   لتتطابق 100% مع بصمة MD5-12 عند توليد ملفات MP3 في assets/reading_audio/.
 */
object QuranOasisSpokenCatalog {

    // عبارات التشجيع والتوجيه التربوي
    const val PRAISE_DUA_MASTERED = "مَا شَاءَ اللَّهُ! حَفِظْتَ الدُّعَاءَ بِإِتْقَانٍ، بَارَكَ اللَّهُ فِيكَ يَا بَطَلُ!"
    const val PRAISE_ETIQUETTE_RIGHT = "أَحْسَنْتَ يَا بَطَلُ! تَصَرُّفٌ جَمِيلٌ يَدُلُّ عَلَى أَخْلَاقِكَ الرَّائِعَةِ!"
    const val HINT_ETIQUETTE_TRY_AGAIN = "فَكِّرْ قَلِيلًا يَا بَطَلُ، مَا التَّصَرُّفُ الْأَجْمَلُ هُنَا؟"
    const val PRAISE_ALL_MANNERS_DONE = "مُبَارَكٌ يَا بَطَلُ! اسْتَحْقَقْتَ وِسَامَ الْأَخْلَاقِ الْجَمِيلَةِ بِجَدَارَةٍ!"

    /**
     * القائمة الكاملة لجميع النصوص الصوتية المطلوب توليدها أوفلاين لمحطتي الأدعية والأخلاق
     * (خالية 100% من أي آيات قرآنية).
     */
    val ALL_SPOKEN_TEXTS: List<String> = buildList {
        // 1. عبارات التشجيع والتوجيه
        add(PRAISE_DUA_MASTERED)
        add(PRAISE_ETIQUETTE_RIGHT)
        add(HINT_ETIQUETTE_TRY_AGAIN)
        add(PRAISE_ALL_MANNERS_DONE)

        // 2. نصوص الأدعية اليومية الـ 12 ومعانيها المبسّطة
        DailyDuasCatalog.duas.forEach { dua ->
            add(dua.title)
            add(dua.duaText)
            add(dua.simpleMeaning)
        }

        // 3. نصوص المواقف التربوية الـ 10 وحكمها التربوية
        DailyEtiquetteCatalog.situations.forEach { item ->
            add(item.valueTitle)
            add(item.storyText)
            add(item.educationalWisdom)
        }
    }.distinct()
}
