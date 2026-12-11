package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import com.example.data.*

@Composable
fun LuxuryTrialAndGraceBanner() {
    val gov by DeveloperPortalBridge.state.collectAsState()
    var dismissed by remember(gov.schoolId, gov.accountTier) { mutableStateOf(false) }
    val tier = gov.accountTier.trim().uppercase()
    if (dismissed || (tier != "TRIAL" && tier != "GRACE")) return
    val isGrace = tier == "GRACE"
    val rem = if (isGrace) (gov.graceDays + (gov.daysRemaining ?: 0)).coerceAtLeast(0) else gov.daysRemaining?.coerceAtLeast(0)
    LuxurySubscriptionBanner(!isGrace, isGrace, false, rem, gov.subscriptionExpiryDate, onDismiss = { dismissed = true })
}

@Composable
fun AdminSmartRenewalBanner(daysRemaining: Int, expiryDate: String, onDismiss: () -> Unit) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    var showDetails by remember { mutableStateOf(false) }
    val tier = gov.accountTier.trim().uppercase()
    if (tier == "TRIAL" || tier == "GRACE") return
    LuxurySubscriptionBanner(false, false, daysRemaining <= 0, daysRemaining.coerceAtLeast(0), expiryDate, onClick = { showDetails = true }, onDismiss = onDismiss)
    if (showDetails) SchoolProSubscriptionDialog(gov, expiryDate, gov.schoolName, MaterialTheme.colorScheme.surface.luminance() < 0.5f) { showDetails = false }
}

@Composable
fun LuxurySubscriptionBanner(isTrial: Boolean, isGrace: Boolean, isExpired: Boolean, daysRemaining: Int?, expiryDate: String, onClick: (() -> Unit)? = null, onDismiss: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "subPulse")
    val pulse by inf.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dot")
    val urgent = isGrace || isExpired
    val grad = if (urgent) listOf(Color(0xFF7C2D12), Color(0xFF9A3412), Color(0xFF451A03)) else listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF0F3D5E))
    val accent = if (urgent) Color(0xFFFCA5A5) else Color(0xFFFBBF24)
    val title = when { isExpired -> "انتهت صلاحية رخصة المدرسة"; isGrace -> "فترة السماح لتجديد الاشتراك"; isTrial -> "الباقة التجريبية الذكية"; else -> "تذكير بتجديد رخصة المنصة" }
    val badge = when { isExpired -> "يتطلب التجديد"; daysRemaining != null -> "متبقي $daysRemaining يوم"; else -> "مفعّلة الآن" }
    val sub = if (expiryDate.isNotBlank()) "سارية حتى $expiryDate • تواصل مع الدعم للترقية" else "جميع مزايا منصة مدرستي الذكية متاحة للاستكشاف"
    val progress = ((daysRemaining ?: 14).toFloat() / (if (isGrace) 7f else 14f)).coerceIn(0.08f, 1f)
    val mod = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(grad)).border(1.dp, accent.copy(0.45f), RoundedCornerShape(18.dp)).let { if (onClick != null) it.clickable { onClick() } else it }.padding(horizontal = 12.dp, vertical = 10.dp)
    Box(mod) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(accent.copy(0.18f)).border(1.dp, accent.copy(0.55f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(if (urgent) Icons.Filled.WarningAmber else Icons.Filled.CardMembership, null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(accent.copy(pulse)))
                        Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = RoundedCornerShape(50), color = accent.copy(0.22f), border = BorderStroke(0.8.dp, accent.copy(0.55f))) {
                            Text(badge, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), color = if (urgent) Color.White else Color(0xFFFEF3C7), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                        }
                        Text(if (expiryDate.isNotBlank()) "حتى $expiryDate • للترقية" else "كل المزايا متاحة الآن", color = Color.White.copy(0.86f), fontSize = 10.5.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(0.14f)).clickable { onDismiss() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, "إغلاق", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
            if (!isExpired && daysRemaining != null) {
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(0.16f))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(accent, Color(0xFF34D399)))))
                }
            }
        }
    }
}

