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
import java.util.Locale

@Composable
internal fun LocalCurriculumReviewDialog(
    plan: SmartCurriculumPlan, teachers: List<UserAccount>, adminName: String,
    onDismiss: () -> Unit, onSaveDraft: (SmartCurriculumPlan) -> Unit, onApproveAndSchedule: (SmartCurriculumPlan) -> Unit
) {
    var units by remember(plan.id) { mutableStateOf(plan.units) }
    var assignedId by remember(plan.id) { mutableStateOf(plan.assignedTeacherId) }
    var assignedName by remember(plan.id) { mutableStateOf(plan.assignedTeacherName) }
    var newUnit by remember { mutableStateOf("") }; var draftByUnit by remember { mutableStateOf(emptyMap<String, String>()) }
    var teacherMenu by remember { mutableStateOf(false) }; var showCompare by remember { mutableStateOf(false) }
    var previewPg by remember { mutableStateOf<Int?>(null) }; var showException by remember { mutableStateOf(false) }
    var exceptionReason by remember { mutableStateOf(plan.processingStats?.exceptionReason.orEmpty()) }
    val stats = plan.processingStats; val fp = stats?.sourceFingerprint.orEmpty()
    val unconfirmed = units.count { it.needsReview } + units.sumOf { u -> u.lessons.count { it.needsReview } }
    val incompletePages = stats != null && (stats.failedPages > 0 || (stats.totalPages > 0 && stats.processedPages < stats.totalPages))
    fun buildPlan(exBy: String = "", exReason: String = ""): SmartCurriculumPlan {
        val normUnits = units.mapIndexed { ui, u -> u.copy(orderIndex = ui, lessons = u.lessons.mapIndexed { li, l -> l.copy(orderIndex = li) }) }
        val updStats = stats?.copy(unconfirmedItemsCount = unconfirmed, exceptionApprovedBy = exBy.ifBlank { stats.exceptionApprovedBy }, exceptionReason = exReason.ifBlank { stats.exceptionReason })
        return plan.copy(assignedTeacherId = assignedId, assignedTeacherName = assignedName, units = normUnits, processingStats = updStats)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("مراجعة هيكل منهج ${plan.subjectName}", fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                Text("${plan.gradeClass} (${plan.sectionName}) • ${units.size} فصل • ${units.sumOf { it.lessons.size }} درس", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 430.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (stats != null && stats.totalPages > 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                ProcessingStatChip("الصفحات", "${stats.processedPages}/${stats.totalPages}", Color(0xFF059669), Modifier.weight(1f))
                                ProcessingStatChip("الاكتمال", String.format(Locale.US, "%.1f%%", stats.completionRatioPercent), Color(0xFF0284C7), Modifier.weight(1f))
                                ProcessingStatChip("تحتاج مراجعة", "${unconfirmed + stats.failedPages}", if (unconfirmed + stats.failedPages > 0) Color(0xFFD97706) else Color(0xFF059669), Modifier.weight(1f))
                            }
                            OutlinedButton(onClick = { showCompare = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.CompareArrows, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("مقارنة الفهرس الأصلي بالهيكل المستخرج", fontSize = 11.5.sp) }
                        }
                        if (teachers.isNotEmpty()) Box(Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { teacherMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("المعلم المسؤول: ${assignedName.ifBlank { "اختر معلماً" }}", fontSize = 12.sp) }
                            DropdownMenu(teacherMenu, { teacherMenu = false }) { teachers.forEach { t -> DropdownMenuItem(text = { Text(t.fullName) }, onClick = { assignedId = t.id; assignedName = t.fullName; teacherMenu = false }) } }
                        }
                    }
                }
                items(units, key = { it.id }) { u ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(0.45f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, if (u.needsReview) Color(0xFFD97706) else Color.Transparent)) {
                        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(u.title, { txt -> units = units.map { if (it.id == u.id) it.copy(title = txt, needsReview = false) else it } }, label = { Text("الفصل/الوحدة" + if (u.startPage > 0) " (ص ${u.startPage})" else "", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                IconButton(onClick = { units = units.filterNot { it.id == u.id } }) { Icon(Icons.Filled.Delete, null, tint = Color(0xFFDC2626)) }
                            }
                            u.lessons.forEachIndexed { li, l ->
                                LocalReviewLessonRow(l, li, u.lessons.size, fp, onUpdate = { nl -> units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons.map { if (it.id == l.id) nl else it }) } }, onMove = { d ->
                                    val ni = li + d; if (ni in u.lessons.indices) units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons.toMutableList().apply { add(ni, removeAt(li)) }) }
                                }, onDelete = { units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons.filterNot { it.id == l.id }) } }, onPreview = { previewPg = it })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                OutlinedTextField(draftByUnit[u.id].orEmpty(), { draftByUnit = draftByUnit + (u.id to it) }, placeholder = { Text("إضافة درس جديد...", fontSize = 11.5.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                FilledTonalIconButton(onClick = { val t = draftByUnit[u.id].orEmpty().trim(); if (t.isNotBlank()) { units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons + SmartCurriculumLesson("ls_${System.currentTimeMillis()}", t, cu.lessons.size, 2)) }; draftByUnit = draftByUnit + (u.id to "") } }) { Icon(Icons.Filled.Add, null) }
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(newUnit, { newUnit = it }, placeholder = { Text("إضافة فصل/وحدة جديدة...") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { if (newUnit.isNotBlank()) { units = units + SmartCurriculumUnit("un_${System.currentTimeMillis()}", newUnit.trim(), units.size, emptyList()); newUnit = "" } }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))) { Text("إضافة") }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onSaveDraft(buildPlan()) }) { Text("حفظ مسودة", fontSize = 12.sp) }
                Button(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)), onClick = {
                    if (incompletePages || unconfirmed > 0) showException = true else onApproveAndSchedule(buildPlan())
                }) { Icon(Icons.Filled.Verified, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("اعتماد وتوليد", fontSize = 12.sp) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
    if (showCompare) LocalCurriculumTocCompareDialog(buildPlan()) { showCompare = false }
    if (previewPg != null && fp.isNotBlank()) SourcePagePreviewDialog(fp, previewPg!!) { previewPg = null }
    if (showException) AlertDialog(
        onDismissRequest = { showException = false },
        title = { Text("تنبيه قبل اعتماد المنهج", fontWeight = FontWeight.Bold, color = Color(0xFFB45309)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("توجد صفحات لم تكتمل معالجتها (${stats?.failedPages ?: 0}) أو عناصر بانتظار المراجعة ($unconfirmed). لا يُسمح بالاعتماد إلا بعد مراجعتها أو تسجيل موافقة استثناء صريحة.", fontSize = 12.sp)
                OutlinedTextField(exceptionReason, { exceptionReason = it }, label = { Text("سبب الاستثناء والموافقة (إلزامي)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(enabled = exceptionReason.trim().length >= 5, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)), onClick = { showException = false; onApproveAndSchedule(buildPlan(adminName.ifBlank { "إدارة المدرسة" }, exceptionReason.trim())) }) { Text("اعتماد مع تسجيل الاستثناء") } },
        dismissButton = { TextButton(onClick = { showException = false }) { Text("العودة للمراجعة") } }
    )
}
