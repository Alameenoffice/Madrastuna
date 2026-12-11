package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.model.*
import com.example.util.LocalCurriculumProcessingEngine
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocalCurriculumProgressDialog(
    state: LocalProcessingProgressState,
    onDismiss: () -> Unit,
    onProceedToReview: () -> Unit
) {
    val ctx = LocalContext.current
    var logFilter by remember { mutableStateOf("ALL") }
    var previewPage by remember { mutableStateOf<Int?>(null) }
    val filteredLogs = remember(state.pageLogs, logFilter) {
        when (logFilter) {
            "OCR" -> state.pageLogs.filter { it.status == PageProcessStatus.DONE_OCR }
            "FAILED" -> state.pageLogs.filter { it.status == PageProcessStatus.FAILED }
            else -> state.pageLogs.filter { it.status != PageProcessStatus.PENDING }.reversed()
        }
    }
    AlertDialog(
        onDismissRequest = { if (!state.isRunning) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("معالجة الكتاب محلياً على الجهاز", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("${state.bookTitle} • ${state.fileName}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF059669).copy(0.12f)) {
                    Text("خصوصية 100%: لا يتم رفع PDF ولا استخدام API سحابي", Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 10.sp, color = Color(0xFF059669), fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 470.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val pctStr = String.format(Locale.US, "%.2f%%", state.progressPercent)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(state.currentStage, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color(0xFF0F766E), modifier = Modifier.weight(1f))
                    Text(pctStr, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = Color(0xFF0F766E))
                }
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFFE2E8F0))) {
                    Box(Modifier.fillMaxWidth((state.progressPercent / 100f).coerceIn(0f, 1f)).fillMaxHeight().background(if (state.failedPages > 0 && state.isCompleted) Color(0xFFD97706) else Color(0xFF059669)))
                }
                if (state.statusMessage.isNotBlank()) Text(state.statusMessage, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.errorMessage.isNotBlank()) Text(state.errorMessage, fontSize = 11.5.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProcessingStatChip("الإجمالي", "${state.totalPages}", Color(0xFF334155), Modifier.weight(1f))
                    ProcessingStatChip("تمت معالجتها", "${state.processedPages}", Color(0xFF059669), Modifier.weight(1f))
                    ProcessingStatChip("المتبقي", "${state.remainingPages}", Color(0xFF0284C7), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProcessingStatChip("الجارية", if (state.isRunning) "${state.currentlyProcessingPage}" else "-", Color(0xFFD97706), Modifier.weight(1f))
                    ProcessingStatChip("OCR محلي", "${state.ocrCompletedPages}", Color(0xFF2563EB), Modifier.weight(1f))
                    ProcessingStatChip("فشلت", "${state.failedPages}", Color(0xFFDC2626), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to "السجل (${state.processedPages + state.failedPages})", "OCR" to "OCR (${state.ocrCompletedPages})", "FAILED" to "فاشلة (${state.failedPages})").forEach { (k, lbl) ->
                        FilterChip(selected = logFilter == k, onClick = { logFilter = k }, label = { Text(lbl, fontSize = 10.5.sp) })
                    }
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(filteredLogs.take(80), key = { it.pageNumber }) { lg ->
                        PageLogRowCard(lg, onPreview = if (state.sourceFingerprint.isNotBlank()) ({ previewPage = lg.pageNumber }) else null)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (state.isRunning) {
                    OutlinedButton(onClick = { if (state.isPaused) LocalCurriculumProcessingEngine.resumePausedProcessing() else LocalCurriculumProcessingEngine.pauseProcessing() }) {
                        Text(if (state.isPaused) "استئناف" else "إيقاف مؤقت", fontSize = 12.sp)
                    }
                    TextButton(onClick = { LocalCurriculumProcessingEngine.cancelProcessing() }) { Text("إلغاء", color = Color(0xFFDC2626), fontSize = 12.sp) }
                } else {
                    if (state.sourceFingerprint.isNotBlank()) TextButton(onClick = { LocalCurriculumProcessingEngine.clearTemporaryFiles(ctx, state.sourceFingerprint); onDismiss() }) { Text("حذف المؤقت", color = Color(0xFFDC2626), fontSize = 11.5.sp) }
                    if (state.isCompleted) Button(onClick = onProceedToReview) { Text("مراجعة الهيكل (${state.extractedUnits.size} وحدة)", fontSize = 12.sp) }
                    else TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
            }
        }
    )
    if (previewPage != null && state.sourceFingerprint.isNotBlank()) SourcePagePreviewDialog(state.sourceFingerprint, previewPage!!) { previewPage = null }
}
