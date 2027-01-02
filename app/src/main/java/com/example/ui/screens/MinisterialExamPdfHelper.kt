package com.example.ui.screens

import android.content.*
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.*
import android.print.*
import android.provider.MediaStore
import android.text.*
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.util.KaTeXRenderer
import java.io.*

internal data class MinisterialExamDocSpec(
    val schoolName: String,
    val directorate: String = "",
    val ministryName: String = "وزارة التربية",
    val teacherName: String = "",
    val principalName: String = "",
    val academicYear: String = "",
    val subject: String = "",
    val gradeClass: String = "",
    val round: String = "",
    val duration: String = "",
    val date: String = "",
    val note: String = "",
    val modelLabel: String = "",
    val questions: List<ExamQuestionItemDraft> = emptyList(),
    val isPrimaryStage: Boolean = false,
    val isAnswerKey: Boolean = false,
    val isLandscape: Boolean = false,
    val useCairoFont: Boolean = false
)
internal enum class MinisterialPdfAction { SAVE_ONLY, PRINT, SHARE }
internal fun cleanMinisterialDate(raw: String): String =
    raw.trim().replace("-", "/").replace("T", " ").substringBefore(" ")
internal fun cleanMinisterialYear(raw: String): String =
    raw.trim().removePrefix("(").removeSuffix(")").trim()
internal fun loadExamFonts(ctx: Context, useCairo: Boolean): Pair<Typeface, Typeface> {
    val regId = if (useCairo) R.font.cairo_regular else R.font.amiri_regular
    val boldId = if (useCairo) R.font.cairo_bold else R.font.amiri_bold
    val reg = runCatching { ResourcesCompat.getFont(ctx, regId) }.getOrNull()
        ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    val bold = runCatching { ResourcesCompat.getFont(ctx, boldId) }.getOrNull()
        ?: Typeface.create(reg, Typeface.BOLD)
    return reg to bold
}
internal fun loadAmiriFonts(ctx: Context): Pair<Typeface, Typeface> = loadExamFonts(ctx, false)
internal fun ministerialBranchLines(q: ExamQuestionItemDraft): List<String> =
    q.effectiveBranches().filter { it.isNotBlank() }
internal fun ministerialBranchPrefix(idx: Int, text: String): String {
    val ls = listOf("أ", "ب", "ج", "د", "هـ", "و")
    val ltr = ls.getOrElse(idx) { "${idx + 1}" }
    val t = text.trim()
    val hasPrefix = t.startsWith("فرع") || t.startsWith("$ltr/") || t.startsWith("$ltr)") ||
        t.startsWith("($ltr)") || Regex("^\\d+[-–.)/]\\s*").containsMatchIn(t)
    return if (hasPrefix) t else "$ltr/ $t"
}
internal fun buildRtlLayout(
    text: CharSequence, paint: TextPaint, width: Int,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    lineAdd: Float = 0f, lineMult: Float = 0.96f
): StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(16))
    .setAlignment(align).setTextDirection(TextDirectionHeuristics.RTL)
    .setLineSpacing(lineAdd, lineMult).setIncludePad(false).build()
internal fun DrawCanvasLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
    canvas.save(); canvas.translate(x, y); layout.draw(canvas); canvas.restore()
}

