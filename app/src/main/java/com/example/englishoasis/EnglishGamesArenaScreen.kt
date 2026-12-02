package com.example.englishoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * بهو وموجّه «ساحة الألعاب التفاعلية» داخل «واحة تعلّم الإنكليزية»:
 * يضم 3 ألعاب مشوّقة (بالونات الحروف والأصوات، قطار مكعبات الكلمات، صناديق الكنز السحرية)
 * مع عرض أفضل نتيجة لكل لعبة وعداد النجوم المكتسبة وتشجيع بِيبو.
 */
@Composable
fun EnglishGamesArenaScreen(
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
    onBack: () -> Unit
) {
    var activeGame by remember { mutableStateOf<EnglishMiniGame?>(null) }

    BackHandler(enabled = activeGame != null) {
        speechPlayer.stop()
        activeGame = null
    }

    AnimatedContent(
        targetState = activeGame,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "english_games_arena_transition"
    ) { game ->
        when (game) {
            null -> EnglishGamesArenaLobby(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = onToggleSound,
                onLaunchGame = { chosen ->
                    speechPlayer.stop()
                    activeGame = chosen
                },
                onBack = {
                    speechPlayer.stop()
                    onBack()
                }
            )

            EnglishMiniGame.BALLOON_POP -> EnglishBalloonPopGameScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = onToggleSound,
                onBackToArena = { activeGame = null }
            )

            EnglishMiniGame.WORD_TRAIN -> EnglishWordTrainGameScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = onToggleSound,
                onBackToArena = { activeGame = null }
            )

            EnglishMiniGame.TREASURE_BOXES -> EnglishTreasureBoxesGameScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = onToggleSound,
                onBackToArena = { activeGame = null }
            )
        }
    }
}

