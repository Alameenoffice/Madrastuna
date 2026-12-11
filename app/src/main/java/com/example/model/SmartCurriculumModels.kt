package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class CurriculumApprovalStatus(val arabicLabel: String) {
    DRAFT_PENDING_REVIEW("مسودة بانتظار المراجعة والاعتماد"),
    APPROVED("معتمد رسمياً"),
    ARCHIVED("مؤرشف (سنة سابقة)")
}

enum class LessonExecutionStatus(val arabicLabel: String) {
    UPCOMING("لم يبدأ"),
    IN_PROGRESS("جارٍ تدريسه"),
    COMPLETED("مكتمل"),
    POSTPONED("مؤجل")
}

data class SmartCurriculumLesson(
    val id: String,
    val title: String,
    val orderIndex: Int = 0,
    val estimatedPeriods: Int = 1,
    val startPage: Int = 0,
    val endPage: Int = 0,
    val needsReview: Boolean = false,
    val reviewNote: String = "",
    val hasTables: Boolean = false,
    val hasImages: Boolean = false,
    val hasEquations: Boolean = false,
    val plannedStartDate: String = "",
    val plannedEndDate: String = "",
    val actualDate: String = "",
    val weekNumber: Int = 1,
    val status: LessonExecutionStatus = LessonExecutionStatus.UPCOMING,
    val postponeReason: String = "",
    val teacherNotes: String = "",
    val includedInExam: Boolean = false,
    val examTitle: String = "",
    val updatedBy: String = "",
    val updatedAt: String = ""
) {
    val pageRangeLabel: String get() = when {
        startPage > 0 && endPage > startPage -> "ص $startPage – $endPage"
        startPage > 0 -> "ص $startPage"
        else -> "غير محدد"
    }
}

data class SmartCurriculumUnit(
    val id: String,
    val title: String,
    val orderIndex: Int = 0,
    val lessons: List<SmartCurriculumLesson> = emptyList(),
    val startPage: Int = 0,
    val endPage: Int = 0,
    val needsReview: Boolean = false
)

data class CurriculumAuditEntry(
    val id: String,
    val actorName: String,
    val actorRole: String,
    val actionSummary: String,
    val timestamp: String
)

data class SmartCurriculumPlan(
    val id: String,
    val schoolId: String,
    val academicYear: String,
    val schoolStage: String,
    val gradeClass: String,
    val sectionName: String = "الكل",
    val subjectName: String,
    val assignedTeacherId: String = "",
    val assignedTeacherName: String = "",
    val editionLabel: String = "الطبعة المعتمدة",
    val sourceFileName: String = "",
    val extractedByAi: Boolean = false,
    val approvalStatus: CurriculumApprovalStatus = CurriculumApprovalStatus.DRAFT_PENDING_REVIEW,
    val approvedBy: String = "",
    val approvedAt: String = "",
    val weeklyPeriods: Int = 3,
    val totalStudyWeeks: Int = 28,
    val termStartDate: String = "",
    val termEndDate: String = "",
    val units: List<SmartCurriculumUnit> = emptyList(),
    val auditLog: List<CurriculumAuditEntry> = emptyList(),
    val processingStats: CurriculumProcessingStats? = null,
    val lastUpdatedAt: String = ""
) {
    val allLessons: List<SmartCurriculumLesson>
        get() = units.sortedBy { it.orderIndex }.flatMap { u -> u.lessons.sortedBy { it.orderIndex } }

    val totalLessonsCount: Int get() = allLessons.size
    val completedLessonsCount: Int get() = allLessons.count { it.status == LessonExecutionStatus.COMPLETED }
    val inProgressLessonsCount: Int get() = allLessons.count { it.status == LessonExecutionStatus.IN_PROGRESS }
    val postponedLessonsCount: Int get() = allLessons.count { it.status == LessonExecutionStatus.POSTPONED }
    val unconfirmedItemsCount: Int get() = units.count { it.needsReview } + allLessons.count { it.needsReview }

    // Postponed lessons are strictly NOT counted as completed
    val completionPercent: Int
        get() = if (totalLessonsCount == 0) 0 else ((completedLessonsCount * 100f) / totalLessonsCount).toInt().coerceIn(0, 100)

    fun expectedPercentAsOf(todayIso: String): Int {
        val lessons = allLessons
        if (lessons.isEmpty() || todayIso.isBlank()) return 0
        val expectedDone = lessons.count { it.plannedEndDate.isNotBlank() && it.plannedEndDate <= todayIso }
        return ((expectedDone * 100f) / lessons.size).toInt().coerceIn(0, 100)
    }

    fun progressDeltaAsOf(todayIso: String): Int = completionPercent - expectedPercentAsOf(todayIso)

    fun isDelayedAsOf(todayIso: String, thresholdPercent: Int = 10): Boolean =
        approvalStatus == CurriculumApprovalStatus.APPROVED && progressDeltaAsOf(todayIso) <= -thresholdPercent

    fun currentActiveLesson(): SmartCurriculumLesson? =
        allLessons.firstOrNull { it.status == LessonExecutionStatus.IN_PROGRESS }
            ?: allLessons.firstOrNull { it.status == LessonExecutionStatus.UPCOMING }
            ?: allLessons.firstOrNull { it.status == LessonExecutionStatus.POSTPONED }
}

