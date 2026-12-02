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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import kotlin.math.roundToInt

private data class WordTrainItem(
    val word: String,
    val artKey: String,
    val arabicMeaning: String,
    val distractor: Char,
    val accentColor: Color
)

private data class TrainLetterTile(
    val tileId: Int,
    val letter: Char,
    val cubeColor: Color,
    val textColor: Color = Color.White
)

private val WORD_TRAIN_BANK: List<WordTrainItem> = listOf(
    WordTrainItem("CAT", "cat", "قطة", 'M', Color(0xFFF59E0B)),
    WordTrainItem("DOG", "dog", "كلب", 'P', Color(0xFFD97706)),
    WordTrainItem("SUN", "sun", "شمس", 'T', Color(0xFFEAB308)),
    WordTrainItem("CAR", "car", "سيارة", 'B', Color(0xFFEF4444)),
    WordTrainItem("BUS", "bus", "حافلة", 'K', Color(0xFFF59E0B)),
    WordTrainItem("PEN", "pen", "قلم", 'R', Color(0xFF5A40CC)),
    WordTrainItem("CUP", "cup", "كوب", 'L', Color(0xFF0EA5E9)),
    WordTrainItem("RED", "red", "أحمر", 'F', Color(0xFFEF4444)),
    WordTrainItem("HAT", "hat", "قبعة", 'S', Color(0xFF8B5CF6)),
    WordTrainItem("BEE", "bee", "نحلة", 'D', Color(0xFFEAB308))
)

private val TRAIN_CUBE_COLORS = listOf(
    Color(0xFFFF6B6B) to Color.White,
    Color(0xFF20C5B7) to Color(0xFF0E2A36),
    Color(0xFF5A40CC) to Color.White,
    Color(0xFFFFD166) to Color(0xFF422006)
)

/**
 * اللعبة 2: «قطار مكعبات الكلمات» (5 جولات عشوائية من 10 كلمات من 3 أحرف):
 * بطاقة الصورة الملوّنة + قطار متحرّك بـ Canvas بقاطرة ودخان و3 عربات للحروف + مكعبات حروف مبعثرة.
 */
