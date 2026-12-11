package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class GovernanceMascotState { MAINTENANCE, SUSPENDED }

@Composable
fun GovernanceStatusMascot3D(
    state: GovernanceMascotState,
    isChecking: Boolean,
    reactionNonce: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 186.dp
) {
    val inf = rememberInfiniteTransition(label = "gov_mascot")
    val breath by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    val gearAngle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(if (isChecking) 2200 else 5600, easing = LinearEasing)), label = "g")
    val wrenchSwing by inf.animateFloat(-20f, 24f, infiniteRepeatable(tween(if (isChecking) 360 else 740, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "w")
    val floatY by inf.animateFloat(-4f, 4f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f")

    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2900L)
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }
    var bounce by remember { mutableStateOf(false) }
    LaunchedEffect(reactionNonce) {
        if (reactionNonce > 0) { bounce = true; delay(260L); bounce = false }
    }
    val bounceScale by animateFloatAsState(if (bounce) 1.09f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "sc")
    val headTilt by animateFloatAsState(if (isChecking) -9f else if (bounce) 8f else 0f, spring(Spring.DampingRatioMediumBouncy), label = "tl")

    Box(
        modifier = modifier.size(size).clickable(remember { MutableInteractionSource() }, null) { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.54f
            val s = minOf(this.size.width, this.size.height) / 200f
            val bob = (breath - 0.5f) * 5.2f * s
            val isMaint = state == GovernanceMascotState.MAINTENANCE

            drawGovStage(cx, cy, s, isMaint, gearAngle, floatY)
            withTransform({ scale(scaleX = bounceScale, scaleY = bounceScale, pivot = Offset(cx, cy)) }) {
                drawGovBodyAndOutfit(cx, cy + bob, s, isMaint, wrenchSwing, floatY, isChecking)
                withTransform({ rotate(degrees = headTilt, pivot = Offset(cx, cy + bob - 14f * s)) }) {
                    drawGovHeadAndHat(cx, cy + bob, s, isMaint, isBlinking, isChecking)
                }
            }
        }
    }
}

private fun DrawScope.drawGear(c: Offset, outerR: Float, innerR: Float, teeth: Int, deg: Float, color: Color) {
    rotate(degrees = deg, pivot = c) {
        val path = Path()
        val step = (2.0 * PI) / (teeth * 2)
        for (i in 0 until teeth * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val a = i * step
            val x = c.x + (cos(a) * r).toFloat()
            val y = c.y + (sin(a) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color)
        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = innerR * 0.44f, center = c)
    }
}

private fun DrawScope.drawGovStage(cx: Float, cy: Float, s: Float, isMaint: Boolean, gearAngle: Float, floatY: Float) {
    val haloColor = if (isMaint) Color(0xFF10B981) else Color(0xFFEF4444)
    drawCircle(
        brush = Brush.radialGradient(listOf(haloColor.copy(alpha = 0.22f), haloColor.copy(alpha = 0.05f), Color.Transparent), center = Offset(cx, cy - 8f * s), radius = (92f * s).coerceAtLeast(1f)),
        radius = 92f * s, center = Offset(cx, cy - 8f * s)
    )
    if (isMaint) {
        drawGear(Offset(cx - 56f * s, cy - 46f * s), 19f * s, 14f * s, 8, gearAngle, Color(0xFF0E6B4E).copy(alpha = 0.22f))
        drawGear(Offset(cx + 58f * s, cy - 38f * s), 15f * s, 11f * s, 7, -gearAngle * 1.25f, Color(0xFFF59E0B).copy(alpha = 0.30f))
        drawGear(Offset(cx + 42f * s, cy - 64f * s), 10f * s, 7.2f * s, 6, gearAngle * 1.5f, Color(0xFF10B981).copy(alpha = 0.25f))
    } else {
        drawCircle(Color(0xFFEF4444).copy(alpha = 0.14f), 64f * s, Offset(cx, cy - 10f * s + floatY * 0.4f * s), style = Stroke(width = 2f * s))
        drawCircle(Color(0xFFF59E0B).copy(alpha = 0.20f), 74f * s, Offset(cx, cy - 10f * s - floatY * 0.4f * s), style = Stroke(width = 1.4f * s))
    }
    drawOval(color = Color(0xFF0B3D2E).copy(alpha = 0.16f), topLeft = Offset(cx - 46f * s, cy + 68f * s), size = Size(92f * s, 14f * s))
}

