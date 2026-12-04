package com.example.ui.components

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.englishoasis.EnglishOasisProgressStore
import com.example.englishoasis.LetterCube3D
import com.example.englishoasis.PipoMood
import com.example.englishoasis.PipoParrot3D
import com.example.mathoasis.DualOasisEdgeToEdgeBanner
import com.example.mathoasis.MathOasisAudioAndProgressEngine
import com.example.model.SchoolOasesConfig
import com.example.quranoasis.MajesticMushafVector
import com.example.quranoasis.QuranOasisProgressStore
import com.example.reading.ReadingAudioAndProgressEngine
import com.example.reading.ReadingAvatarCanvas
import com.example.ui.theme.ArabicFontLoader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * كتلة الواحات البانورامية الموحّدة بعرض الشاشة الكامل (Edge-to-Edge) بتموّجات انسيابية ديناميكية:
 * تتكيّف تلقائياً مع الواحات المفعّلة في المدرسة (القرآن، القراءة/الرياضيات، الإنكليزية) وشريط «ساحة أبطال الصف».
 */
@Composable
fun TripleOasisPanoramicEdgeToEdgeBanner(
    schoolCode: String,
    studentId: String,
    isDarkMode: Boolean,
    onOpenQuranOasis: () -> Unit,
    onOpenReadingOasis: () -> Unit,
    onOpenMathOasis: () -> Unit,
    onOpenEnglishOasis: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    oasesConfig: SchoolOasesConfig = SchoolOasesConfig(),
    modifier: Modifier = Modifier
) {
    if (!oasesConfig.anyEnabled) return

    val context = LocalContext.current
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    val quranRevision by QuranOasisProgressStore.progressRevision.collectAsState()
    val mathRevision by MathOasisAudioAndProgressEngine.progressRevision.collectAsState()
    val englishRevision by EnglishOasisProgressStore.progressRevision.collectAsState()
    var prefsChangeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(context) {
        val readingPrefs = context.applicationContext.getSharedPreferences(
            "reading_oasis_progress_prefs",
            Context.MODE_PRIVATE
        )
        val mathPrefs = context.applicationContext.getSharedPreferences(
            "math_oasis_progress_prefs",
            Context.MODE_PRIVATE
        )
        val quranPrefs = context.applicationContext.getSharedPreferences(
            "quran_oasis_progress_prefs",
            Context.MODE_PRIVATE
        )
        val englishPrefs = context.applicationContext.getSharedPreferences(
            EnglishOasisProgressStore.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            prefsChangeTick += 1
        }
        readingPrefs.registerOnSharedPreferenceChangeListener(listener)
        mathPrefs.registerOnSharedPreferenceChangeListener(listener)
        quranPrefs.registerOnSharedPreferenceChangeListener(listener)
        englishPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            readingPrefs.unregisterOnSharedPreferenceChangeListener(listener)
            mathPrefs.unregisterOnSharedPreferenceChangeListener(listener)
            quranPrefs.unregisterOnSharedPreferenceChangeListener(listener)
            englishPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    LaunchedEffect(effectiveSchool, effectiveStudent) {
        QuranOasisProgressStore.refreshFromCloudIfAvailable(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
        MathOasisAudioAndProgressEngine.refreshFromCloudIfAvailable(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
        EnglishOasisProgressStore.refreshFromCloudIfAvailable(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
        prefsChangeTick += 1
    }

    val quranStars = remember(effectiveSchool, effectiveStudent, quranRevision, prefsChangeTick) {
        QuranOasisProgressStore.loadCachedTotalStars(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
    }

    val englishStars = remember(effectiveSchool, effectiveStudent, englishRevision, prefsChangeTick) {
        EnglishOasisProgressStore.loadCachedTotalStars(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
    }

    val unifiedSummary = remember(effectiveSchool, effectiveStudent, quranRevision, mathRevision, englishRevision, prefsChangeTick) {
        EnglishOasisProgressStore.getUnifiedFourOasesStars(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
    }

    val selectedAvatarId = remember(effectiveSchool, effectiveStudent, prefsChangeTick) {
        ReadingAudioAndProgressEngine.loadCachedProgress(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        ).avatarId
    }

    val filteredTotalStars = remember(unifiedSummary, oasesConfig) {
        oasesConfig.filteredTotalStars(
            readingStars = unifiedSummary.readingStars,
            mathStars = unifiedSummary.mathStars,
            quranStars = unifiedSummary.quranStars,
            englishStars = unifiedSummary.englishStars
        )
    }

    var championsStarTapTick by remember { mutableIntStateOf(0) }

    val quranInteraction = remember { MutableInteractionSource() }
    val isQuranPressed by quranInteraction.collectIsPressedAsState()
    val quranContentScale by animateFloatAsState(
        targetValue = if (isQuranPressed) 0.978f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "panoramic_quran_scale"
    )

    val englishInteraction = remember { MutableInteractionSource() }
    val isEnglishPressed by englishInteraction.collectIsPressedAsState()
    val englishContentScale by animateFloatAsState(
        targetValue = if (isEnglishPressed) 0.978f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "panoramic_english_scale"
    )

    val championsInteraction = remember { MutableInteractionSource() }
    val isChampionsPressed by championsInteraction.collectIsPressedAsState()
    val championsContentScale by animateFloatAsState(
        targetValue = if (isChampionsPressed) 0.978f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "panoramic_champions_scale"
    )

    val tajawal = ArabicFontLoader.cachedFontFamily

    val showQuran = oasesConfig.quranOasisEnabled
    val showReading = oasesConfig.readingOasisEnabled
    val showMath = oasesConfig.mathOasisEnabled
    val showDual = showReading || showMath
    val showEnglish = oasesConfig.englishOasisEnabled

    // حساب الإزاحات العمودية ديناميكياً حسب الواحات المفعّلة في المدرسة بدون أي فراغات أو تداخل
    val quranWaveCanvasHeight = 132.dp
    val quranTouchHeight = 116.dp
    val dualBannerHeight = 164.dp
    val englishContentHeight = 108.dp
    val englishCanvasHeight = englishContentHeight + 16.dp
    val championsContentHeight = 98.dp
    val championsCanvasHeight = championsContentHeight + 12.dp

    var cursorY = 0.dp
    if (showQuran) {
        cursorY += quranTouchHeight
    }
    val bottomBannerTopOffset = cursorY
    if (showDual) {
        cursorY += dualBannerHeight
    }
    val hasLayerAboveEnglish = showQuran || showDual
    val englishWaveTopOffset = if (hasLayerAboveEnglish) (cursorY - 12.dp).coerceAtLeast(0.dp) else 0.dp
    val englishTouchTopOffset = cursorY
    if (showEnglish) {
        cursorY += englishContentHeight
    }
    val championsWaveTopOffset = (cursorY - 12.dp).coerceAtLeast(0.dp)
    val championsTouchTopOffset = cursorY

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(
            value = MaterialTheme.typography.bodyMedium.copy(fontFamily = tajawal)
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("triple_oasis_panoramic_banner")
            ) {
                // 1) الطبقة الوسطى المتّصلة: واحة القراءة الذكية و/أو واحة الرياضيات الذكية (تتمدّد تلقائياً عند إيقاف إحداهما)
                if (showDual) {
                    DualOasisEdgeToEdgeBanner(
                        schoolCode = effectiveSchool,
                        studentId = effectiveStudent,
                        onOpenReadingOasis = onOpenReadingOasis,
                        onOpenMathOasis = onOpenMathOasis,
                        showReading = showReading,
                        showMath = showMath,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = bottomBannerTopOffset)
                    )
                }

                // 2) الطبقة العلوية «واحة القرآن الكريم والآداب» + التموّج الأفقي السفلي
                if (showQuran) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(quranWaveCanvasHeight)
                ) {
                    val w = size.width
                    val h = size.height
                    val waveBaseY = h - 11.dp.toPx()
                    val waveAmp = 6.5.dp.toPx()

                    fun buildWaveLinePath(verticalShift: Float = 0f): Path = Path().apply {
                        val base = waveBaseY + verticalShift
                        moveTo(0f, base + waveAmp * 0.25f)
                        cubicTo(
                            w * 0.18f, base - waveAmp * 1.15f,
                            w * 0.34f, base + waveAmp * 1.10f,
                            w * 0.50f, base
                        )
                        cubicTo(
                            w * 0.66f, base - waveAmp * 1.10f,
                            w * 0.82f, base + waveAmp * 1.15f,
                            w, base - waveAmp * 0.20f
                        )
                    }

                    val quranFillPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, waveBaseY - waveAmp * 0.20f)
                        cubicTo(
                            w * 0.82f, waveBaseY + waveAmp * 1.15f,
                            w * 0.66f, waveBaseY - waveAmp * 1.10f,
                            w * 0.50f, waveBaseY
                        )
                        cubicTo(
                            w * 0.34f, waveBaseY + waveAmp * 1.10f,
                            w * 0.18f, waveBaseY - waveAmp * 1.15f,
                            0f, waveBaseY + waveAmp * 0.25f
                        )
                        close()
                    }

                    val shadowWavePath = buildWaveLinePath(verticalShift = 2.8.dp.toPx())
                    drawPath(
                        path = shadowWavePath,
                        color = Color(0xFF022C22).copy(alpha = if (isDarkMode) 0.34f else 0.22f),
                        style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    drawPath(
                        path = quranFillPath,
                        brush = Brush.linearGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color(0xFF032C22),
                                    Color(0xFF064636),
                                    Color(0xFF0A5E4B),
                                    Color(0xFF0D6E5C)
                                )
                            } else {
                                listOf(
                                    Color(0xFF044635),
                                    Color(0xFF065F46),
                                    Color(0xFF0B6F5B),
                                    Color(0xFF0F766E)
                                )
                            },
                            start = Offset(w, 0f),
                            end = Offset(0f, h)
                        )
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFDE68A).copy(alpha = if (isDarkMode) 0.15f else 0.19f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.30f),
                            radius = w * 0.30f
                        ),
                        radius = w * 0.30f,
                        center = Offset(w * 0.88f, h * 0.30f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2DD4BF).copy(alpha = if (isDarkMode) 0.14f else 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.14f, h * 0.25f),
                            radius = w * 0.28f
                        ),
                        radius = w * 0.28f,
                        center = Offset(w * 0.14f, h * 0.25f)
                    )

                    val starTint = Color(0xFFFDE68A).copy(alpha = 0.065f)
                    val starStroke = 1.05.dp.toPx()
                    val starPositions = listOf(0.11f, 0.32f, 0.54f, 0.74f, 0.92f)
                    starPositions.forEachIndexed { idx, xFrac ->
                        drawPanoramicIslamicStar(
                            center = Offset(w * xFrac, h * (if (idx % 2 == 0) 0.34f else 0.62f)),
                            radius = (if (idx % 2 == 0) 28.dp else 22.dp).toPx(),
                            color = starTint,
                            strokeWidth = starStroke
                        )
                    }

                    val waveBorderPath = buildWaveLinePath(verticalShift = 0f)
                    drawPath(
                        path = waveBorderPath,
                        color = Color(0xFFFEF08A).copy(alpha = 0.22f),
                        style = Stroke(width = 4.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = waveBorderPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFF5B731).copy(alpha = 0.62f),
                                Color(0xFFFFFDF6).copy(alpha = 0.82f),
                                Color(0xFFFDE68A).copy(alpha = 0.90f),
                                Color(0xFFFFFDF6).copy(alpha = 0.82f),
                                Color(0xFFF5B731).copy(alpha = 0.62f)
                            )
                        ),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.26f),
                        start = Offset(0f, 0.5f),
                        end = Offset(w, 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 3) طبقة التفاعل والمحتوى للطبقة العلوية «واحة القرآن الكريم والآداب» (0..116dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(quranTouchHeight)
                        .clickable(
                            interactionSource = quranInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenQuranOasis
                        )
                        .semantics {
                            contentDescription = "واحة القرآن الكريم والآداب، المصحف المعلّم والأدعية والأخلاق"
                        }
                        .testTag("student_home_quran_oasis_entry_card"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = quranContentScale
                                scaleY = quranContentScale
                            }
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFDE68A).copy(alpha = 0.22f),
                                            Color.White.copy(alpha = 0.10f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFFFDE68A).copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(22.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            MajesticMushafVector(
                                size = 74.dp,
                                isDarkMode = true,
                                showAura = true,
                                ribbonColor = Color(0xFF881337)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFF5B731).copy(alpha = 0.22f),
                                    border = BorderStroke(0.9.dp, Color(0xFFFDE68A).copy(alpha = 0.68f))
                                ) {
                                    Text(
                                        text = "واحة النور والآداب",
                                        fontFamily = tajawal,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFEF08A),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFACC15),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        AnimatedGoldenStar(
                                            size = 16.dp,
                                            starCount = quranStars,
                                            phaseOffsetFraction = 0.0f,
                                            showAura = false,
                                            showTwinkleGlints = true
                                        )
                                        Text(
                                            text = "$quranStars نجمة",
                                            fontFamily = tajawal,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                            color = Color(0xFF1E293B),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "واحة القرآن الكريم والآداب",
                                fontFamily = tajawal,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFFDF6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "المصحف المعلّم • الأدعية • الأخلاق",
                                fontFamily = tajawal,
                                fontSize = 11.8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCCFBF1),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        PanoramicGoldenChevronBadge()
                    }
                }
                } // end if (showQuran)

                // 3B) الطبقة الثالثة «واحة تعلّم الإنكليزية» + التموّج الأفقي العلوي الفاصل
                if (showEnglish) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = englishWaveTopOffset)
                        .height(englishCanvasHeight)
                ) {
                    val w = size.width
                    val h = size.height
                    val waveBaseY = 9.5.dp.toPx()
                    val waveAmp = 5.6.dp.toPx()

                    fun buildEnglishTopWave(verticalShift: Float = 0f): Path = Path().apply {
                        val base = waveBaseY + verticalShift
                        moveTo(0f, base + waveAmp * 0.25f)
                        cubicTo(
                            w * 0.20f, base - waveAmp * 1.12f,
                            w * 0.38f, base + waveAmp * 1.05f,
                            w * 0.54f, base
                        )
                        cubicTo(
                            w * 0.70f, base - waveAmp * 1.05f,
                            w * 0.85f, base + waveAmp * 1.12f,
                            w, base - waveAmp * 0.22f
                        )
                    }

                    val englishFillPath = if (hasLayerAboveEnglish) {
                        Path().apply {
                            moveTo(0f, waveBaseY + waveAmp * 0.25f)
                            cubicTo(
                                w * 0.20f, waveBaseY - waveAmp * 1.12f,
                                w * 0.38f, waveBaseY + waveAmp * 1.05f,
                                w * 0.54f, waveBaseY
                            )
                            cubicTo(
                                w * 0.70f, waveBaseY - waveAmp * 1.05f,
                                w * 0.85f, waveBaseY + waveAmp * 1.12f,
                                w, waveBaseY - waveAmp * 0.22f
                            )
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                    } else {
                        Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                    }

                    // ظل ناعم أعلى حافة التموّج فقط عند وجود طبقة فوقها
                    if (hasLayerAboveEnglish) {
                        val upperShadowPath = buildEnglishTopWave(verticalShift = -2.2.dp.toPx())
                        drawPath(
                            path = upperShadowPath,
                            color = Color(0xFF150E3B).copy(alpha = if (isDarkMode) 0.42f else 0.20f),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // خلفية متدرّجة نيلية-بنفسجية ملكية مميّزة لهوية «واحة الإنكليزية الذكية»
                    drawPath(
                        path = englishFillPath,
                        brush = Brush.linearGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color(0xFF1A114B),
                                    Color(0xFF2E1E7E),
                                    Color(0xFF422DA8),
                                    Color(0xFF281B6B)
                                )
                            } else {
                                listOf(
                                    Color(0xFF21175B),
                                    Color(0xFF3F2A9E),
                                    Color(0xFF5A40CC),
                                    Color(0xFF3B2896)
                                )
                            },
                            start = Offset(w, 0f),
                            end = Offset(0f, h)
                        )
                    )

                    // هالة فيروزية نعناعية دافئة خلف بِيبو على اليمين
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF20C5B7).copy(alpha = if (isDarkMode) 0.24f else 0.28f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.86f, h * 0.52f),
                            radius = w * 0.28f
                        ),
                        radius = w * 0.28f,
                        center = Offset(w * 0.86f, h * 0.52f)
                    )

                    // هالة ذهبية-مرجانية ناعمة في الجهة اليسرى
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD166).copy(alpha = if (isDarkMode) 0.16f else 0.22f),
                                Color(0xFFFF6B6B).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.14f, h * 0.44f),
                            radius = w * 0.26f
                        ),
                        radius = w * 0.26f,
                        center = Offset(w * 0.14f, h * 0.44f)
                    )

                    // زخرفة مكعبات فضائية شفافة ونجوم دقيقة لفضاء اللغة الإنكليزية
                    val wireTint = Color(0xFFA5F3FC).copy(alpha = 0.085f)
                    val wireStroke = 1.dp.toPx()
                    listOf(
                        Triple(0.24f, 0.34f, 16.dp.toPx()),
                        Triple(0.47f, 0.72f, 14.dp.toPx()),
                        Triple(0.68f, 0.36f, 17.dp.toPx())
                    ).forEach { (xf, yf, sz) ->
                        val cx = w * xf
                        val cy = h * yf
                        drawRoundRect(
                            color = wireTint,
                            topLeft = Offset(cx - sz * 0.5f, cy - sz * 0.5f),
                            size = Size(sz, sz),
                            cornerRadius = CornerRadius(sz * 0.24f),
                            style = Stroke(width = wireStroke)
                        )
                    }
                    drawPanoramicFivePointStar(Offset(w * 0.34f, h * 0.28f), 7.dp.toPx(), Color(0xFFFFD166).copy(alpha = 0.14f))
                    drawPanoramicFivePointStar(Offset(w * 0.60f, h * 0.72f), 6.5.dp.toPx(), Color(0xFF5CEEE1).copy(alpha = 0.14f))

                    // خط التموّج الفيروزي-الذهبي المضيء فقط عند وجود طبقة فوق واحة الإنكليزية
                    if (hasLayerAboveEnglish) {
                        val waveBorderPath = buildEnglishTopWave(verticalShift = 0f)
                        drawPath(
                            path = waveBorderPath,
                            color = Color(0xFF20C5B7).copy(alpha = 0.26f),
                            style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = waveBorderPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF20C5B7).copy(alpha = 0.80f),
                                    Color(0xFFFFD166).copy(alpha = 0.92f),
                                    Color(0xFFFFFDF6).copy(alpha = 0.88f),
                                    Color(0xFF20C5B7).copy(alpha = 0.88f),
                                    Color(0xFFFFD166).copy(alpha = 0.80f)
                                )
                            ),
                            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // 3C) طبقة التفاعل والمحتوى المستقلة لـ «واحة الإنكليزية الذكية» (280..388dp — صفر تداخل)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = englishTouchTopOffset)
                        .height(englishContentHeight)
                        .clickable(
                            interactionSource = englishInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenEnglishOasis
                        )
                        .semantics {
                            contentDescription = "واحة تعلّم الإنكليزية، مختبر الحروف والألعاب والكلمات والتحدّث مع بِيبو، نجومك $englishStars نجمة"
                        }
                        .testTag("student_home_english_oasis_entry_card"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = englishContentScale
                                scaleY = englishContentScale
                            }
                            .padding(start = 15.dp, end = 15.dp, top = 6.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        // يميناً (Start في RTL): شخصية بِيبو الببغاء المستكشف 3D محاطة بمكعبات A B C صغيرة بارزة
                        Box(
                            modifier = Modifier.size(width = 82.dp, height = 82.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFF20C5B7).copy(alpha = 0.26f),
                                                Color(0xFFFFD166).copy(alpha = 0.10f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = Color(0xFF5CEEE1).copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(22.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                PipoParrot3D(
                                    mood = PipoMood.IDLE,
                                    isDarkMode = true,
                                    size = 68.dp
                                )
                            }

                            LetterCube3D(
                                letter = "A",
                                color = Color(0xFFFF6B6B),
                                size = 21.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                            )
                            LetterCube3D(
                                letter = "B",
                                color = Color(0xFF20C5B7),
                                size = 20.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset(x = (-2).dp, y = 2.dp)
                            )
                            LetterCube3D(
                                letter = "C",
                                color = Color(0xFFFFD166),
                                textColor = Color(0xFF422006),
                                size = 18.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(x = (-2).dp, y = 1.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF20C5B7).copy(alpha = 0.24f),
                                    border = BorderStroke(0.9.dp, Color(0xFF5CEEE1).copy(alpha = 0.72f))
                                ) {
                                    Text(
                                        text = "مكعبات الحروف",
                                        fontFamily = tajawal,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFA5F3FC),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFFD166),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        AnimatedGoldenStar(
                                            size = 16.dp,
                                            starCount = englishStars,
                                            phaseOffsetFraction = 0.72f,
                                            showAura = false,
                                            showTwinkleGlints = true
                                        )
                                        Text(
                                            text = "$englishStars نجمة",
                                            fontFamily = tajawal,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                            color = Color(0xFF1E1B4B),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "واحة تعلّم الإنكليزية",
                                fontFamily = tajawal,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFFFFF),
                                maxLines = 1,
                                softWrap = false
                            )

                            Text(
                                text = "الحروف • الكلمات • الألعاب التفاعلية",
                                fontFamily = tajawal,
                                fontSize = 11.6.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD9D4FF),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        PanoramicGoldenChevronBadge()
                    }
                }
                } // end if (showEnglish)

                // 4) الطبقة السفلية «ساحة أبطال الصف» + التموّج الأفقي العلوي الفاصل
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = championsWaveTopOffset)
                        .height(championsCanvasHeight)
                ) {
                    val w = size.width
                    val h = size.height
                    val waveBaseY = 9.5.dp.toPx()
                    val waveAmp = 5.5.dp.toPx()

                    fun buildTopWaveLine(verticalShift: Float = 0f): Path = Path().apply {
                        val base = waveBaseY + verticalShift
                        moveTo(0f, base - waveAmp * 0.25f)
                        cubicTo(
                            w * 0.18f, base + waveAmp * 1.10f,
                            w * 0.36f, base - waveAmp * 1.05f,
                            w * 0.52f, base
                        )
                        cubicTo(
                            w * 0.68f, base + waveAmp * 1.05f,
                            w * 0.84f, base - waveAmp * 1.10f,
                            w, base + waveAmp * 0.22f
                        )
                    }

                    val championsFillPath = Path().apply {
                        moveTo(0f, waveBaseY - waveAmp * 0.25f)
                        cubicTo(
                            w * 0.18f, waveBaseY + waveAmp * 1.10f,
                            w * 0.36f, waveBaseY - waveAmp * 1.05f,
                            w * 0.52f, waveBaseY
                        )
                        cubicTo(
                            w * 0.68f, waveBaseY + waveAmp * 1.05f,
                            w * 0.84f, waveBaseY - waveAmp * 1.10f,
                            w, waveBaseY + waveAmp * 0.22f
                        )
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }

                    // ظل ناعم أعلى حافة التموّج يبرز العمق ثلاثي الأبعاد مع واحتي القراءة والرياضيات
                    val upperShadowPath = buildTopWaveLine(verticalShift = -2.2.dp.toPx())
                    drawPath(
                        path = upperShadowPath,
                        color = Color(0xFF0F172A).copy(alpha = if (isDarkMode) 0.34f else 0.18f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // خلفية متدرّجة ملكية سماوية-ذهبية راقية تليق بدوري «ساحة أبطال الصف»
                    drawPath(
                        path = championsFillPath,
                        brush = Brush.linearGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color(0xFF1E2B6B),
                                    Color(0xFF1D4ED8),
                                    Color(0xFF0E7490),
                                    Color(0xFF92400E)
                                )
                            } else {
                                listOf(
                                    Color(0xFF1E3A8A),
                                    Color(0xFF0284C7),
                                    Color(0xFF0F766E),
                                    Color(0xFFB45309)
                                )
                            },
                            start = Offset(w, 0f),
                            end = Offset(0f, h)
                        )
                    )

                    // هالة ذهبية دافئة في الجهة اليسرى (خلف الكأس والنجوم الموحّدة)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFDE68A).copy(alpha = if (isDarkMode) 0.24f else 0.30f),
                                Color(0xFFF59E0B).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.14f, h * 0.56f),
                            radius = w * 0.30f
                        ),
                        radius = w * 0.30f,
                        center = Offset(w * 0.14f, h * 0.56f)
                    )

                    // هالة سماوية-ذهبية لطيفة خلف أفاتار الطالب على اليمين
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFEF08A).copy(alpha = 0.22f),
                                Color(0xFF38BDF8).copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.87f, h * 0.56f),
                            radius = w * 0.24f
                        ),
                        radius = w * 0.24f,
                        center = Offset(w * 0.87f, h * 0.56f)
                    )

                    // زخرفة نجوم وكؤوس خفيفة شفافة في خلفية شريط أبطال الصف
                    val decorGold = Color(0xFFFEF08A).copy(alpha = 0.085f)
                    drawPanoramicFivePointStar(Offset(w * 0.28f, h * 0.36f), 11.dp.toPx(), decorGold)
                    drawPanoramicFivePointStar(Offset(w * 0.48f, h * 0.78f), 9.dp.toPx(), decorGold)
                    drawPanoramicFivePointStar(Offset(w * 0.67f, h * 0.32f), 12.dp.toPx(), decorGold)
                    drawPanoramicFivePointStar(Offset(w * 0.94f, h * 0.82f), 8.dp.toPx(), decorGold)
                    drawSubtleTrophyWatermark(
                        center = Offset(w * 0.38f, h * 0.56f),
                        trophySize = 26.dp.toPx(),
                        color = Color.White.copy(alpha = 0.06f)
                    )
                    drawSubtleTrophyWatermark(
                        center = Offset(w * 0.76f, h * 0.64f),
                        trophySize = 22.dp.toPx(),
                        color = Color(0xFFFDE68A).copy(alpha = 0.065f)
                    )

                    // هالة + خط لمعان ذهبي-لؤلؤي رفيع (1.5dp) متناسق مع التموّج العلوي لواحة القرآن
                    val waveBorderPath = buildTopWaveLine(verticalShift = 0f)
                    drawPath(
                        path = waveBorderPath,
                        color = Color(0xFFFEF08A).copy(alpha = 0.22f),
                        style = Stroke(width = 4.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = waveBorderPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFF5B731).copy(alpha = 0.70f),
                                Color(0xFFFFFDF6).copy(alpha = 0.86f),
                                Color(0xFFFDE68A).copy(alpha = 0.92f),
                                Color(0xFFFFFDF6).copy(alpha = 0.86f),
                                Color(0xFFF5B731).copy(alpha = 0.70f)
                            )
                        ),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // خط سفلي رقيق لإغلاق الكتلة البانورامية بنعومة مع محتوى الرئيسية
                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.35f),
                        start = Offset(0f, h - 0.5f),
                        end = Offset(w, h - 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 5) طبقة التفاعل والمحتوى المستقلة لشريط «ساحة أبطال الصف» (280..378dp — صفر تداخل مع الواحتين فوقه)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = championsTouchTopOffset)
                        .height(championsContentHeight)
                        .clickable(
                            interactionSource = championsInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                championsStarTapTick++
                                onOpenLeaderboard()
                            }
                        )
                        .semantics {
                            contentDescription = "ساحة أبطال الصف، مجموع النجوم $filteredTotalStars نجمة، اضغط لاستعراض الصدارة"
                        }
                        .testTag("student_home_class_champions_strip"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = championsContentScale
                                scaleY = championsContentScale
                            }
                            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // يميناً (Start في RTL): الأفاتار الفعلي المختار من «شخصيتي» داخل إطار ذهبي 3D بارز يعلوه تاج Canvas
                        Box(
                            modifier = Modifier.size(width = 64.dp, height = 74.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            // الإطار الذهبي الـ 3D البارز حول أفاتار الطالب
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = CircleShape,
                                        ambientColor = Color(0xFFF59E0B),
                                        spotColor = Color(0xFF78350F)
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFFFEF08A),
                                                Color(0xFFF59E0B),
                                                Color(0xFFB45309)
                                            )
                                        )
                                    )
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ReadingAvatarCanvas(
                                    avatarId = selectedAvatarId,
                                    size = 54.dp,
                                    animated = true
                                )
                            }

                            // تاج ذهبي صغير مرسوم بـ Canvas يعتلي الإطار الدائري للأفاتار
                            PanoramicMiniCrownCanvas(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = 1.dp)
                                    .size(width = 28.dp, height = 18.dp)
                            )
                        }

                        // في الوسط: العنوان الصافي بدون كبسولة إضافية + السطر الفرعي التشجيعي
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "ساحة أبطال الصف",
                                fontFamily = tajawal,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = Color(0xFFFFFDF6),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "مركزك الحالي في الصف • اضغط لاستعراض الصدارة",
                                fontFamily = tajawal,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.2.sp,
                                lineHeight = 15.sp,
                                color = Color(0xFFE0F2FE),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // يساراً (End في RTL): شارة مجموع النجوم مع النجمة الذهبية التفاعلية المتلألئة + سهم انتقال
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFFFFBEB),
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.3.dp, Color(0xFFF59E0B))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        AnimatedGoldenStar(
                                            size = 24.dp,
                                            starCount = filteredTotalStars,
                                            triggerKey = championsStarTapTick,
                                            phaseOffsetFraction = 0.36f,
                                            showAura = true,
                                            showTwinkleGlints = true
                                        )
                                        Text(
                                            text = "$filteredTotalStars",
                                            fontFamily = tajawal,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF78350F),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = "مجموع النجوم",
                                        fontFamily = tajawal,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.5.sp,
                                        color = Color(0xFFB45309),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            PanoramicGoldenChevronBadge(badgeSize = 30.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanoramicGoldenChevronBadge(
    badgeSize: androidx.compose.ui.unit.Dp = 34.dp
) {
    Box(
        modifier = Modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(badgeSize * 0.47f)) {
            val cw = size.width
            val ch = size.height
            val chevron = Path().apply {
                moveTo(cw * 0.64f, ch * 0.22f)
                lineTo(cw * 0.30f, ch * 0.50f)
                lineTo(cw * 0.64f, ch * 0.78f)
            }
            drawPath(
                path = chevron,
                color = Color(0xFF451A03),
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

/**
 * تاج ذهبي ثلاثي الأبعاد مصغّر يعتلي الإطار الدائري لأفاتار الطالب في شريط أبطال الصف.
 */
@Composable
private fun PanoramicMiniCrownCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val crownPath = Path().apply {
            moveTo(w * 0.14f, h * 0.86f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.32f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.68f, h * 0.56f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.86f)
            close()
        }

        drawPath(
            path = crownPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFACC15), Color(0xFFD97706))
            )
        )
        drawPath(
            path = crownPath,
            color = Color(0xFF92400E),
            style = Stroke(width = 1.1.dp.toPx(), join = StrokeJoin.Round)
        )
        // جواهر مصغّرة فوق قمم التاج
        drawCircle(Color(0xFFFFFBEB), radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.13f))
        drawCircle(Color(0xFF38BDF8), radius = w * 0.048f, center = Offset(w * 0.09f, h * 0.28f))
        drawCircle(Color(0xFF38BDF8), radius = w * 0.048f, center = Offset(w * 0.91f, h * 0.28f))
        // جوهرة زمردية وسط القاعدة
        drawCircle(Color(0xFF10B981), radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.66f))
    }
}

