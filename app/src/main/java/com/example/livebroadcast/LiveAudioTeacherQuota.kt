package com.example.livebroadcast

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import com.example.model.*
import com.example.util.InputSanitizer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONObject
import java.net.*
import java.text.SimpleDateFormat
import java.util.*

data class TeacherBroadcastQuotaConfig(
    val enabled: Boolean = false,
    val defaultDailyMinutes: Int = 30,
    val customTeacherMinutes: Map<String, Int> = emptyMap(),
    val updatedAt: Long = 0L
) {
    fun allowedMinutesForTeacher(teacherId: String): Int =
        if (!enabled) 0 else (customTeacherMinutes[teacherId] ?: defaultDailyMinutes).coerceIn(0, 480)
    fun toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled); put("defaultDailyMinutes", defaultDailyMinutes.coerceIn(5, 480)); put("updatedAt", updatedAt)
        val m = JSONObject(); customTeacherMinutes.forEach { (k, v) -> if (k.isNotBlank()) m.put(k, v.coerceIn(0, 480)) }
        put("customTeacherMinutes", m)
    }
    companion object {
        fun fromJson(o: JSONObject?): TeacherBroadcastQuotaConfig {
            if (o == null) return TeacherBroadcastQuotaConfig()
            val map = mutableMapOf<String, Int>()
            o.optJSONObject("customTeacherMinutes")?.let { m -> m.keys().forEach { k -> map[k] = m.optInt(k, 30).coerceIn(0, 480) } }
            return TeacherBroadcastQuotaConfig(o.optBoolean("enabled", false), o.optInt("defaultDailyMinutes", 30).coerceIn(5, 480), map, o.optLong("updatedAt", 0L))
        }
    }
}

object LiveAudioQuotaStore {
    private const val RTDB = "https://madrasati-app-d51dd-default-rtdb.firebaseio.com"
    private const val PREF = "madrasati_live_audio_quota_prefs"
    private val _quotaConfig = MutableStateFlow(TeacherBroadcastQuotaConfig())
    val quotaConfig: StateFlow<TeacherBroadcastQuotaConfig> = _quotaConfig.asStateFlow()
    private fun todayIso(ms: Long = System.currentTimeMillis()) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))

    suspend fun fetchQuota(context: Context, rawSchoolId: String): TeacherBroadcastQuotaConfig = withContext(Dispatchers.IO) {
        val sid = InputSanitizer.sanitizeSchoolId(rawSchoolId)
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        p.getString("q_$sid", null)?.let { runCatching { _quotaConfig.value = TeacherBroadcastQuotaConfig.fromJson(JSONObject(it)) } }
        val raw = runCatching { (URL("$RTDB/schools/$sid/live_audio_quota.json").let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).run { connectTimeout = 7000; readTimeout = 7000; if (responseCode in 200..299) inputStream.bufferedReader().readText() else null } }.getOrNull()
        if (!raw.isNullOrBlank() && raw.trim() != "null") runCatching { TeacherBroadcastQuotaConfig.fromJson(JSONObject(raw)) }.getOrNull()?.let { _quotaConfig.value = it; p.edit().putString("q_$sid", it.toJson().toString()).apply() }
        _quotaConfig.value
    }

    suspend fun saveQuota(context: Context, rawSchoolId: String, cfg: TeacherBroadcastQuotaConfig): Boolean = withContext(Dispatchers.IO) {
        val sid = InputSanitizer.sanitizeSchoolId(rawSchoolId); val fresh = cfg.copy(updatedAt = System.currentTimeMillis()); val body = fresh.toJson().toString()
        _quotaConfig.value = fresh; context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("q_$sid", body).apply()
        runCatching { val c = (URL("$RTDB/schools/$sid/live_audio_quota.json").let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply { requestMethod = "PUT"; doOutput = true; connectTimeout = 8000; readTimeout = 8000; setRequestProperty("Content-Type", "application/json; charset=UTF-8") }; c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }; c.responseCode in 200..299 }.getOrDefault(false)
    }

    fun computeTodayUsedSeconds(rooms: List<LiveAudioRoom>, teacherId: String, nowMs: Long = System.currentTimeMillis()): Long {
        if (teacherId.isBlank()) return 0L; val t = todayIso(nowMs)
        return rooms.filter { it.hostId == teacherId && todayIso(it.effectiveStartedAt) == t }.sumOf { r -> val e = if (r.isLive) nowMs else r.endedAt; if (e > r.effectiveStartedAt) (e - r.effectiveStartedAt) / 1000L else 0L }
    }
    fun remainingSecondsForTeacher(cfg: TeacherBroadcastQuotaConfig, rooms: List<LiveAudioRoom>, user: UserAccount?, nowMs: Long = System.currentTimeMillis()): Long? {
        if (user == null || user.role != UserRole.TEACHER || !cfg.enabled) return null
        return (cfg.allowedMinutesForTeacher(user.id).toLong() * 60L - computeTodayUsedSeconds(rooms, user.id, nowMs)).coerceAtLeast(0L)
    }
    fun formatMmSs(sec: Long): String { val s = sec.coerceAtLeast(0L); return String.format(Locale.US, "%02d:%02d", s / 60L, s % 60L) }
}

