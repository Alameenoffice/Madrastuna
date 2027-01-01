package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import com.example.model.*
import com.example.ui.components.ArabicCalendarDateHelper
import com.example.ui.components.DeveloperServiceLockedScreen
import com.example.ui.components.isDeveloperServiceLockedNow
import com.example.util.StandardQrCodeHelper
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.launch
import java.util.Locale

private val ExecEmeraldDark = Color(0xFF064E3B)
private val ExecEmerald = Color(0xFF059669)
private val ExecNavy = Color(0xFF0F3D5E)
private val ExecGold = Color(0xFFD97706)
private val ExecGoldSoft = Color(0xFFFDE68A)
private val ExecMintSoft = Color(0xFFA7F3D0)
private val ExecDanger = Color(0xFFDC2626)

private fun formatIqdExec(value: Int): String = "%,d د.ع".format(Locale.US, value)

@Composable
fun ModernDriverPortalScreen(viewModel: SchoolViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val students by viewModel.students.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()
    val todayIso = remember { ArabicCalendarDateHelper.todayIsoDate() }
    val schoolCode = remember(schoolConfig.schoolId) { schoolConfig.schoolId.ifBlank { "default_school" } }

    // تعتمد العطلة فقط على إعدادات المدرسة الفعلية بعد إلغاء التثبيت الإجباري للجمعة والسبت
    val driverHolidayLabel = remember(holidaysConfig, todayIso) {
        viewModel.getHolidayLabelForDate(todayIso)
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
    val activeRouteId = remember(matchedDriverRoute) { matchedDriverRoute?.id?.ifBlank { "default_route" } ?: "default_route" }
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
            route.id == allRoutes.firstOrNull()?.id -> allSub.filter { s -> allRoutes.filter { it.id != route.id }.none { it.matchesStudent(s, false) } }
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
        ?: currentUser?.fullName?.takeIf { it.isNotBlank() } ?: schoolConfig.busDriverName.ifBlank { "الكابتن" }
    val routeName = matchedDriverRoute?.routeAreaName?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busRouteAreaName.ifBlank { "الخط المدرسي المعتمد" }
    val vehicleType = matchedDriverRoute?.vehicleTypeAndColor?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busVehicleTypeAndColor.ifBlank { "مركبة النقل المدرسي" }
    val vehiclePlate = matchedDriverRoute?.vehiclePlateNumber?.takeIf { it.isNotBlank() }
        ?: schoolConfig.busVehicleNumber.ifBlank { "معتمدة" }

    val gpsController = remember { DriverLiveGpsController(context) }
    var isGpsBroadcasting by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }
    var myLiveLoc by remember { mutableStateOf<LiveBusLocation?>(null) }
    var sharedDest by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var lastPublishMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(schoolCode) { sharedDest = LiveBusGpsCloudStore.fetchSchoolDestination(schoolCode) }

    fun beginGpsStream() {
        gpsError = null; isGpsBroadcasting = true
        gpsController.start(
            onFix = { loc ->
                val now = System.currentTimeMillis()
                val speedKmh = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
                val live = LiveBusLocation(
                    routeId = activeRouteId, driverName = driverName, routeName = routeName,
                    vehicleInfo = "$vehicleType • $vehiclePlate", latitude = loc.latitude, longitude = loc.longitude,
                    speedKmh = speedKmh, bearing = if (loc.hasBearing()) loc.bearing else 0f,
                    isTrackingActive = true, phaseLabel = if (isDeparturePhase) "رحلة العودة" else "الرحلة الصباحية",
                    destLat = sharedDest?.first ?: 0.0, destLng = sharedDest?.second ?: 0.0, updatedAtMillis = now
                )
                myLiveLoc = live
                if (now - lastPublishMs >= 3000L) {
                    lastPublishMs = now
                    scope.launch { LiveBusGpsCloudStore.publishLocation(schoolCode, live) }
                }
            },
            onError = { err -> gpsError = err; isGpsBroadcasting = false }
        )
    }

    fun stopGpsStream() {
        gpsController.stop(); isGpsBroadcasting = false
        myLiveLoc?.let { last ->
            val off = last.copy(isTrackingActive = false, updatedAtMillis = System.currentTimeMillis())
            myLiveLoc = off
            scope.launch { LiveBusGpsCloudStore.publishLocation(schoolCode, off) }
        }
    }

    DisposableEffect(Unit) { onDispose { gpsController.stop() } }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val ok = res[Manifest.permission.ACCESS_FINE_LOCATION] == true || res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) beginGpsStream() else gpsError = "يجب السماح بصلاحية الموقع لتفعيل التتبع المباشر"
    }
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
            val w = size.width; val h = size.height; val d = (h * 0.09f).coerceIn(14f, 26f)
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h - d)
            cubicTo(w * 0.68f, h + d * 0.75f, w * 0.32f, h - d * 1.15f, 0f, h - d * 0.25f)
            close()
        }
    }
    Scaffold(modifier = Modifier.fillMaxSize().testTag("driver_exclusive_scanner_screen"), containerColor = MaterialTheme.colorScheme.background) { inner ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().shadow(8.dp, heroShape).clip(heroShape).background(Brush.linearGradient(listOf(ExecEmeraldDark, ExecNavy)))) {
                    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(0.14f), border = BorderStroke(1.dp, ExecGoldSoft.copy(0.55f))) {
                                Row(Modifier.padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.DirectionsBus, null, tint = ExecGoldSoft, modifier = Modifier.size(15.dp))
                                    Text("بوابة الكابتن • ${schoolConfig.schoolName}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Surface(onClick = { showLogoutConfirm = true }, shape = RoundedCornerShape(50), color = Color.White.copy(0.10f), border = BorderStroke(1.dp, ExecGoldSoft.copy(0.6f)), modifier = Modifier.testTag("driver_exclusive_logout_btn")) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = ExecGoldSoft, modifier = Modifier.size(14.dp))
                                    Text("خروج", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = ExecGoldSoft)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("أهلاً كابتن $driverName", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text(routeName, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ExecGoldSoft)
                                Text("$vehicleType • لوحة: $vehiclePlate", fontSize = 11.5.sp, color = Color.White.copy(0.84f))
                            }
                            ThreeDIsometricBezierSchoolBusHeroAnimation(modifier = Modifier.size(72.dp))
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
            item {
                Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (isGpsBroadcasting) ExecEmerald else MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Surface(shape = CircleShape, color = (if (isGpsBroadcasting) ExecEmerald else ExecNavy).copy(0.14f), modifier = Modifier.size(36.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(if (isGpsBroadcasting) Icons.Filled.GpsFixed else Icons.Filled.GpsOff, null, tint = if (isGpsBroadcasting) ExecEmerald else ExecNavy, modifier = Modifier.size(19.dp)) }
                                }
                                Column {
                                    Text(if (isGpsBroadcasting) "بث الموقع المباشر مفعّل" else "بث الموقع المباشر متوقف", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(if (isGpsBroadcasting) "يظهر موقعك الآن للأهل والمدرسة على الخريطة" else "شغّل البث عند الانطلاق لمتابعة الأهل للمركبة", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = {
                                    if (isGpsBroadcasting) stopGpsStream()
                                    else {
                                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                        if (ok) beginGpsStream()
                                        else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isGpsBroadcasting) ExecDanger else ExecEmerald)
                            ) { Text(if (isGpsBroadcasting) "إيقاف" else "بدء البث", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold) }
                        }
                        gpsError?.let { Text(it, fontSize = 11.sp, color = ExecDanger, fontWeight = FontWeight.Bold) }
                        if (isGpsBroadcasting || myLiveLoc?.hasValidCoords == true) {
                            LiveBusTrackingMapView(schoolId = schoolCode, preferredRouteId = activeRouteId, heightDp = 190, overrideLocation = myLiveLoc)
                        }
                    }
                }
            }
            if (isTodayDriverHoliday) {
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("driver_holiday_disabled_card"), shape = RoundedCornerShape(20.dp), color = if (isDark) Color(0xFF332609) else Color(0xFFFFFBEB), border = BorderStroke(1.3.dp, ExecGold)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.EventBusy, null, tint = ExecGold, modifier = Modifier.size(34.dp))
                            Text("الرحلات متوقفة اليوم ($driverHolidayLabel)", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (isDark) ExecGoldSoft else Color(0xFF92400E), textAlign = TextAlign.Center)
                            Text("تم تعطيل الماسح تلقائياً حسب جدول العطل المفعّل من إدارة المدرسة.", fontSize = 11.5.sp, textAlign = TextAlign.Center, color = if (isDark) ExecGoldSoft.copy(0.8f) else Color(0xFFB45309))
                        }
                    }
                }
            } else {
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("driver_locked_phase_notice_banner"), shape = RoundedCornerShape(18.dp), color = if (isDeparturePhase) ExecNavy else ExecEmeraldDark) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(if (isDeparturePhase) "المرحلة النشطة: العودة للمنازل" else "المرحلة النشطة: صعود الصباح", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text("$doneInPhase / ${subscribedStudents.size}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = ExecGoldSoft)
                            }
                            LinearProgressIndicator(progress = { progressPct }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)), color = ExecGoldSoft, trackColor = Color.White.copy(0.18f))
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "الماسح المباشر", 1 to "طلبة الخط (${subscribedStudents.size})").forEach { (idx, title) ->
                            val sel = activeTab == idx
                            Surface(onClick = { activeTab = idx }, shape = RoundedCornerShape(11.dp), color = if (sel) ExecEmerald else Color.Transparent, modifier = Modifier.weight(1f)) {
                                Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                }
                if (activeTab == 0) {
                    item {
                        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, ExecEmerald.copy(0.3f))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text("ماسح باركود الطلبة", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    TextButton(onClick = { showCamera = !showCamera }) { Text(if (showCamera) "إيقاف الكاميرا" else "تشغيل الكاميرا", fontWeight = FontWeight.ExtraBold, color = if (showCamera) ExecDanger else ExecEmerald) }
                                }
                                if (showCamera) {
                                    Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(14.dp)).border(2.dp, ExecEmerald, RoundedCornerShape(14.dp))) {
                                        StandardQrCodeHelper.LiveCameraQrScannerBox(students = subscribedStudents, onQrCodeScanned = { code ->
                                            val updated = viewModel.recordStudentBusBoardingByQrOrId(qrOrStudentId = code, scanMode = lockedScanMode)
                                            if (updated != null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); lastScanned = updated; lastMode = lockedScanMode }
                                        }, modifier = Modifier.fillMaxSize())
                                    }
                                }
                                lastScanned?.let { stu ->
                                    BezierInteractiveBoardingStatusCard(studentName = stu.fullNameWithFather, boardingStatus = lastMode.name, boardingTimestamp = stu.getEffectiveBoardingTimestampToday(todayIso), driverName = driverName, morningBoardedTime = stu.getMorningBoardedTimeToday(todayIso), returnDepartedTime = stu.getReturnDepartedTimeToday(todayIso), routeName = stu.busRouteName.ifBlank { routeName }, vehicleDetails = "$vehicleType • لوحة: $vehiclePlate", onClick = {}, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(searchQuery, { searchQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), label = { Text("بحث باسم الطالب أو الصف...") }, leadingIcon = { Icon(Icons.Filled.Search, null, tint = ExecEmerald) })
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(0 to "الكل", 1 to "بانتظار المسح", 2 to "تم التسجيل").forEach { (i, lbl) -> FilterChip(selected = listFilter == i, onClick = { listFilter = i }, label = { Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }) } }
                        }
                    }
                    items(filteredStudents, key = { it.id }) { stu ->
                        val locked = if (isDeparturePhase) stu.isDepartedReturnToday(todayIso) else stu.isBoardedMorningToday(todayIso)
                        val stamp = if (isDeparturePhase) stu.getReturnDepartedTimeToday(todayIso) else stu.getMorningBoardedTimeToday(todayIso)
                        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (locked) ExecEmerald.copy(0.45f) else MaterialTheme.colorScheme.outlineVariant)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(stu.fullNameWithFather, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${stu.gradeClass}${if (stamp.isNotBlank()) " • $stamp" else ""}", fontSize = 10.5.sp, color = if (locked) ExecEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(onClick = { val u = viewModel.recordStudentBusBoardingByQrOrId(stu.id, lockedScanMode); if (u != null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); lastScanned = u; lastMode = lockedScanMode } }, enabled = !locked, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), colors = ButtonDefaults.buttonColors(containerColor = if (isDeparturePhase) ExecNavy else ExecEmerald)) {
                                    Text(if (locked) "مسجل" else if (isDeparturePhase) "مغادرة" else "صعود", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showLogoutConfirm) {
        AlertDialog(onDismissRequest = { showLogoutConfirm = false }, title = { Text("تسجيل الخروج", fontWeight = FontWeight.ExtraBold) }, text = { Text("سيتم إيقاف بث الموقع وتسجيل الخروج من حساب الكابتن.") }, confirmButton = { Button(onClick = { stopGpsStream(); showLogoutConfirm = false; viewModel.logout() }, colors = ButtonDefaults.buttonColors(containerColor = ExecEmerald)) { Text("خروج") } }, dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("إلغاء") } })
    }
}

