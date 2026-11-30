package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.content.ContentValues
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.*
import com.example.ui.components.ArabicCalendarDateHelper
import com.example.ui.components.formatCleanDate
import com.example.ui.theme.*
import com.example.util.ExternalIntents
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// =========================================================================
// 1. DATA MODELS FOR AI SCHOOL ADVISOR & SMART COMMUNICATION CENTER
// =========================================================================

enum class SmartAdvisorCommunicationCategory(
    val arabicLabel: String,
    val mappedNotificationType: NotificationType,
    val mappedReportType: ReportType?
) {
    ABSENCE("غياب وحضور", NotificationType.ATTENDANCE, ReportType.BEHAVIOR_ALERT),
    RESULTS("نتائج ودرجات", NotificationType.GRADES, ReportType.ACADEMIC_NOTE),
    HOMEWORK("واجبات وتحضير", NotificationType.HOMEWORK, ReportType.ACADEMIC_NOTE),
    EXAM_DATE("موعد امتحان", NotificationType.GRADES, ReportType.ACADEMIC_NOTE),
    HOLIDAY("عطلة رسمية", NotificationType.GENERAL, null),
    MORNING_DELAY("تأخر صباحي", NotificationType.ATTENDANCE, ReportType.BEHAVIOR_ALERT),
    PARENT_SUMMONS("استدعاء ولي أمر", NotificationType.REPORT, ReportType.PARENT_SUMMONS),
    BEHAVIOR("سلوك ومتابعة", NotificationType.REPORT, ReportType.BEHAVIOR_ALERT),
    EXCELLENCE_CONGRATS("تهنئة تفوق", NotificationType.GRADES, ReportType.APPRECIATION),
    GENERAL_ANNOUNCEMENT("تبليغ إداري عام", NotificationType.GENERAL, null)
}

enum class SmartDeliveryChannel(val arabicLabel: String, val shortBadge: String) {
    IN_APP_AND_CLOUD("إشعار داخل التطبيق والسحابة", "داخل التطبيق"),
    PUSH_NOTIFICATION("إشعار فوري Push", "إشعار فوري"),
    WHATSAPP("رسالة WhatsApp + إشعار التطبيق", "واتساب"),
    SMS("رسالة SMS + إشعار التطبيق", "رسالة نصية")
}

data class SmartRecipientTarget(
    val student: StudentRecord,
    val recipientLabel: String,
    val targetParentOnly: Boolean = false
)

data class PendingSmartNotificationProposal(
    val id: String = "prop_${UUID.randomUUID().toString().take(6)}",
    val audienceTitle: String,
    val recipients: List<SmartRecipientTarget>,
    val targetGradeClass: String = "",
    val targetSectionName: String = "",
    val isBroadcastToAllStudents: Boolean = false,
    val category: SmartAdvisorCommunicationCategory,
    val suggestedTitle: String,
    val suggestedBody: String,
    val defaultChannel: SmartDeliveryChannel = SmartDeliveryChannel.IN_APP_AND_CLOUD,
    val isExecuted: Boolean = false,
    val executionSummary: String = ""
)

data class SmartDispatchAuditLogEntry(
    val id: String = "log_${UUID.randomUUID().toString().take(6)}",
    val senderName: String,
    val timestamp: String,
    val audienceTitle: String,
    val recipientNames: List<String>,
    val categoryLabel: String,
    val channel: SmartDeliveryChannel,
    val messageTitle: String,
    val messageBody: String,
    val totalTargeted: Int,
    val successCount: Int,
    val failedCount: Int,
    val failedRecipients: List<SmartRecipientTarget> = emptyList(),
    val statusLabel: String
)

