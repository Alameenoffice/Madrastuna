package com.example.ui.screens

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

@Composable
fun OnboardingLiveBroadcastStage(size: Dp, isDarkMode: Boolean) {
    val inf = rememberInfiniteTransition(label = "liveHero")
    val pulse by inf.animateFloat(
        0.55f, 1f,
        infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "p"
    )
    val bg = if (isDarkMode) listOf(Color(0xFF0A2033), Color(0xFF064E3B))
    else listOf(Color(0xFF0F2B46), Color(0xFF057A55))
    val shape = RoundedCornerShape(34.dp)
    Box(
        Modifier.size(size).clip(shape).background(Brush.linearGradient(bg))
            .border(1.5.dp, Color(0xFF34D399).copy(0.45f), shape)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.align(Alignment.TopEnd).clip(RoundedCornerShape(50))
                .background(Color(0xFFDC2626))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(pulse)))
            Text("مباشر LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        }
        Box(
            Modifier.size(86.dp).clip(CircleShape).background(Color(0xFF10B981).copy(0.22f * pulse)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Color(0xFF10B981))
                    .border(2.dp, Color.White.copy(0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Videocam, null, tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).clip(RoundedCornerShape(50))
                .background(Color.Black.copy(0.32f))
                .border(1.dp, Color(0xFF6EE7B7).copy(0.5f), RoundedCornerShape(50))
                .padding(horizontal = 11.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Filled.Mic, null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(13.dp))
            Text("بث صفي حي ومشفّر", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun OnboardingGateBiometricStage(size: Dp, isDarkMode: Boolean) {
    val inf = rememberInfiniteTransition(label = "gateHero")
    val glow by inf.animateFloat(
        0.5f, 1f,
        infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "g"
    )
    val bg = if (isDarkMode) listOf(Color(0xFF0C1E35), Color(0xFF134E4A))
    else listOf(Color(0xFF0F2942), Color(0xFF0D6E6E))
    val shape = RoundedCornerShape(34.dp)
    Box(
        Modifier.size(size).clip(shape).background(Brush.linearGradient(bg))
            .border(1.5.dp, Color(0xFF38BDF8).copy(0.45f), shape)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.align(Alignment.TopEnd).clip(RoundedCornerShape(50))
                .background(Color(0xFF0284C7))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Filled.VerifiedUser, null, tint = Color.White, modifier = Modifier.size(12.dp))
            Text("بوابة مدرستي", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(62.dp).clip(CircleShape)
                    .background(Color(0xFF38BDF8).copy(0.22f * glow))
                    .border(1.8.dp, Color(0xFF38BDF8), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Face, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Box(
                Modifier.size(62.dp).clip(CircleShape)
                    .background(Color(0xFF10B981).copy(0.22f * glow))
                    .border(1.8.dp, Color(0xFF34D399), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Fingerprint, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).clip(RoundedCornerShape(50))
                .background(Color.Black.copy(0.32f))
                .border(1.dp, Color(0xFF38BDF8).copy(0.5f), RoundedCornerShape(50))
                .padding(horizontal = 11.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF34D399), modifier = Modifier.size(13.dp))
            Text("حضور بالوجه والإصبع", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}
