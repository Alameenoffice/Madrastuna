package com.example.livebroadcast

import android.content.Intent
import android.net.Uri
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
    val ytConfig by ClassroomLiveStore.config.collectAsState()
    val allSessions by ClassroomLiveStore.sessions.collectAsState()

    val schoolId = schoolConfig.schoolId.ifBlank { "default_school" }
    LaunchedEffect(schoolId) { ClassroomLiveStore.startObservingSchool(schoolId) }

    var activeBroadcast by remember { mutableStateOf<Pair<ClassroomLiveSession, String>?>(null) }
    var viewingSession by remember { mutableStateOf<ClassroomLiveSession?>(null) }
    var showYouTubeSetupDialog by remember { mutableStateOf(false) }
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
    val canBroadcast = remember(ytConfig, user) { ClassroomLiveStore.canTeacherBroadcast(ytConfig, user) }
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
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("بث الفصل المباشر (فيديو)", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (visibleLiveSessions.isNotEmpty()) "يوجد الآن ${visibleLiveSessions.size} بث مباشر متاح لك"
                            else "بث دراسي خاص ومحصور بصف وشعبة الطالب",
                            color = Color(0xFFCBD5E1), fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { scope.launch { ClassroomLiveStore.refreshNow(schoolId) } }) {
                        Icon(Icons.Default.Refresh, "تحديث", tint = Color.White)
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("لوحة تحكم المدير", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    if (ytConfig.isConnected) "القناة المربوطة: ${ytConfig.channelTitle.ifBlank { "قناة المدرسة" }}"
                                    else "قناة يوتيوب غير مربوطة بعد",
                                    fontSize = 12.sp,
                                    color = if (ytConfig.isConnected) Color(0xFF15803D) else Color(0xFFB91C1C)
                                )
                            }
                            Switch(
                                checked = ytConfig.isEnabled,
                                onCheckedChange = { enabled ->
                                    scope.launch {
                                        val ok = ClassroomLiveStore.saveConfig(schoolId, ytConfig.copy(isEnabled = enabled))
                                        Toast.makeText(context, if (ok) (if (enabled) "تم تفعيل الميزة للأساتذة" else "تم إيقاف الميزة") else "تعذر الحفظ", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showYouTubeSetupDialog = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (ytConfig.isConnected) "إعدادات القناة" else "ربط قناة يوتيوب", fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { showTeacherPermsDialog = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Default.Groups, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("الأساتذة (${if (ytConfig.restrictToAllowedTeachers) ytConfig.allowedTeacherIds.size else teachers.size})", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (canBroadcast) {
            item {
                Button(
                    onClick = { showStartDialog = true },
                    enabled = !isStarting,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    if (isStarting) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("جارٍ تجهيز البث المباشر...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Videocam, null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("بدء بث فصل مباشر الآن", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }

        if (visibleLiveSessions.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.LiveTv, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("لا يوجد بث مباشر حالياً", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        val hint = when {
                            isAdmin && !ytConfig.isConnected -> "اربط قناة المدرسة على يوتيوب أولاً من الأعلى لتمكين البث."
                            user?.role == UserRole.TEACHER && !canBroadcast -> "بث الفصل غير مفعّل لحسابك حالياً من قِبل الإدارة."
                            user?.role == UserRole.PARENT -> "عندما يبدأ أستاذ صف وشعبة ابنك البث، سيظهر هنا تلقائياً."
                            else -> "اضغط زر «بدء بث فصل مباشر» عند بداية الحصة."
                        }
                        Text(hint, fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }
            }
        } else {
            items(visibleLiveSessions, key = { it.id }) { sess ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Color(0xFFD32F2F), shape = RoundedCornerShape(20.dp)) {
                                Text("● مباشر الآن", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            Text("المشاهدون: ${sess.viewerCount}", fontSize = 12.sp, color = Color(0xFF64748B))
                        }
                        Text("${sess.subject} • ${sess.gradeClass} (${sess.sectionName})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("الأستاذ: ${sess.teacherName}", fontSize = 13.sp, color = Color(0xFF475569))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewingSession = sess }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاهدة البث")
                            }
                            if (isAdmin) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            ClassroomLiveStore.endClassroomBroadcast(schoolId, sess, user?.fullName ?: "المدير")
                                            Toast.makeText(context, "تم إيقاف البث", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("إيقاف", color = Color(0xFFD32F2F)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showYouTubeSetupDialog && isAdmin) {
        YouTubeSetupDialog(schoolId, ytConfig) { showYouTubeSetupDialog = false }
    }
    if (showTeacherPermsDialog && isAdmin) {
        TeacherPermissionsDialog(schoolId, ytConfig, teachers) { showTeacherPermsDialog = false }
    }
    if (showStartDialog && user != null) {
        StartClassroomBroadcastDialog(
            students = students,
            onDismiss = { showStartDialog = false },
            onConfirm = { subject, grade, section ->
                showStartDialog = false
                isStarting = true
                scope.launch {
                    val res = ClassroomLiveStore.startClassroomBroadcast(schoolId, user, subject, grade, section)
                    isStarting = false
                    res.onSuccess { activeBroadcast = it }
                        .onFailure { Toast.makeText(context, it.message ?: "تعذر بدء البث", Toast.LENGTH_LONG).show() }
                }
            }
        )
    }
}

@Composable
private fun YouTubeSetupDialog(
    schoolId: String,
    config: ClassroomYouTubeConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var clientId by remember(config.clientId) { mutableStateOf(config.clientId.ifBlank { DEFAULT_YT_CLIENT_ID }) }
    var clientSecret by remember(config.clientSecret) { mutableStateOf(config.clientSecret.ifBlank { DEFAULT_YT_CLIENT_SECRET }) }
    var isLinking by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isLinking) onDismiss() },
        title = { Text("ربط قناة المدرسة على يوتيوب", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (config.isConnected) {
                    Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(10.dp)) {
                        Text(
                            "متصل حالياً بالقناة: ${config.channelTitle.ifBlank { "قناة المدرسة" }}",
                            color = Color(0xFF166534), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = clientId,
                    onValueChange = { clientId = it },
                    label = { Text("Client ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientSecret,
                    onValueChange = { clientSecret = it },
                    label = { Text("Client Secret") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (statusMsg.isNotBlank()) {
                    Text(statusMsg, fontSize = 12.sp, color = Color(0xFF0F172A))
                }
                Button(
                    onClick = {
                        val cid = clientId.trim()
                        val csec = clientSecret.trim()
                        if (cid.isEmpty() || csec.isEmpty()) {
                            statusMsg = "يرجى التأكد من وجود Client ID و Client Secret."
                            return@Button
                        }
                        isLinking = true
                        statusMsg = "تم فتح المتصفح... سجّل الدخول بحساب قناة المدرسة ثم ارجع للتطبيق."
                        scope.launch {
                            val sessionRes = runCatching { ClassroomYouTubeApi.prepareLoopbackOAuth(cid) }
                            val oauthSession = sessionRes.getOrElse {
                                isLinking = false
                                statusMsg = it.message ?: "تعذر تجهيز جلسة الربط"
                                return@launch
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(oauthSession.authUrl)))
                            }.onFailure {
                                runCatching { oauthSession.serverSocket.close() }
                                isLinking = false
                                statusMsg = "تعذر فتح المتصفح لإتمام تسجيل الدخول."
                                return@launch
                            }
                            val res = ClassroomYouTubeApi.awaitOAuthAndExchange(oauthSession, cid, csec)
                            res.onSuccess { tokens ->
                                val saved = ClassroomLiveStore.saveConfig(
                                    schoolId,
                                    config.copy(
                                        isEnabled = true,
                                        clientId = cid,
                                        clientSecret = csec,
                                        refreshToken = tokens.refreshToken,
                                        channelId = tokens.channelId,
                                        channelTitle = tokens.channelTitle
                                    )
                                )
                                isLinking = false
                                if (saved) {
                                    Toast.makeText(context, "تم ربط القناة: ${tokens.channelTitle}", Toast.LENGTH_LONG).show()
                                    onDismiss()
                                } else {
                                    statusMsg = "تم الربط لكن تعذر حفظ الإعدادات في السحابة."
                                }
                            }.onFailure { err ->
                                isLinking = false
                                statusMsg = err.message ?: "فشل ربط القناة"
                            }
                        }
                    },
                    enabled = !isLinking,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isLinking) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("بانتظار موافقة جوجل...")
                    } else {
                        Icon(Icons.Default.Link, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (config.isConnected) "إعادة ربط قناة يوتيوب" else "تسجيل الدخول وربط القناة")
                    }
                }
                if (config.isConnected && !isLinking) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                ClassroomLiveStore.saveConfig(schoolId, config.copy(refreshToken = "", channelId = "", channelTitle = "", isEnabled = false))
                                Toast.makeText(context, "تم فصل قناة يوتيوب", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) { Text("فصل القناة الحالية", color = Color(0xFFD32F2F)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isLinking) { Text("إغلاق") }
        }
    )
}

@Composable
private fun TeacherPermissionsDialog(
    schoolId: String,
    config: ClassroomYouTubeConfig,
    teachers: List<UserAccount>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var restrict by remember(config.restrictToAllowedTeachers) { mutableStateOf(config.restrictToAllowedTeachers) }
    var selectedIds by remember(config.allowedTeacherIds) { mutableStateOf(config.allowedTeacherIds.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("صلاحيات الأساتذة للبث", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("حصر البث بأساتذة محددين فقط", fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(checked = restrict, onCheckedChange = { restrict = it })
                }
                if (!restrict) {
                    Text("جميع الأساتذة في المدرسة يمكنهم بدء بث الفصل عند تفعيل الميزة.", fontSize = 12.sp, color = Color(0xFF64748B))
                } else if (teachers.isEmpty()) {
                    Text("لا توجد حسابات أساتذة مسجلة حالياً.", fontSize = 12.sp, color = Color(0xFF64748B))
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                        items(teachers, key = { it.id }) { t ->
                            val checked = selectedIds.contains(t.id)
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    selectedIds = if (checked) selectedIds - t.id else selectedIds + t.id
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    selectedIds = if (it) selectedIds + t.id else selectedIds - t.id
                                })
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(t.fullName.ifBlank { t.username }, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    if (t.username.isNotBlank()) Text("@${t.username}", fontSize = 11.sp, color = Color(0xFF64748B))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                scope.launch {
                    val ok = ClassroomLiveStore.saveConfig(
                        schoolId,
                        config.copy(restrictToAllowedTeachers = restrict, allowedTeacherIds = selectedIds.toList())
                    )
                    Toast.makeText(context, if (ok) "تم حفظ صلاحيات الأساتذة" else "تعذر الحفظ", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

private const val DEFAULT_YT_CLIENT_ID = ""
private const val DEFAULT_YT_CLIENT_SECRET = ""

@Composable
private fun StartClassroomBroadcastDialog(
    students: List<com.example.model.StudentRecord>,
    onDismiss: () -> Unit,
    onConfirm: (subject: String, gradeClass: String, sectionName: String) -> Unit
) {
    val grades = remember(students) {
        students.map { it.gradeClass.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var subject by remember { mutableStateOf("") }
    var gradeClass by remember(grades) { mutableStateOf(grades.firstOrNull().orEmpty()) }
    val sections = remember(students, gradeClass) {
        students.filter { gradeClass.isBlank() || it.gradeClass.trim() == gradeClass.trim() }
            .map { it.sectionName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    var sectionName by remember(sections) { mutableStateOf(sections.firstOrNull().orEmpty()) }
    var errorMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بدء بث فصل مباشر", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; errorMsg = "" },
                    label = { Text("المادة الدراسية (مثلاً: الرياضيات)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gradeClass,
                    onValueChange = { gradeClass = it; errorMsg = "" },
                    label = { Text("الصف الدراسي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (grades.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        grades.forEach { g ->
                            val sel = gradeClass.trim() == g
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (sel) Color(0xFF0F172A) else Color(0xFFE2E8F0),
                                modifier = Modifier.clickable {
                                    gradeClass = g
                                    val secs = students.filter { it.gradeClass.trim() == g }
                                        .map { it.sectionName.trim() }.filter { it.isNotBlank() }.distinct().sorted()
                                    if (secs.isNotEmpty() && !secs.contains(sectionName.trim())) sectionName = secs.first()
                                    errorMsg = ""
                                }
                            ) {
                                Text(g, color = if (sel) Color.White else Color(0xFF1E293B), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = sectionName,
                    onValueChange = { sectionName = it; errorMsg = "" },
                    label = { Text("الشعبة (مثلاً: أ)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (sections.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sections.forEach { s ->
                            val sel = sectionName.trim() == s
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (sel) Color(0xFF0F172A) else Color(0xFFE2E8F0),
                                modifier = Modifier.clickable { sectionName = s; errorMsg = "" }
                            ) {
                                Text("شعبة $s", color = if (sel) Color.White else Color(0xFF1E293B), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, color = Color(0xFFD32F2F), fontSize = 12.sp)
                }
                Text("سيظهر البث حصرياً لأولياء أمور هذا الصف وهذه الشعبة فقط.", fontSize = 11.sp, color = Color(0xFF64748B))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val g = gradeClass.trim()
                    if (g.isEmpty()) {
                        errorMsg = "يرجى تحديد الصف الدراسي أولاً."
                        return@Button
                    }
                    onConfirm(subject.trim().ifBlank { "حصة دراسية" }, g, sectionName.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
            ) { Text("بدء البث الآن") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