private fun drawMinisterialHeader(
    canvas: Canvas, spec: MinisterialExamDocSpec, logoBmp: Bitmap?,
    pageW: Int, marginX: Float, regTf: Typeface, boldTf: Typeface
): Float {
    val ink = Color.parseColor("#111827")
    val fScale = if (spec.useCairoFont) 0.85f else 1.0f
    val lMult = if (spec.useCairoFont) 1.08f else 0.95f
    val contentW = pageW - marginX * 2f
    val rightW = (contentW * 0.30f).toInt()
    val leftW = (contentW * 0.28f).toInt()
    val midW = (contentW * 0.42f).toInt()
    val pBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11.8f * fScale; typeface = boldTf }
    val pMeta = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11.2f * fScale; typeface = regTf }
    val pMid = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 12.6f * fScale; typeface = boldTf }
    val pBas = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink; textSize = 16.5f * fScale; typeface = boldTf; textScaleX = if (spec.useCairoFont) 1.0f else 1.12f
    }
    val rightText = buildString {
        append("جمهورية العراق\n").append(spec.ministryName.ifBlank { "وزارة التربية" })
        if (spec.directorate.isNotBlank()) append("\n").append(spec.directorate.trim())
        append("\n").append(spec.schoolName.trim().ifBlank { "مدرستي الذكية" })
    }
    val rightLay = buildRtlLayout(rightText, pBold, rightW, Layout.Alignment.ALIGN_NORMAL, 0f, lMult)
    DrawCanvasLayout(canvas, rightLay, pageW - marginX - rightW, 34f)
    val leftLines = buildList {
        add("المادة: ${spec.subject.ifBlank { "مادة عامة" }}")
        add("الصف: ${spec.gradeClass.ifBlank { "—" }}")
        add("الزمن: ${spec.duration.ifBlank { "ساعة واحدة" }}")
        if (spec.date.isNotBlank()) add("التاريخ: ${cleanMinisterialDate(spec.date)}")
    }.joinToString("\n")
    val leftLay = buildRtlLayout(leftLines, pMeta, leftW, Layout.Alignment.ALIGN_CENTER, 0f, lMult)
    DrawCanvasLayout(canvas, leftLay, marginX, 34f)
    val midX = marginX + (contentW - midW) / 2f; val centerX = pageW / 2f; var cy = 28f
    if (logoBmp != null && !logoBmp.isRecycled) {
        val box = 42f; val r = logoBmp.width.toFloat() / logoBmp.height.coerceAtLeast(1).toFloat()
        val lw = if (r >= 1f) box else box * r; val lh = if (r >= 1f) box / r else box
        canvas.drawBitmap(logoBmp, null, RectF(centerX - lw / 2f, cy, centerX + lw / 2f, cy + lh),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        cy += lh + 3f
    }

    val basLay = buildRtlLayout("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", pBas, midW, Layout.Alignment.ALIGN_CENTER, 0f, 0.92f)
    DrawCanvasLayout(canvas, basLay, midX, cy); cy += basLay.height + 4f
    val midInfo = buildString {
        append(spec.round.ifBlank { "امتحان مدرسي" })
        if (spec.modelLabel.isNotBlank()) append(" (${spec.modelLabel.trim()})")
        if (spec.academicYear.isNotBlank()) append("\nللعام الدراسي ${cleanMinisterialYear(spec.academicYear)}")
    }
    val midLay = buildRtlLayout(midInfo, pMid, midW, Layout.Alignment.ALIGN_CENTER, 0f, lMult)
    DrawCanvasLayout(canvas, midLay, midX, cy); cy += midLay.height + 8f
    val bottomY = maxOf(cy, 34f + rightLay.height + 8f, 34f + leftLay.height + 8f)
    canvas.drawLine(marginX, bottomY, pageW - marginX, bottomY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 1.4f })
    val noteTxt = if (spec.isAnswerKey) "الأجوبة النموذجية الرسمية وتوزيع الدرجات" else spec.note.trim()
    if (noteTxt.isNotBlank()) {
        val nP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (spec.isAnswerKey) Color.parseColor("#064E3B") else ink
            textSize = 12.6f * fScale; typeface = boldTf
        }
        val nLay = buildRtlLayout(noteTxt, nP, contentW.toInt(), Layout.Alignment.ALIGN_CENTER, 0f, lMult)
        DrawCanvasLayout(canvas, nLay, marginX, bottomY + 7f)
        return bottomY + nLay.height + 16f
    }
    return bottomY + 12f
}
private fun drawMinisterialFooter(
    canvas: Canvas, spec: MinisterialExamDocSpec, pageW: Int, pageH: Int,
    marginX: Float, pageIdx: Int, totalPages: Int, regTf: Typeface, boldTf: Typeface
) {
    val fScale = if (spec.useCairoFont) 0.85f else 1.0f
    val lineY = pageH - 82f
    val w = (pageW - marginX * 2f).toInt()
    canvas.drawLine(marginX, lineY, pageW - marginX, lineY, Paint().apply { color = Color.parseColor("#1F2937"); strokeWidth = 0.9f })
    val roleLbl = if (spec.isPrimaryStage) "معلم المادة" else "مدرس المادة"
    val tClean = spec.teacherName.trim().takeIf { it.isNotBlank() && it != "معلم المادة" && it != "مدرس المادة" && it != "مدرّس المادة" } ?: "........................"
    val endTxt = if (spec.isAnswerKey) "انتهت الأجوبة النموذجية — مع تمنياتي لكم بالتوفيق" else "انتهت الأسئلة — مع تمنياتي لكم بالتوفيق"
    val pMid = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827"); textSize = 12.2f * fScale; typeface = boldTf }
    val pSide = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1F2937"); textSize = 11.4f * fScale; typeface = regTf }
    val pNum = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 9.8f * fScale; typeface = regTf }
    DrawCanvasLayout(canvas, buildRtlLayout(endTxt, pMid, w, Layout.Alignment.ALIGN_CENTER, 0f, 1.0f), marginX, lineY + 7f)
    DrawCanvasLayout(canvas, buildRtlLayout("$roleLbl: $tClean", pSide, w, Layout.Alignment.ALIGN_OPPOSITE, 0f, 1.0f), marginX, lineY + 27f)
    DrawCanvasLayout(canvas, buildRtlLayout("صفحة $pageIdx من $totalPages", pNum, w, Layout.Alignment.ALIGN_CENTER, 0f, 1.0f), marginX, pageH - 36f)
}

