package com.example.mathoasis

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private enum class BalloonOpKind { ADD, SUB, MUL, DIV }

private data class BalloonMathQuestion(
    val opKind: BalloonOpKind,
    val leftNum: Int,
    val rightNum: Int,
    val answerValue: Int,
    val options: List<Int>
) {
    val equationLtrText: String
        get() = when (opKind) {
            BalloonOpKind.ADD -> "${leftNum.toArabicIndicDigits()} + ${rightNum.toArabicIndicDigits()} = ؟"
            BalloonOpKind.SUB -> "${leftNum.toArabicIndicDigits()} − ${rightNum.toArabicIndicDigits()} = ؟"
            BalloonOpKind.MUL -> "${leftNum.toArabicIndicDigits()} × ${rightNum.toArabicIndicDigits()} = ؟"
            BalloonOpKind.DIV -> "${leftNum.toArabicIndicDigits()} ÷ ${rightNum.toArabicIndicDigits()} = ؟"
        }

    val solvedEquationLtrText: String
        get() = when (opKind) {
            BalloonOpKind.ADD -> "${leftNum.toArabicIndicDigits()} + ${rightNum.toArabicIndicDigits()} = ${answerValue.toArabicIndicDigits()}"
            BalloonOpKind.SUB -> "${leftNum.toArabicIndicDigits()} − ${rightNum.toArabicIndicDigits()} = ${answerValue.toArabicIndicDigits()}"
            BalloonOpKind.MUL -> "${leftNum.toArabicIndicDigits()} × ${rightNum.toArabicIndicDigits()} = ${answerValue.toArabicIndicDigits()}"
            BalloonOpKind.DIV -> "${leftNum.toArabicIndicDigits()} ÷ ${rightNum.toArabicIndicDigits()} = ${answerValue.toArabicIndicDigits()}"
        }
}

private data class FloatingBalloonState(
    val id: Int,
    val value: Int,
    val isCorrect: Boolean,
    val baseXFrac: Float,
    val yFrac: Float,
    val speedYPerSec: Float,
    val swayAmpFrac: Float,
    val swayFreq: Float,
    val swayPhase: Float,
    val fillColor: Color,
    val rimColor: Color,
    val popped: Boolean = false,
    val wrongShakeTime: Float = 0f
)

private data class BalloonBurstParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float
)

private data class BalloonShockwave(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val color: Color
)

private fun generateBalloonsRound(
    level: MathDifficultyLevel,
    seed: Int
): List<BalloonMathQuestion> {
    val rng = Random(seed * 7823 + level.ordinal * 443 + 31)
    val used = mutableSetOf<String>()

    return List(5) { idx ->
        var op = BalloonOpKind.ADD
        var a = 3
        var b = 4
        var ans = 7
        var tries = 0

        while (tries < 28) {
            tries++
            when (level) {
                MathDifficultyLevel.EASY -> {
                    op = if (idx % 2 == 0) BalloonOpKind.ADD else BalloonOpKind.SUB
                    if (op == BalloonOpKind.ADD) {
                        a = rng.nextInt(1, 7)
                        b = rng.nextInt(1, (10 - a).coerceAtLeast(2) + 1)
                        ans = a + b
                    } else {
                        a = rng.nextInt(4, 11)
                        b = rng.nextInt(1, a)
                        ans = a - b
                    }
                }

                MathDifficultyLevel.MEDIUM -> {
                    op = when (idx) {
                        0 -> BalloonOpKind.ADD
                        1 -> BalloonOpKind.MUL
                        2 -> BalloonOpKind.SUB
                        3 -> BalloonOpKind.MUL
                        else -> if (rng.nextBoolean()) BalloonOpKind.ADD else BalloonOpKind.SUB
                    }
                    when (op) {
                        BalloonOpKind.ADD -> {
                            a = rng.nextInt(6, 14)
                            b = rng.nextInt(3, (20 - a).coerceAtLeast(4) + 1)
                            ans = a + b
                        }
                        BalloonOpKind.SUB -> {
                            a = rng.nextInt(11, 21)
                            b = rng.nextInt(3, a - 1)
                            ans = a - b
                        }
                        else -> {
                            val tables = listOf(2, 3, 5)
                            a = tables[rng.nextInt(tables.size)]
                            b = rng.nextInt(2, 7)
                            ans = a * b
                        }
                    }
                }

                MathDifficultyLevel.ADVANCED -> {
                    op = if (idx % 2 == 0) BalloonOpKind.MUL else BalloonOpKind.DIV
                    if (op == BalloonOpKind.MUL) {
                        a = rng.nextInt(3, 10)
                        b = rng.nextInt(3, 10)
                        ans = a * b
                    } else {
                        b = rng.nextInt(2, 10)
                        ans = rng.nextInt(2, 10)
                        a = b * ans
                    }
                }
            }

            val key = "$op:$a:$b"
            if (ans > 0 && key !in used) {
                used.add(key)
                break
            }
        }

        val distractors = buildList {
            val spread = if (ans > 20) listOf(-4, -2, 2, 4, -5, 5, -3, 3) else listOf(-2, -1, 1, 2, 3, -3, 4)
            val candidates = spread.map { ans + it }.filter { it > 0 && it != ans }.distinct().shuffled(rng)
            addAll(candidates.take(3))
            var fallback = ans + 1
            while (size < 3) {
                if (fallback != ans && fallback !in this) add(fallback)
                fallback += 1
            }
        }

        BalloonMathQuestion(
            opKind = op,
            leftNum = a,
            rightNum = b,
            answerValue = ans,
            options = (listOf(ans) + distractors).shuffled(rng)
        )
    }
}

