package com.example.mathoasis

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal enum class BalanceComparisonSign(
    val arabicLabel: String,
    val spokenPhrase: String,
    val fillColor: Color,
    val shadowColor: Color
) {
    GREATER_THAN(
        arabicLabel = "أكبر من",
        spokenPhrase = MathOasisSpokenCatalog.OP_GREATER_THAN,
        fillColor = Color(0xFF10B981),
        shadowColor = Color(0xFF047857)
    ),
    EQUALS(
        arabicLabel = "يساوي",
        spokenPhrase = MathOasisSpokenCatalog.OP_EQUALS,
        fillColor = Color(0xFFF59E0B),
        shadowColor = Color(0xFFB45309)
    ),
    LESS_THAN(
        arabicLabel = "أصغر من",
        spokenPhrase = MathOasisSpokenCatalog.OP_LESS_THAN,
        fillColor = Color(0xFF0EA5E9),
        shadowColor = Color(0xFF0369A1)
    )
}

private data class BalancePanOperand(
    val label: String,
    val value: Int,
    val isExpression: Boolean
)

private data class BalanceScaleQuestion(
    val rightPan: BalancePanOperand,
    val leftPan: BalancePanOperand
) {
    val correctSign: BalanceComparisonSign
        get() = when {
            rightPan.value > leftPan.value -> BalanceComparisonSign.GREATER_THAN
            rightPan.value < leftPan.value -> BalanceComparisonSign.LESS_THAN
            else -> BalanceComparisonSign.EQUALS
        }
}

private fun makeOperandForValue(
    targetValue: Int,
    level: MathDifficultyLevel,
    preferExpression: Boolean,
    rng: Random
): BalancePanOperand {
    if (!preferExpression || level == MathDifficultyLevel.EASY) {
        return BalancePanOperand(
            label = targetValue.toArabicIndicDigits(),
            value = targetValue,
            isExpression = false
        )
    }

    if (level == MathDifficultyLevel.MEDIUM) {
        val a = rng.nextInt(2, (targetValue - 1).coerceAtLeast(3))
        val b = (targetValue - a).coerceAtLeast(1)
        val actual = a + b
        return BalancePanOperand(
            label = "${a.toArabicIndicDigits()} + ${b.toArabicIndicDigits()}",
            value = actual,
            isExpression = true
        )
    }

    // متقدم: جمع أو طرح أو ضرب مبسّط
    val factorPairs = mutableListOf<Pair<Int, Int>>()
    for (f in 2..9) {
        if (targetValue % f == 0) {
            val other = targetValue / f
            if (other in 2..9) factorPairs.add(f to other)
        }
    }
    val mode = rng.nextInt(3)
    return when {
        mode == 0 && factorPairs.isNotEmpty() -> {
            val (f1, f2) = factorPairs[rng.nextInt(factorPairs.size)]
            BalancePanOperand(
                label = "${f1.toArabicIndicDigits()} × ${f2.toArabicIndicDigits()}",
                value = f1 * f2,
                isExpression = true
            )
        }
        mode == 1 && targetValue in 6..45 -> {
            val sub = rng.nextInt(2, 10)
            val base = targetValue + sub
            BalancePanOperand(
                label = "${base.toArabicIndicDigits()} − ${sub.toArabicIndicDigits()}",
                value = targetValue,
                isExpression = true
            )
        }
        else -> {
            val a = rng.nextInt(2, (targetValue - 1).coerceAtLeast(3))
            val b = (targetValue - a).coerceAtLeast(1)
            BalancePanOperand(
                label = "${a.toArabicIndicDigits()} + ${b.toArabicIndicDigits()}",
                value = a + b,
                isExpression = true
            )
        }
    }
}

