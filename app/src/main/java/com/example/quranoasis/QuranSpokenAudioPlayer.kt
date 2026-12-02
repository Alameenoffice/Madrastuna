package com.example.quranoasis

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.reading.ReadingAudioAndProgressEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * حالة مشغّل صوت الأدعية والأخلاق الأوفلاين.
 */
data class QuranSpokenAudioState(
    val isSpeaking: Boolean = false,
    val activeSpeechKey: String? = null,
    val audioMissingNotice: Boolean = false
)

/**
 * مشغّل صوت الأدعية والآداب الأوفلاين (`QuranSpokenAudioPlayer`):
 * - يطابق 100% خوارزمية الهاش (MD5-12) ومسار الملفات الموحّد في التطبيق:
 *   filesDir/reading_audio/{md5_12}.mp3 ثم assets/reading_audio/{md5_12}.mp3.
 * - لا يستخدم Android TTS إطلاقاً، ولا ينهار أبداً إذا لم يكن ملف الـ MP3 مُنزّلاً بعد؛
 *   بل يُظهر تفاعلاً بصرياً هادئاً (موجات صوتية ناعمة ورسالة لطيفة غير مزعجة) مع استمرار التعلّم بسلاسة.
 */
class QuranSpokenAudioPlayer(private val appContext: Context) {

    private val _state = MutableStateFlow(QuranSpokenAudioState())
    val state: StateFlow<QuranSpokenAudioState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var visualFallbackJob: Job? = null
    private var isReleased: Boolean = false

    /**
     * يشغّل عبارة صوتية مطابقة حرفياً لما في QuranOasisSpokenCatalog عبر بصمة MD5-12 من reading_audio/.
     */
    fun speak(text: String, speechKey: String = text) {
        if (isReleased) return
        val normalized = normalizeText(text)
        if (normalized.isEmpty()) return

        stopInternal(clearMissingNotice = false)

        val settings = QuranOasisProgressStore.loadAudioSettings(appContext)
        val effectiveVolume = if (settings.recitationVoiceEnabled) {
            settings.voiceVolume.coerceIn(0f, 1f)
        } else {
            0f
        }

        val fileName = audioFileNameForText(normalized)
        val started = playFromLocalOrAssets(fileName = fileName, volume = effectiveVolume, speechKey = speechKey)

        if (!started) {
            // تفاعل بصري هادئ (موجات نابضة لمدة قصيرة + تنبيه لطيف) دون أي انهيار أو Android TTS
            _state.update {
                it.copy(
                    isSpeaking = true,
                    activeSpeechKey = speechKey,
                    audioMissingNotice = true
                )
            }
            visualFallbackJob = scope.launch {
                delay(1800L)
                _state.update { current ->
                    if (current.activeSpeechKey == speechKey) {
                        current.copy(isSpeaking = false, activeSpeechKey = null)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun stop() {
        stopInternal(clearMissingNotice = false)
    }

    fun dismissMissingNotice() {
        _state.update { it.copy(audioMissingNotice = false) }
    }

    fun release() {
        isReleased = true
        stopInternal(clearMissingNotice = true)
        scope.cancel()
    }

    private fun playFromLocalOrAssets(fileName: String, volume: Float, speechKey: String): Boolean {
        // 1) التحقق من الذاكرة المحلية: filesDir/reading_audio/{fileName}
        val localFile = File(File(appContext.filesDir, AUDIO_DIR_NAME), fileName)
        if (localFile.exists() && localFile.length() >= MIN_VALID_BYTES) {
            return startMediaPlayerFromFile(localFile, volume, speechKey)
        }

        // 2) التحقق من نسخة مستخرجة مسبقاً في cacheDir/reading_audio/{fileName}
        val cacheDir = File(appContext.cacheDir, AUDIO_DIR_NAME)
        val cachedFile = File(cacheDir, fileName)
        if (cachedFile.exists() && cachedFile.length() >= MIN_VALID_BYTES) {
            return startMediaPlayerFromFile(cachedFile, volume, speechKey)
        }

        // 3) القراءة المباشرة من assets/reading_audio/{fileName} عبر openFd (إذا كان غير مضغوط)
        val assetPath = "$AUDIO_DIR_NAME/$fileName"
        val directStarted = runCatching {
            appContext.assets.openFd(assetPath).use { afd ->
                startMediaPlayer { mp ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }.also { ok ->
                    if (ok) applyVolumeAndMarkSpeaking(volume, speechKey)
                }
            }
        }.getOrDefault(false)
        if (directStarted) return true

        // 4) استخراج لمرة واحدة إلى cacheDir في حال كان الملف مضغوطاً داخل حزمة الـ APK
        val extracted = runCatching {
            if (!cacheDir.exists()) cacheDir.mkdirs()
            appContext.assets.open(assetPath).use { input ->
                FileOutputStream(cachedFile).use { output ->
                    input.copyTo(output)
                }
            }
            cachedFile.exists() && cachedFile.length() >= MIN_VALID_BYTES
        }.getOrDefault(false)

        if (extracted) {
            return startMediaPlayerFromFile(cachedFile, volume, speechKey)
        }

        return false
    }

    private fun startMediaPlayerFromFile(file: File, volume: Float, speechKey: String): Boolean {
        val ok = startMediaPlayer { mp ->
            mp.setDataSource(file.absolutePath)
        }
        if (ok) applyVolumeAndMarkSpeaking(volume, speechKey)
        return ok
    }

    private fun startMediaPlayer(configureSource: (MediaPlayer) -> Unit): Boolean {
        releaseMediaPlayer()
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                configureSource(this)
                setOnCompletionListener {
                    releaseMediaPlayer()
                    _state.update {
                        it.copy(isSpeaking = false, activeSpeechKey = null)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    _state.update {
                        it.copy(isSpeaking = false, activeSpeechKey = null, audioMissingNotice = true)
                    }
                    true
                }
                prepare()
            }
            mediaPlayer = mp
            true
        } catch (_: Throwable) {
            releaseMediaPlayer()
            false
        }
    }

    private fun applyVolumeAndMarkSpeaking(volume: Float, speechKey: String) {
        val mp = mediaPlayer ?: return
        runCatching {
            mp.setVolume(volume, volume)
            mp.start()
            _state.update {
                it.copy(
                    isSpeaking = true,
                    activeSpeechKey = speechKey,
                    audioMissingNotice = false
                )
            }
        }.onFailure {
            releaseMediaPlayer()
            _state.update {
                it.copy(isSpeaking = false, activeSpeechKey = null, audioMissingNotice = true)
            }
        }
    }

    private fun stopInternal(clearMissingNotice: Boolean) {
        visualFallbackJob?.cancel()
        visualFallbackJob = null
        releaseMediaPlayer()
        _state.update { current ->
            current.copy(
                isSpeaking = false,
                activeSpeechKey = null,
                audioMissingNotice = if (clearMissingNotice) false else current.audioMissingNotice
            )
        }
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    companion object {
        private const val AUDIO_DIR_NAME = "reading_audio"
        private const val MIN_VALID_BYTES = 128L
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val HEX_CHARS = "0123456789abcdef".toCharArray()

        fun normalizeText(text: String): String =
            text.trim().replace(WHITESPACE_REGEX, " ")

        /**
         * مطابقة 100% لدالة ReadingAudioAndProgressEngine.audioFileNameForText:
         * MD5(UTF-8(trim + single-space)) -> أول 12 حرفاً صغيراً + ".mp3".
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
    }
}