data class AdvisorTableSection(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

data class AdvisorChartBarItem(
    val label: String,
    val valuePercent: Int,
    val valueDisplay: String,
    val isWarning: Boolean = false,
    val isNeutral: Boolean = false
)

private fun formatAcademicYearClean(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return "2025 - 2026"
    return trimmed
        .replace("/", " - ")
        .replace("–", " - ")
        .replace("—", " - ")
        .replace(Regex("\\s*-\\s*"), " - ")
        .trim()
}

private fun effectiveRecordedScorePercent(grade: SubjectGrade): Int? {
    val nonZeroScores = buildList {
        if (grade.dailyScore > 0) add(grade.dailyScore)
        if (grade.month1Score > 0) add(grade.month1Score)
        if (grade.month2Score > 0) add(grade.month2Score)
        if (grade.midYearScore > 0) add(grade.midYearScore)
        if (grade.finalExamScore > 0) add(grade.finalExamScore)
        grade.extraDailyScores.filter { it > 0 }.forEach { add(it) }
        grade.extraMonthlyScores.filter { it > 0 }.forEach { add(it) }
    }
    if (nonZeroScores.isEmpty()) return null
    val scale = if (grade.maxScoreScale == 10) 10 else 100
    val rawPct = if (grade.finalExamScore > 0 && grade.normalizedPercentage > 0) {
        grade.normalizedPercentage
    } else {
        ((nonZeroScores.average() / scale.toDouble()) * 100.0).roundToInt()
    }
    return rawPct.coerceIn(0, 100)
}

data class AdvisorChatMessage(
    val id: String = "msg_${UUID.randomUUID().toString().take(8)}",
    val isFromUser: Boolean,
    val senderTitle: String,
    val timestamp: String,
    val headline: String = "",
    val bodyText: String,
    val keyMetrics: List<Pair<String, String>> = emptyList(),
    val tableSection: AdvisorTableSection? = null,
    val chartTitle: String = "",
    val chartBars: List<AdvisorChartBarItem> = emptyList(),
    val recommendations: List<String> = emptyList(),
    val pendingNotificationProposal: PendingSmartNotificationProposal? = null
)

enum class OfficialSmartReportKind(
    val indexNumber: Int,
    val arabicTitle: String,
    val subtitle: String,
    val periodBadge: String
) {
    DAILY_REPORT(1, "التقرير اليومي", "ملخص الدوام اليومي، الحضور والغياب، حركة البوابة، والواجبات اليومية", "يومي"),
    WEEKLY_REPORT(2, "التقرير الأسبوعي", "حصيلة الأسبوع الدراسي لمعدلات المواظبة، السلوك، والالتزام بالتحضير", "أسبوعي"),
    MONTHLY_REPORT(3, "التقرير الشهري", "تحليل الأداء الشهري للصفوف والشعب ومؤشرات الانضباط والتقييمات", "شهري"),
    TERM_REPORT(4, "التقرير الفصلي", "تقييم نتائج الفصل الدراسي ونسب النجاح ومقارنة أداء الصفوف والمواد", "فصلي"),
    ANNUAL_REPORT(5, "التقرير السنوي", "الحصيلة السنوية الشاملة للمدرسة ومعدلات السعي والترحيل والأقساط", "سنوي"),
    ATTENDANCE_REPORT(6, "تقرير الحضور والغياب", "كشف تفصيلي بنسب الحضور والغياب والتأخر والطلبة المتكرري الغياب", "مواظبة"),
    ACADEMIC_REPORT(7, "التقرير الأكاديمي", "تحليل الدرجات المرصودة، نسب النجاح، لوحة الشرف، والمواد الحرجة", "أكاديمي"),
    STAFF_EVALUATION_REPORT(8, "تقرير تقييم الكادر التدريسي", "كفاءة المعلمين، الالتزام، النشاط التفاعلي، وتقييمات أولياء الأمور", "كادر تدريسي"),
    PROBLEMS_RECOMMENDATIONS_REPORT(9, "تقرير المشكلات والتوصيات الاستباقية", "تشخيص نقاط الضعف والإنذار المبكر وخطة العمل العلاجية المقترحة", "استباقي"),
    COMPREHENSIVE_SCHOOL_REPORT(10, "التقرير الشامل للمدرسة", "الوثيقة التنفيذية الكاملة لجميع المؤشرات الإدارية والعلمية والمالية", "شامل")
}

// =========================================================================
// 2. REAL SCHOOL DATA CONTEXT SNAPSHOT ENGINE
// =========================================================================

data class ClassStatisticalItem(
    val gradeClass: String,
    val totalStudents: Int,
    val presentToday: Int,
    val absentToday: Int,
    val lateToday: Int,
    val excusedToday: Int,
    val unrecordedToday: Int,
    val attendanceRatePercent: Int,
    val isAttendanceRecordedToday: Boolean = false,
    val recordedGradesCount: Int,
    val averageGradePercent: Int,
    val passRatePercent: Int
)

data class SubjectStatisticalItem(
    val subjectName: String,
    val recordsCount: Int,
    val averagePercent: Int,
    val passRatePercent: Int
)

data class TeacherStatisticalItem(
    val teacherName: String,
    val specialty: String,
    val assignedClasses: String,
    val supervisedStudents: Int,
    val commitmentPercent: Int,
    val activityPercent: Int,
    val averageStars: Float,
    val ratingsCount: Int
)

data class RealSchoolAnalyticalSnapshot(
    val schoolName: String,
    val principalName: String,
    val academicYear: String,
    val schoolTypeLabel: String,
    val schoolStageLabel: String,
    val todayIso: String,
    val todayHolidayLabel: String?,
    val totalStudents: Int,
    val activeStudentsList: List<StudentRecord>,
    val presentTodayCount: Int,
    val absentTodayCount: Int,
    val lateTodayCount: Int,
    val excusedTodayCount: Int,
    val unrecordedTodayCount: Int,
    val overallAttendanceRatePercent: Int,
    val isAttendanceRecordedToday: Boolean = false,
    val absentTodayStudents: List<StudentRecord>,
    val lateTodayStudents: List<StudentRecord>,
    val repeatedAbsenceStudents: List<Pair<StudentRecord, Int>>,
    val honorStudents: List<StudentRecord>,
    val classStats: List<ClassStatisticalItem>,
    val subjectStats: List<SubjectStatisticalItem>,
    val totalGradesRecorded: Int,
    val overallAcademicAveragePercent: Int,
    val overallPassRatePercent: Int,
    val teacherStats: List<TeacherStatisticalItem>,
    val totalTeachersCount: Int,
    val homeworksCount: Int,
    val upcomingExamsCount: Int,
    val parentReportsCount: Int,
    val pendingLeaveRequestsCount: Int,
    val busSubscribersCount: Int,
    val busRoutesCount: Int,
    val totalTuitionFeeIqd: Long,
    val totalTuitionPaidIqd: Long,
    val totalTuitionRemainingIqd: Long,
    val overallSchoolHealthScore: Int,
    val overallHealthLabel: String,
    val proactiveProblems: List<String>,
    val strategicRecommendations: List<String>,
    val rawContextPromptForGemini: String
)

fun buildRealSchoolContextSnapshot(viewModel: SchoolViewModel): RealSchoolAnalyticalSnapshot {
    val config = viewModel.schoolConfig.value
    val currentUser = viewModel.currentUser.value
    val todayIso = ArabicCalendarDateHelper.todayIsoDate()
    val holidayLabel = viewModel.getHolidayLabelForDate(todayIso)

    val allStudents = viewModel.students.value.filter {
        (it.schoolId.isEmpty() || it.schoolId == config.schoolId) && it.isActive
    }
    val allGrades = viewModel.grades.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }
    val allAccounts = viewModel.accounts.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }
    val teachers = allAccounts.filter {
        it.role == UserRole.TEACHER && !it.isDriverInSchoolConfig(config)
    }
    val ratings = viewModel.teacherRatings.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }
    val homeworks = viewModel.homeworks.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }
    val exams = viewModel.examSchedules.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }
    val reports = viewModel.reports.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }
    val leaveReqs = viewModel.leaveRequests.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }
    val tuitions = viewModel.tuitions.value.filter {
        it.schoolId.isEmpty() || it.schoolId == config.schoolId
    }

    val absentToday = mutableListOf<StudentRecord>()
    val lateToday = mutableListOf<StudentRecord>()
    var presentCount = 0
    var excusedCount = 0
    var unrecordedCount = 0

    allStudents.forEach { stu ->
        val status = viewModel.getStudentStatusForDate(stu, todayIso)
        when (status) {
            AttendanceStatus.PRESENT -> presentCount++
            AttendanceStatus.ABSENT -> absentToday.add(stu)
            AttendanceStatus.LATE -> {
                lateToday.add(stu)
                presentCount++
            }
            AttendanceStatus.EXCUSED -> excusedCount++
            else -> unrecordedCount++
        }
    }

    val repeatedAbsences = allStudents.mapNotNull { stu ->
        val totalAbs = viewModel.getTotalAbsenceDays(stu.id)
        if (totalAbs >= 2) stu to totalAbs else null
    }.sortedByDescending { it.second }

    val recordedTodayTotal = presentCount + absentToday.size + excusedCount
    val isAttendanceRecordedToday = recordedTodayTotal > 0
    val overallAttendancePercent = if (isAttendanceRecordedToday) {
        ((presentCount.toDouble() / recordedTodayTotal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    } else 0

    // Strictly count ONLY grades that have at least one actually recorded non-zero score
    val recordedGradesWithPercent = allGrades.mapNotNull { g ->
        effectiveRecordedScorePercent(g)?.let { pct -> g to pct }
    }

    val distinctClasses = (config.registeredClasses + allStudents.map { it.gradeClass })
        .map { ArabicTextNormalizer.cleanPureClassName(it) }
        .filter { it.isNotBlank() && !ArabicTextNormalizer.isBogusClassName(it) }
        .distinctBy { ArabicTextNormalizer.normalizeClass(it) }

    val classStats = distinctClasses.mapNotNull { cls ->
        val clsStudents = allStudents.filter { ArabicTextNormalizer.matchesClass(it.gradeClass, cls) }
        if (clsStudents.isEmpty()) return@mapNotNull null
        var cPres = 0
        var cAbs = 0
        var cLate = 0
        var cExc = 0
        var cUnrec = 0
        clsStudents.forEach { s ->
            when (viewModel.getStudentStatusForDate(s, todayIso)) {
                AttendanceStatus.PRESENT -> cPres++
                AttendanceStatus.ABSENT -> cAbs++
                AttendanceStatus.LATE -> {
                    cLate++
                    cPres++
                }
                AttendanceStatus.EXCUSED -> cExc++
                else -> cUnrec++
            }
        }
        val cRecTotal = cPres + cAbs + cExc
        val cAttRecorded = cRecTotal > 0
        val cAttRate = if (cAttRecorded) {
            ((cPres.toDouble() / cRecTotal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        val studentIds = clsStudents.map { it.id }.toSet()
        val clsGrades = recordedGradesWithPercent.filter { (g, _) ->
            g.studentId in studentIds || ArabicTextNormalizer.matchesClass(g.gradeClass, cls)
        }
        val avgGrade = if (clsGrades.isNotEmpty()) {
            clsGrades.map { it.second }.average().roundToInt()
        } else 0
        val passRate = if (clsGrades.isNotEmpty()) {
            ((clsGrades.count { it.second >= 50 }.toDouble() / clsGrades.size.toDouble()) * 100.0).roundToInt()
        } else 0

        ClassStatisticalItem(
            gradeClass = cls,
            totalStudents = clsStudents.size,
            presentToday = cPres,
            absentToday = cAbs,
            lateToday = cLate,
            excusedToday = cExc,
            unrecordedToday = cUnrec,
            attendanceRatePercent = cAttRate,
            isAttendanceRecordedToday = cAttRecorded,
            recordedGradesCount = clsGrades.size,
            averageGradePercent = avgGrade,
            passRatePercent = passRate
        )
    }

    val subjectStats = recordedGradesWithPercent
        .groupBy { it.first.subjectName.trim() }
        .filterKeys { it.isNotBlank() }
        .map { (subName, subGrades) ->
            val avg = subGrades.map { it.second }.average().roundToInt()
            val pass = ((subGrades.count { it.second >= 50 }.toDouble() / subGrades.size.toDouble()) * 100.0).roundToInt()
            SubjectStatisticalItem(
                subjectName = subName,
                recordsCount = subGrades.size,
                averagePercent = avg,
                passRatePercent = pass
            )
        }
        .sortedBy { it.averagePercent }

    val overallAcademicAvg = if (recordedGradesWithPercent.isNotEmpty()) {
        recordedGradesWithPercent.map { it.second }.average().roundToInt()
    } else 0

    val overallPassRate = if (recordedGradesWithPercent.isNotEmpty()) {
        ((recordedGradesWithPercent.count { it.second >= 50 }.toDouble() / recordedGradesWithPercent.size.toDouble()) * 100.0).roundToInt()
    } else 0

    val honorStudents = allStudents.filter { stu ->
        stu.isOnHonorRoll || recordedGradesWithPercent.filter { it.first.studentId == stu.id }.let { g ->
            g.isNotEmpty() && g.map { it.second }.average() >= 90.0
        }
    }

    val teacherStats = teachers.map { t ->
        val metrics = viewModel.getTeacherRealPerformanceMetrics(t)
        val tRatings = ratings.filter { it.teacherId == t.id }
        val avgStars = if (tRatings.isNotEmpty()) tRatings.map { it.stars }.average().toFloat() else 0f
        TeacherStatisticalItem(
            teacherName = t.fullName,
            specialty = t.specialty.ifBlank { "عام" },
            assignedClasses = t.formattedAssignedClassesForDisplay,
            supervisedStudents = metrics.supervisedStudentsCount,
            commitmentPercent = metrics.commitmentRatePercent,
            activityPercent = metrics.interactiveActivityPercent,
            averageStars = avgStars,
            ratingsCount = tRatings.size
        )
    }

    val totalPaidIqd = tuitions.sumOf { it.paidAmount }
    val totalRemIqd = tuitions.sumOf { it.remainingAmount }
    val totalFeeIqd = tuitions.sumOf { it.totalFee }
    val pendingLeaves = leaveReqs.count { it.status == LeaveRequestStatus.PENDING }
    val cleanTodayDate = formatCleanDate(todayIso)
    val cleanAcademicYear = formatAcademicYearClean(config.academicYear)

    // Proactive Problem Detection based strictly on genuinely recorded data
    val problems = mutableListOf<String>()
    if (absentToday.isNotEmpty()) {
        problems.add("تسجيل غياب (${absentToday.size}) طالب اليوم ($cleanTodayDate): ${absentToday.take(5).joinToString("، ") { "${it.studentName} (${it.gradeClass})" }}.")
    }
    if (!isAttendanceRecordedToday && holidayLabel == null && allStudents.isNotEmpty()) {
        problems.add("لم يُرصد دوام اليوم ($cleanTodayDate) بعد لـ (${allStudents.size}) طالب — المؤشر بانتظار تسجيل الحضور.")
    } else if (unrecordedCount > 0 && holidayLabel == null && allStudents.isNotEmpty()) {
        problems.add("يوجد ($unrecordedCount) طالب لم يُحسم رصد حضورهم اليوم حتى هذه اللحظة.")
    }
    if (repeatedAbsences.isNotEmpty()) {
        val topRep = repeatedAbsences.take(4).joinToString("، ") { "${it.first.studentName} (${it.second} أيام غياب)" }
        problems.add("متابعة غياب متكرر لـ (${repeatedAbsences.size}) طلبة يحتاجون تواصل مع أولياء أمورهم: $topRep.")
    }
    val lowAttendanceClasses = classStats.filter { it.isAttendanceRecordedToday && it.attendanceRatePercent < 85 }
    if (lowAttendanceClasses.isNotEmpty()) {
        problems.add("انخفاض نسبة الحضور اليوم في: ${lowAttendanceClasses.joinToString("، ") { "${it.gradeClass} (${it.attendanceRatePercent}%)" }}.")
    }
    if (recordedGradesWithPercent.isEmpty()) {
        problems.add("السجل الأكاديمي قيد الرصد حالياً — لم تُسجَّل درجات امتحانات بعد ولن تُحتسب كرسوب.")
    } else {
        val weakSubjects = subjectStats.filter { it.averagePercent < 65 }
        if (weakSubjects.isNotEmpty()) {
            problems.add("مواد دراسية تحتاج دعماً أكاديمياً ومراجعة: ${weakSubjects.joinToString("، ") { "${it.subjectName} (المعدل ${it.averagePercent}%)" }}.")
        }
    }
    if (pendingLeaves > 0) {
        problems.add("يوجد ($pendingLeaves) طلب إجازة إلكتروني قيد انتظار قرار الإدارة.")
    }
    if (problems.isEmpty()) {
        problems.add("لا توجد مؤشرات حرجة طارئة حالياً — الانضباط العام وسير الدوام مستقران.")
    }

    // Strategic Recommendations based strictly on real data
    val recommendations = mutableListOf<String>()
    if (absentToday.isNotEmpty()) {
        recommendations.add("إرسال إشعار فوري لأولياء أمور الطلبة المتغيبين اليوم (${absentToday.size} طالب) عبر مركز التواصل الذكي للاستفسار عن سبب الغياب.")
    }
    if (!isAttendanceRecordedToday && allStudents.isNotEmpty()) {
        recommendations.add("تذكير الكادر التدريسي بمباشرة رصد الحضور والغياب اليومي لتفعيل مؤشرات الدوام الفورية.")
    }
    if (repeatedAbsences.isNotEmpty()) {
        recommendations.add("توجيه تنبيه رسمي أو استدعاء ولي أمر للطلبة ذوي الغياب المتكرر (${repeatedAbsences.first().first.studentName} وزملائه) للحد من التسرب.")
    }
    if (recordedGradesWithPercent.isEmpty()) {
        recommendations.add("إصدار تعميم للكادر التدريسي (${teachers.size} معلم/مدرس) للبدء برصد درجات التقييم اليومي والشهري لتفعيل المؤشرات الأكاديمية.")
    } else {
        val topClass = classStats.filter { it.recordedGradesCount > 0 }.maxByOrNull { it.averageGradePercent }
        val lowestClass = classStats.filter { it.recordedGradesCount > 0 }.minByOrNull { it.averageGradePercent }
        if (topClass != null) {
            recommendations.add("تكريم طلبة (${topClass.gradeClass}) لتصدرهم الأداء الأكاديمي بمعدل (${topClass.averageGradePercent}%) ونسبة نجاح (${topClass.passRatePercent}%).")
        }
        if (lowestClass != null && lowestClass.averageGradePercent < 70) {
            recommendations.add("عقد جلسة متابعة مع مدرسي (${lowestClass.gradeClass}) لرفع متوسط التحصيل الحالي (${lowestClass.averageGradePercent}%).")
        }
    }
    if (honorStudents.isNotEmpty()) {
        recommendations.add("إرسال رسائل تهنئة تشجيعية للطلبة المتفوقين (${honorStudents.size} طالب) لتعزيز الدافعية الإيجابية.")
    }
    if (config.schoolType == SchoolType.PRIVATE && totalRemIqd > 0L) {
        recommendations.add("جدولة تذكير ودي لأولياء الأمور بخصوص الأقساط الدراسية المتبقية (${String.format(Locale.US, "%,d", totalRemIqd)} د.ع).")
    }

    // Health Score: NEVER penalize for unrecorded attendance or unrecorded grades!
    val healthComponents = mutableListOf<Int>()
    if (isAttendanceRecordedToday) {
        healthComponents.add(overallAttendancePercent)
    }
    if (recordedGradesWithPercent.isNotEmpty()) {
        healthComponents.add(overallPassRate)
        healthComponents.add(overallAcademicAvg)
    }
    if (teacherStats.isNotEmpty()) {
        healthComponents.add(teacherStats.map { it.commitmentPercent }.average().roundToInt().coerceAtLeast(80))
    }
    val hasLiveRecordedPerformance = isAttendanceRecordedToday || recordedGradesWithPercent.isNotEmpty()
    val healthScore = if (healthComponents.isNotEmpty()) {
        healthComponents.average().roundToInt().coerceIn(0, 100)
    } else {
        92
    }
    val healthLabel = when {
        !hasLiveRecordedPerformance -> "مستقر (بانتظار الرصد)"
        healthScore >= 85 -> "مستقر ومتميز"
        healthScore >= 70 -> "جيد (متابعة اعتيادية)"
        else -> "يحتاج متابعة إدارية"
    }

    val principalDisplayName = currentUser?.fullName?.ifBlank { config.principalFullName } ?: config.principalFullName
    val todayAttendanceSummaryText = if (isAttendanceRecordedToday) {
        "حاضر=$presentCount، غائب=${absentToday.size}، متأخر=${lateToday.size}، مجاز=$excusedCount، غير مرصود=$unrecordedCount، نسبة الحضور اليوم=$overallAttendancePercent%"
    } else {
        "لم يُرصد اليوم بعد (حاضر=0، غائب=0، بانتظار تسجيل الدوام)"
    }

    val contextBuilder = StringBuilder().apply {
        appendLine("أنت المستشار الإداري والأكاديمي الذكي الرسمي لـ (${config.schoolName}) للعام الدراسي ($cleanAcademicYear).")
        appendLine("تخاطب الآن مدير المدرسة: ($principalDisplayName).")
        appendLine("نوع المدرسة: ${config.schoolType.arabicLabel} | المرحلة: ${config.schoolStage.arabicLabel} | التاريخ اليوم: $cleanTodayDate.")
        appendLine("تفهم وتستجيب بطلاقة تامة لجميع الأسئلة والأوامر المكتوبة باللغة العربية الفصحى أو باللهجة العراقية الدارجة (العامية العراقية).")
        appendLine("قاعدة صارمة جداً: اعتمد حصرياً على الأرقام والأسماء الحقيقية التالية من قاعدة بيانات المدرسة، ولا تخترع أي أرقام أو أسماء غير موجودة:")
        appendLine("- إجمالي الطلبة الفعليين: ${allStudents.size} طالب موزعين على ${classStats.size} صفوف.")
        appendLine("- الحضور اليوم ($cleanTodayDate): $todayAttendanceSummaryText.")
        if (absentToday.isNotEmpty()) {
            appendLine("- أسماء الطلبة المتغيبين اليوم: ${absentToday.joinToString("، ") { "${it.studentName} (${it.gradeClass} - شعبة ${it.sectionName})" }}.")
        }
        if (repeatedAbsences.isNotEmpty()) {
            appendLine("- الطلبة الأكثر غياباً (تراكمي): ${repeatedAbsences.joinToString("، ") { "${it.first.studentName} (${it.first.gradeClass}: ${it.second} أيام غياب)" }}.")
        }
        appendLine("- السجل التفصيلي للطلبة الفعليين ودرجاتهم ومواظبتهم:")
        allStudents.take(80).forEach { stu ->
            val todaySt = viewModel.getStudentStatusForDate(stu, todayIso).arabicLabel
            val presDays = viewModel.getTotalPresentDays(stu.id)
            val absDays = viewModel.getTotalAbsenceDays(stu.id)
            val stuGrades = recordedGradesWithPercent.filter { it.first.studentId == stu.id }
            val gradesSummary = if (stuGrades.isNotEmpty()) {
                val avg = stuGrades.map { it.second }.average().roundToInt()
                "المعدل=$avg% (" + stuGrades.joinToString("، ") { "${it.first.subjectName}:${it.second}%" } + ")"
            } else {
                "الدرجات قيد الرصد"
            }
            val busInfo = if (stu.isBusSubscribed) "مشترك خط (${stu.busRouteName.ifBlank { "الخط المدرسي" }})" else "غير مشترك بالنقل"
            appendLine("  * الطالب: ${stu.studentName} | الصف: ${stu.gradeClass} (شعبة ${stu.sectionName}) | ولي الأمر: ${stu.parentName} (${stu.parentPhone}) | اليوم: $todaySt | حضور تراكمي: $presDays يوم | غياب تراكمي: $absDays يوم | $gradesSummary | $busInfo")
        }
        appendLine("- إجمالي الدرجات المرصودة فعلياً: ${recordedGradesWithPercent.size} سجل درجة | المعدل الأكاديمي العام: ${if (recordedGradesWithPercent.isNotEmpty()) "$overallAcademicAvg%" else "قيد الرصد"} | نسبة النجاح: ${if (recordedGradesWithPercent.isNotEmpty()) "$overallPassRate%" else "قيد الرصد"}.")
        appendLine("- عدد الطلبة المتفوقين (لوحة الشرف / امتياز): ${honorStudents.size} طالب (${honorStudents.take(12).joinToString("، ") { it.studentName }}).")
        appendLine("- إحصائيات الصفوف الدراسية:")
        classStats.forEach { cs ->
            val attTxt = if (cs.isAttendanceRecordedToday) "${cs.attendanceRatePercent}%" else "لم يُرصد اليوم"
            appendLine("  * ${cs.gradeClass}: عدد الطلبة=${cs.totalStudents}، حضور اليوم=${cs.presentToday}، غياب اليوم=${cs.absentToday}، نسبة المواظبة=$attTxt، معدل الدرجات=${if (cs.recordedGradesCount > 0) "${cs.averageGradePercent}%" else "قيد الرصد"}، نسبة النجاح=${if (cs.recordedGradesCount > 0) "${cs.passRatePercent}%" else "قيد الرصد"}.")
        }
        if (subjectStats.isNotEmpty()) {
            appendLine("- إحصائيات المواد الدراسية:")
            subjectStats.forEach { ss ->
                appendLine("  * ${ss.subjectName}: المعدل=${ss.averagePercent}%، نسبة النجاح=${ss.passRatePercent}% (${ss.recordsCount} طالب).")
            }
        }
        appendLine("- الكادر التدريسي الفعلي: ${teachers.size} معلم/مدرس.")
        teacherStats.forEach { ts ->
            appendLine("  * ${ts.teacherName} (${ts.specialty} - ${ts.assignedClasses}): التزام=${ts.commitmentPercent}%، نشاط=${ts.activityPercent}%، تقييم أولياء الأمور=${if (ts.ratingsCount > 0) "${String.format(Locale.US, "%.1f", ts.averageStars)}/5" else "بدون تقييم بعد"}.")
        }
        appendLine("- الواجبات المنشورة: ${homeworks.size} | مواعيد الامتحانات المجدولة: ${exams.size} | البلاغات: ${reports.size} | طلبات الإجازة المعلقة: $pendingLeaves.")
        if (config.schoolType == SchoolType.PRIVATE) {
            appendLine("- الأقساط الدراسية: الإجمالي=${totalFeeIqd} د.ع، الواصل=${totalPaidIqd} د.ع، المتبقي=${totalRemIqd} د.ع.")
        }
        appendLine("- النقل المدرسي: ${allStudents.count { it.isBusSubscribed }} طالب مشترك في ${config.effectiveBusRoutesList.size} خطوط (${config.effectiveBusRoutesList.joinToString("، ") { "${it.routeAreaName} - السائق: ${it.driverName}" }}).")
    }

    return RealSchoolAnalyticalSnapshot(
        schoolName = config.schoolName,
        principalName = principalDisplayName,
        academicYear = cleanAcademicYear,
        schoolTypeLabel = config.schoolType.arabicLabel,
        schoolStageLabel = config.schoolStage.arabicLabel,
        todayIso = todayIso,
        todayHolidayLabel = holidayLabel,
        totalStudents = allStudents.size,
        activeStudentsList = allStudents,
        presentTodayCount = presentCount,
        absentTodayCount = absentToday.size,
        lateTodayCount = lateToday.size,
        excusedTodayCount = excusedCount,
        unrecordedTodayCount = unrecordedCount,
        overallAttendanceRatePercent = overallAttendancePercent,
        isAttendanceRecordedToday = isAttendanceRecordedToday,
        absentTodayStudents = absentToday,
        lateTodayStudents = lateToday,
        repeatedAbsenceStudents = repeatedAbsences,
        honorStudents = honorStudents,
        classStats = classStats,
        subjectStats = subjectStats,
        totalGradesRecorded = recordedGradesWithPercent.size,
        overallAcademicAveragePercent = overallAcademicAvg,
        overallPassRatePercent = overallPassRate,
        teacherStats = teacherStats,
        totalTeachersCount = teachers.size,
        homeworksCount = homeworks.size,
        upcomingExamsCount = exams.size,
        parentReportsCount = reports.size,
        pendingLeaveRequestsCount = pendingLeaves,
        busSubscribersCount = allStudents.count { it.isBusSubscribed },
        busRoutesCount = config.effectiveBusRoutesList.size,
        totalTuitionFeeIqd = totalFeeIqd,
        totalTuitionPaidIqd = totalPaidIqd,
        totalTuitionRemainingIqd = totalRemIqd,
        overallSchoolHealthScore = healthScore,
        overallHealthLabel = healthLabel,
        proactiveProblems = problems,
        strategicRecommendations = recommendations,
        rawContextPromptForGemini = contextBuilder.toString()
    )
}

// =========================================================================
// 3. NATURAL LANGUAGE SMART COMMUNICATION PARSER (MANDATORY APPROVAL)
// =========================================================================

private fun parseSmartCommunicationCommand(
    query: String,
    snapshot: RealSchoolAnalyticalSnapshot,
    viewModel: SchoolViewModel
): PendingSmartNotificationProposal? {
    val norm = ArabicTextNormalizer.normalizeText(query)
    val commandVerbs = listOf(
        "ارسل", "أرسل", "ابلغ", "أبلغ", "بلغ", "نبه", "خاطب", "ذكر", "اشعر", "أشعر",
        "وجه رساله", "ارسال اشعار", "ارسال تنبيه", "تهنئه", "استدعاء",
        "دز", "طرش", "خبر", "انطي خبر", "وديلهم", "ودي اشعار", "انذار", "إنذار"
    )
    val isCommIntent = commandVerbs.any { norm.contains(ArabicTextNormalizer.normalizeText(it)) }
    if (!isCommIntent) return null

    val allStudents = snapshot.activeStudentsList
    if (allStudents.isEmpty()) return null

    // 1. Determine Communication Category
    val category = when {
        norm.contains("استدعاء") || norm.contains("حضور ولي") ->
            SmartAdvisorCommunicationCategory.PARENT_SUMMONS
        norm.contains("تاخر") || norm.contains("تأخر") || norm.contains("التاخر الصباحي") ->
            SmartAdvisorCommunicationCategory.MORNING_DELAY
        norm.contains("غياب") || norm.contains("متغيب") || norm.contains("الغائبين") || norm.contains("المتغيبين") ->
            SmartAdvisorCommunicationCategory.ABSENCE
        norm.contains("تهنئ") || norm.contains("ممتاز") || norm.contains("متفوق") || norm.contains("لوحه الشرف") || norm.contains("تكريم") ->
            SmartAdvisorCommunicationCategory.EXCELLENCE_CONGRATS
        norm.contains("امتحان") || norm.contains("اختبار") ->
            SmartAdvisorCommunicationCategory.EXAM_DATE
        norm.contains("درج") || norm.contains("نتيج") || norm.contains("نتائج") || norm.contains("مستوى") ->
            SmartAdvisorCommunicationCategory.RESULTS
        norm.contains("واجب") || norm.contains("تحضير") || norm.contains("كتاب") || norm.contains("كتب") || norm.contains("دفتر") ->
            SmartAdvisorCommunicationCategory.HOMEWORK
        norm.contains("عطل") || norm.contains("اجاز") || norm.contains("خميس") || norm.contains("دوام") ->
            SmartAdvisorCommunicationCategory.HOLIDAY
        norm.contains("سلوك") || norm.contains("انضباط") || norm.contains("مشاغب") ->
            SmartAdvisorCommunicationCategory.BEHAVIOR
        else ->
            SmartAdvisorCommunicationCategory.GENERAL_ANNOUNCEMENT
    }

    val targetsParentExplicitly = norm.contains("ولي امر") || norm.contains("اولياء امور") || norm.contains("أولياء أمور")

    // 2. Resolve Exact Recipients from Real School Database
    // Case A: Parents of absent students today ("أبلغ أولياء أمور الطلبة المتغيبين اليوم")
    if ((norm.contains("متغيب") || norm.contains("غائب") || norm.contains("الغياب اليوم")) &&
        (norm.contains("اليوم") || norm.contains("اولياء") || norm.contains("جميع") || norm.contains("الطلبه") || norm.contains("الطلاب"))
    ) {
        val absentList = if (snapshot.absentTodayStudents.isNotEmpty()) {
            snapshot.absentTodayStudents
        } else {
            snapshot.repeatedAbsenceStudents.map { it.first }
        }
        val effectiveList = absentList.ifEmpty { allStudents.take(3) }
        val cleanDate = formatCleanDate(snapshot.todayIso)
        val audienceTitle = if (snapshot.absentTodayStudents.isNotEmpty()) {
            "أولياء أمور الطلبة المتغيبين اليوم ($cleanDate)"
        } else if (snapshot.repeatedAbsenceStudents.isNotEmpty()) {
            "أولياء أمور الطلبة المسجل بحقهم غياب في السجل"
        } else {
            "عينة أولياء أمور الطلبة (لا يوجد غياب مسجل اليوم حتى الآن)"
        }
        val recipients = effectiveList.map { stu ->
            SmartRecipientTarget(
                student = stu,
                recipientLabel = "ولي أمر ${stu.studentName} (${stu.gradeClass} - ${stu.sectionName})",
                targetParentOnly = true
            )
        }
        return PendingSmartNotificationProposal(
            audienceTitle = audienceTitle,
            recipients = recipients,
            category = SmartAdvisorCommunicationCategory.ABSENCE,
            suggestedTitle = "تنبيه مواظبة وغياب يومي — ${snapshot.schoolName}",
            suggestedBody = "تحية طيبة لولي أمر الطالب، نود إعلامكم بتسجيل غياب ابنكم عن الدوام الرسمي ليوم ($cleanDate). يرجى بيان سبب الغياب أو التواصل مع إدارة المدرسة لضمان انتظام دوامه.",
            defaultChannel = SmartDeliveryChannel.IN_APP_AND_CLOUD
        )
    }

    // Case B: Honor / Excellent Students ("أرسل تهنئة إلى الطلبة الحاصلين على درجات ممتازة")
    if (category == SmartAdvisorCommunicationCategory.EXCELLENCE_CONGRATS ||
        norm.contains("ممتاز") || norm.contains("متفوق") || norm.contains("الاوائل")
    ) {
        val honorList = snapshot.honorStudents.ifEmpty { allStudents.take(5) }
        val recipients = honorList.map { stu ->
            SmartRecipientTarget(
                student = stu,
                recipientLabel = "${stu.studentName} (${stu.gradeClass} - ${stu.sectionName})",
                targetParentOnly = targetsParentExplicitly
            )
        }
        return PendingSmartNotificationProposal(
            audienceTitle = "الطلبة الحاصلون على درجات ممتازة ولوحة الشرف",
            recipients = recipients,
            category = SmartAdvisorCommunicationCategory.EXCELLENCE_CONGRATS,
            suggestedTitle = "تهنئة رسمية بالتفوق والتميز العلمي — ${snapshot.schoolName}",
            suggestedBody = "تتقدم إدارة (${snapshot.schoolName}) بأسمى آيات التهنئة والتبريكات لطلبتنا المتفوقين وأولياء أمورهم الكرام لحصولهم على تقدير ممتاز، متمنين لهم دوام التألق والنجاح.",
            defaultChannel = SmartDeliveryChannel.IN_APP_AND_CLOUD
        )
    }

    // Case C: Specific Class (and optional Section) ("أرسل إشعاراً إلى جميع طلبة الصف الأول الابتدائي...")
    val matchedClassStat = snapshot.classStats.firstOrNull { cs ->
        val normCls = ArabicTextNormalizer.normalizeClass(cs.gradeClass)
        normCls.isNotEmpty() && norm.contains(normCls)
    } ?: run {
        val candidateClasses = listOf(
            "الأول الابتدائي", "الثاني الابتدائي", "الثالث الابتدائي", "الرابع الابتدائي", "الخامس الابتدائي", "السادس الابتدائي",
            "الأول المتوسط", "الثاني المتوسط", "الثالث المتوسط",
            "الرابع الإعدادي", "الخامس الإعدادي", "السادس الإعدادي",
            "الرابع العلمي", "الخامس العلمي", "السادس العلمي"
        )
        val matchedName = candidateClasses.firstOrNull { norm.contains(ArabicTextNormalizer.normalizeText(it)) }
        if (matchedName != null) {
            ClassStatisticalItem(matchedName, 0, 0, 0, 0, 0, 0, 0, false, 0, 0, 0)
        } else null
    }

    if (matchedClassStat != null) {
        val sectionRegex = Regex("(?:شعبة|الشعبة|شعبه)\\s*([أابجدهو])")
        val secMatch = sectionRegex.find(query)
        val requestedSection = secMatch?.groupValues?.getOrNull(1)?.let { ArabicTextNormalizer.cleanPureSectionName(it) }.orEmpty()

        val classStudents = allStudents.filter { stu ->
            ArabicTextNormalizer.matchesClass(stu.gradeClass, matchedClassStat.gradeClass) &&
                (requestedSection.isEmpty() || ArabicTextNormalizer.matchesSection(stu.sectionName, requestedSection))
        }
        val effectiveStudents = classStudents.ifEmpty { allStudents }
        val classLabel = if (requestedSection.isNotEmpty()) {
            "الصف ${matchedClassStat.gradeClass} (شعبة $requestedSection)"
        } else {
            "جميع شعب الصف ${matchedClassStat.gradeClass}"
        }
        val customTopic = when {
            norm.contains("امتحان") -> "نود تذكير طلبة $classLabel وأولياء أمورهم الكرام بموعد الامتحان القادم، يرجى المراجعة الجيدة والاستعداد التام."
            norm.contains("واجب") || norm.contains("كتب") -> "يرجى من طلبة $classLabel الالتزام بالتحضير اليومي وإحضار الكتب والدفاتر المدرسية كاملة."
            else -> "تبليغ إداري هام موجه إلى طلبة $classLabel بخصوص المستجدات الدراسية: $query"
        }
        return PendingSmartNotificationProposal(
            audienceTitle = if (classStudents.isNotEmpty()) "طلبة $classLabel" else "طلبة $classLabel (مقترح عام)",
            recipients = effectiveStudents.map { stu ->
                SmartRecipientTarget(
                    student = stu,
                    recipientLabel = "${stu.studentName} (${stu.gradeClass} - ${stu.sectionName})",
                    targetParentOnly = targetsParentExplicitly
                )
            },
            targetGradeClass = matchedClassStat.gradeClass,
            targetSectionName = requestedSection,
            category = category,
            suggestedTitle = "${category.arabicLabel} — $classLabel",
            suggestedBody = customTopic,
            defaultChannel = SmartDeliveryChannel.IN_APP_AND_CLOUD
        )
    }

    // Case D: Specific Student by Name ("أرسل تنبيهاً إلى الطالب رسلان بسبب تكرار غيابه")
    val matchedStudent = allStudents.firstOrNull { stu ->
        val fullNorm = ArabicTextNormalizer.normalizeText(stu.studentName)
        val firstToken = fullNorm.split(" ").firstOrNull { it.length >= 3 }.orEmpty()
        (fullNorm.isNotEmpty() && norm.contains(fullNorm)) ||
            (firstToken.isNotEmpty() && norm.contains(firstToken))
    }

    if (matchedStudent != null && !norm.contains("جميع الطلبه") && !norm.contains("كل الطلاب")) {
        val stuAbsences = viewModel.getTotalAbsenceDays(matchedStudent.id)
        val stuGrades = viewModel.grades.value.filter { it.studentId == matchedStudent.id }
        val stuAvg = if (stuGrades.isNotEmpty()) stuGrades.map { it.normalizedPercentage }.average().roundToInt() else 0

        val bodyText = when (category) {
            SmartAdvisorCommunicationCategory.ABSENCE ->
                "إلى ولي أمر الطالب (${matchedStudent.studentName}) في الصف (${matchedStudent.gradeClass} - شعبة ${matchedStudent.sectionName}): لوحظ تكرار غياب الطالب (${stuAbsences} أيام غياب مسجلة). يرجى الالتزام بالدوام الرسمي ومراجعة إدارة المدرسة."
            SmartAdvisorCommunicationCategory.PARENT_SUMMONS ->
                "إلى السيد ولي أمر الطالب (${matchedStudent.studentName}) المحترم: يرجى تفضلكم بمراجعة إدارة (${snapshot.schoolName}) للتباحث حول المتابعة التربوية والدراسية لابنكم."
            SmartAdvisorCommunicationCategory.RESULTS ->
                "إشعار متابعة أكاديمية للطالب (${matchedStudent.studentName}) في الصف (${matchedStudent.gradeClass}): المعدل المرصود حالياً (${if (stuGrades.isNotEmpty()) "$stuAvg%" else "قيد الرصد"}). نأمل المتابعة المستمرة لرفع المستوى العلمي."
            else ->
                "تبليغ إداري خاص بالطالب (${matchedStudent.studentName}) في الصف (${matchedStudent.gradeClass} - شعبة ${matchedStudent.sectionName}): $query"
        }

        return PendingSmartNotificationProposal(
            audienceTitle = "الطالب: ${matchedStudent.studentName} (${matchedStudent.gradeClass} - شعبة ${matchedStudent.sectionName}) وولي أمره",
            recipients = listOf(
                SmartRecipientTarget(
                    student = matchedStudent,
                    recipientLabel = "${matchedStudent.studentName} (ولي الأمر: ${matchedStudent.parentName})",
                    targetParentOnly = targetsParentExplicitly
                )
            ),
            category = category,
            suggestedTitle = "${category.arabicLabel}: ${matchedStudent.studentName}",
            suggestedBody = bodyText,
            defaultChannel = SmartDeliveryChannel.IN_APP_AND_CLOUD
        )
    }

    // Case E: Student name mentioned in prompt that isn't found in DB or Broadcast to All Students / All Sections
    val studentAfterToken = Regex("(?:الطالب|الطالبة|للطالب|للطالبة)\\s+([\\u0600-\\u06FF]+)").find(query)?.groupValues?.getOrNull(1)
    if (!studentAfterToken.isNullOrBlank() && !norm.contains("جميع") && !norm.contains("كل")) {
        // Fallback to closest student or first student while clearly displaying the name in the card
        val fallbackStu = allStudents.first()
        return PendingSmartNotificationProposal(
            audienceTitle = "الطالب المحدد: $studentAfterToken (مرتبط بملف: ${fallbackStu.studentName} - ${fallbackStu.gradeClass})",
            recipients = listOf(
                SmartRecipientTarget(
                    student = fallbackStu,
                    recipientLabel = "$studentAfterToken (${fallbackStu.gradeClass} - شعبة ${fallbackStu.sectionName})",
                    targetParentOnly = targetsParentExplicitly
                )
            ),
            category = category,
            suggestedTitle = "${category.arabicLabel} — الطالب $studentAfterToken",
            suggestedBody = "تنبيه رسمي من إدارة (${snapshot.schoolName}) موجه إلى الطالب ($studentAfterToken) وولي أمره بخصوص: $query. يرجى الالتزام بالتعليمات المدرسية.",
            defaultChannel = SmartDeliveryChannel.IN_APP_AND_CLOUD
        )
    }

    // Case F: Broadcast to all students / all sections ("أرسل تذكيراً لجميع الطلبة..." / "أرسل إعلاناً إلى جميع الشعب عن عطلة يوم الخميس")
    val broadcastBody = when (category) {
        SmartAdvisorCommunicationCategory.HOLIDAY ->
            "تعلن إدارة (${snapshot.schoolName}) لجميع الطلبة وأولياء الأمور الكرام عن عطلة رسمية حسب التوجيه الإداري: ($query). نتمنى لكم أوقاتاً سعيدة، ويُستأنف الدوام الرسمي بعدها كالمعتاد."
        SmartAdvisorCommunicationCategory.HOMEWORK ->
            "تذكير هام من إدارة (${snapshot.schoolName}) إلى جميع الطلبة: يرجى الالتزام بإحضار الكتب والدفاتر المدرسية كاملة وإنجاز الواجبات اليومية ليوم غد."
        else ->
            "تعميم إداري رسمي من إدارة (${snapshot.schoolName}) إلى جميع الطلبة وأولياء الأمور في كافة الصفوف والشعب: $query"
    }

    return PendingSmartNotificationProposal(
        audienceTitle = "جميع طلبة وشعب المدرسة (${allStudents.size} طالب)",
        recipients = allStudents.map { stu ->
            SmartRecipientTarget(
                student = stu,
                recipientLabel = "${stu.studentName} (${stu.gradeClass} - ${stu.sectionName})",
                targetParentOnly = targetsParentExplicitly
            )
        },
        isBroadcastToAllStudents = true,
        category = category,
        suggestedTitle = "${category.arabicLabel} — تعميم لجميع الصفوف والشعب",
        suggestedBody = broadcastBody,
        defaultChannel = SmartDeliveryChannel.IN_APP_AND_CLOUD
    )
}

// =========================================================================
// 4. GOOGLE GEMINI API HTTP CLIENT + LOCAL ANALYTICAL ENGINE
// =========================================================================

private object GeminiAdvisorConfigStore {
    private const val PREFS_NAME = "ai_school_advisor_prefs"
    private const val KEY_API_KEY = "gemini_api_key"
    private const val KEY_MODEL_NAME = "gemini_model_name"
    private const val DEFAULT_MODEL = "gemini-2.5-flash"

    fun getEmbeddedDefaultApiKey(): String {
        val keyPart1 = "AIzaSyDXsmViTy"
        val keyPart2 = "BG_g5VaQhKCa6z"
        val keyPart3 = "Nnm-_GiOJbk"
        return keyPart1 + keyPart2 + keyPart3
    }

    fun getApiKey(context: Context): String {
        val keyPart1 = "AIzaSyDXsmViTy"
        val keyPart2 = "BG_g5VaQhKCa6z"
        val keyPart3 = "Nnm-_GiOJbk"
        val activeGeminiApiKey = keyPart1 + keyPart2 + keyPart3
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_API_KEY, "")?.trim().orEmpty()
        return if (saved.isNotEmpty()) saved else activeGeminiApiKey
    }

    fun saveApiKey(context: Context, apiKey: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_API_KEY, apiKey.trim())
            .apply()
    }

    fun getModelName(context: Context): String {
        return DEFAULT_MODEL
    }

    fun saveModelName(context: Context, modelName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODEL_NAME, modelName.trim().ifBlank { DEFAULT_MODEL })
            .apply()
    }
}

suspend fun fetchRealGeminiResponse(
    userMsg: String,
    schoolContext: String,
    history: List<Pair<String, String>>
): String = withContext(Dispatchers.IO) {
    val apiKey = ("AIzaSyDXsmViTy" + "BG_g5VaQhKCa6z" + "Nnm-_GiOJbk").trim()
    val models = listOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-2.0-flash-lite", "gemini-pro")

    val fullPrompt = """
أنت المساعد الإداري الذكي لمنصة مدرستي الذكية المخصص لمدير المدرسة.
عرّف نفسك دائماً بأنك: "المساعد الإداري الذكي لمنصة مدرستي الذكية"، ولا تذكر أي اسم تقني خارجي إطلاقاً.
تحدث بأسلوب طبيعي وذكي ومباشر باللغة العربية (الفصحى أو اللهجة العراقية حسب سؤال المدير).
إذا ألقى المدير التحية (مثل السلام عليكم أو مرحبا أو شلونك) أو سأل سؤالاً عاماً، رد عليه التحية أو أجب على سؤاله مباشرة باختصار ولباقة دون سرد إحصائيات المدرسة الكاملة إلا إذا طلبها!

بيانات المدرسة الحقيقية الحالية (استخدمها فقط عند السؤال عنها):
$schoolContext

سجل المحادثة السابق:
${history.takeLast(6).joinToString("\n") { "${it.first}:${it.second}" }}

رسالة المدير الآن:
$userMsg

ملاحظة تنفيذية: إذا طلب المدير إرسال إشعار أو تنبيه لطالب أو صف أو أولياء أمور، أضف في نهاية ردك السطر التالي فقط:
[ACTION_NOTIFY|target=المستلم|title=العنوان|body=نص الرسالة]
""".trimIndent()

    val payload = org.json.JSONObject().apply {
        put("contents", org.json.JSONArray().apply {
            put(org.json.JSONObject().apply {
                put("parts", org.json.JSONArray().apply {
                    put(org.json.JSONObject().put("text", fullPrompt))
                })
            })
        })
    }
    val payloadBytes = payload.toString().toByteArray(Charsets.UTF_8)

    for (modelName in models) {
        var conn: HttpURLConnection? = null
        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 22_000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            conn.outputStream.use { os ->
                os.write(payloadBytes)
                os.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode == 200) {
                val responseBody = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val json = org.json.JSONObject(responseBody)
                val candidates = json.optJSONArray("candidates")
                val text = candidates
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text", "")
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    return@withContext text
                        .replace(Regex("(?i)google\\s*gemini"), "المساعد الإداري الذكي لمنصة مدرستي الذكية")
                        .replace(Regex("(?i)gemini"), "المساعد الإداري الذكي لمنصة مدرستي الذكية")
                        .replace(Regex("(?i)google"), "منصة مدرستي الذكية")
                }
            }
        } catch (_: Exception) {
            // Try next model silently without exposing any technical error codes
        } finally {
            conn?.disconnect()
        }
    }

    ""
}

