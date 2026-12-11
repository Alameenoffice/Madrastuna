package com.example.util

import android.graphics.*
import android.graphics.pdf.PdfRenderer
import com.example.model.PageProcessStatus
import com.googlecode.tesseract.android.TessBaseAPI
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper

internal object LocalPdfOcrRunner {
    fun runOcr(renderer: PdfRenderer, pageIdx: Int, targetW: Int, tess: TessBaseAPI): String {
        var bmp: Bitmap? = null
        return try {
            renderer.openPage(pageIdx).use { pg ->
                val h = ((pg.height.toFloat() / pg.width.coerceAtLeast(1)) * targetW).toInt().coerceIn(500, 1650)
                bmp = Bitmap.createBitmap(targetW, h, Bitmap.Config.ARGB_8888)
                Canvas(bmp!!).drawColor(Color.WHITE); pg.render(bmp!!, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
            tess.setImage(bmp ?: return ""); tess.getUTF8Text().orEmpty()
        } catch (_: Exception) { "" } finally { runCatching { bmp?.recycle() } }
    }

    fun processPage(doc: PDDocument, stripper: PDFTextStripper, renderer: PdfRenderer, pageNum: Int, ocrW: Int, getTess: () -> TessBaseAPI?, onOcr: () -> Unit): CachedPageResult {
        val t0 = System.currentTimeMillis()
        return runCatching {
            stripper.startPage = pageNum; stripper.endPage = pageNum
            val raw = runCatching { stripper.getText(doc) }.getOrDefault("").trim()
            val hasImg = runCatching { val r = doc.getPage(pageNum - 1).resources; r?.xObjectNames?.any { runCatching { r.getXObject(it) is PDImageXObject }.getOrDefault(false) } == true }.getOrDefault(false)
            var txt = LocalArabicTextHelper.sanitize(raw); var st = PageProcessStatus.DONE_TEXT; var mth = "نص PDF مباشر"; var err = ""
            if (LocalArabicTextHelper.shouldRunOcr(txt)) {
                onOcr(); val tess = getTess()
                if (tess != null) {
                    val ocr = LocalArabicTextHelper.sanitize(runOcr(renderer, pageNum - 1, ocrW, tess))
                    if (ocr.isNotBlank() || txt.isNotBlank()) { txt = if (ocr.length >= txt.length) ocr else txt; st = PageProcessStatus.DONE_OCR; mth = "OCR عربي محلي" }
                    else { txt = ""; st = if (hasImg) PageProcessStatus.DONE_OCR else PageProcessStatus.FAILED; mth = if (hasImg) "صفحة رسومية / غلاف" else "فشل القراءة"; err = if (hasImg) "" else "لم يُعثر على نص واضح" }
                } else if (txt.isBlank()) { st = PageProcessStatus.FAILED; mth = "يحتاج OCR"; err = "ملف اللغة العربية للـ OCR غير متوفر" } else mth = "نص جزئي"
            }
            CachedPageResult(pageNum, st, mth, txt, LocalArabicTextHelper.detectHeading(txt), LocalArabicTextHelper.hasTable(txt), hasImg, LocalArabicTextHelper.hasEquation(txt), err, System.currentTimeMillis() - t0)
        }.getOrElse { CachedPageResult(pageNum, PageProcessStatus.FAILED, "خطأ معالجة", "", "", false, false, false, it.message?.take(120) ?: "تعذرت قراءة الصفحة", System.currentTimeMillis() - t0) }
    }
}
