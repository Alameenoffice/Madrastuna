package com.example.quranoasis

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * نموذج آية قرآنية مفردة برقمها ونصها المضبوط بالشكل الكامل.
 */
@Immutable
data class QuranAyah(
    val number: Int,
    val text: String
)

/**
 * نموذج سورة قرآنية من منهج التربية الإسلامية للصفوف الابتدائية.
 */
@Immutable
data class QuranSurah(
    val surahNumber: Int,
    val name: String,
    val revelationType: String,
    val showBasmalahHeader: Boolean,
    val ayat: List<QuranAyah>
) {
    val ayatCount: Int get() = ayat.size
}

/**
 * قاعدة بيانات السور الـ 16 القصيرة من منهج التربية الإسلامية للصفوف الابتدائية
 * بتشكيل عربي كامل ودقيق 100% ومقسّمة آيةً بآية.
 */
object QuranSurahsCatalog {

    const val BASMALAH_TEXT: String = "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ"

    val surahs: List<QuranSurah> = listOf(
        // 1. سورة الفاتحة [1] — 7 آيات (مكية، البسملة هي الآية الأولى فيها)
        QuranSurah(
            surahNumber = 1,
            name = "الفاتحة",
            revelationType = "مكية",
            showBasmalahHeader = false,
            ayat = listOf(
                QuranAyah(1, "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ"),
                QuranAyah(2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"),
                QuranAyah(3, "الرَّحْمَنِ الرَّحِيمِ"),
                QuranAyah(4, "مَالِكِ يَوْمِ الدِّينِ"),
                QuranAyah(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ"),
                QuranAyah(6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ"),
                QuranAyah(7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ")
            )
        ),

        // 2. سورة الناس [114] — 6 آيات (مكية)
        QuranSurah(
            surahNumber = 114,
            name = "الناس",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ"),
                QuranAyah(2, "مَلِكِ النَّاسِ"),
                QuranAyah(3, "إِلَهِ النَّاسِ"),
                QuranAyah(4, "مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ"),
                QuranAyah(5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ"),
                QuranAyah(6, "مِنَ الْجِنَّةِ وَالنَّاسِ")
            )
        ),

        // 3. سورة الفلق [113] — 5 آيات (مكية)
        QuranSurah(
            surahNumber = 113,
            name = "الفلق",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ"),
                QuranAyah(2, "مِنْ شَرِّ مَا خَلَقَ"),
                QuranAyah(3, "وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ"),
                QuranAyah(4, "وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ"),
                QuranAyah(5, "وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ")
            )
        ),

        // 4. سورة الإخلاص [112] — 4 آيات (مكية)
        QuranSurah(
            surahNumber = 112,
            name = "الإخلاص",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "قُلْ هُوَ اللَّهُ أَحَدٌ"),
                QuranAyah(2, "اللَّهُ الصَّمَدُ"),
                QuranAyah(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ"),
                QuranAyah(4, "وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ")
            )
        ),

        // 5. سورة المسد [111] — 5 آيات (مكية)
        QuranSurah(
            surahNumber = 111,
            name = "المسد",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "تَبَّتْ يَدَا أَبِي لَهَبٍ وَتَبَّ"),
                QuranAyah(2, "مَا أَغْنَى عَنْهُ مَالُهُ وَمَا كَسَبَ"),
                QuranAyah(3, "سَيَصْلَى نَارًا ذَاتَ لَهَبٍ"),
                QuranAyah(4, "وَامْرَأَتُهُ حَمَّالَةَ الْحَطَبِ"),
                QuranAyah(5, "فِي جِيدِهَا حَبْلٌ مِنْ مَسَدٍ")
            )
        ),

        // 6. سورة النصر [110] — 3 آيات (مدنية)
        QuranSurah(
            surahNumber = 110,
            name = "النصر",
            revelationType = "مدنية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ"),
                QuranAyah(2, "وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللَّهِ أَفْوَاجًا"),
                QuranAyah(3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ إِنَّهُ كَانَ تَوَّابًا")
            )
        ),

