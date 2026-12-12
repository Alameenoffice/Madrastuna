package com.example.util

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.model.*
import com.googlecode.tesseract.android.TessBaseAPI
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

internal object LocalCurriculumEngineRunner {
    private fun toLogs(total: Int, cur: Int, map: Map<Int, CachedPageResult>) = (1..total).map { n ->
        map[n]?.let { PageProcessingLog(it.pageNumber, it.status, it.method, it.text.length, it.detectedHeading, it.hasTable, it.hasImage, it.hasEquation, it.errorMessage, it.durationMs) }
            ?: PageProcessingLog(n, if (n == cur) PageProcessStatus.PROCESSING else PageProcessStatus.PENDING)
    }

    suspend fun execute(ctx: Context, uri: Uri?, resumeFp: String?, subj: String, grade: String, light: Boolean, flow: MutableStateFlow<LocalProcessingProgressState>) {
        val t0 = System.currentTimeMillis(); val title = "$subj -$grade"
        try {
            PDFBoxResourceLoader.init(ctx)
            flow.value = LocalProcessingProgressState(jobId = "job_$t0", bookTitle = title, currentStage = "تهيئة المحرك المحلي", statusMessage = "تتم القراءة محلياً بالكامل دون اتصال بالخادم...", isRunning = true, lightMemoryMode = light)
            val (fp, fn, pdf) = LocalPdfPageProcessor.prepareWorkPdf(ctx, uri, resumeFp, LocalCurriculumProcessingEngine.cancelFlag)
            val cache = LocalCurriculumCheckpointIo.load(ctx, fp).toMutableMap()
            val isLatin = listOf("انكليز", "انجليز", "إنجليز", "english", "فرنس", "french").any { subj.lowercase().contains(it) || fn.lowercase().contains(it) }
            PDDocument.load(pdf, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                val total = doc.numberOfPages; if (total <= 0) error("الكتاب لا يحتوي على صفحات")
                val pfd = ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY); val rnd = PdfRenderer(pfd)
                val tessRoot = LocalCurriculumCheckpointStore.ensureArabicTessData(ctx); var tess: TessBaseAPI? = null
                val ocrLang = if (isLatin && tessRoot != null && java.io.File(tessRoot, "tessdata/eng.traineddata").exists()) "eng" else "ara"
                val ocrLabel = if (ocrLang == "eng") "OCR إنجليزي محلي" else "OCR عربي محلي"
                fun emit(cur: Int, stg: String, msg: String) {
                    val td = cache.values.count { it.status == PageProcessStatus.DONE_TEXT }; val od = cache.values.count { it.status == PageProcessStatus.DONE_OCR }; val fl = cache.values.count { it.status == PageProcessStatus.FAILED }
                    flow.value = flow.value.copy(sourceFingerprint = fp, bookTitle = title, fileName = fn, totalPages = total, processedPages = td + od, currentlyProcessingPage = cur, ocrNeededPages = od + cache.values.count { it.method.contains("OCR") && it.status == PageProcessStatus.FAILED }, ocrCompletedPages = od, textCompletedPages = td, failedPages = fl, currentStage = stg, statusMessage = msg, isRunning = true, isPaused = LocalCurriculumProcessingEngine.pauseFlag.get(), pageLogs = toLogs(total, cur, cache))
                }
                try {
                    val batch = if (light) 3 else 6; val ocrW = if (light) 780 else 1120; val stripper = PDFTextStripper().apply { sortByPosition = true }; var unsaved = 0
                    emit(1, "جاري استخراج النصوص", "إجمالي الصفحات: $total — بدء القراءة المحلية ($ocrLabel)")
                    for (p in 1..total) {
                        while (LocalCurriculumProcessingEngine.pauseFlag.get() && !LocalCurriculumProcessingEngine.cancelFlag.get()) delay(250L)
                        if (LocalCurriculumProcessingEngine.cancelFlag.get()) throw CancellationException("Cancelled")
                        val ex = cache[p]; if (ex != null && (ex.status == PageProcessStatus.DONE_TEXT || ex.status == PageProcessStatus.DONE_OCR) && !ex.text.contains('\uFFFD')) continue
                        emit(p, "جاري استخراج النصوص", "جاري قراءة الصفحة $p من $total...")
                        val res = LocalPdfOcrRunner.processPage(doc, stripper, rnd, p, ocrW, ocrLabel, {
                            if (tess == null && tessRoot != null) tess = TessBaseAPI().apply { if (!init(tessRoot.absolutePath, ocrLang)) { recycle(); error("فشل تهيئة OCR المحلي ($ocrLang)") }; setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO) }.also { LocalCurriculumProcessingEngine.activeTess = it }
                            tess
                        }) { emit(p, "جاري القراءة البصرية ($ocrLabel)", "الصفحة $p من $total مصوّرة — جاري OCR محلي...") }
                        cache[p] = res; unsaved++; if (unsaved >= batch || p == total) { LocalCurriculumCheckpointIo.save(ctx, fp, fn, title, total, cache); unsaved = 0; if (light) delay(30L) }
                        emit(p, if (res.status == PageProcessStatus.DONE_OCR) "جاري استخراج النصوص ($ocrLabel)" else "جاري استخراج النصوص", "اكتملت الصفحة $p من $total (${res.method})")
                    }
                    emit(total, "جاري تحليل الفهرس", "البحث عن الفهرس والمحتوى الأصلي..."); val pages = (1..total).mapNotNull { cache[it] }; val toc = LocalCurriculumTocExtractor.extractToc(pages, total)
                    emit(total, "جاري تحديد الفصول واستخراج الدروس", "مطابقة العناوين الأصلية وتحديد أرقام الصفحات..."); val built = LocalCurriculumStructureBuilder.build(pages, toc, total)
                    val td = pages.count { it.status == PageProcessStatus.DONE_TEXT }; val od = pages.count { it.status == PageProcessStatus.DONE_OCR }; val fls = pages.filter { it.status == PageProcessStatus.FAILED }.map { it.pageNumber }
                    val unc = built.units.count { it.needsReview } + built.units.sumOf { u -> u.lessons.count { it.needsReview } }
                    val stats = CurriculumProcessingStats(total, td + od, td, od, fls.size, unc, light, fp, ((System.currentTimeMillis() - t0) / 1000L).toInt().coerceAtLeast(1), true, "", "", fls, built.tocComparison)
                    flow.value = flow.value.copy(sourceFingerprint = fp, fileName = fn, totalPages = total, processedPages = td + od, currentlyProcessingPage = total, ocrCompletedPages = od, textCompletedPages = td, failedPages = fls.size, currentStage = "اكتملت معالجة الكتاب", statusMessage = "تمت قراءة ${td + od} من $total صفحة محلياً واستخراج ${built.units.size} وحدة و${built.units.sumOf { it.lessons.size }} درساً.", isRunning = false, isPaused = false, isCompleted = true, pageLogs = toLogs(total, total, cache), extractedUnits = built.units, tocComparison = built.tocComparison, rawTocLines = toc.rawTocLines, processingStats = stats)
                } finally { LocalCurriculumProcessingEngine.activeTess = null; runCatching { tess?.recycle() }; runCatching { rnd.close() }; runCatching { pfd.close() } }
            }
        } catch (_: CancellationException) { flow.value = flow.value.copy(isRunning = false, isCancelled = true, currentStage = "تم إلغاء المعالجة") }
        catch (e: Exception) { flow.value = flow.value.copy(isRunning = false, currentStage = "تعذر إكمال المعالجة", errorMessage = e.message ?: "خطأ في القراءة المحلية", statusMessage = e.message ?: "") }
    }
}
