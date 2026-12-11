package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive state machine for the 3D Pixar / Chibi-3D cartoon youth mascot
 * on the School Activation Gate ("رمز المدرسة") screen.
 */
enum class LoginMascotMood {
    IDLE,
    PEEKING_TYPING,
    CHECKING,
    ERROR_SURPRISED,
    ERROR_SAD,
    ERROR_CONFUSED,
    ERROR_DISAPPOINTED,
    SUCCESS
}

enum class LoginMascotOutfit {
    STUDENT_DEFAULT,
    ENGINEER_MAINTENANCE,
    SECURITY_SUSPENDED
}

@Composable
fun LoginWelcomeMascot3D(
    mood: LoginMascotMood,
    schoolCodeLength: Int,
    reactionNonce: Int,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 196.dp,
    outfit: LoginMascotOutfit = LoginMascotOutfit.STUDENT_DEFAULT
) {
    val infinite = rememberInfiniteTransition(label = "youth_mascot_infinite")

    val breathPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_phase"
    )

    val waveAngle by infinite.animateFloat(
        initialValue = -15f,
        targetValue = 17f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_angle"
    )

    val scanPhase by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 920, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "checking_scan"
    )

    val gearSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gear_spin"
    )

    val auraPulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    val questionBob by infinite.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 740, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "question_bob"
    )

    // Natural periodic eye blinking every ~3.2 - 4.0 seconds
    val blinkAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(3100L, 4100L))
            blinkAnim.animateTo(1f, tween(70, easing = LinearEasing))
            delay(40L)
            blinkAnim.animateTo(0f, tween(110, easing = FastOutSlowInEasing))
        }
    }

    // Physical lean/drop closer to the school code field when peeking/typing
    val peekDropDp by animateDpAsState(
        targetValue = when (mood) {
            LoginMascotMood.PEEKING_TYPING -> 12.dp
            LoginMascotMood.ERROR_SAD -> 4.dp
            else -> 0.dp
        },
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "peek_drop_dp"
    )

    val peekScale by animateFloatAsState(
        targetValue = when (mood) {
            LoginMascotMood.PEEKING_TYPING -> 1.09f
            LoginMascotMood.CHECKING -> 1.03f
            LoginMascotMood.ERROR_SAD -> 0.96f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "peek_scale"
    )

    val targetHeadTilt = if (outfit != LoginMascotOutfit.STUDENT_DEFAULT) {
        if (mood == LoginMascotMood.CHECKING) scanPhase * 4.5f else (breathPhase - 0.5f) * 4f
    } else when (mood) {
        LoginMascotMood.CHECKING -> -9f
        LoginMascotMood.ERROR_CONFUSED -> 13f
        LoginMascotMood.ERROR_DISAPPOINTED -> -7f
        LoginMascotMood.ERROR_SAD -> -4f
        LoginMascotMood.PEEKING_TYPING -> {
            val progress = (schoolCodeLength.coerceAtMost(10) / 10f)
            -5f + progress * 10f
        }
        LoginMascotMood.SUCCESS -> 3f
        else -> 0f
    }
    val headTiltDeg by animateFloatAsState(
        targetValue = targetHeadTilt,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "head_tilt"
    )

    val targetGazeX = if (outfit == LoginMascotOutfit.ENGINEER_MAINTENANCE) {
        scanPhase * 0.42f
    } else when (mood) {
        LoginMascotMood.PEEKING_TYPING -> {
            val progress = (schoolCodeLength.coerceAtMost(10) / 10f)
            -0.65f + progress * 1.3f
        }
        LoginMascotMood.CHECKING -> scanPhase * 0.72f
        LoginMascotMood.ERROR_CONFUSED -> 0.35f
        LoginMascotMood.ERROR_DISAPPOINTED -> -0.18f
        else -> 0f
    }
    val targetGazeY = when (mood) {
        LoginMascotMood.PEEKING_TYPING -> 0.80f
        LoginMascotMood.CHECKING -> -0.34f
        LoginMascotMood.ERROR_SAD -> 0.52f
        LoginMascotMood.ERROR_CONFUSED -> -0.22f
        LoginMascotMood.ERROR_DISAPPOINTED -> 0.20f
        else -> 0f
    }

    val gazeX by animateFloatAsState(
        targetValue = targetGazeX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "gaze_x"
    )
    val gazeY by animateFloatAsState(
        targetValue = targetGazeY,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "gaze_y"
    )

    // Subtle encouraging nod on each typed character
    val typingNodY = remember { Animatable(0f) }
    LaunchedEffect(schoolCodeLength) {
        if (schoolCodeLength > 0 && mood == LoginMascotMood.PEEKING_TYPING) {
            typingNodY.snapTo(0f)
            typingNodY.animateTo(4.2f, tween(65, easing = FastOutSlowInEasing))
            typingNodY.animateTo(
                0f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    // One-shot reactive kinetic animations driven by mood + reactionNonce
    val shakeOffsetX = remember { Animatable(0f) }
    val recoilOffsetY = remember { Animatable(0f) }
    val tuftPop = remember { Animatable(0f) }
    val jumpOffsetY = remember { Animatable(0f) }
    val squashX = remember { Animatable(1f) }
    val stretchY = remember { Animatable(1f) }
    val confettiProgress = remember { Animatable(0f) }
    val tearProgress = remember { Animatable(0f) }
    val sadDroop = remember { Animatable(0f) }

    LaunchedEffect(mood, reactionNonce) {
        // Reset previous transient values cleanly
        shakeOffsetX.stop()
        recoilOffsetY.stop()
        tuftPop.stop()
        jumpOffsetY.stop()
        squashX.stop()
        stretchY.stop()
        confettiProgress.stop()
        tearProgress.stop()
        sadDroop.stop()

        when (mood) {
            LoginMascotMood.ERROR_SURPRISED -> {
                confettiProgress.snapTo(0f)
                tearProgress.snapTo(0f)
                sadDroop.animateTo(0f, tween(140))
                launch {
                    recoilOffsetY.animateTo(-10f, tween(85, easing = FastOutSlowInEasing))
                    recoilOffsetY.animateTo(
                        0f,
                        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                    )
                }
                launch {
                    tuftPop.animateTo(1.15f, tween(90, easing = FastOutSlowInEasing))
                    tuftPop.animateTo(
                        0.55f,
                        spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
                launch {
                    squashX.animateTo(0.92f, tween(80))
                    squashX.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    stretchY.animateTo(1.09f, tween(80))
                    stretchY.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
                }
                shakeOffsetX.animateTo(-6.5f, tween(50))
                shakeOffsetX.animateTo(6.5f, tween(55))
                shakeOffsetX.animateTo(-3.5f, tween(50))
                shakeOffsetX.animateTo(0f, tween(60))
            }

            LoginMascotMood.ERROR_SAD -> {
                confettiProgress.snapTo(0f)
                tuftPop.animateTo(0f, tween(160))
                shakeOffsetX.animateTo(0f, tween(120))
                launch {
                    sadDroop.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                }
                launch {
                    recoilOffsetY.animateTo(5.5f, tween(320, easing = FastOutSlowInEasing))
                }
                launch {
                    tearProgress.snapTo(0f)
                    tearProgress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                }
            }

            LoginMascotMood.ERROR_CONFUSED -> {
                confettiProgress.snapTo(0f)
                tearProgress.snapTo(0f)
                sadDroop.animateTo(0f, tween(140))
                tuftPop.animateTo(0.25f, tween(180))
                recoilOffsetY.animateTo(0f, tween(140))
                shakeOffsetX.animateTo(-11f, tween(65))
                shakeOffsetX.animateTo(11f, tween(75))
                shakeOffsetX.animateTo(-8f, tween(70))
                shakeOffsetX.animateTo(8f, tween(70))
                shakeOffsetX.animateTo(-4f, tween(60))
                shakeOffsetX.animateTo(0f, tween(70))
            }

            LoginMascotMood.ERROR_DISAPPOINTED -> {
                confettiProgress.snapTo(0f)
                tearProgress.snapTo(0f)
                tuftPop.animateTo(0f, tween(180))
                shakeOffsetX.animateTo(0f, tween(120))
                launch {
                    sadDroop.animateTo(0.55f, tween(260, easing = FastOutSlowInEasing))
                }
                launch {
                    recoilOffsetY.animateTo(4.5f, tween(170, easing = FastOutSlowInEasing))
                    recoilOffsetY.animateTo(2f, tween(220, easing = FastOutSlowInEasing))
                }
            }

            LoginMascotMood.SUCCESS -> {
                tearProgress.snapTo(0f)
                sadDroop.snapTo(0f)
                shakeOffsetX.snapTo(0f)
                recoilOffsetY.snapTo(0f)
                confettiProgress.snapTo(0f)

                // Elastic Spring jump with Squash & Stretch
                launch {
                    squashX.animateTo(1.14f, tween(80))
                    squashX.animateTo(0.89f, tween(145, easing = FastOutSlowInEasing))
                    squashX.animateTo(1.08f, tween(100))
                    squashX.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    )
                }
                launch {
                    stretchY.animateTo(0.86f, tween(80))
                    stretchY.animateTo(1.15f, tween(145, easing = FastOutSlowInEasing))
                    stretchY.animateTo(0.92f, tween(100))
                    stretchY.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    )
                }
                launch {
                    tuftPop.animateTo(0.9f, tween(140))
                    tuftPop.animateTo(0.15f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
                }
                launch {
                    jumpOffsetY.animateTo(5f, tween(80))
                    jumpOffsetY.animateTo(-21f, tween(160, easing = FastOutSlowInEasing))
                    jumpOffsetY.animateTo(
                        0f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                    )
                }
                launch {
                    delay(90L)
                    confettiProgress.animateTo(1f, tween(640, easing = FastOutSlowInEasing))
                }
            }

            else -> {
                confettiProgress.snapTo(0f)
                tearProgress.animateTo(0f, tween(140))
                launch { sadDroop.animateTo(0f, tween(200)) }
                launch { tuftPop.animateTo(0f, tween(200)) }
                launch { shakeOffsetX.animateTo(0f, tween(160)) }
                launch { recoilOffsetY.animateTo(0f, tween(180)) }
                launch { jumpOffsetY.animateTo(0f, tween(180)) }
                launch { squashX.animateTo(1f, tween(180)) }
                launch { stretchY.animateTo(1f, tween(180)) }
            }
        }
    }

    val effectiveBlink = when (mood) {
        LoginMascotMood.SUCCESS,
        LoginMascotMood.ERROR_SURPRISED -> 0f
        LoginMascotMood.ERROR_DISAPPOINTED -> 0.48f
        else -> blinkAnim.value
    }

    Box(
        modifier = modifier
            .size(size)
            .offset(y = peekDropDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = peekScale * squashX.value
                    scaleY = peekScale * stretchY.value
                }
                .testTag("school_security_gate_canvas")
        ) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val unit = minOf(w, h) / 200f

            val breathOffset = (breathPhase - 0.5f) * 3.2f * unit
            val totalY = breathOffset +
                (recoilOffsetY.value + jumpOffsetY.value + typingNodY.value) * unit
            val totalX = shakeOffsetX.value * unit

            // 1. Adaptive Soft Background Aura (Light / Dark)
            drawAdaptiveAura(
                cx = cx,
                cy = h * 0.49f,
                unit = unit,
                pulse = auraPulse,
                mood = mood,
                isDarkTheme = isDarkTheme
            )

            if (outfit == LoginMascotOutfit.ENGINEER_MAINTENANCE) {
                drawSoftMaintenanceGears3D(cx = cx, cy = h * 0.34f, unit = unit, spinDeg = gearSpin, isDarkTheme = isDarkTheme)
            }

            // 2. Dynamic Ground Shadow responding to jumping & leaning closer
            val jumpLiftRatio = (-jumpOffsetY.value / 24f).coerceIn(0f, 1f)
            val shadowScale = (1f - jumpLiftRatio * 0.34f) * (if (mood == LoginMascotMood.PEEKING_TYPING) 1.08f else 1f)
            val shadowAlpha = ((if (isDarkTheme) 0.44f else 0.17f) * (1f - jumpLiftRatio * 0.45f)).coerceIn(0.05f, 0.5f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDarkTheme) Color(0xFF010B07).copy(alpha = shadowAlpha)
                        else Color(0xFF0B3D2E).copy(alpha = shadowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.905f),
                    radius = 58f * unit * shadowScale
                ),
                topLeft = Offset(cx - 56f * unit * shadowScale, h * 0.855f),
                size = Size(112f * unit * shadowScale, 20f * unit * shadowScale)
            )

            // 3. Main 3D Pixar / Chibi-3D Youth Character
            translate(left = totalX, top = totalY) {
                val shoulderDroop = sadDroop.value * 4.5f * unit

                // Back Hair Volume (sits behind head & shoulders)
                rotate(
                    degrees = headTiltDeg,
                    pivot = Offset(cx, h * 0.53f)
                ) {
                    drawBackHair3D(cx = cx, cy = h * 0.44f, unit = unit)
                }

                // Modern Emerald Youth Sweater + Crisp White Shirt Collar + Gold Academic Badge
                drawYouthTorsoAndAttire3D(
                    cx = cx,
                    shoulderY = h * 0.655f + shoulderDroop,
                    unit = unit,
                    isDarkTheme = isDarkTheme,
                    outfit = outfit
                )

                // Back/Resting Hands (drawn before or after depending on pose)
                if (mood != LoginMascotMood.ERROR_DISAPPOINTED) {
                    drawCoordinatedHands3D(
                        cx = cx,
                        shoulderY = h * 0.665f + shoulderDroop,
                        unit = unit,
                        mood = mood,
                        waveAngle = waveAngle,
                        breathPhase = breathPhase,
                        drawFrontOverlayOnly = false,
                        outfit = outfit
                    )
                }

                // Sculpted 3D Head, Ears, Face, Hair, Eyes, Brows & Morphing Mouth
                rotate(
                    degrees = headTiltDeg,
                    pivot = Offset(cx, h * 0.57f + shoulderDroop * 0.4f)
                ) {
                    val headCy = h * 0.435f + shoulderDroop * 0.45f + (if (outfit == LoginMascotOutfit.ENGINEER_MAINTENANCE) 5f * unit else 0f)

                    drawYouthEars3D(cx = cx, cy = headCy, unit = unit)
                    drawYouthFace3D(
                        cx = cx,
                        cy = headCy,
                        unit = unit,
                        mood = mood,
                        isDarkTheme = isDarkTheme
                    )
                    drawPixarEyes3D(
                        cx = cx,
                        cy = headCy,
                        unit = unit,
                        mood = mood,
                        gazeX = gazeX,
                        gazeY = gazeY,
                        blink = effectiveBlink,
                        tearProgress = tearProgress.value
                    )
                    drawYouthNose3D(cx = cx, cy = headCy, unit = unit)
                    drawYouthMouth3D(
                        cx = cx,
                        cy = headCy,
                        unit = unit,
                        mood = mood
                    )
                    drawYouthEyebrows3D(
                        cx = cx,
                        cy = headCy,
                        unit = unit,
                        mood = mood
                    )
                    drawVolumetricFrontHair3D(
                        cx = cx,
                        cy = headCy,
                        unit = unit,
                        tuftPop = tuftPop.value,
                        breathPhase = breathPhase
                    )
                    if (outfit == LoginMascotOutfit.ENGINEER_MAINTENANCE) {
                        drawEngineerHardHat3D(cx = cx, cy = headCy, unit = unit)
                    }
                }

                // Foreground hand overlay when hand rises to forehead/cheek or peeks forward
                if (mood == LoginMascotMood.ERROR_DISAPPOINTED ||
                    mood == LoginMascotMood.PEEKING_TYPING ||
                    mood == LoginMascotMood.CHECKING
                ) {
                    drawCoordinatedHands3D(
                        cx = cx,
                        shoulderY = h * 0.665f + shoulderDroop,
                        unit = unit,
                        mood = mood,
                        waveAngle = waveAngle,
                        breathPhase = breathPhase,
                        drawFrontOverlayOnly = true,
                        outfit = outfit
                    )
                }
            }

            if (outfit == LoginMascotOutfit.SECURITY_SUSPENDED) {
                drawFloatingSecurityShield3D(x = cx + 62f * unit, y = h * 0.28f + breathOffset, unit = unit)
            }

            // 4. Floating Canvas-drawn Arabic Question Mark "؟" in ERROR_CONFUSED
            if (mood == LoginMascotMood.ERROR_CONFUSED) {
                drawFloatingArabicQuestionMark(
                    x = cx + 61f * unit,
                    y = h * 0.23f + questionBob * unit,
                    unit = unit,
                    isDarkTheme = isDarkTheme
                )
            }

            // 5. Golden & Emerald Celebration Stars + Confetti Burst in SUCCESS
            if (mood == LoginMascotMood.SUCCESS && confettiProgress.value > 0.01f) {
                drawSuccessCelebrationBurst(
                    cx = cx,
                    cy = h * 0.42f,
                    unit = unit,
                    progress = confettiProgress.value
                )
            }
        }
    }
}

