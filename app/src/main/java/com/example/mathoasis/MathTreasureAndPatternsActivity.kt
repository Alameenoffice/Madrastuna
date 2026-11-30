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
import androidx.compose.material.icons.rounded.VpnKey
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private enum class PatternShapeKind(
    val arabicName: String,
    val spokenName: String,
    val fillColor: Color,
    val strokeColor: Color
) {
    CIRCLE(
        arabicName = "دائرة",
        spokenName = MathOasisSpokenCatalog.SHAPE_CIRCLE,
        fillColor = Color(0xFFFF6B57),
        strokeColor = Color(0xFFC2410C)
    ),
    SQUARE(
        arabicName = "مربع",
        spokenName = MathOasisSpokenCatalog.SHAPE_SQUARE,
        fillColor = Color(0xFF14B8A6),
        strokeColor = Color(0xFF0F766E)
    ),
    TRIANGLE(
        arabicName = "مثلث",
        spokenName = MathOasisSpokenCatalog.SHAPE_TRIANGLE,
        fillColor = Color(0xFFF59E0B),
        strokeColor = Color(0xFFB45309)
    ),
    STAR(
        arabicName = "نجمة",
        spokenName = MathOasisSpokenCatalog.SHAPE_STAR,
        fillColor = Color(0xFF8B5CF6),
        strokeColor = Color(0xFF6D28D9)
    )
}

private sealed interface Island4Puzzle {
    data class SecretChest(
        val equationLeftPart: String,
        val equationRightPart: String,
        val isAppleRiddle: Boolean,
        val appleCount: Int,
        val knownPartForHint: Int,
        val totalForHint: Int,
        val groupsForHint: Int,
        val answerValue: Int,
        val options: List<Int>,
        val promptTitle: String
    ) : Island4Puzzle

    data class ShapePattern(
        val sequence: List<PatternShapeKind>, // 5 عناصر، الخامس هو المجهول
        val repeatUnitSize: Int,              // 2 أو 3
        val options: List<PatternShapeKind>
    ) : Island4Puzzle {
        val answerShape: PatternShapeKind get() = sequence[4]
    }

    data class NumberPattern(
        val sequence: List<Int>,              // 5 أعداد، الخامس هو المجهول
        val ruleLabel: String,
        val options: List<Int>
    ) : Island4Puzzle {
        val answerNumber: Int get() = sequence[4]
    }
}

private data class TreasureCoinParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val isStar: Boolean,
    val alpha: Float
)

private fun buildNumberDistractors(answer: Int, rng: Random): List<Int> {
    val candidates = listOf(answer - 2, answer - 1, answer + 1, answer + 2, answer + 3, answer - 3)
        .filter { it > 0 && it != answer }
        .distinct()
        .shuffled(rng)
    val picked = candidates.take(2).toMutableList()
    var fallback = answer + 4
    while (picked.size < 2) {
        if (fallback != answer && fallback !in picked) picked.add(fallback)
        fallback += 1
    }
    return (listOf(answer) + picked).shuffled(rng)
}

