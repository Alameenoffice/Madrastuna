package com.example.quranoasis

import androidx.compose.runtime.Immutable

/**
 * نوع المشهد الفيكتوري ثلاثي الأبعاد (Compose Canvas) المصاحب لكل دعاء يومي.
 */
enum class DuaSceneType {
    MORNING_SUN,
    WAKE_UP_WINDOW,
    FOOD_TABLE,
    AFTER_FOOD_GRATITUDE,
    LEAVE_HOME_DOOR,
    WARM_HOME,
    SCHOOL_BAG,
    KNOWLEDGE_BOOK,
    MOON_LANTERN,
    PARENTS_HEART,
    SCHOOL_BUS,
    BLESSING_SPARK
}

/**
 * نموذج دعاء يومي مشكّل بالكامل مع معناه التربوي المبسّط للطفل.
 */
@Immutable
data class DailyDuaItem(
    val id: String,
    val orderNumber: Int,
    val title: String,
    val shortChipLabel: String,
    val duaText: String,
    val simpleMeaning: String,
    val sceneType: DuaSceneType
)

/**
 * قاعدة بيانات الأدعية اليومية الـ 12 لمحطة «أدعيتي اليومية»:
 * جميع النصوص مشكّلة بدقة وخالية تماماً من الآيات القرآنية لتتوافق مع محرك صوت المعلمة الأوفلاين.
 */
object DailyDuasCatalog {

    const val STARS_PER_DUA = 2

