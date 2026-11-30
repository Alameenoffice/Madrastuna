package com.example.mathoasis

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class BridgeJumpQuestion(
    val isAddition: Boolean,
    val startValue: Int,
    val deltaValue: Int,
    val stepUnit: Int,
    val minTick: Int,
    val tickCount: Int,
    val options: List<Int>
) {
    val answerValue: Int
        get() = if (isAddition) startValue + deltaValue else startValue - deltaValue
    val jumpCount: Int
        get() = (deltaValue / stepUnit).coerceAtLeast(1)
    val startSlotIndex: Int
        get() = ((startValue - minTick) / stepUnit).coerceIn(0, tickCount - 1)
    val answerSlotIndex: Int
        get() = ((answerValue - minTick) / stepUnit).coerceIn(0, tickCount - 1)
}

private fun generateBridgeJumpRound(
    level: MathDifficultyLevel,
    seed: Int
): List<BridgeJumpQuestion> {
    val rng = Random(seed * 7331 + level.ordinal * 521 + 29)
    val ops = listOf(true, false, true, false, true)
    val used = mutableSetOf<String>()

    return ops.mapIndexed { idx, isAdd ->
        var minTick = 0
        var stepUnit = 1
        val tickCount = 11
        var startVal = 2
        var deltaVal = 3

        var tries = 0
        while (tries < 24) {
            tries++
            when (level) {
                MathDifficultyLevel.EASY -> {
                    minTick = 0
                    stepUnit = 1
                    if (isAdd) {
                        startVal = rng.nextInt(1, 7)
                        val maxJumps = (10 - startVal).coerceIn(2, 5)
                        deltaVal = rng.nextInt(2, maxJumps + 1)
                    } else {
                        startVal = rng.nextInt(5, 11)
                        val maxJumps = (startVal - 1).coerceIn(2, 5)
                        deltaVal = rng.nextInt(2, maxJumps + 1)
                    }
                }
                MathDifficultyLevel.MEDIUM -> {
                    stepUnit = 1
                    minTick = listOf(6, 8, 10).random(rng)
                    val maxTick = minTick + 10
                    if (isAdd) {
                        startVal = rng.nextInt(minTick + 1, minTick + 6)
                        val maxJumps = (maxTick - startVal).coerceIn(2, 5)
                        deltaVal = rng.nextInt(2, maxJumps + 1)
                    } else {
                        startVal = rng.nextInt(minTick + 5, maxTick + 1)
                        val maxJumps = (startVal - minTick - 1).coerceIn(2, 5)
                        deltaVal = rng.nextInt(2, maxJumps + 1)
                    }
                }
                MathDifficultyLevel.ADVANCED -> {
                    // قفزات عشرات (0..100) أو خمسات (0..50)
                    val useFives = idx % 2 == 1
                    stepUnit = if (useFives) 5 else 10
                    minTick = 0
                    val maxTick = minTick + 10 * stepUnit
                    if (isAdd) {
                        val startSlot = rng.nextInt(1, 6)
                        val jumps = rng.nextInt(2, (10 - startSlot).coerceIn(2, 5) + 1)
                        startVal = startSlot * stepUnit
                        deltaVal = jumps * stepUnit
                    } else {
                        val startSlot = rng.nextInt(5, 11)
                        val jumps = rng.nextInt(2, (startSlot - 1).coerceIn(2, 5) + 1)
                        startVal = startSlot * stepUnit
                        deltaVal = jumps * stepUnit
                    }
                    if (startVal > maxTick) startVal = maxTick
                }
            }
            if (used.add("${isAdd}_${startVal}_${deltaVal}")) break
        }

        val answer = if (isAdd) startVal + deltaVal else startVal - deltaVal
        val maxTick = minTick + (tickCount - 1) * stepUnit
        val distractors = mutableSetOf<Int>()
        for (off in listOf(-2, -1, 1, 2, 3, -3).shuffled(rng)) {
            val cand = answer + off * stepUnit
            if (cand in minTick..maxTick && cand != answer) {
                distractors.add(cand)
            }
            if (distractors.size == 2) break
        }
        while (distractors.size < 2) {
            val cand = minTick + rng.nextInt(0, tickCount) * stepUnit
            if (cand != answer) distractors.add(cand)
        }

        BridgeJumpQuestion(
            isAddition = isAdd,
            startValue = startVal,
            deltaValue = deltaVal,
            stepUnit = stepUnit,
            minTick = minTick,
            tickCount = tickCount,
            options = (distractors.toList() + answer).shuffled(rng)
        )
    }
}

