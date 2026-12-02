package com.example.englishoasis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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

private data class TreasurePromptItem(
    val id: String,
    val englishPhrase: String,
    val arabicMeaning: String,
    val artKey: String
)

private data class TreasureRoundData(
    val target: TreasurePromptItem,
    val chests: List<TreasurePromptItem>,
    val chestColors: List<Pair<Color, Color>>
)

private val TREASURE_PROMPT_BANK: List<TreasurePromptItem> = listOf(
    TreasurePromptItem("t_sun", "Yellow sun", "شمس صفراء", "sun"),
    TreasurePromptItem("t_cat", "Cute cat", "قطة لطيفة", "cat"),
    TreasurePromptItem("t_book", "Blue book", "كتاب أزرق", "book"),
    TreasurePromptItem("t_apple", "Red apple", "تفاحة حمراء", "apple"),
    TreasurePromptItem("t_lion", "Big lion", "أسد كبير", "lion"),
    TreasurePromptItem("t_tree", "Green tree", "شجرة خضراء", "tree"),
    TreasurePromptItem("t_car", "Fast car", "سيارة سريعة", "car"),
    TreasurePromptItem("t_duck", "Happy duck", "بطة سعيدة", "duck"),
    TreasurePromptItem("t_bee", "Small bee", "نحلة صغيرة", "bee"),
    TreasurePromptItem("t_cup", "Warm cup", "كوب دافئ", "cup")
)

private val TREASURE_CHEST_THEMES = listOf(
    Color(0xFFB45309) to Color(0xFFF59E0B), // ذهبي دافئ
    Color(0xFF4C1D95) to Color(0xFF8B5CF6), // بنفسجي ملكي
    Color(0xFF0F766E) to Color(0xFF20C5B7)  // فيروزي زمردي
)

private fun generateTreasureSessionRounds(): List<TreasureRoundData> {
    val selected = TREASURE_PROMPT_BANK.shuffled().take(5)
    return selected.map { target ->
        val distractors = TREASURE_PROMPT_BANK.filter { it.id != target.id }.shuffled().take(2)
        TreasureRoundData(
            target = target,
            chests = (distractors + target).shuffled(),
            chestColors = TREASURE_CHEST_THEMES.shuffled()
        )
    }
}

/**
 * اللعبة 3: «صناديق الكنز السحرية» (5 جولات عشوائية):
 * 3 صناديق كنز مذهّبة وملونة بـ Canvas تنفتح أغطيتها بانسيابية لتكشف عن 3 رسومات ملوّنة،
 * مع توهّج ذهبي وتناثر نجوم عند فتح الصندوق المطابق لما نطقه بِيبو.
 */
