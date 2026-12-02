package com.example.englishoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * الألعاب التفاعلية الثلاث داخل «ساحة الألعاب التفاعلية».
 */
enum class EnglishMiniGame(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String,
    val badgeArabic: String,
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val borderAccent: Color
) {
    BALLOON_POP(
        id = EnglishOasisProgressStore.GAME_BALLOON,
        titleArabic = "بالونات الحروف والأصوات",
        subtitleArabic = "فرقع البالون الصحيح قبل أن يطير بعيداً!",
        badgeArabic = "سرعة وانتباه",
        gradientStart = Color(0xFF0E7490),
        gradientMid = Color(0xFF0284C7),
        gradientEnd = Color(0xFF38BDF8),
        borderAccent = Color(0xFFBAE6FD)
    ),
    WORD_TRAIN(
        id = EnglishOasisProgressStore.GAME_TRAIN,
        titleArabic = "قطار مكعبات الكلمات",
        subtitleArabic = "ركّب حروف الكلمة بالترتيب لينطلق القطار!",
        badgeArabic = "تركيب وهجاء",
        gradientStart = Color(0xFF3730A3),
        gradientMid = Color(0xFF5B21B6),
        gradientEnd = Color(0xFF8B5CF6),
        borderAccent = Color(0xFFFFD166)
    ),
    TREASURE_BOXES(
        id = EnglishOasisProgressStore.GAME_TREASURE,
        titleArabic = "صناديق الكنز السحرية",
        subtitleArabic = "استمع لـ بِيبو وافتح الصندوق المطابق!",
        badgeArabic = "استماع وذكاء",
        gradientStart = Color(0xFF9A3412),
        gradientMid = Color(0xFFD97706),
        gradientEnd = Color(0xFFF59E0B),
        borderAccent = Color(0xFFFEF08A)
    )
}

/**
 * الشريط العلوي الموحّد لكل لعبة داخل ساحة الألعاب التفاعلية:
 * زر الخروج + رقم الجولة (الجولة ١ من ٥) + شريط سلسلة الانتصارات المتتالية + زر إعادة الصوت.
 */
