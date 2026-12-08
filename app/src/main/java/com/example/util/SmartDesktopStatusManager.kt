package com.example.util

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.example.model.AttendanceEntry
import com.example.model.AttendanceStatus
import com.example.model.StudentRecord
import com.example.model.UserAccount
import com.example.viewmodel.SchoolViewModel
import com.example.widget.StudentStatusWidgetProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DesktopWidgetSnapshot(
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val statusCode: String,
    val isNewYearSeason: Boolean
)

object SmartDesktopStatusManager {
    private const val PREFS = "smart_desktop_status_prefs"
    private val ALL_ALIASES = listOf(
        ".MainActivityDefault", ".MainActivityRamadan", ".MainActivityNewYear",
        ".MainActivityHonor", ".MainActivityNational", ".MainActivityMawlid",
        ".MainActivityAbsent", ".MainActivityLate", ".MainActivityExcused"
    )

    fun isNewYearSeasonNow(): Boolean {
        val cal = Calendar.getInstance()
        val m = cal.get(Calendar.MONTH)
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return m == Calendar.DECEMBER || (m == Calendar.JANUARY && d <= 10)
    }

    fun shouldBlockLegacyThemeIconSwitch(context: Context): Boolean {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val status = sp.getString("status_code", "") ?: ""
        return status in setOf("ABSENT", "LATE", "EXCUSED") || isNewYearSeasonNow()
    }

    fun readSavedSnapshot(context: Context): DesktopWidgetSnapshot {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ny = isNewYearSeasonNow()
        return DesktopWidgetSnapshot(
            title = sp.getString("title", "مدرستي الذكية") ?: "مدرستي الذكية",
            subtitle = sp.getString("subtitle", if (ny) "كل عام وأنتم بخير" else "متابعة الدوام اليومي") ?: "متابعة الدوام اليومي",
            badgeText = sp.getString("badge", if (ny) "عام سعيد" else "جاهز") ?: "جاهز",
            statusCode = sp.getString("status_code", "NONE") ?: "NONE",
            isNewYearSeason = ny
        )
    }

    private fun normalizeDigits(s: String): String = buildString {
        for (ch in s.trim()) append(when (ch) {
            in '٠'..'٩' -> ('0' + (ch - '٠'))
            in '۰'..'۹' -> ('0' + (ch - '۰'))
            else -> ch
        })
    }

    private fun isTodayDate(raw: String): Boolean {
        val clean = normalizeDigits(raw)
        if (clean.isBlank()) return false
        val now = Date()
        val fmts = listOf("yyyy-MM-dd", "dd-MM-yyyy", "yyyy/MM/dd", "dd/MM/yyyy")
        return fmts.any { SimpleDateFormat(it, Locale.US).format(now) == clean }
    }

