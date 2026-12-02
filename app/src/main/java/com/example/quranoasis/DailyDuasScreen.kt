package com.example.quranoasis

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * شاشة المحطة الثانية «أدعيتي اليومية»:
 * - ترويسة علوية بزر الرجوع 3D وعنوان «أدعيتي اليومية» وشريط تقدّم للأدعية المتقَنة من 12.
 * - شريط شارات مصغّر في الأعلى للتنقل السريع بين الأدعية الـ 12.
 * - بطاقات تفاعلية عبر HorizontalPager تضم مشهداً 3D بـ Canvas، نص الدعاء المشكّل، زر الاستماع 3D بموجات نابضة،
 *   صندوق المعنى المبسّط مع زر استماع صغير، وزر «حفظتُ الدعاء» الذي يحفظ الإتقان والنجوم في أبطال الصف.
 */
@Composable
fun DailyDuasScreen(
    schoolCode: String,
    studentId: String,
    studentName: String,
    studentGrade: String,
    isStudentParticipant: Boolean,
    isDarkMode: Boolean,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tajawal = ArabicFontLoader.cachedFontFamily

    val duas = DailyDuasCatalog.duas
    val revision by QuranOasisProgressStore.progressRevision.collectAsState()
    val progressState = remember(schoolCode, studentId, revision) {
        QuranOasisProgressStore.loadProgress(context, schoolCode, studentId)
    }

    val spokenPlayer = remember(context) { QuranSpokenAudioPlayer(context.applicationContext) }
    val audioState by spokenPlayer.state.collectAsState()

    DisposableEffect(spokenPlayer) {
        onDispose { spokenPlayer.release() }
    }

    val pagerState = rememberPagerState(pageCount = { duas.size })
    val chipListState = rememberLazyListState()

    var celebrationActive by remember { mutableStateOf(false) }
    var celebrationStarNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pagerState.currentPage) {
        spokenPlayer.stop()
        runCatching { chipListState.animateScrollToItem(pagerState.currentPage) }
    }

    LaunchedEffect(celebrationActive) {
        if (celebrationActive) {
            delay(2300L)
            celebrationActive = false
            celebrationStarNotice = null
        }
    }

    val masteredCount = progressState.masteredDuasCount
    val progressFraction by animateFloatAsState(
        targetValue = (masteredCount.toFloat() / duas.size.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "duas_progress_bar"
    )

    QuranOasisThemeWrapper(isDarkMode = isDarkMode) { palette ->
        QuranGeometricBackground(isDarkMode = isDarkMode) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .testTag("daily_duas_screen"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // الترويسة العلوية + شريط التقدّم + شريط شارات التبديل السريع
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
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
                                    spokenPlayer.stop()
                                    onBack()
                                },
                                testTagName = "daily_duas_back_btn"
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "أدعيتي اليومية",
                                    fontFamily = tajawal,
                                    fontSize = 19.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.primaryText,
                                    maxLines = 1
                                )
                                Text(
                                    text = "١٢ دعاءً يومياً مصوّراً بصوت واضح",
                                    fontFamily = tajawal,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.secondaryText,
                                    maxLines = 1
                                )
                            }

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
                                    QuranGoldenStar3DIcon(size = 17.dp)
                                    Text(
                                        text = "${QuranSurahsCatalog.toArabicIndicDigits(masteredCount)} / ${QuranSurahsCatalog.toArabicIndicDigits(duas.size)}",
                                        fontFamily = tajawal,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E)
                                    )
                                }
                            }
                        }

                        // شريط التقدّم العام للأدعية
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp)
                                .clip(CircleShape)
                                .background(if (palette.isDark) Color(0xFF0A211C) else Color(0xFFE3F2EC))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction.coerceAtLeast(if (masteredCount > 0) 0.08f else 0f))
                                    .height(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(Color(0xFF0F766E), Color(0xFF14B8A6), Color(0xFFF5B731))
                                        )
                                    )
                            )
                        }

                        // شريط شارات مصغّر للتبديل السريع بين الأدعية الـ 12
                        LazyRow(
                            state = chipListState,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(items = duas, key = { _, item -> item.id }) { idx, item ->
                                val isSelected = pagerState.currentPage == idx
                                val isDone = item.id in progressState.masteredDuas
                                DuaQuickJumpChip(
                                    label = item.shortChipLabel,
                                    orderNumber = item.orderNumber,
                                    selected = isSelected,
                                    mastered = isDone,
                                    palette = palette,
                                    onClick = {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                                )
                            }
                        }
                    }

                    // رسالة احتفالية لطيفة أو تنبيه هادئ للصوت إن لم تُنزّل ملفات الصوت بعد
                    AnimatedVisibility(
                        visible = celebrationStarNotice != null || audioState.audioMissingNotice,
                        enter = fadeIn(tween(200)) + expandVertically(),
                        exit = fadeOut(tween(180)) + shrinkVertically()
                    ) {
                        val isCelebration = celebrationStarNotice != null
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                                .padding(horizontal = 18.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCelebration) {
                                if (palette.isDark) Color(0xFF124132) else Color(0xFFECFDF5)
                            } else {
                                if (palette.isDark) Color(0xFF282414) else Color(0xFFFEF7E0)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isCelebration) Color(0xFF10B981) else Color(0xFFF5B731).copy(alpha = 0.7f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isCelebration) {
                                    QuranGoldenStar3DIcon(size = 18.dp)
                                } else {
                                    QuranSpeakerWave3DIcon(
                                        isAnimating = audioState.isSpeaking,
                                        tint = Color(0xFFD97706),
                                        size = 18.dp
                                    )
                                }
                                Text(
                                    text = celebrationStarNotice
                                        ?: "ملفات النطق ستعمل تلقائياً فور إضافة حزمة الصوت، يمكنك القراءة والحفظ الآن",
                                    fontFamily = tajawal,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCelebration) palette.royalEmerald
                                    else if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E)
                                )
                            }
                        }
                    }

                    // عرض بطاقات الأدعية عبر HorizontalPager التفاعلي السلس
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 620.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        pageSpacing = 14.dp
                    ) { pageIndex ->
                        val dua = duas[pageIndex]
                        val isMastered = dua.id in progressState.masteredDuas
                        val isDuaAudioPlaying = audioState.isSpeaking && audioState.activeSpeechKey == "dua_${dua.id}"
                        val isMeaningAudioPlaying = audioState.isSpeaking && audioState.activeSpeechKey == "meaning_${dua.id}"

                        DailyDuaPagerCard3D(
                            dua = dua,
                            isMastered = isMastered,
                            isDuaAudioPlaying = isDuaAudioPlaying,
                            isMeaningAudioPlaying = isMeaningAudioPlaying,
                            isCelebrating = celebrationActive && pagerState.currentPage == pageIndex,
                            palette = palette,
                            onListenDua = {
                                spokenPlayer.speak(text = dua.duaText, speechKey = "dua_${dua.id}")
                            },
                            onListenMeaning = {
                                spokenPlayer.speak(text = dua.simpleMeaning, speechKey = "meaning_${dua.id}")
                            },
                            onMarkMastered = {
                                val awarded = QuranOasisProgressStore.awardUniqueProgress(
                                    context = context,
                                    schoolCode = schoolCode,
                                    studentId = studentId,
                                    studentName = studentName,
                                    studentGrade = studentGrade,
                                    rewardKey = "dua_${dua.id}",
                                    stars = DailyDuasCatalog.STARS_PER_DUA,
                                    duaId = dua.id,
                                    isStudentParticipant = isStudentParticipant
                                )
                                celebrationActive = true
                                celebrationStarNotice = if (awarded) {
                                    "ما شاء الله! أُضيفت +${QuranSurahsCatalog.toArabicIndicDigits(DailyDuasCatalog.STARS_PER_DUA)} نجمتان إلى رصيدك في أبطال الصف!"
                                } else {
                                    "رائع يا بطل! هذا الدعاء الجميل محفوظ في سجلّك الذهبي"
                                }
                                spokenPlayer.speak(
                                    text = QuranOasisSpokenCatalog.PRAISE_DUA_MASTERED,
                                    speechKey = "praise_dua_${dua.id}"
                                )
                            }
                        )
                    }

                    // الشريط السفلي: زر السابق + مؤشر الصفحات + زر التالي
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DuaNavAction3DButton(
                            label = "السابق",
                            enabled = pagerState.currentPage > 0,
                            palette = palette,
                            testTagName = "daily_duas_prev_btn",
                            onClick = {
                                if (pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                }
                            }
                        )

                        // مؤشّر الصفحات النقطي
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            duas.forEachIndexed { idx, item ->
                                val active = idx == pagerState.currentPage
                                val done = item.id in progressState.masteredDuas
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 20.dp else 7.dp,
                                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                                    label = "dua_dot_w"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .size(width = dotWidth, height = 7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> Color(0xFFF5B731)
                                                done -> Color(0xFF10B981)
                                                palette.isDark -> Color(0xFF1E4C40)
                                                else -> Color(0xFFCDE3D8)
                                            }
                                        )
                                )
                            }
                        }

                        DuaNavAction3DButton(
                            label = "التالي",
                            enabled = pagerState.currentPage < duas.lastIndex,
                            palette = palette,
                            testTagName = "daily_duas_next_btn",
                            onClick = {
                                if (pagerState.currentPage < duas.lastIndex) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                            }
                        )
                    }
                }

                // قصاصات نجوم ذهبية لحظة إتقان الدعاء
                if (celebrationActive) {
                    QuranCelebrationConfettiCanvas(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun DuaQuickJumpChip(
    label: String,
    orderNumber: Int,
    selected: Boolean,
    mastered: Boolean,
    palette: QuranOasisPalette,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val bg by animateColorAsState(
        targetValue = when {
            selected -> Color(0xFF0F766E)
            mastered && palette.isDark -> Color(0xFF164336)
            mastered -> Color(0xFFFEF7DC)
            palette.isDark -> Color(0xFF102E27)
            else -> Color(0xFFFFFFFF)
        },
        animationSpec = tween(200),
        label = "dua_chip_bg"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = if (selected || mastered) 1.3.dp else 0.9.dp,
            color = when {
                selected -> Color(0xFFF5B731)
                mastered -> Color(0xFFD97706).copy(alpha = 0.7f)
                else -> palette.cardBorder
            }
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag("dua_quick_chip_$orderNumber")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (mastered) {
                QuranMasteredSeal3DIcon(size = 16.dp)
            } else {
                Text(
                    text = QuranSurahsCatalog.toArabicIndicDigits(orderNumber),
                    fontFamily = tajawal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) Color(0xFFFEF08A) else palette.warmGold
                )
            }
            Text(
                text = label,
                fontFamily = tajawal,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color(0xFFFFFDF6) else palette.primaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DailyDuaPagerCard3D(
    dua: DailyDuaItem,
    isMastered: Boolean,
    isDuaAudioPlaying: Boolean,
    isMeaningAudioPlaying: Boolean,
    isCelebrating: Boolean,
    palette: QuranOasisPalette,
    onListenDua: () -> Unit,
    onListenMeaning: () -> Unit,
    onMarkMastered: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val shape = RoundedCornerShape(28.dp)

    val hudhudMood = when {
        isCelebrating -> HudhudMood.HAPPY
        isDuaAudioPlaying || isMeaningAudioPlaying -> HudhudMood.LISTENING
        else -> HudhudMood.IDLE
    }

    val masterInteraction = remember { MutableInteractionSource() }
    val masterPressed by masterInteraction.collectIsPressedAsState()
    val masterScale by animateFloatAsState(
        targetValue = if (masterPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dua_master_btn_scale"
    )
    val masterOffsetY by animateDpAsState(
        targetValue = if (masterPressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dua_master_btn_offset"
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = palette.royalEmerald.copy(alpha = 0.22f)
            )
            .testTag("daily_dua_card_${dua.id}"),
        shape = shape,
        color = palette.cardSurfaceElevated,
        border = BorderStroke(
            width = if (isMastered) 2.dp else 1.3.dp,
            brush = Brush.verticalGradient(
                colors = if (isMastered) {
                    listOf(Color(0xFFFEF08A), Color(0xFFF5B731), Color(0xFF10B981))
                } else {
                    listOf(palette.softGold.copy(alpha = 0.7f), palette.calmTurquoise.copy(alpha = 0.55f))
                }
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // الجزء العلوي: المشهد الفيكتوري 3D + شارة الإتقان الذهبية + شخصية هُدهُد المصغّرة
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (palette.isDark) {
                                listOf(Color(0xFF0A2A23), Color(0xFF123F35))
                            } else {
                                listOf(Color(0xFFECFDF5), Color(0xFFFFFBEB))
                            }
                        )
                    )
                    .border(1.dp, palette.softGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            ) {
                DuaSceneIllustration3D(
                    sceneType = dua.sceneType,
                    isDarkMode = palette.isDark,
                    modifier = Modifier
                        .size(134.dp)
                        .align(Alignment.Center)
                )

                // شخصية هُدهُد المصغّرة تتفاعل مع الاستماع والحفظ
                HudhudMascot3D(
                    mood = hudhudMood,
                    isDarkMode = palette.isDark,
                    size = 64.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 4.dp)
                )

                // شارة الرقم أو وسام الإتقان الذهبي في الأعلى
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isMastered) Color(0xFF065F46) else palette.cardSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color(0xFFF5B731)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isMastered) {
                            QuranMasteredSeal3DIcon(size = 18.dp)
                            Text(
                                text = "محفوظ بإتقان",
                                fontFamily = tajawal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFEF08A)
                            )
                        } else {
                            Text(
                                text = "دعاء ${QuranSurahsCatalog.toArabicIndicDigits(dua.orderNumber)}",
                                fontFamily = tajawal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.royalEmerald
                            )
                        }
                    }
                }
            }

            // عنوان الدعاء داخل كبسولة زمردية-ذهبية
            Surface(
                shape = RoundedCornerShape(50),
                color = if (palette.isDark) Color(0xFF144236) else Color(0xFF065F46),
                border = BorderStroke(1.2.dp, Color(0xFFF5B731))
            ) {
                Text(
                    text = dua.title,
                    fontFamily = tajawal,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFEF9C3),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
            }

            // نص الدعاء المشكّل بخط كبير وتباعد أسطر مريح
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (palette.isDark) Color(0xFF0B241E) else Color(0xFFFFFDF5))
                    .border(1.2.dp, palette.softGold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = dua.duaText,
                    fontFamily = tajawal,
                    fontSize = 21.5.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText,
                    textAlign = TextAlign.Center
                )
            }

            // زر الاستماع 3D البارز بأيقونة سماعة 3D وموجات صوتية نابضة
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("dua_listen_btn_${dua.id}")
            ) {
                val btnShape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .clip(btnShape)
                        .background(Color(0xFF064E3B))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.TopCenter)
                        .clip(btnShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isDuaAudioPlaying) {
                                    listOf(Color(0xFF0D9488), Color(0xFF10B981), Color(0xFF0F766E))
                                } else {
                                    listOf(Color(0xFF0F766E), Color(0xFF0D9488))
                                }
                            )
                        )
                        .border(1.1.dp, Color(0xFFFEF08A).copy(alpha = 0.7f), btnShape)
                        .clickable(role = Role.Button, onClick = onListenDua)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    QuranSpeakerWave3DIcon(
                        isAnimating = isDuaAudioPlaying,
                        tint = Color(0xFFFEF08A),
                        size = 22.dp
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = if (isDuaAudioPlaying) "جارٍ الاستماع للدعاء..." else "استمع إلى الدعاء وردّده",
                        fontFamily = tajawal,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFFDF6)
                    )
                }
            }

            // صندوق «معنى الدعاء ببساطة» مع زر استماع صغير للمعنى
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (palette.isDark) Color(0xFF13362D) else Color(0xFFF3FAF6),
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "معنى الدعاء ببساطة:",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.warmGold
                        )
                        Text(
                            text = dua.simpleMeaning,
                            fontFamily = tajawal,
                            fontSize = 13.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (palette.isDark) Color(0xFF194B3E) else Color(0xFFDCF5EA))
                            .border(1.dp, palette.calmTurquoise.copy(alpha = 0.6f), CircleShape)
                            .semantics { contentDescription = "استمع لمعنى الدعاء" }
                            .clickable(role = Role.Button, onClick = onListenMeaning)
                            .testTag("dua_listen_meaning_btn_${dua.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        QuranSpeakerWave3DIcon(
                            isAnimating = isMeaningAudioPlaying,
                            tint = palette.royalEmerald,
                            size = 20.dp
                        )
                    }
                }
            }

            // زر «حفظتُ الدعاء» الـ 3D
            val saveShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = masterScale
                        scaleY = masterScale
                    }
                    .testTag("dua_mark_mastered_btn_${dua.id}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .align(Alignment.BottomCenter)
                        .clip(saveShape)
                        .background(if (isMastered) Color(0xFF044232) else Color(0xFF92400E))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .align(Alignment.TopCenter)
                        .offset(y = masterOffsetY)
                        .clip(saveShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isMastered) {
                                    listOf(Color(0xFF059669), Color(0xFF065F46))
                                } else {
                                    listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706))
                                }
                            )
                        )
                        .border(1.2.dp, Color.White.copy(alpha = 0.65f), saveShape)
                        .clickable(
                            interactionSource = masterInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onMarkMastered
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isMastered) {
                        QuranMasteredSeal3DIcon(size = 24.dp)
                    } else {
                        QuranGoldenStar3DIcon(size = 22.dp)
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (isMastered) "حفظتُ هذا الدعاء بنجاح!" else "حفظتُ الدعاء (+٢ نجمتان)",
                        fontFamily = tajawal,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isMastered) Color(0xFFFEF9C3) else Color(0xFF451A03)
                    )
                }
            }
        }
    }
}

@Composable
private fun DuaNavAction3DButton(
    label: String,
    enabled: Boolean,
    palette: QuranOasisPalette,
    testTagName: String,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) palette.royalEmerald else palette.subtleSurfacePill.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (enabled) Color(0xFFF5B731).copy(alpha = 0.75f) else palette.cardBorder.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(testTagName)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = tajawal,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) Color(0xFFFFFDF6) else palette.secondaryText.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
