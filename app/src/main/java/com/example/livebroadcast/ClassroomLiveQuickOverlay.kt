package com.example.livebroadcast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StaffQuickBroadcastFab(
    hasActiveLive: Boolean,
    onClick: () -> Unit,
    onAudioClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var showChooser by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (expanded) {
            kotlinx.coroutines.delay(4200L)
            expanded = false
        }
    }

    val inf = rememberInfiniteTransition(label = "fab_pulse")
    val pulseScale by inf.animateFloat(
        initialValue = 1f, targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background((if (hasActiveLive) Color(0xFFEF4444) else Color(0xFF10B981)).copy(alpha = 0.24f))
        )
        Surface(
            onClick = {
                if (!expanded) {
                    expanded = true
                } else {
                    expanded = false
                    if (onAudioClick != null) showChooser = true else onClick()
                }
            },
            shape = RoundedCornerShape(50.dp),
            shadowElevation = 8.dp,
            color = Color.Transparent,
            modifier = Modifier
                .shadow(8.dp, RoundedCornerShape(50.dp))
                .clip(RoundedCornerShape(50.dp))
                .background(
                    Brush.horizontalGradient(
                        if (hasActiveLive) listOf(Color(0xFFDC2626), Color(0xFFEF4444))
                        else listOf(Color(0xFF059669), Color(0xFF0EA5E9))
                    )
                )
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (expanded) 14.dp else 13.dp,
                    vertical = 12.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Videocam, contentDescription = "بث مباشر", tint = Color.White, modifier = Modifier.size(21.dp))
                AnimatedVisibility(visible = expanded) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (hasActiveLive) "بث نشط" else "بث مباشر",
                            color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    if (showChooser && onAudioClick != null) {
        BroadcastModeChooserDialog(
            hasActiveLive = hasActiveLive,
            onDismiss = { showChooser = false },
            onChooseVideo = onClick,
            onChooseAudio = onAudioClick
        )
    }
}

@Composable
fun StudentLiveSessionBanner(
    session: ClassroomLiveSession?,
    onJoinClick: (ClassroomLiveSession) -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = session != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        session?.let { s ->
            val inf = rememberInfiniteTransition(label = "live_dot")
            val dotAlpha by inf.animateFloat(
                initialValue = 0.35f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
                label = "dot"
            )
            Card(
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .border(1.dp, Color(0xFF34D399).copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF064E3B), Color(0xFF0C4A6E))))
                    .clickable { onJoinClick(s) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444).copy(alpha = dotAlpha))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "بث مباشر الآن • ${s.subject}",
                            color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "أ. ${s.teacherName} • ${s.gradeClass} (${s.sectionName})",
                            color = Color(0xFFD1FAE5), fontSize = 11.5.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = { onJoinClick(s) },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF10B981)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("انضم", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = { onDismiss(s.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