private fun DrawScope.drawAdaptiveAura(
    cx: Float,
    cy: Float,
    unit: Float,
    pulse: Float,
    mood: LoginMascotMood,
    isDarkTheme: Boolean
) {
    val primaryAura = when (mood) {
        LoginMascotMood.SUCCESS -> Color(0xFF10B981)
        LoginMascotMood.ERROR_SURPRISED,
        LoginMascotMood.ERROR_CONFUSED,
        LoginMascotMood.ERROR_DISAPPOINTED -> Color(0xFFF59E0B)
        LoginMascotMood.ERROR_SAD -> Color(0xFF38BDF8)
        else -> Color(0xFF0F9D58)
    }
    val secondaryGold = Color(0xFFFBBF24)

    val outerAlpha = if (isDarkTheme) 0.28f else 0.16f
    val innerAlpha = if (isDarkTheme) 0.20f else 0.12f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryAura.copy(alpha = outerAlpha),
                secondaryGold.copy(alpha = innerAlpha * 0.7f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = 86f * unit * pulse
        ),
        radius = 86f * unit * pulse,
        center = Offset(cx, cy)
    )

    // Subtle soft circular pedestal glow behind character
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isDarkTheme) Color(0xFF15382B).copy(alpha = 0.55f)
                else Color(0xFFE6F7EE).copy(alpha = 0.78f),
                Color.Transparent
            ),
            center = Offset(cx, cy + 4f * unit),
            radius = 68f * unit
        ),
        radius = 68f * unit,
        center = Offset(cx, cy + 4f * unit)
    )
}