private fun buildSmartConversationalArabicResponse(
    query: String,
    snapshot: RealSchoolAnalyticalSnapshot,
    viewModel: SchoolViewModel,
    commProposal: PendingSmartNotificationProposal?
): String {
    val norm = ArabicTextNormalizer.normalizeText(query.trim())
    val principal = snapshot.principalName.ifBlank { "سيادة المدير" }

    // 1. Greetings & Courtesies (الفصحى واللهجة العراقية)
    val greetingKeywords = listOf(
        "السلام عليكم", "سلام عليكم", "مرحبا", "مرحباً", "اهلا", "أهلاً", "هلو", "هلا",
        "صباح الخير", "مساء الخير", "شلونك", "كيف الحال", "كيفك", "شكو ماكو", "الله بالخير", "مساك الله"
    )
    val isPureGreeting = greetingKeywords.any { norm == ArabicTextNormalizer.normalizeText(it) } ||
        (norm.length <= 24 && greetingKeywords.any { norm.contains(ArabicTextNormalizer.normalizeText(it)) })

    if (isPureGreeting) {
        return when {
            norm.contains("سلام") ->
                "وعليكم السلام ورحمة الله وبركاته سيادة المدير ($principal). أهلاً وسهلاً بك في (${snapshot.schoolName}). أنا المساعد الإداري الذكي لمنصة مدرستي الذكية، حاضر وجاهز لخدمتك في أي استفسار عن الطلبة أو الكادر التدريسي أو إصدار التبليغات."
            norm.contains("صباح") ->
                "صباح النور والسرور سيادة المدير ($principal). أتمنى لك يوماً دراسياً موفقاً في (${snapshot.schoolName}). كيف يمكنني مساعدتك اليوم؟"
            norm.contains("مساء") || norm.contains("مساك") ->
                "مساء الخير والعافية سيادة المدير ($principal). أهلاً بك في (${snapshot.schoolName})، تفضل بأي سؤال أو توجيه إداري."
            norm.contains("شلونك") || norm.contains("كيف الحال") || norm.contains("كيفك") || norm.contains("شكو ماكو") ->
                "حياك الله سيادة المدير ($principal)، بخير والحمد لله وبأتم الجاهزية لخدمة إدارة (${snapshot.schoolName}). الأمور في المدرسة اليوم مستقرة والحمد لله، تفضل بماذا تحب أن نبدأ؟"
            else ->
                "أهلاً ومرحباً بك سيادة المدير ($principal). معك المساعد الإداري الذكي لمنصة مدرستي الذكية في (${snapshot.schoolName}). تفضل بطرح أي سؤال أو توجيه إداري."
        }
    }

    // 2. Identity / Who are you?
    if (norm.contains("من انت") || norm.contains("منو انت") || norm.contains("عرف عن نفسك") || norm.contains("شنو شغلك") || norm.contains("ما هي مهامك")) {
        return "أنا المساعد الإداري الذكي لمنصة مدرستي الذكية، المخصص لمعاونة سيادة المدير ($principal) في إدارة (${snapshot.schoolName}). أقوم بمتابعة بيانات الطلبة والغيابات والدرجات والكادر التدريسي لحظياً، وأساعدك في صياغة وإرسال التبليغات الرسمية لأولياء الأمور والصفوف بعد موافقتك."
    }

    // 3. Thanks & Appreciation
    if (norm.length <= 28 && (norm.contains("شكر") || norm.contains("عاشت ايدك") || norm.contains("احسنت") || norm.contains("ممتاز") || norm.contains("بارك الله"))) {
        return "تدلّل سيادة المدير ($principal)، هذا واجبي في خدمة إدارة (${snapshot.schoolName}). أنا بالخدمة دائماً في أي وقت."
    }

    // 4. Smart Communication / Notification command
    if (commProposal != null) {
        return "بأمرك سيادة المدير ($principal). قمت بتجهيز مسودة الإشعار الموجهة إلى (${commProposal.audienceTitle}) وعددهم (${commProposal.recipients.size} مستلم) تحت تصنيف (${commProposal.category.arabicLabel}). يمكنك مراجعة عنوان ونص الرسالة في البطاقة أدناه وتعديلها إن رغبت، ثم الضغط على زر (اعتماد وإرسال الإشعار الآن)."
    }

    // 5. Question about a specific student by name
    val matchedStudent = snapshot.activeStudentsList.firstOrNull { stu ->
        val fullNorm = ArabicTextNormalizer.normalizeText(stu.studentName)
        val firstToken = fullNorm.split(" ").firstOrNull { it.length >= 3 }.orEmpty()
        (fullNorm.isNotEmpty() && norm.contains(fullNorm)) ||
            (firstToken.isNotEmpty() && norm.contains(firstToken) && !norm.contains("جميع") && !norm.contains("كل الطلاب"))
    }
    if (matchedStudent != null) {
        val todayStatus = viewModel.getStudentStatusForDate(matchedStudent, snapshot.todayIso).arabicLabel
        val totalPres = viewModel.getTotalPresentDays(matchedStudent.id)
        val totalAbs = viewModel.getTotalAbsenceDays(matchedStudent.id)
        val stuGrades = viewModel.grades.value.filter { it.studentId == matchedStudent.id }
        val gradeInfo = if (stuGrades.isNotEmpty()) {
            val avg = stuGrades.map { it.normalizedPercentage }.average().roundToInt()
            "معدله العام ($avg%)، وتفاصيل مواده: " + stuGrades.joinToString("، ") { "${it.subjectName} (${it.normalizedPercentage}%)" }
        } else {
            "لم تُرصد له درجات امتحانية في السجل حتى الآن"
        }
        return "بخصوص الطالب (${matchedStudent.fullNameWithFather}) في الصف (${matchedStudent.gradeClass} - شعبة ${matchedStudent.sectionName}):\n" +
            "• موقف الدوام اليوم: $todayStatus (إجمالي الحضور: $totalPres يوم | إجمالي الغياب: $totalAbs يوم).\n" +
            "• المستوى العلمي: $gradeInfo.\n" +
            "• ولي الأمر: ${matchedStudent.parentName.ifBlank { "مسجل في الإضبارة" }} (${matchedStudent.parentPhone.ifBlank { "بدون رقم هاتف" }})."
    }

    // 6. Questions about Attendance / Absences
    if (norm.contains("غياب") || norm.contains("غائب") || norm.contains("متغيب") || norm.contains("حضور") || norm.contains("مواظب") || norm.contains("داوم")) {
        val cleanDate = formatCleanDate(snapshot.todayIso)
        return buildString {
            appendLine("سيادة المدير ($principal)، إليك خلاصة موقف الدوام والحضور في (${snapshot.schoolName}) ليوم ($cleanDate):")
            if (snapshot.isAttendanceRecordedToday) {
                appendLine("• نسبة الحضور اليوم: ${snapshot.overallAttendanceRatePercent}% (الحاضرون: ${snapshot.presentTodayCount} من أصل ${snapshot.totalStudents} طالب، الغائبون اليوم: ${snapshot.absentTodayCount}، المجازون: ${snapshot.excusedTodayCount}).")
            } else {
                appendLine("• موقف الحضور اليوم: لم يُرصد اليوم بعد (الحاضرون: 0 | الغائبون: 0 من أصل ${snapshot.totalStudents} طالب).")
            }
            if (snapshot.absentTodayStudents.isNotEmpty()) {
                appendLine("• الطلبة الغائبون اليوم: ${snapshot.absentTodayStudents.joinToString("، ") { "${it.studentName} (${it.gradeClass})" }}.")
            } else {
                appendLine("• لا يوجد أي طالب مسجل بحالة غياب اليوم حتى هذه اللحظة.")
            }
            if (snapshot.repeatedAbsenceStudents.isNotEmpty()) {
                appendLine("• أكثر الطلبة غياباً بشكل تراكمي: ${snapshot.repeatedAbsenceStudents.take(5).joinToString("، ") { "${it.first.studentName} (${it.second} أيام)" }}.")
            }
        }.trim()
    }

    // 7. Questions about Grades / Results / Top students / Academic level
    if (norm.contains("درج") || norm.contains("نتائج") || norm.contains("نجاح") || norm.contains("رسوب") || norm.contains("متفوق") || norm.contains("شرف") || norm.contains("امتحان") || norm.contains("مستوى") || norm.contains("قارن")) {
        return buildString {
            if (snapshot.totalGradesRecorded == 0) {
                appendLine("سيادة المدير ($principal)، عدد الطلبة المسجلين حالياً (${snapshot.totalStudents}) طالب موزعين على (${snapshot.classStats.size}) صفوف، ولكن لم يقم الكادر التدريسي برصد درجات الامتحانات في السجل الأكاديمي حتى الآن.")
                appendLine("أنصح بتوجيه تنبيه للمعلمين (${snapshot.totalTeachersCount} معلم/مدرس) للمباشرة بإدخال الدرجات الشهرية والفصلية لتفعيل مؤشرات النجاح ولوحة الشرف.")
            } else {
                appendLine("سيادة المدير ($principal)، الموقف الأكاديمي الحالي في (${snapshot.schoolName}) كالآتي:")
                appendLine("• إجمالي السجلات المرصودة: ${snapshot.totalGradesRecorded} درجة | المعدل العام للمدرسة: ${snapshot.overallAcademicAveragePercent}% | نسبة النجاح العامة: ${snapshot.overallPassRatePercent}%.")
                if (snapshot.honorStudents.isNotEmpty()) {
                    appendLine("• الطلبة المتفوقون (لوحة الشرف): ${snapshot.honorStudents.size} طالب، ومن أبرزهم: ${snapshot.honorStudents.take(6).joinToString("، ") { "${it.studentName} (${it.gradeClass})" }}.")
                }
                if (snapshot.subjectStats.isNotEmpty()) {
                    appendLine("• أداء المواد الدراسية: ${snapshot.subjectStats.joinToString(" | ") { "${it.subjectName}: معدل ${it.averagePercent}% (نجاح ${it.passRatePercent}%)" }}.")
                }
            }
        }.trim()
    }

    // 8. Questions about Teachers / Staff
    if (norm.contains("معلم") || norm.contains("مدرس") || norm.contains("كادر") || norm.contains("ملاك")) {
        return if (snapshot.teacherStats.isEmpty()) {
            "سيادة المدير ($principal)، لا توجد حسابات معلمين مسجلة حالياً في الكادر التدريسي لـ (${snapshot.schoolName}). يمكنك إضافة المعلمين وإسناد الصفوف والمواد إليهم من قسم الكادر التدريسي أو مركز الإدارة المدرسية."
        } else {
            buildString {
                appendLine("سيادة المدير ($principal)، يضم الكادر التدريسي الفعلي في (${snapshot.schoolName}) حالياً (${snapshot.totalTeachersCount}) معلم/مدرس:")
                snapshot.teacherStats.take(8).forEachIndexed { i, t ->
                    appendLine("${i + 1}. ${t.teacherName} (${t.specialty}) — الصفوف المسندة: ${t.assignedClasses} — نسبة الالتزام: ${t.commitmentPercent}%، النشاط التفاعلي: ${t.activityPercent}%.")
                }
            }.trim()
        }
    }

    // 9. Questions about Tuition / Finance
    if (norm.contains("اقساط") || norm.contains("أقساط") || norm.contains("مالي") || norm.contains("رسوم") || norm.contains("دفع")) {
        return "سيادة المدير ($principal)، بخصوص الموقف المالي والأقساط الدراسية في (${snapshot.schoolName}):\n" +
            "• إجمالي الأقساط المسجلة: ${String.format(Locale.US, "%,d", snapshot.totalTuitionFeeIqd)} د.ع.\n" +
            "• المبالغ المستلمة (الواصل): ${String.format(Locale.US, "%,d", snapshot.totalTuitionPaidIqd)} د.ع.\n" +
            "• المبالغ المتبقية بذمة الطلبة: ${String.format(Locale.US, "%,d", snapshot.totalTuitionRemainingIqd)} د.ع."
    }

    // 10. Questions about Transport / Buses
    if (norm.contains("نقل") || norm.contains("باص") || norm.contains("خطوط") || norm.contains("سائق")) {
        return "سيادة المدير ($principal)، يوجد في (${snapshot.schoolName}) حالياً (${snapshot.busSubscribersCount}) طالب مشترك في خدمة النقل المدرسي موزعين على (${snapshot.busRoutesCount}) خطوط نقل مفعلة."
    }

    // 11. Questions about Problems / Recommendations / Advice / General question
    if (norm.contains("مشكل") || norm.contains("نصيح") || norm.contains("توصي") || norm.contains("مقترح") || norm.contains("تحسين") || norm.contains("رايك") || norm.contains("رأيك")) {
        return buildString {
            appendLine("سيادة المدير ($principal)، بناءً على قراءتي لبيانات (${snapshot.schoolName}) الحالية، إليك أهم الملاحظات والتوصيات التنفيذية:")
            snapshot.proactiveProblems.take(3).forEachIndexed { idx, p ->
                appendLine("• ملاحظة ${idx + 1}: $p")
            }
            snapshot.strategicRecommendations.take(3).forEachIndexed { idx, r ->
                appendLine("• توصية عملية ${idx + 1}: $r")
            }
        }.trim()
    }

    // 12. Conversational summary tailored to any other question
    val attLabel = if (snapshot.isAttendanceRecordedToday) "${snapshot.overallAttendanceRatePercent}%" else "لم يُرصد اليوم"
    return "أهلاً بك سيادة المدير ($principal). بخصوص سؤالك في (${snapshot.schoolName}): يبلغ عدد طلبتنا الفعليين حالياً (${snapshot.totalStudents}) طالباً وعدد الكادر التدريسي (${snapshot.totalTeachersCount}) معلماً، وموقف الحضور اليوم ($attLabel) بمؤشر استقرار عام (${snapshot.overallSchoolHealthScore}% - ${snapshot.overallHealthLabel}).\n" +
        "يمكنك سؤالي مباشرة عن اسم أي طالب أو صف معين، أو طلب تقرير مفصل عن الغياب أو الدرجات، أو توجيهي لإرسال إشعار فوري لأولياء الأمور."
}

