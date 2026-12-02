package com.example.quranoasis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ArabicFontLoader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private data class SurahCompletionSummary(
    val earnedStars: Int,
    val newlyAddedStars: Int,
    val mistakes: Int
)

private fun shuffleAyatDistinct(source: List<QuranAyah>, seed: Long): List<QuranAyah> {
    if (source.size <= 1) return source
    val rng = Random(seed)
    var candidate = source.shuffled(rng)
    var tries = 0
    while (candidate.map { it.text } == source.map { it.text } && tries < 8) {
        candidate = source.shuffled(rng)
        tries++
    }
    if (candidate.map { it.text } == source.map { it.text }) {
        candidate = source.drop(1) + source.first()
    }
    return candidate
}

/**
 * وضع «اختبر حفظك» التفاعلي لترتيب آيات السورة:
 * - يقسّم السور التي تزيد على 6 آيات تلقائياً إلى جولتين مريحتين (4–6 آيات) حتى لا تزدحم الشاشة.
 * - منطقة علوية لتجميع الآيات المرتّبة مع مؤشر تقدّم وتفاعل حيّ لشخصية هُدهُد الـ 3D.
 * - منطقة سفلية ببطاقات آيات مبعثرة 3D قابلة للنقر مع ارتداد Spring اهتزازي عند الخطأ ووميض ذهبي عند الصواب.
 * - احتفال 3D فخم بقصاصات ذهبية وحفظ حقيقي وفوري للنجوم في QuranOasisProgressStore.
 */
