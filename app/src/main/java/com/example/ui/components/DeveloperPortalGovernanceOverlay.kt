package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.scale
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.BuildConfig
import com.example.data.DeveloperPortalBridge
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val EmeraldPrimary = Color(0xFF0E6B4E)
private val EmeraldDark = Color(0xFF0A4D38)
private val EmeraldSoftBg = Color(0xFFE8F5F0)

@Composable
fun isDeveloperServiceLockedNow(serviceKey: String): Boolean {
    val gov by DeveloperPortalBridge.state.collectAsState()
    return gov.isServiceLocked(serviceKey)
}

@Composable
fun DeveloperServiceLockedScreen(serviceTitle: String, isOasis: Boolean = false, onBack: (() -> Unit)? = null) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    if (onBack != null) BackHandler(enabled = true) { onBack() }
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset("locked_service_anim.json"))
    var bounceToggle by remember { mutableStateOf(false) }
    val animScale by animateFloatAsState(targetValue = if (bounceToggle) 1.09f else 1f, label = "lock_scale")
    LaunchedEffect(bounceToggle) { if (bounceToggle) { kotlinx.coroutines.delay(180); bounceToggle = false } }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(22.dp), contentAlignment = Alignment.Center) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(28.dp), elevation = CardDefaults.cardElevation(defaultElevation = 5.dp), modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp)) {
                    Box(
                        modifier = Modifier.size(164.dp).scale(animScale).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            bounceToggle = true
                            DeveloperPortalBridge.syncInBackground(gov.schoolId)
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        if (composition != null) {
                            LottieAnimation(composition = composition, iterations = LottieConstants.IterateForever, modifier = Modifier.fillMaxSize())
                        } else {
                            Surface(color = EmeraldSoftBg, shape = RoundedCornerShape(50)) { Icon(Icons.Filled.Lock, null, tint = EmeraldPrimary, modifier = Modifier.padding(22.dp).size(42.dp)) }
                        }
                    }
                    Surface(color = EmeraldSoftBg, shape = RoundedCornerShape(50)) {
                        Text(if (isOasis) "واحة مقفلة مؤقتاً" else "خدمة غير مفعّلة", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("قسم ($serviceTitle) غير مفعّل حالياً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldDark, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(if (isOasis) "هذه الواحة مقفلة حالياً ضمن باقة المدرسة. جميع نجومك وتقدّمك محفوظ بأمان وسيعود كما كان فور إعادة التفعيل." else "هذه الخدمة غير مفعّلة ضمن باقة المدرسة الحالية. يرجى التواصل مع إدارة المدرسة لتفعيلها.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, lineHeight = 22.sp)
                    Spacer(Modifier.height(22.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { bounceToggle = true; DeveloperPortalBridge.syncInBackground(gov.schoolId) }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("إعادة التحقق", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        if (onBack != null) {
                            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(0.75f).height(48.dp)) {
                                Text("رجوع", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerAppVersionFooterBadge(isDarkMode: Boolean, onCloseDrawer: () -> Unit) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    val hasUpdate = gov.latestVersionCode > BuildConfig.VERSION_CODE || DeveloperPortalBridge.isNewerVersionName(gov.latestVersionName, BuildConfig.VERSION_NAME)
    val latestLabel = gov.latestVersionName.ifBlank { "v${gov.latestVersionCode}" }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (hasUpdate) (if (isDarkMode) Color(0xFF064E3B).copy(alpha = 0.55f) else EmeraldSoftBg) else Color.Transparent,
        border = if (hasUpdate) BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)) else null,
        modifier = Modifier.fillMaxWidth().clickable(enabled = hasUpdate) {
            onCloseDrawer()
            DeveloperPortalBridge.requestShowUpdateScreen()
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = if (hasUpdate) 7.dp else 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "إصدار التطبيق v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
            )
            if (hasUpdate) {
                Surface(color = EmeraldPrimary, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "تحديث جديد ($latestLabel)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            } else {
                Text(
                    text = "محدّث",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun DeveloperTrialAndGraceBanner() {
    LuxuryTrialAndGraceBanner()
}

@Composable
fun DeveloperGovernanceRootOverlay(content: @Composable () -> Unit) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    val context = LocalContext.current
    var dismissOptionalUpdate by remember(gov.forceShowUpdateNonce) { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        content()
        if (gov.maintenanceMode || (gov.schoolId.isNotBlank() && gov.isSchoolBlocked())) {
            val isMaint = gov.maintenanceMode
            var mascotTapNonce by remember { mutableIntStateOf(0) }
            var checkTrigger by remember { mutableIntStateOf(0) }
            var isCheckingGov by remember { mutableStateOf(false) }
            LaunchedEffect(checkTrigger) {
                if (checkTrigger > 0) {
                    isCheckingGov = true
                    delay(1500L)
                    isCheckingGov = false
                }
            }
            val accent = if (isMaint) EmeraldPrimary else Color(0xFFC62828)
            val bubbleTexts = if (isMaint) listOf(
                "نضبط الخوادم ونشدّ البراغي لأجلكم!",
                "تحديثات سريعة لتعود المنصة أسرع وأجمل ✨",
                "اضغط عليّ أو أعد المحاولة بعد قليل!"
            ) else listOf(
                "الحساب متوقف مؤقتاً لحين مراجعة الإدارة",
                "اضغط إعادة التحقق فور تجديد التفعيل"
            )
            val speechText = if (isCheckingGov) "جاري الفحص والاتصال بالخادم الآن..." else bubbleTexts[mascotTapNonce % bubbleTexts.size]

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}, contentAlignment = Alignment.Center) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.22f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        modifier = Modifier.fillMaxWidth().padding(22.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 26.dp)) {
                            Surface(color = accent.copy(alpha = 0.11f), shape = RoundedCornerShape(50)) {
                                Text(
                                    text = if (isMaint) "⚙️ تحديث وصيانة مجدولة" else "🛡️ مراجعة حالة الحساب",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            GovernanceStatusMascot3D(
                                state = if (isMaint) GovernanceMascotState.MAINTENANCE else GovernanceMascotState.SUSPENDED,
                                isChecking = isCheckingGov,
                                reactionNonce = mascotTapNonce,
                                onTap = { mascotTapNonce++ },
                                size = 186.dp
                            )
                            Surface(
                                color = if (isMaint) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = speechText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isMaint) EmeraldDark else Color(0xFF991B1B),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(if (isMaint) "المنصة في وضع الصيانة" else "تم إيقاف حساب المدرسة مؤقتاً", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = if (isMaint) EmeraldDark else Color(0xFFB71C1C), textAlign = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            Text(if (isMaint) gov.maintenanceMessage.ifBlank { "نعمل حالياً على تحديث المنصة لتقديم تجربة أفضل." } else gov.suspendReason.ifBlank { "انتهت مدة الاشتراك أو تم إيقاف الحساب من الإدارة المركزية." }, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)
                            Spacer(Modifier.height(22.dp))
                            Button(
                                onClick = {
                                    mascotTapNonce++
                                    checkTrigger++
                                    DeveloperPortalBridge.syncInBackground(gov.schoolId)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                if (isCheckingGov) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.2.dp, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text("جاري الفحص...", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                } else {
                                    Icon(if (isMaint) Icons.Filled.Build else Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isMaint) "إعادة المحاولة" else "إعادة التحقق", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
        val needsUpdate = (gov.latestVersionCode > BuildConfig.VERSION_CODE || DeveloperPortalBridge.isNewerVersionName(gov.latestVersionName, BuildConfig.VERSION_NAME)) && (gov.forceUpdate || !dismissOptionalUpdate)
        if (needsUpdate && !gov.maintenanceMode) {
            FullScreenAppUpdateOverlay(
                versionName = gov.latestVersionName,
                notes = gov.updateNotes,
                forceUpdate = gov.forceUpdate,
                onUpdateClick = {
                    if (gov.updateDownloadUrl.isNotBlank()) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(gov.updateDownloadUrl))) }
                    }
                },
                onDismiss = { dismissOptionalUpdate = true }
            )
        }
    }
}

@Composable
private fun FullScreenAppUpdateOverlay(
    versionName: String,
    notes: String,
    forceUpdate: Boolean,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = true) { if (!forceUpdate) onDismiss() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(1f))
                AppUpdateHeroIllustration()
                Spacer(Modifier.height(28.dp))
                Text(
                    text = if (forceUpdate) "تحديث مطلوب" else "تحديث جديد متوفر",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                if (versionName.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(color = EmeraldSoftBg, shape = RoundedCornerShape(10.dp)) {
                        Text("الإصدار $versionName", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = notes.ifBlank { "يجب تحديث تطبيق مدرستي الذكية إلى أحدث إصدار لمتابعة الاستخدام. قم بالتحديث الآن للاستمرار!" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 25.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Spacer(Modifier.weight(1.25f))
                Button(
                    onClick = onUpdateClick,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("تحديث التطبيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                if (!forceUpdate) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("لاحقاً", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUpdateHeroIllustration() {
    Box(modifier = Modifier.size(230.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(color = Color(0xFFF1F4F2), radius = w * 0.39f, center = Offset(w * 0.50f, h * 0.49f))

            fun drawSparkle(cx: Float, cy: Float, r: Float, color: Color) {
                val p = Path()
                for (i in 0..48) {
                    val a = 2.0 * PI * i / 48.0
                    val c = cos(2.0 * a)
                    val rad = r * (0.18 + 0.82 * c * c * c * c)
                    val x = cx + (rad * cos(a)).toFloat()
                    val y = cy + (rad * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, color)
            }
            drawSparkle(w * 0.86f, h * 0.20f, w * 0.085f, Color(0xFFEDA93A))
            drawSparkle(w * 0.14f, h * 0.25f, w * 0.065f, Color(0xFFF5CC7E))
            drawSparkle(w * 0.09f, h * 0.34f, w * 0.032f, Color(0xFFF7DFAD))
            drawSparkle(w * 0.19f, h * 0.84f, w * 0.072f, Color(0xFFF5CC7E))

            val devW = w * 0.56f
            val devH = h * 0.48f
            val devL = (w - devW) / 2f
            val devT = h * 0.30f
            drawRoundRect(color = Color(0xFF3A3E44), topLeft = Offset(devL, devT), size = Size(devW, devH), cornerRadius = CornerRadius(14.dp.toPx()))
            drawRoundRect(color = Color.White, topLeft = Offset(devL + devW * 0.32f, devT + devH * 0.09f), size = Size(devW * 0.28f, 3.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(devL + devW * 0.65f, devT + devH * 0.09f + 1.5.dp.toPx()))

            val scrL = devL + devW * 0.06f
            val scrT = devT + devH * 0.20f
            val scrW = devW * 0.88f
            val scrH = devH * 0.72f
            drawRoundRect(color = Color(0xFFF7F9F8), topLeft = Offset(scrL, scrT), size = Size(scrW, scrH), cornerRadius = CornerRadius(6.dp.toPx()))
            drawRect(color = Color(0xFF0E6B4E), topLeft = Offset(scrL, scrT), size = Size(scrW, scrH * 0.28f))
            drawRoundRect(color = Color.White, topLeft = Offset(scrL + scrW * 0.14f, scrT + scrH * 0.11f), size = Size(scrW * 0.72f, 3.5.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
            drawRoundRect(color = Color(0xFFC5CECA), topLeft = Offset(scrL + scrW * 0.15f, scrT + scrH * 0.45f), size = Size(scrW * 0.70f, 3.5.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
            drawRoundRect(color = Color(0xFFDCE3E0), topLeft = Offset(scrL + scrW * 0.23f, scrT + scrH * 0.58f), size = Size(scrW * 0.54f, 3.5.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
            drawRoundRect(color = Color(0xFF0E6B4E), topLeft = Offset(scrL + scrW * 0.08f, scrT + scrH * 0.78f), size = Size(scrW * 0.18f, 5.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
        }
        Box(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 26.dp, bottom = 26.dp).size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rBase = size.minDimension * 0.44f
                val rAmp = size.minDimension * 0.055f
                val p = Path()
                for (i in 0..72) {
                    val a = 2.0 * PI * i / 72.0
                    val rad = rBase + rAmp * cos(10.0 * a)
                    val x = cx + (rad * cos(a)).toFloat()
                    val y = cy + (rad * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, Color(0xFF2EAF7D))
            }
            Text("جديد", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}
