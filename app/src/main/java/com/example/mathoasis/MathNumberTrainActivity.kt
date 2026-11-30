package com.example.mathoasis

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private data class TrainSequenceQuestion(
    val values: List<Int>,      // 4 عربات بالترتيب من اليمين إلى اليسار (اتجاه القراءة العربي)
    val missingIndex: Int,      // 1 أو 2 أو 3
    val stepDelta: Int,         // مقدار القفزة (+1, +2, +5, +10, -3, +4, +6...)
    val options: List<Int>
) {
    val answerValue: Int
        get() = values[missingIndex]

    val stepLabel: String
        get() = if (stepDelta >= 0) {
            "+${stepDelta.toArabicIndicDigits()}"
        } else {
            "−${abs(stepDelta).toArabicIndicDigits()}"
        }
}

private data class TrainSteamPuff(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val vx: Float,
    val vy: Float
)

private fun generateNumberTrainRound(
    level: MathDifficultyLevel,
    seed: Int
): List<TrainSequenceQuestion> {
    val rng = Random(seed * 9431 + level.ordinal * 733 + 19)
    val usedKeys = mutableSetOf<String>()

    return List(5) { idx ->
        var seq = listOf(4, 5, 6, 7)
        var step = 1
        var missingIdx = 2
        var tries = 0

        while (tries < 28) {
            tries++
            when (level) {
                MathDifficultyLevel.EASY -> {
                    step = 1
                    val start = rng.nextInt(1, 16)
                    seq = List(4) { i -> start + i * step }
                    missingIdx = listOf(1, 2, 3)[(idx + rng.nextInt(3)) % 3]
                }

                MathDifficultyLevel.MEDIUM -> {
                    val steps = listOf(2, 5, 10)
                    step = steps[(idx + rng.nextInt(steps.size)) % steps.size]
                    val start = when (step) {
                        2 -> rng.nextInt(1, 12) * 2
                        5 -> rng.nextInt(1, 9) * 5
                        else -> rng.nextInt(1, 6) * 10
                    }
                    seq = List(4) { i -> start + i * step }
                    missingIdx = listOf(1, 2, 3)[(idx + rng.nextInt(2)) % 3]
                }

                MathDifficultyLevel.ADVANCED -> {
                    val isBackward = idx % 2 == 1
                    if (isBackward) {
                        val backSteps = listOf(-2, -3, -4, -5, -10)
                        step = backSteps[rng.nextInt(backSteps.size)]
                        val absStep = abs(step)
                        val minStart = absStep * 4
                        val start = minStart + rng.nextInt(0, 5) * absStep
                        seq = List(4) { i -> start + i * step }
                    } else {
                        val multSteps = listOf(3, 4, 6)
                        step = multSteps[rng.nextInt(multSteps.size)]
                        val start = step * rng.nextInt(1, 6)
                        seq = List(4) { i -> start + i * step }
                    }
                    missingIdx = listOf(1, 2, 3)[(idx + rng.nextInt(3)) % 3]
                }
            }

            val key = "${seq.joinToString(",")}|$missingIdx"
            if (seq.all { it in 0..100 } && key !in usedKeys) {
                usedKeys.add(key)
                break
            }
        }

        val answer = seq[missingIdx]
        val distractors = buildList {
            val stepMag = abs(step).coerceAtLeast(1)
            val candidates = listOf(
                answer + stepMag,
                answer - stepMag,
                answer + 1,
                answer - 1,
                answer + stepMag * 2,
                answer - 2,
                answer + 2
            ).distinct().filter { it >= 0 && it != answer && it !in seq }
            addAll(candidates.shuffled(rng).take(2))
            var fallback = answer + 3
            while (size < 2) {
                if (fallback != answer && fallback !in this) add(fallback)
                fallback += 1
            }
        }

        TrainSequenceQuestion(
            values = seq,
            missingIndex = missingIdx,
            stepDelta = step,
            options = (listOf(answer) + distractors).shuffled(rng)
        )
    }
}

/**
 * النشاط الثاني في الجزيرة 3: لعبة «قطار الأرقام» (العدد الناقص والعدّ القفزي بفيزياء الحركة).
 * - قاطرة طفولية مبهجة بمدخنة وعجلات تجر 4 عربات ملونة على سكة حديدية فوق عشب أخضر.
 * - القراءة طبيعية بالعربية من اليمين إلى اليسار، والقاطرة في المقدمة (اليسار) تجرّ القطار للأمام!
 * - عند نقر الإجابة الصحيحة: تهبط العربة المرقمة وتلتحم بارتداد مرن (math_sfx_snap)، ثم ينطلق القطار
 *   بتسارع حقيقي عبر withFrameNanos مع دوران العجلات وتصاعد حلقات البخار البيضاء (math_sfx_train).
 */
