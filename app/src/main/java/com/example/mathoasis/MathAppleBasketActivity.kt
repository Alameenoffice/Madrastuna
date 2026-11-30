package com.example.mathoasis

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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

private data class AppleBasketQuestion(
    val isAddition: Boolean,
    val firstValue: Int,
    val secondValue: Int,
    val options: List<Int>
) {
    val answerValue: Int
        get() = if (isAddition) firstValue + secondValue else firstValue - secondValue
}

private enum class BasketVisualKind { APPLE, TEN_ROD, UNIT_CUBE }

private data class BasketPieceSpec(
    val kind: BasketVisualKind,
    val value: Int
)

private fun piecesForValue(value: Int, level: MathDifficultyLevel): List<BasketPieceSpec> {
    if (level != MathDifficultyLevel.ADVANCED) {
        return List(value.coerceAtLeast(0)) { BasketPieceSpec(BasketVisualKind.APPLE, 1) }
    }
    val tens = (value / 10).coerceAtLeast(0)
    val ones = (value % 10).coerceAtLeast(0)
    return buildList {
        repeat(tens) { add(BasketPieceSpec(BasketVisualKind.TEN_ROD, 10)) }
        repeat(ones) { add(BasketPieceSpec(BasketVisualKind.UNIT_CUBE, 1)) }
    }
}

private fun generateAppleBasketRound(
    level: MathDifficultyLevel,
    seed: Int
): List<AppleBasketQuestion> {
    val rng = Random(seed * 6131 + level.ordinal * 409 + 17)
    val pattern = listOf(true, false, true, false, true)
    val usedPairs = mutableSetOf<String>()

    return pattern.map { isAdd ->
        var first = 3
        var second = 2
        var tries = 0
        while (tries < 24) {
            tries++
            when (level) {
                MathDifficultyLevel.EASY -> {
                    if (isAdd) {
                        first = rng.nextInt(2, 7)
                        second = rng.nextInt(1, (10 - first).coerceAtLeast(2) + 1)
                    } else {
                        first = rng.nextInt(5, 11)
                        second = rng.nextInt(1, first)
                    }
                }
                MathDifficultyLevel.MEDIUM -> {
                    if (isAdd) {
                        first = rng.nextInt(6, 14)
                        val maxSecond = (20 - first).coerceAtLeast(2)
                        second = rng.nextInt(2, maxSecond + 1)
                    } else {
                        first = rng.nextInt(12, 21)
                        second = rng.nextInt(3, 9)
                    }
                }
                MathDifficultyLevel.ADVANCED -> {
                    if (isAdd) {
                        val t1 = rng.nextInt(1, 5)
                        val o1 = rng.nextInt(1, 5)
                        val t2 = rng.nextInt(1, (9 - t1).coerceAtLeast(2))
                        val o2 = rng.nextInt(0, (8 - o1).coerceAtLeast(1))
                        first = t1 * 10 + o1
                        second = t2 * 10 + o2
                    } else {
                        val t1 = rng.nextInt(4, 9)
                        val o1 = rng.nextInt(2, 8)
                        val t2 = rng.nextInt(1, t1)
                        val o2 = rng.nextInt(0, o1)
                        first = t1 * 10 + o1
                        second = t2 * 10 + o2
                    }
                }
            }
            val key = "${isAdd}_${first}_${second}"
            if (usedPairs.add(key)) break
        }

        val answer = if (isAdd) first + second else first - second
        val maxBound = when (level) {
            MathDifficultyLevel.EASY -> 10
            MathDifficultyLevel.MEDIUM -> 20
            MathDifficultyLevel.ADVANCED -> 99
        }
        val distractors = mutableSetOf<Int>()
        val deltaCandidates = if (level == MathDifficultyLevel.ADVANCED) {
            listOf(-10, 10, -2, 2, -1, 1, 5, -5).shuffled(rng)
        } else {
            listOf(-2, -1, 1, 2, 3, -3).shuffled(rng)
        }
        for (d in deltaCandidates) {
            val cand = answer + d
            if (cand in 1..maxBound && cand != answer) {
                distractors.add(cand)
            }
            if (distractors.size == 2) break
        }
        while (distractors.size < 2) {
            val cand = rng.nextInt(1, maxBound + 1)
            if (cand != answer) distractors.add(cand)
        }

        AppleBasketQuestion(
            isAddition = isAdd,
            firstValue = first,
            secondValue = second,
            options = (distractors.toList() + answer).shuffled(rng)
        )
    }
}

