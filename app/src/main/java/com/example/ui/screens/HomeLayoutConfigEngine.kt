package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

val HOME_BLOCKS_CATALOG: List<Pair<String, String>> = listOf(
    "stats_presence" to "المتواجدون في المنصة",
    "stats_exec_tools" to "المستشار الذكي ومركز الإدارة",
    "stats_gate_summary" to "موجز الدوام وحركة البوابة اليومية",
    "stats_counters" to "بطاقات الإحصاء والواجبات والأقساط",
    "stats_bus" to "المسار التفاعلي لحركة الخط المدرسي",
    "stats_canteen" to "كاشير ومحفظة الحانوت الذكية",
    "sections_grid" to "الأقسام التعليمية والإدارية",
    "notifications_center" to "مركز الإشعارات الفورية",
    "whats_new_banner" to "بطاقة جديد مدرستي"
)

val HOME_SECTIONS_CATALOG: List<Pair<String, String>> = listOf(
    "MINISTRY_EXECUTIVE_SUITE" to "مركز الإدارة",
    "AI_SCHOOL_ADVISOR" to "المستشار الذكي",
    "GATE_LIVE_MONITOR" to "رصد البوابة الحية",
    "STAFF_ATTENDANCE_ADMIN" to "حضور الكوادر",
    "TEACHING_STAFF" to "الكادر التدريسي",
    "STUDENTS_DIRECTORY" to "سجل وأسماء الطلاب",
    "ATTENDANCE" to "الحضور والغياب",
    "SCHEDULE_HOMEWORK" to "الجدول والواجبات",
    "CURRICULUM_BOOKS" to "المناهج الدراسية",
    "SMART_CURRICULUM_PLAN" to "الخطة الدراسية والمنهج الذكي",
    "EXAMS_GRADES" to "الامتحانات والدرجات",
    "HONOR_ROLL" to "لوحة الشرف",
    "TEACHER_EVALUATION" to "تقييم الكادر التدريسي",
    "TUITION_FEES" to "الأقساط الدراسية",
    "REPORTS_CHAT" to "البلاغات والتواصل",
    "LIVE_AUDIO_BROADCAST" to "البث الصوتي المباشر",
    "CLASSROOM_LIVE_VIDEO" to "بث الفصل المباشر",
    "STUDENT_ACTIVITIES" to "نشاطات الطلبة",
    "EVENTS_NEWS" to "الفعاليات والأخبار",
    "STUDENT_COMPREHENSIVE_ARCHIVE" to "السجل الأكاديمي الشامل",
    "ADMIN_ACCOUNTS" to "إدارة الحسابات",
    "STUDENT_PERSONAL_PROFILE" to "ملف الطالب الشخصي",
    "STAFF_SELF_ATTENDANCE" to "البصمة الذاتية للكادر"
)

data class SchoolHomeLayoutConfig(
    val blockOrder: List<String> = HOME_BLOCKS_CATALOG.map { it.first },
    val hiddenBlocks: Set<String> = emptySet(),
    val sectionOrder: List<String> = HOME_SECTIONS_CATALOG.map { it.first },
    val hiddenSections: Set<String> = emptySet(),
    val updatedAt: Long = 0L
) {
    fun normalized(): SchoolHomeLayoutConfig {
        val defaultBlocks = HOME_BLOCKS_CATALOG.map { it.first }
        val defaultSections = HOME_SECTIONS_CATALOG.map { it.first }
        val mergedBlocks = (blockOrder.filter { it in defaultBlocks } + defaultBlocks).distinct()
        val mergedSections = (sectionOrder.filter { it in defaultSections } + defaultSections).distinct()
        return copy(blockOrder = mergedBlocks, sectionOrder = mergedSections)
    }

    fun toJsonString(): String = JSONObject().apply {
        put("blockOrder", JSONArray(blockOrder))
        put("hiddenBlocks", JSONArray(hiddenBlocks.toList()))
        put("sectionOrder", JSONArray(sectionOrder))
        put("hiddenSections", JSONArray(hiddenSections.toList()))
        put("updatedAt", updatedAt)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): SchoolHomeLayoutConfig {
            if (raw.isNullOrBlank() || raw.trim() == "null") return SchoolHomeLayoutConfig()
            return try {
                val o = JSONObject(raw)
                fun arr(k: String): List<String> {
                    val a = o.optJSONArray(k) ?: return emptyList()
                    return List(a.length()) { a.optString(it) }.filter { it.isNotBlank() }
                }
                SchoolHomeLayoutConfig(
                    blockOrder = arr("blockOrder"),
                    hiddenBlocks = arr("hiddenBlocks").toSet(),
                    sectionOrder = arr("sectionOrder"),
                    hiddenSections = arr("hiddenSections").toSet(),
                    updatedAt = o.optLong("updatedAt", 0L)
                ).normalized()
            } catch (_: Exception) {
                SchoolHomeLayoutConfig()
            }
        }
    }
}