private fun buildInitialBalloons(
    question: BalloonMathQuestion,
    seed: Int
): List<FloatingBalloonState> {
    val rng = Random(seed * 3191 + question.answerValue * 97 + question.leftNum * 13)
    val palette = listOf(
        Color(0xFFFF6B81) to Color(0xFFBE123C),
        Color(0xFF0EA5E9) to Color(0xFF0369A1),
        Color(0xFF10B981) to Color(0xFF047857),
        Color(0xFFF59E0B) to Color(0xFFB45309)
    )
    val lanes = listOf(0.17f, 0.39f, 0.61f, 0.83f)
    val startYs = listOf(0.76f, 0.44f, 0.88f, 0.58f).shuffled(rng)

    return question.options.mapIndexed { idx, optionVal ->
        val (fill, rim) = palette[idx % palette.size]
        FloatingBalloonState(
            id = idx,
            value = optionVal,
            isCorrect = optionVal == question.answerValue,
            baseXFrac = lanes[idx % lanes.size],
            yFrac = startYs[idx % startYs.size],
            // صعود بطيء ومريح جداً لأطفال الابتدائي دون أي توتر
            speedYPerSec = 0.052f + rng.nextFloat() * 0.020f,
            swayAmpFrac = 0.032f + rng.nextFloat() * 0.016f,
            swayFreq = 1.15f + rng.nextFloat() * 0.55f,
            swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
            fillColor = fill,
            rimColor = rim
        )
    }
}

/**
 * النشاط الأول في الجزيرة 4: لعبة «مهرجان البالونات» (فيزياء الطفو والانفجار الهادئ).
 * - 4 بالونات كبيرة ملونة تطفو صعوداً ببطء مريح وتمايل جيبي لطيف مع خيوط متمايلة ولمعة بيضاء.
 * - عند وصول البالون للأعلى يعود بسلاسة من الأسفل مجدداً دون أي خسارة بسبب الوقت.
 * - عند لمس البالون الصحيح: حلقة صدمة دائرية متسعة + 18 جسيماً ملوناً بجاذبية حقيقية (math_sfx_pop).
 */
