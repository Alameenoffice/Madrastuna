package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.model.SmartCurriculumLesson

@Composable
internal fun LocalReviewLessonRow(
    lesson: SmartCurriculumLesson, idx: Int, total: Int, fp: String,
    onUpdate: (SmartCurriculumLesson) -> Unit, onMove: (Int) -> Unit,
    onDelete: () -> Unit, onPreview: (Int) -> Unit
) {
    val borderCol = if (lesson.needsReview) Color(0xFFD97706) else Color(0xFFE2E8F0)
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = if (lesson.needsReview) Color(0xFFFEF3C7).copy(0.45f) else MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, borderCol)) {
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                OutlinedTextField(lesson.title, { onUpdate(lesson.copy(title = it)) }, maxLines = 2, modifier = Modifier.weight(1f), textStyle = LocalTextStyle.current.copy(fontSize = 12.sp))
                Column {
                    IconButton(onClick = { onMove(-1) }, enabled = idx > 0, modifier = Modifier.size(22.dp)) { Icon(Icons.Filled.KeyboardArrowUp, null, modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = { onMove(1) }, enabled = idx < total - 1, modifier = Modifier.size(22.dp)) { Icon(Icons.Filled.KeyboardArrowDown, null, modifier = Modifier.size(16.dp)) }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) { Icon(Icons.Filled.Close, null, tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp)) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OutlinedTextField(if (lesson.startPage > 0) "${lesson.startPage}" else "", { v -> onUpdate(lesson.copy(startPage = v.filter(Char::isDigit).toIntOrNull() ?: 0)) }, label = { Text("من ص", fontSize = 8.5.sp, maxLines = 1, softWrap = false) }, singleLine = true, modifier = Modifier.weight(1f), textStyle = LocalTextStyle.current.copy(fontSize = 11.sp))
                OutlinedTextField(if (lesson.endPage > 0) "${lesson.endPage}" else "", { v -> onUpdate(lesson.copy(endPage = v.filter(Char::isDigit).toIntOrNull() ?: 0)) }, label = { Text("إلى ص", fontSize = 8.5.sp, maxLines = 1, softWrap = false) }, singleLine = true, modifier = Modifier.weight(1f), textStyle = LocalTextStyle.current.copy(fontSize = 11.sp))
                OutlinedTextField("${lesson.estimatedPeriods}", { v -> onUpdate(lesson.copy(estimatedPeriods = (v.filter(Char::isDigit).toIntOrNull() ?: 1).coerceIn(1, 10))) }, label = { Text("حصص", fontSize = 8.5.sp, maxLines = 1, softWrap = false) }, singleLine = true, modifier = Modifier.weight(1f), textStyle = LocalTextStyle.current.copy(fontSize = 11.sp))
                if (fp.isNotBlank() && lesson.startPage > 0) IconButton(onClick = { onPreview(lesson.startPage) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Visibility, null, tint = Color(0xFF0284C7), modifier = Modifier.size(16.dp)) }
                if (lesson.needsReview) TextButton(onClick = { onUpdate(lesson.copy(needsReview = false, reviewNote = "")) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text("تأكيد", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309)) }
            }
        }
    }
}
