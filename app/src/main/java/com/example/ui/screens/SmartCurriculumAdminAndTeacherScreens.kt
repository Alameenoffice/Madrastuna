package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.util.SmartCurriculumEngine
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.launch

internal val ScEmerald = Color(0xFF0E6B4E)
internal val ScEmeraldDark = Color(0xFF064E3B)
internal val ScEmeraldSoft = Color(0xFFECFDF5)
internal val ScGold = Color(0xFFD97706)
internal val ScGoldSoft = Color(0xFFFFFBEB)
internal val ScDanger = Color(0xFFDC2626)
internal val ScDangerSoft = Color(0xFFFEF2F2)
internal val ScBlue = Color(0xFF0284C7)
internal val ScBlueSoft = Color(0xFFF0F9FF)

@Composable
fun SmartCurriculumHubScreen(viewModel: SchoolViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val isDev by viewModel.isDeveloperAuthenticated.collectAsState()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        when {
            isDev || currentUser?.role == UserRole.ADMIN -> AdminSmartCurriculumScreen(viewModel)
            currentUser?.role == UserRole.TEACHER -> TeacherSmartCurriculumScreen(viewModel)
            else -> SmartCurriculumStudentParentView(viewModel)
        }
    }
}

/**
 * Sleek full-width artistic ribbon displayed for the Teacher showing their live Study Plan path.
 * Tapping anywhere on it navigates straight to the Smart Curriculum & Study Plan dashboard.
 */