@Composable
fun DrawerProMembershipCard(expiryDate: String, isDarkMode: Boolean, schoolName: String = "", isAdmin: Boolean = false, isOfficiallyActivated: Boolean = false) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    var showDetails by remember { mutableStateOf(false) }
    val tier = gov.accountTier.trim().uppercase()
    val officialTiers = setOf("OFFICIAL", "PRO", "LIFETIME", "PERMANENT", "UNLIMITED", "ENTERPRISE", "GOLD", "PREMIUM")
    val trialTiers = setOf("TRIAL", "GRACE", "GRACE_PERIOD", "TEMP", "TEMPORARY", "DEMO")
    val isConfirmedPro = gov.isRegistrySynced &&
        gov.isOfficiallyActivated &&
        tier in officialTiers &&
        tier !in trialTiers &&
        !gov.appliedPlanId.contains("trial", ignoreCase = true) &&
        !gov.appliedPlanName.contains("تجريب")
    if (!isConfirmedPro) {
        if (tier in setOf("FREE", "SUSPENDED", "EXPIRED") || !isAdmin) return
        val exp = gov.subscriptionExpiryDate.ifBlank { expiryDate }.trim()
        val trialGrad = if (isDarkMode) listOf(Color(0xFF1E293B), Color(0xFF0F172A)) else listOf(Color(0xFF334155), Color(0xFF1E293B))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(trialGrad)).border(1.dp, Color(0xFF94A3B8).copy(0.45f), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF38BDF8).copy(0.16f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.HourglassTop, null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(gov.appliedPlanName.ifBlank { "الباقة التجريبية" }, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text("نسخة تجريبية مؤقتة", color = Color(0xFFCBD5E1), fontSize = 11.sp, maxLines = 1)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(0.24f)).padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFFF59E0B).copy(0.24f)) {
                        Text(
                            text = if (gov.daysRemaining != null) "تجريبي • ${gov.daysRemaining} يوم" else "تجريبي",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            color = Color(0xFFFEF3C7),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(
                        text = if (exp.isNotBlank()) "تنتهي في $exp" else "بانتظار التفعيل الرسمي",
                        color = Color(0xFFE2E8F0),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        return
    }
    val inf = rememberInfiniteTransition(label = "proGlow")
    val glow by inf.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g")
    val tierTag = when (tier) { "LIFETIME", "PERMANENT", "UNLIMITED" -> "دائم"; "ENTERPRISE", "GOLD", "PREMIUM" -> "ذهبي"; else -> "PRO" }
    val exp = gov.subscriptionExpiryDate.ifBlank { expiryDate }.trim()
    val grad = if (isDarkMode) listOf(Color(0xFF064E3B), Color(0xFF0F2937), Color(0xFF1E293B)) else listOf(Color(0xFF065F46), Color(0xFF064E3B), Color(0xFF0F3D5E))
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(grad)).border(1.dp, Color(0xFFF59E0B).copy(0.55f), RoundedCornerShape(16.dp)).let { if (isAdmin) it.clickable { showDetails = true } else it }.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFF59E0B).copy(0.18f)).border(1.dp, Color(0xFFFBBF24).copy(0.65f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.WorkspacePremium, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("مدرستي برو", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFF59E0B)) {
                            Text(tierTag, Modifier.padding(horizontal = 7.dp, vertical = 1.dp), color = Color(0xFF0F172A), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Icon(Icons.Filled.Verified, null, tint = Color(0xFF34D399).copy(glow), modifier = Modifier.size(15.dp))
                    }
                    Text("عضوية مؤسسية معتمدة", color = Color(0xFFD1FAE5), fontSize = 11.sp)
                }
                if (isAdmin) Icon(Icons.Filled.ChevronLeft, "تفاصيل الاشتراك", tint = Color(0xFFFBBF24), modifier = Modifier.size(20.dp))
            }
            if (isAdmin) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(0.22f)).padding(horizontal = 10.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (exp.isNotBlank()) "سارية حتى $exp" else "كافة المزايا مفعّلة", color = Color(0xFFFEF3C7), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                if (isAdmin) Text("تفاصيل الباقة", color = Color(0xFF6EE7B7), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (showDetails && isAdmin) SchoolProSubscriptionDialog(gov, exp, schoolName.ifBlank { gov.schoolName }, isDarkMode) { showDetails = false }
}

@Composable
fun SchoolProSubscriptionDialog(gov: DeveloperGovernanceState, expiryDate: String, schoolName: String, isDarkMode: Boolean, onDismiss: () -> Unit) {
    val surfaceBg = if (isDarkMode) Color(0xFF0F172A) else Color.White
    val cardBg = if (isDarkMode) Color(0xFF1E293B) else Color(0xFFF8FAFC)
    val divCol = if (isDarkMode) Color.White.copy(0.08f) else Color(0xFFE2E8F0)
    val titleCol = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subCol = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)
    val exp = gov.subscriptionExpiryDate.ifBlank { expiryDate }.ifBlank { "عضوية دائمة" }
    val tier = gov.accountTier.trim().uppercase()
    val tierLabel = when (tier) { "LIFETIME", "PERMANENT", "UNLIMITED" -> "مدرستي برو • دائم"; "ENTERPRISE", "GOLD", "PREMIUM" -> "مدرستي برو • ذهبي"; "TRIAL" -> "الباقة التجريبية الذكية"; else -> "مدرستي برو • PRO" }
    val services = listOf(
        "موجز الدوام اليومي والرادار الحي" to !gov.isServiceLocked("live_operations_radar"),
        "الحضور والغياب والاحتساب التلقائي" to !gov.isServiceLocked("attendance_core"),
        "حضور الكوادر والبصمة الإلكترونية" to !gov.isServiceLocked("staff_attendance"),
        "الجدول الدراسي والواجبات المنزلية" to !gov.isServiceLocked("schedules_homework"),
        "الامتحانات والدرجات وبطاقات التقييم" to !gov.isServiceLocked("exams_grades_cards"),
        "إصدار النتائج والشهادات المدرسية" to !gov.isServiceLocked("results_issuance"),
        "السجل الأكاديمي والإحصائي والترحيل السنوي" to !gov.isServiceLocked("student_comprehensive_archive"),
        "المناهج الدراسية والمكتبة والاختبارات" to !gov.isServiceLocked("study_materials_quizzes"),
        "النقل والخطوط المدرسية والتنبيهات" to !gov.isServiceLocked("bus_tracking"),
        "إدارة الأقساط الدراسية والمالية" to !gov.isServiceLocked("tuition_fees"),
        "البلاغات والتواصل والتقارير اليومية" to !gov.isServiceLocked("daily_behavior_reports"),
        "لوحة الشرف والأوسمة التحفيزية" to !gov.isServiceLocked("honor_roll"),
        "تقييم الكادر التدريسي والأداء" to !gov.isServiceLocked("teacher_evaluation"),
        "رصد البوابة الحية المباشر" to !gov.isServiceLocked("gate_live_monitor"),
        "بث الفصل المرئي المباشر" to !gov.isServiceLocked("classroom_live_video"),
        "تخصيص وترتيب الشاشة الرئيسية" to !gov.isServiceLocked("home_layout_customizer"),
        "نشاطات الطلبة ومعرض الإبداعات" to !gov.isServiceLocked("activities_events_gallery"),
        "الفعاليات والأخبار المدرسية" to !gov.isServiceLocked("events_news"),
        "البث الصوتي المباشر والإذاعة المدرسية" to !gov.isServiceLocked("live_audio_broadcast"),
        "الهويات الرقمية ورمز QR والمقصف الذكي" to !gov.isServiceLocked("canteen_wallet"),
        "إدارة الحسابات والمزامنة السحابية الفورية" to !gov.isServiceLocked("cloud_sync")
    )
    val enabledCount = services.count { it.second }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Card(Modifier.fillMaxWidth().heightIn(max = 650.dp).padding(horizontal = 16.dp, vertical = 20.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = surfaceBg), border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(0.42f))) {
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF064E3B), Color(0xFF0F3D5E)))).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFF59E0B).copy(0.20f)).border(1.2.dp, Color(0xFFFBBF24), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.WorkspacePremium, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(23.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(tierLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                                    Icon(Icons.Filled.Verified, null, tint = Color(0xFF34D399), modifier = Modifier.size(15.dp))
                                }
                                Text(schoolName.ifBlank { "المدرسة المعتمدة" } + " • اشتراك نشط", color = Color(0xFFD1FAE5), fontSize = 11.5.sp)
                            }
                            Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(0.15f)).clickable { onDismiss() }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, "إغلاق", tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("تاريخ الانتهاء" to exp, "المدة المتبقية" to (gov.daysRemaining?.let { "${it.coerceAtLeast(0)} يوم" } ?: "فعّال"), "سعة الطلبة" to "${gov.maxStudentsLimit} طالب").forEach { (k, v) ->
                                Surface(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = cardBg, border = BorderStroke(1.dp, Color(0xFF059669).copy(0.16f))) {
                                    Column(Modifier.padding(vertical = 9.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(k, fontSize = 10.sp, color = subCol, maxLines = 1)
                                        Text(v, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = titleCol, maxLines = 1)
                                    }
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.horizontalGradient(if (isDarkMode) listOf(Color(0xFF064E3B), Color(0xFF132A38)) else listOf(Color(0xFFECFDF5), Color(0xFFF0F9FF)))).border(1.dp, Color(0xFF059669).copy(0.32f), RoundedCornerShape(16.dp)).padding(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF059669).copy(0.15f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Fingerprint, null, tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                                    }
                                    Text("تطبيق بوابة مدرستي الذكية", Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = titleCol, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                    Surface(shape = RoundedCornerShape(50), color = Color(0xFFF59E0B).copy(if (isDarkMode) 0.22f else 0.16f), border = BorderStroke(0.8.dp, Color(0xFFD97706).copy(0.45f))) {
                                        Text("مشمول في PRO", Modifier.padding(horizontal = 8.dp, vertical = 2.dp), color = if (isDarkMode) Color(0xFFFDE68A) else Color(0xFF92400E), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                                    }
                                }
                                Text("نظام مستقل لبوابة المدرسة يسجّل الحضور والانصراف ببصمة الوجه وبصمة الإصبع وقارئ USB مع ربط سحابي فوري بسجل الدوام اليومي للمدرسة.", fontSize = 11.5.sp, lineHeight = 17.sp, color = subCol)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("الخدمات والمزايا المشمولة", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = titleCol)
                            Surface(shape = RoundedCornerShape(50), color = Color(0xFF059669).copy(if (isDarkMode) 0.22f else 0.12f)) {
                                Text("$enabledCount / ${services.size} مفعّلة", Modifier.padding(horizontal = 9.dp, vertical = 2.dp), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF047857), maxLines = 1, softWrap = false)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            services.forEach { (name, enabled) ->
                                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = cardBg, border = BorderStroke(0.8.dp, divCol)) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (enabled) Color(0xFF10B981) else Color(0xFF94A3B8)))
                                        Text(name, Modifier.weight(1f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = titleCol, maxLines = 2)
                                        Surface(shape = RoundedCornerShape(50), color = if (enabled) Color(0xFF10B981).copy(if (isDarkMode) 0.20f else 0.12f) else Color(0xFF94A3B8).copy(0.16f)) {
                                            Text(if (enabled) "مفعّلة" else "مقيّدة", Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (enabled) (if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF047857)) else Color(0xFF64748B), maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(divCol))
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))) {
                            Text("إغلاق", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