object SmartCurriculumJsonCodec {
    fun listToJson(list: List<SmartCurriculumPlan>): String {
        val arr = JSONArray()
        list.forEach { p ->
            val obj = JSONObject().apply {
                put("id", p.id)
                put("schoolId", p.schoolId)
                put("academicYear", p.academicYear)
                put("schoolStage", p.schoolStage)
                put("gradeClass", p.gradeClass)
                put("sectionName", p.sectionName)
                put("subjectName", p.subjectName)
                put("assignedTeacherId", p.assignedTeacherId)
                put("assignedTeacherName", p.assignedTeacherName)
                put("editionLabel", p.editionLabel)
                put("sourceFileName", p.sourceFileName)
                put("extractedByAi", p.extractedByAi)
                put("approvalStatus", p.approvalStatus.name)
                put("approvedBy", p.approvedBy)
                put("approvedAt", p.approvedAt)
                put("weeklyPeriods", p.weeklyPeriods)
                put("totalStudyWeeks", p.totalStudyWeeks)
                put("termStartDate", p.termStartDate)
                put("termEndDate", p.termEndDate)
                put("lastUpdatedAt", p.lastUpdatedAt)
                p.processingStats?.let { put("processingStats", LocalCurriculumCodec.statsToJson(it)) }
                put("units", JSONArray().apply {
                    p.units.forEach { u ->
                        put(JSONObject().apply {
                            put("id", u.id)
                            put("title", u.title)
                            put("orderIndex", u.orderIndex); put("startPage", u.startPage); put("endPage", u.endPage); put("needsReview", u.needsReview)
                            put("lessons", JSONArray().apply {
                                u.lessons.forEach { l ->
                                    put(JSONObject().apply {
                                        put("id", l.id)
                                        put("title", l.title)
                                        put("orderIndex", l.orderIndex)
                                        put("estimatedPeriods", l.estimatedPeriods); put("startPage", l.startPage); put("endPage", l.endPage); put("needsReview", l.needsReview); put("reviewNote", l.reviewNote); put("hasTables", l.hasTables); put("hasImages", l.hasImages); put("hasEquations", l.hasEquations)
                                        put("plannedStartDate", l.plannedStartDate)
                                        put("plannedEndDate", l.plannedEndDate)
                                        put("actualDate", l.actualDate)
                                        put("weekNumber", l.weekNumber)
                                        put("status", l.status.name)
                                        put("postponeReason", l.postponeReason)
                                        put("teacherNotes", l.teacherNotes)
                                        put("includedInExam", l.includedInExam)
                                        put("examTitle", l.examTitle)
                                        put("updatedBy", l.updatedBy)
                                        put("updatedAt", l.updatedAt)
                                    })
                                }
                            })
                        })
                    }
                })
                put("auditLog", JSONArray().apply {
                    p.auditLog.take(60).forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("actorName", a.actorName)
                            put("actorRole", a.actorRole)
                            put("actionSummary", a.actionSummary)
                            put("timestamp", a.timestamp)
                        })
                    }
                })
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun listFromJson(raw: String?): List<SmartCurriculumPlan> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val uArr = o.optJSONArray("units") ?: JSONArray()
                val units = (0 until uArr.length()).mapNotNull { ui ->
                    val uo = uArr.optJSONObject(ui) ?: return@mapNotNull null
                    val lArr = uo.optJSONArray("lessons") ?: JSONArray()
                    val lessons = (0 until lArr.length()).mapNotNull { li ->
                        val lo = lArr.optJSONObject(li) ?: return@mapNotNull null
                        SmartCurriculumLesson(
                            id = lo.optString("id", "ls_${ui}_${li}"),
                            title = lo.optString("title", ""),
                            orderIndex = lo.optInt("orderIndex", li),
                            estimatedPeriods = lo.optInt("estimatedPeriods", 1).coerceAtLeast(1),
                            startPage = lo.optInt("startPage", 0), endPage = lo.optInt("endPage", 0),
                            needsReview = lo.optBoolean("needsReview", false), reviewNote = lo.optString("reviewNote", ""),
                            hasTables = lo.optBoolean("hasTables", false), hasImages = lo.optBoolean("hasImages", false), hasEquations = lo.optBoolean("hasEquations", false),
                            plannedStartDate = lo.optString("plannedStartDate", ""),
                            plannedEndDate = lo.optString("plannedEndDate", ""),
                            actualDate = lo.optString("actualDate", ""),
                            weekNumber = lo.optInt("weekNumber", 1).coerceAtLeast(1),
                            status = runCatching { LessonExecutionStatus.valueOf(lo.optString("status", "UPCOMING")) }.getOrDefault(LessonExecutionStatus.UPCOMING),
                            postponeReason = lo.optString("postponeReason", ""),
                            teacherNotes = lo.optString("teacherNotes", ""),
                            includedInExam = lo.optBoolean("includedInExam", false),
                            examTitle = lo.optString("examTitle", ""),
                            updatedBy = lo.optString("updatedBy", ""),
                            updatedAt = lo.optString("updatedAt", "")
                        )
                    }
                    SmartCurriculumUnit(
                        id = uo.optString("id", "un_$ui"),
                        title = uo.optString("title", ""),
                        orderIndex = uo.optInt("orderIndex", ui), startPage = uo.optInt("startPage", 0), endPage = uo.optInt("endPage", 0), needsReview = uo.optBoolean("needsReview", false),
                        lessons = lessons
                    )
                }
                val aArr = o.optJSONArray("auditLog") ?: JSONArray()
                val audits = (0 until aArr.length()).mapNotNull { ai ->
                    val ao = aArr.optJSONObject(ai) ?: return@mapNotNull null
                    CurriculumAuditEntry(
                        id = ao.optString("id", "au_$ai"),
                        actorName = ao.optString("actorName", ""),
                        actorRole = ao.optString("actorRole", ""),
                        actionSummary = ao.optString("actionSummary", ""),
                        timestamp = ao.optString("timestamp", "")
                    )
                }
                SmartCurriculumPlan(
                    id = o.optString("id", "plan_$idx"),
                    schoolId = o.optString("schoolId", ""),
                    academicYear = o.optString("academicYear", "2026 - 2027"),
                    schoolStage = o.optString("schoolStage", ""),
                    gradeClass = o.optString("gradeClass", ""),
                    sectionName = o.optString("sectionName", "الكل"),
                    subjectName = o.optString("subjectName", ""),
                    assignedTeacherId = o.optString("assignedTeacherId", ""),
                    assignedTeacherName = o.optString("assignedTeacherName", ""),
                    editionLabel = o.optString("editionLabel", "الطبعة المعتمدة"),
                    sourceFileName = o.optString("sourceFileName", ""),
                    extractedByAi = o.optBoolean("extractedByAi", false),
                    processingStats = LocalCurriculumCodec.statsFromJson(o.optJSONObject("processingStats")),
                    approvalStatus = runCatching { CurriculumApprovalStatus.valueOf(o.optString("approvalStatus", "DRAFT_PENDING_REVIEW")) }.getOrDefault(CurriculumApprovalStatus.DRAFT_PENDING_REVIEW),
                    approvedBy = o.optString("approvedBy", ""),
                    approvedAt = o.optString("approvedAt", ""),
                    weeklyPeriods = o.optInt("weeklyPeriods", 3).coerceAtLeast(1),
                    totalStudyWeeks = o.optInt("totalStudyWeeks", 28).coerceAtLeast(1),
                    termStartDate = o.optString("termStartDate", ""),
                    termEndDate = o.optString("termEndDate", ""),
                    units = units,
                    auditLog = audits,
                    lastUpdatedAt = o.optString("lastUpdatedAt", "")
                )
            }
        }.getOrDefault(emptyList())
    }
}