@Composable
fun EnglishGameTopBar(
    gameTitle: String,
    currentRound: Int,
    totalRounds: Int,
    streak: Int,
    soundEnabled: Boolean,
    onReplayAudio: () -> Unit,
    onToggleSound: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1F1656),
                        Color(0xFF3D299B),
                        Color(0xFF5B41CC)
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                EnglishBack3DButton(
                    onClick = onExit,
                    testTagValue = "english_game_exit_btn"
                )

                Text(
                    text = gameTitle,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.5.sp,
                    color = Color(0xFFFFFDF6),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onReplayAudio,
                        shape = CircleShape,
                        color = Color(0xFF20C5B7),
                        border = BorderStroke(1.2.dp, Color(0xFF99F6E4)),
                        modifier = Modifier
                            .size(44.dp)
                            .semantics { contentDescription = "إعادة الاستماع للصوت" }
                            .testTag("english_game_replay_audio_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            EnglishSpeakerPlay3DIcon(size = 20.dp, tint = Color(0xFF0E2A36))
                        }
                    }

                    EnglishSoundToggle3DButton(
                        soundEnabled = soundEnabled,
                        onClick = onToggleSound,
                        testTagValue = "english_game_sound_toggle_btn"
                    )
                }
            }

            // صف الجولة + سلسلة الانتصارات المتتالية
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "الجولة ${EnglishOasisProgressStore.toArabicIndicDigits(currentRound)} من ${EnglishOasisProgressStore.toArabicIndicDigits(totalRounds)}",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = Color(0xFFFFFDF6)
                        )
                        // نقاط تقدّم مصغّرة للجولات الخمس
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 1..totalRounds) {
                                Box(
                                    modifier = Modifier
                                        .size(if (i == currentRound) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                i < currentRound -> Color(0xFF20C5B7)
                                                i == currentRound -> Color(0xFFFFD166)
                                                else -> Color.White.copy(alpha = 0.30f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                // شارة سلسلة الانتصارات المتتالية
                val streakHot = streak >= 2
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (streakHot) Color(0xFFFFD166) else Color.White.copy(alpha = 0.15f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (streakHot) Color(0xFFFFFBEB) else Color(0xFFFFD166).copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        GameStreakSparkCanvasIcon(
                            size = 15.dp,
                            active = streakHot
                        )
                        Text(
                            text = "سلسلة: ×${EnglishOasisProgressStore.toArabicIndicDigits(streak)}",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = if (streakHot) Color(0xFF3B1A00) else Color(0xFFFFEE99)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameStreakSparkCanvasIcon(size: Dp, active: Boolean) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val bolt = Path().apply {
            moveTo(w * 0.58f, h * 0.06f)
            lineTo(w * 0.22f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.38f, h * 0.94f)
            lineTo(w * 0.80f, h * 0.42f)
            lineTo(w * 0.52f, h * 0.42f)
            close()
        }
        drawPath(
            path = bolt,
            color = if (active) Color(0xFFEA580C) else Color(0xFFFFD166)
        )
    }
}

/**
 * شاشة الاحتفال والمكافأة الفخمة عند إتمام الجولات الـ 5 من أي لعبة:
 * تعرض شخصية بِيبو مع نجوم متساقطة بـ Canvas والنتيجة النهائية ووسام الإنجاز وزري الإعادة والعودة.
 */
@Composable
fun EnglishGameResultOverlay(
    game: EnglishMiniGame,
    score: Int,
    totalRounds: Int,
    bestStreak: Int,
    awardResult: GameSessionAwardResult,
    isDarkMode: Boolean,
    onPlayAgain: () -> Unit,
    onBackToArena: () -> Unit
) {
    val palette = rememberEnglishOasisPalette(isDarkMode)
    val infinite = rememberInfiniteTransition(label = "game_result_confetti")
    val fallPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall_phase"
    )
    val badgePulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "result_badge_pulse"
    )

    val medalTitle = when {
        score >= totalRounds -> "وسام البطل الذهبي"
        score >= 4 -> "وسام النجم المبدع"
        score >= 3 -> "وسام المستكشف اللامع"
        else -> "وسام المثابرة الجميلة"
    }
    val encouragementLine = when {
        score >= totalRounds -> "أداء خارق يا بطل! أتممت كل الجولات ببراعة!"
        score >= 4 -> "عمل رائع جداً! أنت قريب من الدرجة الكاملة!"
        score >= 3 -> "ممتاز! واصل اللعب لتجمع المزيد من النجوم!"
        else -> "محاولة رائعة! جرّب جولة جديدة وستتألّق أكثر!"
    }

    val particles = remember {
        listOf(
            Triple(0.10f, 0.05f, Color(0xFFFFD166)),
            Triple(0.22f, 0.35f, Color(0xFF20C5B7)),
            Triple(0.36f, 0.14f, Color(0xFFFF6B6B)),
            Triple(0.50f, 0.42f, Color(0xFF8B7CF6)),
            Triple(0.64f, 0.10f, Color(0xFFFFD166)),
            Triple(0.76f, 0.28f, Color(0xFF38BDF8)),
            Triple(0.89f, 0.18f, Color(0xFF20C5B7)),
            Triple(0.16f, 0.65f, Color(0xFFFF9999)),
            Triple(0.84f, 0.60f, Color(0xFFFFEE99)),
            Triple(0.45f, 0.72f, Color(0xFF5CEEE1))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0828).copy(alpha = 0.80f))
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("english_game_result_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // طبقة النجوم والجسيمات الاحتفالية المتساقطة بـ Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            particles.forEachIndexed { idx, (xFrac, yStart, color) ->
                val yNorm = (yStart + fallPhase + idx * 0.07f) % 1f
                val sway = sin((fallPhase * 2f * PI + idx).toDouble()).toFloat() * 14.dp.toPx()
                val center = Offset(w * xFrac + sway, h * yNorm)
                if (idx % 2 == 0) {
                    drawEnglishFivePointStar(
                        center = center,
                        radius = (6 + (idx % 4) * 2).dp.toPx(),
                        color = color.copy(alpha = 0.85f)
                    )
                } else {
                    drawCircle(
                        color = color.copy(alpha = 0.75f),
                        radius = (4 + (idx % 3)).dp.toPx(),
                        center = center
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(30.dp),
            color = palette.surfaceCard,
            shadowElevation = 16.dp,
            border = BorderStroke(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFD166), Color(0xFF20C5B7), Color(0xFF8B7CF6))
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // شارة الوسام الذهبية
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFD166).copy(alpha = if (palette.isDark) 0.22f else 0.30f),
                    border = BorderStroke(1.2.dp, Color(0xFFFFD166))
                ) {
                    Text(
                        text = medalTitle,
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (palette.isDark) Color(0xFFFFEE99) else Color(0xFF78350F),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }

                // مشهد بِيبو المحتفل مع النجوم
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(124.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFD166).copy(alpha = 0.34f * badgePulse),
                                    Color(0xFF20C5B7).copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.50f
                        )
                    }
                    PipoParrot3D(
                        mood = PipoMood.CELEBRATING,
                        isDarkMode = palette.isDark,
                        size = 110.dp
                    )
                }

                Text(
                    text = game.titleArabic,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center
                )

                // النتيجة الكبيرة وصف النجوم الخمس
                Text(
                    text = "النتيجة: ${EnglishOasisProgressStore.toArabicIndicDigits(score)} من ${EnglishOasisProgressStore.toArabicIndicDigits(totalRounds)}",
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    color = if (palette.isDark) Color(0xFFFFEE99) else palette.indigoRoyal,
                    textAlign = TextAlign.Center
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..totalRounds) {
                        val filled = i <= score
                        Canvas(modifier = Modifier.size(32.dp)) {
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            drawEnglishFivePointStar(
                                center = c,
                                radius = size.minDimension * 0.45f,
                                color = if (filled) Color(0xFFFFC107) else Color(0xFF94A3B8).copy(alpha = 0.28f)
                            )
                            if (filled) {
                                drawEnglishFivePointStar(
                                    center = Offset(c.x - 1.dp.toPx(), c.y - 1.dp.toPx()),
                                    radius = size.minDimension * 0.26f,
                                    color = Color(0xFFFFFBEB).copy(alpha = 0.72f)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = encouragementLine,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = palette.inkSecondary,
                    textAlign = TextAlign.Center
                )

                // بطاقة تفصيل النجوم المكتسبة وأعلى سلسلة
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (palette.isDark) palette.surfaceElevated else Color(0xFFF3F0FF),
                    border = BorderStroke(1.dp, palette.indigoBright.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (awardResult.starsAwarded > 0) {
                                    "+${EnglishOasisProgressStore.toArabicIndicDigits(awardResult.starsAwarded)} نجوم"
                                } else {
                                    "جولة تدريبية"
                                },
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = if (awardResult.starsAwarded > 0) Color(0xFFD97706) else palette.inkPrimary
                            )
                            Text(
                                text = when {
                                    awardResult.isNewBest -> "رقم قياسي جديد!"
                                    awardResult.starsAwarded > 0 -> "أُضيفت لأبطال الصف"
                                    awardResult.reachedDailyPracticeCap -> "أتممت نجوم التدريب اليوم"
                                    else -> "أفضل نتيجة: ${EnglishOasisProgressStore.toArabicIndicDigits(awardResult.bestScore)} / ٥"
                                },
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = palette.inkSecondary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(width = 1.dp, height = 32.dp)
                                .background(palette.cardBorder)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "×${EnglishOasisProgressStore.toArabicIndicDigits(bestStreak)}",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color(0xFF0F766E)
                            )
                            Text(
                                text = "أطول سلسلة",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }

                // زران واضحان: العب مرة أخرى + العودة لساحة الألعاب
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF20C5B7),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("english_game_play_again_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "العب مرة أخرى",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = Color(0xFF0E2A36)
                            )
                        }
                    }

                    Surface(
                        onClick = onBackToArena,
                        shape = RoundedCornerShape(50),
                        color = palette.indigoRoyal,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("english_game_back_arena_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "العودة لساحة الألعاب",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = Color(0xFFFFFDF6),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * رسومات فيكتور غنية بـ Jetpack Compose Canvas للصور المستخدمة في «قطار مكعبات الكلمات» و«صناديق الكنز السحرية».
 * تعيد استخدام رسومات EnglishVocabCatalog عند توفّرها، وتضيف رسومات مخصّصة واضحة للـ sun, car, bus, hat, apple, tree.
 */
@Composable
fun GamePictureCanvasArt(
    artKey: String,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    // إعادة استخدام رسومات عوالم الكلمات إن كانت موجودة في الكتالوج
    val reusedVocabId = when (artKey.lowercase()) {
        "cat" -> "animal_cat"
        "dog" -> "animal_dog"
        "lion" -> "animal_lion"
        "duck" -> "animal_duck"
        "bee" -> "animal_bee"
        "book" -> "hs_book"
        "pen" -> "hs_pen"
        "cup" -> "hs_cup"
        "red" -> "color_red"
        else -> null
    }
    if (reusedVocabId != null) {
        val word = remember(reusedVocabId) {
            EnglishVocabCatalog.allWords.firstOrNull { it.id == reusedVocabId }
        }
        if (word != null) {
            VocabWordCanvasIllustration(
                word = word,
                size = size,
                modifier = modifier
            )
            return
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = this.size.width
        val h = this.size.height
        when (artKey.lowercase()) {
            "sun" -> drawBrightSunArt(w, h)
            "car" -> drawFastCarArt(w, h)
            "bus" -> drawSchoolBusArt(w, h)
            "hat" -> drawMagicHatArt(w, h)
            "apple" -> drawRedAppleArt(w, h)
            "tree" -> drawGreenTreeArt(w, h)
            else -> drawBrightSunArt(w, h)
        }
    }
}

private fun DrawScope.drawBrightSunArt(w: Float, h: Float) {
    val cx = w * 0.50f
    val cy = h * 0.50f
    // هالة دافئة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD166).copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.48f
        ),
        radius = w * 0.48f,
        center = Offset(cx, cy)
    )
    // أشعة الشمس
    for (i in 0 until 10) {
        val angle = (i * 36.0) * PI / 180.0
        val sx = cx + cos(angle).toFloat() * w * 0.31f
        val sy = cy + sin(angle).toFloat() * h * 0.31f
        val ex = cx + cos(angle).toFloat() * w * 0.44f
        val ey = cy + sin(angle).toFloat() * h * 0.44f
        drawLine(
            color = Color(0xFFF59E0B),
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
    }
    // قرص الشمس المضيء
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFF59E0B)),
            center = Offset(cx - w * 0.06f, cy - h * 0.06f),
            radius = w * 0.30f
        ),
        radius = w * 0.27f,
        center = Offset(cx, cy)
    )
    // وجه مبتسم لطيف
    drawCircle(Color(0xFF78350F), w * 0.032f, Offset(cx - w * 0.09f, cy - h * 0.04f))
    drawCircle(Color(0xFF78350F), w * 0.032f, Offset(cx + w * 0.09f, cy - h * 0.04f))
    val smile = Path().apply {
        moveTo(cx - w * 0.09f, cy + h * 0.05f)
        quadraticTo(cx, cy + h * 0.14f, cx + w * 0.09f, cy + h * 0.05f)
    }
    drawPath(smile, Color(0xFF78350F), style = Stroke(w * 0.032f, cap = StrokeCap.Round))
}

