package com.example.livebroadcast

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.UserAccount

internal val PRESET_LESSON_MINUTES = listOf(15, 30, 45, 60, 90, 0)

internal fun formatLessonDuration(minutes: Int): String =
    if (minutes <= 0) "مفتوح" else "$minutes دقيقة"

@Composable
fun ExecutiveLiveAdminCard(
    config: ClassroomYouTubeConfig,
    serviceReady: Boolean,
    activeLiveCount: Int,
    totalTeachersCount: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenControlPanel: () -> Unit
) {
    val authText = if (config.restrictToAllowedTeachers) {
        "${config.allowedTeacherIds.size} من $totalTeachersCount"
    } else "الجميع"
    val customCount = config.teacherLessonDurations.size

    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFF34D399).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF071422), Color(0xFF0D2538), Color(0xFF0A3336)))
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF0EA5E9)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("مركز قيادة البث المدرسي", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier.size(8.dp).clip(CircleShape)
                                .background(if (serviceReady && config.isEnabled) Color(0xFF34D399) else Color(0xFFF59E0B))
                        )
                        Text(
                            text = when {
                                !serviceReady -> "بانتظار الجاهزية السحابية"
                                !config.isEnabled -> "متوقف مؤقتاً من الإدارة"
                                activeLiveCount > 0 -> "الخدمة نشطة • $activeLiveCount بث مباشر"
                                else -> "جاهز للبث • إغلاق تلقائي بالوقت"
                            },
                            color = Color(0xFFCBD5E1), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = config.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF10B981),
                        uncheckedThumbColor = Color(0xFF94A3B8),
                        uncheckedTrackColor = Color(0xFF1E293B)
                    )
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminMetricTile("مدة الحصة", formatLessonDuration(config.defaultLessonDurationMinutes), Color(0xFF34D399), Modifier.weight(1f))
                AdminMetricTile("المخوّلون", authText, Color(0xFF38BDF8), Modifier.weight(1f))
                AdminMetricTile("مدد خاصة", if (customCount == 0) "افتراضي" else "$customCount أستاذ", Color(0xFFFBBF24), Modifier.weight(1f))
            }

            Surface(
                onClick = onOpenControlPanel,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF059669), Color(0xFF0284C7))))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إدارة صلاحيات ومدد الدروس", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun AdminMetricTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 10.5.sp, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ExecutivePermissionsAndDurationsDialog(
    teachers: List<UserAccount>,
    config: ClassroomYouTubeConfig,
    onDismiss: () -> Unit,
    onSave: (ClassroomYouTubeConfig) -> Unit
) {
    var restrict by remember(config) { mutableStateOf(config.restrictToAllowedTeachers) }
    var defaultDuration by remember(config) { mutableIntStateOf(config.defaultLessonDurationMinutes.coerceIn(0, 180)) }
    val selectedIds = remember(config) { mutableStateListOf<String>().apply { addAll(config.allowedTeacherIds) } }
    val customDurations = remember(config) { mutableStateMapOf<String, Int>().apply { putAll(config.teacherLessonDurations) } }
    var searchQuery by remember { mutableStateOf("") }

    val filteredTeachers = remember(teachers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) teachers else teachers.filter { it.fullName.contains(q, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f)
                .border(1.2.dp, Color(0xFF34D399).copy(alpha = 0.45f), RoundedCornerShape(26.dp)),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF071320))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0B253A), Color(0xFF0A3A36))))
                        .padding(horizontal = 18.dp, vertical = 15.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp).clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("صلاحيات ومدد الدروس", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text("عدّاد تلقائي يُغلق البث فور انتهاء وقت الدرس", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFCBD5E1))
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Default Lesson Duration Card
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("المدة الافتراضية لكل درس", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                Surface(color = Color(0xFF10B981).copy(alpha = 0.2f), shape = RoundedCornerShape(50.dp)) {
                                    Text(
                                        formatLessonDuration(defaultDuration),
                                        color = Color(0xFF34D399), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PRESET_LESSON_MINUTES) { mins ->
                                    val selected = defaultDuration == mins
                                    Surface(
                                        onClick = { defaultDuration = mins },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) Color(0xFF059669) else Color(0xFF0F2233),
                                        modifier = Modifier.border(
                                            1.dp,
                                            if (selected) Color(0xFF34D399) else Color.White.copy(alpha = 0.12f),
                                            RoundedCornerShape(12.dp)
                                        )
                                    ) {
                                        Text(
                                            text = formatLessonDuration(mins),
                                            color = if (selected) Color.White else Color(0xFFCBD5E1),
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Restrict Teachers Card
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("حصر البث بأساتذة مخوّلين فقط", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    if (restrict) "مفعّل • يسمح للمحددين أدناه فقط" else "متاح لجميع كادر المدرسة",
                                    color = Color(0xFF94A3B8), fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = restrict,
                                onCheckedChange = { restrict = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF10B981))
                            )
                        }
                    }

                    // Search Bar
                    if (teachers.size > 3) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("ابحث عن اسم الأستاذ...", color = Color(0xFF64748B), fontSize = 12.5.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF94A3B8)) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF34D399),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    items(filteredTeachers, key = { it.id }) { t ->
                        val isAllowed = !restrict || selectedIds.contains(t.id)
                        val customMin = customDurations[t.id]
                        val effectiveMin = customMin ?: defaultDuration
                        var expanded by remember(t.id) { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isAllowed) Color(0xFF0E2133) else Color(0xFF0B1623))
                                .border(
                                    1.dp,
                                    if (customMin != null) Color(0xFFFBBF24).copy(alpha = 0.45f)
                                    else if (isAllowed) Color(0xFF34D399).copy(alpha = 0.30f)
                                    else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (restrict) {
                                    Checkbox(
                                        checked = selectedIds.contains(t.id),
                                        onCheckedChange = { ck ->
                                            if (ck) { if (!selectedIds.contains(t.id)) selectedIds.add(t.id) }
                                            else selectedIds.remove(t.id)
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Color(0xFF10B981),
                                            uncheckedColor = Color(0xFF64748B),
                                            checkmarkColor = Color.White
                                        )
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp).clip(CircleShape)
                                            .background(Color(0xFF0EA5E9).copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = t.fullName.trim().take(1).ifBlank { "أ" },
                                            color = Color(0xFF38BDF8), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t.fullName,
                                        color = if (isAllowed) Color.White else Color(0xFF94A3B8),
                                        fontWeight = FontWeight.Bold, fontSize = 13.5.sp,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = when {
                                            !isAllowed -> "غير مخوّل بالبث حالياً"
                                            customMin != null -> "مدة مخصصة: ${formatLessonDuration(customMin)}"
                                            else -> "المدة الافتراضية: ${formatLessonDuration(effectiveMin)}"
                                        },
                                        color = if (customMin != null && isAllowed) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }

                                if (isAllowed) {
                                    Surface(
                                        onClick = { expanded = !expanded },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.08f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("تخصيص", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Icon(
                                                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (expanded && isAllowed) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        val isDef = customMin == null
                                        Surface(
                                            onClick = { customDurations.remove(t.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isDef) Color(0xFF0284C7) else Color(0xFF071320),
                                            modifier = Modifier.border(
                                                1.dp,
                                                if (isDef) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.12f),
                                                RoundedCornerShape(10.dp)
                                            )
                                        ) {
                                            Text(
                                                "افتراضي", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    items(PRESET_LESSON_MINUTES) { mins ->
                                        val isChosen = customMin == mins
                                        Surface(
                                            onClick = { customDurations[t.id] = mins },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isChosen) Color(0xFFD97706) else Color(0xFF071320),
                                            modifier = Modifier.border(
                                                1.dp,
                                                if (isChosen) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.12f),
                                                RoundedCornerShape(10.dp)
                                            )
                                        ) {
                                            Text(
                                                formatLessonDuration(mins),
                                                color = if (isChosen) Color.White else Color(0xFFCBD5E1),
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A1929))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.36f).height(46.dp)
                    ) {
                        Text("إلغاء", color = Color(0xFFCBD5E1), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onSave(
                                config.copy(
                                    restrictToAllowedTeachers = restrict,
                                    allowedTeacherIds = selectedIds.toList(),
                                    defaultLessonDurationMinutes = defaultDuration,
                                    teacherLessonDurations = customDurations.toMap()
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        modifier = Modifier.weight(0.64f).height(46.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ الإعدادات", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