private fun generateTreasureAndPatternsRound(
    level: MathDifficultyLevel,
    seed: Int
): List<Island4Puzzle> {
    val rng = Random(seed * 6761 + level.ordinal * 577 + 23)
    val chests = mutableListOf<Island4Puzzle.SecretChest>()
    val patterns = mutableListOf<Island4Puzzle>()

    // 3 ألغاز صندوق سري
    repeat(3) { idx ->
        val chest = when (level) {
            MathDifficultyLevel.EASY -> {
                val known = rng.nextInt(2, 7)
                val missing = rng.nextInt(2, (11 - known).coerceAtLeast(3))
                val total = known + missing
                Island4Puzzle.SecretChest(
                    equationLeftPart = "${known.toArabicIndicDigits()} +",
                    equationRightPart = "= ${total.toArabicIndicDigits()}",
                    isAppleRiddle = false,
                    appleCount = 0,
                    knownPartForHint = known,
                    totalForHint = total,
                    groupsForHint = 0,
                    answerValue = missing,
                    options = buildNumberDistractors(missing, rng),
                    promptTitle = "ما العدد المختبئ داخل الصندوق؟"
                )
            }

            MathDifficultyLevel.MEDIUM -> {
                if (idx % 2 == 0) {
                    val known = rng.nextInt(7, 14)
                    val missing = rng.nextInt(3, (20 - known).coerceAtLeast(4) + 1)
                    val total = known + missing
                    Island4Puzzle.SecretChest(
                        equationLeftPart = "${known.toArabicIndicDigits()} +",
                        equationRightPart = "= ${total.toArabicIndicDigits()}",
                        isAppleRiddle = false,
                        appleCount = 0,
                        knownPartForHint = known,
                        totalForHint = total,
                        groupsForHint = 0,
                        answerValue = missing,
                        options = buildNumberDistractors(missing, rng),
                        promptTitle = "اختر المفتاح الصحيح لفتح الصندوق"
                    )
                } else {
                    val total = rng.nextInt(13, 21)
                    val missing = rng.nextInt(3, 9)
                    val rem = total - missing
                    Island4Puzzle.SecretChest(
                        equationLeftPart = "${total.toArabicIndicDigits()} −",
                        equationRightPart = "= ${rem.toArabicIndicDigits()}",
                        isAppleRiddle = false,
                        appleCount = 0,
                        knownPartForHint = rem,
                        totalForHint = total,
                        groupsForHint = 0,
                        answerValue = missing,
                        options = buildNumberDistractors(missing, rng),
                        promptTitle = "ما العدد المطروح المختبئ في الصندوق؟"
                    )
                }
            }

            MathDifficultyLevel.ADVANCED -> {
                if (idx == 1) {
                    // لغز وزن تفاحات مصوّر بـ Canvas
                    val appleCount = if (rng.nextBoolean()) 2 else 3
                    val oneApple = rng.nextInt(3, 9)
                    val totalWeight = appleCount * oneApple
                    val countWord = if (appleCount == 2) "تفاحتان" else "٣ تفاحات"
                    Island4Puzzle.SecretChest(
                        equationLeftPart = "$countWord = ${totalWeight.toArabicIndicDigits()}",
                        equationRightPart = "كم التفاحة الواحدة؟",
                        isAppleRiddle = true,
                        appleCount = appleCount,
                        knownPartForHint = oneApple,
                        totalForHint = totalWeight,
                        groupsForHint = appleCount,
                        answerValue = oneApple,
                        options = buildNumberDistractors(oneApple, rng),
                        promptTitle = "اكتشف قيمة التفاحة الواحدة لفتح الكنز"
                    )
                } else {
                    val factor = rng.nextInt(3, 8)
                    val missing = rng.nextInt(3, 9)
                    val product = factor * missing
                    Island4Puzzle.SecretChest(
                        equationLeftPart = "${factor.toArabicIndicDigits()} ×",
                        equationRightPart = "= ${product.toArabicIndicDigits()}",
                        isAppleRiddle = false,
                        appleCount = 0,
                        knownPartForHint = missing,
                        totalForHint = product,
                        groupsForHint = factor,
                        answerValue = missing,
                        options = buildNumberDistractors(missing, rng),
                        promptTitle = "ما العدد المجهول الذي يفتح القفل؟"
                    )
                }
            }
        }
        chests.add(chest)
    }

    // 3 ألغاز أنماط ملونة (أشكال فيكتور أو أنماط عددية في المتقدم)
    val allShapes = PatternShapeKind.entries
    repeat(3) { idx ->
        val puzzle: Island4Puzzle = when (level) {
            MathDifficultyLevel.EASY -> {
                val pair = allShapes.shuffled(rng).take(2)
                val a = pair[0]
                val b = pair[1]
                val seq = if (idx % 2 == 0) {
                    listOf(a, b, a, b, a) // ABABA
                } else {
                    listOf(a, a, b, a, a) // AABAA
                }
                val unit = if (idx % 2 == 0) 2 else 3
                val ans = seq[4]
                val others = allShapes.filter { it != ans }.shuffled(rng).take(2)
                Island4Puzzle.ShapePattern(
                    sequence = seq,
                    repeatUnitSize = unit,
                    options = (listOf(ans) + others).shuffled(rng)
                )
            }

            MathDifficultyLevel.MEDIUM -> {
                val trio = allShapes.shuffled(rng).take(3)
                val a = trio[0]
                val b = trio[1]
                val c = trio[2]
                val seq = if (idx != 1) {
                    listOf(a, b, c, a, b) // ABCAB
                } else {
                    listOf(a, b, b, a, b) // ABBAB
                }
                val ans = seq[4]
                val others = allShapes.filter { it != ans }.shuffled(rng).take(2)
                Island4Puzzle.ShapePattern(
                    sequence = seq,
                    repeatUnitSize = 3,
                    options = (listOf(ans) + others).shuffled(rng)
                )
            }

            MathDifficultyLevel.ADVANCED -> {
                if (idx == 0) {
                    val trio = allShapes.shuffled(rng).take(3)
                    val seq = listOf(trio[0], trio[1], trio[2], trio[0], trio[1])
                    val ans = seq[4]
                    val others = allShapes.filter { it != ans }.shuffled(rng).take(2)
                    Island4Puzzle.ShapePattern(
                        sequence = seq,
                        repeatUnitSize = 3,
                        options = (listOf(ans) + others).shuffled(rng)
                    )
                } else if (idx == 1) {
                    // نمط مضاعفة ×٢ أو زيادة ثابتة واضحة
                    val useDouble = rng.nextBoolean()
                    if (useDouble) {
                        val seq = listOf(2, 4, 8, 16, 32)
                        Island4Puzzle.NumberPattern(
                            sequence = seq,
                            ruleLabel = "× ٢",
                            options = listOf(32, 24, 28).shuffled(rng)
                        )
                    } else {
                        val step = listOf(4, 6, 7)[rng.nextInt(3)]
                        val start = rng.nextInt(2, 8)
                        val seq = List(5) { i -> start + i * step }
                        Island4Puzzle.NumberPattern(
                            sequence = seq,
                            ruleLabel = "+${step.toArabicIndicDigits()}",
                            options = buildNumberDistractors(seq[4], rng)
                        )
                    }
                } else {
                    val step = listOf(3, 5, 8)[rng.nextInt(3)]
                    val start = rng.nextInt(3, 12)
                    val seq = List(5) { i -> start + i * step }
                    Island4Puzzle.NumberPattern(
                        sequence = seq,
                        ruleLabel = "+${step.toArabicIndicDigits()}",
                        options = buildNumberDistractors(seq[4], rng)
                    )
                }
            }
        }
        patterns.add(puzzle)
    }

    // ترتيب متناوب ممتع: صندوق -> نمط -> صندوق -> نمط -> صندوق -> نمط (6 ألغاز)
    return buildList {
        for (i in 0 until 3) {
            add(chests[i])
            add(patterns[i])
        }
    }
}

/**
 * النشاط الثاني في الجزيرة 4: لعبة «صندوق الكنز والأنماط» (6 ألغاز رياضية ذكية).
 * - 3 ألغاز صندوق كنز سري (العدد المجهول): طيران المفتاح الذهبي للقفل وفتح الغطاء بنور وعملات ونجوم.
 * - 3 ألغاز أنماط ملوّنة على شريط حجري أنيق بـ 5 خانات (أشكال فيكتور أو أنماط عددية في المتقدم).
 */
