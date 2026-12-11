package com.example.model

enum class PageProcessStatus(val arabicLabel: String) {
    PENDING("بانتظار المعالجة"), PROCESSING("جاري التحليل"),
    DONE_TEXT("مكتمل (نص مباشر)"), DONE_OCR("مكتمل (OCR محلي)"),
    FAILED("تعذرت المعالجة"), SKIPPED_LOW_MEMORY("مؤجل (ذاكرة خفيفة)")
}

data class PageProcessingLog(
    val pageNumber: Int, val status: PageProcessStatus = PageProcessStatus.PENDING,
    val method: String = "", val extractedChars: Int = 0, val detectedHeading: String = "",
    val hasTable: Boolean = false, val hasImage: Boolean = false, val hasEquation: Boolean = false,
    val errorMessage: String = "", val durationMs: Long = 0L
)

data class TocComparisonItem(
    val tocTitle: String, val matchedTitle: String = "", val foundInBody: Boolean = false,
    val tocPage: Int = 0, val bodyStartPage: Int = 0, val itemType: String = "LESSON"
)

data class CurriculumProcessingStats(
    val totalPages: Int = 0, val processedPages: Int = 0, val textPages: Int = 0,
    val ocrPages: Int = 0, val failedPages: Int = 0, val unconfirmedItemsCount: Int = 0,
    val lightMemoryMode: Boolean = false, val sourceFingerprint: String = "",
    val processingDurationSec: Int = 0, val processedLocallyOffline: Boolean = true,
    val exceptionApprovedBy: String = "", val exceptionReason: String = "",
    val failedPageNumbers: List<Int> = emptyList(), val tocComparison: List<TocComparisonItem> = emptyList()
) {
    val completionRatioPercent: Float get() = if (totalPages <= 0) 0f else ((processedPages * 100f) / totalPages).coerceIn(0f, 100f)
    val hasBlockingIssues: Boolean get() = (failedPages > 0 || (totalPages > 0 && processedPages < totalPages) || unconfirmedItemsCount > 0) && exceptionApprovedBy.isBlank()
}

data class LocalProcessingProgressState(
    val jobId: String = "", val sourceFingerprint: String = "", val bookTitle: String = "",
    val fileName: String = "", val totalPages: Int = 0, val processedPages: Int = 0,
    val currentlyProcessingPage: Int = 0, val ocrNeededPages: Int = 0, val ocrCompletedPages: Int = 0,
    val textCompletedPages: Int = 0, val failedPages: Int = 0,
    val currentStage: String = "بانتظار اختيار الكتاب", val statusMessage: String = "",
    val isRunning: Boolean = false, val isPaused: Boolean = false, val isCancelled: Boolean = false,
    val isCompleted: Boolean = false, val lightMemoryMode: Boolean = false,
    val pageLogs: List<PageProcessingLog> = emptyList(), val extractedUnits: List<SmartCurriculumUnit> = emptyList(),
    val tocComparison: List<TocComparisonItem> = emptyList(), val rawTocLines: List<String> = emptyList(),
    val processingStats: CurriculumProcessingStats? = null, val errorMessage: String = ""
) {
    val remainingPages: Int get() = (totalPages - processedPages - failedPages).coerceAtLeast(0)
    val progressPercent: Float get() = if (totalPages <= 0) 0f else (((processedPages + failedPages) * 100f) / totalPages).coerceIn(0f, 100f)
}
