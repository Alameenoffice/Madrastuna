package com.example.mathoasis

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.ui.graphics.Color
import com.example.reading.ReadingAudioAndProgressEngine
import com.example.reading.ReadingOasisSoundEngine
import com.example.reading.ReadingSoundSettings
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume

/**
 * مستويات التدرّج الذكي في واحة الرياضيات (تُحدّد تلقائياً حسب صف الطالب مع حرية التبديل).
 */
enum class MathDifficultyLevel(
    val title: String,
    val gradesLabel: String,
    val accentColor: Color,
    val shadowColor: Color,
    val spokenTitle: String
) {
    EASY(
        title = "سهل",
        gradesLabel = "الصف 1 – 2",
        accentColor = Color(0xFF06B6D4),
        shadowColor = Color(0xFF0E7490),
        spokenTitle = MathOasisSpokenCatalog.LEVEL_EASY
    ),
    MEDIUM(
        title = "متوسط",
        gradesLabel = "الصف 3 – 4",
        accentColor = Color(0xFFFF7A59),
        shadowColor = Color(0xFFC2410C),
        spokenTitle = MathOasisSpokenCatalog.LEVEL_MEDIUM
    ),
    ADVANCED(
        title = "متقدم",
        gradesLabel = "الصف 5 – 6",
        accentColor = Color(0xFF8B5CF6),
        shadowColor = Color(0xFF6D28D9),
        spokenTitle = MathOasisSpokenCatalog.LEVEL_ADVANCED
    );

    companion object {
        fun detectFromGrade(rawGrade: String): MathDifficultyLevel {
            val clean = rawGrade
                .replace("الصف", "")
                .replace("أ", "ا")
                .replace("إ", "ا")
                .replace("آ", "ا")
                .trim()
            return when {
                clean.contains("خامس") || clean.contains("سادس") ||
                    clean.contains("5") || clean.contains("6") ||
                    clean.contains("٥") || clean.contains("٦") -> ADVANCED
                clean.contains("ثالث") || clean.contains("رابع") ||
                    clean.contains("3") || clean.contains("4") ||
                    clean.contains("٣") || clean.contains("٤") -> MEDIUM
                else -> EASY
            }
        }
    }
}

/**
 * جزر واحة الرياضيات الأربع المتميّزة (ثابتة المعالم على الخريطة).
 */
enum class MathIslandId(
    val title: String,
    val landmarkSubtitle: String,
    val primaryColor: Color,
    val shadowColor: Color,
    val softBgColor: Color,
    val accentGold: Color
) {
    NUMBERS_AND_TEN(
        title = "جزيرة الأرقام والعشرة",
        landmarkSubtitle = "شاطئ المكعبات المضيئة",
        primaryColor = Color(0xFF06B6D4),
        shadowColor = Color(0xFF0E7490),
        softBgColor = Color(0xFFECFEFF),
        accentGold = Color(0xFFFBBF24)
    ),
    JUMP_AND_OPERATIONS(
        title = "وادي القفز والعمليات",
        landmarkSubtitle = "جسر النهر الأخضر",
        primaryColor = Color(0xFF10B981),
        shadowColor = Color(0xFF047857),
        softBgColor = Color(0xFFECFDF5),
        accentGold = Color(0xFFFF7A59)
    ),
    MOTION_AND_MEASUREMENT(
        title = "مدينة الحركة والقياس",
        landmarkSubtitle = "محطة القطار وبرج الساعة",
        primaryColor = Color(0xFF3B82F6),
        shadowColor = Color(0xFF1D4ED8),
        softBgColor = Color(0xFFEFF6FF),
        accentGold = Color(0xFF8B5CF6)
    ),
    PUZZLE_CASTLE(
        title = "قلعة الألغاز والذكاء",
        landmarkSubtitle = "برج الكنز الذهبي",
        primaryColor = Color(0xFFF97316),
        shadowColor = Color(0xFFC2410C),
        softBgColor = Color(0xFFFFF7ED),
        accentGold = Color(0xFFA855F7)
    )
}

/**
 * الألعاب والتحديات التفاعلية الـ 12 موزّعة على الجزر الأربع.
 */
