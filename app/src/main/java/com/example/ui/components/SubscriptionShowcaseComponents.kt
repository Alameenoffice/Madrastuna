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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.data.DeveloperPortalBridge

@Composable
fun LuxuryTrialAndGraceBanner() {
    val gov by DeveloperPortalBridge.state.collectAsState()
    var dismissed by remember(gov.schoolId, gov.accountTier) { mutableStateOf(false) }
    val tier = gov.accountTier.trim().uppercase()
    if (dismissed || (tier != "TRIAL" && tier != "GRACE")) return
    val isGrace = tier == "GRACE"
    val rem = if (isGrace) (gov.graceDays + (gov.daysRemaining ?: 0)).coerceAtLeast(0) else gov.daysRemaining?.coerceAtLeast(0)
    LuxurySubscriptionBanner(!isGrace, isGrace, false, rem, gov.subscriptionExpiryDate) { dismissed = true }
}

@Composable
fun AdminSmartRenewalBanner(daysRemaining: Int, expiryDate: String, onDismiss: () -> Unit) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    val tier = gov.accountTier.trim().uppercase()
    if (tier == "TRIAL" || tier == "GRACE") return
    LuxurySubscriptionBanner(false, false, daysRemaining <= 0, daysRemaining.coerceAtLeast(0), expiryDate, onDismiss)
}

@Composable
fun LuxurySubscriptionBanner(isTrial: Boolean, isGrace: Boolean, isExpired: Boolean, daysRemaining: Int?, expiryDate: String, onDismiss: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "subPulse")
    val pulse by inf.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dot")
    val urgent = isGrace || isExpired
    val grad = if (urgent) listOf(Color(0xFF7C2D12), Color(0xFF9A3412), Color(0xFF451A03)) else listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF0F3D5E))
    val accent = if (urgent) Color(0xFFFCA5A5) else Color(0xFFFBBF24)
    val title = when { isExpired -> "انتهت صلاحية رخصة المدرسة"; isGrace -> "فترة السماح لتجديد الاشتراك"; isTrial -> "الباقة التجريبية الذكية"; else -> "تذكير بتجديد رخصة المنصة" }
    val badge = when { isExpired -> "يتطلب التجديد"; daysRemaining != null -> "متبقي $daysRemaining يوم"; else -> "مفعّلة الآن" }
    val sub = if (expiryDate.isNotBlank()) "سارية حتى $expiryDate • تواصل مع الدعم للترقية الدائمة" else "جميع مزايا منصة مدرستي الذكية متاحة للاستكشاف"
    val progress = ((daysRemaining ?: 14).toFloat() / (if (isGrace) 7f else 14f)).coerceIn(0.08f, 1f)
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(grad)).border(1.dp, accent.copy(0.45f), RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(accent.copy(0.18f)).border(1.dp, accent.copy(0.55f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(if (urgent) Icons.Filled.WarningAmber else Icons.Filled.AutoAwesome, null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(accent.copy(pulse)))
                        Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Surface(shape = RoundedCornerShape(50), color = accent.copy(0.22f), border = BorderStroke(0.8.dp, accent.copy(0.55f))) {
                            Text(badge, Modifier.padding(horizontal = 7.dp, vertical = 1.dp), color = if (urgent) Color.White else Color(0xFFFEF3C7), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(sub, color = Color.White.copy(0.84f), fontSize = 11.sp, maxLines = 1)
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
fun DrawerProMembershipCard(expiryDate: String, isDarkMode: Boolean) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    val tier = gov.accountTier.trim().uppercase()
    if (tier in setOf("TRIAL", "GRACE", "TEMP", "TEMPORARY", "DEMO")) return
    val inf = rememberInfiniteTransition(label = "proGlow")
    val glow by inf.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g")
    val tierTag = when (tier) { "LIFETIME", "PERMANENT", "UNLIMITED" -> "دائم"; "ENTERPRISE", "GOLD", "PREMIUM" -> "ذهبي"; else -> "PRO" }
    val exp = gov.subscriptionExpiryDate.ifBlank { expiryDate }.trim()
    val grad = if (isDarkMode) listOf(Color(0xFF064E3B), Color(0xFF0F2937), Color(0xFF1E293B)) else listOf(Color(0xFF065F46), Color(0xFF064E3B), Color(0xFF0F3D5E))
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(grad)).border(1.dp, Color(0xFFF59E0B).copy(0.55f), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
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
                Text(if (exp.isNotBlank()) "عضوية مؤسسية معتمدة • سارية حتى $exp" else "عضوية مؤسسية معتمدة • كافة المزايا مفعّلة", color = Color(0xFFD1FAE5), fontSize = 10.5.sp, maxLines = 1)
            }
        }
    }
}