private fun DrawScope.drawFastCarArt(w: Float, h: Float) {
    // ظل الطريق
    drawOval(Color(0xFF1E293B).copy(alpha = 0.20f), Offset(w * 0.10f, h * 0.74f), Size(w * 0.80f, h * 0.14f))
    // هيكل السيارة الرياضي
    val roof = Path().apply {
        moveTo(w * 0.24f, h * 0.50f)
        lineTo(w * 0.36f, h * 0.26f)
        lineTo(w * 0.66f, h * 0.26f)
        lineTo(w * 0.78f, h * 0.50f)
        close()
    }
    drawPath(roof, Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))))
    // نافذتان لامعتان
    drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.36f, h * 0.31f), Size(w * 0.14f, h * 0.15f), CornerRadius(w * 0.04f))
    drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.53f, h * 0.31f), Size(w * 0.15f, h * 0.15f), CornerRadius(w * 0.04f))
    // الجسم السفلي
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFDC2626))),
        topLeft = Offset(w * 0.10f, h * 0.46f),
        size = Size(w * 0.80f, h * 0.25f),
        cornerRadius = CornerRadius(w * 0.11f)
    )
    // مصباح أمامي متوهّج
    drawCircle(Color(0xFFFEF08A), w * 0.055f, Offset(w * 0.85f, h * 0.56f))
    // عجلتان
    listOf(0.28f, 0.72f).forEach { x ->
        drawCircle(Color(0xFF1E293B), w * 0.11f, Offset(w * x, h * 0.72f))
        drawCircle(Color(0xFFE2E8F0), w * 0.05f, Offset(w * x, h * 0.72f))
    }
}