@Composable
internal fun MathAppleBasketActivity(
    activeLevel: MathDifficultyLevel,
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roundSeed by remember(activeLevel) { mutableIntStateOf(1) }
    val questions = remember(activeLevel, roundSeed) {
        generateAppleBasketRound(activeLevel, roundSeed)
    }
    var questionIndex by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var roundCompleted by remember(activeLevel, roundSeed) { mutableStateOf(false) }

    val currentQ = questions[questionIndex.coerceIn(0, questions.lastIndex)]
    val firstPieces = remember(currentQ, activeLevel) { piecesForValue(currentQ.firstValue, activeLevel) }
    val secondPieces = remember(currentQ, activeLevel) { piecesForValue(currentQ.secondValue, activeLevel) }

    // للجمع: عدد العناصر التي دخلت السلة، للطرح: عدد العناصر التي طارت خارج السلة
    var transferredCount by remember(questionIndex, activeLevel, roundSeed) { mutableIntStateOf(0) }
    var flyingItemIndex by remember(questionIndex, activeLevel, roundSeed) { mutableIntStateOf(-1) }
    var flyingProgress by remember(questionIndex, activeLevel, roundSeed) { mutableFloatStateOf(0f) }
    var isAnimatingWin by remember(questionIndex, activeLevel, roundSeed) { mutableStateOf(false) }
    var questionSolved by remember(questionIndex, activeLevel, roundSeed) { mutableStateOf(false) }

    // اهتزاز مرن للسلة عند سقوط/طيران كل تفاحة أو مكعب
    val basketSquashAnim = remember(questionIndex, activeLevel, roundSeed) { Animatable(1f) }
    val labeebJumpY = remember { Animatable(0f) }
    val shakeAnims = remember(questionIndex, activeLevel, roundSeed) { List(3) { Animatable(0f) } }

    // حالة التلميح البصري المتسلسل
    var hintRevealedCount by remember(questionIndex, activeLevel, roundSeed) { mutableIntStateOf(0) }
    var isHintRunning by remember(questionIndex, activeLevel, roundSeed) { mutableStateOf(false) }

    val spokenQuestion = if (currentQ.isAddition) {
        MathOasisSpokenCatalog.QUESTION_HOW_MANY_APPLES_ALL
    } else {
        MathOasisSpokenCatalog.QUESTION_HOW_MANY_APPLES_LEFT
    }

    var labeebMessage by remember(questionIndex, activeLevel, roundSeed) {
        mutableStateOf(
            if (currentQ.isAddition) {
                if (activeLevel == MathDifficultyLevel.ADVANCED) {
                    "اجمع العشرات والآحاد داخل السلة وخارجها"
                } else {
                    "كم عدد التفاحات كلها عند جمعها معاً؟"
                }
            } else {
                if (activeLevel == MathDifficultyLevel.ADVANCED) {
                    "اطرح القطع المحدّدة لترى كم يبقى في السلة"
                } else {
                    "كم تفاحة بقيت في السلة بعد الطرح؟"
                }
            }
        )
    }

    val scope = rememberCoroutineScope()
    val tajawalBoldTypeface = rememberMathTajawalBoldTypeface()

    LaunchedEffect(questionIndex, activeLevel, roundSeed) {
        engine.speak(spokenQuestion)
    }

    if (roundCompleted) {
        AddSubtractRoundCompleteCard(
            activityTitle = "سلة التفاح السحرية",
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
        // 1) شريط تقدّم الجولة (5 أسئلة)
        AddSubtractProgressHeader(
            questionIndex = questionIndex,
            questionSolved = questionSolved
        )

        // 2) بطاقة «لَبيب» والمعادلة العلوية بوضوح تام واتجاه قراءة سليم (LTR)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
            border = BorderStroke(2.dp, if (questionSolved) Color(0xFF34D399) else Color(0xFFA7F3D0)),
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
                        .size(60.dp)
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
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (questionSolved) Color(0xFFECFDF5) else Color(0xFFF0FDFA),
                            border = BorderStroke(
                                1.6.dp,
                                if (questionSolved) Color(0xFF10B981) else Color(0xFF34D399)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = currentQ.firstValue.toArabicIndicDigits(),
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
                                    text = currentQ.secondValue.toArabicIndicDigits(),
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
                    onClick = { engine.speak(spokenQuestion) },
                    fillColor = Color(0xFF0EA5E9),
                    shadowColor = Color(0xFF0369A1),
                    cornerRadius = 14.dp,
                    lipDepth = 3.dp,
                    contentPadding = PaddingValues(10.dp),
                    testTagValue = "apple_basket_speak_btn"
                ) {
                    Math3DSpeakerWaveIcon(
                        active = true,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 3) مشهد البستان والسلة الخشبية بـ Compose Canvas
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFE0F7FA),
            shadowElevation = 6.dp,
            border = BorderStroke(3.dp, Color(0xFF34D399)),
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
                .testTag("apple_basket_stage_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // سماء ومروج بستان لطيفة مع شجرة تفاح صغيرة في الخلفية
                drawOrchardMeadowBackground(w, h)

                val basketSquash = basketSquashAnim.value
                val basketScaleX = 1f + (1f - basketSquash) * 0.55f
                val basketScaleY = basketSquash

                // تحديد موضع السلة والصحن الجانبي (في الجمع) أو السلة المتمركزة (في الطرح)
                val basketCx = if (currentQ.isAddition) w * 0.34f else w * 0.50f
                val basketCy = h * 0.65f
                val basketW = (if (currentQ.isAddition) w * 0.52f else w * 0.68f) * basketScaleX
                val basketH = h * 0.42f * basketScaleY

                // في الجمع: طبق خشبي لطيف على اليمين يحمل التفاحات/المكعبات المضافة
                val trayCx = w * 0.79f
                val trayCy = h * 0.72f
                val trayW = w * 0.32f
                val trayH = h * 0.24f
                if (currentQ.isAddition) {
                    drawSideWoodenTray(trayCx, trayCy, trayW, trayH)
                }

                // رسم السلة الخشبية المنسوجة (الخلفية + المقابض)
                drawWovenBasketBack(basketCx, basketCy, basketW, basketH)

                // حساب نقاط توزيع العناصر داخل السلة
                val totalFinalCount = if (currentQ.isAddition) {
                    firstPieces.size + secondPieces.size
                } else {
                    firstPieces.size
                }
                val basketSlots = computeBasketItemPositions(
                    count = totalFinalCount,
                    basketCx = basketCx,
                    basketTopY = basketCy - basketH * 0.52f,
                    basketW = basketW * 0.82f,
                    basketH = basketH * 0.76f,
                    isMedium = activeLevel == MathDifficultyLevel.MEDIUM,
                    isAdvanced = activeLevel == MathDifficultyLevel.ADVANCED
                )
                val itemScale = when {
                    activeLevel == MathDifficultyLevel.ADVANCED -> min(basketW, basketH) * 0.16f
                    totalFinalCount > 12 -> min(basketW, basketH) * 0.145f
                    totalFinalCount > 7 -> min(basketW, basketH) * 0.175f
                    else -> min(basketW, basketH) * 0.21f
                }

                if (currentQ.isAddition) {
                    // 1) عناصر العدد الأول داخل السلة
                    var runningHintVal = 0
                    firstPieces.forEachIndexed { idx, piece ->
                        runningHintVal += piece.value
                        val pos = basketSlots.getOrElse(idx) { Offset(basketCx, basketCy) }
                        val hintOrder = idx + 1
                        val isHinted = hintOrder <= hintRevealedCount
                        drawBasketPiece(
                            piece = piece,
                            center = pos,
                            unitSize = itemScale,
                            isMarkedForSub = false,
                            isHintHighlighted = isHinted,
                            hintLabel = if (isHinted) runningHintVal.toArabicIndicDigits() else null,
                            digitTypeface = tajawalBoldTypeface
                        )
                    }

                    // 2) العناصر المضافة المستقرة داخل السلة
                    val traySlots = computeTrayItemPositions(
                        count = secondPieces.size,
                        trayCx = trayCx,
                        trayCy = trayCy - trayH * 0.35f,
                        trayW = trayW * 0.82f,
                        trayH = trayH * 1.15f
                    )
                    secondPieces.forEachIndexed { sIdx, piece ->
                        val basketIdx = firstPieces.size + sIdx
                        runningHintVal += piece.value
                        val hintOrder = basketIdx + 1
                        val isHinted = hintOrder <= hintRevealedCount
                        if (sIdx < transferredCount) {
                            val pos = basketSlots.getOrElse(basketIdx) { Offset(basketCx, basketCy) }
                            drawBasketPiece(
                                piece = piece,
                                center = pos,
                                unitSize = itemScale,
                                isMarkedForSub = false,
                                isHintHighlighted = isHinted,
                                hintLabel = if (isHinted) runningHintVal.toArabicIndicDigits() else null,
                                digitTypeface = tajawalBoldTypeface
                            )
                        } else if (sIdx == flyingItemIndex) {
                            val startPt = traySlots.getOrElse(sIdx) { Offset(trayCx, trayCy) }
                            val endPt = basketSlots.getOrElse(basketIdx) { Offset(basketCx, basketCy) }
                            val t = flyingProgress
                            val inv = 1f - t
                            val ctrl = Offset(
                                x = (startPt.x + endPt.x) * 0.5f,
                                y = min(startPt.y, endPt.y) - h * 0.34f
                            )
                            val cur = Offset(
                                x = inv * inv * startPt.x + 2f * inv * t * ctrl.x + t * t * endPt.x,
                                y = inv * inv * startPt.y + 2f * inv * t * ctrl.y + t * t * endPt.y
                            )
                            drawBasketPiece(
                                piece = piece,
                                center = cur,
                                unitSize = itemScale * 1.14f,
                                isMarkedForSub = false,
                                isHintHighlighted = false,
                                hintLabel = null,
                                digitTypeface = tajawalBoldTypeface
                            )
                        } else {
                            // لا يزال ينتظر على الصحن الجانبي
                            val pos = traySlots.getOrElse(sIdx) { Offset(trayCx, trayCy) }
                            drawBasketPiece(
                                piece = piece,
                                center = pos,
                                unitSize = itemScale * 0.94f,
                                isMarkedForSub = false,
                                isHintHighlighted = isHinted,
                                hintLabel = if (isHinted) runningHintVal.toArabicIndicDigits() else null,
                                digitTypeface = tajawalBoldTypeface
                            )
                        }
                    }
                } else {
                    // الطرح: تحديد العناصر الباقية والعناصر المطروحة بدقة (عشرات + آحاد في المتقدم، أو تفاحات)
                    val remainingPieces = piecesForValue(currentQ.answerValue, activeLevel)
                    val removedPieces = piecesForValue(currentQ.secondValue, activeLevel)
                    val allSubPieces = remainingPieces + removedPieces
                    val subSlots = computeBasketItemPositions(
                        count = allSubPieces.size,
                        basketCx = basketCx,
                        basketTopY = basketCy - basketH * 0.52f,
                        basketW = basketW * 0.82f,
                        basketH = basketH * 0.76f,
                        isMedium = activeLevel == MathDifficultyLevel.MEDIUM,
                        isAdvanced = activeLevel == MathDifficultyLevel.ADVANCED
                    )

                    // 1) العناصر الباقية في السلة
                    var runningHintVal = 0
                    remainingPieces.forEachIndexed { idx, piece ->
                        runningHintVal += piece.value
                        val pos = subSlots.getOrElse(idx) { Offset(basketCx, basketCy) }
                        val isHinted = (idx + 1) <= hintRevealedCount
                        drawBasketPiece(
                            piece = piece,
                            center = pos,
                            unitSize = itemScale,
                            isMarkedForSub = false,
                            isHintHighlighted = isHinted,
                            hintLabel = if (isHinted) runningHintVal.toArabicIndicDigits() else null,
                            digitTypeface = tajawalBoldTypeface
                        )
                    }

                    // 2) العناصر المطروحة (تطير بمسار مقوّس خارج السلة وتختفي بنعومة عند الإجابة الصحيحة)
                    removedPieces.forEachIndexed { rIdx, piece ->
                        val slotIdx = remainingPieces.size + rIdx
                        val startPt = subSlots.getOrElse(slotIdx) { Offset(basketCx, basketCy) }
                        if (rIdx < transferredCount) {
                            // اختفت خارج السلة
                        } else if (rIdx == flyingItemIndex) {
                            val t = flyingProgress
                            val inv = 1f - t
                            val exitPt = Offset(w * 0.96f, h * 0.14f)
                            val ctrl = Offset((startPt.x + exitPt.x) * 0.5f, min(startPt.y, exitPt.y) - h * 0.24f)
                            val cur = Offset(
                                x = inv * inv * startPt.x + 2f * inv * t * ctrl.x + t * t * exitPt.x,
                                y = inv * inv * startPt.y + 2f * inv * t * ctrl.y + t * t * exitPt.y
                            )
                            val alpha = (1f - t * 0.85f).coerceIn(0.12f, 1f)
                            drawBasketPiece(
                                piece = piece,
                                center = cur,
                                unitSize = itemScale * (1.08f - 0.35f * t),
                                isMarkedForSub = true,
                                isHintHighlighted = false,
                                hintLabel = null,
                                digitTypeface = tajawalBoldTypeface,
                                alpha = alpha
                            )
                        } else {
                            drawBasketPiece(
                                piece = piece,
                                center = startPt,
                                unitSize = itemScale,
                                isMarkedForSub = true,
                                isHintHighlighted = false,
                                hintLabel = null,
                                digitTypeface = tajawalBoldTypeface
                            )
                        }
                    }
                }

                // الحافة الأمامية للسلة الخشبية لتظهر العناصر داخلها بعمق ثلاثي الأبعاد جميل
                drawWovenBasketFrontRim(basketCx, basketCy, basketW, basketH)
            }
        }

        // 4) زر «تلميح بصري»
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            MathPlayful3DButton(
                onClick = {
                    if (isAnimatingWin || questionSolved || isHintRunning) return@MathPlayful3DButton
                    val totalHintSteps = if (currentQ.isAddition) {
                        firstPieces.size + secondPieces.size
                    } else {
                        piecesForValue(currentQ.answerValue, activeLevel).size
                    }
                    if (totalHintSteps <= 0) return@MathPlayful3DButton
                    isHintRunning = true
                    hintRevealedCount = 0
                    engine.speak(MathOasisSpokenCatalog.INSTR_HINT)
                    scope.launch {
                        val stepDelay = (260L - totalHintSteps * 8L).coerceIn(130L, 240L)
                        for (k in 1..totalHintSteps) {
                            hintRevealedCount = k
                            engine.playTapPop()
                            delay(stepDelay)
                        }
                        isHintRunning = false
                    }
                },
                fillColor = Color(0xFFFEF3C7),
                shadowColor = Color(0xFFD97706),
                cornerRadius = 18.dp,
                lipDepth = 3.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                testTagValue = "apple_basket_hint_btn"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Math3DLightbulbHintIcon(
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "تلميح بصري (عدّ العناصر)",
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
                Pair(Color(0xFF10B981), Color(0xFF047857)),
                Pair(Color(0xFF0EA5E9), Color(0xFF0369A1)),
                Pair(Color(0xFFF59E0B), Color(0xFFB45309))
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
                            if (isAnimatingWin || questionSolved) return@MathPlayful3DButton
                            if (isCorrectChoice) {
                                isAnimatingWin = true
                                hintRevealedCount = 0
                                labeebMessage = if (currentQ.isAddition) {
                                    "رائع! شاهد التفاحات تقفز إلى داخل السلة"
                                } else {
                                    "أحسنت! شاهد كيف نُخرج العدد المطروح من السلة"
                                }
                                scope.launch {
                                    val piecesToAnimate = secondPieces.size
                                    val arcAnim = Animatable(0f)
                                    val perItemMs = (260 - piecesToAnimate * 12).coerceIn(135, 250)

                                    for (i in 0 until piecesToAnimate) {
                                        flyingItemIndex = i
                                        arcAnim.snapTo(0f)
                                        arcAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(perItemMs, easing = FastOutSlowInEasing)
                                        ) {
                                            flyingProgress = value
                                        }
                                        flyingItemIndex = -1
                                        transferredCount = i + 1
                                        sfxPlayer.playSnap()

                                        // اهتزاز وارتداد لطيف للسلة عند سقوط/خروج كل تفاحة
                                        launch {
                                            basketSquashAnim.snapTo(0.88f)
                                            basketSquashAnim.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }

                                    questionSolved = true
                                    isAnimatingWin = false
                                    val opSign = if (currentQ.isAddition) "+" else "−"
                                    labeebMessage = "ممتاز يا بطل! ${currentQ.firstValue.toArabicIndicDigits()} $opSign ${currentQ.secondValue.toArabicIndicDigits()} = ${currentQ.answerValue.toArabicIndicDigits()}"
                                    sfxPlayer.playWin()
                                    engine.playEncouragement(true)
                                    onCelebrateConfetti()

                                    launch {
                                        repeat(2) {
                                            labeebJumpY.animateTo(-18f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                            labeebJumpY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                        }
                                    }

                                    delay(1450L)
                                    if (questionIndex + 1 < questions.size) {
                                        questionIndex += 1
                                    } else {
                                        engine.recordGameStarWin(MathGameId.VISUAL_BASKET, earnedStars = 3)
                                        roundCompleted = true
                                    }
                                }
                            } else {
                                sfxPlayer.playTry()
                                engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                                labeebMessage = "حاول مرة أخرى يا بطل! جرّب التلميح البصري"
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
                        testTagValue = "apple_basket_option_$btnIdx",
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

private fun DrawScope.drawOrchardMeadowBackground(w: Float, h: Float) {
    // سماء صباحية ناعمة
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFD1FAE5)),
            startY = 0f,
            endY = h
        )
    )
    // تلّ عشبي دافئ في الأسفل
    val hill = Path().apply {
        moveTo(0f, h * 0.68f)
        quadraticTo(w * 0.35f, h * 0.56f, w * 0.72f, h * 0.66f)
        quadraticTo(w * 0.88f, h * 0.70f, w, h * 0.64f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = hill,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF6EE7B7), Color(0xFF34D399)),
            startY = h * 0.58f,
            endY = h
        )
    )

    // شجرة تفاح صغيرة لطيفة في الخلفية اليسرى
    val trunkX = w * 0.13f
    drawRoundRect(
        color = Color(0xFF9A5B32),
        topLeft = Offset(trunkX - w * 0.024f, h * 0.34f),
        size = Size(w * 0.048f, h * 0.36f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawCircle(Color(0xFF22C55E), radius = h * 0.17f, center = Offset(trunkX - w * 0.04f, h * 0.28f))
    drawCircle(Color(0xFF16A34A), radius = h * 0.15f, center = Offset(trunkX + w * 0.05f, h * 0.29f))
    drawCircle(Color(0xFF4ADE80), radius = h * 0.14f, center = Offset(trunkX, h * 0.18f))
    // تفاحات زخرفية صغيرة على الشجرة
    listOf(
        Offset(trunkX - w * 0.04f, h * 0.26f),
        Offset(trunkX + w * 0.04f, h * 0.22f),
        Offset(trunkX + w * 0.01f, h * 0.32f)
    ).forEach { pt ->
        drawCircle(Color(0xFFEF4444), radius = h * 0.025f, center = pt)
    }

    // غيمة صغيرة ناعمة في الأعلى يميناً
    drawCircle(Color.White.copy(alpha = 0.85f), h * 0.075f, Offset(w * 0.78f, h * 0.16f))
    drawCircle(Color.White.copy(alpha = 0.85f), h * 0.092f, Offset(w * 0.85f, h * 0.15f))
    drawCircle(Color.White.copy(alpha = 0.85f), h * 0.068f, Offset(w * 0.91f, h * 0.17f))
}

private fun DrawScope.drawSideWoodenTray(cx: Float, cy: Float, w: Float, h: Float) {
    // ظل الطبق
    drawOval(
        color = Color(0xFF065F46).copy(alpha = 0.18f),
        topLeft = Offset(cx - w * 0.48f, cy + h * 0.22f),
        size = Size(w * 0.96f, h * 0.34f)
    )
    // سطح الطبق الخشبي الدافئ
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFD99B52)),
            startY = cy - h * 0.10f,
            endY = cy + h * 0.42f
        ),
        topLeft = Offset(cx - w * 0.50f, cy - h * 0.05f),
        size = Size(w, h * 0.44f),
        cornerRadius = CornerRadius(h * 0.22f, h * 0.22f)
    )
    drawRoundRect(
        color = Color(0xFF92400E).copy(alpha = 0.55f),
        topLeft = Offset(cx - w * 0.50f, cy - h * 0.05f),
        size = Size(w, h * 0.44f),
        cornerRadius = CornerRadius(h * 0.22f, h * 0.22f),
        style = Stroke(width = 2.4f)
    )
}

