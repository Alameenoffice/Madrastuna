package com.example.englishoasis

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class DailyTalkTab {
    DAILY_PHRASES,
    CHAT_WITH_PIPO
}

private data class DailyEnglishPhrase(
    val id: String,
    val english: String,
    val arabic: String,
    val usageContext: String,
    val pronunciationHint: String,
    val accentColor: Color
)

private data class PipoDialogueChoice(
    val english: String,
    val arabic: String,
    val isCorrect: Boolean
)

private data class PipoDialogueRound(
    val id: String,
    val sceneHintArabic: String,
    val pipoPromptEnglish: String,
    val pipoPromptArabic: String,
    val pipoPraiseEnglish: String,
    val choices: List<PipoDialogueChoice>
)

private val DAILY_PHRASES_CATALOG: List<DailyEnglishPhrase> = listOf(
    DailyEnglishPhrase("phrase_1", "Hello!", "مرحباً!", "عند التحية", "هِيلُو", Color(0xFF20C5B7)),
    DailyEnglishPhrase("phrase_2", "Good morning!", "صباح الخير!", "في الصباح", "گُود مُورْنِنْگ", Color(0xFFF59E0B)),
    DailyEnglishPhrase("phrase_3", "How are you?", "كيف حالك؟", "للاطمئنان", "هَاو آر يُو", Color(0xFF5A40CC)),
    DailyEnglishPhrase("phrase_4", "I am fine, thank you!", "أنا بخير، شكراً لك!", "للردّ بلطف", "آي آم فَايْن ثَانْك يُو", Color(0xFF10B981)),
    DailyEnglishPhrase("phrase_5", "What is your name?", "ما اسمك؟", "عند التعارف", "وَت إِز يُور نِيم", Color(0xFF38BDF8)),
    DailyEnglishPhrase("phrase_6", "My name is Hero!", "اسمي بطل!", "للتعريف بالنفس", "مَاي نِيم إِز هِيرُو", Color(0xFFFF6B6B)),
    DailyEnglishPhrase("phrase_7", "Please!", "من فضلك!", "عند الطلب بأدب", "پْلِيز", Color(0xFF8B5CF6)),
    DailyEnglishPhrase("phrase_8", "Thank you!", "شكراً لك!", "عند الشكر", "ثَانْك يُو", Color(0xFFEC4899)),
    DailyEnglishPhrase("phrase_9", "Good job!", "أحسنت!", "للتشجيع", "گُود جُوب", Color(0xFFEAB308)),
    DailyEnglishPhrase("phrase_10", "Goodbye!", "مع السلامة!", "عند الوداع", "گُود بَاي", Color(0xFF2563EB))
)

