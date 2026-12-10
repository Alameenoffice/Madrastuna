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
        ClassroomBroadcasterScreen(schoolId, sess, rtmp, user.fullName, currentUser = user, onShowAlert = { msg, ok -> viewModel.showToastAlert(msg, isSuccess = ok) }) { activeBroadcast = null }
        return
    }
    if (viewingSession != null && user != null) {
        ClassroomViewerScreen(schoolId, viewingSession!!, user, onShowAlert = { msg, ok -> viewModel.showToastAlert(msg, isSuccess = ok) }) { viewingSession = null }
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
                ExecutiveLiveAdminCard(
                    config = schoolLiveCfg,
                    serviceReady = serviceReady,
                    activeLiveCount = allSessions.count { it.isLive },
                    totalTeachersCount = teachers.size,
                    onToggleEnabled = { enabled ->
                        scope.launch { ClassroomLiveStore.saveConfig(schoolId, schoolLiveCfg.copy(isEnabled = enabled)) }
                    },
                    onOpenControlPanel = { showTeacherPermsDialog = true }
                )
            }
        }

        if (isAdmin || isTeacher) {
            item {
                if (blockReason == null) {
                    Button(
                        onClick = {
                            if (!serviceReady) {
                                viewModel.showToastAlert("خدمة البث غير مفعّلة حالياً من الإدارة التقنية المركزية.", isSuccess = false)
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
                        .onFailure { viewModel.showToastAlert(it.message ?: "تعذر بدء البث حالياً", isSuccess = false) }
                }
            }
        )
    }

    if (showTeacherPermsDialog) {
        ExecutivePermissionsAndDurationsDialog(
            config = schoolLiveCfg,
            teachers = teachers,
            onDismiss = { showTeacherPermsDialog = false },
            onSave = { updated ->
                showTeacherPermsDialog = false
                scope.launch {
                    val ok = ClassroomLiveStore.saveConfig(schoolId, updated)
                    viewModel.showToastAlert(if (ok) "تم حفظ صلاحيات ومدد الدروس بنجاح" else "تعذر الحفظ، تحقق من الإنترنت", isSuccess = ok)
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
