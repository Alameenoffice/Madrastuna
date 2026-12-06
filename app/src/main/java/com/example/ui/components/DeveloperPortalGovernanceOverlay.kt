package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.DeveloperPortalBridge

@Composable
fun isDeveloperServiceLockedNow(serviceKey: String): Boolean {
    val gov by DeveloperPortalBridge.state.collectAsState()
    return gov.isServiceLocked(serviceKey)
}

@Composable
fun DeveloperServiceLockedScreen(
    serviceTitle: String,
    isOasis: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    if (onBack != null) BackHandler(enabled = true) { onBack() }

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF7FAF8)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(24.dp)
            ) {
                Surface(color = Color(0xFFFFF3E0), shape = RoundedCornerShape(50)) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color(0xFFE65100),
                        modifier = Modifier.padding(16.dp).size(36.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "قسم ($serviceTitle) غير مفعّل حالياً",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F5132),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isOasis) {
                        "هذه الواحة مقفلة حالياً ضمن باقة المدرسة. لا تقلق: جميع نجومك وتقدّمك محفوظ بأمان وسيعود كما كان فور إعادة التفعيل."
                    } else {
                        "هذه الخدمة غير مفعّلة في باقة المدرسة الحالية. يرجى التواصل مع إدارة المدرسة لإعادة تفعيلها."
                    },
                    fontSize = 14.sp,
                    color = Color(0xFF555555),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { DeveloperPortalBridge.syncInBackground(gov.schoolId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F5132))
                    ) { Text("إعادة التحقق") }
                    if (onBack != null) {
                        OutlinedButton(onClick = onBack) { Text("رجوع", color = Color(0xFF0F5132)) }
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
            isGrace -> "انتهت مدة الاشتراك • فترة سماح (متبقي ${(gov.graceDays + (gov.daysRemaining ?: 0)).coerceAtLeast(0)} أيام) — يرجى التجديد لتفادي التوقف"
            gov.daysRemaining != null -> "باقة تجريبية • متبقي ${gov.daysRemaining!!.coerceAtLeast(0)} يوم"
            else -> "باقة تجريبية مفعّلة للمدرسة"
        }
        Surface(
            color = bg,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(daysText, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }

    gov.broadcasts.filter { it.id !in gov.dismissedBroadcastIds }.forEach { bc ->
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(bc.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF1B5E20))
                    if (bc.message.isNotBlank()) Text(bc.message, fontSize = 12.sp, color = Color(0xFF2E7D32))
                }
                TextButton(onClick = { DeveloperPortalBridge.dismissBroadcast(bc.id) }) {
                    Text("إغلاق", color = Color(0xFF1B5E20), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun DeveloperGovernanceRootOverlay(content: @Composable () -> Unit) {
    val gov by DeveloperPortalBridge.state.collectAsState()
    val context = LocalContext.current
    var dismissOptionalUpdate by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        content()

        if (gov.maintenanceMode) {
            Box(Modifier.fillMaxSize().background(Color(0xF5FFFFFF)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
                    Text("المنصة في وضع الصيانة", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F5132))
                    Spacer(Modifier.height(12.dp))
                    Text(gov.maintenanceMessage.ifBlank { "نعمل حالياً على تحديث المنصة لتقديم تجربة أفضل. يرجى المحاولة بعد قليل." }, fontSize = 15.sp, textAlign = TextAlign.Center, color = Color(0xFF424242))
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { DeveloperPortalBridge.syncInBackground(gov.schoolId) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F5132))) {
                        Text("إعادة المحاولة")
                    }
                }
            }
        } else if (gov.schoolId.isNotBlank() && gov.isSchoolBlocked()) {
            Box(Modifier.fillMaxSize().background(Color(0xF5FFFFFF)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
                    Text("تم إيقاف حساب المدرسة مؤقتاً", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB71C1C))
                    Spacer(Modifier.height(12.dp))
                    Text(gov.suspendReason.ifBlank { "انتهت مدة الاشتراك أو تم إيقاف الحساب من قِبل الإدارة المركزية. يرجى التواصل مع الإدارة لإعادة التفعيل." }, fontSize = 15.sp, textAlign = TextAlign.Center, color = Color(0xFF424242))
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { DeveloperPortalBridge.syncInBackground(gov.schoolId) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F5132))) {
                        Text("إعادة التحقق")
                    }
                }
            }
        }

        val needsUpdate = (gov.latestVersionCode > BuildConfig.VERSION_CODE || DeveloperPortalBridge.isNewerVersionName(gov.latestVersionName, BuildConfig.VERSION_NAME)) && (gov.forceUpdate || !dismissOptionalUpdate)
        if (needsUpdate && !gov.maintenanceMode) {
            AlertDialog(
                onDismissRequest = { if (!gov.forceUpdate) dismissOptionalUpdate = true },
                title = { Text("يتوفر تحديث جديد للتطبيق", fontWeight = FontWeight.Bold) },
                text = { Text(gov.updateNotes.ifBlank { "يرجى تحديث تطبيق مدرستي الذكية للحصول على أحدث المزايا والتحسينات." }) },
                confirmButton = {
                    Button(onClick = {
                        if (gov.updateDownloadUrl.isNotBlank()) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(gov.updateDownloadUrl))) }
                        }
                    }) { Text("تحديث الآن") }
                },
                dismissButton = if (!gov.forceUpdate) { { TextButton(onClick = { dismissOptionalUpdate = true }) { Text("لاحقاً") } } } else null
            )
        }
    }
}
