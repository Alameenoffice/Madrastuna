package com.example.englishoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private enum class LetterStudioTab {
    LEARN_AND_SPEAK,
    PRACTICE_WRITING
}

/**
 * شاشة «مختبر الحروف والأصوات» الكاملة:
 * 1) شبكة الحروف (AlphabetIslands): 5 مجموعات (A–E, F–J, K–O, P–T, U–Z) ومكعبات بارزة للحروف الـ 26 مع نجمة الإتقان.
 * 2) استوديو الحرف (LetterStudioScreen): وضعان «تعلّم وانطق» و«تدرّب على الكتابة» (بلا تمرير على لوحة الكتابة)
 *    مع التنقّل السلس (السابق / التالي) ومبدّل الكبير/الصغير ومحرّك الكتابة الموجّه بالنجمة.
 */
@Composable
fun EnglishPhonicsScreen(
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
    val context = LocalContext.current
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    val revision by EnglishOasisProgressStore.progressRevision.collectAsState()
    val progress = remember(effectiveSchool, effectiveStudent, revision) {
        EnglishOasisProgressStore.loadProgress(context, effectiveSchool, effectiveStudent)
    }

    var selectedGroup by remember { mutableStateOf(AlphabetGroup.A_E) }
    var activeLetterIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = activeLetterIndex != null) {
        speechPlayer.stop()
        activeLetterIndex = null
    }

    AnimatedContent(
        targetState = activeLetterIndex,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "english_phonics_subscreen"
    ) { letterIdx ->
        if (letterIdx == null) {
            AlphabetIslandsScreen(
                selectedGroup = selectedGroup,
                onSelectGroup = { selectedGroup = it },
                progress = progress,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                onToggleSound = onToggleSound,
                onSelectLetter = { letter ->
                    val idx = EnglishPhonicsCatalog.allLetters.indexOfFirst { it.id == letter.id }
                    if (idx >= 0) {
                        speechPlayer.speakNormal(letter.phonicsSpeechText, "letter_${letter.id.lowercase()}", letter.arabicSoundHint, "letter_ar_${letter.id.lowercase()}")
                        activeLetterIndex = idx
                    }
                },
                onBack = {
                    speechPlayer.stop()
                    onBack()
                }
            )
        } else {
            val letter = EnglishPhonicsCatalog.allLetters[letterIdx.coerceIn(0, EnglishPhonicsCatalog.allLetters.lastIndex)]
            LetterStudioScreen(
                letter = letter,
                letterIndex = letterIdx,
                totalLetters = EnglishPhonicsCatalog.allLetters.size,
                progress = progress,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = onToggleSound,
                onPrevLetter = {
                    speechPlayer.stop()
                    val prev = if (letterIdx > 0) letterIdx - 1 else EnglishPhonicsCatalog.allLetters.lastIndex
                    selectedGroup = EnglishPhonicsCatalog.allLetters[prev].group
                    activeLetterIndex = prev
                },
                onNextLetter = {
                    speechPlayer.stop()
                    val next = if (letterIdx < EnglishPhonicsCatalog.allLetters.lastIndex) letterIdx + 1 else 0
                    selectedGroup = EnglishPhonicsCatalog.allLetters[next].group
                    activeLetterIndex = next
                },
                onLetterTraced = { tracedLetter, isUpper ->
                    val formKey = "letter_form_${tracedLetter.id}_${if (isUpper) "U" else "L"}"
                    val earnedNewStar = EnglishOasisProgressStore.awardUniqueProgress(
                        context = context,
                        schoolCode = effectiveSchool,
                        studentId = effectiveStudent,
                        studentName = studentName,
                        studentGrade = studentGrade,
                        rewardKey = "letter_trace_${tracedLetter.id}",
                        stars = 1,
                        letterId = tracedLetter.id,
                        isStudentParticipant = isStudentParticipant
                    )
                    // حفظ إتقان الشكل الكبير والصغير بشكل مستقل لإظهار شارة الإتقان على كل منهما
                    EnglishOasisProgressStore.awardUniqueProgress(
                        context = context,
                        schoolCode = effectiveSchool,
                        studentId = effectiveStudent,
                        studentName = studentName,
                        studentGrade = studentGrade,
                        rewardKey = formKey,
                        stars = 0,
                        letterId = tracedLetter.id,
                        isStudentParticipant = isStudentParticipant
                    )
                    val praise = if (isUpper) {
                        "Great job! You wrote capital ${tracedLetter.uppercase}!"
                    } else {
                        "Awesome! You wrote small ${tracedLetter.uppercase}!"
                    }
                    speechPlayer.speakNormal(praise, "praise_${tracedLetter.id.lowercase()}")
                    earnedNewStar
                },
                onBackToGrid = {
                    speechPlayer.stop()
                    selectedGroup = letter.group
                    activeLetterIndex = null
                }
            )
        }
    }
}