private val PIPO_DIALOGUE_ROUNDS: List<PipoDialogueRound> = listOf(
    PipoDialogueRound(
        id = "round_1",
        sceneHintArabic = "بِيبو يبتسم لك في الصباح ويسألك عن حالك:",
        pipoPromptEnglish = "Good morning! How are you?",
        pipoPromptArabic = "صباح الخير! كيف حالك؟",
        pipoPraiseEnglish = "Awesome! So glad you are fine!",
        choices = listOf(
            PipoDialogueChoice("I am fine, thank you!", "أنا بخير، شكراً لك!", true),
            PipoDialogueChoice("Goodbye!", "مع السلامة!", false),
            PipoDialogueChoice("Please!", "من فضلك!", false)
        )
    ),
    PipoDialogueRound(
        id = "round_2",
        sceneHintArabic = "بِيبو يريد أن يتعرّف عليك أكثر:",
        pipoPromptEnglish = "What is your name?",
        pipoPromptArabic = "ما اسمك؟",
        pipoPraiseEnglish = "Well done! Nice to meet you!",
        choices = listOf(
            PipoDialogueChoice("Thank you!", "شكراً لك!", false),
            PipoDialogueChoice("My name is Hero!", "اسمي بطل!", true),
            PipoDialogueChoice("Good morning!", "صباح الخير!", false)
        )
    ),
    PipoDialogueRound(
        id = "round_3",
        sceneHintArabic = "بِيبو يقدّم لك هدية جميلة بمناسبة اجتهادك:",
        pipoPromptEnglish = "Here is a gift for you!",
        pipoPromptArabic = "هذه هدية لك!",
        pipoPraiseEnglish = "Awesome! You are so polite!",
        choices = listOf(
            PipoDialogueChoice("What is your name?", "ما اسمك؟", false),
            PipoDialogueChoice("Goodbye!", "مع السلامة!", false),
            PipoDialogueChoice("Thank you!", "شكراً لك!", true)
        )
    ),
    PipoDialogueRound(
        id = "round_4",
        sceneHintArabic = "انتهى وقت اللعب وبِيبو يلوّح لك مودّعاً:",
        pipoPromptEnglish = "See you tomorrow!",
        pipoPromptArabic = "أراك غداً!",
        pipoPraiseEnglish = "Well done! See you soon!",
        choices = listOf(
            PipoDialogueChoice("Goodbye!", "مع السلامة!", true),
            PipoDialogueChoice("How are you?", "كيف حالك؟", false),
            PipoDialogueChoice("Good morning!", "صباح الخير!", false)
        )
    ),
    PipoDialogueRound(
        id = "round_5",
        sceneHintArabic = "بِيبو يرحّب بك بحرارة عند دخولك الواحة:",
        pipoPromptEnglish = "Hello, my friend!",
        pipoPromptArabic = "مرحباً يا صديقي!",
        pipoPraiseEnglish = "Awesome! You are a super speaker!",
        choices = listOf(
            PipoDialogueChoice("Goodbye!", "مع السلامة!", false),
            PipoDialogueChoice("Hello!", "مرحباً!", true),
            PipoDialogueChoice("Please!", "من فضلك!", false)
        )
    )
)

/**
 * شاشة ركن «تحدّث مع بِيبو»:
 * - التبويب الأول: «العبارات اليومية» (10 عبارات أساسية بالصوت العادي والبطيء وزر «ردّدتها»).
 * - التبويب الثاني: «حاور بِيبو» (5 مواقف حوارية قصيرة ممتعة مع ردّ صوتي ومكافأة نجوم).
 */