@Composable
internal fun MathNumberLineBridgeActivity(
    activeLevel: MathDifficultyLevel,
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roundSeed by remember(activeLevel) { mutableIntStateOf(1) }
    val questions = remember(activeLevel, roundSeed) {
        generateBridgeJumpRound(activeLevel, roundSeed)
    }
    var questionIndex by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var roundCompleted by remember(activeLevel, roundSeed) { mutableStateOf(false) }

    val currentQ = questions[questionIndex.coerceIn(0, questions.lastIndex)]

    // حالة قفز «لَبيب» فوق أحجار الجسر
    var currentSlotFloat by remember(questionIndex, activeLevel, roundSeed) {
        mutableFloatStateOf(currentQ.startSlotIndex.toFloat())
    }
    var activeHopProgress by remember(questionIndex, activeLevel, roundSeed) {
        mutableFloatStateOf(0f)
    }
    var completedJumpsCount by remember(questionIndex, activeLevel, roundSeed) {
        mutableIntStateOf(0)
    }
    var isJumping by remember(questionIndex, activeLevel, roundSeed) {
        mutableStateOf(false)
    }
    var questionSolved by remember(questionIndex, activeLevel, roundSeed) {
        mutableStateOf(false)
    }

    // انضغاط وتمدّد Squash & Stretch عند كل هبوط لـ «لَبيب»
    val labeebSquashY = remember(questionIndex, activeLevel, roundSeed) { Animatable(1f) }
    val shakeAnims = remember(questionIndex, activeLevel, roundSeed) { List(3) { Animatable(0f) } }

    // تلميح بصري: رسم أقواس القفزات المتقطّعة المضيئة بالتتابع
    var hintArcsRevealed by remember(questionIndex, activeLevel, roundSeed) { mutableIntStateOf(0) }
    var isHintRunning by remember(questionIndex, activeLevel, roundSeed) { mutableStateOf(false) }

    val directionLabel = if (currentQ.isAddition) "للأمام" else "للخلف"
    val jumpUnitSuffix = if (currentQ.stepUnit > 1) " (كل قفزة ${currentQ.stepUnit.toArabicIndicDigits()})" else ""
    var labeebMessage by remember(questionIndex, activeLevel, roundSeed) {
        mutableStateOf(
            "اقفز ${currentQ.jumpCount.toArabicIndicDigits()} قفزات $directionLabel$jumpUnitSuffix"
        )
    }

    val scope = rememberCoroutineScope()
    val tajawalBoldTypeface = rememberMathTajawalBoldTypeface()

    // حركة أمواج النهر الفيروزي الهادئة تحت الجسر
    val infinite = rememberInfiniteTransition(label = "bridge_river_waves")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "river_wave_phase"
    )

    LaunchedEffect(activeLevel, roundSeed) {
        engine.speak(MathOasisSpokenCatalog.INSTR_JUMP_NUMBER_LINE)
    }

    if (roundCompleted) {
        AddSubtractRoundCompleteCard(
            activityTitle = "جسر القفز",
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
        // 1) شريط التقدّم (5 أسئلة)
        AddSubtractProgressHeader(
            questionIndex = questionIndex,
            questionSolved = questionSolved
        )

        // 2) بطاقة المعادلة والتوجيه العلوي
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
            border = BorderStroke(2.dp, if (questionSolved) Color(0xFF34D399) else Color(0xFF7DD3FC)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = labeebMessage,
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = if (questionSolved) Color(0xFF047857) else MathWorldPalette.InkSoft
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (questionSolved) Color(0xFFECFDF5) else Color(0xFFF0F9FF),
                            border = BorderStroke(
                                1.6.dp,
                                if (questionSolved) Color(0xFF10B981) else Color(0xFF38BDF8)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = currentQ.startValue.toArabicIndicDigits(),
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 23.sp,
                                    color = Color(0xFF0F766E)
                                )
                                Text(
                                    text = if (currentQ.isAddition) "+" else "−",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 23.sp,
                                    color = if (currentQ.isAddition) Color(0xFF059669) else Color(0xFFEA580C)
                                )
                                Text(
                                    text = currentQ.deltaValue.toArabicIndicDigits(),
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 23.sp,
                                    color = if (currentQ.isAddition) Color(0xFF0284C7) else Color(0xFFEA580C)
                                )
                                Text(
                                    text = "=",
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
                            }
                        }
                    }
                }
                MathPlayful3DButton(
                    onClick = { engine.speak(MathOasisSpokenCatalog.INSTR_JUMP_NUMBER_LINE) },
                    fillColor = Color(0xFF0EA5E9),
                    shadowColor = Color(0xFF0369A1),
                    cornerRadius = 14.dp,
                    lipDepth = 3.dp,
                    contentPadding = PaddingValues(10.dp),
                    testTagValue = "bridge_jump_speak_btn"
                ) {
                    Math3DSpeakerWaveIcon(
                        active = true,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 3) مشهد جسر القفز المرقّم فوق النهر الفيروزي مع شخصية «لَبيب» القافزة بفيزياء sin(t * PI)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFCCFBF1),
            shadowElevation = 6.dp,
            border = BorderStroke(3.dp, Color(0xFF38BDF8)),
            modifier = Modifier
                .fillMaxWidth()
                .height(244.dp)
                .testTag("bridge_jump_stage_canvas")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val stageW = with(density) { maxWidth.toPx() }
                val stageH = with(density) { maxHeight.toPx() }
                val padX = stageW * 0.065f
                val usableW = (stageW - padX * 2f).coerceAtLeast(1f)
                val stepPx = usableW / (currentQ.tickCount - 1).coerceAtLeast(1)
                val bridgeY = stageH * 0.65f
                val jumpArcPeakH = stageH * 0.25f

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // السماء والنهر الفيروزي المتماوج وضفتا العشب
                    drawTurquoiseRiverBridgeScene(w, h, bridgeY, wavePhase)

                    val dirSign = if (currentQ.isAddition) 1 else -1

                    // أقواس التلميح البصري المتقطّعة المضيئة
                    if (hintArcsRevealed > 0 && completedJumpsCount == 0) {
                        for (hIdx in 0 until hintArcsRevealed) {
                            val fromSlot = currentQ.startSlotIndex + hIdx * dirSign
                            val toSlot = fromSlot + dirSign
                            if (fromSlot in 0 until currentQ.tickCount && toSlot in 0 until currentQ.tickCount) {
                                val x1 = padX + fromSlot * stepPx
                                val x2 = padX + toSlot * stepPx
                                drawJumpArcCurve(
                                    x1 = x1,
                                    x2 = x2,
                                    baseY = bridgeY - 18f,
                                    peakH = jumpArcPeakH * 0.90f,
                                    color = Color(0xFFF59E0B),
                                    dashed = true,
                                    hopNumber = hIdx + 1,
                                    digitTypeface = tajawalBoldTypeface
                                )
                            }
                        }
                    }

                    // أقواس القفزات الملوّنة المضيئة المكتملة خلف «لَبيب»
                    val arcColors = listOf(
                        Color(0xFF10B981),
                        Color(0xFF0EA5E9),
                        Color(0xFFF59E0B),
                        Color(0xFFEC4899),
                        Color(0xFF8B5CF6)
                    )
                    for (jIdx in 0 until completedJumpsCount) {
                        val fromSlot = currentQ.startSlotIndex + jIdx * dirSign
                        val toSlot = fromSlot + dirSign
                        if (fromSlot in 0 until currentQ.tickCount && toSlot in 0 until currentQ.tickCount) {
                            drawJumpArcCurve(
                                x1 = padX + fromSlot * stepPx,
                                x2 = padX + toSlot * stepPx,
                                baseY = bridgeY - 18f,
                                peakH = jumpArcPeakH * 0.92f,
                                color = arcColors[jIdx % arcColors.size],
                                dashed = false,
                                hopNumber = jIdx + 1,
                                digitTypeface = tajawalBoldTypeface
                            )
                        }
                    }

                    // أحجار الجسر المرقّمة بخط تجوال العريض
                    val stoneW = (stepPx * 0.84f).coerceIn(22f, 44f)
                    val stoneH = (stageH * 0.14f).coerceIn(26f, 38f)
                    for (i in 0 until currentQ.tickCount) {
                        val tickVal = currentQ.minTick + i * currentQ.stepUnit
                        val sx = padX + i * stepPx
                        val isStart = i == currentQ.startSlotIndex
                        val isSolvedAnswer = questionSolved && i == currentQ.answerSlotIndex
                        val isCurrentUnderFoot = i == currentSlotFloat.toInt() && isJumping

                        val fillColor = when {
                            isSolvedAnswer -> Color(0xFFFACC15)
                            isStart -> Color(0xFF14B8A6)
                            isCurrentUnderFoot -> Color(0xFF38BDF8)
                            else -> Color(0xFFFFFBEB)
                        }
                        val borderColor = when {
                            isSolvedAnswer -> Color(0xFFD97706)
                            isStart -> Color(0xFF0F766E)
                            else -> Color(0xFFD99B52)
                        }

                        // عمود خشبي صغير أسفل الحجر في النهر
                        drawRoundRect(
                            color = Color(0xFF9A5B2C),
                            topLeft = Offset(sx - stoneW * 0.16f, bridgeY + stoneH * 0.35f),
                            size = Size(stoneW * 0.32f, h * 0.24f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        // جسم الحجر ثلاثي الأبعاد
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(sx - stoneW * 0.5f, bridgeY - stoneH * 0.42f + 4f),
                            size = Size(stoneW, stoneH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(sx - stoneW * 0.5f, bridgeY - stoneH * 0.46f),
                            size = Size(stoneW, stoneH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(sx - stoneW * 0.5f, bridgeY - stoneH * 0.46f),
                            size = Size(stoneW, stoneH),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = Stroke(width = 2.2f)
                        )

                        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            typeface = tajawalBoldTypeface
                            textSize = (stoneW * 0.50f).coerceIn(13f, 20f)
                            textAlign = Paint.Align.CENTER
                            color = if (isStart && !isSolvedAnswer) {
                                android.graphics.Color.WHITE
                            } else {
                                android.graphics.Color.rgb(15, 47, 40)
                            }
                            isFakeBoldText = true
                        }
                        val fm = numPaint.fontMetrics
                        val baseline = (bridgeY + 1f) - (fm.ascent + fm.descent) * 0.50f
                        drawContext.canvas.nativeCanvas.drawText(
                            tickVal.toArabicIndicDigits(),
                            sx,
                            baseline,
                            numPaint
                        )
                    }
                }

                // «لَبيب» يقف ويقفز فعلياً من حجر لآخر بفيزياء sin(t * PI) + Squash & Stretch
                val labeebDp = 54.dp
                val labeebPx = with(density) { labeebDp.toPx() }
                val labeebCenterX = padX + currentSlotFloat * stepPx
                val parabolicLiftY = sin(activeHopProgress.toDouble() * PI).toFloat() * jumpArcPeakH
                val labeebBaseBottomY = bridgeY - stageH * 0.065f
                val squashY = labeebSquashY.value
                val stretchX = 1f + (1f - squashY) * 0.65f

                LabeebMascot(
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .size(labeebDp)
                        .graphicsLayer {
                            translationX = labeebCenterX - labeebPx * 0.5f
                            translationY = labeebBaseBottomY - labeebPx - parabolicLiftY
                            scaleX = stretchX
                            scaleY = squashY
                        }
                        .testTag("bridge_labeeb_jumper"),
                    enableBreathing = !isJumping
                )
            }
        }

        // 4) زر «تلميح بصري» لرسم أقواس القفزات المتقطّعة قبل الإجابة
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            MathPlayful3DButton(
                onClick = {
                    if (isJumping || questionSolved || isHintRunning) return@MathPlayful3DButton
                    isHintRunning = true
                    hintArcsRevealed = 0
                    engine.speak(MathOasisSpokenCatalog.INSTR_HINT)
                    scope.launch {
                        for (k in 1..currentQ.jumpCount) {
                            hintArcsRevealed = k
                            engine.playTapPop()
                            delay(260L)
                        }
                        isHintRunning = false
                    }
                },
                fillColor = Color(0xFFFEF3C7),
                shadowColor = Color(0xFFD97706),
                cornerRadius = 18.dp,
                lipDepth = 3.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                testTagValue = "bridge_jump_hint_btn"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Math3DLightbulbHintIcon(
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "تلميح بصري (أقواس القفز)",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color(0xFF92400E)
                    )
                }
            }
        }

        // 5) 3 أزرار اختيارات كبيرة ثلاثية الأبعاد (bottom rim = 4.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val palettes = listOf(
                Pair(Color(0xFF0EA5E9), Color(0xFF0369A1)),
                Pair(Color(0xFF14B8A6), Color(0xFF0F766E)),
                Pair(Color(0xFF8B5CF6), Color(0xFF6D28D9))
            )
            currentQ.options.forEachIndexed { btnIdx, optValue ->
                val (fillC, shadowC) = palettes[btnIdx % palettes.size]
                val isCorrectChoice = optValue == currentQ.answerValue

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { translationX = shakeAnims[btnIdx].value }
                ) {
                    MathPlayful3DButton(
                        onClick = {
                            if (isJumping || questionSolved) return@MathPlayful3DButton
                            if (isCorrectChoice) {
                                isJumping = true
                                hintArcsRevealed = 0
                                labeebMessage = "هيا نقفز مع لَبيب على الجسر!"
                                scope.launch {
                                    val dirSign = if (currentQ.isAddition) 1f else -1f
                                    val hopAnim = Animatable(0f)

                                    for (hop in 0 until currentQ.jumpCount) {
                                        val startSlot = currentQ.startSlotIndex + hop * dirSign
                                        val nextSlot = startSlot + dirSign

                                        hopAnim.snapTo(0f)
                                        hopAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 330, easing = LinearEasing)
                                        ) {
                                            activeHopProgress = value
                                            currentSlotFloat = startSlot + (nextSlot - startSlot) * value
                                        }
                                        activeHopProgress = 0f
                                        currentSlotFloat = nextSlot
                                        completedJumpsCount = hop + 1
                                        sfxPlayer.playJump()

                                        // انضغاط وتمدّد Squash & Stretch لحظة الهبوط على الحجر
                                        labeebSquashY.snapTo(0.76f)
                                        labeebSquashY.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }

                                    isJumping = false
                                    questionSolved = true
                                    val opSign = if (currentQ.isAddition) "+" else "−"
                                    labeebMessage = "أحسنت يا بطل! ${currentQ.startValue.toArabicIndicDigits()} $opSign ${currentQ.deltaValue.toArabicIndicDigits()} = ${currentQ.answerValue.toArabicIndicDigits()}"
                                    sfxPlayer.playWin()
                                    engine.playEncouragement(true)
                                    onCelebrateConfetti()

                                    delay(1450L)
                                    if (questionIndex + 1 < questions.size) {
                                        questionIndex += 1
                                    } else {
                                        engine.recordGameStarWin(MathGameId.NUMBER_LINE, earnedStars = 3)
                                        roundCompleted = true
                                    }
                                }
                            } else {
                                sfxPlayer.playTry()
                                engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                                labeebMessage = "حاول مرة أخرى يا بطل! اضغط تلميح بصري لتتبع القفزات"
                                scope.launch {
                                    val shake = shakeAnims[btnIdx]
                                    shake.snapTo(0f)
                                    for (dx in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) {
                                        shake.animateTo(dx, tween(45))
                                    }
                                }
                            }
                        },
                        fillColor = if (questionSolved && isCorrectChoice) Color(0xFF10B981) else fillC,
                        shadowColor = if (questionSolved && isCorrectChoice) Color(0xFF047857) else shadowC,
                        cornerRadius = 20.dp,
                        lipDepth = 4.dp,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        testTagValue = "bridge_jump_option_$btnIdx",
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

