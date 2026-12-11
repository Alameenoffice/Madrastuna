package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.model.*

@Composable
internal fun LocalCurriculumTocCompareDialog(
    plan: SmartCurriculumPlan,
    onDismiss: () -> Unit
) {
    val stats = plan.processingStats
    val items = stats?.tocComparison.orEmpty()
    val fp = stats?.sourceFingerprint.orEmpty()
    var previewPage by remember { mutableStateOf<Int?>(null) }
    val matchedCnt = items.count { it.foundInBody }
    val missingCnt = items.count { !it.foundInBody }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مقارنة الفهرس الأصلي بالهيكل المستخرج", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 430.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProcessingStatChip("عناصر الفهرس", "${items.size}", Color(0xFF334155), Modifier.weight(1f))
                    ProcessingStatChip("مطابق بالمتن", "$matchedCnt", Color(0xFF059669), Modifier.weight(1f))
                    ProcessingStatChip("يحتاج مراجعة", "$missingCnt", Color(0xFFD97706), Modifier.weight(1f))
                }
                if (items.isEmpty()) {
                    Text("لم يُكتشف فهرس نصي تقليدي في هذا الكتاب؛ تم استخراج الهيكل من عناوين الفصول والدروس داخل الصفحات.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        itemsIndexed(items) { _, tc ->
                            val col = if (tc.foundInBody) Color(0xFF059669) else Color(0xFFD97706)
                            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = col.copy(0.08f), border = BorderStroke(1.dp, col.copy(0.25f))) {
                                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(if (tc.foundInBody) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber, null, tint = col, modifier = Modifier.size(16.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tc.tocTitle, fontSize = 12.sp, fontWeight = if (tc.itemType == "UNIT") FontWeight.ExtraBold else FontWeight.Medium)
                                        Text(if (tc.bodyStartPage > 0) "صفحة المتن: ص ${tc.bodyStartPage}" else "غير مؤكد بالمتن — يُنصح بالمراجعة اليدوية", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (fp.isNotBlank() && tc.bodyStartPage > 0) {
                                        IconButton(onClick = { previewPage = tc.bodyStartPage }, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Visibility, null, tint = col, modifier = Modifier.size(16.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
    if (previewPage != null && fp.isNotBlank()) SourcePagePreviewDialog(fp, previewPage!!) { previewPage = null }
}