// =================================================================================================
// 1. شاشة شبكة الحروف (AlphabetIslands)
// =================================================================================================

@Composable
private fun AlphabetIslandsScreen(
    selectedGroup: AlphabetGroup,
    onSelectGroup: (AlphabetGroup) -> Unit,
    progress: EnglishOasisProgressState,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onSelectLetter: (EnglishPhonicsLetter) -> Unit,
    onBack: () -> Unit
) {
    val palette = rememberEnglishOasisPalette(isDarkMode)
    val groupLetters = remember(selectedGroup) { EnglishPhonicsCatalog.lettersInGroup(selectedGroup) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(value = TextStyle(fontFamily = EnglishTajawalFont)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom))
                    )
                    .testTag("english_alphabet_islands_screen")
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
                    // الترويسة النيلية-البنفسجية الأنيقة مع عدّاد الإتقان
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF21175B),
                                        Color(0xFF3F2A9E),
                                        Color(0xFF5A40CC)
                                    )
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                EnglishBack3DButton(
                                    onClick = onBack,
                                    testTagValue = "english_phonics_grid_back_btn"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "مختبر الحروف والأصوات",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.5.sp,
                                        color = Color(0xFFFFFDF6),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "أتممت ${EnglishOasisProgressStore.toArabicIndicDigits(progress.masteredLettersCount)} من ٢٦ حرفاً",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF99F6E4),
                                        maxLines = 1
                                    )
                                }
                                EnglishSoundToggle3DButton(
                                    soundEnabled = soundEnabled,
                                    onClick = onToggleSound,
                                    testTagValue = "english_phonics_grid_sound_btn"
                                )
                            }

                            // شريط التقدّم اللامع
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.18f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.lettersProgress.coerceIn(0.05f, 1f))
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

                    // 5 تبويبات سهلة للمجموعات (A–E, F–J, K–O, P–T, U–Z) بترتيب LTR واضح
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            AlphabetGroup.entries.forEach { group ->
                                val isSelected = group == selectedGroup
                                val groupDoneCount = EnglishPhonicsCatalog
                                    .lettersInGroup(group)
                                    .count { it.id in progress.masteredLetters }
                                val allDone = groupDoneCount == EnglishPhonicsCatalog.lettersInGroup(group).size

                                Surface(
                                    onClick = { onSelectGroup(group) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) {
                                        Color(0xFF3F2A9E)
                                    } else {
                                        palette.surfaceCard
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            Color(0xFFFFD166)
                                        } else if (allDone) {
                                            Color(0xFF20C5B7)
                                        } else {
                                            palette.cardBorder
                                        }
                                    ),
                                    shadowElevation = if (isSelected) 5.dp else 1.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("alphabet_group_tab_${group.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = group.label,
                                            fontFamily = EnglishDisplayFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = if (isSelected) Color(0xFFFFFDF6) else palette.inkPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        if (allDone) {
                                            EnglishGoldenStar3DIcon(size = 11.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // شبكة مكعبات الحروف البارزة
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    ) {
                        items(groupLetters, key = { it.id }) { letter ->
                            val isMastered = letter.id in progress.masteredLetters
                            AlphabetLetterGridTile(
                                letter = letter,
                                isMastered = isMastered,
                                palette = palette,
                                onClick = { onSelectLetter(letter) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphabetLetterGridTile(
    letter: EnglishPhonicsLetter,
    isMastered: Boolean,
    palette: EnglishOasisPalette,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "letter_tile_scale_${letter.id}"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surfaceCard,
        shadowElevation = if (palette.isDark) 4.dp else 7.dp,
        border = BorderStroke(
            width = if (isMastered) 1.6.dp else 1.1.dp,
            color = if (isMastered) Color(0xFFFFD166) else palette.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = "حرف ${letter.uppercase} ${letter.lowercase}، ${letter.word} ${letter.arabicWord}"
            }
            .testTag("alphabet_letter_card_${letter.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            if (isMastered) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFD166).copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color(0xFFFFD166)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        EnglishGoldenStar3DIcon(size = 16.dp)
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // مكعب الحرف البارز + الحرف الصغير بوضوح بجانبه (LTR)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LetterCube3D(
                            letter = letter.uppercase.toString(),
                            color = letter.cubeColor,
                            textColor = letter.cubeTextColor,
                            size = 58.dp
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = letter.cubeColor.copy(alpha = if (palette.isDark) 0.26f else 0.14f),
                            border = BorderStroke(1.dp, letter.cubeColor.copy(alpha = 0.45f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = letter.lowercase.toString(),
                                    fontFamily = EnglishDisplayFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                    color = if (palette.isDark) Color.White else palette.indigoDeep
                                )
                            }
                        }
                    }
                }

                // الكلمة الإنكليزية (LTR) والترجمة العربية
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = letter.word,
                            fontFamily = EnglishDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = palette.inkPrimary,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = letter.arabicWord,
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = palette.inkSecondary,
                        maxLines = 1
                    )
                }

                // شارة الحالة السفلية
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isMastered) {
                        Color(0xFF20C5B7).copy(alpha = if (palette.isDark) 0.24f else 0.14f)
                    } else {
                        palette.indigoBright.copy(alpha = if (palette.isDark) 0.24f else 0.10f)
                    }
                ) {
                    Text(
                        text = if (isMastered) "تم الإتقان" else "انطق واكتب",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = if (isMastered) {
                            if (palette.isDark) Color(0xFF99F6E4) else Color(0xFF0E7490)
                        } else {
                            if (palette.isDark) Color(0xFFD9D0FF) else palette.indigoRoyal
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

// =================================================================================================
// 2. شاشة استوديو الحرف (LetterStudioScreen)
// =================================================================================================

@Composable
private fun LetterStudioScreen(
    letter: EnglishPhonicsLetter,
    letterIndex: Int,
    totalLetters: Int,
    progress: EnglishOasisProgressState,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    isSpeaking: Boolean,
    speechPlayer: EnglishSpeechPlayer,
    onToggleSound: () -> Unit,
    onPrevLetter: () -> Unit,
    onNextLetter: () -> Unit,
    onLetterTraced: (EnglishPhonicsLetter, Boolean) -> Boolean,
    onBackToGrid: () -> Unit
) {
    val palette = rememberEnglishOasisPalette(isDarkMode)
    var activeTab by remember { mutableStateOf(LetterStudioTab.LEARN_AND_SPEAK) }
    var isUppercaseMode by remember(letter.id) { mutableStateOf(true) }
    var tracingResetCounter by remember(letter.id, isUppercaseMode) { mutableIntStateOf(0) }
    var tracingDemoCounter by remember(letter.id, isUppercaseMode) { mutableIntStateOf(0) }
    var justCompletedMessage by remember(letter.id, isUppercaseMode) { mutableStateOf<String?>(null) }

    val isUpperDone = "letter_form_${letter.id}_U" in progress.awardedRewardKeys
    val isLowerDone = "letter_form_${letter.id}_L" in progress.awardedRewardKeys

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(value = TextStyle(fontFamily = EnglishTajawalFont)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom))
                    )
                    .testTag("english_letter_studio_screen")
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
                    // شريط الترويسة العلوي مع التنقل السريع (السابق / التالي)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF21175B),
                                        Color(0xFF3F2A9E),
                                        Color(0xFF5A40CC)
                                    )
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                EnglishBack3DButton(
                                    onClick = onBackToGrid,
                                    testTagValue = "english_studio_back_btn"
                                )

                                // مؤشر الحرف + زرّي السابق والتالي
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioNavPillButton(
                                        label = "السابق",
                                        onClick = onPrevLetter,
                                        testTagValue = "english_studio_prev_letter_btn"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color(0xFFFFD166).copy(alpha = 0.78f))
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "${letter.uppercase} ${letter.lowercase}",
                                                fontFamily = EnglishDisplayFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 18.sp,
                                                color = Color(0xFFFFFDF6),
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    StudioNavPillButton(
                                        label = "التالي",
                                        onClick = onNextLetter,
                                        testTagValue = "english_studio_next_letter_btn"
                                    )
                                }

                                EnglishSoundToggle3DButton(
                                    soundEnabled = soundEnabled,
                                    onClick = onToggleSound,
                                    testTagValue = "english_studio_sound_btn"
                                )
                            }

                            // مبدّل الوضعين: تعلّم وانطق | تدرّب على الكتابة
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF140D3B).copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StudioModeTabPill(
                                        title = "تعلّم وانطق",
                                        selected = activeTab == LetterStudioTab.LEARN_AND_SPEAK,
                                        testTagValue = "english_studio_tab_learn",
                                        onClick = { activeTab = LetterStudioTab.LEARN_AND_SPEAK },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StudioModeTabPill(
                                        title = "تدرّب على الكتابة",
                                        selected = activeTab == LetterStudioTab.PRACTICE_WRITING,
                                        testTagValue = "english_studio_tab_write",
                                        onClick = { activeTab = LetterStudioTab.PRACTICE_WRITING },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // محتوى التبويب النشط
                    if (activeTab == LetterStudioTab.LEARN_AND_SPEAK) {
                        LearnAndSpeakTabContent(
                            letter = letter,
                            letterPositionText = "${EnglishOasisProgressStore.toArabicIndicDigits(letterIndex + 1)} من ${EnglishOasisProgressStore.toArabicIndicDigits(totalLetters)}",
                            palette = palette,
                            isSpeaking = isSpeaking,
                            onSpeakLetterPhonics = {
                                speechPlayer.speakNormal(letter.phonicsSpeechText, "letter_${letter.id.lowercase()}", letter.arabicSoundHint, "letter_ar_${letter.id.lowercase()}")
                            },
                            onSpeakWordNormal = {
                                speechPlayer.speakNormal("${letter.word}. ${letter.sentence}", "word_${letter.id.lowercase()}", "${letter.arabicWord}. ${letter.arabicSentence}", "word_ar_${letter.id.lowercase()}")
                            },
                            onSpeakWordSlow = {
                                speechPlayer.speakSlow("${letter.word}. ${letter.sentence}", "word_${letter.id.lowercase()}", "${letter.arabicWord}. ${letter.arabicSentence}", "word_ar_${letter.id.lowercase()}")
                            },
                            onStartWriting = {
                                activeTab = LetterStudioTab.PRACTICE_WRITING
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        )
                    } else {
                        // تبويب «تدرّب على الكتابة» ثابت بدون verticalScroll لمنع أي تعارض مع تتبّع الإصبع
                        PracticeWritingFixedTabContent(
                            letter = letter,
                            isUppercaseMode = isUppercaseMode,
                            isUpperDone = isUpperDone,
                            isLowerDone = isLowerDone,
                            resetCounter = tracingResetCounter,
                            demoCounter = tracingDemoCounter,
                            justCompletedMessage = justCompletedMessage,
                            palette = palette,
                            onSelectCase = { upper ->
                                isUppercaseMode = upper
                                justCompletedMessage = null
                            },
                            onWatchDemo = {
                                justCompletedMessage = null
                                tracingDemoCounter += 1
                            },
                            onRetry = {
                                justCompletedMessage = null
                                tracingResetCounter += 1
                            },
                            onSpeakLetter = {
                                speechPlayer.speakNormal(letter.phonicsSpeechText, "letter_${letter.id.lowercase()}", letter.arabicSoundHint, "letter_ar_${letter.id.lowercase()}")
                            },
                            onTracingCompleted = {
                                val earned = onLetterTraced(letter, isUppercaseMode)
                                justCompletedMessage = if (earned) {
                                    "رائع! أتقنت الحرف ${if (isUppercaseMode) letter.uppercase else letter.lowercase} وحصلت على نجمة!"
                                } else {
                                    "ممتاز! كتبت الحرف ${if (isUppercaseMode) letter.uppercase else letter.lowercase} بدقة رائعة!"
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LearnAndSpeakTabContent(
    letter: EnglishPhonicsLetter,
    letterPositionText: String,
    palette: EnglishOasisPalette,
    isSpeaking: Boolean,
    onSpeakLetterPhonics: () -> Unit,
    onSpeakWordNormal: () -> Unit,
    onSpeakWordSlow: () -> Unit,
    onStartWriting: () -> Unit,
    modifier: Modifier = Modifier
) {
    var cubeBounceTick by remember(letter.id) { mutableIntStateOf(0) }
    var isBouncing by remember(letter.id) { mutableStateOf(false) }

    LaunchedEffect(cubeBounceTick) {
        if (cubeBounceTick > 0) {
            isBouncing = true
            delay(220)
            isBouncing = false
        }
    }

    val cubeScale by animateFloatAsState(
        targetValue = if (isBouncing) 1.13f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "learn_cube_bounce"
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1) بطاقة مكعب الحرف التفاعلي القابل للنقر (يقفز وينطق اسم الحرف وصوته)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surfaceCard,
            shadowElevation = if (palette.isDark) 4.dp else 8.dp,
            border = BorderStroke(1.2.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = letter.cubeColor.copy(alpha = if (palette.isDark) 0.25f else 0.14f)
                    ) {
                        Text(
                            text = "اضغط على المكعب لسماع الصوت",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = if (palette.isDark) Color(0xFFFFFDF6) else palette.indigoRoyal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = letterPositionText,
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = palette.inkSecondary
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                cubeBounceTick += 1
                                onSpeakLetterPhonics()
                            }
                            .padding(vertical = 4.dp)
                            .testTag("english_studio_interactive_cube")
                    ) {
                        LetterCube3D(
                            letter = letter.uppercase.toString(),
                            color = letter.cubeColor,
                            textColor = letter.cubeTextColor,
                            size = 96.dp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = cubeScale
                                scaleY = cubeScale
                            }
                        )

                        LetterCube3D(
                            letter = letter.lowercase.toString(),
                            color = palette.indigoBright,
                            textColor = Color.White,
                            size = 76.dp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = cubeScale
                                scaleY = cubeScale
                            }
                        )
                    }
                }

                // تلميح النطق الصوتي بالعربية
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (palette.isDark) palette.surfaceElevated else Color(0xFFF3F0FF),
                    border = BorderStroke(1.dp, palette.indigoBright.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = letter.arabicSoundHint,
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // 2) بطاقة الكلمة المصوّرة بـ Canvas مع الجملة والترجمة العربية وزري استمع / بطيء
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surfaceCard,
            shadowElevation = if (palette.isDark) 4.dp else 8.dp,
            border = BorderStroke(1.2.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // مشهد الرسم الفيكتور الملوّن للكلمة بدون إيموجي
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (palette.isDark) palette.surfaceElevated else Color(0xFFF6F4FF),
                        border = BorderStroke(1.dp, letter.cubeColor.copy(alpha = 0.35f)),
                        modifier = Modifier.size(112.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            EnglishWordVectorIllustration(
                                letterId = letter.id,
                                size = 96.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = letter.word,
                                fontFamily = EnglishDisplayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                color = if (palette.isDark) Color(0xFFFFEE99) else palette.indigoDeep,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = letter.arabicWord,
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = palette.mintDeep
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (palette.isDark) palette.indigoRoyal.copy(alpha = 0.36f) else Color(0xFFF3F0FF),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = letter.sentence,
                                        fontFamily = EnglishDisplayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Text(
                                    text = letter.arabicSentence,
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                }

                // زرا الاستماع: استمع (نطق عادي) و بطيء (نطق بطيء للترديد)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onSpeakWordNormal,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF20C5B7),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("english_studio_speak_normal_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
                        ) {
                            EnglishSpeakerPlay3DIcon(size = 18.dp, tint = Color(0xFF0E2A36))
                            Text(
                                text = if (isSpeaking) "جارٍ النطق..." else "استمع",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = Color(0xFF0E2A36)
                            )
                        }
                    }

                    Surface(
                        onClick = onSpeakWordSlow,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFD166),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("english_studio_speak_slow_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
                        ) {
                            EnglishSpeakerPlay3DIcon(size = 17.dp, tint = Color(0xFF21175B))
                            Text(
                                text = "بطيء",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = Color(0xFF21175B)
                            )
                        }
                    }
                }
            }
        }

        // 3) زر الانتقال المباشر لتدريب الكتابة
        Surface(
            onClick = onStartWriting,
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF3F2A9E), Color(0xFF5A40CC)))
                )
                .border(1.2.dp, Color(0xFFFFD166).copy(alpha = 0.78f), RoundedCornerShape(22.dp))
                .testTag("english_studio_go_to_write_btn")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "جرّب كتابة الحرف",
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = Color(0xFFFFFDF6)
                )
                StudioLeftArrowCanvasIcon(tint = Color(0xFFFFD166), size = 18.dp)
            }
        }
    }
}

