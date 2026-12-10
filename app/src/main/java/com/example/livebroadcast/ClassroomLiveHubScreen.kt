package com.example.livebroadcast

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SchoolConfig
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.launch

@Composable
fun ClassroomLiveHubScreen(viewModel: SchoolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val students by viewModel.students.collectAsState()
    val schoolLiveCfg by ClassroomLiveStore.config.collectAsState()
    val poolCfg by ClassroomLiveStore.poolConfig.collectAsState()
    val allSessions by ClassroomLiveStore.sessions.collectAsState()

    val schoolId = schoolConfig.schoolId.ifBlank { "default_school" }
    LaunchedEffect(schoolId) { ClassroomLiveStore.startObservingSchool(schoolId) }

    var activeBroadcast by remember { mutableStateOf<Pair<ClassroomLiveSession, String>?>(null) }
    var viewingSession by remember { mutableStateOf<ClassroomLiveSession?>(null) }
    var showTeacherPermsDialog by remember { mutableStateOf(false) }
    var showStartDialog by remember { mutableStateOf(false) }
    var isStarting by remember { mutableStateOf(false) }

    val user = currentUser
    if (activeBroadcast != null && user != null) {
        val (sess, rtmp) = activeBroadcast!!
        ClassroomBroadcasterScreen(schoolId, sess, rtmp, user.fullName) { activeBroadcast = null }
        return
    }
    if (viewingSession != null && user != null) {
        ClassroomViewerScreen(schoolId, viewingSession!!, user) { viewingSession = null }
        return
    }

    val isAdmin = user?.role == UserRole.ADMIN
    val isTeacher = user?.role == UserRole.TEACHER
    val serviceReady = poolCfg.isReady || schoolLiveCfg.isConnected
    val blockReason = remember(schoolLiveCfg, user) { ClassroomLiveStore.getBroadcastBlockReason(schoolLiveCfg, user) }
    val visibleLiveSessions = remember(allSessions, user, students) {
        allSessions.filter { it.isLive && ClassroomLiveStore.canUserViewSession(it, user, students) }
    }
    val teachers = remember(accounts) { accounts.filter { it.role == UserRole.TEACHER } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("بث الفصل المباشر (فيديو)", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("بث دراسي خاص ومحصور بصف وشعبة الطالب", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    }
                    IconButton(onClick = { scope.launch { ClassroomLiveStore.refreshNow(schoolId) } }) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = Color.White)
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("لوحة تحكم المدير", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    if (serviceReady) "حالة خدمة البث: جاهزة للعمل" else "بانتظار التفعيل من الإدارة التقنية",
                                    fontSize = 12.sp,
                                    color = if (serviceReady) Color(0xFF0F766E) else Color(0xFFB45309)
                                )
                            }
                            Switch(
                                checked = schoolLiveCfg.isEnabled,
                                onCheckedChange = { enabled ->
                                    scope.launch { ClassroomLiveStore.saveConfig(schoolId, schoolLiveCfg.copy(isEnabled = enabled)) }
                                }
                            )
                        }
                        val scheduledCount = schoolLiveCfg.teacherSchedules.values.count { it.isTimeRestricted }
                        OutlinedButton(
                            onClick = { showTeacherPermsDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("صلاحيات وأوقات الأساتذة (${if (schoolLiveCfg.restrictToAllowedTeachers) "${schoolLiveCfg.allowedTeacherIds.size} محدد" else "الكل"} • مجدول: $scheduledCount)")
                        }
                    }
                }
            }
        }

        if (isAdmin || isTeacher) {
            item {
                if (blockReason == null) {
                    Button(
                        onClick = {
                            if (!serviceReady) {
                                Toast.makeText(context, "خدمة البث غير مفعّلة حالياً من الإدارة التقنية المركزية.", Toast.LENGTH_LONG).show()
                            } else showStartDialog = true
                        },
                        enabled = !isStarting,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        if (isStarting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("جارٍ تجهيز البث المباشر...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Videocam, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("بدء بث فصل مباشر الآن", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                } else {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFB45309))
                            Spacer(Modifier.width(8.dp))
                            Text(blockReason, fontSize = 13.sp, color = Color(0xFF92400E))
                        }
                    }
                }
            }
        }

        if (visibleLiveSessions.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(44.dp), tint = Color(0xFF94A3B8))
                        Spacer(Modifier.height(8.dp))
                        Text("لا يوجد بث مباشر حالياً", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            if (isAdmin || isTeacher) "اضغط زر «بدء بث فصل مباشر» عند بداية الحصة." else "سيظهر البث هنا تلقائياً عند بدء حصة صف الطالب.",
                            fontSize = 12.sp, color = Color(0xFF64748B)
                        )
                    }
                }
            }
        } else {
            items(visibleLiveSessions, key = { it.id }) { session ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth().clickable { viewingSession = session }
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).background(Color(0xFFFEE2E2), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFFDC2626))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.subject.ifBlank { "حصة مباشرة" }, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${session.gradeClass} - شعبة ${session.sectionName}", fontSize = 12.sp, color = Color(0xFF0F766E))
                            Text("الأستاذ: ${session.teacherName} • المشاهدون: ${session.viewerCount}", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Button(onClick = { viewingSession = session }, shape = RoundedCornerShape(10.dp)) {
                            Text("مشاهدة")
                        }
                    }
                }
            }
        }
    }

    if (showStartDialog && user != null) {
        StartBroadcastPickerDialog(
            user = user,
            schoolConfig = schoolConfig,
            onDismiss = { showStartDialog = false },
            onStart = { subject, gradeClass, sectionName ->
                showStartDialog = false
                isStarting = true
                scope.launch {
                    val res = ClassroomLiveStore.startClassroomBroadcast(schoolId, user, subject, gradeClass, sectionName)
                    isStarting = false
                    res.onSuccess { activeBroadcast = it }
                        .onFailure { Toast.makeText(context, it.message ?: "تعذر بدء البث حالياً", Toast.LENGTH_LONG).show() }
                }
            }
        )
    }

    if (showTeacherPermsDialog) {
        TeacherPermissionsAndScheduleDialog(
            config = schoolLiveCfg,
            teachers = teachers,
            onDismiss = { showTeacherPermsDialog = false },
            onSave = { updated ->
                showTeacherPermsDialog = false
                scope.launch {
                    val ok = ClassroomLiveStore.saveConfig(schoolId, updated)
                    Toast.makeText(context, if (ok) "تم حفظ الصلاحيات والأوقات" else "تعذر الحفظ، تحقق من الإنترنت", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartBroadcastPickerDialog(
    user: UserAccount,
    schoolConfig: SchoolConfig,
    onDismiss: () -> Unit,
    onStart: (subject: String, gradeClass: String, sectionName: String) -> Unit
) {
    val isAdmin = user.role == UserRole.ADMIN
    val schoolClasses = remember(schoolConfig) {
        schoolConfig.registeredClasses.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val schoolSections = remember(schoolConfig) {
        schoolConfig.registeredSections.map { it.trim() }.filter { it.isNotEmpty() }.distinct().ifEmpty { listOf("أ") }
    }
    val schoolSubjects = remember(schoolConfig) {
        schoolConfig.registeredSubjects.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val teacherEntries = remember(user) { user.parsedClassAndSectionEntries }

    val availableClasses = remember(isAdmin, schoolClasses, teacherEntries) {
        if (isAdmin) schoolClasses else teacherEntries.map { it.first }.distinct()
    }
    var selectedClass by remember(availableClasses) { mutableStateOf(availableClasses.firstOrNull().orEmpty()) }

    val availableSections = remember(isAdmin, selectedClass, schoolSections, teacherEntries) {
        if (isAdmin) schoolSections
        else teacherEntries.filter { it.first == selectedClass }.map { it.second }
            .filter { it.isNotEmpty() }.distinct()
            .ifEmpty { if (selectedClass.isNotEmpty()) schoolSections else emptyList() }
    }
    var selectedSection by remember(availableSections) { mutableStateOf(availableSections.firstOrNull().orEmpty()) }

    val availableSubjects = remember(isAdmin, user, schoolSubjects) {
        if (isAdmin) schoolSubjects else user.teacherSubjectsList.ifEmpty { schoolSubjects }
    }
    var selectedSubject by remember(availableSubjects) { mutableStateOf(availableSubjects.firstOrNull().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بدء بث فصل مباشر", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (availableClasses.isEmpty()) {
                    Text(
                        "لا توجد صفوف مسندة لهذا الحساب بعد، يرجى إسناد الصفوف من إدارة المدرسة.",
                        color = Color(0xFFB45309), fontSize = 13.sp
                    )
                } else {
                    Text("الصف الدراسي", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableClasses.forEach { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls) }
                            )
                        }
                    }

                    Text("الشعبة", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableSections.forEach { sec ->
                            FilterChip(
                                selected = selectedSection == sec,
                                onClick = { selectedSection = sec },
                                label = { Text("شعبة $sec") }
                            )
                        }
                    }

                    Text("المادة الدراسية", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    if (availableSubjects.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableSubjects.forEach { subj ->
                                FilterChip(
                                    selected = selectedSubject == subj,
                                    onClick = { selectedSubject = subj },
                                    label = { Text(subj) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = selectedSubject,
                            onValueChange = { selectedSubject = it },
                            label = { Text("اسم المادة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        "سيظهر البث حصرياً لأولياء أمور $selectedClass - شعبة $selectedSection فقط.",
                        fontSize = 12.sp, color = Color(0xFF0F766E)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(selectedSubject.ifBlank { "حصة مباشرة" }, selectedClass, selectedSection) },
                enabled = selectedClass.isNotBlank() && selectedSection.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
            ) { Text("بدء البث الآن") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun TeacherPermissionsAndScheduleDialog(
    config: ClassroomYouTubeConfig,
    teachers: List<UserAccount>,
    onDismiss: () -> Unit,
    onSave: (ClassroomYouTubeConfig) -> Unit
) {
    var restrict by remember { mutableStateOf(config.restrictToAllowedTeachers) }
    var selectedIds by remember { mutableStateOf(config.allowedTeacherIds.toSet()) }
    var schedules by remember { mutableStateOf(config.teacherSchedules) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("صلاحيات وأوقات الأساتذة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حصر البث بأساتذة محددين فقط", modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(checked = restrict, onCheckedChange = { restrict = it })
                }
                HorizontalDivider()
                if (teachers.isEmpty()) {
                    Text("لا يوجد أساتذة مسجلون في المدرسة حالياً.", fontSize = 13.sp, color = Color(0xFF64748B))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(teachers, key = { it.id }) { t ->
                            val isAllowed = !restrict || selectedIds.contains(t.id)
                            val win = schedules[t.id] ?: TeacherBroadcastWindow()
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (restrict) {
                                            Checkbox(
                                                checked = selectedIds.contains(t.id),
                                                onCheckedChange = { chk ->
                                                    selectedIds = if (chk) selectedIds + t.id else selectedIds - t.id
                                                }
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.fullName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(
                                                if (!isAllowed) "غير مخوّل بالبث"
                                                else if (win.isTimeRestricted) "مقيّد يومياً: ${win.startTime} - ${win.endTime}"
                                                else "الوقت مفتوح طوال اليوم",
                                                fontSize = 11.sp,
                                                color = if (!isAllowed) Color(0xFF94A3B8) else Color(0xFF0F766E)
                                            )
                                        }
                                        if (isAllowed) {
                                            TextButton(
                                                onClick = {
                                                    val next = win.copy(isTimeRestricted = !win.isTimeRestricted)
                                                    schedules = schedules + (t.id to next)
                                                }
                                            ) { Text(if (win.isTimeRestricted) "فتح الوقت" else "تحديد وقت", fontSize = 12.sp) }
                                        }
                                    }
                                    if (isAllowed && win.isTimeRestricted) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = win.startTime,
                                                onValueChange = { v -> schedules = schedules + (t.id to win.copy(startTime = v)) },
                                                label = { Text("من (HH:mm)", fontSize = 11.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = win.endTime,
                                                onValueChange = { v -> schedules = schedules + (t.id to win.copy(endTime = v)) },
                                                label = { Text("إلى (HH:mm)", fontSize = 11.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(config.copy(
                    restrictToAllowedTeachers = restrict,
                    allowedTeacherIds = selectedIds.toList(),
                    teacherSchedules = schedules
                ))
            }) { Text("حفظ الإعدادات") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
