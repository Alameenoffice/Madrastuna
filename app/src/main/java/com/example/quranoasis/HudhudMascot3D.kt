package com.example.quranoasis

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * حالات التفاعل التعبيرية لشخصية طائر «هُدهُد» الـ 3D في واحة القرآن الكريم والآداب اليومية.
 */
enum class HudhudMood {
    IDLE,
    LISTENING,
    HAPPY,
    ENCOURAGING
}

/**
 * شخصية طائر «هُدهُد» الكارتونية ثلاثية الأبعاد بأسلوب Pixar مرسومة بالكامل بـ Compose Canvas:
 * - جسم مستدير دافئ بلون كراميل-ذهبي مع بطن كريمي ناعم ولمعة 3D علوية وظل أرضي ديناميكي.
 * - تاج ريش مروحي ذهبي-زمردي مميز فوق الرأس يتمايل برشاقة.
 * - عينان كارتونيتان كبيرتان ومعبّرتان ترمشان تلقائياً كل 3–4 ثوانٍ، ومنقار صغير ناعم، وجناحان يرفرفان بلطف.
 */
@Composable
fun HudhudMascot3D(
    mood: HudhudMood = HudhudMood.IDLE,
    isDarkMode: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 116.dp
) {
    val infinite = rememberInfiniteTransition(label = "hudhud_mascot_3d")

    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    HudhudMood.HAPPY -> 1300
                    HudhudMood.ENCOURAGING -> 1750
                    else -> 2400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hudhud_float"
    )

    val wingFlap by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    HudhudMood.HAPPY -> 440
                    HudhudMood.ENCOURAGING -> 620
                    HudhudMood.LISTENING -> 1400
                    HudhudMood.IDLE -> 1050
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hudhud_wing_flap"
    )

    val crestSway by infinite.animateFloat(
        initialValue = -5.5f,
        targetValue = 5.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hudhud_crest_sway"
    )

    // Natural periodic blinking every 3.1 - 4.0 seconds
    val blinkAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(3100L, 4050L))
            blinkAnim.animateTo(1f, tween(70, easing = LinearEasing))
            delay(45L)
            blinkAnim.animateTo(0f, tween(110, easing = FastOutSlowInEasing))
        }
    }

    val headTilt by animateFloatAsState(
        targetValue = when (mood) {
            HudhudMood.LISTENING -> 9.5f
            HudhudMood.ENCOURAGING -> -6.5f
            HudhudMood.HAPPY -> 4f
            HudhudMood.IDLE -> 0f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "hudhud_head_tilt"
    )

    val crestSpread by animateFloatAsState(
        targetValue = when (mood) {
            HudhudMood.HAPPY -> 1.18f
            HudhudMood.ENCOURAGING -> 1.10f
            HudhudMood.LISTENING -> 0.94f
            HudhudMood.IDLE -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "hudhud_crest_spread"
    )

    val effectiveBlink = if (mood == HudhudMood.HAPPY) 0f else blinkAnim.value

    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "شخصية هدهد صديق واحة القرآن الكريم"
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val unit = minOf(w, h) / 200f

        val liftMax = when (mood) {
            HudhudMood.HAPPY -> 12f
            HudhudMood.ENCOURAGING -> 8.5f
            else -> 6.5f
        }
        val bobY = (0.5f - floatPhase) * liftMax * unit
        val liftRatio = ((0.5f - floatPhase) + 0.5f).coerceIn(0f, 1f)

        // 1. Soft Luminous Warm-Gold Aura behind Hudhud
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF5B731).copy(alpha = if (isDarkMode) 0.28f else 0.22f),
                    Color(0xFF10B981).copy(alpha = if (isDarkMode) 0.14f else 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.48f),
                radius = 84f * unit
            ),
            radius = 84f * unit,
            center = Offset(cx, h * 0.48f)
        )

        // 2. Dynamic Ground Shadow scaling with float height
        val shadowScale = 1.06f - liftRatio * 0.24f
        val shadowAlpha = (if (isDarkMode) 0.42f else 0.18f) * (1.05f - liftRatio * 0.30f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF062C22).copy(alpha = shadowAlpha.coerceIn(0.05f, 0.48f)),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.90f),
                radius = 48f * unit * shadowScale
            ),
            topLeft = Offset(cx - 46f * unit * shadowScale, h * 0.855f),
            size = Size(92f * unit * shadowScale, 17f * unit * shadowScale)
        )

        // 3. Main Floating Pixar-3D Hoopoe Character
        translate(left = 0f, top = bobY) {
            // Cute Small Golden Feet tucked beneath plump body
            drawHudhudFeet(cx = cx, footY = h * 0.775f, unit = unit)

            // Back Tail Feathers (dark emerald-espresso with crisp ivory bar)
            val tailPath = Path().apply {
                moveTo(cx + 26f * unit, h * 0.67f)
                cubicTo(
                    cx + 52f * unit, h * 0.72f,
                    cx + 64f * unit, h * 0.79f,
                    cx + 56f * unit, h * 0.84f
                )
                cubicTo(
                    cx + 42f * unit, h * 0.83f,
                    cx + 28f * unit, h * 0.77f,
                    cx + 18f * unit, h * 0.72f
                )
                close()
            }
            drawPath(
                path = tailPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF1E3A34), Color(0xFF0B241E)),
                    start = Offset(cx + 22f * unit, h * 0.68f),
                    end = Offset(cx + 58f * unit, h * 0.84f)
                )
            )
            // Ivory signature hoopoe tail band
            drawLine(
                color = Color(0xFFFFF8E7).copy(alpha = 0.90f),
                start = Offset(cx + 38f * unit, h * 0.735f),
                end = Offset(cx + 48f * unit, h * 0.805f),
                strokeWidth = 4.2f * unit,
                cap = StrokeCap.Round
            )

            // Gently Flapping Left & Right Wings (with striped hoopoe wing pattern)
            val flapDeg = when (mood) {
                HudhudMood.HAPPY -> -18f - wingFlap * 24f
                HudhudMood.ENCOURAGING -> -12f - wingFlap * 18f
                HudhudMood.LISTENING -> -4f - wingFlap * 5f
                HudhudMood.IDLE -> -6f - wingFlap * 12f
            }
            drawHudhudWing(
                pivot = Offset(cx - 38f * unit, h * 0.56f),
                unit = unit,
                isLeft = true,
                flapDeg = flapDeg
            )
            drawHudhudWing(
                pivot = Offset(cx + 38f * unit, h * 0.56f),
                unit = unit,
                isLeft = false,
                flapDeg = -flapDeg
            )

            // Round Plump Caramel-Golden 3D Body
            val bodyCenter = Offset(cx, h * 0.56f)
            drawOval(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFFFAD88E),
                        0.45f to Color(0xFFE59B43),
                        0.82f to Color(0xFFC27222),
                        1.00f to Color(0xFF8F4C13)
                    ),
                    center = Offset(cx - 16f * unit, h * 0.44f),
                    radius = 74f * unit
                ),
                topLeft = Offset(cx - 48f * unit, h * 0.34f),
                size = Size(96f * unit, 90f * unit)
            )

            // Soft Creamy Belly Oval with 3D vertical shading
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFBF0),
                        Color(0xFFFDF1D6),
                        Color(0xFFEBD1A7)
                    ),
                    center = Offset(cx - 4f * unit, h * 0.58f),
                    radius = 38f * unit
                ),
                topLeft = Offset(cx - 28f * unit, h * 0.52f),
                size = Size(56f * unit, 52f * unit)
            )

            // Subtle upper-left 3D specular highlight on plump body
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx - 22f * unit, h * 0.41f),
                    radius = 22f * unit
                ),
                topLeft = Offset(cx - 38f * unit, h * 0.35f),
                size = Size(32f * unit, 22f * unit)
            )

            // Head + Iconic Fanned Crown Crest + Eyes + Beak
            rotate(degrees = headTilt, pivot = Offset(cx, h * 0.46f)) {
                val headCy = h * 0.41f

                // Iconic Fanned Golden-Emerald Hoopoe Crown Crest (تاج ريش مروحي ذهبي-زمردي)
                drawHoopoeCrownCrest(
                    cx = cx,
                    crownBaseY = headCy - 24f * unit,
                    unit = unit,
                    swayDeg = crestSway,
                    spread = crestSpread
                )

                // Sculpted Round Chibi Bird Head merging seamlessly into torso
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFFFCE0A0),
                            0.46f to Color(0xFFE79D45),
                            0.84f to Color(0xFFC57423),
                            1.00f to Color(0xFF965015)
                        ),
                        center = Offset(cx - 12f * unit, headCy - 14f * unit),
                        radius = 46f * unit
                    ),
                    radius = 36.5f * unit,
                    center = Offset(cx, headCy)
                )

                // Subtle soft warm rosy cheeks
                val cheekAlpha = if (mood == HudhudMood.HAPPY) 0.36f else 0.24f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF7A7A).copy(alpha = cheekAlpha), Color.Transparent),
                        center = Offset(cx - 22f * unit, headCy + 9f * unit),
                        radius = 11f * unit
                    ),
                    topLeft = Offset(cx - 32f * unit, headCy + 3f * unit),
                    size = Size(20f * unit, 12f * unit)
                )
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF7A7A).copy(alpha = cheekAlpha), Color.Transparent),
                        center = Offset(cx + 22f * unit, headCy + 9f * unit),
                        radius = 11f * unit
                    ),
                    topLeft = Offset(cx + 12f * unit, headCy + 3f * unit),
                    size = Size(20f * unit, 12f * unit)
                )

                // Expressive Large Pixar-3D Cartoon Eyes
                drawHudhudEyes(
                    cx = cx,
                    eyeY = headCy - 1.5f * unit,
                    unit = unit,
                    mood = mood,
                    blink = effectiveBlink
                )

                // Cute Smooth Sculpted Hoopoe Beak
                drawHudhudBeak(
                    cx = cx,
                    beakY = headCy + 10.5f * unit,
                    unit = unit,
                    mood = mood
                )
            }
        }
    }
}

