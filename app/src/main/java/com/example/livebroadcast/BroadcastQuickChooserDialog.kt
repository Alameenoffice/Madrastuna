package com.example.livebroadcast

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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun BroadcastModeChooserDialog(
    hasActiveLive: Boolean,
    onDismiss: () -> Unit,
    onChooseVideo: () -> Unit,
    onChooseAudio: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bg = if (isDark) Color(0xFF0B1926) else Color.White
    val border = if (isDark) Color(0xFF1E3A5F) else Color(0xFF0F766E).copy(alpha = 0.18f)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(26.dp),
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth().border(1.dp, border, RoundedCornerShape(26.dp))
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF0284C7)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Sensors, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (hasActiveLive) "استوديو البث النشط" else "انطلق على الهواء مباشرة",
                            fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "اختر تجربة البث الأنسب الآن",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                    }
                }

                BroadcastOptionCard(
                    title = "بث مرئي تفاعلي للفصل",
                    subtitle = "افتح كاميرا الصف ببث حي ومشفّر لمتابعة الدرس مع الطلبة وأولياء الأمور",
                    badge = "فيديو مباشر",
                    icon = Icons.Default.Videocam,
                    grad = listOf(Color(0xFF065F46), Color(0xFF0284C7)),
                    onClick = { onDismiss(); onChooseVideo() }
                )

                BroadcastOptionCard(
                    title = "غرفة بث صوتي مباشر",
                    subtitle = "اجتماع أو توجيه صوتي فوري وواضح للكادر أو أولياء الأمور دون الحاجة للكاميرا",
                    badge = "صوت نقي",
                    icon = Icons.Default.GraphicEq,
                    grad = listOf(Color(0xFF0F766E), Color(0xFF7C3AED)),
                    onClick = { onDismiss(); onChooseAudio() }
                )
            }
        }
    }
}

@Composable
private fun BroadcastOptionCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    grad: List<Color>,
    onClick: () -> Unit
) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(grad))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = badge,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(subtitle, color = Color.White.copy(alpha = 0.88f), fontSize = 11.5.sp, lineHeight = 16.sp)
            }
            Icon(Icons.Default.ChevronLeft, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
        }
    }
}
