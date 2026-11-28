package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AttendanceStatus
import com.example.model.CanteenTransactionType
import com.example.model.CanteenWalletTransaction
import com.example.model.DailyGateLogEntry
import com.example.model.DeveloperBroadcastItem
import com.example.model.GateScanMode
import com.example.model.OccasionIconKey
import com.example.model.SchoolConfig
import com.example.model.StudentAutoBadge
import com.example.model.StudentRecord
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import com.example.ui.theme.CardSurfaceWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldFoil
import com.example.ui.theme.RoyalGreen
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMutedGreen
import com.example.ui.theme.WarmGoldLight
import com.example.ui.theme.WarningAmber
import com.example.util.DocumentAndIdExporter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentAutoBadgesRow(
    badges: List<StudentAutoBadge>,
    modifier: Modifier = Modifier
) {
    if (badges.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        badges.forEach { badge ->
            val bgColor = if (badge.isGoldAttendance) {
                Color(0xFFECFDF5)
            } else {
                DeepEmerald.copy(alpha = 0.08f)
            }
            val borderColor = if (badge.isGoldAttendance) {
                EmeraldAccent.copy(alpha = 0.45f)
            } else {
                DeepEmerald.copy(alpha = 0.28f)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 0.dp,
                modifier = Modifier.height(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (badge.isGoldAttendance) Icons.Default.Verified else Icons.Default.EmojiEvents,
                        contentDescription = badge.title,
                        tint = DeepEmerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = badge.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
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

@Composable
fun DigitalStudentIdCardView(
    student: StudentRecord,
    schoolConfig: SchoolConfig,
    badges: List<StudentAutoBadge>,
    onSavePng: () -> Unit,
    onExportPdf: () -> Unit,
    initialWalletMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    var isWalletPassMode by remember(student.id, initialWalletMode) { mutableStateOf(initialWalletMode) }
    LaunchedEffect(isWalletPassMode) {
        DocumentAndIdExporter.activeWalletPassExportMode = isWalletPassMode
    }
    val todayIso = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }
    val localCardContext = androidx.compose.ui.platform.LocalContext.current
    val isTodayOfficialHoliday = remember(todayIso, schoolConfig.schoolId) {
        com.example.viewmodel.SchoolViewModel.activeInstance?.isDateHoliday(todayIso) == true
    }
    val todayAttendanceNormalized = remember(student, todayIso, isTodayOfficialHoliday) {
        val raw = (
            student.dailyAttendance[todayIso]
                ?: if (com.example.model.ArabicTextNormalizer.normalizeDateIso(student.todayStatusDate) == todayIso) student.todayStatus else ""
            ).trim().uppercase()
        when {
            raw == "HOLIDAY" || (raw.isEmpty() && isTodayOfficialHoliday) -> "HOLIDAY"
            raw == "PRESENT" -> "PRESENT"
            raw == "ABSENT" -> "ABSENT"
            raw == "LATE" -> "LATE"
            raw == "EXCUSED" -> "EXCUSED"
            student.getGateLogForDate(todayIso)?.checkInTime?.isNotBlank() == true -> "PRESENT"
            else -> "UNRECORDED"
        }
    }
    val todayAttendanceLabel = remember(todayAttendanceNormalized) {
        when (todayAttendanceNormalized) {
            "HOLIDAY" -> "عطلة رسمية"
            "PRESENT" -> "حاضر ✓"
            "ABSENT" -> "غائب"
            "LATE" -> "متأخر"
            "EXCUSED" -> "مجاز رسمياً"
            else -> "لم يُرصد بعد"
        }
    }
    val isSmartIdExamPassEnabled = remember(schoolConfig.schoolId, student.id) {
        com.example.ui.screens.MinistryDataPersistenceManager.isSmartIdExamPassEnabled(
            localCardContext,
            schoolConfig.schoolId.ifBlank { "default_school" }
        )
    }
    val isStudentExamAllowed = remember(schoolConfig.schoolId, student.id) {
        com.example.ui.screens.MinistryDataPersistenceManager.isStudentExamAllowed(
            localCardContext,
            schoolConfig.schoolId.ifBlank { "default_school" },
            student.id
        )
    }
    val (examHallNum, examSeatNum) = remember(schoolConfig.schoolId, student.id) {
        com.example.ui.screens.MinistryDataPersistenceManager.getStudentExamHallAndSeatNumbers(
            localCardContext,
            schoolConfig.schoolId.ifBlank { "default_school" },
            student.id,
            defaultHall = 1,
            defaultSeat = 1
        )
    }
    val activeQrString = remember(isWalletPassMode, student.walletBarcode, student.qrCodeValue, isSmartIdExamPassEnabled, isStudentExamAllowed, examHallNum, examSeatNum) {
        if (isWalletPassMode) {
            student.walletBarcode
        } else if (isSmartIdExamPassEnabled) {
            val examTag = if (isStudentExamAllowed) "EXAM:ALLOWED:H$examHallNum:S$examSeatNum" else "EXAM:BLOCKED"
            "${student.qrCodeValue}:$examTag"
        } else {
            student.qrCodeValue
        }
    }
    LaunchedEffect(student.id, activeQrString) {
        runCatching {
            localCardContext.getSharedPreferences("madrasati_multitenant_v2", android.content.Context.MODE_PRIVATE)
                .edit()
                .putString("last_viewed_or_saved_student_qr", student.qrCodeValue)
                .putString("last_viewed_or_saved_student_id", student.id)
                .apply()
        }
    }
    val qrBitmap = remember(activeQrString) {
        DocumentAndIdExporter.generateQrCodeBitmap(activeQrString, 360).asImageBitmap()
    }
    val spentToday = remember(student, todayIso) { student.getSpentToday(todayIso) }
    val primaryBadgeTitle = remember(student, badges) {
        when {
            student.isOnHonorRoll && student.honorTitle.isNotBlank() -> student.honorTitle
            badges.isNotEmpty() -> badges.first().title
            else -> "وسام الالتزام الذهبي"
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceWhite),
        border = BorderStroke(1.5.dp, GoldFoil),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. رأس البطاقة (Header): الشريط الزمردي الفخم مع اسم المدرسة والعام الدراسي وكود المدرسة
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DeepForestGreen, DeepEmerald, RoyalGreen)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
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
                        AvatarOrPhotoView(
                            base64Image = schoolConfig.logoBase64,
                            fallbackName = schoolConfig.schoolName,
                            size = 46.dp,
                            borderColor = GoldFoil
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = schoolConfig.schoolName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isWalletPassMode) {
                                    "بطاقة محفظة الحانوت الذكية • ${schoolConfig.schoolStage.arabicLabel}"
                                } else {
                                    "بطاقة الهوية المدرسية الذكية • ${schoolConfig.schoolStage.arabicLabel}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmGoldLight,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val cleanCardAddr = com.example.model.ArabicTextNormalizer.cleanDefaultAddress(schoolConfig.address)
                            Text(
                                text = if (cleanCardAddr.isNotBlank()) {
                                    "العام الدراسي: ${schoolConfig.academicYear} | $cleanCardAddr"
                                } else {
                                    "العام الدراسي: ${schoolConfig.academicYear}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldFoil.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, GoldFoil)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = GoldFoil,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "كود ${schoolConfig.schoolId.ifBlank { "100" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmGoldLight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Gold accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(GoldFoil)
            )

            // Main ID Card Body: Sequential Vertical Layout (Zero Crowding)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 2. شريط التبديل الكبسولي (Segmented Capsule): [هوية الحضور الأكاديمية] | [بطاقة محفظة الحانوت]
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    color = DeepForestGreen.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, GoldFoil.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { isWalletPassMode = false }
                                .testTag("id_card_mode_academic_${student.id}"),
                            shape = RoundedCornerShape(50),
                            color = if (!isWalletPassMode) DeepEmerald else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Badge,
                                    contentDescription = null,
                                    tint = if (!isWalletPassMode) GoldFoil else DeepForestGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "الهوية الأكاديمية",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (!isWalletPassMode) Color.White else DeepForestGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { isWalletPassMode = true }
                                .testTag("id_card_mode_wallet_${student.id}"),
                            shape = RoundedCornerShape(50),
                            color = if (isWalletPassMode) DeepEmerald else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = if (isWalletPassMode) GoldFoil else DeepForestGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "المحفظة المدرسية",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isWalletPassMode) Color.White else DeepForestGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 3. بطاقة بيانات الطالب بعرض كامل (fillMaxWidth) بدون تقطيع كلمات
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // على اليمين: صورة الطالب الدائرية (54.dp) مكشوفة بالكامل وأسفل حافتها الخارجية شارة الميكرو الأنيقة
                        Box(
                            modifier = Modifier
                                .widthIn(min = 62.dp)
                                .padding(bottom = 8.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            AvatarOrPhotoView(
                                base64Image = student.photoBase64,
                                fallbackName = student.fullNameWithFather,
                                size = 54.dp,
                                borderColor = GoldFoil
                            )
                            CompactStudentBadgeCapsule(
                                badges = badges,
                                fallbackHonorTitle = student.honorTitle,
                                isOnHonorRoll = student.isOnHonorRoll,
                                onLightBackground = true,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset(y = 6.dp)
                            )
                        }

                        // على اليسار: عمود واسع (weight(1f)) لاسم الطالب الثلاثي في سطر واحد كامل وتحته الصف والشعبة والكود
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "الاسم الكامل للطالب:",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedGreen
                            )
                            Text(
                                text = student.fullNameWithFather,
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepForestGreen,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // سطر واحد أنيق: شارة الصف والشعبة + شارة كود الطالب
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldAccent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "${student.gradeClass} — شعبة (${student.sectionName})",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepEmerald,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = DeepEmerald.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.28f))
                                ) {
                                    Text(
                                        text = student.studentUsername,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepEmerald,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. قسم الباركود والبيانات المالية في الأسفل (تحت بيانات الطالب مباشرة وبشكل متمركز ومتوازن)
                if (!isWalletPassMode) {
                    // عند اختيار [هوية الحضور الأكاديمية]:
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF0FDF4).copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.18f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // في المنتصف صندوق QR Code كبير وواضح بإطار أنيق
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.8.dp, GoldFoil),
                                shadowElevation = 3.dp
                            ) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = "رمز QR للطالب ${student.fullNameWithFather}",
                                    modifier = Modifier
                                        .size(138.dp)
                                        .padding(6.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            // شارة تخويل بطاقة دخول الامتحان المدرسي الرسمية (مرتبطة باللجنة الامتحانية)
                            if (isSmartIdExamPassEnabled) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isStudentExamAllowed) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isStudentExamAllowed) Color(0xFF10B981) else Color(0xFFF87171)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isStudentExamAllowed) Icons.Default.Verified else Icons.Default.Block,
                                            contentDescription = null,
                                            tint = if (isStudentExamAllowed) DeepEmerald else Color(0xFF991B1B),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isStudentExamAllowed) {
                                                "مخول بدخول الامتحان • قاعة ($examHallNum) - مقعد ($examSeatNum)"
                                            } else {
                                                "غير مخول بدخول القاعة الامتحانية (موقوف امتحانياً)"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isStudentExamAllowed) DeepForestGreen else Color(0xFF991B1B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // شارة حالة الدوام اليوم (متلونة ديناميكياً حسب الحضور أو الغياب أو العطلة)
                            val attendanceBgColor = when (todayAttendanceNormalized) {
                                "PRESENT" -> Color(0xFFECFDF5)
                                "ABSENT" -> Color(0xFFFEF2F2)
                                "LATE" -> Color(0xFFFFFBEB)
                                "HOLIDAY" -> Color(0xFFF1F5F9)
                                "EXCUSED" -> Color(0xFFEFF6FF)
                                else -> Color(0xFFF8FAFC)
                            }
                            val attendanceBorderColor = when (todayAttendanceNormalized) {
                                "PRESENT" -> Color(0xFF10B981)
                                "ABSENT" -> Color(0xFFEF4444)
                                "LATE" -> Color(0xFFF59E0B)
                                "HOLIDAY" -> Color(0xFF64748B)
                                "EXCUSED" -> Color(0xFF3B82F6)
                                else -> Color(0xFF94A3B8)
                            }
                            val attendanceContentColor = when (todayAttendanceNormalized) {
                                "PRESENT" -> Color(0xFF065F46)
                                "ABSENT" -> Color(0xFF991B1B)
                                "LATE" -> Color(0xFF92400E)
                                "HOLIDAY" -> Color(0xFF334155)
                                "EXCUSED" -> Color(0xFF1E40AF)
                                else -> Color(0xFF475569)
                            }
                            val attendanceIcon = when (todayAttendanceNormalized) {
                                "PRESENT" -> Icons.Default.VerifiedUser
                                "ABSENT", "LATE" -> Icons.Default.WarningAmber
                                "HOLIDAY", "EXCUSED" -> Icons.Default.Verified
                                else -> Icons.Default.History
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = attendanceBgColor,
                                    border = BorderStroke(1.2.dp, attendanceBorderColor)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = attendanceIcon,
                                            contentDescription = null,
                                            tint = attendanceContentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "حالة الدوام اليوم: $todayAttendanceLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = attendanceContentColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (student.parentPhone.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = DeepForestGreen.copy(alpha = 0.06f)
                                    ) {
                                        Text(
                                            text = "ولي الأمر: ${student.parentPhone}",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMutedGreen,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // شريط كود المسح الضوئي الموحد
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, DeepForestGreen.copy(alpha = 0.14f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCode2,
                                            contentDescription = null,
                                            tint = DeepEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "معرّف المسح الضوئي:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMutedGreen,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = activeQrString,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // عند اختيار [بطاقة محفظة الحانوت]:
                    // شريط مالي أفقي مقسم لـ 3 خانات متوازنة: (الرصيد المتوفر) | (الحد اليومي) | (مصروف اليوم)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.30f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "الرصيد المتوفر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedGreen,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${student.walletBalance} د.ع",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepForestGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, GoldFoil.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "الحد اليومي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF92400E),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (student.dailySpendLimit > 0) "${student.dailySpendLimit} د.ع" else "مفتوح",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF78350F),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, DeepForestGreen.copy(alpha = 0.16f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "مصروف اليوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedGreen,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$spentToday د.ع",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // وتحته في المنتصف صندوق باركود محفظة الحانوت الكبير (Wallet QR Code) وتحته شريط كود WALLET-...
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF0FDF4).copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, GoldFoil.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.8.dp, GoldFoil),
                                shadowElevation = 3.dp
                            ) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = "باركود محفظة الحانوت للطالب ${student.fullNameWithFather}",
                                    modifier = Modifier
                                        .size(138.dp)
                                        .padding(6.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Text(
                                text = "امسح الباركود في نقطة بيع الحانوت المدرسي للدفع الفوري",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepEmerald,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, GoldFoil.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = DeepEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "باركود محفظة الحانوت:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMutedGreen,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = activeQrString,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepForestGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = DeepEmerald.copy(alpha = 0.12f))

                // Two Explicit Action Buttons Below the ID Card
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            DocumentAndIdExporter.activeWalletPassExportMode = isWalletPassMode
                            onSavePng()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("save_id_png_button_${student.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepEmerald,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = GoldFoil,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isWalletPassMode) {
                                "حفظ بطاقة محفظة الحانوت في الجهاز (PNG)"
                            } else {
                                "حفظ الهوية في الجهاز (صورة عالية الدقة PNG)"
                            },
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            DocumentAndIdExporter.activeWalletPassExportMode = isWalletPassMode
                            onExportPdf()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("export_id_pdf_button_${student.id}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, GoldFoil),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DeepForestGreen
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = DeepEmerald,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "طباعة / تصدير PDF (بحجم البطاقة القياسي)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DigitalStudentIdDialog(
    student: StudentRecord,
    schoolConfig: SchoolConfig,
    badges: List<StudentAutoBadge>,
    onSavePng: () -> Unit,
    onExportPdf: () -> Unit,
    todayAttendanceLabel: String = "",
    todayIso: String = "",
    initialWalletMode: Boolean = false,
    toastAlert: com.example.model.ToastAlertMessage? = null,
    onDismissToast: () -> Unit = {},
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(24.dp),
            color = CardSurfaceWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InlineDialogToastBanner(toastAlert = toastAlert, onDismiss = onDismissToast)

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
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = DeepEmerald
                        )
                        Text(
                            text = "هوية الطالب الذكية والمحفظة",
                            fontSize = 15.sp,
                            color = DeepForestGreen,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = TextMutedGreen
                        )
                    }
                }

                DigitalStudentIdCardView(
                    student = student,
                    schoolConfig = schoolConfig,
                    badges = badges,
                    onSavePng = onSavePng,
                    onExportPdf = onExportPdf,
                    initialWalletMode = initialWalletMode
                )
            }
        }
    }
}

