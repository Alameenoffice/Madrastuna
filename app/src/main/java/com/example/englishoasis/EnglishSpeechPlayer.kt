package com.example.englishoasis
import android.content.Context
import android.media.*
import android.os.*
import android.speech.tts.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.security.MessageDigest
import java.util.*
import java.util.concurrent.atomic.AtomicLong

class EnglishSpeechPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val playSeq = AtomicLong(0L)
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isTtsReady = false; private var isReleased = false
    private var pendingAction: (() -> Unit)? = null
    private val followUp = mutableMapOf<String, Pair<Long, () -> Unit>>()
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()
    @Volatile var isSoundEnabled = EnglishOasisProgressStore.isSoundEnabled(appContext); private set
    @Volatile var isArabicExplainEnabled = EnglishOasisProgressStore.isArabicExplainEnabled(appContext); private set

    init {
        tts = TextToSpeech(appContext) { st ->
            if (!isReleased && st == TextToSpeech.SUCCESS) {
                configureLocale(tts, false); tts?.setPitch(1.08f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) { _isSpeaking.value = true }
                    override fun onDone(id: String?) = onTtsEnd(id)
                    @Deprecated("Deprecated in Java") override fun onError(id: String?) = onTtsEnd(id)
                    override fun onError(id: String?, c: Int) = onTtsEnd(id)
                })
                isTtsReady = true; pendingAction?.let { a -> pendingAction = null; mainHandler.post(a) }
            }
        }
    }
    private fun onTtsEnd(id: String?) {
        val nxt = synchronized(followUp) { id?.let { followUp.remove(it) } }
        if (nxt != null && nxt.first == playSeq.get() && !isReleased && isSoundEnabled)
            mainHandler.postDelayed({ if (nxt.first == playSeq.get() && !isReleased && isSoundEnabled) nxt.second() }, 260L)
        else _isSpeaking.value = false
    }
    private fun configureLocale(e: TextToSpeech?, ar: Boolean) {
        val locs = if (ar) listOf(Locale("ar","IQ"), Locale("ar","SA"), Locale("ar")) else listOf(Locale.US, Locale.UK, Locale.ENGLISH)
        locs.firstOrNull { (runCatching { e?.setLanguage(it) }.getOrNull() ?: -1) >= 0 }
    }
    fun setSoundEnabled(v: Boolean) { isSoundEnabled = v; EnglishOasisProgressStore.saveSoundEnabled(appContext, v); if (!v) stop() }
    fun setArabicExplainEnabled(v: Boolean) { isArabicExplainEnabled = v; EnglishOasisProgressStore.saveArabicExplainEnabled(appContext, v) }
    fun speakNormal(text: String, assetKey: String? = null, arabicHint: String? = null, arabicAssetKey: String? = null) = speakInt(text, 0.88f, assetKey, arabicHint, arabicAssetKey)
    fun speakSlow(text: String, assetKey: String? = null, arabicHint: String? = null, arabicAssetKey: String? = null) = speakInt(text, 0.62f, assetKey, arabicHint, arabicAssetKey)
    fun speakArabic(arabicText: String, assetKey: String? = null) { if (!isReleased && isSoundEnabled && arabicText.isNotBlank()) { stop(); playAr(playSeq.incrementAndGet(), arabicText, assetKey) } }
    private fun speakInt(text: String, rate: Float, key: String?, arHint: String?, arKey: String?) {
        if (isReleased || !isSoundEnabled || text.isBlank()) return; stop(); val seq = playSeq.incrementAndGet()
        val nxt: (() -> Unit)? = if (isArabicExplainEnabled && !arHint.isNullOrBlank()) ({ playAr(seq, arHint, arKey) }) else null
        val ps = listOfNotNull(key?.trim()?.removeSuffix(".mp3")?.takeIf { it.isNotEmpty() }?.let { "english_audio/$it.mp3" }, "english_audio/${audioFileNameForText(text)}")
        if (ps.any { playAsset(it, rate, seq, nxt) }) return
        val act = { speakTts(text, rate, false, seq, nxt) }; if (isTtsReady) act() else pendingAction = act
    }
    private fun playAr(seq: Long, txt: String, key: String?) {
        if (seq != playSeq.get() || isReleased || !isSoundEnabled) return; val md5 = audioFileNameForText(txt)
        val ps = listOfNotNull(key?.trim()?.removeSuffix(".mp3")?.takeIf { it.isNotEmpty() }?.let { "english_audio/$it.mp3" }, "english_audio/$md5", "reading_audio/$md5")
        if (ps.any { playAsset(it, 0.88f, seq, null) }) return
        val act = { speakTts(txt, 0.92f, true, seq, null) }; if (isTtsReady) act() else pendingAction = act
    }
    private fun playAsset(path: String, rate: Float, seq: Long, nxt: (() -> Unit)?): Boolean = runCatching {
        val mp = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            val ok = runCatching { val a = appContext.assets.openFd(path); setDataSource(a.fileDescriptor, a.startOffset, a.length); a.close(); true }.getOrDefault(false)
            if (!ok) { val f = File(appContext.cacheDir, path); if (!f.exists() || f.length() < 100L) { f.parentFile?.mkdirs(); appContext.assets.open(path).use { i -> f.outputStream().use { i.copyTo(it) } } }; setDataSource(f.absolutePath) }
            prepare(); if (Build.VERSION.SDK_INT >= 23 && rate < 0.80f) runCatching { playbackParams = playbackParams.setSpeed(0.76f) }
            setOnCompletionListener { m -> runCatching { m.release() }; if (mediaPlayer === m) mediaPlayer = null; if (nxt != null && seq == playSeq.get() && !isReleased && isSoundEnabled) mainHandler.postDelayed({ if (seq == playSeq.get() && !isReleased && isSoundEnabled) nxt() }, 260L) else _isSpeaking.value = false }
            setOnErrorListener { m, _, _ -> _isSpeaking.value = false; runCatching { m.release() }; if (mediaPlayer === m) mediaPlayer = null; true }
            _isSpeaking.value = true; start()
        }; mediaPlayer = mp; true
    }.getOrDefault(false)
    private fun speakTts(txt: String, rate: Float, ar: Boolean, seq: Long, nxt: (() -> Unit)?) { val e = tts ?: return; val u = "eng_${UUID.randomUUID()}"; if (nxt != null) synchronized(followUp) { followUp[u] = seq to nxt }; runCatching { configureLocale(e, ar); e.setPitch(1.08f); e.setSpeechRate(rate); e.speak(txt, TextToSpeech.QUEUE_FLUSH, null, u) } }
    fun stop() { playSeq.incrementAndGet(); pendingAction = null; mainHandler.removeCallbacksAndMessages(null); synchronized(followUp) { followUp.clear() }; runCatching { tts?.stop() }; runCatching { mediaPlayer?.let { if (it.isPlaying) it.stop(); it.release() } }; mediaPlayer = null; _isSpeaking.value = false }
    fun release() { isReleased = true; stop(); runCatching { tts?.shutdown() }; tts = null }
    companion object { private val WS = Regex("\\s+"); private val HEX = "0123456789abcdef".toCharArray(); fun audioFileNameForText(t: String) = MessageDigest.getInstance("MD5").digest(t.trim().replace(WS, " ").toByteArray(Charsets.UTF_8)).joinToString("") { "${HEX[(it.toInt() and 0xFF) ushr 4]}${HEX[it.toInt() and 0x0F]}" }.take(12) + ".mp3" }
}
