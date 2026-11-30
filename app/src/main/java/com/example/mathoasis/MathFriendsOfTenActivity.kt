package com.example.mathoasis

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.random.Random

private data class FriendsOfTenQuestion(
    val targetTotal: Int,
    val stepValue: Int,
    val totalSlots: Int,
    val givenSlots: Int,
    val options: List<Int>
) {
    val givenValue: Int get() = givenSlots * stepValue
    val missingSlots: Int get() = totalSlots - givenSlots
    val answerValue: Int get() = missingSlots * stepValue
}

private fun generateFriendsOfTenRound(
    level: MathDifficultyLevel,
    seed: Int
): List<FriendsOfTenQuestion> {
    val rng = Random(seed * 4999 + level.ordinal * 317 + 41)
    val (targetTotal, stepValue, totalSlots, candidateGivenSlots) = when (level) {
        MathDifficultyLevel.EASY -> Quad(10, 1, 10, (1..9).toList())
        MathDifficultyLevel.MEDIUM -> Quad(20, 1, 20, (11..19).toList())
        MathDifficultyLevel.ADVANCED -> Quad(100, 10, 10, (1..9).toList())
    }
    val chosenGiven = candidateGivenSlots.shuffled(rng).take(5)
    return chosenGiven.map { givenSlots ->
        val correctAnswer = (totalSlots - givenSlots) * stepValue
        val distractors = mutableSetOf<Int>()
        val offsets = listOf(-2, -1, 1, 2, 3, -3).shuffled(rng)
        for (off in offsets) {
            val cand = correctAnswer + off * stepValue
            if (cand in stepValue until targetTotal && cand != correctAnswer) {
                distractors.add(cand)
            }
            if (distractors.size == 2) break
        }
        while (distractors.size < 2) {
            val cand = (1 until totalSlots).random(rng) * stepValue
            if (cand != correctAnswer) distractors.add(cand)
        }
        FriendsOfTenQuestion(
            targetTotal = targetTotal,
            stepValue = stepValue,
            totalSlots = totalSlots,
            givenSlots = givenSlots,
            options = (distractors.toList() + correctAnswer).shuffled(rng)
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
internal fun MathFriendsOfTenActivity(
    activeLevel: MathDifficultyLevel,
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roundSeed by remember(activeLevel) { mutableIntStateOf(1) }
    val questions = remember(activeLevel, roundSeed) {
        generateFriendsOfTenRound(activeLevel, roundSeed)
    }
    var questionIndex by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var roundCompleted by remember(activeLevel, roundSeed) { mutableStateOf(false) }
    var roundEarnedStars by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }

    val currentQ = questions[questionIndex.coerceIn(0, questions.lastIndex)]

    // حالة الإطار والانطلاق القوسي للمكعبات الذهبية
    var settledGoldenCount by remember(questionIndex, activeLevel, roundSeed) { mutableIntStateOf(0) }
    var flyingSlotIndex by remember(questionIndex, activeLevel, roundSeed) { mutableIntStateOf(-1) }
    var flyingArcProgress by remember(questionIndex, activeLevel, roundSeed) { mutableFloatStateOf(0f) }
    var isAnimatingWin by remember(questionIndex, activeLevel, roundSeed) { mutableStateOf(false) }
    var questionSolved by remember(questionIndex, activeLevel, roundSeed) { mutableStateOf(false) }

    // Squash & Stretch ارتداد مرن لكل خانة مستقرة
    val slotSquashScales = remember(questionIndex, activeLevel, roundSeed) {
        mutableStateListOf<Float>().apply { repeat(20) { add(1f) } }
    }

    // حالة التلميح البصري المتسلسل (تومض الخانات الفارغة مع أرقام ١، ٢، ٣...)
    var hintRevealedCount by remember(questionIndex, activeLevel, roundSeed) { mutableIntStateOf(0) }
    var isHintRunning by remember(questionIndex, activeLevel, roundSeed) { mutableStateOf(false) }

    // اهتزاز أفقي لطيف لزر الإجابة الخاطئة فقط بدون وميض أحمر قاسٍ
    val shakeAnims = remember(questionIndex, activeLevel, roundSeed) {
        List(3) { Animatable(0f) }
    }
    val labeebJumpY = remember { Animatable(0f) }
    var labeebMessage by remember(questionIndex, activeLevel, roundSeed) {
        mutableStateOf(
            when (activeLevel) {
                MathDifficultyLevel.EASY -> "اختر العدد الذي يُكمل الإطار إلى ١٠"
                MathDifficultyLevel.MEDIUM -> "اختر العدد الذي يُكمل الإطارين إلى ٢٠"
                MathDifficultyLevel.ADVANCED -> "اختر العشرات التي تُكمل الأعمدة إلى ١٠٠"
            }
        )
    }

    val scope = rememberCoroutineScope()
    val tajawalBoldTypeface = rememberMathTajawalBoldTypeface()

    val instructionSpoken = when (activeLevel) {
        MathDifficultyLevel.EASY -> MathOasisSpokenCatalog.INSTR_COMPLETE_TO_10
        MathDifficultyLevel.MEDIUM -> MathOasisSpokenCatalog.INSTR_COMPLETE_TO_20
        MathDifficultyLevel.ADVANCED -> MathOasisSpokenCatalog.INSTR_COMPLETE_TO_100
    }

    LaunchedEffect(activeLevel, roundSeed) {
        engine.speak(instructionSpoken)
    }

    if (roundCompleted) {
        FriendsOfTenRoundCompleteCard(
            earnedStars = roundEarnedStars,
            activeLevel = activeLevel,
            onPlayAgain = {
                engine.stopAllOasisAudio()
                roundSeed += 1
            },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1) شريط تقدّم الجولة (5 أسئلة بنجوم متوهجة)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, Color(0xFFBAE6FD)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "السؤال ${(questionIndex + 1).toArabicIndicDigits()} من ٥",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MathWorldPalette.InkDark
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (s in 0 until 5) {
                        val filled = s < questionIndex || (s == questionIndex && questionSolved)
                        MathCurvedStarIcon(
                            filled = filled,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2) بطاقة «لَبيب» مع التشجيع والمعادلة الواضحة باتجاه قراءة سليم (LTR للمعادلة)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
            border = BorderStroke(2.dp, if (questionSolved) Color(0xFF34D399) else Color(0xFF99F6E4)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeebMascot(
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer { translationY = labeebJumpY.value },
                    enableBreathing = true
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = labeebMessage,
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (questionSolved) Color(0xFF047857) else MathWorldPalette.InkSoft
                    )

                    // المعادلة الرياضية باتجاه يسار-ليمين مضمون حتى لا تختلط الإشارات أبداً
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (questionSolved) Color(0xFFECFDF5) else Color(0xFFF0FDFA),
                            border = BorderStroke(
                                1.6.dp,
                                if (questionSolved) Color(0xFF10B981) else Color(0xFF2DD4BF)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = currentQ.givenValue.toArabicIndicDigits(),
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 23.sp,
                                    color = Color(0xFF0F766E)
                                )
                                Text(
                                    text = "+",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                    color = MathWorldPalette.InkSoft
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (questionSolved) MathWorldPalette.SunYellow else Color(0xFFFEF3C7),
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (questionSolved) Color(0xFFD97706) else Color(0xFFF59E0B)
                                    )
                                ) {
                                    Text(
                                        text = if (questionSolved) currentQ.answerValue.toArabicIndicDigits() else "؟",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        color = MathWorldPalette.InkDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "=",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                    color = MathWorldPalette.InkSoft
                                )
                                Text(
                                    text = currentQ.targetTotal.toArabicIndicDigits(),
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 23.sp,
                                    color = Color(0xFF0284C7)
                                )
                            }
                        }
                    }
                }

                // زر نطق السؤال أوفلاين
                MathPlayful3DButton(
                    onClick = { engine.speak(instructionSpoken) },
                    fillColor = Color(0xFF0EA5E9),
                    shadowColor = Color(0xFF0369A1),
                    cornerRadius = 14.dp,
                    lipDepth = 3.dp,
                    contentPadding = PaddingValues(10.dp),
                    testTagValue = "friends_ten_speak_btn"
                ) {
                    Math3DSpeakerWaveIcon(
                        active = true,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 3) إطار المكعبات / الأعمدة التفاعلي مع انطلاق قوسي ناعم وارتداد Squash & Stretch وتلميح العدّ البصري
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFFFFDF7),
            shadowElevation = 6.dp,
            border = BorderStroke(3.dp, Color(0xFF14B8A6)),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (activeLevel == MathDifficultyLevel.MEDIUM) 256.dp else 218.dp)
                .testTag("friends_ten_frame_board")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                val w = size.width
                val h = size.height

                when (activeLevel) {
                    MathDifficultyLevel.EASY -> {
                        drawTenFrameStage(
                            frameLeft = w * 0.04f,
                            frameTop = h * 0.08f,
                            frameW = w * 0.92f,
                            frameH = h * 0.78f,
                            slotOffset = 0,
                            givenSlots = currentQ.givenSlots,
                            settledGolden = settledGoldenCount,
                            flyingSlotIndex = flyingSlotIndex,
                            flyingProgress = flyingArcProgress,
                            slotScales = slotSquashScales,
                            hintRevealedCount = hintRevealedCount,
                            stepValue = 1,
                            launchOrigin = Offset(w * 0.50f, h * 1.12f),
                            digitTypeface = tajawalBoldTypeface
                        )
                    }
                    MathDifficultyLevel.MEDIUM -> {
                        val gapH = h * 0.06f
                        val eachFrameH = (h * 0.84f - gapH) * 0.50f
                        // الإطار الأول (1..10)
                        drawTenFrameStage(
                            frameLeft = w * 0.04f,
                            frameTop = h * 0.04f,
                            frameW = w * 0.92f,
                            frameH = eachFrameH,
                            slotOffset = 0,
                            givenSlots = currentQ.givenSlots,
                            settledGolden = settledGoldenCount,
                            flyingSlotIndex = flyingSlotIndex,
                            flyingProgress = flyingArcProgress,
                            slotScales = slotSquashScales,
                            hintRevealedCount = hintRevealedCount,
                            stepValue = 1,
                            launchOrigin = Offset(w * 0.50f, h * 1.10f),
                            digitTypeface = tajawalBoldTypeface
                        )
                        // الإطار الثاني (11..20)
                        drawTenFrameStage(
                            frameLeft = w * 0.04f,
                            frameTop = h * 0.04f + eachFrameH + gapH,
                            frameW = w * 0.92f,
                            frameH = eachFrameH,
                            slotOffset = 10,
                            givenSlots = currentQ.givenSlots,
                            settledGolden = settledGoldenCount,
                            flyingSlotIndex = flyingSlotIndex,
                            flyingProgress = flyingArcProgress,
                            slotScales = slotSquashScales,
                            hintRevealedCount = hintRevealedCount,
                            stepValue = 1,
                            launchOrigin = Offset(w * 0.50f, h * 1.10f),
                            digitTypeface = tajawalBoldTypeface
                        )
                    }
                    MathDifficultyLevel.ADVANCED -> {
                        drawBaseTenRodsStage(
                            boardW = w,
                            boardH = h,
                            givenRods = currentQ.givenSlots,
                            settledGolden = settledGoldenCount,
                            flyingSlotIndex = flyingSlotIndex,
                            flyingProgress = flyingArcProgress,
                            slotScales = slotSquashScales,
                            hintRevealedCount = hintRevealedCount,
                            launchOrigin = Offset(w * 0.50f, h * 1.12f),
                            digitTypeface = tajawalBoldTypeface
                        )
                    }
                }
            }
        }

        // 4) زر «تلميح بصري» اللطيف أسفل الإطار
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            MathPlayful3DButton(
                onClick = {
                    if (isAnimatingWin || questionSolved || isHintRunning) return@MathPlayful3DButton
                    isHintRunning = true
                    hintRevealedCount = 0
                    engine.speak(MathOasisSpokenCatalog.INSTR_HINT)
                    scope.launch {
                        for (k in 1..currentQ.missingSlots) {
                            hintRevealedCount = k
                            engine.playTapPop()
                            delay(240L)
                        }
                        isHintRunning = false
                    }
                },
                fillColor = Color(0xFFFEF3C7),
                shadowColor = Color(0xFFD97706),
                cornerRadius = 18.dp,
                lipDepth = 3.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                testTagValue = "friends_ten_hint_btn"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Math3DLightbulbHintIcon(
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "تلميح بصري (عدّ الخانات الفارغة)",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color(0xFF92400E)
                    )
                }
            }
        }

        // 5) أزرار الاختيارات الثلاثة الكبيرة ثلاثية الأبعاد (bottom rim = 4.dp) بنقر مريح
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val buttonPalettes = listOf(
                Pair(Color(0xFF0EA5E9), Color(0xFF0369A1)),
                Pair(Color(0xFF14B8A6), Color(0xFF0F766E)),
                Pair(Color(0xFF8B5CF6), Color(0xFF6D28D9))
            )
            currentQ.options.forEachIndexed { btnIdx, optValue ->
                val (fillC, shadowC) = buttonPalettes[btnIdx % buttonPalettes.size]
                val isCorrectChoice = optValue == currentQ.answerValue

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { translationX = shakeAnims[btnIdx].value }
                ) {
                    MathPlayful3DButton(
                        onClick = {
                            if (isAnimatingWin || questionSolved) return@MathPlayful3DButton
                            if (isCorrectChoice) {
                                isAnimatingWin = true
                                hintRevealedCount = 0
                                labeebMessage = "رائع يا بطل! شاهد المكعبات الذهبية تكمل العدد"
                                scope.launch {
                                    // إطلاق قوسي متتابع للمكعبات الذهبية نحو الخانات الفارغة
                                    val arcAnim = Animatable(0f)
                                    val totalMissing = currentQ.missingSlots
                                    val perPieceDuration = (280 - totalMissing * 10).coerceIn(155, 260)

                                    for (m in 0 until totalMissing) {
                                        val targetSlot = currentQ.givenSlots + m
                                        flyingSlotIndex = targetSlot
                                        arcAnim.snapTo(0f)
                                        arcAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                durationMillis = perPieceDuration,
                                                easing = FastOutSlowInEasing
                                            )
                                        ) {
                                            flyingArcProgress = value
                                        }
                                        flyingSlotIndex = -1
                                        settledGoldenCount = m + 1
                                        sfxPlayer.playSnap()

                                        // ارتداد مرن Squash & Stretch للمكعب لحظة دخوله الخانة
                                        launch {
                                            val bounce = Animatable(0.76f)
                                            slotSquashScales[targetSlot] = 0.76f
                                            bounce.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            ) {
                                                slotSquashScales[targetSlot] = value
                                            }
                                            slotSquashScales[targetSlot] = 1f
                                        }
                                    }

                                    // اكتمال المعادلة + احتفال لبيب + Confetti
                                    questionSolved = true
                                    isAnimatingWin = false
                                    labeebMessage = "ممتاز يا بطل! ${currentQ.givenValue.toArabicIndicDigits()} + ${currentQ.answerValue.toArabicIndicDigits()} = ${currentQ.targetTotal.toArabicIndicDigits()}"
                                    sfxPlayer.playWin()
                                    engine.playEncouragement(true)
                                    onCelebrateConfetti()

                                    launch {
                                        repeat(2) {
                                            labeebJumpY.animateTo(
                                                -18f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                                            )
                                            labeebJumpY.animateTo(
                                                0f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                    }

                                    delay(1500L)
                                    if (questionIndex + 1 < questions.size) {
                                        questionIndex += 1
                                    } else {
                                        roundEarnedStars = 3
                                        engine.recordGameStarWin(MathGameId.TEN_FRAME, earnedStars = 3)
                                        roundCompleted = true
                                    }
                                }
                            } else {
                                // خطأ: اهتزاز أفقي لطيف للزر فقط بدون وميض أحمر قاسٍ + تشجيع هادئ من لبيب
                                sfxPlayer.playTry()
                                engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                                labeebMessage = "حاول مرة أخرى يا بطل! اضغط تلميح بصري لتعدّ الخانات"
                                scope.launch {
                                    val shake = shakeAnims[btnIdx]
                                    shake.snapTo(0f)
                                    val steps = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
                                    for (target in steps) {
                                        shake.animateTo(target, tween(45))
                                    }
                                }
                            }
                        },
                        fillColor = if (questionSolved && isCorrectChoice) Color(0xFF10B981) else fillC,
                        shadowColor = if (questionSolved && isCorrectChoice) Color(0xFF047857) else shadowC,
                        cornerRadius = 20.dp,
                        lipDepth = 4.dp,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        testTagValue = "friends_ten_option_$btnIdx",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = optValue.toArabicIndicDigits(),
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

private fun DrawScope.drawTenFrameStage(
    frameLeft: Float,
    frameTop: Float,
    frameW: Float,
    frameH: Float,
    slotOffset: Int,
    givenSlots: Int,
    settledGolden: Int,
    flyingSlotIndex: Int,
    flyingProgress: Float,
    slotScales: List<Float>,
    hintRevealedCount: Int,
    stepValue: Int,
    launchOrigin: Offset,
    digitTypeface: android.graphics.Typeface
) {
    // خلفية إطار العشرة الخشبي-السماوي الناعم
    drawRoundRect(
        color = Color(0xFFE0F2FE),
        topLeft = Offset(frameLeft, frameTop),
        size = Size(frameW, frameH),
        cornerRadius = CornerRadius(20f, 20f)
    )
    drawRoundRect(
        color = Color(0xFF38BDF8),
        topLeft = Offset(frameLeft, frameTop),
        size = Size(frameW, frameH),
        cornerRadius = CornerRadius(20f, 20f),
        style = Stroke(width = 3.5f)
    )

    val pad = min(frameW, frameH) * 0.06f
    val innerW = frameW - pad * 2f
    val innerH = frameH - pad * 2f
    val cellW = innerW / 5f
    val cellH = innerH / 2f
    val cellGap = min(cellW, cellH) * 0.12f

    var flyingTargetCenter: Offset? = null
    var flyingBlockSize = 0f

    for (localIdx in 0 until 10) {
        val globalIdx = slotOffset + localIdx
        val row = localIdx / 5
        val col = localIdx % 5
        val cellLeft = frameLeft + pad + col * cellW + cellGap * 0.5f
        val cellTop = frameTop + pad + row * cellH + cellGap * 0.5f
        val bw = cellW - cellGap
        val bh = cellH - cellGap
        val cellCenter = Offset(cellLeft + bw * 0.5f, cellTop + bh * 0.5f)

        val isGiven = globalIdx < givenSlots
        val goldenOrder = globalIdx - givenSlots // 0-based among missing slots
        val isSettledGolden = !isGiven && goldenOrder in 0 until settledGolden
        val isHintActive = !isGiven && !isSettledGolden && goldenOrder in 0 until hintRevealedCount

        // رسم الخانة الفارغة أو المتوهجة بالتلميح
        drawRoundRect(
            color = if (isHintActive) Color(0xFFFEF9C3) else Color.White,
            topLeft = Offset(cellLeft, cellTop),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = if (isHintActive) Color(0xFFF59E0B) else Color(0xFFBAE6FD),
            topLeft = Offset(cellLeft, cellTop),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = if (isHintActive) 3.2f else 2f)
        )

        val blockSide = min(bw, bh) * 0.80f
        if (isGiven) {
            drawTactileMathBlock(
                center = cellCenter,
                width = blockSide,
                height = blockSide,
                topColor = Color(0xFF2DD4BF),
                bottomColor = Color(0xFF0D9488),
                rimColor = Color(0xFF0F766E)
            )
        } else if (isSettledGolden) {
            val squash = slotScales.getOrElse(globalIdx) { 1f }
            val scaleX = 1f + (1f - squash) * 0.65f
            val scaleY = squash
            drawTactileMathBlock(
                center = cellCenter,
                width = blockSide * scaleX,
                height = blockSide * scaleY,
                topColor = Color(0xFFFDE047),
                bottomColor = Color(0xFFF59E0B),
                rimColor = Color(0xFFB45309)
            )
        } else if (isHintActive) {
            val hintNum = ((goldenOrder + 1) * stepValue).toArabicIndicDigits()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = digitTypeface
                textSize = min(bw, bh) * 0.56f
                textAlign = Paint.Align.CENTER
                color = android.graphics.Color.rgb(180, 83, 9)
                isFakeBoldText = true
            }
            val fm = paint.fontMetrics
            val baseline = cellCenter.y - (fm.ascent + fm.descent) * 0.50f
            drawContext.canvas.nativeCanvas.drawText(hintNum, cellCenter.x, baseline, paint)
        }

        if (globalIdx == flyingSlotIndex) {
            flyingTargetCenter = cellCenter
            flyingBlockSize = blockSide
        }
    }

    // المكعب الذهبي المنطلق بمسار قوسي ناعم (Quadratic Bezier Arc) نحو خانته المستهدفة
    val targetPt = flyingTargetCenter
    if (targetPt != null && flyingProgress in 0f..1f) {
        val t = flyingProgress
        val inv = 1f - t
        val controlPt = Offset(
            x = (launchOrigin.x + targetPt.x) * 0.5f,
            y = min(launchOrigin.y, targetPt.y) - frameH * 0.42f
        )
        val curX = inv * inv * launchOrigin.x + 2f * inv * t * controlPt.x + t * t * targetPt.x
        val curY = inv * inv * launchOrigin.y + 2f * inv * t * controlPt.y + t * t * targetPt.y
        val arcScale = 1.15f - 0.15f * t
        drawTactileMathBlock(
            center = Offset(curX, curY),
            width = flyingBlockSize * arcScale,
            height = flyingBlockSize * arcScale,
            topColor = Color(0xFFFEF08A),
            bottomColor = Color(0xFFF59E0B),
            rimColor = Color(0xFFB45309)
        )
    }
}