@Composable
internal fun MathTreasureAndPatternsActivity(
    activeLevel: MathDifficultyLevel,
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roundSeed by remember(activeLevel) { mutableIntStateOf(1) }
    val puzzles = remember(activeLevel, roundSeed) {
        generateTreasureAndPatternsRound(activeLevel, roundSeed)
    }
    var puzzleIndex by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var solvedCount by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var wrongAttemptsInRound by remember(activeLevel, roundSeed) { mutableIntStateOf(0) }
    var roundFinished by remember(activeLevel, roundSeed) { mutableStateOf(false) }

    val currentPuzzle = puzzles.getOrElse(puzzleIndex) { puzzles.first() }
    val scope = rememberCoroutineScope()

    var isLocked by remember(puzzleIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var isSolved by remember(puzzleIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var showHint by remember(puzzleIndex, roundSeed, activeLevel) { mutableStateOf(false) }
    var wrongIndex by remember(puzzleIndex, roundSeed, activeLevel) { mutableStateOf<Int?>(null) }
    var wrongShakeTrigger by remember(puzzleIndex, roundSeed, activeLevel) { mutableIntStateOf(0) }

    // حركات الصندوق السري (المفتاح + فتح الغطاء + تناثر العملات والنجوم)
    val keyFlyProgress = remember(puzzleIndex, roundSeed, activeLevel) { Animatable(0f) }
    val chestOpenProgress = remember(puzzleIndex, roundSeed, activeLevel) { Animatable(0f) }
    var treasureParticles by remember(puzzleIndex, roundSeed, activeLevel) {
        mutableStateOf<List<TreasureCoinParticle>>(emptyList())
    }

    // حركات النمط الملوّن (انطلاق الشكل/الرقم بمسار قوسي + ارتداد مرن عند الاستقرار)
    val patternFlyProgress = remember(puzzleIndex, roundSeed, activeLevel) { Animatable(0f) }
    val patternLandScale = remember(puzzleIndex, roundSeed, activeLevel) { Animatable(1f) }
    val labeebBounceY = remember(puzzleIndex, roundSeed, activeLevel) { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "treasure_hint_pulse")
    val hintGlow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_glow"
    )

    val spokenInstruction = when (currentPuzzle) {
        is Island4Puzzle.SecretChest -> MathOasisSpokenCatalog.INSTR_OPEN_TREASURE_CHEST
        is Island4Puzzle.ShapePattern, is Island4Puzzle.NumberPattern -> MathOasisSpokenCatalog.INSTR_FIND_MISSING_PATTERN
    }

    LaunchedEffect(puzzleIndex, roundSeed, activeLevel) {
        if ((puzzleIndex == 0 || puzzleIndex == 1) && !roundFinished) {
            engine.speak(spokenInstruction)
        }
    }

    // فيزياء تناثر العملات والنجوم من صندوق الكنز عند الفتح
    LaunchedEffect(isSolved, puzzleIndex, roundSeed, activeLevel) {
        if (!isSolved || currentPuzzle !is Island4Puzzle.SecretChest) return@LaunchedEffect
        var prevNanos = 0L
        while (treasureParticles.isNotEmpty() || chestOpenProgress.value < 0.99f) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L && treasureParticles.isNotEmpty()) {
                    val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    treasureParticles = treasureParticles.mapNotNull { p ->
                        val nextAlpha = p.alpha - dt * 0.72f
                        if (nextAlpha <= 0.02f) {
                            null
                        } else {
                            p.copy(
                                x = p.x + p.vx * dt,
                                y = p.y + p.vy * dt,
                                vy = p.vy + 1.15f * dt,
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
            title = "مكتشف الكنوز والأنماط!",
            subtitle = "حللت ${puzzles.size.toArabicIndicDigits()} ألغاز رياضية وفتحت كل الكنوز",
            earnedStars = earnedStars,
            accentFill = Color(0xFF8B5CF6),
            accentShadow = Color(0xFF6D28D9),
            onPlayAgain = {
                engine.stopAllOasisAudio()
                roundSeed += 1
                puzzleIndex = 0
                solvedCount = 0
                wrongAttemptsInRound = 0
                roundFinished = false
            },
            modifier = modifier
        )
        return
    }

    fun finishStepAndAdvance() {
        scope.launch {
            delay(1350)
            if (puzzleIndex + 1 < puzzles.size) {
                puzzleIndex += 1
            } else {
                val stars = when {
                    wrongAttemptsInRound <= 1 -> 3
                    wrongAttemptsInRound <= 3 -> 2
                    else -> 1
                }
                engine.recordGameStarWin(gameId = MathGameId.SECRET_BOX, earnedStars = stars)
                engine.recordGameStarWin(gameId = MathGameId.PATTERN_PUZZLE, earnedStars = stars)
                roundFinished = true
            }
        }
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
        // شريط التقدّم للجولة (6 ألغاز)
        BalloonsPuzzlesProgressHeader(
            currentIndex = puzzleIndex,
            totalCount = puzzles.size,
            solvedCount = solvedCount,
            accentColor = Color(0xFF8B5CF6),
            titleBadge = if (currentPuzzle is Island4Puzzle.SecretChest) "صندوق الكنز السري" else "لغز النمط الملوّن"
        )

        // لَبيب + نص اللغز + أزرار الاستماع والتلميح
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .graphicsLayer { translationY = labeebBounceY.value },
                contentAlignment = Alignment.Center
            ) {
                LabeebMascot(modifier = Modifier.fillMaxSize())
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.96f),
                shadowElevation = 3.dp,
                border = BorderStroke(1.8.dp, Color(0xFFDDD6FE)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when (currentPuzzle) {
                            is Island4Puzzle.SecretChest -> currentPuzzle.promptTitle
                            is Island4Puzzle.ShapePattern -> "اكتشف الشكل الناقص لتكملة النمط الملوّن"
                            is Island4Puzzle.NumberPattern -> "اكتشف العدد الناقص لتكملة النمط"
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
                            onClick = { engine.speak(spokenInstruction) },
                            fillColor = Color(0xFF0EA5E9),
                            shadowColor = Color(0xFF0369A1),
                            cornerRadius = 14.dp,
                            lipDepth = 3.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            testTagValue = "treasure_speak_btn"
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
                            testTagValue = "treasure_hint_btn"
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

        // المسرح الرئيسي حسب نوع اللغز (صندوق الكنز أو شريط النمط الحجري)
        when (currentPuzzle) {
            is Island4Puzzle.SecretChest -> {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFFFFFBEB),
                    shadowElevation = 5.dp,
                    border = BorderStroke(2.2.dp, Color(0xFFFCD34D)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(282.dp)
                        .testTag("treasure_chest_stage_canvas")
                ) {
                    SecretTreasureChestCanvas(
                        puzzle = currentPuzzle,
                        isSolved = isSolved,
                        keyFlyProgress = keyFlyProgress.value,
                        chestOpenProgress = chestOpenProgress.value,
                        showHint = showHint,
                        particles = treasureParticles,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 3 أزرار مفاتيح ذهبية ثلاثية الأبعاد
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val palettes = listOf(
                        Color(0xFFF59E0B) to Color(0xFFB45309),
                        Color(0xFF8B5CF6) to Color(0xFF6D28D9),
                        Color(0xFF0EA5E9) to Color(0xFF0369A1)
                    )
                    currentPuzzle.options.forEachIndexed { idx, optVal ->
                        val shakeAnim = remember(idx, puzzleIndex, roundSeed) { Animatable(0f) }
                        LaunchedEffect(wrongShakeTrigger) {
                            if (wrongIndex == idx && wrongShakeTrigger > 0) {
                                shakeAnim.snapTo(0f)
                                listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                                    shakeAnim.animateTo(target, tween(45))
                                }
                            }
                        }
                        val (fill, shadow) = palettes[idx % palettes.size]
                        val correctChosen = isSolved && optVal == currentPuzzle.answerValue

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { translationX = shakeAnim.value }
                        ) {
                            MathPlayful3DButton(
                                onClick = {
                                    if (isLocked) return@MathPlayful3DButton
                                    if (optVal == currentPuzzle.answerValue) {
                                        isLocked = true
                                        isSolved = true
                                        solvedCount += 1

                                        scope.launch {
                                            // 1) طيران المفتاح الذهبي بمسار قوسي إلى القفل
                                            keyFlyProgress.snapTo(0f)
                                            keyFlyProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                                            )
                                            sfxPlayer.playSnap()

                                            // 2) فتح غطاء الصندوق بضوء ذهبي وتناثر العملات والنجوم
                                            val rng = Random(puzzleIndex * 431 + optVal * 17)
                                            treasureParticles = List(20) { i ->
                                                val angle = (-PI * 0.85 + rng.nextDouble() * PI * 0.70)
                                                val speed = 0.28f + rng.nextFloat() * 0.36f
                                                TreasureCoinParticle(
                                                    x = 0.50f + (rng.nextFloat() - 0.5f) * 0.14f,
                                                    y = 0.62f,
                                                    vx = (cos(angle) * speed).toFloat(),
                                                    vy = (sin(angle) * speed).toFloat() - 0.18f,
                                                    radius = 5.5f + rng.nextFloat() * 3.5f,
                                                    isStar = i % 3 == 0,
                                                    alpha = 1f
                                                )
                                            }
                                            chestOpenProgress.snapTo(0f)
                                            chestOpenProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(dampingRatio = 0.52f, stiffness = 240f)
                                            )
                                            sfxPlayer.playWin()
                                            onCelebrateConfetti()
                                            engine.speak(MathOasisSpokenCatalog.PRAISE_EXCELLENT)

                                            launch {
                                                labeebBounceY.animateTo(-20f, spring(stiffness = 460f))
                                                labeebBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f))
                                            }
                                            finishStepAndAdvance()
                                        }
                                    } else {
                                        wrongAttemptsInRound += 1
                                        wrongIndex = idx
                                        wrongShakeTrigger += 1
                                        sfxPlayer.playTry()
                                        engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                                    }
                                },
                                fillColor = if (correctChosen) Color(0xFF22C55E) else fill,
                                shadowColor = if (correctChosen) Color(0xFF15803D) else shadow,
                                cornerRadius = 22.dp,
                                lipDepth = 5.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                testTagValue = "treasure_key_choice_$idx"
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VpnKey,
                                        contentDescription = "مفتاح ${optVal.toArabicIndicDigits()}",
                                        tint = Color(0xFFFEF08A),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = optVal.toArabicIndicDigits(),
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 24.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is Island4Puzzle.ShapePattern -> {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFFF5F3FF),
                    shadowElevation = 5.dp,
                    border = BorderStroke(2.2.dp, Color(0xFFC4B5FD)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .testTag("shape_pattern_stage_canvas")
                ) {
                    StonePatternStripCanvas(
                        shapeSequence = currentPuzzle.sequence,
                        numberSequence = null,
                        repeatUnitSize = currentPuzzle.repeatUnitSize,
                        ruleLabel = null,
                        isSolved = isSolved,
                        flyProgress = patternFlyProgress.value,
                        landScale = patternLandScale.value,
                        showHint = showHint,
                        hintGlow = hintGlow,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 3 أزرار اختيارات أشكال فيكتور كبيرة ثلاثية الأبعاد
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    currentPuzzle.options.forEachIndexed { idx, shapeKind ->
                        val shakeAnim = remember(idx, puzzleIndex, roundSeed) { Animatable(0f) }
                        LaunchedEffect(wrongShakeTrigger) {
                            if (wrongIndex == idx && wrongShakeTrigger > 0) {
                                shakeAnim.snapTo(0f)
                                listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                                    shakeAnim.animateTo(target, tween(45))
                                }
                            }
                        }
                        val correctChosen = isSolved && shapeKind == currentPuzzle.answerShape

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { translationX = shakeAnim.value }
                        ) {
                            MathPlayful3DButton(
                                onClick = {
                                    if (isLocked) return@MathPlayful3DButton
                                    if (shapeKind == currentPuzzle.answerShape) {
                                        isLocked = true
                                        isSolved = true
                                        solvedCount += 1

                                        scope.launch {
                                            patternFlyProgress.snapTo(0f)
                                            patternFlyProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                                            )
                                            sfxPlayer.playSnap()
                                            patternLandScale.snapTo(1.28f)
                                            patternLandScale.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(dampingRatio = 0.40f, stiffness = 400f)
                                            )
                                            sfxPlayer.playWin()
                                            onCelebrateConfetti()
                                            engine.speakSequence(
                                                shapeKind.spokenName,
                                                MathOasisSpokenCatalog.PRAISE_EXCELLENT
                                            )
                                            launch {
                                                labeebBounceY.animateTo(-20f, spring(stiffness = 460f))
                                                labeebBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f))
                                            }
                                            finishStepAndAdvance()
                                        }
                                    } else {
                                        wrongAttemptsInRound += 1
                                        wrongIndex = idx
                                        wrongShakeTrigger += 1
                                        sfxPlayer.playTry()
                                        engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                                    }
                                },
                                fillColor = if (correctChosen) Color(0xFF22C55E) else Color.White,
                                shadowColor = if (correctChosen) Color(0xFF15803D) else Color(0xFFCBD5E1),
                                cornerRadius = 22.dp,
                                lipDepth = 5.dp,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.fillMaxWidth(),
                                testTagValue = "pattern_shape_choice_$idx"
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Canvas(modifier = Modifier.size(38.dp)) {
                                        drawPatternVectorShape(
                                            kind = shapeKind,
                                            center = Offset(size.width / 2f, size.height / 2f),
                                            radius = size.minDimension * 0.42f
                                        )
                                    }
                                    Text(
                                        text = shapeKind.arabicName,
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        color = if (correctChosen) Color.White else MathWorldPalette.InkDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is Island4Puzzle.NumberPattern -> {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFFF5F3FF),
                    shadowElevation = 5.dp,
                    border = BorderStroke(2.2.dp, Color(0xFFC4B5FD)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .testTag("number_pattern_stage_canvas")
                ) {
                    StonePatternStripCanvas(
                        shapeSequence = null,
                        numberSequence = currentPuzzle.sequence,
                        repeatUnitSize = 2,
                        ruleLabel = currentPuzzle.ruleLabel,
                        isSolved = isSolved,
                        flyProgress = patternFlyProgress.value,
                        landScale = patternLandScale.value,
                        showHint = showHint,
                        hintGlow = hintGlow,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 3 أزرار اختيارات عددية كبيرة ثلاثية الأبعاد
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val palettes = listOf(
                        Color(0xFF8B5CF6) to Color(0xFF6D28D9),
                        Color(0xFF0EA5E9) to Color(0xFF0369A1),
                        Color(0xFF10B981) to Color(0xFF047857)
                    )
                    currentPuzzle.options.forEachIndexed { idx, optVal ->
                        val shakeAnim = remember(idx, puzzleIndex, roundSeed) { Animatable(0f) }
                        LaunchedEffect(wrongShakeTrigger) {
                            if (wrongIndex == idx && wrongShakeTrigger > 0) {
                                shakeAnim.snapTo(0f)
                                listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                                    shakeAnim.animateTo(target, tween(45))
                                }
                            }
                        }
                        val (fill, shadow) = palettes[idx % palettes.size]
                        val correctChosen = isSolved && optVal == currentPuzzle.answerNumber

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { translationX = shakeAnim.value }
                        ) {
                            MathPlayful3DButton(
                                onClick = {
                                    if (isLocked) return@MathPlayful3DButton
                                    if (optVal == currentPuzzle.answerNumber) {
                                        isLocked = true
                                        isSolved = true
                                        solvedCount += 1

                                        scope.launch {
                                            patternFlyProgress.snapTo(0f)
                                            patternFlyProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                                            )
                                            sfxPlayer.playSnap()
                                            patternLandScale.snapTo(1.28f)
                                            patternLandScale.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(dampingRatio = 0.40f, stiffness = 400f)
                                            )
                                            sfxPlayer.playWin()
                                            onCelebrateConfetti()
                                            engine.speak(MathOasisSpokenCatalog.PRAISE_EXCELLENT)
                                            launch {
                                                labeebBounceY.animateTo(-20f, spring(stiffness = 460f))
                                                labeebBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f))
                                            }
                                            finishStepAndAdvance()
                                        }
                                    } else {
                                        wrongAttemptsInRound += 1
                                        wrongIndex = idx
                                        wrongShakeTrigger += 1
                                        sfxPlayer.playTry()
                                        engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                                    }
                                },
                                fillColor = if (correctChosen) Color(0xFF22C55E) else fill,
                                shadowColor = if (correctChosen) Color(0xFF15803D) else shadow,
                                cornerRadius = 22.dp,
                                lipDepth = 5.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                testTagValue = "pattern_num_choice_$idx"
                            ) {
                                Text(
                                    text = optVal.toArabicIndicDigits(),
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 25.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SecretTreasureChestCanvas(
    puzzle: Island4Puzzle.SecretChest,
    isSolved: Boolean,
    keyFlyProgress: Float,
    chestOpenProgress: Float,
    showHint: Boolean,
    particles: List<TreasureCoinParticle>,
    modifier: Modifier = Modifier
) {
    val tajawalTypeface = rememberMathTajawalBoldTypeface()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. خلفية جزيرة الكنز الدافئة
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFEF9C3), Color(0xFFFFFBEB), Color(0xFFFDE68A))
            )
        )

        // أرضية رملية ناعمة أسفل الصندوق
        val groundY = h * 0.84f
        drawOval(
            color = Color(0xFFF59E0B).copy(alpha = 0.24f),
            topLeft = Offset(w * 0.14f, groundY - 12.dp.toPx()),
            size = Size(w * 0.72f, 26.dp.toPx())
        )

        // 2. شريط المعادلة أو لغز التفاح في الأعلى بوضوح
        val eqY = h * 0.15f
        if (puzzle.isAppleRiddle) {
            // رسم لغز التفاح (تفاحتان = ٨، كم التفاحة الواحدة؟)
            val appleR = 13.dp.toPx()
            val appleStartX = w * 0.5f - (puzzle.appleCount * 30.dp.toPx()) / 2f - 42.dp.toPx()
            for (i in 0 until puzzle.appleCount) {
                drawMiniRiddleApple(Offset(appleStartX + i * 28.dp.toPx(), eqY), appleR)
            }
            val eqPaint = Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.parseColor("#0F172A")
                textSize = 18.dp.toPx()
                textAlign = Paint.Align.CENTER
                typeface = tajawalTypeface
            }
            val fm = eqPaint.fontMetrics
            val baseY = eqY - (fm.ascent + fm.descent) / 2f
            drawContext.canvas.nativeCanvas.drawText(
                "= ${puzzle.totalForHint.toArabicIndicDigits()}   |   التفاحة الواحدة = ${if (isSolved) puzzle.answerValue.toArabicIndicDigits() else "؟"}",
                w * 0.56f,
                baseY,
                eqPaint
            )
        } else {
            // معادلة مع أيقونة صندوق ذهبي صغير مكان المجهول
            val boxSize = 36.dp.toPx()
            val boxCenterX = w * 0.50f
            val eqPaint = Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.parseColor("#0F172A")
                textSize = 23.dp.toPx()
                textAlign = Paint.Align.RIGHT
                typeface = tajawalTypeface
            }
            val fm = eqPaint.fontMetrics
            val baseY = eqY - (fm.ascent + fm.descent) / 2f

            // الجزء الأيسر (LTR: ٤ +)
            drawContext.canvas.nativeCanvas.drawText(
                puzzle.equationLeftPart,
                boxCenterX - boxSize * 0.72f,
                baseY,
                eqPaint
            )
            // صندوق المجهول في الوسط
            drawRoundRect(
                color = if (isSolved) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                topLeft = Offset(boxCenterX - boxSize / 2f, eqY - boxSize / 2f),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = if (isSolved) Color(0xFF22C55E) else Color(0xFFD97706),
                topLeft = Offset(boxCenterX - boxSize / 2f, eqY - boxSize / 2f),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 2.4.dp.toPx())
            )
            val boxPaint = Paint().apply {
                isAntiAlias = true
                color = if (isSolved) android.graphics.Color.parseColor("#15803D") else android.graphics.Color.parseColor("#B45309")
                textSize = 21.dp.toPx()
                textAlign = Paint.Align.CENTER
                typeface = tajawalTypeface
            }
            val bfm = boxPaint.fontMetrics
            drawContext.canvas.nativeCanvas.drawText(
                if (isSolved) puzzle.answerValue.toArabicIndicDigits() else "؟",
                boxCenterX,
                eqY - (bfm.ascent + bfm.descent) / 2f,
                boxPaint
            )

            // الجزء الأيمن (= ٩)
            val rightPaint = Paint(eqPaint).apply { textAlign = Paint.Align.LEFT }
            drawContext.canvas.nativeCanvas.drawText(
                puzzle.equationRightPart,
                boxCenterX + boxSize * 0.72f,
                baseY,
                rightPaint
            )
        }

        // 3. شريط التلميح البصري (مكعبات ملونة تبيّن الجزء الموجود والناقص للوصول للهدف)
        if (showHint) {
            val barY = h * 0.28f
            val barW = w * 0.80f
            val barH = 22.dp.toPx()
            val barLeft = (w - barW) / 2f

            if (puzzle.groupsForHint > 0) {
                // تقسيم متساوٍ للضرب أو لغز التفاح
                val gCount = puzzle.groupsForHint.coerceAtMost(8)
                val gap = 5.dp.toPx()
                val segW = (barW - gap * (gCount - 1)) / gCount
                for (g in 0 until gCount) {
                    val sx = barLeft + g * (segW + gap)
                    drawRoundRect(
                        color = Color(0xFF14B8A6).copy(alpha = 0.22f),
                        topLeft = Offset(sx, barY),
                        size = Size(segW, barH),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF0F766E),
                        topLeft = Offset(sx, barY),
                        size = Size(segW, barH),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            } else {
                val totalCubes = puzzle.totalForHint.coerceIn(2, 20)
                val gap = 3.dp.toPx()
                val cubeW = min(20.dp.toPx(), (barW - gap * (totalCubes - 1)) / totalCubes)
                val actualTotalW = totalCubes * cubeW + (totalCubes - 1) * gap
                val startX = (w - actualTotalW) / 2f
                for (i in 0 until totalCubes) {
                    val cx = startX + i * (cubeW + gap)
                    val isKnown = i < puzzle.knownPartForHint
                    drawRoundRect(
                        color = if (isKnown) Color(0xFF0EA5E9) else Color(0xFFFACC15).copy(alpha = 0.35f),
                        topLeft = Offset(cx, barY),
                        size = Size(cubeW, barH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        color = if (isKnown) Color(0xFF0369A1) else Color(0xFFD97706),
                        topLeft = Offset(cx, barY),
                        size = Size(cubeW, barH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }

        // 4. شعاع الضوء الذهبي الدافئ عند فتح الصندوق
        val chestW = min(w * 0.44f, 152.dp.toPx())
        val chestH = 92.dp.toPx()
        val chestLeft = w * 0.5f - chestW / 2f
        val chestTop = h * 0.50f
        val chestCenterX = w * 0.5f

        if (chestOpenProgress > 0.05f) {
            val rayAlpha = (chestOpenProgress * 0.62f).coerceIn(0f, 0.65f)
            val rayPath = Path().apply {
                moveTo(chestLeft + 14.dp.toPx(), chestTop + 26.dp.toPx())
                lineTo(chestLeft - 38.dp.toPx(), chestTop - 68.dp.toPx())
                lineTo(chestLeft + chestW + 38.dp.toPx(), chestTop - 68.dp.toPx())
                lineTo(chestLeft + chestW - 14.dp.toPx(), chestTop + 26.dp.toPx())
                close()
            }
            drawPath(
                path = rayPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFEF08A).copy(alpha = 0f), Color(0xFFFACC15).copy(alpha = rayAlpha)),
                    startY = chestTop - 68.dp.toPx(),
                    endY = chestTop + 26.dp.toPx()
                )
            )
        }

        // 5. صندوق الكنز الخشبي بحدود ذهبية وقفل
        // جسم الصندوق السفلي
        val bodyTop = chestTop + chestH * 0.34f
        val bodyH = chestH * 0.66f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFB45309), Color(0xFF92400E), Color(0xFF78350F)),
                startY = bodyTop,
                endY = bodyTop + bodyH
            ),
            topLeft = Offset(chestLeft, bodyTop),
            size = Size(chestW, bodyH),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        // شرائط ذهبية عمودية وأفقية على الصندوق
        val bandW = 12.dp.toPx()
        drawRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(chestLeft + chestW * 0.16f, bodyTop),
            size = Size(bandW, bodyH)
        )
        drawRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(chestLeft + chestW * 0.84f - bandW, bodyTop),
            size = Size(bandW, bodyH)
        )
        drawRoundRect(
            color = Color(0xFFFBBF24),
            topLeft = Offset(chestLeft, bodyTop),
            size = Size(chestW, bodyH),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 3.5.dp.toPx())
        )

        // داخل الصندوق المضيء بالكنز عند فتح الغطاء
        if (chestOpenProgress > 0.05f) {
            drawRoundRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(chestLeft + 6.dp.toPx(), bodyTop - 6.dp.toPx()),
                size = Size(chestW - 12.dp.toPx(), 14.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        // غطاء الصندوق المقوّس (يرتفع وينفتح بسلاسة عند الحل)
        val lidLiftY = chestOpenProgress * 28.dp.toPx()
        val lidH = chestH * 0.38f * (1f - chestOpenProgress * 0.32f)
        val lidTop = chestTop - lidLiftY
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD97706), Color(0xFFB45309)),
                startY = lidTop,
                endY = lidTop + lidH
            ),
            topLeft = Offset(chestLeft - 3.dp.toPx(), lidTop),
            size = Size(chestW + 6.dp.toPx(), lidH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFFDE68A),
            topLeft = Offset(chestLeft - 3.dp.toPx(), lidTop),
            size = Size(chestW + 6.dp.toPx(), lidH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(width = 3.dp.toPx())
        )

        // القفل الذهبي في وسط الصندوق
        val lockW = 28.dp.toPx()
        val lockH = 30.dp.toPx()
        val lockCenter = Offset(chestCenterX, bodyTop + 10.dp.toPx())
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309)),
                startY = lockCenter.y - lockH / 2f,
                endY = lockCenter.y + lockH / 2f
            ),
            topLeft = Offset(lockCenter.x - lockW / 2f, lockCenter.y - lockH / 2f),
            size = Size(lockW, lockH),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF451A03),
            radius = 4.dp.toPx(),
            center = Offset(lockCenter.x, lockCenter.y - 2.dp.toPx())
        )
        drawLine(
            color = Color(0xFF451A03),
            start = Offset(lockCenter.x, lockCenter.y),
            end = Offset(lockCenter.x, lockCenter.y + 8.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // 6. المفتاح الذهبي الطائر بمسار قوسي إلى القفل
        if (isSolved && keyFlyProgress > 0.01f && chestOpenProgress < 0.8f) {
            val t = keyFlyProgress.coerceIn(0f, 1f)
            val startPos = Offset(w * 0.22f, h * 0.90f)
            val arcLift = sin(t * PI).toFloat() * 64.dp.toPx()
            val curX = startPos.x + (lockCenter.x - startPos.x) * t
            val curY = startPos.y + (lockCenter.y - startPos.y) * t - arcLift
            drawGoldenKeyGlyph(center = Offset(curX, curY), scale = 1.0f)
        }

        // 7. تناثر العملات والنجوم الذهبية عند فتح الصندوق
        particles.forEach { p ->
            val center = Offset(p.x * w, p.y * h)
            val r = p.radius.dp.toPx()
            if (p.isStar) {
                drawMathFivePointStar(
                    center = center,
                    outerRadius = r * 1.1f,
                    innerRadius = r * 0.48f,
                    filled = true
                )
            } else {
                drawCircle(color = Color(0xFFFACC15).copy(alpha = p.alpha), radius = r, center = center)
                drawCircle(
                    color = Color(0xFFB45309).copy(alpha = p.alpha),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawMiniRiddleApple(center: Offset, r: Float) {
    drawCircle(color = Color(0xFFEF4444), radius = r, center = center)
    drawCircle(color = Color.White.copy(alpha = 0.45f), radius = r * 0.26f, center = Offset(center.x - r * 0.32f, center.y - r * 0.28f))
    drawLine(
        color = Color(0xFF78350F),
        start = Offset(center.x, center.y - r * 0.85f),
        end = Offset(center.x + 2.dp.toPx(), center.y - r * 1.32f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawOval(
        color = Color(0xFF22C55E),
        topLeft = Offset(center.x + 1.dp.toPx(), center.y - r * 1.38f),
        size = Size(8.dp.toPx(), 4.5.dp.toPx())
    )
}

private fun DrawScope.drawGoldenKeyGlyph(center: Offset, scale: Float) {
    val r = 9.dp.toPx() * scale
    // رأس المفتاح الحلقي
    drawCircle(color = Color(0xFFFACC15), radius = r, center = Offset(center.x - r * 1.1f, center.y))
    drawCircle(color = Color(0xFFB45309), radius = r, center = Offset(center.x - r * 1.1f, center.y), style = Stroke(width = 2.2.dp.toPx()))
    drawCircle(color = Color(0xFFFFFBEB), radius = r * 0.42f, center = Offset(center.x - r * 1.1f, center.y))
    // ساق المفتاح وأسنانه
    drawLine(
        color = Color(0xFFF59E0B),
        start = Offset(center.x - r * 0.1f, center.y),
        end = Offset(center.x + r * 1.7f, center.y),
        strokeWidth = 4.5.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFF59E0B),
        start = Offset(center.x + r * 1.0f, center.y),
        end = Offset(center.x + r * 1.0f, center.y + r * 0.72f),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFF59E0B),
        start = Offset(center.x + r * 1.55f, center.y),
        end = Offset(center.x + r * 1.55f, center.y + r * 0.72f),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round
    )
}

@Composable
private fun StonePatternStripCanvas(
    shapeSequence: List<PatternShapeKind>?,
    numberSequence: List<Int>?,
    repeatUnitSize: Int,
    ruleLabel: String?,
    isSolved: Boolean,
    flyProgress: Float,
    landScale: Float,
    showHint: Boolean,
    hintGlow: Float,
    modifier: Modifier = Modifier
) {
    val tajawalTypeface = rememberMathTajawalBoldTypeface()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. خلفية قلعة الألغاز الهادئة
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFEDE9FE), Color(0xFFF5F3FF), Color(0xFFE0F2FE))
            )
        )

        // 2. الشريط الحجري الأنيق بـ 5 خانات (تقرأ بالعربية من اليمين إلى اليسار: الخانة 0 يميناً -> الخانة 4 يساراً)
        val stripPadX = 14.dp.toPx()
        val stripW = w - stripPadX * 2f
        val stripH = 104.dp.toPx()
        val stripTop = h * 0.34f

        // ظل الشريط الحجري
        drawRoundRect(
            color = Color(0xFF475569).copy(alpha = 0.22f),
            topLeft = Offset(stripPadX, stripTop + 6.dp.toPx()),
            size = Size(stripW, stripH),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
        )
        // جسم اللوح الحجري المنحوت
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFF94A3B8)),
                startY = stripTop,
                endY = stripTop + stripH
            ),
            topLeft = Offset(stripPadX, stripTop),
            size = Size(stripW, stripH),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.8f),
            topLeft = Offset(stripPadX, stripTop),
            size = Size(stripW, stripH),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )

        // 3. الخانات الـ 5 المحفورة داخل اللوح الحجري
        val innerPad = 10.dp.toPx()
        val gap = 7.dp.toPx()
        val slotW = (stripW - innerPad * 2f - gap * 4f) / 5f
        val slotH = stripH - 22.dp.toPx()
        val slotTop = stripTop + 11.dp.toPx()

        // فهرس بصري معكوس ليتطابق مع القراءة العربية RTL: index 0 أقصى اليمين -> index 4 أقصى اليسار
        val slotLeftByIdx = List(5) { seqIdx ->
            val visualFromLeft = 4 - seqIdx
            stripPadX + innerPad + visualFromLeft * (slotW + gap)
        }

        // وميض وحدة التكرار عند تفعيل التلميح البصري
        if (showHint && shapeSequence != null) {
            val rightEdge = slotLeftByIdx[0] + slotW + 4.dp.toPx()
            val leftEdge = slotLeftByIdx[(repeatUnitSize - 1).coerceIn(1, 3)] - 4.dp.toPx()
            val pulseAlpha = 0.45f + hintGlow * 0.55f
            drawRoundRect(
                color = Color(0xFFFACC15).copy(alpha = pulseAlpha * 0.25f),
                topLeft = Offset(leftEdge, slotTop - 6.dp.toPx()),
                size = Size(rightEdge - leftEdge, slotH + 12.dp.toPx()),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFF59E0B).copy(alpha = pulseAlpha),
                topLeft = Offset(leftEdge, slotTop - 6.dp.toPx()),
                size = Size(rightEdge - leftEdge, slotH + 12.dp.toPx()),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 3.2.dp.toPx())
            )
        }

        // أقواس القاعدة للأنماط العددية عند التلميح البصري
        if (showHint && ruleLabel != null) {
            for (i in 0 until 3) {
                val x1 = slotLeftByIdx[i] + slotW / 2f
                val x2 = slotLeftByIdx[i + 1] + slotW / 2f
                val midX = (x1 + x2) / 2f
                val baseY = stripTop - 6.dp.toPx()
                val peakY = baseY - 26.dp.toPx()

                val arc = Path().apply {
                    moveTo(x1, baseY)
                    quadraticTo(midX, peakY, x2, baseY)
                }
                drawPath(
                    path = arc,
                    color = Color(0xFFD97706),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                val pillW = 34.dp.toPx()
                val pillH = 20.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFFACC15),
                    topLeft = Offset(midX - pillW / 2f, peakY - 6.dp.toPx()),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
                val rPaint = Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#0F172A")
                    textSize = 12.dp.toPx()
                    textAlign = Paint.Align.CENTER
                    typeface = tajawalTypeface
                }
                val rfm = rPaint.fontMetrics
                drawContext.canvas.nativeCanvas.drawText(
                    ruleLabel,
                    midX,
                    peakY - 6.dp.toPx() + pillH / 2f - (rfm.ascent + rfm.descent) / 2f,
                    rPaint
                )
            }
        }

        for (seqIdx in 0 until 5) {
            val left = slotLeftByIdx[seqIdx]
            val center = Offset(left + slotW / 2f, slotTop + slotH / 2f)
            val isMissingSlot = seqIdx == 4

            if (isMissingSlot && !isSolved) {
                // الخانة الخامسة الفارغة بإطار منقط متوهج وعلامة ؟
                drawRoundRect(
                    color = Color(0xFFFFFBEB),
                    topLeft = Offset(left, slotTop),
                    size = Size(slotW, slotH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(left, slotTop),
                    size = Size(slotW, slotH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                    )
                )
                val qPaint = Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#B45309")
                    textSize = min(slotW * 0.56f, 26.dp.toPx())
                    textAlign = Paint.Align.CENTER
                    typeface = tajawalTypeface
                }
                val qfm = qPaint.fontMetrics
                drawContext.canvas.nativeCanvas.drawText(
                    "؟",
                    center.x,
                    center.y - (qfm.ascent + qfm.descent) / 2f,
                    qPaint
                )
            } else {
                // خلفية الخانة الحجرية البيضاء المشرقة
                drawRoundRect(
                    color = if (isMissingSlot && isSolved) Color(0xFFDCFCE7) else Color.White,
                    topLeft = Offset(left, slotTop),
                    size = Size(slotW, slotH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                drawRoundRect(
                    color = if (isMissingSlot && isSolved) Color(0xFF22C55E) else Color(0xFFCBD5E1),
                    topLeft = Offset(left, slotTop),
                    size = Size(slotW, slotH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 1.8.dp.toPx())
                )

                val drawCenter = if (isMissingSlot && isSolved) {
                    val t = flyProgress.coerceIn(0f, 1f)
                    val startPos = Offset(w * 0.5f, h * 0.94f)
                    val arcLift = sin(t * PI).toFloat() * 44.dp.toPx()
                    Offset(
                        startPos.x + (center.x - startPos.x) * t,
                        startPos.y + (center.y - startPos.y) * t - arcLift
                    )
                } else {
                    center
                }
                val itemScale = if (isMissingSlot && isSolved) landScale else 1f

                if (shapeSequence != null) {
                    drawPatternVectorShape(
                        kind = shapeSequence[seqIdx],
                        center = drawCenter,
                        radius = min(slotW, slotH) * 0.34f * itemScale
                    )
                } else if (numberSequence != null) {
                    val label = numberSequence[seqIdx].toArabicIndicDigits()
                    val numPaint = Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.parseColor("#0F172A")
                        textSize = min(slotW * 0.48f, if (label.length >= 2) 20.dp.toPx() else 24.dp.toPx()) * itemScale
                        textAlign = Paint.Align.CENTER
                        typeface = tajawalTypeface
                    }
                    val nfm = numPaint.fontMetrics
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        drawCenter.x,
                        drawCenter.y - (nfm.ascent + nfm.descent) / 2f,
                        numPaint
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPatternVectorShape(
    kind: PatternShapeKind,
    center: Offset,
    radius: Float
) {
    when (kind) {
        PatternShapeKind.CIRCLE -> {
            drawCircle(color = kind.fillColor, radius = radius, center = center)
            drawCircle(color = kind.strokeColor, radius = radius, center = center, style = Stroke(width = 2.4.dp.toPx()))
            drawCircle(color = Color.White.copy(alpha = 0.45f), radius = radius * 0.28f, center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f))
        }

        PatternShapeKind.SQUARE -> {
            val side = radius * 1.78f
            val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
            drawRoundRect(
                color = kind.fillColor,
                topLeft = topLeft,
                size = Size(side, side),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = kind.strokeColor,
                topLeft = topLeft,
                size = Size(side, side),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 2.4.dp.toPx())
            )
        }

        PatternShapeKind.TRIANGLE -> {
            val tri = Path().apply {
                moveTo(center.x, center.y - radius * 1.02f)
                lineTo(center.x + radius * 1.02f, center.y + radius * 0.84f)
                lineTo(center.x - radius * 1.02f, center.y + radius * 0.84f)
                close()
            }
            drawPath(path = tri, color = kind.fillColor)
            drawPath(
                path = tri,
                color = kind.strokeColor,
                style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round)
            )
        }

        PatternShapeKind.STAR -> {
            val starPath = Path()
            val outer = radius * 1.08f
            val inner = radius * 0.48f
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val angle = (-PI / 2.0) + i * (PI / 5.0)
                val x = center.x + (cos(angle) * r).toFloat()
                val y = center.y + (sin(angle) * r).toFloat()
                if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
            }
            starPath.close()
            drawPath(path = starPath, color = kind.fillColor)
            drawPath(
                path = starPath,
                color = kind.strokeColor,
                style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round)
            )
        }
    }
}