private fun DrawScope.drawSchoolBusArt(w: Float, h: Float) {
    drawOval(Color(0xFF1E293B).copy(alpha = 0.20f), Offset(w * 0.08f, h * 0.75f), Size(w * 0.84f, h * 0.13f))
    // جسم الحافلة الصفراء
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B))),
        topLeft = Offset(w * 0.10f, h * 0.24f),
        size = Size(w * 0.80f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.10f)
    )
    // خط جانبي كحلي
    drawRect(Color(0xFF1E3A8A), Offset(w * 0.10f, h * 0.55f), Size(w * 0.80f, h * 0.06f))
    // نوافذ الحافلة
    for (i in 0..2) {
        drawRoundRect(
            color = Color(0xFFBAE6FD),
            topLeft = Offset(w * (0.16f + i * 0.23f), h * 0.31f),
            size = Size(w * 0.18f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.04f)
        )
    }
    // عجلتان
    listOf(0.28f, 0.72f).forEach { x ->
        drawCircle(Color(0xFF1E293B), w * 0.105f, Offset(w * x, h * 0.73f))
        drawCircle(Color(0xFFE2E8F0), w * 0.045f, Offset(w * x, h * 0.73f))
    }
}

private fun DrawScope.drawMagicHatArt(w: Float, h: Float) {
    // قبعة ملونة مبهجة بشريط ذهبي ونجمة
    drawOval(Color(0xFF312E81).copy(alpha = 0.20f), Offset(w * 0.12f, h * 0.74f), Size(w * 0.76f, h * 0.12f))
    // حافة القبعة العريضة
    drawOval(
        brush = Brush.horizontalGradient(listOf(Color(0xFF4338CA), Color(0xFF7C3AED), Color(0xFF4338CA))),
        topLeft = Offset(w * 0.08f, h * 0.62f),
        size = Size(w * 0.84f, h * 0.20f)
    )
    // جسم القبعة العلوي
    val crown = Path().apply {
        moveTo(w * 0.24f, h * 0.68f)
        lineTo(w * 0.30f, h * 0.20f)
        quadraticTo(w * 0.50f, h * 0.12f, w * 0.70f, h * 0.20f)
        lineTo(w * 0.76f, h * 0.68f)
        close()
    }
    drawPath(crown, Brush.verticalGradient(listOf(Color(0xFF8B5CF6), Color(0xFF4C1D95))))
    // شريط ذهبي
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFFFD166), Color(0xFFF59E0B))),
        topLeft = Offset(w * 0.25f, h * 0.54f),
        size = Size(w * 0.50f, h * 0.10f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    // نجمة لامعة في المنتصف
    drawEnglishFivePointStar(
        center = Offset(w * 0.50f, h * 0.40f),
        radius = w * 0.11f,
        color = Color(0xFFFFEE99)
    )
}