enum class MathGameId(
    val island: MathIslandId,
    val title: String,
    val shortSubtitle: String,
    val accentColor: Color,
    val shadowColor: Color,
    val instructionSpoken: String
) {
    WRITE_DIGIT(
        island = MathIslandId.NUMBERS_AND_TEN,
        title = "اكتب الرقم ٠-٩",
        shortSubtitle = "تتبّع النجمة الذهبية لرسم الأرقام",
        accentColor = Color(0xFF06B6D4),
        shadowColor = Color(0xFF0E7490),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_WRITE_DIGIT
    ),
    TEN_FRAME(
        island = MathIslandId.NUMBERS_AND_TEN,
        title = "أصدقاء العشرة",
        shortSubtitle = "لوحة الخانات المغناطيسية الذكية",
        accentColor = Color(0xFFF59E0B),
        shadowColor = Color(0xFFB45309),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_TEN_FRAME
    ),
    VISUAL_BASKET(
        island = MathIslandId.JUMP_AND_OPERATIONS,
        title = "السلة البصرية",
        shortSubtitle = "اجمع واطرح بسحب التفاحات بفيزياء ممتعة",
        accentColor = Color(0xFF10B981),
        shadowColor = Color(0xFF047857),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_BASKET_ADD
    ),
    NUMBER_LINE(
        island = MathIslandId.JUMP_AND_OPERATIONS,
        title = "خط الأعداد التفاعلي",
        shortSubtitle = "اقفز مع الأرنب قفزات حقيقية متتالية",
        accentColor = Color(0xFFFF7A59),
        shadowColor = Color(0xFFC2410C),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_NUMBER_LINE
    ),
    BALANCE_SCALE(
        island = MathIslandId.MOTION_AND_MEASUREMENT,
        title = "ميزان التوازن الفيزيائي",
        shortSubtitle = "قارن بين الأعداد بإشارات < و > و =",
        accentColor = Color(0xFF0EA5E9),
        shadowColor = Color(0xFF0369A1),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_BALANCE_COMPARE
    ),
    NUMBER_TRAIN(
        island = MathIslandId.MOTION_AND_MEASUREMENT,
        title = "قطار الأرقام",
        shortSubtitle = "ألحق العربة المفقودة وانطلق بالقطار",
        accentColor = Color(0xFF6366F1),
        shadowColor = Color(0xFF4338CA),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_NUMBER_TRAIN
    ),
    MATH_BALLOONS(
        island = MathIslandId.MOTION_AND_MEASUREMENT,
        title = "بالونات الحساب",
        shortSubtitle = "فرقع البالون صاحب الناتج الصحيح",
        accentColor = Color(0xFFEC4899),
        shadowColor = Color(0xFFBE185D),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_BALLOONS
    ),
    INTERACTIVE_CLOCK(
        island = MathIslandId.MOTION_AND_MEASUREMENT,
        title = "الساعة والأشكال",
        shortSubtitle = "أدر عقارب الساعة وطابق الأشكال الهندسية",
        accentColor = Color(0xFF8B5CF6),
        shadowColor = Color(0xFF6D28D9),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_CLOCK
    ),
    SECRET_BOX(
        island = MathIslandId.PUZZLE_CASTLE,
        title = "الصندوق السري",
        shortSubtitle = "اكتشف العدد المجهول داخل الصندوق",
        accentColor = Color(0xFFF97316),
        shadowColor = Color(0xFFC2410C),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_SECRET_BOX
    ),
    PATTERN_PUZZLE(
        island = MathIslandId.PUZZLE_CASTLE,
        title = "لغز الأنماط",
        shortSubtitle = "أكمل السلسلة بالشكل أو الرقم المناسب",
        accentColor = Color(0xFFA855F7),
        shadowColor = Color(0xFF7E22CE),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_PATTERN
    ),
    FRUIT_SCALE(
        island = MathIslandId.PUZZLE_CASTLE,
        title = "ميزان الفواكه المصوّر",
        shortSubtitle = "اكتشف قيمة الفواكه ووازن الكفّتين",
        accentColor = Color(0xFF14B8A6),
        shadowColor = Color(0xFF0F766E),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_FRUIT_BALANCE
    ),
    RESULTS_MAZE(
        island = MathIslandId.PUZZLE_CASTLE,
        title = "متاهة النواتج",
        shortSubtitle = "اعبر البلاطات الصحيحة نحو الكأس الذهبي",
        accentColor = Color(0xFFEAB308),
        shadowColor = Color(0xFFA16207),
        instructionSpoken = MathOasisSpokenCatalog.INSTR_MAZE
    );

    companion object {
        fun gamesForIsland(island: MathIslandId): List<MathGameId> =
            entries.filter { it.island == island }
    }
}