internal fun executeMinisterialExamPdf(
    context: Context, spec: MinisterialExamDocSpec, action: MinisterialPdfAction,
    preMath: Map<String, Bitmap>? = null, onResult: (Boolean, String) -> Unit
) {
    val activeQs = spec.questions.filter { it.mainPrompt.isNotBlank() || ministerialBranchLines(it).isNotEmpty() }.ifEmpty { spec.questions }
    if (preMath == null) {
        val keys = mutableListOf<String>(); val items = mutableListOf<Pair<String, Boolean>>()
        activeQs.forEachIndexed { qi, q ->
            val pTxt = "س${qi + 1}/ ${q.mainPrompt.ifBlank { "أجب عما يأتي:" }}"
            if (KaTeXRenderer.hasMath(pTxt)) { keys.add("q_$qi"); items.add(pTxt to true) }
            ministerialBranchLines(q).forEachIndexed { bi, bt ->
                val bl = ministerialBranchPrefix(bi, bt)
                if (KaTeXRenderer.hasMath(bl)) { keys.add("b_${qi}_$bi"); items.add(bl to false) }
            }
            if (spec.isAnswerKey) {
                if (KaTeXRenderer.hasMath(q.modelAnswer)) { keys.add("a_$qi"); items.add(q.modelAnswer to false) }
                q.branchAnswers.forEachIndexed { bi, ba ->
                    if (ba.isNotBlank() && KaTeXRenderer.hasMath(ba)) { keys.add("ba_${qi}_$bi"); items.add(ba to false) }
                }
            }
        }
        if (items.isNotEmpty()) {
            KaTeXRenderer.renderBlocks(context, items, if (spec.isLandscape) 660 else 470, 12.5f) { bmps ->
                val map = HashMap<String, Bitmap>(bmps.size)
                keys.forEachIndexed { i, k -> bmps.getOrNull(i)?.let { map[k] = it } }
                executeMinisterialExamPdf(context, spec, action, map, onResult)
            }
            return
        }
    }
    var doc: PdfDocument? = null; var logoBmp: Bitmap? = null
    try {
        val (regTf, boldTf) = loadExamFonts(context, spec.useCairoFont)
        val fScale = if (spec.useCairoFont) 0.85f else 1.0f
        val lMult = if (spec.useCairoFont) 1.08f else 0.95f
        logoBmp = runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.logo_iraq) }.getOrNull()
        val pageW = if (spec.isLandscape) 842 else 595; val pageH = if (spec.isLandscape) 595 else 842
        val marginX = 36f; val contentW = pageW - marginX * 2f; val markW = 82f
        val qColW = (contentW - markW - 10f).toInt(); val footLimitY = pageH - 94f
        val qP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827"); textSize = 14.5f * fScale; typeface = boldTf }
        val bP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1F2937"); textSize = 13.5f * fScale; typeface = regTf }
        val aP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#064E3B"); textSize = 13.2f * fScale; typeface = regTf }
        val mP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827"); textSize = 12.0f * fScale; typeface = regTf }
        val divP = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.8f }
        val frameP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827"); style = Paint.Style.STROKE; strokeWidth = 1.5f }
        class QChunk(val idx: Int, val q: ExamQuestionItemDraft, val h: Float)
        val chunks = activeQs.mapIndexed { qi, q ->
            val qH = preMath?.get("q_$qi")?.let { it.height * (qColW / it.width.coerceAtLeast(1).toFloat()) + 4f }
                ?: buildRtlLayout("س${qi + 1}/ ${q.mainPrompt.ifBlank { "أجب عما يأتي:" }}", qP, qColW, lineMult = lMult).height.toFloat()
            var h = qH + 5f
            val brs = ministerialBranchLines(q)
            if (!spec.isAnswerKey) brs.forEachIndexed { bi, bt ->
                h += preMath?.get("b_${qi}_$bi")?.let { it.height * ((qColW - 22) / it.width.coerceAtLeast(1).toFloat()) + 3f }
                    ?: (buildRtlLayout(ministerialBranchPrefix(bi, bt), bP, qColW - 22, lineMult = lMult).height + 3f)
            } else {
                if (q.modelAnswer.isNotBlank()) h += preMath?.get("a_$qi")?.let { it.height * ((qColW - 18) / it.width.coerceAtLeast(1).toFloat()) + 4f }
                    ?: (buildRtlLayout("الجواب: ${q.modelAnswer}", aP, qColW - 18, lineMult = lMult).height + 4f)
                brs.forEachIndexed { bi, bt ->
                    val ans = q.branchAnswers.getOrNull(bi).orEmpty().trim()
                    h += buildRtlLayout("${ministerialBranchPrefix(bi, bt)}\n← الجواب: ${ans.ifBlank { "لم تُضف إجابة بعد" }}", aP, qColW - 22, lineMult = lMult).height + 4f
                }
                if (brs.isEmpty() && q.modelAnswer.isBlank()) h += buildRtlLayout("لم تُضف إجابة نموذجية لهذا السؤال بعد.", aP, qColW - 18, lineMult = lMult).height + 4f
            }
            QChunk(qi, q, h + 18f)
        }
        val firstHdr = 198f; val contHdr = 44f
        val pages = mutableListOf<List<QChunk>>(); var cur = mutableListOf<QChunk>(); var yEst = firstHdr
        chunks.forEach { ch ->
            if (cur.isNotEmpty() && yEst + ch.h > footLimitY) { pages.add(cur); cur = mutableListOf(); yEst = contHdr }
            cur.add(ch); yEst += ch.h
        }
        if (cur.isNotEmpty() || pages.isEmpty()) pages.add(cur)
        doc = PdfDocument()
        pages.forEachIndexed { pi, list ->
            val pg = doc!!.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pi + 1).create())
            val c = pg.canvas; c.drawColor(Color.WHITE)
            c.drawRect(20f, 20f, pageW - 20f, pageH - 20f, frameP)
            var y = if (pi == 0) drawMinisterialHeader(c, spec, logoBmp, pageW, marginX, regTf, boldTf) else 38f
            list.forEachIndexed { li, ch ->
                val qTop = y; val qRightX = marginX + markW + 10f
                DrawCanvasLayout(c, buildRtlLayout("(${ch.q.marks} درجة)", mP, markW.toInt(), Layout.Alignment.ALIGN_OPPOSITE, 0f, 1.0f), marginX, qTop + 2f)
                val qBmp = preMath?.get("q_${ch.idx}")?.takeIf { !it.isRecycled }
                if (qBmp != null) {
                    val dh = qBmp.height * (qColW / qBmp.width.coerceAtLeast(1).toFloat())
                    c.drawBitmap(qBmp, null, RectF(qRightX, qTop, qRightX + qColW, qTop + dh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                    y += dh + 5f
                } else {
                    val ql = buildRtlLayout("س${ch.idx + 1}/ ${ch.q.mainPrompt.ifBlank { "أجب عما يأتي:" }}", qP, qColW, lineMult = lMult)
                    DrawCanvasLayout(c, ql, qRightX, qTop); y += ql.height + 5f
                }
                val brs = ministerialBranchLines(ch.q)
                if (!spec.isAnswerKey) brs.forEachIndexed { bi, bt ->
                    val bBmp = preMath?.get("b_${ch.idx}_$bi")?.takeIf { !it.isRecycled }
                    if (bBmp != null) {
                        val dw = (qColW - 22).toFloat(); val dh = bBmp.height * (dw / bBmp.width.coerceAtLeast(1).toFloat())
                        c.drawBitmap(bBmp, null, RectF(qRightX, y, qRightX + dw, y + dh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                        y += dh + 3f
                    } else {
                        val bl = buildRtlLayout(ministerialBranchPrefix(bi, bt), bP, qColW - 22, lineMult = lMult)
                        DrawCanvasLayout(c, bl, qRightX, y); y += bl.height + 3f
                    }
                } else {
                    if (ch.q.modelAnswer.isNotBlank()) {
                        val aBmp = preMath?.get("a_${ch.idx}")?.takeIf { !it.isRecycled }
                        if (aBmp != null) {
                            val dw = (qColW - 18).toFloat(); val dh = aBmp.height * (dw / aBmp.width.coerceAtLeast(1).toFloat())
                            c.drawBitmap(aBmp, null, RectF(qRightX, y, qRightX + dw, y + dh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                            y += dh + 4f
                        } else {
                            val al = buildRtlLayout("الجواب: ${ch.q.modelAnswer}", aP, qColW - 18, lineMult = lMult)
                            DrawCanvasLayout(c, al, qRightX, y); y += al.height + 4f
                        }
                    }
                    brs.forEachIndexed { bi, bt ->
                        val ans = ch.q.branchAnswers.getOrNull(bi).orEmpty().trim()
                        val al = buildRtlLayout("${ministerialBranchPrefix(bi, bt)}\n← الجواب: ${ans.ifBlank { "لم تُضف إجابة بعد" }}", aP, qColW - 22, lineMult = lMult)
                        DrawCanvasLayout(c, al, qRightX, y); y += al.height + 4f
                    }
                    if (brs.isEmpty() && ch.q.modelAnswer.isBlank()) {
                        val el = buildRtlLayout("لم تُضف إجابة نموذجية لهذا السؤال بعد.", aP, qColW - 18, lineMult = lMult)
                        DrawCanvasLayout(c, el, qRightX, y); y += el.height + 4f
                    }
                }
                y += 8f
                if (li < list.lastIndex && y < footLimitY - 8f) { c.drawLine(marginX, y, pageW - marginX, y, divP); y += 10f }
            }
            drawMinisterialFooter(c, spec, pageW, pageH, marginX, pi + 1, pages.size, regTf, boldTf)
            doc!!.finishPage(pg)
        }
        val tag = if (spec.isAnswerKey) "Answers" else "Questions"
        val safeName = "Exam_${tag}_${System.currentTimeMillis()}.pdf"
        val cacheFile = File(context.cacheDir, safeName)
        FileOutputStream(cacheFile).use { doc!!.writeTo(it) }
        if (action == MinisterialPdfAction.SAVE_ONLY || action == MinisterialPdfAction.PRINT) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) runCatching {
                val cv = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)?.let { uri ->
                    context.contentResolver.openOutputStream(uri)?.use { out -> FileInputStream(cacheFile).use { it.copyTo(out) } }
                }
            }
        }
        when (action) {
            MinisterialPdfAction.SHARE -> {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, if (spec.isAnswerKey) "مشاركة الأجوبة النموذجية" else "مشاركة ورقة الأسئلة"))
                onResult(true, "تم فتح قائمة مشاركة الملف بنجاح")
            }
            MinisterialPdfAction.PRINT -> {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val attr = PrintAttributes.Builder().setMediaSize(
                    if (spec.isLandscape) PrintAttributes.MediaSize.ISO_A4.asLandscape() else PrintAttributes.MediaSize.ISO_A4.asPortrait()
                ).build()
                pm?.print("امتحان ${spec.subject}", object : PrintDocumentAdapter() {
                    override fun onLayout(oldA: PrintAttributes?, newA: PrintAttributes?, cs: CancellationSignal?, cb: LayoutResultCallback?, ex: Bundle?) {
                        if (cs?.isCanceled == true) { cb?.onLayoutCancelled(); return }
                        cb?.onLayoutFinished(PrintDocumentInfo.Builder(safeName).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(pages.size).build(), true)
                    }
                    override fun onWrite(p: Array<out PageRange>?, dest: ParcelFileDescriptor?, cs: CancellationSignal?, cb: WriteResultCallback?) {
                        runCatching {
                            if (dest != null) FileInputStream(cacheFile).use { inp -> FileOutputStream(dest.fileDescriptor).use { inp.copyTo(it) } }
                            cb?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                        }.onFailure { cb?.onWriteFailed(it.message) }
                    }
                }, attr)
                onResult(true, "تم حفظ الملف وفتح معاينة الطباعة الرسمية")
            }
            MinisterialPdfAction.SAVE_ONLY -> onResult(true, "تم حفظ ملف PDF في مجلد التنزيلات بنجاح")
        }
    } catch (e: Exception) {
        onResult(false, "تعذر إنشاء الملف: ${e.localizedMessage ?: "خطأ غير متوقع"}")
    } finally {
        runCatching { doc?.close() }; runCatching { logoBmp?.recycle() }
        preMath?.values?.forEach { if (!it.isRecycled) runCatching { it.recycle() } }
    }
}