/**
 * مستوى متقدّم: 10 أعمدة عشرات واضحة لإكمال العدد ١٠٠ بالعشرات الكاملة (مثلاً ٦٠ + ؟ = ١٠٠).
 */
private fun DrawScope.drawBaseTenRodsStage(
    boardW: Float,
    boardH: Float,
    givenRods: Int,
    settledGolden: Int,
    flyingSlotIndex: Int,
    flyingProgress: Float,
    slotScales: List<Float>,
    hintRevealedCount: Int,
    launchOrigin: Offset,
    digitTypeface: android.graphics.Typeface
) {
    val frameLeft = boardW * 0.03f
    val frameTop = boardH * 0.06f
    val frameW = boardW * 0.94f
    val frameH = boardH * 0.86f

    drawRoundRect(
        color = Color(0xFFEDE9FE),
        topLeft = Offset(frameLeft, frameTop),
        size = Size(frameW, frameH),
        cornerRadius = CornerRadius(20f, 20f)
    )
    drawRoundRect(
        color = Color(0xFF8B5CF6),
        topLeft = Offset(frameLeft, frameTop),
        size = Size(frameW, frameH),
        cornerRadius = CornerRadius(20f, 20f),
        style = Stroke(width = 3.2f)
    )

    val padX = frameW * 0.04f
    val padY = frameH * 0.10f
    val slotW = (frameW - padX * 2f) / 10f
    val rodW = slotW * 0.72f
    val rodH = frameH - padY * 2f

    var flyingTargetCenter: Offset? = null

    for (idx in 0 until 10) {
        val left = frameLeft + padX + idx * slotW + (slotW - rodW) * 0.5f
        val top = frameTop + padY
        val center = Offset(left + rodW * 0.5f, top + rodH * 0.5f)

        val isGiven = idx < givenRods
        val goldenOrder = idx - givenRods
        val isSettledGolden = !isGiven && goldenOrder in 0 until settledGolden
        val isHintActive = !isGiven && !isSettledGolden && goldenOrder in 0 until hintRevealedCount

        // عمود فارغ
        drawRoundRect(
            color = if (isHintActive) Color(0xFFFEF9C3) else Color.White,
            topLeft = Offset(left, top),
            size = Size(rodW, rodH),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = if (isHintActive) Color(0xFFF59E0B) else Color(0xFFC4B5FD),
            topLeft = Offset(left, top),
            size = Size(rodW, rodH),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = if (isHintActive) 2.8f else 1.8f)
        )

        if (isGiven) {
            drawSegmentedTenRod(
                center = center,
                width = rodW * 0.88f,
                height = rodH * 0.94f,
                topColor = Color(0xFF2DD4BF),
                bottomColor = Color(0xFF0D9488),
                rimColor = Color(0xFF0F766E)
            )
        } else if (isSettledGolden) {
            val squash = slotScales.getOrElse(idx) { 1f }
            val sx = 1f + (1f - squash) * 0.45f
            drawSegmentedTenRod(
                center = center,
                width = rodW * 0.88f * sx,
                height = rodH * 0.94f * squash,
                topColor = Color(0xFFFDE047),
                bottomColor = Color(0xFFF59E0B),
                rimColor = Color(0xFFB45309)
            )
        } else if (isHintActive) {
            val hintNum = ((goldenOrder + 1) * 10).toArabicIndicDigits()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = digitTypeface
                textSize = rodW * 0.62f
                textAlign = Paint.Align.CENTER
                color = android.graphics.Color.rgb(180, 83, 9)
                isFakeBoldText = true
            }
            val fm = paint.fontMetrics
            val baseline = center.y - (fm.ascent + fm.descent) * 0.50f
            drawContext.canvas.nativeCanvas.drawText(hintNum, center.x, baseline, paint)
        }

        if (idx == flyingSlotIndex) {
            flyingTargetCenter = center
        }
    }

    val targetPt = flyingTargetCenter
    if (targetPt != null && flyingProgress in 0f..1f) {
        val t = flyingProgress
        val inv = 1f - t
        val controlPt = Offset(
            x = (launchOrigin.x + targetPt.x) * 0.5f,
            y = min(launchOrigin.y, targetPt.y) - frameH * 0.45f
        )
        val curX = inv * inv * launchOrigin.x + 2f * inv * t * controlPt.x + t * t * targetPt.x
        val curY = inv * inv * launchOrigin.y + 2f * inv * t * controlPt.y + t * t * targetPt.y
        drawSegmentedTenRod(
            center = Offset(curX, curY),
            width = rodW * 0.92f,
            height = rodH * 0.92f,
            topColor = Color(0xFFFEF08A),
            bottomColor = Color(0xFFF59E0B),
            rimColor = Color(0xFFB45309)
        )
    }
}