    val duas: List<DailyDuaItem> = listOf(
        DailyDuaItem(
            id = "dua_morning",
            orderNumber = 1,
            title = "دُعَاءُ الصَّبَاحِ",
            shortChipLabel = "الصباح",
            duaText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ هَذَا الْيَوْمِ وَبَرَكَتَهُ.",
            simpleMeaning = "نَبْدَأُ صَبَاحَنَا بِحَمْدِ اللَّهِ وَنَسْأَلُهُ الْخَيْرَ وَالْبَرَكَةَ وَالتَّوْفِيقَ فِي يَوْمِنَا.",
            sceneType = DuaSceneType.MORNING_SUN
        ),
        DailyDuaItem(
            id = "dua_wake_up",
            orderNumber = 2,
            title = "دُعَاءُ الِاسْتِيقَاظِ مِنَ النَّوْمِ",
            shortChipLabel = "الاستيقاظ",
            duaText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
            simpleMeaning = "نَشْكُرُ اللَّهَ تَعَالَى لِأَنَّهُ أَيْقَظَنَا بِخَيْرٍ وَعَافِيَةٍ لِنَبْدَأَ يَوْمًا جَدِيدًا.",
            sceneType = DuaSceneType.WAKE_UP_WINDOW
        ),
        DailyDuaItem(
            id = "dua_before_food",
            orderNumber = 3,
            title = "دُعَاءُ قَبْلَ الطَّعَامِ",
            shortChipLabel = "قبل الطعام",
            duaText = "بِسْمِ اللَّهِ، اللَّهُمَّ بَارِكْ لَنَا فِيمَا رَزَقْتَنَا وَارْزُقْنَا خَيْرًا مِنْهُ.",
            simpleMeaning = "نَذْكُرُ اسْمَ اللَّهِ قَبْلَ الْأَكْلِ لِيُبَارِكَ لَنَا فِي طَعَامِنَا وَيُقَوِّيَ أَجْسَامَنَا.",
            sceneType = DuaSceneType.FOOD_TABLE
        ),
        DailyDuaItem(
            id = "dua_after_food",
            orderNumber = 4,
            title = "دُعَاءُ بَعْدَ الطَّعَامِ",
            shortChipLabel = "بعد الطعام",
            duaText = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.",
            simpleMeaning = "نَحْمَدُ اللَّهَ الْكَرِيمَ عَلَى نِعْمَةِ الطَّعَامِ وَالشِّبَعِ، فَالشُّكْرُ يَزِيدُ النِّعَمَ.",
            sceneType = DuaSceneType.AFTER_FOOD_GRATITUDE
        ),
        DailyDuaItem(
            id = "dua_leave_home",
            orderNumber = 5,
            title = "دُعَاءُ الْخُرُوجِ مِنَ الْمَنْزِلِ",
            shortChipLabel = "الخروج",
            duaText = "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.",
            simpleMeaning = "نَسْتَعِينُ بِاللَّهِ عِنْدَ خُرُوجِنَا لِيَحْفَظَنَا وَيُرَافِقَنَا بِالسَّلَامَةِ أَيْنَمَا ذَهَبْنَا.",
            sceneType = DuaSceneType.LEAVE_HOME_DOOR
        ),
        DailyDuaItem(
            id = "dua_enter_home",
            orderNumber = 6,
            title = "دُعَاءُ دُخُولِ الْمَنْزِلِ",
            shortChipLabel = "الدخول",
            duaText = "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا.",
            simpleMeaning = "نَدْخُلُ بَيْتَنَا بِذِكْرِ اللَّهِ وَنُسَلِّمُ عَلَى أَهْلِنَا لِتَحُلَّ السَّكِينَةُ وَالْبَرَكَةُ.",
            sceneType = DuaSceneType.WARM_HOME
        ),
        DailyDuaItem(
            id = "dua_go_school",
            orderNumber = 7,
            title = "دُعَاءُ الذَّهَابِ إِلَى الْمَدْرَسَةِ",
            shortChipLabel = "المدرسة",
            duaText = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ الْخَيْرِ وَالتَّوْفِيقِ، وَيَسِّرْ لِي تَعَلُّمِي فِي مَدْرَسَتِي.",
            simpleMeaning = "نَدْعُو اللَّهَ أَنْ يُسَهِّلَ عَلَيْنَا دُرُوسَنَا وَيَجْعَلَ يَوْمَنَا الدِّرَاسِيَّ مُمْتِعًا وَنَافِعًا.",
            sceneType = DuaSceneType.SCHOOL_BAG
        ),
        DailyDuaItem(
            id = "dua_seek_knowledge",
            orderNumber = 8,
            title = "دُعَاءُ طَلَبِ الْعِلْمِ",
            shortChipLabel = "طلب العلم",
            duaText = "اللَّهُمَّ انْفَعْنِي بِمَا عَلَّمْتَنِي، وَعَلِّمْنِي مَا يَنْفَعُنِي، وَزِدْنِي عِلْمًا.",
            simpleMeaning = "نَطْلُبُ مِنَ اللَّهِ عِلْمًا نَافِعًا يَرْفَعُ قَدْرَنَا وَيُسَاعِدُنَا عَلَى نَفْعِ أَنْفُسِنَا وَالْآخَرِينَ.",
            sceneType = DuaSceneType.KNOWLEDGE_BOOK
        ),
        DailyDuaItem(
            id = "dua_before_sleep",
            orderNumber = 9,
            title = "دُعَاءُ قَبْلَ النَّوْمِ",
            shortChipLabel = "قبل النوم",
            duaText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
            simpleMeaning = "نَنَامُ مُطْمَئِنِّينَ فِي حِفْظِ اللَّهِ وَرِعَايَتِهِ حَتَّى نَسْتَيْقِظَ بِصِحَّةٍ وَنَشَاطٍ.",
            sceneType = DuaSceneType.MOON_LANTERN
        ),
        DailyDuaItem(
            id = "dua_parents",
            orderNumber = 10,
            title = "دُعَاءٌ لِلْوَالِدَيْنِ",
            shortChipLabel = "الوالدان",
            duaText = "اللَّهُمَّ اغْفِرْ لِي وَلِوَالِدَيَّ وَارْحَمْهُمَا، وَبَارِكْ فِي عُمْرِهِمَا وَصِحَّتِهِمَا.",
            simpleMeaning = "نَدْعُو لِأُمِّنَا وَأَبِينَا بِالرَّحْمَةِ وَالْعَافِيَةِ شُكْرًا لِحُبِّهِمَا وَتَعَبِهِمَا مِنْ أَجْلِنَا.",
            sceneType = DuaSceneType.PARENTS_HEART
        ),
        DailyDuaItem(
            id = "dua_riding",
            orderNumber = 11,
            title = "دُعَاءُ الرُّكُوبِ",
            shortChipLabel = "الركوب",
            duaText = "بِسْمِ اللَّهِ، الْحَمْدُ لِلَّهِ، اللَّهُمَّ احْفَظْنَا فِي طَرِيقِنَا وَبَلِّغْنَا بِالسَّلَامَةِ.",
            simpleMeaning = "نَذْكُرُ اللَّهَ عِنْدَ رُكُوبِ السَّيَّارَةِ أَوِ الْحَافِلَةِ لِيَحْمِيَنَا فِي كُلِّ طَرِيقٍ.",
            sceneType = DuaSceneType.SCHOOL_BUS
        ),
        DailyDuaItem(
            id = "dua_sneezing",
            orderNumber = 12,
            title = "دُعَاءُ الْعُطَاسِ وَحَمْدِ اللَّهِ",
            shortChipLabel = "العطاس",
            duaText = "الْحَمْدُ لِلَّهِ، وَإِذَا سَمِعْتُ أَخِي يَحْمَدُ اللَّهَ قُلْتُ لَهُ: يَرْحَمُكَ اللَّهُ.",
            simpleMeaning = "نَحْمَدُ اللَّهَ عَلَى الصِّحَّةِ عِنْدَ الْعُطَاسِ وَنَدْعُو لِبَعْضِنَا بِالرَّحْمَةِ وَالْخَيْرِ.",
            sceneType = DuaSceneType.BLESSING_SPARK
        )
    )
}
