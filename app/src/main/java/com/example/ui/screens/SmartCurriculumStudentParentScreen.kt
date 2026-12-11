package com.example.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.util.SmartCurriculumEngine
import com.example.viewmodel.SchoolViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartCurriculumStudentParentView(viewModel: SchoolViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val allPlans by viewModel.smartCurriculumPlans.collectAsState()
    val allStudents by viewModel.students.collectAsState()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val today = remember { SmartCurriculumEngine.todayIso() }

    val isParent = currentUser?.role == UserRole.PARENT
    val sid = schoolConfig.schoolId

    val linkedChildren = remember(allStudents, currentUser, sid) {
        val u = currentUser ?: return@remember emptyList()
        allStudents.filter { st ->
            st.isActive &&
                (sid.isBlank() || st.id.isNotBlank()) &&
                when (u.role) {
                    UserRole.STUDENT -> st.id == u.linkedStudentId || st.studentUsername.equals(u.username, ignoreCase = true)
                    UserRole.PARENT -> st.id == u.linkedStudentId ||
                        st.parentUsername.equals(u.username, ignoreCase = true) ||
                        (u.phone.isNotBlank() && st.parentPhone.trim() == u.phone.trim())
                    else -> false
                }
        }
    }

    var selectedChildId by remember(linkedChildren) { mutableStateOf(linkedChildren.firstOrNull()?.id.orEmpty()) }
    val activeChild = linkedChildren.firstOrNull { it.id == selectedChildId } ?: linkedChildren.firstOrNull()
    val targetGrade = activeChild?.gradeClass?.ifBlank { currentUser?.gradeClass.orEmpty() } ?: currentUser?.gradeClass.orEmpty()
    val targetSection = activeChild?.sectionName?.ifBlank { currentUser?.sectionName.orEmpty() } ?: currentUser?.sectionName.orEmpty()

    // Read-only approved plans for this student/child grade & section
    val scopedPlans = remember(allPlans, targetGrade, targetSection) {
        allPlans.filter { p ->
            p.approvalStatus == CurriculumApprovalStatus.APPROVED &&
                (targetGrade.isBlank() || p.gradeClass == targetGrade) &&
                (p.sectionName == "الكل" || p.sectionName.isBlank() || targetSection.isBlank() || p.sectionName == targetSection)
        }
    }

    var selectedPlanId by remember(scopedPlans) { mutableStateOf(scopedPlans.firstOrNull()?.id.orEmpty()) }
    val activePlan = scopedPlans.firstOrNull { it.id == selectedPlanId } ?: scopedPlans.firstOrNull()
    var lessonFilter by remember { mutableStateOf("الكل") } // الكل / المنجزة / القادمة / الامتحان

    val delayedSubjects = remember(scopedPlans, today) { scopedPlans.filter { it.isDelayedAsOf(today) } }
    val totalExamTopics = remember(scopedPlans) { scopedPlans.sumOf { p -> p.allLessons.count { it.includedInExam } } }
    val overallPercent = if (scopedPlans.isEmpty()) 0 else scopedPlans.sumOf { it.completionPercent } / scopedPlans.size

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp)
    ) {
        // Header Banner
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = ScEmeraldDark)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        text = if (isParent) "متابعة الخطة الدراسية للأبناء" else "خطتي الدراسية",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = if (isParent)
                            "الطالب: ${activeChild?.studentName ?: "غير محدد"} • $targetGrade (${targetSection.ifBlank { "الكل" }})"
                        else
                            "$targetGrade (${targetSection.ifBlank { "الكل" }}) • متابعة الدروس والمواد الداخلة بالامتحان",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA7F3D0)
                    )
                    if (isParent && linkedChildren.size > 1) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(linkedChildren, key = { it.id }) { child ->
                                val sel = child.id == activeChild?.id
                                Surface(
                                    color = if (sel) Color.White else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.clickable { selectedChildId = child.id }
                                ) {
                                    Text(
                                        "${child.studentName} (${child.gradeClass})",
                                        color = if (sel) ScEmeraldDark else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Parent Delay Warning Banner
        if (isParent && delayedSubjects.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ScDangerSoft), border = BorderStroke(1.2.dp, ScDanger.copy(alpha = 0.45f))) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.NotificationsActive, null, tint = ScDanger, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("تنبيه: يوجد تأخر في ${delayedSubjects.size} مادة عن الجدول الزمني", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = ScDanger)
                            Text(delayedSubjects.joinToString(" • ") { "${it.subjectName} (${it.completionPercent}%)" }, style = MaterialTheme.typography.bodySmall, color = Color(0xFF7F1D1D))
                        }
                    }
                }
            }
        }

        // KPI Summary
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScKpiCard("متوسط إنجاز المواد", "$overallPercent%", "${scopedPlans.size} مادة معتمدة", ScEmerald, Icons.Filled.AutoGraph, Modifier.weight(1f))
                ScKpiCard(
                    title = if (isParent) "مواد متأخرة" else "مواضيع الامتحانات",
                    value = if (isParent) "${delayedSubjects.size}" else "$totalExamTopics",
                    subtitle = if (isParent) "مقارنة بالخطة السنوية" else "معتمدة من المعلمين",
                    accent = if (isParent && delayedSubjects.isNotEmpty()) ScDanger else ScGold,
                    icon = if (isParent) Icons.Filled.Warning else Icons.Filled.Quiz,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (scopedPlans.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ScEmeraldSoft)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.MenuBook, null, tint = ScEmerald, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("لم تُعتمد خطة دراسية لهذا الصف بعد", fontWeight = FontWeight.Bold, color = ScEmeraldDark)
                        Text("ستظهر المواد والوحدات والدروس هنا تلقائياً فور اعتمادها من إدارة المدرسة.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = Color(0xFF475569))
                    }
                }
            }
        } else {
            // Subject Overview Selector Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المواد الدراسية ونسب الإنجاز", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = ScEmeraldDark)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(scopedPlans, key = { it.id }) { p ->
                            val sel = p.id == activePlan?.id
                            val delayed = p.isDelayedAsOf(today)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = if (sel) ScEmeraldSoft else MaterialTheme.colorScheme.surface),
                                border = BorderStroke(if (sel) 1.6.dp else 1.dp, if (delayed) ScDanger else if (sel) ScEmerald else Color(0xFFCBD5E1)),
                                modifier = Modifier.width(156.dp).clickable { selectedPlanId = p.id }
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(p.subjectName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${p.completedLessonsCount} / ${p.totalLessonsCount} درس", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    ScProgressBar(p.completionPercent, if (delayed) ScDanger else ScEmerald)
                                    Text(
                                        text = if (delayed) "${p.completionPercent}% • متأخر" else "${p.completionPercent}% • منتظم",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (delayed) ScDanger else ScEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Subject Details & Read-Only Units/Lessons
            activePlan?.let { plan ->
                item {
                    val expected = plan.expectedPercentAsOf(today)
                    val examLessons = plan.allLessons.filter { it.includedInExam }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ScEmerald.copy(alpha = 0.2f))) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${plan.subjectName} • ${plan.editionLabel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Text("المعلم: ${plan.assignedTeacherName.ifBlank { "الكادر التدريسي" }} • ${plan.weeklyPeriods} حصص أسبوعياً", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(color = ScEmeraldSoft, shape = RoundedCornerShape(50)) {
                                        Text("${plan.completionPercent}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = ScEmeraldDark, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                }
                                ScProgressBar(plan.completionPercent, if (plan.isDelayedAsOf(today)) ScDanger else ScEmerald)
                                Text("الإنجاز الفعلي: ${plan.completionPercent}% • المفترض وفق الخطة اليوم: $expected%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                            }
                        }

                        if (examLessons.isNotEmpty()) {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ScGoldSoft), border = BorderStroke(1.dp, ScGold.copy(alpha = 0.4f))) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("الموضوعات الداخلة في الامتحانات (${examLessons.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF92400E))
                                    examLessons.forEach { ls ->
                                        Text("• ${ls.title} (${ls.examTitle.ifBlank { "الامتحان القادم" }})", style = MaterialTheme.typography.bodySmall, color = Color(0xFF78350F))
                                    }
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("الكل", "المنجزة", "القادمة", "الامتحان")) { f ->
                                FilterChip(selected = lessonFilter == f, onClick = { lessonFilter = f }, label = { Text(f) })
                            }
                        }
                    }
                }

                plan.units.sortedBy { it.orderIndex }.forEach { unit ->
                    val filteredLessons = unit.lessons.sortedBy { it.orderIndex }.filter { ls ->
                        when (lessonFilter) {
                            "المنجزة" -> ls.status == LessonExecutionStatus.COMPLETED
                            "القادمة" -> ls.status == LessonExecutionStatus.UPCOMING || ls.status == LessonExecutionStatus.IN_PROGRESS
                            "الامتحان" -> ls.includedInExam
                            else -> true
                        }
                    }
                    if (filteredLessons.isNotEmpty()) {
                        item(key = "sp_u_${unit.id}") {
                            Surface(color = ScEmeraldSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(unit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = ScEmeraldDark, modifier = Modifier.weight(1f))
                                    Text("${unit.lessons.count { it.status == LessonExecutionStatus.COMPLETED }}/${unit.lessons.size}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ScEmerald)
                                }
                            }
                        }
                        items(filteredLessons, key = { it.id }) { ls ->
                            ReadOnlyStudentLessonCard(ls)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyStudentLessonCard(lesson: SmartCurriculumLesson) {
    val (color, icon) = when (lesson.status) {
        LessonExecutionStatus.COMPLETED -> ScEmerald to Icons.Filled.CheckCircle
        LessonExecutionStatus.IN_PROGRESS -> ScBlue to Icons.Filled.PlayCircle
        LessonExecutionStatus.POSTPONED -> ScDanger to Icons.Filled.Schedule
        LessonExecutionStatus.UPCOMING -> Color(0xFF64748B) to Icons.Filled.RadioButtonUnchecked
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "الأسبوع ${lesson.weekNumber}" + (if (lesson.startPage > 0) " • ${lesson.pageRangeLabel}" else "") + " • الموعد: ${lesson.plannedStartDate.ifBlank { "قريباً" }}" +
                        if (lesson.actualDate.isNotBlank()) " • أُنجز: ${lesson.actualDate}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lesson.status == LessonExecutionStatus.POSTPONED && lesson.postponeReason.isNotBlank()) {
                    Text("مؤجل: ${lesson.postponeReason}", style = MaterialTheme.typography.labelSmall, color = ScDanger)
                }
                if (lesson.includedInExam) {
                    Surface(color = ScGoldSoft, shape = RoundedCornerShape(6.dp)) {
                        Text("داخل في الامتحان: ${lesson.examTitle.ifBlank { "الامتحان القادم" }}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                Text(lesson.status.arabicLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
    }
}
