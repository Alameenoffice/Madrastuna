package com.example.englishoasis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class BalloonRoundQuestion(
    val targetLabel: String,
    val isWord: Boolean,
    val promptEnglish: String,
    val promptArabic: String,
    val speakText: String,
    val options: List<String>,
    val balloonColors: List<Color>
)

private val BALLOON_PALETTE_CHOICES = listOf(
    Color(0xFFFF6B6B),
    Color(0xFF20C5B7),
    Color(0xFF8B5CF6),
    Color(0xFFF59E0B),
    Color(0xFF3B82F6),
    Color(0xFFEC4899)
)

private val BALLOON_SHORT_WORDS = listOf(
    "CAT" to "قطة",
    "DOG" to "كلب",
    "SUN" to "شمس",
    "CAR" to "سيارة",
    "BUS" to "حافلة",
    "PEN" to "قلم",
    "CUP" to "كوب",
    "RED" to "أحمر",
    "HAT" to "قبعة",
    "BEE" to "نحلة"
)

private fun generateBalloonSessionRounds(): List<BalloonRoundQuestion> {
    val allLetters = ('A'..'Z').map { it.toString() }
    val selectedLetters = allLetters.shuffled().take(3)
    val selectedWords = BALLOON_SHORT_WORDS.shuffled().take(2)
    val rounds = mutableListOf<BalloonRoundQuestion>()

    // 3 جولات حروف (A–Z)
    selectedLetters.forEach { target ->
        val distractors = allLetters.filter { it != target }.shuffled().take(3)
        val options = (distractors + target).shuffled()
        val colors = BALLOON_PALETTE_CHOICES.shuffled().take(4)
        rounds.add(
            BalloonRoundQuestion(
                targetLabel = target,
                isWord = false,
                promptEnglish = "Find the letter $target!",
                promptArabic = "فرقع بالون الحرف $target",
                speakText = "Find the letter $target!",
                options = options,
                balloonColors = colors
            )
        )
    }

    // جولتان كلمات قصيرة لزيادة التنوّع والحماس
    selectedWords.forEach { (word, arabic) ->
        val distractors = BALLOON_SHORT_WORDS.map { it.first }.filter { it != word }.shuffled().take(3)
        val options = (distractors + word).shuffled()
        val colors = BALLOON_PALETTE_CHOICES.shuffled().take(4)
        rounds.add(
            BalloonRoundQuestion(
                targetLabel = word,
                isWord = true,
                promptEnglish = "Find the word $word!",
                promptArabic = "فرقع بالون كلمة $word ($arabic)",
                speakText = "Find the word ${word.lowercase()}!",
                options = options,
                balloonColors = colors
            )
        )
    }
    return rounds
}

/**
 * اللعبة 1: «بالونات الحروف والأصوات» (5 جولات عشوائية):
 * سماء متدرّجة بسحب عائمة و4 بالونات لامعة مرسومة بـ Canvas تطفو وتتمايل، مع انفجار وجسيمات ملونة عند الإجابة الصحيحة.
 */
