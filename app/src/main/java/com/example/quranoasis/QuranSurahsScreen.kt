package com.example.quranoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private enum class SurahFilterTab(val label: String, val tagSuffix: String) {
    ALL("الكل", "all"),
    IN_PROGRESS("قيد الحفظ", "in_progress"),
    MEMORIZED("محفوظة", "memorized")
}

/**
 * شاشة قائمة السور الـ 16 لمحطة «المصحف المعلّم»:
 * - ترويسة علوية أنيقة بزر الرجوع 3D وعنوان المحطة وشريط تقدّم عدد السور المحفوظة من 16.
 * - كبسولات تصفية سريعة (الكل / قيد الحفظ / محفوظة).
 * - شبكة عمودين من بطاقات 3D زخرفية بزوايا 22dp وحافة سفلية 3D ونجمة ثمانية إسلامية ذهبية و3 نجوم إتقان 3D.
 */
@Composable
fun QuranSurahsScreen(
    schoolCode: String,
    studentId: String,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onSelectSurah: (Int) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val revision by QuranOasisProgressStore.progressRevision.collectAsState()
    val progressState = remember(schoolCode, studentId, revision) {
        QuranOasisProgressStore.loadProgress(context, schoolCode, studentId)
    }

    var selectedFilter by remember { mutableStateOf(SurahFilterTab.ALL) }
    val tajawal = ArabicFontLoader.cachedFontFamily

    val allSurahs = QuranSurahsCatalog.surahs
    val memorizedCount = remember(progressState) {
        allSurahs.count { progressState.isSurahMemorized(it.surahNumber) }
    }
    val inProgressCount = (allSurahs.size - memorizedCount).coerceAtLeast(0)

    val filteredSurahs = remember(selectedFilter, progressState) {
        when (selectedFilter) {
            SurahFilterTab.ALL -> allSurahs
            SurahFilterTab.IN_PROGRESS -> allSurahs.filter { !progressState.isSurahMemorized(it.surahNumber) }
            SurahFilterTab.MEMORIZED -> allSurahs.filter { progressState.isSurahMemorized(it.surahNumber) }
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (memorizedCount.toFloat() / allSurahs.size.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "mushaf_surahs_progress"
    )

    QuranOasisThemeWrapper(isDarkMode = isDarkMode) { palette ->
        QuranGeometricBackground(isDarkMode = isDarkMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("quran_surahs_screen"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // الترويسة العلوية الأنيقة
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuranBack3DButton(
                            onClick = onBack,
                            testTagName = "quran_surahs_back_btn"
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "المصحف المعلّم",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tajawal,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = palette.primaryText,
                                maxLines = 1
                            )
                            Text(
                                text = "١٦ سورة قصيرة بتلاوة وحفظ تفاعلي",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = tajawal,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.secondaryText,
                                maxLines = 1
                            )
                        }

                        // شارة مصغرة لنجوم الطالب في الواحة
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (palette.isDark) Color(0xFF143C32) else Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, palette.softGold.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                QuranGoldenStar3DIcon(size = 18.dp)
                                Text(
                                    text = QuranSurahsCatalog.toArabicIndicDigits(progressState.totalStars),
                                    fontFamily = tajawal,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E)
                                )
                            }
                        }
                    }

                    // بطاقة شريط التقدّم (عدد السور المحفوظة من 16)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(20.dp),
                                ambientColor = palette.royalEmerald.copy(alpha = 0.16f)
                            ),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.cardSurfaceElevated,
                        border = BorderStroke(1.1.dp, palette.softGold.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    QuranOpenMushafStand3DIcon(size = 32.dp)
                                    Text(
                                        text = "إنجاز الحفظ في المصحف المعلّم",
                                        fontFamily = tajawal,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.primaryText
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.subtleSurfacePill,
                                    border = BorderStroke(1.dp, palette.royalEmerald.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "${QuranSurahsCatalog.toArabicIndicDigits(memorizedCount)} / ${QuranSurahsCatalog.toArabicIndicDigits(allSurahs.size)} سورة",
                                        fontFamily = tajawal,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.royalEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // شريط التقدّم الزمردي الذهبي المتوهّج
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (palette.isDark) Color(0xFF0A211C) else Color(0xFFE7F2EC))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress.coerceAtLeast(if (memorizedCount > 0) 0.08f else 0f))
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(Color(0xFF065F46), Color(0xFF10B981), Color(0xFFF5B731))
                                            )
                                        )
                                )
                            }
                        }
                    }

                    // كبسولات التصفية السريعة (الكل / قيد الحفظ / محفوظة)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SurahFilterTab.entries.forEach { tab ->
                            val count = when (tab) {
                                SurahFilterTab.ALL -> allSurahs.size
                                SurahFilterTab.IN_PROGRESS -> inProgressCount
                                SurahFilterTab.MEMORIZED -> memorizedCount
                            }
                            SurahFilterCapsule3D(
                                label = tab.label,
                                count = count,
                                selected = selectedFilter == tab,
                                palette = palette,
                                testTagName = "quran_surahs_filter_${tab.tagSuffix}",
                                onClick = { selectedFilter = tab },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // شبكة بطاقات السور الـ 3D (عمودان متناسقان)
                if (filteredSurahs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 420.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = palette.cardSurfaceElevated,
                            border = BorderStroke(1.2.dp, palette.softGold.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HudhudMascot3D(
                                    mood = HudhudMood.ENCOURAGING,
                                    isDarkMode = palette.isDark,
                                    size = 96.dp
                                )
                                Text(
                                    text = if (selectedFilter == SurahFilterTab.MEMORIZED) {
                                        "لم تُتمّ اختبار حفظ أي سورة بعد"
                                    } else {
                                        "ما شاء الله! أتممت حفظ جميع السور الـ ١٦"
                                    },
                                    fontFamily = tajawal,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.primaryText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (selectedFilter == SurahFilterTab.MEMORIZED) {
                                        "اختر سورة من قائمة «الكل» وابدأ رحلة التلاوة واختبار الحفظ لترتفع نجومك الذهبية!"
                                    } else {
                                        "أنت بطل المصحف المعلّم، يمكنك مراجعة أي سورة في أي وقت."
                                    },
                                    fontFamily = tajawal,
                                    fontSize = 13.sp,
                                    color = palette.secondaryText,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.royalEmerald,
                                    modifier = Modifier
                                        .clickable(role = Role.Button) { selectedFilter = SurahFilterTab.ALL }
                                        .testTag("quran_surahs_reset_filter_btn")
                                ) {
                                    Text(
                                        text = "عرض جميع السور",
                                        fontFamily = tajawal,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFFFDF6),
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = filteredSurahs,
                            key = { it.surahNumber }
                        ) { surah ->
                            val earnedStars = progressState.starsForSurah(surah.surahNumber)
                            SurahOrnamentalCard3D(
                                surah = surah,
                                earnedStars = earnedStars,
                                palette = palette,
                                onClick = { onSelectSurah(surah.surahNumber) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahFilterCapsule3D(
    label: String,
    count: Int,
    selected: Boolean,
    palette: QuranOasisPalette,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> palette.royalEmerald
            palette.isDark -> Color(0xFF102E27)
            else -> Color(0xFFFFFFFF)
        },
        animationSpec = tween(220),
        label = "surah_filter_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color(0xFFFFFDF6) else palette.primaryText,
        animationSpec = tween(220),
        label = "surah_filter_text"
    )

    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) Color(0xFFF5B731) else palette.cardBorder
        ),
        shadowElevation = if (selected) 5.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = tajawal,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) Color.White.copy(alpha = 0.22f)
                        else palette.subtleSurfacePill
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = QuranSurahsCatalog.toArabicIndicDigits(count),
                    fontFamily = tajawal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) Color(0xFFFEF08A) else palette.royalEmerald
                )
            }
        }
    }
}