    fun syncFromState(context: Context, user: UserAccount?, students: List<StudentRecord>, attendance: List<AttendanceEntry>) {
        val ny = isNewYearSeasonNow()
        val role = user?.role?.name?.uppercase().orEmpty()
        val isFamily = role == "STUDENT" || role == "PARENT" || role == "GUARDIAN"

        val matchedStudents = if (user != null && isFamily) {
            students.filter { s ->
                if (role == "STUDENT") {
                    s.studentUsername.equals(user.username, true) || s.id == user.id || s.studentName.equals(user.fullName, true)
                } else {
                    s.parentUsername.equals(user.username, true) ||
                        (user.phone.isNotBlank() && s.parentPhone == user.phone) ||
                        s.parentName.equals(user.fullName, true)
                }
            }
        } else emptyList()

        val ids = matchedStudents.map { it.id }.toSet()
        val names = matchedStudents.map { it.studentName.trim() }.toSet()
        val todayEntries = attendance.filter { e ->
            isTodayDate(e.date) && (e.studentId in ids || e.studentName.trim() in names)
        }
        val priority = mapOf(
            AttendanceStatus.ABSENT to 5, AttendanceStatus.LATE to 4, AttendanceStatus.EXCUSED to 3,
            AttendanceStatus.PRESENT to 2, AttendanceStatus.HOLIDAY to 1, AttendanceStatus.UNRECORDED to 0
        )
        val topEntry = todayEntries.maxByOrNull { priority[it.status] ?: 0 }
        val targetStatus = topEntry?.status

        val targetAlias = when (targetStatus) {
            AttendanceStatus.ABSENT -> ".MainActivityAbsent"
            AttendanceStatus.LATE -> ".MainActivityLate"
            AttendanceStatus.EXCUSED -> ".MainActivityExcused"
            else -> if (ny) ".MainActivityNewYear" else ".MainActivityDefault"
        }

        val title = topEntry?.studentName?.ifBlank { null }
            ?: matchedStudents.firstOrNull()?.studentName?.ifBlank { null }
            ?: "مدرستي الذكية"
        val subtitle = when {
            topEntry != null -> "${topEntry.gradeClass}${topEntry.sectionName}".trim().ifBlank { "سجل دوام اليوم" }
            ny -> "كل عام وأنتم بخير • عام دراسي سعيد"
            else -> "متابعة الدوام والحضور اليومي"
        }
        val badge = when (targetStatus) {
            AttendanceStatus.ABSENT -> "غائب اليوم"
            AttendanceStatus.LATE -> "متأخر اليوم"
            AttendanceStatus.EXCUSED -> "مجاز اليوم"
            AttendanceStatus.PRESENT -> "حاضر ✓"
            AttendanceStatus.HOLIDAY -> "عطلة رسمية"
            else -> if (ny) "عام سعيد" else "بانتظار الرصد"
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("title", title)
            .putString("subtitle", subtitle)
            .putString("badge", badge)
            .putString("status_code", targetStatus?.name ?: "NONE")
            .putString("pending_alias", targetAlias)
            .apply()

        StudentStatusWidgetProvider.refreshAll(context)
        if (isFamily) maybeAutoRequestWidgetPin(context)
    }

    private fun maybeAutoRequestWidgetPin(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (sp.getBoolean("widget_pin_requested", false)) return
        val mgr = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, StudentStatusWidgetProvider::class.java)
        if (mgr.getAppWidgetIds(provider).isNotEmpty()) {
            sp.edit().putBoolean("widget_pin_requested", true).apply()
            return
        }
        if (mgr.isRequestPinAppWidgetSupported) {
            sp.edit().putBoolean("widget_pin_requested", true).apply()
            runCatching { mgr.requestPinAppWidget(provider, null, null) }
        }
    }

    fun applyPendingLauncherIcon(context: Context) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val desired = sp.getString("pending_alias", null)
            ?: if (isNewYearSeasonNow()) ".MainActivityNewYear" else ".MainActivityDefault"
        val pm = context.packageManager
        val pkg = context.packageName
        val clsPrefix = "com.example"
        val targetComp = ComponentName(pkg, "$clsPrefix$desired")
        val targetState = runCatching { pm.getComponentEnabledSetting(targetComp) }.getOrDefault(-1)
        val alreadyActive = (targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) && ALL_ALIASES.none { alias ->
            if (alias == desired) false else {
                val st = runCatching { pm.getComponentEnabledSetting(ComponentName(pkg, "$clsPrefix$alias")) }.getOrDefault(-1)
                st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (alias == ".MainActivityDefault" && st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            }
        }
        if (alreadyActive) return
        runCatching {
            pm.setComponentEnabledSetting(targetComp, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        }
        for (alias in ALL_ALIASES) {
            if (alias != desired) {
                runCatching {
                    pm.setComponentEnabledSetting(ComponentName(pkg, "$clsPrefix$alias"), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                }
            }
        }
        sp.edit().putString("applied_alias", desired).apply()
    }
}

@Composable
fun SmartDesktopStatusEffect(viewModel: SchoolViewModel) {
    val context = LocalContext.current
    val user by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    LaunchedEffect(user?.id, user?.role, students.size, attendance) {
        SmartDesktopStatusManager.syncFromState(context, user, students, attendance)
    }
}
