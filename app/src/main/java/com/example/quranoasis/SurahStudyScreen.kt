package com.example.quranoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArabicFontLoader

private enum class SurahStudyMode {
    RECITATION,
    MEMORIZATION_TEST
}

/**
 * شاشة التلاوة والحفظ التفاعلي للسورة القرآنية («المصحف المعلّم»):
 * - شريط علوي بزر الرجوع 3D، اسم السورة داخل إطار زخرفي ذهبي، ومفتاح تبديل 3D بين «التلاوة والحفظ» و«اختبر حفظك».
 * - بطاقة مصحف رقمي فخمة بإطار ذهبي مزدوج مرسوم بـ Canvas، تظليل حيّ متوهّج، فاصل آية دائري ذهبي،
 *   شخصية هُدهُد الـ 3D، ميزة «اختبار الذاكرة السريع» (زر عين 3D)، وشريط تحكّم سفلي 3D عائم.
 */
@Composable
fun SurahStudyScreen(
    surahNumber: Int,
    schoolCode: String,
    studentId: String,
    studentName: String,
    studentGrade: String,
    isStudentParticipant: Boolean,
    isDarkMode: Boolean,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val surah = remember(surahNumber) {
        QuranSurahsCatalog.findByNumber(surahNumber) ?: QuranSurahsCatalog.surahs.first()
    }
    val context = LocalContext.current
    val tajawal = ArabicFontLoader.cachedFontFamily

    val audioPlayer = remember(context) { QuranAudioPlayer(context.applicationContext) }
    val audioState by audioPlayer.state.collectAsState()

    var activeMode by remember(surah.surahNumber) { mutableStateOf(SurahStudyMode.RECITATION) }
    var isMemoryMaskEnabled by remember(surah.surahNumber) { mutableStateOf(false) }
    var revealedAyahNumbers by remember(surah.surahNumber) { mutableStateOf<Set<Int>>(emptySet()) }

    LaunchedEffect(surah.surahNumber) {
        audioPlayer.bindSurah(surah)
    }

    // إيقاف الصوت تلقائياً عند الانتقال إلى وضع الاختبار
    LaunchedEffect(activeMode) {
        if (activeMode == SurahStudyMode.MEMORIZATION_TEST) {
            audioPlayer.stop()
        }
    }

    // تحرير كامل لموارد MediaPlayer عند مغادرة الشاشة
    DisposableEffect(audioPlayer) {
        onDispose {
            audioPlayer.release()
        }
    }

    QuranOasisThemeWrapper(isDarkMode = isDarkMode) { palette ->
        QuranGeometricBackground(isDarkMode = isDarkMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("surah_study_screen_${surah.surahNumber}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // الشريط العلوي: زر الرجوع 3D + اسم السورة في إطار ذهبي زخرفي + مفتاح التبديل 3D
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuranBack3DButton(
                            onClick = {
                                audioPlayer.stop()
                                onBack()
                            },
                            testTagName = "surah_study_back_btn"
                        )

                        // اسم السورة داخل إطار زخرفي ذهبي رشيق
                        SurahOrnamentalTitleBanner(
                            surah = surah,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.size(4.dp))
                    }

                    // مفتاح التبديل 3D (Segmented Toggle) بين «التلاوة والحفظ» و«اختبر حفظك»
                    SurahModeSegmentedToggle3D(
                        activeMode = activeMode,
                        palette = palette,
                        onSelectMode = { activeMode = it }
                    )
                }

                // المحتوى الرئيسي المتبدّل بسلاسة بين الوضعين
                AnimatedContent(
                    targetState = activeMode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    transitionSpec = {
                        fadeIn(tween(220)).togetherWith(fadeOut(tween(180)))
                    },
                    label = "surah_study_mode_switch"
                ) { mode ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (mode) {
                            SurahStudyMode.RECITATION -> {
                                SurahRecitationContent(
                                    surah = surah,
                                    audioState = audioState,
                                    isMemoryMaskEnabled = isMemoryMaskEnabled,
                                    revealedAyahNumbers = revealedAyahNumbers,
                                    palette = palette,
                                    onToggleMemoryMask = {
                                        val next = !isMemoryMaskEnabled
                                        isMemoryMaskEnabled = next
                                        revealedAyahNumbers = emptySet()
                                    },
                                    onAyahTap = { index, ayah ->
                                        if (isMemoryMaskEnabled && ayah.number !in revealedAyahNumbers) {
                                            revealedAyahNumbers = revealedAyahNumbers + ayah.number
                                        }
                                        audioPlayer.playAyah(
                                            surah = surah,
                                            ayahIndex = index,
                                            playAll = false
                                        )
                                    },
                                    onPrevious = { audioPlayer.playPreviousAyah(surah) },
                                    onTogglePlay = { audioPlayer.togglePlayPause(surah) },
                                    onNext = { audioPlayer.playNextAyah(surah) },
                                    onCycleRepeat = { audioPlayer.cycleRepeatCount() },
                                    onStartQuiz = {
                                        audioPlayer.stop()
                                        activeMode = SurahStudyMode.MEMORIZATION_TEST
                                    }
                                )
                            }

                            SurahStudyMode.MEMORIZATION_TEST -> {
                                SurahMemorizationGameSection(
                                    surah = surah,
                                    schoolCode = schoolCode,
                                    studentId = studentId,
                                    studentName = studentName,
                                    studentGrade = studentGrade,
                                    isStudentParticipant = isStudentParticipant,
                                    palette = palette,
                                    onReturnToSurahsList = onBack
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahOrnamentalTitleBanner(
    surah: QuranSurah,
    palette: QuranOasisPalette,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = if (palette.isDark) {
                        listOf(Color(0xFF0D332A), Color(0xFF144538), Color(0xFF0D332A))
                    } else {
                        listOf(Color(0xFFFFFDF5), Color(0xFFFEF7DC), Color(0xFFFFFDF5))
                    }
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFD97706), Color(0xFFF5B731), Color(0xFFD97706))
                ),
                shape = RoundedCornerShape(18.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        // زخارف جانبية ذهبية مرسومة بـ Canvas
        Canvas(modifier = Modifier.matchParentSize()) {
            val cy = this.size.height * 0.5f
            val goldTint = Color(0xFFD97706).copy(alpha = if (palette.isDark) 0.55f else 0.45f)
            drawEightPointIslamicStar(
                center = Offset(20.dp.toPx(), cy),
                radius = 9.dp.toPx(),
                color = goldTint,
                strokeWidth = 1.1.dp.toPx()
            )
            drawEightPointIslamicStar(
                center = Offset(this.size.width - 20.dp.toPx(), cy),
                radius = 9.dp.toPx(),
                color = goldTint,
                strokeWidth = 1.1.dp.toPx()
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 34.dp)
        ) {
            Text(
                text = "سورة ${surah.name}",
                fontFamily = tajawal,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${surah.revelationType} • ${QuranSurahsCatalog.formatAyatCountLabel(surah.ayatCount)}",
                fontFamily = tajawal,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.warmGold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SurahModeSegmentedToggle3D(
    activeMode: SurahStudyMode,
    palette: QuranOasisPalette,
    onSelectMode: (SurahStudyMode) -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val containerBg = if (palette.isDark) Color(0xFF0A241E) else Color(0xFFE9F4EE)
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(containerBg)
            .border(1.1.dp, palette.cardBorder, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val tabs = listOf(
            Triple(SurahStudyMode.RECITATION, "التلاوة والحفظ", "surah_mode_recitation_tab"),
            Triple(SurahStudyMode.MEMORIZATION_TEST, "اختبر حفظك", "surah_mode_quiz_tab")
        )
        tabs.forEach { (mode, title, tag) ->
            val selected = activeMode == mode
            val bgColor by animateColorAsState(
                targetValue = when {
                    selected && mode == SurahStudyMode.RECITATION -> Color(0xFF065F46)
                    selected && mode == SurahStudyMode.MEMORIZATION_TEST -> Color(0xFFD97706)
                    else -> Color.Transparent
                },
                animationSpec = tween(220),
                label = "surah_seg_bg"
            )
            val txtColor by animateColorAsState(
                targetValue = if (selected) Color(0xFFFFFDF6) else palette.secondaryText,
                animationSpec = tween(220),
                label = "surah_seg_txt"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .then(
                        if (selected) {
                            Modifier.border(
                                1.dp,
                                Color(0xFFFDE68A).copy(alpha = 0.72f),
                                RoundedCornerShape(14.dp)
                            )
                        } else Modifier
                    )
                    .clickable(role = Role.Tab) { onSelectMode(mode) }
                    .testTag(tag),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuranPlayback3DIcon(
                        type = if (mode == SurahStudyMode.RECITATION) QuranPlaybackIconType.AUDIO_WAVE
                        else QuranPlaybackIconType.QUIZ_PUZZLE,
                        tint = if (selected) Color(0xFFFEF08A) else palette.royalEmerald,
                        size = 18.dp
                    )
                    Text(
                        text = title,
                        fontFamily = tajawal,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = txtColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SurahRecitationContent(
    surah: QuranSurah,
    audioState: QuranAudioPlayerState,
    isMemoryMaskEnabled: Boolean,
    revealedAyahNumbers: Set<Int>,
    palette: QuranOasisPalette,
    onToggleMemoryMask: () -> Unit,
    onAyahTap: (Int, QuranAyah) -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onStartQuiz: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val listState = rememberLazyListState()

    // تمرير تلقائي سلس إلى الآية النشطة عند التشغيل المتتابع أو التنقّل
    LaunchedEffect(audioState.currentAyahIndex, surah.surahNumber) {
        val headerOffset = if (surah.showBasmalahHeader) 1 else 0
        val targetItem = (audioState.currentAyahIndex + headerOffset).coerceAtLeast(0)
        runCatching {
            listState.animateScrollToItem(index = targetItem, scrollOffset = -40)
        }
    }

    val mushafPaperColor = if (palette.isDark) Color(0xFF0C241E) else Color(0xFFFFFDF5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // بطاقة المصحف الرقمي الفخمة بإطار ذهبي مزدوج مرسوم بـ Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = palette.royalEmerald.copy(alpha = 0.18f)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(mushafPaperColor)
        ) {
            // الإطار الذهبي المزدوج الرفيع
            QuranMushafDoubleGoldBorderOverlay(
                isDarkMode = palette.isDark,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // الشريط التفاعلي داخل المصحف: هُدهُد (LISTENING أثناء التشغيل) + زر العين 3D لاختبار الذاكرة السريع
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
                        HudhudMascot3D(
                            mood = if (audioState.isPlaying) HudhudMood.LISTENING else HudhudMood.IDLE,
                            isDarkMode = palette.isDark,
                            size = 48.dp
                        )
                        Column {
                            Text(
                                text = when {
                                    audioState.isPlaying && audioState.repeatCount > 1 ->
                                        "تلاوة الآية ${QuranSurahsCatalog.toArabicIndicDigits(audioState.currentAyahIndex + 1)} (تكرار ${QuranSurahsCatalog.toArabicIndicDigits(audioState.currentRepeatIteration)}/${QuranSurahsCatalog.toArabicIndicDigits(audioState.repeatCount)})"
                                    audioState.isPlaying ->
                                        "هُدهُد يستمع معك للآية ${QuranSurahsCatalog.toArabicIndicDigits(audioState.currentAyahIndex + 1)}"
                                    isMemoryMaskEnabled ->
                                        "وضع التسميع الذاتي: انقر على أي آية لكشفها"
                                    else ->
                                        "انقر على أي آية للتظليل والتلاوة"
                                },
                                fontFamily = tajawal,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (audioState.isPlaying) palette.royalEmerald else palette.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // زر عين 3D — ميزة «اختبار الذاكرة السريع»
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isMemoryMaskEnabled) {
                            Color(0xFFD97706)
                        } else if (palette.isDark) {
                            Color(0xFF153E34)
                        } else {
                            Color(0xFFECF7F2)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isMemoryMaskEnabled) Color(0xFFFEF08A) else palette.calmTurquoise.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button, onClick = onToggleMemoryMask)
                            .testTag("surah_memory_mask_toggle_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            QuranEyeToggle3DIcon(
                                isHidden = isMemoryMaskEnabled,
                                tint = if (isMemoryMaskEnabled) Color(0xFFFFFBEB) else palette.royalEmerald,
                                size = 18.dp
                            )
                            Text(
                                text = if (isMemoryMaskEnabled) "إظهار" else "اختبار الذاكرة",
                                fontFamily = tajawal,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isMemoryMaskEnabled) Color(0xFFFFFBEB) else palette.royalEmerald
                            )
                        }
                    }
                }

                // رسالة هادئة لطيفة عند عدم تنزيل حزمة الصوت البشرية بعد (بدون أي انهيار وبدون TTS)
                AnimatedVisibility(
                    visible = audioState.audioMissingHint,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quran_audio_missing_hint_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (palette.isDark) Color(0xFF282414) else Color(0xFFFEF7E0),
                        border = BorderStroke(1.dp, Color(0xFFF5B731).copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranPlayback3DIcon(
                                type = QuranPlaybackIconType.AUDIO_WAVE,
                                tint = Color(0xFFD97706),
                                size = 18.dp
                            )
                            Text(
                                text = "ملفات التلاوة ستتوفر بعد تنزيل حزمة الصوت، يمكنك القراءة والتدرّب الآن",
                                fontFamily = tajawal,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // قائمة الآيات المريحة بصرياً بخط كبير وتباعد أسطر سخي (lineHeight = 44.sp)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (surah.showBasmalahHeader) {
                        item(key = "basmalah_header") {
                            BasmalahOrnamentalBanner(palette = palette)
                        }
                    }

                    itemsIndexed(
                        items = surah.ayat,
                        key = { _, ayah -> ayah.number }
                    ) { index, ayah ->
                        val isActive = index == audioState.currentAyahIndex
                        val isVeiled = isMemoryMaskEnabled && ayah.number !in revealedAyahNumbers
                        MushafAyahRowCard(
                            ayah = ayah,
                            isActive = isActive,
                            isPlaying = isActive && audioState.isPlaying,
                            isVeiled = isVeiled,
                            palette = palette,
                            onClick = { onAyahTap(index, ayah) }
                        )
                    }
                }
            }
        }

        // شريط التحكّم السفلي الـ 3D العائم
        SurahFloatingControlBar3D(
            audioState = audioState,
            palette = palette,
            onPrevious = onPrevious,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onCycleRepeat = onCycleRepeat,
            onStartQuiz = onStartQuiz
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BasmalahOrnamentalBanner(palette: QuranOasisPalette) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = QuranSurahsCatalog.BASMALAH_TEXT,
            fontFamily = tajawal,
            fontSize = 21.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (palette.isDark) Color(0xFFFDE68A) else Color(0xFF065F46),
            textAlign = TextAlign.Center
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(8.dp)
        ) {
            val cy = this.size.height * 0.5f
            val gold = Color(0xFFF5B731).copy(alpha = 0.7f)
            drawLine(
                color = gold,
                start = Offset(0f, cy),
                end = Offset(this.size.width * 0.42f, cy),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFFD97706), radius = 3.dp.toPx(), center = Offset(this.size.width * 0.5f, cy))
            drawLine(
                color = gold,
                start = Offset(this.size.width * 0.58f, cy),
                end = Offset(this.size.width, cy),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun MushafAyahRowCard(
    ayah: QuranAyah,
    isActive: Boolean,
    isPlaying: Boolean,
    isVeiled: Boolean,
    palette: QuranOasisPalette,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val shape = RoundedCornerShape(18.dp)

    val bgColor by animateColorAsState(
        targetValue = when {
            isActive && palette.isDark -> Color(0xFF143F34)
            isActive -> Color(0xFFECFDF5)
            palette.isDark -> Color(0xFF102C25)
            else -> Color(0xFFFFFEFA)
        },
        animationSpec = tween(250),
        label = "ayah_row_bg"
    )

    val borderBrush = if (isActive) {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF10B981), Color(0xFFF5B731), Color(0xFF0F766E))
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                palette.cardBorder.copy(alpha = 0.6f),
                palette.cardBorder.copy(alpha = 0.6f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isActive) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        ambientColor = Color(0xFFF5B731).copy(alpha = 0.32f),
                        spotColor = Color(0xFF10B981).copy(alpha = 0.25f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (isActive) 1.8.dp else 0.9.dp,
                brush = borderBrush,
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("mushaf_ayah_row_${ayah.number}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // نص الآية أو الغطاء الضبابي اللطيف في وضع اختبار الذاكرة السريع
            Box(modifier = Modifier.weight(1f)) {
                if (isVeiled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (palette.isDark) {
                                        listOf(Color(0xFF194B3F), Color(0xFF12362D))
                                    } else {
                                        listOf(Color(0xFFE9F4EE), Color(0xFFFEF7DC))
                                    }
                                )
                            )
                            .border(
                                1.dp,
                                palette.softGold.copy(alpha = 0.55f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranEyeToggle3DIcon(
                                isHidden = false,
                                tint = palette.royalEmerald,
                                size = 18.dp
                            )
                            Text(
                                text = "انقر لكشف الآية ${QuranSurahsCatalog.toArabicIndicDigits(ayah.number)} ومراجعة حفظك",
                                fontFamily = tajawal,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.secondaryText
                            )
                        }
                    }
                } else {
                    Text(
                        text = ayah.text,
                        fontFamily = tajawal,
                        fontSize = 23.sp,
                        lineHeight = 44.sp,
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                        color = if (isActive && !palette.isDark) Color(0xFF044232) else palette.primaryText,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // فاصل الآية الدائري الذهبي المرسوم بـ Canvas مع الرقم العربي المشرقي
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QuranAyahEndMedallion3D(
                    ayahNumber = ayah.number,
                    isActive = isActive,
                    isDarkMode = palette.isDark,
                    size = 38.dp
                )
                if (isPlaying) {
                    QuranPlayback3DIcon(
                        type = QuranPlaybackIconType.AUDIO_WAVE,
                        tint = Color(0xFFF5B731),
                        size = 14.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun SurahFloatingControlBar3D(
    audioState: QuranAudioPlayerState,
    palette: QuranOasisPalette,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onStartQuiz: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val barShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = barShape,
                ambientColor = palette.royalEmerald.copy(alpha = 0.25f)
            )
            .testTag("surah_floating_control_bar"),
        shape = barShape,
        color = if (palette.isDark) Color(0xFF0E2E26) else Color(0xFFFFFFFF),
        border = BorderStroke(1.3.dp, palette.softGold.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // زر مكرّر الحفظ (1× -> 3× -> 5×)
            CompactControlPill3D(
                palette = palette,
                contentDesc = "مكرّر الحفظ",
                testTagName = "surah_repeat_btn",
                onClick = onCycleRepeat
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    QuranPlayback3DIcon(
                        type = QuranPlaybackIconType.REPEAT,
                        tint = if (audioState.repeatCount > 1) Color(0xFFD97706) else palette.royalEmerald,
                        size = 16.dp
                    )
                    Text(
                        text = "${QuranSurahsCatalog.toArabicIndicDigits(audioState.repeatCount)}×",
                        fontFamily = tajawal,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (audioState.repeatCount > 1) Color(0xFFD97706) else palette.primaryText
                    )
                }
            }

            // السابق + زر التشغيل الدائري البارز 3D + التالي
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallCircleControl3D(
                    icon = QuranPlaybackIconType.PREVIOUS,
                    contentDesc = "الآية السابقة",
                    palette = palette,
                    testTagName = "surah_prev_ayah_btn",
                    onClick = onPrevious
                )

                PlayPauseCircle3DButton(
                    isPlaying = audioState.isPlaying,
                    onClick = onTogglePlay
                )

                SmallCircleControl3D(
                    icon = QuranPlaybackIconType.NEXT,
                    contentDesc = "الآية التالية",
                    palette = palette,
                    testTagName = "surah_next_ayah_btn",
                    onClick = onNext
                )
            }

            // زر «اختبر حفظك» 3D
            val quizInteraction = remember { MutableInteractionSource() }
            val quizPressed by quizInteraction.collectIsPressedAsState()
            val quizScale by animateFloatAsState(
                targetValue = if (quizPressed) 0.94f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "bottom_quiz_scale"
            )
            val quizOffsetY by animateDpAsState(
                targetValue = if (quizPressed) 2.5.dp else 0.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "bottom_quiz_offset"
            )
            val pillShape = RoundedCornerShape(15.dp)
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .graphicsLayer {
                        scaleX = quizScale
                        scaleY = quizScale
                    }
                    .testTag("surah_bottom_quiz_btn")
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(top = 3.dp)
                        .clip(pillShape)
                        .background(Color(0xFF92400E))
                )
                Row(
                    modifier = Modifier
                        .height(41.dp)
                        .offset(y = quizOffsetY)
                        .clip(pillShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.65f), pillShape)
                        .clickable(
                            interactionSource = quizInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onStartQuiz
                        )
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuranPlayback3DIcon(
                        type = QuranPlaybackIconType.QUIZ_PUZZLE,
                        tint = Color(0xFF451A03),
                        size = 16.dp
                    )
                    Text(
                        text = "اختبر",
                        fontFamily = tajawal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF451A03)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactControlPill3D(
    palette: QuranOasisPalette,
    contentDesc: String,
    testTagName: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.subtleSurfacePill,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .semantics { contentDescription = contentDesc }
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTagName)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun SmallCircleControl3D(
    icon: QuranPlaybackIconType,
    contentDesc: String,
    palette: QuranOasisPalette,
    testTagName: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "small_ctrl_scale"
    )

    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(palette.subtleSurfacePill)
            .border(1.1.dp, palette.cardBorder, CircleShape)
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        QuranPlayback3DIcon(
            type = icon,
            tint = palette.royalEmerald,
            size = 19.dp
        )
    }
}

@Composable
private fun PlayPauseCircle3DButton(
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "play_3d_scale"
    )
    val pressY by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "play_3d_offset"
    )

    Box(
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = if (isPlaying) "إيقاف التلاوة" else "تشغيل التلاوة" }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("surah_play_pause_3d_btn"),
        contentAlignment = Alignment.Center
    ) {
        // الحافة السفلية 3D الزمردية-الذهبية
        Box(
            modifier = Modifier
                .size(54.dp)
                .offset(y = 3.dp)
                .clip(CircleShape)
                .background(Color(0xFF03372A))
        )
        Box(
            modifier = Modifier
                .size(54.dp)
                .offset(y = pressY)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF10B981), Color(0xFF065F46), Color(0xFF044A37))
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFEF08A), Color(0xFFF5B731))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            QuranPlayback3DIcon(
                type = if (isPlaying) QuranPlaybackIconType.PAUSE else QuranPlaybackIconType.PLAY,
                tint = Color(0xFFFFFDF6),
                size = 24.dp
            )
        }
    }
}
