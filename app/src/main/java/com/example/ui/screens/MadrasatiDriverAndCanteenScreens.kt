package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.model.*
import com.example.staffattendance.StaffAttendanceCloudStore
import com.example.staffattendance.StaffAttendanceDateUtils
import com.example.ui.components.ArabicCalendarDateHelper
import com.example.ui.components.DeveloperServiceLockedScreen
import com.example.ui.components.isDeveloperServiceLockedNow
import com.example.model.FirebaseConfigConstants
import com.example.util.StandardQrCodeHelper
import com.example.viewmodel.SchoolViewModel
import java.util.Locale

private val ExecEmeraldDark = Color(0xFF064E3B)
private val ExecEmerald = Color(0xFF059669)
private val ExecNavy = Color(0xFF0F3D5E)
private val ExecGold = Color(0xFFD97706)
private val ExecGoldSoft = Color(0xFFFDE68A)
private val ExecMintSoft = Color(0xFFA7F3D0)

private fun formatIqdExec(value: Int): String = "%,d د.ع".format(Locale.US, value)

@Composable
fun ModernDriverPortalScreen(viewModel: SchoolViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()
    val shiftSchedule by StaffAttendanceCloudStore.shiftScheduleState.collectAsState()
    val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }
    val schoolCode = remember(schoolConfig.schoolId) { schoolConfig.schoolId.ifBlank { "default_school" } }
    LaunchedEffect(schoolCode) { StaffAttendanceCloudStore.fetchShiftScheduleConfig(context, schoolCode) }
    val driverHolidayLabel = remember(holidaysConfig, shiftSchedule, todayIso) {
        viewModel.getHolidayLabelForDate(todayIso)
            ?: if (shiftSchedule.isConfigured && StaffAttendanceDateUtils.isWeekend(todayIso, shiftSchedule.weekendDays)) {
                "عطلة أسبوعية - جدول الدوام"
            } else null
    }
    val isTodayDriverHoliday = driverHolidayLabel != null
    val allRoutes = remember(
        schoolConfig.registeredBusRoutes, schoolConfig.busRouteAreaName,
        schoolConfig.busVehicleTypeAndColor, schoolConfig.busVehicleNumber,
        schoolConfig.busDriverName, schoolConfig.busDriverPhone,
        schoolConfig.busDriverUsername, schoolConfig.busDriverPassword,
        schoolConfig.isDriverAccountEnabled
    ) { schoolConfig.effectiveBusRoutesList }

    val matchedDriverRoute = remember(allRoutes, currentUser, schoolConfig.schoolId) {
        val u = currentUser
        if (u == null) allRoutes.firstOrNull()
        else allRoutes.firstOrNull { route ->
            (u.assignedClasses.isNotBlank() && route.id.equals(u.assignedClasses, ignoreCase = true)) ||
                (route.driverUsername.isNotBlank() && (
                    route.driverUsername.equals(u.username, ignoreCase = true) ||
                        FirebaseConfigConstants.applySchoolPrefix(schoolConfig.schoolId, route.driverUsername).equals(u.username, ignoreCase = true)
                    )) ||
                (route.driverName.isNotBlank() && route.driverName.equals(u.fullName, ignoreCase = true))
        } ?: allRoutes.firstOrNull()
    }

    val subscribedStudents = remember(students, schoolConfig.schoolId, matchedDriverRoute, allRoutes.size) {
        val allSub = students.filter {
            (it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId) && it.isActive && it.isBusSubscribed
        }
        val route = matchedDriverRoute ?: return@remember allSub
        val isOnly = allRoutes.size <= 1
        val hit = allSub.filter { route.matchesStudent(it, isOnlyRouteInSchool = isOnly) }
        when {
            hit.isNotEmpty() -> hit
            isOnly -> allSub
            route.id == allRoutes.firstOrNull()?.id -> {
                val others = allRoutes.filter { it.id != route.id }
                allSub.filter { stu -> others.none { it.matchesStudent(stu, isOnlyRouteInSchool = false) } }
            }
            else -> hit
        }
    }

    val lockedScanMode = remember(schoolConfig.activeBusEvent, schoolConfig.activeBusEventDateIso, todayIso) {
        schoolConfig.effectiveDriverScanModeForDate(todayIso)
    }
    val isDeparturePhase = lockedScanMode == BusBoardingScanMode.ALIGHTING
    var activeTab by remember { mutableIntStateOf(0) }
    var listFilter by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showCamera by remember { mutableStateOf(true) }
    var lastScanned by remember { mutableStateOf<StudentRecord?>(null) }
    var lastMode by remember(lockedScanMode) { mutableStateOf(lockedScanMode) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val driverName = matchedDriverRoute?.driverName?.takeIf { it.isNotBlank() }
        ?: currentUser?.fullName?.takeIf { it.isNotBlank() } ?: schoolConfig.busDriverName.ifBlank { "السائق المعتمد" }
    val routeName = matchedDriverRoute?.routeAreaName?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busRouteAreaName.ifBlank { "الخط المدرسي المعتمد" }
    val vehicleType = matchedDriverRoute?.vehicleTypeAndColor?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busVehicleTypeAndColor.ifBlank { "حافلة مدرسية" }
    val vehiclePlate = matchedDriverRoute?.vehiclePlateNumber?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busVehicleNumber.ifBlank { "معتمدة" }
    val morningCount = remember(subscribedStudents, todayIso) { subscribedStudents.count { it.isBoardedMorningToday(todayIso) } }
    val returnCount = remember(subscribedStudents, todayIso) { subscribedStudents.count { it.isDepartedReturnToday(todayIso) } }
    val doneInPhase = if (isDeparturePhase) returnCount else morningCount
    val progressPct = if (subscribedStudents.isEmpty()) 0f else doneInPhase.toFloat() / subscribedStudents.size.toFloat()
    val filteredStudents = remember(subscribedStudents, searchQuery, listFilter, isDeparturePhase, todayIso) {
        val q = searchQuery.trim()
        subscribedStudents.filter { stu ->
            val matchQ = q.isEmpty() || stu.fullNameWithFather.contains(q, true) || stu.gradeClass.contains(q, true) || stu.busRouteName.contains(q, true)
            val isDone = if (isDeparturePhase) stu.isDepartedReturnToday(todayIso) else stu.isBoardedMorningToday(todayIso)
            matchQ && when (listFilter) { 1 -> !isDone; 2 -> isDone; else -> true }
        }
    }
    val heroShape = remember {
        GenericShape { size, _ ->
            val w = size.width; val h = size.height; val d = (h * 0.10f).coerceIn(18f, 32f)
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h - d)
            cubicTo(w * 0.68f, h + d * 0.9f, w * 0.32f, h - d * 1.4f, 0f, h - d * 0.35f)
            close()
        }
    }
    Scaffold(modifier = Modifier.fillMaxSize().testTag("driver_exclusive_scanner_screen"), containerColor = MaterialTheme.colorScheme.background) { inner ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().shadow(10.dp, heroShape).clip(heroShape).background(Brush.linearGradient(listOf(ExecEmerald, ExecEmeraldDark, ExecNavy)))) {
                    Canvas(Modifier.matchParentSize()) {
                        drawCircle(Color.White.copy(0.06f), 110.dp.toPx(), Offset(size.width * 0.08f, size.height * 0.15f), style = Stroke(18.dp.toPx()))
                        drawCircle(ExecGoldSoft.copy(0.14f), 68.dp.toPx(), Offset(size.width * 0.92f, size.height * 0.12f), style = Stroke(4.dp.toPx()))
                    }
                    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(0.16f), border = BorderStroke(1.dp, ExecGoldSoft.copy(0.7f))) {
                                Row(Modifier.padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.DirectionsBus, null, tint = ExecGoldSoft, modifier = Modifier.size(15.dp))
                                    Text("بوابة السائق • ${schoolConfig.schoolName}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Surface(onClick = { showLogoutConfirm = true }, shape = RoundedCornerShape(50), color = Color.White.copy(0.12f), border = BorderStroke(1.dp, ExecGoldSoft.copy(0.7f)), modifier = Modifier.testTag("driver_exclusive_logout_btn")) {
                                Row(Modifier.padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = ExecGoldSoft, modifier = Modifier.size(14.dp))
                                    Text("خروج", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = ExecGoldSoft)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("أهلاً كابتن $driverName", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text("$routeName", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ExecGoldSoft)
                                Text("$vehicleType • لوحة: $vehiclePlate", fontSize = 11.5.sp, color = Color.White.copy(0.88f))
                            }
                            ThreeDIsometricBezierSchoolBusHeroAnimation(modifier = Modifier.size(88.dp))
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DriverMetricPill("المشتركون", "${subscribedStudents.size}", Icons.Filled.Groups, ExecNavy, isDark, Modifier.weight(1f))
                    DriverMetricPill("صعود الصباح", "$morningCount", Icons.Filled.WbSunny, ExecEmerald, isDark, Modifier.weight(1f))
                    DriverMetricPill("رحلة العودة", "$returnCount", Icons.Filled.Home, ExecGold, isDark, Modifier.weight(1f))
                }
            }
            if (isTodayDriverHoliday) {
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("driver_holiday_disabled_card"), shape = RoundedCornerShape(22.dp), color = if (isDark) Color(0xFF332609) else Color(0xFFFFFBEB), border = BorderStroke(1.5.dp, ExecGold)) {
                        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(shape = CircleShape, color = ExecGold.copy(0.18f), modifier = Modifier.size(62.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.EventBusy, null, tint = ExecGold, modifier = Modifier.size(32.dp)) }
                            }
                            Text("الرحلات متوقفة اليوم", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = if (isDark) ExecGoldSoft else Color(0xFF92400E))
                            Text(driverHolidayLabel ?: "عطلة رسمية", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ExecGold)
                            Text("تم تعطيل الماسح والرحلات تلقائياً لكون اليوم عطلة رسمية أو أسبوعية. استمتع بإجازتك ونراكم في يوم الدوام القادم.", fontSize = 12.sp, textAlign = TextAlign.Center, color = if (isDark) ExecGoldSoft.copy(0.85f) else Color(0xFFB45309))
                        }
                    }
                }
            } else {
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("driver_locked_phase_notice_banner"), shape = RoundedCornerShape(20.dp), color = if (isDeparturePhase) ExecNavy else ExecEmeraldDark, border = BorderStroke(1.2.dp, ExecGoldSoft.copy(0.65f))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(if (isDeparturePhase) Icons.Filled.Home else Icons.Filled.WbSunny, null, tint = ExecGoldSoft, modifier = Modifier.size(20.dp))
                                    Text(if (isDeparturePhase) "المرحلة النشطة: العودة للمنازل" else "المرحلة النشطة: صعود الصباح", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                                Surface(shape = RoundedCornerShape(50), color = ExecGoldSoft.copy(0.20f)) {
                                    Text("$doneInPhase / ${subscribedStudents.size}", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = ExecGoldSoft, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                                }
                            }
                            LinearProgressIndicator(progress = { progressPct }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)), color = ExecGoldSoft, trackColor = Color.White.copy(0.18f))
                            Text(if (isDeparturePhase) "امسح بطاقة كل طالب لتسجيل مغادرة العودة مرة واحدة فقط." else "امسح بطاقة كل طالب لتسجيل الصعود الصباحي مرة واحدة فقط.", fontSize = 11.sp, color = Color.White.copy(0.86f))
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "الماسح المباشر", 1 to "قائمة طلبة الخط (${subscribedStudents.size})").forEach { (idx, title) ->
                            val sel = activeTab == idx
                            Surface(onClick = { activeTab = idx }, shape = RoundedCornerShape(11.dp), color = if (sel) ExecEmerald else Color.Transparent, modifier = Modifier.weight(1f)) {
                                Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                if (activeTab == 0) {
                    item {
                        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (isDeparturePhase) ExecGold.copy(0.4f) else ExecEmerald.copy(0.3f)), shadowElevation = 3.dp) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.QrCodeScanner, null, tint = ExecEmerald, modifier = Modifier.size(20.dp))
                                        Text("ماسح باركود الطلبة", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    TextButton(onClick = { showCamera = !showCamera }) {
                                        Text(if (showCamera) "إيقاف الكاميرا" else "تشغيل الكاميرا", fontWeight = FontWeight.ExtraBold, color = if (showCamera) Color(0xFFB91C1C) else ExecEmerald)
                                    }
                                }
                                if (showCamera) {
                                    Box(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(16.dp)).border(2.dp, if (isDeparturePhase) ExecGold else ExecEmerald, RoundedCornerShape(16.dp))) {
                                        StandardQrCodeHelper.LiveCameraQrScannerBox(
                                            students = subscribedStudents,
                                            onQrCodeScanned = { code ->
                                                val updated = viewModel.recordStudentBusBoardingByQrOrId(qrOrStudentId = code, scanMode = lockedScanMode)
                                                if (updated != null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); lastScanned = updated; lastMode = lockedScanMode }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                lastScanned?.let { stu ->
                                    BezierInteractiveBoardingStatusCard(
                                        studentName = stu.fullNameWithFather, boardingStatus = lastMode.name,
                                        boardingTimestamp = stu.getEffectiveBoardingTimestampToday(todayIso),
                                        driverName = driverName, morningBoardedTime = stu.getMorningBoardedTimeToday(todayIso),
                                        returnDepartedTime = stu.getReturnDepartedTimeToday(todayIso),
                                        routeName = stu.busRouteName.ifBlank { routeName },
                                        vehicleDetails = "$vehicleType • لوحة: $vehiclePlate", onClick = {}, modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp),
                                label = { Text("بحث باسم الطالب أو الصف...") }, leadingIcon = { Icon(Icons.Filled.Search, null, tint = ExecEmerald) },
                                trailingIcon = { if (searchQuery.isNotBlank()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Filled.Close, null) } }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "الكل", 1 to "بانتظار المسح", 2 to "تم التسجيل").forEach { (idx, lbl) ->
                                    FilterChip(selected = listFilter == idx, onClick = { listFilter = idx }, label = { Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) })
                                }
                            }
                        }
                    }
                    items(filteredStudents, key = { it.id }) { stu ->
                        val morningDone = stu.isBoardedMorningToday(todayIso)
                        val returnDone = stu.isDepartedReturnToday(todayIso)
                        val locked = if (isDeparturePhase) returnDone else morningDone
                        val stamp = if (isDeparturePhase) stu.getReturnDepartedTimeToday(todayIso) else stu.getMorningBoardedTimeToday(todayIso)
                        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (locked) ExecEmerald.copy(0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(0.55f))) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(shape = CircleShape, color = (if (locked) ExecEmerald else ExecNavy).copy(0.12f), modifier = Modifier.size(44.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(if (locked) Icons.Filled.CheckCircle else Icons.Filled.Person, null, tint = if (locked) ExecEmerald else ExecNavy, modifier = Modifier.size(22.dp)) }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(stu.fullNameWithFather, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(stu.gradeClass, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (stamp.isNotBlank()) Text(if (isDeparturePhase) "غادر: $stamp" else "صعد: $stamp", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ExecEmerald)
                                }
                                Button(
                                    onClick = {
                                        val updated = viewModel.recordStudentBusBoardingByQrOrId(qrOrStudentId = stu.id, scanMode = lockedScanMode)
                                        if (updated != null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); lastScanned = updated; lastMode = lockedScanMode }
                                    },
                                    enabled = !locked, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = if (isDeparturePhase) ExecNavy else ExecEmerald, disabledContainerColor = ExecEmerald.copy(0.18f)),
                                    modifier = Modifier.testTag(if (isDeparturePhase) "driver_confirm_alighting_${stu.id}" else "driver_confirm_boarding_${stu.id}")
                                ) {
                                    Icon(if (locked) Icons.Filled.Lock else Icons.Filled.VerifiedUser, null, modifier = Modifier.size(15.dp), tint = if (locked) ExecEmerald else Color.White)
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (locked) "مسجل" else if (isDeparturePhase) "مغادرة" else "صعود", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = if (locked) ExecEmerald else Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("تسجيل الخروج", fontWeight = FontWeight.ExtraBold) },
            text = { Text("هل أنت متأكد من تسجيل الخروج من حساب السائق؟") },
            confirmButton = { Button(onClick = { showLogoutConfirm = false; viewModel.logout() }, colors = ButtonDefaults.buttonColors(containerColor = ExecEmerald)) { Text("خروج", fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun DriverMetricPill(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, isDark: Boolean, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, accent.copy(if (isDark) 0.35f else 0.22f)), shadowElevation = 2.dp) {
        Column(Modifier.padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            Text(label, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun DedicatedCanteenStaffPortalScreen(viewModel: SchoolViewModel) {
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val allStudents by viewModel.students.collectAsState()
    val haptic = LocalHapticFeedback.current
    val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }

    if (isDeveloperServiceLockedNow("canteen_wallet")) {
        DeveloperServiceLockedScreen("محفظة وحانوت المدرسة", onBack = { viewModel.logout() })
        return
    }

    val activeStudents = remember(allStudents, schoolConfig.schoolId) {
        allStudents.filter { it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId }
    }
    val allTransactionsToday = remember(activeStudents, todayIso) {
        activeStudents.flatMap { it.walletTransactions }.distinctBy { it.id }.filter { it.date == todayIso }
    }
    val salesTodayTotal = remember(allTransactionsToday) {
        allTransactionsToday.filter { it.type != CanteenTransactionType.TOP_UP }.sumOf { it.amount }
    }
    val topUpsTodayTotal = remember(allTransactionsToday) {
        allTransactionsToday.filter { it.type == CanteenTransactionType.TOP_UP }.sumOf { it.amount }
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var txFilter by remember { mutableIntStateOf(0) }
    var selectedStudentId by remember { mutableStateOf(activeStudents.firstOrNull()?.id ?: "") }
    val selectedStudent = remember(activeStudents, selectedStudentId) { activeStudents.firstOrNull { it.id == selectedStudentId } }
    var searchText by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("500") }
    var noteText by remember { mutableStateOf("مشتريات من الحانوت المدرسي") }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var feedbackOk by remember { mutableStateOf(true) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val filteredStudents = remember(activeStudents, searchText) {
        val q = searchText.trim()
        if (q.isEmpty()) activeStudents.take(8)
        else activeStudents.filter { it.fullNameWithFather.contains(q, true) || it.walletBarcode.contains(q, true) || it.gradeClass.contains(q, true) }.take(12)
    }
    val heroShape = remember {
        GenericShape { size, _ ->
            val w = size.width; val h = size.height; val d = (h * 0.10f).coerceIn(16f, 28f)
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h - d)
            cubicTo(w * 0.68f, h + d * 0.85f, w * 0.32f, h - d * 1.3f, 0f, h - d * 0.3f)
            close()
        }
    }
    Scaffold(modifier = Modifier.fillMaxSize().testTag("dedicated_canteen_portal_screen"), containerColor = MaterialTheme.colorScheme.background) { inner ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().shadow(10.dp, heroShape).clip(heroShape).background(Brush.linearGradient(listOf(ExecEmeraldDark, ExecEmerald, Color(0xFF92400E))))) {
                    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(0.16f), border = BorderStroke(1.dp, ExecGoldSoft.copy(0.75f))) {
                                Row(Modifier.padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Filled.Storefront, null, tint = ExecGoldSoft, modifier = Modifier.size(15.dp))
                                    Text("بوابة الحانوت • ${schoolConfig.schoolName}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Surface(onClick = { showLogoutConfirm = true }, shape = RoundedCornerShape(50), color = Color.White.copy(0.12f), border = BorderStroke(1.dp, ExecGoldSoft.copy(0.7f))) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = ExecGoldSoft, modifier = Modifier.size(14.dp))
                                    Text("خروج", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = ExecGoldSoft)
                                }
                            }
                        }
                        Text("أهلاً ${currentUser?.fullName?.ifBlank { "مسؤول الحانوت" } ?: "مسؤول الحانوت"}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = Color.White.copy(0.14f)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("مبيعات اليوم", fontSize = 10.5.sp, color = ExecGoldSoft)
                                    Text(formatIqdExec(salesTodayTotal), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = Color.White.copy(0.14f)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("الشحن اليوم", fontSize = 10.5.sp, color = ExecMintSoft)
                                    Text(formatIqdExec(topUpsTodayTotal), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
            if (!schoolConfig.isCanteenWalletEnabled) {
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFFFEF2F2), border = BorderStroke(1.dp, Color(0xFFDC2626))) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Lock, null, tint = Color(0xFFDC2626))
                            Text("نظام المحفظة والحانوت موقوف مؤقتاً من قِبل مدير المدرسة.", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF991B1B))
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0 to "نقطة البيع", 1 to "شحن الرصيد", 2 to "السجل اليومي").forEach { (idx, title) ->
                        val sel = activeTab == idx
                        Surface(onClick = {
                            activeTab = idx; feedbackMsg = null
                            if (idx == 0) { amountText = "500"; noteText = "مشتريات من الحانوت المدرسي" }
                            if (idx == 1) { amountText = "5000"; noteText = "شحن رصيد نقدي من كاشير الحانوت" }
                        }, shape = RoundedCornerShape(11.dp), color = if (sel) ExecEmerald else Color.Transparent, modifier = Modifier.weight(1f)) {
                            Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (activeTab == 0 || activeTab == 1) {
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, ExecEmerald.copy(0.28f))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("اختيار الطالب أو مسح المحفظة", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                Button(onClick = { showScanner = !showScanner }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), colors = ButtonDefaults.buttonColors(containerColor = if (showScanner) Color(0xFFB91C1C) else ExecEmerald)) {
                                    Icon(if (showScanner) Icons.Filled.Close else Icons.Filled.QrCodeScanner, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (showScanner) "إغلاق" else "مسح QR", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (showScanner) {
                                Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(14.dp)).border(2.dp, ExecEmerald, RoundedCornerShape(14.dp))) {
                                    StandardQrCodeHelper.LiveCameraQrScannerBox(
                                        students = activeStudents,
                                        onQrCodeScanned = { code ->
                                            val hit = viewModel.findStudentByWalletOrQrCode(code)
                                            if (hit != null) { selectedStudentId = hit.id; showScanner = false; haptic.performHapticFeedback(HapticFeedbackType.LongPress); feedbackMsg = "تم تحديد: ${hit.fullNameWithFather}"; feedbackOk = true }
                                            else { feedbackMsg = "لم يتم العثور على باركود مطابق"; feedbackOk = false }
                                        }, modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = searchText, onValueChange = { searchText = it },
                                modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp),
                                label = { Text("بحث بالاسم أو الباركود...") },
                                leadingIcon = { Icon(Icons.Filled.Search, null, tint = ExecEmerald) }
                            )
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                filteredStudents.forEach { stu ->
                                    FilterChip(selected = stu.id == selectedStudentId, onClick = { selectedStudentId = stu.id; feedbackMsg = null }, label = { Text(stu.fullNameWithFather, fontSize = 11.sp, maxLines = 1) })
                                }
                            }
                            selectedStudent?.let { stu ->
                                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = ExecEmeraldDark.copy(0.08f), border = BorderStroke(1.dp, ExecEmerald.copy(0.35f))) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(stu.fullNameWithFather, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("${stu.gradeClass}${if (stu.isWalletSuspended) " • محفظة مجمّدة" else ""}", fontSize = 11.sp, color = if (stu.isWalletSuspended) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(formatIqdExec(stu.walletBalance), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = ExecEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, ExecGold.copy(0.30f))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val quickAmounts = if (activeTab == 0) listOf(250, 500, 1000, 1500, 2000, 5000) else listOf(1000, 2000, 5000, 10000, 25000, 50000)
                            Text(if (activeTab == 0) "مبلغ البيع (د.ع)" else "مبلغ الشحن (د.ع)", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                quickAmounts.forEach { amt -> FilterChip(selected = amountText == amt.toString(), onClick = { amountText = amt.toString() }, label = { Text(formatIqdExec(amt), fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }) }
                            }
                            OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), label = { Text("المبلغ المخصص بالدينار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            OutlinedTextField(value = noteText, onValueChange = { noteText = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), label = { Text(if (activeTab == 0) "تفاصيل المشتريات" else "ملاحظة الشحن") })
                            feedbackMsg?.let { msg -> Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = if (feedbackOk) Color(0xFFECFDF5) else Color(0xFFFEF2F2)) { Text(msg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (feedbackOk) ExecEmeraldDark else Color(0xFFB91C1C), modifier = Modifier.padding(10.dp)) } }
                            Button(
                                onClick = {
                                    val stu = selectedStudent ?: run { feedbackMsg = "اختر طالباً أولاً"; feedbackOk = false; return@Button }
                                    val amt = amountText.toIntOrNull() ?: 0
                                    if (activeTab == 0) viewModel.processCanteenPurchase(stu.id, amt, noteText) { ok, msg, _ -> feedbackOk = ok; feedbackMsg = msg }
                                    else viewModel.topUpStudentWallet(stu.id, amt, noteText) { ok, msg -> feedbackOk = ok; feedbackMsg = msg }
                                },
                                enabled = selectedStudent != null && (amountText.toIntOrNull() ?: 0) > 0,
                                modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (activeTab == 0) ExecEmerald else ExecNavy)
                            ) { Icon(if (activeTab == 0) Icons.Filled.Storefront else Icons.Filled.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text(if (activeTab == 0) "تأكيد البيع والخصم" else "تأكيد شحن الرصيد", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                }
            } else {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "الكل", 1 to "مبيعات", 2 to "شحن").forEach { (i, lbl) ->
                            FilterChip(selected = txFilter == i, onClick = { txFilter = i }, label = { Text(lbl, fontWeight = FontWeight.Bold) })
                        }
                    }
                }
                val rows = allTransactionsToday.filter {
                    when (txFilter) { 1 -> it.type != CanteenTransactionType.TOP_UP; 2 -> it.type == CanteenTransactionType.TOP_UP; else -> true }
                }
                if (rows.isEmpty()) {
                    item { Text("لا توجد حركات مسجّلة اليوم حتى الآن.", modifier = Modifier.fillMaxWidth().padding(28.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(rows, key = { it.id }) { tx ->
                        val isTop = tx.type == CanteenTransactionType.TOP_UP
                        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, (if (isTop) ExecEmerald else ExecGold).copy(0.32f))) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(tx.studentName, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(tx.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${tx.timestamp} • الرصيد بعد: ${formatIqdExec(tx.balanceAfter)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${if (isTop) "+" else "-"}${formatIqdExec(tx.amount)}", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (isTop) ExecEmerald else Color(0xFFB45309))
                            }
                        }
                    }
                }
            }
        }
    }
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("تسجيل الخروج", fontWeight = FontWeight.ExtraBold) },
            text = { Text("هل أنت متأكد من تسجيل الخروج من حساب الحانوت؟") },
            confirmButton = { Button(onClick = { showLogoutConfirm = false; viewModel.logout() }, colors = ButtonDefaults.buttonColors(containerColor = ExecEmerald)) { Text("خروج", fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun DedicatedCanteenAccountsSectionCard(accounts: List<UserAccount>, schoolConfig: SchoolConfig, viewModel: SchoolViewModel) {
    val canteenAccounts = remember(accounts) { accounts.filter { it.isDedicatedCanteenAccount }.sortedBy { it.fullName } }
    var showCreateDialog by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, ExecGold.copy(0.45f)), shadowElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = ExecGold.copy(0.16f), modifier = Modifier.size(36.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Storefront, null, tint = ExecGold, modifier = Modifier.size(20.dp)) }
                    }
                    Column {
                        Text("حسابات صاحب الحانوت", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("واجهة كاشير ومحفظة مستقلة بدون باقي أقسام المدرسة", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(onClick = { showCreateDialog = true }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), colors = ButtonDefaults.buttonColors(containerColor = ExecGold), modifier = Modifier.testTag("add_canteen_staff_btn")) {
                    Text("+ حساب حانوت", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
            if (canteenAccounts.isEmpty()) {
                Text("لا يوجد حساب مخصص للحانوت بعد. اضغط «+ حساب حانوت» لإنشاء حساب مستقل للعامل.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                canteenAccounts.forEach { acc ->
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f), border = BorderStroke(0.8.dp, ExecEmerald.copy(0.25f))) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(acc.fullName, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text("المستخدم: ${acc.username} • ${if (acc.phone.isNotBlank()) acc.phone else "بدون هاتف"}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = acc.isActive, onCheckedChange = { viewModel.toggleAccountActive(acc.id) })
                        }
                    }
                }
            }
        }
    }
    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("canteen${(10..99).random()}") }; var pass by remember { mutableStateOf("${(1000..9999).random()}") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("إنشاء حساب صاحب الحانوت", fontWeight = FontWeight.ExtraBold) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("الاسم الكامل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(user, { user = it }, label = { Text("اسم المستخدم (${schoolConfig.schoolId}-...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pass, { pass = it }, label = { Text("كلمة المرور") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            } },
            confirmButton = { Button(onClick = { val c = viewModel.addTeacherAccount(name.ifBlank { "صاحب الحانوت" }, "صاحب الحانوت المدرسي", "CANTEEN_ONLY", phone, user, pass, canModerateActivities = false, canManageCanteen = true, canManageTransport = false); if (c != null) showCreateDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = ExecEmerald)) { Text("إنشاء الحساب", fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("إلغاء") } }
        )
    }
}