private fun DrawScope.drawWovenBasketBack(cx: Float, cy: Float, w: Float, h: Float) {
    // ظل ناعم تحت السلة
    drawOval(
        color = Color(0xFF065F46).copy(alpha = 0.22f),
        topLeft = Offset(cx - w * 0.46f, cy + h * 0.44f),
        size = Size(w * 0.92f, h * 0.22f)
    )
    // مقبض السلة الخشبي المقوّس الخلفي
    val handlePath = Path().apply {
        moveTo(cx - w * 0.38f, cy - h * 0.32f)
        cubicTo(
            cx - w * 0.34f, cy - h * 0.96f,
            cx + w * 0.34f, cy - h * 0.96f,
            cx + w * 0.38f, cy - h * 0.32f
        )
    }
    drawPath(
        path = handlePath,
        color = Color(0xFFB4691E),
        style = Stroke(width = (w * 0.055f).coerceAtLeast(8f), cap = StrokeCap.Round)
    )
    drawPath(
        path = handlePath,
        color = Color(0xFFF6C67A).copy(alpha = 0.55f),
        style = Stroke(width = (w * 0.020f).coerceAtLeast(3f), cap = StrokeCap.Round)
    )

    // جوف السلة الداخلي الدافئ
    drawOval(
        color = Color(0xFF92400E).copy(alpha = 0.55f),
        topLeft = Offset(cx - w * 0.48f, cy - h * 0.48f),
        size = Size(w * 0.96f, h * 0.34f)
    )
}

