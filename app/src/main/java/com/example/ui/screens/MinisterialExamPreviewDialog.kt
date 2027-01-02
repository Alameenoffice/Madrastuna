package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.util.KaTeXRenderer
import kotlin.math.roundToInt

private val ExamAmiriFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)
private val ExamCairoFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_bold, FontWeight.Bold)
)
@Composable
internal fun MinisterialExamPreviewDialog(
    spec: MinisterialExamDocSpec,
    onDismiss: () -> Unit,
    onResult: (Boolean, String) -> Unit
) {
    val ctx = LocalContext.current
    var isAnswerTab by remember { mutableStateOf(spec.isAnswerKey) }
    var isLandscape by remember { mutableStateOf(spec.isLandscape) }
    var zoomPct by remember { mutableStateOf(100) }
    var fitWidth by remember { mutableStateOf(true) }
    var useCairo by remember { mutableStateOf(spec.useCairoFont) }
    val models = listOf("A", "B", "C", "")
    var modelIdx by remember { mutableStateOf(models.indexOf(spec.modelLabel).takeIf { it >= 0 } ?: 0) }
    val activeSpec = remember(spec, isAnswerTab, isLandscape, modelIdx, useCairo) {
        spec.copy(isAnswerKey = isAnswerTab, isLandscape = isLandscape, modelLabel = models[modelIdx], useCairoFont = useCairo)
    }
    val totalMarks = remember(activeSpec.questions) { activeSpec.questions.sumOf { it.marks.coerceAtLeast(0) } }
    val qCount = remember(activeSpec.questions) { activeSpec.questions.count { it.mainPrompt.isNotBlank() || ministerialBranchLines(it).isNotEmpty() } }
    val runAction: (MinisterialPdfAction) -> Unit = { act -> executeMinisterialExamPdf(ctx, activeSpec, act, onResult = onResult) }
    val topBarBg = Color(0xFF132A2E); val emerald = Color(0xFF145242); val paperBg = Color(0xFFD5DADF)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(Modifier.fillMaxSize().background(Color(0xFFF3F6F5)).statusBarsPadding().navigationBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().background(topBarBg).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "رجوع", tint = Color.White)
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f)) {
                        Text("معاينة الورقة", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1)
                        Text("تنسيق وزاري مطابق للطباعة (A4)", color = Color(0xFFD1E7E0), fontSize = 11.5.sp, maxLines = 1)
                    }
                    IconButton(onClick = { runAction(MinisterialPdfAction.SAVE_ONLY) }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Filled.Description, "PDF", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = { runAction(MinisterialPdfAction.PRINT) }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Filled.Print, "طباعة", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().background(Color.White).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    PreviewMetaChip("A4", Color(0xFFECFDF5), Color(0xFF065F46), Icons.Filled.Description)
                    Surface(onClick = { useCairo = !useCairo }, shape = RoundedCornerShape(10.dp), color = Color(0xFFFEF3C7), border = BorderStroke(0.8.dp, Color(0xFFF59E0B))) {
                        Text(if (useCairo) "الخط: واضح" else "الخط: أميري", color = Color(0xFF78350F), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    PreviewMetaChip("$qCount أسئلة", Color(0xFFF1F5F9), Color(0xFF334155), Icons.Filled.FormatListNumbered)
                    val mTxt = if (models[modelIdx].isBlank()) "بدون نموذج" else "النموذج ${models[modelIdx]}"
                    Surface(onClick = { modelIdx = (modelIdx + 1) % models.size }, shape = RoundedCornerShape(10.dp), color = Color(0xFFEFF6FF), border = BorderStroke(0.8.dp, Color(0xFFBFDBFE))) {
                        Text(mTxt, color = Color(0xFF1E3A8A), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    val (mBg, mFg, mLabel) = when {
                        totalMarks > 100 -> Triple(Color(0xFFFEF2F2), Color(0xFFB91C1C), "زيادة ${totalMarks - 100} درجة")
                        totalMarks == 100 -> Triple(Color(0xFFECFDF5), Color(0xFF065F46), "المجموع 100 درجة")
                        else -> Triple(Color(0xFFFFFBEB), Color(0xFF92400E), "المجموع $totalMarks درجة")
                    }
                    PreviewMetaChip(mLabel, mBg, mFg, Icons.Filled.Info)
                }
                Row(Modifier.fillMaxWidth().background(Color(0xFFF3F6F5)).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreviewTabBtn("ورقة الأسئلة", !isAnswerTab, emerald, Modifier.weight(1f)) { isAnswerTab = false }
                    PreviewTabBtn("الأجوبة النموذجية", isAnswerTab, emerald, Modifier.weight(1f)) { isAnswerTab = true }
                }
                Row(
                    Modifier.fillMaxWidth().background(Color.White).border(0.6.dp, Color(0xFFE2E8F0)).padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { fitWidth = false; zoomPct = (zoomPct - 15).coerceAtLeast(60) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.Remove, null, tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp)) }
                        Text("$zoomPct%", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        IconButton(onClick = { fitWidth = false; zoomPct = (zoomPct + 15).coerceAtMost(180) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.Add, null, tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp)) }
                    }
                    Surface(onClick = { fitWidth = true; zoomPct = 100 }, shape = RoundedCornerShape(10.dp), color = if (fitWidth) Color(0xFFF1F5F9) else Color.White, border = BorderStroke(0.9.dp, Color(0xFFCBD5E1))) {
                        Text("عرض كامل", color = Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Surface(onClick = { isLandscape = !isLandscape }, shape = RoundedCornerShape(10.dp), color = topBarBg) {
                        Text(if (isLandscape) "أفقي" else "عمودي", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).background(paperBg)) {
                    val baseW = (maxWidth - 18.dp).coerceAtLeast(240.dp)
                    val targetW = if (fitWidth) baseW else (baseW * (zoomPct / 100f))
                    val targetH = if (isLandscape) targetW * (595f / 842f) else targetW * (842f / 595f)
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(vertical = 12.dp, horizontal = 9.dp), contentAlignment = Alignment.TopCenter) {
                        MinisterialPaperA4Sheet(activeSpec, targetW, targetH, Modifier.shadow(6.dp, RoundedCornerShape(3.dp)))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().background(Color.White).border(0.7.dp, Color(0xFFE2E8F0)).padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { runAction(MinisterialPdfAction.SAVE_ONLY) }, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = Color.White), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp), modifier = Modifier.weight(1f).height(46.dp)) {
                        Icon(Icons.Filled.Download, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(4.dp))
                        Text("حفظ PDF", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                    }
                    OutlinedButton(onClick = { runAction(MinisterialPdfAction.SHARE) }, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.2.dp, Color(0xFF0F172A)), colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp), modifier = Modifier.weight(1f).height(46.dp)) {
                        Icon(Icons.Filled.Share, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(4.dp))
                        Text("مشاركة", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                    }
                    OutlinedButton(onClick = { runAction(MinisterialPdfAction.PRINT) }, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.2.dp, Color(0xFF0F172A)), colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp), modifier = Modifier.weight(1f).height(46.dp)) {
                        Icon(Icons.Filled.Print, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(4.dp))
                        Text("طباعة", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMetaChip(text: String, bg: Color, fg: Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(Modifier.clip(RoundedCornerShape(10.dp)).background(bg).border(0.7.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}
@Composable
private fun PreviewTabBtn(label: String, active: Boolean, emerald: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(42.dp), shape = RoundedCornerShape(12.dp), color = if (active) emerald else Color.White, border = BorderStroke(1.dp, if (active) emerald else Color(0xFFD5DEE3))) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (active) Color.White else Color(0xFF1F2937), fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, maxLines = 1, softWrap = false)
        }
    }
}
@Composable
private fun MinisterialPaperA4Sheet(spec: MinisterialExamDocSpec, widthDp: Dp, minHeightDp: Dp, modifier: Modifier = Modifier) {
    val activeQs = remember(spec.questions) { spec.questions.filter { it.mainPrompt.isNotBlank() || ministerialBranchLines(it).isNotEmpty() }.ifEmpty { spec.questions } }
    val scale = (widthDp.value / if (spec.isLandscape) 520f else 360f).coerceIn(0.72f, 1.85f)
    val fScale = if (spec.useCairoFont) 0.85f else 1.0f
    val sheetFont = if (spec.useCairoFont) ExamCairoFamily else ExamAmiriFamily
    val fH = (9.8f * scale * fScale).sp; val fQ = (11.2f * scale * fScale).sp; val fB = (10.5f * scale * fScale).sp; val fBas = (12.0f * scale * fScale).sp
    val ink = Color(0xFF111827); val ansColor = Color(0xFF064E3B)
    Column(modifier.width(widthDp).heightIn(min = minHeightDp).background(Color.White).padding((7f * scale).dp).border(1.2.dp, Color(0xFF111827)).padding(horizontal = (11f * scale).dp, vertical = (11f * scale).dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(0.32f), horizontalAlignment = Alignment.Start) {
                Text("جمهورية العراق", fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
                Text(spec.ministryName.ifBlank { "وزارة التربية" }, fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
                if (spec.directorate.isNotBlank()) Text(spec.directorate, fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
                Text(spec.schoolName.ifBlank { "مدرستي الذكية" }, fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
            }
            Column(Modifier.weight(0.38f), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.logo_iraq), null, modifier = Modifier.size((34f * scale).dp), contentScale = ContentScale.Fit)
                Spacer(Modifier.height((2f * scale).dp))

                Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = fBas, color = ink, textAlign = TextAlign.Center, maxLines = 1)
                Spacer(Modifier.height((2f * scale).dp))
                Text(spec.round.ifBlank { "امتحان مدرسي" } + (if (spec.modelLabel.isNotBlank()) " (${spec.modelLabel})" else ""), fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = (9.2f * scale).sp, color = ink, textAlign = TextAlign.Center, lineHeight = (12f * scale).sp)
                if (spec.academicYear.isNotBlank()) Text("للعام الدراسي ${cleanMinisterialYear(spec.academicYear)}", fontFamily = sheetFont, fontSize = (8.2f * scale).sp, color = ink, textAlign = TextAlign.Center)
            }
            Column(Modifier.weight(0.30f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("المادة: ${spec.subject.ifBlank { "مادة عامة" }}", fontFamily = sheetFont, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
                Text("الصف: ${spec.gradeClass.ifBlank { "—" }}", fontFamily = sheetFont, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
                Text("الزمن: ${spec.duration.ifBlank { "ساعة واحدة" }}", fontFamily = sheetFont, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
                if (spec.date.isNotBlank()) Text("التاريخ: ${cleanMinisterialDate(spec.date)}", fontFamily = sheetFont, fontSize = fH, color = ink, lineHeight = (12.5f * scale).sp)
            }
        }
        Spacer(Modifier.height((6f * scale).dp))
        HorizontalDivider(thickness = (1.1f * scale).coerceAtLeast(1f).dp, color = ink)
        val noteTxt = if (spec.isAnswerKey) "الأجوبة النموذجية الرسمية وتوزيع الدرجات" else spec.note.trim()
        if (noteTxt.isNotBlank()) {
            Text(noteTxt, fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = (9.4f * scale).sp, color = if (spec.isAnswerKey) ansColor else ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = (5f * scale).dp))
        }
        Spacer(Modifier.height((4f * scale).dp))
        activeQs.forEachIndexed { qi, q ->
            val pTxt = "س${qi + 1}/ ${q.mainPrompt.ifBlank { "أجب عما يأتي:" }}"
            val brs = ministerialBranchLines(q)
            val hasMathQ = remember(q, spec.isAnswerKey) { KaTeXRenderer.hasAnyMath(listOf(q.mainPrompt, q.modelAnswer) + brs + q.branchAnswers) }
            Row(Modifier.fillMaxWidth().padding(vertical = (4f * scale).dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((2f * scale).dp)) {
                    if (hasMathQ) {
                        val blk = buildList {
                            add(pTxt to true)
                            if (!spec.isAnswerKey) brs.forEachIndexed { bi, bt -> add(ministerialBranchPrefix(bi, bt) to false) }
                            else {
                                if (q.modelAnswer.isNotBlank()) add("الجواب: ${q.modelAnswer}" to false)
                                brs.forEachIndexed { bi, bt -> add("${ministerialBranchPrefix(bi, bt)} — الجواب: ${q.branchAnswers.getOrNull(bi).orEmpty().ifBlank { "لم تُضف إجابة" }}" to false) }
                            }
                        }
                        KaTeXPaperPreview(items = blk, fontSizePx = (11f * scale), widthCssPx = (widthDp.value * 0.72f).roundToInt().coerceAtLeast(180), modifier = Modifier.fillMaxWidth().heightIn(min = (44f * scale).dp))
                    } else {
                        Text(pTxt, fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = fQ, color = ink, lineHeight = (13.5f * scale).sp)
                        if (!spec.isAnswerKey) brs.forEachIndexed { bi, bt ->
                            Text(ministerialBranchPrefix(bi, bt), fontFamily = sheetFont, fontSize = fB, color = Color(0xFF1F2937), lineHeight = (13f * scale).sp, modifier = Modifier.padding(start = (12f * scale).dp))
                        } else {
                            if (q.modelAnswer.isNotBlank()) Text("الجواب: ${q.modelAnswer}", fontFamily = sheetFont, fontSize = fB, color = ansColor, lineHeight = (13f * scale).sp, modifier = Modifier.padding(start = (10f * scale).dp))
                            brs.forEachIndexed { bi, bt ->
                                Text(ministerialBranchPrefix(bi, bt), fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = (8.8f * scale).sp, color = ink, modifier = Modifier.padding(start = (10f * scale).dp))
                                Text("← ${q.branchAnswers.getOrNull(bi).orEmpty().ifBlank { "لم تُضف إجابة نموذجية لهذا الفرع بعد" }}", fontFamily = sheetFont, fontSize = (8.8f * scale).sp, color = ansColor, modifier = Modifier.padding(start = (18f * scale).dp))
                            }
                            if (brs.isEmpty() && q.modelAnswer.isBlank()) Text("لم تُضف إجابة نموذجية لهذا السؤال بعد.", fontFamily = sheetFont, fontSize = (8.6f * scale).sp, color = Color(0xFF64748B), modifier = Modifier.padding(start = (10f * scale).dp))
                        }
                    }
                }
                Text("(${q.marks} درجة)", fontFamily = sheetFont, fontSize = (8.8f * scale).sp, color = ink, maxLines = 1, softWrap = false, textAlign = TextAlign.End, modifier = Modifier.padding(start = (6f * scale).dp).widthIn(min = (44f * scale).dp))
            }
            if (qi < activeQs.lastIndex) HorizontalDivider(thickness = 0.6.dp, color = Color(0xFFCBD5E1), modifier = Modifier.padding(vertical = (3f * scale).dp))
        }
        Spacer(Modifier.weight(1f, fill = true))
        Spacer(Modifier.height((14f * scale).dp))
        HorizontalDivider(thickness = 0.8.dp, color = Color(0xFF334155))
        Spacer(Modifier.height((4f * scale).dp))
        val endTxt = if (spec.isAnswerKey) "انتهت الأجوبة النموذجية — مع تمنياتي لكم بالتوفيق" else "انتهت الأسئلة — مع تمنياتي لكم بالتوفيق"
        Text(endTxt, fontFamily = sheetFont, fontWeight = FontWeight.Bold, fontSize = (9f * scale).sp, color = ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        val roleLbl = if (spec.isPrimaryStage) "معلم المادة" else "مدرس المادة"
        val tClean = spec.teacherName.trim().takeIf { it.isNotBlank() && it != "معلم المادة" && it != "مدرس المادة" && it != "مدرّس المادة" } ?: "........................"
        Text("$roleLbl: $tClean", fontFamily = sheetFont, fontSize = (8.4f * scale).sp, color = ink, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = (3f * scale).dp))
        Text("صفحة 1 من 1", fontFamily = sheetFont, fontSize = (7.6f * scale).sp, color = Color(0xFF64748B), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = (2f * scale).dp))
    }
}
