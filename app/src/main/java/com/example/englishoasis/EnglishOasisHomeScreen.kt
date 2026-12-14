package com.example.englishoasis

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * المدخل الرئيسي ثلاثي الأبعاد لـ «واحة الإنكليزية الذكية» (English Oasis):
 * - ترويسة الفضاء اللغوي الـ 3D بتدرّج نيلي-بنفسجي ومكعبات A B C طافية وتموّج سفلي فيروزي-ذهبي وبطاقة «وسام المستكشف».
 * - بطاقة الترحيب التفاعلية مع الببغاء المستكشف «بِيبو — Pipo» وزر نطق التحية الإنكليزية الفورية.
 * - التسلسل الهرمي للمحطات الأربع بعناوين كاملة 100% دون أي قصّ أو ثلاث نقاط.
 */
@Composable
fun EnglishOasisHomeScreen(
    schoolCode: String,
    studentId: String,
    studentName: String,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    arabicExplainEnabled: Boolean = true,
    isSpeaking: Boolean,
    onToggleSound: () -> Unit,
    onToggleArabicExplain: () -> Unit = {},
    onSpeakGreeting: () -> Unit,
    onOpenLettersLab: () -> Unit,
    onOpenGamesArena: () -> Unit,
    onOpenWordsWorlds: () -> Unit,
    onOpenSpeakWithPipo: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberEnglishOasisPalette(isDarkMode)
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }
    val displayName = studentName.trim().ifBlank { "بطل الإنكليزية" }

    val revision by EnglishOasisProgressStore.progressRevision.collectAsState()
    val progress = remember(effectiveSchool, effectiveStudent, revision) {
        EnglishOasisProgressStore.loadProgress(context, effectiveSchool, effectiveStudent)
    }
    val unifiedStars = remember(effectiveSchool, effectiveStudent, revision) {
        EnglishOasisProgressStore.getUnifiedFourOasesStars(context, effectiveSchool, effectiveStudent)
    }

    LaunchedEffect(effectiveSchool, effectiveStudent) {
        EnglishOasisProgressStore.refreshFromCloudIfAvailable(context, effectiveSchool, effectiveStudent)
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
                    .testTag("english_oasis_home_screen")
            ) {
                // نقوش خلفية خفيفة وهادئة لمكعبات الفضاء اللغوي
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawEnglishMagicCubesBackdrop(tint = palette.subtlePatternTint)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1) الترويسة العلوية 3D مع مكعبات A B C طافية وتموّج فيروزي-ذهبي و«وسام المستكشف»
                    EnglishMagicSpaceHeader(
                        palette = palette,
                        progress = progress,
                        unifiedTotalStars = unifiedStars.totalPlatformStars,
                        soundEnabled = soundEnabled,
                        onBack = onBack,
                        onToggleSound = onToggleSound,
                        arabicExplainEnabled = arabicExplainEnabled,
                        onToggleArabicExplain = onToggleArabicExplain
                    )

                    // 2) المحتوى الرئيسي بعرض متكيف ومريح للعين
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // بطاقة الترحيب التفاعلية مع «بِيبو» (بدون مربّع باهت حوله)
                        PipoWelcomeInteractiveCard(
                            studentName = displayName,
                            palette = palette,
                            isSpeaking = isSpeaking,
                            onSpeakGreeting = onSpeakGreeting
                        )

                        // عنوان قسم المحطات
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "محطات الاستكشاف والتعلّم",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.5.sp,
                                color = palette.inkPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.indigoBright.copy(alpha = if (palette.isDark) 0.28f else 0.10f),
                                border = BorderStroke(1.dp, palette.indigoBright.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = "4 محطات تفاعلية",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    color = if (palette.isDark) Color(0xFFD9D0FF) else palette.indigoRoyal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // المحطة 1 — بطاقة الصدارة الكبرى (عرض كامل): مختبر الحروف والأصوات 3D
                        LettersLabHeroStationCard(
                            masteredLetters = progress.masteredLettersCount,
                            totalLetters = EnglishOasisProgressStore.TOTAL_LETTERS,
                            progressFraction = progress.lettersProgress,
                            onClick = onOpenLettersLab
                        )

                        // المحطة 2 — بطاقة الألعاب البارزة (عرض كامل بتصميم صالة ألعاب مبهجة)
                        GamesArcadeFeaturedCard(
                            completedGamesCount = progress.completedDistinctGamesCount,
                            gamesStars = progress.gamesStars,
                            masteryBadge = progress.gamesMasteryBadgeTitle,
                            onClick = onOpenGamesArena
                        )

                        // المحطتان 3 و 4 — صف ثنائي متوازن بارتفاع متساوٍ وعناوين كاملة بلا قصّ
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // يميناً (Start في RTL): عوالم الكلمات
                            EnglishTwinStationCard(
                                title = "عوالم الكلمات",
                                subtitle = "32 كلمة • 4 عوالم مصوّرة",
                                counterLabel = "${EnglishOasisProgressStore.toArabicIndicDigits(progress.masteredWordsCount)} من ٣٢",
                                progressFraction = progress.wordsProgress,
                                gradientColors = listOf(
                                    Color(0xFF0E6E78),
                                    Color(0xFF149E99),
                                    Color(0xFF20C5B7)
                                ),
                                borderHighlight = Color(0xFF99F6E4),
                                testTagValue = "english_station_words_worlds",
                                onClick = onOpenWordsWorlds,
                                iconContent = {
                                    EnglishWordsAlbum3DIcon(size = 64.dp)
                                },
                                modifier = Modifier.weight(1f)
                            )

                            // يساراً (End في RTL): تحدّث مع بِيبو
                            EnglishTwinStationCard(
                                title = "تحدّث مع بِيبو",
                                subtitle = "10 عبارات يومية بالصوت",
                                counterLabel = "${EnglishOasisProgressStore.toArabicIndicDigits(progress.completedPhrasesCount)} من ١٠",
                                progressFraction = progress.phrasesProgress,
                                gradientColors = listOf(
                                    Color(0xFF9D174D),
                                    Color(0xFFE11D48),
                                    Color(0xFFFF6B6B)
                                ),
                                borderHighlight = Color(0xFFFFD166),
                                testTagValue = "english_station_speak_pipo",
                                onClick = onOpenSpeakWithPipo,
                                iconContent = {
                                    EnglishSpeakBubble3DIcon(size = 64.dp)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EnglishMagicSpaceHeader(
    palette: EnglishOasisPalette,
    progress: EnglishOasisProgressState,
    unifiedTotalStars: Int,
    soundEnabled: Boolean,
    arabicExplainEnabled: Boolean = true,
    onBack: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleArabicExplain: () -> Unit = {}
) {
    val infinite = rememberInfiniteTransition(label = "english_header_cubes")
    val cubeFloatA by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "header_cube_a"
    )
    val cubeFloatB by infinite.animateFloat(
        initialValue = 4f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "header_cube_b"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        // خلفية الفضاء النيلي-البنفسجي الملكي + تموّج سفلي بخط مضيء فيروزي-ذهبي
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waveY = h - 14.dp.toPx()
            val amp = 8.dp.toPx()

            val headerFill = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, waveY - amp * 0.25f)
                cubicTo(
                    w * 0.78f, waveY + amp * 1.15f,
                    w * 0.62f, waveY - amp * 1.10f,
                    w * 0.48f, waveY
                )
                cubicTo(
                    w * 0.30f, waveY + amp * 1.15f,
                    w * 0.14f, waveY - amp * 1.05f,
                    0f, waveY + amp * 0.25f
                )
                close()
            }

            drawPath(
                path = headerFill,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF21175B),
                        Color(0xFF3F2A9E),
                        Color(0xFF5A40CC)
                    ),
                    start = Offset(w * 0.8f, 0f),
                    end = Offset(w * 0.1f, h)
                )
            )

            // هالات ضوئية فيروزية وذهبية في سماء الترويسة
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF20C5B7).copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.28f),
                    radius = w * 0.38f
                ),
                radius = w * 0.38f,
                center = Offset(w * 0.14f, h * 0.28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD166).copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.22f),
                    radius = w * 0.34f
                ),
                radius = w * 0.34f,
                center = Offset(w * 0.86f, h * 0.22f)
            )

            // نجوم صغيرة متلألئة في الخلفية
            val stars = listOf(
                Triple(0.18f, 0.20f, 5.5.dp.toPx()),
                Triple(0.34f, 0.15f, 4.dp.toPx()),
                Triple(0.68f, 0.18f, 5.dp.toPx()),
                Triple(0.84f, 0.42f, 4.5.dp.toPx()),
                Triple(0.12f, 0.56f, 4.dp.toPx())
            )
            stars.forEach { (fx, fy, r) ->
                drawEnglishFivePointStar(
                    center = Offset(w * fx, h * fy),
                    radius = r,
                    color = Color(0xFFFFD166).copy(alpha = 0.42f)
                )
            }

            // التموّج السفلي المضيء بتدرّج فيروزي-ذهبي
            val waveLine = Path().apply {
                moveTo(0f, waveY + amp * 0.25f)
                cubicTo(
                    w * 0.14f, waveY - amp * 1.05f,
                    w * 0.30f, waveY + amp * 1.15f,
                    w * 0.48f, waveY
                )
                cubicTo(
                    w * 0.62f, waveY - amp * 1.10f,
                    w * 0.78f, waveY + amp * 1.15f,
                    w, waveY - amp * 0.25f
                )
            }
            drawPath(
                path = waveLine,
                color = Color(0xFF20C5B7).copy(alpha = 0.26f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = waveLine,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF20C5B7),
                        Color(0xFFFFD166),
                        Color(0xFFFFFDF6),
                        Color(0xFF20C5B7)
                    )
                ),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // مكعبات A B C 3D طافية بديكور ناعم في الخلفية العلوية
        LetterCube3D(
            letter = "A",
            color = Color(0xFFFF6B6B),
            size = 28.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 68.dp, top = 12.dp)
                .offset(y = cubeFloatA.dp)
                .graphicsLayer { alpha = 0.84f; rotationZ = -10f }
        )
        LetterCube3D(
            letter = "B",
            color = Color(0xFF20C5B7),
            size = 26.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 66.dp, top = 16.dp)
                .offset(y = cubeFloatB.dp)
                .graphicsLayer { alpha = 0.84f; rotationZ = 11f }
        )
        LetterCube3D(
            letter = "C",
            color = Color(0xFFFFD166),
            textColor = Color(0xFF422006),
            size = 22.dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp, bottom = 36.dp)
                .offset(y = (cubeFloatA * 0.7f).dp)
                .graphicsLayer { alpha = 0.76f; rotationZ = 8f }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // شريط الأزرار العلوي والعنوان
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                EnglishBack3DButton(onClick = onBack)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "واحة تعلّم الإنكليزية",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color(0xFFFFFDF6),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = "عالم مكعبات الحروف والألعاب التفاعلية",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color(0xFF99F6E4),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(onClick = onToggleArabicExplain, shape = RoundedCornerShape(14.dp), color = if (arabicExplainEnabled) Color(0xFF10B981) else Color(0x661E293B), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))) { Text(if (arabicExplainEnabled) "عربي ✓" else "EN فقط", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) }
                    EnglishSoundToggle3DButton(soundEnabled = soundEnabled, onClick = onToggleSound)
                }
            }

            // بطاقة «وسام المستكشف» الزجاجية داخل الترويسة
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF140D3B).copy(alpha = 0.56f),
                border = BorderStroke(
                    width = 1.15.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF20C5B7).copy(alpha = 0.75f),
                            Color(0xFFFFD166).copy(alpha = 0.85f),
                            Color(0xFF8B7CF6).copy(alpha = 0.70f)
                        )
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("english_explorer_medal_panel")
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
                        EnglishExplorerMedal3DIcon(size = 42.dp)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "وسام المستكشف",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF99F6E4),
                                maxLines = 1
                            )
                            Text(
                                text = progress.explorerRankTitle,
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp,
                                color = Color(0xFFFFFDF6),
                                maxLines = 1
                            )
                        }

                        // كبسولة نجوم الواحة + كبسولة أبطال الصف
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFFD166)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    EnglishGoldenStar3DIcon(size = 13.dp)
                                    Text(
                                        text = "${progress.totalStars} نجمة",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        color = Color(0xFF21175B),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, Color(0xFF99F6E4).copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "أبطال الصف: $unifiedTotalStars",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    color = Color(0xFFE0F2FE),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // شريط التقدّم الرفيع المضيء
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.overallProgress.coerceIn(0.06f, 1f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF20C5B7), Color(0xFFFFD166))
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * بطاقة الترحيب التفاعلية مع «بِيبو» (بدون مربّع باهت حوله، مع زر نطق فوري لتحية إنكليزية واضحة).
 */