private fun generateBalanceScaleRound(
    level: MathDifficultyLevel,
    seed: Int
): List<BalanceScaleQuestion> {
    val rng = Random(seed * 8291 + level.ordinal * 613 + 41)
    val desiredSigns = mutableListOf(
        BalanceComparisonSign.GREATER_THAN,
        BalanceComparisonSign.LESS_THAN,
        BalanceComparisonSign.EQUALS,
        if (rng.nextBoolean()) BalanceComparisonSign.GREATER_THAN else BalanceComparisonSign.LESS_THAN,
        if (rng.nextBoolean()) BalanceComparisonSign.LESS_THAN else BalanceComparisonSign.GREATER_THAN
    ).also { list -> list.shuffle(rng) }

    val usedSignatures = mutableSetOf<String>()

    return desiredSigns.mapIndexed { idx, sign ->
        var rightOp = BalancePanOperand("٥", 5, false)
        var leftOp = BalancePanOperand("٥", 5, false)
        var attempts = 0

        while (attempts < 28) {
            attempts++
            when (level) {
                MathDifficultyLevel.EASY -> {
                    val base = rng.nextInt(3, 13)
                    val delta = rng.nextInt(1, 5)
                    val (rVal, lVal) = when (sign) {
                        BalanceComparisonSign.GREATER_THAN -> (base + delta).coerceAtMost(15) to base
                        BalanceComparisonSign.LESS_THAN -> base to (base + delta).coerceAtMost(15)
                        BalanceComparisonSign.EQUALS -> base to base
                    }
                    rightOp = makeOperandForValue(rVal, level, false, rng)
                    leftOp = makeOperandForValue(lVal, level, false, rng)
                }

                MathDifficultyLevel.MEDIUM -> {
                    val useExpr = idx % 2 == 1 || sign == BalanceComparisonSign.EQUALS
                    if (useExpr) {
                        val base = rng.nextInt(6, 18)
                        val delta = rng.nextInt(1, 5)
                        val (rVal, lVal) = when (sign) {
                            BalanceComparisonSign.GREATER_THAN -> (base + delta) to base
                            BalanceComparisonSign.LESS_THAN -> base to (base + delta)
                            BalanceComparisonSign.EQUALS -> base to base
                        }
                        rightOp = makeOperandForValue(rVal, level, true, rng)
                        leftOp = makeOperandForValue(lVal, level, sign == BalanceComparisonSign.EQUALS, rng)
                    } else {
                        val base = rng.nextInt(14, 82)
                        val delta = rng.nextInt(4, 18)
                        val (rVal, lVal) = when (sign) {
                            BalanceComparisonSign.GREATER_THAN -> (base + delta).coerceAtMost(99) to base
                            BalanceComparisonSign.LESS_THAN -> base to (base + delta).coerceAtMost(99)
                            BalanceComparisonSign.EQUALS -> base to base
                        }
                        rightOp = makeOperandForValue(rVal, level, false, rng)
                        leftOp = makeOperandForValue(lVal, level, false, rng)
                    }
                }

                MathDifficultyLevel.ADVANCED -> {
                    val multPool = listOf(12, 15, 16, 18, 20, 24, 28, 30, 32, 36)
                    val base = multPool[rng.nextInt(multPool.size)]
                    val delta = rng.nextInt(2, 8)
                    val (rVal, lVal) = when (sign) {
                        BalanceComparisonSign.GREATER_THAN -> (base + delta) to base
                        BalanceComparisonSign.LESS_THAN -> base to (base + delta)
                        BalanceComparisonSign.EQUALS -> base to base
                    }
                    rightOp = makeOperandForValue(rVal, level, true, rng)
                    leftOp = makeOperandForValue(lVal, level, true, rng)
                    if (rightOp.label == leftOp.label) continue
                }
            }

            val sig = "${rightOp.label}|${leftOp.label}"
            if (rightOp.value != leftOp.value || sign == BalanceComparisonSign.EQUALS) {
                if (sig !in usedSignatures) {
                    usedSignatures.add(sig)
                    break
                }
            }
        }

        BalanceScaleQuestion(rightPan = rightOp, leftPan = leftOp)
    }
}

/**
 * النشاط الأول في الجزيرة 3: لعبة «ميزان التوازن الذكي» (فيزياء العزم والميلان الحقيقية).
 * - ميزان ذهبي طفولي بكفتين معلقتين عمودياً بسلاسل دقيقة مهما مالت العارضة.
 * - تدرّج 3 مستويات: سهل (حتى ١٥ مع مكعبات)، متوسط (حتى ١٠٠ وجمع بسيط مع أوزان ذهبية)، متقدم (عمليات جمع وطرح وضرب).
 * - 3 أزرار ثلاثية الأبعاد واضحة (أكبر من | يساوي | أصغر من) متطابقة تماماً مع اتجاه القراءة العربي RTL.
 */