@Composable
private fun DriverMetricPill(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, isDark: Boolean, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, accent.copy(if (isDark) 0.35f else 0.22f))) {
        Column(Modifier.padding(vertical = 9.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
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
    if (isDeveloperServiceLockedNow("canteen_wallet")) { DeveloperServiceLockedScreen("محفظة وحانوت المدرسة", onBack = { viewModel.logout() }); return }

    val activeStudents = remember(allStudents, schoolConfig.schoolId) { allStudents.filter { it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId } }
    val allTxToday = remember(activeStudents, todayIso) { activeStudents.flatMap { it.walletTransactions }.distinctBy { it.id }.filter { it.date == todayIso } }
    // تحسب المبيعات فقط من العمليات الموافق عليها PURCHASE_APPROVED ولا يدخل فيها المرفوض إطلاقاً
    val salesTodayTotal = remember(allTxToday) { allTxToday.filter { it.type == CanteenTransactionType.PURCHASE_APPROVED }.sumOf { it.amount } }
    val topUpsTodayTotal = remember(allTxToday) { allTxToday.filter { it.type == CanteenTransactionType.TOP_UP }.sumOf { it.amount } }
    val rejectedCountToday = remember(allTxToday) { allTxToday.count { it.type == CanteenTransactionType.PURCHASE_REJECTED } }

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
        if (q.isEmpty()) activeStudents.take(8) else activeStudents.filter { it.fullNameWithFather.contains(q, true) || it.walletBarcode.contains(q, true) || it.gradeClass.contains(q, true) }.take(12)
    }
    Scaffold(modifier = Modifier.fillMaxSize().testTag("dedicated_canteen_portal_screen"), containerColor = MaterialTheme.colorScheme.background) { inner ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(ExecEmeraldDark, ExecEmerald, Color(0xFF92400E))))) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(0.16f)) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Filled.Storefront, null, tint = ExecGoldSoft, modifier = Modifier.size(15.dp))
                                    Text("بوابة الحانوت • ${schoolConfig.schoolName}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                            Surface(onClick = { showLogoutConfirm = true }, shape = RoundedCornerShape(50), color = Color.White.copy(0.14f)) { Text("خروج", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = ExecGoldSoft, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) }
                        }
                        Text("أهلاً ${currentUser?.fullName?.ifBlank { "مسؤول الحانوت" } ?: "مسؤول الحانوت"}", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = Color.White.copy(0.14f)) { Column(Modifier.padding(10.dp)) { Text("المبيعات الناجحة", fontSize = 10.5.sp, color = ExecGoldSoft); Text(formatIqdExec(salesTodayTotal), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) } }
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = Color.White.copy(0.14f)) { Column(Modifier.padding(10.dp)) { Text("الشحن اليوم", fontSize = 10.5.sp, color = ExecMintSoft); Text(formatIqdExec(topUpsTodayTotal), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) } }
                        }
                        if (rejectedCountToday > 0) Text("محاولات مرفوضة اليوم (غير محتسبة بالمبيعات): $rejectedCountToday", fontSize = 10.5.sp, color = Color(0xFFFECACA), fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0 to "نقطة البيع", 1 to "شحن الرصيد", 2 to "السجل اليومي").forEach { (idx, title) ->
                        val sel = activeTab == idx
                        Surface(onClick = { activeTab = idx; feedbackMsg = null; if (idx == 0) { amountText = "500"; noteText = "مشتريات من الحانوت المدرسي" }; if (idx == 1) { amountText = "5000"; noteText = "شحن رصيد نقدي" } }, shape = RoundedCornerShape(11.dp), color = if (sel) ExecEmerald else Color.Transparent, modifier = Modifier.weight(1f)) {
                            Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
            if (activeTab == 0 || activeTab == 1) {
                item {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, ExecEmerald.copy(0.28f))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("اختيار الطالب", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                Button(onClick = { showScanner = !showScanner }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), colors = ButtonDefaults.buttonColors(containerColor = if (showScanner) ExecDanger else ExecEmerald)) { Text(if (showScanner) "إغلاق" else "مسح QR", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                            }
                            if (showScanner) {
                                Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp)).border(2.dp, ExecEmerald, RoundedCornerShape(14.dp))) {
                                    StandardQrCodeHelper.LiveCameraQrScannerBox(students = activeStudents, onQrCodeScanned = { code ->
                                        val hit = viewModel.findStudentByWalletOrQrCode(code)
                                        if (hit != null) { selectedStudentId = hit.id; showScanner = false; haptic.performHapticFeedback(HapticFeedbackType.LongPress); feedbackMsg = "تم تحديد: ${hit.fullNameWithFather}"; feedbackOk = true }
                                        else { feedbackMsg = "لم يتم العثور على باركود مطابق"; feedbackOk = false }
                                    }, modifier = Modifier.fillMaxSize())
                                }
                            }
                            OutlinedTextField(searchText, { searchText = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), label = { Text("بحث بالاسم أو الباركود...") }, leadingIcon = { Icon(Icons.Filled.Search, null, tint = ExecEmerald) })
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { filteredStudents.forEach { stu -> FilterChip(selected = stu.id == selectedStudentId, onClick = { selectedStudentId = stu.id; feedbackMsg = null }, label = { Text(stu.fullNameWithFather, fontSize = 11.sp, maxLines = 1) }) } }
                            selectedStudent?.let { stu ->
                                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = ExecEmeraldDark.copy(0.08f)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) { Text(stu.fullNameWithFather, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold); Text(stu.gradeClass, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        Text(formatIqdExec(stu.walletBalance), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = ExecEmerald)
                                    }
                                }
                            }
                            val quicks = if (activeTab == 0) listOf(250, 500, 1000, 1500, 2000, 5000) else listOf(1000, 2000, 5000, 10000, 25000)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { quicks.forEach { amt -> FilterChip(selected = amountText == amt.toString(), onClick = { amountText = amt.toString() }, label = { Text(formatIqdExec(amt), fontSize = 11.sp, fontWeight = FontWeight.Bold) }) } }
                            OutlinedTextField(amountText, { amountText = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), label = { Text("المبلغ (د.ع)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            OutlinedTextField(noteText, { noteText = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), label = { Text("التفاصيل") })
                            feedbackMsg?.let { msg -> Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = if (feedbackOk) Color(0xFFECFDF5) else Color(0xFFFEF2F2)) { Text(msg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (feedbackOk) ExecEmeraldDark else ExecDanger, modifier = Modifier.padding(10.dp)) } }
                            Button(onClick = {
                                val stu = selectedStudent ?: return@Button
                                val amt = amountText.toIntOrNull() ?: 0
                                if (activeTab == 0) viewModel.processCanteenPurchase(stu.id, amt, noteText) { ok, msg, _ -> feedbackOk = ok; feedbackMsg = msg }
                                else viewModel.topUpStudentWallet(stu.id, amt, noteText) { ok, msg -> feedbackOk = ok; feedbackMsg = msg }
                            }, enabled = selectedStudent != null && (amountText.toIntOrNull() ?: 0) > 0, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = if (activeTab == 0) ExecEmerald else ExecNavy)) { Text(if (activeTab == 0) "تأكيد البيع والخصم" else "تأكيد شحن الرصيد", fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                }
            } else {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "الكل", 1 to "المبيعات الناجحة", 2 to "الشحن", 3 to "المرفوضة").forEach { (i, lbl) -> FilterChip(selected = txFilter == i, onClick = { txFilter = i }, label = { Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold) }) }
                    }
                }
                val rows = allTxToday.filter { when (txFilter) { 1 -> it.type == CanteenTransactionType.PURCHASE_APPROVED; 2 -> it.type == CanteenTransactionType.TOP_UP; 3 -> it.type == CanteenTransactionType.PURCHASE_REJECTED; else -> true } }
                if (rows.isEmpty()) item { Text("لا توجد حركات مطابقة اليوم.", modifier = Modifier.fillMaxWidth().padding(28.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                else items(rows, key = { it.id }) { tx ->
                    val isTop = tx.type == CanteenTransactionType.TOP_UP; val isRej = tx.type == CanteenTransactionType.PURCHASE_REJECTED
                    val col = when { isRej -> ExecDanger; isTop -> ExecEmerald; else -> ExecNavy }
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(14.dp), color = if (isRej) Color(0xFFFFF1F2) else MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, col.copy(0.35f))) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(tx.studentName, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text(if (isRej) "مرفوضة • غير محتسبة بالمبيعات" else tx.note, fontSize = 11.sp, color = if (isRej) ExecDanger else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tx.timestamp} • الرصيد: ${formatIqdExec(tx.balanceAfter)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(when { isRej -> "مرفوضة"; isTop -> "+${formatIqdExec(tx.amount)}"; else -> "-${formatIqdExec(tx.amount)}" }, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = col)
                        }
                    }
                }
            }
        }
    }
    if (showLogoutConfirm) AlertDialog(onDismissRequest = { showLogoutConfirm = false }, title = { Text("تسجيل الخروج", fontWeight = FontWeight.ExtraBold) }, text = { Text("تأكيد الخروج من بوابة الحانوت؟") }, confirmButton = { Button(onClick = { showLogoutConfirm = false; viewModel.logout() }, colors = ButtonDefaults.buttonColors(containerColor = ExecEmerald)) { Text("خروج") } }, dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("إلغاء") } })
}

