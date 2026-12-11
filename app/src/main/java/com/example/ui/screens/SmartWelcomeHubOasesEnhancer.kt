package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.model.SchoolOasesConfig
import com.example.ui.theme.*
import kotlin.math.*

@Composable
internal fun SmartHubEnhancedAtmosphereCanvas(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val inf = rememberInfiniteTransition(label = "hubOrbitAtmo")
    val rot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(32000, easing = LinearEasing)), label = "rot")
    val pulse by inf.animateFloat(0.65f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pls")
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height; val cx = w * 0.5f; val cy = h * 0.41f
        drawCircle(Brush.radialGradient(listOf(cs.primary.copy(alpha = (if (isDark) 0.16f else 0.10f) * pulse), Color.Transparent), Offset(cx, cy), w * 0.78f), w * 0.78f, Offset(cx, cy))
        drawCircle(Brush.radialGradient(listOf(GoldAccent.copy(alpha = if (isDark) 0.11f else 0.08f), Color.Transparent), Offset(w * 0.14f, h * 0.14f), w * 0.50f), w * 0.50f, Offset(w * 0.14f, h * 0.14f))
        drawCircle(Brush.radialGradient(listOf(InfoBlue.copy(alpha = if (isDark) 0.11f else 0.07f), Color.Transparent), Offset(w * 0.88f, h * 0.72f), w * 0.48f), w * 0.48f, Offset(w * 0.88f, h * 0.72f))
        val ringColor = if (isDark) Color.White.copy(0.08f) else cs.primary.copy(0.11f)
        val r1 = minOf(w, h) * 0.30f; val r2 = minOf(w, h) * 0.44f
        drawCircle(ringColor, r1, Offset(cx, cy), style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), rot)))
        drawCircle(ringColor.copy(alpha = ringColor.alpha * 0.7f), r2, Offset(cx, cy), style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 16f), -rot * 0.7f)))
        listOf(0f to GoldAccent, 120f to EmeraldAccent, 240f to InfoBlue).forEach { (deg, col) ->
            val rad = (deg + rot) * PI / 180.0
            val px = cx + (r2 * cos(rad)).toFloat(); val py = cy + (r2 * sin(rad)).toFloat()
            drawCircle(col.copy(alpha = 0.55f * pulse), 3.4.dp.toPx(), Offset(px, py))
        }
    }
}

@Composable
internal fun SmartHubFourOasesBar(
    oasesConfig: SchoolOasesConfig,
    onOpenQuran: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenMath: () -> Unit,
    onOpenEnglish: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!oasesConfig.anyEnabled) return
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("واحات التعلّم الذكية", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurfaceVariant)
            Surface(shape = RoundedCornerShape(50), color = cs.primary.copy(if (isDark) 0.22f else 0.10f)) {
                Text("٤ واحات تفاعلية", Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = cs.primary, maxLines = 1, softWrap = false)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SmartOasisMiniTile("القرآن", "المصحف", Color(0xFF059669), 0, oasesConfig.quranOasisEnabled, isDark, onOpenQuran, Modifier.weight(1f))
            SmartOasisMiniTile("القراءة", "المقطعية", Color(0xFF0D9488), 1, oasesConfig.readingOasisEnabled, isDark, onOpenReading, Modifier.weight(1f))
            SmartOasisMiniTile("الرياضيات", "الأرقام", Color(0xFF2563EB), 2, oasesConfig.mathOasisEnabled, isDark, onOpenMath, Modifier.weight(1f))
            SmartOasisMiniTile("الإنكليزية", "ABC", Color(0xFFD97706), 3, oasesConfig.englishOasisEnabled, isDark, onOpenEnglish, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SmartOasisMiniTile(
    title: String, sub: String, accent: Color, kind: Int, enabled: Boolean, isDark: Boolean, onClick: () -> Unit, modifier: Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "os")
    val bg = if (isDark) listOf(accent.copy(0.24f), Color(0xFF111D24)) else listOf(Color.White, accent.copy(0.11f))
    Surface(
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.48f }
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick()
            },
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(if (isDark) 0.45f else 0.32f)),
        shadowElevation = if (isDark) 0.dp else 3.dp
    ) {
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(bg)).padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(accent.copy(if (isDark) 0.28f else 0.16f)), contentAlignment = Alignment.Center) {
                SmartOasisArtCanvas(kind, accent, Modifier.size(18.dp))
            }
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            Text(if (enabled) sub else "موقوفة", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun SmartOasisArtCanvas(kind: Int, accent: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height; val sw = 1.9.dp.toPx()
        when (kind) {
            0 -> { // القرآن: هلال وكتاب مفتوح
                drawArc(accent, 35f, 250f, false, Offset(w * 0.22f, h * 0.08f), Size(w * 0.56f, h * 0.56f), style = Stroke(sw, cap = StrokeCap.Round))
                drawLine(accent, Offset(w * 0.15f, h * 0.82f), Offset(w * 0.50f, h * 0.72f), sw, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.85f, h * 0.82f), Offset(w * 0.50f, h * 0.72f), sw, StrokeCap.Round)
            }
            1 -> { // القراءة: كتاب مفتوح ونجمة إشراق
                drawRoundRect(accent, Offset(w * 0.10f, h * 0.26f), Size(w * 0.36f, h * 0.56f), CornerRadius(3f, 3f), style = Stroke(sw))
                drawRoundRect(accent, Offset(w * 0.54f, h * 0.26f), Size(w * 0.36f, h * 0.56f), CornerRadius(3f, 3f), style = Stroke(sw))
                drawCircle(GoldAccent, w * 0.11f, Offset(w * 0.50f, h * 0.15f))
            }
            2 -> { // الرياضيات: رموز حسابية هندسية
                drawLine(accent, Offset(w * 0.26f, h * 0.14f), Offset(w * 0.26f, h * 0.44f), sw, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.12f, h * 0.29f), Offset(w * 0.40f, h * 0.29f), sw, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.60f, h * 0.29f), Offset(w * 0.88f, h * 0.29f), sw, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.16f, h * 0.66f), Offset(w * 0.40f, h * 0.86f), sw, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.40f, h * 0.66f), Offset(w * 0.16f, h * 0.86f), sw, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.60f, h * 0.70f), Offset(w * 0.88f, h * 0.70f), sw, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.60f, h * 0.84f), Offset(w * 0.88f, h * 0.84f), sw, StrokeCap.Round)
            }
            else -> { // الإنكليزية: كرة عالمية وشارة A
                drawCircle(accent, w * 0.40f, Offset(w * 0.50f, h * 0.50f), style = Stroke(sw))
                drawOval(accent, Offset(w * 0.30f, h * 0.12f), Size(w * 0.40f, h * 0.76f), style = Stroke(sw * 0.8f))
                drawLine(accent, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), sw * 0.85f)
            }
        }
    }
}