@Composable
private fun SurahOrnamentalCard3D(
    surah: QuranSurah,
    earnedStars: Int,
    palette: QuranOasisPalette,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val isMastered = earnedStars > 0
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "surah_card_scale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "surah_card_offset"
    )

    val cardShape = RoundedCornerShape(22.dp)
    val bottomLipColor = when {
        isMastered && palette.isDark -> Color(0xFF92400E)
        isMastered -> Color(0xFFD97706)
        palette.isDark -> Color(0xFF061B16)
        else -> Color(0xFFCDE2D7)
    }

    val surfaceColors = when {
        palette.isDark && isMastered -> listOf(Color(0xFF123D32), Color(0xFF0C2B23))
        palette.isDark -> listOf(Color(0xFF103129), Color(0xFF0B251F))
        isMastered -> listOf(Color(0xFFFFFDF5), Color(0xFFFEF9E7))
        else -> listOf(Color(0xFFFFFEF9), Color(0xFFF6FBF8))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("surah_card_${surah.surahNumber}")
    ) {
        // الحافة السفلية الـ 3D البارزة (4dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = if (pressed) 3.dp else 9.dp,
                    shape = cardShape,
                    ambientColor = palette.royalEmerald.copy(alpha = 0.22f)
                )
                .clip(cardShape)
                .background(bottomLipColor)
        )

        // السطح العلوي الزخرفي الفخم للبطاقة
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .align(Alignment.TopCenter)
                .offset(y = pressOffsetY)
                .clip(cardShape)
                .background(Brush.verticalGradient(surfaceColors))
                .border(
                    width = if (isMastered) 1.5.dp else 1.1.dp,
                    color = if (isMastered) Color(0xFFF5B731).copy(alpha = 0.85f) else palette.cardBorder,
                    shape = cardShape
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
        ) {
            // زخرفة نجمة خفيفة ولمعة علوية
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = this.size.width
                val h = this.size.height
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.40f
                    ),
                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                    size = Size(w, h * 0.40f)
                )
                drawEightPointIslamicStar(
                    center = Offset(w * 0.86f, h * 0.20f),
                    radius = 24.dp.toPx(),
                    color = (if (isMastered) Color(0xFFF5B731) else palette.royalEmerald).copy(alpha = 0.06f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // رقم السورة داخل نجمة ثمانية إسلامية ذهبية مرسومة بـ Canvas
                QuranEightPointNumberBadge3D(
                    surahNumber = surah.surahNumber,
                    isMastered = isMastered,
                    isDarkMode = palette.isDark,
                    size = 48.dp
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "سورة ${surah.name}",
                        fontFamily = tajawal,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (palette.isDark) Color(0xFF174036) else Color(0xFFECF7F2),
                        border = BorderStroke(
                            0.8.dp,
                            if (surah.revelationType == "مدنية") palette.warmGold.copy(alpha = 0.55f)
                            else palette.calmTurquoise.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = "${surah.revelationType} • ${QuranSurahsCatalog.formatAyatCountLabel(surah.ayatCount)}",
                            fontFamily = tajawal,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                // 3 نجوم 3D في الأسفل تعكس مستوى الإتقان المحفوظ
                QuranStarRatingRow3D(
                    stars = earnedStars,
                    starSize = 19.dp,
                    isDarkMode = palette.isDark
                )
            }
        }
    }
}