@Composable
internal fun MathBalanceScaleActivity(
    activeLevel: MathDifficultyLevel,
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roundSeed by remember(activeLevel) { mutableIntStateOf(1) }
    val questions = remember(activeLevel, roundSeed) {
        generateBalanceScaleRound(activeLevel, roundSeed)
    }
    var questionIndex by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var solvedCount by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var wrongAttemptsInRound by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var roundFinished by remember(activeLevel, roundSeed) { mutableStateOf(false) }

    val currentQuestion = questions.getOrElse(questionIndex) { questions.first() }
    val scope = rememberCoroutineScope()

    var isLocked by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var isSolved by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var showHint by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var wrongShakeSign by remember(questionIndex, roundSeed, activeLevel) {
        mutableStateOf<BalanceComparisonSign?>(null)
    }
    var wrongShakeTrigger by remember(questionIndex, roundSeed, activeLevel) {
        mutableIntStateOf(0)
    }

    // حركة ميلان العارضة الحقيقية بنابض فيزيائي spring(dampingRatio = 0.42f, stiffness = 170f)
    var scaleSettled by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    val diff = currentQuestion.rightPan.value - currentQuestion.leftPan.value
    val targetTiltDeg = remember(currentQuestion) {
        if (diff == 0) {
            0f
        } else {
            val scaleDenom = max(max(currentQuestion.rightPan.value, currentQuestion.leftPan.value), 6).toFloat()
            val ratio = (abs(diff).toFloat() / scaleDenom).coerceIn(0.28f, 1f)
            val magnitude = 7.5f + ratio * 10.5f
            if (diff > 0) magnitude else -magnitude
        }
    }
    val activeTiltTarget = when {
        !scaleSettled -> if (diff == 0) 4.5f else -targetTiltDeg * 0.28f
        else -> targetTiltDeg
    }
    val beamAngleDeg by animateFloatAsState(
        targetValue = activeTiltTarget,
        animationSpec = spring(
            dampingRatio = 0.42f,
            stiffness = 170f
        ),
        label = "balance_beam_tilt"
    )

    // انطلاق شارة الإشارة إلى قلب الميزان بنبضة ذهبية مضيئة عند الإجابة الصحيحة
    val signLaunchProgress = remember(questionIndex, roundSeed, activeLevel) { Animatable(0f) }
    val signPulseAnim = remember(questionIndex, roundSeed, activeLevel) { Animatable(0f) }
    val labeebBounceY = remember(questionIndex, roundSeed, activeLevel) { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "balance_hint_pulse")
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_pulse_value"
    )
    val sparklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )

    LaunchedEffect(questionIndex, roundSeed, activeLevel) {
        scaleSettled = false
        delay(55)
        scaleSettled = true
        if (questionIndex == 0 && !roundFinished) {
            engine.speak(MathOasisSpokenCatalog.INSTR_BALANCE_SIGN)
        }
    }

    if (roundFinished) {
        val earnedStars = when {
            wrongAttemptsInRound <= 1 -> 3
            wrongAttemptsInRound <= 3 -> 2
            else -> 1
        }
        ScaleTrainRoundCompleteCard(
            title = "بطل الميزان الذكي!",
            subtitle = "وازنت ${questions.size.toArabicIndicDigits()} تحديات بدقة وذكاء",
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
            accentColor = Color(0xFFF59E0B),
            titleBadge = "ميزان التوازن الذكي"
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
                border = BorderStroke(1.8.dp, Color(0xFFFDE68A)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isSolved) {
                            "رائع! ${currentQuestion.rightPan.label} ${currentQuestion.correctSign.arabicLabel} ${currentQuestion.leftPan.label}"
                        } else {
                            "قارن الكفة اليمنى باليسرى واختر الإشارة"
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
                                engine.speak(MathOasisSpokenCatalog.INSTR_BALANCE_SIGN)
                            },
                            fillColor = Color(0xFF0EA5E9),
                            shadowColor = Color(0xFF0369A1),
                            cornerRadius = 14.dp,
                            lipDepth = 3.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            testTagValue = "balance_speak_btn"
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
                            testTagValue = "balance_hint_btn"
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

        // مسرح الميزان الذهبي التفاعلي بـ Compose Canvas
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFFFBEB),
            shadowElevation = 5.dp,
            border = BorderStroke(2.2.dp, Color(0xFFFCD34D)),
            modifier = Modifier
                .fillMaxWidth()
                .height(282.dp)
                .testTag("balance_scale_stage_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                GoldenBalanceScaleCanvas(
                    question = currentQuestion,
                    activeLevel = activeLevel,
                    beamAngleDeg = beamAngleDeg,
                    showHint = showHint,
                    hintPulse = hintPulse,
                    isSolved = isSolved,
                    signLaunchProgress = signLaunchProgress.value,
                    signPulse = signPulseAnim.value,
                    sparklePhase = sparklePhase,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // شريط توضيحي لطيف لاتجاه المقارنة بالعربية (يمين إلى يسار)
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.88f),
            border = BorderStroke(1.2.dp, Color(0xFFBAE6FD))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "الكفة اليمنى (${currentQuestion.rightPan.label})",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    color = Color(0xFF0369A1)
                )
                Text(
                    text = "؟",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = Color(0xFFD97706)
                )
                Text(
                    text = "الكفة اليسرى (${currentQuestion.leftPan.label})",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    color = Color(0xFF0F766E)
                )
            }
        }

        // 3 أزرار ثلاثية الأبعاد كبيرة: أكبر من | يساوي | أصغر من (تظهر من اليمين إلى اليسار في RTL)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BalanceComparisonSign.entries.forEach { sign ->
                val isShakingThis = wrongShakeSign == sign
                val shakeOffset = remember(sign, questionIndex, roundSeed) { Animatable(0f) }

                LaunchedEffect(wrongShakeTrigger) {
                    if (isShakingThis && wrongShakeTrigger > 0) {
                        shakeOffset.snapTo(0f)
                        val seq = listOf(-12f, 12f, -9f, 9f, -4f, 0f)
                        seq.forEach { target ->
                            shakeOffset.animateTo(target, tween(45))
                        }
                    }
                }

                val isHighlightedCorrect = isSolved && sign == currentQuestion.correctSign
                val buttonFill = when {
                    isHighlightedCorrect -> Color(0xFF22C55E)
                    else -> sign.fillColor
                }
                val buttonShadow = when {
                    isHighlightedCorrect -> Color(0xFF15803D)
                    else -> sign.shadowColor
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { translationX = shakeOffset.value }
                ) {
                    MathPlayful3DButton(
                        onClick = {
                            if (isLocked) return@MathPlayful3DButton
                            if (sign == currentQuestion.correctSign) {
                                isLocked = true
                                isSolved = true
                                solvedCount += 1
                                sfxPlayer.playBalance()
                                onCelebrateConfetti()

                                scope.launch {
                                    // إطلاق الشارة الذهبية إلى قلب الميزان
                                    signLaunchProgress.snapTo(0f)
                                    signLaunchProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.56f,
                                            stiffness = 280f
                                        )
                                    )
                                    sfxPlayer.playWin()
                                    engine.speakSequence(
                                        sign.spokenPhrase,
                                        MathOasisSpokenCatalog.PRAISE_EXCELLENT
                                    )
                                    // نبضة ذهبية + قفزة لبيب
                                    launch {
                                        signPulseAnim.snapTo(0f)
                                        signPulseAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                    }
                                    launch {
                                        labeebBounceY.animateTo(-22f, spring(stiffness = 460f))
                                        labeebBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f))
                                    }
                                    delay(1450)
                                    if (questionIndex + 1 < questions.size) {
                                        questionIndex += 1
                                    } else {
                                        val stars = when {
                                            wrongAttemptsInRound <= 1 -> 3
                                            wrongAttemptsInRound <= 3 -> 2
                                            else -> 1
                                        }
                                        engine.recordGameStarWin(
                                            gameId = MathGameId.BALANCE_SCALE,
                                            earnedStars = stars
                                        )
                                        roundFinished = true
                                    }
                                }
                            } else {
                                wrongAttemptsInRound += 1
                                wrongShakeSign = sign
                                wrongShakeTrigger += 1
                                sfxPlayer.playTry()
                                engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                            }
                        },
                        fillColor = buttonFill,
                        shadowColor = buttonShadow,
                        cornerRadius = 22.dp,
                        lipDepth = 5.dp,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        testTagValue = "balance_choice_${sign.name}"
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ComparisonSignGlyph(
                                sign = sign,
                                strokeColor = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = sign.arabicLabel,
                                fontFamily = MathTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

/**
 * رسم إشارة المقارنة هندسياً بدقة كاملة لمنع أي التباس في انعكاس Unicode Bidi:
 * - GREATER_THAN (أكبر من في RTL): الفتحة نحو اليمين (تأكل الكفة اليمنى الأكبر).
 * - LESS_THAN (أصغر من في RTL): الفتحة نحو اليسار (تأكل الكفة اليسرى الأكبر).
 * - EQUALS (يساوي): شريطا توازن متوازيان.
 */
@Composable
private fun ComparisonSignGlyph(
    sign: BalanceComparisonSign,
    strokeColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawComparisonSignPath(
            sign = sign,
            center = Offset(size.width / 2f, size.height / 2f),
            radius = min(size.width, size.height) * 0.36f,
            color = strokeColor,
            strokeWidth = min(size.width, size.height) * 0.16f
        )
    }
}

