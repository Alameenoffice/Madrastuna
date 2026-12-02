package com.example.quranoasis

import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
 * شاشة مدخل «واحة القرآن الكريم والآداب اليومية» بتصميم معماري إسلامي ملكي فاخر:
 * 1. ترويسة معمارية ملكية (Majestic Islamic Arch Header) بشبكة نجوم ثمانية متشابكة وقوس أندلسي مذهّب وأزرار زجاجية دائرية مذهّبة.
 * 2. بطاقة ترحيب وحكمة اليوم بأسلوب «مخطوطة مذهّبة» على ورق مصحف كريمي دافئ بإطار ذهبي مزدوج وزوايا أندلسية.
 * 3. تسلسل هرمي مهيب: بطاقة الصدارة الملكية «المصحف المعلّم» بعرض الشاشة الكامل مع إطار محراب ذهبي،
 *    وأسفلها محطتا «أدعيتي اليومية» و«أخلاقي الجميلة» جنباً إلى جنب ببطاقتين معماريتين متوازنتين بلا قصّ نص وبلا حواف سوداء سميكة.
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

    LaunchedEffect(schoolCode, studentId) {
        QuranOasisProgressStore.refreshFromCloudIfAvailable(context, schoolCode, studentId)
    }

    val dailyWisdoms = remember {
        listOf(
            "«خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ»",
            "«تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ»",
            "«الْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ»",
            "«أَحَبُّ الْأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ»",
            "«إِنَّ اللَّهَ جَمِيلٌ يُحِبُّ الْجَمَالَ»"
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
                // 1. الترويسة المعمارية الملكية (Majestic Islamic Arch Header)
                MajesticIslamicArchHeader(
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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 2. بطاقة الترحيب وحكمة اليوم بأسلوب «مخطوطة مذهّبة» (Illuminated Scroll Card)
                    IlluminatedScrollWelcomeCard(
                        palette = palette,
                        studentFirstName = displayFirstName,
                        todayWisdom = todayWisdom
                    )

                    // فاصل عنوان قسم المحطات الثلاث بأسلوب ذهبي راقٍ
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "محطات الواحة المباركة",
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
                            border = BorderStroke(1.dp, palette.softGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "٣ محطات نورانية",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tajawal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (palette.isDark) palette.softGold else palette.royalEmerald,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // 3-أ) بطاقة الصدارة الملكية — «المصحف المعلّم» (عرض كامل وتصميم محراب مذهّب مهيب)
                    RoyalMushafHeroCard(
                        memorizedCount = progress.memorizedSurahsCount,
                        totalSurahs = QuranOasisProgressStore.TOTAL_SURAHS,
                        progressFraction = progress.surahsProgress,
                        onClick = onOpenMushafStation
                    )

                    // 3-ب) المحطتان التربويتان أسفل المصحف (صف عمودين متوازيين بتصميم معماري متوازن)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ArchitecturalStationTileCard(
                            title = "أدعيتي اليومية",
                            subtitle = "١٢ دعاءً مصوّراً بالصوت",
                            doneCount = progress.masteredDuasCount,
                            totalCount = QuranOasisProgressStore.TOTAL_DUAS,
                            progressFraction = progress.duasProgress,
                            gradientColors = listOf(Color(0xFF0D4A5E), Color(0xFF105D6E), Color(0xFF126B7A)),
                            shadowTint = Color(0xFF0A3949),
                            borderColors = listOf(Color(0xFFF3DC9B), Color(0xFF7DD3FC).copy(alpha = 0.72f)),
                            subtitleColor = Color(0xFFD4F1F6),
                            showStarryNightDots = true,
                            testTagName = "quran_station_duas_card",
                            onClick = onOpenDuasStation,
                            illustration = { QuranCrescentLantern3DIcon(size = 82.dp) },
                            modifier = Modifier.weight(1f)
                        )

                        ArchitecturalStationTileCard(
                            title = "أخلاقي الجميلة",
                            subtitle = "١٠ مواقف تربوية تفاعلية",
                            doneCount = progress.completedMannersCount,
                            totalCount = QuranOasisProgressStore.TOTAL_MANNERS,
                            progressFraction = progress.mannersProgress,
                            gradientColors = listOf(Color(0xFF9C5E14), Color(0xFFB3701A), Color(0xFFC6821F)),
                            shadowTint = Color(0xFF75430B),
                            borderColors = listOf(Color(0xFFFFF4D2), Color(0xFFE6C275)),
                            subtitleColor = Color(0xFFFEF3C7),
                            showStarryNightDots = false,
                            testTagName = "quran_station_manners_card",
                            onClick = onOpenMannersStation,
                            illustration = { QuranMannersMedalHeart3DIcon(size = 82.dp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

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
 * 1. الترويسة المعمارية الملكية (Majestic Islamic Arch Header):
 * تدرّج زمردي ملكي (#063B2E -> #0A5945 -> #0F6E56)، شبكة نجوم ثمانية متشابكة بـ Canvas،
 * قوس أندلسي سفلي محدّد بشريط ذهبي مضيء (#E6C275)، أزرار زجاجية دائرية مذهّبة، ولوحة «تاج الحافظ» المذهّبة.
 */
@Composable
private fun MajesticIslamicArchHeader(
    palette: QuranOasisPalette,
    progress: QuranOasisProgressState,
    unifiedStars: UnifiedOasisStarsSummary,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onOpenAudioSettings: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val animatedOverallProgress by animateFloatAsState(
        targetValue = progress.overallProgress.coerceAtLeast(if (progress.totalStars > 0) 0.06f else 0.03f),
        animationSpec = tween(durationMillis = 520),
        label = "hafiz_crown_overall_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_oasis_arch_header")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val archDip = 22.dp.toPx()

            val archPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - archDip)
                cubicTo(
                    w * 0.76f, h + 3.dp.toPx(),
                    w * 0.62f, h - 1.dp.toPx(),
                    w * 0.50f, h
                )
                cubicTo(
                    w * 0.38f, h - 1.dp.toPx(),
                    w * 0.24f, h + 3.dp.toPx(),
                    0f, h - archDip
                )
                close()
            }

            // التدرّج الزمردي الملكي العميق
            drawPath(
                path = archPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF063B2E),
                        Color(0xFF0A5945),
                        Color(0xFF0F6E56)
                    )
                )
            )

            // هالة نور ذهبية ناعمة في المنتصف
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE6C275).copy(alpha = 0.22f),
                        Color(0xFFF3DC9B).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.38f),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.50f, h * 0.38f)
            )

            // شبكة نجوم ثمانية إسلامية متشابكة دقيقة بخطوط ذهبية رفيعة (alpha = 0.10f)
            drawInterlockingIslamicStarLattice(
                width = w,
                height = h - archDip * 0.65f,
                tilePx = 56.dp.toPx(),
                color = Color(0xFFE6C275).copy(alpha = 0.10f),
                strokeWidth = 0.9.dp.toPx()
            )

            // قوس أندلسي سفلي محدّد بشريط ذهبي رفيع مضيء (#E6C275)
            val goldRimPath = Path().apply {
                moveTo(0f, h - archDip)
                cubicTo(
                    w * 0.24f, h + 3.dp.toPx(),
                    w * 0.38f, h - 1.dp.toPx(),
                    w * 0.50f, h
                )
                cubicTo(
                    w * 0.62f, h - 1.dp.toPx(),
                    w * 0.76f, h + 3.dp.toPx(),
                    w, h - archDip
                )
            }
            drawPath(
                path = goldRimPath,
                color = Color(0xFFE6C275).copy(alpha = 0.28f),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = goldRimPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFC89B3C).copy(alpha = 0.75f),
                        Color(0xFFFFF4D2),
                        Color(0xFFE6C275),
                        Color(0xFFFFF4D2),
                        Color(0xFFC89B3C).copy(alpha = 0.75f)
                    )
                ),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // الشريط العلوي داخل الترويسة بأزرار دائرية زجاجية مذهّبة
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuranGlassGoldBackButton(onClick = onBack)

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
                            fontSize = 20.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFFFFDF7),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = "والآداب اليومية",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tajawal,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFF3DC9B),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                QuranGlassGoldAudioButton(
                    soundEnabled = soundEnabled,
                    onClick = onOpenAudioSettings
                )
            }

            // لوحة «تاج الحافظ» المذهّبة الزجاجية
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF04261D).copy(alpha = 0.56f),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFE6C275).copy(alpha = 0.72f),
                            Color(0xFFFFF4D2).copy(alpha = 0.85f),
                            Color(0xFFE6C275).copy(alpha = 0.72f)
                        )
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .testTag("quran_hafiz_crown_badge")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            QuranHafizCrown3DIcon(size = 28.dp)
                            Column {
                                Text(
                                    text = "تاج الحافظ",
                                    fontFamily = tajawal,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFF3DC9B),
                                    maxLines = 1
                                )
                                Text(
                                    text = progress.hafizCrownRankTitle,
                                    fontFamily = tajawal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFD4EFE5),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // كبسولتان مدمجتان أنيقتان لنجوم الواحة وأبطال الصف
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFE6C275).copy(alpha = 0.22f),
                                border = BorderStroke(0.9.dp, Color(0xFFF3DC9B).copy(alpha = 0.75f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    QuranGoldenStar3DIcon(size = 15.dp)
                                    Text(
                                        text = QuranSurahsCatalog.toArabicIndicDigits(progress.totalStars),
                                        fontFamily = tajawal,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFFFDF7)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, Color(0xFFE6C275).copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "أبطال الصف: ${QuranSurahsCatalog.toArabicIndicDigits(unifiedStars.totalPlatformStars)}",
                                    fontFamily = tajawal,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF4D2),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // شريط تقدّم رفيع بتدرّج ذهبي متوهّج
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = animatedOverallProgress)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFC89B3C), Color(0xFFE6C275), Color(0xFFFFF4D2))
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
 * 2. بطاقة الترحيب وحكمة اليوم بأسلوب «مخطوطة مذهّبة» (Illuminated Scroll Card):
 * ورق مصحف كريمي دافئ (#FFFDF7 نهاراً / #0F2A22 ليلاً) محاط بإطار ذهبي مزدوج رفيع وزخارف زوايا أندلسية،
 * مع المصحف الشريف على الحامل الخشبي داخل هالة نور دافئة وشريط «حكمة اليوم» المزخرف.
 */
@Composable
private fun IlluminatedScrollWelcomeCard(
    palette: QuranOasisPalette,
    studentFirstName: String,
    todayWisdom: String
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 8.dp else 10.dp,
                shape = shape,
                ambientColor = Color(0xFF063B2E).copy(alpha = if (palette.isDark) 0.30f else 0.14f),
                spotColor = Color(0xFFC89B3C).copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(palette.cardSurfaceElevated)
            .testTag("quran_mushaf_welcome_card")
    ) {
        // إطار ذهبي مزدوج رفيع مع زخارف زوايا أندلسية ناعمة مرسومة بـ Canvas
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val outerGold = if (palette.isDark) Color(0xFFE6C275).copy(alpha = 0.62f) else Color(0xFFC89B3C).copy(alpha = 0.68f)
            val innerGold = if (palette.isDark) Color(0xFFF3DC9B).copy(alpha = 0.34f) else Color(0xFFE6C275).copy(alpha = 0.60f)

            val outerPad = 3.5.dp.toPx()
            val innerPad = 7.5.dp.toPx()

            drawRoundRect(
                color = outerGold,
                topLeft = Offset(outerPad, outerPad),
                size = Size(w - outerPad * 2f, h - outerPad * 2f),
                cornerRadius = CornerRadius(21.dp.toPx(), 21.dp.toPx()),
                style = Stroke(width = 1.25.dp.toPx())
            )
            drawRoundRect(
                color = innerGold,
                topLeft = Offset(innerPad, innerPad),
                size = Size(w - innerPad * 2f, h - innerPad * 2f),
                cornerRadius = CornerRadius(17.5.dp.toPx(), 17.5.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )

            // زخارف زوايا أندلسية رقيقة (أقواس ونقاط ذهبية)
            val cd = 14.dp.toPx()
            val dotR = 2.1.dp.toPx()
            val corners = listOf(
                Offset(cd, cd),
                Offset(w - cd, cd),
                Offset(cd, h - cd),
                Offset(w - cd, h - cd)
            )
            corners.forEach { pt ->
                drawCircle(color = outerGold, radius = dotR, center = pt)
                drawCircle(
                    color = innerGold,
                    radius = dotR * 2.1f,
                    center = pt,
                    style = Stroke(width = 0.75.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // فيكتور المصحف الشريف على الحامل الخشبي المزخرف داخل هالة نور دافئة تندمج مع المخطوطة
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = if (palette.isDark) {
                                    listOf(
                                        Color(0xFFE6C275).copy(alpha = 0.24f),
                                        Color(0xFF10B981).copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                } else {
                                    listOf(
                                        Color(0xFFF3DC9B).copy(alpha = 0.42f),
                                        Color(0xFFE6C275).copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                },
                                center = Offset(size.width * 0.5f, size.height * 0.50f),
                                radius = size.minDimension * 0.50f
                            ),
                            radius = size.minDimension * 0.50f,
                            center = Offset(size.width * 0.5f, size.height * 0.50f)
                        )
                    }
                    MajesticMushafVector(
                        size = 88.dp,
                        isDarkMode = palette.isDark,
                        showAura = true,
                        ribbonColor = Color(0xFF881337)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "أهلاً بك يا $studentFirstName!",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tajawal,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "هيا نرتّل آيات كتاب الله، ونتعلّم أجمل الأدعية والأخلاق اليومية.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = tajawal,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = palette.secondaryText
                    )
                }
            }

            // شريط «حكمة اليوم» المذهّب بعلامتي اقتباس أنيقتين وتشكيل واضح ومريح
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = if (palette.isDark) Color(0xFFE6C275).copy(alpha = 0.10f) else Color(0xFFE6C275).copy(alpha = 0.15f),
                border = BorderStroke(
                    width = 0.9.dp,
                    color = if (palette.isDark) Color(0xFFE6C275).copy(alpha = 0.40f) else Color(0xFFC89B3C).copy(alpha = 0.48f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 18.dp, height = 1.2.dp)
                                .background(palette.warmGold.copy(alpha = 0.65f))
                        )
                        Text(
                            text = "حكمة اليوم",
                            fontFamily = tajawal,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.warmGold
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 18.dp, height = 1.2.dp)
                                .background(palette.warmGold.copy(alpha = 0.65f))
                        )
                    }
                    Text(
                        text = todayWisdom,
                        fontFamily = tajawal,
                        fontSize = 13.5.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * 3-أ) بطاقة الصدارة الملكية — «المصحف المعلّم»:
 * عرض كامل، تدرّج زمردي ملكي (#084738 -> #0D644E -> #137A5E)، إطار محراب إسلامي مذهّب بـ Canvas،
 * مصحف مفتوح على حامل خشبي مزخرف بدون مربّع باهت، وصف كامل، عدّاد عربي طبيعي، وزر كبسولة ذهبي «ابدأ التلاوة ←».
 */
@Composable
private fun RoyalMushafHeroCard(
    memorizedCount: Int,
    totalSurahs: Int,
    progressFraction: Float,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "royal_mushaf_scale"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceAtLeast(if (memorizedCount > 0) 0.08f else 0.04f),
        animationSpec = tween(durationMillis = 520),
        label = "royal_mushaf_progress"
    )

    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 6.dp else 16.dp,
                shape = shape,
                ambientColor = Color(0xFF063B2E).copy(alpha = 0.42f),
                spotColor = Color(0xFF04261D).copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF084738), Color(0xFF0D644E), Color(0xFF137A5E))
                )
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF4D2).copy(alpha = 0.85f),
                        Color(0xFFE6C275).copy(alpha = 0.90f),
                        Color(0xFF6EE7B7).copy(alpha = 0.55f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("quran_station_mushaf_card")
    ) {
        // زخرفة محراب إسلامي مذهّب رفيع + نجوم ثمانية خفيفة + إضاءة علوية دافئة
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // إضاءة علوية ناعمة
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF4D2).copy(alpha = 0.14f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.48f
                ),
                cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                size = Size(w, h * 0.48f)
            )

            // زخرفة نجمية خفيفة في الخلفية
            drawEightPointIslamicStar(
                center = Offset(w * 0.14f, h * 0.28f),
                radius = 34.dp.toPx(),
                color = Color(0xFFE6C275).copy(alpha = 0.09f),
                strokeWidth = 1.0.dp.toPx()
            )
            drawEightPointIslamicStar(
                center = Offset(w * 0.84f, h * 0.72f),
                radius = 40.dp.toPx(),
                color = Color(0xFFE6C275).copy(alpha = 0.08f),
                strokeWidth = 1.0.dp.toPx()
            )

            // إطار محراب إسلامي مذهّب رفيع يحيط بداخل البطاقة
            val inset = 7.dp.toPx()
            val mihrabFrame = Path().apply {
                moveTo(inset, h - inset)
                lineTo(inset, inset + 18.dp.toPx())
                quadraticTo(inset, inset, inset + 18.dp.toPx(), inset)
                lineTo(w * 0.43f, inset)
                quadraticTo(w * 0.50f, inset - 5.dp.toPx(), w * 0.57f, inset)
                lineTo(w - inset - 18.dp.toPx(), inset)
                quadraticTo(w - inset, inset, w - inset, inset + 18.dp.toPx())
                lineTo(w - inset, h - inset)
                close()
            }
            drawPath(
                path = mihrabFrame,
                color = Color(0xFFE6C275).copy(alpha = 0.34f),
                style = Stroke(width = 1.0.dp.toPx())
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
                // يميناً (Start في RTL): أيقونة المصحف المفتوح داخل محراب مضيء متناسق مع الهوية الجديدة
                Box(
                    modifier = Modifier.size(width = 96.dp, height = 104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val arch = Path().apply {
                            moveTo(w * 0.10f, h * 0.94f)
                            lineTo(w * 0.10f, h * 0.40f)
                            quadraticTo(w * 0.10f, h * 0.14f, w * 0.50f, h * 0.04f)
                            quadraticTo(w * 0.90f, h * 0.14f, w * 0.90f, h * 0.40f)
                            lineTo(w * 0.90f, h * 0.94f)
                            close()
                        }
                        drawPath(
                            path = arch,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFF6D57E).copy(alpha = 0.22f),
                                    Color(0xFF042A20).copy(alpha = 0.46f)
                                )
                            )
                        )
                        drawPath(
                            path = arch,
                            color = Color(0xFFE6C275).copy(alpha = 0.72f),
                            style = Stroke(width = 1.25.dp.toPx())
                        )
                    }
                    MajesticMushafVector(
                        size = 86.dp,
                        isDarkMode = true,
                        showAura = false,
                        ribbonColor = Color(0xFF0A6A52),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // يساراً: التفاصيل الكاملة بمساحة مريحة بلا أي قصّ
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF04261D).copy(alpha = 0.45f),
                        border = BorderStroke(0.9.dp, Color(0xFFE6C275).copy(alpha = 0.80f))
                    ) {
                        Text(
                            text = "١٦ سورة قصيرة • تلاوة المنشاوي",
                            fontFamily = tajawal,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFF3DC9B),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = "المصحف المعلّم",
                        fontFamily = tajawal,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFFDF7),
                        maxLines = 1
                    )

                    Text(
                        text = "استمع وردّد السور القصيرة واختبر حفظك",
                        fontFamily = tajawal,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFD6F3E8)
                    )
                }
            }

            // الجزء السفلي: شريط التقدّم الذهبي + نص الإنجاز العربي الطبيعي + كبسولة «ابدأ التلاوة ←»
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.26f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFC89B3C), Color(0xFFE6C275), Color(0xFFFFF4D2))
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
                        text = "أتممت ${QuranSurahsCatalog.toArabicIndicDigits(memorizedCount)} من ${QuranSurahsCatalog.toArabicIndicDigits(totalSurahs)} سورة",
                        fontFamily = tajawal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF3DC9B)
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFE6C275),
                        border = BorderStroke(0.9.dp, Color(0xFFFFF4D2))
                    ) {
                        Text(
                            text = "ابدأ التلاوة ←",
                            fontFamily = tajawal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF063B2E),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 3-ب) بطاقة المحطة المعمارية المتوازنة (لأدعيتي اليومية وأخلاقي الجميلة في صفّ عمودين متطابقَي الارتفاع):
 * قوس معماري علوي لطيف مرسوم بـ Canvas، مشهد فيكتور 3D عائم بحرية دون مربّع خلفه، عنوان كامل بلا قصّ،
 * شريط تقدّم ذهبي أنيق، وعدّاد عربي واضح (X من ١٢ / X من ١٠)، بدون حافة سفلية سوداء سميكة.
 */
