package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.example.data.FirebaseCloudSync
import com.example.model.SchoolStage
import com.example.model.UserRole
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.launch
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

private data class SavedExamPaper(
    val id: String, val schoolId: String,
    val ownerId: String, val ownerName: String,
    val teacherName: String, val subject: String,
    val gradeClass: String, val round: String,
    val duration: String, val date: String,
    val note: String, val year: String,
    val questions: List<ExamQuestionItemDraft>,
    val createdAt: Long, val updatedAt: Long,
    val deleted: Boolean = false
) {
    val totalMarks: Int get() = questions.sumOf { it.marks.coerceAtLeast(0) }
}

private data class EditableQ(
    val uid: String = UUID.randomUUID().toString(),
    val draft: ExamQuestionItemDraft
)

private object ExamArchiveStore {
    private const val PREFS = "madrasati_exam_papers_archive_v1"
    private const val COL = "exam_question_papers"
    private fun key(sid: String) = "papers_${sid.ifBlank { "default_school" }}"
    private fun qToJson(i: Int, q: ExamQuestionItemDraft) = JSONObject().apply {
        put("questionNumber", i + 1); put("mainPrompt", q.mainPrompt); put("marks", q.marks)
        val ba = JSONArray(); q.effectiveBranches().forEach { ba.put(it) }
        put("branches", ba)
    }
    private fun qFromJson(i: Int, o: JSONObject) = ExamQuestionItemDraft(
        questionNumber = i + 1, mainPrompt = o.optString("mainPrompt", ""),
        marks = o.optInt("marks", 20),
        branches = o.optJSONArray("branches")?.let { a -> (0 until a.length()).map { a.optString(it, "") } } ?: emptyList()
    )
    private fun pToJson(p: SavedExamPaper) = JSONObject().apply {
        put("id", p.id); put("schoolId", p.schoolId); put("ownerId", p.ownerId); put("ownerName", p.ownerName)
        put("teacherName", p.teacherName); put("subject", p.subject); put("gradeClass", p.gradeClass)
        put("round", p.round); put("duration", p.duration); put("date", p.date); put("note", p.note); put("year", p.year)
        put("createdAt", p.createdAt); put("updatedAt", p.updatedAt); put("deleted", p.deleted)
        val qa = JSONArray(); p.questions.forEachIndexed { i, q -> qa.put(qToJson(i, q)) }
        put("questions", qa)
    }
    private fun pFromJson(o: JSONObject): SavedExamPaper? {
        val id = o.optString("id", "").trim(); if (id.isBlank()) return null
        val qs = o.optJSONArray("questions")?.let { a ->
            (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { qFromJson(i, it) } }
        } ?: emptyList()
        return SavedExamPaper(
            id, o.optString("schoolId"), o.optString("ownerId"), o.optString("ownerName"),
            o.optString("teacherName"), o.optString("subject"), o.optString("gradeClass"),
            o.optString("round"), o.optString("duration"), o.optString("date"),
            o.optString("note"), o.optString("year"), qs,
            o.optLong("createdAt"), o.optLong("updatedAt"), o.optBoolean("deleted")
        )
    }
    fun encode(items: List<SavedExamPaper>) = JSONArray().apply { items.forEach { put(pToJson(it)) } }.toString()
    fun decode(raw: String?) = if (raw.isNullOrBlank()) emptyList() else runCatching {
        val a = JSONArray(raw)
        (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(::pFromJson) }
    }.getOrDefault(emptyList())
    fun merge(a: List<SavedExamPaper>, b: List<SavedExamPaper>): List<SavedExamPaper> {
        val m = linkedMapOf<String, SavedExamPaper>()
        (a + b).forEach { p -> val cur = m[p.id]; if (cur == null || p.updatedAt >= cur.updatedAt) m[p.id] = p }
        return m.values.sortedByDescending { it.updatedAt }
    }
    fun loadLocal(ctx: Context, sid: String) = decode(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key(sid), null))
    fun saveLocal(ctx: Context, sid: String, items: List<SavedExamPaper>) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key(sid), encode(items)).apply()
    suspend fun sync(ctx: Context, sid: String): Pair<Boolean, List<SavedExamPaper>> {
        val loc = loadLocal(ctx, sid)
        val rem = FirebaseCloudSync.fetchSubCollectionPayload(sid, COL, forceFromServer = true)
        if (rem.isNullOrBlank()) return false to loc
        val merged = merge(loc, decode(rem)); saveLocal(ctx, sid, merged); return true to merged
    }
    suspend fun upsert(ctx: Context, sid: String, p: SavedExamPaper): Pair<Boolean, List<SavedExamPaper>> {
        val loc = merge(loadLocal(ctx, sid), listOf(p)); saveLocal(ctx, sid, loc)
        val rem = FirebaseCloudSync.fetchSubCollectionPayload(sid, COL, forceFromServer = true)
        val merged = if (rem.isNullOrBlank()) loc else merge(decode(rem), loc)
        saveLocal(ctx, sid, merged)
        return FirebaseCloudSync.pushSubCollectionAwait(sid, COL, encode(merged)) to merged
    }
    fun defaults() = listOf(
        EditableQ(draft = ExamQuestionItemDraft(1, "", marks = 20, branches = listOf("", ""))),
        EditableQ(draft = ExamQuestionItemDraft(2, "", marks = 20))
    )
    fun fmtTs(ts: Long) = if (ts <= 0L) "" else SimpleDateFormat("yyyy/MM/dd • hh:mm a", Locale.US).format(Date(ts))
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherExamQuestionsGeneratorScreen(viewModel: SchoolViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg by viewModel.schoolConfig.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val schoolId = cfg.schoolId.ifBlank { "default_school" }
    val uid = user?.id?.ifBlank { "teacher" } ?: "teacher"
    val accName = user?.fullName?.trim().orEmpty().ifBlank { "كادر تدريسي" }
    val isAdmin = user?.role == UserRole.ADMIN
    val isPrimary = cfg.schoolStage == SchoolStage.PRIMARY
    val roleLbl = if (isPrimary) "معلم المادة" else "مدرس المادة"
    val today = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date()) }
    val emerald = Color(0xFF064E3B)
    val teal = Color(0xFF0F766E)
    val cs = MaterialTheme.colorScheme
    var allPapers by remember(schoolId) { mutableStateOf(ExamArchiveStore.loadLocal(ctx, schoolId)) }
    var syncing by remember(schoolId) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var isEditing by remember(schoolId) { mutableStateOf(false) }
    var gradeFilter by remember(schoolId) { mutableStateOf("الكل") }
    var teacherFilter by remember(schoolId) { mutableStateOf("ALL") }
    var query by remember { mutableStateOf("") }
    var sortDesc by remember { mutableStateOf(true) }
    var preview by remember { mutableStateOf<SavedExamPaper?>(null) }
    var delTarget by remember { mutableStateOf<SavedExamPaper?>(null) }
    var mathTarget by remember { mutableStateOf<Triple<Int, Int?, String>?>(null) }
    var editId by remember { mutableStateOf<String?>(null) }
    var editCreated by remember { mutableStateOf<Long?>(null) }
    var editOwnerId by remember { mutableStateOf(uid) }
    var editOwnerName by remember { mutableStateOf(accName) }
    var subj by remember(schoolId) { mutableStateOf(cfg.schoolStage.defaultSubjects.firstOrNull().orEmpty()) }
    var cls by remember(schoolId) { mutableStateOf(cfg.schoolStage.defaultClasses.firstOrNull().orEmpty()) }
    var round by remember { mutableStateOf("امتحان الشهر الأول") }
    var dur by remember { mutableStateOf("ساعة واحدة") }
    var date by remember { mutableStateOf(today) }
    var tName by remember(accName) { mutableStateOf(accName) }
    var note by remember { mutableStateOf("ملاحظة: أجب عن جميع الأسئلة بوضوح، ولكل سؤال درجته المبيّنة.") }
    var rows by remember { mutableStateOf(ExamArchiveStore.defaults()) }
    val refresh: (Boolean) -> Unit = { toast ->
        if (!syncing) { syncing = true; scope.launch {
            val (ok, m) = ExamArchiveStore.sync(ctx, schoolId)
            allPapers = m; syncing = false
            if (toast) viewModel.showToastAlert(if (ok) "تم تحديث الأرشيف" else "تم عرض النسخة المحلية", isSuccess = ok)
        } }
    }
    LaunchedEffect(schoolId) { refresh(false) }
    val visible = remember(allPapers, schoolId, uid, isAdmin) {
        allPapers.filter { !it.deleted && (it.schoolId.isBlank() || it.schoolId == schoolId) && (isAdmin || it.ownerId == uid) }
    }
    val grades = remember(visible, cfg.schoolStage) {
        (listOf("الكل") + cfg.schoolStage.defaultClasses + visible.map { it.gradeClass.trim() }).filter { it.isNotBlank() }.distinct()
    }
    val teachers = remember(visible) {
        visible.map { it.ownerId to it.ownerName.ifBlank { it.teacherName.ifBlank { "كادر تدريسي" } } }.distinctBy { it.first }.sortedBy { it.second }
    }
    val filtered = remember(visible, gradeFilter, teacherFilter, query, sortDesc, isAdmin) {
        val q = query.trim().lowercase(Locale.ROOT)
        visible.filter { p ->
            val okG = gradeFilter == "الكل" || p.gradeClass.trim() == gradeFilter
            val okT = !isAdmin || teacherFilter == "ALL" || p.ownerId == teacherFilter
            val okQ = q.isEmpty() || listOf(p.subject, p.round, p.gradeClass, p.date, p.ownerName, p.teacherName)
                .any { it.lowercase(Locale.ROOT).contains(q) }
            okG && okT && okQ
        }.let { if (sortDesc) it.sortedByDescending { p -> p.updatedAt } else it.sortedBy { p -> p.updatedAt } }
    }
    val openNew: () -> Unit = {
        editId = null; editCreated = null; editOwnerId = uid; editOwnerName = accName
        subj = cfg.schoolStage.defaultSubjects.firstOrNull().orEmpty()
        cls = cfg.schoolStage.defaultClasses.firstOrNull().orEmpty()
        round = "امتحان الشهر الأول"; dur = "ساعة واحدة"; date = today; tName = accName
        note = "ملاحظة: أجب عن جميع الأسئلة بوضوح، ولكل سؤال درجته المبيّنة."
        rows = ExamArchiveStore.defaults(); isEditing = true
    }
    val openEdit: (SavedExamPaper) -> Unit = { p ->
        editId = p.id; editCreated = p.createdAt
        editOwnerId = p.ownerId.ifBlank { uid }; editOwnerName = p.ownerName.ifBlank { accName }
        subj = p.subject; cls = p.gradeClass; round = p.round; dur = p.duration
        date = p.date; tName = p.teacherName.ifBlank { p.ownerName }; note = p.note
        rows = if (p.questions.isEmpty()) ExamArchiveStore.defaults() else p.questions.mapIndexed { i, q ->
            EditableQ(draft = q.copy(questionNumber = i + 1, branches = q.effectiveBranches()))
        }
        preview = null; isEditing = true
    }
    val exportPdf: (SavedExamPaper) -> Unit = { p ->
        exportOfficialExamQuestionsPaperPdf(
            context = ctx, schoolId = schoolId, schoolName = cfg.schoolName.ifBlank { "مدرستي الذكية" },
            principalName = viewModel.resolvePrincipalDisplayName(),
            subjectTeacherName = p.teacherName.ifBlank { p.ownerName },
            academicYear = p.year.ifBlank { cfg.academicYear }, examSubject = p.subject,
            examGradeClass = p.gradeClass.ifBlank { "جميع الصفوف" },
            examRound = p.round.ifBlank { "امتحان مدرسي" }, examDuration = p.duration.ifBlank { "ساعة واحدة" },
            examDate = p.date.ifBlank { today }, examInstructionNote = p.note,
            questions = p.questions, isPrimaryStage = isPrimary,
            onResult = { ok, msg -> viewModel.showToastAlert(msg, isSuccess = ok) }
        )
    }
    val savePaper: (Boolean) -> Unit = { withPdf ->
        val qs = rows.mapIndexed { i, r -> r.draft.copy(questionNumber = i + 1) }
            .filter { it.mainPrompt.isNotBlank() || it.effectiveBranches().any { b -> b.isNotBlank() } }
        when {
            saving -> Unit
            subj.isBlank() -> viewModel.showToastAlert("يرجى إدخال اسم المادة أولاً", isSuccess = false)
            qs.isEmpty() -> viewModel.showToastAlert("يرجى كتابة سؤال واحد على الأقل", isSuccess = false)
            else -> {
                saving = true; val now = System.currentTimeMillis()
                val pid = editId ?: "ep_${now}_${UUID.randomUUID().toString().take(6)}"
                val p = SavedExamPaper(pid, schoolId, editOwnerId.ifBlank { uid }, editOwnerName.ifBlank { accName },
                    tName.trim().ifBlank { editOwnerName }, subj.trim(), cls.trim().ifBlank { "جميع الصفوف" },
                    round.trim().ifBlank { "امتحان مدرسي" }, dur.trim().ifBlank { "ساعة واحدة" },
                    date.trim().ifBlank { today }, note.trim(), cfg.academicYear, qs, editCreated ?: now, now)
                scope.launch {
                    val (ok, m) = ExamArchiveStore.upsert(ctx, schoolId, p)
                    allPapers = m; saving = false; editId = p.id; editCreated = p.createdAt
                    if (withPdf) exportPdf(p) else {
                        viewModel.showToastAlert(if (ok) "تم حفظ الورقة ومزامنتها" else "تم الحفظ محلياً", isSuccess = true)
                        isEditing = false
                    }
                }
            }
        }
    }
    if (!isEditing) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(cs.background),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent), elevation = CardDefaults.cardElevation(4.dp)) {
                    Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(emerald, teal))).padding(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(Modifier.weight(1f).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.16f)) {
                                        Icon(Icons.Filled.FolderOpen, null, tint = Color(0xFFFDE68A), modifier = Modifier.padding(10.dp).size(24.dp))
                                    }
                                    Column {
                                        Text("أرشيف الأسئلة الامتحانية", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (isAdmin) "جميع أوراق الأساتذة حسب الصف والأستاذ" else "أوراقك المحفوظة مع تاريخها", color = Color.White.copy(alpha = 0.88f), fontSize = 11.5.sp, maxLines = 2)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(shape = RoundedCornerShape(50), color = Color(0xFFFDE68A)) {
                                        Text("${filtered.size} ورقة", color = emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                                    }
                                    IconButton(onClick = { refresh(true) }, enabled = !syncing, modifier = Modifier.size(34.dp)) {
                                        if (syncing) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        else Icon(Icons.Filled.Refresh, "تحديث", tint = Color.White)
                                    }
                                }
                            }
                            Button(onClick = openNew, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = emerald), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Icon(Icons.Filled.Add, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp))
                                Text("إنشاء ورقة أسئلة جديدة", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surface), border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(query, { query = it }, placeholder = { Text("بحث بالمادة أو الصف أو التاريخ...", fontSize = 12.5.sp) }, leadingIcon = { Icon(Icons.Filled.Search, null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "مسح", modifier = Modifier.size(18.dp)) } }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("تصفية حسب الصف:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Surface(Modifier.clip(RoundedCornerShape(10.dp)).clickable { sortDesc = !sortDesc }, shape = RoundedCornerShape(10.dp), color = emerald.copy(alpha = 0.10f)) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.FilterList, null, tint = emerald, modifier = Modifier.size(15.dp))
                                    Text(if (sortDesc) "الأحدث أولاً" else "الأقدم أولاً", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = emerald, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            grades.forEach { g -> FilterChip(selected = gradeFilter == g, onClick = { gradeFilter = g }, label = { Text(g, fontSize = 11.5.sp, maxLines = 1, softWrap = false) }) }
                        }
                        if (isAdmin && teachers.isNotEmpty()) {
                            Text("تصفية حسب الأستاذ:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = teacherFilter == "ALL", onClick = { teacherFilter = "ALL" }, label = { Text("جميع الأساتذة", fontSize = 11.5.sp, maxLines = 1, softWrap = false) })
                                teachers.forEach { (tid, tn) -> FilterChip(selected = teacherFilter == tid, onClick = { teacherFilter = tid }, label = { Text(tn, fontSize = 11.5.sp, maxLines = 1, softWrap = false) }) }
                            }
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surface), border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Description, null, tint = teal.copy(alpha = 0.65f), modifier = Modifier.size(44.dp))
                            Text(if (visible.isEmpty()) "لا توجد أوراق أسئلة محفوظة بعد" else "لا توجد نتائج مطابقة للتصفية", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, textAlign = TextAlign.Center)
                            Text("أنشئ ورقة جديدة واحفظها هنا لمراجعتها وتعديلها وطباعتها في أي وقت.", fontSize = 12.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                            Button(onClick = openNew, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = Color.White)) {
                                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                Text("إنشاء ورقة أسئلة الآن", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { p ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = cs.surface), border = BorderStroke(1.dp, teal.copy(alpha = 0.25f))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("${p.subject} — ${p.round}", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${p.gradeClass} • ${p.questions.size} أسئلة • ${p.duration}", fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Surface(shape = RoundedCornerShape(10.dp), color = emerald.copy(alpha = 0.12f)) {
                                    Text("${p.totalMarks} درجة", color = emerald, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.CalendarToday, null, tint = teal, modifier = Modifier.size(14.dp))
                                    Text("تاريخ: ${p.date}", fontSize = 11.5.sp, color = cs.onSurfaceVariant, maxLines = 1, softWrap = false)
                                }
                                if (p.updatedAt > 0L) Text("حُفظت: ${ExamArchiveStore.fmtTs(p.updatedAt)}", fontSize = 10.5.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
                            }
                            if (isAdmin) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Person, null, tint = emerald, modifier = Modifier.size(15.dp))
                                    Text("$roleLbl: ${p.ownerName.ifBlank { p.teacherName }}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = emerald)
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(cs.outlineVariant.copy(alpha = 0.45f)))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = { preview = p }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp), modifier = Modifier.weight(1f).height(38.dp)) {
                                    Icon(Icons.Filled.Visibility, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(3.dp)); Text("معاينة", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(onClick = { openEdit(p) }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp), modifier = Modifier.weight(1f).height(38.dp)) {
                                    Icon(Icons.Filled.Edit, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(3.dp)); Text("تعديل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                Button(onClick = { exportPdf(p) }, shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = Color.White), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp), modifier = Modifier.weight(1f).height(38.dp)) {
                                    Icon(Icons.Filled.PictureAsPdf, null, tint = Color(0xFFFDE68A), modifier = Modifier.size(15.dp)); Spacer(Modifier.width(3.dp)); Text("PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                IconButton(onClick = { delTarget = p }, modifier = Modifier.size(38.dp)) {
                                    Icon(Icons.Filled.Delete, "حذف", tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val totalMarks = remember(rows) { rows.sumOf { it.draft.marks.coerceAtLeast(0) } }
        val letters = remember { listOf("أ", "ب", "ج", "د", "هـ", "و") }
        LazyColumn(Modifier.fillMaxSize().background(cs.background), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { isEditing = false }, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                        Text("الأرشيف", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    Text(if (editId == null) "إنشاء ورقة أسئلة جديدة" else "تعديل ورقة محفوظة", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent), elevation = CardDefaults.cardElevation(4.dp)) {
                    Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(emerald, teal))).padding(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("ورقة الأسئلة الرسمية (PDF أبيض)", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${cfg.schoolName} • ${cfg.academicYear}", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Surface(shape = RoundedCornerShape(50), color = Color(0xFFFDE68A)) {
                                    Text("$totalMarks درجة", color = emerald, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(onClick = { round = "امتحان يومي"; dur = "25 دقيقة"; note = "ملاحظة: أجب عن السؤالين بوضوح، ولكل سؤال (10) درجات."; rows = listOf(EditableQ(draft = ExamQuestionItemDraft(1, "", marks = 10)), EditableQ(draft = ExamQuestionItemDraft(2, "", marks = 10))) }, label = { Text("قالب يومي (20)", color = Color.White, fontSize = 11.5.sp) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)))
                                AssistChip(onClick = { round = "امتحان الشهر الأول"; dur = "ساعة واحدة"; note = "ملاحظة: أجب عن جميع الأسئلة، ولكل سؤال (20) درجة."; rows = (1..5).map { i -> EditableQ(draft = ExamQuestionItemDraft(i, "", marks = 20, branches = if (i <= 2) listOf("", "") else emptyList())) } }, label = { Text("قالب شهري (100)", color = Color.White, fontSize = 11.5.sp) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)))
                                AssistChip(onClick = { round = "امتحان نصف السنة / الدور الأول"; dur = "ساعتان"; note = "ملاحظة: أجب عن خمسة أسئلة فقط، ولكل سؤال (20) درجة."; rows = (1..6).map { i -> EditableQ(draft = ExamQuestionItemDraft(i, "", marks = 20, branches = listOf("", ""))) } }, label = { Text("قالب نهائي (6 أسئلة)", color = Color.White, fontSize = 11.5.sp) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)))
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surface), border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("بيانات ورقة الأسئلة الرسمية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = cs.primary)
                        if (cfg.schoolStage.defaultSubjects.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                cfg.schoolStage.defaultSubjects.take(10).forEach { s -> FilterChip(selected = subj == s, onClick = { subj = s }, label = { Text(s, fontSize = 11.5.sp, maxLines = 1, softWrap = false) }) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(subj, { subj = it }, label = { Text("المادة الدراسية") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(cls, { cls = it }, label = { Text("الصف الدراسي") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        if (cfg.schoolStage.defaultClasses.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                cfg.schoolStage.defaultClasses.forEach { c -> FilterChip(selected = cls == c, onClick = { cls = c }, label = { Text(c, fontSize = 11.5.sp, maxLines = 1, softWrap = false) }) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(round, { round = it }, label = { Text("نوع الامتحان / الدور") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(dur, { dur = it }, label = { Text("الوقت المحدد") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(date, { date = it }, label = { Text("تاريخ الامتحان") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(tName, { tName = it }, label = { Text(roleLbl) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(note, { note = it }, label = { Text("ملاحظة وتعليمات الإجابة أعلى الورقة") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            itemsIndexed(rows, key = { _, r -> r.uid }) { i, row ->
                val q = row.draft
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = cs.surface), border = BorderStroke(1.dp, teal.copy(alpha = 0.25f))) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = RoundedCornerShape(10.dp), color = emerald) {
                                    Text("س${i + 1}", color = Color.White, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                                Text("السؤال ${i + 1}", fontWeight = FontWeight.Bold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = if (q.marks == 0) "" else q.marks.toString(),
                                    onValueChange = { raw -> rows = rows.toMutableList().also { it[i] = row.copy(draft = q.copy(marks = (raw.filter(Char::isDigit).toIntOrNull() ?: 0).coerceIn(0, 100))) } },
                                    label = { Text("الدرجة", fontSize = 10.sp) }, singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(84.dp)
                                )
                                if (rows.size > 1) IconButton(onClick = { rows = rows.toMutableList().also { it.removeAt(i) } }) { Icon(Icons.Filled.Delete, "حذف", tint = Color(0xFFDC2626)) }
                            }
                        }
                        OutlinedTextField(q.mainPrompt, { txt -> rows = rows.toMutableList().also { it[i] = row.copy(draft = q.copy(mainPrompt = txt)) } }, label = { Text("نص السؤال الرئيسي") }, minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth())
                        val qHasMath = com.example.util.KaTeXRenderer.hasMath(q.mainPrompt)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { mathTarget = Triple(i, null, q.mainPrompt) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (qHasMath) emerald.copy(alpha = 0.14f) else teal.copy(alpha = 0.09f),
                                border = BorderStroke(1.dp, if (qHasMath) emerald.copy(alpha = 0.55f) else teal.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = if (qHasMath) "∑ تعديل / معاينة المعادلة" else "∑ إدراج معادلة أو رموز",
                                    color = emerald,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            if (qHasMath) {
                                Text("KaTeX جاهز للطباعة", fontSize = 10.5.sp, color = teal, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        q.branches.forEachIndexed { bIdx, bTxt ->
                            val ltr = letters.getOrElse(bIdx) { "${bIdx + 1}" }
                            val bHasMath = com.example.util.KaTeXRenderer.hasMath(bTxt)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(bTxt, { nb -> val bc = q.branches.toMutableList().also { it[bIdx] = nb }; rows = rows.toMutableList().also { it[i] = row.copy(draft = q.copy(branches = bc)) } }, label = { Text("فرع ($ltr)") }, maxLines = 4, modifier = Modifier.weight(1f))
                                Surface(
                                    onClick = { mathTarget = Triple(i, bIdx, bTxt) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (bHasMath) emerald.copy(alpha = 0.14f) else teal.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (bHasMath) emerald.copy(alpha = 0.55f) else teal.copy(alpha = 0.3f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("∑", color = emerald, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    }
                                }
                                IconButton(onClick = { val bc = q.branches.toMutableList().also { it.removeAt(bIdx) }; rows = rows.toMutableList().also { it[i] = row.copy(draft = q.copy(branches = bc)) } }, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.Delete, "حذف الفرع", tint = Color(0xFFEF4444)) }
                            }
                        }
                        if (q.branches.size < letters.size) {
                            OutlinedButton(onClick = { rows = rows.toMutableList().also { it[i] = row.copy(draft = q.copy(branches = q.branches + "")) } }, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, teal.copy(alpha = 0.5f))) {
                                Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                                Text("إضافة فرع (${letters[q.branches.size]})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { rows = rows + EditableQ(draft = ExamQuestionItemDraft(rows.size + 1, "", marks = 20)) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(46.dp)) {
                            Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text("إضافة سؤال", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { rows = ExamArchiveStore.defaults() }, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(46.dp)) {
                            Icon(Icons.Filled.RestartAlt, null); Spacer(Modifier.width(4.dp)); Text("مسح", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedButton(onClick = { savePaper(false) }, enabled = !saving, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.4.dp, emerald), colors = ButtonDefaults.outlinedButtonColors(contentColor = emerald), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        if (saving) CircularProgressIndicator(strokeWidth = 2.dp, color = emerald, modifier = Modifier.size(18.dp)) else Icon(Icons.Filled.Save, null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp)); Text("حفظ الورقة في الأرشيف", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    }
                    Button(onClick = { savePaper(true) }, enabled = !saving, shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = Color.White), modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        Icon(Icons.Filled.PictureAsPdf, null, tint = Color(0xFFFDE68A)); Spacer(Modifier.width(8.dp))
                        Text("حفظ وتصدير ورقة الأسئلة (PDF)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
    preview?.let { p ->
        val ls = listOf("أ", "ب", "ج", "د", "هـ", "و")
        AlertDialog(
            onDismissRequest = { preview = null },
            containerColor = Color.White,
            title = { Text("معاينة ورقة الأسئلة", color = Color(0xFF0F172A), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()).background(Color.White),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, Color(0xFF0F172A))) {
                        Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(cfg.schoolName, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${p.round} • ${p.subject}", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("الصف: ${p.gradeClass} | الزمن: ${p.duration} | الدرجة: ${p.totalMarks}", color = Color(0xFF0F172A), fontSize = 11.sp, textAlign = TextAlign.Center)
                            Text("التاريخ: ${p.date}", color = Color(0xFF0F172A), fontSize = 11.sp)
                        }
                    }
                    if (p.note.isNotBlank()) {
                        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(6.dp), border = BorderStroke(0.8.dp, Color(0xFF475569))) {
                            Text(p.note, color = Color(0xFF0F172A), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(6.dp))
                        }
                    }
                    val paperBlocks = remember(p) {
                        buildList {
                            p.questions.forEachIndexed { i, q ->
                                val qTxt = q.mainPrompt.ifBlank { "أجب عما يأتي:" }
                                add("س${i + 1} / $qTxt (${q.marks} درجة)" to true)
                                q.effectiveBranches().filter(String::isNotBlank).forEachIndexed { bi, bt ->
                                    val bLtr = ls.getOrElse(bi) { "${bi + 1}" }
                                    val bLine = if (bt.startsWith("فرع") || bt.startsWith("$bLtr)") || bt.startsWith("($bLtr)")) bt else "$bLtr) $bt"
                                    add(bLine to false)
                                }
                            }
                        }
                    }
                    val hasMathPaper = remember(paperBlocks) {
                        com.example.util.KaTeXRenderer.hasAnyMath(paperBlocks.map { it.first })
                    }
                    if (hasMathPaper) {
                        KaTeXPaperPreview(
                            items = paperBlocks,
                            fontSizePx = 12.5f,
                            widthCssPx = 300,
                            modifier = Modifier.fillMaxWidth().height(260.dp)
                        )
                    } else {
                        p.questions.forEachIndexed { i, q ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("س${i + 1} / ${q.mainPrompt.ifBlank { "أجب عما يأتي:" }} (${q.marks} درجة)", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                q.effectiveBranches().filter(String::isNotBlank).forEachIndexed { bi, bt ->
                                    Text("${ls.getOrElse(bi) { "${bi + 1}" }}) $bt", color = Color(0xFF1E293B), fontSize = 11.5.sp, modifier = Modifier.padding(start = 10.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { exportPdf(p) }, colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = Color.White)) {
                    Text("تصدير PDF", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { openEdit(p) }) { Text("تعديل", color = emerald, fontWeight = FontWeight.Bold) }
                    TextButton(onClick = { preview = null }) { Text("إغلاق", color = Color(0xFF475569)) }
                }
            }
        )
    }
    mathTarget?.let { (qIdx, bIdx, initTxt) ->
        val row = rows.getOrNull(qIdx)
        if (row != null) {
            val ls = listOf("أ", "ب", "ج", "د", "هـ", "و")
            val dlgTitle = if (bIdx == null) "معادلة ورموز — السؤال ${qIdx + 1}" else "معادلة ورموز — س${qIdx + 1} فرع (${ls.getOrElse(bIdx) { "${bIdx + 1}" }})"
            MathFormulaEditorDialog(
                title = dlgTitle,
                initialText = initTxt,
                emerald = emerald,
                teal = teal,
                onDismiss = { mathTarget = null },
                onApply = { updated ->
                    rows = rows.toMutableList().also { list ->
                        val cur = list[qIdx]
                        list[qIdx] = if (bIdx == null) {
                            cur.copy(draft = cur.draft.copy(mainPrompt = updated))
                        } else {
                            val bc = cur.draft.branches.toMutableList().also { br ->
                                if (bIdx in br.indices) br[bIdx] = updated
                            }
                            cur.copy(draft = cur.draft.copy(branches = bc))
                        }
                    }
                    mathTarget = null
                }
            )
        } else {
            mathTarget = null
        }
    }
    delTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { delTarget = null },
            title = { Text("تأكيد حذف الورقة", fontWeight = FontWeight.ExtraBold) },
            text = { Text("هل تريد حذف ورقة «${t.subject} — ${t.round}» لصف «${t.gradeClass}» بتاريخ ${t.date}؟") },
            confirmButton = {
                Button(
                    onClick = {
                        delTarget = null
                        val del = t.copy(deleted = true, updatedAt = System.currentTimeMillis())
                        scope.launch {
                            val (ok, m) = ExamArchiveStore.upsert(ctx, schoolId, del)
                            allPapers = m
                            val msg = if (ok) "تم حذف الورقة ومزامنة الحذف" else "تم الحذف محلياً"
                            viewModel.showToastAlert(msg, isSuccess = true)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White)
                ) { Text("حذف", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { delTarget = null }) { Text("إلغاء") } }
        )
    }
}