@Composable
fun SurahMemorizationGameSection(
    surah: QuranSurah,
    schoolCode: String,
    studentId: String,
    studentName: String,
    studentGrade: String,
    isStudentParticipant: Boolean,
    palette: QuranOasisPalette,
    onReturnToSurahsList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tajawal = ArabicFontLoader.cachedFontFamily

    // تقسيم تلقائي إلى جولتين للسور التي تزيد على 6 آيات
    val rounds = remember(surah.surahNumber) {
        if (surah.ayat.size > 6) {
            val splitIndex = (surah.ayat.size + 1) / 2
            listOf(
                surah.ayat.subList(0, splitIndex),
                surah.ayat.subList(splitIndex, surah.ayat.size)
            )
        } else {
            listOf(surah.ayat)
        }
    }

    var gameResetCounter by remember(surah.surahNumber) { mutableIntStateOf(0) }
    var currentRoundIndex by remember(surah.surahNumber, gameResetCounter) { mutableIntStateOf(0) }
    val currentRoundAyat = rounds[currentRoundIndex.coerceIn(0, rounds.lastIndex)]

    var placedAyat by remember(surah.surahNumber, gameResetCounter, currentRoundIndex) {
        mutableStateOf<List<QuranAyah>>(emptyList())
    }
    var remainingChoices by remember(surah.surahNumber, gameResetCounter, currentRoundIndex) {
        mutableStateOf(
            shuffleAyatDistinct(
                source = currentRoundAyat,
                seed = System.nanoTime() + surah.surahNumber * 31L + currentRoundIndex * 97L + gameResetCounter * 17L
            )
        )
    }

    var mistakeCount by remember(surah.surahNumber, gameResetCounter) { mutableIntStateOf(0) }
    var hudhudMood by remember(surah.surahNumber, gameResetCounter) { mutableStateOf(HudhudMood.IDLE) }
    var feedbackBanner by remember(surah.surahNumber, gameResetCounter) {
        mutableStateOf("انقر على الآيات بالترتيب الصحيح لإتمام سورة ${surah.name}")
    }
    var isTransitioningRound by remember(surah.surahNumber, gameResetCounter) { mutableStateOf(false) }

    var wrongShakeAyahNumber by remember { mutableIntStateOf(-1) }
    var wrongShakePulseId by remember { mutableIntStateOf(0) }

    var completionSummary by remember(surah.surahNumber, gameResetCounter) {
        mutableStateOf<SurahCompletionSummary?>(null)
    }

    val goldenFlashAlpha = remember { Animatable(0f) }
    val placedListState = rememberLazyListState()

    val totalCompletedCount = remember(currentRoundIndex, placedAyat.size, rounds) {
        var count = 0
        for (i in 0 until currentRoundIndex) {
            count += rounds[i].size
        }
        count + placedAyat.size
    }
    val progressFraction by animateFloatAsState(
        targetValue = (totalCompletedCount.toFloat() / surah.ayatCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360),
        label = "surah_game_progress"
    )

    LaunchedEffect(placedAyat.size) {
        if (placedAyat.isNotEmpty()) {
            placedListState.animateScrollToItem(placedAyat.lastIndex)
        }
    }

    fun handleChoiceTap(tapped: QuranAyah) {
        if (isTransitioningRound || completionSummary != null) return
        val nextIndex = placedAyat.size
        val expected = currentRoundAyat.getOrNull(nextIndex) ?: return

        // يقبل التطابق برقم الآية أو بتطابق النص الحرفي (لحماية الآيات المكرّرة مثل سورة الكافرون ٣ و ٥)
        if (tapped.number == expected.number || tapped.text == expected.text) {
            val nextPlaced = placedAyat + expected
            val nextRemaining = remainingChoices.filterNot { it.number == tapped.number }
            placedAyat = nextPlaced
            remainingChoices = nextRemaining
            hudhudMood = HudhudMood.HAPPY
            feedbackBanner = "أحسنت يا بطل! تلاوة وترتيب رائع"

            scope.launch {
                goldenFlashAlpha.snapTo(0.85f)
                goldenFlashAlpha.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
            }

            if (nextRemaining.isEmpty()) {
                if (currentRoundIndex + 1 < rounds.size) {
                    isTransitioningRound = true
                    feedbackBanner = "رائع! أتممت الجولة الأولى، هيا نكمل الجولة الثانية!"
                    scope.launch {
                        delay(750L)
                        currentRoundIndex += 1
                        isTransitioningRound = false
                        hudhudMood = HudhudMood.IDLE
                        feedbackBanner = "أكمل ترتيب بقية آيات سورة ${surah.name}"
                    }
                } else {
                    val earnedStars = when {
                        mistakeCount == 0 -> 3
                        mistakeCount <= 2 -> 2
                        else -> 1
                    }
                    val newlyAdded = QuranOasisProgressStore.recordSurahMastery(
                        context = context,
                        schoolCode = schoolCode,
                        studentId = studentId,
                        studentName = studentName,
                        studentGrade = studentGrade,
                        surahNumber = surah.surahNumber,
                        earnedStars = earnedStars,
                        isStudentParticipant = isStudentParticipant
                    )
                    completionSummary = SurahCompletionSummary(
                        earnedStars = earnedStars,
                        newlyAddedStars = newlyAdded,
                        mistakes = mistakeCount
                    )
                }
            }
        } else {
            mistakeCount += 1
            wrongShakeAyahNumber = tapped.number
            wrongShakePulseId += 1
            hudhudMood = HudhudMood.ENCOURAGING
            feedbackBanner = "أحسنت المحاولة، تذكّر الآية التالية يا بطل"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 16.dp)
            .testTag("surah_memorization_game_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // بطاقة التفاعل الحيّ مع شخصية هُدهُد ومؤشر التقدّم والجولة
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = palette.cardSurfaceElevated,
            border = BorderStroke(
                width = 1.3.dp,
                color = when (hudhudMood) {
                    HudhudMood.HAPPY -> Color(0xFFF5B731)
                    HudhudMood.ENCOURAGING -> Color(0xFF0D9488)
                    else -> palette.cardBorder
                }
            ),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HudhudMascot3D(
                        mood = hudhudMood,
                        isDarkMode = palette.isDark,
                        size = 64.dp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (rounds.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.royalEmerald
                                ) {
                                    Text(
                                        text = "الجولة ${QuranSurahsCatalog.toArabicIndicDigits(currentRoundIndex + 1)} من ${QuranSurahsCatalog.toArabicIndicDigits(rounds.size)}",
                                        fontFamily = tajawal,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFFFDF6),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.subtleSurfacePill
                            ) {
                                Text(
                                    text = "${QuranSurahsCatalog.toArabicIndicDigits(totalCompletedCount)} / ${QuranSurahsCatalog.toArabicIndicDigits(surah.ayatCount)} آية",
                                    fontFamily = tajawal,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.royalEmerald,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = feedbackBanner,
                            fontFamily = tajawal,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                    }
                }

                // شريط التقدّم في الاختبار
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (palette.isDark) Color(0xFF0A211C) else Color(0xFFE7F2EC))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF065F46), Color(0xFF10B981), Color(0xFFF5B731))
                                )
                            )
                    )
                }
            }
        }

        // المنطقة العلوية: تجميع الآيات المرتّبة مع وميض ذهبي عند كل إجابة صحيحة
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.42f)
                .clip(RoundedCornerShape(22.dp))
                .background(if (palette.isDark) Color(0xFF0C241E) else Color(0xFFFFFDF5))
                .border(
                    width = 1.6.dp,
                    color = Color(0xFFF5B731).copy(alpha = 0.55f + goldenFlashAlpha.value * 0.45f),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            // وميض ذهبي ناعم لحظة اختيار آية صحيحة
            if (goldenFlashAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFFF5B731).copy(alpha = goldenFlashAlpha.value * 0.22f))
                )
            }

            if (placedAyat.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (currentRoundIndex == 0) {
                            "الآيات التي ترتّبها ستظهر هنا بالترتيب الصحيح"
                        } else {
                            "ابدأ باختيار الآية رقم ${QuranSurahsCatalog.toArabicIndicDigits(currentRoundAyat.first().number)} لإكمال السورة"
                        },
                        fontFamily = tajawal,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = placedListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = placedAyat, key = { it.number }) { ayah ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (palette.isDark) Color(0xFF133A30) else Color(0xFFECFDF5)
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFF10B981).copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuranAyahEndMedallion3D(
                                ayahNumber = ayah.number,
                                isActive = true,
                                isDarkMode = palette.isDark,
                                size = 30.dp
                            )
                            Text(
                                text = ayah.text,
                                fontFamily = tajawal,
                                fontSize = 18.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // المنطقة السفلية: بطاقات الآيات المبعثرة 3D القابلة للنقر
        Text(
            text = "اختر الآية التالية:",
            fontFamily = tajawal,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.primaryText,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.58f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = remainingChoices, key = { it.number }) { ayah ->
                ShuffledAyahChoiceCard3D(
                    ayah = ayah,
                    palette = palette,
                    shakeTrigger = if (wrongShakeAyahNumber == ayah.number) wrongShakePulseId else 0,
                    onClick = { handleChoiceTap(ayah) }
                )
            }
        }
    }

    // نافذة الاحتفال 3D الفخمة عند إتمام السورة كاملةً بنجاح
    completionSummary?.let { summary ->
        SurahCelebrationDialog3D(
            surah = surah,
            summary = summary,
            palette = palette,
            onReplay = {
                completionSummary = null
                gameResetCounter += 1
            },
            onBackToSurahs = {
                completionSummary = null
                onReturnToSurahsList()
            }
        )
    }
}