private fun DrawScope.drawComparisonSignPath(
    sign: BalanceComparisonSign,
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    when (sign) {
        BalanceComparisonSign.GREATER_THAN -> {
            // الكفة اليمنى أكبر -> الفتحة متجهة نحو اليمين
            val path = Path().apply {
                moveTo(center.x + radius * 0.72f, center.y - radius * 0.72f)
                lineTo(center.x - radius * 0.68f, center.y)
                lineTo(center.x + radius * 0.72f, center.y + radius * 0.72f)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        BalanceComparisonSign.LESS_THAN -> {
            // الكفة اليسرى أكبر -> الفتحة متجهة نحو اليسار
            val path = Path().apply {
                moveTo(center.x - radius * 0.72f, center.y - radius * 0.72f)
                lineTo(center.x + radius * 0.68f, center.y)
                lineTo(center.x - radius * 0.72f, center.y + radius * 0.72f)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        BalanceComparisonSign.EQUALS -> {
            val barHalf = radius * 0.76f
            val yGap = radius * 0.36f
            drawLine(
                color = color,
                start = Offset(center.x - barHalf, center.y - yGap),
                end = Offset(center.x + barHalf, center.y - yGap),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(center.x - barHalf, center.y + yGap),
                end = Offset(center.x + barHalf, center.y + yGap),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun GoldenBalanceScaleCanvas(
    question: BalanceScaleQuestion,
    activeLevel: MathDifficultyLevel,
    beamAngleDeg: Float,
    showHint: Boolean,
    hintPulse: Float,
    isSolved: Boolean,
    signLaunchProgress: Float,
    signPulse: Float,
    sparklePhase: Float,
    modifier: Modifier = Modifier
) {
    val tajawalTypeface = rememberMathTajawalBoldTypeface()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. خلفية مشرقة ناعمة ومنصة خشبية دافئة في الأسفل
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE0F7FA),
                    Color(0xFFFFFBEB),
                    Color(0xFFFEF3C7)
                )
            )
        )

        // غيمتان ناعمتان في السماء
        drawCircle(color = Color.White.copy(alpha = 0.65f), radius = w * 0.08f, center = Offset(w * 0.16f, h * 0.14f))
        drawCircle(color = Color.White.copy(alpha = 0.65f), radius = w * 0.06f, center = Offset(w * 0.22f, h * 0.15f))
        drawCircle(color = Color.White.copy(alpha = 0.60f), radius = w * 0.07f, center = Offset(w * 0.84f, h * 0.13f))
        drawCircle(color = Color.White.copy(alpha = 0.60f), radius = w * 0.055f, center = Offset(w * 0.78f, h * 0.14f))

        // طاولة خشبية ناعمة أسفل الميزان
        val tableTopY = h * 0.86f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE8B87D), Color(0xFFC88B4B))
            ),
            topLeft = Offset(0f, tableTopY),
            size = Size(w, h - tableTopY),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawLine(
            color = Color(0xFFFFE4B5).copy(alpha = 0.75f),
            start = Offset(0f, tableTopY + 2.dp.toPx()),
            end = Offset(w, tableTopY + 2.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )

        // 2. القاعدة والعمود الذهبي الأوسط للميزان
        val pivotX = w * 0.5f
        val pivotY = h * 0.30f
        val baseY = tableTopY + 3.dp.toPx()

        // ظل ناعم على الطاولة
        drawOval(
            color = Color(0xFF78350F).copy(alpha = 0.20f),
            topLeft = Offset(pivotX - w * 0.18f, baseY - 6.dp.toPx()),
            size = Size(w * 0.36f, 12.dp.toPx())
        )

        // قاعدة الميزان المتدرجة الذهبية
        val basePath = Path().apply {
            moveTo(pivotX - w * 0.15f, baseY)
            lineTo(pivotX - w * 0.09f, baseY - 22.dp.toPx())
            lineTo(pivotX + w * 0.09f, baseY - 22.dp.toPx())
            lineTo(pivotX + w * 0.15f, baseY)
            close()
        }
        drawPath(
            path = basePath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFB45309), Color(0xFFFBBF24), Color(0xFFFDE68A), Color(0xFFD97706)),
                startX = pivotX - w * 0.15f,
                endX = pivotX + w * 0.15f
            )
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF92400E), Color(0xFFF59E0B), Color(0xFF92400E)),
                startX = pivotX - w * 0.165f,
                endX = pivotX + w * 0.165f
            ),
            topLeft = Offset(pivotX - w * 0.165f, baseY - 8.dp.toPx()),
            size = Size(w * 0.33f, 9.dp.toPx()),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )

        // العمود الذهبي العمودي
        val pillarWidth = 14.dp.toPx()
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFB45309), Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFF92400E)),
                startX = pivotX - pillarWidth / 2f,
                endX = pivotX + pillarWidth / 2f
            ),
            topLeft = Offset(pivotX - pillarWidth / 2f, pivotY),
            size = Size(pillarWidth, baseY - pivotY - 18.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )

        // تاج زخرفي أعلى نقطة الارتكاز
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309)),
                center = Offset(pivotX - 3.dp.toPx(), pivotY - 22.dp.toPx()),
                radius = 12.dp.toPx()
            ),
            radius = 8.dp.toPx(),
            center = Offset(pivotX, pivotY - 22.dp.toPx())
        )

        // 3. العارضة الذهبية المائلة بفيزياء العزم الحقيقية
        val armLen = min(w * 0.325f, 126.dp.toPx())
        val angleRad = beamAngleDeg * (PI / 180.0)
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()

        // ملاحظة إحداثيات Canvas الفيزيائية: اليمين = +armLen، اليسار = -armLen
        val rightHook = Offset(pivotX + armLen * cosA, pivotY + armLen * sinA)
        val leftHook = Offset(pivotX - armLen * cosA, pivotY - armLen * sinA)

        // ظل العارضة الخفيف
        drawLine(
            color = Color(0xFF92400E).copy(alpha = 0.28f),
            start = Offset(leftHook.x, leftHook.y + 3.dp.toPx()),
            end = Offset(rightHook.x, rightHook.y + 3.dp.toPx()),
            strokeWidth = 10.dp.toPx(),
            cap = StrokeCap.Round
        )
        // جسم العارضة الذهبي
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFD97706), Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFD97706)),
                start = leftHook,
                end = rightHook
            ),
            start = leftHook,
            end = rightHook,
            strokeWidth = 9.dp.toPx(),
            cap = StrokeCap.Round
        )
        // لمعة علوية رفيعة على العارضة
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(leftHook.x, leftHook.y - 2.dp.toPx()),
            end = Offset(rightHook.x, rightHook.y - 2.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // حلقات تعليق السلاسل عند طرفي العارضة
        listOf(leftHook, rightHook).forEach { hook ->
            drawCircle(color = Color(0xFF92400E), radius = 6.5.dp.toPx(), center = hook)
            drawCircle(color = Color(0xFFFDE68A), radius = 4.dp.toPx(), center = hook)
        }

        // 4. السلاسل العمودية والكفتان المعلّقتان عمودياً للأسفل دائماً مهما مالت العارضة
        val chainLen = min(h * 0.32f, 88.dp.toPx())
        val panHalfW = min(w * 0.165f, 58.dp.toPx())

        val highlightRight = showHint && (question.rightPan.value >= question.leftPan.value)
        val highlightLeft = showHint && (question.leftPan.value >= question.rightPan.value)

        // الكفة اليسرى
        drawHangingBalancePan(
            hook = leftHook,
            chainLen = chainLen,
            panHalfW = panHalfW,
            operand = question.leftPan,
            activeLevel = activeLevel,
            isRightPan = false,
            isHighlightedHint = highlightLeft,
            isHeavierArrow = showHint && question.leftPan.value > question.rightPan.value,
            showEvaluatedValue = showHint || isSolved,
            hintPulse = hintPulse,
            tajawalTypeface = tajawalTypeface
        )

        // الكفة اليمنى
        drawHangingBalancePan(
            hook = rightHook,
            chainLen = chainLen,
            panHalfW = panHalfW,
            operand = question.rightPan,
            activeLevel = activeLevel,
            isRightPan = true,
            isHighlightedHint = highlightRight,
            isHeavierArrow = showHint && question.rightPan.value > question.leftPan.value,
            showEvaluatedValue = showHint || isSolved,
            hintPulse = hintPulse,
            tajawalTypeface = tajawalTypeface
        )

        // 5. ميدالية قلب الميزان (محور الارتكاز) + إطلاق شارة الإشارة الصحيحة
        val medallionRadius = 22.dp.toPx()

        // هالة نبضة ذهبية عند استقرار الإشارة الصحيحة
        if (isSolved && signPulse > 0.01f) {
            val haloAlpha = (1f - signPulse).coerceIn(0f, 1f) * 0.65f
            val haloRadius = medallionRadius * (1.15f + signPulse * 1.45f)
            drawCircle(
                color = Color(0xFFFACC15).copy(alpha = haloAlpha),
                radius = haloRadius,
                center = Offset(pivotX, pivotY),
                style = Stroke(width = 5.dp.toPx())
            )
            // 6 نجوم ذهبية صغيرة تدور حول قلب الميزان
            for (s in 0 until 6) {
                val a = (s * 60f + sparklePhase * 360f) * (PI / 180.0)
                val sx = pivotX + cos(a).toFloat() * (medallionRadius + 13.dp.toPx())
                val sy = pivotY + sin(a).toFloat() * (medallionRadius + 13.dp.toPx())
                drawCircle(
                    color = Color(0xFFF59E0B).copy(alpha = 0.78f),
                    radius = 3.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }
        }

        // قرص قلب الميزان
        drawCircle(
            color = Color(0xFF92400E),
            radius = medallionRadius + 3.dp.toPx(),
            center = Offset(pivotX, pivotY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isSolved) {
                    listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706))
                } else {
                    listOf(Color(0xFFFFFFFF), Color(0xFFFEF3C7), Color(0xFFFDE68A))
                },
                center = Offset(pivotX - 4.dp.toPx(), pivotY - 4.dp.toPx()),
                radius = medallionRadius * 1.3f
            ),
            radius = medallionRadius,
            center = Offset(pivotX, pivotY)
        )

        if (!isSolved) {
            // علامة استفهام ناعمة في قلب الميزان قبل الحل
            val qPaint = Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.parseColor("#B45309")
                textSize = 24.dp.toPx()
                textAlign = Paint.Align.CENTER
                typeface = tajawalTypeface
            }
            val fm = qPaint.fontMetrics
            val baseline = pivotY - (fm.ascent + fm.descent) / 2f
            drawContext.canvas.nativeCanvas.drawText("؟", pivotX, baseline, qPaint)
        } else {
            // شارة الإشارة تنطلق من الأسفل وتستقر في قلب الميزان
            val t = signLaunchProgress.coerceIn(0f, 1.15f)
            val startY = h * 0.88f
            val curY = startY + (pivotY - startY) * t
            val curScale = 0.82f + 0.18f * t.coerceIn(0f, 1f) + sin(signPulse * PI).toFloat() * 0.14f
            val badgeR = medallionRadius * 0.92f * curScale

            drawCircle(
                color = question.correctSign.fillColor,
                radius = badgeR,
                center = Offset(pivotX, curY)
            )
            drawCircle(
                color = Color.White,
                radius = badgeR,
                center = Offset(pivotX, curY),
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawComparisonSignPath(
                sign = question.correctSign,
                center = Offset(pivotX, curY),
                radius = badgeR * 0.56f,
                color = Color.White,
                strokeWidth = 4.2.dp.toPx()
            )
        }
    }
}

