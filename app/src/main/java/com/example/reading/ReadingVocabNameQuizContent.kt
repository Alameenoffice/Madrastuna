package com.example.reading

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────
// ركن "اختبار الأسماء" — يغطي جميع العناصر الـ 20 بنطق صوت آنسة الصف الأوفلاين
// ─────────────────────────────────────────────────────────────────────────────

private enum class VocabNameQuizFilter(
    val titleAr: String,
    val accent: Color,
    val shadow: Color
) {
    ALL("الكل", ReadingColors.SkyBlue, ReadingColors.SkyBlueShadow),
    PRODUCE("فواكه وخضار", ReadingColors.MeadowGreen, ReadingColors.MeadowShadow),
    ANIMALS_BIRDS("حيوانات وطيور", ReadingColors.CoralOrange, ReadingColors.CoralShadow),
    TRANSPORT("مواصلات", ReadingColors.BerryPurple, ReadingColors.BerryShadow)
}

@Composable
internal fun VocabNameQuizGameContent(
    isAudioPlaying: Boolean,
    engine: ReadingAudioAndProgressEngine,
    vocabSoundPlayer: RealVocabularySoundPlayer,
    onQuestionWon: (item: VocabLibraryItem, encouragementPhrase: String) -> Unit,
    onMilestoneReached: (completedTotal: Int) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(VocabNameQuizFilter.ALL) }
    var roundIdx by remember { mutableIntStateOf(0) }
    var deckSeed by remember { mutableIntStateOf(0) }
    var streakCount by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var cycleCorrectCount by remember { mutableIntStateOf(0) }
    var totalCorrectCount by remember { mutableIntStateOf(0) }
    var showMilestoneCard by remember { mutableStateOf(false) }

    val filteredPool = remember(selectedFilter) {
        when (selectedFilter) {
            VocabNameQuizFilter.ALL -> oasisVocabLibraryItems
            VocabNameQuizFilter.PRODUCE -> oasisVocabLibraryItems.filter { it.category == VocabCategory.PRODUCE }
            VocabNameQuizFilter.ANIMALS_BIRDS -> oasisVocabLibraryItems.filter {
                it.category == VocabCategory.ANIMALS || it.category == VocabCategory.BIRDS
            }
            VocabNameQuizFilter.TRANSPORT -> oasisVocabLibraryItems.filter { it.category == VocabCategory.TRANSPORT }
        }
    }

    val shuffledDeck = remember(selectedFilter, deckSeed) {
        filteredPool.shuffled()
    }

    val targetItem = remember(selectedFilter, deckSeed, roundIdx) {
        shuffledDeck[roundIdx % shuffledDeck.size]
    }

    val options = remember(selectedFilter, deckSeed, roundIdx) {
        val distractors = filteredPool
            .filter { it.id != targetItem.id }
            .shuffled()
            .take(3)
        (distractors + targetItem).shuffled()
    }

    var wrongPickedId by remember(selectedFilter, deckSeed, roundIdx) { mutableStateOf<String?>(null) }
    var solved by remember(selectedFilter, deckSeed, roundIdx) { mutableStateOf(false) }
    val wrongCardShake = remember(selectedFilter, deckSeed, roundIdx) { Animatable(0f) }
    val streakScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(streakCount) {
        if (streakCount > 0) {
            streakScale.snapTo(1.24f)
            streakScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    // تشغيل سؤال آنسة الصف تلقائياً (أوفلاين من assets/reading_audio) عند بدء كل سؤال
    LaunchedEffect(selectedFilter, deckSeed, roundIdx, showMilestoneCard) {
        if (!showMilestoneCard) {
            delay(260L)
            vocabSoundPlayer.speakOfflinePriority(targetItem.questionPrompt)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // شريط التصنيف السريع (الكل، فواكه وخضار، حيوانات وطيور، مواصلات)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VocabNameQuizFilter.entries.forEach { filter ->
                val isSelected = selectedFilter == filter
                PlayfulBouncyButton(
                    onClick = {
                        if (selectedFilter != filter) {
                            vocabSoundPlayer.stopCurrentPlayback()
                            engine.playTapPop()
                            selectedFilter = filter
                            showMilestoneCard = false
                            roundIdx = 0
                            deckSeed++
                        }
                    },
                    backgroundColor = if (isSelected) filter.accent else Color.White,
                    shadowColor = if (isSelected) filter.shadow else Color(0xFFCBD5E1),
                    cornerRadius = 18.dp,
                    lipDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    testTagValue = "vocab_name_quiz_filter_${filter.name.lowercase()}"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(
                                1.2.dp,
                                if (isSelected) Color.White else filter.accent.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when (filter) {
                                    VocabNameQuizFilter.ALL -> PlayfulStarIcon(
                                        filled = true,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    VocabNameQuizFilter.PRODUCE -> VocabVectorArtCanvas(
                                        itemId = "apple",
                                        isSilhouette = false,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    VocabNameQuizFilter.ANIMALS_BIRDS -> VocabVectorArtCanvas(
                                        itemId = "lion",
                                        isSilhouette = false,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    VocabNameQuizFilter.TRANSPORT -> VocabVectorArtCanvas(
                                        itemId = "train",
                                        isSilhouette = false,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = filter.titleAr,
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = if (isSelected) Color.White else ReadingColors.InkDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // شريط الحماس: عدّاد السلسلة المتتالية + تقدّم النجوم الخمس نحو شاشة الاحتفال
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(2.dp, ReadingColors.MeadowGreen.copy(alpha = 0.4f)),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // شارة السلسلة المتتالية المتوهجة (بدون أي إيموجي)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (streakCount > 0) Color(0xFFFFF7ED) else Color(0xFFF1F5F9),
                    border = BorderStroke(
                        1.5.dp,
                        if (streakCount > 0) ReadingColors.CoralOrange else Color(0xFFCBD5E1)
                    ),
                    modifier = Modifier.graphicsLayer {
                        scaleX = streakScale.value
                        scaleY = streakScale.value
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayfulStreakFlameIcon(
                            isLit = streakCount > 0,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "سلسلة: $streakCount",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.5.sp,
                            color = if (streakCount > 0) ReadingColors.CoralShadow else ReadingColors.InkSoft,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // شريط النجوم الخمس (الاحتفال كل 5 أسئلة صحيحة)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "التحدّي: ${cycleCorrectCount.coerceAtMost(5)} / 5",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = ReadingColors.MeadowShadow,
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(5) { idx ->
                            PlayfulStarIcon(
                                filled = idx < cycleCorrectCount,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = showMilestoneCard,
            label = "vocab_name_quiz_milestone_transition"
        ) { isMilestone ->
            if (isMilestone) {
                VocabNameQuizMilestoneCelebrationCard(
                    totalCorrectCount = totalCorrectCount,
                    streakCount = streakCount,
                    bestStreak = bestStreak,
                    isAudioPlaying = isAudioPlaying,
                    onContinueChallenge = {
                        vocabSoundPlayer.stopCurrentPlayback()
                        engine.playTapPop()
                        cycleCorrectCount = 0
                        showMilestoneCard = false
                        if ((roundIdx + 1) % shuffledDeck.size == 0) {
                            roundIdx = 0
                            deckSeed++
                        } else {
                            roundIdx++
                        }
                    }
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // بطاقة الاستماع للسؤال — لا تكشف الإجابة أبداً، وتعرض زر "أعِد سماع السؤال" فقط
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = Color.White,
                        border = BorderStroke(2.5.dp, ReadingColors.MeadowGreen.copy(alpha = 0.5f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ReadingMascotCanvas(
                                    modifier = Modifier.size(54.dp),
                                    isSpeaking = isAudioPlaying,
                                    isCelebrating = solved
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "اختبار الأسماء والمفردات",
                                        fontFamily = ReadingTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = ReadingColors.InkDark
                                    )
                                    Text(
                                        text = "استمع لسؤال آنسة الصف واختر الصورة الصحيحة",
                                        fontFamily = ReadingTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = ReadingColors.InkSoft
                                    )
                                }
                            }

                            PlayfulBouncyButton(
                                onClick = {
                                    vocabSoundPlayer.speakOfflinePriority(targetItem.questionPrompt)
                                },
                                backgroundColor = ReadingColors.MeadowGreen,
                                shadowColor = ReadingColors.MeadowShadow,
                                cornerRadius = 24.dp,
                                lipDepth = 5.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 54.dp),
                                testTagValue = "vocab_name_quiz_replay_btn"
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PlayfulSpeakerIcon(
                                        tint = Color.White,
                                        isSpeaking = isAudioPlaying,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "أعِد سماع السؤال",
                                        fontFamily = ReadingTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // شبكة 4 بطاقات فيكتور ملونة (2x2)
                    val rows = remember(options) { options.chunked(2) }
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { opt ->
                                val isRight = solved && opt.id == targetItem.id
                                val isWrong = wrongPickedId == opt.id
                                PlayfulBouncyButton(
                                    onClick = {
                                        if (solved) return@PlayfulBouncyButton
                                        if (opt.id == targetItem.id) {
                                            solved = true
                                            wrongPickedId = null
                                            streakCount++
                                            if (streakCount > bestStreak) bestStreak = streakCount
                                            totalCorrectCount++
                                            cycleCorrectCount++

                                            val encouragement = if (totalCorrectCount % 2 == 0) {
                                                "ممتاز يا بطل!"
                                            } else {
                                                "أحسنت يا بطل!"
                                            }
                                            onQuestionWon(targetItem, encouragement)

                                            val reachedMilestone = cycleCorrectCount >= 5
                                            scope.launch {
                                                delay(1800L)
                                                if (reachedMilestone) {
                                                    showMilestoneCard = true
                                                    onMilestoneReached(totalCorrectCount)
                                                    vocabSoundPlayer.speakOfflinePriority("ممتاز يا بطل!")
                                                } else {
                                                    if ((roundIdx + 1) % shuffledDeck.size == 0) {
                                                        roundIdx = 0
                                                        deckSeed++
                                                    } else {
                                                        roundIdx++
                                                    }
                                                }
                                            }
                                        } else {
                                            wrongPickedId = opt.id
                                            streakCount = 0
                                            engine.playGentleTryAgain()
                                            vocabSoundPlayer.speakOfflinePriority("حاول مرة أخرى يا بطل!")
                                            scope.launch {
                                                wrongCardShake.snapTo(0f)
                                                repeat(3) {
                                                    wrongCardShake.animateTo(12f, tween(46))
                                                    wrongCardShake.animateTo(-12f, tween(46))
                                                }
                                                wrongCardShake.animateTo(0f, tween(48))
                                            }
                                        }
                                    },
                                    backgroundColor = when {
                                        isRight -> Color(0xFFDCFCE7)
                                        isWrong -> Color(0xFFFEE2E2)
                                        else -> opt.cardColor
                                    },
                                    shadowColor = when {
                                        isRight -> ReadingColors.MeadowGreen
                                        isWrong -> Color(0xFFEF4444)
                                        else -> opt.category.accent.copy(alpha = 0.55f)
                                    },
                                    cornerRadius = 24.dp,
                                    lipDepth = 5.dp,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(152.dp)
                                        .graphicsLayer {
                                            if (isWrong) {
                                                translationX = wrongCardShake.value
                                            }
                                        },
                                    testTagValue = "vocab_name_quiz_opt_${opt.id}"
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        VocabVectorArtCanvas(
                                            itemId = opt.id,
                                            isSilhouette = false,
                                            modifier = Modifier.size(90.dp)
                                        )
                                        if (isRight) {
                                            Text(
                                                text = opt.arabicWord,
                                                fontFamily = ReadingTajawalFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 17.sp,
                                                color = ReadingColors.MeadowShadow,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun VocabNameQuizMilestoneCelebrationCard(
    totalCorrectCount: Int,
    streakCount: Int,
    bestStreak: Int,
    isAudioPlaying: Boolean,
    onContinueChallenge: () -> Unit
) {
    val pulseAnim = rememberInfiniteTransition(label = "milestone_trophy_pulse")
    val trophyScale by pulseAnim.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophy_scale"
    )

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color.White,
        border = BorderStroke(3.dp, ReadingColors.SunYellow),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color.White, Color(0xFFF0FDF4))
                    )
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlayfulGoldenTrophyCanvas(
                    modifier = Modifier
                        .size(86.dp)
                        .graphicsLayer {
                            scaleX = trophyScale
                            scaleY = trophyScale
                        }
                )
                ReadingMascotCanvas(
                    modifier = Modifier.size(92.dp),
                    isSpeaking = isAudioPlaying,
                    isCelebrating = true
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) {
                    PlayfulStarIcon(filled = true, modifier = Modifier.size(28.dp))
                }
            }

            Text(
                text = "ممتاز يا بطل!",
                fontFamily = ReadingTajawalFont,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = ReadingColors.CoralShadow,
                textAlign = TextAlign.Center
            )

            Text(
                text = "أكملت 5 أسئلة صحيحة بنجاح وتستحق كأس الأبطال",
                fontFamily = ReadingTajawalFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = ReadingColors.InkDark,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFDCFCE7),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$totalCorrectCount",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = ReadingColors.MeadowShadow
                        )
                        Text(
                            text = "إجابة صحيحة",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = ReadingColors.InkSoft
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFFFF7ED),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${maxOf(streakCount, bestStreak)}",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = ReadingColors.CoralShadow
                        )
                        Text(
                            text = "أطول سلسلة",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = ReadingColors.InkSoft
                        )
                    }
                }
            }

            PlayfulBouncyButton(
                onClick = onContinueChallenge,
                backgroundColor = ReadingColors.MeadowGreen,
                shadowColor = ReadingColors.MeadowShadow,
                cornerRadius = 24.dp,
                lipDepth = 5.dp,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp),
                testTagValue = "vocab_name_quiz_continue_btn"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayfulStarIcon(filled = true, modifier = Modifier.size(22.dp))
                    Text(
                        text = "متابعة التحدّي",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayfulStreakFlameIcon(
    isLit: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outerPath = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            cubicTo(w * 0.78f, h * 0.30f, w * 0.90f, h * 0.56f, w * 0.80f, h * 0.78f)
            cubicTo(w * 0.72f, h * 0.94f, w * 0.28f, h * 0.94f, w * 0.20f, h * 0.78f)
            cubicTo(w * 0.10f, h * 0.58f, w * 0.22f, h * 0.32f, w * 0.50f, h * 0.06f)
            close()
        }
        drawPath(
            path = outerPath,
            brush = Brush.verticalGradient(
                colors = if (isLit) {
                    listOf(Color(0xFFFB923C), Color(0xFFEA580C))
                } else {
                    listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8))
                }
            )
        )
        val innerPath = Path().apply {
            moveTo(w * 0.50f, h * 0.34f)
            cubicTo(w * 0.66f, h * 0.52f, w * 0.70f, h * 0.68f, w * 0.64f, h * 0.80f)
            cubicTo(w * 0.58f, h * 0.88f, w * 0.42f, h * 0.88f, w * 0.36f, h * 0.80f)
            cubicTo(w * 0.30f, h * 0.68f, w * 0.34f, h * 0.52f, w * 0.50f, h * 0.34f)
            close()
        }
        drawPath(
            path = innerPath,
            color = if (isLit) Color(0xFFFDE047) else Color(0xFFE2E8F0)
        )
    }
}

@Composable
private fun PlayfulGoldenTrophyCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // هالة دافئة خلف الكأس
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFDE047).copy(alpha = 0.45f),
                    Color.Transparent
                )
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.50f, h * 0.46f)
        )

        // مقابض الكأس الجانبية
        val handleStroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val leftHandle = Path().apply {
            moveTo(w * 0.28f, h * 0.26f)
            cubicTo(w * 0.08f, h * 0.26f, w * 0.08f, h * 0.52f, w * 0.30f, h * 0.50f)
        }
        val rightHandle = Path().apply {
            moveTo(w * 0.72f, h * 0.26f)
            cubicTo(w * 0.92f, h * 0.26f, w * 0.92f, h * 0.52f, w * 0.70f, h * 0.50f)
        }
        drawPath(leftHandle, color = Color(0xFFD97706), style = handleStroke)
        drawPath(rightHandle, color = Color(0xFFD97706), style = handleStroke)

        // جسم الكأس الذهبي
        val cupPath = Path().apply {
            moveTo(w * 0.26f, h * 0.16f)
            lineTo(w * 0.74f, h * 0.16f)
            cubicTo(w * 0.74f, h * 0.52f, w * 0.62f, h * 0.64f, w * 0.50f, h * 0.64f)
            cubicTo(w * 0.38f, h * 0.64f, w * 0.26f, h * 0.52f, w * 0.26f, h * 0.16f)
            close()
        }
        drawPath(
            path = cupPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFD97706)),
                start = Offset(w * 0.25f, h * 0.16f),
                end = Offset(w * 0.75f, h * 0.64f)
            )
        )
        drawPath(
            path = cupPath,
            color = Color(0xFFB45309),
            style = Stroke(width = w * 0.032f, join = StrokeJoin.Round)
        )

        // الساق والقاعدة
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(w * 0.43f, h * 0.62f),
            size = Size(w * 0.14f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFF92400E),
            topLeft = Offset(w * 0.28f, h * 0.76f),
            size = Size(w * 0.44f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // لمعة بيضاء على جسم الكأس
        drawLine(
            color = Color.White.copy(alpha = 0.75f),
            start = Offset(w * 0.36f, h * 0.24f),
            end = Offset(w * 0.39f, h * 0.44f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
    }
}