@Composable
private fun PracticeWritingFixedTabContent(
    letter: EnglishPhonicsLetter,
    isUppercaseMode: Boolean,
    isUpperDone: Boolean,
    isLowerDone: Boolean,
    resetCounter: Int,
    demoCounter: Int,
    justCompletedMessage: String?,
    palette: EnglishOasisPalette,
    onSelectCase: (Boolean) -> Unit,
    onWatchDemo: () -> Unit,
    onRetry: () -> Unit,
    onSpeakLetter: () -> Unit,
    onTracingCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStrokeSpec = remember(letter.id, isUppercaseMode) {
        EnglishLetterStrokes.specFor(letter.uppercase, isUppercase = isUppercaseMode)
    }

    // عمود ثابت تماماً (بدون verticalScroll) حتى لا يتعارض سحب الإصبع على لوحة الكتابة مع أي تمرير
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // مبدّل الحرف الكبير (A) | الحرف الصغير (a) مع شارة الإتقان لكل منهما
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CaseSwitchPillCard(
                label = "الحرف الكبير (${letter.uppercase})",
                isSelected = isUppercaseMode,
                isMastered = isUpperDone,
                palette = palette,
                testTagValue = "english_write_case_upper",
                onClick = { onSelectCase(true) },
                modifier = Modifier.weight(1f)
            )
            CaseSwitchPillCard(
                label = "الحرف الصغير (${letter.lowercase})",
                isSelected = !isUppercaseMode,
                isMastered = isLowerDone,
                palette = palette,
                testTagValue = "english_write_case_lower",
                onClick = { onSelectCase(false) },
                modifier = Modifier.weight(1f)
            )
        }

        // شريط الإرشاد أو التهنئة السريع
        AnimatedVisibility(
            visible = justCompletedMessage != null,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF20C5B7).copy(alpha = if (palette.isDark) 0.24f else 0.16f),
                border = BorderStroke(1.2.dp, Color(0xFF20C5B7)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PipoParrot3D(mood = PipoMood.CELEBRATING, isDarkMode = palette.isDark, size = 38.dp)
                    Text(
                        text = justCompletedMessage.orEmpty(),
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    EnglishGoldenStar3DIcon(size = 22.dp)
                }
            }
        }

        if (justCompletedMessage == null) {
            Text(
                text = "المس النجمة الذهبية واسحبها على المسار المرقّم لكتابة الحرف",
                fontFamily = EnglishTajawalFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                color = palette.inkSecondary,
                textAlign = TextAlign.Center
            )
        }

        // لوحة الكتابة الموجّهة بالنجمة على الأسطر الأربعة بمساحة كبيرة ومريحة
        EnglishLetterTracingBoard(
            strokeSpec = activeStrokeSpec,
            accentColor = letter.cubeColor,
            isDarkMode = palette.isDark,
            resetTrigger = resetCounter,
            demoTrigger = demoCounter,
            onCompleted = onTracingCompleted,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // أزرار التحكم السفلية: شاهد كيف يُكتب | إعادة المحاولة | سماع الحرف
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onWatchDemo,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFFD166),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .testTag("english_write_watch_demo_btn")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    WatchPlayCanvasIcon(tint = Color(0xFF21175B), size = 16.dp)
                    Text(
                        text = "شاهد كيف يُكتب",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color(0xFF21175B),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                onClick = onRetry,
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceCard,
                border = BorderStroke(1.2.dp, palette.indigoBright.copy(alpha = 0.42f)),
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .testTag("english_write_retry_btn")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                ) {
                    RetryCircularCanvasIcon(tint = palette.inkPrimary, size = 16.dp)
                    Text(
                        text = "إعادة المحاولة",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                onClick = onSpeakLetter,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF20C5B7),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("english_write_speak_btn")
                    .semantics { contentDescription = "استمع لنطق الحرف ${letter.uppercase}" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    EnglishSpeakerPlay3DIcon(size = 20.dp, tint = Color(0xFF0E2A36))
                }
            }
        }
    }
}