@Composable
fun EnglishTreasureBoxesGameScreen(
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
    val rounds = remember(sessionSeed) { generateTreasureSessionRounds() }
    var roundIndex by remember(sessionSeed) { mutableIntStateOf(0) }
    var score by remember(sessionSeed) { mutableIntStateOf(0) }
    var streak by remember(sessionSeed) { mutableIntStateOf(0) }
    var bestStreak by remember(sessionSeed) { mutableIntStateOf(0) }
    var hadMistakeInRound by remember(sessionSeed, roundIndex) { mutableStateOf(false) }

    var lidsOpened by remember(sessionSeed, roundIndex) { mutableStateOf(false) }
    var showArabicHint by remember(sessionSeed, roundIndex) { mutableStateOf(false) }
    var solvedChestIndex by remember(sessionSeed, roundIndex) { mutableStateOf<Int?>(null) }
    var wrongChestIndex by remember(sessionSeed, roundIndex) { mutableStateOf<Int?>(null) }
    val burstProgress = remember(sessionSeed, roundIndex) { Animatable(0f) }
    val shakeOffset = remember(sessionSeed, roundIndex) { Animatable(0f) }
    var feedbackBanner by remember(sessionSeed, roundIndex) { mutableStateOf<Pair<String, Boolean>?>(null) }
    var finishedAward by remember(sessionSeed) { mutableStateOf<GameSessionAwardResult?>(null) }

    val currentRound = rounds.getOrNull(roundIndex)

    // فتح أغطية الصناديق بانسيابية ونطق عبارة بِيبو تلقائياً في بداية كل جولة
    LaunchedEffect(sessionSeed, roundIndex) {
        val r = rounds.getOrNull(roundIndex) ?: return@LaunchedEffect
        lidsOpened = false
        delay(260)
        lidsOpened = true
        speechPlayer.speakNormal(r.target.englishPhrase)
    }

    val stageInfinite = rememberInfiniteTransition(label = "treasure_stage_anim")
    val hopPhase by stageInfinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "treasure_hop_phase"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(value = TextStyle(fontFamily = EnglishTajawalFont)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDarkMode) {
                                listOf(Color(0xFF130B33), Color(0xFF23165C), Color(0xFF1A1042))
                            } else {
                                listOf(Color(0xFF2D1B69), Color(0xFF4728A3), Color(0xFF231559))
                            }
                        )
                    )
                    .testTag("english_treasure_game_screen")
            ) {
                // إضاءة مسرحية دافئة ونجوم متلألئة في الخلفية بـ Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // بقعة ضوء مسرحية دافئة من الأعلى
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFD166).copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(w * 0.50f, h * 0.56f),
                            radius = w * 0.62f
                        ),
                        radius = w * 0.62f,
                        center = Offset(w * 0.50f, h * 0.56f)
                    )
                    // أرضية المسرح المضيئة
                    drawOval(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF140B38),
                                Color(0xFF3E2996).copy(alpha = 0.72f),
                                Color(0xFF140B38)
                            )
                        ),
                        topLeft = Offset(w * 0.04f, h * 0.74f),
                        size = Size(w * 0.92f, h * 0.20f)
                    )
                    listOf(
                        Offset(w * 0.14f, h * 0.26f),
                        Offset(w * 0.86f, h * 0.24f),
                        Offset(w * 0.28f, h * 0.42f),
                        Offset(w * 0.76f, h * 0.40f)
                    ).forEachIndexed { idx, pt ->
                        drawEnglishFivePointStar(
                            center = pt,
                            radius = (4.5f + idx % 3).dp.toPx(),
                            color = Color(0xFFFFEE99).copy(alpha = 0.45f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EnglishGameTopBar(
                        gameTitle = EnglishMiniGame.TREASURE_BOXES.titleArabic,
                        currentRound = (roundIndex + 1).coerceAtMost(rounds.size),
                        totalRounds = rounds.size,
                        streak = streak,
                        soundEnabled = soundEnabled,
                        onReplayAudio = {
                            currentRound?.let { speechPlayer.speakNormal(it.target.englishPhrase) }
                        },
                        onToggleSound = onToggleSound,
                        onExit = {
                            speechPlayer.stop()
                            onBackToArena()
                        }
                    )

                    if (currentRound != null) {
                        // بطاقة بِيبو وفقاعة العبارة الصوتية مع أزرار استمع / بطيء / تلميح عربي
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = Color(0xFF170F42).copy(alpha = 0.86f),
                            border = BorderStroke(1.4.dp, Color(0xFFFFD166).copy(alpha = 0.65f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PipoParrot3D(
                                        mood = when {
                                            solvedChestIndex != null -> PipoMood.CELEBRATING
                                            isSpeaking -> PipoMood.SPEAKING
                                            else -> PipoMood.IDLE
                                        },
                                        isDarkMode = true,
                                        size = 70.dp
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = Color(0xFF2B1C75),
                                        border = BorderStroke(1.dp, Color(0xFF5CEEE1).copy(alpha = 0.55f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "بِيبو يقول: افتح صندوق الكنز المطابق!",
                                                fontFamily = EnglishTajawalFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF99F6E4)
                                            )
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = "\"${currentRound.target.englishPhrase}!\"",
                                                    fontFamily = EnglishDisplayFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 21.sp,
                                                    color = Color(0xFFFFEE99),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            if (showArabicHint) {
                                                Text(
                                                    text = "المعنى: ${currentRound.target.arabicMeaning}",
                                                    fontFamily = EnglishTajawalFont,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.5.sp,
                                                    color = Color(0xFFFFFDF6)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { speechPlayer.speakNormal(currentRound.target.englishPhrase) },
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF20C5B7),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("treasure_speak_normal_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                                        ) {
                                            EnglishSpeakerPlay3DIcon(size = 16.dp, tint = Color(0xFF0E2A36))
                                            Text(
                                                text = "استمع",
                                                fontFamily = EnglishTajawalFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                color = Color(0xFF0E2A36)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { speechPlayer.speakSlow(currentRound.target.englishPhrase) },
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFFFD166),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("treasure_speak_slow_btn")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "بطيء",
                                                fontFamily = EnglishTajawalFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                color = Color(0xFF21175B)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { showArabicHint = !showArabicHint },
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("treasure_hint_toggle_btn")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (showArabicHint) "إخفاء المعنى" else "تلميح",
                                                fontFamily = EnglishTajawalFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                color = Color(0xFFFFFDF6)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // شريط التغذية الراجعة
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

                        Spacer(modifier = Modifier.weight(0.35f))

                        // المسرح: 3 صناديق كنز مذهّبة بـ Canvas تنفتح أغطيتها لتكشف عن 3 رسومات ملوّنة
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            currentRound.chests.forEachIndexed { idx, item ->
                                val (darkWood, brightTrim) = currentRound.chestColors[idx]
                                val isWinner = solvedChestIndex == idx
                                val isWrongShaking = wrongChestIndex == idx
                                val hopY = if (solvedChestIndex == null) {
                                    -kotlin.math.abs(sin((hopPhase + idx * 1.15f).toDouble()).toFloat()) * 6f
                                } else {
                                    0f
                                }

                                InteractiveTreasureChestCard(
                                    item = item,
                                    lidOpened = lidsOpened,
                                    isWinner = isWinner,
                                    burstProgress = if (isWinner) burstProgress.value else 0f,
                                    hopOffsetY = hopY,
                                    shakeOffsetX = if (isWrongShaking) shakeOffset.value else 0f,
                                    bodyDarkColor = darkWood,
                                    bodyBrightColor = brightTrim,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                        .testTag("treasure_chest_$idx"),
                                    onClick = {
                                        if (solvedChestIndex != null || finishedAward != null || !lidsOpened) return@InteractiveTreasureChestCard
                                        if (item.id == currentRound.target.id) {
                                            solvedChestIndex = idx
                                            score += 1
                                            streak = if (!hadMistakeInRound) streak + 1 else 1
                                            if (streak > bestStreak) bestStreak = streak
                                            val praise = if (roundIndex % 2 == 0) "Awesome!" else "Well done!"
                                            feedbackBanner = "كنز رائع! ${item.arabicMeaning} — $praise" to true
                                            speechPlayer.speakNormal("$praise ${item.englishPhrase}!")

                                            scope.launch {
                                                burstProgress.snapTo(0f)
                                                burstProgress.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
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
                                                        gameId = EnglishOasisProgressStore.GAME_TREASURE,
                                                        score = score,
                                                        maxScore = rounds.size,
                                                        isStudentParticipant = isStudentParticipant
                                                    )
                                                    finishedAward = result
                                                    speechPlayer.speakNormal("Fantastic! You opened all the magic treasure boxes!")
                                                }
                                            }
                                        } else {
                                            hadMistakeInRound = true
                                            streak = 0
                                            wrongChestIndex = idx
                                            feedbackBanner = "جرّب صندوقاً آخر! Try again!" to false
                                            speechPlayer.speakNormal("Try again! ${currentRound.target.englishPhrase}")
                                            scope.launch {
                                                shakeOffset.snapTo(0f)
                                                for (step in listOf(-12f, 12f, -8f, 8f, 0f)) {
                                                    shakeOffset.animateTo(step, tween(55))
                                                }
                                                if (wrongChestIndex == idx) wrongChestIndex = null
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(0.65f))
                    }
                }

                // شاشة النتيجة والاحتفال
                finishedAward?.let { award ->
                    EnglishGameResultOverlay(
                        game = EnglishMiniGame.TREASURE_BOXES,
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
private fun InteractiveTreasureChestCard(
    item: TreasurePromptItem,
    lidOpened: Boolean,
    isWinner: Boolean,
    burstProgress: Float,
    hopOffsetY: Float,
    shakeOffsetX: Float,
    bodyDarkColor: Color,
    bodyBrightColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lidProgress by animateFloatAsState(
        targetValue = if (lidOpened) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "treasure_lid_open"
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .offset { IntOffset(shakeOffsetX.roundToInt(), hopOffsetY.roundToInt()) }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "صندوق كنز يحتوي على ${item.arabicMeaning}" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // منطقة الصورة العائمة فوق الصندوق + شعاع النور والنجوم عند الفوز
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // شعاع ذهبي ونجوم متطايرة بـ Canvas عند فتح الصندوق الصحيح
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (isWinner) {
                    // شعاع ضوء ذهبي صاعد من داخل الصندوق
                    val beam = Path().apply {
                        moveTo(w * 0.25f, h)
                        lineTo(w * 0.04f, 0f)
                        lineTo(w * 0.96f, 0f)
                        lineTo(w * 0.75f, h)
                        close()
                    }
                    drawPath(
                        path = beam,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFEE99).copy(alpha = 0.06f),
                                Color(0xFFFFD166).copy(alpha = 0.52f)
                            )
                        )
                    )
                    // نجوم متناثرة نحو الأعلى
                    for (i in 0 until 8) {
                        val angle = (-155.0 + i * 19.0) * PI / 180.0
                        val dist = w * (0.28f + burstProgress * 0.56f)
                        val sx = w * 0.50f + cos(angle).toFloat() * dist
                        val sy = h * 0.85f + sin(angle).toFloat() * dist
                        val alpha = (1f - burstProgress * 0.45f).coerceIn(0f, 1f)
                        drawEnglishFivePointStar(
                            center = Offset(sx, sy),
                            radius = (6.5f - (i % 2) * 1.5f).dp.toPx(),
                            color = (if (i % 2 == 0) Color(0xFFFFD166) else Color(0xFF5CEEE1)).copy(alpha = alpha)
                        )
                    }
                }
            }

            // بطاقة الرسمة العائمة التي ترتفع من الصندوق عند انفتاح غطائه
            Box(
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .graphicsLayer {
                        alpha = lidProgress
                        translationY = (1f - lidProgress) * 44f
                        val scale = 0.65f + lidProgress * 0.35f + if (isWinner) 0.12f * (1f - burstProgress * 0.3f) else 0f
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = if (isWinner) 12.dp else 6.dp,
                    border = BorderStroke(
                        width = if (isWinner) 2.5.dp else 1.4.dp,
                        color = if (isWinner) Color(0xFFFFD166) else Color(0xFF99F6E4)
                    ),
                    modifier = Modifier.size(88.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GamePictureCanvasArt(
                            artKey = item.artKey,
                            contentDescriptionText = item.arabicMeaning,
                            size = 70.dp
                        )
                    }
                }
            }
        }

        // صندوق الكنز المذهّب بـ Canvas مع غطاء متحرّك
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
        ) {
            val w = size.width
            val h = size.height
            val left = w * 0.08f
            val boxW = w * 0.84f

            // ظل تحت الصندوق
            drawOval(
                color = Color.Black.copy(alpha = 0.34f),
                topLeft = Offset(w * 0.10f, h * 0.82f),
                size = Size(w * 0.80f, h * 0.14f)
            )

            // الغطاء الخلفي المفتوح (يرتفع ويميل كلما زاد lidProgress)
            val lidHeight = h * 0.30f
            val lidTop = h * 0.36f - lidProgress * (h * 0.28f)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(bodyBrightColor, bodyDarkColor)),
                topLeft = Offset(left + boxW * 0.03f, lidTop),
                size = Size(boxW * 0.94f, lidHeight),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
            // إطار ذهبي على الغطاء
            drawRoundRect(
                color = Color(0xFFFFD166),
                topLeft = Offset(left + boxW * 0.03f, lidTop),
                size = Size(boxW * 0.94f, lidHeight),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )

            // التجويف الداخلي المضيء للصندوق عند الفتح
            if (lidProgress > 0.15f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFD166).copy(alpha = 0.45f * lidProgress),
                            Color(0xFFFFFBEB).copy(alpha = 0.85f * lidProgress),
                            Color(0xFFFFD166).copy(alpha = 0.45f * lidProgress)
                        )
                    ),
                    topLeft = Offset(left + boxW * 0.06f, h * 0.34f),
                    size = Size(boxW * 0.88f, h * 0.14f),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
            }

            // الجسم الأمامي للصندوق
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(bodyBrightColor, bodyDarkColor)),
                topLeft = Offset(left, h * 0.40f),
                size = Size(boxW, h * 0.46f),
                cornerRadius = CornerRadius(10.dp.toPx())
            )

            // الأشرطة الذهبية العمودية والحدود
            drawRect(Color(0xFFFFD166), Offset(left + boxW * 0.14f, h * 0.40f), Size(boxW * 0.10f, h * 0.46f))
            drawRect(Color(0xFFFFD166), Offset(left + boxW * 0.76f, h * 0.40f), Size(boxW * 0.10f, h * 0.46f))
            drawRoundRect(
                color = if (isWinner) Color(0xFFFFEE99) else Color(0xFFFFD166),
                topLeft = Offset(left, h * 0.40f),
                size = Size(boxW, h * 0.46f),
                cornerRadius = CornerRadius(10.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = (if (isWinner) 3.dp else 2.dp).toPx())
            )

            // القفل الذهبي في المنتصف
            drawRoundRect(
                color = Color(0xFFFEF08A),
                topLeft = Offset(w * 0.50f - 9.dp.toPx(), h * 0.44f),
                size = Size(18.dp.toPx(), 20.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF78350F),
                radius = 3.dp.toPx(),
                center = Offset(w * 0.50f, h * 0.54f)
            )
        }
    }
}