@Composable
fun TeacherCurriculumProgressRibbon(
    viewModel: SchoolViewModel,
    onOpenCurriculumPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val plans by viewModel.smartCurriculumPlans.collectAsState()
    if (currentUser?.role != UserRole.TEACHER) return

    val today = remember { SmartCurriculumEngine.todayIso() }
    val teacherPlans = remember(plans, currentUser) {
        val u = currentUser ?: return@remember emptyList()
        plans.filter {
            it.approvalStatus == CurriculumApprovalStatus.APPROVED &&
                (it.assignedTeacherId == u.id || it.assignedTeacherId == u.username ||
                    (it.assignedTeacherName.isNotBlank() && it.assignedTeacherName.equals(u.fullName, ignoreCase = true)))
        }
    }
    val primaryPlan = teacherPlans.firstOrNull()
    val avgPct = if (teacherPlans.isEmpty()) 0 else teacherPlans.sumOf { it.completionPercent } / teacherPlans.size
    val delta = primaryPlan?.progressDeltaAsOf(today) ?: 0
    val activeLesson = primaryPlan?.currentActiveLesson()

    val inf = rememberInfiniteTransition(label = "ribbon_pulse")
    val pulse by inf.animateFloat(0.65f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")

    val statusColor = when {
        primaryPlan == null -> ScEmerald
        delta <= -10 -> ScDanger
        delta >= 5 -> Color(0xFF059669)
        else -> ScBlue
    }
    val statusBadge = when {
        primaryPlan == null -> "مسار الخطة الذكية"
        delta <= -10 -> "متأخر ${kotlin.math.abs(delta)}%"
        delta >= 5 -> "متقدم +$delta%"
        else -> "ضمن المسار"
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable { onOpenCurriculumPlan() },
            color = Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                ScEmeraldSoft.copy(alpha = 0.96f),
                                Color(0xFFF6FBF9),
                                ScGoldSoft.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .border(BorderStroke(0.8.dp, ScEmerald.copy(alpha = 0.22f)))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ScEmerald.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Timeline, null, tint = ScEmerald, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (primaryPlan != null) "مسار خطتك • ${primaryPlan.subjectName} (${primaryPlan.gradeClass})" else "الخطة الدراسية والمنهج الذكي",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ScEmeraldDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeLesson?.let { "الدرس الحالي: ${it.title}" }
                                    ?: if (teacherPlans.isEmpty()) "اضغط لاستعراض خططك الدراسية ومتابعة الدروس" else "مكتمل بنسبة $avgPct% عبر ${teacherPlans.size} مادة",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475569),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(color = statusColor.copy(alpha = 0.13f), shape = RoundedCornerShape(50)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) {
                            Text("$statusBadge • $avgPct%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor)
                            Spacer(Modifier.width(2.dp))
                            Icon(Icons.Filled.ChevronLeft, null, tint = statusColor, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                // Artistic dotted timeline progress path
                Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                    val y = size.height / 2f
                    val trackStart = 6f
                    val trackEnd = size.width - 6f
                    val span = (trackEnd - trackStart).coerceAtLeast(1f)
                    val progressFrac = (avgPct / 100f).coerceIn(0.06f, 1f)
                    val fillStart = trackEnd - span * progressFrac

                    drawLine(ScEmerald.copy(alpha = 0.16f), Offset(trackStart, y), Offset(trackEnd, y), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawLine(statusColor, Offset(fillStart, y), Offset(trackEnd, y), strokeWidth = 5f, cap = StrokeCap.Round)
                    for (step in 0..4) {
                        val x = trackEnd - span * (step / 4f)
                        val reached = (step / 4f) <= progressFrac
                        drawCircle(if (reached) statusColor else Color(0xFFCBD5E1), radius = if (reached) 3.4f else 2.6f, center = Offset(x, y))
                    }
                    drawCircle(statusColor.copy(alpha = 0.28f * pulse), radius = 7.5f, center = Offset(fillStart, y))
                    drawCircle(Color.White, radius = 3.2f, center = Offset(fillStart, y))
                }
            }
        }
    }
}

@Composable
internal fun ScKpiCard(title: String, value: String, subtitle: String, accent: Color, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Surface(color = accent.copy(alpha = 0.12f), shape = CircleShape) {
                    Icon(icon, null, tint = accent, modifier = Modifier.padding(6.dp).size(18.dp))
                }
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = accent)
            }
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun ActualVsExpectedBarChart(plans: List<SmartCurriculumPlan>, todayIso: String) {
    if (plans.isEmpty()) return
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ScEmerald.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("مقارنة الإنجاز الفعلي بالمفترض", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ScEmeraldDark)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(ScEmerald))
                        Spacer(Modifier.width(4.dp))
                        Text("فعلي", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(ScGold))
                        Spacer(Modifier.width(4.dp))
                        Text("مفترض", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            plans.take(8).forEach { p ->
                val actual = p.completionPercent
                val expected = p.expectedPercentAsOf(todayIso)
                val delayed = p.isDelayedAsOf(todayIso)
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${p.subjectName} (${p.gradeClass})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("فعلي $actual% / مفترض $expected%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (delayed) ScDanger else ScEmerald)
                    }
                    Spacer(Modifier.height(4.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().height(15.dp)) {
                        val w = size.width
                        drawRoundRect(Color(0xFFE2E8F0), Offset(0f, 0f), Size(w, 6f), CornerRadius(4f, 4f))
                        drawRoundRect(if (delayed) ScDanger else ScEmerald, Offset(w * (1f - actual / 100f), 0f), Size(w * (actual / 100f), 6f), CornerRadius(4f, 4f))
                        drawRoundRect(Color(0xFFF1F5F9), Offset(0f, 8.5f), Size(w, 5.5f), CornerRadius(4f, 4f))
                        drawRoundRect(ScGold, Offset(w * (1f - expected / 100f), 8.5f), Size(w * (expected / 100f), 5.5f), CornerRadius(4f, 4f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CurriculumAuditLogDialog(plan: SmartCurriculumPlan, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سجل التعديلات • ${plan.subjectName}", fontWeight = FontWeight.Bold) },
        text = {
            if (plan.auditLog.isEmpty()) {
                Text("لا توجد تعديلات مسجلة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(plan.auditLog) { entry ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${entry.actorName} (${entry.actorRole})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ScEmeraldDark)
                                    Text(entry.timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(entry.actionSummary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق", fontWeight = FontWeight.Bold) } }
    )
}

@Composable
internal fun ScProgressBar(percent: Int, color: Color, modifier: Modifier = Modifier) {
    val frac = (percent / 100f).coerceIn(0f, 1f)
    Box(modifier = modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFE2E8F0))) {
        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(frac).clip(RoundedCornerShape(4.dp)).background(color))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSmartCurriculumScreen(viewModel: SchoolViewModel) {
    val plans by viewModel.smartCurriculumPlans.collectAsState()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val allAccounts by viewModel.accounts.collectAsState()
    val today = remember { SmartCurriculumEngine.todayIso() }
    val teachers = remember(allAccounts, schoolConfig.schoolId) {
        allAccounts.filter { it.role == UserRole.TEACHER && it.isActive && (it.schoolId.isBlank() || it.schoolId == schoolConfig.schoolId) }
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var filterGrade by remember { mutableStateOf("الكل") }
    var filterSection by remember { mutableStateOf("الكل") }
    var filterSubject by remember { mutableStateOf("الكل") }
    var filterTeacher by remember { mutableStateOf("الكل") }
    var reportPeriod by remember { mutableStateOf("الكل") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<SmartCurriculumPlan?>(null) }
    var auditPlan by remember { mutableStateOf<SmartCurriculumPlan?>(null) }
    var reschedulePlan by remember { mutableStateOf<SmartCurriculumPlan?>(null) }
    var newEditionPlan by remember { mutableStateOf<SmartCurriculumPlan?>(null) }

    val approvedPlans = remember(plans) { plans.filter { it.approvalStatus == CurriculumApprovalStatus.APPROVED } }
    val draftPlans = remember(plans) { plans.filter { it.approvalStatus == CurriculumApprovalStatus.DRAFT_PENDING_REVIEW } }
    val delayedPlans = remember(approvedPlans, today) { approvedPlans.filter { it.isDelayedAsOf(today) } }
    val postponedList = remember(approvedPlans) {
        approvedPlans.flatMap { p -> p.allLessons.filter { it.status == LessonExecutionStatus.POSTPONED }.map { Triple(p, it, it.postponeReason) } }
    }

    val filteredPlans = remember(plans, filterGrade, filterSection, filterSubject, filterTeacher, reportPeriod, today) {
        plans.filter { p ->
            (filterGrade == "الكل" || p.gradeClass == filterGrade) &&
                (filterSection == "الكل" || p.sectionName == filterSection || p.sectionName == "الكل") &&
                (filterSubject == "الكل" || p.subjectName == filterSubject) &&
                (filterTeacher == "الكل" || p.assignedTeacherName == filterTeacher) &&
                when (reportPeriod) {
                    "المتأخرة" -> p.isDelayedAsOf(today)
                    "بانتظار الاعتماد" -> p.approvalStatus == CurriculumApprovalStatus.DRAFT_PENDING_REVIEW
                    "المؤرشفة" -> p.approvalStatus == CurriculumApprovalStatus.ARCHIVED
                    "أسبوعي" -> p.approvalStatus == CurriculumApprovalStatus.APPROVED && p.allLessons.any { it.status == LessonExecutionStatus.IN_PROGRESS || it.plannedStartDate >= today.take(8) + "01" }
                    "شهري" -> p.approvalStatus == CurriculumApprovalStatus.APPROVED && p.allLessons.any { it.plannedStartDate.startsWith(today.take(7)) || it.actualDate.startsWith(today.take(7)) }
                    else -> true
                }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = ScEmeraldDark), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("الخطة الدراسية والمنهج الذكي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text("إدارة المناهج بالذكاء الاصطناعي • التوزيع التلقائي • المتابعة", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA7F3D0))
                        }
                        Button(onClick = { showCreateDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = ScGold, contentColor = Color.White), shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("منهج جديد", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("لوحة المتابعة والتقارير", "إدارة المناهج (${plans.size})").forEachIndexed { idx, label ->
                            val sel = activeTab == idx
                            Surface(color = if (sel) Color.White else Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).clickable { activeTab = idx }) {
                                Text(label, color = if (sel) ScEmeraldDark else Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 9.dp))
                            }
                        }
                    }
                }
            }
        }

        if (delayedPlans.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ScDangerSoft), border = BorderStroke(1.2.dp, ScDanger.copy(alpha = 0.45f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, null, tint = ScDanger, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("تنبيه إداري: يوجد ${delayedPlans.size} مادة متأخرة عن الخطة", fontWeight = FontWeight.ExtraBold, color = ScDanger, style = MaterialTheme.typography.labelLarge)
                            Text(delayedPlans.take(3).joinToString(" • ") { "${it.subjectName} (${it.gradeClass})" }, style = MaterialTheme.typography.bodySmall, color = Color(0xFF7F1D1D))
                        }
                    }
                }
            }
        }

        item {
            val avg = if (approvedPlans.isEmpty()) 0 else approvedPlans.sumOf { it.completionPercent } / approvedPlans.size
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScKpiCard("متوسط الإنجاز", "$avg%", "${approvedPlans.size} خطة معتمدة", ScEmerald, Icons.Filled.Assessment, Modifier.weight(1f))
                ScKpiCard("مواد متأخرة", "${delayedPlans.size}", "بحاجة لمعالجة", if (delayedPlans.isEmpty()) ScEmerald else ScDanger, Icons.Filled.Warning, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScKpiCard("بانتظار الاعتماد", "${draftPlans.size}", "مسودات للمراجعة", ScGold, Icons.Filled.Verified, Modifier.weight(1f))
                ScKpiCard("دروس مؤجلة", "${postponedList.size}", "لا تُحتسب منجزة", ScBlue, Icons.Filled.Schedule, Modifier.weight(1f))
            }
        }

        if (activeTab == 0) {
            item { AdminOverviewAnalyticsSection(approvedPlans, postponedList, today) }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("الكل", "أسبوعي", "شهري", "المتأخرة", "بانتظار الاعتماد", "المؤرشفة")) { period ->
                        FilterChip(selected = reportPeriod == period, onClick = { reportPeriod = period }, label = { Text(period) })
                    }
                }
                val grades = listOf("الكل") + (schoolConfig.registeredClasses + plans.map { it.gradeClass }).filter { it.isNotBlank() }.distinct()
                val sections = listOf("الكل") + (schoolConfig.registeredSections + plans.map { it.sectionName }).filter { it.isNotBlank() && it != "الكل" }.distinct()
                val subjects = listOf("الكل") + (schoolConfig.registeredSubjects + plans.map { it.subjectName }).filter { it.isNotBlank() }.distinct()
                val teacherNames = listOf("الكل") + (teachers.map { it.fullName } + plans.map { it.assignedTeacherName }).filter { it.isNotBlank() }.distinct()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactDropdownFilter("الصف", filterGrade, grades, { filterGrade = it }, Modifier.weight(1f))
                    CompactDropdownFilter("الشعبة", filterSection, sections, { filterSection = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactDropdownFilter("المادة", filterSubject, subjects, { filterSubject = it }, Modifier.weight(1f))
                    CompactDropdownFilter("المعلم", filterTeacher, teacherNames, { filterTeacher = it }, Modifier.weight(1f))
                }
            }
        }

        if (filteredPlans.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ScEmeraldSoft)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.MenuBook, null, tint = ScEmerald, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("لا توجد مناهج مطابقة حالياً", fontWeight = FontWeight.Bold, color = ScEmeraldDark)
                        Text("اضغط «منهج جديد» لرفع كتاب PDF أو Word واستخراج الفهرس بالذكاء الاصطناعي.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = Color(0xFF475569))
                    }
                }
            }
        } else {
            items(filteredPlans, key = { it.id }) { plan ->
                AdminPlanCard(plan, today, { editingPlan = plan }, { viewModel.approveAndScheduleCurriculum(plan.id) }, { reschedulePlan = plan }, { newEditionPlan = plan }, { auditPlan = plan }, { viewModel.deleteSmartCurriculumPlan(plan.id) })
            }
        }
    }

    if (showCreateDialog) {
        LocalCreateCurriculumDialog(schoolConfig, teachers, { showCreateDialog = false }) { draft ->
            viewModel.upsertSmartCurriculumDraft(draft, if (draft.processingStats != null) "معالجة كتاب المنهج محلياً على الجهاز (${draft.processingStats.processedPages}/${draft.processingStats.totalPages} ص)" else "إنشاء مسودة منهج محلياً")
            showCreateDialog = false
            editingPlan = draft
        }
    }
    editingPlan?.let { target ->
        val fresh = plans.firstOrNull { it.id == target.id } ?: target
        LocalCurriculumReviewDialog(fresh, teachers, viewModel.currentUser.value?.fullName.orEmpty(), { editingPlan = null }, { u -> viewModel.upsertSmartCurriculumDraft(u, "تعديل ومراجعة وحدات ودروس المنهج"); editingPlan = u }) { u ->
            viewModel.upsertSmartCurriculumDraft(u, "حفظ المراجعة النهائية قبل الاعتماد")
            viewModel.approveAndScheduleCurriculum(u.id)
            editingPlan = null
        }
    }
    reschedulePlan?.let { target ->
        ReschedulePlanDialog(target, { reschedulePlan = null }) { p, st, en, ex -> viewModel.regeneratePlanSchedule(target.id, p, st, en, ex); reschedulePlan = null }
    }
    newEditionPlan?.let { target ->
        var newYear by remember { mutableStateOf(schoolConfig.academicYear) }
        var newEd by remember { mutableStateOf("طبعة محدثة ${schoolConfig.academicYear}") }
        AlertDialog(
            onDismissRequest = { newEditionPlan = null },
            title = { Text("أرشفة وإصدار طبعة جديدة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("سيتم حفظ نسخة (${target.academicYear}) في الأرشيف وإنشاء مسودة جديدة للمراجعة.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = newYear, onValueChange = { newYear = it }, label = { Text("العام الدراسي الجديد") }, singleLine = true)
                    OutlinedTextField(value = newEd, onValueChange = { newEd = it }, label = { Text("اسم الطبعة الجديدة") }, singleLine = true)
                }
            },
            confirmButton = { Button(onClick = { viewModel.archiveAndCreateNewCurriculumEdition(target.id, newYear, newEd); newEditionPlan = null }, colors = ButtonDefaults.buttonColors(containerColor = ScEmerald)) { Text("أرشفة وإنشاء الطبعة") } },
            dismissButton = { TextButton(onClick = { newEditionPlan = null }) { Text("إلغاء") } }
        )
    }
    auditPlan?.let { CurriculumAuditLogDialog(it) { auditPlan = null } }
}