@Composable
private fun ShuffledAyahChoiceCard3D(
    ayah: QuranAyah,
    palette: QuranOasisPalette,
    shakeTrigger: Int,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "choice_card_scale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "choice_card_offset"
    )

    val shakeX = remember { Animatable(0f) }
    var isErrorTint by remember { mutableStateOf(false) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            isErrorTint = true
            val offsets = listOf(-18f, 18f, -13f, 13f, -6f, 0f)
            offsets.forEach { target ->
                shakeX.animateTo(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessHigh)
                )
            }
            delay(220L)
            isErrorTint = false
        }
    }

    val shape = RoundedCornerShape(18.dp)
    val lipColor = when {
        isErrorTint -> Color(0xFFB91C1C)
        palette.isDark -> Color(0xFF06201A)
        else -> Color(0xFFC5DDD0)
    }
    val surfaceBg = when {
        isErrorTint && palette.isDark -> Color(0xFF45191C)
        isErrorTint -> Color(0xFFFEF2F2)
        palette.isDark -> Color(0xFF12362D)
        else -> Color(0xFFFFFFFF)
    }
    val borderColor = when {
        isErrorTint -> Color(0xFFEF4444)
        palette.isDark -> Color(0xFF2B6153)
        else -> Color(0xFFD5E8DD)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeX.value.roundToInt(), 0) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("surah_game_choice_${ayah.number}")
    ) {
        // الحافة السفلية 3D
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(lipColor)
        )

        // السطح القابل للنقر
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .offset(y = pressOffsetY)
                .clip(shape)
                .background(surfaceBg)
                .border(width = 1.3.dp, color = borderColor, shape = shape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = ayah.text,
                fontFamily = tajawal,
                fontSize = 19.sp,
                lineHeight = 35.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SurahCelebrationDialog3D(
    surah: QuranSurah,
    summary: SurahCompletionSummary,
    palette: QuranOasisPalette,
    onReplay: () -> Unit,
    onBackToSurahs: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val praiseHeadline = when (summary.earnedStars) {
        3 -> "ما شاء الله! حفظ متقن بلا أخطاء!"
        2 -> "أحسنت يا بطل! حفظ جميل جداً"
        else -> "بارك الله فيك! بداية رائعة وموفّقة"
    }

    Dialog(
        onDismissRequest = onBackToSurahs,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f)),
            contentAlignment = Alignment.Center
        ) {
            // قصاصات نجوم ذهبية وزمردية ناعمة بـ withFrameNanos
            QuranCelebrationConfettiCanvas(modifier = Modifier.fillMaxSize())

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(240)) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                ),
                exit = fadeOut(tween(180))
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 420.dp)
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(30.dp),
                            ambientColor = Color(0xFFF5B731).copy(alpha = 0.35f)
                        )
                        .testTag("surah_celebration_dialog"),
                    shape = RoundedCornerShape(30.dp),
                    color = palette.cardSurfaceElevated,
                    border = BorderStroke(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFDE68A), Color(0xFFF5B731), Color(0xFF10B981))
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HudhudMascot3D(
                            mood = HudhudMood.HAPPY,
                            isDarkMode = palette.isDark,
                            size = 112.dp
                        )

                        QuranStarRatingRow3D(
                            stars = summary.earnedStars,
                            starSize = 36.dp,
                            isDarkMode = palette.isDark
                        )

                        Text(
                            text = praiseHeadline,
                            fontFamily = tajawal,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.primaryText,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "أتممت ترتيب سورة ${surah.name} كاملةً بنجاح!",
                            fontFamily = tajawal,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center
                        )

                        // شارة حفظ النجوم الحقيقية في أبطال الصف
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (palette.isDark) Color(0xFF143C32) else Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFF5B731).copy(alpha = 0.75f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuranGoldenStar3DIcon(size = 22.dp)
                                Text(
                                    text = if (summary.newlyAddedStars > 0) {
                                        "أُضيفت +${QuranSurahsCatalog.toArabicIndicDigits(summary.newlyAddedStars)} نجوم إلى رصيدك في أبطال الصف!"
                                    } else {
                                        "تم حفظ إتقانك (${QuranSurahsCatalog.toArabicIndicDigits(summary.earnedStars)} نجوم) في سجلّك بنجاح"
                                    },
                                    fontFamily = tajawal,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CelebrationAction3DButton(
                                label = "إعادة الاختبار",
                                primary = false,
                                palette = palette,
                                testTagName = "surah_celebration_replay_btn",
                                onClick = onReplay,
                                modifier = Modifier.weight(1f)
                            )
                            CelebrationAction3DButton(
                                label = "قائمة السور",
                                primary = true,
                                palette = palette,
                                testTagName = "surah_celebration_list_btn",
                                onClick = onBackToSurahs,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CelebrationAction3DButton(
    label: String,
    primary: Boolean,
    palette: QuranOasisPalette,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(50.dp)
            .testTag(testTagName)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(
                    if (primary) Color(0xFF043B2E)
                    else if (palette.isDark) Color(0xFF071F19) else Color(0xFFD2C4A0)
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .align(Alignment.TopCenter)
                .clip(shape)
                .background(
                    if (primary) {
                        Brush.horizontalGradient(listOf(Color(0xFF065F46), Color(0xFF0F766E)))
                    } else if (palette.isDark) {
                        Brush.horizontalGradient(listOf(Color(0xFF174036), Color(0xFF13362D)))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFFFFFDF6), Color(0xFFFEF3C7)))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (primary) Color(0xFFFDE68A).copy(alpha = 0.7f) else palette.cardBorder,
                    shape = shape
                )
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = tajawal,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (primary) Color(0xFFFFFDF6) else palette.primaryText
            )
        }
    }
}