@Composable
internal fun MathNumberTrainActivity(
    activeLevel: MathDifficultyLevel,
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roundSeed by remember(activeLevel) { mutableIntStateOf(1) }
    val questions = remember(activeLevel, roundSeed) {
        generateNumberTrainRound(activeLevel, roundSeed)
    }
    var questionIndex by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var solvedCount by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var wrongAttemptsInRound by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var roundFinished by remember(activeLevel, roundSeed) { mutableStateOf(false) }

    val currentQuestion = questions.getOrElse(questionIndex) { questions.first() }
    val scope = rememberCoroutineScope()

    var isLocked by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var carAttached by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var showHint by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var wrongOptionValue by remember(questionIndex, roundSeed, activeLevel) {
        mutableStateOf<Int?>(null)
    }
    var wrongShakeTrigger by remember(questionIndex, roundSeed, activeLevel) {
        mutableIntStateOf(0)
    }

    // فيزياء حركة القطار + دوران العجلات + هبوط العربة الناقصة + حلقات البخار
    // trainShiftFrac: 0f = متمركز على السكة، +1.15f = قادم من اليمين، -1.35f = منطلق نحو اليسار
    var trainShiftFrac by remember(questionIndex, roundSeed, activeLevel) { mutableFloatStateOf(1.12f) }
    var wheelAngleRad by remember(questionIndex, roundSeed, activeLevel) { mutableFloatStateOf(0f) }
    var isDeparting by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var steamPuffs by remember(questionIndex, roundSeed, activeLevel) {
        mutableStateOf<List<TrainSteamPuff>>(emptyList())
    }

    val carDropProgress = remember(questionIndex, roundSeed, activeLevel) { Animatable(0f) }
    val carSnapScaleY = remember(questionIndex, roundSeed, activeLevel) { Animatable(1f) }
    val labeebBounceY = remember(questionIndex, roundSeed, activeLevel) { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "train_idle_pulse")
    val emptySlotPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empty_slot_pulse"
    )

    // قدوم قطار الجولة الحالية بسلاسة من اليمين إلى منتصف السكة مع دوران حقيقي للعجلات
    LaunchedEffect(questionIndex, roundSeed, activeLevel) {
        isDeparting = false
        steamPuffs = emptyList()
        trainShiftFrac = 1.12f
        var prevNanos = 0L
        var elapsed = 0f
        val arrivalDuration = 0.78f

        while (elapsed < arrivalDuration) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsed = (elapsed + dt).coerceAtMost(arrivalDuration)
                    val t = (elapsed / arrivalDuration).coerceIn(0f, 1f)
                    // تباطؤ ناعم عند الوصول (easeOutCubic)
                    val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                    val nextShift = 1.12f * (1f - eased)
                    val dShift = nextShift - trainShiftFrac
                    trainShiftFrac = nextShift
                    // دوران العجلات المتناسب مع الإزاحة
                    wheelAngleRad += dShift * 14.5f
                }
                prevNanos = frameNanos
            }
        }
        trainShiftFrac = 0f

        if (questionIndex == 0 && !roundFinished) {
            engine.speak(MathOasisSpokenCatalog.INSTR_TRAIN_MISSING_CAR)
        }
    }

    if (roundFinished) {
        val earnedStars = when {
            wrongAttemptsInRound <= 1 -> 3
            wrongAttemptsInRound <= 3 -> 2
            else -> 1
        }
        ScaleTrainRoundCompleteCard(
            title = "قائد قطار الأرقام!",
            subtitle = "أكملت ${questions.size.toArabicIndicDigits()} قطارات وانطلقت بها بمهارة",
            earnedStars = earnedStars,
            onPlayAgain = {
                engine.stopAllOasisAudio()
                roundSeed += 1
                questionIndex = 0
                solvedCount = 0
                wrongAttemptsInRound = 0
                roundFinished = false
            },
            modifier = modifier
        )
        return
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // شريط التقدّم للجولة (5 أسئلة)
        ScaleTrainProgressHeader(
            currentIndex = questionIndex,
            totalCount = questions.size,
            solvedCount = solvedCount,
            accentColor = Color(0xFF0EA5E9),
            titleBadge = "قطار الأرقام"
        )

        // لَبيب + زر الاستماع + زر التلميح البصري
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer { translationY = labeebBounceY.value },
                contentAlignment = Alignment.Center
            ) {
                LabeebMascot(
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.96f),
                shadowElevation = 3.dp,
                border = BorderStroke(1.8.dp, Color(0xFFBAE6FD)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (carAttached) {
                            "انطلق القطار! العدد الناقص هو ${currentQuestion.answerValue.toArabicIndicDigits()}"
                        } else {
                            "أكمل عربة القطار الناقصة بالعدد الصحيح"
                        },
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = MathWorldPalette.InkDark,
                        lineHeight = 19.sp
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MathPlayful3DButton(
                            onClick = {
                                engine.speak(MathOasisSpokenCatalog.INSTR_TRAIN_MISSING_CAR)
                            },
                            fillColor = Color(0xFF0EA5E9),
                            shadowColor = Color(0xFF0369A1),
                            cornerRadius = 14.dp,
                            lipDepth = 3.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            testTagValue = "train_speak_btn"
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Math3DSpeakerWaveIcon(
                                    active = true,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "استمع",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                        }

                        MathPlayful3DButton(
                            onClick = {
                                showHint = true
                                engine.speak(MathOasisSpokenCatalog.INSTR_HINT)
                            },
                            fillColor = if (showHint) Color(0xFFF59E0B) else Color(0xFFFACC15),
                            shadowColor = Color(0xFFB45309),
                            cornerRadius = 14.dp,
                            lipDepth = 3.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            testTagValue = "train_hint_btn"
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Math3DLightbulbHintIcon(
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "تلميح بصري",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = MathWorldPalette.InkDark
                                )
                            }
                        }
                    }
                }
            }
        }

        // مسرح قطار الأرقام والسكة الحديدية بـ Compose Canvas
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFE0F2FE),
            shadowElevation = 5.dp,
            border = BorderStroke(2.2.dp, Color(0xFF7DD3FC)),
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .testTag("number_train_stage_canvas")
        ) {
            NumberTrainStageCanvas(
                question = currentQuestion,
                trainShiftFrac = trainShiftFrac,
                wheelAngleRad = wheelAngleRad,
                carAttached = carAttached,
                carDropProgress = carDropProgress.value,
                carSnapScaleY = carSnapScaleY.value,
                showHint = showHint && !isDeparting,
                emptySlotPulse = emptySlotPulse,
                steamPuffs = steamPuffs,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 3 أزرار اختيارات كبيرة ثلاثية الأبعاد
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val buttonPalettes = listOf(
                Color(0xFF0EA5E9) to Color(0xFF0369A1),
                Color(0xFF8B5CF6) to Color(0xFF6D28D9),
                Color(0xFFF97316) to Color(0xFFC2410C)
            )
            currentQuestion.options.forEachIndexed { optIdx, optionVal ->
                val isShakingThis = wrongOptionValue == optionVal
                val shakeOffset = remember(optIdx, questionIndex, roundSeed) { Animatable(0f) }

                LaunchedEffect(wrongShakeTrigger) {
                    if (isShakingThis && wrongShakeTrigger > 0) {
                        shakeOffset.snapTo(0f)
                        listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                            shakeOffset.animateTo(target, tween(45))
                        }
                    }
                }

                val isCorrectSelected = carAttached && optionVal == currentQuestion.answerValue
                val (baseFill, baseShadow) = buttonPalettes[optIdx % buttonPalettes.size]

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { translationX = shakeOffset.value }
                ) {
                    MathPlayful3DButton(
                        onClick = {
                            if (isLocked) return@MathPlayful3DButton
                            if (optionVal == currentQuestion.answerValue) {
                                isLocked = true
                                carAttached = true
                                solvedCount += 1

                                scope.launch {
                                    // 1) هبوط العربة المرقّمة من الأعلى والتحامها في الفراغ بارتداد مرن
                                    carDropProgress.snapTo(0f)
                                    carDropProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                                    )
                                    sfxPlayer.playSnap()
                                    // ارتداد مرن Squash & Stretch عند الالتحام
                                    carSnapScaleY.snapTo(0.76f)
                                    carSnapScaleY.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.36f,
                                            stiffness = 420f
                                        )
                                    )

                                    // 2) انطلاق القطار بتسارع حقيقي (withFrameNanos) + دوران العجلات + حلقات البخار
                                    isDeparting = true
                                    sfxPlayer.playTrain()
                                    onCelebrateConfetti()

                                    launch {
                                        labeebBounceY.animateTo(-22f, spring(stiffness = 460f))
                                        labeebBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f))
                                    }

                                    var velocity = 0.14f
                                    val acceleration = 1.28f
                                    var prevNanos = 0L
                                    var puffTimer = 0f
                                    val puffs = mutableListOf<TrainSteamPuff>()
                                    var triggeredWinAudio = false

                                    while (trainShiftFrac > -1.38f) {
                                        withFrameNanos { frameNanos ->
                                            if (prevNanos != 0L) {
                                                val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                                velocity += acceleration * dt
                                                val dShift = -velocity * dt
                                                trainShiftFrac += dShift
                                                wheelAngleRad += dShift * 14.5f

                                                // توليد حلقات بخار بيضاء ناعمة تتسع وتتلاشى من المدخنة
                                                puffTimer += dt
                                                if (puffTimer >= 0.085f) {
                                                    puffTimer = 0f
                                                    puffs.add(
                                                        TrainSteamPuff(
                                                            x = 0.115f + trainShiftFrac,
                                                            y = 0.39f,
                                                            radius = 7f,
                                                            alpha = 0.88f,
                                                            vx = 0.14f + velocity * 0.18f,
                                                            vy = -0.26f
                                                        )
                                                    )
                                                }
                                                val updated = puffs.mapNotNull { p ->
                                                    val nextAlpha = p.alpha - dt * 0.92f
                                                    if (nextAlpha <= 0.02f) {
                                                        null
                                                    } else {
                                                        p.copy(
                                                            x = p.x + p.vx * dt,
                                                            y = p.y + p.vy * dt,
                                                            radius = p.radius + dt * 24f,
                                                            alpha = nextAlpha
                                                        )
                                                    }
                                                }
                                                puffs.clear()
                                                puffs.addAll(updated)
                                                steamPuffs = updated
                                            }
                                            prevNanos = frameNanos
                                        }
                                        if (!triggeredWinAudio && trainShiftFrac < -0.45f) {
                                            triggeredWinAudio = true
                                            sfxPlayer.playWin()
                                            engine.speak(MathOasisSpokenCatalog.PRAISE_EXCELLENT)
                                        }
                                    }

                                    delay(350)
                                    if (questionIndex + 1 < questions.size) {
                                        questionIndex += 1
                                    } else {
                                        val stars = when {
                                            wrongAttemptsInRound <= 1 -> 3
                                            wrongAttemptsInRound <= 3 -> 2
                                            else -> 1
                                        }
                                        engine.recordGameStarWin(
                                            gameId = MathGameId.NUMBER_TRAIN,
                                            earnedStars = stars
                                        )
                                        roundFinished = true
                                    }
                                }
                            } else {
                                wrongAttemptsInRound += 1
                                wrongOptionValue = optionVal
                                wrongShakeTrigger += 1
                                sfxPlayer.playTry()
                                engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                            }
                        },
                        fillColor = if (isCorrectSelected) Color(0xFF22C55E) else baseFill,
                        shadowColor = if (isCorrectSelected) Color(0xFF15803D) else baseShadow,
                        cornerRadius = 22.dp,
                        lipDepth = 5.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        testTagValue = "train_choice_$optIdx"
                    ) {
                        Text(
                            text = optionVal.toArabicIndicDigits(),
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun NumberTrainStageCanvas(
    question: TrainSequenceQuestion,
    trainShiftFrac: Float,
    wheelAngleRad: Float,
    carAttached: Boolean,
    carDropProgress: Float,
    carSnapScaleY: Float,
    showHint: Boolean,
    emptySlotPulse: Float,
    steamPuffs: List<TrainSteamPuff>,
    modifier: Modifier = Modifier
) {
    val tajawalTypeface = rememberMathTajawalBoldTypeface()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. سماء مشمسة وتلال خضراء ناعمة وعشب
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF7DD3FC),
                    Color(0xFFBAE6FD),
                    Color(0xFFE0F2FE)
                )
            )
        )

        // شمس صغيرة دافئة
        drawCircle(
            color = Color(0xFFFEF08A).copy(alpha = 0.55f),
            radius = 28.dp.toPx(),
            center = Offset(w * 0.88f, h * 0.16f)
        )
        drawCircle(
            color = Color(0xFFFACC15),
            radius = 18.dp.toPx(),
            center = Offset(w * 0.88f, h * 0.16f)
        )

        // غيوم طفولية ناعمة
        drawCircle(color = Color.White.copy(alpha = 0.82f), radius = 18.dp.toPx(), center = Offset(w * 0.20f, h * 0.16f))
        drawCircle(color = Color.White.copy(alpha = 0.82f), radius = 14.dp.toPx(), center = Offset(w * 0.25f, h * 0.17f))
        drawCircle(color = Color.White.copy(alpha = 0.78f), radius = 16.dp.toPx(), center = Offset(w * 0.56f, h * 0.13f))
        drawCircle(color = Color.White.copy(alpha = 0.78f), radius = 12.dp.toPx(), center = Offset(w * 0.61f, h * 0.14f))

        // تلال خضراء خلف السكة
        val hillPath = Path().apply {
            moveTo(0f, h * 0.74f)
            quadraticTo(w * 0.24f, h * 0.58f, w * 0.52f, h * 0.70f)
            quadraticTo(w * 0.78f, h * 0.56f, w, h * 0.70f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = hillPath, color = Color(0xFF86EFAC))

        // أرضية العشب الأمامية
        val railY = h * 0.80f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF4ADE80), Color(0xFF22C55E)),
                startY = railY - 6.dp.toPx(),
                endY = h
            ),
            topLeft = Offset(0f, railY - 6.dp.toPx()),
            size = Size(w, h - railY + 6.dp.toPx())
        )

        // 2. السكة الحديدية (عوارض خشبية + قضيبان فولاذيان)
        val sleeperCount = 16
        val sleeperStep = w / sleeperCount
        for (i in 0..sleeperCount) {
            val sx = i * sleeperStep
            drawRoundRect(
                color = Color(0xFF92400E),
                topLeft = Offset(sx - 4.dp.toPx(), railY + 1.dp.toPx()),
                size = Size(8.dp.toPx(), 13.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
        drawLine(
            color = Color(0xFF475569),
            start = Offset(0f, railY + 3.dp.toPx()),
            end = Offset(w, railY + 3.dp.toPx()),
            strokeWidth = 4.dp.toPx()
        )
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(0f, railY + 2.dp.toPx()),
            end = Offset(w, railY + 2.dp.toPx()),
            strokeWidth = 1.4.dp.toPx()
        )
        drawLine(
            color = Color(0xFF334155),
            start = Offset(0f, railY + 10.dp.toPx()),
            end = Offset(w, railY + 10.dp.toPx()),
            strokeWidth = 3.5.dp.toPx()
        )

        // 3. حساب هندسة القاطرة والعربات الأربع (القاطرة يساراً وتقرأ العربات يميناً -> يساراً)
        val shiftPx = trainShiftFrac * w
        val marginX = w * 0.045f
        val usableW = w - marginX * 2f
        val gap = min(usableW * 0.025f, 8.dp.toPx())
        val locoW = usableW * 0.22f
        val carW = (usableW - locoW - gap * 4f) / 4f
        val carH = min(h * 0.25f, 64.dp.toPx())
        val wheelR = min(carW * 0.18f, 11.5.dp.toPx())
        val carBottomY = railY - wheelR * 1.12f
        val carTopY = carBottomY - carH

        val locoLeft = marginX + shiftPx
        // مواقع العربات الـ 4: values[0] في أقصى اليمين -> values[3] ملاصقة للقاطرة في اليسار
        // أي أن العربة ذات الفهرس seqIdx تقع في الخانة البصرية (3 - seqIdx) بعد القاطرة
        val carLeftBySeqIdx = List(4) { seqIdx ->
            val slotFromLeft = 3 - seqIdx
            locoLeft + locoW + gap + slotFromLeft * (carW + gap)
        }

        // 4. حلقات البخار البيضاء الناعمة المتصاعدة من المدخنة
        steamPuffs.forEach { puff ->
            val px = puff.x * w
            val py = puff.y * h
            val rPx = puff.radius.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = puff.alpha * 0.55f),
                radius = rPx,
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White.copy(alpha = puff.alpha),
                radius = rPx * 0.84f,
                center = Offset(px, py),
                style = Stroke(width = 2.6.dp.toPx())
            )
        }

        // 5. قضبان الربط (Couplers) بين القاطرة والعربات
        val couplerY = carBottomY - carH * 0.22f
        for (slot in 0 until 4) {
            val leftEnd = if (slot == 0) locoLeft + locoW else locoLeft + locoW + gap + (slot - 1) * (carW + gap) + carW
            val rightEnd = locoLeft + locoW + gap + slot * (carW + gap)
            drawLine(
                color = Color(0xFF334155),
                start = Offset(leftEnd - 2.dp.toPx(), couplerY),
                end = Offset(rightEnd + 2.dp.toPx(), couplerY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 6. رسم القاطرة الطفولية المبهجة بمدخنة وعجلات دوّارة
        drawPlayfulLocomotive(
            left = locoLeft,
            top = carTopY - 12.dp.toPx(),
            width = locoW,
            height = carH + 12.dp.toPx(),
            wheelCenterY = railY - wheelR,
            wheelR = wheelR,
            wheelAngleRad = wheelAngleRad
        )

        // 7. رسم العربات الأربع الملونة
        val carPalettes = listOf(
            Color(0xFF0EA5E9) to Color(0xFF0369A1),
            Color(0xFF10B981) to Color(0xFF047857),
            Color(0xFFF59E0B) to Color(0xFFB45309),
            Color(0xFF8B5CF6) to Color(0xFF6D28D9)
        )

        for (seqIdx in 0 until 4) {
            val left = carLeftBySeqIdx[seqIdx]
            val (fill, border) = carPalettes[seqIdx % carPalettes.size]
            val isMissing = seqIdx == question.missingIndex

            if (isMissing && !carAttached) {
                // العربة الفارغة بإطار منقّط متوهّج وعلامة ؟
                val pulseGlow = 0.22f + emptySlotPulse * 0.28f
                drawRoundRect(
                    color = Color(0xFFFACC15).copy(alpha = pulseGlow),
                    topLeft = Offset(left, carTopY),
                    size = Size(carW, carH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFFD97706),
                    topLeft = Offset(left, carTopY),
                    size = Size(carW, carH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(
                        width = 2.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )

                // علامة ؟ بخط تجوال العريض
                val qPaint = Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#B45309")
                    textSize = min(carW * 0.56f, 28.dp.toPx())
                    textAlign = Paint.Align.CENTER
                    typeface = tajawalTypeface
                }
                val fm = qPaint.fontMetrics
                val baseY = carTopY + carH / 2f - (fm.ascent + fm.descent) / 2f
                drawContext.canvas.nativeCanvas.drawText("؟", left + carW / 2f, baseY, qPaint)

                // عجلات العربة الفارغة الباهتة
                drawTrainWheel(Offset(left + carW * 0.25f, railY - wheelR), wheelR * 0.88f, wheelAngleRad, isGhost = true)
                drawTrainWheel(Offset(left + carW * 0.75f, railY - wheelR), wheelR * 0.88f, wheelAngleRad, isGhost = true)
            } else {
                // العربة المملوءة (أو العربة الناقصة أثناء هبوطها والتحامها بارتداد مرن)
                val dropOffsetY = if (isMissing && carAttached) {
                    val t = carDropProgress.coerceIn(0f, 1f)
                    -(1f - t) * (h * 0.42f)
                } else {
                    0f
                }
                val scaleY = if (isMissing && carAttached) carSnapScaleY else 1f
                val scaledH = carH * scaleY
                val adjustedTop = carBottomY - scaledH + dropOffsetY

                drawNumberedTrainCar(
                    left = left,
                    top = adjustedTop,
                    width = carW,
                    height = scaledH,
                    fillColor = if (isMissing) Color(0xFF22C55E) else fill,
                    roofColor = if (isMissing) Color(0xFF15803D) else border,
                    numberText = question.values[seqIdx].toArabicIndicDigits(),
                    wheelCenterY = railY - wheelR + dropOffsetY,
                    wheelR = wheelR,
                    wheelAngleRad = wheelAngleRad,
                    tajawalTypeface = tajawalTypeface
                )
            }
        }

        // 8. التلميح البصري: أقواس صغيرة فوق السكة بين العربات تحمل مقدار القفزة (مثل +٢ أو +٥)
        if (showHint) {
            for (seqIdx in 0 until 3) {
                val fromCenterX = carLeftBySeqIdx[seqIdx] + carW / 2f
                val toCenterX = carLeftBySeqIdx[seqIdx + 1] + carW / 2f
                val arcBaseY = carTopY - 8.dp.toPx()
                val arcPeakY = arcBaseY - 34.dp.toPx()
                val midX = (fromCenterX + toCenterX) / 2f

                val arcPath = Path().apply {
                    moveTo(fromCenterX, arcBaseY)
                    quadraticTo(midX, arcPeakY, toCenterX, arcBaseY)
                }
                drawPath(
                    path = arcPath,
                    color = Color(0xFFD97706),
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                    )
                )

                // رأس سهم صغير يشير نحو العربة التالية (نحو اليسار)
                val arrowPath = Path().apply {
                    moveTo(toCenterX + 6.dp.toPx(), arcBaseY - 8.dp.toPx())
                    lineTo(toCenterX, arcBaseY)
                    lineTo(toCenterX + 8.dp.toPx(), arcBaseY + 2.dp.toPx())
                }
                drawPath(
                    path = arrowPath,
                    color = Color(0xFFD97706),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // شارة مقدار القفزة فوق القوس
                val pillW = 34.dp.toPx()
                val pillH = 20.dp.toPx()
                val pillTop = arcPeakY - 4.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFFACC15),
                    topLeft = Offset(midX - pillW / 2f, pillTop),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(midX - pillW / 2f, pillTop),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                val stepPaint = Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#0F172A")
                    textSize = 12.5.dp.toPx()
                    textAlign = Paint.Align.CENTER
                    typeface = tajawalTypeface
                }
                val sfm = stepPaint.fontMetrics
                val sBase = pillTop + pillH / 2f - (sfm.ascent + sfm.descent) / 2f
                drawContext.canvas.nativeCanvas.drawText(question.stepLabel, midX, sBase, stepPaint)
            }
        }
    }
}