private fun DrawScope.drawYouthTorsoAndAttire3D(
    cx: Float,
    shoulderY: Float,
    unit: Float,
    isDarkTheme: Boolean,
    outfit: LoginMascotOutfit = LoginMascotOutfit.STUDENT_DEFAULT
) {
    // 3D Sculpted Neck with warm under-chin shadow
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFC88760),
                Color(0xFFEBB48D),
                Color(0xFFF5C8A3)
            ),
            startY = shoulderY - 15f * unit,
            endY = shoulderY + 10f * unit
        ),
        topLeft = Offset(cx - 11.5f * unit, shoulderY - 14f * unit),
        size = Size(23f * unit, 23f * unit),
        cornerRadius = CornerRadius(10f * unit, 10f * unit)
    )

    // Modern Emerald Youth Sweater / Smart Casual Jacket Silhouette
    val sweaterPath = Path().apply {
        moveTo(cx - 46f * unit, shoulderY + 46f * unit)
        cubicTo(
            cx - 47f * unit, shoulderY + 14f * unit,
            cx - 38f * unit, shoulderY - 1f * unit,
            cx - 16f * unit, shoulderY - 2f * unit
        )
        lineTo(cx + 16f * unit, shoulderY - 2f * unit)
        cubicTo(
            cx + 38f * unit, shoulderY - 1f * unit,
            cx + 47f * unit, shoulderY + 14f * unit,
            cx + 46f * unit, shoulderY + 46f * unit
        )
        cubicTo(
            cx + 30f * unit, shoulderY + 53f * unit,
            cx - 30f * unit, shoulderY + 53f * unit,
            cx - 46f * unit, shoulderY + 46f * unit
        )
        close()
    }

    drawPath(
        path = sweaterPath,
        brush = Brush.radialGradient(
            colors = when (outfit) {
                LoginMascotOutfit.SECURITY_SUSPENDED -> listOf(
                    Color(0xFF475569),
                    Color(0xFF334155),
                    Color(0xFF1E293B),
                    Color(0xFF0F172A)
                )
                LoginMascotOutfit.ENGINEER_MAINTENANCE -> listOf(
                    Color(0xFF14B8A6),
                    Color(0xFF0D9488),
                    Color(0xFF0F766E),
                    Color(0xFF115E59)
                )
                LoginMascotOutfit.STUDENT_DEFAULT -> listOf(
                    Color(0xFF1CC978),
                    Color(0xFF0F9D58),
                    Color(0xFF087443),
                    Color(0xFF065F46)
                )
            },
            center = Offset(cx - 16f * unit, shoulderY + 8f * unit),
            radius = 68f * unit
        )
    )

    // Subtle rim light on shoulders for genuine 3D separation
    drawPath(
        path = sweaterPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF6EE7B7).copy(alpha = if (isDarkTheme) 0.45f else 0.35f),
                Color.Transparent,
                Color(0xFF022C22).copy(alpha = 0.25f)
            ),
            start = Offset(cx - 45f * unit, shoulderY),
            end = Offset(cx + 45f * unit, shoulderY + 48f * unit)
        ),
        style = Stroke(width = 1.6f * unit)
    )

    // Crisp White Shirt V-Collar inside sweater neckline
    val collarBg = Path().apply {
        moveTo(cx - 15f * unit, shoulderY - 2.5f * unit)
        lineTo(cx, shoulderY + 15.5f * unit)
        lineTo(cx + 15f * unit, shoulderY - 2.5f * unit)
        close()
    }
    drawPath(
        path = collarBg,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE6EEF2)),
            startY = shoulderY - 2f * unit,
            endY = shoulderY + 16f * unit
        )
    )

    // Left & Right Folded Shirt Collar Flaps
    val leftFlap = Path().apply {
        moveTo(cx - 14.5f * unit, shoulderY - 3.5f * unit)
        lineTo(cx - 2.5f * unit, shoulderY + 8.5f * unit)
        lineTo(cx - 18.5f * unit, shoulderY + 9.5f * unit)
        close()
    }
    val rightFlap = Path().apply {
        moveTo(cx + 14.5f * unit, shoulderY - 3.5f * unit)
        lineTo(cx + 2.5f * unit, shoulderY + 8.5f * unit)
        lineTo(cx + 18.5f * unit, shoulderY + 9.5f * unit)
        close()
    }
    drawPath(leftFlap, color = Color(0xFFFAFDFC))
    drawPath(rightFlap, color = Color(0xFFF0F6F4))

    // Sweater ribbed V-neck trim
    val vTrim = Path().apply {
        moveTo(cx - 18f * unit, shoulderY - 1f * unit)
        quadraticTo(cx - 8f * unit, shoulderY + 13f * unit, cx, shoulderY + 18.5f * unit)
        quadraticTo(cx + 8f * unit, shoulderY + 13f * unit, cx + 18f * unit, shoulderY - 1f * unit)
    }
    drawPath(
        path = vTrim,
        color = Color(0xFF065F46),
        style = Stroke(width = 3.2f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = vTrim,
        color = Color(0xFF34D399).copy(alpha = 0.55f),
        style = Stroke(width = 1.1f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Small Golden Academic Crest Pin on left chest
    val pinCx = cx + 19.5f * unit
    val pinCy = shoulderY + 20f * unit
    val shieldPath = Path().apply {
        moveTo(pinCx, pinCy - 6.2f * unit)
        lineTo(pinCx + 5.2f * unit, pinCy - 4.0f * unit)
        lineTo(pinCx + 4.6f * unit, pinCy + 1.8f * unit)
        quadraticTo(pinCx, pinCy + 6.4f * unit, pinCx, pinCy + 6.4f * unit)
        quadraticTo(pinCx, pinCy + 6.4f * unit, pinCx - 4.6f * unit, pinCy + 1.8f * unit)
        lineTo(pinCx - 5.2f * unit, pinCy - 4.0f * unit)
        close()
    }
    drawPath(
        path = shieldPath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF3B0), Color(0xFFF59E0B), Color(0xFFB45309)),
            center = Offset(pinCx - 1.5f * unit, pinCy - 2f * unit),
            radius = 8.5f * unit
        )
    )
    drawCircle(
        color = Color(0xFF065F46),
        radius = 1.9f * unit,
        center = Offset(pinCx, pinCy)
    )
    drawCircle(
        color = Color(0xFFFEF08A),
        radius = 0.85f * unit,
        center = Offset(pinCx - 0.5f * unit, pinCy - 0.5f * unit)
    )

    if (outfit == LoginMascotOutfit.ENGINEER_MAINTENANCE) {
        // High-visibility 3D safety vest reflective straps & chest band
        val stripeBrush = Brush.horizontalGradient(listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFFDE047)))
        drawRoundRect(
            brush = stripeBrush,
            topLeft = Offset(cx - 34f * unit, shoulderY + 32f * unit),
            size = Size(68f * unit, 6.2f * unit),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
        drawRoundRect(
            color = Color(0xFFFFFFFF).copy(alpha = 0.55f),
            topLeft = Offset(cx - 33f * unit, shoulderY + 33.4f * unit),
            size = Size(66f * unit, 1.8f * unit),
            cornerRadius = CornerRadius(2f * unit, 2f * unit)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFEAB308))),
            topLeft = Offset(cx - 27f * unit, shoulderY + 4f * unit),
            size = Size(6.5f * unit, 29f * unit),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFEAB308))),
            topLeft = Offset(cx + 20.5f * unit, shoulderY + 4f * unit),
            size = Size(6.5f * unit, 29f * unit),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
    }
}

private fun DrawScope.drawBackHair3D(
    cx: Float,
    cy: Float,
    unit: Float
) {
    val backHairPath = Path().apply {
        moveTo(cx - 48f * unit, cy + 5f * unit)
        cubicTo(
            cx - 54f * unit, cy - 34f * unit,
            cx - 32f * unit, cy - 58f * unit,
            cx, cy - 57f * unit
        )
        cubicTo(
            cx + 34f * unit, cy - 58f * unit,
            cx + 55f * unit, cy - 32f * unit,
            cx + 48f * unit, cy + 6f * unit
        )
        cubicTo(
            cx + 45f * unit, cy + 20f * unit,
            cx + 36f * unit, cy + 26f * unit,
            cx + 28f * unit, cy + 24f * unit
        )
        lineTo(cx - 28f * unit, cy + 24f * unit)
        cubicTo(
            cx - 37f * unit, cy + 26f * unit,
            cx - 45f * unit, cy + 19f * unit,
            cx - 48f * unit, cy + 5f * unit
        )
        close()
    }
    drawPath(
        path = backHairPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF3A1F14), Color(0xFF231109)),
            startY = cy - 58f * unit,
            endY = cy + 26f * unit
        )
    )
}

private fun DrawScope.drawYouthEars3D(
    cx: Float,
    cy: Float,
    unit: Float
) {
    val earY = cy + 6f * unit
    val earOffsetX = 43.5f * unit
    // Left Ear
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD8B8), Color(0xFFE7A982), Color(0xFFD08D67)),
            center = Offset(cx - earOffsetX - 1f * unit, earY - 2f * unit),
            radius = 12f * unit
        ),
        topLeft = Offset(cx - earOffsetX - 8f * unit, earY - 10f * unit),
        size = Size(16f * unit, 20f * unit)
    )
    drawOval(
        color = Color(0xFFCF8A66).copy(alpha = 0.55f),
        topLeft = Offset(cx - earOffsetX - 4f * unit, earY - 5f * unit),
        size = Size(8f * unit, 10.5f * unit)
    )

    // Right Ear
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD6B5), Color(0xFFE4A57E), Color(0xFFCC8862)),
            center = Offset(cx + earOffsetX - 1f * unit, earY - 2f * unit),
            radius = 12f * unit
        ),
        topLeft = Offset(cx + earOffsetX - 8f * unit, earY - 10f * unit),
        size = Size(16f * unit, 20f * unit)
    )
    drawOval(
        color = Color(0xFFCA8561).copy(alpha = 0.55f),
        topLeft = Offset(cx + earOffsetX - 4f * unit, earY - 5f * unit),
        size = Size(8f * unit, 10.5f * unit)
    )
}