private fun DrawScope.drawHoopoeCrownCrest(
    cx: Float,
    crownBaseY: Float,
    unit: Float,
    swayDeg: Float,
    spread: Float
) {
    // 5 sculpted fanned feathers curving gracefully like a royal golden-emerald fan crown
    val angles = listOf(-46f, -23f, 0f, 23f, 46f)
    val lengths = listOf(30f, 36f, 40f, 36f, 30f)

    angles.forEachIndexed { idx, baseAngle ->
        val angle = baseAngle * spread + swayDeg * (0.55f + (idx % 3) * 0.2f)
        val featherLen = lengths[idx] * unit
        val featherW = 10.5f * unit

        rotate(degrees = angle, pivot = Offset(cx, crownBaseY + 4f * unit)) {
            val featherPath = Path().apply {
                moveTo(cx - featherW * 0.36f, crownBaseY + 5f * unit)
                cubicTo(
                    cx - featherW * 0.65f, crownBaseY - featherLen * 0.45f,
                    cx - featherW * 0.50f, crownBaseY - featherLen * 0.92f,
                    cx, crownBaseY - featherLen
                )
                cubicTo(
                    cx + featherW * 0.50f, crownBaseY - featherLen * 0.92f,
                    cx + featherW * 0.65f, crownBaseY - featherLen * 0.45f,
                    cx + featherW * 0.36f, crownBaseY + 5f * unit
                )
                close()
            }

            // Golden-amber feather shaft gradient
            drawPath(
                path = featherPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFDE68A),
                        Color(0xFFF5B731),
                        Color(0xFFD97706)
                    ),
                    startY = crownBaseY - featherLen,
                    endY = crownBaseY + 4f * unit
                )
            )

            // Signature Royal Emerald-Obsidian Tip on each crest feather
            val tipPath = Path().apply {
                moveTo(cx - featherW * 0.44f, crownBaseY - featherLen * 0.72f)
                cubicTo(
                    cx - featherW * 0.42f, crownBaseY - featherLen * 0.94f,
                    cx - featherW * 0.16f, crownBaseY - featherLen,
                    cx, crownBaseY - featherLen
                )
                cubicTo(
                    cx + featherW * 0.16f, crownBaseY - featherLen,
                    cx + featherW * 0.42f, crownBaseY - featherLen * 0.94f,
                    cx + featherW * 0.44f, crownBaseY - featherLen * 0.72f
                )
                quadraticTo(
                    cx, crownBaseY - featherLen * 0.65f,
                    cx - featherW * 0.44f, crownBaseY - featherLen * 0.72f
                )
                close()
            }
            drawPath(
                path = tipPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF065F46), Color(0xFF042F25)),
                    startY = crownBaseY - featherLen,
                    endY = crownBaseY - featherLen * 0.66f
                )
            )

            // Delicate ivory-gold accent dot below the emerald tip
            drawCircle(
                color = Color(0xFFFFFBEB).copy(alpha = 0.85f),
                radius = 1.8f * unit,
                center = Offset(cx, crownBaseY - featherLen * 0.61f)
            )
        }
    }
}

