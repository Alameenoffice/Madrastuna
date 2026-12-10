package com.example.staffattendance

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class GateAudienceFilter(val label: String) {
    ALL("الجميع"), STUDENTS("الطلبة"), STAFF("الكادر المدرسي")
}

@Composable
fun GateLiveMonitorScreen(viewModel: SchoolViewModel) {
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val students by viewModel.students.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val localAttendance by viewModel.attendance.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val scope = rememberCoroutineScope()
    val schoolId = remember(schoolConfig.schoolId) { schoolConfig.schoolId.ifBlank { "default_school" } }

    var snapshot by remember { mutableStateOf<GateLiveSnapshot?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var liveClock by remember { mutableStateOf("") }
    var liveBanner by remember { mutableStateOf<String?>(null) }
    var knownKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initialized by remember { mutableStateOf(false) }
    var audience by remember { mutableStateOf(GateAudienceFilter.ALL) }
    var statusFilter by remember { mutableStateOf<GatePersonStatus?>(null) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        while (true) { liveClock = fmt.format(Date()); delay(1000L) }
    }

    suspend fun syncNow(manual: Boolean = false) {
        if (manual) isRefreshing = true
        val latest = GateLiveMonitorEngine.fetchLiveSnapshot(schoolId, students, accounts, localAttendance, holidaysConfig)
        val recNow = latest.rows.filter { it.status == GatePersonStatus.PRESENT || it.status == GatePersonStatus.LATE || it.status == GatePersonStatus.CHECKED_OUT }
        val keys = recNow.map { "${it.id}_${it.status.name}_${it.checkOutTime}" }.toSet()
        if (initialized) {
            val fresh = recNow.filter { "${it.id}_${it.status.name}_${it.checkOutTime}" !in knownKeys }
            if (fresh.isNotEmpty()) {
                val f = fresh.first()
                val msg = when (f.status) {
                    GatePersonStatus.CHECKED_OUT -> "تم رصد انصراف: ${f.fullName} (${f.checkOutTime})"
                    GatePersonStatus.LATE -> "دخول متأخر: ${f.fullName} (${f.checkInTime})"
                    else -> "تم رصد دخول: ${f.fullName} (${f.checkInTime})"
                }
                liveBanner = if (fresh.size > 1) "$msg • و+${fresh.size - 1} آخرين الآن" else msg
            }
        } else initialized = true
        knownKeys = keys; snapshot = latest
        if (manual) isRefreshing = false
    }

    LaunchedEffect(schoolId, students.size, accounts.size, localAttendance.size, holidaysConfig) {
        while (true) { syncNow(false); delay(3000L) }
    }

    val rows = remember(snapshot, audience) {
        val all = snapshot?.rows.orEmpty()
        when (audience) {
            GateAudienceFilter.ALL -> all
            GateAudienceFilter.STUDENTS -> all.filter { it.isStudent }
            GateAudienceFilter.STAFF -> all.filter { !it.isStudent }
        }
    }
    val presentCnt = rows.count { it.status == GatePersonStatus.PRESENT }
    val lateCnt = rows.count { it.status == GatePersonStatus.LATE }
    val pendingCnt = rows.count { it.status == GatePersonStatus.PENDING }
    val absentCnt = rows.count { it.status == GatePersonStatus.ABSENT }
    val outCnt = rows.count { it.status == GatePersonStatus.CHECKED_OUT }
    val filtered = remember(rows, statusFilter, search) {
        val q = search.trim()
        rows.filter { (statusFilter == null || it.status == statusFilter) && (q.isEmpty() || it.fullName.contains(q, true) || it.subtitle.contains(q, true)) }
    }

    val cardBg = if (isDark) Color(0xFF0E1D2A) else Color.White
    val pageBg = if (isDark) Color(0xFF07131D) else Color(0xFFF3F7F6)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF0F766E).copy(alpha = 0.14f)

    LazyColumn(Modifier.fillMaxSize().background(pageBg), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { GateLiveHeaderCard(snapshot, liveClock) { scope.launch { syncNow(true) } } }
        item { GateArrivalBanner(liveBanner) { liveBanner = null } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GateAudienceFilter.entries.forEach { tab ->
                    val sel = audience == tab
                    Surface(
                        color = if (sel) Color(0xFF0F766E) else cardBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).border(1.dp, if (sel) Color(0xFF14B8A6) else borderCol, RoundedCornerShape(14.dp)).clickable { audience = tab }
                    ) { Text(tab.label, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp), maxLines = 1) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GateStatFilterChip("الكل", rows.size, Color(0xFF0284C7), statusFilter == null, isDark) { statusFilter = null }
                GateStatFilterChip("دخل بالوقت", presentCnt, Color(0xFF10B981), statusFilter == GatePersonStatus.PRESENT, isDark) { statusFilter = if (statusFilter == GatePersonStatus.PRESENT) null else GatePersonStatus.PRESENT }
                GateStatFilterChip("تأخر", lateCnt, Color(0xFFF59E0B), statusFilter == GatePersonStatus.LATE, isDark) { statusFilter = if (statusFilter == GatePersonStatus.LATE) null else GatePersonStatus.LATE }
                GateStatFilterChip("تبقّى", pendingCnt, Color(0xFF64748B), statusFilter == GatePersonStatus.PENDING, isDark) { statusFilter = if (statusFilter == GatePersonStatus.PENDING) null else GatePersonStatus.PENDING }
                GateStatFilterChip("غاب", absentCnt, Color(0xFFEF4444), statusFilter == GatePersonStatus.ABSENT, isDark) { statusFilter = if (statusFilter == GatePersonStatus.ABSENT) null else GatePersonStatus.ABSENT }
                GateStatFilterChip("انصرف", outCnt, Color(0xFF8B5CF6), statusFilter == GatePersonStatus.CHECKED_OUT, isDark) { statusFilter = if (statusFilter == GatePersonStatus.CHECKED_OUT) null else GatePersonStatus.CHECKED_OUT }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = cardBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().border(1.dp, borderCol, RoundedCornerShape(14.dp))) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("إجمالي من دخل اليوم: ${presentCnt + lateCnt + outCnt} من ${rows.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F766E))
                        if (isRefreshing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Text("تحديث تلقائي كل 3 ثوانٍ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedTextField(
                    value = search, onValueChange = { search = it }, singleLine = true,
                    placeholder = { Text("ابحث بالاسم أو الصف أو التخصص...", fontSize = 12.5.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(19.dp)) },
                    trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, null, Modifier.size(17.dp)) } },
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (filtered.isEmpty()) {
            item { GateEmptyListCard(cardBg, borderCol) }
        } else {
            items(filtered, key = { it.id }) { GateLivePersonCard(it, cardBg, borderCol) }
        }
    }
}