private fun DrawScope.drawRedAppleArt(w: Float, h: Float) {
    drawOval(Color(0xFF1E293B).copy(alpha = 0.16f), Offset(w * 0.22f, h * 0.80f), Size(w * 0.56f, h * 0.10f))
    // التفاحة الحمراء اللامعة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF8A8A), Color(0xFFEF4444), Color(0xFFB91C1C)),
            center = Offset(w * 0.38f, h * 0.45f),
            radius = w * 0.34f
        ),
        radius = w * 0.25f,
        center = Offset(w * 0.39f, h * 0.56f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF6B6B), Color(0xFFDC2626), Color(0xFF991B1B)),
            center = Offset(w * 0.58f, h * 0.46f),
            radius = w * 0.34f
        ),
        radius = w * 0.25f,
        center = Offset(w * 0.61f, h * 0.56f)
    )
    // لمعة بيضاء
    drawOval(Color.White.copy(alpha = 0.55f), Offset(w * 0.24f, h * 0.42f), Size(w * 0.10f, h * 0.18f))
    // الساق والورقة الخضراء
    drawLine(
        color = Color(0xFF78350F),
        start = Offset(w * 0.50f, h * 0.36f),
        end = Offset(w * 0.53f, h * 0.18f),
        strokeWidth = w * 0.06f,
        cap = StrokeCap.Round
    )
    val leaf = Path().apply {
        moveTo(w * 0.53f, h * 0.25f)
        quadraticTo(w * 0.72f, h * 0.12f, w * 0.78f, h * 0.28f)
        quadraticTo(w * 0.64f, h * 0.34f, w * 0.53f, h * 0.25f)
        close()
    }
    drawPath(leaf, Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF059669))))
}