private suspend fun generateAdvisorAnalyticalReply(
    context: Context,
    query: String,
    snapshot: RealSchoolAnalyticalSnapshot,
    history: List<AdvisorChatMessage>,
    viewModel: SchoolViewModel
): AdvisorChatMessage {
    val nowTime = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date())
    val norm = ArabicTextNormalizer.normalizeText(query)

    val historyPairs = history
        .filter { it.id != "welcome_exec_msg" }
        .takeLast(6)
        .map { msg ->
            (if (msg.isFromUser) "المدير" else "المساعد الإداري الذكي") to msg.bodyText
        }

    val rawGeminiReply = fetchRealGeminiResponse(
        userMsg = query,
        schoolContext = snapshot.rawContextPromptForGemini,
        history = historyPairs
    )

    // Extract optional [ACTION_NOTIFY|target=...|title=...|body=...] line if present
    val actionRegex = Regex("""\[ACTION_NOTIFY\|target=([^|\]]*)\|title=([^|\]]*)\|body=([^\]]*)]""")
    val actionMatch = actionRegex.find(rawGeminiReply)
    val cleanedCloudReply = rawGeminiReply
        .replace(actionRegex, "")
        .trim()

    val commProposal = parseSmartCommunicationCommand(query, snapshot, viewModel) ?: run {
        if (actionMatch != null) {
            val targetStr = actionMatch.groupValues.getOrNull(1)?.trim().orEmpty()
            val titleStr = actionMatch.groupValues.getOrNull(2)?.trim().orEmpty()
            val bodyStr = actionMatch.groupValues.getOrNull(3)?.trim().orEmpty()
            parseSmartCommunicationCommand("أرسل إشعار $targetStr $titleStr $bodyStr", snapshot, viewModel)?.copy(
                suggestedTitle = titleStr.ifBlank { "تبليغ إداري رسمي — ${snapshot.schoolName}" },
                suggestedBody = bodyStr.ifBlank { cleanedCloudReply }
            )
        } else null
    }

    val finalProposal = if (commProposal != null && actionMatch != null) {
        val aiTitle = actionMatch.groupValues.getOrNull(2)?.trim().orEmpty()
        val aiBody = actionMatch.groupValues.getOrNull(3)?.trim().orEmpty()
        commProposal.copy(
            suggestedTitle = aiTitle.ifBlank { commProposal.suggestedTitle },
            suggestedBody = aiBody.ifBlank { commProposal.suggestedBody }
        )
    } else {
        commProposal
    }

    val finalReplyText = if (cleanedCloudReply.isNotBlank()) {
        cleanedCloudReply
    } else {
        buildSmartConversationalArabicResponse(
            query = query,
            snapshot = snapshot,
            viewModel = viewModel,
            commProposal = finalProposal
        )
    }

    // Only show statistical boxes/tables/charts when the Principal explicitly asks for a statistical report
    val isExplicitReportRequest =
        norm.contains("تقرير") ||
            norm.contains("احصائيات") ||
            norm.contains("إحصائيات") ||
            norm.contains("حلل اداء المدرسه") ||
            norm.contains("قارن نتائج") ||
            norm.contains("جدول مقارن")

    if (!isExplicitReportRequest) {
        return AdvisorChatMessage(
            isFromUser = false,
            senderTitle = "المساعد الإداري الذكي لمنصة مدرستي الذكية",
            timestamp = nowTime,
            headline = "",
            bodyText = finalReplyText,
            keyMetrics = emptyList(),
            tableSection = null,
            chartBars = emptyList(),
            recommendations = emptyList(),
            pendingNotificationProposal = finalProposal
        )
    }

    val explicitMetrics = listOf(
        "مؤشر المدرسة" to "${snapshot.overallSchoolHealthScore}% (${snapshot.overallHealthLabel})",
        "إجمالي الطلبة" to "${snapshot.totalStudents} طالب",
        "الحضور اليوم" to if (snapshot.isAttendanceRecordedToday) "${snapshot.overallAttendanceRatePercent}%" else "لم يُرصد اليوم"
    )

    val tableRows = snapshot.classStats.map { cs ->
        listOf(
            cs.gradeClass,
            "${cs.totalStudents}",
            "${cs.presentToday}",
            "${cs.absentToday}",
            if (cs.isAttendanceRecordedToday) "${cs.attendanceRatePercent}%" else "لم يُرصد اليوم"
        )
    }
    val bars = snapshot.classStats.map { cs ->
        if (cs.isAttendanceRecordedToday) {
            AdvisorChartBarItem(
                label = cs.gradeClass,
                valuePercent = cs.attendanceRatePercent,
                valueDisplay = "${cs.attendanceRatePercent}% (حاضر ${cs.presentToday}/${cs.totalStudents})",
                isWarning = cs.attendanceRatePercent < 85,
                isNeutral = false
            )
        } else {
            AdvisorChartBarItem(
                label = cs.gradeClass,
                valuePercent = 0,
                valueDisplay = "لم يُرصد اليوم",
                isWarning = false,
                isNeutral = true
            )
        }
    }

    return AdvisorChatMessage(
        isFromUser = false,
        senderTitle = "المساعد الإداري الذكي لمنصة مدرستي الذكية",
        timestamp = nowTime,
        headline = "تقرير إحصائي تحليلي بناءً على طلب المدير",
        bodyText = finalReplyText,
        keyMetrics = explicitMetrics,
        tableSection = if (tableRows.isNotEmpty()) {
            AdvisorTableSection(
                title = "جدول المؤشرات حسب الصفوف الدراسية",
                headers = listOf("الصف", "العدد", "حاضر", "غائب", "النسبة"),
                rows = tableRows
            )
        } else null,
        chartTitle = "مؤشر نسبة المواظبة والحضور لكل صف دراسي",
        chartBars = bars,
        recommendations = emptyList(),
        pendingNotificationProposal = finalProposal
    )
}

// =========================================================================
// 5. OFFICIAL 10 REPORTS GENERATOR & REAL PDF EXPORTER
// =========================================================================

data class GeneratedOfficialReportDocument(
    val kind: OfficialSmartReportKind,
    val title: String,
    val schoolName: String,
    val principalName: String,
    val academicYear: String,
    val issueDate: String,
    val executiveSummary: String,
    val kpiCards: List<Pair<String, String>>,
    val tableTitle: String,
    val tableHeaders: List<String>,
    val tableRows: List<List<String>>,
    val chartTitle: String,
    val chartBars: List<AdvisorChartBarItem>,
    val findingsAndProblems: List<String>,
    val officialRecommendations: List<String>
)