@Composable
fun EnglishDailyTalkScreen(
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
    val palette = rememberEnglishOasisPalette(isDarkMode)
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    val revision by EnglishOasisProgressStore.progressRevision.collectAsState()
    val progress = remember(effectiveSchool, effectiveStudent, revision) {
        EnglishOasisProgressStore.loadProgress(context, effectiveSchool, effectiveStudent)
    }

    var activeTab by remember { mutableStateOf(DailyTalkTab.DAILY_PHRASES) }
    var pipoCelebrateTick by remember { mutableIntStateOf(0) }
    var pipoCheering by remember { mutableStateOf(false) }

    LaunchedEffect(pipoCelebrateTick) {
        if (pipoCelebrateTick > 0) {
            pipoCheering = true
            delay(1800)
            pipoCheering = false
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(value = TextStyle(fontFamily = EnglishTajawalFont)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom)))
                    .testTag("english_daily_talk_screen")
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
                    // الترويسة بتدرّج الواحة + عدّاد التقدّم + مبدّل التبويبين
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
                                    onClick = {
                                        speechPlayer.stop()
                                        onBack()
                                    },
                                    testTagValue = "english_talk_back_btn"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "تحدّث مع بِيبو",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.5.sp,
                                        color = Color(0xFFFFFDF6),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "أتممت ${EnglishOasisProgressStore.toArabicIndicDigits(progress.completedPhrasesCount)} من ١٠ عبارات",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF99F6E4)
                                    )
                                }
                                EnglishSoundToggle3DButton(
                                    soundEnabled = soundEnabled,
                                    onClick = onToggleSound,
                                    testTagValue = "english_talk_sound_btn"
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.18f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.phrasesProgress.coerceIn(0.05f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(listOf(Color(0xFF20C5B7), Color(0xFFFFD166)))
                                        )
                                )
                            }

                            // مبدّل التبويبين: العبارات اليومية | حاور بِيبو
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF140D3B).copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TalkModeTabPill(
                                        title = "العبارات اليومية",
                                        selected = activeTab == DailyTalkTab.DAILY_PHRASES,
                                        testTagValue = "english_talk_tab_phrases",
                                        onClick = { activeTab = DailyTalkTab.DAILY_PHRASES },
                                        modifier = Modifier.weight(1f)
                                    )
                                    TalkModeTabPill(
                                        title = "حاور بِيبو",
                                        selected = activeTab == DailyTalkTab.CHAT_WITH_PIPO,
                                        testTagValue = "english_talk_tab_dialogue",
                                        onClick = { activeTab = DailyTalkTab.CHAT_WITH_PIPO },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "english_talk_tab_transition",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                    ) { tab ->
                        when (tab) {
                            DailyTalkTab.DAILY_PHRASES -> DailyPhrasesListTab(
                                completedPhraseIds = progress.completedPhrases,
                                palette = palette,
                                isSpeaking = isSpeaking,
                                pipoCheering = pipoCheering,
                                onSpeakNormal = { phrase ->
                                    speechPlayer.speakNormal(phrase.english, "daily_${phrase.id}", phrase.arabic, "daily_ar_${phrase.id}")
                                },
                                onSpeakSlow = { phrase ->
                                    speechPlayer.speakSlow(phrase.english, "daily_${phrase.id}", phrase.arabic, "daily_ar_${phrase.id}")
                                },
                                onMarkRepeated = { phrase ->
                                    EnglishOasisProgressStore.awardUniqueProgress(
                                        context = context,
                                        schoolCode = effectiveSchool,
                                        studentId = effectiveStudent,
                                        studentName = studentName,
                                        studentGrade = studentGrade,
                                        rewardKey = "daily_phrase_${phrase.id}",
                                        stars = 1,
                                        phraseId = phrase.id,
                                        isStudentParticipant = isStudentParticipant
                                    )
                                    pipoCelebrateTick += 1
                                    speechPlayer.speakNormal("Good job! ${phrase.english}", "daily_praise_${phrase.id}")
                                }
                            )

                            DailyTalkTab.CHAT_WITH_PIPO -> ChatWithPipoInteractiveTab(
                                palette = palette,
                                isSpeaking = isSpeaking,
                                speechPlayer = speechPlayer,
                                onCompleteAllFiveRounds = {
                                    EnglishOasisProgressStore.awardUniqueProgress(
                                        context = context,
                                        schoolCode = effectiveSchool,
                                        studentId = effectiveStudent,
                                        studentName = studentName,
                                        studentGrade = studentGrade,
                                        rewardKey = "pipo_dialogue_5_rounds_bonus",
                                        stars = 3,
                                        addedGamePoints = 50,
                                        isStudentParticipant = isStudentParticipant
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyPhrasesListTab(
    completedPhraseIds: Set<String>,
    palette: EnglishOasisPalette,
    isSpeaking: Boolean,
    pipoCheering: Boolean,
    onSpeakNormal: (DailyEnglishPhrase) -> Unit,
    onSpeakSlow: (DailyEnglishPhrase) -> Unit,
    onMarkRepeated: (DailyEnglishPhrase) -> Unit
) {
    val pipoScale by animateFloatAsState(
        targetValue = if (pipoCheering) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "daily_phrases_pipo_bounce"
    )

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "pipo_header_banner") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surfaceCard,
                shadowElevation = if (palette.isDark) 4.dp else 6.dp,
                border = BorderStroke(1.2.dp, if (pipoCheering) Color(0xFF20C5B7) else palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PipoParrot3D(
                        mood = when {
                            pipoCheering -> PipoMood.CELEBRATING
                            isSpeaking -> PipoMood.SPEAKING
                            else -> PipoMood.IDLE
                        },
                        isDarkMode = palette.isDark,
                        size = 74.dp,
                        modifier = Modifier.graphicsLayer { scaleX = pipoScale; scaleY = pipoScale }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (pipoCheering) "أحسنت يا بطل! نطقك رائع!" else "استمع لكل عبارة وردّدها بصوتك الجميل",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "اضغط «ردّدتها» بعد الترديد لتحصل على نجمة فورية مع بِيبو",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }

        items(DAILY_PHRASES_CATALOG, key = { it.id }) { phrase ->
            val isDone = phrase.id in completedPhraseIds
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surfaceCard,
                shadowElevation = if (palette.isDark) 3.dp else 6.dp,
                border = BorderStroke(
                    width = if (isDone) 1.5.dp else 1.1.dp,
                    color = if (isDone) Color(0xFFFFD166) else palette.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_phrase_card_${phrase.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = phrase.accentColor.copy(alpha = if (palette.isDark) 0.26f else 0.14f),
                            border = BorderStroke(0.9.dp, phrase.accentColor.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = "متى نستخدمها: ${phrase.usageContext}",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = if (palette.isDark) Color(0xFFFFFDF6) else palette.indigoDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (isDone) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFFD166).copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, Color(0xFFFFD166))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    EnglishGoldenStar3DIcon(size = 13.dp)
                                    Text(
                                        text = "متقنة",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.5.sp,
                                        color = if (palette.isDark) Color(0xFFFFEE99) else Color(0xFF78350F)
                                    )
                                }
                            }
                        }
                    }

                    // العبارة الإنكليزية (LTR دقيق حتى لا تنقلب ! أو ?)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (palette.isDark) palette.surfaceElevated else Color(0xFFF5F2FF),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = phrase.english,
                                    fontFamily = EnglishDisplayFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp,
                                    color = if (palette.isDark) Color(0xFFFFEE99) else palette.indigoDeep,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                text = phrase.arabic,
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = palette.mintDeep,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "النطق: ${phrase.pronunciationHint}",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = palette.inkSecondary
                            )
                        }
                    }

                    // أزرار: استمع | بطيء | ردّدتها
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { onSpeakNormal(phrase) },
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF20C5B7),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("phrase_speak_normal_${phrase.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                            ) {
                                EnglishSpeakerPlay3DIcon(size = 15.dp, tint = Color(0xFF0E2A36))
                                Text(
                                    text = "استمع",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF0E2A36)
                                )
                            }
                        }

                        Surface(
                            onClick = { onSpeakSlow(phrase) },
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFFD166),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(46.dp)
                                .testTag("phrase_speak_slow_${phrase.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "بطيء",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF21175B)
                                )
                            }
                        }

                        Surface(
                            onClick = { onMarkRepeated(phrase) },
                            shape = RoundedCornerShape(50),
                            color = if (isDone) Color(0xFF3F2A9E) else Color(0xFF5A40CC),
                            border = BorderStroke(1.dp, Color(0xFFFFD166).copy(alpha = 0.72f)),
                            modifier = Modifier
                                .weight(1.05f)
                                .height(46.dp)
                                .testTag("phrase_repeat_done_${phrase.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                EnglishGoldenStar3DIcon(size = 14.dp)
                                Text(
                                    text = if (isDone) "أحسنت" else "ردّدتها",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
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

@Composable
private fun ChatWithPipoInteractiveTab(
    palette: EnglishOasisPalette,
    isSpeaking: Boolean,
    speechPlayer: EnglishSpeechPlayer,
    onCompleteAllFiveRounds: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var roundIndex by remember { mutableIntStateOf(0) }
    var isFinishedAll by remember { mutableStateOf(false) }
    var showTranslation by remember { mutableStateOf(false) }
    var roundSolved by remember { mutableStateOf(false) }
    var feedbackArabic by remember { mutableStateOf<String?>(null) }
    var wrongChoiceEnglish by remember { mutableStateOf<String?>(null) }
    var earnedDialogueBonus by remember { mutableStateOf(false) }

    val currentRound = PIPO_DIALOGUE_ROUNDS[roundIndex.coerceIn(0, PIPO_DIALOGUE_ROUNDS.lastIndex)]

    LaunchedEffect(roundIndex, isFinishedAll) {
        if (!isFinishedAll) {
            showTranslation = false
            roundSolved = false
            feedbackArabic = null
            wrongChoiceEnglish = null
            speechPlayer.speakNormal(currentRound.pipoPromptEnglish, "dialogue_${currentRound.id}", currentRound.pipoPromptArabic, "dialogue_ar_${currentRound.id}")
        }
    }

    val pipoJumpScale by animateFloatAsState(
        targetValue = if (roundSolved || isFinishedAll) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dialogue_pipo_jump"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // مؤشر الجولات الخمس
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PIPO_DIALOGUE_ROUNDS.indices.forEach { idx ->
                val done = isFinishedAll || idx < roundIndex || (idx == roundIndex && roundSolved)
                val active = !isFinishedAll && idx == roundIndex
                Box(
                    modifier = Modifier
                        .size(if (active) 30.dp else 24.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> Color(0xFF20C5B7)
                                active -> Color(0xFFFFD166)
                                else -> palette.indigoBright.copy(alpha = 0.22f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        EnglishGoldenStar3DIcon(size = 14.dp)
                    } else {
                        Text(
                            text = EnglishOasisProgressStore.toArabicIndicDigits(idx + 1),
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = if (active) Color(0xFF21175B) else palette.inkPrimary
                        )
                    }
                }
            }
        }

        if (isFinishedAll) {
            // شاشة احتفالية إتمام جميع الجولات الـ 5
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = palette.surfaceCard,
                shadowElevation = if (palette.isDark) 6.dp else 10.dp,
                border = BorderStroke(1.6.dp, Color(0xFFFFD166)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pipo_dialogue_victory_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EnglishGoldenStar3DIcon(size = 30.dp)
                        PipoParrot3D(
                            mood = PipoMood.CELEBRATING,
                            isDarkMode = palette.isDark,
                            size = 118.dp,
                            modifier = Modifier.graphicsLayer { scaleX = pipoJumpScale; scaleY = pipoJumpScale }
                        )
                        EnglishGoldenStar3DIcon(size = 30.dp)
                    }

                    Text(
                        text = "رائع يا بطل المحادثة!",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "أتممت جميع المواقف الحوارية الخمسة مع بِيبو وحصلت على نجوم إضافية!",
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.inkSecondary,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        onClick = {
                            isFinishedAll = false
                            roundIndex = 0
                        },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF20C5B7),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pipo_dialogue_replay_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "العب الحوار من جديد",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color(0xFF0E2A36)
                            )
                        }
                    }
                }
            }
        } else {
            // مشهد بِيبو وفقاعة الكلام التفاعلية
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = palette.surfaceCard,
                shadowElevation = if (palette.isDark) 5.dp else 8.dp,
                border = BorderStroke(1.3.dp, if (roundSolved) Color(0xFF20C5B7) else palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = currentRound.sceneHintArabic,
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = palette.inkSecondary,
                        textAlign = TextAlign.Center
                    )

                    PipoParrot3D(
                        mood = when {
                            roundSolved -> PipoMood.CELEBRATING
                            isSpeaking -> PipoMood.SPEAKING
                            else -> PipoMood.IDLE
                        },
                        isDarkMode = palette.isDark,
                        size = 108.dp,
                        modifier = Modifier.graphicsLayer { scaleX = pipoJumpScale; scaleY = pipoJumpScale }
                    )

                    // فقاعة كلام بِيبو بالإنكليزية (LTR)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF3F2A9E),
                        border = BorderStroke(1.2.dp, Color(0xFFFFD166).copy(alpha = 0.78f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = currentRound.pipoPromptEnglish,
                                    fontFamily = EnglishDisplayFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    color = Color(0xFFFFFDF6),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            AnimatedVisibility(visible = showTranslation || roundSolved) {
                                Text(
                                    text = currentRound.pipoPromptArabic,
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF99F6E4),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // زرا إعادة الاستماع والترجمة عند الحاجة
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                speechPlayer.speakNormal(currentRound.pipoPromptEnglish, "dialogue_${currentRound.id}", currentRound.pipoPromptArabic, "dialogue_ar_${currentRound.id}")
                            },
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF20C5B7),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("pipo_dialogue_replay_prompt_btn")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                EnglishSpeakerPlay3DIcon(size = 16.dp, tint = Color(0xFF0E2A36))
                                Text(
                                    text = "أعد الاستماع",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF0E2A36)
                                )
                            }
                        }

                        Surface(
                            onClick = { showTranslation = !showTranslation },
                            shape = RoundedCornerShape(50),
                            color = palette.indigoBright.copy(alpha = if (palette.isDark) 0.28f else 0.12f),
                            border = BorderStroke(1.dp, palette.indigoBright.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("pipo_dialogue_toggle_translate_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (showTranslation) "إخفاء الترجمة" else "أظهر الترجمة",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = if (palette.isDark) Color(0xFFE0DCFF) else palette.indigoRoyal
                                )
                            }
                        }
                    }
                }
            }

            // رسالة التغذية الراجعة الفورية
            AnimatedVisibility(
                visible = feedbackArabic != null,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut() + scaleOut(targetScale = 0.94f)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (roundSolved) {
                        Color(0xFF20C5B7).copy(alpha = if (palette.isDark) 0.26f else 0.16f)
                    } else {
                        Color(0xFFFF6B6B).copy(alpha = if (palette.isDark) 0.26f else 0.14f)
                    },
                    border = BorderStroke(1.2.dp, if (roundSolved) Color(0xFF20C5B7) else Color(0xFFFF6B6B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackArabic.orEmpty(),
                        fontFamily = EnglishTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            // خيارات الردّ الثلاثة المنطوقة
            Text(
                text = "اختر الردّ المناسب لتجيب بِيبو:",
                fontFamily = EnglishTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                color = palette.inkPrimary,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                currentRound.choices.forEachIndexed { idx, choice ->
                    val isWrongPicked = wrongChoiceEnglish == choice.english
                    val isCorrectPicked = roundSolved && choice.isCorrect

                    Surface(
                        onClick = {
                            if (roundSolved) return@Surface
                            if (choice.isCorrect) {
                                wrongChoiceEnglish = null
                                roundSolved = true
                                feedbackArabic = "أحسنت! ردّك صحيح ومهذّب!"
                                coroutineScope.launch {
                                    speechPlayer.speakNormal(choice.english, "dialogue_choice_${currentRound.id}_$idx", choice.arabic, "dialogue_choice_ar_${currentRound.id}_$idx")
                                    delay(1300)
                                    speechPlayer.speakNormal(currentRound.pipoPraiseEnglish, "dialogue_praise_${currentRound.id}")
                                }
                            } else {
                                wrongChoiceEnglish = choice.english
                                feedbackArabic = "جرّب خياراً آخر مناسباً يا بطل!"
                                speechPlayer.speakNormal("Try again!", "dialogue_try_again")
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            isCorrectPicked -> Color(0xFF20C5B7)
                            isWrongPicked -> Color(0xFFFF6B6B).copy(alpha = 0.20f)
                            else -> palette.surfaceCard
                        },
                        border = BorderStroke(
                            width = if (isCorrectPicked || isWrongPicked) 1.6.dp else 1.2.dp,
                            color = when {
                                isCorrectPicked -> Color(0xFFFFD166)
                                isWrongPicked -> Color(0xFFFF6B6B)
                                else -> palette.cardBorder
                            }
                        ),
                        shadowElevation = if (isCorrectPicked) 5.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pipo_dialogue_choice_${currentRound.id}_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EnglishSpeakerPlay3DIcon(
                                size = 18.dp,
                                tint = if (isCorrectPicked) Color(0xFF0E2A36) else palette.indigoBright
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = choice.english,
                                        fontFamily = EnglishDisplayFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp,
                                        color = if (isCorrectPicked) Color(0xFF0E2A36) else palette.inkPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (isCorrectPicked || showTranslation) {
                                    Text(
                                        text = choice.arabic,
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isCorrectPicked) Color(0xFF0E2A36).copy(alpha = 0.85f) else palette.inkSecondary
                                    )
                                }
                            }
                            if (isCorrectPicked) {
                                EnglishGoldenStar3DIcon(size = 20.dp)
                            }
                        }
                    }
                }
            }

            // زر الانتقال للجولة التالية أو إنهاء الجولات الخمس
            AnimatedVisibility(visible = roundSolved) {
                Surface(
                    onClick = {
                        if (roundIndex < PIPO_DIALOGUE_ROUNDS.lastIndex) {
                            roundIndex += 1
                        } else {
                            if (!earnedDialogueBonus) {
                                earnedDialogueBonus = true
                                onCompleteAllFiveRounds()
                            }
                            isFinishedAll = true
                            speechPlayer.speakNormal("Awesome! You finished all five chats!", "dialogue_complete")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFD166),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pipo_dialogue_next_round_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (roundIndex < PIPO_DIALOGUE_ROUNDS.lastIndex) "الموقف التالي" else "احصل على نجوم الحوار",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = Color(0xFF21175B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun TalkModeTabPill(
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
                maxLines = 1
            )
        }
    }
}
