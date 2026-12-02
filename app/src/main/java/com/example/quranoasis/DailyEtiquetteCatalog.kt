package com.example.quranoasis

import androidx.compose.runtime.Immutable

/**
 * نوع المشهد الفيكتوري ثلاثي الأبعاد (Compose Canvas) لكل قيمة أخلاقية في محطة «أخلاقي الجميلة».
 */
enum class EtiquetteSceneType {
    HONESTY_CROWN,
    TRUST_PENCIL,
    PARENTS_CARE,
    TEACHER_BOARD,
    CLEAN_CLASSROOM,
    SMILE_GREETING,
    HELPING_FRIEND,
    KINDNESS_NATURE,
    RESPECT_OTHERS,
    PERMISSION_DOOR
}

/**
 * خيار تصرّف داخل موقف تربوي تفاعلي.
 */
@Immutable
data class EtiquetteChoice(
    val id: String,
    val text: String,
    val isCorrect: Boolean
)

/**
 * نموذج موقف تربوي تفاعلي من حياة الطالب في المدرسة والبيت.
 */
@Immutable
data class DailyEtiquetteItem(
    val id: String,
    val orderNumber: Int,
    val valueTitle: String,
    val storyText: String,
    val choices: List<EtiquetteChoice>,
    val educationalWisdom: String,
    val sceneType: EtiquetteSceneType
)

/**
 * قاعدة بيانات المواقف التربوية الـ 10 لمحطة «أخلاقي الجميلة»:
 * تغطي الصدق، الأمانة، برّ الوالدين، احترام المعلم، النظافة، السلام، التعاون، الرفق، عدم السخرية، والاستئذان.
 */
object DailyEtiquetteCatalog {

    const val STARS_PER_MANNER = 2