@Composable
private fun PipoWelcomeInteractiveCard(
    studentName: String,
    palette: EnglishOasisPalette,
    isSpeaking: Boolean,
    onSpeakGreeting: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = palette.surfaceCard,
        shadowElevation = if (palette.isDark) 4.dp else 8.dp,
        border = BorderStroke(1.2.dp, palette.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("english_pipo_welcome_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // شخصية بِيبو تطفو بحرية داخل هالة ضوئية دائرية ناعمة بلا مربّع باهت
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF20C5B7).copy(alpha = if (palette.isDark) 0.30f else 0.24f),
                                Color(0xFFFFD166).copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.52f),
                            radius = size.minDimension * 0.52f
                        )
                    )
                }
                PipoParrot3D(
                    mood = if (isSpeaking) PipoMood.SPEAKING else PipoMood.IDLE,
                    isDarkMode = palette.isDark,
                    size = 92.dp
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "أهلاً يا $studentName! أنا بِيبو رفيقك الذكي",
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = palette.inkPrimary
                )

                // عبارة التحية الإنكليزية مضبوطة صراحةً باتجاه LTR وخط عريض واضح
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (palette.isDark) {
                        palette.indigoRoyal.copy(alpha = 0.42f)
                    } else {
                        Color(0xFFF0ECFF)
                    },
                    border = BorderStroke(
                        0.9.dp,
                        palette.indigoBright.copy(alpha = if (palette.isDark) 0.45f else 0.22f)
                    )
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "Hello! I am Pipo. Let's learn English!",
                            fontFamily = EnglishDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF2E1E7E),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                // زر نطق التحية الإنكليزية فوراً
                Surface(
                    onClick = onSpeakGreeting,
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF20C5B7),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("english_pipo_speak_greeting_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EnglishSpeakerPlay3DIcon(
                            size = 18.dp,
                            tint = Color(0xFF0E2A36)
                        )
                        Text(
                            text = if (isSpeaking) "بِيبو يتحدّث الآن..." else "استمع لتحية بِيبو",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color(0xFF0E2A36),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * المحطة 1 — بطاقة الصدارة الكبرى (عرض كامل): مختبر الحروف والأصوات 3D.
 */
@Composable
private fun LettersLabHeroStationCard(
    masteredLetters: Int,
    totalLetters: Int,
    progressFraction: Float,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "letters_lab_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color(0xFF3F2A9E).copy(alpha = 0.35f),
                spotColor = Color(0xFF21175B).copy(alpha = 0.40f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF21175B),
                        Color(0xFF3F2A9E),
                        Color(0xFF5A40CC)
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFD166).copy(alpha = 0.85f),
                        Color(0xFF20C5B7).copy(alpha = 0.72f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("english_station_letters_lab")
    ) {
        // زخرفة مكعبات وإضاءة فيروزية-ذهبية في خلفية البطاقة الكبرى
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF20C5B7).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.30f),
                    radius = w * 0.38f
                ),
                radius = w * 0.38f,
                center = Offset(w * 0.14f, h * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD166).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.80f),
                    radius = w * 0.32f
                ),
                radius = w * 0.32f,
                center = Offset(w * 0.88f, h * 0.80f)
            )
            drawWireframeIsometricCube(
                center = Offset(w * 0.88f, h * 0.22f),
                radius = 18.dp.toPx(),
                color = Color.White.copy(alpha = 0.09f),
                strokeWidth = 1.1.dp.toPx()
            )
            drawEnglishFivePointStar(
                center = Offset(w * 0.22f, h * 0.18f),
                radius = 6.dp.toPx(),
                color = Color(0xFFFFD166).copy(alpha = 0.45f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFD166).copy(alpha = 0.22f),
                        border = BorderStroke(0.9.dp, Color(0xFFFFD166).copy(alpha = 0.72f))
                    ) {
                        Text(
                            text = "المحطة الأولى • 26 حرفاً بالصوت",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = Color(0xFFFFEE99),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = "مختبر الحروف والأصوات",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        lineHeight = 25.sp,
                        color = Color(0xFFFFFDF6)
                    )

                    Text(
                        text = "تعلّم الحروف الـ 26 بالصوت والكتابة التفاعلية",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = Color(0xFFD8D0FF)
                    )
                }

                // مشهد مكعبات A B C ثلاثية الأبعاد بدون أي صندوق باهت
                EnglishAbcCubesCluster3DIcon(size = 86.dp)
            }

            // شريط التقدّم + العداد + زر الدخول
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0.05f, 1f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF20C5B7), Color(0xFFFFD166))
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${EnglishOasisProgressStore.toArabicIndicDigits(masteredLetters)} من ${EnglishOasisProgressStore.toArabicIndicDigits(totalLetters)} حرفاً",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        color = Color(0xFF99F6E4)
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFD166),
                        shadowElevation = 3.dp
                    ) {
                        Text(
                            text = "ابدأ المختبر",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = Color(0xFF21175B),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * المحطة 2 — بطاقة الألعاب البارزة (عرض كامل): ساحة الألعاب التفاعلية.
 */
@Composable
private fun GamesArcadeFeaturedCard(
    completedGamesCount: Int,
    gamesStars: Int,
    masteryBadge: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "games_arcade_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color(0xFFFF6B6B).copy(alpha = 0.28f),
                spotColor = Color(0xFF5B21B6).copy(alpha = 0.34f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF4C1D95),
                        Color(0xFF7E22CE),
                        Color(0xFFE1495E)
                    )
                )
            )
            .border(
                width = 1.3.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFD166).copy(alpha = 0.85f),
                        Color(0xFFFF9999).copy(alpha = 0.72f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("english_station_games_arena")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD166).copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.50f),
                    radius = w * 0.32f
                ),
                radius = w * 0.32f,
                center = Offset(w * 0.16f, h * 0.50f)
            )
            drawEnglishFivePointStar(
                center = Offset(w * 0.78f, h * 0.20f),
                radius = 6.dp.toPx(),
                color = Color(0xFFFFD166).copy(alpha = 0.42f)
            )
            drawEnglishFivePointStar(
                center = Offset(w * 0.28f, h * 0.82f),
                radius = 5.dp.toPx(),
                color = Color(0xFF99F6E4).copy(alpha = 0.38f)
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFD166),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = if (completedGamesCount > 0) {
                                "أتممت ${EnglishOasisProgressStore.toArabicIndicDigits(completedGamesCount)} من ٣"
                            } else {
                                "٣ ألعاب تفاعلية"
                            },
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = Color(0xFF3B0764),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = if (gamesStars > 0) {
                                "${EnglishOasisProgressStore.toArabicIndicDigits(gamesStars)} نجوم"
                            } else {
                                masteryBadge
                            },
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = Color(0xFFFFFBEB),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "ساحة الألعاب التفاعلية",
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.5.sp,
                    color = Color(0xFFFFFDF6)
                )

                Text(
                    text = "بالونات الحروف، قطار الكلمات، وصناديق الكنز",
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Color(0xFFFFE4E6)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.52f))
                ) {
                    Text(
                        text = "ادخل ساحة الألعاب",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            EnglishGamesArcade3DIcon(size = 84.dp)
        }
    }
}

/**
 * بطاقة ثنائية متوازنة بارتفاع متساوٍ (للمحطتين: عوالم الكلمات & تحدّث مع بِيبو) بعناوين كاملة 100% دون قصّ.
 */
@Composable
private fun EnglishTwinStationCard(
    title: String,
    subtitle: String,
    counterLabel: String,
    progressFraction: Float,
    gradientColors: List<Color>,
    borderHighlight: Color,
    testTagValue: String,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "twin_station_scale_$testTagValue"
    )

    Box(
        modifier = modifier
            .height(218.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = gradientColors.first().copy(alpha = 0.30f),
                spotColor = gradientColors.first().copy(alpha = 0.36f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(gradientColors))
            .border(
                width = 1.25.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(borderHighlight.copy(alpha = 0.80f), Color.White.copy(alpha = 0.24f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTagValue)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.26f),
                    radius = size.width * 0.54f
                ),
                radius = size.width * 0.54f,
                center = Offset(size.width * 0.50f, size.height * 0.26f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            iconContent()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = Color(0xFFFFFDF6),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                Text(
                    text = subtitle,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = Color.White.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0.08f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFD166))
                    )
                }
                Text(
                    text = counterLabel,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = Color(0xFFFFFBEB)
                )
            }
        }
    }
}
