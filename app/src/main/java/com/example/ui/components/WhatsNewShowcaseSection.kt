package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

private data class PlatformFeatureSlide(val tag: String, val title: String, val desc: String, val icon: ImageVector, val accent: Color)

private val platformFeatureSlides = listOf(
    PlatformFeatureSlide("ميزة جديدة", "البوابة الذكية بالوجه والإصبع", "تسجيل حضور وانصراف يومي فوري عبر تطبيق «بوابة مدرستي» مع ربط سحابي لحظي.", Icons.Filled.AutoAwesome, Color(0xFF059669)),
    PlatformFeatureSlide("مزامنة فورية", "تحديث سحابي لحظي للمدرسة", "مزامنة مباشرة لحسابات الكادر والطلبة والدرجات والتنبيهات بين جميع الأجهزة.", Icons.Filled.CloudDone, Color(0xFF0284C7)),
    PlatformFeatureSlide("عضوية PRO", "هوية مدرستي برو الاحترافية", "شارة التوثيق الرسمية في القائمة الجانبية وتنبيهات ذكية أنيقة لحالة الاشتراك.", Icons.Filled.WorkspacePremium, Color(0xFFD97706)),
    PlatformFeatureSlide("إدارة ذكية", "موجز الدوام والترحيل السنوي", "ضبط مرن لأوقات الدوام والانصراف مع تقارير متابعة يومية وترحيل سنوي سلس.", Icons.Filled.EventAvailable, Color(0xFF0F766E))
)

@Composable
fun HomeWhatsNewShowcaseSection() {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var idx by remember { mutableIntStateOf(0) }
    LaunchedEffect(idx) { delay(5500L); idx = (idx + 1) % platformFeatureSlides.size }
    val cur = platformFeatureSlides[idx]
    val bg = if (isDark) listOf(Color(0xFF0E2129), Color(0xFF122C34), Color(0xFF0C1C24)) else listOf(Color(0xFFFDFBF6), Color(0xFFF2FAF6), Color(0xFFF7FBF9))
    val borderCol = if (isDark) Color(0xFF10B981).copy(0.28f) else Color(0xFF059669).copy(0.20f)
    val titleCol = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F2E25)
    val subCol = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("جديد مدرستي", fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = titleCol)
            Text("${idx + 1} /${platformFeatureSlides.size} • اضغط للتالي", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (isDark) Color(0xFF34D399) else Color(0xFF047857))
        }
        Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(bg)).clickable { idx = (idx + 1) % platformFeatureSlides.size }) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(borderCol).align(Alignment.TopCenter))
            FestiveBuntingStrip(Modifier.fillMaxWidth().height(24.dp).align(Alignment.TopCenter))
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 28.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Crossfade(targetState = cur, animationSpec = tween(320), label = "wnTxt") { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.background(item.accent.copy(if (isDark) 0.24f else 0.13f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                Text(item.tag, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (isDark) Color(0xFFFDE68A) else item.accent)
                            }
                            Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = titleCol, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.desc, fontSize = 11.5.sp, lineHeight = 17.sp, color = subCol, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        platformFeatureSlides.indices.forEach { i ->
                            Box(Modifier.height(4.dp).width(if (i == idx) 22.dp else 7.dp).background(if (i == idx) cur.accent else borderCol))
                        }
                    }
                }
                FeatureVectorBadge(cur, isDark)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(borderCol).align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun FestiveBuntingStrip(modifier: Modifier) {
    val palette = listOf(Color(0xFF059669), Color(0xFFF59E0B), Color(0xFF0D9488), Color(0xFFE15B48), Color(0xFF0F3D5E))
    Canvas(modifier) {
        val count = 16; val step = size.width / count
        drawLine(Color(0xFF94A3B8).copy(0.45f), Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 1.2.dp.toPx())
        for (i in 0 until count) {
            val x0 = i * step + step * 0.14f; val x1 = (i + 1) * step - step * 0.14f; val xm = (x0 + x1) / 2f
            val h = if (i % 2 == 0) size.height * 0.82f else size.height * 0.68f
            val p = Path().apply { moveTo(x0, 0f); lineTo(x1, 0f); lineTo(xm, h); close() }
            drawPath(p, palette[i % palette.size].copy(0.92f))
        }
    }
}

@Composable
private fun FeatureVectorBadge(item: PlatformFeatureSlide, isDark: Boolean) {
    val inf = rememberInfiniteTransition(label = "wnFloat")
    val dy by inf.animateFloat(-3f, 3f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy")
    Box(Modifier.size(width = 96.dp, height = 86.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height / 2f
            drawCircle(item.accent.copy(if (isDark) 0.18f else 0.10f), size.minDimension * 0.46f, Offset(cx, cy))
            drawRect(Color(0xFFD97706).copy(0.75f), Offset(cx - 4.dp.toPx(), cy + 16.dp.toPx()), Size(8.dp.toPx(), 20.dp.toPx()))
            drawRoundRect(item.accent, Offset(cx - 34.dp.toPx(), cy - 26.dp.toPx()), Size(68.dp.toPx(), 46.dp.toPx()), CornerRadius(10.dp.toPx()))
            drawRoundRect(Color.White.copy(0.28f), Offset(cx - 30.dp.toPx(), cy - 22.dp.toPx()), Size(60.dp.toPx(), 38.dp.toPx()), CornerRadius(7.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
            drawCircle(Color(0xFFF59E0B), 3.dp.toPx(), Offset(12.dp.toPx(), 14.dp.toPx()))
            drawCircle(Color(0xFF34D399), 2.5.dp.toPx(), Offset(size.width - 10.dp.toPx(), size.height - 14.dp.toPx()))
        }
        Box(Modifier.offset(y = (-3 + dy).dp).size(32.dp).clip(CircleShape).background(Color(0xFFFBBF24)), contentAlignment = Alignment.Center) {
            Icon(item.icon, null, tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
        }
    }
}