private fun DrawScope.drawTurquoiseRiverBridgeScene(
    w: Float,
    h: Float,
    bridgeY: Float,
    wavePhase: Float
) {
    // سماء صافية مشرقة
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF7DD3FC), Color(0xFFBAE6FD), Color(0xFFE0F2FE)),
            startY = 0f,
            endY = bridgeY
        ),
        size = Size(w, bridgeY + 12f)
    )

    // نهر فيروزي متلألئ أسفل الجسر
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2DD4BF), Color(0xFF0D9488), Color(0xFF0F766E)),
            startY = bridgeY,
            endY = h
        ),
        topLeft = Offset(0f, bridgeY),
        size = Size(w, h - bridgeY)
    )

    // تموّجات ماء لطيفة متحركة في النهر
    val shift = wavePhase * w * 0.16f
    for (row in 0..2) {
        val wy = bridgeY + (h - bridgeY) * (0.28f + row * 0.28f)
        for (k in -1..5) {
            val wx = k * (w * 0.22f) + shift * (if (row % 2 == 0) 1f else -1f)
            val ripple = Path().apply {
                moveTo(wx, wy)
                quadraticTo(wx + w * 0.05f, wy - 5f, wx + w * 0.10f, wy)
            }
            drawPath(
                path = ripple,
                color = Color.White.copy(alpha = 0.34f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
        }
    }

    // ضفتان خضراوان لطيفان على الطرفين
    drawOval(
        color = Color(0xFF34D399),
        topLeft = Offset(-w * 0.08f, bridgeY - h * 0.08f),
        size = Size(w * 0.18f, h * 0.26f)
    )
    drawOval(
        color = Color(0xFF34D399),
        topLeft = Offset(w * 0.90f, bridgeY - h * 0.08f),
        size = Size(w * 0.18f, h * 0.26f)
    )

    // عارضة الجسر الخشبية الأفقية التي تربط أحجار الأرقام
    drawRoundRect(
        color = Color(0xFFB4691E),
        topLeft = Offset(w * 0.02f, bridgeY - 2f),
        size = Size(w * 0.96f, 16f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = Color(0xFFF6C67A).copy(alpha = 0.65f),
        topLeft = Offset(w * 0.03f, bridgeY),
        size = Size(w * 0.94f, 5f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

private fun DrawScope.drawJumpArcCurve(
    x1: Float,
    x2: Float,
    baseY: Float,
    peakH: Float,
    color: Color,
    dashed: Boolean,
    hopNumber: Int,
    digitTypeface: android.graphics.Typeface
) {
    val midX = (x1 + x2) * 0.5f
    val ctrlY = baseY - peakH * 1.48f
    val path = Path().apply {
        moveTo(x1, baseY)
        quadraticTo(midX, ctrlY, x2, baseY)
    }

    // هالة ناعمة خلف القوس المضيء
    drawPath(
        path = path,
        color = color.copy(alpha = if (dashed) 0.18f else 0.28f),
        style = Stroke(width = 10f, cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = if (dashed) 4.2f else 5f,
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null
        )
    )

    // رقم القفزة الصغير فوق قمة القوس
    val peakY = baseY - peakH * 0.74f
    val badgeR = 11f
    drawCircle(color = Color.White, radius = badgeR, center = Offset(midX, peakY))
    drawCircle(color = color, radius = badgeR, center = Offset(midX, peakY), style = Stroke(width = 2f))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = digitTypeface
        textSize = 13f
        textAlign = Paint.Align.CENTER
        this.color = android.graphics.Color.rgb(15, 47, 40)
        isFakeBoldText = true
    }
    val fm = paint.fontMetrics
    val baseline = peakY - (fm.ascent + fm.descent) * 0.50f
    drawContext.canvas.nativeCanvas.drawText(hopNumber.toArabicIndicDigits(), midX, baseline, paint)
}