@Composable
fun QrAttendanceScannerDialog(
    students: List<StudentRecord>,
    selectedDate: String,
    initialScanMode: GateScanMode = GateScanMode.CHECK_IN,
    onScanQrCode: (String) -> Unit,
    onScanStudentDetailed: (String) -> StudentRecord? = { code ->
        val normalizedCode = code.trim().substringBefore(":EXAM:")
        onScanQrCode(normalizedCode)
        val trimmed = normalizedCode.trim()
        val parts = trimmed.split("|")
        val extractedId = if (parts.size >= 3 && parts[0].equals("MADRASATI", ignoreCase = true)) {
            parts[2].trim()
        } else {
            trimmed
        }
        students.firstOrNull {
            it.qrCodeValue.equals(trimmed, ignoreCase = true) ||
                it.id.equals(extractedId, ignoreCase = true) ||
                it.studentUsername.equals(trimmed, ignoreCase = true)
        }
    },
    onScanStudentGateDetailed: (code: String, mode: GateScanMode) -> StudentRecord? = { code, _ ->
        onScanStudentDetailed(code)
    },
    isHoliday: Boolean = false,
    holidayLabel: String? = null,
    toastAlert: com.example.model.ToastAlertMessage? = null,
    onDismiss: () -> Unit
) {
    val isGateLockedForHoliday = isHoliday || !holidayLabel.isNullOrBlank()
    var activeScanMode by remember(initialScanMode) { mutableStateOf(initialScanMode) }
    var qrInput by remember { mutableStateOf("") }
    var searchFilter by remember { mutableStateOf("") }
    var showLiveCamera by remember(isGateLockedForHoliday) { mutableStateOf(!isGateLockedForHoliday) }
    var lastScannedStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var lastScannedMode by remember { mutableStateOf(initialScanMode) }
    var lastScanTimeText by remember { mutableStateOf("") }

    fun handleQrDetected(rawCode: String) {
        if (isGateLockedForHoliday) return
        val clean = rawCode.trim()
        if (clean.isBlank()) return
        val matched = onScanStudentGateDetailed(clean, activeScanMode)
        if (matched != null) {
            lastScannedStudent = matched
            lastScannedMode = activeScanMode
            lastScanTimeText = java.text.SimpleDateFormat("hh:mm a", java.util.Locale("ar")).format(java.util.Date())
        }
    }

    val filteredStudents = remember(students, searchFilter) {
        val q = searchFilter.trim()
        if (q.isEmpty()) students
        else students.filter {
            it.fullNameWithFather.contains(q, ignoreCase = true) ||
                it.studentUsername.contains(q, ignoreCase = true) ||
                it.qrCodeValue.contains(q, ignoreCase = true) ||
                it.gradeClass.contains(q, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(24.dp),
            color = CardSurfaceWhite,
            border = BorderStroke(1.5.dp, EmeraldAccent.copy(alpha = 0.65f))
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    InlineDialogToastBanner(toastAlert = toastAlert)
                }
                item {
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
                            Surface(
                                shape = CircleShape,
                                color = if (isGateLockedForHoliday) WarningAmber else DeepEmerald
                            ) {
                                Icon(
                                    imageVector = if (isGateLockedForHoliday) Icons.Default.Lock else Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "ماسح البوابة الذكية (قراءة باركود الدخول والمغادرة)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepForestGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (activeScanMode == GateScanMode.CHECK_IN) {
                                        "توثيق وقت وصول الطالب وتسجيل الحضور ليوم $selectedDate"
                                    } else {
                                        "توثيق وقت انصراف الطالب من بوابة المدرسة ليوم $selectedDate"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedGreen
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "إغلاق",
                                tint = TextMutedGreen
                            )
                        }
                    }
                }

                // Single Unified Glassmorphic Holiday Lock Banner inside QR Scanner Modal
                if (isGateLockedForHoliday) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_scanner_holiday_locked_banner"),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.5.dp, DangerRed.copy(alpha = 0.75f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = DangerRed.copy(alpha = 0.14f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = DangerRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "نظام البوابة ومسح الباركود مغلق اليوم (${holidayLabel ?: "عطلة رسمية / أسبوعية"}) — لا يمكن تسجيل دخول أو مغادرة",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DangerRed,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Capsule Mode Switcher: Check-In (تسجيل دخول) vs Check-Out (تسجيل مغادرة)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50),
                        color = DeepEmerald.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val modes = listOf(
                                Triple(GateScanMode.CHECK_IN, "تسجيل دخول (حضور)", Icons.AutoMirrored.Filled.Login),
                                Triple(GateScanMode.CHECK_OUT, "تسجيل مغادرة (انصراف)", Icons.AutoMirrored.Filled.Logout)
                            )
                            modes.forEach { (mode, title, icon) ->
                                val isSelected = activeScanMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !isGateLockedForHoliday) {
                                            activeScanMode = mode
                                        }
                                        .testTag("gate_scan_mode_${mode.name}"),
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) {
                                        if (isGateLockedForHoliday) Color(0xFF94A3B8) else DeepEmerald
                                    } else Color.Transparent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else DeepForestGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                            color = if (isSelected) Color.White else DeepForestGreen,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Camera QR Scanner Header & Full-Width Toggle Button (only shown on working days)
                if (!isGateLockedForHoliday) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF0FDF4),
                            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = null,
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (showLiveCamera) {
                                            "الكاميرا الحية نشطة — وجّه العدسة لباركود هوية الطالب"
                                        } else {
                                            "الكاميرا متوقفة مؤقتاً — اضغط لتشغيل الماسح الضوئي"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Button(
                                    onClick = { showLiveCamera = !showLiveCamera },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (showLiveCamera) DangerRed else DeepEmerald,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (showLiveCamera) Icons.Default.Close else Icons.Default.QrCodeScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (showLiveCamera) "إغلاق الكاميرا" else "مسح باركود البوابة بالكاميرا",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (showLiveCamera && !isGateLockedForHoliday) {
                    item {
                        com.example.util.StandardQrCodeHelper.LiveCameraQrScannerBox(
                            onQrCodeScanned = { scannedValue ->
                                handleQrDetected(scannedValue)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            students = students
                        )
                    }
                }

                // Instant Scanned Student Confirmation Card
                lastScannedStudent?.let { scannedStu ->
                    val gateEntry = scannedStu.getGateLogForDate(selectedDate)
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scanned_student_confirmation_card"),
                            shape = RoundedCornerShape(16.dp),
                            color = SuccessGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.5.dp, SuccessGreen)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarOrPhotoView(
                                    base64Image = scannedStu.photoBase64,
                                    fallbackName = scannedStu.fullNameWithFather,
                                    size = 54.dp,
                                    borderColor = SuccessGreen
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (lastScannedMode == GateScanMode.CHECK_OUT) {
                                                "تم توثيق مغادرة الطالب من البوابة بنجاح!"
                                            } else {
                                                "تم توثيق دخول الطالب وتسجيل حضوره بنجاح!"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DeepForestGreen,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = scannedStu.fullNameWithFather,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (lastScannedMode == GateScanMode.CHECK_OUT || gateEntry?.isDeparted == true) {
                                            "الدخول: ${gateEntry?.checkInTime?.ifBlank { lastScanTimeText } ?: lastScanTimeText} | غادر المدرسة: ${gateEntry?.checkOutTime?.ifBlank { lastScanTimeText } ?: lastScanTimeText}"
                                        } else {
                                            "وقت الدخول: ${gateEntry?.checkInTime?.ifBlank { lastScanTimeText } ?: lastScanTimeText} • متواجد بالمدرسة"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepEmerald,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (lastScannedMode == GateScanMode.CHECK_OUT) {
                                            "تم إرسال إشعار فوري لولي الأمر (${scannedStu.parentName.ifBlank { "ولي الأمر" }}) بمغادرة الطالب للبوابة"
                                        } else {
                                            "تم إرسال إشعار فوري لولي الأمر (${scannedStu.parentName.ifBlank { "ولي الأمر" }}) بوصول الطالب للمدرسة بأمان"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMutedGreen
                                    )
                                }
                            }
                        }
                    }
                }

                // Direct QR code scanner / reader input (shown on working days)
                if (!isGateLockedForHoliday) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = qrInput,
                                onValueChange = { qrInput = it },
                                label = {
                                    Text("قارئ الباركود أو كود الهوية (MADRASATI|...)")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("qr_attendance_input"),
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = DeepEmerald
                                    )
                                },
                                shape = RoundedCornerShape(14.dp)
                            )

                            Button(
                                onClick = {
                                    if (qrInput.isNotBlank()) {
                                        handleQrDetected(qrInput.trim())
                                        qrInput = ""
                                    }
                                },
                                enabled = qrInput.isNotBlank(),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("confirm_qr_scan_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepEmerald,
                                    contentColor = Color.White,
                                    disabledContainerColor = Color(0xFFCBD5E1),
                                    disabledContentColor = Color(0xFF475569)
                                )
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeScanMode == GateScanMode.CHECK_OUT) "مغادرة" else "دخول",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(color = DeepEmerald.copy(alpha = 0.12f))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            isGateLockedForHoliday -> "قائمة طلاب المدرسة:"
                            activeScanMode == GateScanMode.CHECK_OUT -> "المسح السريع لتسجيل مغادرة الطلاب عند البوابة:"
                            else -> "المسح السريع لتسجيل دخول الطلاب عند البوابة:"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = searchFilter,
                        onValueChange = { searchFilter = it },
                        label = { Text("بحث سريع باسم الطالب أو الصف...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = DeepEmerald)
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                items(filteredStudents, key = { it.id }) { stu ->
                    val isJustScanned = lastScannedStudent?.id == stu.id
                    val stuGateLog = stu.getGateLogForDate(selectedDate)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isGateLockedForHoliday) { handleQrDetected(stu.qrCodeValue) }
                            .testTag("qr_quick_scan_${stu.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isGateLockedForHoliday -> Color(0xFFF8FAFC)
                            isJustScanned -> SuccessGreen.copy(alpha = 0.12f)
                            else -> DeepEmerald.copy(alpha = 0.05f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isGateLockedForHoliday -> Color(0xFFCBD5E1)
                                isJustScanned -> SuccessGreen
                                else -> DeepEmerald.copy(alpha = 0.18f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                AvatarOrPhotoView(
                                    base64Image = stu.photoBase64,
                                    fallbackName = stu.fullNameWithFather,
                                    size = 38.dp,
                                    borderColor = if (isJustScanned) SuccessGreen else DeepEmerald
                                )
                                Column {
                                    Text(
                                        text = stu.fullNameWithFather,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${stu.gradeClass} (${stu.sectionName})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMutedGreen
                                    )
                                    if (stuGateLog != null && (stuGateLog.checkInTime.isNotBlank() || stuGateLog.checkOutTime.isNotBlank())) {
                                        Text(
                                            text = if (stuGateLog.isDeparted) {
                                                "الدخول: ${stuGateLog.checkInTime.ifBlank { "—" }} | غادر: ${stuGateLog.checkOutTime}"
                                            } else {
                                                "وقت الدخول: ${stuGateLog.checkInTime} • متواجد بالمدرسة"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepEmerald,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isGateLockedForHoliday -> Color(0xFF94A3B8)
                                    isJustScanned -> SuccessGreen
                                    else -> DeepEmerald
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isGateLockedForHoliday -> Icons.Default.Lock
                                            isJustScanned -> Icons.Default.CheckCircle
                                            activeScanMode == GateScanMode.CHECK_OUT -> Icons.AutoMirrored.Filled.Logout
                                            else -> Icons.Default.QrCodeScanner
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = when {
                                            isGateLockedForHoliday -> "مغلق (عطلة)"
                                            isJustScanned -> "تم المسح"
                                            activeScanMode == GateScanMode.CHECK_OUT -> "مسح مغادرة"
                                            else -> "مسح دخول"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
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

/**
 * Compact, calm, 60%-smaller single-row glassmorphic pill bar for Student and Parent accounts.
 * - Uses calm dark emerald-slate colors instead of bright gold/orange.
 * - Right side: Shows child switcher chips ONLY if `isParentRole && children.size > 1`.
 *   If the parent has only 1 child, or if the user is a Student (`!isParentRole`), hides switcher
 *   buttons completely and shows a calm compact student label.
 * - Left side: Sleek compact button "بطاقة الهوية" that opens the Digital ID popup dialog.
 */
@Composable
fun ParentMultiChildSwitcherBar(
    children: List<StudentRecord>,
    selectedStudent: StudentRecord?,
    onSelectStudent: (String) -> Unit,
    onOpenStudentIdCard: (StudentRecord) -> Unit,
    modifier: Modifier = Modifier,
    isParentRole: Boolean = true,
    showDigitalIdButton: Boolean = true
) {
    if (children.isEmpty()) return
    val activeChild = selectedStudent ?: children.first()
    val hasMultipleChildren = isParentRole && children.size > 1

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .testTag("compact_student_parent_top_bar"),
        shape = RoundedCornerShape(50),
        color = Color(0xFF0A2E22).copy(alpha = 0.90f),
        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.32f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Right Side: Multi-child compact chips (ONLY if parent has >1 child) OR calm single student info
            if (hasMultipleChildren) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    children.forEach { child ->
                        val isSelected = child.id == activeChild.id
                        Surface(
                            modifier = Modifier
                                .clickable { onSelectStudent(child.id) }
                                .testTag("switch_child_chip_${child.id}"),
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) {
                                EmeraldAccent.copy(alpha = 0.25f)
                            } else {
                                Color.White.copy(alpha = 0.06f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) EmeraldAccent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.14f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                AvatarOrPhotoView(
                                    base64Image = child.photoBase64,
                                    fallbackName = child.fullNameWithFather,
                                    size = 20.dp,
                                    borderColor = if (isSelected) EmeraldAccent else Color.White.copy(alpha = 0.4f)
                                )
                                Text(
                                    text = child.studentName.ifBlank { child.fullNameWithFather },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f),
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AvatarOrPhotoView(
                        base64Image = activeChild.photoBase64,
                        fallbackName = activeChild.fullNameWithFather,
                        size = 20.dp,
                        borderColor = EmeraldAccent.copy(alpha = 0.7f)
                    )
                    Text(
                        text = activeChild.fullNameWithFather,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.95f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "• ${activeChild.gradeClass} (${activeChild.sectionName})",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFA7F3D0),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (showDigitalIdButton) {
                Spacer(modifier = Modifier.width(6.dp))

                // Left Side: Sleek compact "بطاقة الهوية" pill button
                Surface(
                    modifier = Modifier
                        .clickable { onOpenStudentIdCard(activeChild) }
                        .testTag("parent_bar_open_id_button"),
                    shape = RoundedCornerShape(50),
                    color = DeepEmerald.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = "بطاقة الهوية",
                            tint = Color(0xFFA7F3D0),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "بطاقة الهوية",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays the 14-day Subscription Expiry Warning Banner and Developer Broadcasts
 * exclusively to the School Principal (ADMIN), with an immediate (×) close/dismiss button.
 */
@Composable
fun AdminSubscriptionAndBroadcastBanner(
    schoolConfig: SchoolConfig,
    developerBroadcasts: List<DeveloperBroadcastItem>,
    modifier: Modifier = Modifier,
    dismissedBroadcastIds: Set<String> = emptySet(),
    showDeveloperBroadcast: Boolean = true,
    onDismissBroadcast: (String) -> Unit = {}
) {
    var isExpiryWarningDismissed by remember { mutableStateOf(false) }

    val daysRemaining = schoolConfig.daysUntilExpiry()
    val showExpiryWarning = schoolConfig.isWithinRenewalWarningWindow() && !isExpiryWarningDismissed
    val visibleBroadcasts = remember(developerBroadcasts, dismissedBroadcastIds, schoolConfig.schoolId, showDeveloperBroadcast) {
        if (!showDeveloperBroadcast) {
            emptyList()
        } else {
            developerBroadcasts.filter { bc ->
                bc.matchesAudience(schoolConfig.schoolId, com.example.model.UserRole.ADMIN) &&
                    bc.dismissalFingerprint !in dismissedBroadcastIds
            }
        }
    }
    val latestBroadcast = visibleBroadcasts.firstOrNull()
    var localDismissedFingerprint by remember(latestBroadcast?.dismissalFingerprint) {
        mutableStateOf<String?>(null)
    }
    val effectiveBroadcast = if (showDeveloperBroadcast && latestBroadcast != null && localDismissedFingerprint != latestBroadcast.dismissalFingerprint) {
        latestBroadcast
    } else null

    if (!showExpiryWarning && effectiveBroadcast == null) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (effectiveBroadcast != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_developer_broadcast_banner"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val broadcastIconKey = OccasionIconKey.fromKey(effectiveBroadcast.iconKey)
                DeveloperSystemBroadcastBanner(
                    title = effectiveBroadcast.title,
                    subtitle = effectiveBroadcast.message,
                    badgeText = "تعميم المنصة",
                    dateText = formatCleanDate(effectiveBroadcast.updatedAt.ifBlank { effectiveBroadcast.createdAt }),
                    iconKey = broadcastIconKey,
                    illustrationType = broadcastIconKey.toThreeDIllustrationType(),
                    dockedUnderHeroWave = false,
                    onDismiss = {
                        localDismissedFingerprint = effectiveBroadcast.dismissalFingerprint
                        onDismissBroadcast(effectiveBroadcast.dismissalFingerprint)
                    }
                )

                if (effectiveBroadcast.imageBase64.isNotBlank() || effectiveBroadcast.imageUrl.isNotBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        DeveloperAttachedImageBannerSection(
                            imageBase64 = effectiveBroadcast.imageBase64,
                            imageUrl = effectiveBroadcast.imageUrl
                        )
                    }
                }
            }
        }

        if (showExpiryWarning) {
            val isExpired = daysRemaining <= 0
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (isExpired) DangerRed.copy(alpha = 0.12f) else DeepEmerald.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, if (isExpired) DangerRed else DeepEmerald.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = if (isExpired) DangerRed else DeepEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isExpired) {
                                "انتهى اشتراك المدرسة (${schoolConfig.subscriptionExpiryDate}) — يرجى التواصل مع الدعم الفني للمنصة للتجديد"
                            } else {
                                "تنبيه تجديد الاشتراك: متبقي ($daysRemaining) يوم على انتهاء اشتراك المدرسة (${schoolConfig.subscriptionExpiryDate})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepForestGreen,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "لتجديد رخصة المدرسة يرجى التواصل مع الدعم الفني للمنصة",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedGreen
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = DeepForestGreen.copy(alpha = 0.08f),
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { isExpiryWarningDismissed = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق التنبيه",
                                tint = DeepForestGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AvatarOrPhotoView(
    base64Image: String,
    fallbackName: String,
    size: androidx.compose.ui.unit.Dp = 52.dp,
    borderColor: Color = GoldFoil
) {
    Base64AvatarImage(
        base64Data = base64Image,
        fallbackIcon = Icons.Default.Badge,
        contentDescription = fallbackName,
        size = size,
        tint = borderColor
    )
}

/**
 * Smart Canteen E-Wallet & POS Dialog (for Principal and Authorized Teacher/Cashier).
 * Provides:
 * 1. POS Cashier ("نقطة بيع الحانوت - مسح باركود الشراء"):
 *    - Live camera barcode scanner + student quick search/selection
 *    - Student wallet summary (current balance, parent's daily limit, spent today, remaining today)
 *    - Quick capsule purchase buttons (250, 500, 750, 1,000, 1,500, 2,000 د.ع) + manual input
 *    - Real-time evaluation:
 *      * Case 1 (Sufficient balance & within daily limit): Green button "قبول العملية وخصم المبلغ"
 *      * Case 2 (Insufficient balance or exceeds daily limit): Red banner "رفض العملية" with reason + "رفض العملية وإشعار ولي الأمر"
 * 2. Top-Up Wallet ("شحن رصيد طالب"):
 *    - Quick capsule buttons (1,000, 2,000, 5,000, 10,000, 25,000 د.ع) + manual input + "شحن المحفظة سحابياً"
 * 3. Canteen Transactions Log ("سجل الحركات المالية")
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartCanteenPosAndWalletDialog(
    students: List<StudentRecord>,
    todayIso: String,
    onTopUpWallet: (studentId: String, amountIqd: Int, note: String, onComplete: (Boolean, String) -> Unit) -> Unit,
    onProcessPurchase: (studentId: String, amountIqd: Int, itemSummary: String, onComplete: (Boolean, String) -> Unit) -> Unit,
    onFindStudentByQr: (String) -> StudentRecord?,
    isCanteenWalletEnabled: Boolean = true,
    isAdminRole: Boolean = false,
    onToggleSchoolCanteenWallet: (Boolean) -> Unit = {},
    onToggleStudentWalletSuspended: (studentId: String, suspended: Boolean) -> Unit = { _, _ -> },
    toastAlert: com.example.model.ToastAlertMessage? = null,
    onDismissToast: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(0) } // 0 = POS Purchase, 1 = Top-Up Wallet, 2 = Transactions
    var selectedStudentId by remember { mutableStateOf(students.firstOrNull()?.id ?: "") }
    val selectedStudent = remember(students, selectedStudentId) {
        students.firstOrNull { it.id == selectedStudentId } ?: students.firstOrNull()
    }
    var searchFilter by remember { mutableStateOf("") }
    var showLiveCameraScanner by remember { mutableStateOf(false) }
    var barcodeManualInput by remember { mutableStateOf("") }

    var purchaseAmountText by remember { mutableStateOf("500") }
    var purchaseItemSummary by remember { mutableStateOf("مشتريات من حانوت المدرسة") }
    var topUpAmountText by remember { mutableStateOf("5000") }
    var topUpNote by remember { mutableStateOf("شحن رصيد نقدي من كاشير الحانوت") }

    var feedbackBannerMessage by remember { mutableStateOf<String?>(null) }
    var feedbackBannerSuccess by remember { mutableStateOf(true) }

    val filteredStudents = remember(students, searchFilter) {
        val q = searchFilter.trim()
        if (q.isEmpty()) students
        else students.filter {
            it.fullNameWithFather.contains(q, ignoreCase = true) ||
                it.gradeClass.contains(q, ignoreCase = true) ||
                it.walletBarcode.contains(q, ignoreCase = true) ||
                it.id.contains(q, ignoreCase = true)
        }
    }

    fun handleScannedWalletCode(rawCode: String) {
        val found = onFindStudentByQr(rawCode)
        if (found != null) {
            selectedStudentId = found.id
            feedbackBannerSuccess = true
            feedbackBannerMessage = "تم التعرف على محفظة الطالب: ${found.fullNameWithFather} — الرصيد: ${"%,d".format(java.util.Locale.US, found.walletBalance)} د.ع"
        } else {
            feedbackBannerSuccess = false
            feedbackBannerMessage = "لم يتم العثور على طالب مطابق للباركود الممسوح: $rawCode"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 720.dp)
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            tonalElevation = 8.dp
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dual-Guarantee Inline Toast Banner inside Modal
                item {
                    InlineDialogToastBanner(toastAlert = toastAlert, onDismiss = onDismissToast)
                }

                // 3D Wave Hero Header for Smart Canteen & E-Wallet
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ThreeDHeroHeaderCard(
                            title = "الحانوت والمحفظة الذكية",
                            subtitle = "نقطة بيع الباركود وشحن الأرصدة المتزامن فورياً مع حساب ولي الأمر",
                            rightPillText = "كاشير الحانوت الذكي",
                            rightPillIcon = Icons.Default.Storefront,
                            leftPillText = "الطلبة: ${students.size}",
                            leftPillIcon = Icons.Default.QrCode2,
                            illustrationType = ThreeDIllustrationType.SMART_WALLET_CARD
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 12.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onDismiss() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إغلاق",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // School-Wide Canteen Enable/Disable Control Strip (for Principal) or Status Alert
                if (isAdminRole || !isCanteenWalletEnabled) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("canteen_school_wide_toggle_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCanteenWalletEnabled) Color(0xFFECFDF5) else DangerRed.copy(alpha = 0.10f),
                            border = BorderStroke(
                                1.dp,
                                if (isCanteenWalletEnabled) DeepEmerald.copy(alpha = 0.35f) else DangerRed
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isCanteenWalletEnabled) Icons.Default.CheckCircle else Icons.Default.Block,
                                        contentDescription = null,
                                        tint = if (isCanteenWalletEnabled) DeepEmerald else DangerRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isCanteenWalletEnabled) {
                                                "حالة الحانوت للمدرسة: مفعل ويعمل لجميع الطلبة"
                                            } else {
                                                "حالة الحانوت للمدرسة: متوقف ومعطل مؤقتاً"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isCanteenWalletEnabled) DeepForestGreen else DangerRed,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = if (isCanteenWalletEnabled) {
                                                "يمكن للمدير إيقاف عمليات الشراء للمدرسة بالكامل بضغطة واحدة"
                                            } else {
                                                "تم تعليق عمليات الشراء من الحانوت بقرار من إدارة المدرسة"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMutedGreen,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                if (isAdminRole) {
                                    Surface(
                                        modifier = Modifier
                                            .clickable {
                                                onToggleSchoolCanteenWallet(!isCanteenWalletEnabled)
                                            }
                                            .testTag("toggle_school_canteen_wallet_btn"),
                                        shape = RoundedCornerShape(50),
                                        color = if (isCanteenWalletEnabled) DangerRed else DeepEmerald
                                    ) {
                                        Text(
                                            text = if (isCanteenWalletEnabled) "إيقاف الحانوت" else "تفعيل الحانوت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Capsule Mode Switcher (3 concise non-truncating tabs)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50),
                        color = DeepEmerald.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val tabs = listOf(
                                Triple(0, "نقطة البيع", Icons.Default.ShoppingCart),
                                Triple(1, "شحن رصيد", Icons.Default.AddCard),
                                Triple(2, "سجل الحركات", Icons.Default.History)
                            )
                            tabs.forEach { (idx, title, icon) ->
                                val isSelected = activeTab == idx
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            activeTab = idx
                                            feedbackBannerMessage = null
                                        }
                                        .testTag("canteen_tab_$idx"),
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) DeepEmerald else Color.Transparent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else DeepForestGreen,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = title,
                                            fontSize = 11.sp,
                                            color = if (isSelected) Color.White else DeepForestGreen,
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

                // Feedback Banner
                if (feedbackBannerMessage != null) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (feedbackBannerSuccess) SuccessGreen.copy(alpha = 0.12f) else DangerRed.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.2.dp,
                                if (feedbackBannerSuccess) SuccessGreen else DangerRed
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (feedbackBannerSuccess) Icons.Default.CheckCircle else Icons.Default.Block,
                                    contentDescription = null,
                                    tint = if (feedbackBannerSuccess) SuccessGreen else DangerRed,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = feedbackBannerMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (feedbackBannerSuccess) DeepForestGreen else DangerRed,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Live Camera Barcode Scanner Toggle + Manual Barcode Reader (Title on top, full-width button below)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.2.dp, DeepEmerald.copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = DeepEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "مسح باركود محفظة الطالب",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepForestGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { showLiveCameraScanner = !showLiveCameraScanner },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("canteen_toggle_camera_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (showLiveCameraScanner) DangerRed else DeepEmerald,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = if (showLiveCameraScanner) Icons.Default.Close else Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (showLiveCameraScanner) "إغلاق الكاميرا" else "مسح باركود المحفظة بالكاميرا",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (showLiveCameraScanner) {
                                com.example.util.StandardQrCodeHelper.LiveCameraQrScannerBox(
                                    onQrCodeScanned = { code: String ->
                                        handleScannedWalletCode(code)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    students = students
                                )
                            }

                            // Full-width comfortable Barcode/Name input with zero right-edge text clipping
                            OutlinedTextField(
                                value = barcodeManualInput,
                                onValueChange = { barcodeManualInput = it },
                                label = {
                                    Text(
                                        text = "قارئ باركود المحفظة أو بحث بالاسم",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "قارئ باركود المحفظة أو بحث بالاسم...",
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = DeepEmerald)
                                },
                                trailingIcon = {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (barcodeManualInput.isNotBlank()) DeepEmerald else DeepEmerald.copy(alpha = 0.25f),
                                        modifier = Modifier
                                            .padding(horizontal = 6.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = barcodeManualInput.isNotBlank()) {
                                                handleScannedWalletCode(barcodeManualInput.trim())
                                                barcodeManualInput = ""
                                            }
                                    ) {
                                        Text(
                                            text = "قراءة",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp)
                            )

                            // Quick Student Selector Chips
                            OutlinedTextField(
                                value = searchFilter,
                                onValueChange = { searchFilter = it },
                                placeholder = {
                                    Text(
                                        text = "تصفية قائمة الطلاب بالاسم أو الصف...",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = DeepEmerald)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                filteredStudents.forEach { stu ->
                                    val isSel = stu.id == selectedStudent?.id
                                    Surface(
                                        modifier = Modifier
                                            .clickable {
                                                selectedStudentId = stu.id
                                                feedbackBannerMessage = null
                                            }
                                            .testTag("canteen_select_student_${stu.id}"),
                                        shape = RoundedCornerShape(50),
                                        color = if (isSel) Color(0xFF059669) else Color.White,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSel) Color(0xFF047857) else DeepEmerald.copy(alpha = 0.28f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AvatarOrPhotoView(
                                                base64Image = stu.photoBase64,
                                                fallbackName = stu.fullNameWithFather,
                                                size = 22.dp,
                                                borderColor = if (isSel) Color.White else DeepEmerald
                                            )
                                            Column {
                                                Text(
                                                    text = stu.fullNameWithFather,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSel) Color.White else DeepForestGreen,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = "${"%,d".format(java.util.Locale.US, stu.walletBalance)} د.ع • ${stu.gradeClass}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSel) Color.White.copy(alpha = 0.9f) else TextMutedGreen,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Student 3D Smart Wallet Card
                if (selectedStudent != null) {
                    val spentToday = selectedStudent.getSpentToday(todayIso)
                    val dailyLimit = selectedStudent.dailySpendLimit
                    val remainingAllowedToday = if (dailyLimit > 0) (dailyLimit - spentToday).coerceAtLeast(0) else selectedStudent.walletBalance

                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(22.dp),
                                    ambientColor = Color(0xFF059669).copy(alpha = 0.30f),
                                    spotColor = Color(0xFF0F3D5E).copy(alpha = 0.35f)
                                ),
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.45f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF059669),
                                                Color(0xFF047857),
                                                Color(0xFF0F3D5E)
                                            )
                                        )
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
                                        AvatarOrPhotoView(
                                            base64Image = selectedStudent.photoBase64,
                                            fallbackName = selectedStudent.fullNameWithFather,
                                            size = 44.dp,
                                            borderColor = Color.White
                                        )
                                        Column {
                                            Text(
                                                text = selectedStudent.fullNameWithFather,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "${selectedStudent.gradeClass} (${selectedStudent.sectionName}) • ${selectedStudent.walletBarcode}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "الرصيد المتوفر",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = "${"%,d".format(java.util.Locale.US, selectedStudent.walletBalance)} د.ع",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "الحد اليومي من الأب",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = if (dailyLimit > 0) "${"%,d".format(java.util.Locale.US, dailyLimit)} د.ع" else "مفتوح",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "المصروف اليوم",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = "${"%,d".format(java.util.Locale.US, spentToday)} د.ع",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "المتبقي المسموح اليوم",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = if (dailyLimit > 0) "${"%,d".format(java.util.Locale.US, remainingAllowedToday)} د.ع" else "${"%,d".format(java.util.Locale.US, selectedStudent.walletBalance)} د.ع",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                // Per-Student Wallet Freeze / Activate Row inside Selected Student Card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selectedStudent.isWalletSuspended) DangerRed else Color.White.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selectedStudent.isWalletSuspended) Icons.Default.Block else Icons.Default.Verified,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (selectedStudent.isWalletSuspended) "محفظة الطالب مجمدة مؤقتاً" else "محفظة الطالب نشطة وفعالة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .clickable {
                                                onToggleStudentWalletSuspended(
                                                    selectedStudent.id,
                                                    !selectedStudent.isWalletSuspended
                                                )
                                            }
                                            .testTag("toggle_student_wallet_freeze_${selectedStudent.id}"),
                                        shape = RoundedCornerShape(50),
                                        color = Color.White
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selectedStudent.isWalletSuspended) Icons.Default.CheckCircle else Icons.Default.Block,
                                                contentDescription = null,
                                                tint = if (selectedStudent.isWalletSuspended) DeepEmerald else DangerRed,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (selectedStudent.isWalletSuspended) "إلغاء التجميد وتفعيل المحفظة" else "تجميد محفظة الطالب",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selectedStudent.isWalletSuspended) DeepEmerald else DangerRed,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }

                    // Tab 0: POS Cashier Purchase
                    if (activeTab == 0) {
                        val parsedPurchaseAmount = purchaseAmountText.filter { it.isDigit() }.toIntOrNull() ?: 0
                        val isInsufficientBalance = parsedPurchaseAmount > selectedStudent.walletBalance
                        val isExceedingDailyLimit = dailyLimit > 0 && (spentToday + parsedPurchaseAmount) > dailyLimit
                        val isBlockedByFreezeOrSchool = !isCanteenWalletEnabled || selectedStudent.isWalletSuspended
                        val canApprovePurchase = parsedPurchaseAmount > 0 &&
                            !isInsufficientBalance &&
                            !isExceedingDailyLimit &&
                            !isBlockedByFreezeOrSchool

                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "اختر مبلغ الشراء السريع (د.ع):",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val quickPrices = listOf(250, 500, 750, 1000, 1500, 2000)
                                        quickPrices.forEach { price ->
                                            val isSelectedPrice = parsedPurchaseAmount == price
                                            Surface(
                                                modifier = Modifier
                                                    .clickable { purchaseAmountText = price.toString() }
                                                    .testTag("pos_quick_price_$price"),
                                                shape = RoundedCornerShape(50),
                                                color = if (isSelectedPrice) Color(0xFF059669) else Color.White,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelectedPrice) Color(0xFF047857) else DeepEmerald.copy(alpha = 0.35f)
                                                )
                                            ) {
                                                Text(
                                                    text = "${"%,d".format(java.util.Locale.US, price)} د.ع",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isSelectedPrice) Color.White else DeepForestGreen,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = purchaseAmountText,
                                            onValueChange = { purchaseAmountText = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("مبلغ الشراء (د.ع)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        OutlinedTextField(
                                            value = purchaseItemSummary,
                                            onValueChange = { purchaseItemSummary = it },
                                            label = { Text("بيان المشتريات") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.3f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }

                                    // Case 1 vs Case 2 Live Status Evaluation
                                    if (parsedPurchaseAmount > 0) {
                                        if (canApprovePurchase) {
                                            Button(
                                                onClick = {
                                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                    com.example.util.ExternalIntents.triggerCanteenHapticVibration(context, 180L)
                                                    onProcessPurchase(
                                                        selectedStudent.id,
                                                        parsedPurchaseAmount,
                                                        purchaseItemSummary
                                                    ) { ok, msg ->
                                                        feedbackBannerSuccess = ok
                                                        feedbackBannerMessage = msg
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                                    .testTag("pos_approve_purchase_btn"),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = DeepEmerald,
                                                    contentColor = Color.White
                                                )
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFFA7F3D0))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "قبول العملية وخصم المبلغ (${"%,d".format(java.util.Locale.US, parsedPurchaseAmount)} د.ع)",
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        } else {
                                            val rejectReasonText = when {
                                                !isCanteenWalletEnabled -> "العملية موقوفة: نظام المحفظة والحانوت المدرسي معطل مؤقتاً بقرار من إدارة المدرسة"
                                                selectedStudent.isWalletSuspended -> "العملية موقوفة: محفظة الطالب (${selectedStudent.fullNameWithFather}) مجمدة مؤقتاً"
                                                isInsufficientBalance -> "رفض العملية: الرصيد غير كافٍ (المطلوب ${"%,d".format(java.util.Locale.US, parsedPurchaseAmount)} د.ع والمتوفر ${"%,d".format(java.util.Locale.US, selectedStudent.walletBalance)} د.ع)"
                                                else -> "رفض العملية: تجاوز السقف اليومي المسموح من ولي الأمر (${"%,d".format(java.util.Locale.US, dailyLimit)} د.ع — المصروف اليوم ${"%,d".format(java.util.Locale.US, spentToday)} د.ع)"
                                            }
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(14.dp),
                                                color = DangerRed.copy(alpha = 0.10f),
                                                border = BorderStroke(1.2.dp, DangerRed)
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Block,
                                                            contentDescription = null,
                                                            tint = DangerRed,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Text(
                                                            text = rejectReasonText,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = DangerRed,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    }
                                                    Button(
                                                        onClick = {
                                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                            com.example.util.ExternalIntents.triggerCanteenHapticVibration(context, 220L)
                                                            onProcessPurchase(
                                                                selectedStudent.id,
                                                                parsedPurchaseAmount,
                                                                purchaseItemSummary
                                                            ) { ok, msg ->
                                                                feedbackBannerSuccess = ok
                                                                feedbackBannerMessage = msg
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 52.dp)
                                                            .testTag("pos_reject_and_notify_parent_btn"),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = DangerRed,
                                                            contentColor = Color.White
                                                        )
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.WarningAmber,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = "تثبيت رفض العملية وإرسال إشعار فوري لولي الأمر",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 2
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

                    // Tab 1: Top-Up Student Wallet
                    if (activeTab == 1) {
                        val parsedTopUp = topUpAmountText.filter { it.isDigit() }.toIntOrNull() ?: 0
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFFF0FDF4),
                                border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.28f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "اختر فئة شحن الرصيد السريع (د.ع):",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val quickTopUps = listOf(1000, 2000, 5000, 10000, 25000)
                                        quickTopUps.forEach { amt ->
                                            val isSelectedAmt = parsedTopUp == amt
                                            Surface(
                                                modifier = Modifier
                                                    .clickable { topUpAmountText = amt.toString() }
                                                    .testTag("topup_quick_amt_$amt"),
                                                shape = RoundedCornerShape(50),
                                                color = if (isSelectedAmt) Color(0xFF059669) else Color.White,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelectedAmt) Color(0xFF047857) else DeepEmerald.copy(alpha = 0.35f)
                                                )
                                            ) {
                                                Text(
                                                    text = "${"%,d".format(java.util.Locale.US, amt)} د.ع",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isSelectedAmt) Color.White else DeepForestGreen,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = topUpAmountText,
                                            onValueChange = { topUpAmountText = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("مبلغ الشحن (د.ع)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        OutlinedTextField(
                                            value = topUpNote,
                                            onValueChange = { topUpNote = it },
                                            label = { Text("ملاحظة الشحن") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.3f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            if (parsedTopUp > 0) {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                com.example.util.ExternalIntents.triggerCanteenHapticVibration(context, 180L)
                                                onTopUpWallet(selectedStudent.id, parsedTopUp, topUpNote) { ok, msg ->
                                                    feedbackBannerSuccess = ok
                                                    feedbackBannerMessage = msg
                                                }
                                            }
                                        },
                                        enabled = parsedTopUp > 0,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("confirm_topup_wallet_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF059669),
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Default.AddCard, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "شحن المحفظة سحابياً (+${"%,d".format(java.util.Locale.US, parsedTopUp)} د.ع)",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tab 2: Transactions Log for Selected Student
                    if (activeTab == 2) {
                        val txList = selectedStudent.walletTransactions
                        if (txList.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = DeepEmerald.copy(alpha = 0.05f)
                                ) {
                                    Text(
                                        text = "لا توجد حركات مالية مسجلة في محفظة الطالب حتى الآن.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMutedGreen,
                                        modifier = Modifier.padding(16.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            items(txList.take(30), key = { it.id }) { tx ->
                                val isTopUp = tx.type == CanteenTransactionType.TOP_UP
                                val isRejected = tx.type == CanteenTransactionType.PURCHASE_REJECTED
                                val badgeColor = when {
                                    isTopUp -> SuccessGreen
                                    isRejected -> DangerRed
                                    else -> DeepEmerald
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = badgeColor.copy(alpha = 0.07f),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.25f))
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
                                                text = "${tx.type.arabicLabel} — ${"%,d".format(java.util.Locale.US, tx.amount)} د.ع",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isRejected) DangerRed else DeepForestGreen,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = tx.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMutedGreen
                                            )
                                            Text(
                                                text = "${tx.timestamp} • بواسطة: ${tx.actorName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMutedGreen,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Text(
                                            text = "الرصيد: ${"%,d".format(java.util.Locale.US, tx.balanceAfter)} د.ع",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepEmerald,
                                            fontWeight = FontWeight.Bold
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

/**
 * Parent & Student Smart Canteen E-Wallet Card.
 * - Shows current balance in IQD, spent today, and daily spend limit.
 * - Allows Parent to configure and save "الحد الأقصى للشراء اليومي (د.ع)" with 1 click.
 * - Allows Student & Parent to open the Wallet Barcode Pass ("باركود محفظة الحانوت") and inspect the full transaction history.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentStudentCanteenWalletCard(
    student: StudentRecord,
    todayIso: String,
    isParentRole: Boolean,
    onUpdateDailyLimit: (Int, (Boolean, String) -> Unit) -> Unit,
    onOpenWalletBarcodePass: () -> Unit,
    defaultShowTransactions: Boolean = false,
    modifier: Modifier = Modifier
) {
    var limitInput by remember(student.id, student.dailySpendLimit) {
        mutableStateOf(student.dailySpendLimit.toString())
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showTransactions by remember(defaultShowTransactions) { mutableStateOf(defaultShowTransactions) }
    val spentToday = student.getSpentToday(todayIso)

    val studentGradeSubtitle = remember(student.fullNameWithFather, student.gradeClass, student.sectionName) {
        buildString {
            append(student.fullNameWithFather)
            if (student.gradeClass.isNotBlank()) {
                append(" • ")
                append(student.gradeClass)
                if (student.sectionName.isNotBlank()) {
                    append(" (${student.sectionName})")
                }
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("parent_student_canteen_wallet_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF047857)),
        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF043B2C),
                            Color(0xFF065F46),
                            Color(0xFF059669)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // رأس البطاقة: اسم الطالب والصف/الشعبة بدون المعرف البرمجي، مع زر باركود الحانوت بمحاذاة أنيقة
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFFFDE68A).copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "محفظة الحانوت",
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "محفظة حانوت المدرسة الذكية",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = studentGradeSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = Color(0xFFD1FAE5),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenWalletBarcodePass() }
                        .testTag("open_wallet_qr_pass_btn"),
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = "باركود الحانوت",
                            tint = Color(0xFF047857),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "باركود الحانوت",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // صف البطاقات الإحصائية الثلاث بارتفاع موحّد وتوسيط متناسق
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(78.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "الرصيد الحالي",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFECFDF5),
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "${"%,d".format(java.util.Locale.US, student.walletBalance)}\u00A0د.ع",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 13.5.sp,
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(78.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "الحد اليومي المسموح",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFECFDF5),
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (student.dailySpendLimit > 0) {
                                "${"%,d".format(java.util.Locale.US, student.dailySpendLimit)}\u00A0د.ع"
                            } else {
                                "مفتوح"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 13.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(78.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "ما تم صرفه اليوم",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFECFDF5),
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "${"%,d".format(java.util.Locale.US, spentToday)}\u00A0د.ع",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 13.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (student.isWalletSuspended) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = DangerRed.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = "المحفظة مجمدة",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "تنبيه: محفظة الطالب مجمدة مؤقتاً من قِبل الإدارة المدرسية ولا يمكن الشراء بها حالياً.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            // صندوق تحديد الحد الأقصى للشراء اليومي (شبكة 2×3 مرتبة + صف أفقي موحّد الارتفاع 50.dp)
            if (isParentRole) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تحديد الحد الأقصى للشراء اليومي (د.ع) • (0 = مفتوح بدون سقف)",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )

                        val quickLimits = remember { listOf(0, 1000, 1500, 2000, 3000, 5000) }
                        val parsedCur = limitInput.filter { it.isDigit() }.toIntOrNull() ?: 0
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            quickLimits.chunked(3).forEach { rowLimits ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    rowLimits.forEach { lim ->
                                        val isSel = parsedCur == lim
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .clickable {
                                                    limitInput = lim.toString()
                                                    onUpdateDailyLimit(lim) { _, msg -> statusMessage = msg }
                                                }
                                                .testTag("parent_quick_limit_$lim"),
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (isSel) Color.White else Color.White.copy(alpha = 0.16f),
                                            border = BorderStroke(
                                                width = if (isSel) 1.4.dp else 1.dp,
                                                color = if (isSel) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.30f)
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (lim == 0) {
                                                        "مفتوح"
                                                    } else {
                                                        "${"%,d".format(java.util.Locale.US, lim)}\u00A0د.ع"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 11.5.sp,
                                                    color = if (isSel) Color(0xFF047857) else Color.White,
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

                        // صف أفقي واحد موحّد الارتفاع (50.dp) لحقل المبلغ المخصّص وزر حفظ السقف
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (limitInput.isEmpty()) {
                                            Text(
                                                text = "مبلغ مخصّص (د.ع)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 12.5.sp,
                                                color = Color.White.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = limitInput,
                                            onValueChange = { limitInput = it.filter { ch -> ch.isDigit() } },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            ),
                                            cursorBrush = SolidColor(Color(0xFFFDE68A)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parent_custom_limit_input")
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "د.ع",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFDE68A),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val newLim = limitInput.filter { it.isDigit() }.toIntOrNull() ?: 0
                                    onUpdateDailyLimit(newLim) { _, msg -> statusMessage = msg }
                                },
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("save_daily_limit_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF047857)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF047857),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "حفظ السقف",
                                    color = Color(0xFF047857),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (!statusMessage.isNullOrBlank()) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // شريط عنوان سجل حركات الشحن والشراء في صف واحد مرتب دون انقسام زر إخفاء/عرض السجل
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showTransactions = !showTransactions }
                    .padding(vertical = 4.dp)
                    .testTag("toggle_wallet_transactions_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "سجل حركات الشحن والشراء (${student.walletTransactions.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                ) {
                    Text(
                        text = if (showTransactions) "إخفاء السجل" else "عرض السجل",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (showTransactions) {
                if (student.walletTransactions.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Text(
                            text = "لا توجد حركات مالية مسجلة في المحفظة حتى الآن.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFECFDF5),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 10.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        student.walletTransactions.take(15).forEach { tx ->
                            val rawDateClean = formatCleanDate(tx.date)
                            val rawTimeClean = formatCleanDateTime(tx.timestamp)
                            val formattedTxTime = when {
                                rawTimeClean.isBlank() -> rawDateClean
                                rawDateClean.isNotBlank() &&
                                    !rawTimeClean.contains(rawDateClean) &&
                                    !Regex("\\d{4}-\\d{2}-\\d{2}").containsMatchIn(rawTimeClean) ->
                                    "$rawDateClean • $rawTimeClean"
                                else -> rawTimeClean
                            }.replace(" ص", "\u00A0ص").replace(" م", "\u00A0م")

                            val cardBg = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Color(0xFFECFDF5)
                                CanteenTransactionType.PURCHASE_APPROVED -> Color.White
                                CanteenTransactionType.PURCHASE_REJECTED -> Color(0xFFFFF1F2)
                            }
                            val cardBorder = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Color(0xFF34D399)
                                CanteenTransactionType.PURCHASE_APPROVED -> Color(0xFFA7F3D0)
                                CanteenTransactionType.PURCHASE_REJECTED -> Color(0xFFFDA4AF)
                            }
                            val iconBg = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Color(0xFFD1FAE5)
                                CanteenTransactionType.PURCHASE_APPROVED -> Color(0xFFECFDF5)
                                CanteenTransactionType.PURCHASE_REJECTED -> Color(0xFFFFE4E6)
                            }
                            val iconTint = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Color(0xFF047857)
                                CanteenTransactionType.PURCHASE_APPROVED -> Color(0xFF065F46)
                                CanteenTransactionType.PURCHASE_REJECTED -> Color(0xFFDC2626)
                            }
                            val txIcon = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Icons.Filled.AddCard
                                CanteenTransactionType.PURCHASE_APPROVED -> Icons.Filled.ShoppingCart
                                CanteenTransactionType.PURCHASE_REJECTED -> Icons.Filled.WarningAmber
                            }
                            val badgeBg = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Color(0xFF047857)
                                CanteenTransactionType.PURCHASE_APPROVED -> Color(0xFFECFDF5)
                                CanteenTransactionType.PURCHASE_REJECTED -> Color(0xFFDC2626)
                            }
                            val badgeTextColor = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Color.White
                                CanteenTransactionType.PURCHASE_APPROVED -> Color(0xFF065F46)
                                CanteenTransactionType.PURCHASE_REJECTED -> Color.White
                            }
                            val badgeLabel = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> "شحن رصيد"
                                CanteenTransactionType.PURCHASE_APPROVED -> "شراء ناجح"
                                CanteenTransactionType.PURCHASE_REJECTED -> "شراء مرفوض"
                            }
                            val amountDisplay = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> "+${"%,d".format(java.util.Locale.US, tx.amount)}\u00A0د.ع"
                                CanteenTransactionType.PURCHASE_APPROVED -> "-${"%,d".format(java.util.Locale.US, tx.amount)}\u00A0د.ع"
                                CanteenTransactionType.PURCHASE_REJECTED -> "${"%,d".format(java.util.Locale.US, tx.amount)}\u00A0د.ع"
                            }
                            val amountColor = when (tx.type) {
                                CanteenTransactionType.TOP_UP -> Color(0xFF047857)
                                CanteenTransactionType.PURCHASE_APPROVED -> Color(0xFF0F172A)
                                CanteenTransactionType.PURCHASE_REJECTED -> Color(0xFFB91C1C)
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(13.dp),
                                color = cardBg,
                                border = BorderStroke(
                                    width = if (tx.type == CanteenTransactionType.PURCHASE_REJECTED) 1.3.dp else 1.dp,
                                    color = cardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(iconBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = txIcon,
                                            contentDescription = badgeLabel,
                                            tint = iconTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = badgeBg
                                            ) {
                                                Text(
                                                    text = badgeLabel,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = badgeTextColor,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = amountDisplay,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontSize = 12.5.sp,
                                                color = amountColor,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        if (tx.note.isNotBlank()) {
                                            Text(
                                                text = formatCleanDate(tx.note),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.5.sp,
                                                lineHeight = 14.sp,
                                                color = if (tx.type == CanteenTransactionType.PURCHASE_REJECTED) {
                                                    Color(0xFF991B1B)
                                                } else {
                                                    Color(0xFF334155)
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (formattedTxTime.isNotBlank()) {
                                            Text(
                                                text = formattedTxTime,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = Color(0xFF64748B),
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "الرصيد",
                                            fontSize = 9.5.sp,
                                            color = Color(0xFF64748B),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${"%,d".format(java.util.Locale.US, tx.balanceAfter)}\u00A0د.ع",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF065F46),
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

@Composable
fun ParentStudentCanteenWalletDialog(
    student: StudentRecord,
    isParentRole: Boolean,
    todayIso: String = ArabicCalendarDateHelper.todayIsoDate(),
    isSchoolWalletEnabled: Boolean = true,
    onUpdateDailyLimit: (newLimit: Int, onResult: (Boolean, String) -> Unit) -> Unit,
    onOpenStudentIdCard: () -> Unit,
    toastAlert: com.example.model.ToastAlertMessage? = null,
    onDismissToast: () -> Unit = {},
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 760.dp)
                .testTag("parent_student_canteen_wallet_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.5.dp, Color(0xFFA7F3D0)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InlineDialogToastBanner(toastAlert = toastAlert, onDismiss = onDismissToast)

                // رأس النافذة بتباعد وارتفاع سطر سليم يمنع تداخل العنوان مع الوصف
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFFECFDF5))
                                .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = "محفظة الطالب الذكية",
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "محفظة الطالب الذكية وسجل الحركات والحد اليومي",
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp,
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "متابعة الرصيد والمشتريات وتحديد السقف اليومي للحانوت",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_parent_student_wallet_dialog_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = Color(0xFF065F46),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                ParentStudentCanteenWalletCard(
                    student = student,
                    isParentRole = isParentRole,
                    todayIso = todayIso,
                    onUpdateDailyLimit = onUpdateDailyLimit,
                    onOpenWalletBarcodePass = {
                        onDismiss()
                        onOpenStudentIdCard()
                    },
                    defaultShowTransactions = true
                )
            }
        }
    }
}