private fun DrawScope.drawGreenTreeArt(w: Float, h: Float) {
    drawOval(Color(0xFF065F46).copy(alpha = 0.20f), Offset(w * 0.18f, h * 0.80f), Size(w * 0.64f, h * 0.10f))
    // جذع الشجرة
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF92400E), Color(0xFF78350F))),
        topLeft = Offset(w * 0.41f, h * 0.54f),
        size = Size(w * 0.18f, h * 0.30f),
        cornerRadius = CornerRadius(w * 0.05f)
    )
    // أوراق خضراء كثيفة بعمق لوني
    drawCircle(Color(0xFF059669), w * 0.23f, Offset(w * 0.34f, h * 0.48f))
    drawCircle(Color(0xFF059669), w * 0.23f, Offset(w * 0.66f, h * 0.48f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6EE7B7), Color(0xFF10B981), Color(0xFF047857)),
            center = Offset(w * 0.46f, h * 0.28f),
            radius = w * 0.32f
        ),
        radius = w * 0.27f,
        center = Offset(w * 0.50f, h * 0.34f)
    )
    // تفاحات صغيرة مبهجة على الشجرة
    drawCircle(Color(0xFFFF6B6B), w * 0.045f, Offset(w * 0.36f, h * 0.42f))
    drawCircle(Color(0xFFFF6B6B), w * 0.045f, Offset(w * 0.60f, h * 0.36f))
    drawCircle(Color(0xFFFFD166), w * 0.042f, Offset(w * 0.50f, h * 0.50f))
}

/**
 * مشاهد مصغّرة مرسومة بـ Canvas لبطاقات الألعاب الثلاث في بهو ساحة الألعاب التفاعلية.
 */
