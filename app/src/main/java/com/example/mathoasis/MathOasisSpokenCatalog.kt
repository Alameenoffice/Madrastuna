package com.example.mathoasis

/**
 * الكتالوج الصوتي المقتصد والموحّد لواحة الرياضيات الذكية (≤ 65 نصاً مشكّلاً فقط):
 * يرتبط مباشرةً بمحرك الصوت الأوفلاين الموحّد (assets/reading_audio/{md5_12}.mp3)
 * ويشارك عبارات التشجيع الأصلية من واحة القراءة الذكية دون أي Android TTS.
 */
object MathOasisSpokenCatalog {

    // عبارات التشجيع المشتركة حرفياً مع واحة القراءة الذكية
    const val PRAISE_EXCELLENT = "ممتاز يا بطل!"
    const val PRAISE_WELL_DONE = "أحسنت يا بطل!"
    const val PRAISE_WONDERFUL = "رائع جداً!"
    const val TRY_AGAIN_HERO = "حاول مرة أخرى يا بطل!"
    const val TRY_AGAIN_CLOSE = "أنت قريب، جرّب مجدداً!"

    // الترحيب والمستويات
    const val GREETING_MATH_OASIS = "أَهْلاً بِكَ فِي وَاحَةِ الرِّيَاضِيَّاتِ الذَّكِيَّة!"
    const val LEVEL_EASY = "المُسْتَوَى السَّهْل"
    const val LEVEL_MEDIUM = "المُسْتَوَى الْمُتَوَسِّط"
    const val LEVEL_ADVANCED = "المُسْتَوَى الْمُتَقَدِّم"

    // المقارنة والعمليات
    const val OP_GREATER_THAN = "أَكْبَرُ مِنْ"
    const val OP_LESS_THAN = "أَصْغَرُ مِنْ"
    const val OP_EQUALS = "يُسَاوِي"
    const val OP_PLUS = "زَائِد"
    const val OP_MINUS = "نَاقِص"

    // الأشكال الهندسية
    const val SHAPE_CIRCLE = "دَائِرَة"
    const val SHAPE_SQUARE = "مُرَبَّع"
    const val SHAPE_TRIANGLE = "مُثَلَّث"
    const val SHAPE_RECTANGLE = "مُسْتَطِيل"
    const val SHAPE_STAR = "نَجْمَة"
    const val SHAPE_HEXAGON = "سُدَاسِي"

    // تعليمات الألعاب والألغاز القصيرة القابلة لإعادة الاستخدام
    const val INSTR_WRITE_DIGIT = "تَتَبَّعِ النَّجْمَةَ لِكِتَابَةِ الرَّقَمِ"
    const val INSTR_COMPLETE_TO_10 = "أَكْمِلِ الْعَدَدَ إِلَى عَشَرَة"
    const val INSTR_COMPLETE_TO_20 = "أَكْمِلِ الْعَدَدَ إِلَى عِشْرِين"
    const val INSTR_COMPLETE_TO_100 = "أَكْمِلِ الْعَدَدَ إِلَى مِئَة"
    const val INSTR_TEN_FRAME = INSTR_COMPLETE_TO_10
    const val QUESTION_HOW_MANY_APPLES_ALL = "كَمْ عَدَدُ التُّفَّاحَاتِ كُلِّهَا؟"
    const val QUESTION_HOW_MANY_APPLES_LEFT = "كَمْ تُفَّاحَةً بَقِيَتْ فِي السَّلَّةِ؟"
    const val INSTR_JUMP_NUMBER_LINE = "اقْفِزْ عَلَى خَطِّ الْأَعْدَادِ"
    const val INSTR_BASKET_ADD = "اِسْحَبِ التُّفَّاحَاتِ إِلَى السَّلَّةِ لِتَجْمَعَهَا"
    const val INSTR_BASKET_SUB = "اِسْحَبِ التُّفَّاحَاتِ خَارِجَ السَّلَّةِ لِتَطْرَحَهَا"
    const val INSTR_NUMBER_LINE = "اِقْفِزْ مَعَ الْأَرْنَبِ عَلَى خَطِّ الْأَعْدَاد"
    const val INSTR_BALANCE_COMPARE = "قَارِنْ بَيْنَ الْعَدَدَيْنِ عَلَى الْمِيزَان"
    const val INSTR_BALANCE_SIGN = "وَازِنِ الْمِيزَانَ بِالْإِشَارَةِ الصَّحِيحَةِ"
    const val INSTR_FRUIT_BALANCE = "وَازِنْ كَفَّتَيِ الْمِيزَانِ بِذَكَاء"
    const val INSTR_NUMBER_TRAIN = "أَكْمِلْ عَرَبَةَ قِطَارِ الْأَرْقَام"
    const val INSTR_TRAIN_MISSING_CAR = "أَكْمِلْ عَرَبَةَ الْقِطَارِ النَّاقِصَةَ"
    const val INSTR_BALLOONS = "فَرْقِعِ الْبَالُونَ صَاحِبَ النَّاتِجِ الصَّحِيح"
    const val INSTR_POP_CORRECT_BALLOON = "فَرْقِعِ الْبَالُونَ الصَّحِيحَ"
    const val INSTR_CLOCK = "حَرِّكْ عَقْرَبَ السَّاعَةِ لِلْوَقْتِ الصَّحِيح"
    const val INSTR_SHAPES = "طَابِقِ الشَّكْلَ الْهَنْدَسِيَّ فِي مَكَانِهِ"
    const val INSTR_SECRET_BOX = "اِكْتَشِفِ الْعَدَدَ الْمَخْفِيَّ فِي الصُّنْدُوقِ السِّرِّي"
    const val INSTR_OPEN_TREASURE_CHEST = "افْتَحْ صُنْدُوقَ الْكَنْزِ السِّرِّيَّ"
    const val INSTR_PATTERN = "أَكْمِلِ النَّمَطَ بِالشَّكْلِ أَوِ الرَّقْمِ الصَّحِيح"
    const val INSTR_FIND_MISSING_PATTERN = "اكْتَشِفِ النَّمَطَ النَّاقِصَ"
    const val INSTR_MAZE = "اِخْتَرِ النَّاتِجَ الصَّحِيحَ لِتَعْبُرَ الْمَتَاهَة"
    const val INSTR_HINT = "شَاهِدِ التَّلْمِيحَ الْبَصَرِيَّ لِمُسَاعَدَتِكَ"

