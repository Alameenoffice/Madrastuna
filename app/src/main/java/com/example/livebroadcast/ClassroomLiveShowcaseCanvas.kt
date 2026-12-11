package com.example.livebroadcast

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ClassroomLiveShowcaseSceneArt(sceneIndex: Int, progress: Float, ambient: Float) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF081424), Color(0xFF0E293D), Color(0xFF07131F))))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        when (sceneIndex % 3) {
            0 -> LiveClassroomPlayerMockup(progress, ambient)
            1 -> PrivateClassroomSecurityMockup(progress, ambient)
            else -> InstantClassAlertMockup(progress, ambient)
        }
    }
}

@Composable
private fun LiveClassroomPlayerMockup(progress: Float, ambient: Float) {
    val pulse = (0.55f + 0.45f * sin(ambient * 2 * PI)).toFloat()
    val viewers = 34 + (progress * 9).toInt()
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A1929)).border(1.2.dp, Color(0xFF10B981).copy(0.45f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFDC2626)).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(pulse)))
                Text("مباشر LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(0.1f)).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.Visibility, null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(12.dp))
                Text("$viewers مشاهد", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0F3D3E)))).border(1.dp, Color(0xFF34D399).copy(0.35f), RoundedCornerShape(12.dp)).padding(10.dp)) {
            Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("درس الرياضيات • الصف الخامس أ", color = Color(0xFFFEF3C7), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                Text("س² + 2س = 15  ←  شرح السبورة حي", color = Color.White.copy(0.9f), fontSize = 11.sp)
            }
            Row(Modifier.align(Alignment.BottomStart).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(0.38f)).padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Filled.Mic, null, tint = Color(0xFF34D399), modifier = Modifier.size(13.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(5) { i ->
                        val h = (6f + 9f * kotlin.math.abs(sin((ambient * 2 * PI) + i * 0.9))).dp
                        Box(Modifier.width(2.5.dp).height(h).clip(RoundedCornerShape(2.dp)).background(Color(0xFF34D399)))
                    }
                }
                Text("الأستاذ يشرح الآن", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.VolumeUp, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(15.dp))
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(0.15f))) {
                Box(Modifier.fillMaxWidth(0.35f + progress * 0.6f).fillMaxHeight().background(Color(0xFFEF4444)))
            }
            Text("HD", color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            Icon(Icons.Filled.Fullscreen, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun PrivateClassroomSecurityMockup(progress: Float, ambient: Float) {
    val glow = (0.5f + 0.5f * sin(ambient * 2 * PI)).toFloat()
    val rows = listOf(
        Triple("طلبة وأولياء أمور الصف الخامس أ", "دخول مصرح", true),
        Triple("إدارة المدرسة ومعلم المادة", "متابعة مباشرة", true),
        Triple("أي حساب خارج الشعبة أو رابط عام", "محظور تلقائياً", false)
    )
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A1929)).border(1.2.dp, Color(0xFF10B981).copy(0.35f + 0.35f * glow), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(end = 36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF10B981).copy(0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.VerifiedUser, null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                }
                Text("حماية الصف الخامس • أ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF065F46)).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.Lock, null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(11.dp))
                Text("مشفّر", color = Color(0xFFD1FAE5), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
        rows.forEachIndexed { i, (label, tag, allowed) ->
            val tint = if (allowed) Color(0xFF34D399) else Color(0xFFF87171)
            val alpha = if (progress > i * 0.22f) 1f else 0.45f
            Row(
                Modifier.fillMaxWidth().alpha(alpha).clip(RoundedCornerShape(11.dp))
                    .background(if (allowed) Color(0xFF10B981).copy(0.10f) else Color(0xFFEF4444).copy(0.10f))
                    .border(0.8.dp, tint.copy(0.35f), RoundedCornerShape(11.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (allowed) Icons.Filled.CheckCircle else Icons.Filled.Block, null, tint = tint, modifier = Modifier.size(15.dp))
                    Text(label, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(tag, color = tint, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun InstantClassAlertMockup(progress: Float, ambient: Float) {
    val slide = (progress * 3.5f).coerceIn(0f, 1f)
    val pulse = (0.55f + 0.45f * sin(ambient * 2 * PI)).toFloat()
    val btnScale = (1f + 0.04f * sin(ambient * 2 * PI)).toFloat()
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A1929)).border(1.2.dp, Color(0xFF38BDF8).copy(0.45f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("شاشة الطالب وولي الأمر", color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF10B981)))
                Text("متصل الآن", color = Color(0xFF6EE7B7), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            Modifier.fillMaxWidth().offset(y = (-12f * (1f - slide)).dp).alpha(0.35f + 0.65f * slide)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF0C4A6E))))
                .border(1.dp, Color(0xFF38BDF8).copy(0.55f), RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFDC2626).copy(0.25f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.NotificationsActive, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFEF4444).copy(pulse)))
                        Text("مباشر الآن • بدأت حصة الرياضيات", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("الصف الخامس أ • الأستاذ يبث من قاعة الصف", color = Color(0xFFE0F2FE), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(
                    Modifier.scale(btnScale).clip(RoundedCornerShape(50)).background(Color(0xFF38BDF8))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color(0xFF082F49), modifier = Modifier.size(14.dp))
                    Text("انضمام الآن", color = Color(0xFF082F49), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Row(Modifier.fillMaxWidth().alpha(0.35f).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(0.06f)).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("الجدول اليومي", color = Color.White, fontSize = 10.sp)
            Text("الحضور والغياب", color = Color.White, fontSize = 10.sp)
            Text("الواجبات", color = Color.White, fontSize = 10.sp)
        }
    }
}
