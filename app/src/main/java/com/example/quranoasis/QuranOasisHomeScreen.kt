package com.example.quranoasis

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArabicFontLoader
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * شاشة مدخل «واحة القرآن الكريم والآداب اليومية» الرئيسية:
 * - ترويسة بقوس عربي أنيق (Arch Header) بتدرج زمردي-ذهبي تضم زر رجوع 3D، زر إعدادات الصوت 3D، وشارة «تاج الحافظ».
 * - بطاقة ترحيب 3D بشخصية «هُدهُد» بجانب تحية دافئة و«حكمة اليوم».
 * - 3 بطاقات محطات 3D عريضة (26.dp، حافة سفلية 4.dp، لمعة علوية، حركة Spring، شريط تقدّم، وأيقونة 3D بـ Canvas).
 */
@Composable
fun QuranOasisHomeScreen(
    schoolCode: String,
    studentId: String,
    studentName: String,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onOpenMushafStation: () -> Unit,
    onOpenDuasStation: () -> Unit,
    onOpenMannersStation: () -> Unit
) {
    val context = LocalContext.current
    val revision by QuranOasisProgressStore.progressRevision.collectAsState()

    val progress = remember(schoolCode, studentId, revision) {
        QuranOasisProgressStore.loadProgress(context, schoolCode, studentId)
    }
    val unifiedStars = remember(schoolCode, studentId, revision) {
        QuranOasisProgressStore.getUnifiedStudentStars(context, schoolCode, studentId)
    }

    var audioSettings by remember {
        mutableStateOf(QuranOasisProgressStore.loadAudioSettings(context))
    }
    var showAudioSettingsDialog by remember { mutableStateOf(false) }
    var hudhudMood by remember { mutableStateOf(HudhudMood.IDLE) }

    LaunchedEffect(schoolCode, studentId) {
        QuranOasisProgressStore.refreshFromCloudIfAvailable(context, schoolCode, studentId)
    }

    LaunchedEffect(hudhudMood) {
        if (hudhudMood == HudhudMood.HAPPY) {
            delay(2100L)
            hudhudMood = HudhudMood.IDLE
        }
    }

    val dailyWisdoms = remember {
        listOf(
            "«خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ»",
            "«تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ»",
            "«وَقُولُوا لِلنَّاسِ حُسْنًا»",
            "«الْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ»",
            "«وَقُل رَّبِّ زِدْنِي عِلْمًا»",
            "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ»",
            "«إِنَّ اللَّهَ جَمِيلٌ يُحِبُّ الْجَمَالَ»"
        )
    }
    val todayWisdom = remember {
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        dailyWisdoms[dayIndex % dailyWisdoms.size]
    }

    val tajawal = ArabicFontLoader.cachedFontFamily
    val displayFirstName = remember(studentName) {
        studentName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "بطل القرآن" }
    }

    QuranOasisThemeWrapper(isDarkMode = isDarkMode) { palette ->
        QuranGeometricBackground(isDarkMode = isDarkMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. ترويسة بقوس عربي أنيق (Arch Header) بتدرّج زمردي-ذهبي
                QuranArabicArchHeader(
                    palette = palette,
                    progress = progress,
                    unifiedStars = unifiedStars,
                    soundEnabled = audioSettings.recitationVoiceEnabled || audioSettings.sfxEnabled,
                    onBack = onBack,
                    onOpenAudioSettings = { showAudioSettingsDialog = true }
                )

                // المحتوى الرئيسي المتجاوب
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 2. بطاقة الترحيب الـ 3D بشخصية «هُدهُد» + تحية دافئة + «حكمة اليوم»
                    QuranHudhudWelcomeCard3D(
                        palette = palette,
                        studentFirstName = displayFirstName,
                        todayWisdom = todayWisdom,
                        mood = hudhudMood,
                        onTapHudhud = { hudhudMood = HudhudMood.HAPPY }
                    )

                    // عنوان قسم المحطات الثلاث
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "محطات واحة القرآن والآداب",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tajawal,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.primaryText
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.subtleSurfacePill,
                            border = BorderStroke(1.dp, palette.cardBorder)
                        ) {
                            Text(
                                text = "3 محطات ممتعة",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tajawal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (palette.isDark) palette.softGold else palette.royalEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // 3. بطاقات المحطات الثلاث الـ 3D العريضة
                    QuranStationCard3D(
                        title = "المصحف المعلّم",
                        subtitle = "استمع وردّد السور القصيرة بصوت واضح ومحبّب",
                        countLabel = "16 سورة قصيرة",
                        progressText = "${progress.memorizedSurahsCount} / ${QuranOasisProgressStore.TOTAL_SURAHS}",
                        progressFraction = progress.surahsProgress,
                        gradientColors = if (palette.isDark) {
                            listOf(Color(0xFF074636), Color(0xFF0A5F49), Color(0xFF0F766E))
                        } else {
                            listOf(Color(0xFF065F46), Color(0xFF0A7559), Color(0xFF0F766E))
                        },
                        lipColor = Color(0xFF033528),
                        accentGold = Color(0xFFF5B731),
                        borderColors = listOf(Color(0xFFFDE68A), Color(0xFF34D399)),
                        testTagName = "quran_station_mushaf_card",
                        onClick = onOpenMushafStation,
                        iconContent = { QuranOpenMushafStand3DIcon(size = 64.dp) }
                    )

                    QuranStationCard3D(
                        title = "أدعيتي اليومية",
                        subtitle = "أدعية الصباح والمساء والطعام والمدرسة بأسلوب مصوّر",
                        countLabel = "12 دعاءً مصوّراً",
                        progressText = "${progress.masteredDuasCount} / ${QuranOasisProgressStore.TOTAL_DUAS}",
                        progressFraction = progress.duasProgress,
                        gradientColors = if (palette.isDark) {
                            listOf(Color(0xFF0B4F54), Color(0xFF0E6C70), Color(0xFF0D827A))
                        } else {
                            listOf(Color(0xFF0F766E), Color(0xFF0D9488), Color(0xFF14B8A6))
                        },
                        lipColor = Color(0xFF074347),
                        accentGold = Color(0xFFFDE047),
                        borderColors = listOf(Color(0xFFFEF08A), Color(0xFF5EEAD4)),
                        testTagName = "quran_station_duas_card",
                        onClick = onOpenDuasStation,
                        iconContent = { QuranCrescentLantern3DIcon(size = 64.dp) }
                    )

                    QuranStationCard3D(
                        title = "أخلاقي الجميلة",
                        subtitle = "مواقف يومية تربوية لتعزيز الصدق وبرّ الوالدين والتعاون",
                        countLabel = "10 مواقف تربوية",
                        progressText = "${progress.completedMannersCount} / ${QuranOasisProgressStore.TOTAL_MANNERS}",
                        progressFraction = progress.mannersProgress,
                        gradientColors = if (palette.isDark) {
                            listOf(Color(0xFF78400D), Color(0xFF9C5411), Color(0xFF0E6A58))
                        } else {
                            listOf(Color(0xFFD97706), Color(0xFFB76E15), Color(0xFF0F766E))
                        },
                        lipColor = Color(0xFF572B06),
                        accentGold = Color(0xFFFEF08A),
                        borderColors = listOf(Color(0xFFFEF08A), Color(0xFF6EE7B7)),
                        testTagName = "quran_station_manners_card",
                        onClick = onOpenMannersStation,
                        iconContent = { QuranMannersMedalHeart3DIcon(size = 64.dp) }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        if (showAudioSettingsDialog) {
            QuranAudioSettingsDialog(
                palette = palette,
                settings = audioSettings,
                onDismiss = { showAudioSettingsDialog = false },
                onSettingsChanged = { updated ->
                    audioSettings = updated
                    QuranOasisProgressStore.saveAudioSettings(context, updated)
                }
            )
        }
    }
}

/**
 * ترويسة بقوس عربي إسلامي أنيق (Arch Header) بتدرّج زمردي-ذهبي مع زر الرجوع 3D
 * وزر إعدادات الصوت 3D وشارة «تاج الحافظ».
 */
@Composable
private fun QuranArabicArchHeader(
    palette: QuranOasisPalette,
    progress: QuranOasisProgressState,
    unifiedStars: UnifiedOasisStarsSummary,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onOpenAudioSettings: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_oasis_arch_header")
    ) {
        // خلفية القوس العربي المرسومة بـ Canvas
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            val w = size.width
            val h = size.height
            val archDip = 26.dp.toPx()

            val archPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - archDip)
                cubicTo(
                    w * 0.78f, h + 4.dp.toPx(),
                    w * 0.62f, h - 2.dp.toPx(),
                    w * 0.50f, h
                )
                cubicTo(
                    w * 0.38f, h - 2.dp.toPx(),
                    w * 0.22f, h + 4.dp.toPx(),
                    0f, h - archDip
                )
                close()
            }

            drawPath(
                path = archPath,
                brush = Brush.linearGradient(
                    colors = if (palette.isDark) {
                        listOf(Color(0xFF04261E), Color(0xFF074737), Color(0xFF0B5C4A))
                    } else {
                        listOf(Color(0xFF044635), Color(0xFF065F46), Color(0xFF0F766E))
                    },
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // زخرفة نجمية هندسية شفافة داخل القوس
            drawEightPointIslamicStar(
                center = Offset(w * 0.14f, h * 0.42f),
                radius = 44.dp.toPx(),
                color = Color(0xFFFDE68A).copy(alpha = 0.08f),
                strokeWidth = 1.2.dp.toPx()
            )
            drawEightPointIslamicStar(
                center = Offset(w * 0.86f, h * 0.42f),
                radius = 44.dp.toPx(),
                color = Color(0xFFFDE68A).copy(alpha = 0.08f),
                strokeWidth = 1.2.dp.toPx()
            )

            // إطار القوس الذهبي الرفيع في الحافة السفلية
            val goldRimPath = Path().apply {
                moveTo(0f, h - archDip)
                cubicTo(
                    w * 0.22f, h + 4.dp.toPx(),
                    w * 0.38f, h - 2.dp.toPx(),
                    w * 0.50f, h
                )
                cubicTo(
                    w * 0.62f, h - 2.dp.toPx(),
                    w * 0.78f, h + 4.dp.toPx(),
                    w, h - archDip
                )
            }
            drawPath(
                path = goldRimPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFD97706).copy(alpha = 0.75f),
                        Color(0xFFFEF08A),
                        Color(0xFFF5B731),
                        Color(0xFFFEF08A),
                        Color(0xFFD97706).copy(alpha = 0.75f)
                    )
                ),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // صف الأزرار العلوي والعنوان
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuranBack3DButton(onClick = onBack)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "واحة القرآن الكريم",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tajawal,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFFFFDF6),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "والآداب اليومية",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tajawal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFFDE68A),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                QuranAudioSettings3DButton(
                    soundEnabled = soundEnabled,
                    onClick = onOpenAudioSettings
                )
            }

            // شارة «تاج الحافظ» (تعرض النجوم والتقدّم)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.13f),
                border = BorderStroke(1.1.dp, Color(0xFFFDE68A).copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("quran_hafiz_crown_badge")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranHafizCrown3DIcon(size = 28.dp)
                            Column {
                                Text(
                                    text = "تاج الحافظ",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tajawal,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color(0xFFFEF08A)
                                )
                                Text(
                                    text = progress.hafizCrownRankTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tajawal,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color(0xFFD1FAE5)
                                )
                            }
                        }

                        // كبسولة نجوم واحة القرآن + الرصيد الموحّد
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFF5B731).copy(alpha = 0.26f),
                                border = BorderStroke(0.9.dp, Color(0xFFFEF08A).copy(alpha = 0.72f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    QuranGoldenStar3DIcon(size = 16.dp)
                                    Text(
                                        text = "${progress.totalStars}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = tajawal,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = Color(0xFFFFFDF6)
                                    )
                                }
                            }
                            if (unifiedStars.totalPlatformStars > progress.totalStars) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "أبطال الصف: ${unifiedStars.totalPlatformStars}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tajawal,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFFE0F2FE),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // شريط تقدّم ناعم ومتحرك لتاج الحافظ
                    val animatedOverallProgress by animateFloatAsState(
                        targetValue = progress.overallProgress.coerceAtLeast(if (progress.totalStars > 0) 0.06f else 0.03f),
                        animationSpec = tween(durationMillis = 520),
                        label = "hafiz_crown_overall_progress"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = animatedOverallProgress)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFFDE047), Color(0xFFF5B731), Color(0xFF34D399))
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
 * بطاقة الترحيب الـ 3D التي تضم شخصية «هُدهُد» بجانب تحية دافئة و«حكمة اليوم».
 */
