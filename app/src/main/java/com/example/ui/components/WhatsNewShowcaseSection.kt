package com.example.ui.components

import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

private data class PlatformFeatureSlide(val tag: String, val title: String, val desc: String, val icon: ImageVector, val accent: Color)

private val platformFeatureSlides = listOf(
    PlatformFeatureSlide("تحديث جديد", "الغياب التلقائي حسب دوام كل مدرسة", "جدولة سحابية ذكية تقرأ أوقات الدوام والعطل الرسمية والأسبوعية لكل مدرسة على حدة.", Icons.Filled.Schedule, Color(0xFF059669)),
    PlatformFeatureSlide("ميزة مضافة", "حالة «هروب» ورصد لحظي", "إضافة حالة هروب للطلبة مع شارات تنبيه واضحة وربطها بالتقارير ولوحة المتابعة.", Icons.Filled.DirectionsRun, Color(0xFFB91C1C)),
    PlatformFeatureSlide("نمط وزاري", "ورقة الأسئلة ومحرك المعادلات", "تصميم ورقة امتحان بالنمط الوزاري بخط Amiri مع دعم المعادلات والأجوبة النموذجية.", Icons.Filled.Description, Color(0xFF0F3D5E)),
    PlatformFeatureSlide("واجهة تنفيذية", "سحب مرن وتجربة خروج أنيقة", "قوس تفاعلي للتحديث الفوري، ونافذة خروج سفلية هادئة، وجولة تعريفية مطوّرة.", Icons.Filled.AutoAwesome, Color(0xFFD97706)),
    PlatformFeatureSlide("ربط ذكي", "البوابة الذكية بالوجه والبصمة", "تسجيل حضور وانصراف يومي مع مزامنة سحابية لحظية لحسابات المدرسة والطلبة.", Icons.Filled.Fingerprint, Color(0xFF047857))
)

@Composable
fun HomeWhatsNewShowcaseSection() {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var idx by remember { mutableIntStateOf(0) }
    LaunchedEffect(idx) { delay(5500L); idx = (idx + 1) % platformFeatureSlides.size }
    val cur = platformFeatureSlides[idx]
    val bg = if (isDark) listOf(Color(0xFF06231C), Color(0xFF0A3229), Color(0xFF0B2230)) else listOf(Color(0xFFFFFFFF), Color(0xFFF1FBF6), Color(0xFFFDFBF4))
    val borderCol = if (isDark) Color(0xFF10B981).copy(0.32f) else Color(0xFF059669).copy(0.22f)
    val titleCol = if (isDark) Color(0xFFF8FAFC) else Color(0xFF064E3B)
    val subCol = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val cardShape = RoundedCornerShape(22.dp)

    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.width(4.dp).height(16.dp).clip(RoundedCornerShape(50)).background(Brush.verticalGradient(listOf(Color(0xFF059669), Color(0xFFF59E0B)))))
                Text("جديد مدرستي", fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = titleCol)
            }
            Text("${idx + 1} / ${platformFeatureSlides.size} • التالي", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFF34D399) else Color(0xFF047857), modifier = Modifier.clip(RoundedCornerShape(50)).clickable { idx = (idx + 1) % platformFeatureSlides.size }.padding(horizontal = 8.dp, vertical = 3.dp))
        }
        Box(Modifier.fillMaxWidth().clip(cardShape).background(Brush.linearGradient(bg)).border(1.dp, borderCol, cardShape).clickable { idx = (idx + 1) % platformFeatureSlides.size }) {
            ExecutiveArcAccentStrip(Modifier.fillMaxWidth().height(34.dp).align(Alignment.TopCenter), isDark)
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Crossfade(targetState = cur, animationSpec = tween(300), label = "wnTxt") { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.clip(RoundedCornerShape(50)).background(item.accent.copy(if (isDark) 0.24f else 0.12f)).border(0.8.dp, item.accent.copy(0.32f), RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 2.dp)) {
                                Text(item.tag, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (isDark) Color(0xFFFDE68A) else item.accent)
                            }
                            Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = titleCol, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.desc, fontSize = 11.5.sp, lineHeight = 17.sp, color = subCol, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        platformFeatureSlides.indices.forEach { i ->
                            Box(Modifier.height(4.dp).width(if (i == idx) 22.dp else 7.dp).clip(RoundedCornerShape(50)).background(if (i == idx) cur.accent else borderCol))
                        }
                    }
                }
                FeatureVectorBadge(cur, isDark)
            }
        }
    }
}

@Composable
private fun ExecutiveArcAccentStrip(modifier: Modifier, isDark: Boolean) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val bar = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, 5.dp.toPx()); cubicTo(w * 0.68f, 18.dp.toPx(), w * 0.32f, 2.dp.toPx(), 0f, 11.dp.toPx()); close() }
        drawPath(bar, Brush.horizontalGradient(listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFFF59E0B), Color(0xFF0F3D5E))))
        drawCircle(Color(0xFF059669).copy(if (isDark) 0.16f else 0.08f), 46.dp.toPx(), Offset(18.dp.toPx(), 0f), style = Stroke(8.dp.toPx()))
        drawCircle(Color(0xFFF59E0B).copy(if (isDark) 0.14f else 0.09f), 32.dp.toPx(), Offset(w - 22.dp.toPx(), 0f), style = Stroke(3.dp.toPx()))
        val goldLine = Path().apply { moveTo(0f, h * 0.36f); cubicTo(w * 0.35f, h * 0.08f, w * 0.65f, h * 0.65f, w, h * 0.2f) }
        drawPath(goldLine, Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFFBBF24).copy(0.45f), Color.Transparent)), style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun FeatureVectorBadge(item: PlatformFeatureSlide, isDark: Boolean) {
    val inf = rememberInfiniteTransition(label = "execLux")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "r")
    val sheen by inf.animateFloat(-0.6f, 1.6f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing)), label = "s")
    val badgeShape = RoundedCornerShape(18.dp)
    Box(Modifier.size(width = 88.dp, height = 84.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height / 2f; val r = 34.dp.toPx()
            drawCircle(item.accent.copy(if (isDark) 0.18f else 0.10f), r + 6.dp.toPx(), Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
            drawArc(Brush.sweepGradient(listOf(Color.Transparent, item.accent, Color(0xFFFBBF24), Color.Transparent)), spin, 145f, false, Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Brush.radialGradient(listOf(item.accent.copy(if (isDark) 0.28f else 0.14f), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
        }
        Box(Modifier.size(54.dp).clip(badgeShape).background(Brush.linearGradient(listOf(item.accent, Color(0xFF064E3B)))).border(1.2.dp, Color(0xFFFBBF24).copy(0.68f), badgeShape), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sx = size.width * sheen
                drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(0.30f), Color.Transparent)), Offset(sx - 16.dp.toPx(), 0f), Offset(sx + 10.dp.toPx(), size.height), 13.dp.toPx())
            }
            Icon(item.icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}
