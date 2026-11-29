package com.example.reading

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// ركن "مكتبة المفردات والأصوات" + "لعبة التمييز" + "لعبة الشكل وظلّه"
// ─────────────────────────────────────────────────────────────────────────────

enum class VocabCategory(
    val titleAr: String,
    val accent: Color,
    val shadow: Color
) {
    ANIMALS("الحيوانات", ReadingColors.CoralOrange, ReadingColors.CoralShadow),
    BIRDS("الطيور", ReadingColors.SkyBlue, ReadingColors.SkyBlueShadow),
    PRODUCE("فواكه وخضار", ReadingColors.MeadowGreen, ReadingColors.MeadowShadow),
    TRANSPORT("المواصلات", ReadingColors.BerryPurple, ReadingColors.BerryShadow)
}

private enum class VocabScreenMode(val titleAr: String) {
    EXPLORE("تصفّح وتعلّم"),
    DISCRIMINATE("تمييز الأصوات"),
    NAME_QUIZ("اختبار الأسماء"),
    SHADOW_DROP("الشكل وظلّه")
}

data class VocabLibraryItem(
    val id: String,
    val arabicWord: String,
    val spokenWord: String,
    val soundKey: String?,
    val soundLabelAr: String,
    val questionPrompt: String,
    val category: VocabCategory,
    val cardColor: Color
)

/**
 * العناصر الـ 20 الكاملة:
 * - 13 عنصراً ذا صوت طبيعي مميز مربوطة بملفات res/raw عبر soundKey.
 * - 7 عناصر صامتة (الأرنب، الزرافة، و5 فواكه وخضار) بـ soundKey = null ووسم "استمع للاسم".
 * - جميع أسئلة questionPrompt نصوص عربية مشكّلة ثابتة بدون أي متغيرات ($) لتوليد ملفات MP3 أوفلاين تلقائياً.
 */
val oasisVocabLibraryItems: List<VocabLibraryItem> = listOf(
    // الحيوانات (3 بصوت واقعي + 2 صامتان)
    VocabLibraryItem("lion", "أَسَد", "أَسَد", "snd_lion", "صوت الأسد", "أَيْنَ الأَسَد؟", VocabCategory.ANIMALS, Color(0xFFFFF7ED)),
    VocabLibraryItem("elephant", "فِيل", "فِيل", "snd_elephant", "صوت الفيل", "أَيْنَ الفِيل؟", VocabCategory.ANIMALS, Color(0xFFF3E8FF)),
    VocabLibraryItem("cat", "قِطَّة", "قِطَّة", "snd_cat", "صوت القطة", "أَيْنَ القِطَّة؟", VocabCategory.ANIMALS, Color(0xFFFFF1F2)),
    VocabLibraryItem("rabbit", "أَرْنَب", "أَرْنَب", null, "استمع للاسم", "أَيْنَ الأَرْنَب؟", VocabCategory.ANIMALS, Color(0xFFFDF2F8)),
    VocabLibraryItem("giraffe", "زَرَافَة", "زَرَافَة", null, "استمع للاسم", "أَيْنَ الزَّرَافَة؟", VocabCategory.ANIMALS, Color(0xFFFEFCE8)),
    // الطيور (5 بصوت واقعي)
    VocabLibraryItem("bird", "عُصْفُور", "عُصْفُور", "snd_bird", "زقزقة العصفور", "أَيْنَ العُصْفُور؟", VocabCategory.BIRDS, Color(0xFFE0F2FE)),
    VocabLibraryItem("duck", "بَطَّة", "بَطَّة", "snd_duck", "صوت البطة", "أَيْنَ البَطَّة؟", VocabCategory.BIRDS, Color(0xFFFEF9C3)),
    VocabLibraryItem("rooster", "دِيك", "دِيك", "snd_rooster", "صياح الديك", "أَيْنَ الدِّيك؟", VocabCategory.BIRDS, Color(0xFFFFEDD5)),
    VocabLibraryItem("owl", "بُومَة", "بُومَة", "snd_owl", "صوت البومة", "أَيْنَ البُومَة؟", VocabCategory.BIRDS, Color(0xFFF3E8FF)),
    VocabLibraryItem("parrot", "بَبَّغَاء", "بَبَّغَاء", "snd_parrot", "صوت الببغاء", "أَيْنَ البَبَّغَاء؟", VocabCategory.BIRDS, Color(0xFFDCFCE7)),
    // فواكه وخضار (5 صامتة — نطق الاسم فقط بصوت آنسة الصف الأوفلاين)
    VocabLibraryItem("apple", "تُفَّاحَة", "تُفَّاحَة", null, "استمع للاسم", "أَيْنَ التُّفَّاحَة؟", VocabCategory.PRODUCE, Color(0xFFFFE4E6)),
    VocabLibraryItem("banana", "مَوْز", "مَوْز", null, "استمع للاسم", "أَيْنَ المَوْز؟", VocabCategory.PRODUCE, Color(0xFFFEF9C3)),
    VocabLibraryItem("orange", "بُرْتُقَال", "بُرْتُقَال", null, "استمع للاسم", "أَيْنَ البُرْتُقَال؟", VocabCategory.PRODUCE, Color(0xFFFFEDD5)),
    VocabLibraryItem("carrot", "جَزَر", "جَزَر", null, "استمع للاسم", "أَيْنَ الجَزَر؟", VocabCategory.PRODUCE, Color(0xFFFFF7ED)),
    VocabLibraryItem("tomato", "طَمَاطِم", "طَمَاطِم", null, "استمع للاسم", "أَيْنَ الطَّمَاطِم؟", VocabCategory.PRODUCE, Color(0xFFFEE2E2)),
    // المواصلات (5 بصوت واقعي)
    VocabLibraryItem("car", "سَيَّارَة", "سَيَّارَة", "snd_car", "صوت السيارة", "أَيْنَ السَّيَّارَة؟", VocabCategory.TRANSPORT, Color(0xFFE0F2FE)),
    VocabLibraryItem("train", "قِطَار", "قِطَار", "snd_train", "صوت القطار", "أَيْنَ القِطَار؟", VocabCategory.TRANSPORT, Color(0xFFDCFCE7)),
    VocabLibraryItem("plane", "طَائِرَة", "طَائِرَة", "snd_plane", "صوت الطائرة", "أَيْنَ الطَّائِرَة؟", VocabCategory.TRANSPORT, Color(0xFFF3E8FF)),
    VocabLibraryItem("ship", "سَفِينَة", "سَفِينَة", "snd_ship", "صوت السفينة", "أَيْنَ السَّفِينَة؟", VocabCategory.TRANSPORT, Color(0xFFCCFBF1)),
    VocabLibraryItem("bicycle", "دَرَّاجَة", "دَرَّاجَة", "snd_bicycle", "جرس الدراجة", "أَيْنَ الدَّرَّاجَة؟", VocabCategory.TRANSPORT, Color(0xFFFEF3C7))
)

