package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SchoolStage
import com.example.viewmodel.SchoolViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object TeacherExamDraftPrefs {
    private const val PREFS_NAME = "madrasati_teacher_exam_builder_v1"

    fun load(context: Context, key: String): List<ExamQuestionItemDraft> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, null) ?: return defaultQuestions()
        return runCatching {
            val arr = JSONArray(raw)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val bArr = o.optJSONArray("branches")
                    val branches = buildList {
                        if (bArr != null) for (j in 0 until bArr.length()) add(bArr.optString(j, ""))
                    }
                    add(ExamQuestionItemDraft(i + 1, o.optString("mainPrompt", ""), marks = o.optInt("marks", 20), branches = branches))
                }
            }
            if (list.isEmpty()) defaultQuestions() else list
        }.getOrElse { defaultQuestions() }
    }

    fun save(context: Context, key: String, items: List<ExamQuestionItemDraft>) {
        val arr = JSONArray()
        items.forEachIndexed { idx, q ->
            val bArr = JSONArray().apply { q.branches.forEach { put(it) } }
            arr.put(JSONObject().apply {
                put("questionNumber", idx + 1)
                put("mainPrompt", q.mainPrompt)
                put("marks", q.marks)
                put("branches", bArr)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(key, arr.toString()).apply()
    }

    fun defaultQuestions() = listOf(
        ExamQuestionItemDraft(1, "", marks = 20, branches = listOf("", "")),
        ExamQuestionItemDraft(2, "", marks = 20, branches = emptyList())
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherExamQuestionsGeneratorScreen(viewModel: SchoolViewModel) {
    val context = LocalContext.current
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val schoolId = schoolConfig.schoolId.ifBlank { "default_school" }
    val teacherId = currentUser?.id?.ifBlank { "teacher" } ?: "teacher"
    val draftStorageKey = "draft_${schoolId}_${teacherId}"
    val educatorTitle = if (schoolConfig.schoolStage == SchoolStage.PRIMARY) "معلم المادة" else "مدرس المادة"
    val todayFormatted = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date()) }

    var examSubject by remember(schoolId) { mutableStateOf(schoolConfig.schoolStage.defaultSubjects.firstOrNull().orEmpty()) }
    var examGradeClass by remember(schoolId) { mutableStateOf(schoolConfig.schoolStage.defaultClasses.firstOrNull().orEmpty()) }
    var examRound by remember { mutableStateOf("امتحان الشهر الأول") }
    var examDuration by remember { mutableStateOf("ساعة واحدة") }
    var examDate by remember { mutableStateOf(todayFormatted) }
    var subjectTeacherName by remember(currentUser?.fullName) { mutableStateOf(currentUser?.fullName?.trim().orEmpty()) }
    var examInstructionNote by remember { mutableStateOf("ملاحظة: أجب عن جميع الأسئلة بوضوح، ولكل سؤال درجته المبيّنة.") }
    var questions by remember(draftStorageKey) { mutableStateOf(TeacherExamDraftPrefs.load(context, draftStorageKey)) }

    val updateQuestions: (List<ExamQuestionItemDraft>) -> Unit = { updated ->
        val renumbered = updated.mapIndexed { idx, q -> q.copy(questionNumber = idx + 1) }
        questions = renumbered
        TeacherExamDraftPrefs.save(context, draftStorageKey, renumbered)
    }

    val totalMarks = remember(questions) { questions.sumOf { it.marks.coerceAtLeast(0) } }
    val arabicBranchLetters = remember { listOf("أ", "ب", "ج", "د", "هـ", "و") }
    val deepEmerald = Color(0xFF064E3B)
    val tealAccent = Color(0xFF0F766E)
    val cs = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(cs.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent), elevation = CardDefaults.cardElevation(4.dp), modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(deepEmerald, tealAccent))).padding(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.16f)) {
                                    Icon(Icons.Filled.Description, null, tint = Color(0xFFFDE68A), modifier = Modifier.padding(10.dp).size(24.dp))
                                }
                                Column {
                                    Text("توليد الأسئلة الامتحانية (PDF)", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${schoolConfig.schoolName} • العام الدراسي ${schoolConfig.academicYear}", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Surface(shape = RoundedCornerShape(50), color = Color(0xFFFDE68A)) {
                                Text("$totalMarks درجة", color = deepEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = {
                                examRound = "امتحان يومي"; examDuration = "25 دقيقة"
                                examInstructionNote = "ملاحظة: أجب عن السؤالين بوضوح، ولكل سؤال (10) درجات."
                                updateQuestions(listOf(ExamQuestionItemDraft(1, "", marks = 10), ExamQuestionItemDraft(2, "", marks = 10)))
                            }, label = { Text("قالب يومي (20)", color = Color.White, fontSize = 11.5.sp) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)))
                            AssistChip(onClick = {
                                examRound = "امتحان الشهر الأول"; examDuration = "ساعة واحدة"
                                examInstructionNote = "ملاحظة: أجب عن جميع الأسئلة، ولكل سؤال (20) درجة."
                                updateQuestions((1..5).map { idx -> ExamQuestionItemDraft(idx, "", marks = 20, branches = if (idx <= 2) listOf("", "") else emptyList()) })
                            }, label = { Text("قالب شهري (100)", color = Color.White, fontSize = 11.5.sp) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)))
                            AssistChip(onClick = {
                                examRound = "امتحان نصف السنة / الدور الأول"; examDuration = "ساعتان"
                                examInstructionNote = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (20) درجة."
                                updateQuestions((1..6).map { idx -> ExamQuestionItemDraft(idx, "", marks = 20, branches = listOf("", "")) })
                            }, label = { Text("قالب نهائي (6 أسئلة)", color = Color.White, fontSize = 11.5.sp) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)))
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surface), border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بيانات ورقة الأسئلة الرسمية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = cs.primary)
                    if (schoolConfig.schoolStage.defaultSubjects.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            schoolConfig.schoolStage.defaultSubjects.take(10).forEach { subj ->
                                FilterChip(selected = examSubject == subj, onClick = { examSubject = subj }, label = { Text(subj, fontSize = 11.5.sp) })
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(examSubject, { examSubject = it }, label = { Text("المادة الدراسية") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(examGradeClass, { examGradeClass = it }, label = { Text("الصف الدراسي") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    if (schoolConfig.schoolStage.defaultClasses.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            schoolConfig.schoolStage.defaultClasses.forEach { cls ->
                                FilterChip(selected = examGradeClass == cls, onClick = { examGradeClass = cls }, label = { Text(cls, fontSize = 11.5.sp) })
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(examRound, { examRound = it }, label = { Text("نوع الامتحان / الدور") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(examDuration, { examDuration = it }, label = { Text("الوقت المحدد") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(examDate, { examDate = it }, label = { Text("تاريخ الامتحان") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(subjectTeacherName, { subjectTeacherName = it }, label = { Text(educatorTitle) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(examInstructionNote, { examInstructionNote = it }, label = { Text("ملاحظة وتعليمات الإجابة أعلى الورقة") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        itemsIndexed(questions, key = { idx, _ -> "tq_$idx" }) { index, q ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = cs.surface), border = BorderStroke(1.dp, tealAccent.copy(alpha = 0.25f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = RoundedCornerShape(10.dp), color = deepEmerald) {
                                Text("س${index + 1}", color = Color.White, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            Text("السؤال رقم ${index + 1}", fontWeight = FontWeight.Bold, color = cs.onSurface)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = if (q.marks == 0) "" else q.marks.toString(),
                                onValueChange = { raw ->
                                    val copy = questions.toMutableList()
                                    copy[index] = q.copy(marks = (raw.filter { it.isDigit() }.toIntOrNull() ?: 0).coerceIn(0, 100))
                                    updateQuestions(copy)
                                },
                                label = { Text("الدرجة", fontSize = 10.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(86.dp)
                            )
                            if (questions.size > 1) {
                                IconButton(onClick = { val c = questions.toMutableList(); c.removeAt(index); updateQuestions(c) }) {
                                    Icon(Icons.Filled.Delete, "حذف السؤال", tint = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = q.mainPrompt,
                        onValueChange = { txt -> val c = questions.toMutableList(); c[index] = q.copy(mainPrompt = txt); updateQuestions(c) },
                        label = { Text("نص السؤال الرئيسي (مثال: أجب عن فرعين فقط / عرّف ما يأتي)") },
                        minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth()
                    )
                    q.branches.forEachIndexed { bIdx, bText ->
                        val letter = arabicBranchLetters.getOrElse(bIdx) { "${bIdx + 1}" }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = bText,
                                onValueChange = { nb -> val bc = q.branches.toMutableList(); bc[bIdx] = nb; val c = questions.toMutableList(); c[index] = q.copy(branches = bc); updateQuestions(c) },
                                label = { Text("فرع ($letter)") },
                                minLines = 1, maxLines = 4, modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { val bc = q.branches.toMutableList(); bc.removeAt(bIdx); val c = questions.toMutableList(); c[index] = q.copy(branches = bc); updateQuestions(c) }) {
                                Icon(Icons.Filled.Delete, "حذف الفرع", tint = Color(0xFFEF4444))
                            }
                        }
                    }
                    if (q.branches.size < arabicBranchLetters.size) {
                        OutlinedButton(
                            onClick = { val bc = q.branches.toMutableList(); bc.add(""); val c = questions.toMutableList(); c[index] = q.copy(branches = bc); updateQuestions(c) },
                            shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, tealAccent.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة فرع (${arabicBranchLetters[q.branches.size]})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { updateQuestions(questions + ExamQuestionItemDraft(questions.size + 1, "", marks = 20)) },
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("إضافة سؤال", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { updateQuestions(TeacherExamDraftPrefs.defaultQuestions()) },
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.RestartAlt, null); Spacer(Modifier.width(4.dp)); Text("مسح", fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = {
                        val validQuestions = questions.filter { it.mainPrompt.isNotBlank() || it.effectiveBranches().isNotEmpty() }
                        if (examSubject.isBlank()) { viewModel.showToastAlert("يرجى إدخال اسم المادة الدراسية أولاً", isSuccess = false); return@Button }
                        if (validQuestions.isEmpty()) { viewModel.showToastAlert("يرجى كتابة نص سؤال واحد على الأقل قبل التصدير", isSuccess = false); return@Button }
                        exportOfficialExamQuestionsPaperPdf(
                            context = context, schoolId = schoolId,
                            schoolName = schoolConfig.schoolName.ifBlank { "مدرستي الذكية" },
                            principalName = viewModel.resolvePrincipalDisplayName(),
                            subjectTeacherName = subjectTeacherName.ifBlank { currentUser?.fullName ?: "" },
                            academicYear = schoolConfig.academicYear, examSubject = examSubject.trim(),
                            examGradeClass = examGradeClass.trim().ifBlank { "جميع الصفوف" },
                            examRound = examRound.trim().ifBlank { "امتحان مدرسي" },
                            examDuration = examDuration.trim().ifBlank { "ساعة واحدة" },
                            examDate = examDate.trim().ifBlank { todayFormatted },
                            examInstructionNote = examInstructionNote.trim(),
                            questions = validQuestions,
                            isPrimaryStage = schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY,
                            onResult = { ok, msg -> viewModel.showToastAlert(msg, isSuccess = ok) }
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = deepEmerald, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, null, tint = Color(0xFFFDE68A))
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير وطباعة ورقة الأسئلة الرسمية (PDF)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}
