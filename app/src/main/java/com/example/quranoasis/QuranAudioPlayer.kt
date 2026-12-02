package com.example.quranoasis

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * الحالة اللحظية لمشغّل التلاوة البشرية الأوفلاين في محطة المصحف المعلّم.
 */
data class QuranAudioPlayerState(
    val currentSurahNumber: Int = 0,
    val currentAyahIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isPlayAllMode: Boolean = false,
    val repeatCount: Int = 1,
    val currentRepeatIteration: Int = 1,
    val audioMissingHint: Boolean = false
)

/**
 * مشغّل التلاوة البشرية الأوفلاين المستقل لمحطة «المصحف المعلّم»:
 * - يعتمد حصراً على android.media.MediaPlayer وقراءة ملفات التلاوة البشرية من assets:
 *   quran_audio/{surah3}_{ayah3}.mp3 (مثل quran_audio/001_001.mp3).
 * - يُمنع تماماً استخدام أي محرك TTS أو نطق ذكاء اصطناعي للآيات القرآنية.
 * - يدعم عدّاد التكرار (1× / 3× / 5×)، التشغيل المتتابع التلقائي (playAll) مع تحديث التظليل الحي،
 *   والتعامل الهادئ عند عدم توفّر ملفات الصوت دون أي انهيار.
 */
class QuranAudioPlayer(private val appContext: Context) {

    private val _state = MutableStateFlow(QuranAudioPlayerState())
    val state: StateFlow<QuranAudioPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var activeSurah: QuranSurah? = null
    private var isReleased: Boolean = false

    fun bindSurah(surah: QuranSurah) {
        if (activeSurah?.surahNumber != surah.surahNumber) {
            stopInternal(clearMissingHint = true)
            activeSurah = surah
            _state.update {
                it.copy(
                    currentSurahNumber = surah.surahNumber,
                    currentAyahIndex = 0,
                    isPlaying = false,
                    isPlayAllMode = false,
                    currentRepeatIteration = 1,
                    audioMissingHint = false
                )
            }
        }
    }

    fun cycleRepeatCount() {
        _state.update { current ->
            val next = when (current.repeatCount) {
                1 -> 3
                3 -> 5
                else -> 1
            }
            current.copy(repeatCount = next)
        }
    }

    fun selectAyah(surah: QuranSurah, ayahIndex: Int, autoPlay: Boolean = false) {
        if (surah.ayat.isEmpty()) return
        val safeIndex = ayahIndex.coerceIn(0, surah.ayat.lastIndex)
        activeSurah = surah
        if (autoPlay) {
            playAyah(surah = surah, ayahIndex = safeIndex, playAll = _state.value.isPlayAllMode)
        } else {
            stopInternal(clearMissingHint = false)
            _state.update {
                it.copy(
                    currentSurahNumber = surah.surahNumber,
                    currentAyahIndex = safeIndex,
                    isPlaying = false,
                    currentRepeatIteration = 1
                )
            }
        }
    }

    fun togglePlayPause(surah: QuranSurah) {
        if (surah.ayat.isEmpty()) return
        activeSurah = surah
        val cur = _state.value
        if (cur.isPlaying) {
            stopInternal(clearMissingHint = false)
        } else {
            val safeIndex = cur.currentAyahIndex.coerceIn(0, surah.ayat.lastIndex)
            playAyah(surah = surah, ayahIndex = safeIndex, playAll = true)
        }
    }

    fun playAyah(surah: QuranSurah, ayahIndex: Int, playAll: Boolean = false) {
        if (isReleased || surah.ayat.isEmpty()) return
        val safeIndex = ayahIndex.coerceIn(0, surah.ayat.lastIndex)
        activeSurah = surah
        _state.update {
            it.copy(
                currentSurahNumber = surah.surahNumber,
                currentAyahIndex = safeIndex,
                isPlayAllMode = playAll,
                currentRepeatIteration = 1
            )
        }
        startAyahPlayback(surah = surah, ayahIndex = safeIndex, iteration = 1, playAll = playAll)
    }

    fun playNextAyah(surah: QuranSurah) {
        if (surah.ayat.isEmpty()) return
        val cur = _state.value
        val nextIndex = (cur.currentAyahIndex + 1).coerceAtMost(surah.ayat.lastIndex)
        if (cur.isPlaying) {
            playAyah(surah = surah, ayahIndex = nextIndex, playAll = cur.isPlayAllMode)
        } else {
            selectAyah(surah = surah, ayahIndex = nextIndex, autoPlay = false)
        }
    }

