package com.example.englishoasis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import kotlinx.coroutines.delay

/**
 * شاشة محطة «عوالم الكلمات المصوّرة»:
 * - 4 عوالم يومية (الألوان، الأرقام، الحيوانات، البيت والمدرسة) بإجمالي 32 كلمة أساسية.
 * - بطاقات كلمات قابلة للقلب (FlippableWordCard) بحركة قلب سلسة لعرض المعنى والجملة وزر «حفظتها».
 */
@Composable
fun EnglishVocabWorldsScreen(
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

    var selectedWorld by remember { mutableStateOf(VocabWorld.COLORS) }
    val flippedCardMap = remember { mutableStateMapOf<String, Boolean>() }
    var celebrationBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(celebrationBanner) {
        if (celebrationBanner != null) {
            delay(2800)
            celebrationBanner = null
        }
    }

    val activeWords = remember(selectedWorld) { EnglishVocabCatalog.wordsInWorld(selectedWorld) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(value = TextStyle(fontFamily = EnglishTajawalFont)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom)))
                    .testTag("english_vocab_worlds_screen")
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
                    // الترويسة بتدرّج الواحة النيلي-البنفسجي وعدّاد الإتقان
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
                                    testTagValue = "english_vocab_back_btn"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "عوالم الكلمات المصوّرة",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.5.sp,
                                        color = Color(0xFFFFFDF6),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "أتممت ${EnglishOasisProgressStore.toArabicIndicDigits(progress.masteredWordsCount)} من ٣٢ كلمة",
                                        fontFamily = EnglishTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF99F6E4)
                                    )
                                }
                                EnglishSoundToggle3DButton(
                                    soundEnabled = soundEnabled,
                                    onClick = onToggleSound,
                                    testTagValue = "english_vocab_sound_btn"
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
                                        .fillMaxWidth(progress.wordsProgress.coerceIn(0.05f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(listOf(Color(0xFF20C5B7), Color(0xFFFFD166)))
                                        )
                                )
                            }
                        }
                    }

                    // شريط اختيار العالم (شبكة 2×2 مريحة بعناوين كاملة 100% بدون أي قصّ أو ثلاث نقاط)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val rows = listOf(
                            listOf(VocabWorld.COLORS, VocabWorld.NUMBERS),
                            listOf(VocabWorld.ANIMALS, VocabWorld.HOME_SCHOOL)
                        )
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { world ->
                                    val worldWords = EnglishVocabCatalog.wordsInWorld(world)
                                    val masteredInWorld = worldWords.count { it.id in progress.masteredWords }
                                    VocabWorldChipCard(
                                        world = world,
                                        selected = world == selectedWorld,
                                        masteredCount = masteredInWorld,
                                        totalCount = worldWords.size,
                                        palette = palette,
                                        onClick = { selectedWorld = world },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // شريط تهنئة بِيبو الفوري عند حفظ كلمة جديدة
                    AnimatedVisibility(
                        visible = celebrationBanner != null,
                        enter = fadeIn() + scaleIn(initialScale = 0.94f),
                        exit = fadeOut() + scaleOut(targetScale = 0.94f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF20C5B7).copy(alpha = if (palette.isDark) 0.25f else 0.16f),
                            border = BorderStroke(1.2.dp, Color(0xFF20C5B7)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PipoParrot3D(mood = PipoMood.CELEBRATING, isDarkMode = palette.isDark, size = 36.dp)
                                Text(
                                    text = celebrationBanner.orEmpty(),
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                EnglishGoldenStar3DIcon(size = 20.dp)
                            }
                        }
                    }

                    // شبكة بطاقات الكلمات القابلة للقلب (عمودان)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    ) {
                        items(activeWords, key = { it.id }) { word ->
                            val isFlipped = flippedCardMap[word.id] == true
                            val isMastered = word.id in progress.masteredWords
                            FlippableWordCard(
                                word = word,
                                isFlipped = isFlipped,
                                isMastered = isMastered,
                                isSpeaking = isSpeaking,
                                palette = palette,
                                onToggleFlip = {
                                    flippedCardMap[word.id] = !isFlipped
                                    if (!isFlipped) {
                                        speechPlayer.speakNormal(word.englishWord, "vocab_${word.id}", word.arabicWord, "vocab_ar_${word.id}")
                                    }
                                },
                                onSpeakWordNormal = {
                                    speechPlayer.speakNormal(word.englishWord, "vocab_${word.id}", word.arabicWord, "vocab_ar_${word.id}")
                                },
                                onSpeakWordSlow = {
                                    speechPlayer.speakSlow(word.englishWord, "vocab_${word.id}", word.arabicWord, "vocab_ar_${word.id}")
                                },
                                onSpeakSentence = {
                                    speechPlayer.speakNormal(word.exampleSentence, "vocab_sent_${word.id}", word.arabicSentence, "vocab_sent_ar_${word.id}")
                                },
                                onMarkMastered = {
                                    val earned = EnglishOasisProgressStore.awardUniqueProgress(
                                        context = context,
                                        schoolCode = effectiveSchool,
                                        studentId = effectiveStudent,
                                        studentName = studentName,
                                        studentGrade = studentGrade,
                                        rewardKey = "vocab_word_${word.id}",
                                        stars = 1,
                                        wordId = word.id,
                                        isStudentParticipant = isStudentParticipant
                                    )
                                    speechPlayer.speakNormal("Great job! ${word.englishWord}!", "vocab_praise_${word.id}")
                                    celebrationBanner = if (earned) {
                                        "أحسنت! حفظت كلمة ${word.englishWord} وحصلت على نجمة!"
                                    } else {
                                        "ممتاز! أنت متقن لكلمة ${word.englishWord}!"
                                    }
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
private fun VocabWorldChipCard(
    world: VocabWorld,
    selected: Boolean,
    masteredCount: Int,
    totalCount: Int,
    palette: EnglishOasisPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Color(0xFF3F2A9E) else palette.surfaceCard,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) Color(0xFFFFD166) else palette.cardBorder
        ),
        shadowElevation = if (selected) 5.dp else 2.dp,
        modifier = modifier
            .height(54.dp)
            .testTag("vocab_world_tab_${world.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VocabWorldTabIcon(world = world, size = 26.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = world.arabicTitle,
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = if (selected) Color(0xFFFFFDF6) else palette.inkPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${EnglishOasisProgressStore.toArabicIndicDigits(masteredCount)} من ${EnglishOasisProgressStore.toArabicIndicDigits(totalCount)}",
                    fontFamily = EnglishTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = if (selected) Color(0xFF99F6E4) else palette.inkSecondary,
                    maxLines = 1
                )
            }
            if (masteredCount >= totalCount && totalCount > 0) {
                EnglishGoldenStar3DIcon(size = 15.dp)
            }
        }
    }
}

