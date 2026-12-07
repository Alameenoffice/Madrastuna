package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.DeveloperPortalBridge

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
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp), contentAlignment = Alignment.Center) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                    Surface(color = EmeraldSoftBg, shape = RoundedCornerShape(50)) { Icon(Icons.Filled.Lock, null, tint = EmeraldPrimary, modifier = Modifier.padding(16.dp).size(36.dp)) }
                    Spacer(Modifier.height(16.dp))
                    Text("قسم ($serviceTitle) غير مفعّل حالياً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldDark, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(if (isOasis) "هذه الواحة مقفلة حالياً ضمن باقة المدرسة. جميع نجومك وتقدّمك محفوظ بأمان وسيعود فور إعادة التفعيل." else "هذه الخدمة غير مفعّلة في باقة المدرسة الحالية. يرجى التواصل مع إدارة المدرسة لإعادة تفعيلها.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { DeveloperPortalBridge.syncInBackground(gov.schoolId) }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary), shape = RoundedCornerShape(14.dp)) { Text("إعادة التحقق", style = MaterialTheme.typography.labelLarge, color = Color.White) }
                        if (onBack != null) OutlinedButton(onClick = onBack, shape = RoundedCornerShape(14.dp)) { Text("رجوع", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary) }
                    }
                }
            }
        }
    }
}

@Composable
fun DeveloperTrialAndGraceBanner() {
    val gov by DeveloperPortalBridge.state.collectAsState()
    val tier = gov.accountTier.uppercase()
    if (tier == "TRIAL" || tier == "GRACE") {
        val isGrace = tier == "GRACE"
        val bg = if (isGrace) Color(0xFFFFF3E0) else Color(0xFFFFF8E1)
        val fg = if (isGrace) Color(0xFFE65100) else Color(0xFF8D6E00)
        val daysText = when {
            isGrace -> "انتهت مدة الاشتراك • فترة سماح (متبقي ${(gov.graceDays + (gov.daysRemaining ?: 0)).coerceAtLeast(0)} أيام)"
            gov.daysRemaining != null -> "باقة تجريبية • متبقي ${gov.daysRemaining!!.coerceAtLeast(0)} يوم"
            else -> "باقة تجريبية مفعّلة للمدرسة"
        }
        Surface(color = bg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
            Text(daysText, color = fg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }
}

@Composable
fun DeveloperGovernanceRootOverlay(content: @Composable () -> Unit) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    val context = LocalContext.current
    var dismissOptionalUpdate by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        content()
        if (gov.maintenanceMode || (gov.schoolId.isNotBlank() && gov.isSchoolBlocked())) {
            val isMaint = gov.maintenanceMode
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f)), contentAlignment = Alignment.Center) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(defaultElevation = 6.dp), modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(28.dp)) {
                            Surface(color = if (isMaint) EmeraldSoftBg else Color(0xFFFFEBEE), shape = RoundedCornerShape(50)) {
                                Icon(if (isMaint) Icons.Filled.Build else Icons.Filled.Lock, null, tint = if (isMaint) EmeraldPrimary else Color(0xFFC62828), modifier = Modifier.padding(16.dp).size(36.dp))
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(if (isMaint) "المنصة في وضع الصيانة" else "تم إيقاف حساب المدرسة مؤقتاً", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (isMaint) EmeraldDark else Color(0xFFB71C1C), textAlign = TextAlign.Center)
                            Spacer(Modifier.height(10.dp))
                            Text(if (isMaint) gov.maintenanceMessage.ifBlank { "نعمل حالياً على تحديث المنصة لتقديم تجربة أفضل." } else gov.suspendReason.ifBlank { "انتهت مدة الاشتراك أو تم إيقاف الحساب من الإدارة المركزية." }, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(22.dp))
                            Button(onClick = { DeveloperPortalBridge.syncInBackground(gov.schoolId) }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary), shape = RoundedCornerShape(14.dp)) { Text(if (isMaint) "إعادة المحاولة" else "إعادة التحقق", style = MaterialTheme.typography.labelLarge, color = Color.White) }
                        }
                    }
                }
            }
        }
        val needsUpdate = (gov.latestVersionCode > BuildConfig.VERSION_CODE || DeveloperPortalBridge.isNewerVersionName(gov.latestVersionName, BuildConfig.VERSION_NAME)) && (gov.forceUpdate || !dismissOptionalUpdate)
        if (needsUpdate && !gov.maintenanceMode) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlertDialog(
                    onDismissRequest = { if (!gov.forceUpdate) dismissOptionalUpdate = true },
                    containerColor = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    icon = { Surface(color = EmeraldSoftBg, shape = RoundedCornerShape(50)) { Icon(Icons.Filled.Refresh, null, tint = EmeraldPrimary, modifier = Modifier.padding(12.dp).size(28.dp)) } },
                    title = { Text(if (gov.latestVersionName.isNotBlank()) "تحديث جديد (${gov.latestVersionName})" else "يتوفر تحديث جديد للتطبيق", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldDark, textAlign = TextAlign.Center) },
                    text = { Text(gov.updateNotes.ifBlank { "يرجى تحديث تطبيق مدرستي الذكية للحصول على أحدث المزايا." }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                    confirmButton = { Button(onClick = { if (gov.updateDownloadUrl.isNotBlank()) runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(gov.updateDownloadUrl))) } }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary), shape = RoundedCornerShape(14.dp)) { Text("تحديث الآن", style = MaterialTheme.typography.labelLarge, color = Color.White) } },
                    dismissButton = if (!gov.forceUpdate) { { TextButton(onClick = { dismissOptionalUpdate = true }) { Text("لاحقاً", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary) } } } else null
                )
            }
        }
    }
}