@Composable
private fun EnglishGamesArenaLobby(
    schoolCode: String,
    studentId: String,
    studentName: String,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    isSpeaking: Boolean,
    speechPlayer: EnglishSpeechPlayer,
    onToggleSound: () -> Unit,
    onLaunchGame: (EnglishMiniGame) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberEnglishOasisPalette(isDarkMode)
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    val revision by EnglishOasisProgressStore.progressRevision.collectAsState()
    val progress = remember(effectiveSchool, effectiveStudent, revision) {
        EnglishOasisProgressStore.loadProgress(context, effectiveSchool, effectiveStudent)
    }

    val firstName = studentName.trim().substringBefore(" ").ifBlank { "يا بطل" }
    val pipoGreeting = when {
        progress.completedDistinctGamesCount >= 3 ->
            "أنت بطل حقيقي يا $firstName! هل تستطيع كسر أرقامك القياسية اليوم؟"
        progress.completedDistinctGamesCount >= 1 ->
            "أحسنت يا $firstName! اختر لعبتك التالية واجمع المزيد من النجوم الذهبية!"
        else ->
            "أهلاً بك يا $firstName في ساحة الألعاب! اختر لعبة ممتعة ولننطلق الآن!"
    }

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
                    .testTag("english_games_arena_lobby")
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
                    // ترويسة الساحة النيلية-البنفسجية والفيروزية
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF1F1656),
                                        Color(0xFF3E299E),
                                        Color(0xFF128C8A)
                                    )
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                EnglishBack3DButton(
                                    onClick = onBack,
                                    testTagValue = "english_games_lobby_back_btn"
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "ساحة الألعاب التفاعلية",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp,
                                        color = Color(0xFFFFFDF6),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "تعلّم والعب واربح نجوم أبطال الصف",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF99F6E4),
                                        textAlign = TextAlign.Center
                                    )
                                }

                                EnglishSoundToggle3DButton(
                                    soundEnabled = soundEnabled,
                                    onClick = onToggleSound,
                                    testTagValue = "english_games_lobby_sound_btn"
                                )
                            }

                            // شريط نجوم الألعاب + وسام الساحة
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFFD166),
                                    shadowElevation = 3.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Canvas(modifier = Modifier.size(15.dp)) {
                                            drawEnglishFivePointStar(
                                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                radius = size.minDimension * 0.48f,
                                                color = Color(0xFF92400E)
                                            )
                                        }
                                        Text(
                                            text = "نجوم الألعاب: ${EnglishOasisProgressStore.toArabicIndicDigits(progress.gamesStars)}",
                                            fontFamily = EnglishTajawalFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                            color = Color(0xFF21175B)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color(0xFF99F6E4).copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "${progress.gamesMasteryBadgeTitle} • ${EnglishOasisProgressStore.toArabicIndicDigits(progress.completedDistinctGamesCount)} من ٣",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFFFFFDF6),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // بطاقة تشجيع بِيبو
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = palette.surfaceCard,
                            shadowElevation = if (palette.isDark) 4.dp else 7.dp,
                            border = BorderStroke(1.3.dp, palette.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) {
                                        speechPlayer.speakNormal("Let's play and win golden stars!")
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PipoParrot3D(
                                    mood = if (isSpeaking) PipoMood.SPEAKING else PipoMood.CELEBRATING,
                                    isDarkMode = palette.isDark,
                                    size = 76.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "بِيبو يشجّعك!",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = if (palette.isDark) Color(0xFFFFEE99) else palette.indigoRoyal
                                    )
                                    Text(
                                        text = pipoGreeting,
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = palette.inkSecondary
                                    )
                                }
                            }
                        }

                        // بطاقات الألعاب التفاعلية الثلاث بعناوين كاملة دون قصّ
                        EnglishMiniGame.entries.forEach { miniGame ->
                            val bestScore = progress.bestScoreForGame(miniGame.id)
                            GameArenaChoiceCard(
                                game = miniGame,
                                bestScore = bestScore,
                                onPlay = { onLaunchGame(miniGame) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GameArenaChoiceCard(
    game: EnglishMiniGame,
    bestScore: Int,
    onPlay: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "arena_game_card_scale_${game.id}"
    )

    val bestScoreLabel = if (bestScore > 0) {
        "أفضل نتيجة: ${EnglishOasisProgressStore.toArabicIndicDigits(bestScore)} / ٥"
    } else {
        "أفضل نتيجة: ٠ / ٥"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = 9.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = game.gradientMid.copy(alpha = 0.28f),
                spotColor = game.gradientStart.copy(alpha = 0.34f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(game.gradientStart, game.gradientMid, game.gradientEnd)
                )
            )
            .border(
                width = 1.4.dp,
                color = game.borderAccent.copy(alpha = 0.78f),
                shape = RoundedCornerShape(26.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onPlay
            )
            .semantics { contentDescription = "${game.titleArabic}، $bestScoreLabel" }
            .testTag("arena_game_card_${game.id}")
    ) {
        // زخارف إضاءة ونجوم خفيفة بـ Canvas داخل البطاقة
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.50f),
                    radius = w * 0.30f
                ),
                radius = w * 0.30f,
                center = Offset(w * 0.14f, h * 0.50f)
            )
            drawEnglishFivePointStar(
                center = Offset(w * 0.84f, h * 0.20f),
                radius = 5.5.dp.toPx(),
                color = Color(0xFFFFEE99).copy(alpha = 0.45f)
            )
            drawEnglishFivePointStar(
                center = Offset(w * 0.26f, h * 0.84f),
                radius = 4.5.dp.toPx(),
                color = Color.White.copy(alpha = 0.35f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.52f))
                    ) {
                        Text(
                            text = game.badgeArabic,
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF140D3B).copy(alpha = 0.42f)
                    ) {
                        Text(
                            text = bestScoreLabel,
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = Color(0xFFFFEE99),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                // عنوان اللعبة كاملاً بدون أي قصّ أو ثلاث نقاط
                Text(
                    text = game.titleArabic,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    color = Color(0xFFFFFDF6)
                )

                Text(
                    text = game.subtitleArabic,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = Color(0xFFF1F5F9)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    onClick = onPlay,
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFD166),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("arena_play_btn_${game.id}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "العب الآن",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            color = Color(0xFF21175B)
                        )
                    }
                }
            }

            // مشهد اللعبة المرسوم بـ Canvas
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                modifier = Modifier.size(90.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    LobbyGameSceneArt(game = game, size = 82.dp)
                }
            }
        }
    }
}