/**
 * بطاقة كلمة قابلة للقلب بحركة انسيابية ناعمة (rotationY + cameraDistance):
 * - الوجه الأمامي: الرسم بـ Canvas + الكلمة الإنكليزية (LTR) + زرا استمع وبطيء + تلميح اقلب البطاقة.
 * - الوجه الخلفي: المعنى العربي + النطق + الجملة التطبيقية (LTR) وترجمتها + زر سماع الجملة + زر «حفظتها».
 */
@Composable
private fun FlippableWordCard(
    word: EnglishVocabWord,
    isFlipped: Boolean,
    isMastered: Boolean,
    isSpeaking: Boolean,
    palette: EnglishOasisPalette,
    onToggleFlip: () -> Unit,
    onSpeakWordNormal: () -> Unit,
    onSpeakWordSlow: () -> Unit,
    onSpeakSentence: () -> Unit,
    onMarkMastered: () -> Unit
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "vocab_card_flip_${word.id}"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surfaceCard,
        shadowElevation = if (palette.isDark) 4.dp else 7.dp,
        border = BorderStroke(
            width = if (isMastered) 1.6.dp else 1.15.dp,
            color = if (isMastered) Color(0xFFFFD166) else palette.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(252.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onToggleFlip
            )
            .semantics {
                contentDescription = "بطاقة كلمة ${word.englishWord}، ${word.arabicWord}، اضغط لقلب البطاقة"
            }
            .testTag("vocab_word_card_${word.id}")
    ) {
        if (rotation <= 90f) {
            // الوجه الأمامي للبطاقة
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(11.dp)
            ) {
                if (isMastered) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFFD166).copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color(0xFFFFD166)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            EnglishGoldenStar3DIcon(size = 15.dp)
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (palette.isDark) palette.surfaceElevated else Color(0xFFF6F4FF),
                        border = BorderStroke(1.dp, word.accentColor.copy(alpha = 0.28f)),
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            VocabWordCanvasIllustration(word = word, size = 84.dp)
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = word.englishWord,
                            fontFamily = EnglishDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = if (palette.isDark) Color(0xFFFFEE99) else palette.indigoDeep,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }

                    // زرا الاستماع الفوري: استمع (عادي) وبطيء (للترديد)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onSpeakWordNormal,
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF20C5B7),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("vocab_speak_normal_${word.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                EnglishSpeakerPlay3DIcon(size = 13.dp, tint = Color(0xFF0E2A36))
                                Text(
                                    text = "استمع",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF0E2A36),
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = onSpeakWordSlow,
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFFD166),
                            modifier = Modifier
                                .weight(0.92f)
                                .height(38.dp)
                                .testTag("vocab_speak_slow_${word.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "بطيء",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF21175B),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.indigoBright.copy(alpha = if (palette.isDark) 0.25f else 0.10f)
                    ) {
                        Text(
                            text = "اقلب البطاقة",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = if (palette.isDark) Color(0xFFD9D0FF) else palette.indigoRoyal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        } else {
            // الوجه الخلفي للبطاقة (مقلوب 180 درجة ليظهر النص سليماً ومقروءاً)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .background(
                        Brush.verticalGradient(
                            colors = if (palette.isDark) {
                                listOf(Color(0xFF231A55), Color(0xFF19133E))
                            } else {
                                listOf(Color(0xFFF6F3FF), Color(0xFFFFFFFF))
                            }
                        )
                    )
                    .padding(11.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = word.arabicWord,
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = if (palette.isDark) Color(0xFFFFEE99) else palette.indigoDeep,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "النطق: ${word.pronunciationHint}",
                            fontFamily = EnglishTajawalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = palette.mintDeep
                        )
                    }

                    // الجملة التطبيقية الإنكليزية (LTR) وترجمتها + زر سماع الجملة
                    Surface(
                        onClick = onSpeakSentence,
                        shape = RoundedCornerShape(14.dp),
                        color = if (palette.isDark) palette.indigoRoyal.copy(alpha = 0.40f) else Color(0xFFEEEAFF),
                        border = BorderStroke(0.9.dp, palette.indigoBright.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vocab_sentence_btn_${word.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = word.exampleSentence,
                                    fontFamily = EnglishDisplayFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    lineHeight = 15.5.sp,
                                    color = palette.inkPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                text = word.arabicSentence,
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = palette.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                EnglishSpeakerPlay3DIcon(
                                    size = 12.dp,
                                    tint = if (palette.isDark) Color(0xFF99F6E4) else palette.indigoRoyal
                                )
                                Text(
                                    text = if (isSpeaking) "جارٍ القراءة..." else "اسمع الجملة",
                                    fontFamily = EnglishTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    color = if (palette.isDark) Color(0xFF99F6E4) else palette.indigoRoyal
                                )
                            }
                        }
                    }

                    // زر «حفظتها» لتسجيل الإتقان ومنح نجمة فورية
                    Surface(
                        onClick = onMarkMastered,
                        shape = RoundedCornerShape(50),
                        color = if (isMastered) Color(0xFFFFD166) else Color(0xFF20C5B7),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("vocab_master_btn_${word.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        ) {
                            EnglishGoldenStar3DIcon(size = 15.dp)
                            Text(
                                text = if (isMastered) "تم الحفظ" else "حفظتها",
                                fontFamily = EnglishTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = Color(0xFF1C144A)
                            )
                        }
                    }
                }
            }
        }
    }
}