private fun DrawScope.drawYouthFace3D(
    cx: Float,
    cy: Float,
    unit: Float,
    mood: LoginMascotMood,
    isDarkTheme: Boolean
) {
    // Soft Pixar/Chibi-3D youth oval head with warm gentle chin
    val facePath = Path().apply {
        moveTo(cx, cy - 46f * unit)
        cubicTo(
            cx + 35f * unit, cy - 46f * unit,
            cx + 46f * unit, cy - 22f * unit,
            cx + 44f * unit, cy + 6f * unit
        )
        cubicTo(
            cx + 42f * unit, cy + 31f * unit,
            cx + 22f * unit, cy + 47f * unit,
            cx, cy + 48.5f * unit
        )
        cubicTo(
            cx - 22f * unit, cy + 47f * unit,
            cx - 42f * unit, cy + 31f * unit,
            cx - 44f * unit, cy + 6f * unit
        )
        cubicTo(
            cx - 46f * unit, cy - 22f * unit,
            cx - 35f * unit, cy - 46f * unit,
            cx, cy - 46f * unit
        )
        close()
    }

    // Multi-stop radial gradient skin shading (top-left key light -> warm midtone -> jaw contour)
    drawPath(
        path = facePath,
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFFFEFE1),
                0.42f to Color(0xFFFCD5B5),
                0.78f to Color(0xFFF0B78E),
                1.00f to Color(0xFFD9956C)
            ),
            center = Offset(cx - 14f * unit, cy - 16f * unit),
            radius = 74f * unit
        )
    )

    // Subtle soft ambient emerald bounce light along lower-right jaw edge
    drawPath(
        path = facePath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color(0xFF6EE7B7).copy(alpha = if (isDarkTheme) 0.24f else 0.14f)
            ),
            start = Offset(cx - 20f * unit, cy - 20f * unit),
            end = Offset(cx + 44f * unit, cy + 46f * unit)
        ),
        style = Stroke(width = 2.0f * unit)
    )

    // Soft translucent warm rosy cheeks
    val blushAlpha = when (mood) {
        LoginMascotMood.SUCCESS -> 0.36f
        LoginMascotMood.PEEKING_TYPING -> 0.30f
        LoginMascotMood.ERROR_SAD -> 0.16f
        else -> 0.24f
    }
    val cheekY = cy + 16.5f * unit
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF7A7A).copy(alpha = blushAlpha), Color.Transparent),
            center = Offset(cx - 26f * unit, cheekY),
            radius = 13f * unit
        ),
        topLeft = Offset(cx - 38f * unit, cheekY - 8f * unit),
        size = Size(24f * unit, 16f * unit)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF7A7A).copy(alpha = blushAlpha), Color.Transparent),
            center = Offset(cx + 26f * unit, cheekY),
            radius = 13f * unit
        ),
        topLeft = Offset(cx + 14f * unit, cheekY - 8f * unit),
        size = Size(24f * unit, 16f * unit)
    )
}

private fun DrawScope.drawPixarEyes3D(
    cx: Float,
    cy: Float,
    unit: Float,
    mood: LoginMascotMood,
    gazeX: Float,
    gazeY: Float,
    blink: Float,
    tearProgress: Float
) {
    val eyeY = cy + 3.5f * unit
    val eyeSpread = 18.2f * unit

    // Joyful laughing crescent eyes on SUCCESS
    if (mood == LoginMascotMood.SUCCESS) {
        for (sign in listOf(-1f, 1f)) {
            val ex = cx + sign * eyeSpread
            val crescent = Path().apply {
                moveTo(ex - 9.5f * unit, eyeY + 2f * unit)
                cubicTo(
                    ex - 6f * unit, eyeY - 7.5f * unit,
                    ex + 6f * unit, eyeY - 7.5f * unit,
                    ex + 9.5f * unit, eyeY + 2f * unit
                )
            }
            drawPath(
                path = crescent,
                color = Color(0xFF2D1910),
                style = Stroke(width = 4.2f * unit, cap = StrokeCap.Round)
            )
            // Subtle glossy highlight on upper curve
            drawCircle(
                color = Color(0xFFFFFBEB).copy(alpha = 0.65f),
                radius = 1.4f * unit,
                center = Offset(ex - 3f * unit, eyeY - 3.5f * unit)
            )
        }
        return
    }

    val surprisedBoost = if (mood == LoginMascotMood.ERROR_SURPRISED) 1.12f else 1f
    val eyeW = 19.2f * unit * surprisedBoost
    val eyeH = 21.8f * unit * surprisedBoost

    for (sign in listOf(-1f, 1f)) {
        val ex = cx + sign * eyeSpread

        // Soft upper eye socket ambient shadow
        drawOval(
            color = Color(0xFFD4926B).copy(alpha = 0.30f),
            topLeft = Offset(ex - eyeW * 0.54f, eyeY - eyeH * 0.56f),
            size = Size(eyeW * 1.08f, eyeH * 1.12f)
        )

        // Sclera with top soft depth shadow
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE7ECF2), Color(0xFFFFFFFF), Color(0xFFF7F9FC)),
                startY = eyeY - eyeH * 0.5f,
                endY = eyeY + eyeH * 0.5f
            ),
            topLeft = Offset(ex - eyeW * 0.5f, eyeY - eyeH * 0.5f),
            size = Size(eyeW, eyeH)
        )

        if (blink < 0.88f) {
            val irisRadius = (if (mood == LoginMascotMood.ERROR_SURPRISED) 5.7f else 6.6f) * unit
            val pupilRadius = (if (mood == LoginMascotMood.PEEKING_TYPING) 3.9f else 3.4f) * unit

            val maxDx = 3.2f * unit
            val maxDy = 3.2f * unit
            val irisCenter = Offset(
                x = ex + gazeX.coerceIn(-1f, 1f) * maxDx,
                y = eyeY + 0.5f * unit + gazeY.coerceIn(-1f, 1f) * maxDy
            )

            // Rich 3D Hazel-Brown Iris
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF9C5E2D),
                        Color(0xFF5D3214),
                        Color(0xFF2B1508)
                    ),
                    center = Offset(irisCenter.x, irisCenter.y + 1.8f * unit),
                    radius = irisRadius * 1.15f
                ),
                radius = irisRadius,
                center = irisCenter
            )

            // Warm golden-amber lower iris bounce crescent (Pixar signature eye life)
            drawArc(
                color = Color(0xFFE5A45C).copy(alpha = 0.65f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(irisCenter.x - irisRadius * 0.66f, irisCenter.y - irisRadius * 0.66f),
                size = Size(irisRadius * 1.32f, irisRadius * 1.32f),
                style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round)
            )

            // Deep dark pupil
            drawCircle(
                color = Color(0xFF150A05),
                radius = pupilRadius,
                center = irisCenter
            )

            // Dual Crisp White Specular Glints (Large upper-left + small lower-right)
            drawCircle(
                color = Color.White.copy(alpha = 0.96f),
                radius = 2.35f * unit,
                center = Offset(irisCenter.x - 2.3f * unit, irisCenter.y - 2.4f * unit)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = 1.05f * unit,
                center = Offset(irisCenter.x + 2.2f * unit, irisCenter.y + 2.1f * unit)
            )
        }

        // Eyelid closure (periodic natural blink or half-closed ERROR_DISAPPOINTED)
        if (blink > 0.02f) {
            val lidHeight = eyeH * blink.coerceIn(0f, 1f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF6C6A1), Color(0xFFE9AE85)),
                    startY = eyeY - eyeH * 0.56f,
                    endY = eyeY - eyeH * 0.5f + lidHeight
                ),
                topLeft = Offset(ex - eyeW * 0.56f, eyeY - eyeH * 0.56f),
                size = Size(eyeW * 1.12f, lidHeight + 1.5f * unit)
            )
            // Eyelid crease line
            val lidBottomY = eyeY - eyeH * 0.5f + lidHeight
            drawLine(
                color = Color(0xFF331B11),
                start = Offset(ex - eyeW * 0.48f, lidBottomY),
                end = Offset(ex + eyeW * 0.48f, lidBottomY),
                strokeWidth = 2.5f * unit,
                cap = StrokeCap.Round
            )
        }

        // Expressive Upper Eyelash Arch
        val lashPath = Path().apply {
            val topLift = eyeY - eyeH * 0.47f + eyeH * 0.42f * blink.coerceIn(0f, 1f)
            moveTo(ex - eyeW * 0.52f, topLift + 4.5f * unit * (1f - blink))
            cubicTo(
                ex - eyeW * 0.28f, topLift - 2.5f * unit * (1f - blink),
                ex + eyeW * 0.28f, topLift - 2.5f * unit * (1f - blink),
                ex + eyeW * 0.52f, topLift + 4.5f * unit * (1f - blink)
            )
        }
        drawPath(
            path = lashPath,
            color = Color(0xFF2C170E),
            style = Stroke(width = 3.1f * unit, cap = StrokeCap.Round)
        )
    }

    // Small glossy cartoon teardrop at outer corner of right eye in ERROR_SAD
    if (mood == LoginMascotMood.ERROR_SAD && tearProgress > 0.05f) {
        val tearX = cx + eyeSpread + 9.5f * unit
        val tearY = eyeY + 8.5f * unit + tearProgress * 7.5f * unit
        val tearScale = (0.4f + tearProgress * 0.6f).coerceAtMost(1f)
        val tearPath = Path().apply {
            moveTo(tearX, tearY - 5.2f * unit * tearScale)
            cubicTo(
                tearX + 4.5f * unit * tearScale, tearY + 0.5f * unit * tearScale,
                tearX + 4.2f * unit * tearScale, tearY + 5.2f * unit * tearScale,
                tearX, tearY + 5.2f * unit * tearScale
            )
            cubicTo(
                tearX - 4.2f * unit * tearScale, tearY + 5.2f * unit * tearScale,
                tearX - 4.5f * unit * tearScale, tearY + 0.5f * unit * tearScale,
                tearX, tearY - 5.2f * unit * tearScale
            )
            close()
        }
        drawPath(
            path = tearPath,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE0F7FF), Color(0xFF38BDF8), Color(0xFF0284C7)),
                center = Offset(tearX - 1f * unit, tearY),
                radius = 6f * unit
            )
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = 1.2f * unit * tearScale,
            center = Offset(tearX - 1.1f * unit * tearScale, tearY - 0.5f * unit * tearScale)
        )
    }
}