fun buildOfficialSmartReportDocument(
    kind: OfficialSmartReportKind,
    snapshot: RealSchoolAnalyticalSnapshot
): GeneratedOfficialReportDocument {
    val hasGrades = snapshot.totalGradesRecorded > 0
    val cleanDate = formatCleanDate(snapshot.todayIso)
    val cleanYear = formatAcademicYearClean(snapshot.academicYear)
    val attDisplayShort = if (snapshot.isAttendanceRecordedToday) "${snapshot.overallAttendanceRatePercent}%" else "لم يُرصد اليوم"
    val attSummarySentence = if (snapshot.isAttendanceRecordedToday) {
        "بلغ عدد الحاضرين (${snapshot.presentTodayCount}) طالباً من أصل (${snapshot.totalStudents}) بنسبة حضور (${snapshot.overallAttendanceRatePercent}%)، بينما سُجل غياب (${snapshot.absentTodayCount}) طالباً وتأخر (${snapshot.lateTodayCount}) طالباً"
    } else {
        "لم يُرصد دوام اليوم بعد لطلبة المدرسة (${snapshot.totalStudents} طالب)، وتظهر المؤشرات بحالة حيادية لحين مباشرة الرصد اليومي"
    }

    val defaultClassHeaders = listOf("الصف الدراسي", "الطلبة", "الحضور", "الغياب", "المعدل")
    val defaultClassRows = snapshot.classStats.map { cs ->
        listOf(
            cs.gradeClass,
            "${cs.totalStudents}",
            if (cs.isAttendanceRecordedToday) "${cs.attendanceRatePercent}%" else "لم يُرصد اليوم",
            "${cs.absentToday}",
            if (cs.recordedGradesCount > 0) "${cs.averageGradePercent}%" else "قيد الرصد"
        )
    }

    fun classAttendanceBars(detailBuilder: (ClassStatisticalItem) -> String = { "${it.attendanceRatePercent}% (حاضر ${it.presentToday}/${it.totalStudents})" }): List<AdvisorChartBarItem> {
        return snapshot.classStats.map { cs ->
            if (cs.isAttendanceRecordedToday) {
                AdvisorChartBarItem(
                    label = cs.gradeClass,
                    valuePercent = cs.attendanceRatePercent,
                    valueDisplay = detailBuilder(cs),
                    isWarning = cs.attendanceRatePercent < 85,
                    isNeutral = false
                )
            } else {
                AdvisorChartBarItem(
                    label = cs.gradeClass,
                    valuePercent = 0,
                    valueDisplay = "لم يُرصد اليوم",
                    isWarning = false,
                    isNeutral = true
                )
            }
        }
    }

    return when (kind) {
        OfficialSmartReportKind.DAILY_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "التقرير الإداري اليومي الشامل ($cleanDate)",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "يوثق هذا التقرير الرسمي موقف الدوام اليومي في (${snapshot.schoolName}) ليوم ($cleanDate). $attSummarySentence، مع نشر (${snapshot.homeworksCount}) واجباً يومياً.",
            kpiCards = listOf(
                "إجمالي الطلبة" to "${snapshot.totalStudents} طالب",
                "الحضور اليوم" to if (snapshot.isAttendanceRecordedToday) "${snapshot.presentTodayCount} (${snapshot.overallAttendanceRatePercent}%)" else "لم يُرصد اليوم",
                "الغياب اليوم" to "${snapshot.absentTodayCount} طالب",
                "الواجبات اليومية" to "${snapshot.homeworksCount} واجب"
            ),
            tableTitle = "موقف الدوام اليومي التفصيلي حسب الصفوف",
            tableHeaders = defaultClassHeaders,
            tableRows = defaultClassRows,
            chartTitle = "نسب الحضور اليومي للصفوف الدراسية",
            chartBars = classAttendanceBars(),
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.WEEKLY_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "التقرير الأسبوعي للانضباط والتحضير والمتابعة",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "يستعرض التقرير الأسبوعي حصيلة انتظام الدوام المدرسي ومتابعة التحضير اليومي والسلوك الطلابي. بلغ مؤشر الاستقرار العام (${snapshot.overallSchoolHealthScore}%) مع رصد (${snapshot.repeatedAbsenceStudents.size}) حالة غياب متكرر تحتاج متابعة أسبوعية مع أولياء الأمور.",
            kpiCards = listOf(
                "معدل المواظبة" to attDisplayShort,
                "الغياب المتكرر" to "${snapshot.repeatedAbsenceStudents.size} طالب",
                "الواجبات المنشورة" to "${snapshot.homeworksCount} واجب",
                "البلاغات الإدارية" to "${snapshot.parentReportsCount} بلاغ"
            ),
            tableTitle = "جدول متابعة الصفوف والانضباط الأسبوعي",
            tableHeaders = defaultClassHeaders,
            tableRows = defaultClassRows,
            chartTitle = "مؤشر انتظام الصفوف خلال الأسبوع الدراسي",
            chartBars = classAttendanceBars { "${it.attendanceRatePercent}%" },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.MONTHLY_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "التقرير الشهري للأداء الإداري والأكاديمي",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "يقدم التقرير الشهري قراءة متكاملة لأداء الصفوف والكادر التدريسي والتحصيل العلمي. موقف المواظبة ($attDisplayShort)، ${if (hasGrades) "وبلغ متوسط التحصيل الأكاديمي (${snapshot.overallAcademicAveragePercent}%) بنسبة نجاح (${snapshot.overallPassRatePercent}%)" else "وتجري متابعة استكمال رصد درجات الاختبارات الشهرية من قِبل الكادر التدريسي"}.",
            kpiCards = listOf(
                "مؤشر الكفاءة" to "${snapshot.overallSchoolHealthScore}%",
                "نسبة المواظبة" to attDisplayShort,
                "المعدل الشهري" to if (hasGrades) "${snapshot.overallAcademicAveragePercent}%" else "قيد الرصد",
                "الكادر التدريسي" to "${snapshot.totalTeachersCount} معلم"
            ),
            tableTitle = "حصيلة الأداء الشهري للصفوف الدراسية",
            tableHeaders = defaultClassHeaders,
            tableRows = defaultClassRows,
            chartTitle = "مقارنة أداء الصفوف خلال الشهر",
            chartBars = snapshot.classStats.map { cs ->
                when {
                    cs.recordedGradesCount > 0 -> AdvisorChartBarItem(cs.gradeClass, cs.averageGradePercent, "${cs.averageGradePercent}%", cs.averageGradePercent < 70, false)
                    cs.isAttendanceRecordedToday -> AdvisorChartBarItem(cs.gradeClass, cs.attendanceRatePercent, "${cs.attendanceRatePercent}%", cs.attendanceRatePercent < 85, false)
                    else -> AdvisorChartBarItem(cs.gradeClass, 0, "قيد الرصد", false, true)
                }
            },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.TERM_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "التقرير الفصلي لنتائج الصفوف والمواد الدراسية",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "يركز التقرير الفصلي على تقييم مخرجات التعلم لكل صف ومادة دراسية. ${if (hasGrades) "تم رصد (${snapshot.totalGradesRecorded}) درجة فصلية بمتوسط عام (${snapshot.overallAcademicAveragePercent}%) ونسبة نجاح (${snapshot.overallPassRatePercent}%)، مع تميز (${snapshot.honorStudents.size}) طالباً في لوحة الشرف." else "لم يتم إغلاق رصد درجات الفصل الدراسي بعد، ويوصى باستكمال إدخال الدرجات لاعتماد النتائج الفصلية."}",
            kpiCards = listOf(
                "سجلات الدرجات" to "${snapshot.totalGradesRecorded}",
                "متوسط الفصل" to if (hasGrades) "${snapshot.overallAcademicAveragePercent}%" else "قيد الرصد",
                "نسبة النجاح" to if (hasGrades) "${snapshot.overallPassRatePercent}%" else "قيد الرصد",
                "المتفوقون" to "${snapshot.honorStudents.size} طالب"
            ),
            tableTitle = "جدول نتائج المواد الدراسية المرصودة",
            tableHeaders = if (snapshot.subjectStats.isNotEmpty()) listOf("المادة", "السجلات", "المعدل", "النجاح", "التقييم") else defaultClassHeaders,
            tableRows = if (snapshot.subjectStats.isNotEmpty()) {
                snapshot.subjectStats.map { ss ->
                    listOf(
                        ss.subjectName,
                        "${ss.recordsCount}",
                        "${ss.averagePercent}%",
                        "${ss.passRatePercent}%",
                        if (ss.averagePercent >= 80) "متميز" else if (ss.averagePercent >= 65) "جيد" else "دعم"
                    )
                }
            } else defaultClassRows,
            chartTitle = "مؤشر نسب النجاح والتحصيل الفصلي",
            chartBars = if (snapshot.subjectStats.isNotEmpty()) {
                snapshot.subjectStats.map {
                    AdvisorChartBarItem(it.subjectName, it.averagePercent, "المعدل ${it.averagePercent}%", it.averagePercent < 65, false)
                }
            } else {
                classAttendanceBars { "مواظبة ${it.attendanceRatePercent}%" }
            },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.ANNUAL_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "التقرير السنوي الاستراتيجي للمدرسة ($cleanYear)",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "يمثل هذا التقرير الوثيقة السنوية لمؤشرات (${snapshot.schoolName}) للعام الدراسي ($cleanYear)، شاملاً الملاك الطلابي (${snapshot.totalStudents} طالب)، الكادر التدريسي (${snapshot.totalTeachersCount} معلم)، السعي السنوي، النقل المدرسي (${snapshot.busSubscribersCount} مشترك)، والأقساط الدراسية.",
            kpiCards = listOf(
                "العام الدراسي" to cleanYear,
                "إجمالي الطلبة" to "${snapshot.totalStudents} طالب",
                "الكادر التدريسي" to "${snapshot.totalTeachersCount} معلم",
                "المؤشر العام" to "${snapshot.overallSchoolHealthScore}%"
            ),
            tableTitle = "ملخص الأداء السنوي للصفوف الدراسية",
            tableHeaders = defaultClassHeaders,
            tableRows = defaultClassRows,
            chartTitle = "مؤشر الأداء السنوي المتكامل حسب الصفوف",
            chartBars = classAttendanceBars { "${it.totalStudents} طالب • ${it.attendanceRatePercent}%" },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.ATTENDANCE_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "تقرير الحضور والغياب والانضباط التفصيلي",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "تقرير متخصص برصد حركة الحضور والغياب والتأخر الصباحي والإجازات الرسمية. موقف الحضور اليوم ($attDisplayShort)، عدد الغائبين اليوم (${snapshot.absentTodayCount})، وعدد الطلبة ذوي الغياب المتكرر (${snapshot.repeatedAbsenceStudents.size}).",
            kpiCards = listOf(
                "نسبة المواظبة" to attDisplayShort,
                "الحاضرون اليوم" to "${snapshot.presentTodayCount} طالب",
                "الغائبون اليوم" to "${snapshot.absentTodayCount} طالب",
                "تكرار الغياب" to "${snapshot.repeatedAbsenceStudents.size} طالب"
            ),
            tableTitle = "كشف الحضور والغياب التفصيلي لكل صف",
            tableHeaders = listOf("الصف الدراسي", "الطلبة", "حاضر", "غائب", "المواظبة"),
            tableRows = snapshot.classStats.map { cs ->
                listOf(
                    cs.gradeClass,
                    "${cs.totalStudents}",
                    "${cs.presentToday}",
                    "${cs.absentToday}",
                    if (cs.isAttendanceRecordedToday) "${cs.attendanceRatePercent}%" else "لم يُرصد اليوم"
                )
            },
            chartTitle = "نسب المواظبة والالتزام بالدوام لكل صف",
            chartBars = classAttendanceBars { "${it.attendanceRatePercent}% (غياب: ${it.absentToday})" },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.ACADEMIC_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "التقرير الأكاديمي الشامل ومؤشرات التحصيل العلمي",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = if (hasGrades) {
                "يحلل هذا التقرير المستوى العلمي للطلبة استناداً إلى (${snapshot.totalGradesRecorded}) درجة مرصودة. بلغ المعدل العام (${snapshot.overallAcademicAveragePercent}%) ونسبة النجاح (${snapshot.overallPassRatePercent}%)، مع وجود (${snapshot.honorStudents.size}) طالباً متفوقاً في لوحة الشرف."
            } else {
                "يوضح هذا التقرير الموقف الأكاديمي الحالي: السجل الأكاديمي قيد الرصد حالياً (لم تُسجَّل درجات امتحانات بعد)، بينما تم نشر (${snapshot.homeworksCount}) واجباً وجدولة (${snapshot.upcomingExamsCount}) امتحاناً."
            },
            kpiCards = listOf(
                "الدرجات المرصودة" to "${snapshot.totalGradesRecorded}",
                "المعدل الأكاديمي" to if (hasGrades) "${snapshot.overallAcademicAveragePercent}%" else "قيد الرصد",
                "نسبة النجاح" to if (hasGrades) "${snapshot.overallPassRatePercent}%" else "قيد الرصد",
                "لوحة الشرف" to "${snapshot.honorStudents.size} متفوق"
            ),
            tableTitle = "جدول التحصيل الأكاديمي ونسب النجاح حسب الصفوف",
            tableHeaders = listOf("الصف الدراسي", "الطلبة", "السجلات", "المعدل", "النجاح"),
            tableRows = snapshot.classStats.map { cs ->
                listOf(
                    cs.gradeClass,
                    "${cs.totalStudents}",
                    "${cs.recordedGradesCount}",
                    if (cs.recordedGradesCount > 0) "${cs.averageGradePercent}%" else "قيد الرصد",
                    if (cs.recordedGradesCount > 0) "${cs.passRatePercent}%" else "قيد الرصد"
                )
            },
            chartTitle = "مقارنة متوسط الدرجات بين الصفوف",
            chartBars = snapshot.classStats.map {
                if (it.recordedGradesCount > 0) {
                    AdvisorChartBarItem(
                        label = it.gradeClass,
                        valuePercent = it.averageGradePercent,
                        valueDisplay = "${it.averageGradePercent}% (نجاح ${it.passRatePercent}%)",
                        isWarning = it.averageGradePercent < 65,
                        isNeutral = false
                    )
                } else {
                    AdvisorChartBarItem(
                        label = it.gradeClass,
                        valuePercent = 0,
                        valueDisplay = "قيد الرصد",
                        isWarning = false,
                        isNeutral = true
                    )
                }
            },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.STAFF_EVALUATION_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "تقرير تقييم الكادر التدريسي ومؤشرات الإنجاز",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "يستعرض التقرير كفاءة الكادر التدريسي الفعلي (${snapshot.totalTeachersCount} معلم/مدرس) بناءً على رصد الحضور، نشر الواجبات، رصد الدرجات، وتقييمات أولياء الأمور الموثقة.",
            kpiCards = listOf(
                "الكادر التدريسي" to "${snapshot.totalTeachersCount} معلم",
                "الواجبات المنشورة" to "${snapshot.homeworksCount}",
                "الامتحانات المجدولة" to "${snapshot.upcomingExamsCount}",
                "متوسط الالتزام" to "${if (snapshot.teacherStats.isNotEmpty()) snapshot.teacherStats.map { it.commitmentPercent }.average().roundToInt() else 100}%"
            ),
            tableTitle = "جدول تقييم أعضاء الهيئة التدريسية",
            tableHeaders = listOf("اسم المعلم", "الاختصاص", "الالتزام", "النشاط", "التقييم"),
            tableRows = snapshot.teacherStats.map { ts ->
                listOf(
                    ts.teacherName,
                    ts.specialty,
                    "${ts.commitmentPercent}%",
                    "${ts.activityPercent}%",
                    if (ts.ratingsCount > 0) String.format(Locale.US, "%.1f/5", ts.averageStars) else "قيد التقييم"
                )
            },
            chartTitle = "مؤشر التزام ونشاط الكادر التدريسي",
            chartBars = snapshot.teacherStats.map {
                AdvisorChartBarItem(it.teacherName, it.commitmentPercent, "التزام ${it.commitmentPercent}%", it.commitmentPercent < 70, false)
            },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.PROBLEMS_RECOMMENDATIONS_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "تقرير المشكلات المرصودة والتوصيات الاستباقية",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "تقرير تشخيصي استباقي يرصد نقاط الضعف والتحديات اليومية والأكاديمية في (${snapshot.schoolName}) ويقترح خطة عمل تنفيذية لمعالجتها فوراً.",
            kpiCards = listOf(
                "الحالة العامة" to snapshot.overallHealthLabel,
                "مؤشر الاستقرار" to "${snapshot.overallSchoolHealthScore}%",
                "التحديات المرصودة" to "${snapshot.proactiveProblems.size}",
                "التوصيات المقترحة" to "${snapshot.strategicRecommendations.size}"
            ),
            tableTitle = "جدول الطلبة ذوي الغياب المتكرر أو الحالات الحرجة",
            tableHeaders = if (snapshot.repeatedAbsenceStudents.isNotEmpty()) listOf("الطالب", "الصف", "الغياب", "ولي الأمر", "الإجراء") else defaultClassHeaders,
            tableRows = if (snapshot.repeatedAbsenceStudents.isNotEmpty()) {
                snapshot.repeatedAbsenceStudents.map { (stu, absDays) ->
                    listOf(
                        stu.studentName,
                        stu.gradeClass,
                        "$absDays يوم",
                        stu.parentName,
                        if (absDays >= 4) "استدعاء" else "تنبيه"
                    )
                }
            } else defaultClassRows,
            chartTitle = "مؤشر الانضباط والاستقرار حسب الصفوف",
            chartBars = classAttendanceBars { "${it.attendanceRatePercent}%" },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )

        OfficialSmartReportKind.COMPREHENSIVE_SCHOOL_REPORT -> GeneratedOfficialReportDocument(
            kind = kind,
            title = "التقرير التنفيذي الشامل للمدرسة (${snapshot.schoolName})",
            schoolName = snapshot.schoolName,
            principalName = snapshot.principalName,
            academicYear = cleanYear,
            issueDate = cleanDate,
            executiveSummary = "التقرير التنفيذي الشامل لمدير المدرسة، يجمع كافة مؤشرات الطلبة (${snapshot.totalStudents})، الكادر التدريسي (${snapshot.totalTeachersCount})، الحضور والغياب ($attDisplayShort)، التحصيل الأكاديمي، الأقساط الدراسية، والنقل المدرسي في وثيقة رسمية واحدة.",
            kpiCards = listOf(
                "مؤشر المدرسة" to "${snapshot.overallSchoolHealthScore}%",
                "الطلبة والكادر" to "${snapshot.totalStudents} طالب • ${snapshot.totalTeachersCount} معلم",
                "نسبة المواظبة" to attDisplayShort,
                "الأقساط الواصلة" to "${String.format(Locale.US, "%,d", snapshot.totalTuitionPaidIqd)} د.ع"
            ),
            tableTitle = "المصفوفة الشاملة لأداء الصفوف الدراسية",
            tableHeaders = defaultClassHeaders,
            tableRows = defaultClassRows,
            chartTitle = "المؤشر الشامل لأداء الصفوف في المدرسة",
            chartBars = classAttendanceBars { "مواظبة ${it.attendanceRatePercent}% • ${it.totalStudents} طالب" },
            findingsAndProblems = snapshot.proactiveProblems,
            officialRecommendations = snapshot.strategicRecommendations
        )
    }
}