@Composable
private fun StudioNavPillButton(
    label: String,
    onClick: () -> Unit,
    testTagValue: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = Modifier
            .height(40.dp)
            .testTag(testTagValue)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = EnglishTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp,
                color = Color(0xFFFFFDF6),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun StudioModeTabPill(
    title: String,
    selected: Boolean,
    testTagValue: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) Color(0xFFFFD166) else Color.Transparent,
        modifier = modifier
            .height(42.dp)
            .testTag(testTagValue)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                fontFamily = EnglishTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
                color = if (selected) Color(0xFF21175B) else Color(0xFFE0DCFF),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CaseSwitchPillCard(
    label: String,
    isSelected: Boolean,
    isMastered: Boolean,
    palette: EnglishOasisPalette,
    testTagValue: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) Color(0xFF3F2A9E) else palette.surfaceCard,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) Color(0xFFFFD166) else palette.cardBorder
        ),
        shadowElevation = if (isSelected) 4.dp else 1.dp,
        modifier = modifier
            .height(48.dp)
            .testTag(testTagValue)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Text(
                text = label,
                fontFamily = EnglishTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = if (isSelected) Color(0xFFFFFDF6) else palette.inkPrimary,
                maxLines = 1,
                softWrap = false
            )
            if (isMastered) {
                EnglishGoldenStar3DIcon(size = 15.dp)
            }
        }
    }
}

@Composable
private fun StudioLeftArrowCanvasIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawLine(tint, Offset(w * 0.82f, h * 0.50f), Offset(w * 0.22f, h * 0.50f), 2.4.dp.toPx(), StrokeCap.Round)
        val head = Path().apply {
            moveTo(w * 0.44f, h * 0.24f)
            lineTo(w * 0.18f, h * 0.50f)
            lineTo(w * 0.44f, h * 0.76f)
        }
        drawPath(head, color = tint, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun WatchPlayCanvasIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val tri = Path().apply {
            moveTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.84f)
            close()
        }
        drawPath(tri, color = tint)
    }
}

@Composable
private fun RetryCircularCanvasIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawArc(
            color = tint,
            startAngle = -50f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
        val head = Path().apply {
            moveTo(w * 0.64f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.28f)
            lineTo(w * 0.58f, h * 0.34f)
        }
        drawPath(head, color = tint, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