@Composable
private fun QuranHudhudWelcomeCard3D(
    palette: QuranOasisPalette,
    studentFirstName: String,
    todayWisdom: String,
    mood: HudhudMood,
    onTapHudhud: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val shape = RoundedCornerShape(26.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 10.dp else 12.dp,
                shape = shape,
                ambientColor = palette.royalEmerald.copy(alpha = 0.18f),
                spotColor = palette.warmGold.copy(alpha = 0.20f)
            )
            .testTag("quran_hudhud_welcome_card"),
        shape = shape,
        color = palette.cardSurfaceElevated,
        border = BorderStroke(
            width = 1.3.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    palette.softGold.copy(alpha = 0.72f),
                    palette.cardBorder,
                    palette.calmTurquoise.copy(alpha = 0.55f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // شخصية «هُدهُد» 3D التفاعلية
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.radialGradient(
                            colors = if (palette.isDark) {
                                listOf(Color(0xFF19453B), Color(0xFF0E2C25))
                            } else {
                                listOf(Color(0xFFFEF3C7), Color(0xFFECFDF5))
                            }
                        )
                    )
                    .border(
                        width = 1.1.dp,
                        color = palette.softGold.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable(onClick = onTapHudhud),
                contentAlignment = Alignment.Center
            ) {
                HudhudMascot3D(
                    mood = mood,
                    isDarkMode = palette.isDark,
                    size = 92.dp
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "أهلاً بك يا $studentFirstName!",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tajawal,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "أنا صديقك هُدهُد، هيا نرتّل الآيات ونتعلّم أجمل الأدعية والأخلاق معاً.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = tajawal,
                        fontSize = 12.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // كبسولة «حكمة اليوم»
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (palette.isDark) Color(0xFF183C33) else Color(0xFFFFFBEB),
                    border = BorderStroke(
                        0.9.dp,
                        if (palette.isDark) Color(0xFFF5B731).copy(alpha = 0.42f) else Color(0xFFFDE68A)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "حكمة اليوم",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tajawal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.warmGold
                        )
                        Text(
                            text = todayWisdom,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = tajawal,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.primaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * بطاقة محطة 3D عريضة:
 * - زوايا 26.dp، حافة سفلية 3D بارزة 4.dp، لمعة علوية، حركة ضغط Spring، شريط تقدّم، وأيقونة 3D بـ Canvas.
 */
@Composable
private fun QuranStationCard3D(
    title: String,
    subtitle: String,
    countLabel: String,
    progressText: String,
    progressFraction: Float,
    gradientColors: List<Color>,
    lipColor: Color,
    accentGold: Color,
    borderColors: List<Color>,
    testTagName: String,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "station_scale_$testTagName"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressed) 3.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "station_press_y_$testTagName"
    )

    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTagName)
    ) {
        // حافة سفلية 3D بارزة (4.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = if (pressed) 4.dp else 14.dp,
                    shape = shape,
                    ambientColor = lipColor.copy(alpha = 0.32f),
                    spotColor = lipColor.copy(alpha = 0.42f)
                )
                .clip(shape)
                .background(lipColor)
        )

        // السطح العلوي الزجاجي ثلاثي الأبعاد
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .align(Alignment.TopCenter)
                .offset(y = pressOffsetY)
                .clip(shape)
                .background(Brush.linearGradient(colors = gradientColors))
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(colors = borderColors.map { it.copy(alpha = 0.65f) }),
                    shape = shape
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
        ) {
            // لمعة علوية شفافة + زخرفة نجمة ثمانية خفيفة
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.46f
                    ),
                    cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                    size = Size(w, h * 0.46f)
                )
                drawEightPointIslamicStar(
                    center = Offset(w * 0.14f, h * 0.50f),
                    radius = h * 0.38f,
                    color = Color.White.copy(alpha = 0.08f),
                    strokeWidth = 1.1.dp.toPx()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ميدالية الأيقونة الـ 3D المرسومة بـ Canvas
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    iconContent()
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tajawal,
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFFFDF6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.20f),
                            border = BorderStroke(0.8.dp, accentGold.copy(alpha = 0.72f))
                        ) {
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tajawal,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = accentGold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFFECFDF5).copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(1.dp))

                    // شريط التقدّم السفلي المتحرك داخل البطاقة
                    val animatedStationProgress by animateFloatAsState(
                        targetValue = progressFraction.coerceAtLeast(if (progressFraction > 0f) 0.08f else 0.04f),
                        animationSpec = tween(durationMillis = 520),
                        label = "station_progress_$testTagName"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.24f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = animatedStationProgress)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(accentGold, Color(0xFFFFFFFF))
                                        )
                                    )
                            )
                        }
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tajawal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFEF9C3)
                        )
                    }
                }
            }
        }
    }
}

