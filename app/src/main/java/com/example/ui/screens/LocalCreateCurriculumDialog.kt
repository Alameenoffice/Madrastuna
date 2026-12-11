package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.model.*
import com.example.util.*
import kotlinx.coroutines.launch

@Composable
internal fun LocalCreateCurriculumDialog(
    schoolConfig: SchoolConfig, teachers: List<UserAccount>,
    onDismiss: () -> Unit, onDraftCreated: (SmartCurriculumPlan) -> Unit
) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val prog by LocalCurriculumProcessingEngine.progress.collectAsState()
    var grade by remember { mutableStateOf(schoolConfig.registeredClasses.firstOrNull().orEmpty()) }
    var section by remember { mutableStateOf("الكل") }
    var subject by remember { mutableStateOf(schoolConfig.registeredSubjects.firstOrNull().orEmpty()) }
    var teacher by remember { mutableStateOf(teachers.firstOrNull()) }
    var edition by remember { mutableStateOf("الطبعة المعتمدة ${schoolConfig.academicYear}") }
    var periods by remember { mutableStateOf("3") }
    var tStart by remember { mutableStateOf("2026-10-01") }; var tEnd by remember { mutableStateOf("2027-05-01") }
    var outline by remember { mutableStateOf("") }; var lightMode by remember { mutableStateOf(false) }
    var uri by remember { mutableStateOf<Uri?>(null) }; var fName by remember { mutableStateOf("") }
    var showProgress by remember { mutableStateOf(false) }; var teacherMenu by remember { mutableStateOf(false) }
    var sessions by remember { mutableStateOf(LocalCurriculumProcessingEngine.listResumableSessions(ctx)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) { uri = u; fName = SmartCurriculumEngine.resolveDisplayFileName(ctx, u) } }
    fun buildDraft(units: List<SmartCurriculumUnit>, src: String, stats: CurriculumProcessingStats?) = SmartCurriculumPlan(
        id = "plan_${System.currentTimeMillis()}", schoolId = schoolConfig.schoolId, academicYear = schoolConfig.academicYear,
        schoolStage = schoolConfig.schoolStage.name, gradeClass = grade.trim(), sectionName = section.trim().ifBlank { "الكل" },
        subjectName = subject.trim(), assignedTeacherId = teacher?.id.orEmpty(), assignedTeacherName = teacher?.fullName.orEmpty(),
        editionLabel = edition.trim().ifBlank { "الطبعة المعتمدة" }, sourceFileName = src, extractedByAi = false,
        approvalStatus = CurriculumApprovalStatus.DRAFT_PENDING_REVIEW, weeklyPeriods = periods.toIntOrNull()?.coerceIn(1, 12) ?: 3,
        termStartDate = tStart.trim(), termEndDate = tEnd.trim(), units = units, processingStats = stats
    )
    if (showProgress) {
        LocalCurriculumProgressDialog(prog, onDismiss = { showProgress = false; sessions = LocalCurriculumProcessingEngine.listResumableSessions(ctx) }, onProceedToReview = {
            showProgress = false; onDraftCreated(buildDraft(prog.extractedUnits, prog.fileName, prog.processingStats)); LocalCurriculumProcessingEngine.resetState()
        })
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("إضافة منهج ومعالجة الكتاب محلياً", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sessions.isNotEmpty()) {
                    Surface(color = Color(0xFF0284C7).copy(0.10f), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFF0284C7).copy(0.3f))) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("جلسات قراءة محفوظة محلياً (استكمال القراءة):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1))
                            sessions.take(2).forEach { s ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${s.fileName} (${s.processedPages}/${s.totalPages} ص)", fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { showProgress = true; LocalCurriculumProcessingEngine.startOrResumePdfProcessing(ctx, null, s.fingerprint, subject.ifBlank { s.bookTitle }, grade, lightMode) }) { Text("استكمال", fontSize = 11.sp) }
                                    IconButton(onClick = { LocalCurriculumProcessingEngine.clearTemporaryFiles(ctx, s.fingerprint); sessions = LocalCurriculumProcessingEngine.listResumableSessions(ctx) }, modifier = Modifier.size(26.dp)) { Icon(Icons.Filled.Delete, null, tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp)) }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(subject, { subject = it }, label = { Text("اسم المادة الدراسية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(grade, { grade = it }, label = { Text("الصف") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(section, { section = it }, label = { Text("الشعبة") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                if (teachers.isNotEmpty()) Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { teacherMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("المعلم: ${teacher?.fullName ?: "اختر معلماً"}", maxLines = 1) }
                    DropdownMenu(teacherMenu, { teacherMenu = false }) { teachers.forEach { t -> DropdownMenuItem(text = { Text(t.fullName) }, onClick = { teacher = t; teacherMenu = false }) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(periods, { periods = it.filter(Char::isDigit) }, label = { Text("حصص/أسبوع") }, singleLine = true, modifier = Modifier.weight(0.75f))
                    OutlinedTextField(edition, { edition = it }, label = { Text("الطبعة") }, singleLine = true, modifier = Modifier.weight(1.25f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(tStart, { tStart = it }, label = { Text("بداية العام") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(tEnd, { tEnd = it }, label = { Text("نهاية العام") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(onClick = { picker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.UploadFile, null); Spacer(Modifier.width(6.dp))
                    Text(if (fName.isBlank()) "اختيار كتاب PDF محلياً (دون رفع للخادم)" else "الملف: $fName", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("وضع المعالجة الخفيف (للأجهزة محدودة الذاكرة)", fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                    Switch(checked = lightMode, onCheckedChange = { lightMode = it })
                }
                OutlinedTextField(outline, { outline = it }, label = { Text("أو الصق فهرس الكتاب يدوياً (اختياري)") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                Surface(color = Color(0xFF059669).copy(0.10f), shape = RoundedCornerShape(10.dp)) {
                    Text("تتم قراءة الكتاب صفحة بصفحة وتحليله بالـ OCR العربي محلياً داخل الجهاز بدون إنترنت وبدون API مدفوع.", fontSize = 10.5.sp, color = Color(0xFF065F46), modifier = Modifier.padding(8.dp))
                }
            }
        },
        confirmButton = {
            Button(enabled = subject.isNotBlank() && grade.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)), onClick = {
                val isPdf = uri != null && (fName.lowercase().endsWith(".pdf") || ctx.contentResolver.getType(uri!!).orEmpty().contains("pdf"))
                if (isPdf) { showProgress = true; LocalCurriculumProcessingEngine.startOrResumePdfProcessing(ctx, uri, null, subject.trim(), grade.trim(), lightMode) }
                else scope.launch {
                    val res = if (uri != null) SmartCurriculumEngine.extractCurriculumFromUri(ctx, uri!!, subject.trim(), grade.trim(), outline)
                    else SmartCurriculumEngine.extractCurriculumFromOutlineText(ctx, subject.trim(), grade.trim(), outline)
                    onDraftCreated(buildDraft(res.units, res.sourceFileName, null))
                }
            }) { Icon(Icons.Filled.FindInPage, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("بدء التحليل المحلي") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