data class MathProgressState(
    val gameStars: Map<String, Int> = emptyMap(),
    val bonusStars: Int = 0,
    val masteredDigits: Set<Int> = emptySet(),
    val island1StarsOverride: Int = 0,
    val island2StarsOverride: Int = 0,
    val island3StarsOverride: Int = 0,
    val island4StarsOverride: Int = 0,
    val updatedAt: Long = 0L
) {
    val totalStars: Int
        get() = gameStars.values.sum() + bonusStars

    val mathStars: Int
        get() = totalStars

    val mathIsland1Stars: Int
        get() = maxOf(
            (starsForGame(MathGameId.WRITE_DIGIT) + starsForGame(MathGameId.TEN_FRAME)).coerceIn(0, 3),
            island1StarsOverride.coerceIn(0, 3)
        )

    val mathIsland2Stars: Int
        get() = maxOf(
            (starsForGame(MathGameId.VISUAL_BASKET) + starsForGame(MathGameId.NUMBER_LINE)).coerceIn(0, 3),
            island2StarsOverride.coerceIn(0, 3)
        )

    val mathIsland3Stars: Int
        get() = maxOf(
            (starsForGame(MathGameId.BALANCE_SCALE) + starsForGame(MathGameId.NUMBER_TRAIN)).coerceIn(0, 3),
            island3StarsOverride.coerceIn(0, 3)
        )

    val mathIsland4Stars: Int
        get() = maxOf(
            (starsForGame(MathGameId.MATH_BALLOONS) +
                starsForGame(MathGameId.INTERACTIVE_CLOCK) +
                starsForGame(MathGameId.SECRET_BOX) +
                starsForGame(MathGameId.PATTERN_PUZZLE) +
                starsForGame(MathGameId.FRUIT_SCALE) +
                starsForGame(MathGameId.RESULTS_MAZE)).coerceIn(0, 3),
            island4StarsOverride.coerceIn(0, 3)
        )

    fun starsForGame(gameId: MathGameId): Int =
        (gameStars[gameId.name] ?: 0).coerceIn(0, 3)

    fun starsForIsland(island: MathIslandId): Int =
        MathGameId.gamesForIsland(island).sumOf { starsForGame(it) }

    fun maxStarsForIsland(island: MathIslandId): Int =
        MathGameId.gamesForIsland(island).size * 3
}

/**
 * إعدادات صوت واهتزاز واحة الرياضيات الذكية المحفوظة محلياً في SharedPreferences.
 */
data class MathOasisAudioSettings(
    val voiceEnabled: Boolean = true,
    val voiceVolume: Float = 0.92f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.88f,
    val hapticsEnabled: Boolean = true
)

/**
 * محرك الصوت الأوفلاين الموحّد وحفظ التقدم لواحة الرياضيات الذكية:
 * - يقرأ نفس حزمة الصوت الأوفلاين: assets/reading_audio/{md5(normalize(text)).take(12)}.mp3
 * - خالٍ تماماً من Android TextToSpeech.
 * - يشارك مؤثرات الفقاعات والزايلوفون والموسيقى الهادئة مع خفض تلقائي ذكي (Audio Ducking).
 */