private fun DrawScope.drawHangingBalancePan(
    hook: Offset,
    chainLen: Float,
    panHalfW: Float,
    operand: BalancePanOperand,
    activeLevel: MathDifficultyLevel,
    isRightPan: Boolean,
    isHighlightedHint: Boolean,
    isHeavierArrow: Boolean,
    showEvaluatedValue: Boolean,
    hintPulse: Float,
    tajawalTypeface: android.graphics.Typeface
) {
    val panTopY = hook.y + chainLen
    val panLeftX = hook.x - panHalfW
    val panRightX = hook.x + panHalfW

    // سلاسل ذهبية رفيعة تتدلّى عمودياً من نقطة التعليق إلى حافتي الكفة
    val leftAttach = Offset(hook.x - panHalfW * 0.80f, panTopY)
    val rightAttach = Offset(hook.x + panHalfW * 0.80f, panTopY)

    listOf(leftAttach, rightAttach).forEach { attach ->
        drawLine(
            color = Color(0xFFB45309),
            start = hook,
            end = attach,
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        // حلقات دقيقة على طول السلسلة
        for (link in 1..4) {
            val f = link / 5f
            val lx = hook.x + (attach.x - hook.x) * f
            val ly = hook.y + (attach.y - hook.y) * f
            drawCircle(
                color = Color(0xFFFDE68A),
                radius = 2.dp.toPx(),
                center = Offset(lx, ly)
            )
        }
    }

    // هالة تلميح ذهبية حول الكفة الأثقل (أو الكفتين عند التساوي)
    if (isHighlightedHint) {
        val pulseAlpha = 0.28f + hintPulse * 0.42f
        drawOval(
            color = Color(0xFFFACC15).copy(alpha = pulseAlpha),
            topLeft = Offset(panLeftX - 10.dp.toPx(), panTopY - 38.dp.toPx()),
            size = Size(panHalfW * 2f + 20.dp.toPx(), 68.dp.toPx()),
            style = Stroke(width = 3.5.dp.toPx())
        )
    }

    // سهم ذهبي لطيف يشير إلى الكفة الأثقل عند طلب التلميح
    if (isHeavierArrow) {
        val arrowBounce = hintPulse * 7.dp.toPx()
        val arrowTipY = hook.y - 16.dp.toPx() + arrowBounce
        val arrowTopY = arrowTipY - 18.dp.toPx()
        drawLine(
            color = Color(0xFFD97706),
            start = Offset(hook.x, arrowTopY),
            end = Offset(hook.x, arrowTipY),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        val headPath = Path().apply {
            moveTo(hook.x - 8.dp.toPx(), arrowTipY - 8.dp.toPx())
            lineTo(hook.x, arrowTipY + 1.dp.toPx())
            lineTo(hook.x + 8.dp.toPx(), arrowTipY - 8.dp.toPx())
        }
        drawPath(
            path = headPath,
            color = Color(0xFFD97706),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // تمثيل بصري للوزن داخل الكفة
    if (activeLevel == MathDifficultyLevel.EASY) {
        // مكعبات ملونة مصفوفة بصفوف من 5 في المستوى السهل
        val count = operand.value.coerceIn(1, 15)
        val cubeSize = min(panHalfW * 0.29f, 14.5.dp.toPx())
        val gap = 2.dp.toPx()
        val cubeColors = if (isRightPan) {
            listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFF0284C7))
        } else {
            listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFF059669))
        }

        for (i in 0 until count) {
            val row = i / 5
            val col = i % 5
            val itemsInRow = min(5, count - row * 5)
            val rowWidth = itemsInRow * cubeSize + (itemsInRow - 1) * gap
            val startX = hook.x - rowWidth / 2f
            val cx = startX + col * (cubeSize + gap)
            val cy = panTopY - (row + 1) * (cubeSize + gap) + 1.dp.toPx()

            drawRoundRect(
                color = cubeColors[i % cubeColors.size],
                topLeft = Offset(cx, cy),
                size = Size(cubeSize, cubeSize),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset(cx + 1.5.dp.toPx(), cy + 1.5.dp.toPx()),
                size = Size(cubeSize * 0.45f, cubeSize * 0.25f),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.7f),
                topLeft = Offset(cx, cy),
                size = Size(cubeSize, cubeSize),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    } else {
        // أوزان ذهبية أنيقة في المتوسط والمتقدم يتناسب حجمها مع القيمة
        val sizeFactor = (operand.value.coerceIn(4, 100) / 100f)
        val weightW = panHalfW * (0.78f + sizeFactor * 0.34f)
        val weightH = 26.dp.toPx() + sizeFactor * 16.dp.toPx()
        val weightBottom = panTopY + 1.dp.toPx()
        val weightTop = weightBottom - weightH

        // مقبض الوزن العلوي
        drawCircle(
            color = Color(0xFFB45309),
            radius = 6.dp.toPx(),
            center = Offset(hook.x, weightTop - 4.dp.toPx()),
            style = Stroke(width = 2.8.dp.toPx())
        )
        // جسم الوزن الذهبي المتدرّج (شبه منحرف ناعم)
        val weightPath = Path().apply {
            moveTo(hook.x - weightW * 0.36f, weightTop)
            lineTo(hook.x + weightW * 0.36f, weightTop)
            lineTo(hook.x + weightW * 0.50f, weightBottom)
            lineTo(hook.x - weightW * 0.50f, weightBottom)
            close()
        }
        drawPath(
            path = weightPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFB45309), Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFF92400E)),
                startX = hook.x - weightW * 0.5f,
                endX = hook.x + weightW * 0.5f
            )
        )
        drawPath(
            path = weightPath,
            color = Color(0xFF78350F).copy(alpha = 0.55f),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )
    }

    // جسم الكفّة الذهبية المقوّسة
    val bowlDepth = 20.dp.toPx()
    val panPath = Path().apply {
        moveTo(panLeftX, panTopY)
        lineTo(panRightX, panTopY)
        quadraticTo(hook.x + panHalfW * 0.72f, panTopY + bowlDepth, hook.x, panTopY + bowlDepth)
        quadraticTo(hook.x - panHalfW * 0.72f, panTopY + bowlDepth, panLeftX, panTopY)
        close()
    }
    drawPath(
        path = panPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309)),
            startY = panTopY,
            endY = panTopY + bowlDepth
        )
    )
    drawLine(
        color = Color(0xFF92400E),
        start = Offset(panLeftX - 3.dp.toPx(), panTopY),
        end = Offset(panRightX + 3.dp.toPx(), panTopY),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round
    )

    // لوحة الرقم أو العملية بخط تجوال العريض أسفل الكفة مباشرة بوضوح فائق
    val badgeW = panHalfW * 1.76f
    val badgeH = 30.dp.toPx()
    val badgeTop = panTopY + bowlDepth + 4.dp.toPx()
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(hook.x - badgeW / 2f, badgeTop),
        size = Size(badgeW, badgeH),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
    )
    drawRoundRect(
        color = if (isRightPan) Color(0xFF0EA5E9) else Color(0xFF10B981),
        topLeft = Offset(hook.x - badgeW / 2f, badgeTop),
        size = Size(badgeW, badgeH),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )

    val labelPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.parseColor("#0F172A")
        textSize = if (operand.isExpression) 15.5.dp.toPx() else 19.5.dp.toPx()
        textAlign = Paint.Align.CENTER
        typeface = tajawalTypeface
    }
    val fm = labelPaint.fontMetrics
    val labelBaseline = badgeTop + badgeH / 2f - (fm.ascent + fm.descent) / 2f
    drawContext.canvas.nativeCanvas.drawText(operand.label, hook.x, labelBaseline, labelPaint)

    // إظهار ناتج العملية الحسابية داخل كبسولة ذهبية صغيرة عند طلب التلميح البصري أو بعد الحل
    if (operand.isExpression && showEvaluatedValue) {
        val pillW = 48.dp.toPx()
        val pillH = 21.dp.toPx()
        val pillTop = hook.y + 10.dp.toPx()
        drawRoundRect(
            color = Color(0xFFFACC15),
            topLeft = Offset(hook.x - pillW / 2f, pillTop),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(hook.x - pillW / 2f, pillTop),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
        val valPaint = Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#0F172A")
            textSize = 13.dp.toPx()
            textAlign = Paint.Align.CENTER
            typeface = tajawalTypeface
        }
        val vfm = valPaint.fontMetrics
        val vBase = pillTop + pillH / 2f - (vfm.ascent + vfm.descent) / 2f
        drawContext.canvas.nativeCanvas.drawText(
            "= ${operand.value.toArabicIndicDigits()}",
            hook.x,
            vBase,
            valPaint
        )
    }
}

