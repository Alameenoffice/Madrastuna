package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * مكوّن نجمة ذهبية متلألئة وتفاعلية مرسومة بالكامل بـ Jetpack Compose Canvas:
 * - تدرّج ذهبي غني (#FFF6B7 -> #FFD54F -> #F59E0B) مع حافة لامعة وظل ناعم وهالة ضوئية شفافة.
 * - أنميشن مستمر ناعم: نبض حجمي (0.94 -> 1.12) + ميلان لطيف (-7° -> +7°) + وميض مائل دوري كل 2.5 ثانية
 *   + هالة متنفّسة ونقطتا بريق صغيرتان متلألئتان حول النجمة.
 * - تفاعل احتفالي فوري عند زيادة عدد النجوم أو عند النقر: قفزة spring + دوران 360° + 4 شرارات ذهبية تتلاشى.
 * - يدعم phaseOffsetFraction لعمل النجوم المتعددة بتناغم متتابع جميل وغير متطابق.
 */
@Composable
fun AnimatedGoldenStar(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    starCount: Int = 0,
    triggerKey: Int = 0,
    phaseOffsetFraction: Float = 0f,
    showAura: Boolean = true,
    showTwinkleGlints: Boolean = true,
    enableTapBurst: Boolean = false,
    contentDescriptionText: String? = null
) {
    val clampedPhase = phaseOffsetFraction.coerceIn(0f, 0.99f)
    val infiniteTransition = rememberInfiniteTransition(label = "animated_golden_star_loop")

    // نبض لطيف متناوب بين 0.94 و 1.12
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset((1650 * clampedPhase).toInt())
        ),
        label = "star_pulse_scale"
    )

    // ميلان لطيف بين -7 و +7 درجات
    val tiltDegrees by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset((2200 * clampedPhase).toInt())
        ),
        label = "star_tilt_degrees"
    )

    // وميض ضوئي مائل يعبر سطح النجمة كل 2.5 ثانية تقريباً
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 2.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset((2500 * clampedPhase).toInt())
        ),
        label = "star_shimmer_sweep"
    )

    // تنفّس الهالة وتلألؤ نقطتي البريق
    val auraBreath by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset((1800 * ((clampedPhase + 0.35f) % 1f)).toInt())
        ),
        label = "star_aura_breath"
    )

    // تتبع زيادة عدد النجوم أو النقر لتشغيل القفزة الاحتفالية + الدوران + الشرارات
    var previousStarCount by remember { mutableIntStateOf(starCount) }
    var internalTapNonce by remember { mutableIntStateOf(0) }
    var lastTriggerKey by remember { mutableIntStateOf(triggerKey) }

    val burstScale = remember { Animatable(1f) }
    val burstRotation = remember { Animatable(0f) }
    val sparkProgress = remember { Animatable(0f) }

    LaunchedEffect(starCount, triggerKey, internalTapNonce) {
        val increased = starCount > previousStarCount
        previousStarCount = starCount
        val externalTriggered = triggerKey != lastTriggerKey
        lastTriggerKey = triggerKey

        if (increased || externalTriggered || internalTapNonce > 0) {
            launch {
                burstScale.snapTo(1f)
                burstScale.animateTo(
                    targetValue = 1.38f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                burstScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                burstRotation.snapTo(0f)
                burstRotation.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
                burstRotation.snapTo(0f)
            }
            launch {
                sparkProgress.snapTo(0.01f)
                sparkProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing)
                )
                sparkProgress.snapTo(0f)
            }
        }
    }

    val containerModifier = modifier
        .size(size)
        .let { base ->
            if (contentDescriptionText != null) {
                base.semantics { contentDescription = contentDescriptionText }
            } else {
                base
            }
        }
        .let { base ->
            if (enableTapBurst) {
                val interactionSource = remember { MutableInteractionSource() }
                base.clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    internalTapNonce++
                }
            } else {
                base
            }
        }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val outerR = minOf(w, h) * 0.39f
            val innerR = outerR * 0.46f

            // 1) هالة ضوئية ذهبية ناعمة متنفّسة خلف النجمة
            if (showAura) {
                val auraRadius = minOf(w, h) * (0.46f + 0.08f * auraBreath)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF6B7).copy(alpha = 0.46f * auraBreath),
                            Color(0xFFFFD54F).copy(alpha = 0.22f * auraBreath),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = auraRadius
                    ),
                    radius = auraRadius,
                    center = Offset(cx, cy)
                )
            }

            // 2) الشرارات الاحتفالية الأربع عند الزيادة أو النقر
            val sp = sparkProgress.value
            if (sp > 0.005f && sp < 0.995f) {
                val sparkAlpha = (1f - sp).coerceIn(0f, 1f)
                val sparkDist = outerR * (0.75f + 0.72f * sp)
                val sparkRadius = (minOf(w, h) * 0.075f) * (1f - 0.5f * sp)
                val sparkAngles = floatArrayOf(40f, 140f, 225f, 320f)
                sparkAngles.forEachIndexed { idx, deg ->
                    val rad = deg * (PI / 180.0)
                    val sx = cx + (cos(rad) * sparkDist).toFloat()
                    val sy = cy + (sin(rad) * sparkDist).toFloat()
                    val sparkColor = if (idx % 2 == 0) Color(0xFFFFF6B7) else Color(0xFFF59E0B)
                    drawFourPointSpark(
                        center = Offset(sx, sy),
                        radius = sparkRadius,
                        color = sparkColor.copy(alpha = sparkAlpha)
                    )
                }
            }

            // 3) جسم النجمة الذهبية المجسّمة مع النبض والميلان والدوران التفاعلي
            val totalScale = (pulseScale * burstScale.value).coerceIn(0.82f, 1.55f)
            val totalRotation = tiltDegrees + burstRotation.value

            scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset(cx, cy)) {
                rotate(degrees = totalRotation, pivot = Offset(cx, cy)) {
                    val starPath = buildGoldenFivePointStarPath(
                        cx = cx,
                        cy = cy,
                        outerRadius = outerR,
                        innerRadius = innerR
                    )

                    // ظل سفلي دافئ يعطي بروزاً وبُعداً بصرياً
                    val shadowPath = buildGoldenFivePointStarPath(
                        cx = cx + outerR * 0.04f,
                        cy = cy + outerR * 0.11f,
                        outerRadius = outerR * 0.98f,
                        innerRadius = innerR * 0.98f
                    )
                    drawPath(
                        path = shadowPath,
                        color = Color(0xFF92400E).copy(alpha = 0.28f)
                    )

                    // جسم النجمة بالتدرّج الذهبي الغني (#FFF6B7 -> #FFD54F -> #F59E0B)
                    drawPath(
                        path = starPath,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFF6B7),
                                Color(0xFFFFD54F),
                                Color(0xFFF59E0B)
                            ),
                            start = Offset(cx - outerR * 0.7f, cy - outerR * 0.9f),
                            end = Offset(cx + outerR * 0.8f, cy + outerR * 0.95f)
                        )
                    )

                    // تدرّج بؤري علوي لإبراز الامتلاء واللمعان
                    drawPath(
                        path = starPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.45f),
                                Color(0xFFFFF6B7).copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(cx - outerR * 0.22f, cy - outerR * 0.28f),
                            radius = outerR * 0.92f
                        )
                    )

                    // وميض ضوئي مائل شفاف يعبر داخل حدود النجمة فقط
                    if (shimmerProgress in -0.25f..1.35f) {
                        clipPath(starPath) {
                            val sweepCenterX = (cx - outerR) + (outerR * 2f) * shimmerProgress
                            val sweepHalfW = outerR * 0.34f
                            val shimmerPath = Path().apply {
                                moveTo(sweepCenterX - sweepHalfW, cy - outerR * 1.25f)
                                lineTo(sweepCenterX + sweepHalfW * 0.45f, cy - outerR * 1.25f)
                                lineTo(sweepCenterX - sweepHalfW * 0.45f, cy + outerR * 1.25f)
                                lineTo(sweepCenterX - sweepHalfW * 1.9f, cy + outerR * 1.25f)
                                close()
                            }
                            drawPath(
                                path = shimmerPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFFFFFFFF).copy(alpha = 0.72f),
                                        Color(0xFFFFF6B7).copy(alpha = 0.35f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepCenterX - sweepHalfW, cy - outerR),
                                    end = Offset(sweepCenterX + sweepHalfW, cy + outerR)
                                )
                            )
                        }
                    }

                    // حافة ذهبية دافئة محدّدة للعمق البصري
                    drawPath(
                        path = starPath,
                        color = Color(0xFFD97706).copy(alpha = 0.82f),
                        style = Stroke(
                            width = (minOf(w, h) * 0.045f).coerceAtLeast(0.8f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // لمعة داخلية صغيرة على الطرف العلوي
                    drawCircle(
                        color = Color.White.copy(alpha = 0.78f),
                        radius = outerR * 0.13f,
                        center = Offset(cx - outerR * 0.16f, cy - outerR * 0.22f)
                    )
                }
            }

            // 4) نقطتا بريق صغيرتان متلألئتان حول النجمة
            if (showTwinkleGlints) {
                val glint1Alpha = auraBreath.coerceIn(0.15f, 0.95f)
                val glint2Alpha = (1.15f - auraBreath).coerceIn(0.15f, 0.95f)
                val glintRadius = (minOf(w, h) * 0.072f).coerceAtLeast(1.3f)

                drawFourPointSpark(
                    center = Offset(cx + outerR * 0.86f, cy - outerR * 0.68f),
                    radius = glintRadius * (0.75f + 0.35f * glint1Alpha),
                    color = Color(0xFFFFFBEB).copy(alpha = glint1Alpha)
                )
                drawFourPointSpark(
                    center = Offset(cx - outerR * 0.84f, cy + outerR * 0.64f),
                    radius = glintRadius * 0.82f * (0.75f + 0.35f * glint2Alpha),
                    color = Color(0xFFFFF6B7).copy(alpha = glint2Alpha)
                )
            }
        }
    }
}

private fun buildGoldenFivePointStarPath(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    innerRadius: Float
): Path {
    val path = Path()
    val startAngle = -PI / 2.0
    val step = PI / 5.0
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = startAngle + i * step
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()
    return path
}

private fun DrawScope.drawFourPointSpark(
    center: Offset,
    radius: Float,
    color: Color
) {
    if (radius <= 0.3f) return
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