private fun DrawScope.drawGovBodyAndOutfit(cx: Float, cy: Float, s: Float, isMaint: Boolean, wrenchSwing: Float, floatY: Float, isChecking: Boolean) {
    val skinBrush = Brush.radialGradient(listOf(Color(0xFFFFD8B8), Color(0xFFE7A982), Color(0xFFD08D67)), center = Offset(cx, cy + 20f * s), radius = (40f * s).coerceAtLeast(1f))
    if (isMaint) {
        // White/mint shirt under mechanic overalls
        drawRoundRect(Color(0xFFF8FAFC), Offset(cx - 32f * s, cy + 12f * s), Size(64f * s, 54f * s), CornerRadius(22f * s, 22f * s))
        // Emerald/Navy Engineer Overalls
        val overallBrush = Brush.verticalGradient(listOf(Color(0xFF0E6B4E), Color(0xFF064E3B)), startY = cy + 20f * s, endY = cy + 68f * s)
        drawRoundRect(overallBrush, Offset(cx - 28f * s, cy + 22f * s), Size(56f * s, 46f * s), CornerRadius(18f * s, 18f * s))
        // Straps + Gold Buckles
        drawRoundRect(Color(0xFF0A4D38), Offset(cx - 20f * s, cy + 12f * s), Size(9f * s, 18f * s), CornerRadius(4f * s, 4f * s))
        drawRoundRect(Color(0xFF0A4D38), Offset(cx + 11f * s, cy + 12f * s), Size(9f * s, 18f * s), CornerRadius(4f * s, 4f * s))
        drawCircle(Color(0xFFFBBF24), 3.4f * s, Offset(cx - 15.5f * s, cy + 26f * s))
        drawCircle(Color(0xFFFBBF24), 3.4f * s, Offset(cx + 15.5f * s, cy + 26f * s))
        // High-Vis Reflective Safety Stripes
        drawRoundRect(Color(0xFFFDE047), Offset(cx - 27f * s, cy + 44f * s), Size(54f * s, 6f * s), CornerRadius(3f * s, 3f * s))
        drawRoundRect(Color(0xFFFFFFFF).copy(alpha = 0.85f), Offset(cx - 27f * s, cy + 46f * s), Size(54f * s, 2f * s), CornerRadius(1f * s, 1f * s))
        // Chest Pocket
        drawRoundRect(Color(0xFF042F2E), Offset(cx - 12f * s, cy + 29f * s), Size(24f * s, 12f * s), CornerRadius(4f * s, 4f * s))
        drawLine(Color(0xFFF59E0B), Offset(cx - 5f * s, cy + 26f * s), Offset(cx - 5f * s, cy + 31f * s), strokeWidth = 2.6f * s, cap = StrokeCap.Round)

        // Left Arm holding diagnostic mini-tablet
        drawLine(Color(0xFF0E6B4E), Offset(cx - 26f * s, cy + 24f * s), Offset(cx - 46f * s, cy + 38f * s), strokeWidth = 11f * s, cap = StrokeCap.Round)
        drawCircle(skinBrush, 6.5f * s, Offset(cx - 48f * s, cy + 39f * s))
        drawRoundRect(Color(0xFF1E293B), Offset(cx - 64f * s, cy + 22f * s), Size(20f * s, 26f * s), CornerRadius(4f * s, 4f * s))
        drawRoundRect(Color(0xFF0F766E), Offset(cx - 61f * s, cy + 25f * s), Size(14f * s, 18f * s), CornerRadius(2f * s, 2f * s))
        drawLine(Color(0xFF6EE7B7), Offset(cx - 59f * s, cy + 31f * s), Offset(cx - 50f * s, cy + 31f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
        drawLine(Color(0xFFFDE047), Offset(cx - 59f * s, cy + 36f * s), Offset(cx - 53f * s, cy + 36f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)

        // Right Arm swinging metallic Wrench
        val pivot = Offset(cx + 26f * s, cy + 24f * s)
        rotate(degrees = wrenchSwing, pivot = pivot) {
            drawLine(Color(0xFF0E6B4E), pivot, Offset(cx + 49f * s, cy + 16f * s), strokeWidth = 11f * s, cap = StrokeCap.Round)
            drawCircle(skinBrush, 6.8f * s, Offset(cx + 51f * s, cy + 15f * s))
            // Metallic Wrench
            val wrenchMetal = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF475569)))
            drawLine(wrenchMetal, Offset(cx + 48f * s, cy + 22f * s), Offset(cx + 58f * s, cy - 10f * s), strokeWidth = 6.5f * s, cap = StrokeCap.Round)
            drawCircle(Color(0xFFCBD5E1), 10.5f * s, Offset(cx + 60f * s, cy - 14f * s))
            drawCircle(Color(0xFF475569), 10.5f * s, Offset(cx + 60f * s, cy - 14f * s), style = Stroke(width = 1.6f * s))
            drawCircle(Color.White, 5.2f * s, Offset(cx + 63f * s, cy - 18f * s))
            if (isChecking || wrenchSwing > 8f) {
                drawCircle(Color(0xFFFBBF24), 2.8f * s, Offset(cx + 72f * s, cy - 22f * s))
                drawCircle(Color(0xFF34D399), 2.2f * s, Offset(cx + 50f * s, cy - 28f * s))
            }
        }
    } else {
        // Suspended Mode: Formal Slate-Navy Guard/Admin Blazer + Crimson Tie
        val suitBrush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A)), startY = cy + 12f * s, endY = cy + 68f * s)
        drawRoundRect(suitBrush, Offset(cx - 32f * s, cy + 14f * s), Size(64f * s, 54f * s), CornerRadius(22f * s, 22f * s))
        // White shirt V-neck & Crimson Tie
        val shirt = Path().apply { moveTo(cx - 11f * s, cy + 14f * s); lineTo(cx + 11f * s, cy + 14f * s); lineTo(cx, cy + 40f * s); close() }
        drawPath(shirt, Color.White)
        val tie = Path().apply { moveTo(cx - 3.5f * s, cy + 18f * s); lineTo(cx + 3.5f * s, cy + 18f * s); lineTo(cx + 4.5f * s, cy + 36f * s); lineTo(cx, cy + 43f * s); lineTo(cx - 4.5f * s, cy + 36f * s); close() }
        drawPath(tie, Color(0xFFDC2626))
        // Gold Guard Badge
        drawCircle(Color(0xFFFBBF24), 5.5f * s, Offset(cx + 17f * s, cy + 30f * s))
        drawCircle(Color(0xFFB45309), 2.5f * s, Offset(cx + 17f * s, cy + 30f * s))

        // Right Arm gently presenting
        drawLine(Color(0xFF1E293B), Offset(cx + 28f * s, cy + 26f * s), Offset(cx + 48f * s, cy + 36f * s), strokeWidth = 11f * s, cap = StrokeCap.Round)
        drawCircle(skinBrush, 6.5f * s, Offset(cx + 50f * s, cy + 36f * s))

        // Left Arm holding Security Shield + Padlock
        drawLine(Color(0xFF1E293B), Offset(cx - 28f * s, cy + 26f * s), Offset(cx - 46f * s, cy + 28f * s), strokeWidth = 11f * s, cap = StrokeCap.Round)
        drawCircle(skinBrush, 6.5f * s, Offset(cx - 48f * s, cy + 28f * s))
        val sy = cy + 16f * s + floatY * 0.7f * s
        val shield = Path().apply {
            moveTo(cx - 56f * s, sy - 16f * s); lineTo(cx - 38f * s, sy - 10f * s)
            lineTo(cx - 41f * s, sy + 10f * s); lineTo(cx - 56f * s, sy + 20f * s)
            lineTo(cx - 71f * s, sy + 10f * s); lineTo(cx - 74f * s, sy - 10f * s); close()
        }
        drawPath(shield, Brush.verticalGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B))))
        drawPath(shield, Color(0xFFFDE68A), style = Stroke(width = 2f * s, join = StrokeJoin.Round))
        drawArc(Color.White, 180f, 180f, false, Offset(cx - 61f * s, sy - 6f * s), Size(10f * s, 10f * s), style = Stroke(width = 2.2f * s, cap = StrokeCap.Round))
        drawRoundRect(Color.White, Offset(cx - 62.5f * s, sy - 1f * s), Size(13f * s, 10f * s), CornerRadius(2.5f * s, 2.5f * s))
    }
}

