package com.example.quranoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArabicFontLoader
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * شاشة المحطة الثالثة «أخلاقي الجميلة»:
 * - 10 مواقف تربوية تفاعلية من حياة الطالب في المدرسة والبيت.
 * - ترويسة علوية بزر الرجوع 3D وعنوان «أخلاقي الجميلة» وشريط تقدّم (من 10 مواقف).
 * - بطاقة موقف 3D بمشهد فيكتور Canvas + نص الموقف + زر استماع 3D + شخصية هُدهُد المتفاعلة حيّاً.
 * - بطاقتا خيارين 3D بحافة سفلية وحركة Spring:
 *   * الصحيح: إطار زمردي-ذهبي مضيء + قفز هُدهُد HAPPY + قصاصات نجوم + بطاقة الحكمة التربوية + حفظ النجوم في أبطال الصف.
 *   * الخاطئ: اهتزاز Spring أفقي لطيف + هُدهُد ENCOURAGING وتوجيه تربوي حنون بدون إحباط.
 * - عند إتمام المواقف العشرة: شاشة تهنئة فخمة بـ «وسام الأخلاق الجميلة» وإجمالي النجوم المكتسبة.
 */
@Composable
fun DailyEtiquetteScreen(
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
    val tajawal = ArabicFontLoader.cachedFontFamily
    val situations = DailyEtiquetteCatalog.situations

    val revision by QuranOasisProgressStore.progressRevision.collectAsState()
    val progressState = remember(schoolCode, studentId, revision) {
        QuranOasisProgressStore.loadProgress(context, schoolCode, studentId)
    }

    val spokenPlayer = remember(context) { QuranSpokenAudioPlayer(context.applicationContext) }
    val audioState by spokenPlayer.state.collectAsState()

    DisposableEffect(spokenPlayer) {
        onDispose { spokenPlayer.release() }
    }

    // يبدأ تلقائياً من أول موقف غير منجز إن وُجد، وإلا من الأول
    val initialIndex = remember {
        val firstUnfinished = situations.indexOfFirst { it.id !in progressState.completedManners }
        if (firstUnfinished >= 0) firstUnfinished else 0
    }
    var currentIndex by remember { mutableIntStateOf(initialIndex) }
    var showGrandMedalScreen by remember { mutableStateOf(false) }

    var solvedCurrent by remember(currentIndex) { mutableStateOf(false) }
    var newlyAwardedCurrent by remember(currentIndex) { mutableStateOf(false) }
    var wrongChoiceId by remember(currentIndex) { mutableStateOf<String?>(null) }
    var wrongPulseId by remember(currentIndex) { mutableIntStateOf(0) }
    var hudhudMood by remember(currentIndex) { mutableStateOf(HudhudMood.IDLE) }
    var hudhudHintText by remember(currentIndex) {
        mutableStateOf("اقرأ الموقف بتركيز واختر التصرّف الأجمل يا بطل!")
    }

    val stepRowState = rememberLazyListState()
    val currentSituation = situations[currentIndex.coerceIn(0, situations.lastIndex)]
    val completedCount = progressState.completedMannersCount

    LaunchedEffect(currentIndex) {
        spokenPlayer.stop()
        runCatching { stepRowState.animateScrollToItem(currentIndex) }
    }

    val progressFraction by animateFloatAsState(
        targetValue = (completedCount.toFloat() / situations.size.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "etiquette_progress_bar"
    )

    val effectiveHudhudMood = when {
        solvedCurrent -> HudhudMood.HAPPY
        audioState.isSpeaking && hudhudMood == HudhudMood.IDLE -> HudhudMood.LISTENING
        else -> hudhudMood
    }

    QuranOasisThemeWrapper(isDarkMode = isDarkMode) { palette ->
        QuranGeometricBackground(isDarkMode = isDarkMode) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (showGrandMedalScreen) {
                    EtiquetteGrandMedalCompletionView(
                        completedCount = completedCount,
                        totalSituations = situations.size,
                        totalQuranStars = progressState.totalStars,
                        palette = palette,
                        onReviewAgain = {
                            showGrandMedalScreen = false
                            currentIndex = 0
                        },
                        onBackToOasis = {
                            spokenPlayer.stop()
                            onBack()
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .testTag("daily_etiquette_screen"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // الترويسة العلوية وشريط التقدّم (من 10 مواقف)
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
                                    testTagName = "daily_etiquette_back_btn"
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "أخلاقي الجميلة",
                                        fontFamily = tajawal,
                                        fontSize = 19.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.primaryText,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "١٠ مواقف تربوية تفاعلية من حياتنا اليومية",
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
                                            text = "${QuranSurahsCatalog.toArabicIndicDigits(completedCount)} / ${QuranSurahsCatalog.toArabicIndicDigits(situations.size)}",
                                            fontFamily = tajawal,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(CircleShape)
                                    .background(if (palette.isDark) Color(0xFF0A211C) else Color(0xFFE3F2EC))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFraction.coerceAtLeast(if (completedCount > 0) 0.08f else 0f))
                                        .height(9.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(Color(0xFFD97706), Color(0xFFF5B731), Color(0xFF10B981))
                                            )
                                        )
                                )
                            }

                            // شريط دوائر المواقف العشرة للتنقل السريع
                            LazyRow(
                                state = stepRowState,
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(items = situations, key = { _, item -> item.id }) { idx, item ->
                                    val isCurrent = idx == currentIndex
                                    val isCompleted = item.id in progressState.completedManners
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = when {
                                            isCurrent -> Color(0xFFD97706)
                                            isCompleted && palette.isDark -> Color(0xFF144236)
                                            isCompleted -> Color(0xFFECFDF5)
                                            palette.isDark -> Color(0xFF102E27)
                                            else -> Color(0xFFFFFFFF)
                                        },
                                        border = BorderStroke(
                                            width = if (isCurrent || isCompleted) 1.3.dp else 0.9.dp,
                                            color = when {
                                                isCurrent -> Color(0xFFFEF08A)
                                                isCompleted -> Color(0xFF10B981)
                                                else -> palette.cardBorder
                                            }
                                        ),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(role = Role.Tab) { currentIndex = idx }
                                            .testTag("etiquette_step_chip_${item.orderNumber}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isCompleted) {
                                                QuranMasteredSeal3DIcon(size = 16.dp)
                                            }
                                            Text(
                                                text = "موقف ${QuranSurahsCatalog.toArabicIndicDigits(item.orderNumber)}",
                                                fontFamily = tajawal,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isCurrent) Color(0xFFFFFDF6) else palette.primaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // محتوى الموقف التربوي الحالي
                        AnimatedContent(
                            targetState = currentSituation,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 620.dp),
                            transitionSpec = {
                                fadeIn(tween(240)).togetherWith(fadeOut(tween(180)))
                            },
                            label = "etiquette_situation_switch"
                        ) { situation ->
                            val isStorySpeaking =
                                audioState.isSpeaking && audioState.activeSpeechKey == "story_${situation.id}"
                            val isAlreadyCompleted = situation.id in progressState.completedManners

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // بطاقة الموقف 3D: مشهد فيكتور + نص الموقف + زر استماع + شخصية هُدهُد
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(
                                            elevation = 10.dp,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = palette.royalEmerald.copy(alpha = 0.20f)
                                        ),
                                    shape = RoundedCornerShape(26.dp),
                                    color = palette.cardSurfaceElevated,
                                    border = BorderStroke(
                                        width = 1.4.dp,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color(0xFFF5B731), palette.calmTurquoise)
                                        )
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFF065F46),
                                                border = BorderStroke(1.dp, Color(0xFFF5B731))
                                            ) {
                                                Text(
                                                    text = situation.valueTitle,
                                                    fontFamily = tajawal,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFFFEF9C3),
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                                )
                                            }

                                            // زر استماع 3D لقراءة الموقف بصوت المعلمة
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(Color(0xFF14B8A6), Color(0xFF065F46))
                                                        )
                                                    )
                                                    .border(1.2.dp, Color(0xFFFEF08A), CircleShape)
                                                    .semantics { contentDescription = "استمع للموقف التربوي" }
                                                    .clickable(role = Role.Button) {
                                                        spokenPlayer.speak(
                                                            text = situation.storyText,
                                                            speechKey = "story_${situation.id}"
                                                        )
                                                    }
                                                    .testTag("etiquette_listen_story_btn_${situation.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                QuranSpeakerWave3DIcon(
                                                    isAnimating = isStorySpeaking,
                                                    tint = Color(0xFFFFFDF6),
                                                    size = 21.dp
                                                )
                                            }
                                        }

                                        // المشهد الفيكتوري 3D بجانب شخصية هُدهُد المتفاعلة حيّاً
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = if (palette.isDark) {
                                                            listOf(Color(0xFF0A2A23), Color(0xFF123F35))
                                                        } else {
                                                            listOf(Color(0xFFECFDF5), Color(0xFFFFFBEB))
                                                        }
                                                    )
                                                )
                                                .border(1.dp, palette.softGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            EtiquetteSceneIllustration3D(
                                                sceneType = situation.sceneType,
                                                isDarkMode = palette.isDark,
                                                modifier = Modifier.size(106.dp)
                                            )
                                            HudhudMascot3D(
                                                mood = effectiveHudhudMood,
                                                isDarkMode = palette.isDark,
                                                size = 94.dp
                                            )
                                        }

                                        // نص قصة الموقف المشكّل بوضوح
                                        Text(
                                            text = situation.storyText,
                                            fontFamily = tajawal,
                                            fontSize = 18.sp,
                                            lineHeight = 32.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.primaryText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        // تلميح هُدهُد التفاعلي اللطيف
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = when (hudhudMood) {
                                                HudhudMood.ENCOURAGING -> if (palette.isDark) Color(0xFF3A2812) else Color(0xFFFEF3C7)
                                                HudhudMood.HAPPY -> if (palette.isDark) Color(0xFF103F30) else Color(0xFFECFDF5)
                                                else -> palette.subtleSurfacePill
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                when (hudhudMood) {
                                                    HudhudMood.ENCOURAGING -> Color(0xFFF59E0B)
                                                    HudhudMood.HAPPY -> Color(0xFF10B981)
                                                    else -> palette.cardBorder
                                                }
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (isAlreadyCompleted && !solvedCurrent) {
                                                    QuranMasteredSeal3DIcon(size = 18.dp)
                                                }
                                                Text(
                                                    text = hudhudHintText,
                                                    fontFamily = tajawal,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.primaryText,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }

                                // بطاقتا الخيارين الـ 3D العريضتان
                                situation.choices.forEach { choice ->
                                    val isRightSolved = solvedCurrent && choice.isCorrect
                                    val shakeTrigger = if (wrongChoiceId == choice.id) wrongPulseId else 0

                                    EtiquetteChoiceCard3D(
                                        choice = choice,
                                        isHighlightedCorrect = isRightSolved,
                                        isLockedAfterSolve = solvedCurrent && !choice.isCorrect,
                                        shakeTrigger = shakeTrigger,
                                        palette = palette,
                                        onClick = {
                                            if (solvedCurrent) return@EtiquetteChoiceCard3D
                                            if (choice.isCorrect) {
                                                solvedCurrent = true
                                                hudhudMood = HudhudMood.HAPPY
                                                hudhudHintText = "أحسنت يا بطل! اختيار رائع يليق بأخلاقك الجميلة!"
                                                val awarded = QuranOasisProgressStore.awardUniqueProgress(
                                                    context = context,
                                                    schoolCode = schoolCode,
                                                    studentId = studentId,
                                                    studentName = studentName,
                                                    studentGrade = studentGrade,
                                                    rewardKey = "manner_${situation.id}",
                                                    stars = DailyEtiquetteCatalog.STARS_PER_MANNER,
                                                    mannerId = situation.id,
                                                    isStudentParticipant = isStudentParticipant
                                                )
                                                newlyAwardedCurrent = awarded
                                                spokenPlayer.speak(
                                                    text = QuranOasisSpokenCatalog.PRAISE_ETIQUETTE_RIGHT,
                                                    speechKey = "praise_${situation.id}"
                                                )
                                            } else {
                                                wrongChoiceId = choice.id
                                                wrongPulseId += 1
                                                hudhudMood = HudhudMood.ENCOURAGING
                                                hudhudHintText = QuranOasisSpokenCatalog.HINT_ETIQUETTE_TRY_AGAIN
                                                spokenPlayer.speak(
                                                    text = QuranOasisSpokenCatalog.HINT_ETIQUETTE_TRY_AGAIN,
                                                    speechKey = "hint_${situation.id}"
                                                )
                                            }
                                        }
                                    )
                                }

                                // بطاقة «أحسنت يا بطل!» مع الحكمة التربوية وزر «الموقف التالي»
                                AnimatedVisibility(
                                    visible = solvedCurrent,
                                    enter = fadeIn(tween(240)) + expandVertically(),
                                    exit = fadeOut(tween(180)) + shrinkVertically()
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("etiquette_wisdom_success_card"),
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (palette.isDark) Color(0xFF103F31) else Color(0xFFECFDF5),
                                        border = BorderStroke(1.6.dp, Color(0xFFF5B731))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                                    QuranMasteredSeal3DIcon(size = 26.dp)
                                                    Text(
                                                        text = "أحسنت يا بطل!",
                                                        fontFamily = tajawal,
                                                        fontSize = 17.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF065F46)
                                                    )
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Color(0xFFF5B731).copy(alpha = 0.24f),
                                                    border = BorderStroke(1.dp, Color(0xFFD97706))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        QuranGoldenStar3DIcon(size = 15.dp)
                                                        Text(
                                                            text = if (newlyAwardedCurrent) "+٢ نجمتان" else "موقف منجز",
                                                            fontFamily = tajawal,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E)
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = situation.educationalWisdom,
                                                    fontFamily = tajawal,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 25.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.primaryText,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.royalEmerald)
                                                        .semantics { contentDescription = "استمع للحكمة التربوية" }
                                                        .clickable(role = Role.Button) {
                                                            spokenPlayer.speak(
                                                                text = situation.educationalWisdom,
                                                                speechKey = "wisdom_${situation.id}"
                                                            )
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    QuranSpeakerWave3DIcon(
                                                        isAnimating = audioState.isSpeaking &&
                                                            audioState.activeSpeechKey == "wisdom_${situation.id}",
                                                        tint = Color(0xFFFEF08A),
                                                        size = 19.dp
                                                    )
                                                }
                                            }

                                            // زر «الموقف التالي» أو «استلام وسام الأخلاق الجميلة»
                                            val allFinishedNow =
                                                QuranOasisProgressStore.loadProgress(context, schoolCode, studentId)
                                                    .completedMannersCount >= situations.size
                                            val isLastItem = currentIndex >= situations.lastIndex

                                            val nextBtnShape = RoundedCornerShape(16.dp)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                                    .testTag("etiquette_next_situation_btn")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .align(Alignment.BottomCenter)
                                                        .clip(nextBtnShape)
                                                        .background(Color(0xFF043B2E))
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .align(Alignment.TopCenter)
                                                        .clip(nextBtnShape)
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                colors = listOf(Color(0xFF065F46), Color(0xFF0F766E), Color(0xFF10B981))
                                                            )
                                                        )
                                                        .border(1.dp, Color(0xFFFEF08A).copy(alpha = 0.7f), nextBtnShape)
                                                        .clickable(role = Role.Button) {
                                                            if (isLastItem || allFinishedNow) {
                                                                showGrandMedalScreen = true
                                                                spokenPlayer.speak(
                                                                    text = QuranOasisSpokenCatalog.PRAISE_ALL_MANNERS_DONE,
                                                                    speechKey = "grand_medal_praise"
                                                                )
                                                            } else {
                                                                currentIndex += 1
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (isLastItem || allFinishedNow) {
                                                            "استلم وسام الأخلاق الجميلة!"
                                                        } else {
                                                            "الموقف التالي"
                                                        },
                                                        fontFamily = tajawal,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFFFFFDF6)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        }
                    }

                    // قصاصات النجوم الذهبية عند الإجابة الصحيحة
                    if (solvedCurrent) {
                        QuranCelebrationConfettiCanvas(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun EtiquetteChoiceCard3D(
    choice: EtiquetteChoice,
    isHighlightedCorrect: Boolean,
    isLockedAfterSolve: Boolean,
    shakeTrigger: Int,
    palette: QuranOasisPalette,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && !isLockedAfterSolve) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "etiquette_choice_scale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressed && !isLockedAfterSolve) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "etiquette_choice_offset"
    )

    val shakeX = remember { Animatable(0f) }
    var errorTint by remember { mutableStateOf(false) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            errorTint = true
            listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                shakeX.animateTo(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessHigh)
                )
            }
            delay(280L)
            errorTint = false
        }
    }

    val shape = RoundedCornerShape(20.dp)
    val lipColor = when {
        isHighlightedCorrect -> Color(0xFF044232)
        errorTint -> Color(0xFFB91C1C)
        palette.isDark -> Color(0xFF061E18)
        else -> Color(0xFFC3DCD0)
    }
    val surfaceBg = when {
        isHighlightedCorrect && palette.isDark -> Color(0xFF124637)
        isHighlightedCorrect -> Color(0xFFECFDF5)
        errorTint && palette.isDark -> Color(0xFF45191C)
        errorTint -> Color(0xFFFEF2F2)
        palette.isDark -> Color(0xFF12352C)
        else -> Color(0xFFFFFFFF)
    }
    val borderColor = when {
        isHighlightedCorrect -> Color(0xFFF5B731)
        errorTint -> Color(0xFFEF4444)
        palette.isDark -> Color(0xFF2B6153)
        else -> Color(0xFFD4E8DD)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeX.value.roundToInt(), 0) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (isLockedAfterSolve) 0.55f else 1f
            }
            .testTag("etiquette_choice_${choice.id}")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(lipColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .offset(y = pressOffsetY)
                .clip(shape)
                .background(surfaceBg)
                .border(
                    width = if (isHighlightedCorrect) 2.dp else 1.2.dp,
                    color = borderColor,
                    shape = shape
                )
                .clickable(
                    enabled = !isLockedAfterSolve,
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isHighlightedCorrect) {
                QuranMasteredSeal3DIcon(size = 28.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (errorTint) Color(0xFFFCA5A5) else palette.subtleSurfacePill)
                        .border(1.4.dp, borderColor, CircleShape)
                )
            }

            Text(
                text = choice.text,
                fontFamily = tajawal,
                fontSize = 16.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryText,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * شاشة التهنئة الفخمة بـ «وسام الأخلاق الجميلة» عند إتمام المواقف التربوية العشرة.
 */
@Composable
private fun EtiquetteGrandMedalCompletionView(
    completedCount: Int,
    totalSituations: Int,
    totalQuranStars: Int,
    palette: QuranOasisPalette,
    onReviewAgain: () -> Unit,
    onBackToOasis: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    var appear by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appear = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("etiquette_grand_medal_screen"),
        contentAlignment = Alignment.Center
    ) {
        QuranCelebrationConfettiCanvas(modifier = Modifier.fillMaxSize())

        AnimatedVisibility(
            visible = appear,
            enter = fadeIn(tween(260)) + scaleIn(
                initialScale = 0.86f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .widthIn(max = 440.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = Color(0xFFF5B731).copy(alpha = 0.35f)
                    ),
                shape = RoundedCornerShape(30.dp),
                color = palette.cardSurfaceElevated,
                border = BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFEF08A), Color(0xFFF5B731), Color(0xFF10B981))
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuranMannersMedalHeart3DIcon(size = 86.dp)
                        HudhudMascot3D(
                            mood = HudhudMood.HAPPY,
                            isDarkMode = palette.isDark,
                            size = 96.dp
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF065F46),
                        border = BorderStroke(1.2.dp, Color(0xFFF5B731))
                    ) {
                        Text(
                            text = "وسام الأخلاق الجميلة",
                            fontFamily = tajawal,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFEF08A),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }

                    Text(
                        text = "مبارك يا بطل الأخلاق الرفيعة!",
                        fontFamily = tajawal,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primaryText,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "أنجزت ${QuranSurahsCatalog.toArabicIndicDigits(completedCount)} من ${QuranSurahsCatalog.toArabicIndicDigits(totalSituations)} مواقف تربوية بنجاح، وأضفت نجومك إلى دوري أبطال الصف.",
                        fontFamily = tajawal,
                        fontSize = 14.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (palette.isDark) Color(0xFF143C32) else Color(0xFFFEF3C7),
                        border = BorderStroke(1.dp, Color(0xFFF5B731))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranGoldenStar3DIcon(size = 24.dp)
                            Text(
                                text = "إجمالي نجومك في الواحة: ${QuranSurahsCatalog.toArabicIndicDigits(totalQuranStars)} نجمة",
                                fontFamily = tajawal,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (palette.isDark) Color(0xFFFEF08A) else Color(0xFF92400E)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.subtleSurfacePill,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Button, onClick = onReviewAgain)
                                .testTag("etiquette_medal_review_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "إعادة المراجعة",
                                    fontFamily = tajawal,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.primaryText
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF065F46),
                            border = BorderStroke(1.2.dp, Color(0xFFF5B731)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Button, onClick = onBackToOasis)
                                .testTag("etiquette_medal_home_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "مدخل الواحة",
                                    fontFamily = tajawal,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFFDF6)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