object SchoolHomeLayoutStore {
    private const val PREFS = "school_home_layout_prefs"

    private fun safeId(schoolId: String): String =
        schoolId.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "default_school" }

    private fun endpoint(schoolId: String): String =
        "https://madrasati-app-d51dd-default-rtdb.firebaseio.com/schools/${safeId(schoolId)}/settings/home_layout.json"

    fun loadLocal(context: Context, schoolId: String): SchoolHomeLayoutConfig {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("layout_${safeId(schoolId)}", null)
        return SchoolHomeLayoutConfig.fromJsonString(raw)
    }

    private fun saveLocal(context: Context, schoolId: String, cfg: SchoolHomeLayoutConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("layout_${safeId(schoolId)}", cfg.normalized().toJsonString())
            .apply()
    }

    suspend fun fetchCloud(context: Context, schoolId: String): SchoolHomeLayoutConfig = withContext(Dispatchers.IO) {
        val local = loadLocal(context, schoolId)
        try {
            val conn = (URL(endpoint(schoolId)).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                if (body.isNotBlank() && body.trim() != "null") {
                    val cloud = SchoolHomeLayoutConfig.fromJsonString(body)
                    saveLocal(context, schoolId, cloud)
                    return@withContext cloud
                }
            }
        } catch (_: Exception) {}
        local
    }

    suspend fun saveCloud(context: Context, schoolId: String, cfg: SchoolHomeLayoutConfig): Boolean = withContext(Dispatchers.IO) {
        val stamped = cfg.normalized().copy(updatedAt = System.currentTimeMillis())
        saveLocal(context, schoolId, stamped)
        try {
            val payload = stamped.toJsonString().toByteArray(Charsets.UTF_8)
            val conn = (URL(endpoint(schoolId)).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(payload) }
            conn.responseCode in 200..299
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun SchoolHomeLayoutManagerDialog(
    schoolId: String,
    schoolName: String,
    currentConfig: SchoolHomeLayoutConfig,
    onDismiss: () -> Unit,
    onSaved: (SchoolHomeLayoutConfig) -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bg = if (isDark) Color(0xFF0A1622) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF112233) else Color.White

    var tab by remember { mutableStateOf(0) }
    var blockOrder by remember { mutableStateOf(currentConfig.normalized().blockOrder) }
    var hiddenBlocks by remember { mutableStateOf(currentConfig.hiddenBlocks) }
    var sectionOrder by remember { mutableStateOf(currentConfig.normalized().sectionOrder) }
    var hiddenSections by remember { mutableStateOf(currentConfig.hiddenSections) }
    var saving by remember { mutableStateOf(false) }

    val blockLabels = remember { HOME_BLOCKS_CATALOG.toMap() }
    val sectionLabels = remember { HOME_SECTIONS_CATALOG.toMap() }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .border(1.dp, Color(0xFF0F766E).copy(alpha = 0.25f), RoundedCornerShape(24.dp))
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF065F46), Color(0xFF0F766E))))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Tune, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("تخصيص الشاشة الرئيسية", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text("يُحفظ لمدرسة $schoolName ويُطبّق على جميع مستخدميها", color = Color(0xFFD1FAE5), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { if (!saving) onDismiss() }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("الكتل الرئيسية", "الأقسام الداخلية").forEachIndexed { idx, title ->
                        val sel = tab == idx
                        Surface(
                            color = if (sel) Color(0xFF0F766E) else cardBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                                .border(1.dp, if (sel) Color(0xFF0F766E) else Color(0xFF94A3B8).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .clickable { tab = idx }
                        ) {
                            Text(
                                text = title,
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                val activeList = if (tab == 0) blockOrder else sectionOrder
                val activeHidden = if (tab == 0) hiddenBlocks else hiddenSections
                val activeLabels = if (tab == 0) blockLabels else sectionLabels

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(activeList, key = { _, k -> "${tab}_$k" }) { index, key ->
                        val isHidden = key in activeHidden
                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                                .border(1.dp, if (isHidden) Color(0xFFEF4444).copy(alpha = 0.35f) else Color(0xFF0F766E).copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val m = activeList.toMutableList()
                                                val item = m.removeAt(index)
                                                m.add(index - 1, item)
                                                if (tab == 0) blockOrder = m else sectionOrder = m
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Filled.KeyboardArrowUp, "أعلى", modifier = Modifier.size(20.dp)) }
                                    IconButton(
                                        onClick = {
                                            if (index < activeList.lastIndex) {
                                                val m = activeList.toMutableList()
                                                val item = m.removeAt(index)
                                                m.add(index + 1, item)
                                                if (tab == 0) blockOrder = m else sectionOrder = m
                                            }
                                        },
                                        enabled = index < activeList.lastIndex,
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Filled.KeyboardArrowDown, "أسفل", modifier = Modifier.size(20.dp)) }
                                }
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = activeLabels[key] ?: key,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isHidden) "مخفي عن جميع مستخدمي المدرسة" else "ظاهر بالترتيب رقم ${index + 1}",
                                        fontSize = 10.5.sp,
                                        color = if (isHidden) Color(0xFFDC2626) else Color(0xFF0F766E)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = if (isHidden) activeHidden - key else activeHidden + key
                                        if (tab == 0) hiddenBlocks = updated else hiddenSections = updated
                                    },
                                    modifier = Modifier.size(36.dp).clip(CircleShape)
                                        .background(if (isHidden) Color(0xFFEF4444).copy(alpha = 0.14f) else Color(0xFF10B981).copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (isHidden) "إظهار" else "إخفاء",
                                        tint = if (isHidden) Color(0xFFDC2626) else Color(0xFF059669),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            blockOrder = HOME_BLOCKS_CATALOG.map { it.first }
                            hiddenBlocks = emptySet()
                            sectionOrder = HOME_SECTIONS_CATALOG.map { it.first }
                            hiddenSections = emptySet()
                        },
                        enabled = !saving,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("افتراضي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            saving = true
                            val newCfg = SchoolHomeLayoutConfig(
                                blockOrder = blockOrder,
                                hiddenBlocks = hiddenBlocks,
                                sectionOrder = sectionOrder,
                                hiddenSections = hiddenSections
                            ).normalized()
                            scope.launch {
                                SchoolHomeLayoutStore.saveCloud(ctx, schoolId, newCfg)
                                saving = false
                                onSaved(newCfg)
                                onDismiss()
                            }
                        },
                        enabled = !saving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Check, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (saving) "جارٍ الحفظ..." else "حفظ وتعميم على المدرسة", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}


internal data class HomeSectionGridEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val isFullWidth: Boolean = false,
    val section: com.example.model.AppSection? = null
)