private fun DrawScope.drawWovenBasketFrontRim(cx: Float, cy: Float, w: Float, h: Float) {
    val bodyPath = Path().apply {
        moveTo(cx - w * 0.48f, cy - h * 0.14f)
        lineTo(cx + w * 0.48f, cy - h * 0.14f)
        cubicTo(
            cx + w * 0.44f, cy + h * 0.52f,
            cx + w * 0.34f, cy + h * 0.54f,
            cx + w * 0.28f, cy + h * 0.54f
        )
        lineTo(cx - w * 0.28f, cy + h * 0.54f)
        cubicTo(
            cx - w * 0.34f, cy + h * 0.54f,
            cx - w * 0.44f, cy + h * 0.52f,
            cx - w * 0.48f, cy - h * 0.14f
        )
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFE0A458), Color(0xFFC27832), Color(0xFF9A5B22)),
            startY = cy - h * 0.14f,
            endY = cy + h * 0.54f
        )
    )
    // خطوط نسيج السلة الأفقية والعمودية اللطيفة
    for (row in 1..2) {
        val yLine = cy - h * 0.14f + h * 0.22f * row
        drawLine(
            color = Color(0xFF78350F).copy(alpha = 0.36f),
            start = Offset(cx - w * (0.45f - row * 0.04f), yLine),
            end = Offset(cx + w * (0.45f - row * 0.04f), yLine),
            strokeWidth = 2.4f
        )
    }
    for (col in -2..2) {
        val xTop = cx + col * (w * 0.15f)
        val xBot = cx + col * (w * 0.11f)
        drawLine(
            color = Color(0xFF78350F).copy(alpha = 0.32f),
            start = Offset(xTop, cy - h * 0.12f),
            end = Offset(xBot, cy + h * 0.50f),
            strokeWidth = 2.4f
        )
    }
    drawPath(
        path = bodyPath,
        color = Color(0xFF78350F).copy(alpha = 0.72f),
        style = Stroke(width = 2.8f, join = StrokeJoin.Round)
    )

    // الحافة العلوية المستديرة للسلة
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFD99B52)),
            startY = cy - h * 0.22f,
            endY = cy - h * 0.04f
        ),
        topLeft = Offset(cx - w * 0.51f, cy - h * 0.20f),
        size = Size(w * 1.02f, h * 0.15f),
        cornerRadius = CornerRadius(h * 0.08f, h * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF78350F).copy(alpha = 0.65f),
        topLeft = Offset(cx - w * 0.51f, cy - h * 0.20f),
        size = Size(w * 1.02f, h * 0.15f),
        cornerRadius = CornerRadius(h * 0.08f, h * 0.08f),
        style = Stroke(width = 2.2f)
    )
}

