package com.example.livebroadcast

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

private const val SHOWCASE_PREFS = "classroom_live_showcase_prefs"

fun hasSeenClassroomLiveShowcase(context: Context, userId: String): Boolean {
    if (userId.isBlank()) return true
    return context.getSharedPreferences(SHOWCASE_PREFS, Context.MODE_PRIVATE)
        .getBoolean("seen_v1_$userId", false)
}

fun markClassroomLiveShowcaseSeen(context: Context, userId: String) {
    if (userId.isBlank()) return
    context.getSharedPreferences(SHOWCASE_PREFS, Context.MODE_PRIVATE)
        .edit().putBoolean("seen_v1_$userId", true).apply()
}

private data class ShowcaseSlide(val badge: String, val title: String, val desc: String)

private val showcaseSlides = listOf(
    ShowcaseSlide(
        "الفصل الذكي المباشر",
        "حصصك الدراسية.. صوت وصورة حية",
        "بث مباشر فائق النقاء ينقل الشرح والسبورة من قاعة الصف مباشرة إلى شاشة الطالب وولي الأمر."
    ),
    ShowcaseSlide(
        "خصوصية وأمان تام",
        "حصري لصف وشعبة الطالب فقط",
        "كل بث مشفر ومحصور تلقائياً بصف وشعبة الدرس داخل مدرستك؛ لا يظهر للعامة ولا يدخله أي غريب."
    ),
    ShowcaseSlide(
        "تفاعل فوري بلمسة واحدة",
        "تنبيه حي لحظة بدء الحصة",
        "فور بدء الأستاذ للدرس، ينزلق شريط تفاعلي مباشر يتيح للطالب وولي الأمر الانضمام بضغطة واحدة."
    )
)

@Composable
fun ClassroomLiveShowcaseDialog(
    onDismiss: () -> Unit,
    onExploreHub: () -> Unit
) {
    var sceneIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var sceneProgress by remember { mutableFloatStateOf(0f) }

    val inf = rememberInfiniteTransition(label = "showcase_ambient")
    val ambientPhase by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "phase"
    )

    LaunchedEffect(sceneIndex, isPaused) {
        if (isPaused) return@LaunchedEffect
        val stepMs = 25L
        val durationMs = 5500f
        while (!isPaused) {
            delay(stepMs)
            val next = sceneProgress + (stepMs / durationMs)
            if (next >= 1f) {
                if (sceneIndex < showcaseSlides.lastIndex) {
                    sceneProgress = 0f
                    sceneIndex++
                } else {
                    sceneProgress = 1f
                    break
                }
            } else {
                sceneProgress = next
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .border(1.2.dp, Color(0xFF34D399).copy(alpha = 0.45f), RoundedCornerShape(26.dp)),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF07111E))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    showcaseSlides.indices.forEach { idx ->
                        val fill = when {
                            idx < sceneIndex -> 1f
                            idx == sceneIndex -> sceneProgress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f).height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable { sceneIndex = idx; sceneProgress = 0f }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight().fillMaxWidth(fill)
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF38BDF8))))
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth().height(215.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                ) {
                    ClassroomLiveShowcaseSceneArt(sceneIndex, sceneProgress, ambientPhase)
                    IconButton(
                        onClick = { isPaused = !isPaused },
                        modifier = Modifier
                            .align(Alignment.TopEnd).padding(8.dp).size(34.dp)
                            .clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                AnimatedContent(targetState = sceneIndex, label = "slide_text") { idx ->
                    val slide = showcaseSlides[idx]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = slide.badge,
                                color = Color(0xFF34D399),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slide.title,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = slide.desc,
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("تخطي", color = Color(0xFF94A3B8), fontSize = 13.sp)
                    }
                    if (sceneIndex < showcaseSlides.lastIndex) {
                        Button(
                            onClick = { sceneIndex++; sceneProgress = 0f },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("التالي", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { onDismiss(); onExploreHub() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("استكشف البث المباشر", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
