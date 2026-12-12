package com.example.ui.screens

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
import com.example.util.CurriculumGoldenEngine
import kotlinx.coroutines.launch

@Composable
internal fun LocalCurriculumReviewDialog(
    plan: SmartCurriculumPlan, teachers: List<UserAccount>, adminName: String,
    onDismiss: () -> Unit, onSaveDraft: (SmartCurriculumPlan) -> Unit, onApproveAndSchedule: (SmartCurriculumPlan) -> Unit
) {
    val scope = rememberCoroutineScope()
    var units by remember(plan.id) { mutableStateOf(plan.units) }
    var assignedId by remember(plan.id) { mutableStateOf(plan.assignedTeacherId) }
    var assignedName by remember(plan.id) { mutableStateOf(plan.assignedTeacherName) }
    var newUnit by remember { mutableStateOf("") }; var draftByUnit by remember { mutableStateOf(emptyMap<String, String>()) }
    var teacherMenu by remember { mutableStateOf(false) }; var libMsg by remember { mutableStateOf("") }; var pubBusy by remember { mutableStateOf(false) }

    fun buildPlan(clearFlags: Boolean = false) = plan.copy(
        assignedTeacherId = assignedId, assignedTeacherName = assignedName, processingStats = null,
        units = units.mapIndexed { ui, u ->
            u.copy(orderIndex = ui, needsReview = if (clearFlags) false else u.needsReview,
                lessons = u.lessons.mapIndexed { li, l -> l.copy(orderIndex = li, needsReview = if (clearFlags) false else l.needsReview) })
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("مراجعة منهج ${plan.subjectName}", fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                Text("${plan.gradeClass} (${plan.sectionName}) • ${units.size} وحدة • ${units.sumOf { it.lessons.size }} درس", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (teachers.isNotEmpty()) Box(Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { teacherMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("المعلم المسؤول: ${assignedName.ifBlank { "اختر معلماً" }}", fontSize = 12.sp) }
                            DropdownMenu(teacherMenu, { teacherMenu = false }) { teachers.forEach { t -> DropdownMenuItem(text = { Text(t.fullName) }, onClick = { assignedId = t.id; assignedName = t.fullName; teacherMenu = false }) } }
                        }
                        OutlinedButton(enabled = !pubBusy && units.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
                            scope.launch { pubBusy = true; val ok = CurriculumGoldenEngine.publishToOfficialLibrary(buildPlan(true)); libMsg = if (ok) "تم حفظ المنهج في المكتبة الرسمية بنجاح" else "تعذر الحفظ، تحقق من الإنترنت"; pubBusy = false }
                        }) { Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text(if (pubBusy) "جاري الحفظ..." else "حفظ في المكتبة الرسمية للمدارس", fontSize = 11.5.sp) }
                        if (libMsg.isNotBlank()) Text(libMsg, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                    }
                }
                items(units, key = { it.id }) { u ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(0.45f), shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(u.title, { txt -> units = units.map { if (it.id == u.id) it.copy(title = txt) else it } }, label = { Text("الوحدة/الفصل", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                IconButton(onClick = { units = units.filterNot { it.id == u.id } }) { Icon(Icons.Filled.Delete, null, tint = Color(0xFFDC2626)) }
                            }
                            u.lessons.forEachIndexed { li, l ->
                                LocalReviewLessonRow(l, li, u.lessons.size, "",
                                    onUpdate = { nl -> units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons.map { if (it.id == l.id) nl else it }) } },
                                    onMove = { d -> val ni = li + d; if (ni in u.lessons.indices) units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons.toMutableList().apply { add(ni, removeAt(li)) }) } },
                                    onDelete = { units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons.filterNot { it.id == l.id }) } },
                                    onPreview = {})
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                OutlinedTextField(draftByUnit[u.id].orEmpty(), { draftByUnit = draftByUnit + (u.id to it) }, placeholder = { Text("إضافة درس...", fontSize = 11.5.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                FilledTonalIconButton(onClick = { val t = draftByUnit[u.id].orEmpty().trim(); if (t.isNotBlank()) { units = units.map { cu -> if (cu.id != u.id) cu else cu.copy(lessons = cu.lessons + SmartCurriculumLesson("ls_${System.currentTimeMillis()}", t, cu.lessons.size, 2)) }; draftByUnit = draftByUnit + (u.id to "") } }) { Icon(Icons.Filled.Add, null) }
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(newUnit, { newUnit = it }, placeholder = { Text("إضافة وحدة جديدة...") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { if (newUnit.isNotBlank()) { units = units + SmartCurriculumUnit("un_${System.currentTimeMillis()}", newUnit.trim(), units.size, emptyList()); newUnit = "" } }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))) { Text("إضافة") }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onSaveDraft(buildPlan()) }) { Text("حفظ مسودة", fontSize = 12.sp) }
                Button(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)), onClick = { onApproveAndSchedule(buildPlan(true)) }) { Icon(Icons.Filled.Verified, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("اعتماد وتوليد", fontSize = 12.sp) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