@Composable
private fun ArchitecturalStationTileCard(
    title: String,
    subtitle: String,
    doneCount: Int,
    totalCount: Int,
    progressFraction: Float,
    gradientColors: List<Color>,
    shadowTint: Color,
    borderColors: List<Color>,
    subtitleColor: Color,
    showStarryNightDots: Boolean,
    testTagName: String,
    onClick: () -> Unit,
    illustration: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tile_scale_$testTagName"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceAtLeast(if (doneCount > 0) 0.10f else 0.05f),
        animationSpec = tween(durationMillis = 520),
        label = "tile_progress_$testTagName"
    )

    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .height(228.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 5.dp else 13.dp,
                shape = shape,
                ambientColor = shadowTint.copy(alpha = 0.36f),
                spotColor = shadowTint.copy(alpha = 0.44f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(colors = gradientColors))
            .border(
                width = 1.15.dp,
                brush = Brush.verticalGradient(colors = borderColors),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTagName)
    ) {
        // قوس معماري علوي لطيف + إضاءة علوية خفيفة + نجوم ليلية صغيرة أو زخرفة هندسية ناعمة
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.40f
                ),
                cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                size = Size(w, h * 0.40f)
            )

            // قوس معماري علوي رفيع مذهّب داخل البطاقة
            val inset = 7.dp.toPx()
            val archLine = Path().apply {
                moveTo(inset, h * 0.40f)
                lineTo(inset, h * 0.22f)
                cubicTo(inset, inset + 4.dp.toPx(), w * 0.28f, inset, w * 0.50f, inset)
                cubicTo(w * 0.72f, inset, w - inset, inset + 4.dp.toPx(), w - inset, h * 0.22f)
                lineTo(w - inset, h * 0.40f)
            }
            drawPath(
                path = archLine,
                color = Color(0xFFFFF4D2).copy(alpha = 0.32f),
                style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round)
            )

            if (showStarryNightDots) {
                val dots = listOf(
                    Triple(0.18f, 0.16f, 1.8f),
                    Triple(0.82f, 0.19f, 1.6f),
                    Triple(0.24f, 0.36f, 1.3f),
                    Triple(0.80f, 0.38f, 1.9f),
                    Triple(0.50f, 0.11f, 1.4f)
                )
                dots.forEach { (fx, fy, rDp) ->
                    drawCircle(
                        color = Color(0xFFFFF4D2).copy(alpha = 0.68f),
                        radius = rDp.dp.toPx(),
                        center = Offset(w * fx, h * fy)
                    )
                }
            } else {
                drawEightPointIslamicStar(
                    center = Offset(w * 0.50f, h * 0.24f),
                    radius = 38.dp.toPx(),
                    color = Color(0xFFFFF4D2).copy(alpha = 0.10f),
                    strokeWidth = 0.95.dp.toPx()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // المشهد الفيكتوري 3D يطفو بحرية في الأعلى دون مربّع
            Box(
                modifier = Modifier.height(86.dp),
                contentAlignment = Alignment.Center
            ) {
                illustration()
            }

            // العنوان الكامل بلا قصّ + الوصف المختصر
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = tajawal,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFFDF7),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = subtitle,
                    fontFamily = tajawal,
                    fontSize = 11.2.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }

            // شريط التقدّم الأنيق + العدّاد العربي الطبيعي (X من ١٢ / X من ١٠)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.24f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFE6C275), Color(0xFFFFFDF7))
                                )
                            )
                    )
                }

                Text(
                    text = "${QuranSurahsCatalog.toArabicIndicDigits(doneCount)} من ${QuranSurahsCatalog.toArabicIndicDigits(totalCount)}",
                    fontFamily = tajawal,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFF4D2)
                )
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
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tajawal,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.royalEmerald
                )
            }
        }
    )
}