/**
 * كأس بطولات ذهبي ثلاثي الأبعاد مصغّر مرسوم بـ Canvas.
 */
@Composable
private fun PanoramicMini3DTrophyCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // مقابض الكأس الجانبية
        drawArc(
            color = Color(0xFFD97706),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.07f, h * 0.18f),
            size = Size(w * 0.28f, h * 0.34f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFFD97706),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.65f, h * 0.18f),
            size = Size(w * 0.28f, h * 0.34f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // جسم الكأس الذهبي اللامع
        val cupPath = Path().apply {
            moveTo(w * 0.22f, h * 0.12f)
            lineTo(w * 0.78f, h * 0.12f)
            cubicTo(w * 0.78f, h * 0.52f, w * 0.64f, h * 0.66f, w * 0.50f, h * 0.66f)
            cubicTo(w * 0.36f, h * 0.66f, w * 0.22f, h * 0.52f, w * 0.22f, h * 0.12f)
            close()
        }
        drawPath(
            path = cupPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFD97706), Color(0xFFFEF08A), Color(0xFFF59E0B))
            )
        )
        // عنق وقاعدة الكأس
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(w * 0.43f, h * 0.64f),
            size = Size(w * 0.14f, h * 0.17f),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF92400E), Color(0xFFF59E0B), Color(0xFF92400E))),
            topLeft = Offset(w * 0.27f, h * 0.79f),
            size = Size(w * 0.46f, h * 0.14f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        // لمعة بيضاء داخل الكأس
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = w * 0.08f,
            center = Offset(w * 0.41f, h * 0.28f)
        )
    }
}

