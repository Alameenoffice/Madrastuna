package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.model.LocalProcessingProgressState
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.concurrent.atomic.AtomicBoolean

object LocalCurriculumProcessingEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    internal val pauseFlag = AtomicBoolean(false)
    internal val cancelFlag = AtomicBoolean(false)
    @Volatile internal var activeTess: TessBaseAPI? = null

    private val _progress = MutableStateFlow(LocalProcessingProgressState())
    val progress: StateFlow<LocalProcessingProgressState> = _progress.asStateFlow()

    fun listResumableSessions(c: Context): List<ResumableSessionSummary> = LocalCurriculumCheckpointStore.listResumable(c)
    fun clearTemporaryFiles(c: Context, fp: String? = null) { LocalCurriculumCheckpointIo.clear(c, fp); if (!_progress.value.isRunning) _progress.value = LocalProcessingProgressState() }
    fun pauseProcessing() { pauseFlag.set(true); _progress.value = _progress.value.copy(isPaused = true, statusMessage = "تم الإيقاف المؤقت وحفظ التقدم محلياً.") }
    fun resumePausedProcessing() { pauseFlag.set(false); _progress.value = _progress.value.copy(isPaused = false, statusMessage = "جاري استئناف المعالجة المحلية...") }
    fun resetState() { if (!_progress.value.isRunning) _progress.value = LocalProcessingProgressState() }

    fun cancelProcessing() {
        cancelFlag.set(true); pauseFlag.set(false); runCatching { activeTess?.stop() }; job?.cancel()
        _progress.value = _progress.value.copy(isRunning = false, isPaused = false, isCancelled = true, currentStage = "تم إلغاء المعالجة", statusMessage = "تم الإيقاف مع الاحتفاظ بالتقدم المحفوظ محلياً.")
    }

    suspend fun renderSourcePagePreview(c: Context, fp: String, pageNumber: Int): Bitmap? = LocalCurriculumCheckpointIo.renderPreview(c, fp, pageNumber)

    fun startOrResumePdfProcessing(c: Context, uri: Uri?, resumeFingerprint: String? = null, subjectName: String, gradeClass: String, lightMemoryMode: Boolean = false) {
        job?.cancel(); pauseFlag.set(false); cancelFlag.set(false)
        val appCtx = c.applicationContext
        job = scope.launch { LocalCurriculumEngineRunner.execute(appCtx, uri, resumeFingerprint, subjectName, gradeClass, lightMemoryMode, _progress) }
    }
}