@Composable
internal fun MathBalloonsFestivalActivity(
    activeLevel: MathDifficultyLevel,
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roundSeed by remember(activeLevel) { mutableIntStateOf(1) }
    val questions = remember(activeLevel, roundSeed) {
        generateBalloonsRound(activeLevel, roundSeed)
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
    var dimmedWrongId by remember(questionIndex, roundSeed, activeLevel) { mutableStateOf<Int?>(null) }

    var balloons by remember(questionIndex, roundSeed, activeLevel) {
        mutableStateOf(buildInitialBalloons(currentQuestion, roundSeed * 19 + questionIndex))
    }
    var burstParticles by remember(questionIndex, roundSeed, activeLevel) {
        mutableStateOf<List<BalloonBurstParticle>>(emptyList())
    }
    var shockwave by remember(questionIndex, roundSeed, activeLevel) {
        mutableStateOf<BalloonShockwave?>(null)
    }
    var animTimeSec by remember(questionIndex, roundSeed, activeLevel) { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val labeebBounceY = remember(questionIndex, roundSeed, activeLevel) { Animatable(0f) }

    LaunchedEffect(questionIndex, roundSeed, activeLevel) {
        if (questionIndex == 0 && !roundFinished) {
            engine.speak(MathOasisSpokenCatalog.INSTR_POP_CORRECT_BALLOON)
        }
    }

    // حلقة فيزياء البالونات والانفجار بـ withFrameNanos (60 إطار/ثانية)
    LaunchedEffect(questionIndex, roundSeed, activeLevel, roundFinished) {
        if (roundFinished) return@LaunchedEffect
        var prevNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    animTimeSec += dt

                    balloons = balloons.map { b ->
                        if (b.popped) {
                            b
                        } else {
                            var nextY = b.yFrac - b.speedYPerSec * dt
                            if (nextY < -0.15f) {
                                // عودة سلسة من الأسفل حتى لا يخسر الطفل بسبب الوقت
                                nextY = 1.15f
                            }
                            val nextShake = (b.wrongShakeTime - dt).coerceAtLeast(0f)
                            b.copy(yFrac = nextY, wrongShakeTime = nextShake)
                        }
                    }

                    // تحديث جسيمات الانفجار الـ 18 بجاذبية حقيقية
                    if (burstParticles.isNotEmpty()) {
                        burstParticles = burstParticles.mapNotNull { p ->
                            val nextAlpha = p.alpha - dt * 1.25f
                            if (nextAlpha <= 0.02f) {
                                null
                            } else {
                                p.copy(
                                    x = p.x + p.vx * dt,
                                    y = p.y + p.vy * dt,
                                    vy = p.vy + 1.45f * dt,
                                    alpha = nextAlpha
                                )
                            }
                        }
                    }

                    // تحديث حلقة الصدمة الدائرية المتسعة
                    shockwave?.let { sw ->
                        val nextAlpha = sw.alpha - dt * 1.9f
                        shockwave = if (nextAlpha <= 0.02f) {
                            null
                        } else {
                            sw.copy(
                                radius = sw.radius + dt * 0.42f,
                                alpha = nextAlpha
                            )
                        }
                    }
                }
                prevNanos = frameNanos
            }
        }
    }

    if (roundFinished) {
        val earnedStars = when {
            wrongAttemptsInRound <= 1 -> 3
            wrongAttemptsInRound <= 3 -> 2
            else -> 1
        }
        BalloonsPuzzlesRoundCompleteCard(
            title = "بطل مهرجان البالونات!",
            subtitle = "فرقعت ${questions.size.toArabicIndicDigits()} بالونات صحيحة بمهارة وذكاء",
            earnedStars = earnedStars,
            accentFill = Color(0xFFEC4899),
            accentShadow = Color(0xFFBE185D),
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
        BalloonsPuzzlesProgressHeader(
            currentIndex = questionIndex,
            totalCount = questions.size,
            solvedCount = solvedCount,
            accentColor = Color(0xFFEC4899),
            titleBadge = "مهرجان البالونات"
        )

        // بطاقة المسألة الرياضية في الأعلى مع «لَبيب»
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
            border = BorderStroke(2.dp, Color(0xFFFBCFE8)),
            modifier = Modifier.fillMaxWidth()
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
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .graphicsLayer { translationY = labeebBounceY.value },
                        contentAlignment = Alignment.Center
                    ) {
                        LabeebMascot(modifier = Modifier.fillMaxSize())
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "فرقع البالون صاحب الناتج الصحيح",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MathWorldPalette.InkSoft
                        )
                        // معادلة واضحة بخط تجوال العريض
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSolved) Color(0xFFDCFCE7) else Color(0xFFFDF2F8),
                                border = BorderStroke(
                                    1.6.dp,
                                    if (isSolved) Color(0xFF22C55E) else Color(0xFFF472B6)
                                )
                            ) {
                                Text(
                                    text = if (isSolved) {
                                        currentQuestion.solvedEquationLtrText
                                    } else {
                                        currentQuestion.equationLtrText
                                    },
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                    color = MathWorldPalette.InkDark,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // صف أزرار الاستماع والتلميح البصري
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MathPlayful3DButton(
                        onClick = {
                            engine.speak(MathOasisSpokenCatalog.INSTR_POP_CORRECT_BALLOON)
                        },
                        fillColor = Color(0xFF0EA5E9),
                        shadowColor = Color(0xFF0369A1),
                        cornerRadius = 14.dp,
                        lipDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        testTagValue = "balloons_speak_btn"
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
                            if (dimmedWrongId == null) {
                                dimmedWrongId = balloons.firstOrNull { !it.isCorrect && !it.popped }?.id
                            }
                            engine.speak(MathOasisSpokenCatalog.INSTR_HINT)
                        },
                        fillColor = if (showHint) Color(0xFFF59E0B) else Color(0xFFFACC15),
                        shadowColor = Color(0xFFB45309),
                        cornerRadius = 14.dp,
                        lipDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        testTagValue = "balloons_hint_btn"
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

                // صف النقاط/المكعبات المساعدة عند تفعيل التلميح البصري
                if (showHint) {
                    BalloonVisualHintBar(
                        question = currentQuestion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    )
                }
            }
        }

        // ساحة السماء الاحتفالية والبالونات الطافية بـ Compose Canvas
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFE0F2FE),
            shadowElevation = 6.dp,
            border = BorderStroke(2.2.dp, Color(0xFF7DD3FC)),
            modifier = Modifier
                .fillMaxWidth()
                .height(336.dp)
                .testTag("balloons_sky_arena_canvas")
        ) {
            val tajawalTypeface = rememberMathTajawalBoldTypeface()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(questionIndex, roundSeed, activeLevel) {
                        detectTapGestures { tapOffset ->
                            if (isLocked || canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            val rx = min(w * 0.125f, 46.dp.toPx())
                            val ry = rx * 1.18f

                            val hitBalloon = balloons.firstOrNull { b ->
                                if (b.popped) return@firstOrNull false
                                val swayX = sin(animTimeSec * b.swayFreq + b.swayPhase) * b.swayAmpFrac * w
                                val cx = b.baseXFrac * w + swayX
                                val cy = b.yFrac * h
                                val dx = (tapOffset.x - cx) / (rx * 1.28f)
                                val dy = (tapOffset.y - cy) / (ry * 1.28f)
                                (dx * dx + dy * dy) <= 1.0f
                            } ?: return@detectTapGestures

                            if (hitBalloon.isCorrect) {
                                isLocked = true
                                isSolved = true
                                solvedCount += 1
                                sfxPlayer.playPop()
                                onCelebrateConfetti()

                                val swayX = sin(animTimeSec * hitBalloon.swayFreq + hitBalloon.swayPhase) * hitBalloon.swayAmpFrac
                                val popX = (hitBalloon.baseXFrac + swayX).coerceIn(0.08f, 0.92f)
                                val popY = hitBalloon.yFrac.coerceIn(0.10f, 0.90f)

                                // إخفاء البالون وإطلاق حلقة صدمة دائرية + 18 جسيماً ملوناً بجاذبية حقيقية
                                balloons = balloons.map { if (it.id == hitBalloon.id) it.copy(popped = true) else it }
                                shockwave = BalloonShockwave(
                                    x = popX,
                                    y = popY,
                                    radius = 0.05f,
                                    alpha = 0.95f,
                                    color = hitBalloon.fillColor
                                )
                                val particlePalette = listOf(
                                    hitBalloon.fillColor,
                                    Color(0xFFFACC15),
                                    Color(0xFFFFFFFF),
                                    Color(0xFF38BDF8),
                                    Color(0xFF34D399)
                                )
                                val rng = Random(questionIndex * 911 + hitBalloon.value * 37)
                                burstParticles = List(18) { i ->
                                    val angle = (i * (2.0 * PI / 18.0)) + (rng.nextDouble() - 0.5) * 0.25
                                    val speed = 0.34f + rng.nextFloat() * 0.38f
                                    BalloonBurstParticle(
                                        x = popX,
                                        y = popY,
                                        vx = (cos(angle) * speed).toFloat(),
                                        vy = (sin(angle) * speed).toFloat() - 0.16f,
                                        radius = 4.5f + rng.nextFloat() * 4.5f,
                                        color = particlePalette[i % particlePalette.size],
                                        alpha = 1f
                                    )
                                }

                                scope.launch {
                                    launch {
                                        labeebBounceY.animateTo(-20f, spring(stiffness = 460f))
                                        labeebBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f))
                                    }
                                    delay(220)
                                    sfxPlayer.playWin()
                                    engine.speak(MathOasisSpokenCatalog.PRAISE_EXCELLENT)
                                    delay(1150)
                                    if (questionIndex + 1 < questions.size) {
                                        questionIndex += 1
                                    } else {
                                        val stars = when {
                                            wrongAttemptsInRound <= 1 -> 3
                                            wrongAttemptsInRound <= 3 -> 2
                                            else -> 1
                                        }
                                        engine.recordGameStarWin(
                                            gameId = MathGameId.MATH_BALLOONS,
                                            earnedStars = stars
                                        )
                                        roundFinished = true
                                    }
                                }
                            } else {
                                wrongAttemptsInRound += 1
                                balloons = balloons.map {
                                    if (it.id == hitBalloon.id) it.copy(wrongShakeTime = 0.45f) else it
                                }
                                sfxPlayer.playTry()
                                engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 1. سماء احتفالية صافية
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF38BDF8),
                                Color(0xFF7DD3FC),
                                Color(0xFFE0F2FE),
                                Color(0xFFF0FDF4)
                            )
                        )
                    )

                    // غيوم ناعمة تتحرك بهدوء
                    val cloudDrift = (animTimeSec * 8f) % (w + 120f)
                    drawSoftSkyCloud(Offset((w * 0.18f + cloudDrift * 0.35f) % (w + 80f) - 40f, h * 0.16f), 22.dp.toPx())
                    drawSoftSkyCloud(Offset((w * 0.72f + cloudDrift * 0.22f) % (w + 90f) - 45f, h * 0.28f), 26.dp.toPx())
                    drawSoftSkyCloud(Offset((w * 0.46f + cloudDrift * 0.16f) % (w + 80f) - 40f, h * 0.62f), 19.dp.toPx())

                    // زينة مثلثات مهرجان ناعمة أعلى السماء
                    drawFestivalBunting(w = w, topY = 4.dp.toPx())

                    // حافة عشب خضراء ناعمة في الأسفل
                    val grassPath = Path().apply {
                        moveTo(0f, h * 0.93f)
                        quadraticTo(w * 0.25f, h * 0.87f, w * 0.52f, h * 0.92f)
                        quadraticTo(w * 0.80f, h * 0.88f, w, h * 0.93f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = grassPath, color = Color(0xFF4ADE80))

                    // 2. رسم البالونات الطافية الـ 4
                    val rx = min(w * 0.125f, 44.dp.toPx())
                    val ry = rx * 1.18f

                    balloons.forEach { b ->
                        if (b.popped) return@forEach
                        val swayX = sin(animTimeSec * b.swayFreq + b.swayPhase) * b.swayAmpFrac * w
                        val shakeX = if (b.wrongShakeTime > 0f) {
                            sin(b.wrongShakeTime * 42f) * 11.dp.toPx() * (b.wrongShakeTime / 0.45f)
                        } else {
                            0f
                        }
                        val cx = b.baseXFrac * w + swayX + shakeX
                        val cy = b.yFrac * h
                        val isDimmed = showHint && dimmedWrongId == b.id
                        val alpha = if (isDimmed) 0.34f else 1f

                        drawGlossyBalloon(
                            center = Offset(cx, cy),
                            rx = rx,
                            ry = ry,
                            fillColor = b.fillColor.copy(alpha = alpha),
                            rimColor = b.rimColor.copy(alpha = alpha),
                            label = b.value.toArabicIndicDigits(),
                            stringPhase = animTimeSec * 2.8f + b.swayPhase,
                            alpha = alpha,
                            tajawalTypeface = tajawalTypeface
                        )
                    }

                    // 3. حلقة الصدمة الدائرية المتسعة عند الانفجار
                    shockwave?.let { sw ->
                        val swCenter = Offset(sw.x * w, sw.y * h)
                        val swR = sw.radius * min(w, h)
                        drawCircle(
                            color = sw.color.copy(alpha = sw.alpha),
                            radius = swR,
                            center = swCenter,
                            style = Stroke(width = 5.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = sw.alpha * 0.85f),
                            radius = swR * 0.72f,
                            center = swCenter,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }

                    // 4. الجسيمات الـ 18 الملونة المتطايرة بجاذبية حقيقية
                    burstParticles.forEach { p ->
                        drawCircle(
                            color = p.color.copy(alpha = p.alpha),
                            radius = p.radius.dp.toPx(),
                            center = Offset(p.x * w, p.y * h)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BalloonVisualHintBar(
    question: BalloonMathQuestion,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = Color(0xFFFFFBEB),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFFCD34D),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )

        val dotR = min(h * 0.28f, 7.dp.toPx())
        when (question.opKind) {
            BalloonOpKind.ADD -> {
                val total = (question.leftNum + question.rightNum).coerceAtMost(20)
                val step = min(dotR * 2.55f, (w - 24.dp.toPx()) / total.coerceAtLeast(1))
                val startX = w / 2f - ((total - 1) * step) / 2f
                for (i in 0 until total) {
                    val col = if (i < question.leftNum) Color(0xFF0EA5E9) else Color(0xFF10B981)
                    drawCircle(color = col, radius = dotR * 0.92f, center = Offset(startX + i * step, h / 2f))
                }
            }
            BalloonOpKind.SUB -> {
                val total = question.leftNum.coerceAtMost(20)
                val keep = question.answerValue.coerceAtLeast(0)
                val step = min(dotR * 2.55f, (w - 24.dp.toPx()) / total.coerceAtLeast(1))
                val startX = w / 2f - ((total - 1) * step) / 2f
                for (i in 0 until total) {
                    val cx = startX + i * step
                    if (i < keep) {
                        drawCircle(color = Color(0xFF10B981), radius = dotR * 0.92f, center = Offset(cx, h / 2f))
                    } else {
                        drawCircle(color = Color(0xFFCBD5E1), radius = dotR * 0.85f, center = Offset(cx, h / 2f))
                        drawLine(
                            color = Color(0xFFEF4444),
                            start = Offset(cx - dotR * 0.6f, h / 2f - dotR * 0.6f),
                            end = Offset(cx + dotR * 0.6f, h / 2f + dotR * 0.6f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            BalloonOpKind.MUL, BalloonOpKind.DIV -> {
                // إظهار مجموعات ملونة متساوية تمثّل الضرب أو القسمة بوضوح بصري
                val groups = if (question.opKind == BalloonOpKind.MUL) question.leftNum.coerceAtMost(8) else question.rightNum.coerceAtMost(8)
                val pillW = min(32.dp.toPx(), (w - 20.dp.toPx()) / groups.coerceAtLeast(1) - 4.dp.toPx())
                val totalW = groups * pillW + (groups - 1) * 4.dp.toPx()
                val startX = w / 2f - totalW / 2f
                val groupColors = listOf(Color(0xFF0EA5E9), Color(0xFFEC4899), Color(0xFF10B981), Color(0xFF8B5CF6))
                for (g in 0 until groups) {
                    val gx = startX + g * (pillW + 4.dp.toPx())
                    drawRoundRect(
                        color = groupColors[g % groupColors.size].copy(alpha = 0.25f),
                        topLeft = Offset(gx, h * 0.20f),
                        size = Size(pillW, h * 0.60f),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    drawRoundRect(
                        color = groupColors[g % groupColors.size],
                        topLeft = Offset(gx, h * 0.20f),
                        size = Size(pillW, h * 0.60f),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSoftSkyCloud(center: Offset, r: Float) {
    drawCircle(color = Color.White.copy(alpha = 0.78f), radius = r, center = center)
    drawCircle(color = Color.White.copy(alpha = 0.78f), radius = r * 0.76f, center = Offset(center.x - r * 0.78f, center.y + r * 0.16f))
    drawCircle(color = Color.White.copy(alpha = 0.78f), radius = r * 0.72f, center = Offset(center.x + r * 0.80f, center.y + r * 0.18f))
}

private fun DrawScope.drawFestivalBunting(w: Float, topY: Float) {
    val flagColors = listOf(Color(0xFFFF6B81), Color(0xFFFACC15), Color(0xFF14B8A6), Color(0xFF8B5CF6), Color(0xFFFF7A59))
    val ropePath = Path().apply {
        moveTo(0f, topY)
        quadraticTo(w * 0.5f, topY + 20.dp.toPx(), w, topY)
    }
    drawPath(path = ropePath, color = Color.White.copy(alpha = 0.8f), style = Stroke(width = 2.dp.toPx()))

    val count = 9
    for (i in 0 until count) {
        val t1 = (i + 0.12f) / count
        val t2 = (i + 0.88f) / count
        val tm = (t1 + t2) / 2f
        val x1 = w * t1
        val x2 = w * t2
        val xm = w * tm
        val sag1 = 4f * t1 * (1f - t1) * 10.dp.toPx()
        val sag2 = 4f * t2 * (1f - t2) * 10.dp.toPx()
        val sagM = 4f * tm * (1f - tm) * 10.dp.toPx()

        val tri = Path().apply {
            moveTo(x1, topY + sag1)
            lineTo(x2, topY + sag2)
            lineTo(xm, topY + sagM + 14.dp.toPx())
            close()
        }
        drawPath(path = tri, color = flagColors[i % flagColors.size].copy(alpha = 0.85f))
    }
}

private fun DrawScope.drawGlossyBalloon(
    center: Offset,
    rx: Float,
    ry: Float,
    fillColor: Color,
    rimColor: Color,
    label: String,
    stringPhase: Float,
    alpha: Float,
    tajawalTypeface: android.graphics.Typeface
) {
    // 1. الخيط المتمايل أسفل البالون
    val knotY = center.y + ry + 3.dp.toPx()
    val stringLen = ry * 0.92f
    val sway1 = sin(stringPhase) * 8.dp.toPx()
    val sway2 = cos(stringPhase * 0.85f) * 10.dp.toPx()
    val stringPath = Path().apply {
        moveTo(center.x, knotY)
        cubicTo(
            center.x + sway1, knotY + stringLen * 0.35f,
            center.x - sway2, knotY + stringLen * 0.72f,
            center.x + sway1 * 0.5f, knotY + stringLen
        )
    }
    drawPath(
        path = stringPath,
        color = Color(0xFF475569).copy(alpha = 0.65f * alpha),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )

    // 2. عقدة البالون السفلية
    val knotPath = Path().apply {
        moveTo(center.x, center.y + ry - 2.dp.toPx())
        lineTo(center.x - 6.dp.toPx(), knotY + 5.dp.toPx())
        lineTo(center.x + 6.dp.toPx(), knotY + 5.dp.toPx())
        close()
    }
    drawPath(path = knotPath, color = rimColor)

    // 3. جسم البالون البيضاوي المتدرّج
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.35f * alpha),
                fillColor,
                rimColor
            ),
            center = Offset(center.x - rx * 0.28f, center.y - ry * 0.30f),
            radius = ry * 1.35f
        ),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.55f * alpha),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 2.dp.toPx())
    )

    // 4. لمعة بيضاء لامعة على جسم البالون
    drawOval(
        color = Color.White.copy(alpha = 0.52f * alpha),
        topLeft = Offset(center.x - rx * 0.64f, center.y - ry * 0.66f),
        size = Size(rx * 0.36f, ry * 0.44f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.65f * alpha),
        radius = rx * 0.11f,
        center = Offset(center.x - rx * 0.54f, center.y - ry * 0.14f)
    )

    // 5. رقم الإجابة بخط تجوال العريض في قلب البالون
    val textPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.argb((255 * alpha).toInt().coerceIn(0, 255), 255, 255, 255)
        textSize = if (label.length >= 3) rx * 0.68f else rx * 0.84f
        textAlign = Paint.Align.CENTER
        typeface = tajawalTypeface
        setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb((120 * alpha).toInt(), 15, 23, 42))
    }
    val fm = textPaint.fontMetrics
    val baseline = center.y - (fm.ascent + fm.descent) / 2f
    drawContext.canvas.nativeCanvas.drawText(label, center.x, baseline, textPaint)
}

/**
 * شريط التقدّم الموحّد لنشاطي الجزيرة 4.
 */
@Composable
internal fun BalloonsPuzzlesProgressHeader(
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
                        modifier = Modifier.size(width = if (active) 22.dp else 10.dp, height = 10.dp)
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
 * بطاقة إكمال الجولة الاحتفالية لنشاطي الجزيرة 4.
 */
@Composable
internal fun BalloonsPuzzlesRoundCompleteCard(
    title: String,
    subtitle: String,
    earnedStars: Int,
    accentFill: Color,
    accentShadow: Color,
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
                LabeebMascot(modifier = Modifier.size(110.dp))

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
                    fillColor = accentFill,
                    shadowColor = accentShadow,
                    cornerRadius = 22.dp,
                    lipDepth = 5.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    testTagValue = "balloons_puzzles_play_again_btn"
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