private fun DrawScope.drawHudhudWing(
    pivot: Offset,
    unit: Float,
    isLeft: Boolean,
    flapDeg: Float
) {
    val dir = if (isLeft) -1f else 1f
    rotate(degrees = flapDeg, pivot = pivot) {
        val wingPath = Path().apply {
            moveTo(pivot.x, pivot.y - 10f * unit)
            cubicTo(
                pivot.x + dir * 24f * unit, pivot.y - 6f * unit,
                pivot.x + dir * 32f * unit, pivot.y + 18f * unit,
                pivot.x + dir * 16f * unit, pivot.y + 34f * unit
            )
            cubicTo(
                pivot.x + dir * 4f * unit, pivot.y + 38f * unit,
                pivot.x - dir * 4f * unit, pivot.y + 22f * unit,
                pivot.x, pivot.y - 10f * unit
            )
            close()
        }
        drawPath(
            path = wingPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFCE7D2A), Color(0xFF214039), Color(0xFF0D2822)),
                start = Offset(pivot.x, pivot.y - 8f * unit),
                end = Offset(pivot.x + dir * 26f * unit, pivot.y + 34f * unit)
            )
        )
        // Signature Hoopoe creamy-white wing stripes
        drawLine(
            color = Color(0xFFFFF8E7).copy(alpha = 0.90f),
            start = Offset(pivot.x + dir * 8f * unit, pivot.y + 10f * unit),
            end = Offset(pivot.x + dir * 21f * unit, pivot.y + 14f * unit),
            strokeWidth = 3.2f * unit,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFFF8E7).copy(alpha = 0.85f),
            start = Offset(pivot.x + dir * 7f * unit, pivot.y + 20f * unit),
            end = Offset(pivot.x + dir * 19f * unit, pivot.y + 24f * unit),
            strokeWidth = 2.8f * unit,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawHudhudEyes(
    cx: Float,
    eyeY: Float,
    unit: Float,
    mood: HudhudMood,
    blink: Float
) {
    val spread = 15.5f * unit

    if (mood == HudhudMood.HAPPY) {
        // Joyful upward crescent eyes
        for (sign in listOf(-1f, 1f)) {
            val ex = cx + sign * spread
            val arc = Path().apply {
                moveTo(ex - 7.5f * unit, eyeY + 1.5f * unit)
                cubicTo(
                    ex - 4.5f * unit, eyeY - 6.5f * unit,
                    ex + 4.5f * unit, eyeY - 6.5f * unit,
                    ex + 7.5f * unit, eyeY + 1.5f * unit
                )
            }
            drawPath(
                path = arc,
                color = Color(0xFF2B180E),
                style = Stroke(width = 3.5f * unit, cap = StrokeCap.Round)
            )
        }
        return
    }

    val eyeR = 9.4f * unit
    val gazeDx = when (mood) {
        HudhudMood.LISTENING -> 1.8f * unit
        HudhudMood.ENCOURAGING -> -0.8f * unit
        else -> 0f
    }
    val gazeDy = when (mood) {
        HudhudMood.LISTENING -> -1.2f * unit
        else -> 0f
    }

    for (sign in listOf(-1f, 1f)) {
        val ex = cx + sign * spread
        // Soft socket outline
        drawCircle(
            color = Color(0xFFB5661E).copy(alpha = 0.28f),
            radius = eyeR * 1.12f,
            center = Offset(ex, eyeY)
        )
        // Bright sculpted sclera
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFEDF2F7), Color.White),
                startY = eyeY - eyeR,
                endY = eyeY + eyeR
            ),
            radius = eyeR,
            center = Offset(ex, eyeY)
        )

        if (blink < 0.85f) {
            val irisCenter = Offset(ex + gazeDx, eyeY + gazeDy)
            // Warm chestnut-gold Pixar iris
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF8C5220), Color(0xFF47240E), Color(0xFF1F0E05)),
                    center = Offset(irisCenter.x, irisCenter.y + 1.4f * unit),
                    radius = eyeR * 0.78f
                ),
                radius = eyeR * 0.68f,
                center = irisCenter
            )
            // Deep pupil
            drawCircle(
                color = Color(0xFF120804),
                radius = eyeR * 0.38f,
                center = irisCenter
            )
            // Dual white glints
            drawCircle(
                color = Color.White.copy(alpha = 0.96f),
                radius = 2.4f * unit,
                center = Offset(irisCenter.x - 2.3f * unit, irisCenter.y - 2.4f * unit)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.82f),
                radius = 1.0f * unit,
                center = Offset(irisCenter.x + 2.1f * unit, irisCenter.y + 2.0f * unit)
            )
        }

        // Periodic blink lid
        if (blink > 0.02f) {
            val lidH = eyeR * 2f * blink.coerceIn(0f, 1f)
            drawRect(
                color = Color(0xFFE79D45),
                topLeft = Offset(ex - eyeR * 1.05f, eyeY - eyeR * 1.05f),
                size = Size(eyeR * 2.1f, lidH + 1f * unit)
            )
            val lidY = eyeY - eyeR + lidH
            drawLine(
                color = Color(0xFF3E2212),
                start = Offset(ex - eyeR * 0.85f, lidY),
                end = Offset(ex + eyeR * 0.85f, lidY),
                strokeWidth = 2.2f * unit,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawHudhudBeak(
    cx: Float,
    beakY: Float,
    unit: Float,
    mood: HudhudMood
) {
    // Upper soft sculpted cute beak
    val upperBeak = Path().apply {
        moveTo(cx - 7.5f * unit, beakY - 2f * unit)
        cubicTo(
            cx - 3f * unit, beakY - 7f * unit,
            cx + 3f * unit, beakY - 7f * unit,
            cx + 7.5f * unit, beakY - 2f * unit
        )
        cubicTo(
            cx + 4.5f * unit, beakY + 3.5f * unit,
            cx + 1.5f * unit, beakY + 6.5f * unit,
            cx, beakY + 7.5f * unit
        )
        cubicTo(
            cx - 1.5f * unit, beakY + 6.5f * unit,
            cx - 4.5f * unit, beakY + 3.5f * unit,
            cx - 7.5f * unit, beakY - 2f * unit
        )
        close()
    }

    // Open joyful beak hint on HAPPY / ENCOURAGING
    if (mood == HudhudMood.HAPPY || mood == HudhudMood.ENCOURAGING) {
        val openMouth = Path().apply {
            moveTo(cx - 5.2f * unit, beakY + 1.5f * unit)
            quadraticTo(cx, beakY + 11.5f * unit, cx + 5.2f * unit, beakY + 1.5f * unit)
            close()
        }
        drawPath(openMouth, color = Color(0xFF9B2C2C))
        drawOval(
            color = Color(0xFFFF8A8A),
            topLeft = Offset(cx - 2.8f * unit, beakY + 4.2f * unit),
            size = Size(5.6f * unit, 3.4f * unit)
        )
    }

    drawPath(
        path = upperBeak,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFD166), Color(0xFFF59E0B), Color(0xFFC26A0A)),
            startY = beakY - 6f * unit,
            endY = beakY + 8f * unit
        )
    )
    drawPath(
        path = upperBeak,
        color = Color(0xFF8C4607).copy(alpha = 0.45f),
        style = Stroke(width = 1.2f * unit, join = StrokeJoin.Round)
    )
    // Specular beak dot
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = 1.7f * unit,
        center = Offset(cx - 1.8f * unit, beakY - 2.2f * unit)
    )
}

private fun DrawScope.drawHudhudFeet(
    cx: Float,
    footY: Float,
    unit: Float
) {
    for (sign in listOf(-1f, 1f)) {
        val fx = cx + sign * 14f * unit
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFF59E0B), Color(0xFFB45309)),
                startY = footY - 4f * unit,
                endY = footY + 7f * unit
            ),
            topLeft = Offset(fx - 8.5f * unit, footY - 3f * unit),
            size = Size(17f * unit, 9f * unit)
        )
    }
}