private fun DrawScope.drawGovHeadAndHat(cx: Float, cy: Float, s: Float, isMaint: Boolean, isBlinking: Boolean, isChecking: Boolean) {
    val headCy = cy - 20f * s
    // Neck & Ears
    drawRoundRect(Color(0xFFDDA17A), Offset(cx - 9f * s, cy + 5f * s), Size(18f * s, 13f * s), CornerRadius(6f * s, 6f * s))
    drawCircle(Color(0xFFE7A982), 9f * s, Offset(cx - 34f * s, headCy + 2f * s))
    drawCircle(Color(0xFFE7A982), 9f * s, Offset(cx + 34f * s, headCy + 2f * s))
    // 3D Chibi Head
    val faceBrush = Brush.radialGradient(listOf(Color(0xFFFFE2C8), Color(0xFFF3BA95), Color(0xFFD9956E)), center = Offset(cx - 8f * s, headCy - 10f * s), radius = (46f * s).coerceAtLeast(1f))
    drawCircle(faceBrush, 35f * s, Offset(cx, headCy))
    // Side hair peeking under helmet/cap
    drawArc(Color(0xFF2B150B), 165f, 38f, true, Offset(cx - 36f * s, headCy - 35f * s), Size(72f * s, 70f * s))
    drawArc(Color(0xFF2B150B), -23f, 38f, true, Offset(cx - 36f * s, headCy - 35f * s), Size(72f * s, 70f * s))
    // Rosy Cheeks
    drawOval(Color(0xFFF43F5E).copy(alpha = 0.22f), Offset(cx - 26f * s, headCy + 6f * s), Size(12f * s, 7f * s))
    drawOval(Color(0xFFF43F5E).copy(alpha = 0.22f), Offset(cx + 14f * s, headCy + 6f * s), Size(12f * s, 7f * s))
    // Eyes
    val eyeY = headCy - 1f * s
    val pupilShiftX = if (isChecking) 2.2f * s else 0f
    listOf(cx - 13f * s, cx + 13f * s).forEach { ex ->
        if (isBlinking) {
            drawArc(Color(0xFF231109), 190f, 160f, false, Offset(ex - 7f * s, eyeY - 3f * s), Size(14f * s, 8f * s), style = Stroke(width = 2.6f * s, cap = StrokeCap.Round))
        } else {
            drawOval(Color.White, Offset(ex - 7.5f * s, eyeY - 8.5f * s), Size(15f * s, 17f * s))
            drawCircle(Color(0xFF1F1612), 5.6f * s, Offset(ex + pupilShiftX, eyeY + 0.5f * s))
            drawCircle(Color.White, 2.2f * s, Offset(ex - 2f * s + pupilShiftX, eyeY - 2.4f * s))
            drawCircle(Color.White.copy(alpha = 0.75f), 1.1f * s, Offset(ex + 2.4f * s + pupilShiftX, eyeY + 2.4f * s))
        }
    }
    // Eyebrows
    val browY = eyeY - 12f * s
    if (isMaint) {
        drawLine(Color(0xFF2B150B), Offset(cx - 20f * s, browY), Offset(cx - 7f * s, browY - 1.5f * s), strokeWidth = 2.8f * s, cap = StrokeCap.Round)
        drawLine(Color(0xFF2B150B), Offset(cx + 7f * s, browY - 1.5f * s), Offset(cx + 20f * s, browY), strokeWidth = 2.8f * s, cap = StrokeCap.Round)
    } else {
        drawLine(Color(0xFF2B150B), Offset(cx - 20f * s, browY + 1.5f * s), Offset(cx - 7f * s, browY - 2f * s), strokeWidth = 2.8f * s, cap = StrokeCap.Round)
        drawLine(Color(0xFF2B150B), Offset(cx + 7f * s, browY - 2f * s), Offset(cx + 20f * s, browY + 1.5f * s), strokeWidth = 2.8f * s, cap = StrokeCap.Round)
    }
    // Mouth
    if (isChecking) {
        drawCircle(Color(0xFF9F1239), 4.2f * s, Offset(cx, headCy + 15f * s))
    } else if (isMaint) {
        drawArc(Color(0xFF7C2D12), 15f, 150f, false, Offset(cx - 10f * s, headCy + 8f * s), Size(20f * s, 12f * s), style = Stroke(width = 2.8f * s, cap = StrokeCap.Round))
    } else {
        drawArc(Color(0xFF7C2D12), 25f, 130f, false, Offset(cx - 8f * s, headCy + 11f * s), Size(16f * s, 8f * s), style = Stroke(width = 2.5f * s, cap = StrokeCap.Round))
    }

    // Distinct Headwear by State
    if (isMaint) {
        // Yellow/Gold Engineer Safety Hard-Hat
        val hatBrush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706)), startY = headCy - 52f * s, endY = headCy - 8f * s)
        drawArc(hatBrush, 180f, 180f, true, Offset(cx - 38f * s, headCy - 46f * s), Size(76f * s, 64f * s))
        drawRoundRect(Color(0xFFF59E0B), Offset(cx - 9f * s, headCy - 49f * s), Size(18f * s, 26f * s), CornerRadius(6f * s, 6f * s))
        drawRoundRect(Color(0xFFB45309), Offset(cx - 43f * s, headCy - 17f * s), Size(86f * s, 7.5f * s), CornerRadius(4f * s, 4f * s))
        // Glowing Emerald Headlamp Badge
        drawRoundRect(Color(0xFF064E3B), Offset(cx - 10f * s, headCy - 30f * s), Size(20f * s, 12f * s), CornerRadius(5f * s, 5f * s))
        drawCircle(Color(0xFFFEF9C3), 4.2f * s, Offset(cx, headCy - 24f * s))
    } else {
        // Official Slate-Navy Admin/Guard Cap
        val capBrush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)), startY = headCy - 48f * s, endY = headCy - 10f * s)
        drawArc(capBrush, 180f, 180f, true, Offset(cx - 37f * s, headCy - 43f * s), Size(74f * s, 56f * s))
        drawRoundRect(Color(0xFFDC2626), Offset(cx - 36f * s, headCy - 21f * s), Size(72f * s, 5f * s), CornerRadius(2f * s, 2f * s))
        drawRoundRect(Color(0xFF0F172A), Offset(cx - 42f * s, headCy - 16f * s), Size(84f * s, 7f * s), CornerRadius(4f * s, 4f * s))
        drawCircle(Color(0xFFFBBF24), 5.5f * s, Offset(cx, headCy - 28f * s))
        drawCircle(Color(0xFF991B1B), 2.4f * s, Offset(cx, headCy - 28f * s))
    }
}
