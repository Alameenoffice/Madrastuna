package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.model.PageProcessStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

internal data class CachedPageResult(
    val pageNumber: Int, val status: PageProcessStatus, val method: String, val text: String,
    val detectedHeading: String, val hasTable: Boolean, val hasImage: Boolean,
    val hasEquation: Boolean, val errorMessage: String, val durationMs: Long
)

data class ResumableSessionSummary(
    val fingerprint: String, val fileName: String, val bookTitle: String,
    val totalPages: Int, val processedPages: Int, val failedPages: Int, val updatedAt: Long
)

internal object LocalCurriculumCheckpointStore {
    fun cacheRoot(c: Context): File = File(c.filesDir, "local_curriculum_engine").apply { mkdirs() }
    fun checkpointFile(c: Context, fp: String): File = File(cacheRoot(c), "chk_$fp.json")
    fun localPdfCopy(c: Context, fp: String): File = File(cacheRoot(c), "src_$fp.pdf")

    fun ensureArabicTessData(c: Context): File? {
        val root = File(c.filesDir, "tess_ocr").apply { mkdirs() }
        val target = File(File(root, "tessdata").apply { mkdirs() }, "ara.traineddata")
        if (target.exists() && target.length() > 200_000L) return root
        return runCatching {
            c.assets.open("tessdata/ara.traineddata").use { i -> FileOutputStream(target).use { o -> i.copyTo(o) } }
            val engTarget = File(File(root, "tessdata"), "eng.traineddata")
            if (!engTarget.exists() || engTarget.length() < 200_000L) runCatching { c.assets.open("tessdata/eng.traineddata").use { i -> FileOutputStream(engTarget).use { o -> i.copyTo(o) } } }
            if (target.exists() && target.length() > 200_000L) root else null
        }.getOrNull()
    }

    fun listResumable(c: Context): List<ResumableSessionSummary> =
        (cacheRoot(c).listFiles { f -> f.name.startsWith("chk_") && f.name.endsWith(".json") } ?: emptyArray()).mapNotNull { f ->
            runCatching {
                val o = JSONObject(f.readText(Charsets.UTF_8)); val fp = o.optString("fingerprint")
                val total = o.optInt("totalPages", 0); val arr = o.optJSONArray("pages") ?: JSONArray()
                var done = 0; var fail = 0
                for (i in 0 until arr.length()) when (arr.optJSONObject(i)?.optString("status")) {
                    PageProcessStatus.DONE_TEXT.name, PageProcessStatus.DONE_OCR.name -> done++
                    PageProcessStatus.FAILED.name -> fail++
                }
                if (fp.isBlank() || !localPdfCopy(c, fp).exists() || total <= 0) null
                else ResumableSessionSummary(fp, o.optString("fileName", "book.pdf"), o.optString("bookTitle"), total, done, fail, o.optLong("updatedAt", f.lastModified()))
            }.getOrNull()
        }.sortedByDescending { it.updatedAt }
}