@Composable
fun EnglishWordTrainGameScreen(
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
    val palette = rememberEnglishOasisPalette(isDarkMode)
    val scope = rememberCoroutineScope()
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    var sessionSeed by remember { mutableIntStateOf(0) }
    val rounds = remember(sessionSeed) { WORD_TRAIN_BANK.shuffled().take(5) }
    var roundIndex by remember(sessionSeed) { mutableIntStateOf(0) }
    var score by remember(sessionSeed) { mutableIntStateOf(0) }
    var streak by remember(sessionSeed) { mutableIntStateOf(0) }
    var bestStreak by remember(sessionSeed) { mutableIntStateOf(0) }
    var hadMistakeInRound by remember(sessionSeed, roundIndex) { mutableStateOf(false) }

    val currentWord = rounds.getOrNull(roundIndex)
    val tiles = remember(sessionSeed, roundIndex) {
        val item = rounds.getOrNull(roundIndex) ?: return@remember emptyList()
        val chars = (item.word.toList() + item.distractor).shuffled()
        chars.mapIndexed { idx, ch ->
            val (bg, fg) = TRAIN_CUBE_COLORS[idx % TRAIN_CUBE_COLORS.size]
            TrainLetterTile(tileId = idx, letter = ch, cubeColor = bg, textColor = fg)
        }
    }
    val placedTileIds = remember(sessionSeed, roundIndex) { mutableStateListOf<Int>() }

    val trainDriveX = remember(sessionSeed, roundIndex) { Animatable(0f) }
    val trainShakeX = remember(sessionSeed, roundIndex) { Animatable(0f) }
    var roundSolved by remember(sessionSeed, roundIndex) { mutableStateOf(false) }
    var feedbackBanner by remember(sessionSeed, roundIndex) { mutableStateOf<Pair<String, Boolean>?>(null) }
    var finishedAward by remember(sessionSeed) { mutableStateOf<GameSessionAwardResult?>(null) }

    // نطق الكلمة تلقائياً مع بداية كل جولة
    LaunchedEffect(sessionSeed, roundIndex) {
        val item = rounds.getOrNull(roundIndex) ?: return@LaunchedEffect
        delay(260)
        speechPlayer.speakNormal(item.word.lowercase())
    }

    val trainInfinite = rememberInfiniteTransition(label = "word_train_anim")
    val steamRise by trainInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "train_steam_rise"
    )
    val wheelBounce by trainInfinite.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "train_wheel_bounce"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(value = TextStyle(fontFamily = EnglishTajawalFont)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.backgroundTop, palette.backgroundBottom)
                        )
                    )
                    .testTag("english_word_train_game_screen")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawEnglishMagicCubesBackdrop(tint = palette.subtlePatternTint)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EnglishGameTopBar(
                        gameTitle = EnglishMiniGame.WORD_TRAIN.titleArabic,
                        currentRound = (roundIndex + 1).coerceAtMost(rounds.size),
                        totalRounds = rounds.size,
                        streak = streak,
                        soundEnabled = soundEnabled,
                        onReplayAudio = {
                            currentWord?.let { speechPlayer.speakNormal(it.word.lowercase()) }
                        },
                        onToggleSound = onToggleSound,
                        onExit = {
                            speechPlayer.stop()
                            onBackToArena()
                        }
                    )

                    if (currentWord != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1) بطاقة الصورة الملوّنة والمعنى العربي مع زري السماع
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = palette.surfaceCard,
                                shadowElevation = if (isDarkMode) 5.dp else 8.dp,
                                border = BorderStroke(1.4.dp, currentWord.accentColor.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = currentWord.accentColor.copy(alpha = if (isDarkMode) 0.20f else 0.14f),
                                        border = BorderStroke(1.2.dp, currentWord.accentColor.copy(alpha = 0.45f)),
                                        modifier = Modifier.size(92.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            GamePictureCanvasArt(
                                                artKey = currentWord.artKey,
                                                contentDescriptionText = currentWord.arabicMeaning,
                                                size = 76.dp
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "ركّب حروف هذه الكلمة:",
                                            fontFamily = EnglishTajawalFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = palette.inkSecondary
                                        )
                                        Text(
                                            text = currentWord.arabicMeaning,
                                            fontFamily = EnglishTajawalFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 22.sp,
                                            color = palette.inkPrimary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                onClick = { speechPlayer.speakNormal(currentWord.word.lowercase()) },
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFF20C5B7),
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .testTag("train_speak_normal_btn")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    EnglishSpeakerPlay3DIcon(size = 15.dp, tint = Color(0xFF0E2A36))
                                                    Text(
                                                        text = "استمع",
                                                        fontFamily = EnglishTajawalFont,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF0E2A36)
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = { speechPlayer.speakSlow(currentWord.word.lowercase()) },
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFFFFD166),
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .testTag("train_speak_slow_btn")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "بطيء",
                                                        fontFamily = EnglishTajawalFont,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF21175B)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // شريط التغذية الراجعة
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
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
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 2) مشهد القطار الملوّن بـ Canvas (قاطرة + 3 عربات حروف بترتيب LTR على سكة حديد)
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = if (isDarkMode) Color(0xFF16133B) else Color(0xFFEFF6FF),
                                border = BorderStroke(
                                    width = 1.4.dp,
                                    color = if (roundSolved) Color(0xFF10B981) else palette.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(26.dp))
                                ) {
                                    // سكة القطار الثابتة ونجوم الاحتفال عند النجاح
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val w = size.width
                                        val h = size.height
                                        val trackY = h * 0.84f
                                        // عشب خفيف أو أرضية السكة
                                        drawRect(
                                            color = if (isDarkMode) Color(0xFF1E293B) else Color(0xFFDCEEFB),
                                            topLeft = Offset(0f, trackY),
                                            size = Size(w, h - trackY)
                                        )
                                        // عوارض خشبية
                                        val sleeperStep = 22.dp.toPx()
                                        var sx = 8.dp.toPx()
                                        while (sx < w) {
                                            drawRoundRect(
                                                color = Color(0xFF92400E).copy(alpha = 0.65f),
                                                topLeft = Offset(sx, trackY - 2.dp.toPx()),
                                                size = Size(12.dp.toPx(), 7.dp.toPx()),
                                                cornerRadius = CornerRadius(2.dp.toPx())
                                            )
                                            sx += sleeperStep
                                        }
                                        // القضيبان
                                        drawLine(
                                            color = Color(0xFF64748B),
                                            start = Offset(0f, trackY),
                                            end = Offset(w, trackY),
                                            strokeWidth = 3.5.dp.toPx()
                                        )
                                        if (roundSolved) {
                                            listOf(0.20f, 0.42f, 0.65f, 0.84f).forEachIndexed { i, xFrac ->
                                                drawEnglishFivePointStar(
                                                    center = Offset(w * xFrac, h * (0.18f + (i % 2) * 0.08f)),
                                                    radius = 8.dp.toPx(),
                                                    color = if (i % 2 == 0) Color(0xFFFFD166) else Color(0xFF20C5B7)
                                                )
                                            }
                                        }
                                    }

                                    // جسم القطار المتحرّك (اتجاه LTR صارم لعربات الحروف الثلاثة)
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 26.dp, start = 10.dp, end = 10.dp)
                                                .offset {
                                                    IntOffset(
                                                        (trainDriveX.value + trainShakeX.value).roundToInt(),
                                                        if (roundSolved) wheelBounce.roundToInt() else 0
                                                    )
                                                },
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            // 3 عربات مضيئة لخانات الحروف بالترتيب (يسار -> يمين)
                                            for (slotIdx in 0 until 3) {
                                                val tile = placedTileIds.getOrNull(slotIdx)?.let { id ->
                                                    tiles.firstOrNull { it.tileId == id }
                                                }
                                                TrainLetterCarriage(
                                                    slotNumber = slotIdx + 1,
                                                    placedTile = tile,
                                                    isSolved = roundSolved,
                                                    onTapClear = {
                                                        if (!roundSolved && tile != null) {
                                                            placedTileIds.remove(tile.tileId)
                                                            feedbackBanner = null
                                                        }
                                                    }
                                                )
                                            }

                                            // القاطرة الأمامية الملوّنة على اليمين (تتجه يميناً عند الانطلاق!)
                                            TrainLocomotiveCanvas(
                                                steamRise = steamRise,
                                                isSolved = roundSolved
                                            )
                                        }
                                    }
                                }
                            }

                            // 3) مكعبات الحروف المبعثرة (LTR) + زر التراجع
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = palette.surfaceCard,
                                border = BorderStroke(1.2.dp, palette.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "انقر المكعبات بالترتيب الصحيح:",
                                            fontFamily = EnglishTajawalFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = palette.inkPrimary
                                        )

                                        Surface(
                                            onClick = {
                                                if (!roundSolved && placedTileIds.isNotEmpty()) {
                                                    placedTileIds.removeAt(placedTileIds.lastIndex)
                                                    feedbackBanner = null
                                                }
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = if (placedTileIds.isNotEmpty() && !roundSolved) {
                                                Color(0xFFFF6B6B).copy(alpha = 0.16f)
                                            } else {
                                                palette.surfaceElevated
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (placedTileIds.isNotEmpty() && !roundSolved) Color(0xFFFF6B6B) else palette.cardBorder
                                            ),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("train_undo_letter_btn")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "تراجع",
                                                    fontFamily = EnglishTajawalFont,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.5.sp,
                                                    color = if (placedTileIds.isNotEmpty() && !roundSolved) {
                                                        Color(0xFFDC2626)
                                                    } else {
                                                        palette.inkSecondary
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // صف المكعبات الأربعة البارزة بترتيب LTR
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            tiles.forEach { tile ->
                                                val isUsed = tile.tileId in placedTileIds
                                                Box(
                                                    modifier = Modifier
                                                        .size(66.dp)
                                                        .graphicsLayer {
                                                            alpha = if (isUsed) 0.28f else 1f
                                                            scaleX = if (isUsed) 0.90f else 1f
                                                            scaleY = if (isUsed) 0.90f else 1f
                                                        }
                                                        .clickable(
                                                            enabled = !isUsed && !roundSolved && finishedAward == null,
                                                            role = Role.Button,
                                                            onClick = {
                                                                if (placedTileIds.size >= 3 || roundSolved) return@clickable
                                                                placedTileIds.add(tile.tileId)
                                                                speechPlayer.speakNormal(tile.letter.lowercaseChar().toString())

                                                                if (placedTileIds.size == 3) {
                                                                    val spelled = placedTileIds.mapNotNull { id ->
                                                                        tiles.firstOrNull { it.tileId == id }?.letter
                                                                    }.joinToString("")
                                                                    if (spelled.equals(currentWord.word, ignoreCase = true)) {
                                                                        roundSolved = true
                                                                        score += 1
                                                                        streak = if (!hadMistakeInRound) streak + 1 else 1
                                                                        if (streak > bestStreak) bestStreak = streak
                                                                        feedbackBanner = "رائع! ${currentWord.word} — القطار ينطلق!" to true
                                                                        speechPlayer.speakNormal("${currentWord.word.lowercase()}! Awesome!")

                                                                        scope.launch {
                                                                            delay(380)
                                                                            trainDriveX.animateTo(
                                                                                targetValue = 900f,
                                                                                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
                                                                            )
                                                                            delay(180)
                                                                            if (roundIndex + 1 < rounds.size) {
                                                                                roundIndex += 1
                                                                            } else {
                                                                                val result = EnglishOasisProgressStore.recordGameSessionResult(
                                                                                    context = context,
                                                                                    schoolCode = effectiveSchool,
                                                                                    studentId = effectiveStudent,
                                                                                    studentName = studentName,
                                                                                    studentGrade = studentGrade,
                                                                                    gameId = EnglishOasisProgressStore.GAME_TRAIN,
                                                                                    score = score,
                                                                                    maxScore = rounds.size,
                                                                                    isStudentParticipant = isStudentParticipant
                                                                                )
                                                                                finishedAward = result
                                                                                speechPlayer.speakNormal("Well done! You completed the word train!")
                                                                            }
                                                                        }
                                                                    } else {
                                                                        hadMistakeInRound = true
                                                                        streak = 0
                                                                        feedbackBanner = "رتّب الحروف مجدداً! Try again!" to false
                                                                        speechPlayer.speakNormal("Try again! ${currentWord.word.lowercase()}")
                                                                        scope.launch {
                                                                            for (step in listOf(-14f, 14f, -10f, 10f, 0f)) {
                                                                                trainShakeX.animateTo(step, tween(55))
                                                                            }
                                                                            delay(320)
                                                                            placedTileIds.clear()
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        )
                                                        .semantics { contentDescription = "مكعب الحرف ${tile.letter}" }
                                                        .testTag("train_letter_cube_${tile.tileId}"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    LetterCube3D(
                                                        letter = tile.letter.toString(),
                                                        color = tile.cubeColor,
                                                        textColor = tile.textColor,
                                                        size = 62.dp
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

                // شاشة الاحتفال والمكافأة بعد 5 جولات
                finishedAward?.let { award ->
                    EnglishGameResultOverlay(
                        game = EnglishMiniGame.WORD_TRAIN,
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
private fun TrainLetterCarriage(
    slotNumber: Int,
    placedTile: TrainLetterTile?,
    isSolved: Boolean,
    onTapClear: () -> Unit
) {
    val carriageBg = when {
        isSolved -> Color(0xFF10B981)
        placedTile != null -> Color(0xFF4F46E5)
        else -> Color(0xFF334155)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clickable(enabled = placedTile != null && !isSolved, onClick = onTapClear)
            .semantics { contentDescription = "عربة الحرف رقم $slotNumber" }
    ) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 68.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(carriageBg.copy(alpha = 0.92f), carriageBg)
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (isSolved) Color(0xFFFFD166) else Color.White.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (placedTile != null) {
                LetterCube3D(
                    letter = placedTile.letter.toString(),
                    color = placedTile.cubeColor,
                    textColor = placedTile.textColor,
                    size = 50.dp
                )
            } else {
                Text(
                    text = "?",
                    fontFamily = EnglishDisplayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    color = Color.White.copy(alpha = 0.45f)
                )
            }
        }

        // عجلتا العربة مرسومتان بـ Canvas
        Canvas(
            modifier = Modifier
                .size(width = 64.dp, height = 18.dp)
        ) {
            val cy = size.height * 0.48f
            val r = 8.dp.toPx()
            listOf(size.width * 0.25f, size.width * 0.75f).forEach { x ->
                drawCircle(Color(0xFF0F172A), r, Offset(x, cy))
                drawCircle(Color(0xFFFFD166), r * 0.44f, Offset(x, cy))
            }
        }
    }
}

@Composable
private fun TrainLocomotiveCanvas(
    steamRise: Float,
    isSolved: Boolean
) {
    Canvas(modifier = Modifier.size(width = 88.dp, height = 104.dp)) {
        val w = size.width
        val h = size.height

        // دخان لطيف صاعد من المدخنة
        val puffCount = 3
        for (i in 0 until puffCount) {
            val phase = (steamRise + i * 0.33f) % 1f
            val alpha = (1f - phase).coerceIn(0f, 1f) * 0.72f
            val py = h * (0.28f - phase * 0.26f)
            val px = w * (0.64f - phase * 0.20f)
            drawCircle(
                color = if (isSolved) Color(0xFFFFEE99).copy(alpha = alpha) else Color.White.copy(alpha = alpha),
                radius = (4.5f + phase * 6.5f).dp.toPx(),
                center = Offset(px, py)
            )
        }

        // المدخنة
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFD166), Color(0xFFF59E0B))),
            topLeft = Offset(w * 0.56f, h * 0.26f),
            size = Size(w * 0.18f, h * 0.26f),
            cornerRadius = CornerRadius(5.dp.toPx())
        )

        // كابينة السائق الخلفية
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C))),
            topLeft = Offset(w * 0.04f, h * 0.30f),
            size = Size(w * 0.44f, h * 0.50f),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        // سقف الكابينة الذهبي
        drawRoundRect(
            color = Color(0xFFFFD166),
            topLeft = Offset(w * 0.01f, h * 0.26f),
            size = Size(w * 0.50f, h * 0.08f),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        // نافذة الكابينة
        drawRoundRect(
            color = Color(0xFFBAE6FD),
            topLeft = Offset(w * 0.12f, h * 0.38f),
            size = Size(w * 0.26f, h * 0.18f),
            cornerRadius = CornerRadius(5.dp.toPx())
        )

        // مقدّمة القاطرة
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFDC2626))),
            topLeft = Offset(w * 0.42f, h * 0.46f),
            size = Size(w * 0.46f, h * 0.34f),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        // مصباح القاطرة المضيء
        drawCircle(
            color = Color(0xFFFEF08A),
            radius = 5.5.dp.toPx(),
            center = Offset(w * 0.87f, h * 0.60f)
        )
        // مصدّ أمامي
        val bumper = Path().apply {
            moveTo(w * 0.84f, h * 0.68f)
            lineTo(w * 0.98f, h * 0.82f)
            lineTo(w * 0.84f, h * 0.82f)
            close()
        }
        drawPath(bumper, Color(0xFFFFD166))

        // عجلات القاطرة
        listOf(0.24f, 0.56f, 0.78f).forEachIndexed { idx, xFrac ->
            val r = if (idx == 0) 11.dp.toPx() else 8.5.dp.toPx()
            drawCircle(Color(0xFF0F172A), r, Offset(w * xFrac, h * 0.84f))
            drawCircle(Color(0xFFFFD166), r * 0.45f, Offset(w * xFrac, h * 0.84f))
        }
    }
}
