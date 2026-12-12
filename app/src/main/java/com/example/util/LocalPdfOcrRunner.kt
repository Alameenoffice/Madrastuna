package com.example.util

import android.graphics.*
import android.graphics.pdf.PdfRenderer
import com.example.model.PageProcessStatus
import com.googlecode.tesseract.android.TessBaseAPI
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper

internal object LocalPdfOcrRunner {
    fun qualityScore(t: String): Int {
        if (t.isBlank()) return -1000
        val good = t.count { it in '\u0621'..'\u064A' || it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it in '٠'..'٩' }
        val bad = t.count { it == '\uFFFD' || it == '\u0000' || it in '\uE000'..'\uF8FF' || it == '\u001A' }
        return good - (bad * 12)
    }

    fun runOcr(renderer: PdfRenderer, pageIdx: Int, targetW: Int, tess: TessBaseAPI): String {
        var bmp: Bitmap? = null
        return try {
            renderer.openPage(pageIdx).use { pg ->
                val h = ((pg.height.toFloat() / pg.width.coerceAtLeast(1)) * targetW).toInt().coerceIn(550, 1950)
                bmp = Bitmap.createBitmap(targetW, h, Bitmap.Config.ARGB_8888)
                val cv = Canvas(bmp!!); cv.drawColor(Color.WHITE)
                pg.render(bmp!!, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val cm = ColorMatrix().apply { setSaturation(0f); postConcat(ColorMatrix(floatArrayOf(1.35f,0f,0f,0f,-40f, 0f,1.35f,0f,0f,-40f, 0f,0f,1.35f,0f,-40f, 0f,0f,0f,1f,0f))) }
                cv.drawBitmap(bmp!!, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
            }
            tess.setImage(bmp ?: return ""); tess.getUTF8Text().orEmpty()
        } catch (_: Throwable) { "" } finally { runCatching { bmp?.recycle() } }
    }

    fun processPage(doc: PDDocument, stripper: PDFTextStripper, renderer: PdfRenderer, pageNum: Int, ocrW: Int, ocrLabel: String, getTess: () -> TessBaseAPI?, onOcr: () -> Unit): CachedPageResult {
        val t0 = System.currentTimeMillis()
        return runCatching {
            stripper.startPage = pageNum; stripper.endPage = pageNum
            val raw = runCatching { stripper.getText(doc) }.getOrDefault("").trim()
            val hasImg = runCatching { val r = doc.getPage(pageNum - 1).resources; r?.xObjectNames?.any { runCatching { r.getXObject(it) is PDImageXObject }.getOrDefault(false) } == true }.getOrDefault(false)
            val rawBroken = raw.count { it == '\uFFFD' || it == '\u0000' || it in '\uE000'..'\uF8FF' || it == '\u001A' }
            var txt = LocalArabicTextHelper.sanitize(raw); var st = PageProcessStatus.DONE_TEXT; var mth = "نص PDF مباشر"; var err = ""
            if (rawBroken >= 2 || LocalArabicTextHelper.shouldRunOcr(txt)) {
                onOcr(); val tess = getTess()
                if (tess != null) {
                    val ocr = LocalArabicTextHelper.sanitize(runOcr(renderer, pageNum - 1, ocrW, tess))
                    val useOcr = rawBroken >= 2 || qualityScore(ocr) >= qualityScore(txt)
                    if (ocr.isNotBlank() && useOcr) { txt = ocr; st = PageProcessStatus.DONE_OCR; mth = ocrLabel }
                    else if (txt.isNotBlank() && rawBroken == 0) { st = PageProcessStatus.DONE_TEXT; mth = "نص PDF مباشر" }
                    else { txt = ocr.ifBlank { txt }; st = if (hasImg || txt.isNotBlank()) PageProcessStatus.DONE_OCR else PageProcessStatus.FAILED; mth = if (hasImg) "صفحة رسومية / غلاف" else "فشل القراءة"; err = if (hasImg || txt.isNotBlank()) "" else "لم يُعثر على نص واضح" }
                } else if (txt.isBlank()) { st = PageProcessStatus.FAILED; mth = "يحتاج OCR"; err = "ملف اللغة للـ OCR غير متوفر" } else mth = "نص جزئي"
            }
            CachedPageResult(pageNum, st, mth, txt, LocalArabicTextHelper.detectHeading(txt), LocalArabicTextHelper.hasTable(txt), hasImg, LocalArabicTextHelper.hasEquation(txt), err, System.currentTimeMillis() - t0)
        }.getOrElse { CachedPageResult(pageNum, PageProcessStatus.FAILED, "خطأ معالجة", "", "", false, false, false, it.message?.take(120) ?: "تعذرت قراءة الصفحة", System.currentTimeMillis() - t0) }
    }
}