@Composable
private fun AdminOverviewAnalyticsSection(
    approvedPlans: List<SmartCurriculumPlan>,
    postponedList: List<Triple<SmartCurriculumPlan, SmartCurriculumLesson, String>>,
    todayIso: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (approvedPlans.isNotEmpty()) {
            ActualVsExpectedBarChart(approvedPlans, todayIso)
        }
        val withTeachers = approvedPlans.filter { it.assignedTeacherName.isNotBlank() }
        if (withTeachers.isNotEmpty()) {
            val byTeacher = withTeachers.groupBy { it.assignedTeacherName }
            val inactive = withTeachers.filter { p -> p.allLessons.none { it.updatedAt.isNotBlank() } }.map { "${it.assignedTeacherName} (${it.subjectName})" }.distinct()
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ScEmerald.copy(alpha = 0.16f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نسبة إنجاز كل معلم", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ScEmeraldDark)
                    byTeacher.forEach { (tName, tPlans) ->
                        val avg = tPlans.sumOf { it.completionPercent } / tPlans.size
                        val updatedAny = tPlans.any { p -> p.allLessons.any { it.updatedAt.isNotBlank() } }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$tName (${tPlans.size} مادة)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(if (updatedAny) "$avg%" else "$avg% • لم يحدّث بعد", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (!updatedAny) ScDanger else ScEmerald)
                            }
                            ScProgressBar(avg, if (!updatedAny) ScGold else ScEmerald)
                        }
                    }
                    if (inactive.isNotEmpty()) {
                        Surface(color = ScGoldSoft, shape = RoundedCornerShape(10.dp)) {
                            Text("معلمون لم يحدثوا خططهم: ${inactive.joinToString("، ")}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E), modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }
        }
        if (postponedList.isNotEmpty()) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ScGold.copy(alpha = 0.3f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الدروس المؤجلة وأسبابها (${postponedList.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ScGold)
                    postponedList.take(8).forEach { (p, l, reason) ->
                        Surface(color = ScGoldSoft, shape = RoundedCornerShape(10.dp)) {
                            Column(Modifier.fillMaxWidth().padding(9.dp)) {
                                Text("${p.subjectName} (${p.gradeClass}) • ${l.title}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("السبب: ${reason.ifBlank { "غير محدد" }}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF78350F))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactDropdownFilter(label: String, value: String, options: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp), modifier = Modifier.fillMaxWidth()) {
            Text("$label: $value", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt -> DropdownMenuItem(text = { Text(opt) }, onClick = { onSelect(opt); expanded = false }) }
        }
    }
}

@Composable
private fun AdminPlanCard(
    plan: SmartCurriculumPlan, todayIso: String,
    onReviewEdit: () -> Unit, onApprove: () -> Unit, onReschedule: () -> Unit,
    onNewEdition: () -> Unit, onAudit: () -> Unit, onDelete: () -> Unit
) {
    val expected = plan.expectedPercentAsOf(todayIso)
    val delayed = plan.isDelayedAsOf(todayIso)
    val badgeColor = when (plan.approvalStatus) {
        CurriculumApprovalStatus.APPROVED -> if (delayed) ScDanger else ScEmerald
        CurriculumApprovalStatus.DRAFT_PENDING_REVIEW -> ScGold
        CurriculumApprovalStatus.ARCHIVED -> Color(0xFF64748B)
    }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.28f)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${plan.subjectName} — ${plan.gradeClass} (${plan.sectionName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("${plan.academicYear} • ${plan.editionLabel} • المعلم: ${plan.assignedTeacherName.ifBlank { "غير مسند" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = badgeColor.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                    Text(plan.approvalStatus.arabicLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = badgeColor, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الوحدات: ${plan.units.size} • الدروس: ${plan.totalLessonsCount} • الحصص/أسبوع: ${plan.weeklyPeriods}", style = MaterialTheme.typography.labelSmall)
                if (plan.approvalStatus == CurriculumApprovalStatus.APPROVED) {
                    Text("فعلي ${plan.completionPercent}% | مفترض $expected%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (delayed) ScDanger else ScEmerald)
                }
            }
            if (plan.approvalStatus == CurriculumApprovalStatus.APPROVED) ScProgressBar(plan.completionPercent, if (delayed) ScDanger else ScEmerald)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilledTonalButton(onClick = onReviewEdit, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Icon(Icons.Filled.Edit, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("مراجعة وتعديل") } }
                if (plan.approvalStatus == CurriculumApprovalStatus.DRAFT_PENDING_REVIEW) {
                    item { Button(onClick = onApprove, colors = ButtonDefaults.buttonColors(containerColor = ScEmerald), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Icon(Icons.Filled.Verified, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("اعتماد وتوليد الخطة") } }
                }
                if (plan.approvalStatus == CurriculumApprovalStatus.APPROVED) {
                    item { OutlinedButton(onClick = onReschedule, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Icon(Icons.Filled.DateRange, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("تعديل التوزيع") } }
                    item { OutlinedButton(onClick = onNewEdition, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Icon(Icons.Filled.Archive, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("طبعة جديدة") } }
                }
                item { OutlinedButton(onClick = onAudit, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Icon(Icons.Filled.History, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("السجل (${plan.auditLog.size})") } }
                item { IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, null, tint = ScDanger) } }
            }
        }
    }
}

@Composable
private fun CreateAndExtractCurriculumDialog(
    schoolConfig: SchoolConfig,
    teachers: List<UserAccount>,
    onDismiss: () -> Unit,
    onDraftCreated: (SmartCurriculumPlan) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var gradeClass by remember { mutableStateOf(schoolConfig.registeredClasses.firstOrNull().orEmpty()) }
    var sectionName by remember { mutableStateOf("الكل") }
    var subjectName by remember { mutableStateOf(schoolConfig.registeredSubjects.firstOrNull().orEmpty()) }
    var selectedTeacher by remember { mutableStateOf<UserAccount?>(teachers.firstOrNull()) }
    var editionLabel by remember { mutableStateOf("الطبعة المعتمدة ${schoolConfig.academicYear}") }
    var weeklyPeriods by remember { mutableStateOf("3") }
    var termStart by remember { mutableStateOf("2026-10-01") }
    var termEnd by remember { mutableStateOf("2027-05-01") }
    var outlineText by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedName by remember { mutableStateOf("") }
    var isExtracting by remember { mutableStateOf(false) }
    var extractHint by remember { mutableStateOf("ارفع كتاباً بصيغة PDF أو Word (.docx) أو الصق الفهرس لاستخراجه بالذكاء الاصطناعي. لن يُعتمد تلقائياً قبل مراجعتك.") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedName = SmartCurriculumEngine.resolveDisplayFileName(context, uri)
            extractHint = "تم اختيار الملف: $pickedName — اضغط «استخراج ومراجعة» لتحليل الوحدات والدروس."
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isExtracting) onDismiss() },
        title = { Text("إضافة منهج ورفع الكتاب المدرسي", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = subjectName, onValueChange = { subjectName = it }, label = { Text("اسم المادة الدراسية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = gradeClass, onValueChange = { gradeClass = it }, label = { Text("الصف") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sectionName, onValueChange = { sectionName = it }, label = { Text("الشعبة") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                if (teachers.isNotEmpty()) {
                    CompactDropdownFilter("المعلم المسؤول", selectedTeacher?.fullName ?: "اختر معلماً", teachers.map { it.fullName }, { name -> selectedTeacher = teachers.firstOrNull { it.fullName == name } }, Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = weeklyPeriods, onValueChange = { weeklyPeriods = it.filter { c -> c.isDigit() } }, label = { Text("حصص/أسبوع") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(value = editionLabel, onValueChange = { editionLabel = it }, label = { Text("الطبعة") }, singleLine = true, modifier = Modifier.weight(1.2f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = termStart, onValueChange = { termStart = it }, label = { Text("بداية العام") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = termEnd, onValueChange = { termEnd = it }, label = { Text("نهاية العام") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/msword", "text/plain")) },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.UploadFile, null); Spacer(Modifier.width(6.dp))
                    Text(if (pickedName.isBlank()) "رفع كتاب PDF أو Word (.docx)" else "الملف: $pickedName", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedTextField(value = outlineText, onValueChange = { outlineText = it }, label = { Text("أو الصق فهرس الكتاب / الفصول والدروس (اختياري)") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                Surface(color = ScGoldSoft, shape = RoundedCornerShape(10.dp)) {
                    Text(extractHint, style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E), modifier = Modifier.padding(8.dp))
                }
                if (isExtracting) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.4.dp, color = ScEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("جاري قراءة الكتاب واستخراج الوحدات والدروس بالذكاء الاصطناعي...", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isExtracting && subjectName.isNotBlank() && gradeClass.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ScEmerald),
                onClick = {
                    scope.launch {
                        isExtracting = true
                        val res = when {
                            pickedUri != null -> SmartCurriculumEngine.extractCurriculumFromUri(context, pickedUri!!, subjectName.trim(), gradeClass.trim(), outlineText)
                            outlineText.isNotBlank() -> SmartCurriculumEngine.extractCurriculumFromOutlineText(context, subjectName.trim(), gradeClass.trim(), outlineText)
                            else -> com.example.util.AiCurriculumExtractResult(SmartCurriculumEngine.parseUnitsLocally("", subjectName.trim()), "", false, "مسودة أولية")
                        }
                        isExtracting = false
                        onDraftCreated(
                            SmartCurriculumPlan(
                                id = "plan_${System.currentTimeMillis()}", schoolId = schoolConfig.schoolId,
                                academicYear = schoolConfig.academicYear, schoolStage = schoolConfig.schoolStage.name,
                                gradeClass = gradeClass.trim(), sectionName = sectionName.trim().ifBlank { "الكل" },
                                subjectName = subjectName.trim(), assignedTeacherId = selectedTeacher?.id.orEmpty(),
                                assignedTeacherName = selectedTeacher?.fullName.orEmpty(), editionLabel = editionLabel.trim().ifBlank { "الطبعة المعتمدة" },
                                sourceFileName = res.sourceFileName, extractedByAi = res.usedAi,
                                approvalStatus = CurriculumApprovalStatus.DRAFT_PENDING_REVIEW,
                                weeklyPeriods = weeklyPeriods.toIntOrNull()?.coerceIn(1, 12) ?: 3,
                                termStartDate = termStart.trim(), termEndDate = termEnd.trim(), units = res.units
                            )
                        )
                    }
                }
            ) { Icon(Icons.Filled.FindInPage, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("استخراج ومراجعة") }
        },
        dismissButton = { TextButton(enabled = !isExtracting, onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun CurriculumReviewEditorDialog(
    plan: SmartCurriculumPlan, teachers: List<UserAccount>,
    onDismiss: () -> Unit, onSaveDraft: (SmartCurriculumPlan) -> Unit, onApproveAndSchedule: (SmartCurriculumPlan) -> Unit
) {
    var units by remember(plan.id) { mutableStateOf(plan.units) }
    var assignedId by remember(plan.id) { mutableStateOf(plan.assignedTeacherId) }
    var assignedName by remember(plan.id) { mutableStateOf(plan.assignedTeacherName) }
    var newUnitTitle by remember { mutableStateOf("") }
    var lessonDraftByUnit by remember { mutableStateOf(emptyMap<String, String>()) }

    fun buildPlan() = plan.copy(
        assignedTeacherId = assignedId, assignedTeacherName = assignedName,
        units = units.mapIndexed { ui, u -> u.copy(orderIndex = ui, lessons = u.lessons.mapIndexed { li, l -> l.copy(orderIndex = li) }) }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("مراجعة وتعديل منهج ${plan.subjectName}", fontWeight = FontWeight.Bold)
                Text(if (plan.extractedByAi) "مستخرج بالذكاء الاصطناعي • يجب المراجعة قبل الاعتماد" else "مسودة قابلة للتعديل اليدوي والإضافة والحذف", style = MaterialTheme.typography.labelSmall, color = ScGold)
            }
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (teachers.isNotEmpty()) {
                    item {
                        CompactDropdownFilter("إسناد للمعلم", assignedName.ifBlank { "اختر معلماً" }, teachers.map { it.fullName }, { name ->
                            val t = teachers.firstOrNull { it.fullName == name }; assignedId = t?.id.orEmpty(); assignedName = t?.fullName.orEmpty()
                        }, Modifier.fillMaxWidth())
                    }
                }
                items(units, key = { it.id }) { unit ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = unit.title, onValueChange = { txt -> units = units.map { if (it.id == unit.id) it.copy(title = txt) else it } }, label = { Text("عنوان الوحدة") }, singleLine = true, modifier = Modifier.weight(1f))
                                IconButton(onClick = { units = units.filterNot { it.id == unit.id } }) { Icon(Icons.Filled.Delete, null, tint = ScDanger) }
                            }
                            unit.lessons.forEach { lesson ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(value = lesson.title, onValueChange = { txt -> units = units.map { u -> if (u.id != unit.id) u else u.copy(lessons = u.lessons.map { if (it.id == lesson.id) it.copy(title = txt) else it }) } }, singleLine = true, modifier = Modifier.weight(1f))
                                    Text("${lesson.estimatedPeriods}ح", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ScEmerald)
                                    IconButton(onClick = { units = units.map { u -> if (u.id != unit.id) u else u.copy(lessons = u.lessons.filterNot { it.id == lesson.id }) } }, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.Close, null, tint = ScDanger, modifier = Modifier.size(16.dp)) }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = lessonDraftByUnit[unit.id].orEmpty(), onValueChange = { lessonDraftByUnit = lessonDraftByUnit + (unit.id to it) }, placeholder = { Text("إضافة درس جديد...") }, singleLine = true, modifier = Modifier.weight(1f))
                                FilledTonalIconButton(onClick = {
                                    val t = lessonDraftByUnit[unit.id].orEmpty().trim()
                                    if (t.isNotBlank()) {
                                        units = units.map { u -> if (u.id != unit.id) u else u.copy(lessons = u.lessons + SmartCurriculumLesson("ls_${System.currentTimeMillis()}", t, u.lessons.size, 2)) }
                                        lessonDraftByUnit = lessonDraftByUnit + (unit.id to "")
                                    }
                                }) { Icon(Icons.Filled.Add, null) }
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = newUnitTitle, onValueChange = { newUnitTitle = it }, placeholder = { Text("إضافة وحدة جديدة...") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { if (newUnitTitle.isNotBlank()) { units = units + SmartCurriculumUnit("un_${System.currentTimeMillis()}", newUnitTitle.trim(), units.size, emptyList()); newUnitTitle = "" } }, colors = ButtonDefaults.buttonColors(containerColor = ScEmerald)) { Text("إضافة") }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onSaveDraft(buildPlan()) }) { Text("حفظ مسودة") }
                Button(onClick = { onApproveAndSchedule(buildPlan()) }, colors = ButtonDefaults.buttonColors(containerColor = ScEmerald)) { Icon(Icons.Filled.Verified, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("اعتماد وتوليد") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
internal fun ReschedulePlanDialog(
    plan: SmartCurriculumPlan, onDismiss: () -> Unit,
    onApply: (Int, String, String, Set<String>) -> Unit
) {
    var periods by remember { mutableStateOf(plan.weeklyPeriods.toString()) }
    var start by remember { mutableStateOf(plan.termStartDate.ifBlank { "2026-10-01" }) }
    var end by remember { mutableStateOf(plan.termEndDate.ifBlank { "2027-05-01" }) }
    var extraHolidays by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("توزيع الخطة السنوية تلقائياً", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("يتم تخطي العطلة الأسبوعية، العطل الرسمية، ومواعيد الامتحانات تلقائياً.", style = MaterialTheme.typography.bodySmall, color = ScEmerald)
                OutlinedTextField(value = periods, onValueChange = { periods = it.filter { c -> c.isDigit() } }, label = { Text("الحصص الأسبوعية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("بداية العام (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("نهاية العام (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = extraHolidays, onValueChange = { extraHolidays = it }, label = { Text("عطل مدرسية إضافية (مفصولة بفاصلة)") }, placeholder = { Text("2026-12-25, 2027-01-01") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = ScEmerald), onClick = { onApply(periods.toIntOrNull()?.coerceIn(1, 12) ?: plan.weeklyPeriods, start.trim(), end.trim(), extraHolidays.split(",", "،", " ").map { it.trim() }.filter { it.length == 10 }.toSet()) }) { Text("توزيع الخطة") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherSmartCurriculumScreen(viewModel: SchoolViewModel) {
    val plans by viewModel.smartCurriculumPlans.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val today = remember { SmartCurriculumEngine.todayIso() }

    val myPlans = remember(plans, currentUser) {
        val u = currentUser ?: return@remember emptyList()
        plans.filter {
            it.approvalStatus == CurriculumApprovalStatus.APPROVED &&
                (it.assignedTeacherId == u.id || it.assignedTeacherId == u.username ||
                    (it.assignedTeacherName.isNotBlank() && it.assignedTeacherName.equals(u.fullName, ignoreCase = true)))
        }
    }
    var selectedPlanId by remember(myPlans) { mutableStateOf(myPlans.firstOrNull()?.id.orEmpty()) }
    val activePlan = myPlans.firstOrNull { it.id == selectedPlanId } ?: myPlans.firstOrNull()
    var viewByWeek by remember { mutableStateOf(false) }
    var lessonModalTarget by remember { mutableStateOf<Pair<String, SmartCurriculumLesson>?>(null) }
    var rescheduleModal by remember { mutableStateOf(false) }
    var showAudit by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = ScEmeraldDark)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("لوحة المعلم • الخطة الدراسية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text("تحديث سريع للإنجاز والتأجيل ومواد الامتحان من الهاتف", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA7F3D0))
                    if (myPlans.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(myPlans, key = { it.id }) { p ->
                                val sel = p.id == activePlan?.id
                                Surface(color = if (sel) Color.White else Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.clickable { selectedPlanId = p.id }) {
                                    Text("${p.subjectName} (${p.gradeClass} - ${p.sectionName})", color = if (sel) ScEmeraldDark else Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        if (activePlan == null) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ScEmeraldSoft)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.AssignmentTurnedIn, null, tint = ScEmerald, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("لا توجد خطط معتمدة مسندة لحسابك حالياً", fontWeight = FontWeight.Bold, color = ScEmeraldDark, textAlign = TextAlign.Center)
                        Text("ستظهر موادك هنا تلقائياً فور اعتماد المنهج وإسناده إليك من إدارة المدرسة.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = Color(0xFF475569))
                    }
                }
            }
        } else {
            val expected = activePlan.expectedPercentAsOf(today)
            val delta = activePlan.progressDeltaAsOf(today)
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScKpiCard("نسبة الإنجاز", "${activePlan.completionPercent}%", "${activePlan.completedLessonsCount} من ${activePlan.totalLessonsCount} درس", ScEmerald, Icons.Filled.CheckCircle, Modifier.weight(1f))
                    ScKpiCard(if (delta < 0) "التأخر عن الخطة" else "التقدم عن الخطة", if (delta >= 0) "+$delta%" else "$delta%", "المفترض اليوم: $expected%", if (delta <= -10) ScDanger else ScBlue, Icons.Filled.Timeline, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = !viewByWeek, onClick = { viewByWeek = false }, label = { Text("حسب الوحدات") })
                    FilterChip(selected = viewByWeek, onClick = { viewByWeek = true }, label = { Text("حسب الأسابيع") })
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = { rescheduleModal = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Icon(Icons.Filled.DateRange, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("التوزيع") }
                    IconButton(onClick = { showAudit = true }) { Icon(Icons.Filled.History, null, tint = ScEmerald) }
                }
            }
            if (viewByWeek) {
                val grouped = activePlan.units.flatMap { u -> u.lessons.map { Triple(u.id, u.title, it) } }.groupBy { it.third.weekNumber }.toSortedMap()
                grouped.forEach { (weekNum, entries) ->
                    item(key = "wk_$weekNum") { Text("الأسبوع الدراسي $weekNum", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = ScEmeraldDark) }
                    items(entries, key = { it.third.id }) { (uId, uTitle, ls) ->
                        TeacherLessonQuickCard(uTitle, ls,
                            { viewModel.updateLessonExecution(activePlan.id, uId, ls.id, LessonExecutionStatus.COMPLETED, teacherNotes = ls.teacherNotes, includedInExam = ls.includedInExam, examTitle = ls.examTitle) },
                            { viewModel.updateLessonExecution(activePlan.id, uId, ls.id, LessonExecutionStatus.IN_PROGRESS, teacherNotes = ls.teacherNotes, includedInExam = ls.includedInExam, examTitle = ls.examTitle) },
                            { lessonModalTarget = uId to ls }
                        )
                    }
                }
            } else {
                activePlan.units.sortedBy { it.orderIndex }.forEach { unit ->
                    item(key = "un_${unit.id}") {
                        val uDone = unit.lessons.count { it.status == LessonExecutionStatus.COMPLETED }
                        Surface(color = ScEmeraldSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(unit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = ScEmeraldDark, modifier = Modifier.weight(1f))
                                Text("$uDone / ${unit.lessons.size}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ScEmerald)
                            }
                        }
                    }
                    items(unit.lessons.sortedBy { it.orderIndex }, key = { it.id }) { ls ->
                        TeacherLessonQuickCard("", ls,
                            { viewModel.updateLessonExecution(activePlan.id, unit.id, ls.id, LessonExecutionStatus.COMPLETED, teacherNotes = ls.teacherNotes, includedInExam = ls.includedInExam, examTitle = ls.examTitle) },
                            { viewModel.updateLessonExecution(activePlan.id, unit.id, ls.id, LessonExecutionStatus.IN_PROGRESS, teacherNotes = ls.teacherNotes, includedInExam = ls.includedInExam, examTitle = ls.examTitle) },
                            { lessonModalTarget = unit.id to ls }
                        )
                    }
                }
            }
        }
    }
    if (activePlan != null && lessonModalTarget != null) {
        val (uId, ls) = lessonModalTarget!!
        TeacherLessonDetailDialog(ls, { lessonModalTarget = null }) { st, reason, actDate, planDate, notes, inExam, exTitle ->
            viewModel.updateLessonExecution(activePlan.id, uId, ls.id, st, reason, actDate, planDate, notes, inExam, exTitle); lessonModalTarget = null
        }
    }
    if (activePlan != null && rescheduleModal) {
        ReschedulePlanDialog(activePlan, { rescheduleModal = false }) { p, st, en, ex -> viewModel.regeneratePlanSchedule(activePlan.id, p, st, en, ex); rescheduleModal = false }
    }
    if (activePlan != null && showAudit) CurriculumAuditLogDialog(activePlan) { showAudit = false }
}

@Composable
private fun TeacherLessonQuickCard(
    unitTitle: String, lesson: SmartCurriculumLesson,
    onMarkCompleted: () -> Unit, onMarkInProgress: () -> Unit, onOpenDetails: () -> Unit
) {
    val statusColor = when (lesson.status) {
        LessonExecutionStatus.COMPLETED -> ScEmerald
        LessonExecutionStatus.IN_PROGRESS -> ScBlue
        LessonExecutionStatus.POSTPONED -> ScDanger
        LessonExecutionStatus.UPCOMING -> Color(0xFF64748B)
    }
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f))) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (unitTitle.isNotBlank()) Text(unitTitle, style = MaterialTheme.typography.labelSmall, color = ScEmerald)
                    Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("أسبوع ${lesson.weekNumber} • المقرر: ${lesson.plannedStartDate.ifBlank { "غير محدد" }} • ${lesson.estimatedPeriods} حصة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = statusColor.copy(alpha = 0.13f), shape = RoundedCornerShape(50)) {
                    Text(lesson.status.arabicLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            if (lesson.status == LessonExecutionStatus.POSTPONED && lesson.postponeReason.isNotBlank()) {
                Text("سبب التأجيل: ${lesson.postponeReason}", style = MaterialTheme.typography.labelSmall, color = ScDanger)
            }
            if (lesson.includedInExam) {
                Surface(color = ScGoldSoft, shape = RoundedCornerShape(8.dp)) {
                    Text("داخل في الامتحان: ${lesson.examTitle.ifBlank { "معتمد للامتحان" }}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(onClick = onMarkCompleted, colors = ButtonDefaults.filledTonalButtonColors(containerColor = ScEmeraldSoft, contentColor = ScEmeraldDark), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), modifier = Modifier.weight(1f)) {
                    Text("✓ منجز", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }
                FilledTonalButton(onClick = onMarkInProgress, colors = ButtonDefaults.filledTonalButtonColors(containerColor = ScBlueSoft, contentColor = ScBlue), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), modifier = Modifier.weight(1f)) {
                    Text("▶ جاري", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onOpenDetails, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), modifier = Modifier.weight(1.2f)) {
                    Text("تأجيل / تفاصيل", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeacherLessonDetailDialog(
    lesson: SmartCurriculumLesson, onDismiss: () -> Unit,
    onSave: (LessonExecutionStatus, String, String, String, String, Boolean, String) -> Unit
) {
    var status by remember { mutableStateOf(lesson.status) }
    var postponeReason by remember { mutableStateOf(lesson.postponeReason) }
    var plannedDate by remember { mutableStateOf(lesson.plannedStartDate) }
    var actualDate by remember { mutableStateOf(lesson.actualDate) }
    var notes by remember { mutableStateOf(lesson.teacherNotes) }
    var inExam by remember { mutableStateOf(lesson.includedInExam) }
    var examTitle by remember { mutableStateOf(lesson.examTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحديث تنفيذ الدرس", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = ScEmeraldDark)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LessonExecutionStatus.values().toList()) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.arabicLabel) })
                    }
                }
                if (status == LessonExecutionStatus.POSTPONED) {
                    OutlinedTextField(value = postponeReason, onValueChange = { postponeReason = it }, label = { Text("سبب التأجيل (إجباري) *") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = plannedDate, onValueChange = { plannedDate = it }, label = { Text("الموعد المقرر (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = actualDate, onValueChange = { actualDate = it }, label = { Text("تاريخ التنفيذ الفعلي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات سير المنهج") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("مشمول ضمن مادة الامتحان للطلبة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Switch(checked = inExam, onCheckedChange = { inExam = it })
                }
                if (inExam) {
                    OutlinedTextField(value = examTitle, onValueChange = { examTitle = it }, label = { Text("اسم الامتحان (مثال: الشهر الأول / نصف السنة)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = ScEmerald), onClick = { onSave(status, postponeReason, actualDate, plannedDate, notes, inExam, examTitle) }) { Text("حفظ التحديث") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