    fun playPreviousAyah(surah: QuranSurah) {
        if (surah.ayat.isEmpty()) return
        val cur = _state.value
        val prevIndex = (cur.currentAyahIndex - 1).coerceAtLeast(0)
        if (cur.isPlaying) {
            playAyah(surah = surah, ayahIndex = prevIndex, playAll = cur.isPlayAllMode)
        } else {
            selectAyah(surah = surah, ayahIndex = prevIndex, autoPlay = false)
        }
    }

    fun stop() {
        stopInternal(clearMissingHint = false)
    }

    fun dismissMissingHint() {
        _state.update { it.copy(audioMissingHint = false) }
    }

    fun release() {
        isReleased = true
        releaseMediaPlayer()
        _state.update {
            it.copy(
                isPlaying = false,
                isPlayAllMode = false
            )
        }
    }

    private fun startAyahPlayback(
        surah: QuranSurah,
        ayahIndex: Int,
        iteration: Int,
        playAll: Boolean
    ) {
        if (isReleased) return
        val ayah = surah.ayat.getOrNull(ayahIndex) ?: return
        val assetPath = QuranSurahsCatalog.audioAssetPath(surah.surahNumber, ayah.number)

        releaseMediaPlayer()

        val settings = QuranOasisProgressStore.loadAudioSettings(appContext)
        val effectiveVolume = if (settings.recitationVoiceEnabled) {
            settings.voiceVolume.coerceIn(0f, 1f)
        } else {
            0f
        }

        val opened = runCatching {
            appContext.assets.openFd(assetPath)
        }.getOrNull()

        if (opened == null) {
            // معالجة هادئة بدون انهيار وبدون أي تحويل إلى TTS
            _state.update {
                it.copy(
                    currentSurahNumber = surah.surahNumber,
                    currentAyahIndex = ayahIndex,
                    isPlaying = false,
                    isPlayAllMode = false,
                    currentRepeatIteration = 1,
                    audioMissingHint = true
                )
            }
            return
        }

        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            opened.use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setVolume(effectiveVolume, effectiveVolume)
            mp.setOnCompletionListener {
                handleAyahCompleted(surah = surah, ayahIndex = ayahIndex, completedIteration = iteration, playAll = playAll)
            }
            mp.setOnErrorListener { _, _, _ ->
                releaseMediaPlayer()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isPlayAllMode = false,
                        audioMissingHint = true
                    )
                }
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp

            _state.update {
                it.copy(
                    currentSurahNumber = surah.surahNumber,
                    currentAyahIndex = ayahIndex,
                    isPlaying = true,
                    isPlayAllMode = playAll,
                    currentRepeatIteration = iteration,
                    audioMissingHint = false
                )
            }
        } catch (_: Throwable) {
            runCatching { opened.close() }
            releaseMediaPlayer()
            _state.update {
                it.copy(
                    currentSurahNumber = surah.surahNumber,
                    currentAyahIndex = ayahIndex,
                    isPlaying = false,
                    isPlayAllMode = false,
                    audioMissingHint = true
                )
            }
        }
    }

    private fun handleAyahCompleted(
        surah: QuranSurah,
        ayahIndex: Int,
        completedIteration: Int,
        playAll: Boolean
    ) {
        if (isReleased) return
        val targetRepeats = _state.value.repeatCount.coerceIn(1, 5)
        if (completedIteration < targetRepeats) {
            startAyahPlayback(
                surah = surah,
                ayahIndex = ayahIndex,
                iteration = completedIteration + 1,
                playAll = playAll
            )
            return
        }

        if (playAll && ayahIndex + 1 < surah.ayat.size) {
            val nextIdx = ayahIndex + 1
            startAyahPlayback(
                surah = surah,
                ayahIndex = nextIdx,
                iteration = 1,
                playAll = true
            )
        } else {
            releaseMediaPlayer()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isPlayAllMode = false,
                    currentRepeatIteration = 1
                )
            }
        }
    }

    private fun stopInternal(clearMissingHint: Boolean) {
        releaseMediaPlayer()
        _state.update { current ->
            current.copy(
                isPlaying = false,
                isPlayAllMode = false,
                currentRepeatIteration = 1,
                audioMissingHint = if (clearMissingHint) false else current.audioMissingHint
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
}