class MathOasisAudioAndProgressEngine(
    context: Context,
    private val schoolCode: String,
    private val studentId: String,
    private val studentName: String = "",
    private val studentGrade: String = "",
    val isStudentParticipant: Boolean = true
) {
    private val appContext = context.applicationContext
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var activeMediaPlayer: MediaPlayer? = null
    private var sequenceJob: Job? = null
    private val activeScreenToken = AtomicLong(0L)
    private val progressLock = Any()

    @Volatile
    private var isReleased = false

    private val soundEngine = ReadingOasisSoundEngine(appContext)
    val soundSettings: StateFlow<ReadingSoundSettings> = soundEngine.settings

    private val localProgressId: String = if (isStudentParticipant) {
        studentId
    } else {
        "staff_preview_${sanitize(studentId, "staff")}"
    }

    private val _progress = MutableStateFlow(loadProgress(appContext, schoolCode, localProgressId))
    val progress: StateFlow<MathProgressState> = _progress.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _audioSettings = MutableStateFlow(loadAudioSettings(appContext))
    val audioSettings: StateFlow<MathOasisAudioSettings> = _audioSettings.asStateFlow()

    init {
        soundEngine.setSfxEnabled(_audioSettings.value.sfxEnabled)
        engineScope.launch {
            _isSpeaking.collect { speakingNow ->
                soundEngine.setVoiceoverSpeaking(speakingNow)
            }
        }
        if (isStudentParticipant) {
            syncFromCloudInBackground()
        }
    }

    fun updateAudioSettings(newSettings: MathOasisAudioSettings) {
        val clamped = newSettings.copy(
            voiceVolume = newSettings.voiceVolume.coerceIn(0f, 1f),
            sfxVolume = newSettings.sfxVolume.coerceIn(0f, 1f)
        )
        _audioSettings.value = clamped
        saveAudioSettings(appContext, clamped)
        soundEngine.setSfxEnabled(clamped.sfxEnabled)
        if (!clamped.voiceEnabled || clamped.voiceVolume <= 0.01f) {
            stopAllOasisAudio()
        } else {
            runCatching {
                activeMediaPlayer?.setVolume(clamped.voiceVolume, clamped.voiceVolume)
            }
        }
    }

    fun registerActiveScreen(): Long = activeScreenToken.incrementAndGet()

    /**
     * إيقاف فوري وشامل لجميع أصوات واحة الرياضيات النشطة.
     */
    fun stopAllOasisAudio() {
        sequenceJob?.cancel()
        sequenceJob = null
        stopActiveMediaPlayer()
        _isSpeaking.value = false
        soundEngine.setVoiceoverSpeaking(false)
    }

    fun stopAllOasisAudioOnDispose(token: Long) {
        if (activeScreenToken.get() <= token) {
            stopAllOasisAudio()
        }
    }

    fun speak(text: String) {
        if (isReleased) return
        val cleaned = normalizeText(text)
        if (cleaned.isEmpty()) return
        speakSequence(cleaned)
    }

    fun speakNumber(number: Int) {
        val parts = MathOasisSpokenCatalog.spokenPartsForNumber(number)
        if (parts.isNotEmpty()) {
            speakSequence(*parts.toTypedArray())
        }
    }

    fun speakSequence(vararg parts: String) {
        if (isReleased) return
        val currentAudio = _audioSettings.value
        if (!currentAudio.voiceEnabled || currentAudio.voiceVolume <= 0.01f) return
        val cleanedParts = parts.map { normalizeText(it) }.filter { it.isNotEmpty() }
        if (cleanedParts.isEmpty()) return

        stopAllOasisAudio()
        sequenceJob = engineScope.launch {
            _isSpeaking.value = true
            try {
                cleanedParts.forEachIndexed { index, part ->
                    val played = playSingleOfflineMp3AndAwait(part, currentAudio.voiceVolume)
                    if (played && index < cleanedParts.lastIndex) {
                        delay(110L)
                    }
                }
            } finally {
                stopActiveMediaPlayer()
                _isSpeaking.value = false
            }
        }
    }

    fun speakPreview(text: String, volumeOverride: Float? = null) {
        if (isReleased) return
        val cleaned = normalizeText(text)
        if (cleaned.isEmpty()) return
        val vol = (volumeOverride ?: _audioSettings.value.voiceVolume).coerceIn(0.08f, 1f)
        stopAllOasisAudio()
        sequenceJob = engineScope.launch {
            _isSpeaking.value = true
            try {
                playSingleOfflineMp3AndAwait(cleaned, vol)
            } finally {
                stopActiveMediaPlayer()
                _isSpeaking.value = false
            }
        }
    }

    fun playEncouragement(isSuccess: Boolean) {
        val phrase = if (isSuccess) {
            SUCCESS_PHRASES.random()
        } else {
            TRY_AGAIN_PHRASES.random()
        }
        speak(phrase)
    }

    fun playTapPop() = soundEngine.playSoftTap()
    fun playSuccessChime() = soundEngine.playSoftSuccessChime()
    fun playVictoryFanfare() = soundEngine.playSoftVictoryFanfare()
    fun playPuzzleSnap() = soundEngine.playPuzzleSnap()
    fun playGentleTryAgain() = soundEngine.playGentleTryAgain()

    fun setSfxEnabled(enabled: Boolean) = soundEngine.setSfxEnabled(enabled)
    fun setBgMusicEnabled(enabled: Boolean) = soundEngine.setBgMusicEnabled(enabled)
    fun setBgMusicVolume(volume: Float) = soundEngine.setBgMusicVolume(volume)
    fun pauseBackgroundAudio() = soundEngine.pauseForLifecycle()
    fun resumeBackgroundAudio() = soundEngine.resumeForLifecycle()

    fun recordGameStarWin(gameId: MathGameId, earnedStars: Int = 1): Int {
        val nextState = synchronized(progressLock) {
            val current = _progress.value
            val prevForGame = current.starsForGame(gameId)
            val nextForGame = (prevForGame + earnedStars).coerceAtMost(3)
            val updatedMap = current.gameStars.toMutableMap().apply {
                put(gameId.name, nextForGame)
            }
            val extraBonus = if (prevForGame >= 3) 1 else 0
            val next = current.copy(
                gameStars = updatedMap,
                bonusStars = current.bonusStars + extraBonus,
                updatedAt = System.currentTimeMillis()
            )
            _progress.value = next
            next
        }
        saveProgress(appContext, schoolCode, localProgressId, nextState)
        syncToCloudInBackground(nextState)
        return nextState.totalStars
    }

    fun recordMasteredDigit(digit: Int) {
        if (digit !in 0..9) return
        val nextState = synchronized(progressLock) {
            val current = _progress.value
            if (digit in current.masteredDigits) return
            val next = current.copy(
                masteredDigits = current.masteredDigits + digit,
                updatedAt = System.currentTimeMillis()
            )
            _progress.value = next
            next
        }
        saveProgress(appContext, schoolCode, localProgressId, nextState)
        syncToCloudInBackground(nextState)
    }

    private fun syncFromCloudInBackground() {
        if (!isStudentParticipant) return
        engineScope.launch(Dispatchers.IO) {
            val remote = fetchProgressFromCloudBlocking(schoolCode, studentId) ?: return@launch
            val merged = synchronized(progressLock) {
                val next = mergeProgress(_progress.value, remote)
                _progress.value = next
                next
            }
            saveProgress(appContext, schoolCode, localProgressId, merged)
            if (merged.totalStars > remote.totalStars || merged.masteredDigits.size > remote.masteredDigits.size) {
                pushMathProgressToCloudBlocking(
                    state = merged,
                    schoolCode = schoolCode,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade
                )
            }
        }
    }

    private fun syncToCloudInBackground(state: MathProgressState) {
        if (!isStudentParticipant) return
        engineScope.launch(Dispatchers.IO) {
            pushMathProgressToCloudBlocking(
                state = state,
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade
            )
        }
    }

    private suspend fun playSingleOfflineMp3AndAwait(
        cleanedText: String,
        volume: Float = _audioSettings.value.voiceVolume
    ): Boolean {
        if (isReleased) return false
        val fileName = audioFileNameForText(cleanedText)
        val file = withContext(Dispatchers.IO) { resolveOfflineAudioFile(fileName) } ?: return false
        val clampedVol = volume.coerceIn(0f, 1f)

        return withTimeoutOrNull(9000L) {
            suspendCancellableCoroutine { cont ->
                stopActiveMediaPlayer()
                try {
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(file.absolutePath)
                        setOnCompletionListener { player ->
                            runCatching { player.release() }
                            if (activeMediaPlayer === player) activeMediaPlayer = null
                            if (cont.isActive) cont.resume(true)
                        }
                        setOnErrorListener { player, _, _ ->
                            runCatching { player.release() }
                            if (activeMediaPlayer === player) activeMediaPlayer = null
                            if (cont.isActive) cont.resume(false)
                            true
                        }
                        prepare()
                        setVolume(clampedVol, clampedVol)
                        start()
                    }
                    activeMediaPlayer = mp
                    cont.invokeOnCancellation {
                        stopActiveMediaPlayer()
                    }
                } catch (_: Exception) {
                    stopActiveMediaPlayer()
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    private fun resolveOfflineAudioFile(fileName: String): File? {
        // 1) الذاكرة المحلية للتطبيق: filesDir/reading_audio/{fileName}
        val localFile = File(File(appContext.filesDir, AUDIO_DIR_NAME), fileName)
        if (localFile.exists() && localFile.length() >= MIN_VALID_BYTES) {
            return localFile
        }
        // 2) الأصول المدمجة للعمل دون إنترنت: assets/reading_audio/{fileName} -> cacheDir/reading_audio/{fileName}
        val cacheDir = File(appContext.cacheDir, AUDIO_DIR_NAME).apply { if (!exists()) mkdirs() }
        val cachedFile = File(cacheDir, fileName)
        if (cachedFile.exists() && cachedFile.length() >= MIN_VALID_BYTES) {
            return cachedFile
        }
        return runCatching {
            appContext.assets.open("$AUDIO_DIR_NAME/$fileName").use { input ->
                FileOutputStream(cachedFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (cachedFile.exists() && cachedFile.length() >= MIN_VALID_BYTES) cachedFile else null
        }.getOrNull()
    }

    private fun stopActiveMediaPlayer() {
        val player = activeMediaPlayer
        activeMediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    fun release() {
        isReleased = true
        stopAllOasisAudio()
        runCatching { soundEngine.release() }
        engineScope.cancel()
    }

    companion object {
        private const val AUDIO_DIR_NAME = "reading_audio"
        private const val MIN_VALID_BYTES = 128L
        private const val PREFS_NAME = "math_oasis_progress_prefs"
        private const val BASE_RTDB_URL = "https://madrasati-app-d51dd-default-rtdb.firebaseio.com"
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val HEX_CHARS = "0123456789abcdef".toCharArray()

        private val _progressRevision = MutableStateFlow(0L)
        val progressRevision: StateFlow<Long> = _progressRevision.asStateFlow()

        private val SUCCESS_PHRASES = listOf(
            MathOasisSpokenCatalog.PRAISE_EXCELLENT,
            MathOasisSpokenCatalog.PRAISE_WELL_DONE,
            MathOasisSpokenCatalog.PRAISE_WONDERFUL
        )

        private val TRY_AGAIN_PHRASES = listOf(
            MathOasisSpokenCatalog.TRY_AGAIN_HERO,
            MathOasisSpokenCatalog.TRY_AGAIN_CLOSE
        )

        fun normalizeText(text: String): String =
            text.trim().replace(WHITESPACE_REGEX, " ")

        /**
         * مطابقة 100% لبصمة الصوت في ReadingAudioAndProgressEngine.audioFileNameForText.
         */
        fun audioFileNameForText(text: String): String {
            return runCatching {
                ReadingAudioAndProgressEngine.audioFileNameForText(text)
            }.getOrElse {
                val normalized = normalizeText(text)
                val digest = MessageDigest.getInstance("MD5")
                    .digest(normalized.toByteArray(Charsets.UTF_8))
                val sb = StringBuilder(digest.size * 2)
                for (b in digest) {
                    val u = b.toInt() and 0xFF
                    sb.append(HEX_CHARS[u ushr 4])
                    sb.append(HEX_CHARS[u and 0x0F])
                }
                "${sb.substring(0, 12)}.mp3"
            }
        }

        private fun sanitize(raw: String, fallback: String): String =
            raw.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { fallback }

        private fun prefsKey(schoolCode: String, studentId: String): String =
            "math_${sanitize(schoolCode, "default_school")}_${sanitize(studentId, "guest")}"

        private fun buildMathSyncUrl(schoolCode: String, studentId: String): String? = runCatching {
            val sCode = URLEncoder.encode(sanitize(schoolCode, "default_school"), "UTF-8")
            val sId = URLEncoder.encode(sanitize(studentId, "guest"), "UTF-8")
            "$BASE_RTDB_URL/schools/$sCode/math_progress/$sId.json"
        }.getOrNull()

        private fun buildReadingStudentUrl(schoolCode: String, studentId: String): String? = runCatching {
            val sCode = URLEncoder.encode(sanitize(schoolCode, "default_school"), "UTF-8")
            val sId = URLEncoder.encode(sanitize(studentId, "guest"), "UTF-8")
            "$BASE_RTDB_URL/schools/$sCode/reading_progress/$sId.json"
        }.getOrNull()

        private fun buildReadingStudentMathStarsFieldUrl(schoolCode: String, studentId: String): String? = runCatching {
            val sCode = URLEncoder.encode(sanitize(schoolCode, "default_school"), "UTF-8")
            val sId = URLEncoder.encode(sanitize(studentId, "guest"), "UTF-8")
            "$BASE_RTDB_URL/schools/$sCode/reading_progress/$sId/mathStars.json"
        }.getOrNull()

        private fun parseProgressJson(raw: String): MathProgressState {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            val starsObj = obj.optJSONObject("gameStars")
            if (starsObj != null) {
                val keys = starsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = starsObj.optInt(k, 0).coerceIn(0, 3)
                }
            }
            val digits = mutableSetOf<Int>()
            val digitsArr = obj.optJSONArray("masteredDigits")
            if (digitsArr != null) {
                for (i in 0 until digitsArr.length()) {
                    val d = digitsArr.optInt(i, -1)
                    if (d in 0..9) digits.add(d)
                }
            }
            val parsedBonus = obj.optInt("bonusStars", 0).coerceAtLeast(0)
            val declaredMathStars = maxOf(obj.optInt("mathStars", 0), obj.optInt("totalStars", 0)).coerceAtLeast(0)
            val computedTotal = map.values.sum() + parsedBonus
            val effectiveBonus = if (declaredMathStars > computedTotal) {
                parsedBonus + (declaredMathStars - computedTotal)
            } else {
                parsedBonus
            }
            return MathProgressState(
                gameStars = map,
                bonusStars = effectiveBonus,
                masteredDigits = digits.toSet(),
                island1StarsOverride = obj.optInt("mathIsland1Stars", 0).coerceIn(0, 3),
                island2StarsOverride = obj.optInt("mathIsland2Stars", 0).coerceIn(0, 3),
                island3StarsOverride = obj.optInt("mathIsland3Stars", 0).coerceIn(0, 3),
                island4StarsOverride = obj.optInt("mathIsland4Stars", 0).coerceIn(0, 3),
                updatedAt = maxOf(obj.optLong("lastUpdated", 0L), obj.optLong("updatedAt", 0L))
            )
        }

        private fun serializeProgressJson(
            state: MathProgressState,
            schoolCode: String,
            studentId: String,
            studentName: String = "",
            studentGrade: String = ""
        ): String {
            val obj = JSONObject().apply {
                put("schoolCode", schoolCode)
                put("studentId", studentId)
                put("isStudent", true)
                put("accountRole", "STUDENT")
                if (studentName.isNotBlank()) {
                    put("studentName", studentName)
                }
                if (studentGrade.isNotBlank()) {
                    put("grade", ReadingAudioAndProgressEngine.normalizePrimaryGrade(studentGrade))
                }
                put("mathStars", state.totalStars)
                put("totalStars", state.totalStars)
                put("mathIsland1Stars", state.mathIsland1Stars)
                put("mathIsland2Stars", state.mathIsland2Stars)
                put("mathIsland3Stars", state.mathIsland3Stars)
                put("mathIsland4Stars", state.mathIsland4Stars)
                val starsObj = JSONObject()
                state.gameStars.forEach { (k, v) -> starsObj.put(k, v) }
                put("gameStars", starsObj)
                put("bonusStars", state.bonusStars)
                val digitsArr = JSONArray()
                state.masteredDigits.sorted().forEach { digitsArr.put(it) }
                put("masteredDigits", digitsArr)
                put("updatedAt", state.updatedAt)
                put("lastUpdated", state.updatedAt)
            }
            return obj.toString()
        }

        private fun mergeProgress(
            local: MathProgressState,
            remote: MathProgressState
        ): MathProgressState {
            val mergedGames = local.gameStars.toMutableMap()
            remote.gameStars.forEach { (k, v) ->
                mergedGames[k] = maxOf(mergedGames[k] ?: 0, v.coerceIn(0, 3))
            }
            return MathProgressState(
                gameStars = mergedGames,
                bonusStars = maxOf(local.bonusStars, remote.bonusStars),
                masteredDigits = local.masteredDigits + remote.masteredDigits,
                island1StarsOverride = maxOf(local.mathIsland1Stars, remote.mathIsland1Stars),
                island2StarsOverride = maxOf(local.mathIsland2Stars, remote.mathIsland2Stars),
                island3StarsOverride = maxOf(local.mathIsland3Stars, remote.mathIsland3Stars),
                island4StarsOverride = maxOf(local.mathIsland4Stars, remote.mathIsland4Stars),
                updatedAt = maxOf(local.updatedAt, remote.updatedAt)
            )
        }

        private fun fetchProgressFromCloudBlocking(
            schoolCode: String,
            studentId: String
        ): MathProgressState? {
            val mathUrl = buildMathSyncUrl(schoolCode, studentId)
            val fromMathNode = mathUrl?.let { endpoint ->
                runCatching {
                    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5000
                        readTimeout = 5000
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                            if (raw.isNotBlank() && raw.trim() != "null") parseProgressJson(raw) else null
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
            if (fromMathNode != null) return fromMathNode

            // احتياط: التحقق من حقل mathStars في سجل reading_progress إذا وُجد
            val fallbackUrl = buildReadingStudentMathStarsFieldUrl(schoolCode, studentId) ?: return null
            return runCatching {
                val conn = (URL(fallbackUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4500
                    readTimeout = 4500
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                        val stars = raw.toIntOrNull() ?: 0
                        if (stars > 0) MathProgressState(bonusStars = stars) else null
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }

        private fun pushMathProgressToCloudBlocking(
            state: MathProgressState,
            schoolCode: String,
            studentId: String,
            studentName: String,
            studentGrade: String
        ) {
            // 1) حفظ كامل سجل واحة الرياضيات في عقدة math_progress المعزولة
            buildMathSyncUrl(schoolCode, studentId)?.let { endpoint ->
                runCatching {
                    val payload = serializeProgressJson(
                        state = state,
                        schoolCode = schoolCode,
                        studentId = studentId,
                        studentName = studentName,
                        studentGrade = studentGrade
                    )
                    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "PUT"
                        connectTimeout = 5500
                        readTimeout = 5500
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                    try {
                        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                            writer.write(payload)
                            writer.flush()
                        }
                        conn.responseCode
                    } finally {
                        conn.disconnect()
                    }
                }
            }

            // 2) مزامنة mathStars فوراً داخل سجل الطالب المستخدم في لوحة أبطال الصف دون المساس بحقول القراءة
            val readingStudentUrl = buildReadingStudentUrl(schoolCode, studentId) ?: return
            runCatching {
                var existingRecordExists = false
                val checkConn = (URL(readingStudentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4500
                    readTimeout = 4500
                }
                try {
                    if (checkConn.responseCode in 200..299) {
                        val raw = checkConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                        existingRecordExists = raw.startsWith("{") && raw != "null"
                    }
                } finally {
                    checkConn.disconnect()
                }

                if (existingRecordExists) {
                    val fieldUrl = buildReadingStudentMathStarsFieldUrl(schoolCode, studentId) ?: return@runCatching
                    val putConn = (URL(fieldUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "PUT"
                        connectTimeout = 5000
                        readTimeout = 5000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                    try {
                        OutputStreamWriter(putConn.outputStream, Charsets.UTF_8).use { writer ->
                            writer.write(state.totalStars.toString())
                            writer.flush()
                        }
                        putConn.responseCode
                    } finally {
                        putConn.disconnect()
                    }
                } else {
                    val stub = JSONObject().apply {
                        put("schoolCode", schoolCode)
                        put("studentId", studentId)
                        put("isStudent", true)
                        put("accountRole", "STUDENT")
                        if (studentName.isNotBlank()) put("studentName", studentName)
                        if (studentGrade.isNotBlank()) {
                            put("grade", ReadingAudioAndProgressEngine.normalizePrimaryGrade(studentGrade))
                        }
                        put("totalStars", 0)
                        put("completedLessons", 0)
                        put("bonusStars", 0)
                        put("mathStars", state.totalStars)
                        put("updatedAt", state.updatedAt)
                        put("lastUpdated", state.updatedAt)
                    }
                    val putConn = (URL(readingStudentUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "PUT"
                        connectTimeout = 5500
                        readTimeout = 5500
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                    try {
                        OutputStreamWriter(putConn.outputStream, Charsets.UTF_8).use { writer ->
                            writer.write(stub.toString())
                            writer.flush()
                        }
                        putConn.responseCode
                    } finally {
                        putConn.disconnect()
                    }
                }
            }
        }

        suspend fun refreshFromCloudIfAvailable(
            context: Context,
            schoolCode: String,
            studentId: String
        ): Int = withContext(Dispatchers.IO) {
            val local = loadProgress(context, schoolCode, studentId)
            val remote = fetchProgressFromCloudBlocking(schoolCode, studentId)
            if (remote != null) {
                val merged = mergeProgress(local, remote)
                if (merged.totalStars != local.totalStars ||
                    merged.masteredDigits != local.masteredDigits ||
                    merged.mathIsland1Stars != local.mathIsland1Stars ||
                    merged.mathIsland2Stars != local.mathIsland2Stars ||
                    merged.mathIsland3Stars != local.mathIsland3Stars ||
                    merged.mathIsland4Stars != local.mathIsland4Stars
                ) {
                    saveProgress(context, schoolCode, studentId, merged)
                }
                merged.totalStars
            } else {
                local.totalStars
            }
        }

        fun loadProgress(context: Context, schoolCode: String, studentId: String): MathProgressState {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(prefsKey(schoolCode, studentId), null) ?: return MathProgressState()
            return runCatching {
                parseProgressJson(raw)
            }.getOrDefault(MathProgressState())
        }

        fun saveProgress(
            context: Context,
            schoolCode: String,
            studentId: String,
            state: MathProgressState
        ) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val payload = serializeProgressJson(state, schoolCode, studentId)
            prefs.edit().putString(prefsKey(schoolCode, studentId), payload).apply()
            _progressRevision.value = _progressRevision.value + 1L
        }

        fun loadCachedTotalStars(context: Context, schoolCode: String, studentId: String): Int =
            loadProgress(context, schoolCode, studentId).totalStars

        private const val AUDIO_SETTINGS_PREFS = "math_oasis_audio_settings_prefs"

        fun loadAudioSettings(context: Context): MathOasisAudioSettings {
            val prefs = context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE)
            return MathOasisAudioSettings(
                voiceEnabled = prefs.getBoolean("voice_enabled", true),
                voiceVolume = prefs.getFloat("voice_volume", 0.92f).coerceIn(0f, 1f),
                sfxEnabled = prefs.getBoolean("sfx_enabled", true),
                sfxVolume = prefs.getFloat("sfx_volume", 0.88f).coerceIn(0f, 1f),
                hapticsEnabled = prefs.getBoolean("haptics_enabled", true)
            )
        }

        fun saveAudioSettings(context: Context, settings: MathOasisAudioSettings) {
            val prefs = context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean("voice_enabled", settings.voiceEnabled)
                .putFloat("voice_volume", settings.voiceVolume.coerceIn(0f, 1f))
                .putBoolean("sfx_enabled", settings.sfxEnabled)
                .putFloat("sfx_volume", settings.sfxVolume.coerceIn(0f, 1f))
                .putBoolean("haptics_enabled", settings.hapticsEnabled)
                .apply()
        }
    }
}