private fun DrawScope.drawYouthNose3D(
    cx: Float,
    cy: Float,
    unit: Float
) {
    val noseY = cy + 15.5f * unit
    // Soft warm underside shadow
    drawOval(
        color = Color(0xFFD6906A).copy(alpha = 0.45f),
        topLeft = Offset(cx - 4.2f * unit, noseY - 1.2f * unit),
        size = Size(8.4f * unit, 4.6f * unit)
    )
    // Cute sculpted cartoon nose curve
    val noseCurve = Path().apply {
        moveTo(cx - 3.2f * unit, noseY - 0.5f * unit)
        quadraticTo(cx, noseY + 2.8f * unit, cx + 3.2f * unit, noseY - 0.5f * unit)
    }
    drawPath(
        path = noseCurve,
        color = Color(0xFFC9805B),
        style = Stroke(width = 1.8f * unit, cap = StrokeCap.Round)
    )
    // Tiny warm specular tip highlight
    drawCircle(
        color = Color(0xFFFFF4EA).copy(alpha = 0.72f),
        radius = 1.5f * unit,
        center = Offset(cx - 0.8f * unit, noseY - 1.4f * unit)
    )
}

private fun DrawScope.drawYouthMouth3D(
    cx: Float,
    cy: Float,
    unit: Float,
    mood: LoginMascotMood
) {
    val mouthY = cy + 28.5f * unit
    val lipDark = Color(0xFF6B2D24)
    val mouthInside = Color(0xFF8C2D2D)
    val tonguePink = Color(0xFFFF858D)

    when (mood) {
        LoginMascotMood.IDLE -> {
            // Warm confident youth smile
            val smile = Path().apply {
                moveTo(cx - 11.5f * unit, mouthY - 1.5f * unit)
                cubicTo(
                    cx - 5f * unit, mouthY + 6.5f * unit,
                    cx + 5f * unit, mouthY + 6.5f * unit,
                    cx + 11.5f * unit, mouthY - 1.5f * unit
                )
            }
            drawPath(
                path = smile,
                color = lipDark,
                style = Stroke(width = 2.8f * unit, cap = StrokeCap.Round)
            )
            // Soft lower-lip highlight
            drawArc(
                color = Color(0xFFFFE4D0).copy(alpha = 0.6f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - 6f * unit, mouthY + 1.2f * unit),
                size = Size(12f * unit, 5.5f * unit),
                style = Stroke(width = 1.3f * unit, cap = StrokeCap.Round)
            )
        }

        LoginMascotMood.PEEKING_TYPING -> {
            // Attentive encouraging eager smile
            val eagerSmile = Path().apply {
                moveTo(cx - 10f * unit, mouthY - 1f * unit)
                cubicTo(
                    cx - 4.5f * unit, mouthY + 7.2f * unit,
                    cx + 4.5f * unit, mouthY + 7.2f * unit,
                    cx + 10f * unit, mouthY - 1f * unit
                )
                quadraticTo(cx, mouthY + 1.2f * unit, cx - 10f * unit, mouthY - 1f * unit)
                close()
            }
            drawPath(eagerSmile, color = mouthInside)
            // Hint of bright upper smile
            drawLine(
                color = Color.White,
                start = Offset(cx - 6.5f * unit, mouthY + 0.6f * unit),
                end = Offset(cx + 6.5f * unit, mouthY + 0.6f * unit),
                strokeWidth = 2.0f * unit,
                cap = StrokeCap.Round
            )
            drawPath(
                path = eagerSmile,
                color = lipDark,
                style = Stroke(width = 2.0f * unit, join = StrokeJoin.Round)
            )
        }

        LoginMascotMood.CHECKING -> {
            // Thoughtful small focused mouth shifted subtly
            val thinkMouth = Path().apply {
                moveTo(cx - 5.5f * unit, mouthY + 1.5f * unit)
                quadraticTo(cx + 1.5f * unit, mouthY - 1.2f * unit, cx + 6.5f * unit, mouthY + 0.5f * unit)
            }
            drawPath(
                path = thinkMouth,
                color = lipDark,
                style = Stroke(width = 2.7f * unit, cap = StrokeCap.Round)
            )
        }

        LoginMascotMood.ERROR_SURPRISED -> {
            // Cartoon rounded "O" mouth
            drawOval(
                color = mouthInside,
                topLeft = Offset(cx - 5.8f * unit, mouthY - 4.5f * unit),
                size = Size(11.6f * unit, 12.8f * unit)
            )
            drawOval(
                color = tonguePink.copy(alpha = 0.8f),
                topLeft = Offset(cx - 3.6f * unit, mouthY + 3.2f * unit),
                size = Size(7.2f * unit, 4.0f * unit)
            )
            drawOval(
                color = lipDark,
                topLeft = Offset(cx - 5.8f * unit, mouthY - 4.5f * unit),
                size = Size(11.6f * unit, 12.8f * unit),
                style = Stroke(width = 2.2f * unit)
            )
        }

        LoginMascotMood.ERROR_SAD -> {
            // Gentle downturned sad arc
            val frown = Path().apply {
                moveTo(cx - 9.5f * unit, mouthY + 4.8f * unit)
                cubicTo(
                    cx - 4f * unit, mouthY - 2.2f * unit,
                    cx + 4f * unit, mouthY - 2.2f * unit,
                    cx + 9.5f * unit, mouthY + 4.8f * unit
                )
            }
            drawPath(
                path = frown,
                color = lipDark,
                style = Stroke(width = 2.8f * unit, cap = StrokeCap.Round)
            )
        }

        LoginMascotMood.ERROR_CONFUSED -> {
            // Playful wavy quizzical mouth
            val wavy = Path().apply {
                moveTo(cx - 9.5f * unit, mouthY + 2.2f * unit)
                cubicTo(
                    cx - 4f * unit, mouthY - 2.5f * unit,
                    cx + 2f * unit, mouthY + 4.5f * unit,
                    cx + 9.5f * unit, mouthY - 1.2f * unit
                )
            }
            drawPath(
                path = wavy,
                color = lipDark,
                style = Stroke(width = 2.7f * unit, cap = StrokeCap.Round)
            )
        }

        LoginMascotMood.ERROR_DISAPPOINTED -> {
            // Empathetic "oh, try again" gentle slant mouth
            val oops = Path().apply {
                moveTo(cx - 8f * unit, mouthY + 2.2f * unit)
                quadraticTo(cx, mouthY - 1.4f * unit, cx + 8f * unit, mouthY + 3.4f * unit)
            }
            drawPath(
                path = oops,
                color = lipDark,
                style = Stroke(width = 2.7f * unit, cap = StrokeCap.Round)
            )
        }

        LoginMascotMood.SUCCESS -> {
            // Wide radiant joyful laugh
            val laugh = Path().apply {
                moveTo(cx - 14.5f * unit, mouthY - 3.2f * unit)
                quadraticTo(cx, mouthY - 0.5f * unit, cx + 14.5f * unit, mouthY - 3.2f * unit)
                cubicTo(
                    cx + 12.5f * unit, mouthY + 12.5f * unit,
                    cx - 12.5f * unit, mouthY + 12.5f * unit,
                    cx - 14.5f * unit, mouthY - 3.2f * unit
                )
                close()
            }
            drawPath(laugh, color = mouthInside)
            // Bright upper teeth bar
            val teeth = Path().apply {
                moveTo(cx - 11.2f * unit, mouthY - 1.8f * unit)
                quadraticTo(cx, mouthY - 0.2f * unit, cx + 11.2f * unit, mouthY - 1.8f * unit)
                lineTo(cx + 9.8f * unit, mouthY + 1.8f * unit)
                quadraticTo(cx, mouthY + 3.0f * unit, cx - 9.8f * unit, mouthY + 1.8f * unit)
                close()
            }
            drawPath(teeth, color = Color.White)
            // Happy coral-pink tongue
            drawOval(
                color = tonguePink,
                topLeft = Offset(cx - 6.8f * unit, mouthY + 3.5f * unit),
                size = Size(13.6f * unit, 6.2f * unit)
            )
            drawPath(
                path = laugh,
                color = lipDark,
                style = Stroke(width = 2.3f * unit, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawYouthEyebrows3D(
    cx: Float,
    cy: Float,
    unit: Float,
    mood: LoginMascotMood
) {
    val browColor = Color(0xFF3E2215)
    val baseY = cy - 13.5f * unit
    val spread = 18.2f * unit

    // Left & right brow end offsets: (outerDy, midDy, innerDy)
    val leftCfg: Triple<Float, Float, Float>
    val rightCfg: Triple<Float, Float, Float>

    when (mood) {
        LoginMascotMood.IDLE -> {
            leftCfg = Triple(0.5f, -2.5f, 0f)
            rightCfg = Triple(0.5f, -2.5f, 0f)
        }
        LoginMascotMood.PEEKING_TYPING -> {
            leftCfg = Triple(-1.8f, -4.5f, -1.5f)
            rightCfg = Triple(-1.8f, -4.5f, -1.5f)
        }
        LoginMascotMood.CHECKING -> {
            // Left raised quizzically, right gently lowered in focus
            leftCfg = Triple(-4.2f, -7.2f, -2.2f)
            rightCfg = Triple(1.5f, 0.2f, 2.2f)
        }
        LoginMascotMood.ERROR_SURPRISED -> {
            leftCfg = Triple(-5.5f, -9.5f, -5.5f)
            rightCfg = Triple(-5.5f, -9.5f, -5.5f)
        }
        LoginMascotMood.ERROR_SAD -> {
            // Sympathetic drooping outer edges
            leftCfg = Triple(4.2f, 0.5f, -3.5f)
            rightCfg = Triple(4.2f, 0.5f, -3.5f)
        }
        LoginMascotMood.ERROR_CONFUSED -> {
            // Marked asymmetric brows
            leftCfg = Triple(-4.5f, -7.8f, -2.5f)
            rightCfg = Triple(2.5f, 0.8f, 3.0f)
        }
        LoginMascotMood.ERROR_DISAPPOINTED -> {
            leftCfg = Triple(2.2f, -0.4f, -1.5f)
            rightCfg = Triple(2.2f, -0.4f, -1.5f)
        }
        LoginMascotMood.SUCCESS -> {
            leftCfg = Triple(-3.8f, -7.2f, -3.5f)
            rightCfg = Triple(-3.8f, -7.2f, -3.5f)
        }
    }

    // Left brow (outer = left, inner = right)
    val lx = cx - spread
    val leftPath = Path().apply {
        moveTo(lx - 8.5f * unit, baseY + leftCfg.first * unit)
        quadraticTo(
            lx, baseY + leftCfg.second * unit,
            lx + 8.5f * unit, baseY + leftCfg.third * unit
        )
    }
    drawPath(
        path = leftPath,
        color = browColor,
        style = Stroke(width = 3.6f * unit, cap = StrokeCap.Round)
    )

    // Right brow (inner = left, outer = right)
    val rx = cx + spread
    val rightPath = Path().apply {
        moveTo(rx - 8.5f * unit, baseY + rightCfg.third * unit)
        quadraticTo(
            rx, baseY + rightCfg.second * unit,
            rx + 8.5f * unit, baseY + rightCfg.first * unit
        )
    }
    drawPath(
        path = rightPath,
        color = browColor,
        style = Stroke(width = 3.6f * unit, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawVolumetricFrontHair3D(
    cx: Float,
    cy: Float,
    unit: Float,
    tuftPop: Float,
    breathPhase: Float
) {
    val tuftLift = tuftPop * 8.5f * unit + (breathPhase - 0.5f) * 1.2f * unit

    // Soft cast shadow from hair bangs onto the forehead
    val foreheadShadow = Path().apply {
        moveTo(cx - 42f * unit, cy - 12f * unit)
        cubicTo(
            cx - 24f * unit, cy - 22f * unit,
            cx - 2f * unit, cy - 13f * unit,
            cx + 18f * unit, cy - 19f * unit
        )
        cubicTo(
            cx + 30f * unit, cy - 22f * unit,
            cx + 39f * unit, cy - 15f * unit,
            cx + 43f * unit, cy - 8f * unit
        )
        lineTo(cx + 43f * unit, cy - 26f * unit)
        lineTo(cx - 42f * unit, cy - 26f * unit)
        close()
    }
    drawPath(foreheadShadow, color = Color(0xFF4A2511).copy(alpha = 0.16f))

    // Main volumetric sculpted hair cap + sweeping stylish front locks
    val mainHair = Path().apply {
        // Start left temple sideburn
        moveTo(cx - 44.5f * unit, cy + 5f * unit)
        cubicTo(
            cx - 53f * unit, cy - 18f * unit,
            cx - 47f * unit, cy - 52f * unit,
            cx - 10f * unit, cy - 59f * unit
        )
        // Crown curve across top
        cubicTo(
            cx + 18f * unit, cy - 64f * unit,
            cx + 48f * unit, cy - 45f * unit,
            cx + 49f * unit, cy - 15f * unit
        )
        // Right sideburn sweep
        cubicTo(
            cx + 50f * unit, cy - 4f * unit,
            cx + 47f * unit, cy + 5f * unit,
            cx + 43.5f * unit, cy + 7f * unit
        )
        // Tuck right hairline upward
        cubicTo(
            cx + 41f * unit, cy - 6f * unit,
            cx + 39f * unit, cy - 19f * unit,
            cx + 31f * unit, cy - 24f * unit
        )
        // Right stylish bang lock
        cubicTo(
            cx + 22f * unit, cy - 16f * unit,
            cx + 12f * unit, cy - 15f * unit,
            cx + 4f * unit, cy - 21f * unit
        )
        // Center-left swooping main bang lock
        cubicTo(
            cx - 8f * unit, cy - 12f * unit,
            cx - 22f * unit, cy - 14f * unit,
            cx - 31f * unit, cy - 22f * unit
        )
        // Left temple framing lock
        cubicTo(
            cx - 39f * unit, cy - 17f * unit,
            cx - 41f * unit, cy - 5f * unit,
            cx - 44.5f * unit, cy + 5f * unit
        )
        close()
    }

    drawPath(
        path = mainHair,
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF6B3D26),
                0.45f to Color(0xFF472617),
                0.85f to Color(0xFF2E170D),
                1.00f to Color(0xFF1E0E07)
            ),
            center = Offset(cx - 14f * unit, cy - 46f * unit),
            radius = 74f * unit
        )
    )

    // Bouncy expressive front hair tuft / cowlick that reacts to surprise & joy
    val tuftPath = Path().apply {
        moveTo(cx - 14f * unit, cy - 53f * unit)
        cubicTo(
            cx - 8f * unit, cy - 70f * unit - tuftLift,
            cx + 14f * unit, cy - 72f * unit - tuftLift * 1.15f,
            cx + 22f * unit, cy - 58f * unit - tuftLift * 0.45f
        )
        cubicTo(
            cx + 12f * unit, cy - 62f * unit - tuftLift * 0.55f,
            cx + 1f * unit, cy - 57f * unit - tuftLift * 0.2f,
            cx - 3f * unit, cy - 49f * unit
        )
        close()
    }
    drawPath(
        path = tuftPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF7B4A31), Color(0xFF432315)),
            start = Offset(cx - 4f * unit, cy - 68f * unit - tuftLift),
            end = Offset(cx + 16f * unit, cy - 50f * unit)
        )
    )

    // Secondary sculpted overlapping front lock for richer Pixar 3D depth
    val accentLock = Path().apply {
        moveTo(cx - 26f * unit, cy - 39f * unit)
        cubicTo(
            cx - 12f * unit, cy - 26f * unit,
            cx + 4f * unit, cy - 24f * unit,
            cx + 18f * unit, cy - 33f * unit
        )
        cubicTo(
            cx + 5f * unit, cy - 29f * unit,
            cx - 9f * unit, cy - 31f * unit,
            cx - 26f * unit, cy - 39f * unit
        )
        close()
    }
    drawPath(accentLock, color = Color(0xFF28130A).copy(alpha = 0.42f))

    // Silky curved 3D hair sheen highlight across upper crown
    val sheen1 = Path().apply {
        moveTo(cx - 28f * unit, cy - 42f * unit)
        cubicTo(
            cx - 16f * unit, cy - 53f * unit,
            cx + 8f * unit, cy - 54f * unit,
            cx + 22f * unit, cy - 45f * unit
        )
    }
    drawPath(
        path = sheen1,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFB57C5B).copy(alpha = 0.62f),
                Color(0xFFD49D7A).copy(alpha = 0.48f),
                Color.Transparent
            ),
            startX = cx - 28f * unit,
            endX = cx + 24f * unit
        ),
        style = Stroke(width = 5.2f * unit, cap = StrokeCap.Round)
    )

    val sheen2 = Path().apply {
        moveTo(cx - 18f * unit, cy - 36f * unit)
        quadraticTo(cx - 4f * unit, cy - 42f * unit, cx + 10f * unit, cy - 38f * unit)
    }
    drawPath(
        path = sheen2,
        color = Color(0xFFC48C6A).copy(alpha = 0.36f),
        style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawCoordinatedHands3D(
    cx: Float,
    shoulderY: Float,
    unit: Float,
    mood: LoginMascotMood,
    waveAngle: Float,
    breathPhase: Float,
    drawFrontOverlayOnly: Boolean,
    outfit: LoginMascotOutfit = LoginMascotOutfit.STUDENT_DEFAULT
) {
    val gentleFloat = (breathPhase - 0.5f) * 2.0f * unit

    if (outfit != LoginMascotOutfit.STUDENT_DEFAULT) {
        if (drawFrontOverlayOnly) return
        drawSmoothSculptedHand(
            center = Offset(cx - 43f * unit, shoulderY + 35f * unit + gentleFloat * 0.7f),
            unit = unit,
            rotationDeg = 10f,
            isRightHand = false
        )
        drawSmoothSculptedHand(
            center = Offset(cx + 43f * unit, shoulderY + 35f * unit + gentleFloat * 0.7f),
            unit = unit,
            rotationDeg = -10f,
            isRightHand = true
        )
        return
    }

    when (mood) {
        LoginMascotMood.IDLE -> {
            if (drawFrontOverlayOnly) return
            // Left hand relaxed softly by torso
            drawSmoothSculptedHand(
                center = Offset(cx - 44f * unit, shoulderY + 34f * unit + gentleFloat),
                unit = unit,
                rotationDeg = 12f,
                isRightHand = false
            )
            // Right hand raised warmly waving hello
            val wavePivot = Offset(cx + 44f * unit, shoulderY + 14f * unit)
            rotate(degrees = waveAngle, pivot = wavePivot) {
                // Smooth emerald sleeve curving up
                val armPath = Path().apply {
                    moveTo(cx + 34f * unit, shoulderY + 14f * unit)
                    cubicTo(
                        cx + 50f * unit, shoulderY + 12f * unit,
                        cx + 60f * unit, shoulderY - 2f * unit,
                        cx + 58f * unit, shoulderY - 14f * unit
                    )
                }
                drawPath(
                    path = armPath,
                    color = Color(0xFF0B844A),
                    style = Stroke(width = 14.5f * unit, cap = StrokeCap.Round)
                )
                drawPath(
                    path = armPath,
                    color = Color(0xFF22C57E).copy(alpha = 0.35f),
                    style = Stroke(width = 5f * unit, cap = StrokeCap.Round)
                )
                drawSmoothSculptedHand(
                    center = Offset(cx + 59f * unit, shoulderY - 21f * unit),
                    unit = unit,
                    rotationDeg = -14f,
                    isRightHand = true
                )
            }
        }

        LoginMascotMood.PEEKING_TYPING -> {
            if (!drawFrontOverlayOnly) return
            // Both cute 3D hands leaning forward perched eagerly as if resting on the card rim
            drawSmoothSculptedHand(
                center = Offset(cx - 32f * unit, shoulderY + 41f * unit + gentleFloat * 0.5f),
                unit = unit * 1.06f,
                rotationDeg = -22f,
                isRightHand = false
            )
            drawSmoothSculptedHand(
                center = Offset(cx + 32f * unit, shoulderY + 41f * unit + gentleFloat * 0.5f),
                unit = unit * 1.06f,
                rotationDeg = 22f,
                isRightHand = true
            )
        }

        LoginMascotMood.CHECKING -> {
            if (!drawFrontOverlayOnly) {
                // Left hand resting calmly
                drawSmoothSculptedHand(
                    center = Offset(cx - 43f * unit, shoulderY + 34f * unit),
                    unit = unit,
                    rotationDeg = 10f,
                    isRightHand = false
                )
            } else {
                // Right hand lifted thoughtfully near chin
                val chinArm = Path().apply {
                    moveTo(cx + 36f * unit, shoulderY + 22f * unit)
                    cubicTo(
                        cx + 42f * unit, shoulderY + 10f * unit,
                        cx + 26f * unit, shoulderY - 2f * unit,
                        cx + 15f * unit, shoulderY - 6f * unit
                    )
                }
                drawPath(
                    path = chinArm,
                    color = Color(0xFF0A7A44),
                    style = Stroke(width = 13f * unit, cap = StrokeCap.Round)
                )
                drawSmoothSculptedHand(
                    center = Offset(cx + 11f * unit, shoulderY - 9f * unit),
                    unit = unit * 0.94f,
                    rotationDeg = -35f,
                    isRightHand = true
                )
            }
        }

        LoginMascotMood.ERROR_SURPRISED -> {
            if (drawFrontOverlayOnly) return
            // Both hands lifted outward in playful startle
            for (sign in listOf(-1f, 1f)) {
                val arm = Path().apply {
                    moveTo(cx + sign * 34f * unit, shoulderY + 16f * unit)
                    cubicTo(
                        cx + sign * 50f * unit, shoulderY + 12f * unit,
                        cx + sign * 59f * unit, shoulderY - 2f * unit,
                        cx + sign * 56f * unit, shoulderY - 12f * unit
                    )
                }
                drawPath(
                    path = arm,
                    color = Color(0xFF0B844A),
                    style = Stroke(width = 14f * unit, cap = StrokeCap.Round)
                )
                drawSmoothSculptedHand(
                    center = Offset(cx + sign * 57f * unit, shoulderY - 19f * unit),
                    unit = unit,
                    rotationDeg = sign * -18f,
                    isRightHand = sign > 0
                )
            }
        }

        LoginMascotMood.ERROR_SAD -> {
            if (drawFrontOverlayOnly) return
            // Drooped comforting hands resting low
            drawSmoothSculptedHand(
                center = Offset(cx - 42f * unit, shoulderY + 40f * unit),
                unit = unit,
                rotationDeg = 20f,
                isRightHand = false
            )
            drawSmoothSculptedHand(
                center = Offset(cx + 42f * unit, shoulderY + 40f * unit),
                unit = unit,
                rotationDeg = -20f,
                isRightHand = true
            )
        }

        LoginMascotMood.ERROR_CONFUSED -> {
            if (drawFrontOverlayOnly) return
            // Left hand lifted in playful shrug
            val shrugArm = Path().apply {
                moveTo(cx - 35f * unit, shoulderY + 18f * unit)
                cubicTo(
                    cx - 52f * unit, shoulderY + 18f * unit,
                    cx - 60f * unit, shoulderY + 6f * unit,
                    cx - 57f * unit, shoulderY - 4f * unit
                )
            }
            drawPath(
                path = shrugArm,
                color = Color(0xFF0B844A),
                style = Stroke(width = 14f * unit, cap = StrokeCap.Round)
            )
            drawSmoothSculptedHand(
                center = Offset(cx - 58f * unit, shoulderY - 10f * unit),
                unit = unit,
                rotationDeg = 28f,
                isRightHand = false
            )
            // Right hand relaxed
            drawSmoothSculptedHand(
                center = Offset(cx + 43f * unit, shoulderY + 35f * unit),
                unit = unit,
                rotationDeg = -14f,
                isRightHand = true
            )
        }

        LoginMascotMood.ERROR_DISAPPOINTED -> {
            if (!drawFrontOverlayOnly) return
            // Left hand softly down
            drawSmoothSculptedHand(
                center = Offset(cx - 43f * unit, shoulderY + 37f * unit),
                unit = unit,
                rotationDeg = 16f,
                isRightHand = false
            )
            // Right hand lifted near forehead/cheek ("oops, try again!")
            val palmArm = Path().apply {
                moveTo(cx + 38f * unit, shoulderY + 18f * unit)
                cubicTo(
                    cx + 55f * unit, shoulderY + 6f * unit,
                    cx + 53f * unit, shoulderY - 22f * unit,
                    cx + 35f * unit, shoulderY - 38f * unit
                )
            }
            drawPath(
                path = palmArm,
                color = Color(0xFF0A7B45),
                style = Stroke(width = 13.5f * unit, cap = StrokeCap.Round)
            )
            drawSmoothSculptedHand(
                center = Offset(cx + 28f * unit, shoulderY - 43f * unit),
                unit = unit * 0.96f,
                rotationDeg = -46f,
                isRightHand = true
            )
        }

        LoginMascotMood.SUCCESS -> {
            if (drawFrontOverlayOnly) return
            // Both hands raised joyfully in victory celebration!
            for (sign in listOf(-1f, 1f)) {
                val celebArm = Path().apply {
                    moveTo(cx + sign * 33f * unit, shoulderY + 12f * unit)
                    cubicTo(
                        cx + sign * 50f * unit, shoulderY + 2f * unit,
                        cx + sign * 60f * unit, shoulderY - 18f * unit,
                        cx + sign * 55f * unit, shoulderY - 34f * unit
                    )
                }
                drawPath(
                    path = celebArm,
                    color = Color(0xFF0F9D58),
                    style = Stroke(width = 14.5f * unit, cap = StrokeCap.Round)
                )
                drawPath(
                    path = celebArm,
                    color = Color(0xFF6EE7B7).copy(alpha = 0.35f),
                    style = Stroke(width = 4.8f * unit, cap = StrokeCap.Round)
                )
                drawSmoothSculptedHand(
                    center = Offset(cx + sign * 54f * unit, shoulderY - 41f * unit),
                    unit = unit * 1.04f,
                    rotationDeg = sign * -12f,
                    isRightHand = sign > 0
                )
            }
        }
    }
}

private fun DrawScope.drawSmoothSculptedHand(
    center: Offset,
    unit: Float,
    rotationDeg: Float,
    isRightHand: Boolean
) {
    val thumbDir = if (isRightHand) -1f else 1f
    rotate(degrees = rotationDeg, pivot = center) {
        // Soft sculpted chibi palm
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFEAD7), Color(0xFFF5C39D), Color(0xFFD9956C)),
                center = Offset(center.x - 2f * unit, center.y - 2.5f * unit),
                radius = 12f * unit
            ),
            radius = 9.5f * unit,
            center = center
        )
        // Soft rounded thumb
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFE7D2), Color(0xFFECA980)),
                center = Offset(center.x + thumbDir * 7.5f * unit, center.y + 0.5f * unit),
                radius = 6f * unit
            ),
            topLeft = Offset(center.x + thumbDir * 4.5f * unit - 3.5f * unit, center.y - 3.5f * unit),
            size = Size(7f * unit, 9f * unit)
        )
        // Subtle fingers curve highlight on top of palm
        drawArc(
            color = Color(0xFFFFF5EC).copy(alpha = 0.65f),
            startAngle = 205f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(center.x - 7f * unit, center.y - 7.5f * unit),
            size = Size(14f * unit, 12f * unit),
            style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawFloatingArabicQuestionMark(
    x: Float,
    y: Float,
    unit: Float,
    isDarkTheme: Boolean
) {
    // Soft glowing golden badge aura behind "؟"
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF59E0B).copy(alpha = if (isDarkTheme) 0.34f else 0.24f),
                Color.Transparent
            ),
            center = Offset(x, y),
            radius = 20f * unit
        ),
        radius = 20f * unit,
        center = Offset(x, y)
    )

    // Arabic Question Mark "؟" hook drawn purely with Canvas cubicTo (mirrored orientation)
    val qPath = Path().apply {
        moveTo(x + 6.5f * unit, y - 4.5f * unit)
        cubicTo(
            x + 6.8f * unit, y - 12.2f * unit,
            x - 7.2f * unit, y - 12.8f * unit,
            x - 7.0f * unit, y - 4.8f * unit
        )
        cubicTo(
            x - 6.8f * unit, y + 0.5f * unit,
            x + 0.5f * unit, y + 1.2f * unit,
            x + 0.2f * unit, y + 6.2f * unit
        )
    }

    // Soft shadow under "؟"
    translate(left = 1.2f * unit, top = 1.8f * unit) {
        drawPath(
            path = qPath,
            color = Color(0xFF78350F).copy(alpha = 0.35f),
            style = Stroke(width = 4.6f * unit, cap = StrokeCap.Round)
        )
    }

    // 3D Golden-Amber "؟" stroke
    drawPath(
        path = qPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706)),
            start = Offset(x - 8f * unit, y - 12f * unit),
            end = Offset(x + 8f * unit, y + 10f * unit)
        ),
        style = Stroke(width = 4.4f * unit, cap = StrokeCap.Round)
    )

    // Dot beneath "؟"
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFEF9C3), Color(0xFFF59E0B), Color(0xFFB45309)),
            center = Offset(x - 0.6f * unit, y + 11.4f * unit),
            radius = 3.2f * unit
        ),
        radius = 2.6f * unit,
        center = Offset(x + 0.2f * unit, y + 12.2f * unit)
    )
}