private fun DrawScope.drawTactileMathBlock(
    center: Offset,
    width: Float,
    height: Float,
    topColor: Color,
    bottomColor: Color,
    rimColor: Color
) {
    val left = center.x - width * 0.5f
    val top = center.y - height * 0.5f
    val cr = CornerRadius(min(width, height) * 0.24f, min(width, height) * 0.24f)

    // قاعدة ثلاثية الأبعاد
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(left, top + height * 0.10f),
        size = Size(width, height * 0.94f),
        cornerRadius = cr
    )
    // جسم المكعب اللامع
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = top,
            endY = top + height
        ),
        topLeft = Offset(left, top),
        size = Size(width, height * 0.92f),
        cornerRadius = cr
    )
    // لمعة علوية ناعمة
    drawRoundRect(
        color = Color.White.copy(alpha = 0.34f),
        topLeft = Offset(left + width * 0.14f, top + height * 0.10f),
        size = Size(width * 0.72f, height * 0.22f),
        cornerRadius = CornerRadius(width * 0.14f, width * 0.14f)
    )
}

private fun DrawScope.drawSegmentedTenRod(
    center: Offset,
    width: Float,
    height: Float,
    topColor: Color,
    bottomColor: Color,
    rimColor: Color
) {
    val left = center.x - width * 0.5f
    val top = center.y - height * 0.5f
    val cr = CornerRadius(width * 0.28f, width * 0.28f)

    drawRoundRect(
        color = rimColor,
        topLeft = Offset(left, top + 3f),
        size = Size(width, height),
        cornerRadius = cr
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = top,
            endY = top + height
        ),
        topLeft = Offset(left, top),
        size = Size(width, height - 2f),
        cornerRadius = cr
    )
    // تقسيمات العشرة الأفقية الناعمة داخل العمود
    for (seg in 1..9) {
        val sy = top + (height - 2f) * (seg / 10f)
        drawLine(
            color = Color.White.copy(alpha = 0.42f),
            start = Offset(left + 2f, sy),
            end = Offset(left + width - 2f, sy),
            strokeWidth = 1.4f
        )
    }
}

@Composable
private fun FriendsOfTenRoundCompleteCard(
    earnedStars: Int,
    activeLevel: MathDifficultyLevel,
    onPlayAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            border = BorderStroke(3.dp, MathWorldPalette.SunYellow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LabeebMascot(modifier = Modifier.size(104.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0 until 3) {
                        MathCurvedStarIcon(
                            filled = i < earnedStars,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    text = "أحسنت يا بطل!",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    color = MathWorldPalette.InkDark
                )
                Text(
                    text = "أكملت جولة أصدقاء العشرة (${activeLevel.title}) وحصلت على ${earnedStars.toArabicIndicDigits()} نجوم ذهبية",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = MathWorldPalette.InkSoft,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                MathPlayful3DButton(
                    onClick = onPlayAgain,
                    fillColor = Color(0xFF10B981),
                    shadowColor = Color(0xFF047857),
                    cornerRadius = 20.dp,
                    lipDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    testTagValue = "friends_ten_play_again_btn"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "جولة جديدة",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "العب جولة جديدة",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
