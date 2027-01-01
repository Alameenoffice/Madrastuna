package com.example.ui.screens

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.*
import com.example.staffattendance.SchoolShiftScheduleConfig
import com.example.staffattendance.SchoolShiftType
import com.example.staffattendance.StaffAttendanceCloudStore
import com.example.staffattendance.StaffAttendanceDateUtils
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.DocumentAndIdExporter
import com.example.util.ExternalIntents
import com.example.viewmodel.SchoolViewModel

@Composable
fun DashboardScreen(
    viewModel: SchoolViewModel,
    onOpenNotificationsDialog: () -> Unit,
    onOpenReadingOasis: (() -> Unit)? = null,
    onOpenMathOasis: (() -> Unit)? = null,
    onOpenQuranOasis: (() -> Unit)? = null,
    onOpenEnglishOasis: (() -> Unit)? = null,
    onOpenLeaderboard: (() -> Unit)? = null,
    onJoinLiveAudioRoom: ((com.example.livebroadcast.LiveAudioRoom) -> Unit)? = null
) {
    val context = LocalContext.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val homeworks by viewModel.homeworks.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val reports by viewModel.reports.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val tuitions by viewModel.tuitions.collectAsState()
    val selectedParentChildId by viewModel.selectedParentChildId.collectAsState()
    val occasionThemeConfig by viewModel.occasionThemeConfig.collectAsState()
    val developerBroadcasts by viewModel.developerBroadcasts.collectAsState()
    val dismissedBroadcastIds by viewModel.dismissedBroadcastIds.collectAsState()
    val dailyBehaviors by viewModel.dailyBehaviors.collectAsState()
    val dismissalCalls by viewModel.dismissalCalls.collectAsState()
    val featureSettings by viewModel.featureSettings.collectAsState()
    val dismissedUrgentAlertSig by viewModel.dismissedUrgentAlertSignature.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()
    val examSchedules by viewModel.examSchedules.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()
    val teacherRatings by viewModel.teacherRatings.collectAsState()
    val topTeacherSummary = remember(accounts, teacherRatings, currentUser) {
        viewModel.getTopRatedTeacherSummary(accounts, teacherRatings, currentUser)
    }
    val topRatedTeachers = remember(accounts, teacherRatings, currentUser) {
        viewModel.getTopRatedTeacherSummaries(limit = 3, accountsList = accounts, ratingsList = teacherRatings, currentUserAccount = currentUser)
    }

    val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }
    val todayHolidayLabel = remember(holidaysConfig, todayIso) {
        viewModel.getHolidayLabelForDate(todayIso)
    }
    val unifiedShiftSchedule by StaffAttendanceCloudStore.shiftScheduleState.collectAsState()
    val dashboardSchoolCode = remember(schoolConfig.schoolId) {
        schoolConfig.schoolId.ifBlank { "default_school" }
    }
    LaunchedEffect(dashboardSchoolCode) {
        StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, dashboardSchoolCode)
        while (true) {
            delay(20_000L)
            StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, dashboardSchoolCode)
        }
    }
    val isDashboardUnifiedHoliday = remember(todayHolidayLabel, unifiedShiftSchedule, todayIso) {
        todayHolidayLabel != null ||
            (unifiedShiftSchedule.isConfigured && StaffAttendanceDateUtils.isWeekend(todayIso, unifiedShiftSchedule.weekendDays))
    }

    val isParentOrStudent = currentUser?.role == UserRole.PARENT || currentUser?.role == UserRole.STUDENT
    val isTeacher = currentUser?.role == UserRole.TEACHER
    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isAiAdvisorOpen by viewModel.isAiAdvisorOpen.collectAsState()
    val aiAdvisorInitialTab by viewModel.aiAdvisorInitialTab.collectAsState()
    val isMinistrySuiteOpen by viewModel.isMinistrySuiteOpen.collectAsState()
    val ministrySuiteInitialTab by viewModel.ministrySuiteInitialTab.collectAsState()
    val platformPresenceSummary by viewModel.platformPresenceSummary.collectAsState()
    var showPresenceDetailsSheet by remember { mutableStateOf(false) }

    if (isAdmin && isAiAdvisorOpen) {
        androidx.activity.compose.BackHandler {
            viewModel.closeAiSchoolAdvisor()
        }
        AiSchoolAdvisorScreen(
            viewModel = viewModel,
            initialTab = aiAdvisorInitialTab,
            onBack = { viewModel.closeAiSchoolAdvisor() }
        )
        return
    }

    if (isAdmin && isMinistrySuiteOpen) {
        androidx.activity.compose.BackHandler {
            viewModel.closeMinistryExecutiveSuite()
        }
        MinistryExecutiveSuiteScreen(
            viewModel = viewModel,
            initialTab = ministrySuiteInitialTab,
            onBack = { viewModel.closeMinistryExecutiveSuite() }
        )
        return
    }

    var isEditingUrgentAlertRequested by remember { mutableStateOf(false) }
    var dashboardBehaviorVisibleCount by remember(selectedParentChildId) { mutableStateOf(3) }
    var showCanteenPosDialog by remember { mutableStateOf(false) }
    var homeLayoutConfig by remember(schoolConfig.schoolId) { mutableStateOf(SchoolHomeLayoutStore.loadLocal(context, schoolConfig.schoolId)) }
    var showHomeLayoutManager by remember { mutableStateOf(false) }
    LaunchedEffect(schoolConfig.schoolId) { homeLayoutConfig = SchoolHomeLayoutStore.fetchCloud(context, schoolConfig.schoolId) }
    var walletPassStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showLocalReadingOasis by remember { mutableStateOf(false) }
    var showLocalLeaderboard by remember { mutableStateOf(false) }
    var showLocalMathOasis by remember { mutableStateOf(false) }
    var showLocalQuranOasis by remember { mutableStateOf(false) }
    var showLocalEnglishOasis by remember { mutableStateOf(false) }
    val canManageCanteen = remember(currentUser) { viewModel.canUserManageCanteen(currentUser) }

    // Scoped data based on logged-in user role (and active child for Parent)
    val scopedStudents = remember(students, currentUser, selectedParentChildId) {
        viewModel.getScopedStudentsForUser(currentUser)
    }
    val myStudent = remember(scopedStudents, students, currentUser, selectedParentChildId) {
        if (isParentOrStudent) {
            scopedStudents.firstOrNull() ?: students.firstOrNull { it.id == currentUser?.linkedStudentId }
        } else null
    }
    val parentChildrenForLive = remember(students, currentUser) {
        val user = currentUser
        if (user?.role == UserRole.PARENT) viewModel.getChildrenForParent(user) else emptyList()
    }
    val allLiveAudioRooms by com.example.livebroadcast.LiveAudioBroadcastCloudStore.rooms.collectAsState()
    val activeEligibleLiveRoom = remember(allLiveAudioRooms, currentUser, myStudent, parentChildrenForLive) {
        allLiveAudioRooms.firstOrNull { room ->
            room.isLive && com.example.livebroadcast.isUserIncludedInRoom(
                room = room,
                user = currentUser,
                linkedStudent = myStudent,
                parentChildren = parentChildrenForLive
            )
        }
    }
    val homeBannerAudioRoom = remember(activeEligibleLiveRoom, allLiveAudioRooms, currentUser, myStudent, parentChildrenForLive) {
        activeEligibleLiveRoom ?: allLiveAudioRooms.firstOrNull { room ->
            !room.isLive && com.example.livebroadcast.isUserIncludedInRoom(
                room = room,
                user = currentUser,
                linkedStudent = myStudent,
                parentChildren = parentChildrenForLive
            )
        }
    }
    val pastEndedAudioRooms = remember(allLiveAudioRooms, currentUser, myStudent, parentChildrenForLive) {
        allLiveAudioRooms.filter { room ->
            !room.isLive && com.example.livebroadcast.isUserIncludedInRoom(
                room = room,
                user = currentUser,
                linkedStudent = myStudent,
                parentChildren = parentChildrenForLive
            )
        }
    }
    var showPastBroadcastsHistoryDialog by remember { mutableStateOf(false) }
    var isDeletingPastBroadcasts by remember { mutableStateOf(false) }
    val liveHistoryContext = androidx.compose.ui.platform.LocalContext.current
    val liveHistoryScope = rememberCoroutineScope()

    if (showLocalReadingOasis || showLocalLeaderboard) {
        val localValidStudentIds = remember(students) {
            students.map { it.id.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        val localExcludedStaffIds = remember(accounts) {
            accounts
                .filter { it.role == UserRole.ADMIN || it.role == UserRole.TEACHER || it.isBusDriverAccount }
                .flatMap { listOf(it.id.trim(), it.username.trim()) }
                .filter { it.isNotEmpty() }
                .toSet()
        }
        val localExcludedStaffNames = remember(accounts) {
            accounts
                .filter { it.role == UserRole.ADMIN || it.role == UserRole.TEACHER || it.isBusDriverAccount }
                .map { it.fullName.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }
        val isLocalReadingStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && myStudent != null))

        com.example.reading.ReadingOasisScreen(
            schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
            studentId = myStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" } ?: currentUser?.id ?: "guest_student",
            studentName = myStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل القراءة" } ?: currentUser?.fullName ?: "بطل القراءة",
            studentGrade = myStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isLocalReadingStudentParticipant,
            validStudentIds = localValidStudentIds,
            excludedStaffIds = localExcludedStaffIds,
            excludedStaffNames = localExcludedStaffNames,
            startDirectlyInLeaderboard = showLocalLeaderboard,
            oasesConfig = schoolConfig.oasesConfig,
            onClose = {
                showLocalReadingOasis = false
                showLocalLeaderboard = false
            }
        )
        return
    }

    if (showLocalMathOasis) {
        val isLocalMathStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && myStudent != null))

        com.example.mathoasis.MathOasisScreen(
            schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
            studentId = myStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" } ?: currentUser?.id ?: "guest_student",
            studentName = myStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل الرياضيات" } ?: currentUser?.fullName ?: "بطل الرياضيات",
            studentGrade = myStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isLocalMathStudentParticipant,
            onClose = { showLocalMathOasis = false }
        )
        return
    }

    if (showLocalQuranOasis) {
        val isLocalQuranStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && myStudent != null))

        com.example.quranoasis.QuranOasisNavHost(
            schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
            studentId = myStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" } ?: currentUser?.id ?: "guest_student",
            studentName = myStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل القرآن" } ?: currentUser?.fullName ?: "بطل القرآن",
            studentGrade = myStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isLocalQuranStudentParticipant,
            isDarkMode = isDarkMode,
            onClose = { showLocalQuranOasis = false }
        )
        return
    }

    if (showLocalEnglishOasis) {
        val isLocalEnglishStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && myStudent != null))

        com.example.englishoasis.EnglishOasisNavHost(
            schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
            studentId = myStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" } ?: currentUser?.id ?: "guest_student",
            studentName = myStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل الإنكليزية" } ?: currentUser?.fullName ?: "بطل الإنكليزية",
            studentGrade = myStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isLocalEnglishStudentParticipant,
            isDarkMode = isDarkMode,
            onClose = { showLocalEnglishOasis = false }
        )
        return
    }

    val scopedNotifications = remember(notifications, currentUser, students) {
        viewModel.getScopedNotificationsForUser(currentUser)
    }
    val unreadNotifications = remember(scopedNotifications) {
        scopedNotifications.count { !it.isRead }
    }

    val activeUrgentAlert = schoolConfig.urgentAlert
    val currentUrgentSig = activeUrgentAlert.signatureKey.ifBlank {
        "${activeUrgentAlert.updatedAt}_${activeUrgentAlert.message.hashCode()}"
    }
    val shouldShowUrgentAlertBanner = activeUrgentAlert.isActive &&
        activeUrgentAlert.message.isNotBlank() &&
        dismissedUrgentAlertSig != currentUrgentSig

                val absentCount = scopedStudents.count {
                    viewModel.getStudentStatusForDate(it, todayIso) == AttendanceStatus.ABSENT
                }
                val excusedCount = scopedStudents.count {
                    viewModel.getStudentStatusForDate(it, todayIso) == AttendanceStatus.EXCUSED
                }
                val lateCount = scopedStudents.count {
                    viewModel.getStudentStatusForDate(it, todayIso) == AttendanceStatus.LATE
                }
                val presentCount = scopedStudents.count {
                    viewModel.getStudentStatusForDate(it, todayIso) == AttendanceStatus.PRESENT
                }
                val unrecordedCount = scopedStudents.count {
                    viewModel.getStudentStatusForDate(it, todayIso) == AttendanceStatus.UNRECORDED
                }
                val scopedHomeworks = remember(homeworks, currentUser, isTeacher) {
                    if (isTeacher && currentUser != null) {
                        homeworks.filter { hw ->
                            currentUser!!.canTeacherAccessClassSection(hw.gradeClass, hw.sectionName) &&
                                currentUser!!.canTeacherAccessSubject(hw.subjectName)
                        }
                    } else {
                        homeworks
                    }
                }
                val honorCount = if (isTeacher) {
                    scopedStudents.count { it.isOnHonorRoll }
                } else {
                    students.count { it.isOnHonorRoll }
                }
                val teachersCount = accounts.count { it.role == UserRole.TEACHER && !it.isDriverInSchoolConfig(schoolConfig) }
                val staffPluralLabel = schoolConfig.schoolStage.staffTitlePlural

                val checkedInToday = scopedStudents.count { stu ->
                    stu.getGateLogForDate(todayIso)?.checkInTime?.isNotBlank() == true
                }
                val checkedOutToday = scopedStudents.count { stu ->
                    stu.getGateLogForDate(todayIso)?.isDeparted == true
                }
                val insideSchoolNow = scopedStudents.count { stu ->
                    val log = stu.getGateLogForDate(todayIso)
                    log != null && log.checkInTime.isNotBlank() && log.checkOutTime.isBlank()
                }


    Box(modifier = Modifier.fillMaxSize()) {
    var isDashboardRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isDashboardRefreshing) {
        if (isDashboardRefreshing) {
            viewModel.triggerImmediateCloudResync()
            kotlinx.coroutines.withTimeoutOrNull(2000L) {
                StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, dashboardSchoolCode)
            }
            delay(950L)
            isDashboardRefreshing = false
        }
    }
    com.example.ui.components.MadrasatiElasticPullToRefreshBox(
        isRefreshing = isDashboardRefreshing,
        onRefresh = { if (!isDashboardRefreshing) isDashboardRefreshing = true },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp)
    ) {
        // Compact High-Density Home Header Stack:
        // 1) Slim Platform Developer Broadcast Bar (at the very top before green Welcome Hero)
        // 2) Green Welcome Wave Hero ("مرحباً بك، ...")
        // 3) Seamless Wavy School Alerts Strip (0.dp gap, docked directly under green Welcome Hero)
        // 4) Compact Live / Ended Audio Broadcast Strip
        item {
            val welcomeSubtitle = when {
                isParentOrStudent && myStudent != null ->
                    "${myStudent.studentTitleLabel}: ${myStudent.studentName} • الصف: ${myStudent.gradeClass} (شعبة ${myStudent.sectionName})"
                isTeacher ->
                    "${currentUser?.honorificTeacherTitle ?: "الأستاذ"} • المواد: ${currentUser?.specialty?.ifBlank { "كادر تدريسي" } ?: ""} • الصفوف: ${currentUser?.formattedAssignedClassesForDisplay ?: ""}"
                else -> {
                    val cleanAddr = ArabicTextNormalizer.cleanDefaultAddress(schoolConfig.address)
                    if (cleanAddr.isNotBlank()) {
                        "${schoolConfig.schoolName} ($cleanAddr) — ${schoolConfig.academicYear}"
                    } else {
                        "${schoolConfig.schoolName} — ${schoolConfig.academicYear}"
                    }
                }
            }
            val resolvedHomeUserGender = remember(
                currentUser?.gender,
                currentUser?.role,
                currentUser?.specialty,
                currentUser?.fullName,
                myStudent?.gender,
                myStudent?.studentName,
                schoolConfig.schoolGenderType
            ) {
                val isStudentRole = currentUser?.role == UserRole.STUDENT
                resolveUserGender(
                    gender = if (isStudentRole) myStudent?.gender else currentUser?.gender,
                    role = currentUser?.role,
                    roleOrTitleText = currentUser?.specialty,
                    fullName = if (isStudentRole) myStudent?.studentName else currentUser?.fullName,
                    schoolGenderType = schoolConfig.schoolGenderType,
                    isBusDriver = currentUser?.isDriverInSchoolConfig(schoolConfig) == true
                )
            }
            val isHomeUserFemale = resolvedHomeUserGender == ResolvedUserGender.FEMALE

            val welcomeGreetingPrefix = if (isHomeUserFemale) "مرحباً بكِ" else "مرحباً بك"
            val roleGenderPillText = when (currentUser?.role) {
                UserRole.ADMIN -> if (isHomeUserFemale) "المديرة" else "المدير"
                UserRole.TEACHER -> if (isHomeUserFemale) "المعلمة" else "المعلم"
                UserRole.STUDENT -> if (isHomeUserFemale) "الطالبة" else "الطالب"
                UserRole.PARENT -> "ولي الأمر"
                null -> "مستخدم"
            }

            val edgeToEdgeWaveModifier = Modifier.layout { measurable, constraints ->
                val bleedPx = 32.dp.roundToPx()
                val fullW = (constraints.maxWidth + bleedPx).coerceAtLeast(constraints.minWidth)
                val placeable = measurable.measure(
                    constraints.copy(minWidth = fullW, maxWidth = fullW)
                )
                layout(placeable.width, placeable.height) {
                    placeable.place(0, 0)
                }
            }

            fun Modifier.seamlessWaveOverlap(overlapDp: Dp): Modifier = this.layout { measurable, constraints ->
                val bleedPx = 32.dp.roundToPx()
                val overlapPx = overlapDp.roundToPx()
                val fullW = (constraints.maxWidth + bleedPx).coerceAtLeast(constraints.minWidth)
                val placeable = measurable.measure(
                    constraints.copy(minWidth = fullW, maxWidth = fullW)
                )
                val effectiveHeight = (placeable.height - overlapPx).coerceAtLeast(0)
                layout(placeable.width, effectiveHeight) {
                    placeable.place(0, -overlapPx)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Top
            ) {
                // 1) Welcome Hero Section ("مرحباً بك، ...") with SmartWelcomeProfileAvatar & Daily Status Ring
                val activeAvatarPhotoSource = remember(
                    isParentOrStudent,
                    myStudent?.id,
                    myStudent?.photoBase64,
                    currentUser?.id,
                    currentUser?.photoBase64,
                    accounts
                ) {
                    val user = currentUser
                    if (isParentOrStudent) {
                        if (myStudent != null) {
                            myStudent.photoBase64.orEmpty()
                        } else {
                            user?.photoBase64.orEmpty()
                        }
                    } else {
                        user?.photoBase64?.ifBlank {
                            accounts.firstOrNull { it.id == user.id }?.photoBase64.orEmpty()
                        }.orEmpty()
                    }
                }
                val activeAvatarPersona = remember(
                    currentUser?.role,
                    myStudent?.gender,
                    myStudent?.studentName,
                    currentUser?.gender,
                    currentUser?.fullName,
                    schoolConfig.schoolGenderType
                ) {
                    val isStudentRole = currentUser?.role == UserRole.STUDENT
                    resolveSmartAvatarPersona(
                        role = currentUser?.role,
                        gender = if (isStudentRole) myStudent?.gender else currentUser?.gender,
                        schoolGenderType = schoolConfig.schoolGenderType,
                        fullName = if (isStudentRole) myStudent?.studentName else currentUser?.fullName,
                        isBusDriver = currentUser?.isDriverInSchoolConfig(schoolConfig) == true
                    )
                }
                val studentTodayAttendanceStatus = remember(
                    isParentOrStudent,
                    myStudent,
                    attendance,
                    students,
                    todayIso,
                    todayHolidayLabel
                ) {
                    if (isParentOrStudent && myStudent != null) {
                        viewModel.getStudentStatusForDate(myStudent, todayIso)
                    } else {
                        null
                    }
                }
                val todayStaffRecordsMap by com.example.staffattendance.StaffAttendanceCloudStore.todayRecordsByStaffId.collectAsState()
                LaunchedEffect(currentUser?.id, schoolConfig.schoolId, todayIso, isParentOrStudent) {
                    val userId = currentUser?.id.orEmpty()
                    if (!isParentOrStudent && userId.isNotBlank()) {
                        com.example.staffattendance.StaffAttendanceCloudStore.fetchStaffRecordForDate(
                            context = context,
                            schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
                            dateIso = todayIso,
                            staffId = userId
                        )
                    }
                }
                val myTodayStaffRecord = remember(todayStaffRecordsMap, currentUser?.id) {
                    val userId = currentUser?.id.orEmpty()
                    if (userId.isBlank()) null else todayStaffRecordsMap[userId]
                }
                val activeDailyStatusBadge = remember(
                    isParentOrStudent,
                    isTeacher,
                    studentTodayAttendanceStatus,
                    todayHolidayLabel,
                    myTodayStaffRecord
                ) {
                    if (!isParentOrStudent && (isTeacher || myTodayStaffRecord != null)) {
                        com.example.staffattendance.buildStaffDailyStatusBadgeSpec(
                            record = myTodayStaffRecord,
                            isHolidayToday = todayHolidayLabel != null
                        )
                    } else {
                        resolveDailyStatusBadgeSpec(
                            isParentOrStudent = isParentOrStudent,
                            attendanceStatus = studentTodayAttendanceStatus,
                            isHolidayToday = todayHolidayLabel != null,
                            staffDailyStatusText = "متصل الآن"
                        )
                    }
                }

                ThreeDHeroHeaderCard(
                    title = "$welcomeGreetingPrefix، ${currentUser?.fullName ?: ""}",
                    subtitle = "$welcomeSubtitle • ${schoolConfig.ministryAffiliation} (${schoolConfig.schoolGenderType})",
                    rightPillText = "${schoolConfig.schoolType.arabicLabel} • ${schoolConfig.schoolStage.arabicLabel}",
                    rightPillIcon = Icons.Filled.School,
                    leftPillText = roleGenderPillText,
                    leftPillIcon = Icons.Filled.VerifiedUser,
                    illustrationType = ThreeDIllustrationType.WELCOME_ACADEMIC_CHARACTER,
                    bottomActionText = if (isAdmin) "إدارة الحسابات والمستخدمين" else null,
                    bottomActionIcon = Icons.Filled.ManageAccounts,
                    bottomActionTestTag = "dashboard_admin_accounts_btn",
                    onBottomActionClick = if (isAdmin) {
                        { viewModel.navigateToSection(AppSection.ADMIN_ACCOUNTS) }
                    } else null,
                    topStripContent = {
                        WelcomeIntegratedShiftTopStrip(
                            shiftSchedule = unifiedShiftSchedule,
                            isHolidayToday = isDashboardUnifiedHoliday,
                            holidayLabel = todayHolidayLabel,
                            testTag = "student_home_unified_shift_strip"
                        )
                    },
                    customTrailingContent = {
                        SmartWelcomeProfileAvatar(
                            photoSource = activeAvatarPhotoSource,
                            contentDescription = if (isParentOrStudent && myStudent != null) {
                                "صورة ${myStudent.studentName}"
                            } else {
                                "صورة ${currentUser?.fullName ?: "المستخدم"}"
                            },
                            persona = activeAvatarPersona,
                            statusBadge = activeDailyStatusBadge,
                            onClick = {
                                when {
                                    isParentOrStudent -> viewModel.navigateToSection(AppSection.STUDENT_PERSONAL_PROFILE)
                                    isTeacher -> viewModel.navigateToSection(AppSection.STAFF_SELF_ATTENDANCE)
                                    else -> viewModel.navigateToSection(AppSection.SETTINGS)
                                }
                            },
                            avatarSize = 86.dp
                        )
                    },
                    modifier = edgeToEdgeWaveModifier.zIndex(5f)
                )

                // 2) الشريط الزمردي الداكن المدمج أسفل بطاقة الترحيب — مخصّص حصرياً لتبليغ إدارة المدرسة / تنبيه المدير فقط
                // (بدون خلط تعميم المطور وبدون خلط تنبيه البث الصوتي أو غيره)
                val principalOnlyAlerts = remember(
                    shouldShowUrgentAlertBanner,
                    currentUrgentSig,
                    activeUrgentAlert.message,
                    activeUrgentAlert.updatedAt,
                    isAdmin
                ) {
                    if (shouldShowUrgentAlertBanner) {
                        listOf(
                            SchoolBannerAlertItem(
                                id = "principal_${currentUrgentSig}_${activeUrgentAlert.updatedAt}",
                                type = SchoolBannerAlertType.PRINCIPAL_URGENT,
                                badgeText = "تنبيه هام من الإدارة",
                                title = "تبليغ إدارة المدرسة",
                                subtitle = activeUrgentAlert.message,
                                displayDurationMs = 6500L,
                                onClick = if (isAdmin) {
                                    { viewModel.openUrgentSchoolAlertModal() }
                                } else null,
                                showPrincipalActions = true,
                                onEditPrincipalAlert = { viewModel.openUrgentSchoolAlertModal() },
                                onStopPrincipalAlert = { viewModel.deleteOrStopUrgentSchoolAlert() },
                                onDismissPrincipalAlert = { viewModel.dismissUrgentSchoolAlertLocally() }
                            )
                        )
                    } else {
                        emptyList()
                    }
                }

                // تنبيهات مدرسية ثانوية (العطل الرسمية القادمة خلال 1-3 أيام أو الامتحانات القريبة) — منفصلة تماماً عن شريط تبليغ المدير
                val secondarySchoolAlerts = remember(
                    activeUrgentAlert.message,
                    todayHolidayLabel,
                    isDashboardUnifiedHoliday,
                    holidaysConfig,
                    examSchedules,
                    scopedNotifications,
                    myStudent?.gradeClass,
                    isAdmin,
                    isParentOrStudent
                ) {
                    val items = mutableListOf<SchoolBannerAlertItem>()

                    // العطل الرسمية القادمة فقط (خلال 1-3 أيام): نمنع تكرار عطلة اليوم لأنها معروضة بالفعل داخل بطاقة الترحيب الخضراء
                    if (todayHolidayLabel == null && !isDashboardUnifiedHoliday) {
                        val upcomingHoliday = holidaysConfig.officialHolidays
                            .mapNotNull { hol ->
                                val days = DateCountdownHelper.daysUntilDate(hol.dateIso)
                                if (days != null && days in 1L..3L) hol to days else null
                            }
                            .minByOrNull { it.second }
                        if (upcomingHoliday != null) {
                            val (hol, daysLeft) = upcomingHoliday
                            val whenText = when (daysLeft) {
                                1L -> "غداً"
                                2L -> "بعد غد"
                                else -> "خلال $daysLeft أيام"
                            }
                            items.add(
                                SchoolBannerAlertItem(
                                    id = "holiday_upcoming_${hol.id}_${hol.dateIso}",
                                    type = SchoolBannerAlertType.OFFICIAL_HOLIDAY,
                                    badgeText = "عطلة رسمية قادمة",
                                    title = "${hol.title} ($whenText)",
                                    subtitle = "الموافق ${hol.dateIso} — عطلة رسمية معتمدة في التقويم المدرسي",
                                    displayDurationMs = 4000L,
                                    onClick = if (isAdmin) {
                                        { viewModel.openHolidaysManagementModal() }
                                    } else null
                                )
                            )
                        }
                    }

                    // الامتحانات القريبة خلال 0-3 أيام
                    val nearestUpcomingExam = examSchedules
                        .asSequence()
                        .filter { exam ->
                            if (isParentOrStudent && myStudent != null && exam.gradeClass.isNotBlank()) {
                                ArabicTextNormalizer.matchesClass(exam.gradeClass, myStudent.gradeClass)
                            } else true
                        }
                        .mapNotNull { exam ->
                            val days = exam.daysRemainingUntilExam()
                            if (days != null && days in 0L..3L) exam to days else null
                        }
                        .minByOrNull { it.second }
                    if (nearestUpcomingExam != null) {
                        val (exam, daysLeft) = nearestUpcomingExam
                        val examTimingText = when (daysLeft) {
                            0L -> "اليوم"
                            1L -> "غداً"
                            2L -> "بعد غد"
                            else -> "خلال $daysLeft أيام"
                        }
                        val detailsParts = buildList {
                            if (exam.gradeClass.isNotBlank()) add("الصف: ${exam.gradeClass}")
                            if (exam.timeSlot.isNotBlank()) add("الوقت: ${exam.timeSlot}")
                            if (exam.hallNumber.isNotBlank()) add("القاعة: ${exam.hallNumber}")
                        }
                        items.add(
                            SchoolBannerAlertItem(
                                id = "exam_${exam.id}_${exam.examDate}",
                                type = SchoolBannerAlertType.OTHER_IMPORTANT,
                                badgeText = "تنبيه امتحانات",
                                title = "امتحان ${exam.subjectName} ($examTimingText)",
                                subtitle = detailsParts.joinToString(" • ").ifBlank {
                                    "تاريخ الامتحان: ${exam.examDate} (${exam.examType})"
                                },
                                displayDurationMs = 4000L,
                                onClick = { viewModel.navigateToSection(AppSection.EXAMS_GRADES) }
                            )
                        )
                    }

                    val urgentImportantNotif = scopedNotifications.firstOrNull { notif ->
                        !notif.isRead &&
                            (notif.isUrgent || notif.priority.equals("high", ignoreCase = true)) &&
                            notif.body.isNotBlank() &&
                            notif.body.trim() != activeUrgentAlert.message.trim()
                    }
                    if (urgentImportantNotif != null) {
                        items.add(
                            SchoolBannerAlertItem(
                                id = "notif_${urgentImportantNotif.id}",
                                type = SchoolBannerAlertType.OTHER_IMPORTANT,
                                badgeText = "تنبيه مدرسي هام",
                                title = urgentImportantNotif.title.ifBlank { "تنبيه مدرسي" },
                                subtitle = urgentImportantNotif.body,
                                displayDurationMs = 4000L,
                                onClick = { onOpenNotificationsDialog() }
                            )
                        )
                    }

                    items.sortedBy { it.type.priorityOrder }
                }

                val hasPrincipalDockedStrip = principalOnlyAlerts.isNotEmpty()
                if (hasPrincipalDockedStrip) {
                    SchoolDynamicAlertsCarouselBanner(
                        alerts = principalOnlyAlerts,
                        isAdmin = isAdmin,
                        dockedUnderHeroWave = true,
                        topWaveOverlapPadding = 22.dp,
                        modifier = Modifier
                            .seamlessWaveOverlap(24.dp)
                            .zIndex(4f)
                    )
                }

                // 3) شريط وتنبيه البث الصوتي المستقل بالكامل — يعود لمكانه الأصلي مباشرة أسفل تموّج بطاقة الترحيب
                // (شرط مستقل تماماً بدون أي if/else مع تعميم المطور أو تبليغ المدير)
                if (homeBannerAudioRoom != null) {
                    com.example.livebroadcast.HomeLiveAudioBroadcastCard(
                        room = homeBannerAudioRoom,
                        topOverlapPadding = if (hasPrincipalDockedStrip) 14.dp else 22.dp,
                        onJoinClick = {
                            if (homeBannerAudioRoom.isLive && onJoinLiveAudioRoom != null) {
                                onJoinLiveAudioRoom(homeBannerAudioRoom)
                            } else {
                                showPastBroadcastsHistoryDialog = true
                            }
                        },
                        onOpenHistoryClick = {
                            showPastBroadcastsHistoryDialog = true
                        },
                        modifier = Modifier
                            .seamlessWaveOverlap(if (hasPrincipalDockedStrip) 16.dp else 24.dp)
                            .zIndex(3f)
                    )
                }

                // تنبيهات العطل القادمة والامتحانات الثانوية (منفصلة أسفل شريط البث حتى لا تختلط بتبليغ المدير)
                if (secondarySchoolAlerts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SchoolDynamicAlertsCarouselBanner(
                        alerts = secondarySchoolAlerts,
                        isAdmin = isAdmin,
                        dockedUnderHeroWave = false,
                        modifier = Modifier.zIndex(2f)
                    )
                }

                if (showPastBroadcastsHistoryDialog) {
                    val activeSchoolIdForHistory = schoolConfig.schoolId.ifBlank { "default_school" }
                    com.example.livebroadcast.PastBroadcastsHistoryDialog(
                        endedRooms = pastEndedAudioRooms,
                        isPrincipal = isAdmin,
                        isProcessingDelete = isDeletingPastBroadcasts,
                        onDeleteSingle = { roomToDelete ->
                            isDeletingPastBroadcasts = true
                            liveHistoryScope.launch {
                                com.example.livebroadcast.LiveAudioBroadcastCloudStore.deleteRoomFromHistory(
                                    context = liveHistoryContext,
                                    rawSchoolId = activeSchoolIdForHistory,
                                    roomId = roomToDelete.id
                                )
                                isDeletingPastBroadcasts = false
                                viewModel.showToastAlert("تم حذف البث من السجل بنجاح", isSuccess = true)
                            }
                        },
                        onClearAll = {
                            isDeletingPastBroadcasts = true
                            liveHistoryScope.launch {
                                val deletedCount = com.example.livebroadcast.LiveAudioBroadcastCloudStore.clearAllEndedHistory(
                                    context = liveHistoryContext,
                                    rawSchoolId = activeSchoolIdForHistory
                                )
                                isDeletingPastBroadcasts = false
                                viewModel.showToastAlert("تم مسح $deletedCount من سجل البثوث السابقة بنجاح", isSuccess = true)
                            }
                        },
                        onDismiss = { showPastBroadcastsHistoryDialog = false }
                    )
                }

                // 5) Top 3 Auto-Rotating Rated Teachers Wave Spotlight
                if (featureSettings.showTopTeacherOnHome && topRatedTeachers.isNotEmpty() && topTeacherSummary != null) {
                    val hasAudioStrip = homeBannerAudioRoom != null
                    val hasSecondaryStrip = secondarySchoolAlerts.isNotEmpty()
                    val hasFlatStripAbove = hasAudioStrip || hasSecondaryStrip
                    val spotlightOverlap = when {
                        hasFlatStripAbove -> 0.dp
                        hasPrincipalDockedStrip -> 12.dp
                        else -> 24.dp
                    }
                    SeamlessWaveTeacherSpotlightSection(
                        teacherName = topTeacherSummary.teacher.fullName,
                        teacherSubjects = topTeacherSummary.teacher.specialty,
                        averageRating = topTeacherSummary.averageRating,
                        totalRatingsCount = topTeacherSummary.totalRatingsCount,
                        topTeachers = topRatedTeachers,
                        isAdmin = isAdmin,
                        topOverlapPadding = if (hasFlatStripAbove) 0.dp else (spotlightOverlap - 4.dp).coerceAtLeast(0.dp),
                        onOpenEvaluationSection = {
                            viewModel.navigateToSection(AppSection.TEACHER_EVALUATION)
                        },
                        onHideFromHome = {
                            viewModel.toggleShowTopTeacherOnHome(false)
                        },
                        modifier = Modifier
                            .then(if (hasFlatStripAbove) Modifier.padding(top = 6.dp) else Modifier)
                            .seamlessWaveOverlap(spotlightOverlap)
                            .zIndex(1f)
                    )
                }
            }
        }

        // Strict Privacy Isolation vs Admin/Teacher Stat Cards
        item {
            if (isParentOrStudent && myStudent != null) {
                val issuedReportCards by viewModel.issuedReportCards.collectAsState()
                val activeCelebrationCard by viewModel.activeCelebrationReportCard.collectAsState()
                val myLatestReportCard = remember(issuedReportCards, myStudent.id) {
                    viewModel.getLatestHomeBannerReportCardForStudent(myStudent.id)
                }

                activeCelebrationCard?.let { cardToView ->
                    val stuGrades = grades.filter { it.studentId == cardToView.studentId }
                    LuxuryInteractiveReportCardModal(
                        reportCard = cardToView,
                        schoolConfig = schoolConfig,
                        onDismiss = { viewModel.closeCelebrationReportCardModal() },
                        onPrintPdf = {
                            val res = DocumentAndIdExporter.exportStudentReportCardPdf(
                                context = context,
                                student = myStudent,
                                grades = stuGrades,
                                schoolConfig = schoolConfig,
                                principalName = cardToView.principalName,
                                periodLabel = cardToView.periodType.arabicTitle,
                                reportCard = cardToView
                            )
                            viewModel.showBannerMessage(res)
                        }
                    )
                }

                if (myLatestReportCard != null) {
                    ParentIssuedReportCardArrivalBanner(
                        reportCard = myLatestReportCard,
                        onClick = { viewModel.openCelebrationReportCardModal(myLatestReportCard) },
                        onDismissFromHome = { viewModel.dismissIssuedReportCardFromHome(myLatestReportCard.id) },
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                // PRIVATE STUDENT-ONLY DASHBOARD STATS (Strictly NO general school stats!)
                val myTodayStatus = if (todayHolidayLabel != null) {
                    AttendanceStatus.HOLIDAY
                } else {
                    viewModel.getStudentStatusForDate(myStudent, todayIso)
                }
                val myTotalAbsences = viewModel.getTotalAbsenceDays(myStudent.id)
                val myTotalPresent = viewModel.getTotalPresentDays(myStudent.id)
                val myClassHomeworks = homeworks.filter {
                    it.gradeClass == myStudent.gradeClass && it.sectionName == myStudent.sectionName
                }
                val myLatestIssuedOfficialCard = remember(issuedReportCards, myStudent.id) {
                    viewModel.getLatestIssuedReportCardForStudent(myStudent.id)
                }
                val myReportsCount = reports.count { it.studentId == myStudent.id }
                val myTuition = tuitions.firstOrNull { it.studentId == myStudent.id }
                val myBadges = remember(attendance, grades, myStudent.id) {
                    viewModel.getStudentAutoBadges(myStudent.id)
                }
                val allMyBehaviors = remember(dailyBehaviors, myStudent.id) {
                    dailyBehaviors.filter { it.studentId == myStudent.id }
                }
                val myBehaviors = remember(allMyBehaviors, dashboardBehaviorVisibleCount) {
                    allMyBehaviors.take(dashboardBehaviorVisibleCount)
                }

                // Live School Bus Departure/Arrival Alert Banner at Top of Dashboard for Subscribed Student & Parent
                val matchedStudentRoute = remember(
                    myStudent.busRouteId,
                    myStudent.busRouteName,
                    schoolConfig.registeredBusRoutes,
                    schoolConfig.busDriverName,
                    schoolConfig.busRouteAreaName
                ) {
                    val allRoutes = schoolConfig.effectiveBusRoutesList
                    allRoutes.firstOrNull {
                        (myStudent.busRouteId.isNotBlank() && it.id == myStudent.busRouteId) ||
                            (myStudent.busRouteName.isNotBlank() && it.routeAreaName == myStudent.busRouteName)
                    } ?: allRoutes.firstOrNull()
                }
                val effectiveBusEventToday = remember(
                    matchedStudentRoute?.activeBusEvent,
                    matchedStudentRoute?.activeBusEventDateIso,
                    schoolConfig.activeBusEvent,
                    schoolConfig.activeBusEventDateIso,
                    todayIso
                ) {
                    if (matchedStudentRoute != null &&
                        matchedStudentRoute.activeBusEventDateIso == todayIso &&
                        matchedStudentRoute.activeBusEvent.isNotBlank()
                    ) {
                        runCatching { BusEventType.valueOf(matchedStudentRoute.activeBusEvent) }
                            .getOrDefault(schoolConfig.effectiveActiveBusEventForDate(todayIso))
                    } else {
                        schoolConfig.effectiveActiveBusEventForDate(todayIso)
                    }
                }
                val effectiveBusTimestampToday = remember(
                    matchedStudentRoute?.activeBusEventTimestamp,
                    matchedStudentRoute?.activeBusEventDateIso,
                    schoolConfig.activeBusEventTimestamp,
                    schoolConfig.activeBusEventDateIso,
                    todayIso
                ) {
                    if (matchedStudentRoute != null &&
                        matchedStudentRoute.activeBusEventDateIso == todayIso &&
                        matchedStudentRoute.activeBusEventTimestamp.isNotBlank()
                    ) {
                        matchedStudentRoute.activeBusEventTimestamp
                    } else if (schoolConfig.activeBusEventDateIso == todayIso) {
                        schoolConfig.activeBusEventTimestamp
                    } else {
                        ""
                    }
                }
                val resolvedStudentRouteName = matchedStudentRoute?.routeAreaName
                    ?.takeIf { it.isNotBlank() && it != "الخط الصباحي والمسائي" }
                    ?: myStudent.busRouteName.takeIf { it.isNotBlank() && it != "الخط الصباحي والمسائي" }
                    ?: schoolConfig.busRouteAreaName
                val resolvedStudentVehicleTypeColor = matchedStudentRoute?.vehicleTypeAndColor
                    ?.takeIf { it.isNotBlank() }
                    ?: myStudent.busVehicleTypeAndColor.takeIf { it.isNotBlank() }
                    ?: schoolConfig.busVehicleTypeAndColor
                val resolvedStudentPlateNumber = matchedStudentRoute?.vehiclePlateNumber
                    ?.takeIf { it.isNotBlank() }
                    ?: myStudent.busVehicleNumber.takeIf { it.isNotBlank() }
                    ?: schoolConfig.busVehicleNumber
                val resolvedStudentDriverName = matchedStudentRoute?.driverName
                    ?.takeIf { it.isNotBlank() }
                    ?: schoolConfig.busDriverName.takeIf { it.isNotBlank() }
                    ?: myStudent.busDriverName
                val resolvedStudentDriverPhone = matchedStudentRoute?.driverPhone
                    ?.takeIf { it.isNotBlank() }
                    ?: schoolConfig.busDriverPhone.takeIf { it.isNotBlank() }
                    ?: myStudent.busDriverPhone

                val isHolidayTodayForBus = todayHolidayLabel != null ||
                    myTodayStatus == AttendanceStatus.HOLIDAY ||
                    viewModel.isDateHoliday(todayIso)

                if (!isHolidayTodayForBus && myStudent.isBusSubscribed && (featureSettings.busTrackingEnabled || schoolConfig.schoolType == SchoolType.PRIVATE)) {
                    ParentStudentLiveBusAlertBannerCard(
                        studentName = myStudent.fullNameWithFather,
                        routeName = resolvedStudentRouteName,
                        vehicleTypeAndColor = resolvedStudentVehicleTypeColor,
                        vehiclePlateNumber = resolvedStudentPlateNumber,
                        driverName = resolvedStudentDriverName,
                        driverPhone = resolvedStudentDriverPhone,
                        morningBoardedTime = myStudent.getMorningBoardedTimeToday(todayIso),
                        returnDepartedTime = myStudent.getReturnDepartedTimeToday(todayIso),
                        activeBusEventName = effectiveBusEventToday.name,
                        activeBusTimestamp = effectiveBusTimestampToday,
                        onClick = { viewModel.navigateToSection(AppSection.SCHOOL_TRANSPORT) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    )
                }

                // إشعارات الصعود والنزول التفاعلية لدى ولي الأمر والطالب (تظهر للمشتركين فقط وتتصفر تلقائياً في بداية كل يوم جديد وتختفي في العطل الرسمية)
                val todayBoardingStatus = myStudent.getEffectiveBoardingStatusToday(todayIso)
                val todayBoardingTimestamp = myStudent.getEffectiveBoardingTimestampToday(todayIso)
                if (!isHolidayTodayForBus && myStudent.isBusSubscribed && todayBoardingStatus.isNotBlank() && todayBoardingTimestamp.isNotBlank()) {
                    val effectiveDriverForBoarding = resolvedStudentDriverName
                        .ifBlank { myStudent.busBoardingDriverName }
                        .ifBlank { "السائق المعتمد" }
                    BezierInteractiveBoardingStatusCard(
                        studentName = myStudent.fullNameWithFather,
                        boardingStatus = todayBoardingStatus,
                        boardingTimestamp = todayBoardingTimestamp,
                        driverName = effectiveDriverForBoarding,
                        morningBoardedTime = myStudent.getMorningBoardedTimeToday(todayIso),
                        returnDepartedTime = myStudent.getReturnDepartedTimeToday(todayIso),
                        routeName = resolvedStudentRouteName,
                        vehicleDetails = listOf(resolvedStudentVehicleTypeColor, resolvedStudentPlateNumber)
                            .filter { it.isNotBlank() }
                            .joinToString(" • لوحة: "),
                        onClick = { viewModel.navigateToSection(AppSection.SCHOOL_TRANSPORT) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    )
                }

                // Live Smart Gate Status Card for Parent & Student (Check-In / Check-Out timestamp)
                val todayGateLog = myStudent.getGateLogForDate(todayIso)
                if (todayGateLog != null && (todayGateLog.checkInTime.isNotBlank() || todayGateLog.checkOutTime.isNotBlank())) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("dashboard_student_gate_status_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = AdaptiveSoftSurface,
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = DeepEmerald
                            ) {
                                Icon(
                                    imageVector = if (todayGateLog.isDeparted) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.Login,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (todayGateLog.isDeparted) {
                                        "غادر المدرسة الساعة ${todayGateLog.checkOutTime} (وقت الدخول: ${todayGateLog.checkInTime.ifBlank { "—" }})"
                                    } else {
                                        "متواجد داخل المدرسة منذ الساعة ${todayGateLog.checkInTime}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepForestGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (todayGateLog.isDeparted) {
                                        "حركة البوابة الذكية اليوم ($todayIso): ${todayGateLog.departureNote.ifBlank { "انصراف رسمي من البوابة" }}"
                                    } else {
                                        "حركة البوابة الذكية اليوم ($todayIso): تم تسجيل الدخول بأمان عبر بوابة المدرسة"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Smart 1-Tap Dismissal Call for Parents ("أنا أمام المدرسة لاستلام ابني") with Holiday Lock & 3D Car Bezier Radar
                if (currentUser?.role == UserRole.PARENT && featureSettings.dismissalCallEnabled) {
                    val activeCall = dismissalCalls.firstOrNull { it.studentId == myStudent.id && !it.isAcknowledged }
                    val isHolidayToday = todayHolidayLabel != null || myTodayStatus == AttendanceStatus.HOLIDAY
                    InteractiveParentDismissalPickupCard(
                        student = myStudent,
                        activeCall = activeCall,
                        isHoliday = isHolidayToday,
                        holidayLabel = todayHolidayLabel ?: "عطلة رسمية",
                        onTriggerCall = { viewModel.triggerParentDismissalCall(myStudent) },
                        onHolidayLockedClick = {
                            viewModel.showToastAlert(
                                "الاستدعاء السريع يعمل فقط خلال أيام وأوقات الدوام الرسمي — اليوم عطلة رسمية",
                                isSuccess = false
                            )
                        },
                        buttonTestTag = "dashboard_parent_dismissal_call_btn",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    )
                }

                // Recent Daily Follow-Up & Behavior Log for Student/Parent (Compact top 3 + Full Log Modal)
                if (featureSettings.dailyBehaviorEnabled && allMyBehaviors.isNotEmpty()) {
                    CompactDailyBehaviorCard(
                        title = "دفتر المتابعة اليومي والسلوك (${myStudent.studentName}):",
                        studentName = myStudent.fullNameWithFather,
                        behaviors = allMyBehaviors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    )
                }

                // كتلة الواحات البانورامية الموحّدة بعرض الشاشة الكامل (تتكيّف تلقائياً مع الواحات المفعّلة في المدرسة)
                if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.anyEnabled) {
                    com.example.ui.components.TripleOasisPanoramicEdgeToEdgeBanner(
                        schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
                        studentId = myStudent.id,
                        isDarkMode = isDarkMode,
                        oasesConfig = schoolConfig.oasesConfig,
                        onOpenQuranOasis = {
                            if (schoolConfig.oasesConfig.quranOasisEnabled) {
                                if (onOpenQuranOasis != null) {
                                    onOpenQuranOasis()
                                } else {
                                    showLocalQuranOasis = true
                                }
                            }
                        },
                        onOpenReadingOasis = {
                            if (schoolConfig.oasesConfig.readingOasisEnabled) {
                                if (onOpenReadingOasis != null) {
                                    onOpenReadingOasis()
                                } else {
                                    showLocalReadingOasis = true
                                }
                            }
                        },
                        onOpenMathOasis = {
                            if (schoolConfig.oasesConfig.mathOasisEnabled) {
                                if (onOpenMathOasis != null) {
                                    onOpenMathOasis()
                                } else {
                                    showLocalMathOasis = true
                                }
                            }
                        },
                        onOpenEnglishOasis = {
                            if (schoolConfig.oasesConfig.englishOasisEnabled) {
                                if (onOpenEnglishOasis != null) {
                                    onOpenEnglishOasis()
                                } else {
                                    showLocalEnglishOasis = true
                                }
                            }
                        },
                        onOpenLeaderboard = {
                            if (schoolConfig.oasesConfig.anyEnabled) {
                                if (onOpenLeaderboard != null) {
                                    onOpenLeaderboard()
                                } else {
                                    showLocalLeaderboard = true
                                }
                            }
                        },
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .layout { measurable, constraints ->
                                val bleedPx = 32.dp.roundToPx()
                                val fullW = (constraints.maxWidth + bleedPx).coerceAtLeast(constraints.minWidth)
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = fullW, maxWidth = fullW)
                                )
                                layout(constraints.maxWidth, placeable.height) {
                                    placeable.place(-16.dp.roundToPx(), 0)
                                }
                            }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartStatCard(
                            title = "حالة الحضور اليوم",
                            value = if (todayHolidayLabel != null) "عطلة رسمية" else myTodayStatus.arabicLabel,
                            subtitle = if (todayHolidayLabel != null) todayHolidayLabel else "حضور فعلي: $myTotalPresent يوم • غياب: $myTotalAbsences يوم",
                            icon = Icons.Filled.FactCheck,
                            accentColor = when {
                                todayHolidayLabel != null || myTodayStatus == AttendanceStatus.HOLIDAY -> GoldAccent
                                myTodayStatus == AttendanceStatus.ABSENT -> DangerRed
                                myTodayStatus == AttendanceStatus.UNRECORDED -> Color(0xFF64748B)
                                else -> PrimaryLight
                            },
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.navigateToSection(AppSection.ATTENDANCE) }
                        )
                        SmartStatCard(
                            title = "تحضير وواجبات صفه",
                            value = "${myClassHomeworks.size} واجب",
                            subtitle = "${myStudent.gradeClass} (${myStudent.sectionName})",
                            icon = Icons.Filled.MenuBook,
                            accentColor = SecondaryLight,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.navigateToSection(AppSection.SCHEDULE_HOMEWORK) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartStatCard(
                            title = "نتائج الطالب المعتمدة",
                            value = myLatestIssuedOfficialCard?.let { "${it.averagePercent}%" } ?: "لم تصدر بعد",
                            subtitle = myLatestIssuedOfficialCard?.periodType?.shortLabel ?: "بانتظار اعتماد وإصدار النتائج",
                            icon = Icons.Filled.Assessment,
                            accentColor = InfoBlue,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.navigateToSection(AppSection.EXAMS_GRADES) }
                        )
                        SmartStatCard(
                            title = "البلاغات الخاصة",
                            value = "$myReportsCount تبليغ",
                            subtitle = "مراسلة الإدارة المباشرة",
                            icon = Icons.Filled.Forum,
                            accentColor = GoldAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.navigateToSection(AppSection.REPORTS_CHAT) }
                        )
                    }

                    if (schoolConfig.schoolType == SchoolType.PRIVATE && featureSettings.tuitionEnabled && myTuition != null) {
                        SmartStatCard(
                            title = "الأقساط الدراسية الخاصة بالطالب (${myStudent.studentName})",
                            value = "الواصل: ${myTuition.paidAmount} د.ع",
                            subtitle = "المتبقي: ${myTuition.remainingAmount} د.ع • الاستحقاق القادم: ${myTuition.nextDueDate}",
                            icon = Icons.Filled.Payments,
                            accentColor = Color(0xFF0D9488),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { viewModel.navigateToSection(AppSection.TUITION_FEES) }
                        )
                    }

                    // Smart Canteen E-Wallet Card for Parent & Student
                    if (schoolConfig.isCanteenWalletEnabled && featureSettings.canteenWalletEnabled) {
                        ParentStudentCanteenWalletCard(
                            student = myStudent,
                            todayIso = todayIso,
                            isParentRole = currentUser?.role == UserRole.PARENT,
                            onUpdateDailyLimit = { newLimit, onComplete ->
                                viewModel.updateStudentDailySpendLimit(myStudent.id, newLimit)
                                onComplete(true, "تم حفظ السقف اليومي بنجاح")
                            },
                            onOpenWalletBarcodePass = {
                                walletPassStudent = myStudent
                            }
                        )
                    }
                }
            }
        }
        val normLayout = homeLayoutConfig.normalized()
        val visBlocks = normLayout.blockOrder.filter { it !in normLayout.hiddenBlocks }
        val showStaff = !(isParentOrStudent && myStudent != null)
        val firstStat = visBlocks.firstOrNull { it in setOf("stats_presence","stats_exec_tools","stats_gate_summary","stats_counters","stats_bus","stats_canteen") && ((it != "stats_presence" && it != "stats_exec_tools") || isAdmin) && (it != "stats_canteen" || canManageCanteen) }
        visBlocks.forEach { bk ->
            if (showStaff && bk == firstStat) {
                item(key = "home_stats_hdr") { SectionDividerHeaderWithLines(title = if (isTeacher) "إحصائيات صفوفك وطلابك المسندين" else "لوحة الإحصائيات العامة للمدرسة") }
            }
            when (bk) {
                "stats_presence" -> if (showStaff && isAdmin) item(key = "hb_pres") {
                    // Principal Real-Time Platform Activity Card (النشاط اللحظي للمنصة)
                    if (isAdmin) {
                        com.example.ui.components.RealTimePlatformPresenceCard(
                            summary = platformPresenceSummary,
                            onRefreshNow = { viewModel.refreshActivePresenceNow(isManual = true) },
                            onOpenDetailsSheet = {
                                viewModel.refreshActivePresenceNow(isManual = true)
                                showPresenceDetailsSheet = true
                            }
                        )
                    }


}
                "stats_exec_tools" -> if (showStaff && isAdmin) item(key = "hb_exec") {
                    // Balanced Side-by-Side Row: Smart Advisor & Management Center (المستشار الذكي + مركز الإدارة)
                    if (isAdmin) {
                        com.example.ui.components.PrincipalExecutiveToolsPairRow(
                            showSmartAdvisor = featureSettings.isAiAdvisorVisibleOnHome,
                            onOpenSmartAdvisor = { viewModel.openAiSchoolAdvisor(0) },
                            onOpenManagementCenter = { viewModel.openMinistryExecutiveSuite(0) }
                        )
                    }


}
                "stats_gate_summary" -> if (showStaff) item(key = "hb_gate") {
                    // 3D Daily Attendance & Gate Summary Banner Card (موجز الدوام وحركة البوابة اليومية)
                    val dailySummaryShiftSubtitle = remember(unifiedShiftSchedule, isDashboardUnifiedHoliday, todayHolidayLabel) {
                        when {
                            isDashboardUnifiedHoliday ->
                                "${todayHolidayLabel ?: "عطلة رسمية"} • نظام الدوام وحركة البوابة متزامن مع جدول المدرسة"
                            unifiedShiftSchedule.isConfigured -> {
                                val range12h = StaffAttendanceDateUtils.formatShiftRangeArabic12h(
                                    unifiedShiftSchedule.shiftStart,
                                    unifiedShiftSchedule.shiftEnd
                                )
                                val absLabel = StaffAttendanceDateUtils.formatArabicAbsenceHours(unifiedShiftSchedule.absenceAfterHours)
                                "دوام ${unifiedShiftSchedule.resolvedShiftType.arabicLabel} • $range12h • الغياب بعد $absLabel"
                            }
                            else -> "متابعة حضور وغياب وإجازات كل صف وحركة الدخول والانصراف في المدرسة"
                        }
                    }
                    ThreeDDailyAttendanceGateSummaryCard(
                        title = "موجز الدوام وحركة البوابة اليومية",
                        subtitle = dailySummaryShiftSubtitle,
                        buttonText = "عرض التفاصيل",
                        presentCount = presentCount,
                        absentCount = absentCount,
                        checkedInCount = checkedInToday,
                        checkedOutCount = checkedOutToday,
                        insideNowCount = insideSchoolNow,
                        onClick = { viewModel.navigateToSection(AppSection.LIVE_OPERATIONS_RADAR) },
                        testTag = "dashboard_open_live_operations_radar_card"
                    )


}
                "stats_counters" -> if (showStaff) item(key = "hb_cnt") { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val realTeacherSupervisedCount = remember(students, currentUser, schoolConfig.schoolId) {
                            val activeTeacher = currentUser
                            if (isTeacher && activeTeacher != null) viewModel.getTeacherSupervisedStudentsCount(activeTeacher) else scopedStudents.size
                        }
                        SmartStatCard(
                            title = if (isTeacher) "الطلاب المشرف عليهم" else "إجمالي الطلبة",
                            value = "$realTeacherSupervisedCount طالب",
                            subtitle = if (isTeacher) "العدد الفعلي المسجل في صفوفك وشعبك" else "$staffPluralLabel: $teachersCount",
                            icon = Icons.Filled.Groups,
                            accentColor = PrimaryLight,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (isAdmin) viewModel.navigateToSection(AppSection.STUDENTS_DIRECTORY)
                                else viewModel.navigateToSection(AppSection.ATTENDANCE)
                            }
                        )
                        SmartStatCard(
                            title = "سجل الحضور اليومي",
                            value = when {
                                todayHolidayLabel != null -> "عطلة رسمية"
                                presentCount == 0 && unrecordedCount == scopedStudents.size && scopedStudents.isNotEmpty() -> "بانتظار الرصد"
                                else -> "$presentCount حاضر"
                            },
                            subtitle = if (todayHolidayLabel != null) {
                                todayHolidayLabel
                            } else {
                                "الغياب: $absentCount • مجاز: $excusedCount • بانتظار الرصد: $unrecordedCount"
                            },
                            icon = Icons.Filled.FactCheck,
                            accentColor = if (todayHolidayLabel != null) GoldAccent else InfoBlue,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.navigateToSection(AppSection.ATTENDANCE) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartStatCard(
                            title = "الواجبات والتحضير",
                            value = "${scopedHomeworks.size} واجب",
                            subtitle = if (isTeacher) "ضمن موادك وصفوفك المسندة" else "محدث للصفوف المسجلة",
                            icon = Icons.Filled.MenuBook,
                            accentColor = SecondaryLight,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.navigateToSection(AppSection.SCHEDULE_HOMEWORK) }
                        )
                        if (featureSettings.honorRollEnabled) {
                            SmartStatCard(
                                title = "لوحة الشرف للمتفوقين",
                                value = "$honorCount متفوق",
                                subtitle = if (isTeacher) "ضمن طلابك المسندين" else "أوائل الصفوف",
                                icon = Icons.Filled.EmojiEvents,
                                accentColor = Color(0xFF059669),
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.navigateToSection(AppSection.HONOR_ROLL) }
                            )
                        }
                    }

                    if (isAdmin && schoolConfig.schoolType == SchoolType.PRIVATE && featureSettings.tuitionEnabled) {
                        val totalPaid = tuitions.sumOf { it.paidAmount }
                        val totalRemaining = tuitions.sumOf { it.remainingAmount }
                        SmartStatCard(
                            title = "ملخص نظام الأقساط الدراسية (مدرسة أهلية)",
                            value = "الواصل: $totalPaid د.ع",
                            subtitle = "المتبقي الكلي: $totalRemaining د.ع — اضغط لإدارة الدفعات والوصولات",
                            icon = Icons.Filled.Payments,
                            accentColor = Color(0xFF0D9488),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { viewModel.navigateToSection(AppSection.TUITION_FEES) }
                        )
                    }


} }
                "stats_bus" -> if (showStaff) item(key = "hb_bus") {
                    // School Bus & Transport Executive Telemetry Summary Card (RBAC-enforced)
                    val busSubscribersCount = students.count { it.isBusSubscribed && it.isActive }
                    val canManageTransportOnDashboard = remember(currentUser, schoolConfig) {
                        viewModel.canUserManageTransport(currentUser)
                    }
                    val isParentOrStudentBusSubscribed = (!isAdmin && !isTeacher) && scopedStudents.any { it.isBusSubscribed }
                    if ((featureSettings.busTrackingEnabled || schoolConfig.schoolType == SchoolType.PRIVATE) &&
                        (canManageTransportOnDashboard || isParentOrStudentBusSubscribed)
                    ) {
                        SchoolBusQuickAlertsCard(
                            busSubscribersCount = busSubscribersCount,
                            schoolConfig = schoolConfig,
                            todayHolidayLabel = todayHolidayLabel,
                            canControlTrip = canManageTransportOnDashboard,
                            onSendBusAlert = { eventType, isHolidayOverride ->
                                viewModel.sendBusTrackingAlert(eventType = eventType, isHolidayOverride = isHolidayOverride)
                            },
                            onEndBusTrip = { viewModel.endBusTrip() },
                            onOpenTransportSection = { viewModel.navigateToSection(AppSection.SCHOOL_TRANSPORT) }
                        )
                    }


}
                "stats_canteen" -> if (showStaff && canManageCanteen) item(key = "hb_can") {
                    // Smart Canteen POS & Wallet Management Card (for Principal and Authorized Teacher/Cashier)
                    if (canManageCanteen) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCanteenPosDialog = true }
                                .testTag("dashboard_open_canteen_pos_card"),
                            shape = RoundedCornerShape(18.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                DeepEmerald,
                                                RoyalGreen
                                            )
                                        )
                                    )
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Storefront,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "نظام كاشير ومحفظة الحانوت الذكية",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "نقطة بيع الباركود (POS) وشحن أرصدة الطلاب سحابياً",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.92f)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        shadowElevation = 2.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.QrCodeScanner,
                                                contentDescription = null,
                                                tint = DeepEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "فتح الكاشير",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeepEmerald,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

}
                "sections_grid" -> item(key = "hb_secs") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionDividerHeaderWithLines(title = "الأقسام التعليمية والإدارية", modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
            val sectionsList = remember(schoolConfig.schoolType, featureSettings, currentUser) {
                buildList {
                    if (isParentOrStudent) {
                        add(Triple(AppSection.STUDENT_PERSONAL_PROFILE, Icons.Filled.Badge, "ملف الطالب الشخصي الشامل والمواظبة والدرجات"))
                    }
                    if (isTeacher) {
                        add(Triple(AppSection.STAFF_SELF_ATTENDANCE, Icons.Filled.Fingerprint, "البصمة الإلكترونية الذكية عبر النطاق الجغرافي وطلبات الإجازات"))
                    }
                    if (isAdmin) {
                        add(Triple(AppSection.GATE_LIVE_MONITOR, Icons.Filled.FactCheck, "رصد لحظي مباشر لدخول وانصراف الطلبة والكادر من بوابة مدرستي"))
                        add(Triple(AppSection.STAFF_ATTENDANCE_ADMIN, Icons.Filled.Fingerprint, "حضور وبصمة الكوادر التدريسية والنطاق الجغرافي والإجازات"))
                        add(Triple(AppSection.TEACHING_STAFF, Icons.Filled.Groups, "سجل الكادر التدريسي المدمج ومؤشرات الإشراف"))
                        add(Triple(AppSection.STUDENTS_DIRECTORY, Icons.Filled.People, "سجل وأسماء الطلاب حسب الصف والشعبة والنقل الفوري"))
                    }
                    add(Triple(AppSection.ATTENDANCE, Icons.Filled.HowToReg, if (isParentOrStudent) "حالة الحضور وعداد الغياب الخاص" else "رصد الحضور والغياب وتبليغ واتساب"))
                    add(Triple(AppSection.SCHEDULE_HOMEWORK, Icons.Filled.CalendarMonth, "جدول الحصص والتحضير اليومي"))
                    add(Triple(AppSection.CURRICULUM_BOOKS, Icons.Filled.AutoStories, "المناهج العراقية الرسمية وقارئ الكتب الفائق"))
                    add(Triple(AppSection.SMART_CURRICULUM_PLAN, Icons.Filled.Timeline, "الخطة الدراسية السنوية والمنهج الذكي بالذكاء الاصطناعي"))
                    add(Triple(AppSection.EXAMS_GRADES, Icons.Filled.Assessment, if (isParentOrStudent) "جدول كشف درجات الطالب التفصيلي" else "الامتحانات ورصد الدرجات حسب المادة"))
                    if (featureSettings.honorRollEnabled) {
                        add(Triple(AppSection.HONOR_ROLL, Icons.Filled.WorkspacePremium, "لوحة الشرف للمتفوقين (عام)"))
                    }
                    add(Triple(AppSection.TEACHER_EVALUATION, Icons.Filled.Star, "تقييم وتميّز الكادر التدريسي الموثق"))
                    if (schoolConfig.schoolType == SchoolType.PRIVATE && featureSettings.tuitionEnabled && !isTeacher) {
                        add(Triple(AppSection.TUITION_FEES, Icons.Filled.AccountBalanceWallet, if (isParentOrStudent) "أقساط الطالب ووصولات الدفع" else "الأقساط الدراسية ووصولات الدفع"))
                    }
                    add(Triple(AppSection.REPORTS_CHAT, Icons.Filled.Forum, if (isParentOrStudent) "بلاغات الطالب ومراسلة الإدارة" else "البلاغات الرسمية والمراسلة المباشرة"))
                    add(Triple(AppSection.LIVE_AUDIO_BROADCAST, Icons.Filled.Podcasts, "غرف البث الصوتي المباشر وجلسات الإدارة والكوادر"))
                    add(Triple(AppSection.CLASSROOM_LIVE_VIDEO, Icons.Filled.Videocam, "بث الفصل المباشر (فيديو محمي لأولياء الأمور)"))
                    if (featureSettings.studentActivitiesEnabled) {
                        add(Triple(AppSection.STUDENT_ACTIVITIES, StudentActivitiesLinearVector, "مجتمع ونشاطات الطلبة والإبداعات العلمية"))
                    }
                    if (featureSettings.eventsGalleryEnabled) {
                        add(Triple(AppSection.EVENTS_NEWS, Icons.Filled.Newspaper, "معرض الفعاليات والأخبار (عام)"))
                    }
                    add(Triple(AppSection.STUDENT_COMPREHENSIVE_ARCHIVE, Icons.Filled.FolderSpecial, "الأرشيف الشهري والسنوي الموثق"))
                    if (isAdmin) {
                        add(Triple(AppSection.ADMIN_ACCOUNTS, Icons.Filled.ManageAccounts, "إدارة وتفعيل حسابات المستخدمين"))
                    }
                }
            }


                        val ordered = remember(sectionsList, normLayout, isAdmin, featureSettings.isAiAdvisorVisibleOnHome) {
                            val om = normLayout.sectionOrder.withIndex().associate { it.value to it.index }
                            buildList<HomeSectionGridEntry> {
                                if (isAdmin) {
                                    add(HomeSectionGridEntry("MINISTRY_EXECUTIVE_SUITE", "مركز الإدارة", "التحليلات والتقارير التنفيذية، اللجان الامتحانية، والسجلات الرسمية", Icons.Filled.Gavel, true))
                                    if (featureSettings.isAiAdvisorVisibleOnHome) add(HomeSectionGridEntry("AI_SCHOOL_ADVISOR", "المستشار الذكي", "المحادثة التحليلية، التحليلات الإدارية، ومركز الإشعارات الذكية للمدير", Icons.Filled.Insights, true))
                                }
                                sectionsList.forEach { (sec, ic, dsc) ->
                                    add(HomeSectionGridEntry(sec.name, if (sec == AppSection.STUDENT_COMPREHENSIVE_ARCHIVE) "السجل الأكاديمي الشامل" else sec.arabicTitle, dsc, ic, false, sec))
                                }
                            }.filter { it.key !in normLayout.hiddenSections }.sortedBy { om[it.key] ?: Int.MAX_VALUE }
                        }
                        HomeSectionsOrderedLayout(ordered) { e, blue, mod ->
                            SectionWaveQuickCard3D(title = e.title, subtitle = e.subtitle, icon = e.icon, isBlueAccent = blue, modifier = mod, testTag = "section_card_${e.key}", onClick = {
                                when (e.key) { "MINISTRY_EXECUTIVE_SUITE" -> viewModel.openMinistryExecutiveSuite(0); "AI_SCHOOL_ADVISOR" -> viewModel.openAiSchoolAdvisor(0); else -> e.section?.let { viewModel.navigateToSection(it) } }
                            })
                        }
                    }
                }
                "notifications_center" -> item(key = "hb_notif") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = WarningAmber
                            )
                            Text(
                                text = "مركز الإشعارات الفورية",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (unreadNotifications > 0) {
                                NoWrapBadge(
                                    text = "$unreadNotifications جديد",
                                    icon = Icons.Filled.NewReleases,
                                    containerColor = DangerRed,
                                    contentColor = Color.White
                                )
                            }
                        }

                        TextButton(onClick = onOpenNotificationsDialog) {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("السجل الكامل", maxLines = 1, softWrap = false)
                        }
                    }

                    scopedNotifications.take(3).forEach { notif ->
                        val cleanNotifTitle = com.example.util.InputSanitizer.stripEmojis(notif.title)
                        val cleanNotifBody = com.example.util.InputSanitizer.stripEmojis(notif.body)
                        val isSecretSuggestion = cleanNotifTitle.contains("صندوق المقترحات") || cleanNotifTitle.contains("سرية")
                        Surface(
                            color = if (!notif.isRead) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .clickable { viewModel.openNotificationDeepLink(notif) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSecretSuggestion) {
                                        Icons.Filled.Lock
                                    } else {
                                        when (notif.type) {
                                            NotificationType.ATTENDANCE -> Icons.Filled.EventBusy
                                            NotificationType.HOMEWORK -> Icons.Filled.MenuBook
                                            NotificationType.GRADES -> Icons.Filled.Grade
                                            NotificationType.TUITION -> Icons.Filled.Payments
                                            NotificationType.REPORT -> Icons.Filled.Campaign
                                            NotificationType.GENERAL -> Icons.Filled.Notifications
                                        }
                                    },
                                    contentDescription = null,
                                    tint = DeepEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cleanNotifTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = notif.createdAt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = cleanNotifBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteNotification(notif.id) },
                                    modifier = Modifier
                                        .size(26.dp)
                                        .testTag("delete_dash_notif_${notif.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "حذف الإشعار",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

}
                "whats_new_banner" -> item(key = "hb_wn") { com.example.ui.components.HomeWhatsNewShowcaseSection() }
            }
        }
    }
    }
        if (isAdmin) {
            AdminHomeCustomizeFab(
                onClick = { showHomeLayoutManager = true },
                modifier = Modifier
                    .align(androidx.compose.ui.AbsoluteAlignment.BottomLeft)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 78.dp)
            )
        }
    }

    if (showHomeLayoutManager && isAdmin) {
        SchoolHomeLayoutManagerDialog(schoolConfig.schoolId, schoolConfig.schoolName, homeLayoutConfig, { showHomeLayoutManager = false }) { homeLayoutConfig = it }
    }

    if (showCanteenPosDialog) {
        val activeSchoolStudents = remember(students, schoolConfig.schoolId) {
            students.filter { it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId }
        }
        SmartCanteenPosAndWalletDialog(
            students = activeSchoolStudents,
            todayIso = todayIso,
            onTopUpWallet = { stuId, amountIqd, note, onComplete ->
                viewModel.topUpStudentWallet(stuId, amountIqd, note, onComplete)
            },
            onProcessPurchase = { stuId, amountIqd, itemSummary, onComplete ->
                viewModel.processCanteenPurchase(stuId, amountIqd, itemSummary) { ok, msg, _ ->
                    onComplete(ok, msg)
                }
            },
            onFindStudentByQr = { rawQr ->
                viewModel.findStudentByWalletOrQrCode(rawQr)
            },
            isCanteenWalletEnabled = schoolConfig.isCanteenWalletEnabled && featureSettings.canteenWalletEnabled,
            isAdminRole = isAdmin,
            onToggleSchoolCanteenWallet = { enabled ->
                viewModel.toggleSchoolCanteenWalletEnabled(enabled)
            },
            onToggleStudentWalletSuspended = { stuId, suspended ->
                viewModel.toggleStudentWalletSuspended(stuId, suspended)
            },
            toastAlert = toastAlert,
            onDismiss = { showCanteenPosDialog = false }
        )
    }

    walletPassStudent?.let { stu ->
        val stuBadges = viewModel.getStudentAutoBadges(stu.id)
        val stuTodayLabel = viewModel.getStudentStatusForDate(stu, todayIso).arabicLabel
        DigitalStudentIdDialog(
            student = stu,
            schoolConfig = schoolConfig,
            badges = stuBadges,
            todayAttendanceLabel = stuTodayLabel,
            todayIso = todayIso,
            initialWalletMode = true,
            toastAlert = toastAlert,
            onSavePng = {
                val res = DocumentAndIdExporter.saveStudentIdCardAsHighResPng(
                    context = context,
                    student = stu,
                    schoolConfig = schoolConfig,
                    badges = stuBadges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert(
                        "تم حفظ الهوية المدرسية بدقة عالية (PNG) في المعرض",
                        isSuccess = true
                    )
                } else {
                    viewModel.showToastAlert("تعذر حفظ الصورة: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onExportPdf = {
                val res = DocumentAndIdExporter.exportStudentIdCardPdf(
                    context = context,
                    student = stu,
                    schoolConfig = schoolConfig,
                    badges = stuBadges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert(
                        "تم تصدير الهوية المدرسية بصيغة PDF بنجاح",
                        isSuccess = true
                    )
                } else {
                    viewModel.showToastAlert("تعذر تصدير PDF: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onDismiss = { walletPassStudent = null }
        )
    }

    if (isAdmin && showPresenceDetailsSheet) {
        com.example.ui.components.RealTimePresenceBottomSheet(
            summary = platformPresenceSummary,
            onRefreshNow = { viewModel.refreshActivePresenceNow(isManual = true) },
            onDismiss = { showPresenceDetailsSheet = false }
        )
    }
}

@Composable
private fun SmartStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isBlueTheme = title.contains("الحضور") || accentColor == InfoBlue
    WaveStatCard3D(
        title = title,
        value = value,
        subtitle = subtitle,
        icon = icon,
        accentColor = accentColor,
        isBlueTheme = isBlueTheme,
        onClick = onClick,
        modifier = modifier
    )
}

/**
 * Section 2: Daily Attendance Screen (سجل الحضور والغياب اليومي)
 * - Strictly isolates Parent/Student so they see ONLY their own student's attendance & total absence days.
 * - Filters Teacher to ONLY their assigned classes & sections.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyAttendanceScreen(
    viewModel: SchoolViewModel
) {
    val context = LocalContext.current
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val leaveRequests by viewModel.leaveRequests.collectAsState()
    val selectedParentChildId by viewModel.selectedParentChildId.collectAsState()
    val dailyBehaviors by viewModel.dailyBehaviors.collectAsState()
    val dismissalCalls by viewModel.dismissalCalls.collectAsState()
    val lostAndFoundItems by viewModel.lostAndFoundItems.collectAsState()
    val featureSettings by viewModel.featureSettings.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()

    val isParentOrStudent = currentUser?.role == UserRole.PARENT || currentUser?.role == UserRole.STUDENT
    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isTeacher = currentUser?.role == UserRole.TEACHER
    val canEdit = currentUser?.role == UserRole.ADMIN || currentUser?.role == UserRole.TEACHER

    val allowedClasses = remember(schoolConfig, currentUser, students, selectedParentChildId) {
        viewModel.getAllowedClassesForUser(currentUser)
    }
    val vmSelectedClass by viewModel.selectedAttendanceClass.collectAsState()
    val selectedClass = if (vmSelectedClass.isNotBlank() && vmSelectedClass in allowedClasses) {
        vmSelectedClass
    } else {
        allowedClasses.firstOrNull() ?: "الأول المتوسط"
    }

    val allowedSections = remember(schoolConfig, currentUser, students, selectedClass, selectedParentChildId) {
        viewModel.getAllowedSectionsForClass(selectedClass, currentUser)
    }
    val vmSelectedSection by viewModel.selectedAttendanceSection.collectAsState()
    val selectedSection = if (vmSelectedSection.isNotBlank() && vmSelectedSection in allowedSections) {
        vmSelectedSection
    } else {
        allowedSections.firstOrNull() ?: "أ"
    }

    LaunchedEffect(allowedClasses, vmSelectedClass) {
        if ((vmSelectedClass.isBlank() || vmSelectedClass !in allowedClasses) && allowedClasses.isNotEmpty()) {
            viewModel.setSelectedAttendanceClass(allowedClasses.first())
        }
    }
    LaunchedEffect(allowedSections, vmSelectedSection) {
        if ((vmSelectedSection.isBlank() || vmSelectedSection !in allowedSections) && allowedSections.isNotEmpty()) {
            viewModel.setSelectedAttendanceSection(allowedSections.first())
        }
    }

    val selectedDate by viewModel.selectedAttendanceDate.collectAsState()
    val selectedDateHolidayLabel = remember(holidaysConfig, selectedDate) {
        viewModel.getHolidayLabelForDate(selectedDate)
    }
    val attendanceScope = rememberCoroutineScope()
    val attendanceSchoolCode = remember(schoolConfig.schoolId) {
        schoolConfig.schoolId.ifBlank { "default_school" }
    }
    val unifiedShiftSchedule by StaffAttendanceCloudStore.shiftScheduleState.collectAsState()
    LaunchedEffect(attendanceSchoolCode) {
        StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, attendanceSchoolCode)
        while (true) {
            delay(20_000L)
            StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, attendanceSchoolCode)
        }
    }
    val effectiveSelectedDateHolidayLabel = remember(selectedDateHolidayLabel, unifiedShiftSchedule, selectedDate) {
        when {
            selectedDateHolidayLabel != null -> selectedDateHolidayLabel
            unifiedShiftSchedule.isConfigured && StaffAttendanceDateUtils.isWeekend(selectedDate, unifiedShiftSchedule.weekendDays) ->
                "عطلة أسبوعية معتمدة في جدول الدوام"
            else -> null
        }
    }
    val unifiedAutoAbsenceDelayMins = remember(unifiedShiftSchedule, featureSettings.autoAbsenceDelayMinutes) {
        if (unifiedShiftSchedule.isConfigured) {
            (unifiedShiftSchedule.absenceAfterHours.coerceIn(1, 8) * 60)
        } else {
            featureSettings.autoAbsenceDelayMinutes.coerceIn(15, 720)
        }
    }
    var searchName by remember { mutableStateOf("") }
    var showQrScannerDialog by remember { mutableStateOf(false) }
    var gateScannerInitialMode by remember { mutableStateOf(GateScanMode.CHECK_IN) }
    var showLeaveRequestDialog by remember { mutableStateOf(false) }
    var showLostAndFoundDialog by remember { mutableStateOf(false) }
    var selectedStudentForIdCard by remember { mutableStateOf<StudentRecord?>(null) }
    var attendanceBehaviorVisibleCount by remember(selectedParentChildId) { mutableStateOf(3) }
    var studentLeaveRequestsVisibleCount by remember(selectedParentChildId) { mutableStateOf(3) }
    var adminLeaveRequestsVisibleCount by remember { mutableStateOf(3) }
    var studentAttendanceRecordsVisibleCount by remember(selectedParentChildId) { mutableStateOf(6) }
    var teacherStudentsVisibleCount by remember(selectedClass, selectedSection, searchName) { mutableStateOf(6) }
    var selectedParentAttendanceSubTab by remember(selectedParentChildId) { mutableIntStateOf(0) }
    var selectedAttendanceSubTab by remember { mutableIntStateOf(0) }

    // Smart Auto-Absence Countdown Ticker & Automatic Trigger bound to Unified School Shift Schedule
    val firstAttendanceTs = remember(attendance, students, selectedDate, holidaysConfig) {
        viewModel.getFirstAttendanceTimestamp(selectedDate)
    }
    var autoAbsenceNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(
        firstAttendanceTs,
        featureSettings.autoAbsenceEnabled,
        unifiedAutoAbsenceDelayMins,
        selectedDate,
        effectiveSelectedDateHolidayLabel
    ) {
        if (featureSettings.autoAbsenceEnabled && effectiveSelectedDateHolidayLabel == null && firstAttendanceTs > 0L) {
            while (true) {
                val nowMs = System.currentTimeMillis()
                autoAbsenceNowMs = nowMs
                val unifiedDelayMs = unifiedAutoAbsenceDelayMins.coerceIn(15, 720) * 60_000L
                if ((nowMs - firstAttendanceTs) >= unifiedDelayMs) {
                    viewModel.checkAndRunAutoAbsenceForDate(selectedDate, forceNow = true)
                }
                kotlinx.coroutines.delay(15_000L)
            }
        }
    }

    LaunchedEffect(featureSettings) {
        if (!featureSettings.qrAttendanceEnabled) {
            showQrScannerDialog = false
            selectedStudentForIdCard = null
        }
        if (!featureSettings.leaveRequestsEnabled) {
            showLeaveRequestDialog = false
        }
        if (!featureSettings.lostAndFoundEnabled) {
            showLostAndFoundDialog = false
        }
    }

    val allTeacherAssignedStudents = remember(students, currentUser, selectedParentChildId) {
        viewModel.getScopedStudentsForUser(currentUser)
    }

    val scopedStudents = remember(allTeacherAssignedStudents, isParentOrStudent, selectedClass, selectedSection, searchName) {
        if (isParentOrStudent) {
            allTeacherAssignedStudents
        } else {
            allTeacherAssignedStudents.filter { stu ->
                ArabicTextNormalizer.matchesClass(stu.gradeClass, selectedClass) &&
                    ArabicTextNormalizer.matchesSection(stu.sectionName, selectedSection) &&
                    (searchName.isBlank() ||
                        stu.studentName.contains(searchName, ignoreCase = true) ||
                        stu.fullNameWithFather.contains(searchName, ignoreCase = true))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // 3D Seamless Wave Hero Header for Daily Attendance Section with Live Attendance Ring
        item {
            val attendanceHeroShiftPill = when {
                effectiveSelectedDateHolidayLabel != null -> "عطلة رسمية"
                unifiedShiftSchedule.isConfigured -> {
                    val range12h = StaffAttendanceDateUtils.formatShiftRangeArabic12h(
                        unifiedShiftSchedule.shiftStart,
                        unifiedShiftSchedule.shiftEnd
                    )
                    "دوام ${unifiedShiftSchedule.resolvedShiftType.arabicLabel} • $range12h"
                }
                else -> "دوام رسمي"
            }
            ThreeDHeroHeaderCard(
                title = "الحضور والغياب والعطل الرسمية",
                subtitle = "رصد المواظبة اليومية، حركة البوابة الذكية، وطلبات الإجازات الإلكترونية",
                rightPillText = formatCleanDate(selectedDate),
                rightPillIcon = Icons.Filled.Today,
                leftPillText = attendanceHeroShiftPill,
                leftPillIcon = if (effectiveSelectedDateHolidayLabel != null) Icons.Filled.EventAvailable else Icons.Filled.Schedule,
                illustrationType = ThreeDIllustrationType.CALENDAR_HOLIDAYS,
                customTrailingContent = {
                    LiveAttendanceRingHeaderWidget()
                }
            )
        }

        // بطاقة الدوام المدرسي الموحّد المتزامنة لحظياً مع Firebase لقسم الحضور والغياب للطلبة
        item {
            UnifiedWeeklyShiftGlassBanner(
                shiftSchedule = unifiedShiftSchedule,
                isHolidayToday = effectiveSelectedDateHolidayLabel != null,
                holidayLabel = effectiveSelectedDateHolidayLabel,
                showAbsenceGraceSummary = !isParentOrStudent,
                onAdminEditShiftClick = if (isAdmin) {
                    { viewModel.navigateToSection(AppSection.STAFF_ATTENDANCE_ADMIN) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                testTag = "attendance_unified_shift_banner"
            )
        }

        if (isParentOrStudent) {
            // Strict Privacy View for Parent & Student: ONLY their own student's attendance & leave requests!
            val myStu = scopedStudents.firstOrNull()
            if (myStu != null) {
                val myTotalAbsences = viewModel.getTotalAbsenceDays(myStu.id)
                val baseList = attendance.filter { it.studentId == myStu.id }
                val existingDates = baseList.map {
                    ArabicTextNormalizer.normalizeDigitsToAscii(it.date.trim())
                }.toSet()
                val extraFromDailyMap = myStu.dailyAttendance.entries.mapNotNull { (rawDate, rawSt) ->
                    val cleanDate = ArabicTextNormalizer.normalizeDigitsToAscii(rawDate.trim())
                    if (cleanDate.isBlank() || cleanDate in existingDates) {
                        null
                    } else {
                        val parsedSt = runCatching { AttendanceStatus.valueOf(rawSt.trim()) }.getOrNull()
                            ?: return@mapNotNull null
                        AttendanceEntry(
                            id = "ATT_DAILY_${myStu.id}_$cleanDate",
                            studentId = myStu.id,
                            studentName = myStu.fullNameWithFather,
                            gradeClass = myStu.gradeClass,
                            sectionName = myStu.sectionName,
                            date = cleanDate,
                            status = parsedSt,
                            schoolId = myStu.schoolId
                        )
                    }
                }
                val rawMyRecords = (baseList + extraFromDailyMap).sortedByDescending { it.date }
                val cleanSel = ArabicTextNormalizer.normalizeDigitsToAscii(selectedDate.trim())
                val myRecords = if (selectedDateHolidayLabel != null && rawMyRecords.none {
                        ArabicTextNormalizer.normalizeDigitsToAscii(it.date.trim()) == cleanSel
                    }
                ) {
                    listOf(
                        AttendanceEntry(
                            id = "ATT_HOLIDAY_${myStu.id}_$cleanSel",
                            studentId = myStu.id,
                            studentName = myStu.fullNameWithFather,
                            gradeClass = myStu.gradeClass,
                            sectionName = myStu.sectionName,
                            date = cleanSel,
                            status = AttendanceStatus.HOLIDAY,
                            note = "يوم عطلة رسمية ($selectedDateHolidayLabel) — موثق في السجل"
                        )
                    ) + rawMyRecords
                } else {
                    rawMyRecords
                }
                val todayStatus = viewModel.getStudentAttendanceStatusForDate(myStu.id, selectedDate)
                val myLeaveRequests = leaveRequests.filter { it.studentId == myStu.id }
                val myBadges = viewModel.getStudentAutoBadges(myStu.id)
                val myBehaviors = dailyBehaviors.filter { it.studentId == myStu.id }

                item {
                    val attStudentPersona = remember(myStu.gender, myStu.studentName, schoolConfig.schoolGenderType) {
                        resolveSmartAvatarPersona(
                            role = UserRole.STUDENT,
                            gender = myStu.gender,
                            schoolGenderType = schoolConfig.schoolGenderType,
                            fullName = myStu.studentName
                        )
                    }
                    val attDailyBadgeSpec = remember(todayStatus, selectedDateHolidayLabel) {
                        resolveDailyStatusBadgeSpec(
                            isParentOrStudent = true,
                            attendanceStatus = todayStatus,
                            isHolidayToday = selectedDateHolidayLabel != null
                        )
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),
                        border = BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.24f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SmartWelcomeProfileAvatar(
                                    photoSource = myStu.photoBase64,
                                    contentDescription = myStu.fullNameWithFather,
                                    persona = attStudentPersona,
                                    statusBadge = attDailyBadgeSpec,
                                    onClick = { viewModel.navigateToSection(AppSection.STUDENT_PERSONAL_PROFILE) },
                                    avatarSize = 72.dp,
                                    modifier = Modifier.testTag("attendance_student_smart_avatar")
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = myStu.fullNameWithFather,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "الصف: ${myStu.gradeClass} (شعبة ${myStu.sectionName}) • ${formatCleanDate(selectedDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextMutedGreen
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        NoWrapBadge(
                                            text = "اليوم: ${todayStatus.arabicLabel}",
                                            icon = Icons.Filled.FactCheck,
                                            containerColor = attDailyBadgeSpec.pillBackground,
                                            contentColor = attDailyBadgeSpec.pillTextColor
                                        )
                                        NoWrapBadge(
                                            text = "الغياب: $myTotalAbsences يوم",
                                            icon = Icons.Filled.EventBusy,
                                            containerColor = if (myTotalAbsences > 0) Color(0xFFFEF2F2) else Color(0xFFECFDF5),
                                            contentColor = if (myTotalAbsences > 0) Color(0xFFDC2626) else DeepEmerald
                                        )
                                        if (myStu.enrollmentStatusEnum != StudentEnrollmentStatus.ACTIVE) {
                                            NoWrapBadge(
                                                text = "القيد: ${myStu.enrollmentStatusEnum.arabicLabel}",
                                                icon = Icons.Filled.Gavel,
                                                containerColor = DangerRed.copy(alpha = 0.14f),
                                                contentColor = DangerRed
                                            )
                                        }
                                    }
                                }
                            }

                            val mySelectedDateGateLog = myStu.getGateLogForDate(selectedDate)
                            if (mySelectedDateGateLog != null && (mySelectedDateGateLog.checkInTime.isNotBlank() || mySelectedDateGateLog.checkOutTime.isNotBlank())) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("attendance_student_gate_status_badge"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFECFDF5),
                                    border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (mySelectedDateGateLog.isDeparted) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null,
                                            tint = DeepEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (mySelectedDateGateLog.isDeparted) {
                                                "غادر المدرسة الساعة ${mySelectedDateGateLog.checkOutTime} (وقت الدخول: ${mySelectedDateGateLog.checkInTime.ifBlank { "—" }})"
                                            } else {
                                                "متواجد داخل المدرسة منذ الساعة ${mySelectedDateGateLog.checkInTime}"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DeepForestGreen,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (featureSettings.leaveRequestsEnabled) {
                                    val todayLeaveReq = remember(leaveRequests, myStu.id, selectedDate) {
                                        viewModel.getStudentLeaveRequestForDate(myStu.id, selectedDate)
                                    }
                                    val isExcusedToday = todayStatus == AttendanceStatus.EXCUSED ||
                                        todayLeaveReq?.status == LeaveRequestStatus.APPROVED
                                    val isPendingToday = todayLeaveReq?.status == LeaveRequestStatus.PENDING
                                    val isRejectedToday = todayLeaveReq?.status == LeaveRequestStatus.REJECTED

                                    when {
                                        isExcusedToday -> {
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("student_excused_today_badge"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color(0xFF065F46),
                                                border = androidx.compose.foundation.BorderStroke(1.2.dp, GoldFoil)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color(0xFFA7F3D0),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "الطالب مجاز اليوم رسمياً",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        isPendingToday -> {
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("leave_pending_today_badge"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = WarningAmber.copy(alpha = 0.16f),
                                                border = androidx.compose.foundation.BorderStroke(1.2.dp, WarningAmber)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PendingActions,
                                                        contentDescription = null,
                                                        tint = Color(0xFFB45309),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "الطلب بانتظار الموافقة",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color(0xFF92400E),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        isRejectedToday -> {
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("leave_rejected_today_badge"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = DangerRed.copy(alpha = 0.14f),
                                                border = androidx.compose.foundation.BorderStroke(1.2.dp, DangerRed)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Cancel,
                                                        contentDescription = null,
                                                        tint = DangerRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "تم رفض طلب إجازة اليوم",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = DangerRed,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            Button(
                                                onClick = { showLeaveRequestDialog = true },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("open_leave_request_dialog_btn"),
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = DeepEmerald,
                                                    contentColor = Color.White
                                                )
                                            ) {
                                                Icon(Icons.Filled.EventNote, contentDescription = null, tint = GoldFoil, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "طلب إجازة للطالب",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                if (featureSettings.lostAndFoundEnabled) {
                                    OutlinedButton(
                                        onClick = { showLostAndFoundDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_lost_and_found_btn_student"),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        border = BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.55f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0xFFF0FDF4),
                                            contentColor = DeepForestGreen
                                        )
                                    ) {
                                        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "سجل المفقودات (${lostAndFoundItems.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (currentUser?.role == UserRole.PARENT && featureSettings.dismissalCallEnabled) {
                                val activeDismissalCall = dismissalCalls.firstOrNull { it.studentId == myStu.id && !it.isAcknowledged }
                                val isHolidayOnSelectedDate = selectedDateHolidayLabel != null || todayStatus == AttendanceStatus.HOLIDAY
                                InteractiveParentDismissalPickupCard(
                                    student = myStu,
                                    activeCall = activeDismissalCall,
                                    isHoliday = isHolidayOnSelectedDate,
                                    holidayLabel = selectedDateHolidayLabel ?: "عطلة رسمية",
                                    onTriggerCall = { viewModel.triggerParentDismissalCall(myStu) },
                                    onHolidayLockedClick = {
                                        viewModel.showToastAlert(
                                            "الاستدعاء السريع يعمل فقط خلال أيام وأوقات الدوام الرسمي — اليوم عطلة رسمية",
                                            isSuccess = false
                                        )
                                    },
                                    buttonTestTag = "attendance_parent_dismissal_call_btn",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // 3-Tab Organized Sub-Navigation for Parent & Student:
                // 0: سجل الدوام اليومي | 1: دفتر المتابعة والسلوك | 2: طلبات الإجازة
                item {
                    val parentSubTabs = listOf(
                        Triple(0, "سجل الدوام اليومي (${myRecords.size})", Icons.Filled.FactCheck),
                        Triple(1, "دفتر المتابعة والسلوك (${myBehaviors.size})", Icons.Filled.AssignmentTurnedIn),
                        Triple(2, "طلبات الإجازة (${myLeaveRequests.size})", Icons.Filled.EventNote)
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(parentSubTabs, key = { it.first }) { (tabIdx, tabLabel, tabIcon) ->
                            val isSelected = selectedParentAttendanceSubTab == tabIdx
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) Color(0xFF059669) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.2.dp,
                                    if (isSelected) Color(0xFFA7F3D0) else Color(0xFFE2E8F0)
                                ),
                                shadowElevation = if (isSelected) 6.dp else 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedParentAttendanceSubTab = tabIdx }
                                    .testTag("parent_attendance_subtab_$tabIdx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else Color(0xFF047857),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tabLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected) Color.White else Color(0xFF0F172A),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // Tab 1: Daily Behavior & Classroom Follow-Up Log for Student/Parent
                if (selectedParentAttendanceSubTab == 1 && featureSettings.dailyBehaviorEnabled) {
                    item {
                        if (myBehaviors.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "لا توجد ملاحظات سلوكية أو تقييمات متابعة يومية مسجلة حالياً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            CompactDailyBehaviorCard(
                                title = "دفتر المتابعة اليومي والسلوك الصفي (${myBehaviors.size}):",
                                studentName = myStu.fullNameWithFather,
                                behaviors = myBehaviors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Tab 2: Leave Requests for Student/Parent
                if (selectedParentAttendanceSubTab == 2 && featureSettings.leaveRequestsEnabled) {
                    item {
                        Text(
                            text = "سجل طلبات الإجازة الإلكترونية (${myLeaveRequests.size}):",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (myLeaveRequests.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "لا توجد طلبات إجازة مرسلة بعد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        val visibleMyLeaves = myLeaveRequests.take(studentLeaveRequestsVisibleCount)
                        items(visibleMyLeaves, key = { it.id }) { req ->
                            LeaveRequestCardItem(
                                req = req,
                                isAdmin = false,
                                onApprove = {},
                                onReject = {}
                            )
                        }
                        if (myLeaveRequests.size > 3) {
                            item(key = "student_leaves_load_more") {
                                ProgressiveInfiniteScrollFooter(
                                    visibleCount = visibleMyLeaves.size,
                                    totalCount = myLeaveRequests.size,
                                    step = 3,
                                    itemLabel = "طلب إجازة",
                                    onLoadMore = {
                                        studentLeaveRequestsVisibleCount = (studentLeaveRequestsVisibleCount + 3).coerceAtMost(myLeaveRequests.size)
                                    }
                                )
                            }
                        }
                    }
                }

                // Tab 0: Daily Attendance Log (Cleaned of duplicate holiday text)
                if (selectedParentAttendanceSubTab == 0) {
                    val visibleMyRecords = myRecords.take(studentAttendanceRecordsVisibleCount)
                    items(visibleMyRecords, key = { it.id }) { rec ->
                        val recordHolidayLabel = viewModel.getHolidayLabelForDate(rec.date)
                        val effectiveStatus = if (recordHolidayLabel != null) AttendanceStatus.HOLIDAY else rec.status
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("التاريخ: ${formatCleanDate(rec.date)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                    val cleanSubNote = when {
                                        effectiveStatus == AttendanceStatus.HOLIDAY ->
                                            recordHolidayLabel ?: "عطلة رسمية معتمدة في التقويم"
                                        rec.note.isNotBlank() && rec.note != effectiveStatus.arabicLabel ->
                                            rec.note
                                        else -> ""
                                    }
                                    if (cleanSubNote.isNotBlank()) {
                                        Text(
                                            text = cleanSubNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                NoWrapBadge(
                                    text = if (effectiveStatus == AttendanceStatus.HOLIDAY) {
                                        "يوم عطلة رسمية"
                                    } else {
                                        effectiveStatus.arabicLabel
                                    },
                                    icon = if (effectiveStatus == AttendanceStatus.HOLIDAY) Icons.Filled.EventAvailable else Icons.Filled.FactCheck,
                                    containerColor = when (effectiveStatus) {
                                        AttendanceStatus.HOLIDAY -> GoldFoil.copy(alpha = 0.18f)
                                        AttendanceStatus.ABSENT -> DangerRed.copy(alpha = 0.15f)
                                        AttendanceStatus.EXCUSED -> InfoBlue.copy(alpha = 0.15f)
                                        AttendanceStatus.ESCAPED -> Color(0xFF991B1B).copy(alpha = 0.16f)
                                        else -> SuccessGreen.copy(alpha = 0.15f)
                                    },
                                    contentColor = when (effectiveStatus) {
                                        AttendanceStatus.HOLIDAY -> DeepForestGreen
                                        AttendanceStatus.ABSENT -> DangerRed
                                        AttendanceStatus.EXCUSED -> InfoBlue
                                        AttendanceStatus.ESCAPED -> Color(0xFF991B1B)
                                        else -> SuccessGreen
                                    }
                                )
                            }
                        }
                    }
                    if (visibleMyRecords.size < myRecords.size) {
                        item {
                            ProgressiveInfiniteScrollFooter(
                                visibleCount = visibleMyRecords.size,
                                totalCount = myRecords.size,
                                step = 6,
                                itemLabel = "سجل حضور",
                                onLoadMore = {
                                    studentAttendanceRecordsVisibleCount = (studentAttendanceRecordsVisibleCount + 6).coerceAtMost(myRecords.size)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // 4-Tab 3D Sub-Navigation Bar for Admin & Teacher inside DailyAttendanceScreen
            val scopedLeaveRequestsForManager = if (isAdmin) {
                leaveRequests
            } else {
                val allowedIds = scopedStudents.map { it.id.trim() }.toSet()
                leaveRequests.filter { it.studentId.trim() in allowedIds }
            }
            val pendingLeavesCount = scopedLeaveRequestsForManager.count { it.status == LeaveRequestStatus.PENDING }
            val activeDismissalCalls = dismissalCalls.filter { !it.isAcknowledged }

            item {
                val subTabs = listOf(
                    Triple(0, "رصد الدوام والسلوك", Icons.Filled.HowToReg),
                    Triple(1, "البوابة الذكية (الباركود)", Icons.Filled.QrCodeScanner),
                    Triple(2, if (pendingLeavesCount > 0) "طلبات الإجازات الواردة ($pendingLeavesCount)" else "طلبات الإجازات الواردة", Icons.Filled.EventNote),
                    Triple(3, "إدارة العطل الرسمية", Icons.Filled.EventAvailable)
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Scrollable 3D Glassmorphic Sub-Tab Switcher
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(subTabs, key = { it.first }) { (tabIdx, tabLabel, tabIcon) ->
                            val isSelected = selectedAttendanceSubTab == tabIdx
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) Color(0xFF059669) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.2.dp,
                                    if (isSelected) Color(0xFFA7F3D0) else Color(0xFFE2E8F0)
                                ),
                                shadowElevation = if (isSelected) 6.dp else 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedAttendanceSubTab = tabIdx }
                                    .testTag("attendance_subtab_$tabIdx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else Color(0xFF047857),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tabLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected) Color.White else Color(0xFF0F172A),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Sub-Tab 1: Smart Barcode Gate & Dismissal Calls & Bus Alerts
                    if (selectedAttendanceSubTab == 1) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(8.dp, RoundedCornerShape(22.dp)),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "البوابة الذكية وحركة الدخول والمغادرة بالباركود",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "امسح باركود هوية الطالب لتسجيل وقت الدخول صباحاً أو وقت المغادرة مع إرسال إشعار فوري لولي الأمر.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            gateScannerInitialMode = GateScanMode.CHECK_IN
                                            showQrScannerDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF059669),
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("مسح باركود الدخول", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            gateScannerInitialMode = GateScanMode.CHECK_OUT
                                            showQrScannerDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF059669))
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color(0xFF047857), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("مسح باركود المغادرة", fontSize = 12.sp, color = Color(0xFF047857), fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    // Sub-Tab 2: Electronic Leave Requests
                    if (selectedAttendanceSubTab == 2) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(8.dp, RoundedCornerShape(22.dp)),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFFE2E8F0))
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
                                    Text(
                                        text = "طلبات الإجازة الإلكترونية الواردة (${scopedLeaveRequestsForManager.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A)
                                    )
                                    if (pendingLeavesCount > 0) {
                                        NoWrapBadge(
                                            text = "$pendingLeavesCount قيد المراجعة",
                                            icon = Icons.Filled.PendingActions,
                                            containerColor = WarningAmber,
                                            contentColor = Color.White
                                        )
                                    }
                                }
                                if (scopedLeaveRequestsForManager.isEmpty()) {
                                    Text(
                                        text = "لا توجد طلبات إجازة واردة حالياً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF64748B)
                                    )
                                } else {
                                    val visibleAdminLeaves = scopedLeaveRequestsForManager.take(adminLeaveRequestsVisibleCount)
                                    visibleAdminLeaves.forEach { req ->
                                        LeaveRequestCardItem(
                                            req = req,
                                            isAdmin = canEdit,
                                            onApprove = {
                                                viewModel.requireOnlineAndExecute {
                                                    viewModel.respondToLeaveRequest(req.id, approve = true)
                                                }
                                            },
                                            onReject = {
                                                viewModel.requireOnlineAndExecute {
                                                    viewModel.respondToLeaveRequest(req.id, approve = false)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sub-Tab 3: Official Holidays & Lost and Found Registry
                    if (selectedAttendanceSubTab == 3) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(8.dp, RoundedCornerShape(22.dp)),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "إدارة العطل الرسمية وسجل المفقودات المدرسية",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A)
                                )
                                if (isAdmin) {
                                    Button(
                                        onClick = { viewModel.openHolidaysManagementModal() },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F3D5E), contentColor = Color.White)
                                    ) {
                                        Icon(Icons.Filled.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("فتح نافذة إدارة العطل الرسمية والأسبوعية", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                if (featureSettings.lostAndFoundEnabled) {
                                    OutlinedButton(
                                        onClick = { showLostAndFoundDialog = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF059669))
                                    ) {
                                        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("سجل المفقودات المدرسية المصور (${lostAndFoundItems.size})", fontWeight = FontWeight.ExtraBold, color = Color(0xFF047857))
                                    }
                                }
                            }
                        }
                    }

                    // Main Attendance Filter & Action Card (Always accessible in Tab 0 & keeps all testTags active)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = Color(0xFF059669).copy(alpha = 0.18f),
                                spotColor = Color(0xFF0F3D5E).copy(alpha = 0.18f)
                            ),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Header Row with Full Unclipped Date Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFD1FAE5),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = Icons.Filled.HowToReg,
                                                contentDescription = null,
                                                tint = Color(0xFF059669),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "سجل الحضور والغياب",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFECFDF5),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Today,
                                            contentDescription = null,
                                            tint = Color(0xFF047857),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = selectedDate,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF047857),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Prominent 3D Official Holiday Lock Banner when selectedDate is a holiday
                            if (effectiveSelectedDateHolidayLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF059669),
                                    border = androidx.compose.foundation.BorderStroke(1.2.dp, Color.White.copy(alpha = 0.5f)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EventAvailable,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "يوم عطلة رسمية معتمدة — جميع إجراءات الرصد والسلوك مقفلة في هذا التاريخ",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "المناسبة: $effectiveSelectedDateHolidayLabel • لا يُحتسب غياب على الطلبة",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.92f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Smart Auto-Absence Countdown Banner & Principal Controls bound to Unified School Shift Schedule
                                val delayMins = unifiedAutoAbsenceDelayMins.coerceIn(15, 720)
                                val delayHoursArabic = StaffAttendanceDateUtils.formatArabicAbsenceHours((delayMins / 60).coerceIn(1, 8))
                                val shiftTypeArabic = if (unifiedShiftSchedule.isConfigured) {
                                    unifiedShiftSchedule.resolvedShiftType.arabicLabel
                                } else {
                                    "صباحي"
                                }
                                val shiftHoursLtr = StaffAttendanceDateUtils.formatShiftRangeArabic12h(
                                    unifiedShiftSchedule.shiftStart,
                                    unifiedShiftSchedule.shiftEnd
                                )
                                val unrecordedInSchoolCount = allTeacherAssignedStudents.count {
                                    viewModel.getStudentStatusForDate(it, selectedDate) == AttendanceStatus.UNRECORDED
                                }
                                val remainingMs = if (firstAttendanceTs > 0L) {
                                    ((firstAttendanceTs + delayMins * 60_000L) - autoAbsenceNowMs).coerceAtLeast(0L)
                                } else -1L
                                val remHours = if (remainingMs > 0L) remainingMs / 3_600_000L else 0L
                                val remMins = if (remainingMs > 0L) (remainingMs % 3_600_000L) / 60_000L else 0L

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA7F3D0)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_auto_absence_control_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Timer,
                                                    contentDescription = null,
                                                    tint = Color(0xFF059669),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (unifiedShiftSchedule.isConfigured) {
                                                            "الاحتساب التلقائي للغياب • دوام $shiftTypeArabic ($shiftHoursLtr)"
                                                        } else {
                                                            "الاحتساب التلقائي للغياب بعد بدء الرصد"
                                                        },
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF064E3B)
                                                    )
                                                    val timerSubtitle = when {
                                                        !featureSettings.autoAbsenceEnabled ->
                                                            "الاحتساب التلقائي متوقف حالياً بأمر المدير"
                                                        firstAttendanceTs <= 0L ->
                                                            "مهلة الغياب الموحّدة ($delayHoursArabic) • يبدأ المؤقت فور تسجيل أول طالب حاضر اليوم"
                                                        remainingMs > 0L && unrecordedInSchoolCount > 0 ->
                                                            "متبقي (${remHours} ساعة و ${remMins} دقيقة) لاحتساب الغياب تلقائياً لـ ($unrecordedInSchoolCount) طالب بانتظار الرصد"
                                                        unrecordedInSchoolCount == 0 ->
                                                            "اكتمل رصد جميع الطلاب لهذا اليوم بالكامل"
                                                        else ->
                                                            "انتهت مهلة الدوام ($shiftTypeArabic) — يتم تثبيت الغياب للطلبة غير المرصودين"
                                                    }
                                                    Text(
                                                        text = timerSubtitle,
                                                        fontSize = 10.8.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF475569)
                                                    )
                                                }
                                            }
                                            if (isAdmin) {
                                                Switch(
                                                    checked = featureSettings.autoAbsenceEnabled,
                                                    onCheckedChange = { viewModel.toggleAutoAbsenceEnabled(it) },
                                                    modifier = Modifier.testTag("auto_absence_toggle_switch")
                                                )
                                            }
                                        }

                                        if (isAdmin && featureSettings.autoAbsenceEnabled) {
                                            val delayOptions = listOf(
                                                60 to "ساعة واحدة",
                                                120 to "ساعتان",
                                                180 to "3 ساعات",
                                                240 to "4 ساعات"
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                delayOptions.forEach { (mins, label) ->
                                                    val isSel = delayMins == mins
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (isSel) Color(0xFF059669) else Color.White,
                                                        border = androidx.compose.foundation.BorderStroke(
                                                            1.dp,
                                                            if (isSel) Color(0xFF059669) else Color(0xFFCBD5E1)
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(50))
                                                            .clickable {
                                                                viewModel.updateAutoAbsenceDelayMinutes(mins)
                                                                val updatedHours = (mins / 60).coerceIn(1, 8)
                                                                attendanceScope.launch {
                                                                    StaffAttendanceCloudStore.saveShiftScheduleConfig(
                                                                        context = context,
                                                                        schoolCode = attendanceSchoolCode,
                                                                        config = unifiedShiftSchedule.copy(
                                                                            isConfigured = true,
                                                                            absenceAfterHours = updatedHours,
                                                                            updatedBy = currentUser?.fullName?.ifBlank { "المدير" } ?: "المدير",
                                                                            updatedAt = System.currentTimeMillis()
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                            .testTag("unified_absence_delay_chip_$mins")
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (isSel) Color.White else Color(0xFF334155),
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "تُزامن هذه المهلة لحظياً مع «إعدادات الدوام المدرسي الموحّد» للطلبة والكوادر معاً.",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = DeepEmerald
                                            )
                                        }
                                    }
                                }
                            }

                            // 3D Barcode Check-In / Check-Out Buttons (Unclipped single-line text)
                            if (featureSettings.qrAttendanceEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            gateScannerInitialMode = GateScanMode.CHECK_IN
                                            showQrScannerDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("open_qr_attendance_scanner_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF059669),
                                            contentColor = Color.White
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "مسح باركود الدخول",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            gateScannerInitialMode = GateScanMode.CHECK_OUT
                                            showQrScannerDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("open_qr_checkout_scanner_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF059669)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0xFFECFDF5),
                                            contentColor = Color(0xFF047857)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = null,
                                            tint = Color(0xFF047857),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "مسح باركود المغادرة",
                                            fontSize = 12.sp,
                                            color = Color(0xFF047857),
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Admin Action Row: Prominent 3D Official Holidays Manager Button + Monthly PDF Report
                            if (isAdmin) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.openHolidaysManagementModal() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("attendance_open_holidays_modal_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0F3D5E),
                                            contentColor = Color.White
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EventAvailable,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "إدارة العطل الرسمية",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val monthPrefix = selectedDate.take(7)
                                            val classStudents = students.filter {
                                                ArabicTextNormalizer.matchesClass(it.gradeClass, selectedClass) &&
                                                    ArabicTextNormalizer.matchesSection(it.sectionName, selectedSection)
                                            }
                                            val res = DocumentAndIdExporter.exportMonthlyAttendanceReportPdf(
                                                context = context,
                                                schoolConfig = schoolConfig,
                                                gradeClass = selectedClass,
                                                sectionName = selectedSection,
                                                monthPrefix = monthPrefix,
                                                students = classStudents,
                                                attendanceList = attendance,
                                                principalName = currentUser?.fullName ?: "المدير"
                                            )
                                            if (res.isSuccess) {
                                                viewModel.showToastAlert(
                                                    "تم تصدير كشف الغياب الشهري بصيغة PDF وفتح نافذة الطباعة بنجاح",
                                                    isSuccess = true
                                                )
                                            } else {
                                                viewModel.showToastAlert(
                                                    "تعذر تصدير كشف الغياب الشهري: ${res.exceptionOrNull()?.message}",
                                                    isSuccess = false
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("export_monthly_attendance_pdf_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF059669)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PictureAsPdf,
                                            contentDescription = null,
                                            tint = Color(0xFF059669),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "كشف الغياب الشهري",
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF047857),
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            if (featureSettings.lostAndFoundEnabled) {
                                OutlinedButton(
                                    onClick = { showLostAndFoundDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_lost_and_found_btn_admin"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Inventory2, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "سجل المفقودات المدرسية المصور (${lostAndFoundItems.size})",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Date Picker Row (Full width comfortable row)
                            ModernCalendarDatePickerField(
                                selectedDateIso = selectedDate,
                                label = "تاريخ رصد الحضور والغياب",
                                onDateSelected = { selectedIso, _ -> viewModel.setSelectedAttendanceDate(selectedIso) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Student Search Field in its own full-width comfortable row so "ابحث باسم الطالب..." never clips
                            OutlinedTextField(
                                value = searchName,
                                onValueChange = { searchName = it },
                                placeholder = {
                                    Text(
                                        text = "ابحث باسم الطالب...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                trailingIcon = if (searchName.isNotBlank()) {
                                    {
                                        IconButton(onClick = { searchName = "" }) {
                                            Icon(Icons.Filled.Close, contentDescription = "مسح البحث", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )

                            Text(
                                text = "اختر الصف الدراسي المسجل:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(allowedClasses) { cls ->
                                    FilterChip(
                                        selected = selectedClass == cls,
                                        onClick = {
                                            viewModel.setSelectedAttendanceClass(cls)
                                            val nextSecs = viewModel.getAllowedSectionsForClass(cls, currentUser)
                                            if (selectedSection !in nextSecs) {
                                                viewModel.setSelectedAttendanceSection(nextSecs.firstOrNull() ?: "أ")
                                            }
                                        },
                                        label = { Text(cls, maxLines = 1, softWrap = false) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (selectedClass == cls) Icons.Filled.Check else Icons.Filled.Class,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("الشعبة المسجلة:", style = MaterialTheme.typography.labelLarge)
                                allowedSections.forEach { sec ->
                                    FilterChip(
                                        selected = selectedSection == sec,
                                        onClick = { viewModel.setSelectedAttendanceSection(sec) },
                                        label = { Text("شعبة $sec", maxLines = 1, softWrap = false) }
                                    )
                                }
                            }

                            // Scoped Student Count Indicator
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DeepEmerald.copy(alpha = 0.08f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isTeacher) {
                                            "طلابك في ($selectedClass - شعبة $selectedSection): ${scopedStudents.size} طالب (إجمالي طلابك المسندين: ${allTeacherAssignedStudents.size})"
                                        } else {
                                            "عدد طلاب ($selectedClass - شعبة $selectedSection): ${scopedStudents.size} طالب"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Parent Dismissal Calls Card ("الاستدعاء السريع عند الانصراف")
            if (featureSettings.dismissalCallEnabled && activeDismissalCalls.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_active_dismissal_calls_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = WarmGoldLight),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldFoil)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = DeepForestGreen)
                                Text(
                                    text = "طلبات استلام الطلاب عند البوابة الآن (${activeDismissalCalls.size}):",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepForestGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            activeDismissalCalls.forEach { call ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "الطالب: ${call.studentName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = DeepForestGreen,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "${call.gradeClass} (${call.sectionName}) • ولي الأمر: ${call.parentName} (${call.requestedAt})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeepEmerald
                                            )
                                        }
                                        Button(
                                            onClick = { viewModel.markDismissalCallHandled(call.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SuccessGreen,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تم التسليم", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // School Bus Executive Telemetry Card in Attendance section (RBAC-enforced)
            val canManageTransportInAttendance = viewModel.canUserManageTransport(currentUser)
            if ((schoolConfig.schoolType == SchoolType.PRIVATE || featureSettings.busTrackingEnabled) && canManageTransportInAttendance) {
                item {
                    val busSubscribersCount = students.count { it.isBusSubscribed && it.isActive }
                    val attTodayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }
                    val attHolidaysConfig by viewModel.holidaysConfig.collectAsState()
                    val attTodayHolidayLabel = remember(attHolidaysConfig, attTodayIso) {
                        viewModel.getHolidayLabelForDate(attTodayIso)
                    }
                    SchoolBusQuickAlertsCard(
                        busSubscribersCount = busSubscribersCount,
                        schoolConfig = schoolConfig,
                        todayHolidayLabel = attTodayHolidayLabel,
                        canControlTrip = canManageTransportInAttendance,
                        onSendBusAlert = { eventType, isHolidayOverride ->
                            viewModel.sendBusTrackingAlert(eventType = eventType, isHolidayOverride = isHolidayOverride)
                        },
                        onEndBusTrip = { viewModel.endBusTrip() },
                        onOpenTransportSection = { viewModel.navigateToSection(AppSection.SCHOOL_TRANSPORT) }
                    )
                }
            }

            // Electronic Leave Requests Section for Admin & Authorized Class Teacher (with Approve / Reject buttons)
            if (canEdit && featureSettings.leaveRequestsEnabled && scopedLeaveRequestsForManager.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EventNote,
                                        contentDescription = null,
                                        tint = DeepEmerald
                                    )
                                    Text(
                                        text = "طلبات الإجازة الواردة",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (pendingLeavesCount > 0) {
                                    NoWrapBadge(
                                        text = "$pendingLeavesCount قيد المراجعة",
                                        icon = Icons.Filled.PendingActions,
                                        containerColor = WarningAmber,
                                        contentColor = Color.White
                                    )
                                }
                            }

                            val visibleAdminLeaves = scopedLeaveRequestsForManager.take(adminLeaveRequestsVisibleCount)
                            visibleAdminLeaves.forEach { req ->
                                LeaveRequestCardItem(
                                    req = req,
                                    isAdmin = canEdit,
                                    onApprove = {
                                        viewModel.requireOnlineAndExecute {
                                            viewModel.respondToLeaveRequest(req.id, approve = true)
                                        }
                                    },
                                    onReject = {
                                        viewModel.requireOnlineAndExecute {
                                            viewModel.respondToLeaveRequest(req.id, approve = false)
                                        }
                                    }
                                )
                            }
                            if (scopedLeaveRequestsForManager.size > 3) {
                                ProgressiveInfiniteScrollFooter(
                                    visibleCount = visibleAdminLeaves.size,
                                    totalCount = scopedLeaveRequestsForManager.size,
                                    step = 3,
                                    itemLabel = "طلب إجازة",
                                    onLoadMore = {
                                        adminLeaveRequestsVisibleCount = (adminLeaveRequestsVisibleCount + 3).coerceAtMost(scopedLeaveRequestsForManager.size)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Student Attendance Cards for the selected Class & Section (6 by 6 progressive loading)
            val visibleScopedStudents = scopedStudents.take(teacherStudentsVisibleCount)
            items(visibleScopedStudents, key = { it.id }) { stu ->
                val cleanSelDate = ArabicTextNormalizer.normalizeDateIso(selectedDate.trim())
                val currentEntry = attendance.firstOrNull {
                    it.studentId.trim() == stu.id.trim() &&
                        ArabicTextNormalizer.normalizeDateIso(it.date.trim()) == cleanSelDate
                }
                val currentStatus = viewModel.getStudentStatusForDate(stu, cleanSelDate)
                val totalAbsences = viewModel.getTotalAbsenceDays(stu.id)
                val stuBadges = remember(attendance, students, stu.id, stu.dailyAttendance, holidaysConfig) {
                    viewModel.getStudentAutoBadges(stu.id)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.20f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. رأس البطاقة: صورة الطالب المدمجة بالوسام (58.dp) + الاسم الثلاثي بعرض كامل + صف أفقي للغيابات وحالة القيد
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudentAvatarWithOverlayBadge(
                                base64Data = stu.photoBase64,
                                contentDescription = stu.fullNameWithFather,
                                badge = stuBadges.firstOrNull(),
                                avatarSize = 52.dp,
                                boxWidth = 58.dp
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stu.fullNameWithFather,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stu.gradeClass} • شعبة (${stu.sectionName})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    NoWrapBadge(
                                        text = "الغياب: $totalAbsences يوم",
                                        icon = Icons.Filled.EventBusy,
                                        containerColor = if (totalAbsences > 0) DangerRed.copy(alpha = 0.14f) else SuccessGreen.copy(alpha = 0.14f),
                                        contentColor = if (totalAbsences > 0) DangerRed else SuccessGreen
                                    )
                                    if (stu.enrollmentStatusEnum != StudentEnrollmentStatus.ACTIVE) {
                                        NoWrapBadge(
                                            text = stu.enrollmentStatusEnum.arabicLabel,
                                            icon = Icons.Filled.Gavel,
                                            containerColor = DangerRed.copy(alpha = 0.14f),
                                            contentColor = DangerRed
                                        )
                                    }
                                }
                            }

                            if (featureSettings.qrAttendanceEnabled) {
                                IconButton(
                                    onClick = { selectedStudentForIdCard = stu },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("att_open_student_id_${stu.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Badge,
                                        contentDescription = "بطاقة الهوية والـ QR",
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // 1.B: شارة حركة البوابة الذكية (وقت الدخول / وقت المغادرة + زر "تسجيل مغادرة" السريع)
                        val stuGateLog = stu.getGateLogForDate(cleanSelDate)
                        val isStudentPresentOrInside = currentStatus == AttendanceStatus.PRESENT ||
                            currentStatus == AttendanceStatus.LATE ||
                            stuGateLog != null
                        if (selectedDateHolidayLabel == null && currentStatus != AttendanceStatus.HOLIDAY && isStudentPresentOrInside) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_gate_log_row_${stu.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFECFDF5),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.32f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (stuGateLog?.isDeparted == true) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null,
                                            tint = DeepEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (stuGateLog?.isDeparted == true) {
                                                "الدخول: ${stuGateLog.checkInTime.ifBlank { "—" }} | غادر المدرسة: ${stuGateLog.checkOutTime}"
                                            } else {
                                                val cInText = stuGateLog?.checkInTime?.takeIf { it.isNotBlank() } ?: "مرصود اليوم"
                                                "وقت الدخول: $cInText • متواجد بالمدرسة"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepForestGreen,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (canEdit && stuGateLog?.isDeparted != true) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    viewModel.requireOnlineAndExecute {
                                                        viewModel.recordStudentGateCheckOut(stu, cleanSelDate)
                                                    }
                                                }
                                                .testTag("quick_gate_checkout_btn_${stu.id}"),
                                            shape = RoundedCornerShape(50),
                                            color = DeepEmerald
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "تسجيل مغادرة",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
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

                        // Real-time Pending Leave Alert Banner directly on the Student Card for Principal & Teacher
                        val pendingLeaveForDate = remember(leaveRequests, stu.id, cleanSelDate) {
                            leaveRequests.firstOrNull {
                                it.studentId.trim() == stu.id.trim() &&
                                    it.status == LeaveRequestStatus.PENDING &&
                                    viewModel.isDateCoveredByLeaveRequest(it, cleanSelDate)
                            }
                        }
                        if (pendingLeaveForDate != null && canEdit) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_card_pending_leave_banner_${stu.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = WarningAmber.copy(alpha = 0.14f),
                                border = androidx.compose.foundation.BorderStroke(1.2.dp, WarningAmber)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PendingActions,
                                            contentDescription = null,
                                            tint = Color(0xFFB45309),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "يوجد طلب إجازة معلق لهذا اليوم (${pendingLeaveForDate.leaveType.arabicLabel})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFF92400E),
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "السبب: ${pendingLeaveForDate.reason} • المدة: ${pendingLeaveForDate.durationDays} يوم",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF78350F)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                viewModel.requireOnlineAndExecute {
                                                    viewModel.respondToLeaveRequest(pendingLeaveForDate.id, approve = true)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .testTag("quick_approve_leave_${stu.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DeepEmerald,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFFA7F3D0), modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("موافقة (تحويل لمجاز)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.requireOnlineAndExecute {
                                                    viewModel.respondToLeaveRequest(pendingLeaveForDate.id, approve = false)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(0.75f)
                                                .height(38.dp)
                                                .testTag("quick_reject_leave_${stu.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Filled.Cancel, contentDescription = null, tint = DangerRed, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("رفض الطلب", style = MaterialTheme.typography.labelSmall, color = DangerRed, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }

                        // 2. أزرار تسجيل الحضور (حاضر، غائب، متأخر، مجاز) أو قفل اكتمال الدوام أو قيد الطالب أو شارة يوم عطلة رسمية
                        if (stu.isAttendanceBlockedByEnrollmentStatus(cleanSelDate)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("att_enrollment_locked_badge_${stu.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = DangerRed.copy(alpha = 0.10f),
                                border = androidx.compose.foundation.BorderStroke(1.2.dp, DangerRed.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Block,
                                        contentDescription = null,
                                        tint = DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stu.getEnrollmentBlockBannerText(cleanSelDate),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DangerRed
                                    )
                                }
                            }
                        } else if (selectedDateHolidayLabel != null || currentStatus == AttendanceStatus.HOLIDAY) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("att_holiday_locked_badge_${stu.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF064E3B).copy(alpha = 0.08f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldFoil.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "البوابة مغلقة (يوم عطلة) — جميع إجراءات الرصد والدخول والمغادرة مقفلة في هذا التاريخ",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else if (stu.isDayAttendanceLocked(cleanSelDate)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("att_day_completed_locked_badge_${stu.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFECFDF5),
                                border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = null,
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "اكتمل دوام الطالب لهذا اليوم (دخول ومغادرة موثقة — مقفل حتى يوم غد)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            if (currentStatus == AttendanceStatus.UNRECORDED) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF1F5F9),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = Color(0xFF64748B),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "حالة الحضور ليوم ($cleanSelDate): لم يُرصد بعد (بانتظار الرصد)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF475569),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AttendanceStatus.manualSelectableStatuses.forEach { st ->
                                    val isSelected = currentStatus == st
                                    val statusColor = when (st) {
                                        AttendanceStatus.PRESENT -> SuccessGreen
                                        AttendanceStatus.ABSENT -> DangerRed
                                        AttendanceStatus.LATE -> WarningAmber
                                        AttendanceStatus.EXCUSED -> InfoBlue
                                        AttendanceStatus.ESCAPED -> Color(0xFF991B1B)
                                        AttendanceStatus.HOLIDAY -> GoldAccent
                                        AttendanceStatus.UNRECORDED -> Color(0xFF64748B)
                                    }
                                    val statusIcon = when (st) {
                                        AttendanceStatus.PRESENT -> Icons.Filled.CheckCircle
                                        AttendanceStatus.ABSENT -> Icons.Filled.Cancel
                                        AttendanceStatus.LATE -> Icons.Filled.Schedule
                                        AttendanceStatus.EXCUSED -> Icons.Filled.AssignmentLate
                                        AttendanceStatus.ESCAPED -> Icons.Filled.DirectionsRun
                                        AttendanceStatus.HOLIDAY -> Icons.Filled.EventAvailable
                                        AttendanceStatus.UNRECORDED -> Icons.Filled.Schedule
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = canEdit) {
                                                viewModel.requireOnlineAndExecute {
                                                    viewModel.recordStudentAttendance(stu, cleanSelDate, st)
                                                }
                                            }
                                            .testTag("att_btn_${stu.id}_${st.name}"),
                                        color = if (isSelected) statusColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.16f)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = statusIcon,
                                                contentDescription = st.arabicLabel,
                                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = st.arabicLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. خط فاصل ناعم وأنيق + 4. أزرار تقييم المتابعة والسلوك الصفي الفوري (تُقفل وتُخفى تلقائياً في أيام العطل الرسمية والأسبوعية!)
                        if (canEdit && featureSettings.dailyBehaviorEnabled && selectedDateHolidayLabel == null && currentStatus != AttendanceStatus.HOLIDAY) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                thickness = 1.dp,
                                color = DeepEmerald.copy(alpha = 0.16f)
                            )

                            val teacherDefaultSubj = currentUser?.specialty?.split("،")?.firstOrNull()?.trim()?.ifBlank { "المتابعة اليومية" } ?: "المتابعة اليومية"
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = ClipboardCheckVectorIcon,
                                        contentDescription = "دفتر المتابعة اليومي والسلوك",
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "تقييم دفتر المتابعة اليومي والسلوك الصفي (يرسل إشعاراً لولي الأمر):",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                var showCustomBehaviorDialog by remember(stu.id) { mutableStateOf(false) }
                                var manualBehaviorNoteText by remember(stu.id) { mutableStateOf("") }

                                DailyBehaviorType.entries.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { behType ->
                                            val behIcon = when (behType) {
                                                DailyBehaviorType.EXCELLENT_PARTICIPATION -> Icons.Filled.EmojiEvents
                                                DailyBehaviorType.FORGOT_BOOK -> Icons.Filled.MenuBook
                                                DailyBehaviorType.MISSED_HOMEWORK -> Icons.Filled.AssignmentLate
                                                DailyBehaviorType.BEHAVIOR_NOTE -> Icons.Filled.EditNote
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        if (behType == DailyBehaviorType.BEHAVIOR_NOTE) {
                                                            showCustomBehaviorDialog = true
                                                        } else {
                                                            viewModel.sendDailyBehaviorEvaluation(
                                                                student = stu,
                                                                behaviorType = behType,
                                                                subjectName = teacherDefaultSubj
                                                            )
                                                        }
                                                    }
                                                    .testTag("behavior_chip_${stu.id}_${behType.name}"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (behType.isPositive) {
                                                    SuccessGreen.copy(alpha = 0.12f)
                                                } else {
                                                    DeepEmerald.copy(alpha = 0.08f)
                                                },
                                                border = androidx.compose.foundation.BorderStroke(
                                                    1.dp,
                                                    if (behType.isPositive) SuccessGreen.copy(alpha = 0.45f) else DeepEmerald.copy(alpha = 0.30f)
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = behIcon,
                                                        contentDescription = null,
                                                        tint = if (behType.isPositive) SuccessGreen else DeepEmerald,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = behType.arabicTitle,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = DeepForestGreen,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // حقل مباشر لكتابة تنبيه أو ملاحظة سلوكية يدوية مخصصة وإرسالها فوراً لولي الأمر
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = manualBehaviorNoteText,
                                        onValueChange = { manualBehaviorNoteText = it },
                                        placeholder = {
                                            Text(
                                                "اكتب تنبيهاً أو ملاحظة سلوكية يدوية مخصصة لولي الأمر...",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.EditNote,
                                                contentDescription = null,
                                                tint = DeepEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("custom_behavior_note_input_${stu.id}")
                                    )
                                    Button(
                                        onClick = {
                                            val cleanCustom = manualBehaviorNoteText.trim()
                                            if (cleanCustom.isNotEmpty()) {
                                                viewModel.sendDailyBehaviorEvaluation(
                                                    student = stu,
                                                    behaviorType = DailyBehaviorType.BEHAVIOR_NOTE,
                                                    subjectName = teacherDefaultSubj,
                                                    customNote = cleanCustom
                                                )
                                                manualBehaviorNoteText = ""
                                            } else {
                                                showCustomBehaviorDialog = true
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DeepEmerald,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("send_custom_behavior_note_btn_${stu.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "إرسال الملاحظة السلوكية",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "إرسال",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                if (showCustomBehaviorDialog) {
                                    var dialogNoteInput by remember { mutableStateOf(manualBehaviorNoteText) }
                                    AlertDialog(
                                        onDismissRequest = { showCustomBehaviorDialog = false },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Filled.EditNote,
                                                contentDescription = null,
                                                tint = DeepEmerald,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        },
                                        title = {
                                            Text(
                                                text = "كتابة ملاحظة سلوكية أو تنبيه يدوي",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                        },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    text = "الطالب: ${stu.fullNameWithFather} (${stu.gradeClass} - ${stu.sectionName})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = DeepEmerald,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                OutlinedTextField(
                                                    value = dialogNoteInput,
                                                    onValueChange = { dialogNoteInput = it },
                                                    label = { Text("نص الملاحظة السلوكية أو التنبيه التربوي") },
                                                    placeholder = { Text("اكتب تفاصيل الملاحظة السلوكية ليصل إشعار فوري لولي الأمر...") },
                                                    minLines = 3,
                                                    maxLines = 5,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("dialog_custom_behavior_note_field_${stu.id}")
                                                )
                                            }
                                        },
                                        confirmButton = {
                                            Button(
                                                onClick = {
                                                    val finalCustom = dialogNoteInput.trim()
                                                    viewModel.sendDailyBehaviorEvaluation(
                                                        student = stu,
                                                        behaviorType = DailyBehaviorType.BEHAVIOR_NOTE,
                                                        subjectName = teacherDefaultSubj,
                                                        customNote = finalCustom
                                                    )
                                                    manualBehaviorNoteText = ""
                                                    showCustomBehaviorDialog = false
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = DeepEmerald,
                                                    contentColor = Color.White
                                                ),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("حفظ وإرسال لولي الأمر", fontWeight = FontWeight.Bold)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { showCustomBehaviorDialog = false }) {
                                                Text("إلغاء")
                                            }
                                        }
                                    )
                                }

                                val studentBehaviors = dailyBehaviors.filter { it.studentId == stu.id }
                                if (studentBehaviors.isNotEmpty()) {
                                    CompactDailyBehaviorCard(
                                        title = "آخر ملاحظات المتابعة والسلوك (${studentBehaviors.size}):",
                                        studentName = stu.fullNameWithFather,
                                        behaviors = studentBehaviors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        if (currentStatus == AttendanceStatus.ABSENT || currentStatus == AttendanceStatus.LATE) {
                            VectorActionButton(
                                text = "إرسال تبليغ ${currentStatus.arabicLabel} لولي الأمر عبر واتساب",
                                icon = Icons.Filled.Chat,
                                containerColor = WhatsAppGreen,
                                onClick = {
                                    val msg = """
                                        تبليغ رسمي من إدارة (${schoolConfig.schoolName}):
                                        إلى السيد ولي أمر الطالب (${stu.fullNameWithFather}) المحترم،
                                        نود إعلامكم بتسجيل حالة (${currentStatus.arabicLabel}) لنجلكم في الصف (${stu.gradeClass} - شعبة ${stu.sectionName}) لهذا اليوم الموافق $selectedDate.
                                        • إجمالي أيام الغياب المسجلة: $totalAbsences يوم.
                                        يرجى التواصل مع إدارة المدرسة لبيان السبب.
                                    """.trimIndent()
                                    ExternalIntents.sendWhatsAppMessage(context, stu.parentPhone, msg)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            if (visibleScopedStudents.size < scopedStudents.size) {
                item {
                    ProgressiveInfiniteScrollFooter(
                        visibleCount = visibleScopedStudents.size,
                        totalCount = scopedStudents.size,
                        step = 6,
                        itemLabel = "طالب",
                        onLoadMore = {
                            teacherStudentsVisibleCount = (teacherStudentsVisibleCount + 6).coerceAtMost(scopedStudents.size)
                        }
                    )
                }
            }
        }
    }

    if (showQrScannerDialog) {
        val allSchoolStudents = remember(students, schoolConfig.schoolId) {
            students.filter { it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId }
        }
        QrAttendanceScannerDialog(
            students = allSchoolStudents,
            selectedDate = selectedDate,
            initialScanMode = gateScannerInitialMode,
            onScanQrCode = { qrValue ->
                viewModel.recordAttendanceByQrCode(qrValue, selectedDate, gateScannerInitialMode)
            },
            onScanStudentDetailed = { qrValue ->
                viewModel.recordAttendanceByQrCodeDetailed(qrValue, selectedDate, gateScannerInitialMode)
            },
            onScanStudentGateDetailed = { qrValue, scanMode ->
                viewModel.recordAttendanceByQrCodeDetailed(qrValue, selectedDate, scanMode)
            },
            isHoliday = selectedDateHolidayLabel != null,
            holidayLabel = selectedDateHolidayLabel,
            toastAlert = toastAlert,
            onDismiss = { showQrScannerDialog = false }
        )
    }

    if (showLostAndFoundDialog) {
        LostAndFoundRegistryDialog(
            items = lostAndFoundItems,
            canPublish = canEdit,
            onPublishItem = { title, foundLoc, photoBase64 ->
                viewModel.publishLostAndFoundItem(title, foundLoc, photoBase64)
            },
            onUpdateItem = { itemId, title, foundLoc, photoBase64 ->
                viewModel.updateLostAndFoundItem(itemId, title, foundLoc, photoBase64)
            },
            onDeleteItem = { itemId ->
                viewModel.deleteLostAndFoundItem(itemId)
            },
            onToggleStatus = { itemId ->
                viewModel.toggleLostAndFoundStatus(itemId)
            },
            onDismiss = { showLostAndFoundDialog = false }
        )
    }

    if (showLeaveRequestDialog) {
        val targetStudent = scopedStudents.firstOrNull()
        if (targetStudent != null) {
            SubmitLeaveRequestDialog(
                student = targetStudent,
                defaultDate = selectedDate,
                onSubmit = { leaveType, leaveDate, durationDays, reason ->
                    viewModel.submitLeaveRequest(
                        student = targetStudent,
                        leaveType = leaveType,
                        leaveDate = leaveDate,
                        durationDays = durationDays,
                        reason = reason
                    )
                    showLeaveRequestDialog = false
                },
                onDismiss = { showLeaveRequestDialog = false }
            )
        }
    }

    selectedStudentForIdCard?.let { stu ->
        val badges = viewModel.getStudentAutoBadges(stu.id)
        val todayAttLabel = viewModel.getStudentStatusForDate(stu, selectedDate).arabicLabel
        DigitalStudentIdDialog(
            student = stu,
            schoolConfig = schoolConfig,
            badges = badges,
            todayAttendanceLabel = todayAttLabel,
            todayIso = selectedDate,
            toastAlert = toastAlert,
            onSavePng = {
                val res = DocumentAndIdExporter.saveStudentIdCardAsHighResPng(
                    context = context,
                    student = stu,
                    schoolConfig = schoolConfig,
                    badges = badges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert(
                        "تم حفظ الهوية المدرسية بدقة عالية (PNG) في المعرض جاهزة للطباعة أو الكبس الحراري",
                        isSuccess = true
                    )
                } else {
                    viewModel.showToastAlert("تعذر حفظ الصورة: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onExportPdf = {
                val res = DocumentAndIdExporter.exportStudentIdCardPdf(
                    context = context,
                    student = stu,
                    schoolConfig = schoolConfig,
                    badges = badges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert(
                        "تم تصدير وفتح نافذة طباعة الهوية المدرسية بصيغة PDF بنجاح",
                        isSuccess = true
                    )
                } else {
                    viewModel.showToastAlert("تعذر تصدير PDF: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onDismiss = { selectedStudentForIdCard = null }
        )
    }
}

private fun formatBusTimestampPretty(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return "تحديث مباشر الآن"
    val withCleanDate = Regex("""(\d{4})[-/]?(\d{2})[-/]?(\d{2})""").replace(trimmed) { match ->
        formatCleanDate(match.value)
    }
    // استخدام مسافة غير قابلة للكسر قبل (ص / م / AM / PM) لمنع نزول الحرف لسطر منفرد أبداً
    return withCleanDate
        .replace(Regex("""\s+(ص|م|AM|PM)\b"""), "\u00A0$1")
        .replace("  ", " ")
        .trim()
}

@Composable
private fun ParentStudentLiveBusAlertBannerCard(
    studentName: String,
    routeName: String,
    activeBusEventName: String,
    activeBusTimestamp: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    vehicleTypeAndColor: String = "",
    vehiclePlateNumber: String = "",
    driverName: String = "",
    driverPhone: String = "",
    morningBoardedTime: String = "",
    returnDepartedTime: String = ""
) {
    val context = LocalContext.current
    val resolvedEvent = remember(activeBusEventName) {
        BusEventType.entries.firstOrNull { it.name == activeBusEventName } ?: BusEventType.MORNING_DEPARTURE
    }
    val formattedStamp = remember(activeBusTimestamp) {
        formatBusTimestampPretty(activeBusTimestamp)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "live_transit_tracker_anim")
    val roadDashOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "transit_road_dash_offset"
    )
    val busBobOffset by infiniteTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "transit_bus_bob"
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.38f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "transit_live_pulse"
    )

    // Clean status pill label & 3-node mini-route state (0 = origin, 1 = en route, 2 = destination)
    val isReturnTrip = resolvedEvent == BusEventType.RETURN_HOME_DEPARTURE
    val liveStatusPillLabel = when (resolvedEvent) {
        BusEventType.MORNING_DEPARTURE -> if (morningBoardedTime.isNotBlank()) "في الطريق" else "انطلق للمدرسة"
        BusEventType.ARRIVED_AT_SCHOOL -> "وصل للمدرسة"
        BusEventType.RETURN_HOME_DEPARTURE -> if (returnDepartedTime.isNotBlank()) "في طريق العودة" else "انطلق للعودة"
    }
    val activeStageIndex = when (resolvedEvent) {
        BusEventType.MORNING_DEPARTURE -> 1
        BusEventType.ARRIVED_AT_SCHOOL -> 2
        BusEventType.RETURN_HOME_DEPARTURE -> 1
    }
    val stageLabels = remember(isReturnTrip) {
        if (isReturnTrip) listOf("المدرسة", "في الطريق", "المنزل")
        else listOf("المنزل", "في الطريق", "المدرسة")
    }

    // Clean boarding status capsule (no raw cluttered dump)
    val boardingCapsuleText = remember(morningBoardedTime, returnDepartedTime, formattedStamp) {
        when {
            returnDepartedTime.isNotBlank() ->
                "صعود الصباح: ${morningBoardedTime.ifBlank { "مسجّل" }} • العودة: $returnDepartedTime"
            morningBoardedTime.isNotBlank() ->
                "تم تسجيل الصعود الصباحي ($morningBoardedTime)"
            formattedStamp.isNotBlank() ->
                "بانتظار تسجيل الصعود • آخر تحديث $formattedStamp"
            else ->
                "الخط نشط وجاهز لمتابعة الركوب اليومي"
        }
    }

    // Sanitized route & vehicle fields (never print dangling bullets or placeholder plate labels like "لوحة: باص •")
    val cleanRouteName = routeName.trim().ifBlank { "الخط المدرسي المعتمد" }
    val cleanVehicleDesc = vehicleTypeAndColor.trim()
    val cleanPlate = vehiclePlateNumber.trim().takeIf { raw ->
        raw.isNotBlank() &&
            !raw.equals("باص", ignoreCase = true) &&
            !raw.equals("حافلة", ignoreCase = true) &&
            !raw.equals("مركبة النقل المدرسي الحديثة", ignoreCase = true) &&
            !raw.equals(cleanVehicleDesc, ignoreCase = true)
    }.orEmpty()

    val routeAndVehicleDisplay = buildList {
        add(cleanRouteName)
        if (cleanVehicleDesc.isNotBlank() && !cleanVehicleDesc.equals(cleanRouteName, ignoreCase = true)) {
            add(cleanVehicleDesc)
        }
        if (cleanPlate.isNotBlank()) {
            add("لوحة $cleanPlate")
        }
    }.joinToString(" • ")

    val cleanDriverName = driverName.trim()
        .takeIf { it.isNotBlank() && it != "السائق المعتمد للخط المدرسي" }
        ?: "السائق المعتمد للخط"
    val cleanDriverPhone = driverPhone.trim().filter { it.isDigit() || it == '+' }

    val cardShape = RoundedCornerShape(22.dp)
    val goldAccent = Color(0xFFD9A441)
    val goldLight = Color(0xFFF3D58D)
    val mintSoft = Color(0xFFA7F3D0)

    Surface(
        modifier = modifier
            .shadow(
                elevation = 7.dp,
                shape = cardShape,
                ambientColor = Color(0xFF022C22).copy(alpha = 0.28f),
                spotColor = Color(0xFF022C22).copy(alpha = 0.30f)
            )
            .clip(cardShape)
            .clickable { onClick() }
            .testTag("dashboard_parent_live_bus_alert_banner"),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    goldLight.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.24f),
                    goldAccent.copy(alpha = 0.42f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF064E3B),
                            Color(0xFF055B43),
                            Color(0xFF065F46)
                        )
                    )
                )
        ) {
            // Subtle 6%-opacity geometric route-map SVG/Canvas watermark
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val wmColor = Color.White.copy(alpha = 0.06f)
                val mapStroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)

                val mainRoad = Path().apply {
                    moveTo(-w * 0.05f, h * 0.25f)
                    cubicTo(w * 0.28f, h * 0.08f, w * 0.55f, h * 0.48f, w * 1.05f, h * 0.22f)
                }
                val secondaryRoad = Path().apply {
                    moveTo(w * 0.12f, h * 1.02f)
                    cubicTo(w * 0.32f, h * 0.62f, w * 0.68f, h * 0.78f, w * 0.94f, h * 0.06f)
                }
                drawPath(path = mainRoad, color = wmColor, style = mapStroke)
                drawPath(path = secondaryRoad, color = wmColor, style = mapStroke)
                drawCircle(
                    color = wmColor,
                    radius = 18.dp.toPx(),
                    center = Offset(w * 0.22f, h * 0.24f),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = wmColor,
                    radius = 28.dp.toPx(),
                    center = Offset(w * 0.80f, h * 0.30f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1) الطبقة العلوية: أيقونة حافلة هندسية فوق طريق متقطّع متحرك + العنوان واسم الطالب + شارة الحالة النابضة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    // وحدة أيقونة الحافلة الهندسية الزجاجية فوق طريق متقطع متحرك بنعومة
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(0.9.dp, goldLight.copy(alpha = 0.42f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            val w = size.width
                            val h = size.height
                            val roadY = h * 0.86f

                            // Animated dashed road underneath bus
                            drawLine(
                                color = goldLight.copy(alpha = 0.68f),
                                start = Offset(w * 0.06f, roadY),
                                end = Offset(w * 0.94f, roadY),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                    floatArrayOf(7f, 6f),
                                    phase = roadDashOffset
                                )
                            )

                            // Modern geometric school bus vector silhouette
                            val busTop = h * 0.18f + busBobOffset
                            val busH = h * 0.50f
                            val busLeft = w * 0.12f
                            val busW = w * 0.76f
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(goldLight, goldAccent)),
                                topLeft = Offset(busLeft, busTop),
                                size = Size(busW, busH),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                            // Panoramic glass windows
                            drawRoundRect(
                                color = Color(0xFF064E3B).copy(alpha = 0.82f),
                                topLeft = Offset(busLeft + busW * 0.10f, busTop + busH * 0.18f),
                                size = Size(busW * 0.80f, busH * 0.36f),
                                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                            )
                            // Window divider pillars
                            drawLine(
                                color = goldLight,
                                start = Offset(busLeft + busW * 0.38f, busTop + busH * 0.18f),
                                end = Offset(busLeft + busW * 0.38f, busTop + busH * 0.54f),
                                strokeWidth = 1.2.dp.toPx()
                            )
                            drawLine(
                                color = goldLight,
                                start = Offset(busLeft + busW * 0.66f, busTop + busH * 0.18f),
                                end = Offset(busLeft + busW * 0.66f, busTop + busH * 0.54f),
                                strokeWidth = 1.2.dp.toPx()
                            )
                            // Wheels
                            val wheelY = busTop + busH + 0.5.dp.toPx()
                            drawCircle(
                                color = Color(0xFF022C22),
                                radius = 3.2.dp.toPx(),
                                center = Offset(busLeft + busW * 0.24f, wheelY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 1.2.dp.toPx(),
                                center = Offset(busLeft + busW * 0.24f, wheelY)
                            )
                            drawCircle(
                                color = Color(0xFF022C22),
                                radius = 3.2.dp.toPx(),
                                center = Offset(busLeft + busW * 0.76f, wheelY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 1.2.dp.toPx(),
                                center = Offset(busLeft + busW * 0.76f, wheelY)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "النقل المدرسي المباشر",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = studentName,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = mintSoft.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // شارة الحالة الزجاجية بنقطة خضراء/ذهبية نابضة
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(0.85.dp, goldLight.copy(alpha = 0.52f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Canvas(modifier = Modifier.size(10.dp)) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(
                                    color = goldLight.copy(alpha = pulseGlow * 0.42f),
                                    radius = size.minDimension * 0.50f,
                                    center = c
                                )
                                drawCircle(
                                    color = Color(0xFF34D399),
                                    radius = size.minDimension * 0.28f,
                                    center = c
                                )
                            }
                            Text(
                                text = liveStatusPillLabel,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 2) الطبقة الوسطى: شريط المسار البصري الحي (Live Mini-Route: المنزل ───●─── في الطريق ───○─── المدرسة)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .padding(horizontal = 18.dp)
                    ) {
                        val y = size.height / 2f
                        // In RTL Arabic reading order: index 0 is right-most, index 1 center, index 2 left-most
                        val x0 = size.width
                        val x1 = size.width * 0.5f
                        val x2 = 0f
                        val positions = floatArrayOf(x0, x1, x2)

                        // Base track line
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(x0, y),
                            end = Offset(x2, y),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Active progress segment from origin to current stage
                        val activeEndX = positions[activeStageIndex]
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(goldLight, Color(0xFF34D399))),
                            start = Offset(x0, y),
                            end = Offset(activeEndX, y),
                            strokeWidth = 2.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        positions.forEachIndexed { idx, cx ->
                            val isCurrent = idx == activeStageIndex
                            val isPassed = idx <= activeStageIndex
                            if (isCurrent) {
                                drawCircle(
                                    color = goldLight.copy(alpha = pulseGlow * 0.38f),
                                    radius = 9.5.dp.toPx(),
                                    center = Offset(cx, y)
                                )
                                drawCircle(
                                    color = goldLight,
                                    radius = 5.5.dp.toPx(),
                                    center = Offset(cx, y)
                                )
                                drawCircle(
                                    color = Color(0xFF064E3B),
                                    radius = 2.2.dp.toPx(),
                                    center = Offset(cx, y)
                                )
                            } else if (isPassed) {
                                drawCircle(
                                    color = Color(0xFF34D399),
                                    radius = 4.5.dp.toPx(),
                                    center = Offset(cx, y)
                                )
                            } else {
                                drawCircle(
                                    color = Color(0xFF064E3B),
                                    radius = 4.5.dp.toPx(),
                                    center = Offset(cx, y)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.55f),
                                    radius = 4.5.dp.toPx(),
                                    center = Offset(cx, y),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        stageLabels.forEachIndexed { idx, label ->
                            val isCurrent = idx == activeStageIndex
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isCurrent) goldLight else Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // كبسولة واضحة ومختصرة لحالة الركوب اليومي وتوقيت آخر تحديث
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.18f),
                        border = BorderStroke(0.65.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = goldLight,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = boardingCapsuleText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mintSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3) الطبقة السفلية: شريط بيانات الخط والسائق الزجاجي مع زر اتصال سريع كبسولي
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // خانة الخط والمركبة
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Route,
                                contentDescription = null,
                                tint = goldLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = routeAndVehicleDisplay,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = Color.White.copy(alpha = 0.14f)
                        )

                        // خانة السائق + زر اتصال سريع كبسولي + سهم التفاصيل
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = mintSoft,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "السائق: $cleanDriverName",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (cleanDriverPhone.isNotBlank()) {
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                val dialIntent = android.content.Intent(
                                                    android.content.Intent.ACTION_DIAL,
                                                    android.net.Uri.parse("tel:$cleanDriverPhone")
                                                )
                                                context.startActivity(dialIntent)
                                            }
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = goldAccent.copy(alpha = 0.24f),
                                        border = BorderStroke(0.85.dp, goldLight.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("live_bus_driver_quick_call_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Call,
                                                contentDescription = "اتصال بالسائق",
                                                tint = goldLight,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "اتصال",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = onClick,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "فتح تفاصيل النقل المدرسي",
                                            tint = goldLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveParentDismissalPickupCard(
    student: StudentRecord,
    activeCall: DismissalCallItem?,
    isHoliday: Boolean,
    holidayLabel: String,
    onTriggerCall: () -> Unit,
    onHolidayLockedClick: () -> Unit,
    buttonTestTag: String,
    modifier: Modifier = Modifier
) {
    var localPickupTriggered by remember(student.id, isHoliday) { mutableStateOf(false) }
    val isPickupRadarOpen = !isHoliday && (activeCall != null || localPickupTriggered)

    var elapsedSeconds by remember(isPickupRadarOpen) { mutableIntStateOf(0) }
    LaunchedEffect(isPickupRadarOpen) {
        if (isPickupRadarOpen) {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                elapsedSeconds += 1
            }
        } else {
            elapsedSeconds = 0
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pickup_radar_3d_car_anim")
    val sonarProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonar_wave_progress"
    )
    val carFloatY by infiniteTransition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "car_float_y"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = when {
            isHoliday -> Color(0xFFF8FAFC)
            isPickupRadarOpen -> Color(0xFF042F24)
            else -> AdaptiveSoftSurface
        },
        border = BorderStroke(
            1.3.dp,
            when {
                isHoliday -> Color(0xFFCBD5E1)
                isPickupRadarOpen -> Color(0xFFFBBF24)
                else -> DeepEmerald.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isHoliday) {
                // 1) Locked State on Official Holidays & Fridays
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.LockClock,
                                contentDescription = null,
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الاستدعاء السريع متوقف اليوم (عطلة رسمية)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF334155)
                        )
                        Text(
                            text = "اليوم مصنف كـ ($holidayLabel) — يعمل الاستدعاء السريع فقط خلال أيام وأوقات الدوام الرسمي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    onClick = onHolidayLockedClick,
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE2E8F0),
                    border = BorderStroke(1.dp, Color(0xFF94A3B8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag(buttonTestTag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "الاستدعاء السريع متوقف (عطلة رسمية)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF334155),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                // 2) Active School Day: Interactive Pickup Radar & 3D Car Bezier Animation when triggered
                if (isPickupRadarOpen) {
                    val mins = elapsedSeconds / 60
                    val secs = elapsedSeconds % 60
                    val timerFormatted = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Radar,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "رادار الاستلام الذكي أمام البوابة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFDE68A).copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A))
                        ) {
                            Text(
                                text = "الوقت المنقضي: $timerFormatted",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFDE68A),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Interactive Pickup Radar & 3D Car Bezier Scene Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF064E3B), Color(0xFF022C22))
                                )
                            )
                            .testTag("interactive_pickup_radar_3d_car_scene")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            // Bezier curved ground track connecting Car (right) to Emerald School Gate (left)
                            val trackPath = Path().apply {
                                moveTo(w * 0.08f, h * 0.78f)
                                cubicTo(
                                    w * 0.35f, h * 0.68f,
                                    w * 0.65f, h * 0.86f,
                                    w * 0.92f, h * 0.76f
                                )
                            }
                            drawPath(
                                path = trackPath,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF34D399), Color(0xFFFDE68A), Color(0xFF10B981))
                                ),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Left: Emerald School Gate Arch (Bezier architectural arch)
                            val gateX = w * 0.20f
                            val gateBaseY = h * 0.78f
                            val gateArchPath = Path().apply {
                                moveTo(gateX - 28.dp.toPx(), gateBaseY)
                                lineTo(gateX - 28.dp.toPx(), gateBaseY - 36.dp.toPx())
                                cubicTo(
                                    gateX - 28.dp.toPx(), gateBaseY - 62.dp.toPx(),
                                    gateX + 28.dp.toPx(), gateBaseY - 62.dp.toPx(),
                                    gateX + 28.dp.toPx(), gateBaseY - 36.dp.toPx()
                                )
                                lineTo(gateX + 28.dp.toPx(), gateBaseY)
                                close()
                            }
                            drawPath(
                                path = gateArchPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF10B981), Color(0xFF065F46))
                                )
                            )
                            drawPath(
                                path = gateArchPath,
                                color = Color(0xFFFDE68A),
                                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                            )
                            // Inner golden gate portal
                            val innerPortalPath = Path().apply {
                                moveTo(gateX - 15.dp.toPx(), gateBaseY)
                                lineTo(gateX - 15.dp.toPx(), gateBaseY - 26.dp.toPx())
                                cubicTo(
                                    gateX - 15.dp.toPx(), gateBaseY - 42.dp.toPx(),
                                    gateX + 15.dp.toPx(), gateBaseY - 42.dp.toPx(),
                                    gateX + 15.dp.toPx(), gateBaseY - 26.dp.toPx()
                                )
                                lineTo(gateX + 15.dp.toPx(), gateBaseY)
                                close()
                            }
                            drawPath(
                                path = innerPortalPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.85f), Color(0xFFD97706).copy(alpha = 0.45f))
                                )
                            )

                            // Consecutive Bezier Sonar Waves radiating from the 3D Car toward the School Gate
                            val carX = w * 0.74f
                            val carY = h * 0.72f + carFloatY
                            for (waveIdx in 0..2) {
                                val phase = ((sonarProgress + waveIdx * 0.33f) % 1f)
                                val waveX = carX - 36.dp.toPx() - phase * (carX - gateX - 52.dp.toPx())
                                val waveSpread = (14f + phase * 26f).dp.toPx()
                                val waveAlpha = (1f - phase).coerceIn(0f, 1f)
                                val sonarArc = Path().apply {
                                    moveTo(waveX, carY - waveSpread - 8.dp.toPx())
                                    cubicTo(
                                        waveX - 14.dp.toPx(), carY - waveSpread * 0.35f - 8.dp.toPx(),
                                        waveX - 14.dp.toPx(), carY + waveSpread * 0.35f - 8.dp.toPx(),
                                        waveX, carY + waveSpread - 8.dp.toPx()
                                    )
                                }
                                drawPath(
                                    path = sonarArc,
                                    color = if (waveIdx % 2 == 0) {
                                        Color(0xFFFDE68A).copy(alpha = waveAlpha * 0.90f)
                                    } else {
                                        Color(0xFF34D399).copy(alpha = waveAlpha * 0.90f)
                                    },
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }

                            // Right: Elegant 3D Vector Car (Path.cubicTo) stopped in front of the gate
                            val cw = 68.dp.toPx()
                            val ch = 26.dp.toPx()
                            val carBodyPath = Path().apply {
                                moveTo(carX - cw * 0.50f, carY)
                                cubicTo(
                                    carX - cw * 0.52f, carY - ch * 0.48f,
                                    carX - cw * 0.38f, carY - ch * 0.55f,
                                    carX - cw * 0.24f, carY - ch * 0.58f
                                )
                                // Roofline curve
                                cubicTo(
                                    carX - cw * 0.12f, carY - ch * 1.12f,
                                    carX + cw * 0.22f, carY - ch * 1.12f,
                                    carX + cw * 0.34f, carY - ch * 0.56f
                                )
                                cubicTo(
                                    carX + cw * 0.48f, carY - ch * 0.50f,
                                    carX + cw * 0.52f, carY - ch * 0.20f,
                                    carX + cw * 0.48f, carY
                                )
                                close()
                            }
                            drawPath(
                                path = carBodyPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF064E3B)),
                                    start = Offset(carX - cw * 0.5f, carY - ch),
                                    end = Offset(carX + cw * 0.5f, carY)
                                )
                            )
                            drawPath(
                                path = carBodyPath,
                                color = Color(0xFFFDE68A),
                                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
                            )

                            // Car glass cabin window
                            val cabinGlassPath = Path().apply {
                                moveTo(carX - cw * 0.18f, carY - ch * 0.56f)
                                cubicTo(
                                    carX - cw * 0.08f, carY - ch * 0.96f,
                                    carX + cw * 0.18f, carY - ch * 0.96f,
                                    carX + cw * 0.28f, carY - ch * 0.56f
                                )
                                close()
                            }
                            drawPath(
                                path = cabinGlassPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFE0F2FE), Color(0xFF6EE7B7))
                                )
                            )

                            // Headlight beam toward the gate
                            val beamPath = Path().apply {
                                moveTo(carX - cw * 0.50f, carY - ch * 0.32f)
                                lineTo(carX - cw * 0.85f, carY - ch * 0.65f)
                                lineTo(carX - cw * 0.85f, carY - ch * 0.02f)
                                close()
                            }
                            drawPath(
                                path = beamPath,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color(0xFFFEF08A).copy(alpha = 0.55f))
                                )
                            )

                            // 3D Wheels with Golden Rims
                            listOf(carX - cw * 0.28f, carX + cw * 0.26f).forEach { wx ->
                                drawCircle(
                                    color = Color(0xFF0F172A),
                                    radius = 6.5.dp.toPx(),
                                    center = Offset(wx, carY)
                                )
                                drawCircle(
                                    color = Color(0xFFFBBF24),
                                    radius = 3.dp.toPx(),
                                    center = Offset(wx, carY)
                                )
                            }
                        }
                    }

                    Text(
                        text = "تم إبلاغ الإدارة والمناوب: جاري تجهيز الطالب (${student.fullNameWithFather}) للخروج للبوابة...",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFDE68A),
                        lineHeight = 18.sp
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "الاستدعاء السريع عند الانصراف",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepForestGreen,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "اضغط فور وصولك أمام بوابة المدرسة لإرسال نداء صوتي وضوئي للإدارة لتجهيز خروج (${student.fullNameWithFather})",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepEmerald
                        )
                    }
                }

                Button(
                    onClick = {
                        localPickupTriggered = true
                        onTriggerCall()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPickupRadarOpen) Color(0xFF059669) else DeepEmerald,
                        contentColor = Color.White
                    ),
                    border = if (isPickupRadarOpen) BorderStroke(1.2.dp, Color(0xFFFDE68A)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag(buttonTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = if (isPickupRadarOpen) Color(0xFFFDE68A) else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPickupRadarOpen) {
                            "إعادة إرسال نبضة تنبيه للإدارة والمناوب"
                        } else {
                            "الاستدعاء السريع: أنا أمام المدرسة لاستلام ابني"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTransportControlButtonsRow(
    resolvedStatus: ResolvedTransportStatus,
    onActivateEvent: (BusEventType, Boolean) -> Unit,
    onEndTrip: () -> Unit,
    testTagPrefix: String = "bus_alert_btn_",
    modifier: Modifier = Modifier
) {
    var pendingHolidayConfirmEvent by remember { mutableStateOf<BusEventType?>(null) }

    val pulseTransition = rememberInfiniteTransition(label = "compact_transport_dot_pulse")
    val pulseDotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_dot_alpha"
    )
    val pulseDotScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_dot_scale"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (resolvedStatus.isHoliday) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFFBEB),
                border = BorderStroke(1.dp, Color(0xFFFCD34D))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EventBusy,
                        contentDescription = null,
                        tint = Color(0xFFB45309),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (resolvedStatus.isHolidayOverrideActive) {
                            "تم تفعيل رحلة استثنائية اليوم (${resolvedStatus.holidayLabel ?: "عطلة رسمية"}) — انقر مجدداً على الزر النشط لإنهائها"
                        } else {
                            "اليوم ${resolvedStatus.holidayLabel ?: "عطلة رسمية"} — الخط متوقف تلقائياً، ويمكن تفعيل رحلة استثنائية عند الحاجة"
                        },
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val controlItems = listOf(
            Triple(BusEventType.MORNING_DEPARTURE, "الانطلاق الصباحي", Icons.Filled.WbSunny),
            Triple(BusEventType.ARRIVED_AT_SCHOOL, "وصول المدرسة", Icons.Filled.VerifiedUser),
            Triple(BusEventType.RETURN_HOME_DEPARTURE, "رحلة العودة", Icons.Filled.Home)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            controlItems.forEach { (busEvent, compactTitle, btnIcon) ->
                val isSelected = resolvedStatus.isActivelyRunning && resolvedStatus.activeEvent == busEvent
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.94f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "transport_btn_scale_${busEvent.name}"
                )

                val shape = RoundedCornerShape(14.dp)
                Surface(
                    onClick = {
                        when {
                            isSelected -> onEndTrip()
                            resolvedStatus.isHoliday && !resolvedStatus.isHolidayOverrideActive -> {
                                pendingHolidayConfirmEvent = busEvent
                            }
                            else -> onActivateEvent(busEvent, resolvedStatus.isHoliday)
                        }
                    },
                    interactionSource = interactionSource,
                    shape = shape,
                    color = Color.Transparent,
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, Color(0xFFFDE68A))
                    } else {
                        BorderStroke(1.dp, Color(0xFFA7F3D0))
                    },
                    shadowElevation = if (isSelected) 4.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(72.dp)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .testTag("${testTagPrefix}${busEvent.name}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = if (isSelected) {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF059669),
                                            Color(0xFF047857),
                                            Color(0xFF065F46)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFF0FDF4),
                                            Color(0xFFECFDF5)
                                        )
                                    )
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = btnIcon,
                                    contentDescription = compactTitle,
                                    tint = if (isSelected) Color(0xFFFDE68A) else Color(0xFF059669),
                                    modifier = Modifier.size(20.dp)
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .graphicsLayer {
                                                scaleX = pulseDotScale
                                                scaleY = pulseDotScale
                                                alpha = pulseDotAlpha
                                            }
                                            .clip(CircleShape)
                                            .background(Color(0xFFFDE68A))
                                    )
                                }
                            }
                            Text(
                                text = compactTitle,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color.White else Color(0xFF065F46),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (resolvedStatus.isActivelyRunning) {
            Text(
                text = "انقر مجدداً على الزر النشط لإنهاء الرحلة وإعادة الخط إلى وضع الاستعداد فوراً",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF047857),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    pendingHolidayConfirmEvent?.let { targetEvent ->
        AlertDialog(
            onDismissRequest = { pendingHolidayConfirmEvent = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.DirectionsBus,
                    contentDescription = null,
                    tint = Color(0xFF059669)
                )
            },
            title = {
                Text(
                    text = "تفعيل رحلة استثنائية في العطلة",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "اليوم ${resolvedStatus.holidayLabel ?: "عطلة رسمية"} والخط متوقف تلقائياً. هل ترغب بتفعيل (${targetEvent.arabicLabel}) كرحلة استثنائية الآن؟",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingHolidayConfirmEvent = null
                        onActivateEvent(targetEvent, true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text("تأكيد التفعيل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingHolidayConfirmEvent = null }) {
                    Text("إلغاء", color = Color(0xFF475569), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SchoolBusQuickAlertsCard(
    busSubscribersCount: Int,
    schoolConfig: SchoolConfig,
    todayHolidayLabel: String? = null,
    canControlTrip: Boolean = true,
    onSendBusAlert: (BusEventType, Boolean) -> Unit,
    onEndBusTrip: () -> Unit = {},
    onOpenTransportSection: () -> Unit = {}
) {
    var clockTickMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            clockTickMillis = System.currentTimeMillis()
        }
    }

    // Immediate reactive Compose state (Optimistic UI Update) so tapping any trip button
    // glides the bus smoothly on the track without waiting for Firebase or leaving the screen.
    var localBusEvent by remember { mutableStateOf(schoolConfig.activeBusEvent) }
    var localBusTimestampText by remember { mutableStateOf(schoolConfig.activeBusEventTimestamp) }
    var localLastUpdatedTimestamp by remember { mutableStateOf(schoolConfig.lastUpdatedTimestamp) }
    var localLastUpdatedDate by remember { mutableStateOf(schoolConfig.lastUpdatedDate) }
    var localHolidayOverride by remember { mutableStateOf(schoolConfig.isHolidayOverrideActive) }
    var localManualOverride by remember { mutableStateOf(schoolConfig.isManualOverrideActive) }

    LaunchedEffect(
        schoolConfig.activeBusEvent,
        schoolConfig.activeBusEventTimestamp,
        schoolConfig.lastUpdatedTimestamp,
        schoolConfig.lastUpdatedDate,
        schoolConfig.isHolidayOverrideActive,
        schoolConfig.isManualOverrideActive
    ) {
        localBusEvent = schoolConfig.activeBusEvent
        localBusTimestampText = schoolConfig.activeBusEventTimestamp
        localLastUpdatedTimestamp = schoolConfig.lastUpdatedTimestamp
        localLastUpdatedDate = schoolConfig.lastUpdatedDate
        localHolidayOverride = schoolConfig.isHolidayOverrideActive
        localManualOverride = schoolConfig.isManualOverrideActive
        clockTickMillis = System.currentTimeMillis()
    }

    val resolvedStatus = remember(
        localBusEvent,
        localLastUpdatedDate,
        localLastUpdatedTimestamp,
        localHolidayOverride,
        localManualOverride,
        schoolConfig.activeBusEventDateIso,
        todayHolidayLabel,
        clockTickMillis
    ) {
        resolveTransportStatus(
            activeBusEvent = localBusEvent,
            activeBusEventDateIso = localLastUpdatedDate.ifBlank { schoolConfig.activeBusEventDateIso },
            lastUpdatedDate = localLastUpdatedDate,
            lastUpdatedTimestamp = localLastUpdatedTimestamp,
            isHolidayOverrideActive = localHolidayOverride,
            isManualOverrideActive = localManualOverride,
            holidayLabel = todayHolidayLabel,
            nowMillis = clockTickMillis
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("school_bus_quick_alerts_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row with Open Full Section Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF065F46),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsBus,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "المسار التفاعلي المباشر لحركة الخط",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "الطلبة المشمولون بالخط حالياً: $busSubscribersCount طالب",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    onClick = onOpenTransportSection,
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, Color(0xFF059669)),
                    modifier = Modifier.testTag("open_full_school_transport_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "قسم النقل الكامل",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF065F46),
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF065F46),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Full-Width Panoramic Bezier Wave Road Track with 3D Bus
            FullWidthBezierWaveRoadTrack(
                resolvedStatus = resolvedStatus,
                lastUpdatedTimestamp = if (resolvedStatus.isActivelyRunning) {
                    formatBusTimestampPretty(localBusTimestampText)
                } else {
                    ""
                }
            )

            // Compact Single-Row Horizontal Trip Control Buttons for Principal & Supervisor
            if (canControlTrip) {
                CompactTransportControlButtonsRow(
                    resolvedStatus = resolvedStatus,
                    onActivateEvent = { eventType, isHolidayOverride ->
                        val nowMs = System.currentTimeMillis()
                        val nowDate = java.util.Date(nowMs)
                        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(nowDate)
                        val stampStr = java.text.SimpleDateFormat("yyyy/MM/dd hh:mm a", java.util.Locale("ar")).format(nowDate)
                        localBusEvent = eventType.name
                        localBusTimestampText = stampStr
                        localLastUpdatedTimestamp = nowMs
                        localLastUpdatedDate = todayStr
                        localHolidayOverride = isHolidayOverride
                        localManualOverride = true
                        clockTickMillis = nowMs
                        onSendBusAlert(eventType, isHolidayOverride)
                    },
                    onEndTrip = {
                        val nowMs = System.currentTimeMillis()
                        localBusEvent = ""
                        localBusTimestampText = ""
                        localLastUpdatedTimestamp = 0L
                        localLastUpdatedDate = ""
                        localHolidayOverride = false
                        localManualOverride = false
                        clockTickMillis = nowMs
                        onEndBusTrip()
                    },
                    testTagPrefix = "bus_alert_btn_",
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }
    }
}

/**
 * مشهد مسار بانورامي متموج بكامل عرض الشاشة (Full-Width Bezier Wave Road Track)
 * تتحرك عليه مركبة/باص 3D فيكتوري بفيزياء ناعمة بين المحطات الثلاث أثناء الدوام الفعلي،
 * وتتوقف تلقائياً في وضع الاستعداد أو العطل الرسمية وخارج أوقات الدوام.
 */
@Composable
private fun FullWidthBezierWaveRoadTrack(
    resolvedStatus: ResolvedTransportStatus,
    lastUpdatedTimestamp: String
) {
    val isActive = resolvedStatus.isActivelyRunning
    val activeBusState = resolvedStatus.activeEvent
    val activeStationIndex = when (activeBusState) {
        BusEventType.MORNING_DEPARTURE -> 1
        BusEventType.ARRIVED_AT_SCHOOL -> 2
        BusEventType.RETURN_HOME_DEPARTURE -> 0
        null -> 0
    }

    // Target route progress (0f = منزل الطالب, 0.5f = في الطريق السريع, 1f = بوابة المدرسة)
    val targetProgress = when {
        !isActive -> 0f
        activeBusState == BusEventType.MORNING_DEPARTURE -> 0.5f
        activeBusState == BusEventType.ARRIVED_AT_SCHOOL -> 1f
        activeBusState == BusEventType.RETURN_HOME_DEPARTURE -> 0f
        else -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "panoramic_bus_route_progress"
    )
    // Map route progress [0f..1f] to RTL track X [0.82f (Right/Home) -> 0.50f (Road) -> 0.18f (Left/School)]
    val animatedBusT = 0.82f - animatedProgress * 0.64f
    val isBusGliding = kotlin.math.abs(animatedProgress - targetProgress) > 0.005f

    val infiniteTransition = rememberInfiniteTransition(label = "bezier_wave_road_track_anim")
    val busSuspensionFloat by infiniteTransition.animateFloat(
        initialValue = -2.8f,
        targetValue = 2.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bus_suspension_float"
    )
    val wheelSpinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bus_wheel_spin_deg"
    )
    val stationPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "station_node_pulse"
    )

    val effectiveSuspension = if (isActive || isBusGliding) busSuspensionFloat else 0f
    val effectiveWheelSpin = if (isActive || isBusGliding) wheelSpinDeg else 0f

    val statusDotColor = when (resolvedStatus.operationalState) {
        TransportOperationalState.ACTIVE -> Color(0xFFFBBF24)
        TransportOperationalState.HOLIDAY_STOPPED -> Color(0xFFF59E0B)
        TransportOperationalState.STANDBY_OFF_HOURS -> Color(0xFF94A3B8)
    }
    val statusLineText = when {
        !isActive -> resolvedStatus.statusHeadline
        activeBusState == BusEventType.MORNING_DEPARTURE -> "حالة الخط الآن: انطلاق صباحي في الطريق السريع نحو المدرسة"
        activeBusState == BusEventType.ARRIVED_AT_SCHOOL -> "حالة الخط الآن: وصل الباص بأمان إلى بوابة المدرسة"
        activeBusState == BusEventType.RETURN_HOME_DEPARTURE -> "حالة الخط الآن: انطلاق رحلة العودة نحو منزل الطالب"
        else -> resolvedStatus.statusHeadline
    }
    val rightBadgeText = if (isActive) {
        lastUpdatedTimestamp.takeIf { it.isNotBlank() }?.let { formatBusTimestampPretty(it) }
            ?: resolvedStatus.shortBadgeText
    } else {
        resolvedStatus.shortBadgeText
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF064E3B),
                        Color(0xFF042F24),
                        Color(0xFF022C22)
                    )
                )
            )
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = statusDotColor,
                    modifier = Modifier.size(10.dp)
                ) {}
                Text(
                    text = statusLineText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = if (isActive) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f),
                border = BorderStroke(
                    1.dp,
                    if (isActive) Color(0xFFFDE68A).copy(alpha = 0.55f) else Color(0xFF94A3B8).copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = rightBadgeText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isActive) Color(0xFFFDE68A) else Color(0xFFD1FAE5),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Full-Width Panoramic Bezier Wave Road & 3D Vector Bus Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                fun roadYAt(normX: Float): Float {
                    val baseLineY = h * 0.64f
                    val waveAmp = h * 0.11f
                    return baseLineY + sin(normX * Math.PI.toFloat() * 2.0f) * waveAmp
                }

                // 1) Panoramic Wavy Road Ribbon (Full Width 0f..w)
                val roadRibbonPath = Path().apply {
                    moveTo(0f, roadYAt(0f))
                    val steps = 36
                    for (i in 1..steps) {
                        val nx = i.toFloat() / steps.toFloat()
                        lineTo(w * nx, roadYAt(nx))
                    }
                }
                drawPath(
                    path = roadRibbonPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF10B981).copy(alpha = if (isActive) 0.35f else 0.18f),
                            Color(0xFF059669).copy(alpha = if (isActive) 0.55f else 0.28f),
                            Color(0xFF10B981).copy(alpha = if (isActive) 0.35f else 0.18f)
                        )
                    ),
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = roadRibbonPath,
                    color = Color(0xFF0F172A).copy(alpha = 0.85f),
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = roadRibbonPath,
                    brush = Brush.horizontalGradient(
                        colors = if (isActive) {
                            listOf(Color(0xFF34D399), Color(0xFFFDE68A), Color(0xFF34D399))
                        } else {
                            listOf(Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF64748B))
                        }
                    ),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Progressive glowing trail behind the bus as it glides along the curve
                if (isActive && animatedProgress > 0.01f) {
                    val glowTrailPath = Path().apply {
                        val trailSteps = 24
                        val startNx = 0.82f
                        val endNx = animatedBusT
                        moveTo(w * startNx, roadYAt(startNx))
                        for (i in 1..trailSteps) {
                            val frac = i.toFloat() / trailSteps.toFloat()
                            val nx = startNx + (endNx - startNx) * frac
                            lineTo(w * nx, roadYAt(nx))
                        }
                    }
                    drawPath(
                        path = glowTrailPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFDE68A), Color(0xFF34D399)),
                            startX = w * animatedBusT,
                            endX = w * 0.82f
                        ),
                        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // 2) Three Station Anchors on the Wavy Track
                val stationNormXs = listOf(0.82f, 0.50f, 0.18f)
                stationNormXs.forEachIndexed { idx, nx ->
                    val sx = w * nx
                    val sy = roadYAt(nx)
                    val isCurrent = isActive && idx == activeStationIndex

                    if (isCurrent) {
                        drawCircle(
                            color = Color(0xFFFDE68A).copy(alpha = (1f - stationPulse) * 0.55f),
                            radius = 22.dp.toPx() * (0.55f + stationPulse * 0.65f),
                            center = Offset(sx, sy)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = if (isCurrent) {
                                listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFD97706))
                            } else {
                                listOf(Color(0xFFA7F3D0), Color(0xFF10B981), Color(0xFF064E3B))
                            },
                            center = Offset(sx, sy),
                            radius = 11.dp.toPx()
                        ),
                        radius = if (isCurrent) 9.5.dp.toPx() else 7.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }

                // 3) 3D Vector School Bus (glides smoothly when active, turns around on return trip)
                val busX = w * animatedBusT
                val busRoadY = roadYAt(animatedBusT)
                val busY = busRoadY - 12.dp.toPx() + effectiveSuspension
                val bw = 66.dp.toPx()
                val bh = 30.dp.toPx()
                val facingRight = activeBusState == BusEventType.RETURN_HOME_DEPARTURE

                drawOval(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(busX - bw * 0.46f, busRoadY - 3.dp.toPx()),
                    size = Size(bw * 0.92f, 7.dp.toPx())
                )

                // Headlight volumetric cone (only lit when actively running)
                if (isActive) {
                    val beamStartX = if (facingRight) busX + bw * 0.48f else busX - bw * 0.48f
                    val beamEndX = if (facingRight) busX + bw * 0.92f else busX - bw * 0.92f
                    val headlightCone = Path().apply {
                        moveTo(beamStartX, busY - bh * 0.28f)
                        lineTo(beamEndX, busY - bh * 0.62f)
                        lineTo(beamEndX, busY + bh * 0.05f)
                        close()
                    }
                    drawPath(
                        path = headlightCone,
                        brush = Brush.horizontalGradient(
                            colors = if (facingRight) {
                                listOf(Color(0xFFFEF08A).copy(alpha = 0.55f), Color.Transparent)
                            } else {
                                listOf(Color.Transparent, Color(0xFFFEF08A).copy(alpha = 0.55f))
                            },
                            startX = minOf(beamStartX, beamEndX),
                            endX = maxOf(beamStartX, beamEndX)
                        )
                    )
                }

                // 3D Bus Upper Roof Deck
                val roofPath = Path().apply {
                    moveTo(busX - bw * 0.42f, busY - bh * 0.92f)
                    cubicTo(
                        busX - bw * 0.20f, busY - bh * 1.12f,
                        busX + bw * 0.20f, busY - bh * 1.12f,
                        busX + bw * 0.42f, busY - bh * 0.92f
                    )
                    lineTo(busX + bw * 0.46f, busY - bh * 0.78f)
                    lineTo(busX - bw * 0.46f, busY - bh * 0.78f)
                    close()
                }
                drawPath(
                    path = roofPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A), Color(0xFFF59E0B))
                    )
                )

                // 3D Sculpted Bus Main Body
                val busHullPath = Path().apply {
                    moveTo(busX - bw * 0.48f, busY)
                    cubicTo(
                        busX - bw * 0.52f, busY - bh * 0.45f,
                        busX - bw * 0.48f, busY - bh * 0.85f,
                        busX - bw * 0.38f, busY - bh * 0.90f
                    )
                    lineTo(busX + bw * 0.38f, busY - bh * 0.90f)
                    cubicTo(
                        busX + bw * 0.48f, busY - bh * 0.85f,
                        busX + bw * 0.52f, busY - bh * 0.45f,
                        busX + bw * 0.48f, busY
                    )
                    close()
                }
                drawPath(
                    path = busHullPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF10B981), Color(0xFF059669), Color(0xFF064E3B)),
                        startY = busY - bh,
                        endY = busY
                    )
                )
                drawPath(
                    path = busHullPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFDE68A), Color(0xFF6EE7B7), Color(0xFFFBBF24))
                    ),
                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                )

                val beltPath = Path().apply {
                    moveTo(busX - bw * 0.48f, busY - bh * 0.34f)
                    quadraticBezierTo(
                        busX, busY - bh * 0.40f,
                        busX + bw * 0.48f, busY - bh * 0.34f
                    )
                }
                drawPath(
                    path = beltPath,
                    color = Color(0xFFFBBF24),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                for (winIdx in -1..1) {
                    val wx = busX + winIdx * (bw * 0.25f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFE0F2FE), Color(0xFF6EE7B7))
                        ),
                        topLeft = Offset(wx - bw * 0.09f, busY - bh * 0.76f),
                        size = Size(bw * 0.18f, bh * 0.32f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                listOf(busX - bw * 0.28f, busX + bw * 0.28f).forEach { wx ->
                    val wheelCenter = Offset(wx, busY + 1.dp.toPx())
                    drawCircle(
                        color = Color(0xFF0F172A),
                        radius = 6.5.dp.toPx(),
                        center = wheelCenter
                    )
                    rotate(degrees = effectiveWheelSpin, pivot = wheelCenter) {
                        drawLine(
                            color = Color(0xFFFDE68A),
                            start = Offset(wheelCenter.x - 4.dp.toPx(), wheelCenter.y),
                            end = Offset(wheelCenter.x + 4.dp.toPx(), wheelCenter.y),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFFDE68A),
                            start = Offset(wheelCenter.x, wheelCenter.y - 4.dp.toPx()),
                            end = Offset(wheelCenter.x, wheelCenter.y + 4.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // 3 Pure Arabic Station Labels: (منزل الطالب ⬅️ في الطريق السريع ⬅️ بوابة المدرسة)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val stationsLabels = listOf(
                0 to "منزل الطالب",
                1 to "في الطريق السريع",
                2 to "بوابة المدرسة"
            )
            stationsLabels.forEach { (idx, label) ->
                val isCurrent = isActive && idx == activeStationIndex
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isCurrent) Color(0xFFFBBF24).copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) Color(0xFFFDE68A) else Color(0xFF6EE7B7).copy(alpha = 0.30f)
                    )
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isCurrent) Color(0xFFFDE68A) else Color(0xFFD1FAE5),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaveRequestCardItem(
    req: LeaveRequestItem,
    isAdmin: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${req.studentName} • ${req.gradeClass} (${req.sectionName})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${req.leaveType.arabicLabel} • التاريخ: ${formatCleanDate(req.leaveDate)} (${req.durationDays} يوم)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                NoWrapBadge(
                    text = req.status.arabicLabel,
                    icon = when (req.status) {
                        LeaveRequestStatus.APPROVED -> Icons.Filled.CheckCircle
                        LeaveRequestStatus.REJECTED -> Icons.Filled.Cancel
                        LeaveRequestStatus.PENDING -> Icons.Filled.HourglassTop
                    },
                    containerColor = when (req.status) {
                        LeaveRequestStatus.APPROVED -> SuccessGreen.copy(alpha = 0.16f)
                        LeaveRequestStatus.REJECTED -> DangerRed.copy(alpha = 0.16f)
                        LeaveRequestStatus.PENDING -> WarningAmber.copy(alpha = 0.18f)
                    },
                    contentColor = when (req.status) {
                        LeaveRequestStatus.APPROVED -> SuccessGreen
                        LeaveRequestStatus.REJECTED -> DangerRed
                        LeaveRequestStatus.PENDING -> WarningAmber
                    }
                )
            }

            Text(
                text = "السبب: ${req.reason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isAdmin && req.status == LeaveRequestStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("approve_leave_btn_${req.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("موافقة (تسجيل مجاز بعذر)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("reject_leave_btn_${req.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("رفض", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SubmitLeaveRequestDialog(
    student: StudentRecord,
    defaultDate: String,
    onSubmit: (LeaveType, String, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(LeaveType.SICK) }
    var leaveDate by remember { mutableStateOf(defaultDate) }
    var durationStr by remember { mutableStateOf("1") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "طلب إجازة إلكتروني للطالب: ${student.fullNameWithFather}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "نوع الإجازة المطلوبة:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LeaveType.entries.forEach { lt ->
                        FilterChip(
                            selected = selectedType == lt,
                            onClick = { selectedType = lt },
                            label = { Text(lt.arabicLabel, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModernCalendarDatePickerField(
                        selectedDateIso = leaveDate,
                        label = "تاريخ الإجازة",
                        onDateSelected = { selectedIso, _ -> leaveDate = selectedIso },
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("المدة (أيام)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الإجازة والتفاصيل لمدير المدرسة") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leave_request_reason_input"),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = durationStr.toIntOrNull()?.coerceIn(1, 30) ?: 1
                    onSubmit(selectedType, leaveDate, days, reason)
                },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_submit_leave_request_btn")
            ) {
                Text("إرسال الطلب للمدير", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun LostAndFoundRegistryDialog(
    items: List<LostAndFoundItem>,
    canPublish: Boolean,
    onPublishItem: (String, String, String) -> Unit,
    onUpdateItem: (String, String, String, String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onToggleStatus: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var foundLocation by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<LostAndFoundItem?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = DeepEmerald)
                Text(
                    text = "سجل المفقودات والأمانات المدرسية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canPublish) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DeepEmerald.copy(alpha = 0.08f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "إضافة غرض مفقود تم العثور عليه في المدرسة:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepEmerald
                            )
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("وصف الغرض (مثلاً: سترة شتوية، نظارة، حقيبة)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = foundLocation,
                                onValueChange = { foundLocation = it },
                                label = { Text("مكان الاستلام / العثور عليه (مثلاً: لدى الإدارة)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompressedPhotoPickerButton(
                                    label = if (photoBase64.isEmpty()) "إرفاق صورة الغرض" else "تغيير الصورة",
                                    hasImage = photoBase64.isNotEmpty(),
                                    onPhotoSelected = { photoBase64 = it },
                                    modifier = Modifier.weight(1f),
                                    isAvatar = false
                                )
                                Button(
                                    onClick = {
                                        onPublishItem(title, foundLocation, photoBase64)
                                        title = ""
                                        foundLocation = ""
                                        photoBase64 = ""
                                    },
                                    enabled = title.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = Color.White),
                                    modifier = Modifier.testTag("publish_lost_found_btn")
                                ) {
                                    Text("نشر الغرض", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (items.isEmpty()) {
                    Text(
                        text = "لا توجد مفقودات مسجلة حالياً في المدرسة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    items.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.16f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.photoBase64.isNotBlank()) {
                                        Base64AvatarImage(
                                            base64Data = item.photoBase64,
                                            size = 48.dp,
                                            fallbackIcon = Icons.Filled.Inventory2,
                                            contentDescription = item.title
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "مكان الاستلام: ${item.foundLocation} • التاريخ: ${item.date}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (item.isClaimed) "تم تسليمه لصاحبه" else "موجود لدى الإدارة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.isClaimed) SuccessGreen else DeepEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (canPublish) {
                                        TextButton(onClick = { onToggleStatus(item.id) }) {
                                            Text(
                                                text = if (item.isClaimed) "إعادة كموجود" else "تم التسليم",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                if (canPublish) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { editingItem = item },
                                            shape = RoundedCornerShape(10.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.45f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .testTag("edit_lost_found_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "تعديل الغرض",
                                                tint = DeepEmerald,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "تعديل",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepEmerald
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onDeleteItem(item.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .testTag("delete_lost_found_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "حذف الغرض",
                                                tint = DangerRed,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "حذف",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = DangerRed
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
            TextButton(onClick = onDismiss) {
                Text("إغلاق", fontWeight = FontWeight.Bold)
            }
        }
    )

    editingItem?.let { target ->
        var editTitle by remember(target.id) { mutableStateOf(target.title) }
        var editLocation by remember(target.id) { mutableStateOf(target.foundLocation) }
        var editPhoto by remember(target.id) { mutableStateOf(target.photoBase64) }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = {
                Text(
                    text = "تعديل بيانات الغرض في سجل المفقودات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepEmerald
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("وصف الغرض") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editLocation,
                        onValueChange = { editLocation = it },
                        label = { Text("مكان الاستلام / التواجد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CompressedPhotoPickerButton(
                        label = if (editPhoto.isEmpty()) "إرفاق صورة الغرض" else "تغيير صورة الغرض",
                        hasImage = editPhoto.isNotEmpty(),
                        onPhotoSelected = { editPhoto = it },
                        modifier = Modifier.fillMaxWidth(),
                        isAvatar = false
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateItem(target.id, editTitle, editLocation, editPhoto)
                        editingItem = null
                    },
                    enabled = editTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = Color.White)
                ) {
                    Text("حفظ التعديل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactDailyBehaviorCard(
    title: String,
    studentName: String,
    behaviors: List<DailyBehaviorLogItem>,
    modifier: Modifier = Modifier
) {
    var showFullLogModal by remember { mutableStateOf(false) }
    val sortedBehaviors = remember(behaviors) {
        behaviors.sortedByDescending { it.date }
    }
    val topThree = remember(sortedBehaviors) {
        sortedBehaviors.take(3)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = ClipboardCheckVectorIcon,
                        contentDescription = "دفتر المتابعة اليومي والسلوك",
                        tint = DeepEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepForestGreen
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DeepEmerald.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "آخر ${topThree.size} من ${sortedBehaviors.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DeepEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            topThree.forEach { beh ->
                val cleanNote = beh.note.trim()
                val hasDistinctNote = cleanNote.isNotEmpty()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF0FDF4),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (beh.behaviorType.isPositive) ClipboardCheckVectorIcon else Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${beh.behaviorType.arabicTitle} • ${beh.subjectName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF065F46)
                                )
                            }
                            Text(
                                text = beh.date,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF059669)
                            )
                        }

                        if (hasDistinctNote) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD1FAE5)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = cleanNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }

                        if (beh.teacherName.isNotBlank()) {
                            Text(
                                text = "بواسطة: ${beh.teacherName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedGreen
                            )
                        }
                    }
                }
            }

            if (sortedBehaviors.size > 3) {
                OutlinedButton(
                    onClick = { showFullLogModal = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_full_behavior_log_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepEmerald)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "عرض السجل الكامل للمتابعة والسلوك (إجمالي ${sortedBehaviors.size} ملاحظة)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showFullLogModal) {
        DailyBehaviorFullLogModal(
            studentName = studentName,
            behaviors = sortedBehaviors,
            onDismiss = { showFullLogModal = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyBehaviorFullLogModal(
    studentName: String,
    behaviors: List<DailyBehaviorLogItem>,
    onDismiss: () -> Unit
) {
    var selectedTypeFilter by remember { mutableStateOf<DailyBehaviorType?>(null) }
    var selectedSubjectFilter by remember { mutableStateOf("الكل") }

    val availableSubjects = remember(behaviors) {
        listOf("الكل") + behaviors.map { it.subjectName.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    val filteredBehaviors = remember(behaviors, selectedTypeFilter, selectedSubjectFilter) {
        behaviors
            .sortedByDescending { it.date }
            .filter { item ->
                val matchesType = selectedTypeFilter == null || item.behaviorType == selectedTypeFilter
                val matchesSubject = selectedSubjectFilter == "الكل" || item.subjectName.trim() == selectedSubjectFilter
                matchesType && matchesSubject
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = ClipboardCheckVectorIcon,
                        contentDescription = null,
                        tint = DeepEmerald
                    )
                    Text(
                        text = "السجل الكامل للمتابعة والسلوك",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepForestGreen
                    )
                }
                Text(
                    text = "الطالب: $studentName • إجمالي الملاحظات المطابقة: ${filteredBehaviors.size} من ${behaviors.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMutedGreen
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "فلترة حسب نوع الملاحظة:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = DeepForestGreen
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedTypeFilter == null,
                            onClick = { selectedTypeFilter = null },
                            label = { Text("الكل (${behaviors.size})") }
                        )
                    }
                    items(DailyBehaviorType.entries) { type ->
                        val count = behaviors.count { it.behaviorType == type }
                        FilterChip(
                            selected = selectedTypeFilter == type,
                            onClick = {
                                selectedTypeFilter = if (selectedTypeFilter == type) null else type
                            },
                            label = { Text("${type.arabicTitle} ($count)") }
                        )
                    }
                }

                if (availableSubjects.size > 2) {
                    Text(
                        text = "فلترة حسب المادة الدراسية:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DeepForestGreen
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableSubjects) { subj ->
                            FilterChip(
                                selected = selectedSubjectFilter == subj,
                                onClick = { selectedSubjectFilter = subj },
                                label = { Text(subj) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = DeepEmerald.copy(alpha = 0.15f))

                if (filteredBehaviors.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا توجد ملاحظات مطابقة للفلتر المحدد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedGreen
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredBehaviors, key = { it.id }) { beh ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF0FDF4),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${beh.behaviorType.arabicTitle} • ${beh.subjectName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF065F46),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFD1FAE5)
                                        ) {
                                            Text(
                                                text = beh.date,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF065F46),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (beh.note.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD1FAE5)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = beh.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1E293B),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "بواسطة: ${beh.teacherName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMutedGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = Color.White)
            ) {
                Text("إغلاق السجل", fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Deliverable 4b: Indexed Leave Requests Modal Dialog (نافذة طلبات الإجازة الإلكترونية المفهرسة)
 * - Accessible directly from the Side Navigation Drawer for Principal, Teacher, Parent, and Student.
 * - Includes InlineDialogToastBanner so action feedback is visible above the modal.
 * - Tabs: المعلقة قيد المراجعة | المقبولة | المرفوضة | الكل
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IndexedLeaveRequestsModalDialog(
    viewModel: SchoolViewModel,
    onDismiss: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val leaveRequests by viewModel.leaveRequests.collectAsState()
    val selectedParentChildId by viewModel.selectedParentChildId.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()
    val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }

    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isTeacher = currentUser?.role == UserRole.TEACHER
    val canManage = isAdmin || isTeacher
    val isParentOrStudent = currentUser?.role == UserRole.PARENT || currentUser?.role == UserRole.STUDENT

    val scopedStudents = remember(students, currentUser, selectedParentChildId) {
        viewModel.getScopedStudentsForUser(currentUser)
    }
    val scopedLeaveRequests = remember(leaveRequests, isAdmin, scopedStudents) {
        if (isAdmin) {
            leaveRequests
        } else {
            val allowedIds = scopedStudents.map { it.id.trim() }.toSet()
            leaveRequests.filter { it.studentId.trim() in allowedIds }
        }
    }

    var selectedStatusTab by remember { mutableStateOf(0) } // 0 = Pending, 1 = Approved, 2 = Rejected, 3 = All
    var searchQuery by remember { mutableStateOf("") }
    var selectedClassFilter by remember { mutableStateOf("الكل") }
    var showNewRequestSheet by remember { mutableStateOf(false) }

    val availableClasses = remember(scopedLeaveRequests, scopedStudents) {
        (listOf("الكل") + (scopedLeaveRequests.map { it.gradeClass } + scopedStudents.map { it.gradeClass })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct())
    }

    val pendingCount = remember(scopedLeaveRequests) {
        scopedLeaveRequests.count { it.status == LeaveRequestStatus.PENDING }
    }
    val approvedCount = remember(scopedLeaveRequests) {
        scopedLeaveRequests.count { it.status == LeaveRequestStatus.APPROVED }
    }
    val rejectedCount = remember(scopedLeaveRequests) {
        scopedLeaveRequests.count { it.status == LeaveRequestStatus.REJECTED }
    }

    val filteredRequests = remember(scopedLeaveRequests, selectedStatusTab, searchQuery, selectedClassFilter) {
        val q = searchQuery.trim()
        scopedLeaveRequests.filter { req ->
            val matchesStatus = when (selectedStatusTab) {
                0 -> req.status == LeaveRequestStatus.PENDING
                1 -> req.status == LeaveRequestStatus.APPROVED
                2 -> req.status == LeaveRequestStatus.REJECTED
                else -> true
            }
            val matchesClass = selectedClassFilter == "الكل" ||
                ArabicTextNormalizer.matchesClass(req.gradeClass, selectedClassFilter)
            val matchesQuery = q.isEmpty() ||
                req.studentName.contains(q, ignoreCase = true) ||
                req.reason.contains(q, ignoreCase = true) ||
                req.leaveDate.contains(q, ignoreCase = true)
            matchesStatus && matchesClass && matchesQuery
        }.sortedByDescending { it.requestedAt.ifBlank { it.leaveDate } }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 780.dp)
                .testTag("indexed_leave_requests_modal"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, DeepEmerald.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InlineDialogToastBanner(
                    toastAlert = toastAlert,
                    onDismiss = { viewModel.dismissToastAlert() }
                )

                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFECFDF5),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.3f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EventNote,
                                contentDescription = null,
                                tint = DeepEmerald,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "مركز طلبات الإجازة الإلكترونية المفهرس",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            Text(
                                text = if (canManage) {
                                    "مراجعة واعتماد طلبات الإجازة المدرسية سحابياً (${scopedLeaveRequests.size} طلب)"
                                } else {
                                    "متابعة حالة طلبات الإجازة وإرسال طلب جديد للإدارة"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedGreen
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_indexed_leave_modal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق",
                            tint = DeepForestGreen
                        )
                    }
                }

                // Parent / Student Submit New Leave Request Button
                if (isParentOrStudent && scopedStudents.isNotEmpty()) {
                    Button(
                        onClick = { showNewRequestSheet = !showNewRequestSheet },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_new_leave_request_form_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepEmerald,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (showNewRequestSheet) Icons.Filled.ExpandLess else Icons.Filled.AddCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showNewRequestSheet) "إخفاء نموذج طلب الإجازة" else "إرسال طلب إجازة إلكتروني جديد",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (showNewRequestSheet) {
                        val targetStu = scopedStudents.first()
                        var selectedType by remember { mutableStateOf(LeaveType.SICK) }
                        var leaveDate by remember { mutableStateOf(todayIso) }
                        var durationStr by remember { mutableStateOf("1") }
                        var reason by remember { mutableStateOf("") }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF0FDF4),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "تقديم طلب إجازة للطالب: ${targetStu.fullNameWithFather}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LeaveType.entries.forEach { lt ->
                                        FilterChip(
                                            selected = selectedType == lt,
                                            onClick = { selectedType = lt },
                                            label = { Text(lt.arabicLabel, maxLines = 1) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ModernCalendarDatePickerField(
                                        selectedDateIso = leaveDate,
                                        label = "تاريخ بدء الإجازة",
                                        onDateSelected = { iso, _ -> leaveDate = iso },
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    OutlinedTextField(
                                        value = durationStr,
                                        onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("المدة (أيام)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.7f)
                                    )
                                }
                                OutlinedTextField(
                                    value = reason,
                                    onValueChange = { reason = it },
                                    label = { Text("سبب الإجازة والتفاصيل") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2
                                )
                                Button(
                                    onClick = {
                                        val days = durationStr.toIntOrNull()?.coerceIn(1, 30) ?: 1
                                        viewModel.submitLeaveRequest(
                                            student = targetStu,
                                            leaveType = selectedType,
                                            leaveDate = leaveDate,
                                            durationDays = days,
                                            reason = reason
                                        )
                                        reason = ""
                                        showNewRequestSheet = false
                                    },
                                    enabled = reason.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepEmerald,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اعتماد وإرسال الطلب سحابياً", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                // Status Index Tabs
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabItems = listOf(
                        Triple(0, "المعلقة قيد المراجعة ($pendingCount)", WarningAmber),
                        Triple(1, "المقبولة ($approvedCount)", SuccessGreen),
                        Triple(2, "المرفوضة ($rejectedCount)", DangerRed),
                        Triple(3, "الكل (${scopedLeaveRequests.size})", DeepEmerald)
                    )
                    items(tabItems) { (idx, label, _) ->
                        val isSel = selectedStatusTab == idx
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedStatusTab = idx },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                // Search & Class Filter
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("بحث باسم الطالب أو سبب الإجازة أو التاريخ...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = DeepEmerald) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (canManage && availableClasses.size > 2) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableClasses) { cls ->
                            FilterChip(
                                selected = selectedClassFilter == cls,
                                onClick = { selectedClassFilter = cls },
                                label = { Text(cls, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = DeepEmerald.copy(alpha = 0.16f))

                if (filteredRequests.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EventAvailable,
                                contentDescription = null,
                                tint = DeepEmerald.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "لا توجد طلبات إجازة مطابقة للتبويب المحدد حالياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMutedGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredRequests, key = { it.id }) { req ->
                            LeaveRequestCardItem(
                                req = req,
                                isAdmin = canManage,
                                onApprove = {
                                    viewModel.requireOnlineAndExecute {
                                        viewModel.respondToLeaveRequest(req.id, approve = true)
                                    }
                                },
                                onReject = {
                                    viewModel.requireOnlineAndExecute {
                                        viewModel.respondToLeaveRequest(req.id, approve = false)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Deliverable 5: Comprehensive Student Archive Screen (السجل الشامل للطالب — الأرشيف الشهري والسنوي)
 * - Monthly indexing (الشهر بشهره من أيلول إلى تموز + الكل)
 * - 1. Attendance & Gate check-in/out times, Absence dates, Excused Leaves & reasons, Late days
 * - 2. Monthly & Semester Exams & Grades + Evaluations
 * - 3. Daily Behavior & Classroom Follow-Up Log + Notes
 * - 4. Canteen Wallet Transactions + Archived Yearly Promotion Summaries
 * - 5. Export Comprehensive Student Archive Report as PDF
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentComprehensiveArchiveScreen(
    viewModel: SchoolViewModel
) {
    val context = LocalContext.current
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val leaveRequests by viewModel.leaveRequests.collectAsState()
    val exams by viewModel.examSchedules.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val dailyBehaviors by viewModel.dailyBehaviors.collectAsState()
    val selectedParentChildId by viewModel.selectedParentChildId.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()
    val latestAnnualPromotionReport by viewModel.latestAnnualPromotionReport.collectAsState()
    var showEnrollmentDecisionModalForStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isParentOrStudent = currentUser?.role == UserRole.PARENT || currentUser?.role == UserRole.STUDENT
    val scopedStudents = remember(students, currentUser, selectedParentChildId) {
        viewModel.getScopedStudentsForUser(currentUser)
    }

    val allowedClasses = remember(schoolConfig, currentUser, students) {
        viewModel.getAllowedClassesForUser(currentUser)
    }
    var selectedClass by remember(allowedClasses) {
        mutableStateOf(allowedClasses.firstOrNull() ?: "الأول المتوسط")
    }
    val allowedSections = remember(schoolConfig, currentUser, students, selectedClass) {
        viewModel.getAllowedSectionsForClass(selectedClass, currentUser)
    }
    var selectedSection by remember(allowedSections) {
        mutableStateOf(allowedSections.firstOrNull() ?: "أ")
    }
    var studentSearchQuery by remember { mutableStateOf("") }

    val filteredStudentsList = remember(scopedStudents, isParentOrStudent, selectedClass, selectedSection, studentSearchQuery) {
        if (isParentOrStudent) {
            scopedStudents
        } else {
            val q = studentSearchQuery.trim()
            scopedStudents.filter { stu ->
                ArabicTextNormalizer.matchesClass(stu.gradeClass, selectedClass) &&
                    ArabicTextNormalizer.matchesSection(stu.sectionName, selectedSection) &&
                    (q.isEmpty() || stu.fullNameWithFather.contains(q, ignoreCase = true) || stu.studentName.contains(q, ignoreCase = true))
            }
        }
    }

    var selectedStudentId by remember(filteredStudentsList, selectedParentChildId) {
        mutableStateOf(
            if (isParentOrStudent && selectedParentChildId.isNotBlank()) {
                selectedParentChildId
            } else {
                filteredStudentsList.firstOrNull()?.id ?: ""
            }
        )
    }
    val selectedStudent = remember(filteredStudentsList, scopedStudents, selectedStudentId) {
        filteredStudentsList.firstOrNull { it.id == selectedStudentId }
            ?: filteredStudentsList.firstOrNull()
            ?: scopedStudents.firstOrNull()
    }

    // Monthly Indexing: "ALL" or month number "09".."08"
    val academicMonths = remember {
        listOf(
            "ALL" to "الكل (السنة كاملة)",
            "09" to "أيلول (9)",
            "10" to "تشرين الأول (10)",
            "11" to "تشرين الثاني (11)",
            "12" to "كانون الأول (12)",
            "01" to "كانون الثاني (1)",
            "02" to "شباط (2)",
            "03" to "آذار (3)",
            "04" to "نيسان (4)",
            "05" to "أيار (5)",
            "06" to "حزيران (6)",
            "07" to "تموز (7)",
            "08" to "آب (8)"
        )
    }
    var selectedMonthCode by remember { mutableStateOf("ALL") }
    val selectedMonthLabel = remember(selectedMonthCode) {
        academicMonths.firstOrNull { it.first == selectedMonthCode }?.second ?: "الكل (السنة كاملة)"
    }

    fun matchesSelectedMonth(dateIso: String): Boolean {
        if (selectedMonthCode == "ALL") return true
        val clean = ArabicTextNormalizer.normalizeDateIso(dateIso.trim())
        val parts = clean.split("-")
        return parts.size >= 2 && parts[1].padStart(2, '0') == selectedMonthCode
    }

    val stuBadges = remember(attendance, grades, selectedStudent?.id, holidaysConfig) {
        selectedStudent?.let { viewModel.getStudentAutoBadges(it.id) } ?: emptyList()
    }
    val stuAttendanceMap = remember(attendance, selectedStudent, holidaysConfig) {
        selectedStudent?.let { viewModel.getStudentAttendanceMap(it.id) } ?: emptyMap()
    }
    val monthFilteredAttendance = remember(stuAttendanceMap, selectedMonthCode) {
        stuAttendanceMap.entries
            .filter { matchesSelectedMonth(it.key) }
            .sortedByDescending { it.key }
    }
    val presentDays = remember(monthFilteredAttendance) {
        monthFilteredAttendance.filter { it.value == AttendanceStatus.PRESENT }
    }
    val absentDays = remember(monthFilteredAttendance) {
        monthFilteredAttendance.filter { it.value == AttendanceStatus.ABSENT }
    }
    val excusedDays = remember(monthFilteredAttendance) {
        monthFilteredAttendance.filter { it.value == AttendanceStatus.EXCUSED }
    }
    val lateDays = remember(monthFilteredAttendance) {
        monthFilteredAttendance.filter { it.value == AttendanceStatus.LATE }
    }
    val stuLeaveRequests = remember(leaveRequests, selectedStudent?.id, selectedMonthCode) {
        val targetId = selectedStudent?.id ?: ""
        if (targetId.isEmpty()) emptyList()
        else leaveRequests.filter { it.studentId == targetId && matchesSelectedMonth(it.leaveDate) }
    }
    val stuGateLogs = remember(selectedStudent?.dailyGateLogs, selectedMonthCode) {
        (selectedStudent?.dailyGateLogs ?: emptyMap()).entries
            .filter { matchesSelectedMonth(it.key) }
            .sortedByDescending { it.key }
    }
    val stuExams = remember(exams, selectedStudent?.gradeClass, selectedStudent?.sectionName, selectedMonthCode) {
        val stu = selectedStudent
        if (stu == null) emptyList()
        else exams.filter {
            ArabicTextNormalizer.matchesClass(it.gradeClass, stu.gradeClass) &&
                (it.sectionName.isBlank() || ArabicTextNormalizer.matchesSection(it.sectionName, stu.sectionName)) &&
                matchesSelectedMonth(it.examDate)
        }
    }
    val stuGrades = remember(grades, selectedStudent?.id, selectedStudent?.gradeClass, schoolConfig) {
        val stuObj = selectedStudent
        if (stuObj == null) {
            emptyList()
        } else {
            val recorded = grades.filter { it.studentId == stuObj.id }
            val configuredSubjects = viewModel.getSubjectsForClass(stuObj.gradeClass, null)
            val allSubNames = (configuredSubjects + recorded.map { it.subjectName })
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { ArabicTextNormalizer.normalizeText(it) }
            allSubNames.map { subName ->
                val found = recorded.firstOrNull {
                    ArabicTextNormalizer.normalizeText(it.subjectName) == ArabicTextNormalizer.normalizeText(subName)
                }
                val dynamicScale = found?.maxScoreScale ?: viewModel.getDefaultMaxScoreForClassAndSubject(stuObj.gradeClass, subName)
                found?.copy(maxScoreScale = dynamicScale) ?: SubjectGrade(
                    id = "temp_${stuObj.id}_$subName",
                    studentId = stuObj.id,
                    studentName = stuObj.studentName,
                    gradeClass = stuObj.gradeClass,
                    subjectName = subName,
                    dailyScore = 0,
                    month1Score = 0,
                    month2Score = 0,
                    midYearScore = 0,
                    finalExamScore = 0,
                    maxScoreScale = dynamicScale,
                    schoolId = schoolConfig.schoolId
                )
            }
        }
    }
    val stuAverage = remember(stuGrades) {
        val withScores = stuGrades.filter {
            it.dailyScore > 0 || it.month1Score > 0 || it.month2Score > 0 || it.midYearScore > 0 || it.finalExamScore > 0
        }
        if (withScores.isEmpty()) 0 else withScores.map { it.normalizedPercentage }.average().toInt()
    }
    val stuBehaviors = remember(dailyBehaviors, selectedStudent?.id, selectedMonthCode) {
        val targetId = selectedStudent?.id ?: ""
        if (targetId.isEmpty()) emptyList()
        else dailyBehaviors.filter { it.studentId == targetId && matchesSelectedMonth(it.date) }
            .sortedByDescending { it.date }
    }
    val stuWalletTxs = remember(selectedStudent?.walletTransactions, selectedMonthCode) {
        (selectedStudent?.walletTransactions ?: emptyList()).filter { tx ->
            if (selectedMonthCode == "ALL") true
            else {
                val datePart = tx.timestamp.take(10)
                matchesSelectedMonth(datePart)
            }
        }
    }

    // Mode Switcher for Admin & Teacher:
    // 0 = السجل الإحصائي العام للصفوف والشعب
    // 1 = السجل التفصيلي الفردي للطالب
    var archiveViewMode by remember(isParentOrStudent) {
        mutableStateOf(if (isParentOrStudent) 1 else 0)
    }
    var selectedGeneralClassFilter by remember { mutableStateOf("ALL") }

    val classStatisticalReports = remember(
        scopedStudents,
        allowedClasses,
        attendance,
        grades,
        leaveRequests,
        selectedMonthCode,
        selectedGeneralClassFilter,
        schoolConfig
    ) {
        val targetClasses = if (selectedGeneralClassFilter == "ALL") {
            allowedClasses
        } else {
            allowedClasses.filter { ArabicTextNormalizer.matchesClass(it, selectedGeneralClassFilter) }
        }
        val reportsList = mutableListOf<ClassComprehensiveStatisticalReport>()
        val requiredSubjectsCache = targetClasses.associateWith { cls ->
            viewModel.getRequiredSubjectsForClass(cls)
        }
        targetClasses.forEach { cls ->
            val secs = viewModel.getAllowedSectionsForClass(cls, currentUser)
            secs.forEach { sec ->
                val classStudents = scopedStudents.filter { stu ->
                    ArabicTextNormalizer.matchesClass(stu.gradeClass, cls) &&
                        ArabicTextNormalizer.matchesSection(stu.sectionName, sec)
                }
                if (classStudents.isNotEmpty() || secs.size == 1) {
                    val activeCount = classStudents.count { it.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE }
                    val suspendedCount = classStudents.count { it.enrollmentStatusEnum == StudentEnrollmentStatus.SUSPENDED_TEMP }
                    val expelledCount = classStudents.count {
                        it.enrollmentStatusEnum == StudentEnrollmentStatus.EXPELLED ||
                            it.enrollmentStatusEnum == StudentEnrollmentStatus.DEREGISTERED
                    }
                    val transferredCount = classStudents.count { it.enrollmentStatusEnum == StudentEnrollmentStatus.TRANSFERRED }

                    var totalPresent = 0
                    var totalAbsent = 0
                    var totalExcused = 0
                    var totalLate = 0
                    var passedCount = 0
                    var repeatingCount = 0
                    var pendingGradesCount = 0
                    val studentAvgs = mutableListOf<Int>()
                    val reqSubjects: List<String> = requiredSubjectsCache[cls] ?: emptyList()

                    classStudents.forEach { stu ->
                        val attMap = viewModel.getStudentAttendanceMap(stu.id)
                            .filter { matchesSelectedMonth(it.key) }
                        totalPresent += attMap.count { it.value == AttendanceStatus.PRESENT }
                        totalAbsent += attMap.count { it.value == AttendanceStatus.ABSENT }
                        totalExcused += attMap.count { it.value == AttendanceStatus.EXCUSED }
                        totalLate += attMap.count { it.value == AttendanceStatus.LATE }

                        val sGrades = grades.filter { it.studentId == stu.id }
                        if (sGrades.isNotEmpty()) {
                            studentAvgs.add(sGrades.map { it.finalAverage }.average().toInt())
                        }
                        val completedReqCount = reqSubjects.count { reqSub ->
                            sGrades.any { g ->
                                ArabicTextNormalizer.normalizeText(g.subjectName) == ArabicTextNormalizer.normalizeText(reqSub) &&
                                    g.isAllExamsCompleted
                            }
                        }
                        val isGradesComplete = reqSubjects.isNotEmpty() &&
                            completedReqCount >= reqSubjects.size &&
                            sGrades.all { it.isAllExamsCompleted }
                        if (!isGradesComplete) {
                            pendingGradesCount++
                        } else {
                            val avg = sGrades.map { it.finalAverage }.average().toInt()
                            val failedSubs = sGrades.count { g -> g.finalAverage < (g.maxScoreScale / 2) }
                            if (avg >= 50 && failedSubs <= 2) passedCount++ else repeatingCount++
                        }
                    }

                    val totalTrackedDays = totalPresent + totalAbsent + totalExcused + totalLate
                    val attRate = if (totalTrackedDays == 0) 100 else (((totalPresent + totalExcused) * 100.0) / totalTrackedDays).toInt().coerceIn(0, 100)
                    val avgGrade = if (studentAvgs.isEmpty()) 0 else studentAvgs.average().toInt()
                    val evaluatedCount = passedCount + repeatingCount
                    val passRate = if (evaluatedCount == 0) 0 else ((passedCount * 100.0) / evaluatedCount).toInt().coerceIn(0, 100)

                    reportsList.add(
                        ClassComprehensiveStatisticalReport(
                            gradeClass = cls,
                            sectionName = sec,
                            totalStudents = classStudents.size,
                            activeStudentsCount = activeCount,
                            suspendedStudentsCount = suspendedCount,
                            expelledStudentsCount = expelledCount,
                            transferredStudentsCount = transferredCount,
                            presentDaysTotal = totalPresent,
                            absentDaysTotal = totalAbsent,
                            excusedDaysTotal = totalExcused,
                            lateDaysTotal = totalLate,
                            attendanceRatePercent = attRate,
                            averageGradePercent = avgGrade,
                            passRatePercent = passRate,
                            passedStudentsCount = passedCount,
                            repeatingStudentsCount = repeatingCount,
                            pendingGradesCount = pendingGradesCount
                        )
                    )
                }
            }
        }
        reportsList
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // Top 3D Hero Header Card & Unclipped Dual Mode Switcher for Admin/Teacher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val archiveHeroStudent = if (isParentOrStudent) selectedStudent else null
                val archiveHeroPersona = remember(
                    archiveHeroStudent?.gender,
                    archiveHeroStudent?.studentName,
                    schoolConfig.schoolGenderType
                ) {
                    resolveSmartAvatarPersona(
                        role = UserRole.STUDENT,
                        gender = archiveHeroStudent?.gender,
                        schoolGenderType = schoolConfig.schoolGenderType,
                        fullName = archiveHeroStudent?.studentName
                    )
                }
                val archiveHeroTodayStatus = remember(archiveHeroStudent, attendance) {
                    if (archiveHeroStudent != null) {
                        viewModel.getStudentStatusForDate(archiveHeroStudent, ArabicCalendarDateHelper.todayIsoDate())
                    } else null
                }
                val archiveHeroStatusSpec = remember(archiveHeroTodayStatus) {
                    resolveDailyStatusBadgeSpec(
                        isParentOrStudent = true,
                        attendanceStatus = archiveHeroTodayStatus,
                        isHolidayToday = viewModel.getHolidayLabelForDate(ArabicCalendarDateHelper.todayIsoDate()) != null
                    )
                }

                ThreeDHeroHeaderCard(
                    title = "السجل الأكاديمي والإحصائي الشامل",
                    subtitle = "تقارير الأداء، المواظبة، والنتائج الشهرية والسنوية للصفوف والطلبة",
                    rightPillText = schoolConfig.academicYear,
                    rightPillIcon = Icons.Filled.FolderSpecial,
                    leftPillText = currentUser?.role?.arabicTitle ?: "إدارة السجل",
                    leftPillIcon = Icons.Filled.VerifiedUser,
                    illustrationType = ThreeDIllustrationType.BOOKS_GRADUATION_CAP,
                    customTrailingContent = {
                        LiveSparkChartHeaderCard()
                    },
                    extraBottomContent = if (archiveHeroStudent != null) {
                        {
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.16f),
                                thickness = 0.8.dp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SmartWelcomeProfileAvatar(
                                    photoSource = archiveHeroStudent.photoBase64,
                                    contentDescription = archiveHeroStudent.fullNameWithFather,
                                    persona = archiveHeroPersona,
                                    statusBadge = archiveHeroStatusSpec,
                                    onClick = { viewModel.navigateToSection(AppSection.STUDENT_PERSONAL_PROFILE) },
                                    avatarSize = 68.dp,
                                    modifier = Modifier.testTag("archive_hero_student_avatar")
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = archiveHeroStudent.fullNameWithFather,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${archiveHeroStudent.gradeClass} • شعبة (${archiveHeroStudent.sectionName})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.90f),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (archiveHeroStudent.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) {
                                                Color.White.copy(alpha = 0.20f)
                                            } else {
                                                DangerRed
                                            },
                                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "القيد: ${archiveHeroStudent.enrollmentStatusEnum.arabicLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFFFDE68A).copy(alpha = 0.22f),
                                            border = BorderStroke(0.8.dp, Color(0xFFFDE68A).copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = "المعدل: ${if (stuGrades.isEmpty()) "بانتظار الرصد" else "$stuAverage%"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFFEF9C3),
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val res = DocumentAndIdExporter.exportComprehensiveStudentArchivePdf(
                                        context = context,
                                        schoolConfig = schoolConfig,
                                        student = archiveHeroStudent,
                                        monthLabel = selectedMonthLabel,
                                        attendanceMap = monthFilteredAttendance.associate { it.key to it.value },
                                        leaveRequests = stuLeaveRequests,
                                        exams = stuExams,
                                        grades = stuGrades,
                                        behaviors = stuBehaviors,
                                        principalName = schoolConfig.principalFullName.ifBlank { "مدير المدرسة" }
                                    )
                                    if (res.isSuccess) {
                                        viewModel.showToastAlert(
                                            "تم تصدير وفتح السجل الشامل للطالب (${archiveHeroStudent.studentName}) بصيغة PDF بنجاح",
                                            isSuccess = true
                                        )
                                    } else {
                                        viewModel.showToastAlert(
                                            "تعذر تصدير السجل الشامل PDF: ${res.exceptionOrNull()?.message}",
                                            isSuccess = false
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("export_comprehensive_student_archive_pdf_btn"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = DeepForestGreen
                                )
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تصدير السجل الشامل (PDF) • $selectedMonthLabel",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else null
                )

                if (!isParentOrStudent) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.25f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Concise Unclipped Dual Mode Switcher: [السجل العام للصفوف] vs [السجل الفردي للطالب]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF0FDF4))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0 to "السجل العام للصفوف",
                                    1 to "السجل الفردي للطالب"
                                ).forEach { (modeIdx, modeTitle) ->
                                    val isSel = archiveViewMode == modeIdx
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { archiveViewMode = modeIdx }
                                            .testTag("archive_mode_tab_$modeIdx"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) DeepEmerald else Color.Transparent,
                                        shadowElevation = if (isSel) 3.dp else 0.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = modeTitle,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSel) Color.White else DeepForestGreen,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            if (isAdmin) {
                                Button(
                                    onClick = { viewModel.buildAnnualPromotionPreviewReport() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("archive_open_annual_promotion_report_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepEmerald,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "الترحيل السنوي وتقرير النجاح العام",
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (archiveViewMode == 1) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(allowedClasses) { cls ->
                                        FilterChip(
                                            selected = selectedClass == cls,
                                            onClick = {
                                                selectedClass = cls
                                                val nextSecs = viewModel.getAllowedSectionsForClass(cls, currentUser)
                                                if (selectedSection !in nextSecs) {
                                                    selectedSection = nextSecs.firstOrNull() ?: "أ"
                                                }
                                            },
                                            label = { Text(cls, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("الشعبة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    allowedSections.forEach { sec ->
                                        FilterChip(
                                            selected = selectedSection == sec,
                                            onClick = { selectedSection = sec },
                                            label = { Text("شعبة $sec", maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = studentSearchQuery,
                                    onValueChange = { studentSearchQuery = it },
                                    placeholder = { Text("بحث سريع باسم الطالب في هذا الصف...") },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = DeepEmerald) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                if (filteredStudentsList.isNotEmpty()) {
                                    Text(
                                        text = "اختر الطالب لعرض سجله الأكاديمي الشامل (${filteredStudentsList.size} طالب):",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(filteredStudentsList, key = { it.id }) { stu ->
                                            val isSel = selectedStudent?.id == stu.id
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { selectedStudentId = stu.id },
                                                label = {
                                                    Text(
                                                        text = stu.fullNameWithFather,
                                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (isSel) Icons.Filled.CheckCircle else Icons.Filled.Person,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!isParentOrStudent && archiveViewMode == 0) {
            // =========================================================================
            // MODE 0: السجل الإحصائي العام للصفوف والشعب (General Class & Section Archive)
            // =========================================================================
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تصفية التقارير الإحصائية حسب الفترة الزمنية والصف الدراسي:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepForestGreen
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(academicMonths) { (code, label) ->
                                val isSel = selectedMonthCode == code
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedMonthCode = code },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedGeneralClassFilter == "ALL",
                                    onClick = { selectedGeneralClassFilter = "ALL" },
                                    label = { Text("جميع الصفوف المسجلة (${allowedClasses.size})", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                )
                            }
                            items(allowedClasses) { cls ->
                                FilterChip(
                                    selected = selectedGeneralClassFilter == cls,
                                    onClick = { selectedGeneralClassFilter = cls },
                                    label = { Text(cls, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        val totalAllStudents = classStatisticalReports.sumOf { it.totalStudents }
                        val avgAttRate = if (classStatisticalReports.isEmpty()) 100 else classStatisticalReports.map { it.attendanceRatePercent }.average().toInt()
                        val avgGradeAll = if (classStatisticalReports.isEmpty()) 0 else classStatisticalReports.map { it.averageGradePercent }.average().toInt()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("الشعب المشمولة", "${classStatisticalReports.size} شعبة", DeepEmerald),
                                Triple("إجمالي الطلبة", "$totalAllStudents طالب", InfoBlue),
                                Triple("معدل المواظبة", "$avgAttRate%", SuccessGreen),
                                Triple("متوسط الدرجات", "$avgGradeAll%", DeepForestGreen)
                            ).forEach { (lbl, valTxt, col) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = col.copy(alpha = 0.10f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, col.copy(alpha = 0.32f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = valTxt,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = col,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepForestGreen,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val res = DocumentAndIdExporter.exportClassComprehensiveStatisticalReportPdf(
                                    context = context,
                                    schoolConfig = schoolConfig,
                                    reports = classStatisticalReports,
                                    periodLabel = selectedMonthLabel,
                                    principalName = viewModel.resolvePrincipalDisplayName()
                                )
                                if (res.isSuccess) {
                                    viewModel.showToastAlert(
                                        "تم تصدير وفتح السجل الإحصائي العام للصفوف والشعب بصيغة PDF بنجاح",
                                        isSuccess = true
                                    )
                                } else {
                                    viewModel.showToastAlert(
                                        "تعذر تصدير التقرير الإحصائي: ${res.exceptionOrNull()?.message}",
                                        isSuccess = false
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_general_class_statistical_pdf_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepEmerald,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "طباعة / تصدير السجل الإحصائي العام للصفوف والشعب (PDF)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            items(classStatisticalReports, key = { "${it.gradeClass}_${it.sectionName}" }) { rep ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.28f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الصف: ${rep.gradeClass} — شعبة (${rep.sectionName})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                Text(
                                    text = "إجمالي الطلبة: ${rep.totalStudents} • مستمر بالدوام: ${rep.activeStudentsCount} • الفترة: $selectedMonthLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            NoWrapBadge(
                                text = "المواظبة: ${rep.attendanceRatePercent}%",
                                icon = Icons.Filled.FactCheck,
                                containerColor = DeepEmerald,
                                contentColor = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("أيام الحضور", "${rep.presentDaysTotal}", SuccessGreen),
                                Triple("أيام الغياب", "${rep.absentDaysTotal}", DangerRed),
                                Triple("الإجازات", "${rep.excusedDaysTotal}", InfoBlue),
                                Triple("معدل الصف", if (rep.averageGradePercent > 0) "${rep.averageGradePercent}%" else "بانتظار الرصد", DeepEmerald)
                            ).forEach { (lbl, valTxt, col) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = col.copy(alpha = 0.09f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, col.copy(alpha = 0.30f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = valTxt,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = col,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepForestGreen,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF0FDF4),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "نتائج الصف والقرارات الإدارية: ناجح مكتمل (${rep.passedStudentsCount}) • معيد (${rep.repeatingStudentsCount}) • بانتظار استكمال الدرجات (${rep.pendingGradesCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                if (rep.suspendedStudentsCount > 0 || rep.expelledStudentsCount > 0 || rep.transferredStudentsCount > 0) {
                                    Text(
                                        text = "حالات القيد الإدارية: مفصول مؤقتاً (${rep.suspendedStudentsCount}) • مرقن قيده/مفصول (${rep.expelledStudentsCount}) • منقول (${rep.transferredStudentsCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DangerRed
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    selectedClass = rep.gradeClass
                                    selectedSection = rep.sectionName
                                    archiveViewMode = 1
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald)
                            ) {
                                Icon(Icons.Filled.Groups, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "استعراض سجلات طلاب الصف",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                            }
                            Button(
                                onClick = {
                                    val res = DocumentAndIdExporter.exportClassComprehensiveStatisticalReportPdf(
                                        context = context,
                                        schoolConfig = schoolConfig,
                                        reports = listOf(rep),
                                        periodLabel = "${rep.gradeClass} (${rep.sectionName}) - $selectedMonthLabel",
                                        principalName = viewModel.resolvePrincipalDisplayName()
                                    )
                                    if (res.isSuccess) {
                                        viewModel.showToastAlert("تم تصدير تقرير الصف (${rep.gradeClass} - ${rep.sectionName}) بصيغة PDF", isSuccess = true)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = Color.White)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تقرير PDF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        } else if (selectedStudent == null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا يوجد طالب محدد ضمن هذا الصف حالياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            val stu = selectedStudent

            // For Admin/Teacher viewing an individual student: sleek crisp white summary card (zero duplicate green banner)
            if (!isParentOrStudent) {
                item {
                    val adminStuPersona = remember(stu.gender, stu.studentName, schoolConfig.schoolGenderType) {
                        resolveSmartAvatarPersona(
                            role = UserRole.STUDENT,
                            gender = stu.gender,
                            schoolGenderType = schoolConfig.schoolGenderType,
                            fullName = stu.studentName
                        )
                    }
                    val adminStuTodayStatus = remember(stu, attendance) {
                        viewModel.getStudentStatusForDate(stu, ArabicCalendarDateHelper.todayIsoDate())
                    }
                    val adminStuStatusSpec = remember(adminStuTodayStatus) {
                        resolveDailyStatusBadgeSpec(
                            isParentOrStudent = true,
                            attendanceStatus = adminStuTodayStatus,
                            isHolidayToday = viewModel.getHolidayLabelForDate(ArabicCalendarDateHelper.todayIsoDate()) != null
                        )
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.28f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SmartWelcomeProfileAvatar(
                                    photoSource = stu.photoBase64,
                                    contentDescription = stu.fullNameWithFather,
                                    persona = adminStuPersona,
                                    statusBadge = adminStuStatusSpec,
                                    onClick = {
                                        if (isAdmin) {
                                            showEnrollmentDecisionModalForStudent = stu
                                        }
                                    },
                                    avatarSize = 68.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = stu.fullNameWithFather,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen
                                    )
                                    Text(
                                        text = "الصف: ${stu.gradeClass} • شعبة (${stu.sectionName}) • ${viewModel.formatAcademicYearAscending(schoolConfig.academicYear).second}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMutedGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                if (isAdmin) {
                                                    showEnrollmentDecisionModalForStudent = stu
                                                }
                                            },
                                            enabled = isAdmin,
                                            shape = RoundedCornerShape(50),
                                            color = if (stu.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) {
                                                Color(0xFFECFDF5)
                                            } else {
                                                Color(0xFFFEF2F2)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (stu.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) DeepEmerald.copy(alpha = 0.35f) else DangerRed.copy(alpha = 0.40f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Gavel,
                                                    contentDescription = null,
                                                    tint = if (stu.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) DeepEmerald else DangerRed,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "حالة القيد: ${stu.enrollmentStatusEnum.arabicLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (stu.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) DeepEmerald else DangerRed,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFFFFFBEB),
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.50f))
                                        ) {
                                            Text(
                                                text = "المعدل العام: ${if (stuGrades.isEmpty()) "بانتظار الرصد" else "$stuAverage%"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF92400E),
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val res = DocumentAndIdExporter.exportComprehensiveStudentArchivePdf(
                                        context = context,
                                        schoolConfig = schoolConfig,
                                        student = stu,
                                        monthLabel = selectedMonthLabel,
                                        attendanceMap = monthFilteredAttendance.associate { it.key to it.value },
                                        leaveRequests = stuLeaveRequests,
                                        exams = stuExams,
                                        grades = stuGrades,
                                        behaviors = stuBehaviors,
                                        principalName = schoolConfig.principalFullName.ifBlank { "مدير المدرسة" }
                                    )
                                    if (res.isSuccess) {
                                        viewModel.showToastAlert(
                                            "تم تصدير وفتح السجل الشامل للطالب (${stu.studentName}) بصيغة PDF بنجاح",
                                            isSuccess = true
                                        )
                                    } else {
                                        viewModel.showToastAlert(
                                            "تعذر تصدير السجل الشامل PDF: ${res.exceptionOrNull()?.message}",
                                            isSuccess = false
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("export_comprehensive_student_archive_pdf_btn"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepEmerald,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = GoldFoil, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تصدير السجل الشامل (PDF) • $selectedMonthLabel",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Card: ملف حالة القيد والقرارات الإدارية للطالب (Enrollment Status & Administrative Decisions Panel)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(
                        1.2.dp,
                        if (stu.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) DeepEmerald.copy(alpha = 0.28f) else DangerRed.copy(alpha = 0.45f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isActiveEnrollment = stu.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActiveEnrollment) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActiveEnrollment) DeepEmerald.copy(alpha = 0.25f) else DangerRed.copy(alpha = 0.30f)
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Gavel,
                                        contentDescription = null,
                                        tint = if (isActiveEnrollment) DeepEmerald else DangerRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "ملف حالة القيد والقرارات الإدارية",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                Text(
                                    text = "توثيق حالة الدوام والقرارات الإدارية والنقل المدرسي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedGreen
                                )
                            }
                            NoWrapBadge(
                                text = stu.enrollmentStatusEnum.arabicLabel,
                                icon = Icons.Filled.VerifiedUser,
                                containerColor = if (isActiveEnrollment) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                                contentColor = if (isActiveEnrollment) DeepEmerald else DangerRed
                            )
                        }

                        // Decision details box with sleek thin emerald side accent border
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActiveEnrollment) Color(0xFFF4FBF8) else Color(0xFFFEF2F2),
                            border = BorderStroke(
                                0.8.dp,
                                if (isActiveEnrollment) DeepEmerald.copy(alpha = 0.20f) else DangerRed.copy(alpha = 0.28f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(if (isActiveEnrollment) DeepEmerald else DangerRed)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "تفاصيل القرار الإداري وحالة القيد الحالية",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isActiveEnrollment) DeepEmerald else DangerRed
                                    )
                                    Text(
                                        text = formatCleanDate(stu.getDetailedEnrollmentSummaryText()),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DeepForestGreen,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }

                        if (stu.enrollmentHistory.isNotEmpty()) {
                            Text(
                                text = "سجل القرارات الإدارية السابقة (${stu.enrollmentHistory.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                stu.enrollmentHistory.forEach { hist ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.20f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = hist.status.arabicLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = DeepEmerald
                                                )
                                                Text(
                                                    text = formatCleanDate(hist.decisionDate),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMutedGreen
                                                )
                                            }
                                            if (hist.reason.isNotBlank()) {
                                                Text(
                                                    text = "السبب: ${hist.reason}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = DeepForestGreen
                                                )
                                            }
                                            if (hist.suspensionStartDate.isNotBlank() || hist.suspensionEndDate.isNotBlank()) {
                                                Text(
                                                    text = "الفترة: من ${formatCleanDate(hist.suspensionStartDate).ifBlank { "—" }} إلى ${formatCleanDate(hist.suspensionEndDate).ifBlank { "—" }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DeepEmerald
                                                )
                                            }
                                            if (hist.transferSchoolName.isNotBlank()) {
                                                Text(
                                                    text = "المدرسة المنقول إليها: ${hist.transferSchoolName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DeepEmerald
                                                )
                                            }
                                            if (hist.orderNumber.isNotBlank()) {
                                                Text(
                                                    text = "رقم الأمر الإداري: ${hist.orderNumber}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMutedGreen
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isAdmin) {
                            Button(
                                onClick = { showEnrollmentDecisionModalForStudent = stu },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("archive_open_enrollment_decision_modal_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepEmerald,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Gavel,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "اتخاذ قرار إداري / تعديل حالة قيد الطالب (فصل / ترقين قيد / نقل)",
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Monthly Indexing Selector Row (الشهر بشهره)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "الفهرسة الشهرية للأرشيف (اختر الشهر لعرض تفاصيله الدقيقة أو السنة كاملة):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepForestGreen
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(academicMonths) { (code, label) ->
                                val isSel = selectedMonthCode == code
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedMonthCode = code },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Section 1: Attendance, Gate Timestamps, Absences & Leaves for Selected Month
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.HowToReg, contentDescription = null, tint = DeepEmerald)
                            Text(
                                text = "1. سجل الحضور والغياب والإجازات وحركة البوابة ($selectedMonthLabel)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("الحضور", "${presentDays.size} يوم", SuccessGreen),
                                Triple("الغياب", "${absentDays.size} يوم", DangerRed),
                                Triple("الإجازات", "${excusedDays.size} يوم", InfoBlue),
                                Triple("التأخر", "${lateDays.size} يوم", WarningAmber)
                            ).forEach { (lbl, valTxt, col) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = col.copy(alpha = 0.10f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, col.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = valTxt,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = col
                                        )
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepForestGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (absentDays.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DangerRed.copy(alpha = 0.07f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "تواريخ أيام الغياب المسجلة (${absentDays.size}):",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DangerRed
                                    )
                                    Text(
                                        text = absentDays.joinToString(" • ") { formatCleanDate(it.key) },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                            }
                        }

                        if (stuLeaveRequests.isNotEmpty()) {
                            Text(
                                text = "تفاصيل الإجازات وأسبابها (${stuLeaveRequests.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            stuLeaveRequests.forEach { req ->
                                val leaveBgColor = when (req.status) {
                                    LeaveRequestStatus.APPROVED -> Color(0xFFECFDF5)
                                    LeaveRequestStatus.REJECTED -> Color(0xFFFEF2F2)
                                    LeaveRequestStatus.PENDING -> Color(0xFFFFFBEB)
                                }
                                val leaveBorderColor = when (req.status) {
                                    LeaveRequestStatus.APPROVED -> Color(0xFF10B981).copy(alpha = 0.35f)
                                    LeaveRequestStatus.REJECTED -> Color(0xFFEF4444).copy(alpha = 0.35f)
                                    LeaveRequestStatus.PENDING -> Color(0xFFF59E0B).copy(alpha = 0.40f)
                                }
                                val leaveContentColor = when (req.status) {
                                    LeaveRequestStatus.APPROVED -> Color(0xFF059669)
                                    LeaveRequestStatus.REJECTED -> Color(0xFFDC2626)
                                    LeaveRequestStatus.PENDING -> Color(0xFFD97706)
                                }
                                val leaveIcon = when (req.status) {
                                    LeaveRequestStatus.APPROVED -> Icons.Filled.CheckCircle
                                    LeaveRequestStatus.REJECTED -> Icons.Filled.Cancel
                                    LeaveRequestStatus.PENDING -> Icons.Filled.HourglassTop
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFFAFAFA),
                                    border = BorderStroke(1.dp, leaveBorderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(11.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "${req.leaveType.arabicLabel} • ${formatCleanDate(req.leaveDate)} (${req.durationDays} يوم)",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            Text(
                                                text = "السبب: ${req.reason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMutedGreen
                                            )
                                        }
                                        NoWrapBadge(
                                            text = req.status.arabicLabel,
                                            icon = leaveIcon,
                                            containerColor = leaveBgColor,
                                            contentColor = leaveContentColor
                                        )
                                    }
                                }
                            }
                        }

                        if (stuGateLogs.isNotEmpty()) {
                            Text(
                                text = "توقيتات الدخول والمغادرة عبر البوابة الذكية (${stuGateLogs.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            stuGateLogs.take(15).forEach { (dateKey, log) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatCleanDate(dateKey),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeepForestGreen
                                        )
                                        Text(
                                            text = "دخول: ${log.checkInTime.ifBlank { "—" }} | مغادرة: ${log.checkOutTime.ifBlank { "—" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Exams & Grades Log
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Assessment, contentDescription = null, tint = DeepEmerald)
                            Text(
                                text = "2. سجل الامتحانات والدرجات والتقييمات (${stuGrades.size} مادة)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                        }

                        if (stuExams.isNotEmpty()) {
                            Text(
                                text = "الامتحانات المجدولة خلال الفترة (${stuExams.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepEmerald
                            )
                            stuExams.forEach { ex ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF0FDF4),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${ex.subjectName} (${ex.examType})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            if (ex.topicsIncluded.isNotBlank()) {
                                                Text(
                                                    text = "المادة الداخلة: ${ex.topicsIncluded}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMutedGreen
                                                )
                                            }
                                        }
                                        val cleanExamIso = formatCleanDate(ArabicTextNormalizer.normalizeDateIso(ex.examDate.trim()))
                                        val dynamicExamMax = viewModel.getDefaultMaxScoreForClassAndSubject(ex.gradeClass, ex.subjectName)
                                        Text(
                                            text = "$cleanExamIso • الدرجة من $dynamicExamMax",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeepEmerald
                                        )
                                    }
                                }
                            }
                        }

                        if (stuGrades.isEmpty()) {
                            Text(
                                text = "لم يتم رصد درجات للمواد الدراسية لهذا الطالب بعد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMutedGreen
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                stuGrades.forEach { gr ->
                                    val minPassForScale = if (gr.maxScoreScale <= 10) 5 else 50
                                    val isPassingAvg = gr.finalAverage >= minPassForScale
                                    val hasAnyScore = gr.finalAverage > 0 || gr.month1 > 0 || gr.month2 > 0 ||
                                        gr.midYear > 0 || gr.month3 > 0 || gr.month4 > 0 || gr.finalExam > 0
                                    val progressFraction = if (gr.maxScoreScale > 0) {
                                        (gr.finalAverage.toFloat() / gr.maxScoreScale.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    val accentTint = when {
                                        !hasAnyScore -> Color(0xFF64748B)
                                        isPassingAvg -> Color(0xFF059669)
                                        else -> Color(0xFFDC2626)
                                    }
                                    val pillBg = when {
                                        !hasAnyScore -> Color(0xFFF1F5F9)
                                        isPassingAvg -> Color(0xFFECFDF5)
                                        else -> Color(0xFFFEF2F2)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f)),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            // Top Row: Subject Name on Right + Unclipped Average Capsule on Left
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = gr.subjectName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = DeepForestGreen,
                                                        maxLines = 2
                                                    )
                                                    Text(
                                                        text = "الدرجة العظمى: ${gr.maxScoreScale}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMutedGreen
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = pillBg,
                                                    border = BorderStroke(1.dp, accentTint.copy(alpha = 0.35f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Grade,
                                                            contentDescription = null,
                                                            tint = accentTint,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "${gr.finalAverage} / ${gr.maxScoreScale} • ${gr.evaluationText}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = accentTint,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }

                                            // Thin Horizontal Progress Bar
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color(0xFFE2E8F0))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(progressFraction)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(50))
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                colors = if (isPassingAvg) {
                                                                    listOf(Color(0xFF059669), Color(0xFF34D399))
                                                                } else {
                                                                    listOf(Color(0xFFDC2626), Color(0xFFF87171))
                                                                }
                                                            )
                                                        )
                                                )
                                            }

                                            // Organized 2x3 Academic Exam Scores Grid (6 Equal Soft Mint-Gray Cells)
                                            val row1Cells = listOf(
                                                "الشهر 1" to gr.month1,
                                                "الشهر 2" to gr.month2,
                                                "نصف السنة" to gr.midYear
                                            )
                                            val row2Cells = listOf(
                                                "الشهر 3" to gr.month3,
                                                "الشهر 4" to gr.month4,
                                                "النهائي" to gr.finalExam
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                listOf(row1Cells, row2Cells).forEach { gridRow ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        gridRow.forEach { (examLabel, examScore) ->
                                                            Surface(
                                                                modifier = Modifier.weight(1f),
                                                                shape = RoundedCornerShape(10.dp),
                                                                color = Color(0xFFF3F8F6),
                                                                border = BorderStroke(0.8.dp, Color(0xFFD1EAE0))
                                                            ) {
                                                                Column(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    Text(
                                                                        text = examLabel,
                                                                        fontSize = 10.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = Color(0xFF475569),
                                                                        maxLines = 1,
                                                                        softWrap = false
                                                                    )
                                                                    Text(
                                                                        text = "$examScore",
                                                                        fontSize = 15.sp,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        color = if (examScore > 0) DeepForestGreen else Color(0xFF64748B),
                                                                        maxLines = 1
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Daily Behavior & Classroom Follow-Up Log
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(ClipboardCheckVectorIcon, contentDescription = null, tint = DeepEmerald)
                            Text(
                                text = "3. دفتر المتابعة اليومي والسلوك الصفي والملاحظات (${stuBehaviors.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                        }

                        if (stuBehaviors.isEmpty()) {
                            Text(
                                text = "لا توجد ملاحظات سلوكية أو تربوية مسجلة في هذه الفترة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMutedGreen
                            )
                        } else {
                            stuBehaviors.forEach { beh ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF0FDF4),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${beh.behaviorType.arabicTitle} • ${beh.subjectName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            Text(
                                                text = formatCleanDate(beh.date),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepEmerald
                                            )
                                        }
                                        if (beh.note.isNotBlank()) {
                                            Text(
                                                text = beh.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF1E293B),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (beh.teacherName.isNotBlank()) {
                                            Text(
                                                text = "بواسطة: ${beh.teacherName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMutedGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 4: Canteen Wallet Transactions & Archived Yearly Promotion Summaries
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = DeepEmerald)
                            Text(
                                text = "4. حركات محفظة الحانوت والأرشيف السنوي للسنوات السابقة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                        }

                        Text(
                            text = "الرصيد الحالي للمحفظة: ${"%,d".format(java.util.Locale.US, stu.walletBalance)} د.ع • عدد الحركات في الفترة: ${stuWalletTxs.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = DeepEmerald
                        )

                        stuWalletTxs.take(10).forEach { tx ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF8FAFC),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.18f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${tx.type.arabicLabel}: ${"%,d".format(java.util.Locale.US, tx.amount)} د.ع",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeepForestGreen
                                        )
                                        Text(
                                            text = "${tx.note} • ${tx.timestamp}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMutedGreen
                                        )
                                    }
                                    Text(
                                        text = "الرصيد: ${"%,d".format(java.util.Locale.US, tx.balanceAfter)} د.ع",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepEmerald
                                    )
                                }
                            }
                        }

                        if (stu.archivedYearlySummaries.isNotEmpty()) {
                            HorizontalDivider(color = DeepEmerald.copy(alpha = 0.18f))
                            Text(
                                text = "الأرشيف السنوي للأعوام الدراسية السابقة (${stu.archivedYearlySummaries.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            stu.archivedYearlySummaries.forEach { arch ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFECFDF5),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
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
                                            Text(
                                                text = "العام الدراسي: ${arch.academicYear} • ${arch.gradeClass} (${arch.sectionName})",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            NoWrapBadge(
                                                text = arch.resultStatus,
                                                icon = Icons.Filled.Verified,
                                                containerColor = DeepEmerald,
                                                contentColor = Color.White
                                            )
                                        }
                                        Text(
                                            text = "المعدل النهائي: ${arch.finalAverage}% • الحضور: ${arch.totalPresentDays} يوم • الغياب: ${arch.totalAbsentDays} يوم • الإجازات: ${arch.totalExcusedDays} يوم",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepEmerald
                                        )
                                        if (arch.promotedToGrade.isNotBlank()) {
                                            Text(
                                                text = "تم الترحيل إلى: ${arch.promotedToGrade} بتاريخ ${arch.archivedAt}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMutedGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    showEnrollmentDecisionModalForStudent?.let { targetStudent ->
        val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }
        StudentEnrollmentStatusModalDialog(
            student = targetStudent,
            todayIso = todayIso,
            toastAlert = toastAlert,
            onSaveStatus = { status, reason, suspFrom, suspTo ->
                viewModel.requireOnlineAndExecute {
                    viewModel.updateStudentEnrollmentStatus(
                        studentId = targetStudent.id,
                        newStatus = status,
                        reason = reason,
                        suspensionFromDate = suspFrom,
                        suspensionToDate = suspTo
                    )
                    showEnrollmentDecisionModalForStudent = null
                }
            },
            onSaveFullDecision = { status, reason, suspFrom, suspTo, decisionDate, orderNum, transferSchool ->
                viewModel.requireOnlineAndExecute {
                    viewModel.updateStudentEnrollmentStatus(
                        studentId = targetStudent.id,
                        newStatus = status,
                        reason = reason,
                        suspensionFromDate = suspFrom,
                        suspensionToDate = suspTo,
                        decisionDate = decisionDate,
                        orderNumber = orderNum,
                        transferredToSchoolName = transferSchool
                    )
                    showEnrollmentDecisionModalForStudent = null
                }
            },
            onDismiss = { showEnrollmentDecisionModalForStudent = null }
        )
    }

    latestAnnualPromotionReport?.let { report ->
        AnnualPromotionReportModalDialog(
            report = report,
            schoolConfig = schoolConfig,
            toastAlert = toastAlert,
            onExecutePromotion = { nextYear ->
                viewModel.requireOnlineAndExecute {
                    viewModel.executeAnnualPromotionAndGenerateReport(nextYear)
                }
            },
            onManualOverrideStudent = { stuId, newGrade, newSec, newStat ->
                viewModel.requireOnlineAndExecute {
                    viewModel.manualUpdateStudentClassAndStatus(
                        studentId = stuId,
                        newGradeClass = newGrade,
                        newSectionName = newSec,
                        newStatus = newStat
                    )
                }
            },
            onEditStudent = { stuId ->
                selectedStudentId = stuId
                viewModel.dismissAnnualPromotionReportModal()
            },
            onExportPdf = {
                val res = DocumentAndIdExporter.exportAnnualPromotionReportPdf(
                    context = context,
                    schoolConfig = schoolConfig,
                    report = report,
                    principalName = viewModel.resolvePrincipalDisplayName()
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert("تم تصدير وفتح تقرير الترحيل السنوي بصيغة PDF بنجاح", isSuccess = true)
                } else {
                    viewModel.showToastAlert("تعذر تصدير التقرير: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onDismiss = { viewModel.dismissAnnualPromotionReportModal() }
        )
    }
}

private enum class LiveRadarDrillFilter(val arabicTitle: String) {
    ALL("الكل"),
    INSIDE_NOW("متواجدون بالمدرسة"),
    CHECKED_IN("سجلوا الدخول"),
    CHECKED_OUT("غادروا المدرسة"),
    PRESENT("الحاضرون"),
    ABSENT("الغائبون"),
    EXCUSED("المجازون"),
    UNRECORDED("بانتظار الرصد"),
    LATE("المتأخرون")
}

private data class LiveClassroomCardSummary(
    val gradeClass: String,
    val sectionName: String,
    val students: List<StudentRecord>,
    val presentCount: Int,
    val absentCount: Int,
    val excusedCount: Int,
    val unrecordedCount: Int,
    val lateCount: Int,
    val checkedInCount: Int,
    val checkedOutCount: Int,
    val insideNowCount: Int
)

private data class LiveRadarDrillTarget(
    val title: String,
    val gradeClassFilter: String? = null,
    val sectionFilter: String? = null,
    val initialFilter: LiveRadarDrillFilter = LiveRadarDrillFilter.ALL
)

/**
 * موجز الدوام وحركة البوابة اليومية
 * - 1) إحصائية اليوم لحضور الطلبة وحركة بوابة المدرسة
 * - 2) شبكة بطاقات الصفوف والشعب
 * - 3) كشف الأسماء التفصيلي الفوري عند الضغط
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LiveOperationsRadarScreen(
    viewModel: SchoolViewModel
) {
    val context = LocalContext.current
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val leaveRequests by viewModel.leaveRequests.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()

    val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    var selectedClassFilter by remember { mutableStateOf("ALL") }
    var drillTarget by remember { mutableStateOf<LiveRadarDrillTarget?>(null) }
    val selectedDateHolidayLabel = remember(holidaysConfig, selectedDateIso) {
        viewModel.getHolidayLabelForDate(selectedDateIso)
    }
    val radarSchoolCode = remember(schoolConfig.schoolId) {
        schoolConfig.schoolId.ifBlank { "default_school" }
    }
    val unifiedShiftSchedule by StaffAttendanceCloudStore.shiftScheduleState.collectAsState()
    LaunchedEffect(radarSchoolCode) {
        StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, radarSchoolCode)
        while (true) {
            delay(20_000L)
            StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, radarSchoolCode)
        }
    }
    val effectiveRadarHolidayLabel = remember(selectedDateHolidayLabel, unifiedShiftSchedule, selectedDateIso) {
        when {
            selectedDateHolidayLabel != null -> selectedDateHolidayLabel
            unifiedShiftSchedule.isConfigured && StaffAttendanceDateUtils.isWeekend(selectedDateIso, unifiedShiftSchedule.weekendDays) ->
                "عطلة أسبوعية معتمدة"
            else -> null
        }
    }
    val isHolidayToday = effectiveRadarHolidayLabel != null
    val isAdminRole = currentUser?.role == UserRole.ADMIN

    val isTeacher = currentUser?.role == UserRole.TEACHER
    val allowedClasses = remember(schoolConfig, currentUser, students) {
        viewModel.getAllowedClassesForUser(currentUser)
    }
    val activeScopedStudents = remember(students, currentUser) {
        viewModel.getScopedStudentsForUser(currentUser).filter { it.isActive }
    }

    fun isStudentPresentOnDate(stu: StudentRecord, dateIso: String): AttendanceStatus {
        return viewModel.getStudentStatusForDate(stu, dateIso)
    }

    fun isStudentCheckedIn(stu: StudentRecord, dateIso: String): Boolean {
        val log = stu.getGateLogForDate(dateIso)
        return log != null && log.checkInTime.isNotBlank()
    }

    fun isStudentCheckedOut(stu: StudentRecord, dateIso: String): Boolean {
        val log = stu.getGateLogForDate(dateIso)
        return log != null && log.isDeparted
    }

    fun isStudentInsideNow(stu: StudentRecord, dateIso: String): Boolean {
        val log = stu.getGateLogForDate(dateIso)
        return log != null && log.checkInTime.isNotBlank() && log.checkOutTime.isBlank()
    }

    val totalStudentsCount = activeScopedStudents.size
    val presentTodayCount = remember(activeScopedStudents, attendance, selectedDateIso, holidaysConfig) {
        activeScopedStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.PRESENT }
    }
    val absentTodayCount = remember(activeScopedStudents, attendance, selectedDateIso, holidaysConfig) {
        activeScopedStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.ABSENT }
    }
    val excusedTodayCount = remember(activeScopedStudents, attendance, selectedDateIso, holidaysConfig) {
        activeScopedStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.EXCUSED }
    }
    val unrecordedTodayCount = remember(activeScopedStudents, attendance, selectedDateIso, holidaysConfig) {
        activeScopedStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.UNRECORDED }
    }
    val checkedInTodayCount = remember(activeScopedStudents, selectedDateIso) {
        activeScopedStudents.count { isStudentCheckedIn(it, selectedDateIso) }
    }
    val checkedOutTodayCount = remember(activeScopedStudents, selectedDateIso) {
        activeScopedStudents.count { isStudentCheckedOut(it, selectedDateIso) }
    }
    val insideNowTodayCount = remember(activeScopedStudents, selectedDateIso) {
        activeScopedStudents.count { isStudentInsideNow(it, selectedDateIso) }
    }

    val classroomCards = remember(
        activeScopedStudents,
        allowedClasses,
        selectedClassFilter,
        attendance,
        selectedDateIso,
        holidaysConfig
    ) {
        val targetClasses = if (selectedClassFilter == "ALL") {
            allowedClasses
        } else {
            allowedClasses.filter { ArabicTextNormalizer.matchesClass(it, selectedClassFilter) }
        }
        val list = mutableListOf<LiveClassroomCardSummary>()
        targetClasses.forEach { cls ->
            val secs = viewModel.getAllowedSectionsForClass(cls, currentUser)
            secs.forEach { sec ->
                val classStudents = activeScopedStudents.filter { stu ->
                    ArabicTextNormalizer.matchesClass(stu.gradeClass, cls) &&
                        ArabicTextNormalizer.matchesSection(stu.sectionName, sec)
                }
                if (classStudents.isNotEmpty() || secs.size == 1) {
                    list.add(
                        LiveClassroomCardSummary(
                            gradeClass = cls,
                            sectionName = sec,
                            students = classStudents,
                            presentCount = classStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.PRESENT },
                            absentCount = classStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.ABSENT },
                            excusedCount = classStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.EXCUSED },
                            unrecordedCount = classStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.UNRECORDED },
                            lateCount = classStudents.count { isStudentPresentOnDate(it, selectedDateIso) == AttendanceStatus.LATE },
                            checkedInCount = classStudents.count { isStudentCheckedIn(it, selectedDateIso) },
                            checkedOutCount = classStudents.count { isStudentCheckedOut(it, selectedDateIso) },
                            insideNowCount = classStudents.count { isStudentInsideNow(it, selectedDateIso) }
                        )
                    )
                }
            }
        }
        list
    }

    val formattedSelectedDate = remember(selectedDateIso) { formatCleanDate(selectedDateIso) }
    val presentRatePercent = remember(presentTodayCount, totalStudentsCount) {
        if (totalStudentsCount > 0) ((presentTodayCount * 100f) / totalStudentsCount).toInt().coerceIn(0, 100) else 0
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // 0) الترويسة الزمردية الموحّدة لموجز الدوام اليومي مع مؤشّر الحضور الزجاجي الحي
        item {
            val radarHeroSubtitle = when {
                isHolidayToday -> "عطلة رسمية • $formattedSelectedDate"
                unifiedShiftSchedule.isConfigured -> {
                    val range12h = StaffAttendanceDateUtils.formatShiftRangeArabic12h(
                        unifiedShiftSchedule.shiftStart,
                        unifiedShiftSchedule.shiftEnd
                    )
                    "دوام ${unifiedShiftSchedule.resolvedShiftType.arabicLabel} ($range12h) • $formattedSelectedDate"
                }
                else -> "إحصائية الحضور وحركة البوابة والصفوف • $formattedSelectedDate"
            }
            ThreeDHeroHeaderCard(
                title = "موجز الدوام اليومي",
                subtitle = radarHeroSubtitle,
                rightPillText = "الحاضرون: $presentTodayCount / $totalStudentsCount",
                rightPillIcon = Icons.Filled.HowToReg,
                leftPillText = "المتواجدون الآن: $insideNowTodayCount",
                leftPillIcon = Icons.Filled.QrCodeScanner,
                customTrailingContent = {
                    LiveAttendancePulseHeaderWidget(
                        presentPercent = presentRatePercent,
                        isHoliday = isHolidayToday
                    )
                }
            )
        }

        // 0.5) بطاقة إعدادات الدوام المدرسي الموحّدة في موجز الدوام اليومي (متزامنة لحظياً مع Firebase)
        item {
            UnifiedWeeklyShiftGlassBanner(
                shiftSchedule = unifiedShiftSchedule,
                isHolidayToday = isHolidayToday,
                holidayLabel = effectiveRadarHolidayLabel,
                showAbsenceGraceSummary = true,
                onAdminEditShiftClick = if (isAdminRole) {
                    { viewModel.navigateToSection(AppSection.STAFF_ATTENDANCE_ADMIN) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                testTag = "live_radar_unified_shift_banner"
            )
        }

        // 1) بطاقة الإحصائيات التفصيلية وحركة بوابة المدرسة اليومية
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.28f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isHolidayToday) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_radar_holiday_lock_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFEF2F2),
                            border = androidx.compose.foundation.BorderStroke(1.4.dp, DangerRed.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "نظام البوابة ومسح الباركود مغلق اليوم (${effectiveRadarHolidayLabel ?: "عطلة رسمية / أسبوعية"}) — لا يمكن تسجيل دخول أو مغادرة",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DangerRed
                                )
                            }
                        }
                    }

                    // عنوان منظم لقسم الإحصائيات
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFD1FAE5),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Assessment,
                                        contentDescription = null,
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "إحصائية الحضور والغياب اليوم",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFF0FDF4),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "اضغط لعرض الأسماء",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepEmerald,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // شبكة بطاقات الإحصائيات المنظمة (الصف الأول: الإجمالي | الحاضرون | الغائبون — الصف الثاني: المجازون | بانتظار الرصد)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("الإجمالي", "$totalStudentsCount", DeepEmerald to LiveRadarDrillFilter.ALL),
                                Triple("الحاضرون", "$presentTodayCount", SuccessGreen to LiveRadarDrillFilter.PRESENT),
                                Triple("الغائبون", "$absentTodayCount", DangerRed to LiveRadarDrillFilter.ABSENT)
                            ).forEach { (lbl, valTxt, pair) ->
                                val (col, filterType) = pair
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            drillTarget = LiveRadarDrillTarget(
                                                title = "كشف $lbl في المدرسة ($formattedSelectedDate)",
                                                initialFilter = filterType
                                            )
                                        }
                                        .testTag("live_radar_counter_${filterType.name}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = col.copy(alpha = 0.08f),
                                    border = androidx.compose.foundation.BorderStroke(1.1.dp, col.copy(alpha = 0.30f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(col.copy(alpha = 0.70f))
                                        )
                                        Text(
                                            text = valTxt,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = col,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = lbl,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeepForestGreen,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("المجازون", "$excusedTodayCount", InfoBlue to LiveRadarDrillFilter.EXCUSED),
                                Triple("بانتظار الرصد", "$unrecordedTodayCount", Color(0xFF64748B) to LiveRadarDrillFilter.UNRECORDED)
                            ).forEach { (lbl, valTxt, pair) ->
                                val (col, filterType) = pair
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            drillTarget = LiveRadarDrillTarget(
                                                title = "كشف $lbl في المدرسة ($formattedSelectedDate)",
                                                initialFilter = filterType
                                            )
                                        }
                                        .testTag("live_radar_counter_${filterType.name}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = col.copy(alpha = 0.08f),
                                    border = androidx.compose.foundation.BorderStroke(1.1.dp, col.copy(alpha = 0.30f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 9.dp, horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeepForestGreen,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = col.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = valTxt,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = col,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // صندوق حركة بوابة المدرسة اليوم بتدرج زمردي مصقول وترتيب بصري واضح
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        shadowElevation = 4.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF065F46), Color(0xFF047857))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isHolidayToday) Icons.Filled.Lock else Icons.Filled.QrCodeScanner,
                                                contentDescription = null,
                                                tint = Color(0xFFFDE68A),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isHolidayToday) {
                                            "حركة بوابة المدرسة (عطلة)"
                                        } else {
                                            "حركة بوابة المدرسة اليوم"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f))
                                ) {
                                    Text(
                                        text = "اضغط للتفاصيل",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFEFCE8),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                val checkInShiftLabel = if (unifiedShiftSchedule.isConfigured &&
                                    unifiedShiftSchedule.resolvedShiftType == SchoolShiftType.EVENING
                                ) {
                                    "دخلوا مسائياً"
                                } else {
                                    "دخلوا صباحاً"
                                }
                                listOf(
                                    Triple(checkInShiftLabel, "$checkedInTodayCount طالب", LiveRadarDrillFilter.CHECKED_IN),
                                    Triple("غادروا المدرسة", "$checkedOutTodayCount طالب", LiveRadarDrillFilter.CHECKED_OUT),
                                    Triple("متواجدون حالياً", "$insideNowTodayCount طالب", LiveRadarDrillFilter.INSIDE_NOW)
                                ).forEach { (lbl, valTxt, filterType) ->
                                    val isInsideCard = filterType == LiveRadarDrillFilter.INSIDE_NOW
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .clickable {
                                                drillTarget = LiveRadarDrillTarget(
                                                    title = "كشف الطلاب: ${filterType.arabicTitle} ($formattedSelectedDate)",
                                                    initialFilter = filterType
                                                )
                                            }
                                            .testTag("live_gate_counter_${filterType.name}"),
                                        shape = RoundedCornerShape(13.dp),
                                        color = if (isInsideCard) Color.White else Color.White.copy(alpha = 0.14f),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (isInsideCard) GoldAccent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.28f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = valTxt,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isInsideCard) Color(0xFF047857) else Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = lbl,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isInsideCard) DeepForestGreen else Color(0xFFD1FAE5),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Filter by Class
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedClassFilter == "ALL",
                                onClick = { selectedClassFilter = "ALL" },
                                label = {
                                    Text(
                                        text = "جميع الصفوف والشعب (${classroomCards.size})",
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                        items(allowedClasses) { cls ->
                            FilterChip(
                                selected = selectedClassFilter == cls,
                                onClick = { selectedClassFilter = cls },
                                label = {
                                    Text(
                                        text = cls,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2) شبكة بطاقات الصفوف والشعب
        items(classroomCards, key = { "${it.gradeClass}_${it.sectionName}" }) { card ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        drillTarget = LiveRadarDrillTarget(
                            title = "الصف: ${card.gradeClass} — شعبة (${card.sectionName})",
                            gradeClassFilter = card.gradeClass,
                            sectionFilter = card.sectionName,
                            initialFilter = LiveRadarDrillFilter.ALL
                        )
                    }
                    .testTag("live_classroom_card_${card.gradeClass}_${card.sectionName}"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.28f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = Color(0xFFECFDF5),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.32f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Class,
                                    contentDescription = null,
                                    tint = DeepEmerald,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp)
                                )
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "الصف: ${card.gradeClass}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFECFDF5),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.32f))
                                    ) {
                                        Text(
                                            text = "شعبة ${card.sectionName}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeepEmerald,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "اضغط على أي مؤشر لفتح كشف الأسماء فوراً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        NoWrapBadge(
                            text = "العدد الكلي: ${card.students.size}",
                            icon = Icons.Filled.Groups,
                            containerColor = DeepEmerald,
                            contentColor = Color.White
                        )
                    }

                    // Attendance Breakdown Row (حاضر • غائب • مجاز • بانتظار الرصد) بدون أي بتر للحروف
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(
                            Triple("حاضر", "${card.presentCount}", SuccessGreen to LiveRadarDrillFilter.PRESENT),
                            Triple("غائب", "${card.absentCount}", DangerRed to LiveRadarDrillFilter.ABSENT),
                            Triple("مجاز", "${card.excusedCount}", InfoBlue to LiveRadarDrillFilter.EXCUSED),
                            Triple("بانتظار الرصد", "${card.unrecordedCount}", Color(0xFF64748B) to LiveRadarDrillFilter.UNRECORDED)
                        ).forEach { (lbl, valTxt, pair) ->
                            val (col, filterType) = pair
                            val itemWeight = if (filterType == LiveRadarDrillFilter.UNRECORDED) 1.45f else 0.88f
                            Surface(
                                modifier = Modifier
                                    .weight(itemWeight)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        drillTarget = LiveRadarDrillTarget(
                                            title = "الصف: ${card.gradeClass} (${card.sectionName}) — $lbl",
                                            gradeClassFilter = card.gradeClass,
                                            sectionFilter = card.sectionName,
                                            initialFilter = filterType
                                        )
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = col.copy(alpha = 0.10f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, col.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = valTxt,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = col
                                    )
                                    Text(
                                        text = lbl,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // حركة بوابة المدرسة لهذا الصف اليوم (دخلوا صباحاً • غادروا المدرسة • متواجدون حالياً)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF0FDF4),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "حركة بوابة المدرسة لهذا الصف اليوم:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple("دخلوا صباحاً", "${card.checkedInCount}", LiveRadarDrillFilter.CHECKED_IN),
                                    Triple("غادروا المدرسة", "${card.checkedOutCount}", LiveRadarDrillFilter.CHECKED_OUT),
                                    Triple("متواجدون حالياً", "${card.insideNowCount}", LiveRadarDrillFilter.INSIDE_NOW)
                                ).forEach { (lbl, valTxt, filterType) ->
                                    val isStay = filterType == LiveRadarDrillFilter.INSIDE_NOW
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                drillTarget = LiveRadarDrillTarget(
                                                    title = "الصف: ${card.gradeClass} (${card.sectionName}) — $lbl",
                                                    gradeClassFilter = card.gradeClass,
                                                    sectionFilter = card.sectionName,
                                                    initialFilter = filterType
                                                )
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isStay) DeepEmerald else Color.White,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.40f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = valTxt,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isStay) Color.White else DeepEmerald
                                            )
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isStay) Color.White else DeepForestGreen,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            drillTarget = LiveRadarDrillTarget(
                                title = "كشف طلاب الصف: ${card.gradeClass} — شعبة (${card.sectionName})",
                                gradeClassFilter = card.gradeClass,
                                sectionFilter = card.sectionName,
                                initialFilter = LiveRadarDrillFilter.ALL
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFF0FDF4),
                            contentColor = DeepForestGreen
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.1.dp, DeepEmerald.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = DeepEmerald,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "عرض كشف الأسماء التفصيلي",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepForestGreen,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    // 3) كشف الأسماء التفصيلي الفوري عند الضغط (Drill-Down Student List Modal)
    drillTarget?.let { target ->
        var activeModalFilter by remember(target) { mutableStateOf(target.initialFilter) }
        var modalSearchQuery by remember(target) { mutableStateOf("") }

        val baseStudentsForModal = remember(activeScopedStudents, target) {
            activeScopedStudents.filter { stu ->
                (target.gradeClassFilter == null || ArabicTextNormalizer.matchesClass(stu.gradeClass, target.gradeClassFilter)) &&
                    (target.sectionFilter == null || ArabicTextNormalizer.matchesSection(stu.sectionName, target.sectionFilter))
            }
        }

        val matchingStudents = remember(
            baseStudentsForModal,
            activeModalFilter,
            modalSearchQuery,
            attendance,
            selectedDateIso,
            holidaysConfig
        ) {
            val q = modalSearchQuery.trim()
            baseStudentsForModal.filter { stu ->
                val matchesCategory = when (activeModalFilter) {
                    LiveRadarDrillFilter.ALL -> true
                    LiveRadarDrillFilter.INSIDE_NOW -> isStudentInsideNow(stu, selectedDateIso)
                    LiveRadarDrillFilter.CHECKED_IN -> isStudentCheckedIn(stu, selectedDateIso)
                    LiveRadarDrillFilter.CHECKED_OUT -> isStudentCheckedOut(stu, selectedDateIso)
                    LiveRadarDrillFilter.PRESENT -> isStudentPresentOnDate(stu, selectedDateIso) == AttendanceStatus.PRESENT
                    LiveRadarDrillFilter.ABSENT -> isStudentPresentOnDate(stu, selectedDateIso) == AttendanceStatus.ABSENT
                    LiveRadarDrillFilter.EXCUSED -> isStudentPresentOnDate(stu, selectedDateIso) == AttendanceStatus.EXCUSED
                    LiveRadarDrillFilter.UNRECORDED -> isStudentPresentOnDate(stu, selectedDateIso) == AttendanceStatus.UNRECORDED
                    LiveRadarDrillFilter.LATE -> isStudentPresentOnDate(stu, selectedDateIso) == AttendanceStatus.LATE
                }
                val matchesQuery = q.isEmpty() ||
                    stu.fullNameWithFather.contains(q, ignoreCase = true) ||
                    stu.studentName.contains(q, ignoreCase = true) ||
                    stu.gradeClass.contains(q, ignoreCase = true)
                matchesCategory && matchesQuery
            }
        }

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { drillTarget = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .heightIn(max = 840.dp)
                    .testTag("live_radar_drill_down_modal"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, DeepEmerald.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InlineDialogToastBanner(toastAlert = toastAlert)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFECFDF5),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.35f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Assessment,
                                    contentDescription = null,
                                    tint = DeepEmerald,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = target.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                Text(
                                    text = "العدد المطابق: ${matchingStudents.size} طالب • التاريخ: $selectedDateIso",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(onClick = { drillTarget = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = DeepForestGreen)
                        }
                    }

                    // Filter Tabs inside Modal
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LiveRadarDrillFilter.entries) { fItem ->
                            val isSel = activeModalFilter == fItem
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSel) DeepEmerald else Color(0xFFF0FDF4),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSel) DeepEmerald else DeepEmerald.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { activeModalFilter = fItem }
                            ) {
                                Text(
                                    text = fItem.arabicTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSel) Color.White else DeepForestGreen,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = modalSearchQuery,
                        onValueChange = { modalSearchQuery = it },
                        placeholder = { Text("ابحث باسم الطالب...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = DeepEmerald) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    HorizontalDivider(color = DeepEmerald.copy(alpha = 0.16f))

                    if (matchingStudents.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "لا يوجد طلاب ضمن هذا التصنيف (${activeModalFilter.arabicTitle}) حالياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextMutedGreen
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(matchingStudents, key = { it.id }) { stu ->
                                val attStatus = isStudentPresentOnDate(stu, selectedDateIso)
                                val gateLog = stu.getGateLogForDate(selectedDateIso)
                                val isInside = isStudentInsideNow(stu, selectedDateIso)
                                val isDeparted = isStudentCheckedOut(stu, selectedDateIso)
                                val stuLeaveForDate = remember(leaveRequests, stu.id, selectedDateIso) {
                                    leaveRequests.firstOrNull { req ->
                                        req.studentId.trim() == stu.id.trim() &&
                                            viewModel.isDateCoveredByLeaveRequest(req, selectedDateIso)
                                    }
                                }
                                val validLeaveReason = stuLeaveForDate?.reason?.trim().orEmpty()
                                val stuBadges = remember(attendance, grades, stu.id) {
                                    viewModel.getStudentAutoBadges(stu.id)
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                StudentAvatarWithOverlayBadge(
                                                    base64Data = stu.photoBase64,
                                                    contentDescription = stu.fullNameWithFather,
                                                    badge = stuBadges.firstOrNull(),
                                                    avatarSize = 54.dp,
                                                    boxWidth = 62.dp,
                                                    fallbackIcon = Icons.Filled.Person,
                                                    tint = DeepEmerald,
                                                    onDarkBackground = false
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = stu.fullNameWithFather,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = DeepForestGreen
                                                    )
                                                    Text(
                                                        text = "الصف: ${stu.gradeClass} • شعبة (${stu.sectionName})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMutedGreen,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            NoWrapBadge(
                                                text = attStatus.arabicLabel,
                                                icon = if (attStatus == AttendanceStatus.UNRECORDED) Icons.Filled.Schedule else Icons.Filled.FactCheck,
                                                containerColor = when (attStatus) {
                                                    AttendanceStatus.PRESENT -> SuccessGreen
                                                    AttendanceStatus.ABSENT -> DangerRed
                                                    AttendanceStatus.EXCUSED -> InfoBlue
                                                    AttendanceStatus.ESCAPED -> Color(0xFF991B1B)
                                                    AttendanceStatus.UNRECORDED -> Color(0xFF64748B)
                                                    else -> WarningAmber
                                                },
                                                contentColor = Color.White
                                            )
                                        }

                                        // مربع تفاصيل حركة البوابة (الشارة في سطر أفقي مستقل بالأعلى + أوقات الدخول والمغادرة في سطر أفقي مريح بالأسفل)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFECFDF5),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.30f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "حالة البوابة اليوم:",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = DeepEmerald
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = when {
                                                            isInside -> DeepEmerald
                                                            isDeparted -> InfoBlue
                                                            else -> Color(0xFF64748B)
                                                        }
                                                    ) {
                                                        Text(
                                                            text = when {
                                                                isInside -> "متواجد بالمدرسة حالياً"
                                                                isDeparted -> "غادر المدرسة"
                                                                else -> "لم يسجل دخول"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }

                                                Text(
                                                    text = "وقت الدخول: ${gateLog?.checkInTime?.ifBlank { "لم يسجل" } ?: "لم يسجل"}  |  وقت المغادرة: ${gateLog?.checkOutTime?.ifBlank { "لم يغادر بعد" } ?: "لم يغادر بعد"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = DeepForestGreen,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.fillMaxWidth()
                                                )

                                                if (attStatus == AttendanceStatus.EXCUSED && validLeaveReason.length >= 2) {
                                                    Text(
                                                        text = "سبب الإجازة: $validLeaveReason",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = InfoBlue
                                                    )
                                                }
                                            }
                                        }

                                        // Parent Contact & Quick Gate Action Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (stu.parentPhone.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = { ExternalIntents.dialPhoneNumber(context, stu.parentPhone) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.Call, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "اتصال (${stu.parentPhone})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = DeepForestGreen,
                                                        maxLines = 1
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        ExternalIntents.sendWhatsAppMessage(
                                                            context = context,
                                                            rawPhone = stu.parentPhone,
                                                            message = "تحية طيبة من إدارة ${schoolConfig.schoolName} بخصوص الطالب (${stu.fullNameWithFather})..."
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepEmerald)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("واتساب", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = DeepForestGreen)
                                                }
                                            }

                                            Button(
                                                onClick = {
                                                    if (!isHolidayToday) {
                                                        viewModel.requireOnlineAndExecute {
                                                            val mode = if (isInside) GateScanMode.CHECK_OUT else GateScanMode.CHECK_IN
                                                            viewModel.recordAttendanceByQrCodeDetailed(
                                                                qrOrUsername = stu.id,
                                                                date = selectedDateIso,
                                                                scanMode = mode
                                                            )
                                                        }
                                                    }
                                                },
                                                enabled = !isHolidayToday,
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isInside) InfoBlue else DeepEmerald,
                                                    contentColor = Color.White,
                                                    disabledContainerColor = Color(0xFFCBD5E1),
                                                    disabledContentColor = Color(0xFF475569)
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isHolidayToday -> Icons.Filled.Lock
                                                        isInside -> Icons.AutoMirrored.Filled.Logout
                                                        else -> Icons.AutoMirrored.Filled.Login
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = when {
                                                        isHolidayToday -> "البوابة مغلقة (يوم عطلة)"
                                                        isInside -> "تسجيل مغادرة"
                                                        else -> "تسجيل دخول"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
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
                    }
                }
            }
        }
    }
}

/**
 * ثالثاً: قسم "ملف الطالب الشخصي الشامل" (Comprehensive Student Personal Profile Screen)
 * مستقل تماماً عن نافذة بطاقة الهوية الرقمية الحالية (DigitalStudentIdDialog)، ويتكيف 100% مع الهوية اللونية الذكية حسب الجنس.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentPersonalProfileScreen(
    viewModel: SchoolViewModel
) {
    val context = LocalContext.current
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val dailyBehaviors by viewModel.dailyBehaviors.collectAsState()
    val selectedParentChildId by viewModel.selectedParentChildId.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()
    val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }

    val scopedStudents = remember(students, currentUser, selectedParentChildId) {
        viewModel.getScopedStudentsForUser(currentUser)
    }
    var selectedAdminStudentId by remember { mutableStateOf("") }
    val activeStudent = remember(scopedStudents, students, currentUser, selectedParentChildId, selectedAdminStudentId) {
        when (currentUser?.role) {
            UserRole.STUDENT, UserRole.PARENT -> {
                scopedStudents.firstOrNull()
                    ?: students.firstOrNull { it.id == currentUser?.linkedStudentId }
            }
            else -> {
                scopedStudents.firstOrNull { it.id == selectedAdminStudentId }
                    ?: scopedStudents.firstOrNull()
            }
        }
    }

    var showDigitalIdModal by remember { mutableStateOf(false) }

    if (activeStudent == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, AdaptiveSoftBorder)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ملف الطالب الشخصي الشامل",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepForestGreen
                    )
                    Text(
                        text = "لا يوجد سجل طالب مرتبط بهذا الحساب حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    // Real-time Attendance Analytics (100% Real Data, Zero Mock Numbers!)
    val realPresentDays = remember(attendance, students, activeStudent.id) {
        viewModel.getTotalPresentDays(activeStudent.id)
    }
    val realAbsentDays = remember(attendance, students, activeStudent.id) {
        viewModel.getTotalAbsenceDays(activeStudent.id)
    }
    val realExcusedDays = remember(attendance, students, activeStudent.id) {
        viewModel.getTotalExcusedDays(activeStudent.id)
    }
    val realLateDays = remember(attendance, students, activeStudent.id) {
        viewModel.getTotalLateDays(activeStudent.id)
    }
    val totalRecordedDays = realPresentDays + realAbsentDays + realExcusedDays + realLateDays
    val attendanceCommitmentPercent = remember(realPresentDays, realExcusedDays, totalRecordedDays) {
        if (totalRecordedDays <= 0) 0 else (((realPresentDays + realExcusedDays) * 100.0) / totalRecordedDays).toInt().coerceIn(0, 100)
    }
    val todayStatus = remember(activeStudent, attendance, todayIso) {
        viewModel.getStudentStatusForDate(activeStudent, todayIso)
    }

    // Academic Grades & Subject Progress
    val studentGrades = remember(grades, activeStudent.id, activeStudent.gradeClass, schoolConfig) {
        val recorded = grades.filter { it.studentId == activeStudent.id }
        val configuredSubjects = viewModel.getSubjectsForClass(activeStudent.gradeClass, null)
        val allSubNames = (configuredSubjects + recorded.map { it.subjectName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { ArabicTextNormalizer.normalizeText(it) }
        allSubNames.map { subName ->
            val found = recorded.firstOrNull {
                ArabicTextNormalizer.normalizeText(it.subjectName) == ArabicTextNormalizer.normalizeText(subName)
            }
            val dynamicScale = found?.maxScoreScale ?: viewModel.getDefaultMaxScoreForClassAndSubject(activeStudent.gradeClass, subName)
            found?.copy(maxScoreScale = dynamicScale) ?: SubjectGrade(
                id = "prof_${activeStudent.id}_$subName",
                studentId = activeStudent.id,
                studentName = activeStudent.studentName,
                gradeClass = activeStudent.gradeClass,
                subjectName = subName,
                dailyScore = 0,
                month1Score = 0,
                month2Score = 0,
                midYearScore = 0,
                finalExamScore = 0,
                maxScoreScale = dynamicScale,
                schoolId = schoolConfig.schoolId
            )
        }
    }
    val scoredSubjects = remember(studentGrades) {
        studentGrades.filter {
            it.dailyScore > 0 || it.month1Score > 0 || it.month2Score > 0 || it.midYearScore > 0 || it.finalExamScore > 0
        }
    }
    val cumulativeAverage = remember(scoredSubjects) {
        if (scoredSubjects.isEmpty()) 0 else scoredSubjects.map { it.normalizedPercentage }.average().toInt()
    }
    val studentBadges = remember(attendance, grades, activeStudent.id) {
        viewModel.getStudentAutoBadges(activeStudent.id)
    }
    val studentBehaviors = remember(dailyBehaviors, activeStudent.id) {
        dailyBehaviors.filter { it.studentId == activeStudent.id }.sortedByDescending { it.date }
    }

    val allNotifications by viewModel.notifications.collectAsState()
    val allReports by viewModel.reports.collectAsState()
    val scopedNotifications = remember(allNotifications, currentUser, activeStudent.id) {
        viewModel.getScopedNotificationsForUser(currentUser).take(6)
    }
    val studentReports = remember(allReports, activeStudent.id, activeStudent.studentName) {
        allReports.filter {
            it.studentName.trim() == activeStudent.studentName.trim() ||
                it.studentName.trim() == activeStudent.fullNameWithFather.trim()
        }.take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("student_personal_profile_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
    ) {
        // 1. Royal Emerald 3D Hero Header Banner with Holographic Identity Glass Card (No Truncation!)
        item {
            val profileAvatarPersona = remember(
                activeStudent.gender,
                activeStudent.studentName,
                schoolConfig.schoolGenderType
            ) {
                resolveSmartAvatarPersona(
                    role = UserRole.STUDENT,
                    gender = activeStudent.gender,
                    schoolGenderType = schoolConfig.schoolGenderType,
                    fullName = activeStudent.studentName
                )
            }
            ThreeDHeroHeaderCard(
                title = if (activeStudent.isFemale) {
                    "مرحباً بكِ يا ${activeStudent.studentName}"
                } else {
                    "مرحباً بك يا ${activeStudent.studentName}"
                },
                subtitle = "${activeStudent.studentTitleLabel}: ${activeStudent.fullNameWithFather} • ${activeStudent.gradeClass} (شعبة ${activeStudent.sectionName})",
                rightPillText = if (activeStudent.isFemale) "ملف الطالبة" else "ملف الطالب",
                rightPillIcon = Icons.Filled.AccountBox,
                leftPillText = "كود: ${activeStudent.studentUsername.ifBlank { activeStudent.id }}",
                leftPillIcon = Icons.Filled.Badge,
                illustrationType = ThreeDIllustrationType.ATTENDANCE_GATE_CLOCK,
                bottomActionText = "بطاقة الهوية الرقمية",
                bottomActionIcon = Icons.Filled.QrCode2,
                bottomActionTestTag = "student_profile_open_digital_id_btn",
                onBottomActionClick = { showDigitalIdModal = true },
                customTrailingContent = {
                    HolographicIdentityHeaderCard(
                        photoSource = activeStudent.photoBase64,
                        persona = profileAvatarPersona,
                        contentDescription = activeStudent.fullNameWithFather
                    )
                }
            )
        }

        // 2. Comprehensive Personal & Academic Identity Card (Balanced 16.dp Padding, Clean Divider Rows & Calm Vector Icons)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, AdaptiveSoftBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = DeepEmerald,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "البيانات الشخصية والأكاديمية الشاملة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen,
                                maxLines = 2
                            )
                            Text(
                                text = "${schoolConfig.schoolName} • العام الدراسي ${schoolConfig.academicYear}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (activeStudent.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) {
                                Color(0xFFECFDF5)
                            } else {
                                Color(0xFFFEF2F2)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (activeStudent.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) {
                                    DeepEmerald.copy(alpha = 0.35f)
                                } else {
                                    DangerRed.copy(alpha = 0.45f)
                                }
                            )
                        ) {
                            Text(
                                text = activeStudent.enrollmentStatusEnum.arabicLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (activeStudent.enrollmentStatusEnum == StudentEnrollmentStatus.ACTIVE) {
                                    DeepEmerald
                                } else {
                                    DangerRed
                                },
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color(0xFFE2E8F0),
                        thickness = 1.dp
                    )

                    val personalInfoRows = remember(activeStudent, todayIso, todayStatus) {
                        listOf(
                            Triple(Icons.Filled.Person, "الاسم الرباعي الكامل", activeStudent.fullNameWithFather),
                            Triple(Icons.Filled.School, "الصف الدراسي والشعبة", "${activeStudent.gradeClass} — شعبة (${activeStudent.sectionName})"),
                            Triple(Icons.Filled.Badge, "الكود الأكاديمي", activeStudent.studentUsername.ifBlank { activeStudent.id }),
                            Triple(Icons.Filled.Wc, "الجنس والعمر", "${activeStudent.normalizedGenderLabel} • ${formatArabicAgeYearsLabel(activeStudent.effectiveAgeYears)}"),
                            Triple(Icons.Filled.Call, "ولي الأمر والتواصل", "${activeStudent.parentName.ifBlank { "ولي الأمر" }} • ${activeStudent.parentPhone.ifBlank { "غير مسجل" }}"),
                            Triple(Icons.Filled.Today, "حالة الدوام (${formatCleanDate(todayIso)})", todayStatus.arabicLabel)
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        personalInfoRows.forEachIndexed { idx, (rowIcon, labelTitle, valueDetail) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF0FDF4),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = rowIcon,
                                            contentDescription = null,
                                            tint = DeepEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = labelTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMutedGreen,
                                    modifier = Modifier.weight(0.45f)
                                )
                                Text(
                                    text = valueDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.55f)
                                )
                            }
                            if (idx < personalInfoRows.lastIndex) {
                                HorizontalDivider(
                                    color = Color(0xFFE2E8F0).copy(alpha = 0.85f),
                                    thickness = 0.8.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Real-Time Attendance & Discipline Analytics (Unified White & Royal Emerald Cards with Circular Vector Indicators)
        item {
            val animatedSweep by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (totalRecordedDays == 0) 0f else (attendanceCommitmentPercent / 100f) * 360f,
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 650),
                label = "attendance_ring_sweep"
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, AdaptiveSoftBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سجل المواظبة والانضباط المدرسي",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            Text(
                                text = if (totalRecordedDays == 0) {
                                    "تبدأ العدادات من 0 وتُحدث تلقائياً مع كل رصد يومي للحضور"
                                } else {
                                    "إجمالي أيام الدوام المرصودة فعلياً: $totalRecordedDays يوم"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val ringTrackColor = AdaptiveSoftContainer
                            val ringActiveColor = RoyalGreen
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 6.5.dp.toPx()
                                drawArc(
                                    color = ringTrackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
                                )
                                drawArc(
                                    color = ringActiveColor,
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = strokePx,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                                    )
                                )
                            }
                            Text(
                                text = if (totalRecordedDays == 0) "0%" else "$attendanceCommitmentPercent%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                        }
                    }

                    val attendanceStatCards = listOf(
                        Triple("أيام الحضور", "$realPresentDays يوم", Icons.Filled.CheckCircle),
                        Triple("أيام الغياب", "$realAbsentDays يوم", Icons.Filled.EventBusy),
                        Triple("الإجازات", "$realExcusedDays يوم", Icons.Filled.EventAvailable),
                        Triple("التأخر الصباحي", "$realLateDays يوم", Icons.Filled.Schedule)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        attendanceStatCards.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { (statLabel, statVal, statIcon) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(16.dp),
                                        color = AdaptiveSoftSurface.copy(alpha = 0.7f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.White,
                                                border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = statIcon,
                                                        contentDescription = statLabel,
                                                        tint = RoyalGreen,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = statVal,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = DeepForestGreen,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = statLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = DeepEmerald,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Academic Record & Subject Progress Indicator
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, AdaptiveSoftBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "السجل الأكاديمي ودرجات المواد الدراسية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen
                            )
                            Text(
                                text = "متابعة مستوى التقدم في المواد الدراسية والمعدل التراكمي العام",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AdaptiveSoftSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder)
                        ) {
                            Text(
                                text = if (scoredSubjects.isEmpty()) "المعدل: قيد الرصد" else "المعدل العام: $cumulativeAverage%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (studentBadges.isNotEmpty() || cumulativeAverage >= 85 || (realPresentDays > 0 && realAbsentDays == 0)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val badgesTextList = buildList {
                                if (cumulativeAverage >= 90) add("وسام التفوق الأكاديمي الممتاز (${activeStudent.excellingGenderLabel})")
                                else if (cumulativeAverage >= 80) add("وسام التميز العلمي الجيد جداً")
                                if (realPresentDays > 0 && realAbsentDays == 0) add("وسام الانضباط والمواظبة الكاملة")
                                studentBadges.forEach { add(it.arabicTitle) }
                            }.distinct()
                            badgesTextList.forEach { badgeTitle ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = AdaptiveSoftContainer,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, RoyalGreen.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = badgeTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (studentGrades.isEmpty()) {
                        Text(
                            text = "لا توجد مواد مرصودة لهذا الصف حالياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            studentGrades.forEach { grade ->
                                val hasAnyScore = grade.dailyScore > 0 || grade.month1Score > 0 || grade.month2Score > 0 || grade.midYearScore > 0 || grade.finalExamScore > 0
                                val pct = if (hasAnyScore) grade.normalizedPercentage.coerceIn(0, 100) else 0
                                val barFraction by androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = pct / 100f,
                                    animationSpec = androidx.compose.animation.core.tween(500),
                                    label = "subject_progress_${grade.subjectName}"
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AdaptiveSoftSurface.copy(alpha = 0.55f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder.copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = grade.subjectName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            Text(
                                                text = if (hasAnyScore) {
                                                    "${grade.finalAverage} / ${grade.maxScoreScale} ($pct%)"
                                                } else {
                                                    "بانتظار الرصد"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (hasAnyScore) RoyalGreen else Color(0xFF64748B)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(AdaptiveSoftContainer)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barFraction)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            colors = listOf(RoyalGreen, DeepEmerald)
                                                        )
                                                    )
                                            )
                                        }
                                        if (hasAnyScore) {
                                            Text(
                                                text = "يومي: ${grade.dailyScore} • شهر 1: ${grade.month1Score} • شهر 2: ${grade.month2Score} • نصف السنة: ${grade.midYearScore} • نهائي: ${grade.finalExamScore}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. E-Wallet Balance, Transactions & Behavioral Log Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, AdaptiveSoftBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "محفظة الحانوت المدرسي والسجل السلوكي",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepForestGreen
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = AdaptiveSoftSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "رصيد محفظة الحانوت",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${activeStudent.walletBalanceIqd} د.ع",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                Text(
                                    text = "السقف اليومي: ${activeStudent.dailySpendLimitIqd} د.ع",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = AdaptiveSoftSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "الملاحظات التربوية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${studentBehaviors.size} ملاحظة موثقة",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                Text(
                                    text = if (studentBehaviors.isEmpty()) "سجل انضباطي ناصع" else "آخر تحديث: ${studentBehaviors.first().date}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (activeStudent.walletTransactions.isNotEmpty()) {
                        Text(
                            text = "آخر حركات محفظة الحانوت:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepForestGreen
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeStudent.walletTransactions.take(4).forEach { tx ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AdaptiveSoftSurface.copy(alpha = 0.55f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${tx.type.arabicLabel} • ${tx.note.ifBlank { tx.actorName }}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            Text(
                                                text = "${tx.date} ${tx.timestamp}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${tx.amountIqd} د.ع",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = RoyalGreen
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (studentBehaviors.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            studentBehaviors.take(5).forEach { beh ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AdaptiveSoftSurface.copy(alpha = 0.55f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${beh.subjectName.ifBlank { "متابعة عامة" }} — ${beh.teacherName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            Text(
                                                text = beh.date,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeepEmerald,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "التقييم: ${beh.participationLevel.arabicLabel} • ${beh.behaviorNote.ifBlank { "انضباط ومشاركة متميزة" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Administration Announcements & Official Notifications Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, AdaptiveSoftBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "تبليغات الإدارة والإشعارات المدرسية",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepForestGreen
                    )

                    if (schoolConfig.urgentAlert.isActive && schoolConfig.urgentAlert.message.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AdaptiveSoftSurface,
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, RoyalGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = schoolConfig.urgentAlert.authorName.ifBlank { "تبليغ رسمي من إدارة المدرسة" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForestGreen
                                )
                                Text(
                                    text = schoolConfig.urgentAlert.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (scopedNotifications.isEmpty() && studentReports.isEmpty() && (!schoolConfig.urgentAlert.isActive || schoolConfig.urgentAlert.message.isBlank())) {
                        Text(
                            text = "لا توجد تبليغات إدارية جديدة حالياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            scopedNotifications.forEach { notif ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AdaptiveSoftSurface.copy(alpha = 0.55f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AdaptiveSoftBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = notif.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepForestGreen
                                            )
                                            Text(
                                                text = notif.createdAt,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeepEmerald
                                            )
                                        }
                                        Text(
                                            text = notif.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDigitalIdModal) {
        DigitalStudentIdDialog(
            student = activeStudent,
            schoolConfig = schoolConfig,
            badges = studentBadges,
            todayAttendanceLabel = todayStatus.arabicLabel,
            todayIso = todayIso,
            toastAlert = toastAlert,
            onDismissToast = { viewModel.dismissToastAlert() },
            onSavePng = {
                val res = DocumentAndIdExporter.saveStudentIdCardAsHighResPng(
                    context = context,
                    student = activeStudent,
                    schoolConfig = schoolConfig,
                    badges = studentBadges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert("تم حفظ الهوية المدرسية بدقة عالية (PNG) في المعرض", isSuccess = true)
                } else {
                    viewModel.showToastAlert("تعذر حفظ الصورة: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onExportPdf = {
                val res = DocumentAndIdExporter.exportStudentIdCardPdf(
                    context = context,
                    student = activeStudent,
                    schoolConfig = schoolConfig,
                    badges = studentBadges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert("تم تصدير الهوية المدرسية بصيغة PDF بنجاح", isSuccess = true)
                } else {
                    viewModel.showToastAlert("تعذر تصدير PDF: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onDismiss = { showDigitalIdModal = false }
        )
    }
}

/**
 * قسم "النقل والخطوط المدرسية" المستقل بمواصفات عالمية
 * - بنر علوي بكامل عرض الشاشة مع التموج المعهود (Full-Width Wavy Emerald Hero Banner)
 * - أنميشن فيكتور ثلاثي الأبعاد بمنحنيات بيزيير لباص مدرسي حديث وعجلات تدور بنعومة فوق مسار متموج
 * - مشهد مسار بانورامي متموج بكامل عرض الشاشة (المسار التفاعلي المباشر لحركة الخط)
 * - فصل تام لواجهة ولي الأمر والطالب عن واجهة المدير مع بطاقة كشف هوية السائق المعتمد
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolTransportFleetScreen(viewModel: SchoolViewModel) {
    val context = LocalContext.current
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val selectedParentChildId by viewModel.selectedParentChildId.collectAsState()

    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isTeacher = currentUser?.role == UserRole.TEACHER
    val isDriverUser = remember(currentUser, schoolConfig) {
        currentUser?.isDriverInSchoolConfig(schoolConfig) == true && currentUser?.role != UserRole.ADMIN
    }
    val driverAssignedRouteId = remember(currentUser, isDriverUser) {
        if (isDriverUser) currentUser?.assignedClasses?.trim().orEmpty() else ""
    }
    val canManageTransport = remember(currentUser, schoolConfig) {
        viewModel.canUserManageTransport(currentUser)
    }
    val canControlFleet = canManageTransport
    val isUnauthorizedTeacher = isTeacher && !canManageTransport

    val scopedStudents = remember(students, currentUser, selectedParentChildId) {
        viewModel.getScopedStudentsForUser(currentUser).filter { it.isActive }
    }
    val allActiveSchoolStudents = remember(students, schoolConfig.schoolId) {
        students.filter { (it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId) && it.isActive }
    }
    val subscribedStudents = remember(allActiveSchoolStudents) {
        allActiveSchoolStudents.filter { it.isBusSubscribed }
    }
    val unsubscribedStudents = remember(allActiveSchoolStudents) {
        allActiveSchoolStudents.filter { !it.isBusSubscribed }
    }

    var selectedClassFilter by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddStudentToBusDialog by remember { mutableStateOf(false) }
    var showVerifiedDriverIdModal by remember { mutableStateOf(false) }
    var showEditDriverSettingsModal by remember { mutableStateOf(false) }
    var selectedTransportAdminTab by remember { mutableIntStateOf(0) }
    var selectedTripTargetRouteId by remember(driverAssignedRouteId, isDriverUser) {
        mutableStateOf(if (isDriverUser && driverAssignedRouteId.isNotBlank()) driverAssignedRouteId else "ALL")
    }

    val availableClasses = remember(subscribedStudents) {
        subscribedStudents.map { ArabicTextNormalizer.cleanPureClassName(it.gradeClass) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val filteredSubscribedStudents = remember(subscribedStudents, selectedClassFilter, searchQuery) {
        subscribedStudents.filter { stu ->
            val matchesClass = selectedClassFilter == "الكل" ||
                ArabicTextNormalizer.cleanPureClassName(stu.gradeClass) == selectedClassFilter
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                stu.fullNameWithFather.contains(q, ignoreCase = true) ||
                stu.parentPhone.contains(q) ||
                stu.busRouteName.contains(q, ignoreCase = true)
            matchesClass && matchesSearch
        }
    }

    val groupedByClassAndSection = remember(filteredSubscribedStudents) {
        filteredSubscribedStudents.groupBy { stu ->
            val pureCls = ArabicTextNormalizer.cleanPureClassName(stu.gradeClass)
            val pureSec = ArabicTextNormalizer.cleanPureSectionName(stu.sectionName)
            "$pureCls - شعبة $pureSec"
        }
    }

    var fleetClockTickMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            fleetClockTickMillis = System.currentTimeMillis()
        }
    }

    val todayIso = remember(fleetClockTickMillis) {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(fleetClockTickMillis))
    }
    val todayHolidayLabel = remember(todayIso, schoolConfig) {
        viewModel.getHolidayLabelForDate(todayIso)
    }

    // Immediate Optimistic Compose State for the Full Transport Section so bus movement
    // reacts instantaneously on button tap before Firebase sync round-trip completes.
    var localFleetBusEvent by remember { mutableStateOf(schoolConfig.activeBusEvent) }
    var localFleetBusTimestampText by remember { mutableStateOf(schoolConfig.activeBusEventTimestamp) }
    var localFleetLastUpdatedTs by remember { mutableStateOf(schoolConfig.lastUpdatedTimestamp) }
    var localFleetLastUpdatedDate by remember { mutableStateOf(schoolConfig.lastUpdatedDate) }
    var localFleetHolidayOverride by remember { mutableStateOf(schoolConfig.isHolidayOverrideActive) }
    var localFleetManualOverride by remember { mutableStateOf(schoolConfig.isManualOverrideActive) }

    LaunchedEffect(
        schoolConfig.activeBusEvent,
        schoolConfig.activeBusEventTimestamp,
        schoolConfig.lastUpdatedTimestamp,
        schoolConfig.lastUpdatedDate,
        schoolConfig.isHolidayOverrideActive,
        schoolConfig.isManualOverrideActive
    ) {
        localFleetBusEvent = schoolConfig.activeBusEvent
        localFleetBusTimestampText = schoolConfig.activeBusEventTimestamp
        localFleetLastUpdatedTs = schoolConfig.lastUpdatedTimestamp
        localFleetLastUpdatedDate = schoolConfig.lastUpdatedDate
        localFleetHolidayOverride = schoolConfig.isHolidayOverrideActive
        localFleetManualOverride = schoolConfig.isManualOverrideActive
        fleetClockTickMillis = System.currentTimeMillis()
    }

    val fleetResolvedStatus = remember(
        localFleetBusEvent,
        localFleetLastUpdatedDate,
        localFleetLastUpdatedTs,
        localFleetHolidayOverride,
        localFleetManualOverride,
        schoolConfig.activeBusEventDateIso,
        todayHolidayLabel,
        fleetClockTickMillis
    ) {
        resolveTransportStatus(
            activeBusEvent = localFleetBusEvent,
            activeBusEventDateIso = localFleetLastUpdatedDate.ifBlank { schoolConfig.activeBusEventDateIso },
            lastUpdatedDate = localFleetLastUpdatedDate,
            lastUpdatedTimestamp = localFleetLastUpdatedTs,
            isHolidayOverrideActive = localFleetHolidayOverride,
            isManualOverrideActive = localFleetManualOverride,
            holidayLabel = todayHolidayLabel,
            nowMillis = fleetClockTickMillis
        )
    }
    val isTodayHoliday = fleetResolvedStatus.isHoliday

    // Custom Full-Width Wavy Emerald Hero Banner Shape (Bezier Wave Bottom matching system identity)
    val fullWidthWavyBannerShape = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val bottomWaveDepth = (h * 0.11f).coerceIn(18f, 34f)
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h - bottomWaveDepth)
            cubicTo(
                w * 0.68f, h + bottomWaveDepth * 0.95f,
                w * 0.32f, h - bottomWaveDepth * 1.45f,
                0f, h - bottomWaveDepth * 0.35f
            )
            close()
        }
    }

    val myChildForParent = remember(scopedStudents, selectedParentChildId) {
        scopedStudents.firstOrNull { it.id == selectedParentChildId } ?: scopedStudents.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("school_transport_fleet_screen"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) البنر العلوي بكامل عرض الشاشة مع التموج المعهود + مركبة 3D بيزيير حديثة
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 10.dp,
                        shape = fullWidthWavyBannerShape,
                        ambientColor = Color(0xFF047857).copy(alpha = 0.32f),
                        spotColor = Color(0xFF0F3D5E).copy(alpha = 0.38f)
                    )
                    .clip(fullWidthWavyBannerShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF059669),
                                Color(0xFF047857),
                                Color(0xFF0F3D5E)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(980f, 680f)
                        )
                    )
            ) {
                // Halftone dot matrix & inner Bezier wave sheen
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height

                    val innerWave = Path().apply {
                        moveTo(0f, h * 0.70f)
                        cubicTo(
                            w * 0.35f, h * 0.56f,
                            w * 0.70f, h * 0.86f,
                            w, h * 0.72f
                        )
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = innerWave,
                        color = Color(0xFF0F3D5E).copy(alpha = 0.28f)
                    )

                    val step = 11.dp.toPx()
                    val r = 1.5.dp.toPx()
                    for (row in 0..5) {
                        for (col in 0..7) {
                            val alpha = ((1f - (row + col) / 13f) * 0.22f).coerceIn(0.03f, 0.22f)
                            drawCircle(
                                color = Color.White.copy(alpha = alpha),
                                radius = r,
                                center = Offset(w * 0.04f + col * step, h * 0.10f + row * step)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = alpha),
                                radius = r,
                                center = Offset(w * 0.96f - col * step, h * 0.84f - row * step)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top Frosted Capsules (متوازنة بالكامل دون قص أو اقتطاع لأي شارة)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsBus,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when {
                                        isAdmin -> "إدارة الأسطول"
                                        isDriverUser -> "مركبة السائق"
                                        canControlFleet -> "إشراف النقل"
                                        else -> "متابعة النقل"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (canControlFleet || isUnauthorizedTeacher) {
                                        "${subscribedStudents.size} طالب مشمول بالخط"
                                    } else {
                                        myChildForParent?.fullNameWithFather ?: "حساب الطالب"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFDE68A),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Title + Frosted Glass Canvas Route Signal Header Widget
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "النقل والخطوط المدرسية",
                                style = MaterialTheme.typography.headlineSmall,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (canControlFleet) {
                                    "إدارة حركة الخطوط المدرسية وإرسال تنبيهات الانطلاق والوصول الآمن لأولياء الأمور"
                                } else {
                                    "متابعة المسار التفاعلي المباشر لرحلة الخط المدرسي وتفاصيل المركبة والسائق المعتمد"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.92f),
                                fontWeight = FontWeight.Bold,
                                lineHeight = 19.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        SmartTransportRouteHeaderWidget()
                    }
                }
            }
        }

        // 2) المسار التفاعلي المباشر لحركة الخط (يظهر للمدير/المشرف أو للطالب المشترك فعلياً بالخط)
        if (canControlFleet || isUnauthorizedTeacher || myChildForParent?.isBusSubscribed == true) {
            item {
                val routeStatusPillText = remember(fleetResolvedStatus.operationalState, localFleetBusTimestampText) {
                    when (fleetResolvedStatus.operationalState) {
                        TransportOperationalState.HOLIDAY_STOPPED -> "متوقف • عطلة رسمية"
                        TransportOperationalState.STANDBY_OFF_HOURS -> "وضع الاستعداد"
                        TransportOperationalState.ACTIVE -> formatBusTimestampPretty(localFleetBusTimestampText)
                    }
                }
                val routeStatusPillColor = when (fleetResolvedStatus.operationalState) {
                    TransportOperationalState.HOLIDAY_STOPPED -> Color(0xFFB45309)
                    TransportOperationalState.STANDBY_OFF_HOURS -> Color(0xFF64748B)
                    TransportOperationalState.ACTIVE -> Color(0xFF047857)
                }
                val routeStatusPillBg = when (fleetResolvedStatus.operationalState) {
                    TransportOperationalState.HOLIDAY_STOPPED -> Color(0xFFFEF3C7)
                    TransportOperationalState.STANDBY_OFF_HOURS -> Color(0xFFF1F5F9)
                    TransportOperationalState.ACTIVE -> Color(0xFFECFDF5)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المسار التفاعلي المباشر لحركة الخط",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepForestGreen,
                            maxLines = 2,
                            lineHeight = 19.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = routeStatusPillBg,
                            border = BorderStroke(1.dp, routeStatusPillColor.copy(alpha = 0.30f))
                        ) {
                            Text(
                                text = routeStatusPillText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = routeStatusPillColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    FullWidthBezierWaveRoadTrack(
                        resolvedStatus = fleetResolvedStatus,
                        lastUpdatedTimestamp = if (fleetResolvedStatus.isActivelyRunning) {
                            formatBusTimestampPretty(localFleetBusTimestampText)
                        } else {
                            ""
                        }
                    )
                }
            }
        }

        // 3) فصل تام بين الأستاذ غير المخوّل، وولي الأمر/الطالب، والمدير/السائق/مشرف النقل
        if (isUnauthorizedTeacher) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("transport_read_only_teacher_notice"),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF0FDF4),
                    border = BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = DeepEmerald.copy(alpha = 0.12f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = DeepEmerald,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text(
                            text = "عرض للمتابعة فقط",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepForestGreen,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "صلاحية تشغيل الرحلات والتحكم بالخطوط المدرسية محصورة بالمدير أو السائق المعيّن أو الأستاذ المخوّل كـ (مشرف نقل) من إعدادات الإدارة.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569),
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        } else if (!canControlFleet) {
            // =========================================================================
            // واجهة الطالب وولي الأمر الخاصة بطفله فقط (بدون قائمة طلاب المدرسة أو شريط البحث)
            // =========================================================================
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (myChildForParent == null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                        ) {
                            Text(
                                text = "لا توجد بيانات طالب مرتبطة بهذا الحساب حالياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46),
                                modifier = Modifier.padding(20.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (!myChildForParent.isBusSubscribed) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unsubscribed_student_transport_notice_card"),
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(1.5.dp, Color(0xFF059669))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF065F46),
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.DirectionsBus,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "الطالب غير مشترك في خدمة النقل المدرسي حالياً",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF064E3B),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "لم يتم تسجيل الطالب في أي خط نقل مدرسي. في حال الرغبة بالاشتراك في الخطوط المدرسية، يرجى مراجعة إدارة المدرسة لتخصيص المركبة والخط المناسب.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF047857),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        val matchedFleetRoute = remember(
                            myChildForParent.busRouteId,
                            myChildForParent.busRouteName,
                            schoolConfig.registeredBusRoutes,
                            schoolConfig.busDriverName,
                            schoolConfig.busRouteAreaName
                        ) {
                            val allRoutes = schoolConfig.effectiveBusRoutesList
                            allRoutes.firstOrNull {
                                (myChildForParent.busRouteId.isNotBlank() && it.id == myChildForParent.busRouteId) ||
                                    (myChildForParent.busRouteName.isNotBlank() && it.routeAreaName == myChildForParent.busRouteName)
                            } ?: allRoutes.firstOrNull()
                        }

                        val effectiveRouteName = matchedFleetRoute?.routeAreaName
                            ?.takeIf { it.isNotBlank() && it != "الخط الصباحي والمسائي" }
                            ?: myChildForParent.busRouteName.takeIf { it.isNotBlank() && it != "الخط الصباحي والمسائي" }
                            ?: schoolConfig.busRouteAreaName.takeIf { it.isNotBlank() }
                            ?: myChildForParent.busRouteName.ifBlank { "الخط الصباحي والمسائي المعتمد" }

                        val effectiveVehicleTypeAndColor = matchedFleetRoute?.vehicleTypeAndColor
                            ?.takeIf { it.isNotBlank() }
                            ?: myChildForParent.busVehicleTypeAndColor.takeIf { it.isNotBlank() }
                            ?: schoolConfig.busVehicleTypeAndColor.ifBlank { "باص مدرسي حديث • أبيض وزمردي" }

                        val effectiveVehicleNumber = matchedFleetRoute?.vehiclePlateNumber
                            ?.takeIf { it.isNotBlank() }
                            ?: myChildForParent.busVehicleNumber.takeIf { it.isNotBlank() }
                            ?: schoolConfig.busVehicleNumber.ifBlank { "مركبة النقل المدرسي الحديثة" }

                        val effectiveDriverName = matchedFleetRoute?.driverName
                            ?.takeIf { it.isNotBlank() }
                            ?: schoolConfig.busDriverName.takeIf { it.isNotBlank() }
                            ?: myChildForParent.busDriverName.ifBlank { "السائق المعتمد للخط المدرسي" }

                        val effectiveDriverPhone = matchedFleetRoute?.driverPhone
                            ?.takeIf { it.isNotBlank() }
                            ?: schoolConfig.busDriverPhone.takeIf { it.isNotBlank() }
                            ?: myChildForParent.busDriverPhone

                        val todayBoardingStatus = myChildForParent.getEffectiveBoardingStatusToday(todayIso)
                        val todayBoardingTimestamp = myChildForParent.getEffectiveBoardingTimestampToday(todayIso)
                        val morningTimeToday = myChildForParent.getMorningBoardedTimeToday(todayIso)
                        val returnTimeToday = myChildForParent.getReturnDepartedTimeToday(todayIso)

                        if (isTodayHoliday) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.4.dp, Color(0xFFD97706))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EventBusy,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "الرحلات متوقفة اليوم (${todayHolidayLabel ?: "عطلة رسمية"})",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF92400E)
                                        )
                                        Text(
                                            text = "لا توجد رحلات صعود أو مغادرة مدرسية اليوم نظراً لكونه يوم إجازة رسمية.",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB45309)
                                        )
                                    }
                                }
                            }
                        } else {
                            // حالة النقل المباشرة اليوم داخل قسم النقل المدرسي لولي الأمر والطالب
                            BezierInteractiveBoardingStatusCard(
                                studentName = myChildForParent.fullNameWithFather,
                                boardingStatus = todayBoardingStatus.ifBlank { BusBoardingScanMode.BOARDING.name },
                                boardingTimestamp = todayBoardingTimestamp,
                                driverName = effectiveDriverName,
                                morningBoardedTime = morningTimeToday,
                                returnDepartedTime = returnTimeToday,
                                routeName = effectiveRouteName,
                                vehicleDetails = "$effectiveVehicleTypeAndColor • لوحة: $effectiveVehicleNumber",
                                onClick = {},
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // البطاقة التفصيلية الأنيقة بهوية الزمرد الملكي لتفاصيل المركبة الكاملة وحالة الباركود اليومية
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parent_student_bus_route_driver_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            border = BorderStroke(1.4.dp, Color(0xFF059669))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFF065F46),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.DirectionsBus,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFDE68A),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = "تفاصيل مركبة وخط الطالب والسائق المعتمد",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF065F46)
                                            )
                                            Text(
                                                text = "الطالب: ${myChildForParent.fullNameWithFather} (${ArabicTextNormalizer.cleanPureClassName(myChildForParent.gradeClass)} - شعبة ${ArabicTextNormalizer.cleanPureSectionName(myChildForParent.sectionName)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFECFDF5),
                                        border = BorderStroke(1.dp, Color(0xFF059669))
                                    ) {
                                        Text(
                                            text = "مشمول بالخط ✓",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF065F46),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            maxLines = 1
                                        )
                                    }
                                }

                                HorizontalDivider(color = Color(0xFFD1FAE5))

                                // 5 Structured Vehicle & Daily QR Status Info Rows (Full Width, Unclipped)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // 1) اسم ومسار الخط المخصص للطالب
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF0FDF4),
                                        border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "اسم ومسار الخط المخصص للطالب:",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF047857)
                                            )
                                            Text(
                                                text = effectiveRouteName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF064E3B)
                                            )
                                        }
                                    }

                                    // 2) نوع وموديل المركبة ولونها
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF0FDF4),
                                        border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "نوع وموديل المركبة ولونها:",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF047857)
                                            )
                                            Text(
                                                text = effectiveVehicleTypeAndColor,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF064E3B)
                                            )
                                        }
                                    }

                                    // 3) رقم لوحة المركبة
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF0FDF4),
                                        border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "رقم لوحة المركبة:",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF047857)
                                            )
                                            Text(
                                                text = effectiveVehicleNumber,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF064E3B)
                                            )
                                        }
                                    }

                                    // 4) اسم السائق المعتمد ورقم التواصل
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF0FDF4),
                                        border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "اسم السائق المعتمد ورقم التواصل:",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF047857)
                                                )
                                                Text(
                                                    text = if (effectiveDriverPhone.isNotBlank()) {
                                                        "$effectiveDriverName • $effectiveDriverPhone"
                                                    } else {
                                                        effectiveDriverName
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF064E3B)
                                                )
                                            }
                                            if (effectiveDriverPhone.isNotBlank()) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                OutlinedButton(
                                                    onClick = { ExternalIntents.dialPhoneNumber(context, effectiveDriverPhone) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, Color(0xFF059669)),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Call,
                                                        contentDescription = null,
                                                        tint = Color(0xFF059669),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "اتصال",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF065F46)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 5) متابعة ركوب الطالب اليوم وتوقيتها الدقيق (هل صعد صباحاً؟ / هل وصل بأمان في رحلة العودة؟)
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFF0FDF4),
                                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "متابعة ركوب الطالب اليوم ($todayIso):",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF065F46)
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "رحلة الصعود الصباحي إلى المدرسة:",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F172A),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = when {
                                                        isTodayHoliday -> "متوقفة اليوم (عطلة رسمية)"
                                                        morningTimeToday.isNotBlank() -> "صعد للمركبة ✓ ($morningTimeToday)"
                                                        else -> "في الانتظار"
                                                    },
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = when {
                                                        isTodayHoliday -> Color(0xFFB45309)
                                                        morningTimeToday.isNotBlank() -> Color(0xFF047857)
                                                        else -> Color(0xFF64748B)
                                                    }
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "رحلة المغادرة والعودة للمنازل:",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F172A),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = when {
                                                        isTodayHoliday -> "متوقفة اليوم (عطلة رسمية)"
                                                        returnTimeToday.isNotBlank() -> "وصل بأمان ✓ ($returnTimeToday)"
                                                        else -> "في الانتظار"
                                                    },
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = when {
                                                        isTodayHoliday -> Color(0xFFB45309)
                                                        returnTimeToday.isNotBlank() -> Color(0xFF047857)
                                                        else -> Color(0xFF64748B)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // زر "عرض هوية وتفاصيل السائق المعتمد" (يظهر إذا وافق المدير allowParentToViewDriverIdentity == true)
                                if (schoolConfig.allowParentToViewDriverIdentity) {
                                    Button(
                                        onClick = { showVerifiedDriverIdModal = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("reveal_verified_driver_identity_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF064E3B),
                                            contentColor = Color.White
                                        ),
                                        border = BorderStroke(1.5.dp, Color(0xFFFBBF24)),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "عرض هوية وتفاصيل السائق المعتمد",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // شريط التبويبات التفاعلي المصقول بهوية زمردية متجانسة وتسميات كاملة غير مقصوصة
            // =========================================================================
            item {
                val adminTransportTabs = remember(isAdmin, isDriverUser) {
                    buildList {
                        add(Triple(0, "التحكم بالرحلات", Icons.Filled.DirectionsBus))
                        add(Triple(1, "المركبات والطلبة", Icons.Filled.Commute))
                        if (isAdmin) {
                            add(Triple(2, "الخطوط والسائقون", Icons.Filled.Badge))
                        }
                        if (!isDriverUser) {
                            add(Triple(3, "طلبة النقل", Icons.Filled.Groups))
                        }
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("transport_admin_tabs_bar"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    border = BorderStroke(1.1.dp, DeepEmerald.copy(alpha = 0.24f))
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(adminTransportTabs, key = { "transport_tab_${it.first}" }) { (tabIdx, tabTitle, tabIcon) ->
                            val isSelectedTab = selectedTransportAdminTab == tabIdx
                            Surface(
                                onClick = { selectedTransportAdminTab = tabIdx },
                                shape = RoundedCornerShape(13.dp),
                                color = if (isSelectedTab) DeepEmerald else Color(0xFFF0FDF4),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelectedTab) GoldAccent.copy(alpha = 0.65f) else DeepEmerald.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("transport_admin_tab_$tabIdx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null,
                                        tint = if (isSelectedTab) Color(0xFFFDE68A) else DeepEmerald,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = tabTitle,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelectedTab) Color.White else DeepForestGreen,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // التبويب 1 (0): التحكم بالرحلات (اختيار المركبة أو الكل + أزرار التحكم + هوية السائق)
            // =========================================================================
            if (selectedTransportAdminTab == 0) {
                item {
                    val registeredRoutesForTrip = remember(
                        schoolConfig.registeredBusRoutes,
                        schoolConfig.busRouteAreaName,
                        schoolConfig.busVehicleTypeAndColor,
                        schoolConfig.busVehicleNumber,
                        schoolConfig.busDriverName,
                        schoolConfig.busDriverPhone
                    ) {
                        schoolConfig.effectiveBusRoutesList
                    }
                    val selectedTargetRouteObj = remember(selectedTripTargetRouteId, registeredRoutesForTrip) {
                        registeredRoutesForTrip.firstOrNull { it.id == selectedTripTargetRouteId }
                    }
                    val selectionResolvedStatus = remember(
                        selectedTripTargetRouteId,
                        selectedTargetRouteObj,
                        fleetResolvedStatus,
                        todayHolidayLabel,
                        fleetClockTickMillis
                    ) {
                        if (selectedTripTargetRouteId != "ALL" && selectedTargetRouteObj != null) {
                            selectedTargetRouteObj.resolveTransportStatus(
                                holidayLabel = todayHolidayLabel,
                                nowMillis = fleetClockTickMillis
                            )
                        } else {
                            fleetResolvedStatus
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "أزرار التحكم الفوري بالرحلة وإشعار أولياء الأمور:",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF065F46),
                                    modifier = Modifier.weight(1f)
                                )
                                if (isAdmin) {
                                    OutlinedButton(
                                        onClick = { showEditDriverSettingsModal = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF059669)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("open_driver_identity_settings_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Badge,
                                            contentDescription = null,
                                            tint = Color(0xFF059669),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "هوية السائق",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF065F46),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // شريط اختيار المركبة المستهدفة بالرحلة (تحديد الكل أو مركبة محددة)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF0FDF4),
                                border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "تحديد المركبة المستهدفة بالرحلة والإشعارات:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF065F46)
                                    )
                                    val visibleRoutesForTripSelector = remember(registeredRoutesForTrip, isDriverUser, driverAssignedRouteId) {
                                        if (isDriverUser && driverAssignedRouteId.isNotBlank()) {
                                            registeredRoutesForTrip.filter { it.id == driverAssignedRouteId }
                                        } else {
                                            registeredRoutesForTrip
                                        }
                                    }
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("trip_target_vehicle_selector_row"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!isDriverUser) {
                                            item(key = "trip_target_ALL") {
                                                val isAllSelected = selectedTripTargetRouteId == "ALL"
                                                FilterChip(
                                                    selected = isAllSelected,
                                                    onClick = { selectedTripTargetRouteId = "ALL" },
                                                    label = {
                                                        Text(
                                                            text = "تحديد الكل (جميع المركبات)",
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 12.sp
                                                        )
                                                    },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = Color(0xFF065F46),
                                                        selectedLabelColor = Color(0xFFFDE68A)
                                                    ),
                                                    modifier = Modifier.testTag("trip_target_chip_ALL")
                                                )
                                            }
                                        }
                                        items(visibleRoutesForTripSelector, key = { "trip_target_${it.id}" }) { rItem ->
                                            val isRouteSelected = selectedTripTargetRouteId == rItem.id
                                            val rLabel = "${rItem.routeAreaName.ifBlank { "الخط المدرسي" }} (السائق: ${rItem.driverName.ifBlank { "معتمد" }})"
                                            FilterChip(
                                                selected = isRouteSelected,
                                                onClick = { selectedTripTargetRouteId = rItem.id },
                                                label = {
                                                    Text(
                                                        text = rLabel,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = Color(0xFF065F46),
                                                    selectedLabelColor = Color(0xFFFDE68A)
                                                ),
                                                modifier = Modifier.testTag("trip_target_chip_${rItem.id}")
                                            )
                                        }
                                    }
                                }
                            }

                            CompactTransportControlButtonsRow(
                                resolvedStatus = selectionResolvedStatus,
                                onActivateEvent = { busEvent, isHolidayOverride ->
                                    val nowMs = System.currentTimeMillis()
                                    val nowDate = java.util.Date(nowMs)
                                    val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(nowDate)
                                    val stampStr = java.text.SimpleDateFormat("yyyy/MM/dd hh:mm a", java.util.Locale("ar")).format(nowDate)
                                    localFleetBusEvent = busEvent.name
                                    localFleetBusTimestampText = stampStr
                                    localFleetLastUpdatedTs = nowMs
                                    localFleetLastUpdatedDate = todayStr
                                    localFleetHolidayOverride = isHolidayOverride
                                    localFleetManualOverride = true
                                    fleetClockTickMillis = nowMs
                                    viewModel.sendBusTrackingAlert(
                                        eventType = busEvent,
                                        targetRouteId = selectedTripTargetRouteId,
                                        isHolidayOverride = isHolidayOverride
                                    )
                                },
                                onEndTrip = {
                                    val nowMs = System.currentTimeMillis()
                                    localFleetBusEvent = ""
                                    localFleetBusTimestampText = ""
                                    localFleetLastUpdatedTs = 0L
                                    localFleetLastUpdatedDate = ""
                                    localFleetHolidayOverride = false
                                    localFleetManualOverride = false
                                    fleetClockTickMillis = nowMs
                                    viewModel.endBusTrip(targetRouteId = selectedTripTargetRouteId)
                                },
                                testTagPrefix = "fleet_control_btn_"
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // التبويب 3 (2): إدارة الخطوط والسائقين (للمدير)
            // =========================================================================
            if (isAdmin && selectedTransportAdminTab == 2) {
                item {
                    val registeredFleetList = remember(
                        schoolConfig.registeredBusRoutes,
                        schoolConfig.busRouteAreaName,
                        schoolConfig.busVehicleTypeAndColor,
                        schoolConfig.busVehicleNumber,
                        schoolConfig.busDriverName,
                        schoolConfig.busDriverPhone,
                        schoolConfig.busDriverUsername,
                        schoolConfig.busDriverPassword,
                        schoolConfig.isDriverAccountEnabled
                    ) {
                        schoolConfig.effectiveBusRoutesList
                    }
                    val firstRoute = registeredFleetList.firstOrNull()
                    var editingRouteId by remember(firstRoute?.id) {
                        mutableStateOf(firstRoute?.id.orEmpty())
                    }
                    var inlineDriverName by remember(schoolConfig.busDriverName, firstRoute?.driverName) {
                        mutableStateOf(
                            (firstRoute?.driverName ?: schoolConfig.busDriverName)
                                .takeIf { it != "السائق المعتمد للخط المدرسي" }.orEmpty()
                        )
                    }
                    var inlineDriverPhone by remember(schoolConfig.busDriverPhone, firstRoute?.driverPhone) {
                        mutableStateOf(firstRoute?.driverPhone ?: schoolConfig.busDriverPhone)
                    }
                    var inlineVehicleTypeAndColor by remember(schoolConfig.busVehicleTypeAndColor, firstRoute?.vehicleTypeAndColor) {
                        mutableStateOf(firstRoute?.vehicleTypeAndColor ?: schoolConfig.busVehicleTypeAndColor)
                    }
                    var inlineVehicleNumber by remember(schoolConfig.busVehicleNumber, firstRoute?.vehiclePlateNumber) {
                        mutableStateOf(
                            (firstRoute?.vehiclePlateNumber ?: schoolConfig.busVehicleNumber)
                                .takeIf { it != "مركبة النقل المدرسي الحديثة" }.orEmpty()
                        )
                    }
                    var inlineRouteArea by remember(schoolConfig.busRouteAreaName, firstRoute?.routeAreaName) {
                        mutableStateOf(firstRoute?.routeAreaName ?: schoolConfig.busRouteAreaName)
                    }
                    var inlineIdentityDetails by remember(schoolConfig.busDriverIdentityDetails, firstRoute?.driverIdentityDetails) {
                        mutableStateOf(firstRoute?.driverIdentityDetails ?: schoolConfig.busDriverIdentityDetails)
                    }
                    var inlineAllowIdentity by remember(schoolConfig.allowParentToViewDriverIdentity) {
                        mutableStateOf(schoolConfig.allowParentToViewDriverIdentity)
                    }
                    var driverAccEnabled by remember(schoolConfig.isDriverAccountEnabled, firstRoute?.isDriverAccountEnabled) {
                        mutableStateOf(firstRoute?.isDriverAccountEnabled ?: schoolConfig.isDriverAccountEnabled)
                    }
                    var driverUserField by remember(schoolConfig.busDriverUsername, schoolConfig.schoolId, firstRoute?.driverUsername) {
                        mutableStateOf(
                            (firstRoute?.driverUsername?.ifBlank { null } ?: schoolConfig.busDriverUsername).ifBlank {
                                FirebaseConfigConstants.applySchoolPrefix(schoolConfig.schoolId, "driver1")
                            }
                        )
                    }
                    var driverPassField by remember(schoolConfig.busDriverPassword, firstRoute?.driverPassword) {
                        mutableStateOf(
                            (firstRoute?.driverPassword?.ifBlank { null } ?: schoolConfig.busDriverPassword).ifBlank { "2026" }
                        )
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("admin_driver_and_route_settings_panel"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF059669).copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF065F46),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Badge,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "إدارة الخطوط والمركبات وحسابات السائقين الموحدة",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF065F46)
                                    )
                                    Text(
                                        text = "إضافة الخط والمركبة وربطها مباشرة باسم السائق وحساب دخوله الخاص لمتابعة ركوب الطلبة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFFD1FAE5))

                            // عرض قائمة الخطوط والمركبات المعتمدة في المدرسة لاختيار أي خط وتعديله
                            if (registeredFleetList.isNotEmpty()) {
                                Text(
                                    text = "الخطوط والمركبات المسجلة (${registeredFleetList.size}) • اضغط على أي مركبة لعرض وتعديل بياناتها وحساب سائقها:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF065F46)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    registeredFleetList.forEachIndexed { idx, routeItem ->
                                        val isEditingThis = editingRouteId == routeItem.id
                                        val routeUserLabel = routeItem.driverUsername.ifBlank {
                                            FirebaseConfigConstants.applySchoolPrefix(schoolConfig.schoolId, "driver${idx + 1}")
                                        }
                                        Surface(
                                            onClick = {
                                                editingRouteId = routeItem.id
                                                inlineRouteArea = routeItem.routeAreaName
                                                inlineVehicleTypeAndColor = routeItem.vehicleTypeAndColor
                                                inlineVehicleNumber = routeItem.vehiclePlateNumber
                                                inlineDriverName = routeItem.driverName
                                                inlineDriverPhone = routeItem.driverPhone
                                                if (routeItem.driverIdentityDetails.isNotBlank()) {
                                                    inlineIdentityDetails = routeItem.driverIdentityDetails
                                                }
                                                driverUserField = routeUserLabel
                                                driverPassField = routeItem.driverPassword.ifBlank {
                                                    schoolConfig.busDriverPassword.ifBlank { "2026" }
                                                }
                                                driverAccEnabled = routeItem.isDriverAccountEnabled
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("fleet_route_item_${routeItem.id}"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isEditingThis) Color(0xFF065F46) else Color(0xFFF0FDF4),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isEditingThis) Color(0xFFFBBF24) else Color(0xFFA7F3D0)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${routeItem.routeAreaName.ifBlank { "الخط المدرسي المعتمد" }} • السائق: ${routeItem.driverName.ifBlank { "غير محدد" }}",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isEditingThis) Color.White else Color(0xFF064E3B)
                                                    )
                                                    Text(
                                                        text = "${routeItem.vehicleTypeAndColor.ifBlank { "مركبة مدرسية" }} • لوحة: ${routeItem.vehiclePlateNumber.ifBlank { "معتمدة" }} • يوزر السائق: ($routeUserLabel)",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isEditingThis) Color(0xFFFDE68A) else Color(0xFF047857)
                                                    )
                                                }
                                                if (registeredFleetList.size > 1) {
                                                    IconButton(
                                                        onClick = { viewModel.deleteBusRouteFleetItem(routeItem.id) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Delete,
                                                            contentDescription = "حذف الخط",
                                                            tint = if (isEditingThis) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = inlineRouteArea,
                                onValueChange = { inlineRouteArea = it },
                                label = { Text("اسم / منطقة الخط المدرسي") },
                                placeholder = { Text("أدخل اسم الخط أو المنطقة السكنية") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Route, contentDescription = null, tint = Color(0xFF059669))
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("driver_settings_route_area_input")
                            )

                            OutlinedTextField(
                                value = inlineVehicleTypeAndColor,
                                onValueChange = { inlineVehicleTypeAndColor = it },
                                label = { Text("نوع وموديل المركبة ولونها") },
                                placeholder = { Text("مثال: باص تويوتا حديث • أبيض وزمردي") },
                                leadingIcon = {
                                    Icon(Icons.Filled.DirectionsBus, contentDescription = null, tint = Color(0xFF059669))
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("driver_settings_vehicle_type_color_input")
                            )

                            OutlinedTextField(
                                value = inlineDriverName,
                                onValueChange = { inlineDriverName = it },
                                label = { Text("اسم السائق الكامل") },
                                placeholder = { Text("أدخل اسم السائق الكامل") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF059669))
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("driver_settings_name_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = inlineDriverPhone,
                                    onValueChange = { inlineDriverPhone = it },
                                    label = { Text("رقم هاتف السائق") },
                                    placeholder = { Text("أدخل رقم هاتف السائق") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("driver_settings_phone_input")
                                )
                                OutlinedTextField(
                                    value = inlineVehicleNumber,
                                    onValueChange = { inlineVehicleNumber = it },
                                    label = { Text("رقم لوحة المركبة") },
                                    placeholder = { Text("أدخل رقم لوحة المركبة") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("driver_settings_vehicle_input")
                                )
                            }

                            OutlinedTextField(
                                value = inlineIdentityDetails,
                                onValueChange = { inlineIdentityDetails = it },
                                label = { Text("تفاصيل هوية السائق وإجازة السوق") },
                                placeholder = { Text("أدخل رقم الهوية أو تفاصيل إجازة السوق الموثقة") },
                                leadingIcon = {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = Color(0xFF059669))
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("driver_settings_identity_details_input")
                            )

                            // =========================================================================
                            // القسم المدمج مباشرة: حساب السائق الخاص بهذا الخط والمركبة (User & Password)
                            // =========================================================================
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("smart_driver_account_qr_system_card"),
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF042F24),
                                border = BorderStroke(1.5.dp, Color(0xFFFBBF24))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.QrCodeScanner,
                                                contentDescription = null,
                                                tint = Color(0xFFFDE68A),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "بيانات حساب دخول السائق لهذا الخط والمركبة",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "عند تسجيل السائق دخوله بهذا الحساب تفتح له مركبته وطلبة خطه لمتابعة صعودهم ووصولهم",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFA7F3D0),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = driverAccEnabled,
                                            onCheckedChange = { enabled ->
                                                driverAccEnabled = enabled
                                                viewModel.updateBusDriverAccountSettings(
                                                    isEnabled = enabled,
                                                    driverUsernameInput = driverUserField,
                                                    driverPasswordInput = driverPassField,
                                                    targetRouteId = editingRouteId
                                                )
                                            },
                                            modifier = Modifier.testTag("enable_independent_driver_account_switch"),
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color(0xFF042F24),
                                                checkedTrackColor = Color(0xFFFBBF24)
                                            )
                                        )
                                    }

                                    if (driverAccEnabled) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = driverUserField,
                                                onValueChange = { driverUserField = it },
                                                label = { Text("اسم مستخدم السائق (User)", color = Color(0xFFA7F3D0)) },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White,
                                                    focusedBorderColor = Color(0xFFFBBF24),
                                                    unfocusedBorderColor = Color(0xFF10B981)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("driver_account_username_input")
                                            )
                                            OutlinedTextField(
                                                value = driverPassField,
                                                onValueChange = { driverPassField = it },
                                                label = { Text("كلمة المرور", color = Color(0xFFA7F3D0)) },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White,
                                                    focusedBorderColor = Color(0xFFFBBF24),
                                                    unfocusedBorderColor = Color(0xFF10B981)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("driver_account_password_input")
                                            )
                                        }

                                        Text(
                                            text = "معرّف دخول السائق المعتمد: (${FirebaseConfigConstants.applySchoolPrefix(schoolConfig.schoolId, driverUserField)}) • مربوط مباشرة بالسائق (${inlineDriverName.ifBlank { "السائق المعتمد" }}) ومركبته (${inlineVehicleNumber.ifBlank { "المعتمدة" }}).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFDE68A),
                                            fontWeight = FontWeight.Bold
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    val generatedUser = FirebaseConfigConstants.applySchoolPrefix(
                                                        schoolConfig.schoolId,
                                                        "driver${(10..99).random()}"
                                                    )
                                                    val generatedPass = (1000..9999).random().toString()
                                                    driverUserField = generatedUser
                                                    driverPassField = generatedPass
                                                    viewModel.updateBusDriverAccountSettings(
                                                        isEnabled = true,
                                                        driverUsernameInput = generatedUser,
                                                        driverPasswordInput = generatedPass,
                                                        targetRouteId = editingRouteId
                                                    )
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 46.dp)
                                                    .testTag("generate_driver_credentials_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.VpnKey,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFDE68A),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "توليد تلقائي",
                                                    color = Color(0xFFFDE68A),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.5.sp
                                                )
                                            }

                                            Button(
                                                onClick = {
                                                    viewModel.updateBusDriverAccountSettings(
                                                        isEnabled = true,
                                                        driverUsernameInput = driverUserField,
                                                        driverPasswordInput = driverPassField,
                                                        targetRouteId = editingRouteId
                                                    )
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFFFBBF24),
                                                    contentColor = Color(0xFF042F24)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 46.dp)
                                                    .testTag("save_driver_credentials_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Save,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "حفظ حساب السائق",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFECFDF5),
                                border = BorderStroke(1.dp, Color(0xFF059669))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "السماح لأولياء الأمور بكشف وعرض هوية السائق وتفاصيله",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF065F46),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = inlineAllowIdentity,
                                        onCheckedChange = {
                                            inlineAllowIdentity = it
                                            viewModel.updateSchoolBusDriverConfig(
                                                driverName = inlineDriverName,
                                                driverPhone = inlineDriverPhone,
                                                vehicleNumber = inlineVehicleNumber,
                                                allowParentToViewDriverIdentity = it,
                                                routeAreaName = inlineRouteArea,
                                                driverIdentityDetails = inlineIdentityDetails,
                                                vehicleTypeAndColor = inlineVehicleTypeAndColor,
                                                driverUsername = driverUserField,
                                                driverPassword = driverPassField,
                                                isDriverAccountEnabled = driverAccEnabled
                                            )
                                        },
                                        modifier = Modifier.testTag("allow_parent_view_driver_identity_switch"),
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFF059669)
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val newId = "route_${System.currentTimeMillis()}"
                                        editingRouteId = newId
                                        val nextDriverUser = FirebaseConfigConstants.applySchoolPrefix(
                                            schoolConfig.schoolId,
                                            "driver${registeredFleetList.size + 1}"
                                        )
                                        val userToSave = if (registeredFleetList.any { it.driverUsername.equals(driverUserField.trim(), ignoreCase = true) }) {
                                            nextDriverUser
                                        } else {
                                            driverUserField.trim().ifBlank { nextDriverUser }
                                        }
                                        driverUserField = userToSave
                                        viewModel.addOrUpdateBusRouteFleetItem(
                                            routeId = newId,
                                            routeAreaName = inlineRouteArea.trim(),
                                            vehicleTypeAndColor = inlineVehicleTypeAndColor.trim(),
                                            vehiclePlateNumber = inlineVehicleNumber.trim(),
                                            driverName = inlineDriverName.trim(),
                                            driverPhone = inlineDriverPhone.trim(),
                                            driverIdentityDetails = inlineIdentityDetails.trim(),
                                            driverUsername = userToSave,
                                            driverPassword = driverPassField.trim().ifBlank { "2026" },
                                            isDriverAccountEnabled = driverAccEnabled
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("add_new_bus_route_fleet_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, Color(0xFF059669))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "+ إضافة كخط ومركبة جديدة",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF065F46)
                                    )
                                }

                                Button(
                                    onClick = {
                                        val targetId = editingRouteId.ifBlank {
                                            registeredFleetList.firstOrNull()?.id ?: "route_primary_1"
                                        }
                                        editingRouteId = targetId
                                        viewModel.addOrUpdateBusRouteFleetItem(
                                            routeId = targetId,
                                            routeAreaName = inlineRouteArea.trim(),
                                            vehicleTypeAndColor = inlineVehicleTypeAndColor.trim(),
                                            vehiclePlateNumber = inlineVehicleNumber.trim(),
                                            driverName = inlineDriverName.trim(),
                                            driverPhone = inlineDriverPhone.trim(),
                                            driverIdentityDetails = inlineIdentityDetails.trim(),
                                            driverUsername = driverUserField.trim(),
                                            driverPassword = driverPassField.trim(),
                                            isDriverAccountEnabled = driverAccEnabled
                                        )
                                        viewModel.updateSchoolBusDriverConfig(
                                            driverName = inlineDriverName,
                                            driverPhone = inlineDriverPhone,
                                            vehicleNumber = inlineVehicleNumber,
                                            allowParentToViewDriverIdentity = inlineAllowIdentity,
                                            routeAreaName = inlineRouteArea,
                                            driverIdentityDetails = inlineIdentityDetails,
                                            vehicleTypeAndColor = inlineVehicleTypeAndColor,
                                            driverUsername = driverUserField.trim(),
                                            driverPassword = driverPassField.trim(),
                                            isDriverAccountEnabled = driverAccEnabled
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("save_driver_and_route_settings_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF059669),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "حفظ واعتماد الخط والسائق",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // بطاقة صلاحيات الكادر التدريسي في إعدادات النقل (منح/سحب صفة مشرف نقل فورياً في Firebase)
                item {
                    val eligibleTeachersForTransport = remember(accounts, schoolConfig.schoolId) {
                        accounts.filter { acc ->
                            acc.role == UserRole.TEACHER &&
                                !acc.isEffectiveBusDriver &&
                                (acc.schoolId.isBlank() || acc.schoolId == schoolConfig.schoolId)
                        }
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("transport_settings_staff_rbac_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.1.dp, DeepEmerald.copy(alpha = 0.28f))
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFD1FAE5),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.VerifiedUser,
                                                contentDescription = null,
                                                tint = DeepEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "صلاحيات الكادر (مشرفو النقل)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeepForestGreen
                                        )
                                        Text(
                                            text = "منح أو سحب صلاحية التحكم بحركة النقل والخطوط للأساتذة فوراً",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF475569)
                                        )
                                    }
                                }
                            }

                            if (eligibleTeachersForTransport.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "لا توجد حسابات كادر تدريسي مسجلة حالياً لمنحها صلاحية الإشراف على النقل.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF64748B),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                eligibleTeachersForTransport.forEach { staffAcc ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (staffAcc.canManageTransport) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                                        border = BorderStroke(
                                            1.dp,
                                            if (staffAcc.canManageTransport) DeepEmerald.copy(alpha = 0.45f) else Color(0xFFE2E8F0)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = staffAcc.fullName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = DeepForestGreen,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (staffAcc.canManageTransport) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = DeepEmerald
                                                        ) {
                                                            Text(
                                                                text = "مشرف نقل",
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = Color.White,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "منح صلاحية التحكم بحركة النقل والخطوط",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF475569),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Switch(
                                                checked = staffAcc.canManageTransport,
                                                onCheckedChange = { enabled ->
                                                    viewModel.setTeacherTransportManagementPermission(staffAcc.id, enabled)
                                                },
                                                modifier = Modifier.testTag("transport_settings_teacher_switch_${staffAcc.id}")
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
            // التبويب 2 (1): مراقبة المركبات والباركود اللحظية
            // =========================================================================
            if (canControlFleet && selectedTransportAdminTab == 1) {
                item {
                    val registeredVehicles = remember(
                        schoolConfig.registeredBusRoutes,
                        schoolConfig.busRouteAreaName,
                        schoolConfig.busVehicleTypeAndColor,
                        schoolConfig.busVehicleNumber,
                        schoolConfig.busDriverName,
                        schoolConfig.busDriverPhone,
                        schoolConfig.busDriverUsername,
                        schoolConfig.busDriverPassword,
                        schoolConfig.isDriverAccountEnabled
                    ) {
                        schoolConfig.effectiveBusRoutesList
                    }
                    var expandedVehicleIds by remember(registeredVehicles) {
                        mutableStateOf(registeredVehicles.map { it.id }.toSet())
                    }
                    val effectiveBusEventToday = remember(
                        schoolConfig.activeBusEvent,
                        schoolConfig.activeBusEventDateIso,
                        todayIso
                    ) {
                        schoolConfig.effectiveActiveBusEventForDate(todayIso)
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("registered_vehicles_live_boarding_section"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        border = BorderStroke(1.4.dp, Color(0xFF059669).copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF042F24),
                                        border = BorderStroke(1.dp, Color(0xFFFBBF24)),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.DirectionsBus,
                                                contentDescription = null,
                                                tint = Color(0xFFFDE68A),
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "متابعة المركبات وحركة الطلبة اليوم",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF065F46)
                                        )
                                        Text(
                                            text = "متابعة يومية منظمة لحالة كل مركبة وصعود ووصول الطلبة ليوم ($todayIso)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            registeredVehicles.forEachIndexed { vIdx, vehicleItem ->
                                val isOnlyVehicle = registeredVehicles.size == 1
                                val vehicleStudents = remember(subscribedStudents, vehicleItem, isOnlyVehicle) {
                                    val matched = subscribedStudents.filter { stu ->
                                        vehicleItem.matchesStudent(stu, isOnlyRouteInSchool = isOnlyVehicle)
                                    }
                                    if (matched.isEmpty() && vIdx == 0) {
                                        // Include subscribed students not yet explicitly linked to another route
                                        val otherRoutes = registeredVehicles.filter { it.id != vehicleItem.id }
                                        subscribedStudents.filter { stu ->
                                            otherRoutes.none { other -> other.matchesStudent(stu, isOnlyRouteInSchool = false) }
                                        }
                                    } else {
                                        matched
                                    }
                                }
                                val totalVehicleStudents = vehicleStudents.size
                                val boardedByQrCount = vehicleStudents.count { it.isBoardedMorningToday(todayIso) }
                                val alightedByQrCount = vehicleStudents.count { it.isDepartedReturnToday(todayIso) }
                                val isExpanded = expandedVehicleIds.contains(vehicleItem.id)
                                val linkedDriverUser = vehicleItem.driverUsername.ifBlank {
                                    schoolConfig.busDriverUsername.ifBlank {
                                        FirebaseConfigConstants.applySchoolPrefix(schoolConfig.schoolId, "driver${vIdx + 1}")
                                    }
                                }
                                val vehicleResolvedStatus = vehicleItem.resolveTransportStatus(
                                    holidayLabel = todayHolidayLabel,
                                    nowMillis = fleetClockTickMillis
                                )
                                val currentVehicleStatusLabel = when {
                                    vehicleResolvedStatus.operationalState == TransportOperationalState.HOLIDAY_STOPPED ->
                                        "عطلة رسمية"
                                    vehicleResolvedStatus.operationalState == TransportOperationalState.STANDBY_OFF_HOURS ->
                                        "وضع الاستعداد"
                                    vehicleResolvedStatus.activeEvent == BusEventType.MORNING_DEPARTURE ->
                                        "في الطريق"
                                    vehicleResolvedStatus.activeEvent == BusEventType.ARRIVED_AT_SCHOOL ->
                                        "وصلت للمدرسة"
                                    vehicleResolvedStatus.activeEvent == BusEventType.RETURN_HOME_DEPARTURE ->
                                        "في رحلة العودة"
                                    else -> "وضع الاستعداد"
                                }
                                val statusBadgeBg = when {
                                    vehicleResolvedStatus.operationalState == TransportOperationalState.HOLIDAY_STOPPED ->
                                        Color(0xFFFEF3C7)
                                    vehicleResolvedStatus.operationalState == TransportOperationalState.STANDBY_OFF_HOURS ->
                                        Color.White.copy(alpha = 0.20f)
                                    vehicleResolvedStatus.activeEvent == BusEventType.ARRIVED_AT_SCHOOL ->
                                        Color(0xFFD1FAE5)
                                    vehicleResolvedStatus.activeEvent == BusEventType.RETURN_HOME_DEPARTURE ->
                                        Color(0xFFFEF3C7)
                                    else -> Color(0xFFD1FAE5)
                                }
                                val statusBadgeTextColor = when {
                                    vehicleResolvedStatus.operationalState == TransportOperationalState.HOLIDAY_STOPPED ->
                                        Color(0xFF92400E)
                                    vehicleResolvedStatus.operationalState == TransportOperationalState.STANDBY_OFF_HOURS ->
                                        Color.White
                                    vehicleResolvedStatus.activeEvent == BusEventType.RETURN_HOME_DEPARTURE ->
                                        Color(0xFF92400E)
                                    else -> Color(0xFF065F46)
                                }

                                // Clean Light-Surface Vehicle Monitoring Card matching Dashboard identity
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("live_vehicle_monitor_card_${vehicleItem.id}"),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                    border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // 1) Sleek Emerald Gradient Header Strip: Route Name + Status Pill in one tidy row
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(Color(0xFF059669), Color(0xFF047857))
                                                    )
                                                )
                                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DirectionsBus,
                                                        contentDescription = null,
                                                        tint = Color(0xFFFDE68A),
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                    Text(
                                                        text = "خط: ${vehicleItem.routeAreaName.ifBlank { "الخط الصباحي والمسائي المعتمد" }}",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = statusBadgeBg
                                                ) {
                                                    Text(
                                                        text = currentVehicleStatusLabel,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = statusBadgeTextColor,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // 2) Compact Structured Vehicle & Driver Info Chips
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color(0xFFF8FAFC),
                                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.DirectionsBus,
                                                                contentDescription = null,
                                                                tint = Color(0xFF059669),
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Text(
                                                                text = "${vehicleItem.vehicleTypeAndColor.ifBlank { "باص مدرسي" }} • ${vehicleItem.vehiclePlateNumber.ifBlank { "معتمدة" }}",
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color(0xFFF0FDF4),
                                                        border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Person,
                                                                contentDescription = null,
                                                                tint = Color(0xFF047857),
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = vehicleItem.driverName.ifBlank { "السائق المعتمد" },
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFF065F46),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color(0xFFF8FAFC),
                                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Phone,
                                                                contentDescription = null,
                                                                tint = Color(0xFF047857),
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text(
                                                                text = vehicleItem.driverPhone.ifBlank { linkedDriverUser },
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // 3) 3 Symmetrical Fixed-Height KPI Boxes (76.dp, Calm Platform Tints, Zero Brown)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                // Box 1: إجمالي الطلبة
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(76.dp)
                                                        .testTag("vehicle_total_students_counter_${vehicleItem.id}"),
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color(0xFFF0FDF4),
                                                    border = BorderStroke(1.dp, Color(0xFFBBF7D0))
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Text(
                                                            text = "إجمالي الطلبة",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF047857),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            textAlign = TextAlign.Center
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "$totalVehicleStudents طالب",
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color(0xFF064E3B),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }

                                                // Box 2: صعدوا للمركبة
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(76.dp)
                                                        .testTag("vehicle_boarded_qr_counter_${vehicleItem.id}"),
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color(0xFFECFDF5),
                                                    border = BorderStroke(1.dp, Color(0xFF6EE7B7))
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Text(
                                                            text = "صعدوا للمركبة",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF047857),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            textAlign = TextAlign.Center
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "$boardedByQrCount من $totalVehicleStudents",
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color(0xFF059669),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }

                                                // Box 3: وصلوا بأمان
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(76.dp)
                                                        .testTag("vehicle_alighted_qr_counter_${vehicleItem.id}"),
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color(0xFFFFFBEB),
                                                    border = BorderStroke(1.dp, Color(0xFFFCD34D))
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Text(
                                                            text = "وصلوا بأمان",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFB45309),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            textAlign = TextAlign.Center
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "$alightedByQrCount من $totalVehicleStudents",
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color(0xFF92400E),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }

                                            // 4) Expandable Daily Student Boarding List ("متابعة ركوب الطلبة اليوم")
                                            Surface(
                                                onClick = {
                                                    expandedVehicleIds = if (isExpanded) {
                                                        expandedVehicleIds - vehicleItem.id
                                                    } else {
                                                        expandedVehicleIds + vehicleItem.id
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_vehicle_students_list_${vehicleItem.id}"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color(0xFFF0FDF4),
                                                border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "متابعة ركوب الطلبة اليوم ($totalVehicleStudents طالب)",
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF065F46)
                                                    )
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                        contentDescription = null,
                                                        tint = Color(0xFF047857)
                                                    )
                                                }
                                            }

                                            if (isExpanded) {
                                                if (vehicleStudents.isEmpty()) {
                                                    Text(
                                                        text = "لا يوجد طلبة مسجلون في هذه المركبة حالياً • يمكنك شمول الطلبة بالخط من تبويب طلاب النقل المدرسي.",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(vertical = 4.dp)
                                                    )
                                                } else {
                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        vehicleStudents.forEach { stu ->
                                                            val isBoardedToday = stu.isBoardedMorningToday(todayIso)
                                                            val isDepartedToday = stu.isDepartedReturnToday(todayIso)
                                                            val morningScanTime = stu.getMorningBoardedTimeToday(todayIso)
                                                            val returnScanTime = stu.getReturnDepartedTimeToday(todayIso)
                                                            val liveStatusBadgeText = when {
                                                                isDepartedToday -> "وصل بأمان${if (returnScanTime.isNotBlank()) " • ${formatBusTimestampPretty(returnScanTime)}" else ""}"
                                                                isBoardedToday -> "في المركبة${if (morningScanTime.isNotBlank()) " • ${formatBusTimestampPretty(morningScanTime)}" else ""}"
                                                                else -> "في الانتظار"
                                                            }
                                                            val liveStatusBadgeBg = when {
                                                                isDepartedToday -> Color(0xFFFEF3C7)
                                                                isBoardedToday -> Color(0xFFD1FAE5)
                                                                else -> Color(0xFFF1F5F9)
                                                            }
                                                            val liveStatusTextColor = when {
                                                                isDepartedToday -> Color(0xFF92400E)
                                                                isBoardedToday -> Color(0xFF065F46)
                                                                else -> Color(0xFF475569)
                                                            }
                                                            val rowBorderColor = when {
                                                                isDepartedToday -> Color(0xFFFCD34D)
                                                                isBoardedToday -> Color(0xFF6EE7B7)
                                                                else -> Color(0xFFE2E8F0)
                                                            }

                                                            Surface(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .testTag("vehicle_live_student_row_${vehicleItem.id}_${stu.id}"),
                                                                shape = RoundedCornerShape(12.dp),
                                                                color = Color(0xFFFAFFFD),
                                                                border = BorderStroke(1.dp, rowBorderColor)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Column(modifier = Modifier.weight(1f)) {
                                                                        Text(
                                                                            text = stu.fullNameWithFather,
                                                                            fontSize = 13.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                        Text(
                                                                            text = "${ArabicTextNormalizer.cleanPureClassName(stu.gradeClass)} - شعبة ${ArabicTextNormalizer.cleanPureSectionName(stu.sectionName)}",
                                                                            fontSize = 11.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = Color(0xFF047857)
                                                                        )
                                                                    }

                                                                    Spacer(modifier = Modifier.width(8.dp))

                                                                    Surface(
                                                                        shape = RoundedCornerShape(50),
                                                                        color = liveStatusBadgeBg,
                                                                        border = BorderStroke(0.8.dp, rowBorderColor)
                                                                    ) {
                                                                        Text(
                                                                            text = liveStatusBadgeText,
                                                                            fontSize = 10.5.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = liveStatusTextColor,
                                                                            maxLines = 1,
                                                                            softWrap = false,
                                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // سجل الطلاب المشتركين بالخط (للمدير والمشرف فقط!)
            // =========================================================================
            // التبويب 4 (3): طلاب النقل المدرسي
            // =========================================================================
            if (selectedTransportAdminTab == 3) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "قائمة الطلاب المشمولين بالنقل المدرسي",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF065F46)
                                )
                                Text(
                                    text = "مقسمون حسب الصف والشعبة (${filteredSubscribedStudents.size} طالب مشترك)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = { showAddStudentToBusDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF059669),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("add_student_to_bus_line_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+ شمول طالب بالخط",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("بحث باسم الطالب أو اسم الخط أو هاتف ولي الأمر...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (availableClasses.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedClassFilter == "الكل",
                                        onClick = { selectedClassFilter = "الكل" },
                                        label = { Text("جميع الصفوف (${subscribedStudents.size})", fontWeight = FontWeight.Bold) }
                                    )
                                }
                                items(availableClasses) { clsName ->
                                    FilterChip(
                                        selected = selectedClassFilter == clsName,
                                        onClick = { selectedClassFilter = clsName },
                                        label = { Text(clsName, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (groupedByClassAndSection.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsBus,
                                contentDescription = null,
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "لا يوجد طلاب مشمولون بخدمة النقل المدرسي حالياً",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF065F46),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "يمكنك شمول أي طالب بالخط من نافذة إضافة/تعديل الطالب أو عبر زر (+ شمول طالب بالخط) أعلاه.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF047857),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                groupedByClassAndSection.entries.forEach { (classSecTitle, classStudents) ->
                    item(key = "bus_group_header_$classSecTitle") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF064E3B)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = classSecTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFDE68A).copy(alpha = 0.20f)
                                ) {
                                    Text(
                                        text = "${classStudents.size} طالب",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFDE68A),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(classStudents, key = { "bus_sub_stu_${it.id}" }) { stu ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Base64AvatarImage(
                                        base64Data = stu.photoBase64,
                                        fallbackIcon = Icons.Filled.DirectionsBus,
                                        contentDescription = stu.fullNameWithFather,
                                        size = 44.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = stu.fullNameWithFather,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFECFDF5),
                                            border = BorderStroke(1.dp, Color(0xFF6EE7B7))
                                        ) {
                                            Text(
                                                text = "الخط: ${stu.busRouteName.ifBlank { "الخط الصباحي والمسائي" }}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF047857),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "ولي الأمر: ${stu.parentName} • هاتف: ${stu.parentPhone.ifBlank { "غير مسجل" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateStudentBusSubscription(
                                            studentId = stu.id,
                                            isSubscribed = false,
                                            busRouteName = stu.busRouteName
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("cancel_bus_sub_${stu.id}")
                                ) {
                                    Text(
                                        text = "إلغاء الشمول",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFDC2626),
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
    }

    // نافذة بطاقة الهوية الرسمية الموثقة للسائق المعتمد (مع أزرار تبديل سريع بين جميع السائقين المسجلين)
    if (showVerifiedDriverIdModal) {
        val targetStu = myChildForParent
        val allModalRoutes = remember(
            schoolConfig.registeredBusRoutes,
            schoolConfig.busRouteAreaName,
            schoolConfig.busVehicleTypeAndColor,
            schoolConfig.busVehicleNumber,
            schoolConfig.busDriverName,
            schoolConfig.busDriverPhone,
            schoolConfig.busDriverIdentityDetails
        ) {
            schoolConfig.effectiveBusRoutesList
        }
        val initialMatchedRoute = remember(targetStu, allModalRoutes) {
            allModalRoutes.firstOrNull {
                (targetStu != null && targetStu.busRouteId.isNotBlank() && it.id == targetStu.busRouteId) ||
                    (targetStu != null && targetStu.busRouteName.isNotBlank() && it.routeAreaName == targetStu.busRouteName)
            } ?: allModalRoutes.firstOrNull()
        }
        var selectedModalDriverRouteId by remember(initialMatchedRoute?.id) {
            mutableStateOf(initialMatchedRoute?.id.orEmpty())
        }
        val matchedRouteForModal = allModalRoutes.firstOrNull { it.id == selectedModalDriverRouteId }
            ?: initialMatchedRoute

        val dName = matchedRouteForModal?.driverName?.takeIf { it.isNotBlank() }
            ?: schoolConfig.busDriverName.takeIf { it.isNotBlank() }
            ?: targetStu?.busDriverName?.takeIf { it.isNotBlank() }
            ?: "السائق المعتمد للخط المدرسي"
        val dPhone = matchedRouteForModal?.driverPhone?.takeIf { it.isNotBlank() }
            ?: schoolConfig.busDriverPhone.takeIf { it.isNotBlank() }
            ?: targetStu?.busDriverPhone?.takeIf { it.isNotBlank() }
            ?: schoolConfig.phone
        val dVehicle = matchedRouteForModal?.vehiclePlateNumber?.takeIf { it.isNotBlank() }
            ?: targetStu?.busVehicleNumber?.takeIf { it.isNotBlank() }
            ?: schoolConfig.busVehicleNumber.ifBlank { "مركبة النقل المدرسي الحديثة" }
        val dRoute = matchedRouteForModal?.routeAreaName?.takeIf { it.isNotBlank() && it != "الخط الصباحي والمسائي" }
            ?: targetStu?.busRouteName?.takeIf { it.isNotBlank() && it != "الخط الصباحي والمسائي" }
            ?: schoolConfig.busRouteAreaName.takeIf { it.isNotBlank() }
            ?: targetStu?.busRouteName?.ifBlank { "الخط الصباحي والمسائي المعتمد" }
            ?: "الخط الصباحي والمسائي المعتمد"
        val dIdentityDetails = matchedRouteForModal?.driverIdentityDetails?.takeIf { it.isNotBlank() }
            ?: schoolConfig.busDriverIdentityDetails.ifBlank { "هوية وإجازة سوق عمومية موثقة لدى إدارة المدرسة" }

        AlertDialog(
            onDismissRequest = { showVerifiedDriverIdModal = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = Color(0xFF059669)
                    )
                    Text(
                        text = "بطاقة هوية السائق المعتمد",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF064E3B)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allModalRoutes.size > 1 && canControlFleet) {
                        Text(
                            text = "اختر السائق لعرض بطاقة هويته الموثقة:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF065F46)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(allModalRoutes, key = { "verified_id_chip_${it.id}" }) { rItem ->
                                FilterChip(
                                    selected = selectedModalDriverRouteId == rItem.id,
                                    onClick = { selectedModalDriverRouteId = rItem.id },
                                    label = {
                                        Text(
                                            text = rItem.driverName.ifBlank { rItem.routeAreaName.ifBlank { "سائق معتمد" } },
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verified_driver_identity_dialog_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF042F24),
                        border = BorderStroke(1.5.dp, Color(0xFFFBBF24))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Driver Avatar / Photo with Golden Ring
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF065F46),
                                border = BorderStroke(2.dp, Color(0xFFFDE68A)),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Base64AvatarImage(
                                        base64Data = schoolConfig.busDriverPhotoBase64,
                                        fallbackIcon = Icons.Filled.Person,
                                        contentDescription = dName,
                                        size = 68.dp
                                    )
                                }
                            }

                            Text(
                                text = dName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            // Official School Administration Verification Stamp
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFDE68A).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "ختم توثيق واعتماد إدارة (${schoolConfig.schoolName})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFDE68A)
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFF10B981).copy(alpha = 0.35f))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "الخط والمنطقة: $dRoute",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFA7F3D0)
                                )
                                Text(
                                    text = "نوع ورقم المركبة: $dVehicle",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "تفاصيل الهوية: $dIdentityDetails",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE2E8F0)
                                )
                                Text(
                                    text = "رقم هاتف السائق: ${dPhone.ifBlank { "متاح عبر إدارة المدرسة" }}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A)
                                )
                            }

                            if (dPhone.isNotBlank()) {
                                Button(
                                    onClick = { ExternalIntents.dialPhoneNumber(context, dPhone) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF10B981),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "اتصال مباشر بالسائق المعتمد",
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVerifiedDriverIdModal = false }) {
                    Text("إغلاق البطاقة", fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }

    // نافذة هوية السائق وإعدادات بيانات السائقين المعتمدين (مع أزرار تبديل سريع بين جميع السائقين المسجلين للمدير)
    if (showEditDriverSettingsModal && isAdmin) {
        val allRegisteredDriversRoutes = remember(
            schoolConfig.registeredBusRoutes,
            schoolConfig.busRouteAreaName,
            schoolConfig.busVehicleTypeAndColor,
            schoolConfig.busVehicleNumber,
            schoolConfig.busDriverName,
            schoolConfig.busDriverPhone,
            schoolConfig.busDriverIdentityDetails
        ) {
            schoolConfig.effectiveBusRoutesList
        }
        val initialEditRoute = remember(allRegisteredDriversRoutes, selectedTripTargetRouteId) {
            allRegisteredDriversRoutes.firstOrNull { it.id == selectedTripTargetRouteId }
                ?: allRegisteredDriversRoutes.firstOrNull()
        }
        var modalEditingRouteId by remember(initialEditRoute?.id) {
            mutableStateOf(initialEditRoute?.id.orEmpty())
        }
        var editDriverName by remember(initialEditRoute) {
            mutableStateOf(initialEditRoute?.driverName ?: schoolConfig.busDriverName)
        }
        var editDriverPhone by remember(initialEditRoute) {
            mutableStateOf(initialEditRoute?.driverPhone ?: schoolConfig.busDriverPhone)
        }
        var editVehicleTypeAndColor by remember(initialEditRoute) {
            mutableStateOf(initialEditRoute?.vehicleTypeAndColor ?: schoolConfig.busVehicleTypeAndColor)
        }
        var editVehicleNumber by remember(initialEditRoute) {
            mutableStateOf(initialEditRoute?.vehiclePlateNumber ?: schoolConfig.busVehicleNumber)
        }
        var editRouteArea by remember(initialEditRoute) {
            mutableStateOf(initialEditRoute?.routeAreaName ?: schoolConfig.busRouteAreaName)
        }
        var editIdentityDetails by remember(initialEditRoute) {
            mutableStateOf(
                initialEditRoute?.driverIdentityDetails?.ifBlank { null }
                    ?: schoolConfig.busDriverIdentityDetails
            )
        }
        var editAllowIdentity by remember(schoolConfig) {
            mutableStateOf(schoolConfig.allowParentToViewDriverIdentity)
        }

        AlertDialog(
            onDismissRequest = { showEditDriverSettingsModal = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Badge, contentDescription = null, tint = Color(0xFF059669))
                    Text("هوية السائق وبيانات المركبات المسجلة", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allRegisteredDriversRoutes.isNotEmpty()) {
                        Text(
                            text = "اختر السائق لعرض وتعديل بطاقة هويته ومركبته:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF065F46)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("driver_identity_modal_switcher_row")
                        ) {
                            items(allRegisteredDriversRoutes, key = { "edit_driver_chip_${it.id}" }) { rItem ->
                                val isThisDriverSelected = modalEditingRouteId == rItem.id
                                val chipLabel = "${rItem.driverName.ifBlank { "سائق" }} (${rItem.routeAreaName.ifBlank { "خط المدرسة" }})"
                                FilterChip(
                                    selected = isThisDriverSelected,
                                    onClick = {
                                        modalEditingRouteId = rItem.id
                                        editDriverName = rItem.driverName
                                        editDriverPhone = rItem.driverPhone
                                        editVehicleTypeAndColor = rItem.vehicleTypeAndColor
                                        editVehicleNumber = rItem.vehiclePlateNumber
                                        editRouteArea = rItem.routeAreaName
                                        editIdentityDetails = rItem.driverIdentityDetails.ifBlank {
                                            schoolConfig.busDriverIdentityDetails
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = chipLabel,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF065F46),
                                        selectedLabelColor = Color(0xFFFDE68A)
                                    ),
                                    modifier = Modifier.testTag("driver_identity_chip_${rItem.id}")
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editDriverName,
                        onValueChange = { editDriverName = it },
                        label = { Text("اسم السائق الكامل") },
                        placeholder = { Text("أدخل اسم السائق الكامل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDriverPhone,
                        onValueChange = { editDriverPhone = it },
                        label = { Text("رقم هاتف السائق للاتصال المباشر") },
                        placeholder = { Text("أدخل رقم هاتف السائق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editVehicleTypeAndColor,
                        onValueChange = { editVehicleTypeAndColor = it },
                        label = { Text("نوع وموديل المركبة ولونها") },
                        placeholder = { Text("مثال: باص تويوتا حديث • أبيض وزمردي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editVehicleNumber,
                        onValueChange = { editVehicleNumber = it },
                        label = { Text("رقم لوحة المركبة") },
                        placeholder = { Text("أدخل رقم لوحة المركبة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editRouteArea,
                        onValueChange = { editRouteArea = it },
                        label = { Text("مسار / منطقة الخط") },
                        placeholder = { Text("أدخل اسم الخط أو المنطقة السكنية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editIdentityDetails,
                        onValueChange = { editIdentityDetails = it },
                        label = { Text("تفاصيل هوية السائق وإجازة السوق") },
                        placeholder = { Text("أدخل تفاصيل الهوية وإجازة السوق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFF059669))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "السماح لأولياء الأمور بكشف وعرض هوية السائق وتفاصيله",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF065F46),
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = editAllowIdentity,
                                onCheckedChange = { editAllowIdentity = it }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val existingRouteObj = allRegisteredDriversRoutes.firstOrNull { it.id == modalEditingRouteId }
                        viewModel.addOrUpdateBusRouteFleetItem(
                            routeId = modalEditingRouteId,
                            routeAreaName = editRouteArea,
                            vehicleTypeAndColor = editVehicleTypeAndColor,
                            vehiclePlateNumber = editVehicleNumber,
                            driverName = editDriverName,
                            driverPhone = editDriverPhone,
                            driverIdentityDetails = editIdentityDetails,
                            driverUsername = existingRouteObj?.driverUsername.orEmpty(),
                            driverPassword = existingRouteObj?.driverPassword.orEmpty(),
                            isDriverAccountEnabled = existingRouteObj?.isDriverAccountEnabled ?: true
                        )
                        viewModel.updateSchoolBusDriverConfig(
                            driverName = editDriverName,
                            driverPhone = editDriverPhone,
                            vehicleNumber = editVehicleNumber,
                            allowParentToViewDriverIdentity = editAllowIdentity,
                            routeAreaName = editRouteArea,
                            driverIdentityDetails = editIdentityDetails,
                            vehicleTypeAndColor = editVehicleTypeAndColor
                        )
                        showEditDriverSettingsModal = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text("حفظ واعتماد", fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDriverSettingsModal = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // One-Tap Modal to Add / Subscribe Any Student to the School Bus Line (for Principal / Supervisor)
    if (showAddStudentToBusDialog && canControlFleet) {
        val registeredFleetRoutes = remember(
            schoolConfig.registeredBusRoutes,
            schoolConfig.busRouteAreaName,
            schoolConfig.busVehicleTypeAndColor,
            schoolConfig.busVehicleNumber,
            schoolConfig.busDriverName,
            schoolConfig.busDriverPhone
        ) {
            schoolConfig.effectiveBusRoutesList
        }
        var modalSelectedRouteId by remember(registeredFleetRoutes) {
            mutableStateOf(registeredFleetRoutes.firstOrNull()?.id.orEmpty())
        }
        var modalSearch by remember { mutableStateOf("") }
        var modalRouteName by remember {
            mutableStateOf(
                registeredFleetRoutes.firstOrNull()?.routeAreaName
                    ?: schoolConfig.busRouteAreaName
            )
        }
        var modalVehicleTypeAndColor by remember {
            mutableStateOf(
                registeredFleetRoutes.firstOrNull()?.vehicleTypeAndColor
                    ?: schoolConfig.busVehicleTypeAndColor
            )
        }
        var modalVehicleNumber by remember {
            mutableStateOf(
                registeredFleetRoutes.firstOrNull()?.vehiclePlateNumber
                    ?: schoolConfig.busVehicleNumber
            )
        }
        var modalDriverName by remember {
            mutableStateOf(
                registeredFleetRoutes.firstOrNull()?.driverName
                    ?: schoolConfig.busDriverName.takeIf { it != "السائق المعتمد للخط المدرسي" }.orEmpty()
            )
        }
        var modalDriverPhone by remember {
            mutableStateOf(
                registeredFleetRoutes.firstOrNull()?.driverPhone
                    ?: schoolConfig.busDriverPhone
            )
        }
        val modalCandidates = remember(unsubscribedStudents, modalSearch) {
            val q = modalSearch.trim()
            if (q.isEmpty()) unsubscribedStudents
            else unsubscribedStudents.filter {
                it.fullNameWithFather.contains(q, ignoreCase = true) ||
                    it.gradeClass.contains(q, ignoreCase = true)
            }
        }

        AlertDialog(
            onDismissRequest = { showAddStudentToBusDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.DirectionsBus, contentDescription = null, tint = Color(0xFF059669))
                    Text("شمول طالب بخدمة النقل المدرسي", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (registeredFleetRoutes.isNotEmpty()) {
                        Text(
                            text = "اختر الخط والمركبة من خطوط المدرسة المعتمدة:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF065F46)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(registeredFleetRoutes, key = { "modal_route_chip_${it.id}" }) { rItem ->
                                FilterChip(
                                    selected = modalSelectedRouteId == rItem.id,
                                    onClick = {
                                        modalSelectedRouteId = rItem.id
                                        modalRouteName = rItem.routeAreaName
                                        modalVehicleTypeAndColor = rItem.vehicleTypeAndColor
                                        modalVehicleNumber = rItem.vehiclePlateNumber
                                        modalDriverName = rItem.driverName
                                        modalDriverPhone = rItem.driverPhone
                                    },
                                    label = {
                                        Text(
                                            text = "${rItem.routeAreaName.ifBlank { "خط المدرسة" }} (${rItem.vehiclePlateNumber.ifBlank { "معتمد" }})",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = modalRouteName,
                        onValueChange = { modalRouteName = it },
                        label = { Text("مسار الخط أو المنطقة السكنية") },
                        placeholder = { Text("أدخل اسم الخط أو المنطقة السكنية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = modalVehicleTypeAndColor,
                        onValueChange = { modalVehicleTypeAndColor = it },
                        label = { Text("نوع وموديل المركبة ولونها") },
                        placeholder = { Text("مثال: باص تويوتا حديث • أبيض وزمردي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = modalDriverName,
                            onValueChange = { modalDriverName = it },
                            label = { Text("اسم السائق") },
                            placeholder = { Text("اسم السائق") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = modalVehicleNumber,
                            onValueChange = { modalVehicleNumber = it },
                            label = { Text("رقم لوحة المركبة") },
                            placeholder = { Text("رقم اللوحة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = modalSearch,
                        onValueChange = { modalSearch = it },
                        label = { Text("ابحث عن اسم الطالب لشموله بالخط...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (modalCandidates.isEmpty()) {
                        Text(
                            text = "جميع الطلاب المسجلين مشمولون بالخط أو لا يوجد طالب مطابق للبحث.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            items(modalCandidates, key = { "enroll_bus_cand_${it.id}" }) { cand ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cand.fullNameWithFather,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = "${ArabicTextNormalizer.cleanPureClassName(cand.gradeClass)} - شعبة ${ArabicTextNormalizer.cleanPureSectionName(cand.sectionName)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.updateStudentBusSubscription(
                                                    studentId = cand.id,
                                                    isSubscribed = true,
                                                    busRouteName = modalRouteName.trim().ifBlank {
                                                        schoolConfig.busRouteAreaName.ifBlank { "الخط الصباحي والمسائي" }
                                                    },
                                                    busDriverName = modalDriverName.trim(),
                                                    busDriverPhone = modalDriverPhone.trim(),
                                                    busVehicleNumber = modalVehicleNumber.trim(),
                                                    busRouteId = modalSelectedRouteId.trim(),
                                                    busVehicleTypeAndColor = modalVehicleTypeAndColor.trim()
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF059669),
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "شمول بالخط",
                                                fontSize = 11.5.sp,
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
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddStudentToBusDialog = false }) {
                    Text("إغلاق", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

/**
 * أنميشن فيكتور ثلاثي الأبعاد فائق الاحترافية بمنحنيات بيزيير لباص مدرسي حديث
 * (3D Isometric Bezier School Bus & Modern Fleet Animation)
 * بهيكل زمردي وذهبي وإضاءة أمامية حية وعجلات تدور بنعومة فوق مسار متموج.
 */
@Composable
private fun ThreeDIsometricBezierSchoolBusHeroAnimation(
    modifier: Modifier = Modifier.size(110.dp)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_3d_bezier_school_bus_anim")
    val busFloatY by infiniteTransition.animateFloat(
        initialValue = -3.8f,
        targetValue = 3.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_bus_float_y"
    )
    val wheelRotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_bus_wheel_rotation"
    )
    val headlightGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_bus_headlight_glow"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.54f + busFloatY

        // 1) Soft Radial Emerald & Gold Volumetric Backdrop
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF34D399).copy(alpha = 0.35f),
                    Color(0xFFFDE68A).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.54f),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(cx, h * 0.54f)
        )

        // 2) Wavy Bezier Track Underneath the 3D Coach
        val waveRoadPath = Path().apply {
            moveTo(w * 0.05f, h * 0.80f)
            cubicTo(
                w * 0.34f, h * 0.70f,
                w * 0.66f, h * 0.88f,
                w * 0.95f, h * 0.76f
            )
        }
        drawPath(
            path = waveRoadPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF6EE7B7), Color(0xFFFDE68A), Color(0xFF34D399))
            ),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // 3) Live Volumetric Headlight Beams Projecting Forward (Leftward in RTL)
        val beamConePath = Path().apply {
            moveTo(w * 0.19f, cy + h * 0.06f)
            lineTo(w * 0.01f, cy - h * 0.06f)
            lineTo(w * 0.01f, cy + h * 0.20f)
            close()
        }
        drawPath(
            path = beamConePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFEF08A).copy(alpha = headlightGlowAlpha)
                ),
                startX = 0f,
                endX = w * 0.20f
            )
        )

        // 4) 3D Isometric Bezier Modern School Bus Body (Emerald & Gold Luxury Coach)
        // Upper 3D Roof Deck
        val roofDeckPath = Path().apply {
            moveTo(w * 0.24f, cy - h * 0.20f)
            cubicTo(
                w * 0.42f, cy - h * 0.28f,
                w * 0.66f, cy - h * 0.28f,
                w * 0.82f, cy - h * 0.18f
            )
            lineTo(w * 0.86f, cy - h * 0.10f)
            lineTo(w * 0.20f, cy - h * 0.10f)
            close()
        }
        drawPath(
            path = roofDeckPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A), Color(0xFFF59E0B))
            )
        )

        // Main Aerodynamic 3D Coach Hull (Cubic Bezier Curves)
        val coachHullPath = Path().apply {
            moveTo(w * 0.16f, cy + h * 0.16f)
            cubicTo(
                w * 0.14f, cy + h * 0.02f,
                w * 0.17f, cy - h * 0.12f,
                w * 0.24f, cy - h * 0.16f
            )
            cubicTo(
                w * 0.45f, cy - h * 0.20f,
                w * 0.68f, cy - h * 0.19f,
                w * 0.84f, cy - h * 0.14f
            )
            cubicTo(
                w * 0.90f, cy - h * 0.08f,
                w * 0.90f, cy + h * 0.06f,
                w * 0.86f, cy + h * 0.16f
            )
            close()
        }
        drawPath(
            path = coachHullPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF10B981),
                    Color(0xFF059669),
                    Color(0xFF064E3B)
                ),
                startY = cy - h * 0.20f,
                endY = cy + h * 0.16f
            )
        )
        drawPath(
            path = coachHullPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A), Color(0xFF34D399), Color(0xFFF59E0B))
            ),
            style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round)
        )

        // Front 3D Panoramic Windshield + Side Windows
        val frontWindshieldPath = Path().apply {
            moveTo(w * 0.19f, cy + h * 0.01f)
            cubicTo(
                w * 0.19f, cy - h * 0.08f,
                w * 0.23f, cy - h * 0.13f,
                w * 0.32f, cy - h * 0.13f
            )
            lineTo(w * 0.32f, cy + h * 0.01f)
            close()
        }
        drawPath(
            path = frontWindshieldPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE0F2FE), Color(0xFF6EE7B7))
            )
        )

        for (winIdx in 0..2) {
            val wx = w * (0.36f + winIdx * 0.15f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE0F2FE), Color(0xFFA7F3D0))
                ),
                topLeft = Offset(wx, cy - h * 0.12f),
                size = Size(w * 0.12f, h * 0.13f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        // Royal Golden Bezier Trim Stripe along the Coach Body
        val goldStripePath = Path().apply {
            moveTo(w * 0.17f, cy + h * 0.06f)
            cubicTo(
                w * 0.40f, cy + h * 0.02f,
                w * 0.65f, cy + h * 0.09f,
                w * 0.86f, cy + h * 0.05f
            )
        }
        drawPath(
            path = goldStripePath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFD97706))
            ),
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
        )

        // Glowing Front LED Headlight
        drawCircle(
            color = Color(0xFFFFFBEB),
            radius = 3.8.dp.toPx(),
            center = Offset(w * 0.18f, cy + h * 0.08f)
        )

        // 5) Smoothly Rotating 3D Wheels with Golden Rims
        listOf(w * 0.32f, w * 0.72f).forEach { wheelX ->
            val wheelCenter = Offset(wheelX, cy + h * 0.17f)
            drawCircle(
                color = Color(0xFF0F172A),
                radius = 8.5.dp.toPx(),
                center = wheelCenter
            )
            drawCircle(
                color = Color(0xFFFBBF24),
                radius = 5.5.dp.toPx(),
                center = wheelCenter,
                style = Stroke(width = 1.6.dp.toPx())
            )
            rotate(degrees = wheelRotationDeg, pivot = wheelCenter) {
                drawLine(
                    color = Color(0xFFFDE68A),
                    start = Offset(wheelCenter.x - 4.5.dp.toPx(), wheelCenter.y),
                    end = Offset(wheelCenter.x + 4.5.dp.toPx(), wheelCenter.y),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFDE68A),
                    start = Offset(wheelCenter.x, wheelCenter.y - 4.5.dp.toPx()),
                    end = Offset(wheelCenter.x, wheelCenter.y + 4.5.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * إشعارات الصعود والنزول التفاعلية بتقنية بيزيير لدى ولي الأمر والطالب
 * (`Bezier Interactive Boarding Status Card`)
 */
@Composable
fun BezierInteractiveBoardingStatusCard(
    studentName: String,
    boardingStatus: String,
    boardingTimestamp: String,
    driverName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    morningBoardedTime: String = "",
    returnDepartedTime: String = "",
    routeName: String = "",
    vehicleDetails: String = ""
) {
    val isBoarded = boardingStatus.equals(BusBoardingScanMode.BOARDING.name, ignoreCase = true) ||
        boardingStatus.contains("BOARD", ignoreCase = true)
    val hasAnyScanToday = boardingTimestamp.isNotBlank() || morningBoardedTime.isNotBlank() || returnDepartedTime.isNotBlank()
    val infiniteTransition = rememberInfiniteTransition(label = "bezier_boarding_status_anim")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )
    val floatY by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    val statusHeadline = when {
        !hasAnyScanToday ->
            "حالة الطالب ($studentName) اليوم: بانتظار مسح باركود الصعود الصباحي مع السائق ($driverName)"
        isBoarded ->
            "صعد الطالب ($studentName) إلى الباص الآن بسلام • الساعة ${formatBusTimestampPretty(boardingTimestamp.ifBlank { morningBoardedTime })} مع السائق ($driverName)"
        else ->
            "غادر ونزل الطالب ($studentName) في رحلة العودة بسلام • الساعة ${formatBusTimestampPretty(boardingTimestamp.ifBlank { returnDepartedTime })}"
    }

    Card(
        onClick = onClick,
        modifier = modifier.testTag("bezier_interactive_boarding_status_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isBoarded) Color(0xFF042F24) else Color(0xFF064E3B)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.6.dp, Color(0xFFFBBF24))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Modern Detailed School Bus Vector Scene (Aerodynamic Coach with Glass Windows, Rotating Wheels & Headlights)
            val wheelSpinDeg by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "boarding_card_wheel_spin"
            )
            Canvas(
                modifier = Modifier.size(72.dp)
            ) {
                val w = size.width
                val h = size.height
                val cy = h * 0.54f + floatY.dp.toPx()

                // Ambient Safety Waves
                for (i in 0..1) {
                    val p = ((pulsePhase + i * 0.5f) % 1f)
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = (1f - p) * 0.24f),
                        radius = w * (0.28f + p * 0.20f),
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                // Bottom Wavy Road Track
                val waveTrack = Path().apply {
                    moveTo(w * 0.06f, h * 0.84f)
                    cubicTo(
                        w * 0.34f, h * 0.75f,
                        w * 0.66f, h * 0.91f,
                        w * 0.94f, h * 0.80f
                    )
                }
                drawPath(
                    path = waveTrack,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF6EE7B7), Color(0xFFFDE68A), Color(0xFF34D399))
                    ),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Forward Headlight Cone
                val headlightBeam = Path().apply {
                    moveTo(w * 0.16f, cy + h * 0.05f)
                    lineTo(w * 0.01f, cy - h * 0.05f)
                    lineTo(w * 0.01f, cy + h * 0.16f)
                    close()
                }
                drawPath(
                    path = headlightBeam,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFEF08A).copy(alpha = 0.65f)),
                        startX = 0f,
                        endX = w * 0.17f
                    )
                )

                // Upper Roof Deck
                val roofPath = Path().apply {
                    moveTo(w * 0.22f, cy - h * 0.20f)
                    cubicTo(
                        w * 0.42f, cy - h * 0.27f,
                        w * 0.68f, cy - h * 0.27f,
                        w * 0.84f, cy - h * 0.18f
                    )
                    lineTo(w * 0.87f, cy - h * 0.11f)
                    lineTo(w * 0.18f, cy - h * 0.11f)
                    close()
                }
                drawPath(
                    path = roofPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A), Color(0xFFF59E0B))
                    )
                )

                // Modern School Bus Aerodynamic Hull
                val busHullPath = Path().apply {
                    moveTo(w * 0.14f, cy + h * 0.16f)
                    cubicTo(
                        w * 0.12f, cy + h * 0.02f,
                        w * 0.15f, cy - h * 0.12f,
                        w * 0.22f, cy - h * 0.16f
                    )
                    cubicTo(
                        w * 0.44f, cy - h * 0.20f,
                        w * 0.68f, cy - h * 0.19f,
                        w * 0.85f, cy - h * 0.14f
                    )
                    cubicTo(
                        w * 0.91f, cy - h * 0.08f,
                        w * 0.91f, cy + h * 0.06f,
                        w * 0.87f, cy + h * 0.16f
                    )
                    close()
                }
                drawPath(
                    path = busHullPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF10B981), Color(0xFF059669), Color(0xFF064E3B))
                    )
                )
                drawPath(
                    path = busHullPath,
                    color = Color(0xFFFDE68A),
                    style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                )

                // Front Panoramic Windshield + 3 Illuminated Glass Windows
                val windshieldPath = Path().apply {
                    moveTo(w * 0.17f, cy + h * 0.01f)
                    cubicTo(
                        w * 0.17f, cy - h * 0.08f,
                        w * 0.21f, cy - h * 0.13f,
                        w * 0.30f, cy - h * 0.13f
                    )
                    lineTo(w * 0.30f, cy + h * 0.01f)
                    close()
                }
                drawPath(
                    path = windshieldPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFE0F2FE), Color(0xFF6EE7B7))
                    )
                )
                for (winIdx in 0..2) {
                    val wx = w * (0.34f + winIdx * 0.16f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFE0F2FE), Color(0xFFA7F3D0))
                        ),
                        topLeft = Offset(wx, cy - h * 0.12f),
                        size = Size(w * 0.12f, h * 0.13f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }

                // Golden Side Trim Stripe
                val stripePath = Path().apply {
                    moveTo(w * 0.15f, cy + h * 0.06f)
                    cubicTo(
                        w * 0.38f, cy + h * 0.02f,
                        w * 0.65f, cy + h * 0.09f,
                        w * 0.87f, cy + h * 0.05f
                    )
                }
                drawPath(
                    path = stripePath,
                    color = Color(0xFFFBBF24),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Front Headlight LED
                drawCircle(
                    color = Color(0xFFFFFBEB),
                    radius = 2.8.dp.toPx(),
                    center = Offset(w * 0.16f, cy + h * 0.08f)
                )

                // Rotating Tires with Silver/Gold Rims
                listOf(w * 0.30f, w * 0.72f).forEach { wheelX ->
                    val wheelCenter = Offset(wheelX, cy + h * 0.17f)
                    drawCircle(color = Color(0xFF0F172A), radius = 6.dp.toPx(), center = wheelCenter)
                    drawCircle(
                        color = Color(0xFFE2E8F0),
                        radius = 3.8.dp.toPx(),
                        center = wheelCenter,
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                    rotate(degrees = wheelSpinDeg, pivot = wheelCenter) {
                        drawLine(
                            color = Color(0xFFFDE68A),
                            start = Offset(wheelCenter.x - 3.dp.toPx(), wheelCenter.y),
                            end = Offset(wheelCenter.x + 3.dp.toPx(), wheelCenter.y),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFFDE68A),
                            start = Offset(wheelCenter.x, wheelCenter.y - 3.dp.toPx()),
                            end = Offset(wheelCenter.x, wheelCenter.y + 3.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFDE68A).copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A))
                ) {
                    Text(
                        text = when {
                            !hasAnyScanToday -> "حالة النقل المباشرة اليوم"
                            isBoarded -> "تأكيد صعود للمركبة ✓"
                            else -> "تأكيد الوصول بأمان ✓"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                if (routeName.isNotBlank() || vehicleDetails.isNotBlank()) {
                    Text(
                        text = listOf(routeName, vehicleDetails).filter { it.isNotBlank() }.joinToString(" • "),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFA7F3D0)
                    )
                }
            }
        }
    }
}

/**
 * واجهة السائق الحصرية عند تسجيل الدخول (`DriverExclusiveScannerScreen`):
 * عندما يسجل السائق دخوله بحسابه المستقل، يفتح له التطبيق هذه الواجهة الحصرية فقط
 * (لا يرى فيها أي قسم من أقسام المدرسة الأخرى) لمسح باركود صعود ونزول طلاب خطه وتأكيد حركتهم.
 */
@Composable
fun DriverExclusiveScannerScreen(
    viewModel: SchoolViewModel
) {
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()

    val todayIso = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }

    val allRoutes = remember(
        schoolConfig.registeredBusRoutes,
        schoolConfig.busRouteAreaName,
        schoolConfig.busVehicleTypeAndColor,
        schoolConfig.busVehicleNumber,
        schoolConfig.busDriverName,
        schoolConfig.busDriverPhone,
        schoolConfig.busDriverUsername,
        schoolConfig.busDriverPassword,
        schoolConfig.isDriverAccountEnabled
    ) {
        schoolConfig.effectiveBusRoutesList
    }

    val matchedDriverRoute = remember(allRoutes, currentUser, schoolConfig.schoolId) {
        val u = currentUser
        if (u == null) {
            allRoutes.firstOrNull()
        } else {
            allRoutes.firstOrNull { route ->
                (u.assignedClasses.isNotBlank() && route.id.equals(u.assignedClasses, ignoreCase = true)) ||
                    (route.driverUsername.isNotBlank() && (
                        route.driverUsername.equals(u.username, ignoreCase = true) ||
                            FirebaseConfigConstants.applySchoolPrefix(schoolConfig.schoolId, route.driverUsername)
                                .equals(u.username, ignoreCase = true)
                        )) ||
                    (route.driverName.isNotBlank() && route.driverName.equals(u.fullName, ignoreCase = true))
            } ?: allRoutes.firstOrNull()
        }
    }

    val subscribedStudents = remember(students, schoolConfig.schoolId, matchedDriverRoute, allRoutes.size) {
        val allSchoolSubscribed = students.filter {
            (it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId) &&
                it.isActive &&
                it.isBusSubscribed
        }
        val route = matchedDriverRoute
        if (route == null) {
            allSchoolSubscribed
        } else {
            val isOnlyRoute = allRoutes.size <= 1
            val matchedForRoute = allSchoolSubscribed.filter { stu ->
                route.matchesStudent(stu, isOnlyRouteInSchool = isOnlyRoute)
            }
            if (matchedForRoute.isEmpty() && isOnlyRoute) {
                allSchoolSubscribed
            } else if (matchedForRoute.isEmpty() && route.id == allRoutes.firstOrNull()?.id) {
                val otherRoutes = allRoutes.filter { it.id != route.id }
                allSchoolSubscribed.filter { stu ->
                    otherRoutes.none { other -> other.matchesStudent(stu, isOnlyRouteInSchool = false) }
                }
            } else {
                matchedForRoute
            }
        }
    }

    // تحديد وضع المسح تلقائياً حسب مرحلة الرحلة التي تحددها إدارة المدرسة مع التصفير التلقائي لليوم الجديد
    val effectiveBusEventToday = remember(schoolConfig.activeBusEvent, schoolConfig.activeBusEventDateIso, todayIso) {
        schoolConfig.effectiveActiveBusEventForDate(todayIso)
    }
    val lockedScanMode = remember(schoolConfig.activeBusEvent, schoolConfig.activeBusEventDateIso, todayIso) {
        schoolConfig.effectiveDriverScanModeForDate(todayIso)
    }
    val isDeparturePhaseActive = lockedScanMode == BusBoardingScanMode.ALIGHTING

    var manualQrOrSearchQuery by remember { mutableStateOf("") }
    var lastScannedStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var lastScanModeConfirmed by remember(lockedScanMode) { mutableStateOf(lockedScanMode) }
    var showCameraScanner by remember { mutableStateOf(true) }

    val driverDisplayName = matchedDriverRoute?.driverName?.takeIf { it.isNotBlank() }
        ?: currentUser?.fullName?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busDriverName.ifBlank { "السائق المعتمد للخط المدرسي" }
    val driverRouteDisplay = matchedDriverRoute?.routeAreaName?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busRouteAreaName.ifBlank { "الخط الصباحي والمسائي المعتمد" }
    val driverVehicleTypeDisplay = matchedDriverRoute?.vehicleTypeAndColor?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busVehicleTypeAndColor.ifBlank { "باص مدرسي حديث • أبيض وزمردي" }
    val driverVehicleDisplay = matchedDriverRoute?.vehiclePlateNumber?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busVehicleNumber.ifBlank { "مركبة النقل المدرسي الحديثة" }

    val fullWidthWavyBannerShape = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val bottomWaveDepth = (h * 0.11f).coerceIn(18f, 34f)
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h - bottomWaveDepth)
            cubicTo(
                w * 0.68f, h + bottomWaveDepth * 0.95f,
                w * 0.32f, h - bottomWaveDepth * 1.45f,
                0f, h - bottomWaveDepth * 0.35f
            )
            close()
        }
    }

    val filteredLineStudents = remember(subscribedStudents, manualQrOrSearchQuery) {
        val q = manualQrOrSearchQuery.trim()
        if (q.isEmpty()) subscribedStudents
        else subscribedStudents.filter {
            it.fullNameWithFather.contains(q, ignoreCase = true) ||
                it.gradeClass.contains(q, ignoreCase = true) ||
                it.busRouteName.contains(q, ignoreCase = true)
        }
    }

    val morningBoardedCountToday = remember(subscribedStudents, todayIso) {
        subscribedStudents.count { it.isBoardedMorningToday(todayIso) }
    }
    val returnDepartedCountToday = remember(subscribedStudents, todayIso) {
        subscribedStudents.count { it.isDepartedReturnToday(todayIso) }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("driver_exclusive_scanner_screen"),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1) البنر الزمردي الملكي الحصري للسائق بكامل عرض الشاشة مع التموج السفلي
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = fullWidthWavyBannerShape,
                            ambientColor = Color(0xFF047857).copy(alpha = 0.32f),
                            spotColor = Color(0xFF0F3D5E).copy(alpha = 0.38f)
                        )
                        .clip(fullWidthWavyBannerShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF059669),
                                    Color(0xFF047857),
                                    Color(0xFF0F3D5E)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(980f, 680f)
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsBus,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "بوابة السائق المعتمد • ${schoolConfig.schoolName}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { viewModel.logout() },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("driver_exclusive_logout_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "تسجيل الخروج",
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "خروج آمن",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFDE68A)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "السائق: $driverDisplayName",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "الخط: $driverRouteDisplay • المركبة: $driverVehicleTypeDisplay ($driverVehicleDisplay)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFFDE68A),
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "إحصائية اليوم ($todayIso): صعود صباحي ($morningBoardedCountToday/${subscribedStudents.size}) • مغادرة العودة ($returnDepartedCountToday/${subscribedStudents.size})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.94f),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            ThreeDIsometricBezierSchoolBusHeroAnimation(
                                modifier = Modifier.size(102.dp)
                            )
                        }
                    }
                }
            }

            val isTodayDriverHoliday = viewModel.isDateHoliday(todayIso) ||
                viewModel.getHolidayLabelForDate(todayIso) != null
            val driverHolidayLabel = viewModel.getHolidayLabelForDate(todayIso)

            if (isTodayDriverHoliday) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("driver_holiday_disabled_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                        border = BorderStroke(1.8.dp, Color(0xFFD97706)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.5.dp, Color(0xFFD97706)),
                                modifier = Modifier.size(60.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.EventBusy,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Text(
                                text = "الرحلات متوقفة اليوم (${driverHolidayLabel ?: "عطلة رسمية"})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF92400E),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "عفواً، حساب السائق والرحلات المدرسية معطلة اليوم نظراً لكونه (عطلة رسمية / إجازة). استمتع بإجازتك، ونراكم في يوم الدوام الرسمي القادم.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
            // 2) تنبيه مرحلة الرحلة التلقائية المحددة من قِبل الإدارة + الماسح الضوئي المقفل على المرحلة الحالية
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (isDeparturePhaseActive) Color(0xFFD97706) else Color(0xFF059669)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // شريط الإشعار التلقائي لمرحلة الرحلة المعتمدة من الإدارة
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("driver_locked_phase_notice_banner"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDeparturePhaseActive) Color(0xFF0F3D5E) else Color(0xFF042F24),
                            border = BorderStroke(2.dp, Color(0xFFFBBF24))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isDeparturePhaseActive) Icons.Filled.Home else Icons.Filled.WbSunny,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = if (isDeparturePhaseActive) {
                                                "رحلة المغادرة والعودة للمنازل"
                                            } else {
                                                "رحلة الصعود الصباحي إلى المدرسة"
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFFDE68A)
                                    ) {
                                        Text(
                                            text = "مرتبط تلقائياً بالإدارة ✓",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF042F24),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (isDeparturePhaseActive) {
                                        "تم تفعيل وضع المغادرة من قِبل الإدارة: يرجى مسح باركود الطلاب المغادرين"
                                    } else {
                                        "الوضع الافتراضي لبداية اليوم ($todayIso): يقرأ باركود الصعود الصباحي فقط، ويتحول تلقائياً لرحلة المغادرة فور تفعيلها من الإدارة."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFDE68A)
                                )
                            }
                        }

                        // الكاميرا الحية لمسح باركود هوية الطالب (مقفلة على المرحلة النشطة فقط مع منع التكرار)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isDeparturePhaseActive) {
                                    "الماسح الضوئي المباشر (تسجيل مغادرة العودة للمنازل فقط):"
                                } else {
                                    "الماسح الضوئي المباشر (تسجيل الصعود الصباحي للمدرسة فقط):"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF065F46),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showCameraScanner = !showCameraScanner }) {
                                Text(
                                    text = if (showCameraScanner) "إخفاء الكاميرا" else "تشغيل الكاميرا",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF059669)
                                )
                            }
                        }

                        if (showCameraScanner) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    2.dp,
                                    if (isDeparturePhaseActive) Color(0xFFD97706) else Color(0xFF059669)
                                )
                            ) {
                                com.example.util.StandardQrCodeHelper.LiveCameraQrScannerBox(
                                    students = subscribedStudents,
                                    onQrCodeScanned = { scannedPayload ->
                                        val updatedStu = viewModel.recordStudentBusBoardingByQrOrId(
                                            qrOrStudentId = scannedPayload,
                                            scanMode = lockedScanMode
                                        )
                                        if (updatedStu != null) {
                                            lastScannedStudent = updatedStu
                                            lastScanModeConfirmed = lockedScanMode
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Last Scanned Student Immediate Bezier Confirmation Banner
                        lastScannedStudent?.let { confirmedStu ->
                            BezierInteractiveBoardingStatusCard(
                                studentName = confirmedStu.fullNameWithFather,
                                boardingStatus = lastScanModeConfirmed.name,
                                boardingTimestamp = confirmedStu.getEffectiveBoardingTimestampToday(todayIso),
                                driverName = driverDisplayName,
                                morningBoardedTime = confirmedStu.getMorningBoardedTimeToday(todayIso),
                                returnDepartedTime = confirmedStu.getReturnDepartedTimeToday(todayIso),
                                routeName = confirmedStu.busRouteName.ifBlank { driverRouteDisplay },
                                vehicleDetails = "$driverVehicleTypeDisplay • لوحة: $driverVehicleDisplay",
                                onClick = {},
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 3) قائمة الطلاب المسجلين في خط السائق لتأكيد المرحلة النشطة (مرة واحدة فقط لكل مرحلة)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "قائمة طلاب الخط المسجلين (${filteredLineStudents.size} طالب)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF065F46)
                        )
                        Text(
                            text = if (isDeparturePhaseActive) {
                                "المرحلة الحالية: رحلة المغادرة والعودة للمنازل • يُسمح بمسح باركود كل طالب مرة واحدة فقط لتسجيل مغادرته."
                            } else {
                                "المرحلة الحالية: رحلة الصعود الصباحي إلى المدرسة • يُسمح بمسح باركود كل طالب مرة واحدة فقط لتسجيل صعوده الصباحي."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )

                        OutlinedTextField(
                            value = manualQrOrSearchQuery,
                            onValueChange = { manualQrOrSearchQuery = it },
                            label = { Text("بحث باسم الطالب في الخط أو مسح الكود...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (filteredLineStudents.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Text(
                            text = "لا يوجد طلاب مشمولون بالخط مطابقون للبحث حالياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF065F46),
                            modifier = Modifier.padding(20.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(filteredLineStudents, key = { "driver_line_stu_${it.id}" }) { stu ->
                    val isBoardedMorningToday = stu.isBoardedMorningToday(todayIso)
                    val isDepartedReturnToday = stu.isDepartedReturnToday(todayIso)
                    val morningTime = stu.getMorningBoardedTimeToday(todayIso)
                    val returnTime = stu.getReturnDepartedTimeToday(todayIso)
                    val isCurrentPhaseLockedForStudent = if (isDeparturePhaseActive) {
                        isDepartedReturnToday
                    } else {
                        isBoardedMorningToday
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("driver_student_item_${stu.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(
                            1.2.dp,
                            when {
                                isDepartedReturnToday -> Color(0xFFF59E0B)
                                isBoardedMorningToday -> Color(0xFF059669)
                                else -> Color(0xFFD1FAE5)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Base64AvatarImage(
                                        base64Data = stu.photoBase64,
                                        fallbackIcon = Icons.Filled.Person,
                                        contentDescription = stu.fullNameWithFather,
                                        size = 44.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stu.fullNameWithFather,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${ArabicTextNormalizer.cleanPureClassName(stu.gradeClass)} - شعبة ${ArabicTextNormalizer.cleanPureSectionName(stu.sectionName)} • ${stu.busRouteName.ifBlank { driverRouteDisplay }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isBoardedMorningToday) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFFECFDF5),
                                            border = BorderStroke(1.dp, Color(0xFF059669))
                                        ) {
                                            Text(
                                                text = "صعد صباحاً ✓ ($morningTime)",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF065F46),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (isDepartedReturnToday) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFFFEF3C7),
                                            border = BorderStroke(1.dp, Color(0xFFD97706))
                                        ) {
                                            Text(
                                                text = "غادر العودة ✓ ($returnTime)",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // زر المرحلة النشطة فقط مع قفل المسح بعد المرة الأولى في نفس المرحلة
                            Button(
                                onClick = {
                                    val updatedStu = viewModel.recordStudentBusBoardingByQrOrId(
                                        qrOrStudentId = stu.id,
                                        scanMode = lockedScanMode
                                    )
                                    if (updatedStu != null) {
                                        lastScannedStudent = updatedStu
                                        lastScanModeConfirmed = lockedScanMode
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag(
                                        if (isDeparturePhaseActive) {
                                            "driver_confirm_alighting_${stu.id}"
                                        } else {
                                            "driver_confirm_boarding_${stu.id}"
                                        }
                                    ),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        isCurrentPhaseLockedForStudent -> Color(0xFF334155)
                                        isDeparturePhaseActive -> Color(0xFF0F3D5E)
                                        else -> Color(0xFF059669)
                                    },
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = if (isCurrentPhaseLockedForStudent) {
                                        Icons.Filled.Lock
                                    } else if (isDeparturePhaseActive) {
                                        Icons.Filled.VerifiedUser
                                    } else {
                                        Icons.Filled.DirectionsBus
                                    },
                                    contentDescription = null,
                                    tint = if (isCurrentPhaseLockedForStudent) Color(0xFFFDE68A) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isDeparturePhaseActive && isDepartedReturnToday ->
                                            "تم تسجيل مغادرة هذا الطالب مسبقاً اليوم ✓ ($returnTime)"
                                        !isDeparturePhaseActive && isBoardedMorningToday ->
                                            "تم تسجيل صعود هذا الطالب مسبقاً اليوم ✓ ($morningTime)"
                                        isDeparturePhaseActive ->
                                            "تسجيل مغادرة ونزول الطالب في رحلة العودة (مرة واحدة)"
                                        else ->
                                            "تسجيل صعود الطالب الصباحي إلى الباص (مرة واحدة)"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

/**
 * وحدة زجاجية مصقولة لموجز الدوام اليومي تعرض مؤشّر حضور دائري حي بـ Compose Canvas
 * مع نقطة ضوئية ذهبية تدور بهدوء وتبدّل ناعم للعبارات عبر Crossfade.
 */
@Composable
private fun LiveAttendancePulseHeaderWidget(
    presentPercent: Int,
    isHoliday: Boolean
) {
    val captions = remember {
        listOf(
            "رصد حيّ للدوام",
            "حركة البوابة الذكية",
            "كشوفات فورية للصفوف"
        )
    }
    var captionIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2800L)
            captionIndex = (captionIndex + 1) % captions.size
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "live_attendance_ring_anim")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "attendance_orbit_angle"
    )
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "attendance_halo_pulse"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(108.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = size.minDimension * 0.42f

                    // هالة نبض ناعمة خلف المؤشّر
                    drawCircle(
                        color = Color(0xFF6EE7B7).copy(alpha = 0.14f),
                        radius = radius * haloScale * 1.12f,
                        center = Offset(cx, cy)
                    )

                    // مسار الحلقة الخلفي
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // قوس نسبة الحضور المتدرّج (زمردي إلى ذهبي دافئ)
                    val sweep = if (isHoliday) 360f else (presentPercent.coerceIn(8, 100) / 100f) * 360f
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = if (isHoliday) {
                                listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFFDE68A))
                            } else {
                                listOf(Color(0xFF6EE7B7), Color(0xFFFDE68A), Color(0xFF34D399), Color(0xFF6EE7B7))
                            }
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(cx - radius, cy - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // نقطة ضوئية ذهبية هادئة تتحرك على محيط المؤشّر
                    val rad = Math.toRadians((orbitAngle - 90f).toDouble())
                    val dotX = cx + (radius * cos(rad)).toFloat()
                    val dotY = cy + (radius * sin(rad)).toFloat()
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = 0.38f),
                        radius = 4.5.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                    drawCircle(
                        color = Color(0xFFFEF3C7),
                        radius = 2.4.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                }

                Text(
                    text = if (isHoliday) "عطلة" else "$presentPercent%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.16f),
            border = BorderStroke(0.8.dp, Color(0xFFFDE68A).copy(alpha = 0.50f))
        ) {
            Crossfade(
                targetState = captions[captionIndex],
                animationSpec = tween(durationMillis = 480),
                label = "live_attendance_caption_crossfade"
            ) { caption ->
                Text(
                    text = caption,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFEFCE8),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * وحدة زجاجية مصقولة لقسم "النقل والخطوط المدرسية":
 * ترسم بـ Compose Canvas مساراً مضيئاً منحنياً تتحرك عليه نقطة إشارة زمردية وذهبية
 * بانسيابية هادئة (rememberInfiniteTransition)، مع تبدّل عبارات متجددة عبر Crossfade.
 */
@Composable
private fun SmartTransportRouteHeaderWidget() {
    val captions = remember {
        listOf(
            "مسارٌ آمن ومباشر",
            "تنبيهات فورية للوصول",
            "إشراف كامل على الخطوط"
        )
    }
    var captionIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2800L)
            captionIndex = (captionIndex + 1) % captions.size
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "smart_transport_route_beacon")
    val routeT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "transport_beacon_progress"
    )
    val beaconPulse by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "transport_beacon_pulse"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(114.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
            modifier = Modifier.size(66.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                val w = size.width
                val h = size.height

                // نقاط المنحنى التكعيبي (Cubic Bezier) للمسار المضيء
                val p0 = Offset(w * 0.14f, h * 0.80f)
                val p1 = Offset(w * 0.20f, h * 0.18f)
                val p2 = Offset(w * 0.80f, h * 0.82f)
                val p3 = Offset(w * 0.86f, h * 0.20f)

                val routePath = Path().apply {
                    moveTo(p0.x, p0.y)
                    cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                }

                // هالة ضوئية خلفية ناعمة للمسار
                drawPath(
                    path = routePath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF6EE7B7).copy(alpha = 0.26f),
                            Color(0xFFFDE68A).copy(alpha = 0.30f)
                        ),
                        start = p0,
                        end = p3
                    ),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )

                // خط المسار الأساسي المضيء
                drawPath(
                    path = routePath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF34D399),
                            Color(0xFFA7F3D0),
                            Color(0xFFFDE68A)
                        ),
                        start = p0,
                        end = p3
                    ),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // عقدتا البداية والنهاية (نقطة الانطلاق والمدرسة)
                drawCircle(
                    color = Color(0xFF6EE7B7).copy(alpha = 0.35f),
                    radius = 5.5.dp.toPx(),
                    center = p0
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.6.dp.toPx(),
                    center = p0
                )
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.40f),
                    radius = 5.5.dp.toPx(),
                    center = p3
                )
                drawCircle(
                    color = Color(0xFFF59E0B),
                    radius = 2.8.dp.toPx(),
                    center = p3
                )

                // حساب الإحداثيات الدقيقة لنقطة الإشارة على منحنى بيزيير عند اللحظة routeT
                val u = 1f - routeT
                val tt = routeT * routeT
                val uu = u * u
                val uuu = uu * u
                val ttt = tt * routeT
                val bx = uuu * p0.x + 3f * uu * routeT * p1.x + 3f * u * tt * p2.x + ttt * p3.x
                val by = uuu * p0.y + 3f * uu * routeT * p1.y + 3f * u * tt * p2.y + ttt * p3.y
                val beaconCenter = Offset(bx, by)

                // هالة الإشارة المتحركة (زمردي وذهبي)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = 0.65f),
                            Color(0xFF34D399).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = beaconCenter,
                        radius = 9.dp.toPx() * beaconPulse
                    ),
                    radius = 9.dp.toPx() * beaconPulse,
                    center = beaconCenter
                )
                drawCircle(
                    color = Color(0xFF065F46),
                    radius = 4.2.dp.toPx(),
                    center = beaconCenter
                )
                drawCircle(
                    color = Color(0xFFFDE68A),
                    radius = 2.5.dp.toPx(),
                    center = beaconCenter
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.16f),
            border = BorderStroke(0.8.dp, Color(0xFFFDE68A).copy(alpha = 0.50f))
        ) {
            Crossfade(
                targetState = captions[captionIndex],
                animationSpec = tween(durationMillis = 480),
                label = "transport_header_caption_crossfade"
            ) { caption ->
                Text(
                    text = caption,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFEFCE8),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * شريط علوي رفيع مدمج مباشرة في رأس بطاقة الترحيب الخضراء (بنفس الهوية الزمردية)
 * يعرض أيقونة شمس/هلال/تقويم + نوع الدوام + التوقيت بنظام 12 ساعة في سطر واحد منسّق بدون انكسار.
 */
@Composable
private fun WelcomeIntegratedShiftTopStrip(
    shiftSchedule: SchoolShiftScheduleConfig,
    isHolidayToday: Boolean,
    holidayLabel: String? = null,
    modifier: Modifier = Modifier,
    testTag: String = "student_home_unified_shift_strip"
) {
    val resolvedType = shiftSchedule.resolvedShiftType
    val isEvening = resolvedType == SchoolShiftType.EVENING
    val shiftWord = if (isEvening) "مسائي" else "صباحي"
    val startText = shiftSchedule.shiftStart.ifBlank { resolvedType.defaultStart }
    val endText = shiftSchedule.shiftEnd.ifBlank { resolvedType.defaultEnd }
    val timeRange12h = StaffAttendanceDateUtils.formatShiftRangeArabic12h(startText, endText)

    val shiftTitleText = if (isHolidayToday) {
        holidayLabel?.takeIf { it.isNotBlank() && it != "عطلة رسمية" }
            ?.let { "عطلة رسمية • $it" }
            ?: "عطلة رسمية"
    } else {
        "دوام الأسبوع: $shiftWord"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF022C22).copy(alpha = 0.28f),
        border = BorderStroke(0.9.dp, Color(0xFFFDE68A).copy(alpha = 0.36f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isEvening && !isHolidayToday) {
                                Color(0xFF064E3B).copy(alpha = 0.78f)
                            } else {
                                Color(0xFFFFFBEB).copy(alpha = 0.92f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    UnifiedShiftGeometricCanvas(
                        shiftType = resolvedType,
                        isHoliday = isHolidayToday,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Text(
                    text = shiftTitleText,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isHolidayToday) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFDE68A).copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, Color(0xFFFDE68A).copy(alpha = 0.44f))
                ) {
                    Text(
                        text = timeRange12h,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFEF3C7),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * شريط/بطاقة الدوام المدرسي الموحّد الزجاجية الرشيقة (مرتبطة لحظياً بإعدادات الدوام المدرسي الموحّد في Firebase)
 * - زوايا 18.dp، حدّ جانبي ذهبي-زمردي رفيع على اليمين (RTL)
 * - أيقونة هندسية مرسومة بـ Compose Canvas (شمس للصباحي، هلال للمسائي، تقويم للعطلة)
 * - صيغة عربية واضحة بنظام 12 ساعة (ص / م) في سطر واحد غير مقلوب
 */
@Composable
private fun UnifiedWeeklyShiftGlassBanner(
    shiftSchedule: SchoolShiftScheduleConfig,
    isHolidayToday: Boolean,
    holidayLabel: String? = null,
    showAbsenceGraceSummary: Boolean = false,
    onAdminEditShiftClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String = "unified_weekly_shift_banner"
) {
    val resolvedType = shiftSchedule.resolvedShiftType
    val isEvening = resolvedType == SchoolShiftType.EVENING
    val shiftWord = if (isEvening) "مسائي" else "صباحي"
    val startText = shiftSchedule.shiftStart.ifBlank { resolvedType.defaultStart }
    val endText = shiftSchedule.shiftEnd.ifBlank { resolvedType.defaultEnd }
    val timeRange12h = StaffAttendanceDateUtils.formatShiftRangeArabic12h(startText, endText)

    val headlineText = if (isHolidayToday) {
        "عطلة رسمية"
    } else {
        "دوام الأسبوع: $shiftWord"
    }

    val containerBrush = remember(isHolidayToday, isEvening) {
        when {
            isHolidayToday -> Brush.horizontalGradient(
                listOf(
                    Color(0xFFFFFBEB).copy(alpha = 0.96f),
                    Color(0xFFECFDF5).copy(alpha = 0.94f),
                    Color.White.copy(alpha = 0.96f)
                )
            )
            isEvening -> Brush.horizontalGradient(
                listOf(
                    Color(0xFFECFDF5).copy(alpha = 0.96f),
                    Color(0xFFF0FDF4).copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.97f)
                )
            )
            else -> Brush.horizontalGradient(
                listOf(
                    Color(0xFFF0FDF4).copy(alpha = 0.97f),
                    Color(0xFFFFFFFF).copy(alpha = 0.96f),
                    Color(0xFFFFFBEB).copy(alpha = 0.90f)
                )
            )
        }
    }

    val borderBrush = remember(isHolidayToday, isEvening) {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFD97706).copy(alpha = if (isHolidayToday) 0.42f else 0.30f),
                Color(0xFF059669).copy(alpha = 0.28f),
                Color(0xFFF59E0B).copy(alpha = 0.32f)
            )
        )
    }

    val bannerShape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = bannerShape,
                ambientColor = DeepEmerald.copy(alpha = 0.14f),
                spotColor = GoldFoil.copy(alpha = 0.16f)
            )
            .clip(bannerShape)
            .testTag(testTag),
        shape = bannerShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerBrush)
                .drawBehind {
                    // حدّ جانبي ذهبي-زمردي رفيع على الجهة اليمنى (RTL)
                    val accentBarWidth = 4.dp.toPx()
                    val barX = if (layoutDirection == LayoutDirection.Rtl) {
                        size.width - accentBarWidth
                    } else {
                        0f
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFF59E0B),
                                Color(0xFFD97706),
                                Color(0xFF059669),
                                Color(0xFF047857)
                            )
                        ),
                        topLeft = Offset(barX, 0f),
                        size = Size(accentBarWidth, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                .padding(start = 16.dp, end = 14.dp, top = 11.dp, bottom = 11.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // أيقونة هندسية مرسومة بـ Compose Canvas (شمس / هلال / تقويم)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = when {
                                        isHolidayToday -> listOf(
                                            Color(0xFFFEF3C7),
                                            Color(0xFFECFDF5)
                                        )
                                        isEvening -> listOf(
                                            Color(0xFF064E3B),
                                            Color(0xFF047857)
                                        )
                                        else -> listOf(
                                            Color(0xFFECFDF5),
                                            Color(0xFFFEF3C7)
                                        )
                                    }
                                )
                            )
                            .drawBehind {
                                drawRoundRect(
                                    color = if (isEvening && !isHolidayToday) {
                                        Color(0xFFFDE68A).copy(alpha = 0.45f)
                                    } else {
                                        Color(0xFF059669).copy(alpha = 0.22f)
                                    },
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        UnifiedShiftGeometricCanvas(
                            shiftType = resolvedType,
                            isHoliday = isHolidayToday,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = headlineText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepForestGreen,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            if (!isHolidayToday) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isEvening) Color(0xFF065F46).copy(alpha = 0.10f) else Color(0xFFD1FAE5),
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (isEvening) Color(0xFF047857).copy(alpha = 0.26f) else Color(0xFF10B981).copy(alpha = 0.36f)
                                    )
                                ) {
                                    Text(
                                        text = timeRange12h,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isEvening) DeepForestGreen else DeepEmerald,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        val absenceHoursLabel = StaffAttendanceDateUtils.formatArabicAbsenceHours(
                            shiftSchedule.absenceAfterHours
                        )
                        val secondaryNote = when {
                            isHolidayToday && !holidayLabel.isNullOrBlank() && holidayLabel != "عطلة رسمية" ->
                                "$holidayLabel • الدوام المعتاد: $shiftWord ($timeRange12h)"
                            isHolidayToday ->
                                "لا يوجد دوام مدرسي اليوم • الدوام المعتاد: $shiftWord ($timeRange12h)"
                            showAbsenceGraceSummary ->
                                "مهلة التأخير: ${shiftSchedule.lateGraceMinutes} دقيقة • احتساب الغياب بعد $absenceHoursLabel"
                            else -> null
                        }

                        if (!secondaryNote.isNullOrBlank()) {
                            Text(
                                text = secondaryNote,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OnSurfaceVariantLight,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (onAdminEditShiftClick != null) {
                    HorizontalDivider(
                        color = DeepEmerald.copy(alpha = 0.10f),
                        thickness = 0.8.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = DeepEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "مصدر موحّد متزامن لدوام الكادر والطلبة",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepEmerald
                            )
                        }

                        Surface(
                            onClick = onAdminEditShiftClick,
                            shape = RoundedCornerShape(10.dp),
                            color = DeepEmerald.copy(alpha = 0.10f),
                            border = BorderStroke(0.9.dp, DeepEmerald.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .testTag("${testTag}_edit_shift_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "تعديل إعدادات الدوام الموحّد",
                                    tint = DeepForestGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "ضبط الدوام",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepForestGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * أيقونة هندسية مصقولة مرسومة بـ Compose Canvas لحالة الدوام:
 * - عطلة رسمية: تقويم هندسي متوازن
 * - دوام مسائي: هلال هندسي ناعم بدون أي نجمات
 * - دوام صباحي: شمس هندسية دافئة بأشعة دقيقة
 */
@Composable
private fun UnifiedShiftGeometricCanvas(
    shiftType: SchoolShiftType,
    isHoliday: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f

        when {
            isHoliday -> {
                val strokeW = minDim * 0.085f
                val left = w * 0.14f
                val top = h * 0.22f
                val calW = w * 0.72f
                val calH = h * 0.64f
                val corner = minDim * 0.16f

                // جسم التقويم
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.90f),
                    topLeft = Offset(left, top),
                    size = Size(calW, calH),
                    cornerRadius = CornerRadius(corner, corner)
                )
                drawRoundRect(
                    color = Color(0xFF047857),
                    topLeft = Offset(left, top),
                    size = Size(calW, calH),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // شريط التقويم العلوي
                val headerY = top + calH * 0.30f
                drawLine(
                    color = Color(0xFFD97706),
                    start = Offset(left + strokeW * 0.5f, headerY),
                    end = Offset(left + calW - strokeW * 0.5f, headerY),
                    strokeWidth = strokeW * 0.95f,
                    cap = StrokeCap.Round
                )

                // حلقات التثبيت العلوية
                val pinYStart = top - calH * 0.12f
                val pinYEnd = top + calH * 0.10f
                drawLine(
                    color = Color(0xFF064E3B),
                    start = Offset(left + calW * 0.28f, pinYStart),
                    end = Offset(left + calW * 0.28f, pinYEnd),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF064E3B),
                    start = Offset(left + calW * 0.72f, pinYStart),
                    end = Offset(left + calW * 0.72f, pinYEnd),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // شبكة أيام داخلية ناعمة
                val dotRadius = minDim * 0.055f
                val row1Y = top + calH * 0.56f
                val row2Y = top + calH * 0.77f
                val cols = listOf(0.28f, 0.50f, 0.72f)
                cols.forEachIndexed { idx, frac ->
                    drawCircle(
                        color = if (idx == 1) Color(0xFFD97706) else Color(0xFF059669),
                        radius = dotRadius,
                        center = Offset(left + calW * frac, row1Y)
                    )
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = 0.65f),
                        radius = dotRadius * 0.85f,
                        center = Offset(left + calW * frac, row2Y)
                    )
                }
            }

            shiftType == SchoolShiftType.EVENING -> {
                // هالة خلفية دافئة وهادئة خلف الهلال
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = 0.26f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = minDim * 0.48f
                    ),
                    radius = minDim * 0.48f,
                    center = Offset(cx, cy)
                )

                // هلال هندسي مصقول مرسوم بمنحنيين متناسقين (بدون نجمات)
                val r = minDim * 0.34f
                val crescentPath = Path().apply {
                    moveTo(cx + r * 0.18f, cy - r * 0.92f)
                    cubicTo(
                        cx - r * 0.95f, cy - r * 0.72f,
                        cx - r * 0.95f, cy + r * 0.78f,
                        cx + r * 0.28f, cy + r * 0.92f
                    )
                    cubicTo(
                        cx + r * 0.62f, cy + r * 0.95f,
                        cx + r * 0.88f, cy + r * 0.76f,
                        cx + r * 0.94f, cy + r * 0.54f
                    )
                    cubicTo(
                        cx + r * 0.24f, cy + r * 0.68f,
                        cx - r * 0.28f, cy + r * 0.16f,
                        cx - r * 0.14f, cy - r * 0.44f
                    )
                    cubicTo(
                        cx - r * 0.06f, cy - r * 0.68f,
                        cx + r * 0.06f, cy - r * 0.82f,
                        cx + r * 0.18f, cy - r * 0.92f
                    )
                    close()
                }
                drawPath(
                    path = crescentPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFEF3C7),
                            Color(0xFFFDE68A),
                            Color(0xFFF59E0B)
                        ),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r)
                    )
                )
                drawPath(
                    path = crescentPath,
                    color = Color(0xFFFFFBEB).copy(alpha = 0.65f),
                    style = Stroke(width = minDim * 0.045f, join = StrokeJoin.Round)
                )
            }

            else -> {
                // شمس صباحية هندسية ناعمة بهالة ذهبية-زمردية
                val coreRadius = minDim * 0.22f
                val rayInner = minDim * 0.31f
                val rayOuter = minDim * 0.43f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = 0.55f),
                            Color(0xFF34D399).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = minDim * 0.48f
                    ),
                    radius = minDim * 0.48f,
                    center = Offset(cx, cy)
                )

                for (i in 0 until 8) {
                    val angleRad = i * (kotlin.math.PI / 4.0)
                    val sx = cx + (rayInner * cos(angleRad)).toFloat()
                    val sy = cy + (rayInner * sin(angleRad)).toFloat()
                    val ex = cx + (rayOuter * cos(angleRad)).toFloat()
                    val ey = cy + (rayOuter * sin(angleRad)).toFloat()
                    drawLine(
                        color = if (i % 2 == 0) Color(0xFFD97706) else Color(0xFF059669),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = minDim * 0.075f,
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFEF3C7),
                            Color(0xFFF59E0B),
                            Color(0xFFD97706)
                        ),
                        center = Offset(cx - coreRadius * 0.25f, cy - coreRadius * 0.25f),
                        radius = coreRadius * 1.3f
                    ),
                    radius = coreRadius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFF047857).copy(alpha = 0.22f),
                    radius = coreRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = minDim * 0.045f)
                )
            }
        }
    }
}





