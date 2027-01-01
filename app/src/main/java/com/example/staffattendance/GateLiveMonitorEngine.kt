package com.example.staffattendance

import com.example.model.FirebaseConfigConstants
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

enum class GatePersonStatus(val label: String) {
    PRESENT("حاضر"),
    LATE("متأخر"),
    CHECKED_OUT("انصرف"),
    PENDING("تبقّى لم يدخل"),
    ABSENT("غائب"),
    EXCUSED("مجاز")
}

enum class GateShiftPhase(val title: String) {
    HOLIDAY("يوم عطلة"),
    BEFORE_SHIFT("قبل بدء الدوام"),
    ON_TIME("بوابة الحضور مفتوحة"),
    LATE_WINDOW("فترة التأخير"),
    ABSENT_CUTOFF("تجاوز مهلة الدخول"),
    CHECKOUT_WINDOW("بوابة الانصراف"),
    AFTER_SHIFT("خارج أوقات الدوام")
}

data class GateLivePersonRow(
    val id: String,
    val fullName: String,
    val isStudent: Boolean,
    val subtitle: String,
    val gradeClass: String,
    val sectionName: String,
    val status: GatePersonStatus,
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val methodOrNote: String = "",
    val updatedAtMs: Long = 0L
)

data class GateLiveSnapshot(
    val todayIso: String,
    val shiftTypeLabel: String,
    val shiftStart: String,
    val shiftEnd: String,
    val phase: GateShiftPhase,
    val phaseSubtitle: String,
    val isHolidayOrClosed: Boolean,
    val rows: List<GateLivePersonRow>,
    val syncedAtMs: Long
)

object GateLiveMonitorEngine {

    private fun clean(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default_school" }

    private fun httpGet(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
            requestMethod = "GET"
            connectTimeout = 6500
            readTimeout = 6500
        }
        if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
    }.getOrNull()