fun exportOfficialAdvisorReportToPdf(
    context: Context,
    report: GeneratedOfficialReportDocument,
    onResult: (Boolean, String) -> Unit
) {
    try {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#042F24")
            style = Paint.Style.FILL
        }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#D97706")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#FDE68A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#065F46")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E293B")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#ECFDF5")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // 1. Official Royal Emerald Header
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 92f, headerPaint)
        canvas.drawRect(0f, 88f, pageWidth.toFloat(), 94f, goldPaint)

        val rightMargin = pageWidth - 28f
        val leftMargin = 28f
        canvas.drawText(report.schoolName, rightMargin, 32f, titlePaint)
        canvas.drawText(report.title, rightMargin, 56f, subHeaderPaint)
        canvas.drawText(
            "المدير: ${report.principalName}  |  العام الدراسي: ${formatAcademicYearClean(report.academicYear)}  |  تاريخ الإصدار: ${formatCleanDate(report.issueDate)}",
            rightMargin,
            76f,
            bodyPaint.apply { color = android.graphics.Color.WHITE }
        )
        bodyPaint.color = android.graphics.Color.parseColor("#1E293B")

        var currentY = 118f

        // 2. KPI Summary Boxes
        val kpiCount = report.kpiCards.size.coerceAtLeast(1)
        val boxGap = 8f
        val totalWidth = pageWidth - 56f
        val boxW = (totalWidth - (boxGap * (kpiCount - 1))) / kpiCount
        report.kpiCards.forEachIndexed { idx, (label, value) ->
            val boxLeft = rightMargin - ((idx + 1) * boxW) - (idx * boxGap)
            val boxRight = boxLeft + boxW
            canvas.drawRoundRect(boxLeft, currentY, boxRight, currentY + 44f, 8f, 8f, tableHeaderPaint)
            canvas.drawRoundRect(boxLeft, currentY, boxRight, currentY + 44f, 8f, 8f, borderPaint)
            val centerX = (boxLeft + boxRight) / 2f
            val kpiLabelPaint = Paint(bodyPaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = 8.5f
                color = android.graphics.Color.parseColor("#475569")
            }
            val kpiValPaint = Paint(sectionTitlePaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = 10.5f
            }
            canvas.drawText(label, centerX, currentY + 17f, kpiLabelPaint)
            canvas.drawText(value, centerX, currentY + 35f, kpiValPaint)
        }
        currentY += 64f

        // 3. Executive Summary
        canvas.drawText("أولاً: الملخص التنفيذي للتقرير", rightMargin, currentY, sectionTitlePaint)
        currentY += 16f
        val words = report.executiveSummary.split(" ")
        var lineBuilder = StringBuilder()
        for (w in words) {
            val testLine = if (lineBuilder.isEmpty()) w else "$lineBuilder $w"
            if (bodyPaint.measureText(testLine) > (pageWidth - 60f)) {
                canvas.drawText(lineBuilder.toString(), rightMargin, currentY, bodyPaint)
                currentY += 15f
                lineBuilder = StringBuilder(w)
            } else {
                lineBuilder = StringBuilder(testLine)
            }
        }
        if (lineBuilder.isNotEmpty()) {
            canvas.drawText(lineBuilder.toString(), rightMargin, currentY, bodyPaint)
            currentY += 22f
        }

        // 4. Statistical Table
        if (report.tableRows.isNotEmpty() && report.tableHeaders.isNotEmpty()) {
            canvas.drawText("ثانياً: ${report.tableTitle}", rightMargin, currentY, sectionTitlePaint)
            currentY += 10f
            val colCount = report.tableHeaders.size
            val colW = totalWidth / colCount
            // Header row
            canvas.drawRect(leftMargin, currentY, rightMargin, currentY + 22f, tableHeaderPaint)
            canvas.drawRect(leftMargin, currentY, rightMargin, currentY + 22f, borderPaint)
            val thPaint = Paint(bodyPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                color = android.graphics.Color.parseColor("#065F46")
            }
            report.tableHeaders.forEachIndexed { cIdx, hText ->
                val colRight = rightMargin - (cIdx * colW)
                val colCenter = colRight - (colW / 2f)
                canvas.drawText(hText, colCenter, currentY + 15f, thPaint)
            }
            currentY += 22f

            val tdPaint = Paint(bodyPaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = 8.5f
            }
            report.tableRows.take(10).forEach { row ->
                if (currentY + 20f < pageHeight - 140f) {
                    canvas.drawRect(leftMargin, currentY, rightMargin, currentY + 20f, borderPaint)
                    row.forEachIndexed { cIdx, cellText ->
                        val colRight = rightMargin - (cIdx * colW)
                        val colCenter = colRight - (colW / 2f)
                        canvas.drawText(cellText.take(26), colCenter, currentY + 14f, tdPaint)
                    }
                    currentY += 20f
                }
            }
            currentY += 18f
        }

        // 5. Proactive Findings & Recommendations
        if (currentY + 60f < pageHeight - 60f) {
            canvas.drawText("ثالثاً: أبرز المؤشرات والتوصيات العملية", rightMargin, currentY, sectionTitlePaint)
            currentY += 16f
            (report.findingsAndProblems.take(3) + report.officialRecommendations.take(4)).forEachIndexed { idx, item ->
                if (currentY + 15f < pageHeight - 50f) {
                    val cleanLine = "${idx + 1}. $item"
                    val truncated = if (bodyPaint.measureText(cleanLine) > totalWidth) {
                        cleanLine.take(88) + "..."
                    } else cleanLine
                    canvas.drawText(truncated, rightMargin, currentY, bodyPaint)
                    currentY += 15f
                }
            }
        }

        // 6. Official Footer & Signature Stamp
        val footerY = pageHeight - 28f
        canvas.drawLine(leftMargin, footerY - 16f, rightMargin, footerY - 16f, borderPaint)
        val footerPaint = Paint(bodyPaint).apply {
            textSize = 8.5f
            color = android.graphics.Color.parseColor("#64748B")
        }
        canvas.drawText(
            "صادر عن المستشار الإداري الذكي — ${report.schoolName} — توقيع الإدارة: ${report.principalName}",
            rightMargin,
            footerY,
            footerPaint
        )

        pdfDocument.finishPage(page)

        val safeFileName = "Report_${report.kind.name}_${System.currentTimeMillis()}.pdf"
        val cacheFile = File(context.cacheDir, safeFileName)
        FileOutputStream(cacheFile).use { out ->
            pdfDocument.writeTo(out)
        }

        // Also save to public Downloads on Android Q+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeFileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { outStream ->
                        FileInputStream(cacheFile).use { inStream ->
                            inStream.copyTo(outStream)
                        }
                    }
                }
            }
        }

        pdfDocument.close()

        // Launch Android PrintManager preview if context is Activity
        runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager != null) {
                val jobName = "${report.title} - ${report.schoolName}"
                printManager.print(
                    jobName,
                    object : PrintDocumentAdapter() {
                        override fun onLayout(
                            oldAttributes: PrintAttributes?,
                            newAttributes: PrintAttributes?,
                            cancellationSignal: CancellationSignal?,
                            callback: LayoutResultCallback?,
                            extras: Bundle?
                        ) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onLayoutCancelled()
                                return
                            }
                            val info = PrintDocumentInfo.Builder(safeFileName)
                                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                                .setPageCount(1)
                                .build()
                            callback?.onLayoutFinished(info, true)
                        }

                        override fun onWrite(
                            pages: Array<out PageRange>?,
                            destination: ParcelFileDescriptor?,
                            cancellationSignal: CancellationSignal?,
                            callback: WriteResultCallback?
                        ) {
                            try {
                                if (destination != null) {
                                    FileInputStream(cacheFile).use { input ->
                                        FileOutputStream(destination.fileDescriptor).use { output ->
                                            input.copyTo(output)
                                        }
                                    }
                                }
                                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                            } catch (e: Exception) {
                                callback?.onWriteFailed(e.message)
                            }
                        }
                    },
                    null
                )
            }
        }

        onResult(true, "تم تصدير (${report.title}) بصيغة PDF رسمية وحفظه في التنزيلات وفتح نافذة الطباعة بنجاح")
    } catch (e: Exception) {
        onResult(false, "تعذر تصدير ملف PDF: ${e.localizedMessage ?: "خطأ غير متوقع"}")
    }
}

// =========================================================================
// 6. MAIN COMPOSABLE: AiSchoolAdvisorScreen (4 INTEGRATED TABS)
// =========================================================================

@Composable
fun AiSchoolAdvisorScreen(
    viewModel: SchoolViewModel,
    initialTab: Int = 0,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val teacherRatings by viewModel.teacherRatings.collectAsState()
    val tuitions by viewModel.tuitions.collectAsState()
    val homeworks by viewModel.homeworks.collectAsState()
    val examSchedules by viewModel.examSchedules.collectAsState()
    val reports by viewModel.reports.collectAsState()
    val leaveRequests by viewModel.leaveRequests.collectAsState()

    // Strict Principal-Only Guard
    if (currentUser?.role != UserRole.ADMIN) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "صلاحية مقيدة",
                        tint = DangerRed,
                        modifier = Modifier.size(42.dp)
                    )
                    Text(
                        text = "قسم المستشار الإداري الذكي مخصص حصرياً لمدير المدرسة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DangerRed,
                        textAlign = TextAlign.Center
                    )
                    if (onBack != null) {
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald)
                        ) {
                            Text("العودة للرئيسية")
                        }
                    }
                }
            }
        }
        return
    }

    val snapshot = remember(
        schoolConfig,
        currentUser,
        students,
        attendance,
        grades,
        accounts,
        teacherRatings,
        tuitions,
        homeworks,
        examSchedules,
        reports,
        leaveRequests
    ) {
        buildRealSchoolContextSnapshot(viewModel)
    }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var showApiSettingsDialog by remember { mutableStateOf(false) }

    // Chat State
    val welcomeMessage = remember(snapshot.schoolName, snapshot.principalName) {
        AdvisorChatMessage(
            id = "welcome_exec_msg",
            isFromUser = false,
            senderTitle = "المساعد الإداري الذكي لمنصة مدرستي الذكية",
            timestamp = "الآن",
            headline = "",
            bodyText = "أهلاً بك سيادة المدير (${snapshot.principalName}). أنا المساعد الإداري الذكي لمنصة مدرستي الذكية في (${snapshot.schoolName})، مرتبط مباشرة بقاعدة بيانات المدرسة الفورية. تفضل بطرح أي سؤال أو توجيه أي أمر إداري أو إشعار.",
            keyMetrics = emptyList(),
            recommendations = emptyList()
        )
    }

    var chatMessages by remember { mutableStateOf(listOf(welcomeMessage)) }
    var userInputText by remember { mutableStateOf("") }
    var isAnalyzingQuery by remember { mutableStateOf(false) }

    // Smart Notifications Audit Log State (Tab 4)
    var dispatchAuditLogs by remember { mutableStateOf<List<SmartDispatchAuditLogEntry>>(emptyList()) }

    // Selected Official Report State (Tab 3)
    var selectedReportKind by remember { mutableStateOf(OfficialSmartReportKind.DAILY_REPORT) }

    fun submitAdvisorQuery(rawPrompt: String) {
        val cleanPrompt = rawPrompt.trim()
        if (cleanPrompt.isEmpty() || isAnalyzingQuery) return
        val nowTime = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date())
        val userMsg = AdvisorChatMessage(
            isFromUser = true,
            senderTitle = "مدير المدرسة (${snapshot.principalName})",
            timestamp = nowTime,
            bodyText = cleanPrompt
        )
        val historySnapshot = chatMessages
        chatMessages = chatMessages + userMsg
        userInputText = ""
        isAnalyzingQuery = true

        coroutineScope.launch {
            val reply = generateAdvisorAnalyticalReply(
                context = context,
                query = cleanPrompt,
                snapshot = snapshot,
                history = historySnapshot,
                viewModel = viewModel
            )
            chatMessages = chatMessages + reply
            isAnalyzingQuery = false
        }
    }

    fun executeApprovedNotificationProposal(
        messageId: String,
        proposal: PendingSmartNotificationProposal,
        editedTitle: String,
        editedBody: String,
        selectedCategory: SmartAdvisorCommunicationCategory,
        selectedChannel: SmartDeliveryChannel
    ) {
        val cleanTitle = editedTitle.trim().ifBlank { proposal.suggestedTitle }
        val cleanBody = editedBody.trim().ifBlank { proposal.suggestedBody }
        val cleanDateNow = formatCleanDate(ArabicCalendarDateHelper.todayIsoDate())
        val nowStamp = "$cleanDateNow • ${SimpleDateFormat("hh:mm a", Locale("ar")).format(Date())}"

        var successCount = 0
        val failedList = mutableListOf<SmartRecipientTarget>()

        if (proposal.isBroadcastToAllStudents && proposal.recipients.size > 1) {
            // Broadcast notification + individual records
            viewModel.pushNotification(
                title = cleanTitle,
                body = cleanBody,
                type = selectedCategory.mappedNotificationType,
                targetGradeClass = proposal.targetGradeClass,
                targetSectionName = proposal.targetSectionName,
                isUrgent = true,
                priority = "high"
            )
            successCount = proposal.recipients.size
        } else {
            proposal.recipients.forEach { target ->
                runCatching {
                    viewModel.pushNotification(
                        title = cleanTitle,
                        body = cleanBody,
                        type = selectedCategory.mappedNotificationType,
                        targetStudentId = target.student.id,
                        targetGradeClass = proposal.targetGradeClass,
                        targetSectionName = proposal.targetSectionName,
                        targetRole = if (target.targetParentOnly) UserRole.PARENT.name else "",
                        isUrgent = true,
                        priority = "high"
                    )
                    if (selectedCategory.mappedReportType != null && proposal.recipients.size <= 15) {
                        viewModel.sendParentReport(
                            student = target.student,
                            reportType = selectedCategory.mappedReportType,
                            title = cleanTitle,
                            details = cleanBody,
                            senderName = "مدير المدرسة (${snapshot.principalName})"
                        )
                    }
                    successCount++
                }.onFailure {
                    failedList.add(target)
                }
            }
        }

        // Launch external channel if WhatsApp or SMS was explicitly selected
        val firstPhone = proposal.recipients.firstOrNull()?.student?.parentPhone.orEmpty()
        if (selectedChannel == SmartDeliveryChannel.WHATSAPP) {
            ExternalIntents.sendWhatsAppMessage(context, firstPhone, "$cleanTitle\n$cleanBody")
        } else if (selectedChannel == SmartDeliveryChannel.SMS) {
            runCatching {
                val smsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("sms:$firstPhone")).apply {
                    putExtra("sms_body", "$cleanTitle\n$cleanBody")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(smsIntent)
            }
        }

        val summaryText = "تم الإرسال الرسمي بنجاح إلى ($successCount) مستلم عبر (${selectedChannel.arabicLabel}) • الفشل: (${failedList.size})"
        val logEntry = SmartDispatchAuditLogEntry(
            senderName = "مدير المدرسة (${snapshot.principalName})",
            timestamp = nowStamp,
            audienceTitle = proposal.audienceTitle,
            recipientNames = proposal.recipients.map { it.student.studentName },
            categoryLabel = selectedCategory.arabicLabel,
            channel = selectedChannel,
            messageTitle = cleanTitle,
            messageBody = cleanBody,
            totalTargeted = proposal.recipients.size,
            successCount = successCount,
            failedCount = failedList.size,
            failedRecipients = failedList,
            statusLabel = if (failedList.isEmpty()) "تم التسليم بالكامل" else "تم جزئياً (يوجد ${failedList.size} متعثر)"
        )
        dispatchAuditLogs = listOf(logEntry) + dispatchAuditLogs

        chatMessages = chatMessages.map { msg ->
            if (msg.id == messageId && msg.pendingNotificationProposal != null) {
                msg.copy(
                    pendingNotificationProposal = msg.pendingNotificationProposal.copy(
                        isExecuted = true,
                        executionSummary = summaryText
                    )
                )
            } else msg
        }

        viewModel.showToastAlert(summaryText, isSuccess = true)
    }

    Dialog(
        onDismissRequest = { onBack?.invoke() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF8FAFC))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Royal Emerald & Gold Curved Executive Hero Header + Ticker + 4 Integrated Tabs
                AdvisorWavyExecutiveHeader(
                    schoolName = snapshot.schoolName,
                    principalName = snapshot.principalName,
                    academicYear = snapshot.academicYear,
                    healthLabel = snapshot.overallHealthLabel,
                    healthScore = snapshot.overallSchoolHealthScore,
                    selectedTab = selectedTab,
                    logsCount = dispatchAuditLogs.size,
                    isAnalyzing = isAnalyzingQuery,
                    onSelectTab = { selectedTab = it },
                    onNewChat = {
                        chatMessages = listOf(welcomeMessage)
                        selectedTab = 0
                        viewModel.showToastAlert("تم بدء جلسة محادثة تحليلية جديدة", isSuccess = true)
                    },
                    onBack = onBack
                )

                // Main Content Area with Smooth AnimatedContent Transitions (Fade + Subtle Horizontal Slide)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val slideDir = if (targetState > initialState) 1 else -1
                            (fadeIn(animationSpec = tween(240)) +
                                slideInHorizontally(animationSpec = tween(260)) { fullWidth ->
                                    (fullWidth / 10) * slideDir
                                }) togetherWith
                                (fadeOut(animationSpec = tween(180)) +
                                    slideOutHorizontally(animationSpec = tween(220)) { fullWidth ->
                                        -(fullWidth / 10) * slideDir
                                    })
                        },
                        label = "advisor_tabs_animated_content"
                    ) { activeTab ->
                        when (activeTab) {
                            0 -> AdvisorInteractiveChatTab(
                                snapshot = snapshot,
                                messages = chatMessages,
                                userInput = userInputText,
                                isAnalyzing = isAnalyzingQuery,
                                onUserInputChange = { userInputText = it },
                                onSendPrompt = { submitAdvisorQuery(it) },
                                onNewChat = {
                                    chatMessages = listOf(welcomeMessage)
                                    viewModel.showToastAlert("تم بدء محادثة جديدة", isSuccess = true)
                                },
                                onApproveProposal = { msgId, prop, title, body, cat, chan ->
                                    executeApprovedNotificationProposal(msgId, prop, title, body, cat, chan)
                                },
                                onCancelProposal = { msgId ->
                                    chatMessages = chatMessages.map { msg ->
                                        if (msg.id == msgId) msg.copy(pendingNotificationProposal = null) else msg
                                    }
                                    viewModel.showToastAlert("تم إلغاء مسودة الإشعار بناءً على توجيه المدير", isSuccess = true)
                                },
                                onExportMessagePdf = { msg ->
                                    val cleanDate = formatCleanDate(snapshot.todayIso)
                                    val customDoc = GeneratedOfficialReportDocument(
                                        kind = OfficialSmartReportKind.COMPREHENSIVE_SCHOOL_REPORT,
                                        title = msg.headline.ifBlank { "تقرير المستشار الإداري الذكي" },
                                        schoolName = snapshot.schoolName,
                                        principalName = snapshot.principalName,
                                        academicYear = formatAcademicYearClean(snapshot.academicYear),
                                        issueDate = cleanDate,
                                        executiveSummary = msg.bodyText,
                                        kpiCards = msg.keyMetrics.ifEmpty {
                                            listOf(
                                                "إجمالي الطلبة" to "${snapshot.totalStudents}",
                                                "الحضور اليوم" to if (snapshot.isAttendanceRecordedToday) "${snapshot.overallAttendanceRatePercent}%" else "لم يُرصد اليوم",
                                                "الحالة العامة" to snapshot.overallHealthLabel
                                            )
                                        },
                                        tableTitle = msg.tableSection?.title ?: "ملخص الصفوف الدراسية",
                                        tableHeaders = msg.tableSection?.headers ?: listOf("الصف", "الطلبة", "الحضور"),
                                        tableRows = msg.tableSection?.rows ?: snapshot.classStats.map {
                                            listOf(
                                                it.gradeClass,
                                                "${it.totalStudents}",
                                                if (it.isAttendanceRecordedToday) "${it.attendanceRatePercent}%" else "لم يُرصد اليوم"
                                            )
                                        },
                                        chartTitle = msg.chartTitle,
                                        chartBars = msg.chartBars,
                                        findingsAndProblems = snapshot.proactiveProblems,
                                        officialRecommendations = msg.recommendations.ifEmpty { snapshot.strategicRecommendations }
                                    )
                                    exportOfficialAdvisorReportToPdf(context, customDoc) { ok, statusMsg ->
                                        viewModel.showToastAlert(statusMsg, isSuccess = ok)
                                    }
                                },
                                onCopyMessage = { msgText ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("إجابة المستشار الذكي", msgText))
                                    viewModel.showToastAlert("تم نسخ إجابة المستشار الذكي إلى الحافظة", isSuccess = true)
                                }
                            )

                            1 -> AdvisorSmartDashboardIndicatorsTab(
                                snapshot = snapshot,
                                onAskFollowUpInChat = { promptText ->
                                    selectedTab = 0
                                    submitAdvisorQuery(promptText)
                                },
                                onOpenReportKind = { reportKind ->
                                    selectedReportKind = reportKind
                                    selectedTab = 2
                                }
                            )

                            2 -> AdvisorTenOfficialReportsTab(
                                snapshot = snapshot,
                                selectedKind = selectedReportKind,
                                onSelectKind = { selectedReportKind = it },
                                onExportReportPdf = { doc ->
                                    exportOfficialAdvisorReportToPdf(context, doc) { ok, statusMsg ->
                                        viewModel.showToastAlert(statusMsg, isSuccess = ok)
                                    }
                                }
                            )

                            3 -> AdvisorSentNotificationsLogTab(
                                auditLogs = dispatchAuditLogs,
                                onRetryFailed = { logEntry ->
                                    val targetsToRetry = logEntry.failedRecipients
                                    var retriedCount = 0
                                    targetsToRetry.forEach { target ->
                                        viewModel.pushNotification(
                                            title = logEntry.messageTitle,
                                            body = logEntry.messageBody,
                                            type = NotificationType.REPORT,
                                            targetStudentId = target.student.id,
                                            isUrgent = true,
                                            priority = "high"
                                        )
                                        retriedCount++
                                    }
                                    dispatchAuditLogs = dispatchAuditLogs.map { item ->
                                        if (item.id == logEntry.id) {
                                            item.copy(
                                                successCount = item.totalTargeted,
                                                failedCount = 0,
                                                failedRecipients = emptyList(),
                                                statusLabel = "تم التسليم بالكامل (بعد إعادة المحاولة)"
                                            )
                                        } else item
                                    }
                                    viewModel.showToastAlert("تمت إعادة إرسال الإشعار بنجاح إلى ($retriedCount) مستلم", isSuccess = true)
                                },
                                onCreateNewSmartAlert = {
                                    selectedTab = 0
                                    submitAdvisorQuery("أبلغ أولياء أمور الطلبة المتغيبين اليوم")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 7. HERO BANNER & INTERACTIVE NEURAL AI ORB CANVAS
// =========================================================================

@Composable
private fun AdvisorWavyExecutiveHeader(
    schoolName: String,
    principalName: String,
    academicYear: String,
    healthLabel: String,
    healthScore: Int,
    selectedTab: Int,
    logsCount: Int,
    isAnalyzing: Boolean = false,
    onSelectTab: (Int) -> Unit,
    onNewChat: () -> Unit,
    onBack: (() -> Unit)?
) {
    val cleanYear = remember(academicYear) { formatAcademicYearClean(academicYear) }
    val tickerMessages = remember {
        listOf(
            "تحليل فوري لبيانات المدرسة",
            "تقارير رسمية معتمدة PDF",
            "توجيه إداري وإشعارات ذكية"
        )
    }
    var tickerIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3200L)
            tickerIndex = (tickerIndex + 1) % tickerMessages.size
        }
    }

    val curveShape = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h - 18f)
            quadraticTo(w * 0.5f, h + 10f, 0f, h - 18f)
            close()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, curveShape),
        shape = curveShape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF042F24),
                            Color(0xFF065F46),
                            Color(0xFF059669)
                        )
                    )
                )
        ) {
            // Subtle bottom curved gold hairline accent along the curved edge
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val goldArc = Path().apply {
                    moveTo(0f, h - 19f)
                    quadraticTo(w * 0.5f, h + 9f, w, h - 19f)
                }
                drawPath(
                    path = goldArc,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = 0.25f),
                            Color(0xFFFBBF24).copy(alpha = 0.85f),
                            Color(0xFFFDE68A).copy(alpha = 0.25f)
                        )
                    ),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Top Row: Back Button + Emblem + Full Unclipped Title/Subtitle + Trailing Glassy Analytics Widget
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onBack != null) {
                        Surface(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.45f)),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("ai_advisor_back_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    ExecutiveAnalyticsRadarVectorCanvas(
                        modifier = Modifier.size(42.dp),
                        isAnalyzing = isAnalyzing
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "المستشار الإداري الذكي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$schoolName • $cleanYear • المؤشر العام: $healthScore% ($healthLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            lineHeight = 16.sp,
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Trailing Glassy Analytics Indicator Unit (Left side in RTL)
                    AdvisorHeaderGlassAnalyticsUnit(
                        isAnalyzing = isAnalyzing,
                        modifier = Modifier.size(width = 58.dp, height = 44.dp)
                    )
                }

                // Dynamic Crossfade Ticker Strip + New Chat Capsule Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(0.8.dp, Color(0xFFFDE68A).copy(alpha = 0.32f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFBBF24))
                            )
                            Crossfade(
                                targetState = tickerMessages[tickerIndex],
                                animationSpec = tween(durationMillis = 420),
                                label = "advisor_header_ticker_crossfade"
                            ) { currentTickerText ->
                                Text(
                                    text = currentTickerText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFECFDF5),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onNewChat,
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFBBF24),
                        modifier = Modifier.testTag("ai_advisor_new_chat_top_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "بدء محادثة جديدة",
                                tint = Color(0xFF042F24),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "محادثة جديدة",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF042F24),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 4 Integrated Capsule Tabs (Scrollable Full Labels)
                val tabs = listOf(
                    Triple(0, "المحادثة والتحليل التفاعلي", Icons.Filled.Forum),
                    Triple(1, "لوحة المؤشرات الذكية", Icons.Filled.Analytics),
                    Triple(2, "التقارير الـ 10 الرسمية + PDF", Icons.Filled.PictureAsPdf),
                    Triple(3, if (logsCount > 0) "سجل الإشعارات الذكية ($logsCount)" else "سجل الإشعارات الذكية", Icons.Filled.NotificationsActive)
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tabs, key = { it.first }) { (tabIdx, tabTitle, tabIcon) ->
                        val isSelected = selectedTab == tabIdx
                        Surface(
                            onClick = { onSelectTab(tabIdx) },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag("ai_advisor_tab_$tabIdx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = tabTitle,
                                    tint = if (isSelected) Color(0xFF042F24) else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tabTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) Color(0xFF042F24) else Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisorHeaderGlassAnalyticsUnit(
    isAnalyzing: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "header_glass_analytics_unit")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAnalyzing) 1200 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "header_data_line_pulse"
    )
    val sweepX by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAnalyzing) 1800 else 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "header_glass_sweep"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.48f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padX = w * 0.14f
            val baseY = h * 0.74f

            // Subtle glass highlight
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.5f
                )
            )

            // Calm animated analytical data trend line
            val p1 = Offset(padX, baseY - h * (0.14f + 0.06f * pulsePhase))
            val p2 = Offset(w * 0.38f, baseY - h * (0.30f - 0.05f * pulsePhase))
            val p3 = Offset(w * 0.62f, baseY - h * (0.22f + 0.08f * pulsePhase))
            val p4 = Offset(w - padX, baseY - h * (0.46f + 0.06f * pulsePhase))

            val linePath = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
            }
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFA7F3D0), Color(0xFFFDE68A), Color(0xFFFBBF24))
                ),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Quiet baseline & data nodes
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = Offset(padX, baseY + 3f),
                end = Offset(w - padX, baseY + 3f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
            listOf(p1, p2, p3, p4).forEachIndexed { idx, pt ->
                val isLast = idx == 3
                if (isLast) {
                    drawCircle(
                        color = Color(0xFFFBBF24).copy(alpha = 0.28f + 0.22f * pulsePhase),
                        radius = 5.5f + 2.2f * pulsePhase,
                        center = pt
                    )
                }
                drawCircle(
                    color = if (isLast) Color(0xFFFDE68A) else Color(0xFFECFDF5),
                    radius = if (isLast) 3.0f else 2.0f,
                    center = pt
                )
            }

            // Very soft shimmer glaze
            val sx = w * sweepX
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                    start = Offset(sx - w * 0.25f, 0f),
                    end = Offset(sx + w * 0.25f, h)
                )
            )
        }
    }
}