private fun DrawScope.drawSuccessCelebrationBurst(
    cx: Float,
    cy: Float,
    unit: Float,
    progress: Float
) {
    val alpha = (1f - (progress - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f)
    val palette = listOf(
        Color(0xFFFBBF24), // Gold
        Color(0xFF10B981), // Emerald
        Color(0xFF34D399), // Mint
        Color(0xFFF59E0B), // Warm Amber
        Color(0xFFFEF08A), // Soft Yellow
        Color(0xFF38BDF8)  // Sky accent
    )

    // 14 dynamic burst particles (alternating 4-point stars & confetti dots/ribbons)
    for (i in 0 until 14) {
        val angleRad = (i * (360f / 14f) - 90f) * (PI / 180.0)
        val dist = (24f + 68f * progress * (0.78f + (i % 3) * 0.14f)) * unit
        val px = cx + cos(angleRad).toFloat() * dist
        val py = cy + sin(angleRad).toFloat() * dist - (1f - progress) * 8f * unit + progress * progress * 14f * unit
        val color = palette[i % palette.size].copy(alpha = alpha)

        if (i % 2 == 0) {
            // 4-point radiant celebration star
            val starRadius = (5.8f + (i % 3) * 1.4f) * unit * (1f - progress * 0.25f)
            drawFourPointStar(
                center = Offset(px, py),
                outerRadius = starRadius,
                innerRadius = starRadius * 0.38f,
                color = color,
                rotationDeg = progress * 140f + i * 25f
            )
        } else {
            // Spinning confetti ribbon
            rotate(degrees = progress * 220f + i * 35f, pivot = Offset(px, py)) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(px - 3.6f * unit, py - 2.0f * unit),
                    size = Size(7.2f * unit, 4.0f * unit),
                    cornerRadius = CornerRadius(1.8f * unit, 1.8f * unit)
                )
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
    rotationDeg: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path()
        for (k in 0 until 8) {
            val r = if (k % 2 == 0) outerRadius else innerRadius
            val theta = (k * 45.0) * (PI / 180.0)
            val vx = center.x + cos(theta).toFloat() * r
            val vy = center.y + sin(theta).toFloat() * r
            if (k == 0) path.moveTo(vx, vy) else path.lineTo(vx, vy)
        }
        path.close()
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawSoftMaintenanceGears3D(cx: Float, cy: Float, unit: Float, spinDeg: Float, isDarkTheme: Boolean) {
    fun drawGear(gx: Float, gy: Float, r: Float, teeth: Int, deg: Float, col: Color) {
        rotate(degrees = deg, pivot = Offset(gx, gy)) {
            for (i in 0 until teeth) {
                val ang = (i * 360f / teeth) * (PI / 180.0)
                val tx = gx + cos(ang).toFloat() * (r + 2.5f * unit)
                val ty = gy + sin(ang).toFloat() * (r + 2.5f * unit)
                drawCircle(color = col, radius = 3.2f * unit, center = Offset(tx, ty))
            }
            drawCircle(color = col, radius = r, center = Offset(gx, gy))
            drawCircle(color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC), radius = r * 0.42f, center = Offset(gx, gy))
        }
    }
    drawGear(cx - 64f * unit, cy - 10f * unit, 13.5f * unit, 8, spinDeg, Color(0xFF10B981).copy(alpha = 0.20f))
    drawGear(cx + 66f * unit, cy - 16f * unit, 11.5f * unit, 8, -spinDeg * 1.25f, Color(0xFFF59E0B).copy(alpha = 0.24f))
    drawGear(cx + 52f * unit, cy - 36f * unit, 7.2f * unit, 6, spinDeg * 1.6f, Color(0xFF10B981).copy(alpha = 0.18f))
}

private fun DrawScope.drawEngineerHardHat3D(cx: Float, cy: Float, unit: Float) {
    // Soft cast shadow on top of hair (stays well above forehead bangs & eyes!)
    drawOval(
        color = Color(0xFF3E1F0D).copy(alpha = 0.22f),
        topLeft = Offset(cx - 47f * unit, cy - 35f * unit),
        size = Size(94f * unit, 12f * unit)
    )
    // Sculpted 3D Golden-Amber Hard Hat Dome
    val domePath = Path().apply {
        moveTo(cx - 45f * unit, cy - 30f * unit)
        cubicTo(
            cx - 46f * unit, cy - 60f * unit,
            cx - 24f * unit, cy - 72f * unit,
            cx, cy - 72f * unit
        )
        cubicTo(
            cx + 24f * unit, cy - 72f * unit,
            cx + 46f * unit, cy - 60f * unit,
            cx + 45f * unit, cy - 30f * unit
        )
        close()
    }
    drawPath(
        path = domePath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFFD97706), Color(0xFFB45309)),
            center = Offset(cx - 12f * unit, cy - 58f * unit),
            radius = 58f * unit
        )
    )
    // Central raised protective crest ridge
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFEF9C3), Color(0xFFF59E0B), Color(0xFFB45309))),
        topLeft = Offset(cx - 8.5f * unit, cy - 74f * unit),
        size = Size(17f * unit, 38f * unit),
        cornerRadius = CornerRadius(8.5f * unit, 8.5f * unit)
    )
    // Crisp curved 3D visor brim
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706))),
        topLeft = Offset(cx - 52f * unit, cy - 34f * unit),
        size = Size(104f * unit, 8.5f * unit),
        cornerRadius = CornerRadius(5f * unit, 5f * unit)
    )
    // Glossy specular reflection arc
    drawArc(
        color = Color.White.copy(alpha = 0.45f),
        startAngle = 205f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(cx - 35f * unit, cy - 65f * unit),
        size = Size(70f * unit, 44f * unit),
        style = Stroke(width = 2.8f * unit, cap = StrokeCap.Round)
    )
    // Clean emerald school emblem badge on front of helmet
    drawCircle(color = Color(0xFF065F46), radius = 7.2f * unit, center = Offset(cx, cy - 45f * unit))
    drawCircle(color = Color(0xFF34D399), radius = 7.2f * unit, center = Offset(cx, cy - 45f * unit), style = Stroke(width = 1.4f * unit))
    drawCircle(color = Color.White, radius = 2.7f * unit, center = Offset(cx, cy - 45f * unit))
}

