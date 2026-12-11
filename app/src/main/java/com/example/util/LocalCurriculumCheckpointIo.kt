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

internal object LocalCurriculumCheckpointIo {
    fun clear(c: Context, fp: String?) {
        if (fp.isNullOrBlank()) LocalCurriculumCheckpointStore.cacheRoot(c).listFiles()?.forEach { runCatching { it.delete() } }
        else { runCatching { LocalCurriculumCheckpointStore.checkpointFile(c, fp).delete() }; runCatching { LocalCurriculumCheckpointStore.localPdfCopy(c, fp).delete() } }
    }

    fun save(c: Context, fp: String, fileName: String, bookTitle: String, totalPages: Int, pages: Map<Int, CachedPageResult>) {
        runCatching {
            val arr = JSONArray()
            pages.values.sortedBy { it.pageNumber }.forEach { p ->
                arr.put(JSONObject().apply {
                    put("pageNumber", p.pageNumber); put("status", p.status.name); put("method", p.method)
                    put("text", p.text.take(6000)); put("detectedHeading", p.detectedHeading)
                    put("hasTable", p.hasTable); put("hasImage", p.hasImage); put("hasEquation", p.hasEquation)
                    put("errorMessage", p.errorMessage); put("durationMs", p.durationMs)
                })
            }
            val root = JSONObject().apply { put("fingerprint", fp); put("fileName", fileName); put("bookTitle", bookTitle); put("totalPages", totalPages); put("updatedAt", System.currentTimeMillis()); put("pages", arr) }
            LocalCurriculumCheckpointStore.checkpointFile(c, fp).writeText(root.toString(), Charsets.UTF_8)
        }
    }

    fun load(c: Context, fp: String): Map<Int, CachedPageResult> {
        val f = LocalCurriculumCheckpointStore.checkpointFile(c, fp); if (!f.exists()) return emptyMap()
        return runCatching {
            val arr = JSONObject(f.readText(Charsets.UTF_8)).optJSONArray("pages") ?: return emptyMap()
            val map = linkedMapOf<Int, CachedPageResult>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue; val n = o.optInt("pageNumber", 0); if (n <= 0) continue
                map[n] = CachedPageResult(n, runCatching { PageProcessStatus.valueOf(o.optString("status")) }.getOrDefault(PageProcessStatus.PENDING), o.optString("method"), o.optString("text"), o.optString("detectedHeading"), o.optBoolean("hasTable"), o.optBoolean("hasImage"), o.optBoolean("hasEquation"), o.optString("errorMessage"), o.optLong("durationMs"))
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun renderPreview(c: Context, fp: String, pageNumber: Int): Bitmap? = withContext(Dispatchers.IO) {
        val pdf = LocalCurriculumCheckpointStore.localPdfCopy(c.applicationContext, fp)
        if (!pdf.exists() || pageNumber < 1) return@withContext null
        runCatching {
            ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { r ->
                    r.openPage((pageNumber - 1).coerceIn(0, r.pageCount - 1)).use { pg ->
                        val w = 900; val h = ((pg.height.toFloat() / pg.width.coerceAtLeast(1)) * w).toInt().coerceIn(500, 1400)
                        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b -> Canvas(b).drawColor(Color.WHITE); pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY) }
                    }
                }
            }
        }.getOrNull()
    }
}