    val situations: List<DailyEtiquetteItem> = listOf(
        DailyEtiquetteItem(
            id = "manner_honesty",
            orderNumber = 1,
            valueTitle = "الصِّدْقُ فِي الْقَوْلِ",
            storyText = "انْكَسَرَ كُوبُ الْمَاءِ دُونَ قَصْدٍ وَأَنْتَ تَلْعَبُ فِي الْبَيْتِ، وَسَأَلَتْكَ أُمُّكَ عَمَّا حَدَثَ. مَاذَا تَفْعَلُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "honesty_right",
                    text = "أَقُولُ الصِّدْقَ وَأَعْتَذِرُ بِلُطْفٍ وَأُسَاعِدُ فِي التَّنْظِيفِ.",
                    isCorrect = true
                ),
                EtiquetteChoice(
                    id = "honesty_wrong",
                    text = "أَخْبِئُ الْأَمْرَ وَأَقُولُ إِنَّنِي لَا أَعْرِفُ مَنْ كَسَرَهُ.",
                    isCorrect = false
                )
            ),
            educationalWisdom = "الصِّدْقُ يَجْعَلُ اللَّهَ يَرْضَى عَنَّا، وَيَجْعَلُ الْجَمِيعَ يَثِقُونَ بِنَا وَيُحِبُّونَنَا.",
            sceneType = EtiquetteSceneType.HONESTY_CROWN
        ),
        DailyEtiquetteItem(
            id = "manner_trust",
            orderNumber = 2,
            valueTitle = "الْأَمَانَةُ وَإِعَادَةُ مَا نَجِدُهُ",
            storyText = "وَجَدْتَ قَلَمًا جَمِيلًا مَنْسِيًّا عَلَى مَقْعَدِ الصَّفِّ بَعْدَ انْتِهَاءِ الدَّرْسِ. مَا التَّصَرُّفُ الصَّحِيحُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "trust_wrong",
                    text = "أَضَعُهُ فِي حَقِيبَتِي وَأَخُذُهُ مَعِي إِلَى الْبَيْتِ.",
                    isCorrect = false
                ),
                EtiquetteChoice(
                    id = "trust_right",
                    text = "أُسَلِّمُهُ إِلَى الْمُعَلِّمِ أَوْ أَبْحَثُ عَنْ صَاحِبِهِ لِأُعِيدَهُ إِلَيْهِ.",
                    isCorrect = true
                )
            ),
            educationalWisdom = "الْأَمَانَةُ خُلُقٌ عَظِيمٌ، وَإِعَادَةُ الْحُقُوقِ لِأَصْحَابِهَا تَزْرَعُ الْخَيْرَ وَالسَّعَادَةَ.",
            sceneType = EtiquetteSceneType.TRUST_PENCIL
        ),
        DailyEtiquetteItem(
            id = "manner_parents",
            orderNumber = 3,
            valueTitle = "بِرُّ الْوَالِدَيْنِ وَطَاعَتُهُمَا",
            storyText = "نَادَتْكَ أُمُّكَ لِتُسَاعِدَهَا فِي تَرْتِيبِ غُرْفَتِكَ بَيْنَمَا كُنْتَ تَسْتَمْتِعُ بِاللَّعِبِ. مَاذَا تَفْعَلُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "parents_right",
                    text = "أَسْتَجِيبُ فَوْرًا بِابْتِسَامَةٍ وَأَقُولُ: حَاضِرٌ يَا أُمِّي الْغَالِيَةَ.",
                    isCorrect = true
                ),
                EtiquetteChoice(
                    id = "parents_wrong",
                    text = "أَتَجَاهَلُ النِّدَاءَ وَأَسْتَمِرُّ فِي اللَّعِبِ حَتَّى أَنْتَهِيَ.",
                    isCorrect = false
                )
            ),
            educationalWisdom = "طَاعَةُ الْوَالِدَيْنِ بِمَحَبَّةٍ وَلُطْفٍ سَبَبٌ لِرِضَا اللَّهِ وَالْبَرَكَةِ وَالتَّفَوُّقِ.",
            sceneType = EtiquetteSceneType.PARENTS_CARE
        ),
        DailyEtiquetteItem(
            id = "manner_teacher",
            orderNumber = 4,
            valueTitle = "احْتِرَامُ الْمُعَلِّمِ وَالْإِصْغَاءُ",
            storyText = "يَشْرَحُ الْمُعَلِّمُ دَرْسًا جَدِيدًا عَلَى السَّبُّورَةِ وَتُرِيدُ أَنْ تَسْأَلَ سُؤَالًا. كَيْفَ تَتَصَرَّفُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "teacher_wrong",
                    text = "أُقَاطِعُ كَلَامَهُ بِصَوْتٍ عَالٍ دُونَ أَنْ أَرْفَعَ يَدِي.",
                    isCorrect = false
                ),
                EtiquetteChoice(
                    id = "teacher_right",
                    text = "أُصْغِي بِانْتِبَاهٍ وَأَرْفَعُ يَدِي بِأَدَبٍ حَتَّى يَأْذَنَ لِي بِالْكَلَامِ.",
                    isCorrect = true
                )
            ),
            educationalWisdom = "احْتِرَامُ الْمُعَلِّمِ وَحُسْنُ الْإِصْغَاءِ يَفْتَحَانِ لَنَا أَبْوَابَ الْفَهْمِ وَالْعِلْمِ النَّافِعِ.",
            sceneType = EtiquetteSceneType.TEACHER_BOARD
        ),
        DailyEtiquetteItem(
            id = "manner_cleanliness",
            orderNumber = 5,
            valueTitle = "نَظَافَةُ الصَّفِّ وَالْمَدْرَسَةِ",
            storyText = "انْتَهَيْتَ مِنْ بَرْيِ قَلَمِكَ وَرَأَيْتَ بَعْضَ الْأَوْرَاقِ الصَّغِيرَةِ بِجَانِبِ مَقْعَدِكَ. مَاذَا تَفْعَلُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "clean_right",
                    text = "أَجْمَعُهَا وَأَضَعُهَا فِي سَلَّةِ الْمُهْمَلَاتِ لِيَبْقَى صَفِّي نَظِيفًا وَجَمِيلًا.",
                    isCorrect = true
                ),
                EtiquetteChoice(
                    id = "clean_wrong",
                    text = "أَتْرُكُهَا عَلَى الْأَرْضِ لِيَجْمَعَهَا غَيْرِي لَاحِقًا.",
                    isCorrect = false
                )
            ),
            educationalWisdom = "النَّظَافَةُ مِنَ الْإِيمَانِ، وَالْمُحَافَظَةُ عَلَى نَظَافَةِ مَدْرَسَتِنَا تَعْكِسُ أَخْلَاقَنَا الرَّاقِيَةَ.",
            sceneType = EtiquetteSceneType.CLEAN_CLASSROOM
        ),
        DailyEtiquetteItem(
            id = "manner_greeting",
            orderNumber = 6,
            valueTitle = "إِفْشَاءُ السَّلَامِ وَالِابْتِسَامَةُ",
            storyText = "وَصَلْتَ صَبَاحًا إِلَى بَابِ الْمَدْرَسَةِ وَالتَقَيْتَ بِزُمَلَائِكَ وَمُعَلِّمِيكَ. كَيْفَ تَبْدَأُ يَوْمَكَ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "greeting_wrong",
                    text = "أَدْخُلُ صَامِتًا وَعَابِسًا دُونَ أَنْ أُلْقِيَ التَّحِيَّةَ عَلَى أَحَدٍ.",
                    isCorrect = false
                ),
                EtiquetteChoice(
                    id = "greeting_right",
                    text = "أَبْتَسِمُ بِلُطْفٍ وَأَقُولُ بِصَوْتٍ جَمِيلٍ: السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ.",
                    isCorrect = true
                )
            ),
            educationalWisdom = "السَّلَامُ وَالِابْتِسَامَةُ يَنْشُرَانِ الْمَحَبَّةَ وَالْبَهْجَةَ بَيْنَ الْأَصْدِقَاءِ كُلَّ صَبَاحٍ.",
            sceneType = EtiquetteSceneType.SMILE_GREETING
        ),
        DailyEtiquetteItem(
            id = "manner_cooperation",
            orderNumber = 7,
            valueTitle = "التَّعَاوُنُ وَمُسَاعَدَةُ الزَّمِيلِ",
            storyText = "وَقَعَتْ كُتُبُ زَمِيلِكَ وَدَفَاتِرُهُ عَلَى الْأَرْضِ فِي مَمَرِّ الْمَدْرَسَةِ. مَا التَّصَرُّفُ الْأَجْمَلُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "coop_right",
                    text = "أُبَادِرُ بِسُرْعَةٍ لِمُسَاعَدَتِهِ فِي جَمْعِ كُتُبِهِ وَأَطْمَئِنُّ عَلَيْهِ.",
                    isCorrect = true
                ),
                EtiquetteChoice(
                    id = "coop_wrong",
                    text = "أَمْشِي بِسُرْعَةٍ وَأَتْرُكُهُ يَجْمَعُهَا وَحْدَهُ.",
                    isCorrect = false
                )
            ),
            educationalWisdom = "التَّعَاوُنُ وَمُسَاعَدَةُ الْآخَرِينَ تَجْعَلُنَا إِخْوَةً مُتَحَابِّينَ وَيُكْثِرُ اللَّهُ لَنَا بِهَا الْأَجْرَ.",
            sceneType = EtiquetteSceneType.HELPING_FRIEND
        ),
        DailyEtiquetteItem(
            id = "manner_nature",
            orderNumber = 8,
            valueTitle = "الرِّفْقُ بِالْحَيَوَانِ وَالنَّبَاتِ",
            storyText = "رَأَيْتَ قِطَّةً صَغِيرَةً عَطْشَانَةً وَنَبْتَةً جَمِيلَةً فِي حَدِيقَةِ الْبَيْتِ. مَاذَا تَفْعَلُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "nature_wrong",
                    text = "أَقْطِفُ أَزْهَارَ النَّبْتَةِ وَأُخِيفُ الْقِطَّةَ الصَّغِيرَةَ.",
                    isCorrect = false
                ),
                EtiquetteChoice(
                    id = "nature_right",
                    text = "أَضَعُ مَاءً نَظِيفًا لِلْقِطَّةِ وَأَسْقِي النَّبْتَةَ بِلُطْفٍ وَرَحْمَةٍ.",
                    isCorrect = true
                )
            ),
            educationalWisdom = "الرَّحْمَةُ بِالْحَيَوَانِ وَالنَّبَاتِ عَمَلٌ نَبِيلٌ يُحِبُّهُ اللَّهُ وَيَجْزِي عَلَيْهِ بِالْخَيْرِ الْكَثِيرِ.",
            sceneType = EtiquetteSceneType.KINDNESS_NATURE
        ),
        DailyEtiquetteItem(
            id = "manner_respect",
            orderNumber = 9,
            valueTitle = "عَدَمُ السُّخْرِيَةِ مِنَ الْآخَرِينَ",
            storyText = "أَخْطَأَ زَمِيلُكَ فِي قِرَاءَةِ كَلِمَةٍ صَعْبَةٍ أَمَامَ الصَّفِّ وَشَعَرَ بِالْخَجَلِ. كَيْفَ تَتَصَرَّفُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "respect_right",
                    text = "أَحْتَرِمُهُ وَلَا أَضْحَكُ عَلَيْهِ، بَلْ أُشَجِّعُهُ بِكَلِمَةٍ طَيِّبَةٍ.",
                    isCorrect = true
                ),
                EtiquetteChoice(
                    id = "respect_wrong",
                    text = "أَضْحَكُ مِنْ خَطَئِهِ وَأُقَلِّدُ صَوْتَهُ أَمَامَ الْأَصْدِقَاءِ.",
                    isCorrect = false
                )
            ),
            educationalWisdom = "الْكَلِمَةُ الطَّيِّبَةُ تَجْبُرُ الْقُلُوبَ، وَالتَّشْجِيعُ يَجْعَلُ زُمَلَاءَنَا أَكْثَرَ ثِقَةً وَسَعَادَةً.",
            sceneType = EtiquetteSceneType.RESPECT_OTHERS
        ),
        DailyEtiquetteItem(
            id = "manner_permission",
            orderNumber = 10,
            valueTitle = "أَدَبُ الِاسْتِئْذَانِ",
            storyText = "أَرَدْتَ الدُّخُولَ إِلَى غُرْفَةِ وَالِدَيْكَ أَوِ اسْتِعَارَةَ مِمْحَاةِ زَمِيلِكَ فِي الصَّفِّ. مَا الْأَدَبُ الْجَمِيلُ؟",
            choices = listOf(
                EtiquetteChoice(
                    id = "perm_wrong",
                    text = "أَدْخُلُ مُبَاشَرَةً أَوْ آخُذُ الْمِمْحَاةَ دُونَ أَنْ أَسْتَأْذِنَ.",
                    isCorrect = false
                ),
                EtiquetteChoice(
                    id = "perm_right",
                    text = "أَطْرُقُ الْبَابَ بِلُطْفٍ وَأَسْتَأْذِنُ بِأَدَبٍ قَبْلَ الدُّخُولِ أَوْ أَخْذِ أَيِّ غَرَضٍ.",
                    isCorrect = true
                )
            ),
            educationalWisdom = "الِاسْتِئْذَانُ يَدُلُّ عَلَى الْأَدَبِ الرَّفِيعِ وَاحْتِرَامِ خُصُوصِيَّةِ الْآخَرِينَ وَمُمْتَلَكَاتِهِمْ.",
            sceneType = EtiquetteSceneType.PERMISSION_DOOR
        )
    )
}