/**
 * شريط التقدّم الموحّد لنشاطي الجزيرة 3 (5 أسئلة).
 */
@Composable
internal fun ScaleTrainProgressHeader(
    currentIndex: Int,
    totalCount: Int,
    solvedCount: Int,
    accentColor: Color,
    titleBadge: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, Color.White),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = titleBadge,
                fontFamily = MathTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp,
                color = MathWorldPalette.InkDark
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until totalCount) {
                    val done = i < solvedCount
                    val active = i == currentIndex && !done
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            done -> Color(0xFF22C55E)
                            active -> accentColor
                            else -> Color(0xFFE2E8F0)
                        },
                        modifier = Modifier.size(width = if (active) 24.dp else 12.dp, height = 10.dp)
                    ) {}
                }
            }

            Text(
                text = "${(currentIndex + 1).coerceAtMost(totalCount).toArabicIndicDigits()} / ${totalCount.toArabicIndicDigits()}",
                fontFamily = MathTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp,
                color = accentColor
            )
        }
    }
}

/**
 * بطاقة إكمال الجولة الاحتفالية لنشاطي الجزيرة 3.
 */
@Composable
internal fun ScaleTrainRoundCompleteCard(
    title: String,
    subtitle: String,
    earnedStars: Int,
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
            shape = RoundedCornerShape(30.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            border = BorderStroke(2.5.dp, MathWorldPalette.SunYellow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LabeebMascot(
                    modifier = Modifier.size(110.dp)
                )

                Text(
                    text = title,
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = MathWorldPalette.InkDark,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = subtitle,
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = MathWorldPalette.InkSoft,
                    textAlign = TextAlign.Center
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    for (s in 1..3) {
                        MathCurvedStarIcon(
                            filled = s <= earnedStars,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                MathPlayful3DButton(
                    onClick = onPlayAgain,
                    fillColor = Color(0xFF10B981),
                    shadowColor = Color(0xFF047857),
                    cornerRadius = 22.dp,
                    lipDepth = 5.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    testTagValue = "scale_train_play_again_btn"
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
                            text = "جولة جديدة ممتعة",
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