    private fun unwrapPayload(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) {
            val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return trimmed
            if (obj.has("payloadJson")) return obj.optString("payloadJson", "")
        }
        return trimmed
    }

    private fun arabicDayName(dow: Int): String = when (dow) {
        Calendar.SUNDAY -> "الأحد"
        Calendar.MONDAY -> "الاثنين"
        Calendar.TUESDAY -> "الثلاثاء"
        Calendar.WEDNESDAY -> "الأربعاء"
        Calendar.THURSDAY -> "الخميس"
        Calendar.FRIDAY -> "الجمعة"
        Calendar.SATURDAY -> "السبت"
        else -> ""
    }

    private fun extractTimeFromNote(note: String): String {
        val m = Regex("(\\d{1,2}:\\d{2})").find(note)
        return m?.groupValues?.getOrNull(1).orEmpty()
    }

    suspend fun fetchLiveSnapshot(
        schoolId: String,
        students: List<StudentRecord>,
        accounts: List<UserAccount>,
        localAttendance: List<AttendanceEntry>,
        holidaysConfig: SchoolHolidaysConfig
    ): GateLiveSnapshot = withContext(Dispatchers.IO) {
        val sid = clean(schoolId)
        val todayIso = StaffAttendanceDateUtils.todayIso()
        val nowMs = System.currentTimeMillis()
        val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')

        // 1) الدوام الموحد من السحابة
        val shiftRaw = unwrapPayload(httpGet("$base/schools/$sid/school_shift_schedule.json"))
        val shiftCfg = runCatching {
            if (shiftRaw.isNotBlank()) SchoolShiftScheduleConfig.fromJson(JSONObject(shiftRaw))
            else SchoolShiftScheduleConfig()
        }.getOrDefault(SchoolShiftScheduleConfig())

        val shiftTypeLabel = if (shiftCfg.resolvedShiftType == SchoolShiftType.EVENING) "مسائي" else "صباحي"
        val shiftStart = shiftCfg.shiftStart.ifBlank { "08:00" }
        val shiftEnd = shiftCfg.shiftEnd.ifBlank { "12:30" }

        // 2) التحقق من العطل الرسمية والأسبوعية
        val officialHoliday = holidaysConfig.officialHolidays.firstOrNull { it.dateIso.trim() == todayIso }
        val cal = Calendar.getInstance()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val todayArabic = arabicDayName(dow)
        val isWeeklyOff = holidaysConfig.weeklyDaysOff.any { it.trim() == todayArabic } || (dow in shiftCfg.weekendDays)

        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMin = StaffAttendanceDateUtils.timeToMinutes(shiftStart, 480)
        val endMin = StaffAttendanceDateUtils.timeToMinutes(shiftEnd, 750)
        val lateDeadMin = startMin + shiftCfg.lateGraceMinutes.coerceIn(0, 180)
        val absDeadMin = minOf(startMin + shiftCfg.absenceAfterHours.coerceIn(1, 8) * 60, endMin)

        val (phase, phaseSubtitle, isHolidayOrClosed) = when {
            officialHoliday != null -> Triple(
                GateShiftPhase.HOLIDAY,
                "عطلة رسمية (${officialHoliday.title.ifBlank { "عطلة" }}) — الرصد متوقف اليوم",
                true
            )
            isWeeklyOff -> Triple(
                GateShiftPhase.HOLIDAY,
                "عطلة أسبوعية ($todayArabic) — الرصد متوقف اليوم",
                true
            )
            nowMin < startMin -> Triple(
                GateShiftPhase.BEFORE_SHIFT,
                "خارج أوقات الدوام — يبدأ الدوام الساعة $shiftStart",
                true
            )
            nowMin > endMin + 30 -> Triple(
                GateShiftPhase.AFTER_SHIFT,
                "انتهى وقت الدوام ($shiftEnd) — ملخص حركة اليوم",
                true
            )
            nowMin >= endMin -> Triple(
                GateShiftPhase.CHECKOUT_WINDOW,
                "بوابة الانصراف مفتوحة ($shiftEnd) — رصد المغادرة",
                false
            )
            nowMin >= absDeadMin -> Triple(
                GateShiftPhase.ABSENT_CUTOFF,
                "انقضت مهلة الحضور — من لم يدخل يُحتسب غائباً",
                false
            )
            nowMin > lateDeadMin -> Triple(
                GateShiftPhase.LATE_WINDOW,
                "فترة التأخير جارية — الرصد الفوري نشط",
                false
            )
            else -> Triple(
                GateShiftPhase.ON_TIME,
                "بوابة الدخول مفتوحة • دوام $shiftTypeLabel ($shiftStart - $shiftEnd)",
                false
            )
        }

        // 3) جلب حضور الكادر اللحظي من بوابة مدرستي
        val staffMap = mutableMapOf<String, StaffAttendanceRecord>()
        val staffRaw = httpGet("$base/schools/$sid/staff_attendance/$todayIso.json")
        if (!staffRaw.isNullOrBlank() && staffRaw != "null") {
            runCatching {
                val root = JSONObject(staffRaw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val o = root.optJSONObject(k) ?: continue
                    val rec = StaffAttendanceRecord.fromJson(o, todayIso, k) ?: continue
                    if (rec.staffId.isNotBlank()) staffMap[rec.staffId] = rec
                    staffMap[k] = rec
                }
            }
        }

        // 4) جلب حضور الطلبة اللحظي من بوابة مدرستي
        val cloudAtt = mutableListOf<AttendanceEntry>()
        val attRaw = unwrapPayload(httpGet("$base/schools/$sid/attendance.json"))
        if (attRaw.isNotBlank() && attRaw.startsWith("[")) {
            runCatching {
                val arr = JSONArray(attRaw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val d = o.optString("date").trim()
                    if (d != todayIso) continue
                    val stStr = o.optString("status").trim().uppercase()
                    val st = runCatching { AttendanceStatus.valueOf(stStr) }.getOrDefault(AttendanceStatus.UNRECORDED)
                    cloudAtt.add(
                        AttendanceEntry(
                            id = o.optString("id"),
                            studentId = o.optString("studentId").trim(),
                            studentName = o.optString("studentName").trim(),
                            gradeClass = o.optString("gradeClass").trim(),
                            sectionName = o.optString("sectionName").trim(),
                            date = d,
                            status = st,
                            note = o.optString("note").trim(),
                            schoolId = sid
                        )
                    )
                }
            }
        }
        val mergedAttToday = (localAttendance.filter { it.date.trim() == todayIso } + cloudAtt)
            .associateBy { it.studentId.trim() }

        val rows = mutableListOf<GateLivePersonRow>()

        // 5) بناء صفوف الكادر المدرسي (المدير + التدريسيين)
        accounts.filter {
            it.isActive && (it.role == UserRole.TEACHER || it.role == UserRole.ADMIN)
        }.forEach { acc ->
            val rec = staffMap[acc.id] ?: staffMap[clean(acc.id)]
            val roleLabel = if (acc.role == UserRole.ADMIN) "إدارة المدرسة" else acc.specialty.ifBlank { "كادر تدريسي" }
            if (rec != null) {
                val stLower = rec.status.trim().lowercase()
                val status = when {
                    rec.hasCheckedOut -> GatePersonStatus.CHECKED_OUT
                    stLower == "leave" -> GatePersonStatus.EXCUSED
                    stLower == "absent" -> GatePersonStatus.ABSENT
                    stLower == "late" -> GatePersonStatus.LATE
                    rec.hasCheckedIn || stLower == "present" -> GatePersonStatus.PRESENT
                    else -> if (phase == GateShiftPhase.ABSENT_CUTOFF || phase == GateShiftPhase.CHECKOUT_WINDOW || phase == GateShiftPhase.AFTER_SHIFT) GatePersonStatus.ABSENT else GatePersonStatus.PENDING
                }
                rows.add(
                    GateLivePersonRow(
                        id = "staff_${acc.id}",
                        fullName = acc.fullName.ifBlank { acc.username },
                        isStudent = false,
                        subtitle = roleLabel,
                        gradeClass = "",
                        sectionName = "",
                        status = status,
                        checkInTime = rec.checkInTime,
                        checkOutTime = rec.checkOutTime,
                        methodOrNote = rec.adminNotes.ifBlank { "بوابة مدرستي" },
                        updatedAtMs = maxOf(rec.updatedAt, rec.checkOutTimestamp, rec.checkInTimestamp)
                    )
                )
            } else {
                val fallbackStatus = when {
                    isHolidayOrClosed && phase == GateShiftPhase.HOLIDAY -> GatePersonStatus.PENDING
                    phase == GateShiftPhase.ABSENT_CUTOFF || phase == GateShiftPhase.CHECKOUT_WINDOW || phase == GateShiftPhase.AFTER_SHIFT -> GatePersonStatus.ABSENT
                    else -> GatePersonStatus.PENDING
                }
                rows.add(
                    GateLivePersonRow(
                        id = "staff_${acc.id}",
                        fullName = acc.fullName.ifBlank { acc.username },
                        isStudent = false,
                        subtitle = roleLabel,
                        gradeClass = "",
                        sectionName = "",
                        status = fallbackStatus
                    )
                )
            }
        }

        // 6) بناء صفوف الطلبة
        students.filter {
            it.isActive && it.enrollmentStatus == StudentEnrollmentStatus.ACTIVE
        }.forEach { st ->
            val att = mergedAttToday[st.id.trim()]
            val clsLabel = "${st.gradeClass} (${st.sectionName})"
            if (att != null && att.status != AttendanceStatus.UNRECORDED && att.status != AttendanceStatus.HOLIDAY) {
                val hasOut = att.note.contains("انصراف")
                val status = when {
                    hasOut -> GatePersonStatus.CHECKED_OUT
                    att.status == AttendanceStatus.LATE -> GatePersonStatus.LATE
                    att.status == AttendanceStatus.PRESENT -> GatePersonStatus.PRESENT
                    att.status == AttendanceStatus.EXCUSED -> GatePersonStatus.EXCUSED
                    att.status == AttendanceStatus.ABSENT || att.status == AttendanceStatus.ESCAPED -> GatePersonStatus.ABSENT
                    else -> GatePersonStatus.PENDING
                }
                val times = Regex("(\\d{1,2}:\\d{2})").findAll(att.note).map { it.value }.toList()
                val inT = times.getOrNull(0).orEmpty()
                val outT = if (hasOut) times.getOrNull(1).orEmpty() else ""
                rows.add(
                    GateLivePersonRow(
                        id = "stu_${st.id}",
                        fullName = st.studentName,
                        isStudent = true,
                        subtitle = clsLabel,
                        gradeClass = st.gradeClass,
                        sectionName = st.sectionName,
                        status = status,
                        checkInTime = inT,
                        checkOutTime = outT,
                        methodOrNote = att.note,
                        updatedAtMs = if (inT.isNotBlank() || outT.isNotBlank()) nowMin.toLong() else 0L
                    )
                )
            } else {
                val fallbackStatus = when {
                    isHolidayOrClosed && phase == GateShiftPhase.HOLIDAY -> GatePersonStatus.PENDING
                    phase == GateShiftPhase.ABSENT_CUTOFF || phase == GateShiftPhase.CHECKOUT_WINDOW || phase == GateShiftPhase.AFTER_SHIFT -> GatePersonStatus.ABSENT
                    else -> GatePersonStatus.PENDING
                }
                rows.add(
                    GateLivePersonRow(
                        id = "stu_${st.id}",
                        fullName = st.studentName,
                        isStudent = true,
                        subtitle = clsLabel,
                        gradeClass = st.gradeClass,
                        sectionName = st.sectionName,
                        status = fallbackStatus
                    )
                )
            }
        }

        val sorted = rows.sortedWith(
            compareBy<GateLivePersonRow>(
                {
                    when (it.status) {
                        GatePersonStatus.PRESENT -> 0
                        GatePersonStatus.LATE -> 1
                        GatePersonStatus.CHECKED_OUT -> 2
                        GatePersonStatus.PENDING -> 3
                        GatePersonStatus.EXCUSED -> 4
                        GatePersonStatus.ABSENT -> 5
                    }
                },
                { -it.updatedAtMs },
                { it.fullName }
            )
        )

        GateLiveSnapshot(
            todayIso = todayIso,
            shiftTypeLabel = shiftTypeLabel,
            shiftStart = shiftStart,
            shiftEnd = shiftEnd,
            phase = phase,
            phaseSubtitle = phaseSubtitle,
            isHolidayOrClosed = isHolidayOrClosed,
            rows = sorted,
            syncedAtMs = nowMs
        )
    }
}