private fun DrawScope.drawPlayfulLocomotive(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    wheelCenterY: Float,
    wheelR: Float,
    wheelAngleRad: Float
) {
    val bottom = top + height

    // المدخنة الأمامية (يسار القاطرة)
    val chimneyX = left + width * 0.24f
    val chimneyW = width * 0.18f
    val chimneyTop = top - 10.dp.toPx()
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(chimneyX - chimneyW / 2f, chimneyTop),
        size = Size(chimneyW, height * 0.42f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(chimneyX - chimneyW * 0.72f, chimneyTop - 3.dp.toPx()),
        size = Size(chimneyW * 1.44f, 6.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )

    // جسم الغلاية الأمامي الأحمر المبهج
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFF6B57), Color(0xFFEF4444), Color(0xFFDC2626)),
            startY = top + height * 0.26f,
            endY = bottom
        ),
        topLeft = Offset(left + width * 0.08f, top + height * 0.26f),
        size = Size(width * 0.56f, height * 0.74f),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
    )

    // كابينة السائق الخلفية (يمين القاطرة)
    val cabLeft = left + width * 0.48f
    val cabW = width * 0.50f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFB923C), Color(0xFFEA580C)),
            startY = top,
            endY = bottom
        ),
        topLeft = Offset(cabLeft, top + 4.dp.toPx()),
        size = Size(cabW, height - 4.dp.toPx()),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )
    // سقف الكابينة الذهبي
    drawRoundRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(cabLeft - 3.dp.toPx(), top),
        size = Size(cabW + 6.dp.toPx(), 8.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    // نافذة الكابينة الزرقاء المضيئة
    drawRoundRect(
        color = Color(0xFFE0F2FE),
        topLeft = Offset(cabLeft + cabW * 0.18f, top + 13.dp.toPx()),
        size = Size(cabW * 0.64f, height * 0.34f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(cabLeft + cabW * 0.18f, top + 13.dp.toPx()),
        size = Size(cabW * 0.64f, height * 0.34f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx())
    )

    // مصدّ أمامي أصفر مائل (Cowcatcher)
    val bumperPath = Path().apply {
        moveTo(left + width * 0.10f, bottom - 14.dp.toPx())
        lineTo(left - 6.dp.toPx(), bottom + 2.dp.toPx())
        lineTo(left + width * 0.12f, bottom + 2.dp.toPx())
        close()
    }
    drawPath(path = bumperPath, color = Color(0xFFF59E0B))

    // مصباح أمامي دافئ
    drawCircle(
        color = Color(0xFFFEF08A),
        radius = 5.dp.toPx(),
        center = Offset(left + width * 0.08f, top + height * 0.44f)
    )

    // شريط سفلي متين
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(left + width * 0.04f, bottom - 7.dp.toPx()),
        size = Size(width * 0.94f, 8.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )

    // عجلتان دوّارتان مع قضيب توصيل حركي حقيقي
    val w1 = Offset(left + width * 0.28f, wheelCenterY)
    val w2 = Offset(left + width * 0.74f, wheelCenterY)
    drawTrainWheel(w1, wheelR * 1.05f, wheelAngleRad, isGhost = false)
    drawTrainWheel(w2, wheelR * 1.15f, wheelAngleRad, isGhost = false)

    // قضيب التوصيل بين العجلتين يتحرك دائرياً مع دوران العجلات
    val crankR = wheelR * 0.45f
    val pin1 = Offset(w1.x + cos(wheelAngleRad) * crankR, w1.y + sin(wheelAngleRad) * crankR)
    val pin2 = Offset(w2.x + cos(wheelAngleRad) * crankR, w2.y + sin(wheelAngleRad) * crankR)
    drawLine(
        color = Color(0xFFFACC15),
        start = pin1,
        end = pin2,
        strokeWidth = 3.2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawNumberedTrainCar(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    fillColor: Color,
    roofColor: Color,
    numberText: String,
    wheelCenterY: Float,
    wheelR: Float,
    wheelAngleRad: Float,
    tajawalTypeface: android.graphics.Typeface
) {
    // جسم العربة الملوّن
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(left, top + 5.dp.toPx()),
        size = Size(width, height - 5.dp.toPx()),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
    )
    // سقف العربة البارز
    drawRoundRect(
        color = roofColor,
        topLeft = Offset(left - 2.dp.toPx(), top),
        size = Size(width + 4.dp.toPx(), 9.dp.toPx()),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    )
    // لوحة بيضاء داخلية لإبراز الرقم بوضوح عالٍ
    val padX = width * 0.11f
    val padY = height * 0.22f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.94f),
        topLeft = Offset(left + padX, top + padY),
        size = Size(width - padX * 2f, height - padY - 10.dp.toPx()),
        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
    )

    // قاعدة العربة الداكنة
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(left + 2.dp.toPx(), top + height - 6.dp.toPx()),
        size = Size(width - 4.dp.toPx(), 6.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )

    // الرقم بخط تجوال العريض
    val numPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.parseColor("#0F172A")
        textSize = min(width * 0.46f, if (numberText.length >= 3) 18.dp.toPx() else 23.dp.toPx())
        textAlign = Paint.Align.CENTER
        typeface = tajawalTypeface
    }
    val fm = numPaint.fontMetrics
    val centerY = top + padY + (height - padY - 10.dp.toPx()) / 2f
    val baseY = centerY - (fm.ascent + fm.descent) / 2f
    drawContext.canvas.nativeCanvas.drawText(numberText, left + width / 2f, baseY, numPaint)

    // عجلتا العربة الدوّارتان
    drawTrainWheel(Offset(left + width * 0.26f, wheelCenterY), wheelR * 0.92f, wheelAngleRad, isGhost = false)
    drawTrainWheel(Offset(left + width * 0.74f, wheelCenterY), wheelR * 0.92f, wheelAngleRad, isGhost = false)
}

private fun DrawScope.drawTrainWheel(
    center: Offset,
    radius: Float,
    angleRad: Float,
    isGhost: Boolean
) {
    val rimColor = if (isGhost) Color(0xFF94A3B8).copy(alpha = 0.5f) else Color(0xFF1E293B)
    val hubColor = if (isGhost) Color(0xFFCBD5E1).copy(alpha = 0.5f) else Color(0xFFFACC15)

    drawCircle(color = rimColor, radius = radius, center = center)
    drawCircle(
        color = if (isGhost) Color.White.copy(alpha = 0.4f) else Color(0xFF475569),
        radius = radius * 0.68f,
        center = center
    )

    // 4 أسلاك داخل العجلة تدور بوضوح حقيقي مع حركة القطار
    for (s in 0 until 4) {
        val a = angleRad + s * (PI.toFloat() / 2f)
        val end = Offset(center.x + cos(a) * radius * 0.68f, center.y + sin(a) * radius * 0.68f)
        drawLine(
            color = hubColor,
            start = center,
            end = end,
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawCircle(color = hubColor, radius = radius * 0.28f, center = center)
}
