package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.model.*
import com.example.util.LocalCurriculumProcessingEngine

@Composable
internal fun ProcessingStatChip(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = tint.copy(0.11f), border = BorderStroke(1.dp, tint.copy(0.28f))) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = tint)
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
internal fun PageLogRowCard(log: PageProcessingLog, onPreview: (() -> Unit)? = null) {
    val col = when (log.status) {
        PageProcessStatus.DONE_TEXT -> Color(0xFF059669)
        PageProcessStatus.DONE_OCR -> Color(0xFF2563EB)
        PageProcessStatus.FAILED -> Color(0xFFDC2626)
        PageProcessStatus.PROCESSING -> Color(0xFFD97706)
        else -> Color(0xFF64748B)
    }
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = col.copy(0.07f), border = BorderStroke(1.dp, col.copy(0.22f))) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(6.dp), color = col.copy(0.18f)) {
                Text("ص ${log.pageNumber}", Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = col)
            }
            Column(Modifier.weight(1f)) {
                Text(log.detectedHeading.ifBlank { log.status.arabicLabel }, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                val meta = buildString {
                    append(log.method.ifBlank { log.status.arabicLabel })
                    if (log.extractedChars > 0) append(" • ${log.extractedChars} حرف")
                    if (log.hasTable) append(" • جدول")
                    if (log.hasEquation) append(" • معادلة")
                    if (log.errorMessage.isNotBlank()) append(" • ${log.errorMessage}")
                }
                Text(meta, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            if (onPreview != null) IconButton(onClick = onPreview, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Visibility, null, tint = col, modifier = Modifier.size(16.dp)) }
        }
    }
}

@Composable
internal fun SourcePagePreviewDialog(fingerprint: String, pageNumber: Int, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var bmp by remember(fingerprint, pageNumber) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(fingerprint, pageNumber) { mutableStateOf(true) }
    LaunchedEffect(fingerprint, pageNumber) { loading = true; bmp = LocalCurriculumProcessingEngine.renderSourcePagePreview(ctx, fingerprint, pageNumber); loading = false }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("معاينة الصفحة المصدرية (ص $pageNumber)", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Box(Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 460.dp), contentAlignment = Alignment.Center) {
                when {
                    loading -> CircularProgressIndicator()
                    bmp != null -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { val b = bmp!!; Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth().aspectRatio(b.width.toFloat() / b.height.coerceAtLeast(1))) }
                    else -> Text("تعذر تحميل معاينة الصفحة (قد تكون الملفات المؤقتة محذوفة).", fontSize = 12.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
