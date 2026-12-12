package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.model.*
import com.example.util.*
import kotlinx.coroutines.launch

@Composable
private fun SchoolPickerField(label: String, value: String, options: List<String>, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(value = value, onValueChange = {}, readOnly = true, singleLine = true,
            label = { Text(label, fontSize = 11.sp) }, trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) }, modifier = Modifier.fillMaxWidth())
        Box(Modifier.matchParentSize().clickable { if (options.isNotEmpty()) open = true })
        DropdownMenu(open, { open = false }) { options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { onPick(o); open = false }) } }
    }
}

@Composable
internal fun LocalCreateCurriculumDialog(
    schoolConfig: SchoolConfig, teachers: List<UserAccount>,
    onDismiss: () -> Unit, onDraftCreated: (SmartCurriculumPlan) -> Unit
) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val subjects = remember(schoolConfig) { schoolConfig.registeredSubjects.ifEmpty { schoolConfig.schoolStage.defaultSubjects }.distinct() }
    val grades = remember(schoolConfig) { schoolConfig.registeredClasses.ifEmpty { schoolConfig.schoolStage.defaultClasses }.distinct() }
    val sections = remember(schoolConfig) { (listOf("الكل") + schoolConfig.registeredSections.ifEmpty { listOf("أ", "ب", "ج") }).distinct() }
    val (defStart, defEnd) = remember(schoolConfig.academicYear) { IraqiAcademicCalendar.defaultTermDates(schoolConfig.academicYear) }

    var mode by remember { mutableStateOf(0) }
    var subject by remember { mutableStateOf(subjects.firstOrNull().orEmpty()) }
    var grade by remember { mutableStateOf(grades.firstOrNull().orEmpty()) }
    var section by remember { mutableStateOf(sections.firstOrNull() ?: "الكل") }
    var teacher by remember { mutableStateOf(teachers.firstOrNull()) }
    var teacherMenu by remember { mutableStateOf(false) }
    var periods by remember { mutableStateOf("3") }; var edition by remember { mutableStateOf("الطبعة المعتمدة ${schoolConfig.academicYear}") }
    var outline by remember { mutableStateOf("") }
    var pdfUri by remember { mutableStateOf<Uri?>(null) }; var pdfName by remember { mutableStateOf("") }
    var thumbs by remember { mutableStateOf<List<Pair<Int, Bitmap>>>(emptyList()) }
    var pickedPages by remember { mutableStateOf<Set<Int>>(emptySet()) }; var imgUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var libItems by remember { mutableStateOf<List<SmartCurriculumPlan>>(emptyList()) }
    var libLoading by remember { mutableStateOf(false) }; var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf("") }

    val sortedTeachers = remember(teachers, subject, grade) {
        (teachers.filter { it.specialty.contains(subject, true) || it.assignedClasses.contains(grade, true) } + teachers).distinctBy { it.id }
    }
    LaunchedEffect(subject, grade, teachers) {
        teacher = teachers.firstOrNull { it.specialty.contains(subject, true) && (it.assignedClasses.contains(grade, true) || it.assignedClasses.isBlank()) }
            ?: teachers.firstOrNull { it.specialty.contains(subject, true) } ?: teacher ?: teachers.firstOrNull()
    }
    LaunchedEffect(mode) { if (mode == 1 && libItems.isEmpty()) { libLoading = true; libItems = CurriculumGoldenEngine.fetchOfficialLibrary(); libLoading = false } }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { pdfUri = u; imgUris = emptyList(); pdfName = SmartCurriculumEngine.resolveDisplayFileName(ctx, u); pickedPages = emptySet(); err = ""
            scope.launch { busy = true; thumbs = CurriculumPdfThumbs.loadCandidateThumbs(ctx, u).second; busy = false } }
    }
    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
        if (list.isNotEmpty()) { imgUris = list.take(5); pdfUri = null; thumbs = emptyList(); pickedPages = emptySet(); err = "" }
    }
    fun draft(units: List<SmartCurriculumUnit>, src: String, ai: Boolean, sName: String = subject, gName: String = grade, tAcc: UserAccount? = teacher) = SmartCurriculumPlan(
        id = "plan_${System.currentTimeMillis()}", schoolId = schoolConfig.schoolId, academicYear = schoolConfig.academicYear,
        schoolStage = schoolConfig.schoolStage.name, gradeClass = gName.trim(), sectionName = section.trim().ifBlank { "الكل" },
        subjectName = sName.trim(), assignedTeacherId = tAcc?.id.orEmpty(), assignedTeacherName = tAcc?.fullName.orEmpty(),
        editionLabel = edition.trim().ifBlank { "الطبعة المعتمدة" }, sourceFileName = src, extractedByAi = ai,
        approvalStatus = CurriculumApprovalStatus.DRAFT_PENDING_REVIEW, weeklyPeriods = periods.toIntOrNull()?.coerceIn(1, 12) ?: 3,
        termStartDate = defStart, termEndDate = defEnd, units = units
    )

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("إضافة منهج وخطة دراسية", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("استخراج الفهرس", "المكتبة الرسمية", "لصق نصي").forEachIndexed { i, lbl ->
                        val on = mode == i
                        Button(onClick = { mode = i; err = "" }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (on) Color(0xFF059669) else Color(0xFFE2E8F0), contentColor = if (on) Color.White else Color(0xFF334155))
                        ) { Text(lbl, fontSize = 10.5.sp, maxLines = 1) }
                    }
                }
                if (mode == 1) {
                    OfficialLibraryPickerList(libLoading, libItems) { p ->
                        val t = teachers.firstOrNull { it.specialty.contains(p.subjectName, true) } ?: teacher
                        onDraftCreated(draft(p.units, "المكتبة الرسمية", false, p.subjectName, p.gradeClass, t))
                    }
                } else {
                    SchoolPickerField("المادة الدراسية (المسجّلة بالمدرسة)", subject, subjects, Modifier.fillMaxWidth()) { subject = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SchoolPickerField("الصف", grade, grades, Modifier.weight(1.1f)) { grade = it }
                        SchoolPickerField("الشعبة", section, sections, Modifier.weight(0.75f)) { section = it }
                    }
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = teacher?.fullName ?: "لا يوجد معلم مسجل", onValueChange = {}, readOnly = true, singleLine = true,
                            label = { Text("أستاذ المادة", fontSize = 11.sp) }, trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) }, modifier = Modifier.fillMaxWidth())
                        Box(Modifier.matchParentSize().clickable { if (sortedTeachers.isNotEmpty()) teacherMenu = true })
                        DropdownMenu(teacherMenu, { teacherMenu = false }) {
                            sortedTeachers.forEach { t ->
                                val tag = if (t.specialty.isNotBlank()) " (${t.specialty.take(22)})" else ""
                                DropdownMenuItem(text = { Text("${t.fullName}$tag") }, onClick = { teacher = t; teacherMenu = false })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(periods, { periods = it.filter(Char::isDigit) }, label = { Text("حصص/أسبوع") }, singleLine = true, modifier = Modifier.weight(0.8f))
                        OutlinedTextField(edition, { edition = it }, label = { Text("الطبعة") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    }
                    if (mode == 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) { Text("من كتاب PDF", fontSize = 11.sp) }
                            OutlinedButton(onClick = { imgPicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) { Text("صور الفهرس", fontSize = 11.sp) }
                        }
                        if (thumbs.isNotEmpty()) PdfTocThumbStrip(thumbs, pickedPages) { pg -> pickedPages = if (pg in pickedPages) pickedPages - pg else if (pickedPages.size < 5) pickedPages + pg else pickedPages }
                        if (imgUris.isNotEmpty()) Text("تم اختيار ${imgUris.size} صورة للفهرس — اضغط «استخراج الفهرس».", fontSize = 11.5.sp, color = Color(0xFF047857), fontWeight = FontWeight.Bold)
                    } else {
                        OutlinedTextField(outline, { outline = it }, label = { Text("الصق فهرس الكتاب (الوحدات والدروس)") }, minLines = 4, maxLines = 6, modifier = Modifier.fillMaxWidth())
                    }
                }
                if (busy) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text("جاري قراءة الفهرس...", fontSize = 11.5.sp) }
                if (err.isNotBlank()) Text(err, fontSize = 11.5.sp, color = Color(0xFFDC2626))
            }
        },
        confirmButton = {
            if (mode != 1) Button(enabled = !busy && subject.isNotBlank() && grade.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)), onClick = {
                scope.launch {
                    busy = true; err = ""
                    if (mode == 0) {
                        val b64 = when {
                            pdfUri != null && pickedPages.isNotEmpty() -> CurriculumPdfThumbs.renderPagesBase64(ctx, pdfUri!!, pickedPages.sorted())
                            imgUris.isNotEmpty() -> CurriculumPdfThumbs.encodeImageUrisBase64(ctx, imgUris)
                            else -> emptyList()
                        }
                        if (b64.isEmpty()) { err = "اختر صفحة فهرس واحدة على الأقل من الـ PDF أو من صور الجهاز"; busy = false; return@launch }
                        CurriculumGoldenEngine.extractTocWithVision(ctx, b64, subject, grade)
                            .onSuccess { onDraftCreated(draft(it, pdfName.ifBlank { "صور الفهرس" }, true)) }
                            .onFailure { err = it.message ?: "تعذرت قراءة الفهرس" }
                    } else {
                        val res = SmartCurriculumEngine.extractCurriculumFromOutlineText(ctx, subject.trim(), grade.trim(), outline)
                        onDraftCreated(draft(res.units, "إدخال نصي", res.usedAi))
                    }
                    busy = false
                }
            }) { Text(if (mode == 0) "استخراج الفهرس" else "تحليل ومراجعة") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("إغلاق") } }
    )
}