private fun DrawScope.drawPanoramicFivePointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path()
    val inner = radius * 0.46f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else inner
        val angle = (-90.0 + i * 36.0) * (PI / 180.0)
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawSubtleTrophyWatermark(
    center: Offset,
    trophySize: Float,
    color: Color
) {
    val half = trophySize * 0.5f
    val left = center.x - half
    val top = center.y - half
    val cup = Path().apply {
        moveTo(left + trophySize * 0.22f, top + trophySize * 0.14f)
        lineTo(left + trophySize * 0.78f, top + trophySize * 0.14f)
        cubicTo(
            left + trophySize * 0.78f, top + trophySize * 0.54f,
            left + trophySize * 0.62f, top + trophySize * 0.68f,
            center.x, top + trophySize * 0.68f
        )
        cubicTo(
            left + trophySize * 0.38f, top + trophySize * 0.68f,
            left + trophySize * 0.22f, top + trophySize * 0.54f,
            left + trophySize * 0.22f, top + trophySize * 0.14f
        )
        close()
    }
    drawPath(cup, color = color)
    drawRect(
        color = color,
        topLeft = Offset(center.x - trophySize * 0.08f, top + trophySize * 0.67f),
        size = Size(trophySize * 0.16f, trophySize * 0.16f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(left + trophySize * 0.28f, top + trophySize * 0.82f),
        size = Size(trophySize * 0.44f, trophySize * 0.11f),
        cornerRadius = CornerRadius(trophySize * 0.04f)
    )
}

private fun DrawScope.drawPanoramicIslamicStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val sq1 = Path().apply {
        for (i in 0 until 4) {
            val a = (i * 90.0 + 45.0) * (PI / 180.0)
            val vx = center.x + cos(a).toFloat() * radius
            val vy = center.y + sin(a).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    val sq2 = Path().apply {
        for (i in 0 until 4) {
            val a = (i * 90.0) * (PI / 180.0)
            val vx = center.x + cos(a).toFloat() * radius
            val vy = center.y + sin(a).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    drawPath(sq1, color = color, style = Stroke(width = strokeWidth))
    drawPath(sq2, color = color, style = Stroke(width = strokeWidth))
    drawCircle(
        color = color,
        radius = radius * 0.24f,
        center = center,
        style = Stroke(width = strokeWidth * 0.85f)
    )
}