@Composable
fun DedicatedCanteenAccountsSectionCard(accounts: List<UserAccount>, schoolConfig: SchoolConfig, viewModel: SchoolViewModel) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val canteenAccounts = remember(accounts) { accounts.filter { it.isDedicatedCanteenAccount }.sortedBy { it.fullName } }
    var showCreate by remember { mutableStateOf(false) }
    var editingAcc by remember { mutableStateOf<UserAccount?>(null) }
    var deletingAcc by remember { mutableStateOf<UserAccount?>(null) }

    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, ExecGold.copy(0.45f)), shadowElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = ExecGold.copy(0.14f), modifier = Modifier.size(36.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Storefront, null, tint = ExecGold, modifier = Modifier.size(20.dp)) } }
                    Column {
                        Text("إدارة حسابات الحانوت", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("حسابات كاشير مستقلة لإدارة البيع والمحفظة فقط", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(onClick = { showCreate = true }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), colors = ButtonDefaults.buttonColors(containerColor = ExecGold), modifier = Modifier.testTag("add_canteen_staff_btn")) { Text("+ حساب جديد", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
            }
            if (canteenAccounts.isEmpty()) {
                Text("لا يوجد حساب مخصص للحانوت بعد. اضغط «+ حساب جديد» لإضافة مسؤول الحانوت.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                canteenAccounts.forEach { acc ->
                    var showPass by remember(acc.id) { mutableStateOf(false) }
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(0.35f), border = BorderStroke(0.9.dp, ExecEmerald.copy(0.28f))) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(acc.fullName, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(if (acc.phone.isNotBlank()) "الهاتف: ${acc.phone}" else "مسؤول الحانوت المدرسي", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = acc.isActive, onCheckedChange = { viewModel.toggleAccountActive(acc.id) })
                            }
                            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("اسم المستخدم", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Text(acc.username, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        }
                                        IconButton(onClick = { clipboard.setText(AnnotatedString(acc.username)); Toast.makeText(ctx, "تم نسخ اسم المستخدم", Toast.LENGTH_SHORT).show() }, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.ContentCopy, "نسخ", tint = ExecEmerald, modifier = Modifier.size(16.dp)) }
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("كلمة المرور", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Text(if (showPass) acc.password else "••••••", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) }
                                        }
                                        Row {
                                            IconButton(onClick = { showPass = !showPass }, modifier = Modifier.size(30.dp)) { Icon(if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "إظهار", tint = ExecNavy, modifier = Modifier.size(16.dp)) }
                                            IconButton(onClick = { clipboard.setText(AnnotatedString(acc.password)); Toast.makeText(ctx, "تم نسخ كلمة المرور", Toast.LENGTH_SHORT).show() }, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.ContentCopy, "نسخ", tint = ExecEmerald, modifier = Modifier.size(16.dp)) }
                                        }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = {
                                    val txt = "بيانات دخول بوابة الحانوت (${schoolConfig.schoolName})\nالمستخدم: ${acc.username}\nكلمة المرور: ${acc.password}"
                                    clipboard.setText(AnnotatedString(txt)); Toast.makeText(ctx, "تم نسخ بيانات الدخول كاملة", Toast.LENGTH_SHORT).show()
                                }, modifier = Modifier.weight(1.2f), contentPadding = PaddingValues(vertical = 6.dp), shape = RoundedCornerShape(10.dp)) { Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text("نسخ الكل", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                OutlinedButton(onClick = { editingAcc = acc }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp), shape = RoundedCornerShape(10.dp)) { Icon(Icons.Filled.Edit, null, modifier = Modifier.size(14.dp), tint = ExecNavy); Spacer(Modifier.width(4.dp)); Text("تعديل", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ExecNavy) }
                                OutlinedButton(onClick = { deletingAcc = acc }, modifier = Modifier.weight(0.9f), contentPadding = PaddingValues(vertical = 6.dp), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, ExecDanger.copy(0.6f))) { Icon(Icons.Filled.DeleteOutline, null, modifier = Modifier.size(14.dp), tint = ExecDanger); Spacer(Modifier.width(3.dp)); Text("حذف", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ExecDanger) }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showCreate) CanteenAccountEditorDialog(schoolConfig, null, { showCreate = false }) { n, ph, u, p ->
        val c = viewModel.addTeacherAccount(n.ifBlank { "مسؤول الحانوت" }, "مسؤول الحانوت المدرسي", "CANTEEN_ONLY", ph, u, p, canModerateActivities = false, canManageCanteen = true, canManageTransport = false)
        if (c != null) showCreate = false
    }
    editingAcc?.let { acc -> CanteenAccountEditorDialog(schoolConfig, acc, { editingAcc = null }) { n, ph, u, p ->
        viewModel.updateTeacherAccount(teacherId = acc.id, fullName = n.ifBlank { acc.fullName }, specialty = "مسؤول الحانوت المدرسي", assignedClasses = "CANTEEN_ONLY", phone = ph, username = u, password = p, canManageCanteen = true)
        editingAcc = null
    } }
    deletingAcc?.let { acc ->
        AlertDialog(onDismissRequest = { deletingAcc = null }, title = { Text("حذف حساب الحانوت", fontWeight = FontWeight.ExtraBold) }, text = { Text("هل أنت متأكد من حذف حساب «${acc.fullName}» نهائياً؟") }, confirmButton = { Button(onClick = { viewModel.deleteCanteenStaffAccount(acc.id); deletingAcc = null }, colors = ButtonDefaults.buttonColors(containerColor = ExecDanger)) { Text("حذف نهائي", fontWeight = FontWeight.Bold) } }, dismissButton = { TextButton(onClick = { deletingAcc = null }) { Text("إلغاء") } })
    }
}

@Composable
private fun CanteenAccountEditorDialog(schoolConfig: SchoolConfig, existing: UserAccount?, onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    val prefix = "${schoolConfig.schoolId}-"
    val cleanUser = existing?.username?.let { if (schoolConfig.schoolId.isNotBlank() && it.startsWith(prefix)) it.removePrefix(prefix) else it } ?: "canteen${(10..99).random()}"
    var name by remember(existing) { mutableStateOf(existing?.fullName ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
    var user by remember(existing) { mutableStateOf(cleanUser) }
    var pass by remember(existing) { mutableStateOf(existing?.password ?: "${(1000..9999).random()}") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة مسؤول حانوت" else "تعديل حساب الحانوت", fontWeight = FontWeight.ExtraBold) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("الاسم الكامل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("رقم الهاتف (اختياري)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(user, { user = it }, label = { Text("اسم المستخدم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pass, { pass = it }, label = { Text("كلمة المرور") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        } },
        confirmButton = { Button(onClick = { onSave(name.trim(), phone.trim(), user.trim(), pass.trim()) }, enabled = user.isNotBlank() && pass.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = ExecEmerald)) { Text(if (existing == null) "إنشاء الحساب" else "حفظ التعديل", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