    // الأرقام من 0 إلى 20
    val NUMBERS_0_TO_20: List<String> = listOf(
        "صِفْر",
        "وَاحِد",
        "اِثْنَان",
        "ثَلَاثَة",
        "أَرْبَعَة",
        "خَمْسَة",
        "سِتَّة",
        "سَبْعَة",
        "ثَمَانِيَة",
        "تِسْعَة",
        "عَشَرَة",
        "أَحَدَ عَشَر",
        "اِثْنَا عَشَر",
        "ثَلَاثَةَ عَشَر",
        "أَرْبَعَةَ عَشَر",
        "خَمْسَةَ عَشَر",
        "سِتَّةَ عَشَر",
        "سَبْعَةَ عَشَر",
        "ثَمَانِيَةَ عَشَر",
        "تِسْعَةَ عَشَر",
        "عِشْرُون"
    )

    // العشرات من 30 إلى 100
    val TENS_30_TO_100: Map<Int, String> = linkedMapOf(
        30 to "ثَلَاثُون",
        40 to "أَرْبَعُون",
        50 to "خَمْسُون",
        60 to "سِتُّون",
        70 to "سَبْعُون",
        80 to "ثَمَانُون",
        90 to "تِسْعُون",
        100 to "مِئَة"
    )

    /**
     * القائمة الكاملة والمقتصدة لنصوص واحة الرياضيات الصوتية المشكّلة (الجزيرة 1 وما يليها).
     */
    val ALL_MATH_SPOKEN_TEXTS: List<String> = buildList {
        // 1. التشجيع المشترك مع واحة القراءة
        add(PRAISE_EXCELLENT)
        add(PRAISE_WELL_DONE)
        add(PRAISE_WONDERFUL)
        add(TRY_AGAIN_HERO)
        add(TRY_AGAIN_CLOSE)
        // 2. الأرقام 0..20
        addAll(NUMBERS_0_TO_20)
        // 3. العشرات 30..100
        addAll(TENS_30_TO_100.values)
        // 4. عبارات الجزيرة 1 و2 القصيرة القابلة لإعادة الاستخدام
        add(INSTR_WRITE_DIGIT)
        add(INSTR_COMPLETE_TO_10)
        add(INSTR_COMPLETE_TO_20)
        add(INSTR_COMPLETE_TO_100)
        add(QUESTION_HOW_MANY_APPLES_ALL)
        add(QUESTION_HOW_MANY_APPLES_LEFT)
        add(INSTR_JUMP_NUMBER_LINE)
        add(INSTR_BALANCE_SIGN)
        add(INSTR_TRAIN_MISSING_CAR)
        add(INSTR_POP_CORRECT_BALLOON)
        add(INSTR_OPEN_TREASURE_CHEST)
        add(INSTR_FIND_MISSING_PATTERN)
        // 5. الترحيب والمستويات والعمليات والأشكال والمراحل القادمة
        add(GREETING_MATH_OASIS)
        add(LEVEL_EASY)
        add(LEVEL_MEDIUM)
        add(LEVEL_ADVANCED)
        add(OP_GREATER_THAN)
        add(OP_LESS_THAN)
        add(OP_EQUALS)
        add(OP_PLUS)
        add(OP_MINUS)
        add(SHAPE_CIRCLE)
        add(SHAPE_SQUARE)
        add(SHAPE_TRIANGLE)
        add(SHAPE_RECTANGLE)
        add(SHAPE_STAR)
        add(SHAPE_HEXAGON)
        add(INSTR_BASKET_ADD)
        add(INSTR_BASKET_SUB)
        add(INSTR_NUMBER_LINE)
        add(INSTR_BALANCE_COMPARE)
        add(INSTR_FRUIT_BALANCE)
        add(INSTR_NUMBER_TRAIN)
        add(INSTR_BALLOONS)
        add(INSTR_CLOCK)
        add(INSTR_SHAPES)
        add(INSTR_SECRET_BOX)
        add(INSTR_PATTERN)
        add(INSTR_MAZE)
        add(INSTR_HINT)
    }.distinct()

    /**
     * تفكيك أي عدد من 0 إلى 100 إلى مقاطع مسجّلة داخل الكتالوج المقتصد دون توليد نصوص خارجية.
     */
    fun spokenPartsForNumber(number: Int): List<String> {
        val clamped = number.coerceIn(0, 100)
        if (clamped in 0..20) return listOf(NUMBERS_0_TO_20[clamped])
        TENS_30_TO_100[clamped]?.let { return listOf(it) }
        val ones = clamped % 10
        val tens = (clamped / 10) * 10
        val tensWord = if (tens == 20) NUMBERS_0_TO_20[20] else TENS_30_TO_100[tens].orEmpty()
        return listOfNotNull(
            NUMBERS_0_TO_20.getOrNull(ones),
            tensWord.takeIf { it.isNotBlank() }
        )
    }

    fun spokenForSingleDigit(digit: Int): String =
        NUMBERS_0_TO_20[digit.coerceIn(0, 9)]
}