private fun computeBasketItemPositions(
    count: Int,
    basketCx: Float,
    basketTopY: Float,
    basketW: Float,
    basketH: Float,
    isMedium: Boolean,
    isAdvanced: Boolean
): List<Offset> {
    if (count <= 0) return emptyList()
    val cols = when {
        isAdvanced -> min(count, 8).coerceAtLeast(1)
        isMedium -> 5
        count <= 5 -> count
        else -> 5
    }
    val rows = ((count + cols - 1) / cols).coerceAtLeast(1)
    val stepX = basketW / cols.coerceAtLeast(1)
    val rowH = (basketH * 0.85f) / rows.coerceAtLeast(1)

    return List(count) { idx ->
        val row = idx / cols
        val col = idx % cols
        val itemsInThisRow = if (row == rows - 1) {
            val rem = count % cols
            if (rem == 0) cols else rem
        } else {
            cols
        }
        val rowW = itemsInThisRow * stepX
        val startX = basketCx - rowW * 0.5f + stepX * 0.5f
        val x = startX + col * stepX
        // نبدأ الترتيب من الصف السفلي داخل السلة صعوداً للأعلى
        val y = (basketTopY + basketH * 0.42f) - row * (rowH * 0.78f)
        Offset(x, y)
    }
}

private fun computeTrayItemPositions(
    count: Int,
    trayCx: Float,
    trayCy: Float,
    trayW: Float,
    trayH: Float
): List<Offset> {
    if (count <= 0) return emptyList()
    val cols = min(count, 4).coerceAtLeast(1)
    val rows = ((count + cols - 1) / cols).coerceAtLeast(1)
    val stepX = trayW / cols
    val rowStep = (trayH * 0.48f) / rows.coerceAtLeast(1)
    return List(count) { idx ->
        val r = idx / cols
        val c = idx % cols
        val inRow = if (r == rows - 1 && count % cols != 0) count % cols else cols
        val startX = trayCx - (inRow * stepX) * 0.5f + stepX * 0.5f
        Offset(startX + c * stepX, trayCy - r * rowStep)
    }
}