private fun DrawScope.drawEngineerWrenchProp3D(cx: Float, shoulderY: Float, unit: Float, waveAngle: Float) {
    val pivot = Offset(cx + 58f * unit, shoulderY - 12f * unit)
    rotate(degrees = waveAngle * 0.85f - 22f, pivot = pivot) {
        // Metallic silver handle
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF64748B), Color(0xFFE2E8F0), Color(0xFF94A3B8))),
            topLeft = Offset(pivot.x - 4.2f * unit, pivot.y - 26f * unit),
            size = Size(8.4f * unit, 32f * unit),
            cornerRadius = CornerRadius(4f * unit, 4f * unit)
        )
        // Wrench U-head
        val headCenter = Offset(pivot.x, pivot.y - 30f * unit)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF64748B)), center = headCenter, radius = 12f * unit),
            radius = 10.5f * unit,
            center = headCenter
        )
        // Open jaw cutout
        drawRoundRect(
            color = Color(0xFF0E6B4E).copy(alpha = 0.22f),
            topLeft = Offset(headCenter.x - 4.2f * unit, headCenter.y - 12f * unit),
            size = Size(8.4f * unit, 10.5f * unit),
            cornerRadius = CornerRadius(3f * unit, 3f * unit)
        )
    }
}

private fun DrawScope.drawFloatingSecurityShield3D(x: Float, y: Float, unit: Float) {
    val shield = Path().apply {
        moveTo(x, y - 16f * unit)
        lineTo(x + 13.5f * unit, y - 10.5f * unit)
        lineTo(x + 12f * unit, y + 4f * unit)
        quadraticTo(x, y + 16f * unit, x, y + 16f * unit)
        quadraticTo(x, y + 16f * unit, x - 12f * unit, y + 4f * unit)
        lineTo(x - 13.5f * unit, y - 10.5f * unit)
        close()
    }
    drawPath(
        path = shield,
        brush = Brush.radialGradient(listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color(0xFF991B1B)), center = Offset(x - 3f * unit, y - 4f * unit), radius = 22f * unit)
    )
    drawPath(path = shield, color = Color(0xFFFEE2E2).copy(alpha = 0.7f), style = Stroke(width = 1.6f * unit))
    // Crisp white lock icon inside shield
    drawArc(
        color = Color.White,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(x - 4f * unit, y - 7f * unit),
        size = Size(8f * unit, 8f * unit),
        style = Stroke(width = 2.1f * unit, cap = StrokeCap.Round)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(x - 5.5f * unit, y - 2.5f * unit),
        size = Size(11f * unit, 8.5f * unit),
        cornerRadius = CornerRadius(2.4f * unit, 2.4f * unit)
    )
}

