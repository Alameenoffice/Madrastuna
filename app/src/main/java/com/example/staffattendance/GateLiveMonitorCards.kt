package com.example.staffattendance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun GateLiveHeaderCard(snapshot: GateLiveSnapshot?, liveClock: String, onRefresh: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0F766E), Color(0xFF0369A1))))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(if (snapshot?.isHolidayOrClosed == true) Color(0xFFFBBF24) else Color(0xFF34D399)))
                        Spacer(Modifier.width(7.dp))
                        Text("رصد البوابة الحية", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(snapshot?.phaseSubtitle ?: "جارٍ الاتصال الفوري بالبوابة...", color = Color(0xFFD1FAE5), fontSize = 12.sp)
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                    Icon(Icons.Default.Refresh, "تحديث", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.22f)).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("دوام ${snapshot?.shiftTypeLabel ?: "صباحي"} • ${snapshot?.shiftStart ?: "08:00"} - ${snapshot?.shiftEnd ?: "12:30"}", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(liveClock, color = Color(0xFF6EE7B7), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
internal fun GateArrivalBanner(bannerText: String?, onDismiss: () -> Unit) {
    AnimatedVisibility(visible = bannerText != null) {
        Surface(color = Color(0xFF065F46), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(bannerText.orEmpty(), color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Close, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
internal fun GateStatFilterChip(title: String, count: Int, accent: Color, selected: Boolean, isDark: Boolean, onClick: () -> Unit) {
    Surface(
        color = when { selected -> accent; isDark -> Color(0xFF0E1D2A); else -> Color.White },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.border(1.dp, if (selected) accent else accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp)).clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count.toString(), color = if (selected) Color.White else accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(title, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun GateEmptyListCard(cardBg: Color, borderCol: Color) {
    Surface(color = cardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().border(1.dp, borderCol, RoundedCornerShape(18.dp))) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.FactCheck, null, tint = Color(0xFF0F766E), modifier = Modifier.size(32.dp))
            Text("لا توجد أسماء مطابقة للفلتر الحالي", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
        }
    }
}

@Composable
internal fun GateLivePersonCard(person: GateLivePersonRow, cardBg: Color, borderCol: Color) {
    val (badgeBg, badgeFg) = when (person.status) {
        GatePersonStatus.PRESENT -> Color(0xFF10B981).copy(alpha = 0.16f) to Color(0xFF059669)
        GatePersonStatus.LATE -> Color(0xFFF59E0B).copy(alpha = 0.18f) to Color(0xFFD97706)
        GatePersonStatus.CHECKED_OUT -> Color(0xFF8B5CF6).copy(alpha = 0.16f) to Color(0xFF7C3AED)
        GatePersonStatus.ABSENT -> Color(0xFFEF4444).copy(alpha = 0.16f) to Color(0xFFDC2626)
        GatePersonStatus.EXCUSED -> Color(0xFF0284C7).copy(alpha = 0.16f) to Color(0xFF0369A1)
        GatePersonStatus.PENDING -> Color(0xFF64748B).copy(alpha = 0.15f) to Color(0xFF475569)
    }
    Surface(color = cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, borderCol, RoundedCornerShape(16.dp))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(if (person.isStudent) Color(0xFF0284C7).copy(alpha = 0.14f) else Color(0xFF0F766E).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(if (person.isStudent) Icons.Default.School else Icons.Default.Badge, null, tint = if (person.isStudent) Color(0xFF0284C7) else Color(0xFF0F766E), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(person.fullName, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (person.isStudent) "طالب • ${person.subtitle}" else "كادر • ${person.subtitle}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (person.checkInTime.isNotBlank() || person.checkOutTime.isNotBlank()) {
                    val t = buildString {
                        if (person.checkInTime.isNotBlank()) append("دخول: ${person.checkInTime}")
                        if (person.checkOutTime.isNotBlank()) { if (isNotEmpty()) append("  •  "); append("انصراف: ${person.checkOutTime}") }
                    }
                    Text(t, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F766E))
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(color = badgeBg, shape = RoundedCornerShape(50.dp)) {
                Text(person.status.label, color = badgeFg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
    }
}