private fun DrawScope.drawBasketPiece(
    piece: BasketPieceSpec,
    center: Offset,
    unitSize: Float,
    isMarkedForSub: Boolean,
    isHintHighlighted: Boolean,
    hintLabel: String?,
    digitTypeface: android.graphics.Typeface,
    alpha: Float = 1f
) {
    if (isHintHighlighted) {
        drawCircle(
            color = Color(0xFFFDE047).copy(alpha = 0.72f),
            radius = unitSize * 0.82f,
            center = center
        )
    }

    when (piece.kind) {
        BasketVisualKind.APPLE -> {
            val r = unitSize * 0.52f
            // تفاحة حمراء طفولية لامعة
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFF6B6B).copy(alpha = alpha),
                        Color(0xFFEF4444).copy(alpha = alpha),
                        Color(0xFFB91C1C).copy(alpha = alpha)
                    ),
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                    radius = r * 1.2f
                ),
                radius = r,
                center = center
            )
            // لمعة التفاحة
            drawCircle(
                color = Color.White.copy(alpha = 0.48f * alpha),
                radius = r * 0.24f,
                center = Offset(center.x - r * 0.30f, center.y - r * 0.30f)
            )
            // ساق وورقة خضراء صغيرة
            drawLine(
                color = Color(0xFF78350F).copy(alpha = alpha),
                start = Offset(center.x, center.y - r * 0.88f),
                end = Offset(center.x + r * 0.08f, center.y - r * 1.32f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
            drawOval(
                color = Color(0xFF22C55E).copy(alpha = alpha),
                topLeft = Offset(center.x + r * 0.04f, center.y - r * 1.38f),
                size = Size(r * 0.68f, r * 0.38f)
            )
        }
        BasketVisualKind.TEN_ROD -> {
            // عمود عشرة ذهبي أنيق
            val rw = unitSize * 0.48f
            val rh = unitSize * 1.55f
            val left = center.x - rw * 0.5f
            val top = center.y - rh * 0.5f
            drawRoundRect(
                color = Color(0xFFB45309).copy(alpha = alpha),
                topLeft = Offset(left, top + 2.5f),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFDE047).copy(alpha = alpha), Color(0xFFF59E0B).copy(alpha = alpha)),
                    startY = top,
                    endY = top + rh
                ),
                topLeft = Offset(left, top),
                size = Size(rw, rh - 2f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            for (seg in 1..4) {
                val sy = top + (rh - 2f) * (seg / 5f)
                drawLine(
                    color = Color.White.copy(alpha = 0.48f * alpha),
                    start = Offset(left + 1.5f, sy),
                    end = Offset(left + rw - 1.5f, sy),
                    strokeWidth = 1.2f
                )
            }
        }
        BasketVisualKind.UNIT_CUBE -> {
            // مكعب آحاد فيروزي لطيف
            val s = unitSize * 0.72f
            val left = center.x - s * 0.5f
            val top = center.y - s * 0.5f
            drawRoundRect(
                color = Color(0xFF0F766E).copy(alpha = alpha),
                topLeft = Offset(left, top + 2.5f),
                size = Size(s, s),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2DD4BF).copy(alpha = alpha), Color(0xFF0D9488).copy(alpha = alpha)),
                    startY = top,
                    endY = top + s
                ),
                topLeft = Offset(left, top),
                size = Size(s, s - 2f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }

    // علامة خفيفة متقطّعة على العناصر المطروحة ليميّزها الطفل بلطف
    if (isMarkedForSub) {
        val ringR = unitSize * 0.64f
        drawCircle(
            color = Color(0xFFEA580C).copy(alpha = 0.72f * alpha),
            radius = ringR,
            center = center,
            style = Stroke(
                width = 2.6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.92f * alpha),
            start = Offset(center.x - ringR * 0.36f, center.y),
            end = Offset(center.x + ringR * 0.36f, center.y),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
    }

    // رقم العدّ البصري فوق العنصر أثناء التلميح
    if (hintLabel != null) {
        val badgeR = (unitSize * 0.44f).coerceAtLeast(11f)
        val badgeCenter = Offset(center.x, center.y - unitSize * 0.62f)
        drawCircle(color = Color(0xFFFEF08A), radius = badgeR, center = badgeCenter)
        drawCircle(color = Color(0xFFD97706), radius = badgeR, center = badgeCenter, style = Stroke(width = 1.8f))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = digitTypeface
            textSize = badgeR * 1.25f
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.rgb(15, 47, 40)
            isFakeBoldText = true
        }
        val fm = paint.fontMetrics
        val baseline = badgeCenter.y - (fm.ascent + fm.descent) * 0.50f
        drawContext.canvas.nativeCanvas.drawText(hintLabel, badgeCenter.x, baseline, paint)
    }
}

@Composable
internal fun AddSubtractProgressHeader(
    questionIndex: Int,
    questionSolved: Boolean
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, Color(0xFFA7F3D0)),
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
}

@Composable
internal fun AddSubtractRoundCompleteCard(
    activityTitle: String,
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
                    repeat(3) {
                        MathCurvedStarIcon(filled = true, modifier = Modifier.size(34.dp))
                    }
                }
                Text(
                    text = "ممتاز يا بطل!",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    color = MathWorldPalette.InkDark
                )
                Text(
                    text = "أنهيت جولة $activityTitle (${activeLevel.title}) وحصلت على ٣ نجوم ذهبية",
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
                    testTagValue = "add_sub_play_again_btn"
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