@Composable
fun TeacherDailyQuotaBannerCard(cfg: TeacherBroadcastQuotaConfig, rooms: List<LiveAudioRoom>, currentUser: UserAccount?, onOpenAdminSettings: () -> Unit) {
    if (currentUser == null) return
    val cs = MaterialTheme.colorScheme
    if (currentUser.role == UserRole.ADMIN) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(0.55f)), border = BorderStroke(1.dp, cs.primary.copy(0.25f))) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Timer, null, tint = cs.primary, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("الوقت اليومي لبث الأساتذة", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = cs.onSurface)
                    Text(if (cfg.enabled) "مفعّل • الافتراضي ${cfg.defaultDailyMinutes} دقيقة (${cfg.customTeacherMinutes.size} تخصيص)" else "غير مقيّد حالياً — اضغط لضبط الحد اليومي لكل أستاذ", fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 2)
                }
                Button(onClick = onOpenAdminSettings, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp), modifier = Modifier.height(34.dp)) {
                    Text("ضبط الأوقات", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
        return
    }
    if (currentUser.role != UserRole.TEACHER || !cfg.enabled) return
    val allowedMin = cfg.allowedMinutesForTeacher(currentUser.id)
    val remSec = LiveAudioQuotaStore.remainingSecondsForTeacher(cfg, rooms, currentUser) ?: return
    val usedMin = (LiveAudioQuotaStore.computeTodayUsedSeconds(rooms, currentUser.id) / 60L).toInt()
    val ratio = if (allowedMin > 0) (remSec.toFloat() / (allowedMin * 60f)).coerceIn(0f, 1f) else 0f
    val col = when { remSec <= 0L -> Color(0xFFDC2626); remSec <= 300L -> Color(0xFFD97706); else -> Color(0xFF059669) }
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = col.copy(0.10f)), border = BorderStroke(1.dp, col.copy(0.35f))) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Timer, null, tint = col, modifier = Modifier.size(18.dp))
                    Text("رصيد البث الصوتي اليومي", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = cs.onSurface)
                }
                Surface(shape = RoundedCornerShape(50), color = col.copy(0.18f)) {
                    Text(if (remSec <= 0L) "نفد الرصيد" else "متبقي ${LiveAudioQuotaStore.formatMmSs(remSec)}", Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = col, maxLines = 1, softWrap = false)
                }
            }
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(col.copy(0.18f))) { Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().clip(RoundedCornerShape(50)).background(col)) }
            Text("المسموح اليوم: $allowedMin دقيقة • المستهلك: $usedMin دقيقة (ينتهي البث تلقائياً عند نفاد الوقت)", fontSize = 10.5.sp, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
fun TeacherBroadcastQuotaSettingsDialog(schoolId: String, accounts: List<UserAccount>, rooms: List<LiveAudioRoom>, currentConfig: TeacherBroadcastQuotaConfig, onDismiss: () -> Unit, onSaved: (String, Boolean) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val cs = MaterialTheme.colorScheme
    var enabled by remember(currentConfig) { mutableStateOf(currentConfig.enabled) }
    var defMin by remember(currentConfig) { mutableIntStateOf(currentConfig.defaultDailyMinutes.coerceIn(5, 480)) }
    val custom = remember(currentConfig) { mutableStateMapOf<String, Int>().apply { putAll(currentConfig.customTeacherMinutes) } }
    var saving by remember { mutableStateOf(false) }
    val teachers = remember(accounts) { accounts.filter { it.role == UserRole.TEACHER }.sortedBy { it.fullName } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth().heightIn(max = 640.dp).padding(16.dp), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = cs.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ضبط الوقت اليومي لبث الأساتذة", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = cs.onSurface)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.Close, null, modifier = Modifier.size(18.dp)) }
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cs.surfaceVariant.copy(0.6f)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("تفعيل الحد اليومي للأساتذة", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = cs.onSurface)
                        Text("ينتهي البث تلقائياً فور استنفاد وقت الأستاذ", fontSize = 10.5.sp, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (enabled) {
                    Text("الوقت اليومي الافتراضي لكل أستاذ (بالدقائق)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = cs.onSurface)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60, 90, 120).forEach { m ->
                            val sel = defMin == m
                            Surface(onClick = { defMin = m }, shape = RoundedCornerShape(50), color = if (sel) cs.primary else cs.surfaceVariant) {
                                Text("$m د", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else cs.onSurface, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    Text("تخصيص وقت محدد لكل أستاذ (${teachers.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = cs.onSurface)
                    Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (teachers.isEmpty()) Text("لا توجد حسابات أساتذة مسجّلة حالياً.", fontSize = 11.5.sp, color = cs.onSurfaceVariant)
                        teachers.forEach { t ->
                            val mins = custom[t.id] ?: defMin
                            val isCustom = custom.containsKey(t.id)
                            val used = (LiveAudioQuotaStore.computeTodayUsedSeconds(rooms, t.id) / 60L).toInt()
                            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), color = cs.surfaceVariant.copy(0.45f), border = BorderStroke(0.8.dp, if (isCustom) cs.primary.copy(0.45f) else cs.outline.copy(0.18f))) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(t.fullName.ifBlank { t.username }, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("استهلك اليوم: $used د" + if (isCustom) " • مخصّص" else " • افتراضي", fontSize = 10.sp, color = cs.onSurfaceVariant)
                                    }
                                    Surface(onClick = { custom[t.id] = (mins - 5).coerceAtLeast(0) }, shape = CircleShape, color = cs.surface) { Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { Text("-", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) } }
                                    Text(if (mins == 0) "موقوف" else "$mins د", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, color = if (mins == 0) Color(0xFFDC2626) else cs.primary, maxLines = 1, softWrap = false)
                                    Surface(onClick = { custom[t.id] = (mins + 5).coerceAtMost(480) }, shape = CircleShape, color = cs.surface) { Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { Text("+", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) } }
                                    if (isCustom) TextButton(onClick = { custom.remove(t.id) }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("افتراضي", fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                }
                Button(onClick = {
                    if (saving) return@Button; saving = true
                    scope.launch {
                        val ok = LiveAudioQuotaStore.saveQuota(ctx, schoolId, TeacherBroadcastQuotaConfig(enabled, defMin, custom.toMap()))
                        saving = false; onSaved(if (ok) "تم حفظ إعدادات الوقت اليومي للأساتذة سحابياً" else "تم الحفظ محلياً — تعذر الاتصال بالسحابة", ok)
                    }
                }, enabled = !saving, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(if (saving) "جارٍ الحفظ..." else "حفظ إعدادات الوقت اليومي", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