/**
 * نافذة إعدادات الصوت الخاصة بواحة القرآن الكريم والآداب اليومية.
 */
@Composable
private fun QuranAudioSettingsDialog(
    palette: QuranOasisPalette,
    settings: QuranOasisAudioSettings,
    onDismiss: () -> Unit,
    onSettingsChanged: (QuranOasisAudioSettings) -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        titleContentColor = palette.primaryText,
        textContentColor = palette.secondaryText,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuranHafizCrown3DIcon(size = 26.dp)
                Text(
                    text = "إعدادات صوت الواحة",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tajawal,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.primaryText
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "صوت التلاوة والنطق",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tajawal,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.primaryText
                    )
                    Switch(
                        checked = settings.recitationVoiceEnabled,
                        onCheckedChange = { onSettingsChanged(settings.copy(recitationVoiceEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.royalEmerald
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "مستوى الصوت (${(settings.voiceVolume * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tajawal,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.secondaryText
                    )
                    Slider(
                        value = settings.voiceVolume,
                        onValueChange = { onSettingsChanged(settings.copy(voiceVolume = it)) },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.warmGold,
                            activeTrackColor = palette.royalEmerald
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "المؤثرات التشجيعية",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tajawal,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.primaryText
                    )
                    Switch(
                        checked = settings.sfxEnabled,
                        onCheckedChange = { onSettingsChanged(settings.copy(sfxEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.royalEmerald
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "الاهتزاز اللمسي اللطيف",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tajawal,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.primaryText
                    )
                    Switch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { onSettingsChanged(settings.copy(hapticsEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.royalEmerald
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "تم",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tajawal,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.royalEmerald
                )
            }
        }
    )
}