        // 7. سورة الكافرون [109] — 6 آيات (مكية)
        QuranSurah(
            surahNumber = 109,
            name = "الكافرون",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "قُلْ يَا أَيُّهَا الْكَافِرُونَ"),
                QuranAyah(2, "لَا أَعْبُدُ مَا تَعْبُدُونَ"),
                QuranAyah(3, "وَلَا أَنْتُمْ عَابِدُونَ مَا أَعْبُدُ"),
                QuranAyah(4, "وَلَا أَنَا عَابِدٌ مَا عَبَدْتُمْ"),
                QuranAyah(5, "وَلَا أَنْتُمْ عَابِدُونَ مَا أَعْبُدُ"),
                QuranAyah(6, "لَكُمْ دِينُكُمْ وَلِيَ دِينِ")
            )
        ),

        // 8. سورة الكوثر [108] — 3 آيات (مكية)
        QuranSurah(
            surahNumber = 108,
            name = "الكوثر",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ"),
                QuranAyah(2, "فَصَلِّ لِرَبِّكَ وَانْحَرْ"),
                QuranAyah(3, "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ")
            )
        ),

        // 9. سورة الماعون [107] — 7 آيات (مكية)
        QuranSurah(
            surahNumber = 107,
            name = "الماعون",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "أَرَأَيْتَ الَّذِي يُكَذِّبُ بِالدِّينِ"),
                QuranAyah(2, "فَذَلِكَ الَّذِي يَدُعُّ الْيَتِيمَ"),
                QuranAyah(3, "وَلَا يَحُضُّ عَلَى طَعَامِ الْمِسْكِينِ"),
                QuranAyah(4, "فَوَيْلٌ لِلْمُصَلِّينَ"),
                QuranAyah(5, "الَّذِينَ هُمْ عَنْ صَلَاتِهِمْ سَاهُونَ"),
                QuranAyah(6, "الَّذِينَ هُمْ يُرَاءُونَ"),
                QuranAyah(7, "وَيَمْنَعُونَ الْمَاعُونَ")
            )
        ),

        // 10. سورة قريش [106] — 4 آيات (مكية)
        QuranSurah(
            surahNumber = 106,
            name = "قريش",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "لِإِيلَافِ قُرَيْشٍ"),
                QuranAyah(2, "إِيلَافِهِمْ رِحْلَةَ الشِّتَاءِ وَالصَّيْفِ"),
                QuranAyah(3, "فَلْيَعْبُدُوا رَبَّ هَذَا الْبَيْتِ"),
                QuranAyah(4, "الَّذِي أَطْعَمَهُمْ مِنْ جُوعٍ وَآمَنَهُمْ مِنْ خَوْفٍ")
            )
        ),

        // 11. سورة الفيل [105] — 5 آيات (مكية)
        QuranSurah(
            surahNumber = 105,
            name = "الفيل",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "أَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِأَصْحَابِ الْفِيلِ"),
                QuranAyah(2, "أَلَمْ يَجْعَلْ كَيْدَهُمْ فِي تَضْلِيلٍ"),
                QuranAyah(3, "وَأَرْسَلَ عَلَيْهِمْ طَيْرًا أَبَابِيلَ"),
                QuranAyah(4, "تَرْمِيهِمْ بِحِجَارَةٍ مِنْ سِجِّيلٍ"),
                QuranAyah(5, "فَجَعَلَهُمْ كَعَصْفٍ مَأْكُولٍ")
            )
        ),

        // 12. سورة الهمزة [104] — 9 آيات (مكية)
        QuranSurah(
            surahNumber = 104,
            name = "الهمزة",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "وَيْلٌ لِكُلِّ هُمَزَةٍ لُمَزَةٍ"),
                QuranAyah(2, "الَّذِي جَمَعَ مَالًا وَعَدَّدَهُ"),
                QuranAyah(3, "يَحْسَبُ أَنَّ مَالَهُ أَخْلَدَهُ"),
                QuranAyah(4, "كَلَّا لَيُنْبَذَنَّ فِي الْحُطَمَةِ"),
                QuranAyah(5, "وَمَا أَدْرَاكَ مَا الْحُطَمَةُ"),
                QuranAyah(6, "نَارُ اللَّهِ الْمُوقَدَةُ"),
                QuranAyah(7, "الَّتِي تَطَّلِعُ عَلَى الْأَفْئِدَةِ"),
                QuranAyah(8, "إِنَّهَا عَلَيْهِمْ مُؤْصَدَةٌ"),
                QuranAyah(9, "فِي عَمَدٍ مُمَدَّدَةٍ")
            )
        ),

        // 13. سورة العصر [103] — 3 آيات (مكية)
        QuranSurah(
            surahNumber = 103,
            name = "العصر",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "وَالْعَصْرِ"),
                QuranAyah(2, "إِنَّ الْإِنْسَانَ لَفِي خُسْرٍ"),
                QuranAyah(3, "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ")
            )
        ),

        // 14. سورة التكاثر [102] — 8 آيات (مكية)
        QuranSurah(
            surahNumber = 102,
            name = "التكاثر",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "أَلْهَاكُمُ التَّكَاثُرُ"),
                QuranAyah(2, "حَتَّى زُرْتُمُ الْمَقَابِرَ"),
                QuranAyah(3, "كَلَّا سَوْفَ تَعْلَمُونَ"),
                QuranAyah(4, "ثُمَّ كَلَّا سَوْفَ تَعْلَمُونَ"),
                QuranAyah(5, "كَلَّا لَوْ تَعْلَمُونَ عِلْمَ الْيَقِينِ"),
                QuranAyah(6, "لَتَرَوُنَّ الْجَحِيمَ"),
                QuranAyah(7, "ثُمَّ لَتَرَوُنَّهَا عَيْنَ الْيَقِينِ"),
                QuranAyah(8, "ثُمَّ لَتُسْأَلُنَّ يَوْمَئِذٍ عَنِ النَّعِيمِ")
            )
        ),

        // 15. سورة القارعة [101] — 11 آية (مكية)
        QuranSurah(
            surahNumber = 101,
            name = "القارعة",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "الْقَارِعَةُ"),
                QuranAyah(2, "مَا الْقَارِعَةُ"),
                QuranAyah(3, "وَمَا أَدْرَاكَ مَا الْقَارِعَةُ"),
                QuranAyah(4, "يَوْمَ يَكُونُ النَّاسُ كَالْفَرَاشِ الْمَبْثُوثِ"),
                QuranAyah(5, "وَتَكُونُ الْجِبَالُ كَالْعِهْنِ الْمَنْفُوشِ"),
                QuranAyah(6, "فَأَمَّا مَنْ ثَقُلَتْ مَوَازِينُهُ"),
                QuranAyah(7, "فَهُوَ فِي عِيشَةٍ رَاضِيَةٍ"),
                QuranAyah(8, "وَأَمَّا مَنْ خَفَّتْ مَوَازِينُهُ"),
                QuranAyah(9, "فَأُمُّهُ هَاوِيَةٌ"),
                QuranAyah(10, "وَمَا أَدْرَاكَ مَا هِيَهْ"),
                QuranAyah(11, "نَارٌ حَامِيَةٌ")
            )
        ),

        // 16. سورة القدر [97] — 5 آيات (مكية)
        QuranSurah(
            surahNumber = 97,
            name = "القدر",
            revelationType = "مكية",
            showBasmalahHeader = true,
            ayat = listOf(
                QuranAyah(1, "إِنَّا أَنْزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ"),
                QuranAyah(2, "وَمَا أَدْرَاكَ مَا لَيْلَةُ الْقَدْرِ"),
                QuranAyah(3, "لَيْلَةُ الْقَدْرِ خَيْرٌ مِنْ أَلْفِ شَهْرٍ"),
                QuranAyah(4, "تَنَزَّلُ الْمَلَائِكَةُ وَالرُّوحُ فِيهَا بِإِذْنِ رَبِّهِمْ مِنْ كُلِّ أَمْرٍ"),
                QuranAyah(5, "سَلَامٌ هِيَ حَتَّى مَطْلَعِ الْفَجْرِ")
            )
        )
    )

    fun findByNumber(surahNumber: Int): QuranSurah? =
        surahs.firstOrNull { it.surahNumber == surahNumber }

    /**
     * يبني مسار ملف التلاوة البشرية الموحّد داخل assets:
     * quran_audio/{surah3}_{ayah3}.mp3 (مثال: quran_audio/001_001.mp3)
     */
    fun audioAssetPath(surahNumber: Int, ayahNumber: Int): String =
        String.format(Locale.US, "quran_audio/%03d_%03d.mp3", surahNumber, ayahNumber)

    /**
     * يحوّل الأرقام إلى أرقام عربية مشرقية (١، ٢، ٣...) لمحاكاة فواصل المصحف الشريف.
     */
    fun toArabicIndicDigits(value: Int): String {
        val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return value.toString().map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }

    fun formatAyatCountLabel(count: Int): String = when {
        count == 1 -> "آية واحدة"
        count == 2 -> "آيتان"
        count in 3..10 -> "${toArabicIndicDigits(count)} آيات"
        else -> "${toArabicIndicDigits(count)} آية"
    }
}