@Composable
fun EnglishBalloonPopGameScreen(
    schoolCode: String,
    studentId: String,
    studentName: String,
    studentGrade: String,
    isStudentParticipant: Boolean,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    isSpeaking: Boolean,
    speechPlayer: EnglishSpeechPlayer,
    onToggleSound: () -> Unit,
    onBackToArena: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    var sessionSeed by remember { mutableIntStateOf(0) }
    val rounds = remember(sessionSeed) { generateBalloonSessionRounds() }
    var roundIndex by remember(sessionSeed) { mutableIntStateOf(0) }
    var score by remember(sessionSeed) { mutableIntStateOf(0) }
    var streak by remember(sessionSeed) { mutableIntStateOf(0) }
    var bestStreak by remember(sessionSeed) { mutableIntStateOf(0) }
    var hadMistakeInRound by remember(sessionSeed, roundIndex) { mutableStateOf(false) }

    var poppedIndex by remember(sessionSeed, roundIndex) { mutableStateOf<Int?>(null) }
    val popProgress = remember(sessionSeed, roundIndex) { Animatable(0f) }
    var shakingIndex by remember(sessionSeed, roundIndex) { mutableStateOf<Int?>(null) }
    val shakeOffset = remember(sessionSeed, roundIndex) { Animatable(0f) }
    var feedbackBanner by remember(sessionSeed, roundIndex) { mutableStateOf<Pair<String, Boolean>?>(null) }
    var pipoMood by remember(sessionSeed, roundIndex) { mutableStateOf(PipoMood.IDLE) }
    var isAdvancing by remember(sessionSeed, roundIndex) { mutableStateOf(false) }
    var finishedAward by remember(sessionSeed) { mutableStateOf<GameSessionAwardResult?>(null) }

    val currentRound = rounds.getOrNull(roundIndex)

    // نطق مطلوب الجولة تلقائياً عند بدايتها
    LaunchedEffect(sessionSeed, roundIndex) {
        val q = rounds.getOrNull(roundIndex) ?: return@LaunchedEffect
        delay(240)
        speechPlayer.speakNormal(q.speakText)
    }

    val skyInfinite = rememberInfiniteTransition(label = "balloon_sky_anim")
    val cloudDrift by skyInfinite.animateFloat(
        initialValue = -0.15f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "balloon_cloud_drift"
    )
    val floatPhase by skyInfinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "balloon_float_phase"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(value = TextStyle(fontFamily = EnglishTajawalFont)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDarkMode) {
                                listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF282068))
                            } else {
                                listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFFDF8FF))
                            }
                        )
                    )
                    .testTag("english_balloon_game_screen")
            ) {
                // سحب ونجوم خفيفة في الخلفية السماوية بـ Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (isDarkMode) {
                        val stars = listOf(
                            Offset(w * 0.12f, h * 0.24f),
                            Offset(w * 0.85f, h * 0.28f),
                            Offset(w * 0.48f, h * 0.20f),
                            Offset(w * 0.25f, h * 0.72f),
                            Offset(w * 0.78f, h * 0.68f)
                        )
                        stars.forEachIndexed { idx, pos ->
                            drawEnglishFivePointStar(
                                center = pos,
                                radius = (4 + idx % 3).dp.toPx(),
                                color = Color(0xFFFFEE99).copy(alpha = 0.35f)
                            )
                        }
                    }
                    // سحابتان ناعمتان تتحرّكان بانسيابية
                    val cloudColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.78f)
                    val c1x = ((cloudDrift) % 1.3f - 0.15f) * w
                    val c2x = ((cloudDrift + 0.52f) % 1.3f - 0.15f) * w
                    drawSoftSkyCloud(Offset(c1x, h * 0.30f), w * 0.14f, cloudColor)
                    drawSoftSkyCloud(Offset(c2x, h * 0.56f), w * 0.11f, cloudColor.copy(alpha = cloudColor.alpha * 0.85f))
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EnglishGameTopBar(
                        gameTitle = EnglishMiniGame.BALLOON_POP.titleArabic,
                        currentRound = (roundIndex + 1).coerceAtMost(rounds.size),
                        totalRounds = rounds.size,
                        streak = streak,
                        soundEnabled = soundEnabled,
                        onReplayAudio = {
                            currentRound?.let { speechPlayer.speakNormal(it.speakText) }
                        },
                        onToggleSound = onToggleSound,
                        onExit = {
                            speechPlayer.stop()
                            onBackToArena()
                        }
                    )

                    if (currentRound != null) {
                        // بطاقة بِيبو والمطلوب الصوتي
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (isDarkMode) Color(0xFF1E1A4A).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
                            shadowElevation = 6.dp,
                            border = BorderStroke(
                                width = 1.4.dp,
                                color = if (isDarkMode) Color(0xFF4C3C9E) else Color(0xFF7DD3FC)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PipoParrot3D(
                                    mood = if (isSpeaking && pipoMood == PipoMood.IDLE) PipoMood.SPEAKING else pipoMood,
                                    isDarkMode = isDarkMode,
                                    size = 64.dp
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = currentRound.promptEnglish,
                                            fontFamily = EnglishDisplayFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp,
                                            color = if (isDarkMode) Color(0xFFFFEE99) else Color(0xFF1E1B4B),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Text(
                                        text = currentRound.promptArabic,
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isDarkMode) Color(0xFFD6CEFF) else Color(0xFF475569)
                                    )
                                }

                                Surface(
                                    onClick = { speechPlayer.speakNormal(currentRound.speakText) },
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF20C5B7),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("balloon_listen_again_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        EnglishSpeakerPlay3DIcon(size = 16.dp, tint = Color(0xFF0E2A36))
                                        Text(
                                            text = "استمع مجدداً",
                                            fontFamily = EnglishTajawalFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            color = Color(0xFF0E2A36)
                                        )
                                    }
                                }
                            }
                        }

                        // شريط التغذية الراجعة اللطيف (Awesome! / Try again!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = feedbackBanner != null,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                feedbackBanner?.let { (msg, isGood) ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isGood) Color(0xFF10B981) else Color(0xFFF59E0B),
                                        shadowElevation = 4.dp
                                    ) {
                                        Text(
                                            text = msg,
                                            fontFamily = EnglishTajawalFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = if (isGood) Color.White else Color(0xFF3B1A00),
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // ساحة البالونات الأربعة العائمة بـ Canvas (2 × 2 مرتّبة مع إزاحات حرة مبهجة)
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val balloonSize = (minOf(maxWidth * 0.42f, maxHeight * 0.44f)).coerceIn(118.dp, 162.dp)
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                for (rowIdx in 0..1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        for (colIdx in 0..1) {
                                            val index = rowIdx * 2 + colIdx
                                            val label = currentRound.options[index]
                                            val color = currentRound.balloonColors[index]
                                            val phaseOffset = index * 1.45f
                                            val bobY = sin((floatPhase + phaseOffset).toDouble()).toFloat() * 10f
                                            val swayX = cos((floatPhase * 0.85f + phaseOffset).toDouble()).toFloat() * 5f
                                            val isPopped = poppedIndex == index
                                            val isShaking = shakingIndex == index

                                            FloatingGlossyBalloon(
                                                label = label,
                                                isWord = currentRound.isWord,
                                                balloonColor = color,
                                                bobOffsetY = bobY,
                                                swayOffsetX = swayX + if (isShaking) shakeOffset.value else 0f,
                                                stringSwayPhase = floatPhase + phaseOffset,
                                                isPopped = isPopped,
                                                popProgress = if (isPopped) popProgress.value else 0f,
                                                modifier = Modifier
                                                    .size(width = balloonSize, height = balloonSize * 1.24f)
                                                    .testTag("balloon_option_$index"),
                                                onClick = {
                                                    if (isAdvancing || finishedAward != null) return@FloatingGlossyBalloon
                                                    if (label == currentRound.targetLabel) {
                                                        isAdvancing = true
                                                        poppedIndex = index
                                                        pipoMood = PipoMood.CELEBRATING
                                                        if (!hadMistakeInRound) {
                                                            score += 1
                                                            streak += 1
                                                            if (streak > bestStreak) bestStreak = streak
                                                        } else {
                                                            score += 1
                                                            streak = 1
                                                            if (streak > bestStreak) bestStreak = streak
                                                        }
                                                        val praiseEn = if (roundIndex % 2 == 0) "Awesome!" else "Great job!"
                                                        feedbackBanner = "أحسنت! $praiseEn" to true
                                                        speechPlayer.speakNormal("$praiseEn ${currentRound.targetLabel.lowercase()}!")

                                                        scope.launch {
                                                            popProgress.snapTo(0f)
                                                            popProgress.animateTo(
                                                                targetValue = 1f,
                                                                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                                                            )
                                                            delay(560)
                                                            if (roundIndex + 1 < rounds.size) {
                                                                roundIndex += 1
                                                            } else {
                                                                val result = EnglishOasisProgressStore.recordGameSessionResult(
                                                                    context = context,
                                                                    schoolCode = effectiveSchool,
                                                                    studentId = effectiveStudent,
                                                                    studentName = studentName,
                                                                    studentGrade = studentGrade,
                                                                    gameId = EnglishOasisProgressStore.GAME_BALLOON,
                                                                    score = score,
                                                                    maxScore = rounds.size,
                                                                    isStudentParticipant = isStudentParticipant
                                                                )
                                                                finishedAward = result
                                                                speechPlayer.speakNormal("Amazing! You finished the balloon game!")
                                                            }
                                                        }
                                                    } else {
                                                        hadMistakeInRound = true
                                                        streak = 0
                                                        shakingIndex = index
                                                        feedbackBanner = "حاول مجدداً! Try again!" to false
                                                        speechPlayer.speakNormal("Try again!")
                                                        scope.launch {
                                                            shakeOffset.snapTo(0f)
                                                            for (step in listOf(-14f, 14f, -10f, 10f, -5f, 0f)) {
                                                                shakeOffset.animateTo(step, tween(55))
                                                            }
                                                            if (shakingIndex == index) shakingIndex = null
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // شاشة النتيجة والاحتفال بعد إتمام 5 جولات
                finishedAward?.let { award ->
                    EnglishGameResultOverlay(
                        game = EnglishMiniGame.BALLOON_POP,
                        score = score,
                        totalRounds = rounds.size,
                        bestStreak = bestStreak,
                        awardResult = award,
                        isDarkMode = isDarkMode,
                        onPlayAgain = {
                            speechPlayer.stop()
                            sessionSeed += 1
                        },
                        onBackToArena = {
                            speechPlayer.stop()
                            onBackToArena()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingGlossyBalloon(
    label: String,
    isWord: Boolean,
    balloonColor: Color,
    bobOffsetY: Float,
    swayOffsetX: Float,
    stringSwayPhase: Float,
    isPopped: Boolean,
    popProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .offset { IntOffset(swayOffsetX.roundToInt(), bobOffsetY.roundToInt()) }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "بالون يحمل $label" },
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f
            val cy = h * 0.40f
            val rx = w * 0.41f
            val ry = h * 0.36f

            if (!isPopped) {
                // خيط البالون المتمايل بـ Canvas
                val sway = sin(stringSwayPhase.toDouble()).toFloat() * w * 0.09f
                val stringPath = Path().apply {
                    moveTo(cx, cy + ry + 5.dp.toPx())
                    cubicTo(
                        cx + sway, cy + ry + h * 0.12f,
                        cx - sway, cy + ry + h * 0.22f,
                        cx + sway * 0.5f, h * 0.96f
                    )
                }
                drawPath(
                    path = stringPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // عقدة البالون السفلية
                val knot = Path().apply {
                    moveTo(cx - rx * 0.14f, cy + ry + 6.dp.toPx())
                    lineTo(cx + rx * 0.14f, cy + ry + 6.dp.toPx())
                    lineTo(cx, cy + ry - 2.dp.toPx())
                    close()
                }
                drawPath(knot, balloonColor)

                // ظل خارجي ناعم يعطي عمقاً جميلاً
                drawOval(
                    color = balloonColor.copy(alpha = 0.26f),
                    topLeft = Offset(cx - rx * 1.03f, cy - ry * 0.96f + 6.dp.toPx()),
                    size = Size(rx * 2.06f, ry * 2.02f)
                )

                // جسم البالون اللامع بتدرّج إضاءة دائري
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            balloonColor,
                            balloonColor.copy(alpha = 0.86f)
                        ),
                        center = Offset(cx - rx * 0.30f, cy - ry * 0.32f),
                        radius = rx * 1.55f
                    ),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f)
                )

                // إطار لمعان رقيق
                drawOval(
                    color = Color.White.copy(alpha = 0.32f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // لمعة زجاجية علوية
                drawOval(
                    color = Color.White.copy(alpha = 0.56f),
                    topLeft = Offset(cx - rx * 0.62f, cy - ry * 0.66f),
                    size = Size(rx * 0.34f, ry * 0.46f)
                )
            } else {
                // حركة انفجار البالون: حلقة توسّع + 14 جسيماً ملوناً متطايراً بـ Canvas
                val ringAlpha = (1f - popProgress).coerceIn(0f, 1f)
                drawCircle(
                    color = balloonColor.copy(alpha = ringAlpha * 0.75f),
                    radius = rx * (0.7f + popProgress * 0.9f),
                    center = Offset(cx, cy),
                    style = Stroke(width = (5f * ringAlpha + 1f).dp.toPx())
                )
                val confettiColors = listOf(balloonColor, Color(0xFFFFD166), Color(0xFF20C5B7), Color.White)
                for (i in 0 until 14) {
                    val angle = (i * (360.0 / 14.0)) * PI / 180.0
                    val dist = rx * (0.25f + popProgress * 1.15f)
                    val px = cx + cos(angle).toFloat() * dist
                    val py = cy + sin(angle).toFloat() * dist
                    val pColor = confettiColors[i % confettiColors.size].copy(alpha = ringAlpha)
                    if (i % 2 == 0) {
                        drawEnglishFivePointStar(
                            center = Offset(px, py),
                            radius = (6.5f * (1f - popProgress * 0.35f)).dp.toPx(),
                            color = pColor
                        )
                    } else {
                        drawCircle(
                            color = pColor,
                            radius = (4.5f * (1f - popProgress * 0.3f)).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        // نص الحرف أو الكلمة وسط البالون باتجاه LTR دقيق
        if (!isPopped) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = label,
                        fontFamily = EnglishDisplayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = if (isWord) 25.sp else 40.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            shadowElevation = 6f
                        }
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSoftSkyCloud(
    center: Offset,
    radius: Float,
    color: Color
) {
    drawCircle(color, radius * 0.72f, Offset(center.x - radius * 0.72f, center.y + radius * 0.14f))
    drawCircle(color, radius, Offset(center.x, center.y))
    drawCircle(color, radius * 0.78f, Offset(center.x + radius * 0.78f, center.y + radius * 0.12f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - radius * 1.35f, center.y + radius * 0.10f),
        size = Size(radius * 2.70f, radius * 0.76f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * 0.4f)
    )
}