/** العناصر الـ 13 ذات الأصوات الطبيعية الحقيقية فقط (مخصصة للعبة تمييز الأصوات). */
val soundBearingVocabItems: List<VocabLibraryItem> = oasisVocabLibraryItems.filter { it.soundKey != null }

/**
 * مشغّل الأصوات الموحّد لمكتبة المفردات:
 * - يشغّل المؤثرات الصوتية الطبيعية الحقيقية من res/raw عبر MediaPlayer للعناصر الـ 13 فقط.
 * - يعطي الأولوية المطلقة لصوت آنسة الصف الأوفلاين (filesDir/reading_audio أو assets/reading_audio/{md5_12}.mp3)
 *   عبر ReadingAudioAndProgressEngine لنطق جميع الكلمات والأسئلة وعبارات التشجيع.
 * - يستخدم Android TextToSpeech كبديل احتياطي فقط في حال لم يتوفر ملف الـ MP3 بعد، بدون أي موجات اصطناعية إطلاقاً.
 */
class RealVocabularySoundPlayer(
    context: Context,
    private val engine: ReadingAudioAndProgressEngine
) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var arabicTts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingTtsParts: List<String>? = null
    private var lastQueuedUtteranceId: String? = null
    private var isReleased = false

    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    init {
        runCatching {
            arabicTts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS && !isReleased) {
                    val ttsInst = arabicTts ?: return@TextToSpeech
                    val locales = listOf(Locale("ar", "SA"), Locale("ar", "IQ"), Locale("ar", "EG"), Locale("ar"))
                    for (loc in locales) {
                        val res = ttsInst.setLanguage(loc)
                        if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                            break
                        }
                    }
                    ttsInst.setSpeechRate(0.90f)
                    ttsInst.setPitch(1.06f)
                    ttsInst.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isPlayingAudio.value = true
                            engine.setExternalAudioDucking(true)
                        }

                        override fun onDone(utteranceId: String?) {
                            if (mediaPlayer == null && (utteranceId == null || utteranceId == lastQueuedUtteranceId)) {
                                _isPlayingAudio.value = false
                                engine.setExternalAudioDucking(false)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (mediaPlayer == null) {
                                _isPlayingAudio.value = false
                                engine.setExternalAudioDucking(false)
                            }
                        }
                    })
                    isTtsReady = true
                    pendingTtsParts?.let { queued ->
                        pendingTtsParts = null
                        speakPartsWithTtsFallback(queued)
                    }
                }
            }
        }
    }

    fun stopCurrentPlayback() {
        pendingTtsParts = null
        lastQueuedUtteranceId = null
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.setOnCompletionListener(null)
                mp.setOnErrorListener(null)
                mp.release()
            }
        }
        mediaPlayer = null
        runCatching { arabicTts?.stop() }
        _isPlayingAudio.value = false
        engine.setExternalAudioDucking(false)
    }

    /**
     * يشغّل المؤثر الصوتي الحقيقي من res/raw (للعناصر الـ 13 فقط) ثم ينطق الكلمة بصوت آنسة الصف الأوفلاين.
     * للعناصر الصامتة الـ 7 (soundKey == null): ينطق الاسم فقط بصوت آنسة الصف الأوفلاين بدون أي مؤثر صوتي.
     */
    fun playItemSoundThenWord(item: VocabLibraryItem, speakWordAfter: Boolean = true) {
        if (isReleased) return
        stopCurrentPlayback()

        val rawKey = item.soundKey
        if (rawKey != null) {
            val resId = resolveRawSoundResId(rawKey)
            if (resId != 0) {
                val created = runCatching { MediaPlayer.create(appContext, resId) }.getOrNull()
                if (created != null) {
                    mediaPlayer = created
                    _isPlayingAudio.value = true
                    engine.setExternalAudioDucking(true)

                    created.setOnCompletionListener { mp ->
                        runCatching { mp.release() }
                        if (mediaPlayer === mp) mediaPlayer = null
                        if (speakWordAfter && !isReleased) {
                            speakOfflinePriority(item.spokenWord)
                        } else {
                            _isPlayingAudio.value = false
                            engine.setExternalAudioDucking(false)
                        }
                    }
                    created.setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        if (mediaPlayer === mp) mediaPlayer = null
                        if (speakWordAfter && !isReleased) {
                            speakOfflinePriority(item.spokenWord)
                        } else {
                            _isPlayingAudio.value = false
                            engine.setExternalAudioDucking(false)
                        }
                        true
                    }
                    runCatching { created.start() }.onFailure {
                        runCatching { created.release() }
                        mediaPlayer = null
                        if (speakWordAfter) {
                            speakOfflinePriority(item.spokenWord)
                        } else {
                            _isPlayingAudio.value = false
                            engine.setExternalAudioDucking(false)
                        }
                    }
                    return
                }
            }
        }

        if (speakWordAfter) {
            speakOfflinePriority(item.spokenWord)
        }
    }

    /**
     * مخصص للعبة "تمييز الأصوات": يشغّل الصوت الطبيعي الحقيقي من res/raw فقط بدون نطق الاسم أبداً قبل الإجابة.
     */
    fun playRealSoundOnly(item: VocabLibraryItem): Boolean {
        if (isReleased) return false
        stopCurrentPlayback()

        val rawKey = item.soundKey ?: return false
        val resId = resolveRawSoundResId(rawKey)
        if (resId == 0) return false

        val created = runCatching { MediaPlayer.create(appContext, resId) }.getOrNull() ?: return false
        mediaPlayer = created
        _isPlayingAudio.value = true
        engine.setExternalAudioDucking(true)

        created.setOnCompletionListener { mp ->
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
            _isPlayingAudio.value = false
            engine.setExternalAudioDucking(false)
        }
        created.setOnErrorListener { mp, _, _ ->
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
            _isPlayingAudio.value = false
            engine.setExternalAudioDucking(false)
            true
        }
        return runCatching {
            created.start()
            true
        }.getOrElse {
            runCatching { created.release() }
            mediaPlayer = null
            _isPlayingAudio.value = false
            engine.setExternalAudioDucking(false)
            false
        }
    }

    fun hasRealSoundResource(item: VocabLibraryItem): Boolean {
        val rawKey = item.soundKey ?: return false
        return resolveRawSoundResId(rawKey) != 0
    }

    /**
     * ينطق نصاً واحداً بأولوية كاملة لحزمة صوت آنسة الصف الأوفلاين (assets/reading_audio/<md5>.mp3)،
     * ولا يلجأ إلى Android TTS إلا كبديل احتياطي إن لم يتوفر الملف بعد.
     */
    fun speakOfflinePriority(text: String) {
        if (isReleased || text.isBlank()) return
        stopCurrentPlayback()
        if (hasRecordedVoicePackFile(text)) {
            engine.speak(text)
            return
        }
        speakPartsWithTtsFallback(listOf(text))
    }

    /**
     * ينطق سلسلة عبارات متتابعة بأولوية صوت آنسة الصف الأوفلاين (مثل: عبارة تشجيع + اسم العنصر).
     */
    fun speakSequenceOfflinePriority(vararg parts: String) {
        if (isReleased) return
        val cleaned = parts.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return
        stopCurrentPlayback()
        if (cleaned.all { hasRecordedVoicePackFile(it) }) {
            engine.speakSequence(*cleaned.toTypedArray())
            return
        }
        speakPartsWithTtsFallback(cleaned)
    }

    fun speakArabicWordClear(word: String) {
        speakOfflinePriority(word)
    }

    private fun speakPartsWithTtsFallback(parts: List<String>) {
        if (isReleased || parts.isEmpty()) return
        val ttsInst = arabicTts
        if (isTtsReady && ttsInst != null) {
            _isPlayingAudio.value = true
            engine.setExternalAudioDucking(true)
            runCatching {
                ttsInst.stop()
                val batchBase = System.nanoTime()
                parts.forEachIndexed { idx, part ->
                    val uid = "vocab_${batchBase}_$idx"
                    if (idx == parts.lastIndex) {
                        lastQueuedUtteranceId = uid
                    }
                    val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                    ttsInst.speak(part, mode, null, uid)
                }
            }.onFailure {
                _isPlayingAudio.value = false
                engine.setExternalAudioDucking(false)
            }
        } else {
            pendingTtsParts = parts
            if (parts.size == 1) {
                engine.speak(parts[0])
            } else {
                engine.speakSequence(*parts.toTypedArray())
            }
        }
    }

    private fun resolveRawSoundResId(rawKey: String): Int = runCatching {
        appContext.resources.getIdentifier(rawKey, "raw", appContext.packageName)
    }.getOrDefault(0)

    private fun hasRecordedVoicePackFile(text: String): Boolean {
        val fileName = engine.audioFileNameForText(text)
        val localFile = File(File(appContext.filesDir, "reading_audio"), fileName)
        if (localFile.exists() && localFile.length() > 128L) return true
        return runCatching {
            appContext.assets.open("reading_audio/$fileName").use { true }
        }.getOrDefault(false)
    }

    fun release() {
        isReleased = true
        stopCurrentPlayback()
        runCatching {
            arabicTts?.setOnUtteranceProgressListener(null)
            arabicTts?.stop()
            arabicTts?.shutdown()
        }
        arabicTts = null
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// حالة السحب العلوية الكاملة (Full-Screen Drag Overlay) للعبة الشكل وظلّه
// ─────────────────────────────────────────────────────────────────────────────

private data class ShadowOverlayDragState(
    val item: VocabLibraryItem,
    val homeRootCenter: Offset,
    val pieceWidthPx: Float,
    val pieceHeightPx: Float
)

@Composable
fun ReadingVocabLibraryScreen(
    progress: ReadingProgressState,
    isSpeaking: Boolean,
    engine: ReadingAudioAndProgressEngine,
    soundSettings: ReadingSoundSettings,
    onOpenSoundSettings: () -> Unit,
    onBackToMap: () -> Unit
) {
    val context = LocalContext.current
    val vocabSoundPlayer = remember(context, engine) { RealVocabularySoundPlayer(context, engine) }
    val isVocabAudioPlaying by vocabSoundPlayer.isPlayingAudio.collectAsState()

    DisposableEffect(vocabSoundPlayer) {
        onDispose { vocabSoundPlayer.release() }
    }

    var activeMode by remember { mutableStateOf(VocabScreenMode.EXPLORE) }
    var selectedCategory by remember { mutableStateOf(VocabCategory.ANIMALS) }
    var showCelebration by remember { mutableStateOf(false) }
    var celebrationText by remember { mutableStateOf("") }

    // ── حالة طبقة السحب العلوية الكاملة (Full-Screen Drag Overlay) بدون قصّ وبإحداثيات شاشة مطلقة ──
    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var activeShadowDrag by remember { mutableStateOf<ShadowOverlayDragState?>(null) }
    var magneticHoverShadowId by remember { mutableStateOf<String?>(null) }
    val dragRootX = remember { Animatable(0f) }
    val dragRootY = remember { Animatable(0f) }
    val dragScale = remember { Animatable(1f) }
    val dragTilt = remember { Animatable(0f) }
    val dragShakeX = remember { Animatable(0f) }
    var snapBurstRootCenter by remember { mutableStateOf<Offset?>(null) }
    val snapBurstAnim = remember { Animatable(0f) }

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(showCelebration) {
        if (showCelebration) {
            delay(2300L)
            showCelebration = false
        }
    }

    fun triggerVocabWin(
        rewardKey: String,
        banner: String,
        item: VocabLibraryItem,
        encouragementPhrase: String? = null
    ) {
        val awarded = engine.awardStarsOnce(rewardKey, 1)
        if (awarded) {
            engine.playVictoryFanfare()
            celebrationText = banner
        } else {
            engine.playSuccessChime()
            celebrationText = encouragementPhrase ?: "أحسنت يا بطل!"
        }
        if (encouragementPhrase != null) {
            vocabSoundPlayer.speakSequenceOfflinePriority(encouragementPhrase, item.spokenWord)
        } else {
            vocabSoundPlayer.speakOfflinePriority(item.spokenWord)
        }
        showCelebration = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ReadingColors.SkyTop,
                        ReadingColors.SkyBackground,
                        Color(0xFFFFFBF2)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            OasisStatusBarSafeShield(
                backgroundColor = ReadingColors.SkyTop,
                extraBuffer = 4.dp
            )

            // الشريط العلوي
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayfulBouncyButton(
                    onClick = {
                        vocabSoundPlayer.stopCurrentPlayback()
                        engine.playTapPop()
                        onBackToMap()
                    },
                    backgroundColor = ReadingColors.CoralOrange,
                    shadowColor = ReadingColors.CoralShadow,
                    cornerRadius = 18.dp,
                    lipDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    testTagValue = "vocab_back_to_map_btn"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayfulBackArrowIcon(tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(
                            text = "الخريطة",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "مكتبة المفردات والأصوات",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = ReadingColors.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "أصوات واقعية، تمييز، اختبار أسماء وظلّ",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = ReadingColors.InkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayfulBouncyButton(
                        onClick = onOpenSoundSettings,
                        backgroundColor = if (soundSettings.bgMusicEnabled) ReadingColors.SkyBlue else Color.White,
                        shadowColor = if (soundSettings.bgMusicEnabled) ReadingColors.SkyBlueShadow else Color(0xFFCBD5E1),
                        cornerRadius = 16.dp,
                        lipDepth = 3.dp,
                        contentPadding = PaddingValues(6.dp),
                        modifier = Modifier.size(48.dp),
                        testTagValue = "vocab_sound_settings_btn"
                    ) {
                        PlayfulSoundSettingsIcon(
                            musicActive = soundSettings.bgMusicEnabled,
                            tint = if (soundSettings.bgMusicEnabled) Color.White else ReadingColors.SkyBlueShadow,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    ReadingStarCountBadge(
                        stars = progress.totalStars,
                        testTagValue = "vocab_stars_badge"
                    )
                }
            }

            // شريط تبديل الأوضاع الأربعة (مريح بسطر واحد بدون التفاف أو قصّ)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val modeMeta = listOf(
                    Triple(VocabScreenMode.EXPLORE, ReadingColors.SkyBlue, ReadingColors.SkyBlueShadow),
                    Triple(VocabScreenMode.DISCRIMINATE, ReadingColors.CoralOrange, ReadingColors.CoralShadow),
                    Triple(VocabScreenMode.NAME_QUIZ, ReadingColors.MeadowGreen, ReadingColors.MeadowShadow),
                    Triple(VocabScreenMode.SHADOW_DROP, ReadingColors.BerryPurple, ReadingColors.BerryShadow)
                )
                modeMeta.forEach { (mode, bg, shadow) ->
                    val isSelected = activeMode == mode
                    PlayfulBouncyButton(
                        onClick = {
                            vocabSoundPlayer.stopCurrentPlayback()
                            engine.playTapPop()
                            activeMode = mode
                        },
                        backgroundColor = if (isSelected) bg else Color.White,
                        shadowColor = if (isSelected) shadow else Color(0xFFCBD5E1),
                        cornerRadius = 18.dp,
                        lipDepth = if (isSelected) 4.dp else 3.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        testTagValue = "vocab_mode_${mode.name.lowercase()}"
                    ) {
                        Text(
                            text = mode.titleAr,
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (isSelected) Color.White else ReadingColors.InkDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // محتوى الوضع النشط
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = activeMode,
                    label = "vocab_library_mode"
                ) { mode ->
                    when (mode) {
                        VocabScreenMode.EXPLORE -> VocabExploreModeContent(
                            selectedCategory = selectedCategory,
                            onSelectCategory = {
                                engine.playTapPop()
                                selectedCategory = it
                            },
                            vocabSoundPlayer = vocabSoundPlayer,
                            onLaunchDiscrimination = {
                                vocabSoundPlayer.stopCurrentPlayback()
                                engine.playTapPop()
                                activeMode = VocabScreenMode.DISCRIMINATE
                            },
                            onLaunchNameQuiz = {
                                vocabSoundPlayer.stopCurrentPlayback()
                                engine.playTapPop()
                                activeMode = VocabScreenMode.NAME_QUIZ
                            },
                            onLaunchShadowDrop = {
                                vocabSoundPlayer.stopCurrentPlayback()
                                engine.playTapPop()
                                activeMode = VocabScreenMode.SHADOW_DROP
                            }
                        )

                        VocabScreenMode.DISCRIMINATE -> VocabDiscriminationGameContent(
                            isAudioPlaying = isSpeaking || isVocabAudioPlaying,
                            engine = engine,
                            vocabSoundPlayer = vocabSoundPlayer,
                            onRoundWon = { item, encouragement ->
                                triggerVocabWin(
                                    rewardKey = "vocab_disc_${item.id}",
                                    banner = "ممتاز يا بطل! اخترت (${item.arabicWord}) بنجاح",
                                    item = item,
                                    encouragementPhrase = encouragement
                                )
                            }
                        )

                        VocabScreenMode.NAME_QUIZ -> VocabNameQuizGameContent(
                            isAudioPlaying = isSpeaking || isVocabAudioPlaying,
                            engine = engine,
                            vocabSoundPlayer = vocabSoundPlayer,
                            onQuestionWon = { item, encouragement ->
                                triggerVocabWin(
                                    rewardKey = "vocab_name_quiz_${item.id}",
                                    banner = "أحسنت يا بطل! هذه (${item.arabicWord})",
                                    item = item,
                                    encouragementPhrase = encouragement
                                )
                            },
                            onMilestoneReached = { completedTotal ->
                                engine.awardStarsOnce("vocab_name_milestone_$completedTotal", 2)
                                engine.playVictoryFanfare()
                                celebrationText = "ممتاز يا بطل! أكملت 5 أسئلة صحيحة بنجاح"
                                showCelebration = true
                            }
                        )

                        VocabScreenMode.SHADOW_DROP -> VocabShadowDragDropGameContent(
                            isSpeaking = isSpeaking || isVocabAudioPlaying,
                            engine = engine,
                            vocabSoundPlayer = vocabSoundPlayer,
                            activeDraggingItemId = activeShadowDrag?.item?.id,
                            magneticHoverShadowId = magneticHoverShadowId,
                            onStartOverlayDrag = { item, homeCenter, widthPx, heightPx ->
                                activeShadowDrag = ShadowOverlayDragState(item, homeCenter, widthPx, heightPx)
                                magneticHoverShadowId = null
                                engine.playTapPop()
                                scope.launch {
                                    dragRootX.snapTo(homeCenter.x)
                                    dragRootY.snapTo(homeCenter.y)
                                    dragShakeX.snapTo(0f)
                                    dragTilt.snapTo(0f)
                                    dragScale.animateTo(
                                        targetValue = 1.15f,
                                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                                    )
                                }
                            },
                            onUpdateOverlayDrag = { dxScreen, dyScreen, shadowCenters ->
                                val currentDrag = activeShadowDrag ?: return@VocabShadowDragDropGameContent
                                val newX = dragRootX.value + dxScreen
                                val newY = dragRootY.value + dyScreen
                                val targetTilt = (dxScreen * 0.55f).coerceIn(-14f, 14f)
                                scope.launch {
                                    dragRootX.snapTo(newX)
                                    dragRootY.snapTo(newY)
                                    dragTilt.snapTo(targetTilt)
                                }
                                val ownShadow = shadowCenters[currentDrag.item.id]
                                magneticHoverShadowId = if (ownShadow != null &&
                                    hypot(newX - ownShadow.x, newY - ownShadow.y) <= 178f
                                ) {
                                    currentDrag.item.id
                                } else {
                                    null
                                }
                            },
                            onEndOverlayDrag = { shadowCenters, onSnappedMatched, onMissedDrop ->
                                val currentDrag = activeShadowDrag ?: return@VocabShadowDragDropGameContent
                                val currentX = dragRootX.value
                                val currentY = dragRootY.value
                                val ownShadow = shadowCenters[currentDrag.item.id]
                                val distToOwn = if (ownShadow != null) {
                                    hypot(currentX - ownShadow.x, currentY - ownShadow.y)
                                } else Float.MAX_VALUE

                                magneticHoverShadowId = null

                                if (ownShadow != null && distToOwn <= 190f) {
                                    // انجذاب نابضي سلس ليستقر داخل الظل تماماً مع انفجار نجوم احتفالية
                                    scope.launch {
                                        launch {
                                            dragTilt.animateTo(0f, tween(140))
                                        }
                                        launch {
                                            dragScale.animateTo(
                                                1.0f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                        val jx = launch {
                                            dragRootX.animateTo(
                                                ownShadow.x,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                        val jy = launch {
                                            dragRootY.animateTo(
                                                ownShadow.y,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                        jx.join()
                                        jy.join()
                                        activeShadowDrag = null
                                        snapBurstRootCenter = ownShadow
                                        launch {
                                            snapBurstAnim.snapTo(0f)
                                            snapBurstAnim.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
                                            snapBurstRootCenter = null
                                        }
                                        onSnappedMatched(currentDrag.item)
                                    }
                                } else {
                                    // ارتداد نابضي مرن وناعم إلى المكان الأصلي مع اهتزازة خفيفة عند الخطأ
                                    val droppedOnWrongShadow = shadowCenters.any { (k, c) ->
                                        k != currentDrag.item.id && hypot(currentX - c.x, currentY - c.y) <= 165f
                                    }
                                    if (droppedOnWrongShadow) {
                                        onMissedDrop(currentDrag.item)
                                    }
                                    scope.launch {
                                        if (droppedOnWrongShadow) {
                                            repeat(2) {
                                                dragShakeX.animateTo(14f, tween(45))
                                                dragShakeX.animateTo(-14f, tween(45))
                                            }
                                            dragShakeX.animateTo(0f, tween(45))
                                        }
                                        launch { dragTilt.animateTo(0f, tween(160)) }
                                        launch {
                                            dragScale.animateTo(
                                                1.0f,
                                                spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                        val rx = launch {
                                            dragRootX.animateTo(
                                                currentDrag.homeRootCenter.x,
                                                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                        val ry = launch {
                                            dragRootY.animateTo(
                                                currentDrag.homeRootCenter.y,
                                                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                        rx.join()
                                        ry.join()
                                        activeShadowDrag = null
                                    }
                                }
                            },
                            onSetCompleted = { setIndex, lastItem ->
                                triggerVocabWin(
                                    rewardKey = "vocab_shadow_set_$setIndex",
                                    banner = "رائع يا بطل! طابقت كل الأشكال بظلالها",
                                    item = lastItem,
                                    encouragementPhrase = "أحسنت يا بطل!"
                                )
                            }
                        )
                    }
                }
            }
        }

        // ─────────────────────────────────────────────────────────────────────
        // طبقة السحب العلوية الكاملة (Full-Screen Drag Overlay) بإحداثيات شاشة مطلقة LTR
        // بدون Modifier.offset وبدون أي قصّ (clip = false) مع zIndex عالٍ
        // ─────────────────────────────────────────────────────────────────────
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f)
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        overlayOriginInRoot = Offset(b.left, b.top)
                    },
                contentAlignment = Alignment.TopStart
            ) {
                // انفجار نجوم احتفالية فوق الظل المطابق مباشرةً
                val burstRoot = snapBurstRootCenter
                val burstVal = snapBurstAnim.value
                if (burstRoot != null && burstVal in 0.01f..0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(
                            x = burstRoot.x - overlayOriginInRoot.x,
                            y = burstRoot.y - overlayOriginInRoot.y
                        )
                        val alpha = 1f - burstVal
                        for (i in 0 until 12) {
                            val angle = (i * 30.0) * PI / 180.0
                            val dist = 24f + burstVal * 110f
                            val px = center.x + (cos(angle) * dist).toFloat()
                            val py = center.y + (sin(angle) * dist).toFloat()
                            val starColor = when (i % 3) {
                                0 -> ReadingColors.SunYellow
                                1 -> ReadingColors.MeadowGreen
                                else -> ReadingColors.CoralOrange
                            }
                            drawCircle(
                                color = starColor.copy(alpha = alpha),
                                radius = (10f - burstVal * 6f).coerceAtLeast(2.5f),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // النسخة المسحوبة المتحرّكة بدقة 100% خلف إصبع الطفل بـ graphicsLayer
                val dragged = activeShadowDrag
                if (dragged != null) {
                    val widthDp = with(density) { dragged.pieceWidthPx.toDp() }
                    val heightDp = with(density) { dragged.pieceHeightPx.toDp() }
                    val tx = (dragRootX.value - overlayOriginInRoot.x) - (dragged.pieceWidthPx / 2f) + dragShakeX.value
                    val ty = (dragRootY.value - overlayOriginInRoot.y) - (dragged.pieceHeightPx / 2f)

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = dragged.item.cardColor,
                        border = BorderStroke(3.dp, dragged.item.category.accent),
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .size(width = widthDp, height = heightDp)
                            .graphicsLayer {
                                clip = false
                                translationX = tx
                                translationY = ty
                                scaleX = dragScale.value
                                scaleY = dragScale.value
                                rotationZ = dragTilt.value
                            }
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                VocabVectorArtCanvas(
                                    itemId = dragged.item.id,
                                    isSilhouette = false,
                                    modifier = Modifier.size(74.dp)
                                )
                                Text(
                                    text = dragged.item.arabicWord,
                                    fontFamily = ReadingTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = ReadingColors.InkDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showCelebration) {
            KidsCelebrationCanvas(
                visible = true,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(120f)
            )
            if (celebrationText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ReadingColors.SunYellow,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(121f)
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                ) {
                    Text(
                        text = celebrationText,
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = ReadingColors.InkDark,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VocabExploreModeContent(
    selectedCategory: VocabCategory,
    onSelectCategory: (VocabCategory) -> Unit,
    vocabSoundPlayer: RealVocabularySoundPlayer,
    onLaunchDiscrimination: () -> Unit,
    onLaunchNameQuiz: () -> Unit,
    onLaunchShadowDrop: () -> Unit
) {
    val categoryItems = remember(selectedCategory) {
        oasisVocabLibraryItems.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // شريط التصنيفات الأربعة مع دائرة بيضاء ناعمة خلف كل أيقونة لضمان تباين تام (خاصةً للطيور)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VocabCategory.entries.forEach { cat ->
                val isSelected = selectedCategory == cat
                PlayfulBouncyButton(
                    onClick = { onSelectCategory(cat) },
                    backgroundColor = if (isSelected) cat.accent else Color.White,
                    shadowColor = if (isSelected) cat.shadow else Color(0xFFCBD5E1),
                    cornerRadius = 18.dp,
                    lipDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                    testTagValue = "vocab_cat_${cat.name.lowercase()}"
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // دائرة بيضاء ناعمة خلف أيقونة كل تبويب حتى لا يختفي العصفور الأزرق فوق التبويب الأزرق
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) Color.White else cat.accent.copy(alpha = 0.35f)
                            ),
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                VocabVectorArtCanvas(
                                    itemId = when (cat) {
                                        VocabCategory.ANIMALS -> "lion"
                                        VocabCategory.BIRDS -> "bird"
                                        VocabCategory.PRODUCE -> "apple"
                                        VocabCategory.TRANSPORT -> "train"
                                    },
                                    isSilhouette = false,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Text(
                            text = cat.titleAr,
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = if (isSelected) Color.White else ReadingColors.InkDark,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // شبكة البطاقات التفاعلية (عمودان)
        val rows = remember(categoryItems) { categoryItems.chunked(2) }
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { item ->
                    VocabInteractiveCard(
                        item = item,
                        modifier = Modifier.weight(1f),
                        onTap = {
                            vocabSoundPlayer.playItemSoundThenWord(item, speakWordAfter = true)
                        }
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // بطاقات إطلاق الألعاب التفاعلية الثلاث أسفل المكتبة
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlayfulBouncyButton(
                onClick = onLaunchDiscrimination,
                backgroundColor = ReadingColors.CoralOrange,
                shadowColor = ReadingColors.CoralShadow,
                cornerRadius = 22.dp,
                lipDepth = 5.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f),
                testTagValue = "vocab_bottom_launch_discrimination"
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PlayfulSpeakerIcon(tint = Color.White, isSpeaking = true, modifier = Modifier.size(24.dp))
                    Text(
                        text = "تمييز الأصوات",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "أصوات طبيعية حقيقية",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1
                    )
                }
            }

            PlayfulBouncyButton(
                onClick = onLaunchNameQuiz,
                backgroundColor = ReadingColors.MeadowGreen,
                shadowColor = ReadingColors.MeadowShadow,
                cornerRadius = 22.dp,
                lipDepth = 5.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f),
                testTagValue = "vocab_bottom_launch_name_quiz"
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PlayfulStarIcon(filled = true, modifier = Modifier.size(24.dp))
                    Text(
                        text = "اختبار الأسماء",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "أين الصورة الصحيحة؟",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1
                    )
                }
            }
        }

        PlayfulBouncyButton(
            onClick = onLaunchShadowDrop,
            backgroundColor = ReadingColors.BerryPurple,
            shadowColor = ReadingColors.BerryShadow,
            cornerRadius = 22.dp,
            lipDepth = 5.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth(),
            testTagValue = "vocab_bottom_launch_shadow_drop"
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VocabVectorArtCanvas(
                    itemId = "duck",
                    isSilhouette = true,
                    silhouetteColor = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size(28.dp)
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "لعبة الشكل وظلّه",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                    Text(
                        text = "اسحب كل شكل ملوّن نحو ظلّه المطابق",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun VocabInteractiveCard(
    item: VocabLibraryItem,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val bounce = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    val glow = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(2.2.dp, item.category.accent.copy(alpha = 0.42f)),
        shadowElevation = 5.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 162.dp)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
                rotationZ = tilt.value
            }
            .testTag("vocab_card_${item.id}")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button
            ) {
                scope.launch {
                    launch {
                        bounce.snapTo(0.90f)
                        bounce.animateTo(1.07f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                        bounce.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
                    }
                    launch {
                        tilt.animateTo(-7f, tween(90))
                        tilt.animateTo(7f, tween(110))
                        tilt.animateTo(0f, tween(130))
                    }
                    launch {
                        glow.snapTo(1f)
                        glow.animateTo(0f, tween(800))
                    }
                }
                onTap()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(item.cardColor, Color.White)
                    )
                )
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center
            ) {
                if (glow.value > 0.02f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = item.category.accent.copy(alpha = 0.25f * glow.value),
                            radius = size.minDimension * (0.45f + (1f - glow.value) * 0.16f)
                        )
                    }
                }
                VocabVectorArtCanvas(
                    itemId = item.id,
                    isSilhouette = false,
                    modifier = Modifier.size(78.dp)
                )
            }

            Text(
                text = item.arabicWord,
                fontFamily = ReadingTajawalFont,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = ReadingColors.InkDark,
                maxLines = 1
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = item.category.accent.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PlayfulSpeakerIcon(
                        tint = item.category.shadow,
                        isSpeaking = glow.value > 0.1f,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = item.soundLabelAr,
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = item.category.shadow,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. لعبة "تمييز الأصوات" (محصورة في العناصر الـ 13 ذات الأصوات الطبيعية الحقيقية فقط)
//    تشغّل الصوت الطبيعي فقط دون كشف أو نطق اسم العنصر قبل الإجابة!
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun VocabDiscriminationGameContent(
    isAudioPlaying: Boolean,
    engine: ReadingAudioAndProgressEngine,
    vocabSoundPlayer: RealVocabularySoundPlayer,
    onRoundWon: (item: VocabLibraryItem, encouragementPhrase: String) -> Unit
) {
    var roundIdx by remember { mutableIntStateOf(0) }
    var deckSeed by remember { mutableIntStateOf(0) }
    val soundDeck = remember(deckSeed) { soundBearingVocabItems.shuffled() }
    val targetItem = remember(deckSeed, roundIdx) {
        soundDeck[roundIdx % soundDeck.size]
    }
    val options = remember(deckSeed, roundIdx) {
        val distractors = soundBearingVocabItems
            .filter { it.id != targetItem.id }
            .shuffled()
            .take(3)
        (distractors + targetItem).shuffled()
    }
    var wrongPickedId by remember(deckSeed, roundIdx) { mutableStateOf<String?>(null) }
    var solved by remember(deckSeed, roundIdx) { mutableStateOf(false) }
    val hasRawSound = remember(targetItem) { vocabSoundPlayer.hasRealSoundResource(targetItem) }
    val wrongCardShake = remember(deckSeed, roundIdx) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // تشغيل الصوت الطبيعي الحقيقي فقط عند بدء كل جولة (بدون نطق الاسم إطلاقاً قبل الإجابة)
    LaunchedEffect(deckSeed, roundIdx) {
        delay(260L)
        vocabSoundPlayer.playRealSoundOnly(targetItem)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // بطاقة الاستماع — تخفي الإجابة تماماً ولا تكتب أو تنطق اسم العنصر قبل اختيار الطفل
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            border = BorderStroke(2.5.dp, ReadingColors.CoralOrange.copy(alpha = 0.45f)),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "تمييز الأصوات الطبيعية الحقيقية",
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = ReadingColors.InkDark,
                    textAlign = TextAlign.Center
                )
                PlayfulBouncyButton(
                    onClick = {
                        vocabSoundPlayer.playRealSoundOnly(targetItem)
                    },
                    backgroundColor = ReadingColors.CoralOrange,
                    shadowColor = ReadingColors.CoralShadow,
                    cornerRadius = 24.dp,
                    lipDepth = 5.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                    testTagValue = "vocab_disc_listen_btn"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayfulSpeakerIcon(
                            tint = Color.White,
                            isSpeaking = isAudioPlaying,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "استمع للصوت واختر الصورة الصحيحة",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                if (!hasRawSound) {
                    Text(
                        text = "ضع ملف الصوت الطبيعي الحقيقي داخل مجلد الأصوات لسماع هذا الصوت",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = ReadingColors.InkSoft,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // خيارات الصور الأربعة (من العناصر الـ 13 ذات الأصوات الحقيقية فقط)
        val rows = remember(options) { options.chunked(2) }
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { opt ->
                    val isRight = solved && opt.id == targetItem.id
                    val isWrong = wrongPickedId == opt.id
                    PlayfulBouncyButton(
                        onClick = {
                            if (solved) return@PlayfulBouncyButton
                            if (opt.id == targetItem.id) {
                                solved = true
                                wrongPickedId = null
                                val encouragement = if (roundIdx % 2 == 0) {
                                    "ممتاز يا بطل!"
                                } else {
                                    "أحسنت يا بطل!"
                                }
                                onRoundWon(targetItem, encouragement)
                                scope.launch {
                                    delay(1900L)
                                    if ((roundIdx + 1) % soundDeck.size == 0) {
                                        roundIdx = 0
                                        deckSeed++
                                    } else {
                                        roundIdx++
                                    }
                                }
                            } else {
                                wrongPickedId = opt.id
                                engine.playGentleTryAgain()
                                vocabSoundPlayer.speakOfflinePriority("حاول مرة أخرى يا بطل!")
                                scope.launch {
                                    wrongCardShake.snapTo(0f)
                                    repeat(3) {
                                        wrongCardShake.animateTo(12f, tween(48))
                                        wrongCardShake.animateTo(-12f, tween(48))
                                    }
                                    wrongCardShake.animateTo(0f, tween(50))
                                }
                            }
                        },
                        backgroundColor = when {
                            isRight -> Color(0xFFDCFCE7)
                            isWrong -> Color(0xFFFEE2E2)
                            else -> Color.White
                        },
                        shadowColor = when {
                            isRight -> ReadingColors.MeadowGreen
                            isWrong -> Color(0xFFEF4444)
                            else -> Color(0xFFCBD5E1)
                        },
                        cornerRadius = 24.dp,
                        lipDepth = 5.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(150.dp)
                            .graphicsLayer {
                                if (isWrong) {
                                    translationX = wrongCardShake.value
                                }
                            },
                        testTagValue = "vocab_disc_opt_${opt.id}"
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VocabVectorArtCanvas(
                                itemId = opt.id,
                                isSilhouette = false,
                                modifier = Modifier.size(88.dp)
                            )
                            if (isRight) {
                                Text(
                                    text = opt.arabicWord,
                                    fontFamily = ReadingTajawalFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                    color = ReadingColors.MeadowShadow
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. لعبة "الشكل وظلّه" — بدون Modifier.offset ومع طبقة السحب العلوية الكاملة
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun VocabShadowDragDropGameContent(
    isSpeaking: Boolean,
    engine: ReadingAudioAndProgressEngine,
    vocabSoundPlayer: RealVocabularySoundPlayer,
    activeDraggingItemId: String?,
    magneticHoverShadowId: String?,
    onStartOverlayDrag: (VocabLibraryItem, Offset, Float, Float) -> Unit,
    onUpdateOverlayDrag: (Float, Float, Map<String, Offset>) -> Unit,
    onEndOverlayDrag: (
        shadowCenters: Map<String, Offset>,
        onSnappedMatched: (VocabLibraryItem) -> Unit,
        onMissedDrop: (VocabLibraryItem) -> Unit
    ) -> Unit,
    onSetCompleted: (Int, VocabLibraryItem) -> Unit
) {
    var setIndex by remember { mutableIntStateOf(0) }
    val currentSet = remember(setIndex) {
        val start = (setIndex * 3) % oasisVocabLibraryItems.size
        List(3) { i -> oasisVocabLibraryItems[(start + i) % oasisVocabLibraryItems.size] }
    }
    val shuffledPieces = remember(setIndex) {
        listOf(currentSet[2], currentSet[0], currentSet[1])
    }

    val snappedIds = remember(setIndex) { mutableStateMapOf<String, Boolean>() }
    val shadowCentersInRoot = remember(setIndex) { mutableStateMapOf<String, Offset>() }
    val pieceHomeCentersInRoot = remember(setIndex) { mutableStateMapOf<String, Offset>() }
    val pieceSizesPx = remember(setIndex) { mutableStateMapOf<String, Pair<Float, Float>>() }
    var statusText by remember(setIndex) { mutableStateOf("اسحب كل شكل ملوّن وأفلته فوق ظلّه المطابق!") }

    val scope = rememberCoroutineScope()
    val haloAnim = rememberInfiniteTransition(label = "magnetic_shadow_halo")
    val haloPulse by haloAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "magnetic_halo_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // بطاقة الإرشاد
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(2.dp, ReadingColors.BerryPurple.copy(alpha = 0.4f)),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReadingMascotCanvas(
                    modifier = Modifier.size(54.dp),
                    isSpeaking = isSpeaking,
                    isCelebrating = snappedIds.size >= currentSet.size
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "لعبة الشكل وظلّه المغناطيسية",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = ReadingColors.InkDark
                    )
                    Text(
                        text = statusText,
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = ReadingColors.InkSoft
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (snappedIds.size >= 3) ReadingColors.MeadowGreen else Color(0xFFF3E8FF)
                ) {
                    Text(
                        text = "${snappedIds.size}/3",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.5.sp,
                        color = if (snappedIds.size >= 3) Color.White else ReadingColors.BerryShadow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // منطقة الظلال الداكنة (مع توهج مغناطيسي نابض أخضر/ذهبي عند الاقتراب)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFEFF6FF),
            border = BorderStroke(2.5.dp, Color(0xFF93C5FD)),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ظلال الأشكال — أسقط الشكل الملوّن فوق ظلّه",
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = Color(0xFF1D4ED8)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    currentSet.forEach { target ->
                        val isSnapped = snappedIds[target.id] == true
                        val isMagneticHover = magneticHoverShadowId == target.id && !isSnapped
                        val hoverScale = if (isMagneticHover) 1.05f + haloPulse * 0.04f else 1f

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(138.dp)
                                .onGloballyPositioned { coords ->
                                    val b = coords.boundsInRoot()
                                    shadowCentersInRoot[target.id] = Offset(
                                        x = (b.left + b.right) / 2f,
                                        y = (b.top + b.bottom) / 2f
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isMagneticHover) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                ReadingColors.MeadowGreen.copy(alpha = 0.42f + haloPulse * 0.25f),
                                                ReadingColors.SunYellow.copy(alpha = 0.28f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.maxDimension * (0.58f + haloPulse * 0.08f)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = when {
                                    isSnapped -> Color(0xFFDCFCE7)
                                    isMagneticHover -> Color(0xFFFEFCE8)
                                    else -> Color.White
                                },
                                border = BorderStroke(
                                    width = if (isSnapped || isMagneticHover) 3.5.dp else 2.dp,
                                    color = when {
                                        isSnapped -> ReadingColors.MeadowGreen
                                        isMagneticHover -> ReadingColors.SunYellow
                                        else -> Color(0xFF94A3B8)
                                    }
                                ),
                                shadowElevation = if (isMagneticHover) 10.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = hoverScale
                                        scaleY = hoverScale
                                    }
                                    .testTag("shadow_target_${target.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    VocabVectorArtCanvas(
                                        itemId = target.id,
                                        isSilhouette = !isSnapped,
                                        silhouetteColor = if (isMagneticHover) Color(0xFF065F46) else Color(0xFF1E293B),
                                        modifier = Modifier.size(78.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = when {
                                            isSnapped -> target.arabicWord
                                            isMagneticHover -> "أفلِت هنا!"
                                            else -> "ما هذا الظل؟"
                                        },
                                        fontFamily = ReadingTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = when {
                                            isSnapped -> ReadingColors.MeadowShadow
                                            isMagneticHover -> ReadingColors.CoralShadow
                                            else -> ReadingColors.InkSoft
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // منطقة الأشكال الملوّنة القابلة للسحب عبر الطبقة العلوية الكاملة (بدون أي قصّ أو انعكاس)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            border = BorderStroke(2.dp, Color(0xFFFDE68A)),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "اسحب الشكل الملوّن بحرّية نحو ظلّه الصحيح",
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = ReadingColors.CoralShadow
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    shuffledPieces.forEach { piece ->
                        val isSnapped = snappedIds[piece.id] == true
                        val isBeingDragged = activeDraggingItemId == piece.id

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(128.dp)
                                .onGloballyPositioned { coords ->
                                    val b = coords.boundsInRoot()
                                    pieceHomeCentersInRoot[piece.id] = Offset(
                                        x = (b.left + b.right) / 2f,
                                        y = (b.top + b.bottom) / 2f
                                    )
                                    pieceSizesPx[piece.id] = (b.right - b.left) to (b.bottom - b.top)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSnapped) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xFFF0FDF4),
                                    border = BorderStroke(1.5.dp, ReadingColors.MeadowGreen.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        PlayfulCheckIcon(tint = ReadingColors.MeadowGreen, modifier = Modifier.size(30.dp))
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = piece.cardColor,
                                    border = BorderStroke(2.dp, piece.category.accent),
                                    shadowElevation = if (isBeingDragged) 0.dp else 4.dp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = if (isBeingDragged) 0.25f else 1f
                                        }
                                        .testTag("shadow_piece_${piece.id}")
                                        .pointerInput(piece.id, setIndex) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    val homeCenter = pieceHomeCentersInRoot[piece.id] ?: Offset.Zero
                                                    val dims = pieceSizesPx[piece.id] ?: (size.width.toFloat() to size.height.toFloat())
                                                    onStartOverlayDrag(piece, homeCenter, dims.first, dims.second)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    onUpdateOverlayDrag(dragAmount.x, dragAmount.y, shadowCentersInRoot.toMap())
                                                },
                                                onDragEnd = {
                                                    onEndOverlayDrag(
                                                        shadowCentersInRoot.toMap(),
                                                        { matchedItem ->
                                                            snappedIds[matchedItem.id] = true
                                                            statusText = "تطابق رائع! هذا (${matchedItem.arabicWord})"
                                                            engine.playPuzzleSnap()
                                                            vocabSoundPlayer.playItemSoundThenWord(matchedItem, speakWordAfter = true)
                                                            if (snappedIds.size >= currentSet.size) {
                                                                scope.launch {
                                                                    delay(850L)
                                                                    onSetCompleted(setIndex, matchedItem)
                                                                }
                                                            }
                                                        },
                                                        { missedItem ->
                                                            statusText = "حاول مجدداً! طابق (${missedItem.arabicWord}) مع ظلّه الصحيح"
                                                            engine.playGentleTryAgain()
                                                        }
                                                    )
                                                },
                                                onDragCancel = {
                                                    onEndOverlayDrag(shadowCentersInRoot.toMap(), {}, {})
                                                }
                                            )
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        VocabVectorArtCanvas(
                                            itemId = piece.id,
                                            isSilhouette = false,
                                            modifier = Modifier.size(74.dp)
                                        )
                                        Text(
                                            text = piece.arabicWord,
                                            fontFamily = ReadingTajawalFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = ReadingColors.InkDark,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // زر مجموعة أشكال جديدة
        PlayfulBouncyButton(
            onClick = {
                vocabSoundPlayer.stopCurrentPlayback()
                engine.playTapPop()
                setIndex++
                statusText = "مجموعة جديدة! اسحب كل شكل ملوّن إلى ظلّه"
            },
            backgroundColor = if (snappedIds.size >= 3) ReadingColors.MeadowGreen else ReadingColors.BerryPurple,
            shadowColor = if (snappedIds.size >= 3) ReadingColors.MeadowShadow else ReadingColors.BerryShadow,
            cornerRadius = 22.dp,
            lipDepth = 5.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth(),
            testTagValue = "shadow_game_next_set_btn"
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayfulStarIcon(filled = true, modifier = Modifier.size(20.dp))
                Text(
                    text = if (snappedIds.size >= 3) "مجموعة أشكال جديدة!" else "تغيير الأشكال",
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