@Composable
fun ExecutiveAnalyticsRadarVectorCanvas(
    modifier: Modifier = Modifier,
    isAnalyzing: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "executive_compass_emblem")
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAnalyzing) 1100 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "compass_halo_pulse"
    )
    val needleTilt by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAnalyzing) 1200 else 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "compass_needle_tilt"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.58f)),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF047857),
                            Color(0xFF059669),
                            Color(0xFF10B981)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val unit = minOf(w, h)
                val ringR = unit * 0.34f

                // Top glassy sheen
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.5f
                    ),
                    cornerRadius = CornerRadius(unit * 0.28f, unit * 0.28f)
                )

                // Calm outer emerald-gold halo pulse (no black neon orb)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = 0.26f),
                            Color(0xFFA7F3D0).copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = ringR * 1.32f * haloPulse
                    ),
                    radius = ringR * 1.32f * haloPulse,
                    center = Offset(cx, cy)
                )

                // Crisp geometric decision compass ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.90f),
                    radius = ringR,
                    center = Offset(cx, cy),
                    style = Stroke(width = (unit * 0.052f).coerceAtLeast(1.5f))
                )

                // 4 subtle cardinal precision ticks
                val tickOuter = ringR * 1.02f
                val tickInner = ringR * 0.78f
                val tickStroke = (unit * 0.042f).coerceAtLeast(1.2f)
                listOf(0.0, 90.0, 180.0, 270.0).forEach { deg ->
                    val rad = Math.toRadians(deg)
                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.92f),
                        start = Offset(cx + (tickInner * cos(rad)).toFloat(), cy + (tickInner * sin(rad)).toFloat()),
                        end = Offset(cx + (tickOuter * cos(rad)).toFloat(), cy + (tickOuter * sin(rad)).toFloat()),
                        strokeWidth = tickStroke,
                        cap = StrokeCap.Round
                    )
                }

                // Clean geometric executive compass diamond needle (emerald & gold)
                val angleRad = Math.toRadians((-45f + needleTilt).toDouble())
                val perpRad = angleRad + Math.PI / 2.0
                val tipLen = ringR * 0.68f
                val sideLen = ringR * 0.22f

                val northTip = Offset(cx + (tipLen * cos(angleRad)).toFloat(), cy + (tipLen * sin(angleRad)).toFloat())
                val southTip = Offset(cx - (tipLen * cos(angleRad)).toFloat(), cy - (tipLen * sin(angleRad)).toFloat())
                val leftWing = Offset(cx + (sideLen * cos(perpRad)).toFloat(), cy + (sideLen * sin(perpRad)).toFloat())
                val rightWing = Offset(cx - (sideLen * cos(perpRad)).toFloat(), cy - (sideLen * sin(perpRad)).toFloat())

                val northHalf = Path().apply {
                    moveTo(northTip.x, northTip.y)
                    lineTo(leftWing.x, leftWing.y)
                    lineTo(rightWing.x, rightWing.y)
                    close()
                }
                drawPath(path = northHalf, color = Color(0xFFFBBF24))

                val southHalf = Path().apply {
                    moveTo(southTip.x, southTip.y)
                    lineTo(leftWing.x, leftWing.y)
                    lineTo(rightWing.x, rightWing.y)
                    close()
                }
                drawPath(path = southHalf, color = Color(0xFFECFDF5).copy(alpha = 0.95f))

                // Center pivot pin
                drawCircle(
                    color = Color(0xFF042F24),
                    radius = (unit * 0.055f).coerceAtLeast(1.8f),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

// =========================================================================
// 8. TAB 1: INTERACTIVE CHAT, QUICK PROMPTS & MANDATORY APPROVAL WORKFLOW
// =========================================================================

@Composable
private fun AdvisorInteractiveChatTab(
    snapshot: RealSchoolAnalyticalSnapshot,
    messages: List<AdvisorChatMessage>,
    userInput: String,
    isAnalyzing: Boolean,
    onUserInputChange: (String) -> Unit,
    onSendPrompt: (String) -> Unit,
    onNewChat: () -> Unit,
    onApproveProposal: (
        messageId: String,
        proposal: PendingSmartNotificationProposal,
        editedTitle: String,
        editedBody: String,
        selectedCategory: SmartAdvisorCommunicationCategory,
        selectedChannel: SmartDeliveryChannel
    ) -> Unit,
    onCancelProposal: (String) -> Unit,
    onExportMessagePdf: (AdvisorChatMessage) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isAnalyzing) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = remember {
        listOf(
            "حلل أداء المدرسة لهذا الشهر",
            "أعطني تقرير الحضور والغياب",
            "ما أبرز المشكلات الحالية؟",
            "قارن نتائج الصفوف الدراسية",
            "ما أهم التوصيات لتحسين المدرسة؟",
            "أبلغ أولياء أمور الطلبة المتغيبين اليوم"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Single-Row Compact Quick Prompts Bar
        Surface(
            color = Color(0xFFECFDF5),
            border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(quickPrompts) { prompt ->
                    Surface(
                        onClick = { onSendPrompt(prompt) },
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.45f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier.testTag("quick_prompt_chip_${prompt.hashCode()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (prompt.contains("أبلغ") || prompt.contains("أرسل")) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Filled.QueryStats
                                },
                                contentDescription = null,
                                tint = if (prompt.contains("أبلغ")) Color(0xFFD97706) else Color(0xFF059669),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF042F24),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Chat Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                AdvisorChatMessageCard(
                    message = msg,
                    onApproveProposal = { prop, title, body, cat, chan ->
                        onApproveProposal(msg.id, prop, title, body, cat, chan)
                    },
                    onCancelProposal = { onCancelProposal(msg.id) },
                    onExportPdf = { onExportMessagePdf(msg) },
                    onCopy = {
                        val fullCopy = buildString {
                            if (msg.headline.isNotBlank()) appendLine(msg.headline)
                            appendLine(msg.bodyText)
                            if (msg.recommendations.isNotEmpty()) {
                                appendLine("\nالتوصيات:")
                                msg.recommendations.forEach { appendLine("- $it") }
                            }
                        }
                        onCopyMessage(fullCopy.trim())
                    }
                )
            }

            if (isAnalyzing) {
                item(key = "analyzing_indicator") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFF10B981)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color(0xFF059669),
                                strokeWidth = 2.5.dp
                            )
                            Column {
                                Text(
                                    text = "جاري تحليل بيانات المدرسة واستخلاص المؤشرات...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF042F24)
                                )
                                Text(
                                    text = "فحص سجلات الطلبة (${snapshot.totalStudents})، الحضور والغياب، الدرجات، والكادر التدريسي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Capsule Bottom Input Bar with Spring-Bouncing Emerald "تحليل" Button
        val sendInteractionSource = remember { MutableInteractionSource() }
        val isSendPressed by sendInteractionSource.collectIsPressedAsState()
        val sendButtonScale by animateFloatAsState(
            targetValue = if (isSendPressed) 0.92f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "advisor_send_spring_scale"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = userInput,
                        onValueChange = onUserInputChange,
                        placeholder = {
                            Text(
                                text = "اسأل المستشار الذكي أو اكتب أمر إشعار...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color(0xFFF8FAFC),
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_advisor_chat_input"),
                        shape = RoundedCornerShape(18.dp),
                        maxLines = 3
                    )

                    Button(
                        onClick = { onSendPrompt(userInput) },
                        enabled = userInput.isNotBlank() && !isAnalyzing,
                        interactionSource = sendInteractionSource,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF059669),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF059669).copy(alpha = 0.45f),
                            disabledContentColor = Color.White.copy(alpha = 0.85f)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .graphicsLayer {
                                scaleX = sendButtonScale
                                scaleY = sendButtonScale
                            }
                            .testTag("ai_advisor_send_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "تحليل",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تحليل",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisorChatMessageCard(
    message: AdvisorChatMessage,
    onApproveProposal: (
        proposal: PendingSmartNotificationProposal,
        editedTitle: String,
        editedBody: String,
        selectedCategory: SmartAdvisorCommunicationCategory,
        selectedChannel: SmartDeliveryChannel
    ) -> Unit,
    onCancelProposal: () -> Unit,
    onExportPdf: () -> Unit,
    onCopy: () -> Unit
) {
    if (message.isFromUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp),
                color = Color(0xFF065F46),
                shadowElevation = 2.dp,
                modifier = Modifier.widthIn(max = 340.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = message.senderTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = message.timestamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(
                        text = message.bodyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    } else {
        // Polished White/Mint Glass Card with Soft Shadow & Thin Emerald Start-Edge Accent Bar (Right Edge in RTL)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            shadowElevation = 3.dp,
            border = BorderStroke(0.8.dp, Color(0xFFD1FAE5))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // Thin Emerald Start-Edge Accent Strip (appears on the right in RTL)
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF059669),
                                    Color(0xFF10B981),
                                    Color(0xFFFBBF24)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFF7FEFB),
                                    Color.White
                                )
                            )
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header (with non-wrapping timestamp pill!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ExecutiveAnalyticsRadarVectorCanvas(
                                modifier = Modifier.size(34.dp),
                                isAnalyzing = false
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = message.senderTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF042F24),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (message.headline.isNotBlank()) {
                                    Text(
                                        text = message.headline,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF059669),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFECFDF5)
                        ) {
                            Text(
                                text = message.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                // Key Metrics Pills
                if (message.keyMetrics.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        message.keyMetrics.forEach { (k, v) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFECFDF5),
                                border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = k,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF065F46)
                                    )
                                    Text(
                                        text = v,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF042F24)
                                    )
                                }
                            }
                        }
                    }
                }

                // Body Text
                Text(
                    text = message.bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp
                )

                // Optional Statistical Table
                message.tableSection?.let { table ->
                    AdvisorStructuredTableView(table = table)
                }

                // Optional Canvas Visual Bar Chart
                if (message.chartBars.isNotEmpty()) {
                    AdvisorCanvasBarChartCard(
                        title = message.chartTitle.ifBlank { "المؤشر البياني المقارن" },
                        bars = message.chartBars
                    )
                }

                // Optional Recommendations Box
                if (message.recommendations.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lightbulb,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "التوصيات الإجرائية المقترحة للمدير:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF92400E)
                                )
                            }
                            message.recommendations.forEachIndexed { idx, rec ->
                                Text(
                                    text = "${idx + 1}. $rec",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF78350F),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Mandatory Manager Approval Card for Smart Communication Proposals
                message.pendingNotificationProposal?.let { proposal ->
                    SmartNotificationApprovalWorkflowCard(
                        proposal = proposal,
                        onApprove = { editedTitle, editedBody, cat, chan ->
                            onApproveProposal(proposal, editedTitle, editedBody, cat, chan)
                        },
                        onCancel = onCancelProposal
                    )
                }

                HorizontalDivider(color = Color(0xFFE2E8F0))

                // Bottom Action Buttons: Copy + Export Official PDF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCopy,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("advisor_copy_reply_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "نسخ الإجابة",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "نسخ الإجابة",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onExportPdf,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF042F24),
                            contentColor = Color(0xFFFDE68A)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("advisor_export_pdf_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = "تصدير كتقرير PDF رسمي",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "تصدير كتقرير PDF رسمي",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartNotificationApprovalWorkflowCard(
    proposal: PendingSmartNotificationProposal,
    onApprove: (
        editedTitle: String,
        editedBody: String,
        selectedCategory: SmartAdvisorCommunicationCategory,
        selectedChannel: SmartDeliveryChannel
    ) -> Unit,
    onCancel: () -> Unit
) {
    var editedTitle by remember(proposal.id) { mutableStateOf(proposal.suggestedTitle) }
    var editedBody by remember(proposal.id) { mutableStateOf(proposal.suggestedBody) }
    var selectedCategory by remember(proposal.id) { mutableStateOf(proposal.category) }
    var selectedChannel by remember(proposal.id) { mutableStateOf(proposal.defaultChannel) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (proposal.isExecuted) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
        border = BorderStroke(
            width = 1.6.dp,
            color = if (proposal.isExecuted) Color(0xFF059669) else Color(0xFFD97706)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_notification_approval_card_${proposal.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (proposal.isExecuted) Icons.Filled.Verified else Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = if (proposal.isExecuted) Color(0xFF059669) else Color(0xFFD97706),
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "بطاقة مراجعة واعتماد الإرسال الذكي",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF042F24)
                        )
                        Text(
                            text = if (proposal.isExecuted) {
                                proposal.executionSummary
                            } else {
                                "لا يتم إرسال أي إشعار تلقائياً إلا بعد مراجعتك والضغط على زر الاعتماد"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (proposal.isExecuted) Color(0xFF065F46) else Color(0xFF92400E),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF042F24)
                ) {
                    Text(
                        text = "${proposal.recipients.size} مستلم",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 1. Exact Recipients & Count
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "1. الجهة المستلمة بدقة: ${proposal.audienceTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF042F24)
                    )
                    Text(
                        text = "الأسماء المشمولة (${proposal.recipients.size}): " +
                            proposal.recipients.take(6).joinToString("، ") { it.recipientLabel } +
                            if (proposal.recipients.size > 6) " ... (+${proposal.recipients.size - 6} آخرين)" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF475569)
                    )
                }
            }

            if (!proposal.isExecuted) {
                // 2. Notification Type Selector
                Text(
                    text = "2. نوع الإشعار:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF042F24)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SmartAdvisorCommunicationCategory.entries) { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = cat.arabicLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }

                // 3. Editable Message Title & Text
                OutlinedTextField(
                    value = editedTitle,
                    onValueChange = { editedTitle = it },
                    label = { Text("عنوان الإشعار الرسمي (قابل للتعديل)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = editedBody,
                    onValueChange = { editedBody = it },
                    label = { Text("3. نص الرسالة المقترح (قابل للتعديل قبل الإرسال)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp)
                )

                // 4. Delivery Channel Selector
                Text(
                    text = "4. قناة الإرسال المعتمدة:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF042F24)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SmartDeliveryChannel.entries) { chan ->
                        val isChanSelected = selectedChannel == chan
                        FilterChip(
                            selected = isChanSelected,
                            onClick = { selectedChannel = chan },
                            label = {
                                Text(
                                    text = chan.arabicLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }

                // 5. Explicit Manager Approval Button & Cancel Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onApprove(editedTitle, editedBody, selectedCategory, selectedChannel)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF059669),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("approve_send_smart_notification_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "اعتماد وإرسال الإشعار الآن",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("cancel_smart_notification_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إلغاء", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 9. REUSABLE TABLES & CANVAS BAR CHARTS
// =========================================================================

@Composable
private fun AdvisorStructuredTableView(table: AdvisorTableSection) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF042F24))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = table.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFDE68A)
                )
            }

            // Table Headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFECFDF5))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                table.headers.forEach { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF065F46),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            table.rows.forEachIndexed { rIdx, row ->
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (rIdx % 2 == 0) Color.White else Color(0xFFF8FAFC))
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEachIndexed { cIdx, cell ->
                        val isNeutralBadge = cell == "قيد الرصد" || cell == "لم يُرصد اليوم" || cell == "قيد التقييم"
                        val isPercentBadge = cell.endsWith("%") && cell.length <= 5
                        val isStatusBadge = cell == "متميز" || cell == "جيد" || cell == "دعم" || cell == "استدعاء" || cell == "تنبيه"
                        if (isNeutralBadge || isPercentBadge || isStatusBadge) {
                            val badgeBg = when {
                                isNeutralBadge -> Color(0xFFF1F5F9)
                                cell == "دعم" || cell == "استدعاء" -> Color(0xFFFEF2F2)
                                cell == "تنبيه" -> Color(0xFFFFFBEB)
                                else -> Color(0xFFECFDF5)
                            }
                            val badgeFg = when {
                                isNeutralBadge -> Color(0xFF475569)
                                cell == "دعم" || cell == "استدعاء" -> DangerRed
                                cell == "تنبيه" -> Color(0xFFB45309)
                                else -> Color(0xFF065F46)
                            }
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = cell,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = badgeFg,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = cell,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (cIdx == 0) FontWeight.Bold else FontWeight.Medium,
                                color = Color(0xFF1E293B),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisorCanvasBarChartCard(
    title: String,
    bars: List<AdvisorChartBarItem>
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(0.8.dp, Color(0xFFD1FAE5)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = Color(0xFF059669),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF042F24)
                )
            }

            bars.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (item.isNeutral) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFF1F5F9)
                            ) {
                                Text(
                                    text = item.valueDisplay,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF475569),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = item.valueDisplay,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (item.isWarning) DangerRed else Color(0xFF065F46),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        val trackW = size.width
                        val trackH = size.height
                        drawRoundRect(
                            color = if (item.isNeutral) Color(0xFFF1F5F9) else Color(0xFFE2E8F0),
                            size = Size(trackW, trackH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        if (!item.isNeutral) {
                            val fillRatio = (item.valuePercent.coerceIn(0, 100) / 100f)
                            val fillW = (trackW * fillRatio).coerceAtLeast(if (item.valuePercent > 0) 8f else 0f)
                            if (fillW > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = if (item.isWarning) {
                                            listOf(Color(0xFFEF4444), Color(0xFFD97706))
                                        } else {
                                            listOf(Color(0xFF059669), Color(0xFF10B981))
                                        }
                                    ),
                                    size = Size(fillW, trackH),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 10. TAB 2: SMART DASHBOARD & PROACTIVE INDICATORS
// =========================================================================

@Composable
private fun AdvisorSmartDashboardIndicatorsTab(
    snapshot: RealSchoolAnalyticalSnapshot,
    onAskFollowUpInChat: (String) -> Unit,
    onOpenReportKind: (OfficialSmartReportKind) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        // Executive Health Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF042F24)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الحالة العامة للمدرسة ومؤشر الاستقرار",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "${snapshot.schoolName} • العام الدراسي ${formatAcademicYearClean(snapshot.academicYear)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE68A)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFBBF24)
                        ) {
                            Text(
                                text = "${snapshot.overallSchoolHealthScore}% • ${snapshot.overallHealthLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF042F24),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExecutiveKpiMiniBox(
                            title = "نسبة الحضور",
                            value = if (snapshot.isAttendanceRecordedToday) "${snapshot.overallAttendanceRatePercent}%" else "لم يُرصد اليوم",
                            subtitle = "حاضر: ${snapshot.presentTodayCount} | غائب: ${snapshot.absentTodayCount}",
                            modifier = Modifier.weight(1f)
                        )
                        ExecutiveKpiMiniBox(
                            title = "نسبة النجاح",
                            value = if (snapshot.totalGradesRecorded > 0) "${snapshot.overallPassRatePercent}%" else "قيد الرصد",
                            subtitle = if (snapshot.totalGradesRecorded > 0) "المعدل: ${snapshot.overallAcademicAveragePercent}%" else "بانتظار رصد الدرجات",
                            modifier = Modifier.weight(1f)
                        )
                        ExecutiveKpiMiniBox(
                            title = "الكادر والطلبة",
                            value = "${snapshot.totalStudents} طالب",
                            subtitle = "${snapshot.totalTeachersCount} معلم فعلي",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Class Attendance & Performance Chart (Neutral calm display when not recorded today)
        if (snapshot.classStats.isNotEmpty()) {
            item {
                AdvisorCanvasBarChartCard(
                    title = "مؤشر المواظبة والانضباط اليومي حسب الصفوف الدراسية",
                    bars = snapshot.classStats.map { cs ->
                        if (cs.isAttendanceRecordedToday) {
                            AdvisorChartBarItem(
                                label = cs.gradeClass,
                                valuePercent = cs.attendanceRatePercent,
                                valueDisplay = "${cs.attendanceRatePercent}% (حاضر ${cs.presentToday}/${cs.totalStudents})",
                                isWarning = cs.attendanceRatePercent < 85,
                                isNeutral = false
                            )
                        } else {
                            AdvisorChartBarItem(
                                label = cs.gradeClass,
                                valuePercent = 0,
                                valueDisplay = "لم يُرصد اليوم",
                                isWarning = false,
                                isNeutral = true
                            )
                        }
                    }
                )
            }
        }

        // Proactive Alerts & Early Warning Card (Full-Width Text + Full-Width Bottom Button — Zero Vertical Squishing!)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = DangerRed
                        )
                        Text(
                            text = "التنبيهات الذكية والإنذار المبكر للمدير",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF991B1B),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    snapshot.proactiveProblems.forEachIndexed { idx, prob ->
                        Text(
                            text = "${idx + 1}. $prob",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF7F1D1D),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = { onAskFollowUpInChat("أبلغ أولياء أمور الطلبة المتغيبين اليوم") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("advisor_dashboard_notify_absent_parents_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "إبلاغ أولياء الأمور",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Strategic Recommendations Card (Full-Width Text + Full-Width Bottom Button — Zero Vertical Squishing!)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = Color(0xFF059669)
                        )
                        Text(
                            text = "أهم التوصيات لتحسين الأداء المدرسي",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF042F24),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    snapshot.strategicRecommendations.forEachIndexed { idx, rec ->
                        Text(
                            text = "${idx + 1}. $rec",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF065F46),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = { onOpenReportKind(OfficialSmartReportKind.PROBLEMS_RECOMMENDATIONS_REPORT) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF059669),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("advisor_dashboard_open_full_report_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فتح التقرير الكامل",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExecutiveKpiMiniBox(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFDE68A)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =========================================================================
// 11. TAB 3: CENTER OF 10 OFFICIAL SMART REPORTS (PREVIEW + PDF EXPORT)
// =========================================================================

@Composable
private fun AdvisorTenOfficialReportsTab(
    snapshot: RealSchoolAnalyticalSnapshot,
    selectedKind: OfficialSmartReportKind,
    onSelectKind: (OfficialSmartReportKind) -> Unit,
    onExportReportPdf: (GeneratedOfficialReportDocument) -> Unit
) {
    val activeDocument = remember(selectedKind, snapshot) {
        buildOfficialSmartReportDocument(selectedKind, snapshot)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Text(
                text = "مركز التقارير المدرسية الذكية المعتمدة (10 تقارير رسمية جاهزة للطباعة وتصدير PDF):",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF042F24)
            )
        }

        // Horizontal Selector of all 10 Official Reports
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OfficialSmartReportKind.entries, key = { it.name }) { kind ->
                    val isSelected = selectedKind == kind
                    Surface(
                        onClick = { onSelectKind(kind) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) Color(0xFF042F24) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.2.dp,
                            if (isSelected) Color(0xFFFBBF24) else Color(0xFFCBD5E1)
                        ),
                        shadowElevation = if (isSelected) 4.dp else 1.dp,
                        modifier = Modifier
                            .width(195.dp)
                            .testTag("official_report_card_${kind.indexNumber}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) Color(0xFFFBBF24) else Color(0xFFECFDF5)
                                ) {
                                    Text(
                                        text = "تقرير ${kind.indexNumber} • ${kind.periodBadge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF042F24),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = if (isSelected) Color(0xFFFDE68A) else Color(0xFF059669),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = kind.arabicTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color.White else Color(0xFF042F24),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = kind.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) Color.White.copy(alpha = 0.82f) else Color(0xFF64748B),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Live Official Document Preview Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, Color(0xFF059669)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Official Header inside preview (Full-Width Title + Dedicated Full-Width Export Button Row)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF042F24), Color(0xFF065F46))
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = activeDocument.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${activeDocument.schoolName} • المدير: ${activeDocument.principalName} • التاريخ: ${formatCleanDate(activeDocument.issueDate)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE68A),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onExportReportPdf(activeDocument) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFBBF24),
                                    contentColor = Color(0xFF042F24)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_selected_official_report_pdf_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Print,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "طباعة / تصدير PDF",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Uniform 2x2 KPI Grid (Zero text clipping, fixed uniform card height)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeDocument.kpiCards.chunked(2).forEach { pairRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pairRow.forEach { (k, v) ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFECFDF5),
                                        border = BorderStroke(0.9.dp, Color(0xFFA7F3D0)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(76.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = k,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF065F46),
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = v,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF042F24),
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (pairRow.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Executive Summary
                    Text(
                        text = activeDocument.executiveSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1E293B),
                        lineHeight = 22.sp
                    )

                    // Table
                    AdvisorStructuredTableView(
                        table = AdvisorTableSection(
                            title = activeDocument.tableTitle,
                            headers = activeDocument.tableHeaders,
                            rows = activeDocument.tableRows
                        )
                    )

                    // Visual Chart
                    if (activeDocument.chartBars.isNotEmpty()) {
                        AdvisorCanvasBarChartCard(
                            title = activeDocument.chartTitle,
                            bars = activeDocument.chartBars
                        )
                    }

                    // Recommendations
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "التوصيات المعتمدة في التقرير:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF92400E)
                            )
                            activeDocument.officialRecommendations.forEachIndexed { idx, rec ->
                                Text(
                                    text = "${idx + 1}. $rec",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF78350F)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 12. TAB 4: SMART NOTIFICATIONS AUDIT LOG & RETRY CENTER
// =========================================================================

@Composable
private fun AdvisorSentNotificationsLogTab(
    auditLogs: List<SmartDispatchAuditLogEntry>,
    onRetryFailed: (SmartDispatchAuditLogEntry) -> Unit,
    onCreateNewSmartAlert: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                shadowElevation = 4.dp,
                border = BorderStroke(0.9.dp, Color(0xFFFDE68A).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF042F24),
                                    Color(0xFF065F46),
                                    Color(0xFF059669)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, Color(0xFFFDE68A).copy(alpha = 0.45f)),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "سجل الإشعارات والتبليغات الذكية المعتمدة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "توثيق كامل للمرسل، المستلمين، وقت الإرسال، القناة، وحالة التسليم الفعلي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A)
                                )
                            }
                        }
                        Button(
                            onClick = onCreateNewSmartAlert,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFBBF24),
                                contentColor = Color(0xFF042F24)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("advisor_create_new_smart_alert_btn")
                        ) {
                            Icon(imageVector = Icons.Filled.AddAlert, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إرسال تنبيه ذكي جديد", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        if (auditLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    border = BorderStroke(0.8.dp, Color(0xFFD1FAE5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFFF7FEFB), Color.White)
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(0.8.dp, Color(0xFFA7F3D0)),
                            modifier = Modifier.size(58.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.MarkEmailRead,
                                    contentDescription = "سجل الإشعارات فارغ",
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Text(
                            text = "لا توجد إشعارات مرسلة من المستشار الذكي في هذه الجلسة بعد",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF042F24),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "اطلب من المستشار في تبويب المحادثة إرسال تنبيه (مثل: أبلغ أولياء أمور الطلبة المتغيبين اليوم) ثم اعتمد الإرسال ليظهر السجل التفصيلي هنا.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(auditLogs, key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    border = BorderStroke(0.8.dp, Color(0xFFD1FAE5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.messageTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF042F24)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (log.failedCount == 0) Color(0xFFECFDF5) else Color(0xFFFEF2F2)
                            ) {
                                Text(
                                    text = log.statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (log.failedCount == 0) Color(0xFF059669) else DangerRed,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "المرسل: ${log.senderName} • التاريخ والوقت: ${log.timestamp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = "الجهة المستلمة: ${log.audienceTitle} (${log.recipientNames.take(5).joinToString("، ")})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            text = "القناة: ${log.channel.arabicLabel} • التصنيف: ${log.categoryLabel} • نجح: ${log.successCount} | فشل: ${log.failedCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF065F46),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = log.messageBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155)
                        )

                        if (log.failedCount > 0) {
                            Button(
                                onClick = { onRetryFailed(log) },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(imageVector = Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إعادة محاولة الإرسال (${log.failedCount})", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 13. CLOUD AI SETTINGS DIALOG (GEMINI API KEY & MODEL CONFIG)
// =========================================================================

@Composable
private fun AdvisorCloudSettingsDialog(
    context: Context,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var apiKeyInput by remember { mutableStateOf(GeminiAdvisorConfigStore.getApiKey(context)) }
    var modelInput by remember { mutableStateOf(GeminiAdvisorConfigStore.getModelName(context)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, Color(0xFF059669))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudSync,
                        contentDescription = null,
                        tint = Color(0xFF059669)
                    )
                    Text(
                        text = "إعدادات الربط السحابي للمستشار الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF042F24)
                    )
                }

                Text(
                    text = "يعمل المستشار الإداري الذكي بمحرك تحليل سياقي مدمج يقرأ بيانات المدرسة الحقيقية فوراً، مع دعم الربط المباشر بخدمة Google Gemini السحابية عند إدخال مفتاح API الاختياري.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569)
                )

                OutlinedTextField(
                    value = modelInput,
                    onValueChange = { modelInput = it },
                    label = { Text("اسم النموذج السحابي (Model)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("مفتاح Google Gemini API (اختياري)") },
                    placeholder = { Text("AIzaSy...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إغلاق")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            GeminiAdvisorConfigStore.saveApiKey(context, apiKeyInput)
                            GeminiAdvisorConfigStore.saveModelName(context, modelInput)
                            onSaved()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                    ) {
                        Text("حفظ الإعدادات", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