@Composable
internal fun AdminHomeCustomizeFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            kotlinx.coroutines.delay(4200L)
            expanded = false
        }
    }
    Surface(
        onClick = {
            if (!expanded) expanded = true
            else { expanded = false; onClick() }
        },
        shape = RoundedCornerShape(50.dp),
        shadowElevation = 7.dp,
        color = Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F766E))))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (expanded) 14.dp else 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Tune, "تخصيص الرئيسية", tint = Color.White, modifier = Modifier.size(20.dp))
            AnimatedVisibility(visible = expanded) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(7.dp))
                    Text("تخصيص الرئيسية", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
internal fun HomeSectionsOrderedLayout(
    entries: List<HomeSectionGridEntry>,
    renderCard: @Composable (HomeSectionGridEntry, Boolean, Modifier) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        var idx = 0
        var rowCounter = 0
        while (idx < entries.size) {
            val first = entries[idx]
            if (first.isFullWidth) {
                renderCard(first, first.key == "MINISTRY_EXECUTIVE_SUITE", Modifier.fillMaxWidth())
                idx++
            } else {
                val second = entries.getOrNull(idx + 1)?.takeIf { !it.isFullWidth }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    renderCard(first, rowCounter % 2 == 1, Modifier.weight(1f))
                    if (second != null) renderCard(second, (rowCounter + 1) % 2 == 1, Modifier.weight(1f))
                    else Spacer(Modifier.weight(1f))
                }
                rowCounter++
                idx += if (second != null) 2 else 1
            }
        }
    }
}