@Composable
fun LobbyGameSceneArt(
    game: EnglishMiniGame,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (game) {
            EnglishMiniGame.BALLOON_POP -> {
                // ثلاثة بالونات لامعة ملونة بخيوط متمايلة
                val balloons = listOf(
                    Triple(Offset(w * 0.28f, h * 0.44f), w * 0.20f, Color(0xFFFF6B6B)),
                    Triple(Offset(w * 0.72f, h * 0.46f), w * 0.19f, Color(0xFFFFD166)),
                    Triple(Offset(w * 0.50f, h * 0.32f), w * 0.23f, Color(0xFF20C5B7))
                )
                balloons.forEach { (center, r, color) ->
                    // خيط متمايل
                    val stringPath = Path().apply {
                        moveTo(center.x, center.y + r * 1.18f)
                        quadraticTo(center.x + r * 0.32f, center.y + r * 1.65f, center.x - r * 0.12f, h * 0.92f)
                    }
                    drawPath(stringPath, Color.White.copy(alpha = 0.78f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                    // جسم البالون البيضاوي اللامع
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.65f), color, color.copy(alpha = 0.85f)),
                            center = Offset(center.x - r * 0.30f, center.y - r * 0.32f),
                            radius = r * 1.4f
                        ),
                        topLeft = Offset(center.x - r, center.y - r * 1.12f),
                        size = Size(r * 2f, r * 2.24f)
                    )
                    drawOval(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(center.x - r * 0.55f, center.y - r * 0.75f),
                        size = Size(r * 0.34f, r * 0.55f)
                    )
                }
            }

            EnglishMiniGame.WORD_TRAIN -> {
                // سكة القطار
                drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.06f, h * 0.78f), Offset(w * 0.94f, h * 0.78f), 3.dp.toPx(), StrokeCap.Round)
                // دخان لطيف
                drawCircle(Color.White.copy(alpha = 0.68f), w * 0.07f, Offset(w * 0.24f, h * 0.20f))
                drawCircle(Color.White.copy(alpha = 0.50f), w * 0.055f, Offset(w * 0.34f, h * 0.13f))
                // قاطرة القطار
                drawRoundRect(Color(0xFFFFD166), Offset(w * 0.14f, h * 0.30f), Size(w * 0.12f, h * 0.18f), CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFFFF6B6B), Offset(w * 0.10f, h * 0.42f), Size(w * 0.38f, h * 0.28f), CornerRadius(w * 0.09f))
                drawRoundRect(Color(0xFFBAE6FD), Offset(w * 0.28f, h * 0.46f), Size(w * 0.14f, h * 0.12f), CornerRadius(w * 0.04f))
                // عربة الحروف
                drawRoundRect(Color(0xFF20C5B7), Offset(w * 0.54f, h * 0.44f), Size(w * 0.34f, h * 0.26f), CornerRadius(w * 0.08f))
                drawRoundRect(Color(0xFFFFFDF6), Offset(w * 0.60f, h * 0.49f), Size(w * 0.22f, h * 0.16f), CornerRadius(w * 0.04f))
                // وصلة
                drawLine(Color(0xFFFFD166), Offset(w * 0.48f, h * 0.60f), Offset(w * 0.54f, h * 0.60f), 3.dp.toPx())
                // عجلات
                listOf(0.20f, 0.38f, 0.62f, 0.80f).forEach { x ->
                    drawCircle(Color(0xFF1E1B4B), w * 0.075f, Offset(w * x, h * 0.72f))
                    drawCircle(Color(0xFFFFD166), w * 0.032f, Offset(w * x, h * 0.72f))
                }
            }

            EnglishMiniGame.TREASURE_BOXES -> {
                // إشعاع ذهبي علوي
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFBEB).copy(alpha = 0.62f), Color(0xFFFFD166).copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.36f),
                        radius = w * 0.42f
                    ),
                    radius = w * 0.42f,
                    center = Offset(w * 0.50f, h * 0.36f)
                )
                // غطاء الصندوق المفتوح قليلاً
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFFB45309))),
                    topLeft = Offset(w * 0.16f, h * 0.28f),
                    size = Size(w * 0.68f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.12f)
                )
                // جسم الصندوق الخشبي المذهّب
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF78350F))),
                    topLeft = Offset(w * 0.14f, h * 0.46f),
                    size = Size(w * 0.72f, h * 0.36f),
                    cornerRadius = CornerRadius(w * 0.09f)
                )
                // أشرطة ذهبية وقفل لامع
                drawRect(Color(0xFFFFD166), Offset(w * 0.24f, h * 0.46f), Size(w * 0.08f, h * 0.36f))
                drawRect(Color(0xFFFFD166), Offset(w * 0.68f, h * 0.46f), Size(w * 0.08f, h * 0.36f))
                drawRoundRect(Color(0xFFFEF08A), Offset(w * 0.43f, h * 0.48f), Size(w * 0.14f, h * 0.16f), CornerRadius(w * 0.04f))
                // نجوم متطايرة فوق الصندوق
                drawEnglishFivePointStar(Offset(w * 0.32f, h * 0.18f), w * 0.08f, Color(0xFFFFEE99))
                drawEnglishFivePointStar(Offset(w * 0.68f, h * 0.16f), w * 0.07f, Color(0xFF5CEEE1))
                drawEnglishFivePointStar(Offset(w * 0.50f, h * 0.12f), w * 0.09f, Color(0xFFFFD166))
            }
        }
    }
}
