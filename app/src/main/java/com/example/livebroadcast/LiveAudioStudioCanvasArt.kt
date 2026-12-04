package com.example.livebroadcast

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

// =========================================================================================
// UNIFIED DAY & NIGHT EDUCATIONAL BROADCAST THEME TOKENS (Google Meet / Zoom / Clubhouse)
// =========================================================================================

internal val EduBroadcastDayBg = Color(0xFFF5F9F7)
internal val EduBroadcastDayCard = Color(0xFFFFFFFF)
internal val EduBroadcastDayBorder = Color(0xFFE2ECE7)
internal val EduBroadcastDaySurfaceMuted = Color(0xFFEDF4F1)
internal val EduBroadcastDayTextPrimary = Color(0xFF0F261F)
internal val EduBroadcastDayTextSecondary = Color(0xFF516B62)

internal val EduBroadcastNightBg = Color(0xFF0E1715)
internal val EduBroadcastNightCard = Color(0xFF162320)
internal val EduBroadcastNightBorder = Color(0xFF263B35)
internal val EduBroadcastNightSurfaceMuted = Color(0xFF1E302B)
internal val EduBroadcastNightTextPrimary = Color(0xFFEFF7F4)
internal val EduBroadcastNightTextSecondary = Color(0xFF9BB4AC)

internal val EduBroadcastPrimary = Color(0xFF0E6B4E)
internal val EduBroadcastPrimaryLight = Color(0xFF138562)
internal val EduBroadcastPrimarySoftDay = Color(0xFFE6F4EE)
internal val EduBroadcastPrimarySoftNight = Color(0xFF133329)

internal val EduBroadcastDangerRed = Color(0xFFD93848)
internal val EduBroadcastDangerSoftDay = Color(0xFFFDECEF)
internal val EduBroadcastDangerSoftNight = Color(0xFF351A20)

internal val EduBroadcastAmber = Color(0xFFD97706)
internal val EduBroadcastAmberSoftDay = Color(0xFFFEF6E4)
internal val EduBroadcastAmberSoftNight = Color(0xFF2E2412)

// Retained semantic aliases used by LiveAudioModerationSheets.kt
internal val StudioCyanGlow = Color(0xFF10B981)
internal val StudioEmeraldNeon = Color(0xFF138562)
internal val StudioGoldGlow = Color(0xFFD9A441)
internal val StudioCoralMuted = Color(0xFFD93848)

// =========================================================================================
// GOOGLE MEET / DISCORD-STYLE SPEAKING INDICATORS (READS SHARED masterPhaseState IN DRAW!)
// ZERO internal rememberInfiniteTransition — ZERO per-frame recompositions!
// =========================================================================================

/**
 * Calm expanding emerald ripple ring around an active speaker's circular avatar.
 * When muted, renders a refined resting ring with zero harsh glows.
 */
@Composable
internal fun SpeakerSubtleRippleRingCanvas(
    isActive: Boolean,
    isHost: Boolean,
    isDark: Boolean,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier
) {
    val activeFactorState = animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "speaker_ripple_active"
    )

    val primaryRingColor = if (isDark) Color(0xFF34D399) else EduBroadcastPrimary
    val mutedRingColor = if (isDark) EduBroadcastNightBorder else Color(0xFFC8DBD3)

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.405f
        val maxExpand = size.minDimension * 0.085f
        val active = activeFactorState.value
        val phase = masterPhaseState.value
        val normCycle = ((phase / (2.0 * PI).toFloat()) % 1f + 1f) % 1f

        if (active > 0.03f) {
            // Two soft expanding concentric Meet-style acoustic ripples
            for (i in 0..1) {
                val p = (normCycle + i * 0.5f) % 1f
                val eased = 1f - (1f - p) * (1f - p)
                val radius = baseRadius + maxExpand * eased
                val alpha = ((1f - p) * 0.36f * active).coerceIn(0f, 0.42f)
                drawCircle(
                    color = primaryRingColor.copy(alpha = alpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (2.0f - 0.8f * p).dp.toPx())
                )
            }

            // Crisp active emerald border ring
            drawCircle(
                color = primaryRingColor.copy(alpha = 0.85f),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 2.4.dp.toPx())
            )
        } else {
            // Serene resting border ring
            drawCircle(
                color = if (isHost) primaryRingColor.copy(alpha = if (isDark) 0.48f else 0.42f) else mutedRingColor,
                radius = baseRadius,
                center = center,
                style = Stroke(width = if (isHost) 2.0.dp.toPx() else 1.5.dp.toPx())
            )
        }
    }
}

/**
 * 4 tiny crisp Google Meet / Discord-style speaking sound bars positioned next to a speaker's name.
 * Undulates gently when active; rests calmly as uniform short bars when muted.
 */
@Composable
internal fun MeetStyleSpeakingBarsCanvas(
    isActive: Boolean,
    barColor: Color,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier.size(width = 18.dp, height = 14.dp)
) {
    val activeFactorState = animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "meet_bars_active"
    )

    Canvas(modifier = modifier) {
        val barCount = 4
        val w = size.width
        val h = size.height
        val barW = (w * 0.145f).coerceAtLeast(2.dp.toPx())
        val gap = (w - barCount * barW) / (barCount - 1).coerceAtLeast(1)
        val cy = h / 2f
        val maxHalfH = h * 0.44f
        val minHalfH = h * 0.13f

        val phase = masterPhaseState.value
        val active = activeFactorState.value
        val profiles = floatArrayOf(0.62f, 1.0f, 0.82f, 0.56f)
        val offsets = floatArrayOf(0.0f, 1.45f, 2.85f, 4.15f)

        for (i in 0 until barCount) {
            val wave = 0.5f + 0.5f * sin((phase * 2.4f + offsets[i]).toDouble()).toFloat()
            val dynamicHalf = minHalfH + (maxHalfH * profiles[i] - minHalfH) * (0.28f + 0.72f * wave) * active
            val x = barW / 2f + i * (barW + gap)
            drawLine(
                color = barColor.copy(alpha = if (active > 0.05f) 0.95f else 0.38f),
                start = Offset(x, cy - dynamicHalf),
                end = Offset(x, cy + dynamicHalf),
                strokeWidth = barW,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Tiny connection status indicator dot for the Room Top Bar.
 */
@Composable
internal fun StudioConnectionStatusDotCanvas(
    connectionState: AudioEngineConnectionState,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier.size(8.dp)
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.36f
        val pulse = 0.5f + 0.5f * sin(masterPhaseState.value * 2f).toFloat()
        val dotColor = when (connectionState) {
            AudioEngineConnectionState.CONNECTED -> Color(0xFF138562)
            AudioEngineConnectionState.CONNECTING -> EduBroadcastAmber
            AudioEngineConnectionState.ERROR -> EduBroadcastDangerRed
        }
        val glowAlpha = if (connectionState == AudioEngineConnectionState.CONNECTING) {
            0.20f + 0.38f * pulse
        } else {
            0.26f
        }
        drawCircle(
            color = dotColor.copy(alpha = glowAlpha),
            radius = r * (1.42f + 0.25f * pulse),
            center = c
        )
        drawCircle(
            color = dotColor,
            radius = r,
            center = c
        )
    }
}

// =========================================================================================
// CLEAN MODERN MATTE GEOMETRIC CANVAS ICONS (Google Meet / Zoom / Apple Style)
// =========================================================================================

/**
 * Crisp geometric Share icon (3 connected nodes, 100% Compose Canvas).
 */
@Composable
internal fun StudioShareCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.105f).coerceAtLeast(1.7.dp.toPx())
        val nodeR = w * 0.125f

        val leftNode = Offset(w * 0.24f, h * 0.50f)
        val topRight = Offset(w * 0.74f, h * 0.23f)
        val bottomRight = Offset(w * 0.74f, h * 0.77f)

        drawLine(tint, leftNode, topRight, sw, StrokeCap.Round)
        drawLine(tint, leftNode, bottomRight, sw, StrokeCap.Round)

        drawCircle(color = tint, radius = nodeR, center = leftNode)
        drawCircle(color = tint, radius = nodeR, center = topRight)
        drawCircle(color = tint, radius = nodeR, center = bottomRight)
    }
}

/**
 * Clean matte microphone icon for the modern bottom dock.
 */
@Composable
internal fun StudioMatteMicCanvasIcon(
    isMicOn: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.095f).coerceAtLeast(1.8.dp.toPx())
        val cx = w * 0.50f
        val capW = w * 0.30f
        val capH = h * 0.44f
        val capTop = h * 0.12f

        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - capW / 2f, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
        )

        val arcR = w * 0.27f
        val arcCy = capTop + capH * 0.72f
        drawArc(
            color = tint,
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(cx - arcR, arcCy - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )

        val stemTop = arcCy + arcR
        val stemBottom = h * 0.87f
        drawLine(tint, Offset(cx, stemTop), Offset(cx, stemBottom), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx - w * 0.18f, stemBottom), Offset(cx + w * 0.18f, stemBottom), sw, StrokeCap.Round)

        if (!isMicOn) {
            drawLine(
                color = tint,
                start = Offset(w * 0.17f, h * 0.17f),
                end = Offset(w * 0.83f, h * 0.83f),
                strokeWidth = sw * 1.15f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Clean geometric audio output icon (Loudspeaker / Earpiece / Bluetooth).
 */
@Composable
internal fun StudioMatteAudioRouteCanvasIcon(
    route: BroadcastAudioRoute,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.092f).coerceAtLeast(1.8.dp.toPx())

        when (route) {
            BroadcastAudioRoute.SPEAKER -> {
                val cone = Path().apply {
                    moveTo(w * 0.14f, h * 0.37f)
                    lineTo(w * 0.33f, h * 0.37f)
                    lineTo(w * 0.54f, h * 0.18f)
                    lineTo(w * 0.54f, h * 0.82f)
                    lineTo(w * 0.33f, h * 0.63f)
                    lineTo(w * 0.14f, h * 0.63f)
                    close()
                }
                drawPath(cone, color = tint)

                val r1 = w * 0.17f
                val r2 = w * 0.30f
                drawArc(
                    color = tint,
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(w * 0.56f - r1, h * 0.50f - r1),
                    size = Size(r1 * 2f, r1 * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint.copy(alpha = 0.65f),
                    startAngle = -44f,
                    sweepAngle = 88f,
                    useCenter = false,
                    topLeft = Offset(w * 0.56f - r2, h * 0.50f - r2),
                    size = Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round)
                )
            }

            BroadcastAudioRoute.EARPIECE -> {
                val handset = Path().apply {
                    moveTo(w * 0.25f, h * 0.16f)
                    cubicTo(w * 0.12f, h * 0.38f, w * 0.27f, h * 0.74f, w * 0.59f, h * 0.84f)
                    cubicTo(w * 0.72f, h * 0.88f, w * 0.84f, h * 0.78f, w * 0.82f, h * 0.66f)
                    lineTo(w * 0.67f, h * 0.58f)
                    lineTo(w * 0.59f, h * 0.65f)
                    cubicTo(w * 0.44f, h * 0.58f, w * 0.37f, h * 0.46f, w * 0.36f, h * 0.33f)
                    lineTo(w * 0.44f, h * 0.26f)
                    lineTo(w * 0.37f, h * 0.14f)
                    close()
                }
                drawPath(handset, color = tint)
            }

            BroadcastAudioRoute.BLUETOOTH -> {
                val bt = Path().apply {
                    moveTo(w * 0.30f, h * 0.30f)
                    lineTo(w * 0.70f, h * 0.68f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.70f, h * 0.32f)
                    lineTo(w * 0.30f, h * 0.70f)
                }
                drawPath(
                    path = bt,
                    color = tint,
                    style = Stroke(width = sw * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * Clean matte End-Call / Leave icon for the modern dock.
 */
@Composable
internal fun StudioMatteEndOrLeaveCanvasIcon(
    isEndBroadcast: Boolean,
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.12f).coerceAtLeast(2.0.dp.toPx())
        if (isEndBroadcast) {
            drawArc(
                color = tint,
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.34f),
                size = Size(w * 0.84f, h * 0.68f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            // Handset end caps
            drawCircle(color = tint, radius = sw * 0.62f, center = Offset(w * 0.17f, h * 0.60f))
            drawCircle(color = tint, radius = sw * 0.62f, center = Offset(w * 0.83f, h * 0.60f))
        } else {
            val frame = Path().apply {
                moveTo(w * 0.52f, h * 0.18f)
                lineTo(w * 0.20f, h * 0.18f)
                lineTo(w * 0.20f, h * 0.82f)
                lineTo(w * 0.52f, h * 0.82f)
            }
            drawPath(frame, color = tint, style = Stroke(width = sw * 0.82f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(tint, Offset(w * 0.42f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw * 0.85f, StrokeCap.Round)
            val head = Path().apply {
                moveTo(w * 0.67f, h * 0.33f)
                lineTo(w * 0.84f, h * 0.50f)
                lineTo(w * 0.67f, h * 0.67f)
            }
            drawPath(head, color = tint, style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * Clean waving raised-hand icon driven by shared `masterPhaseState` (no extra transition).
 */
@Composable
internal fun WavingHandBadgeCanvasIcon(
    tint: Color,
    isWaving: Boolean,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = if (isWaving) sin(masterPhaseState.value * 2.5f).toFloat() * 10f else 0f
        }
    ) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.105f).coerceAtLeast(1.7.dp.toPx())
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.28f, h * 0.45f),
            size = Size(w * 0.44f, h * 0.41f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        val fingerXs = listOf(0.32f, 0.43f, 0.54f, 0.65f)
        val fingerTops = listOf(0.24f, 0.15f, 0.17f, 0.27f)
        for (i in fingerXs.indices) {
            drawLine(tint, Offset(w * fingerXs[i], h * 0.52f), Offset(w * fingerXs[i], h * fingerTops[i]), sw, StrokeCap.Round)
        }
        drawLine(tint, Offset(w * 0.31f, h * 0.66f), Offset(w * 0.18f, h * 0.48f), sw, StrokeCap.Round)
    }
}

/**
 * Clean RTL Back Arrow drawn strictly with Compose Canvas (points right in RTL).
 */
@Composable
internal fun StudioBackArrowCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.12f).coerceAtLeast(2.dp.toPx())
        drawLine(
            color = tint,
            start = Offset(w * 0.22f, h * 0.50f),
            end = Offset(w * 0.78f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        val chevron = Path().apply {
            moveTo(w * 0.54f, h * 0.24f)
            lineTo(w * 0.80f, h * 0.50f)
            lineTo(w * 0.54f, h * 0.76f)
        }
        drawPath(
            path = chevron,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

// =========================================================================================
// COMPACT STUDIO CANVAS UTILITY ICONS (USED IN TOP BAR, CARDS & MODERATION SHEETS)
// =========================================================================================

@Composable
internal fun StudioMicCanvasIcon(
    isMicOn: Boolean,
    tint: Color,
    audioLevel: Float = 0f,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.095f).coerceAtLeast(1.7.dp.toPx())
        val cx = w * 0.5f
        val capW = w * 0.30f
        val capH = h * 0.44f
        val capTop = h * 0.13f
        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - capW / 2f, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
        )
        val arcR = w * 0.26f
        val arcCy = capTop + capH * 0.72f
        drawArc(
            color = tint,
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(cx - arcR, arcCy - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        val stemTop = arcCy + arcR
        val stemBottom = h * 0.87f
        drawLine(tint, Offset(cx, stemTop), Offset(cx, stemBottom), sw, StrokeCap.Round)
        drawLine(tint, Offset(cx - w * 0.18f, stemBottom), Offset(cx + w * 0.18f, stemBottom), sw, StrokeCap.Round)
        if (!isMicOn) {
            drawLine(tint, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.84f, h * 0.84f), sw * 1.15f, StrokeCap.Round)
        } else if (audioLevel > 0.05f) {
            val rW = w * 0.39f
            drawArc(
                color = tint.copy(alpha = 0.75f),
                startAngle = -32f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = Offset(cx - rW, h * 0.35f - rW),
                size = Size(rW * 2f, rW * 2f),
                style = Stroke(width = sw * 0.7f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun StudioHandRaiseCanvasIcon(
    tint: Color,
    isRaised: Boolean = false,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.10f).coerceAtLeast(1.7.dp.toPx())
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.28f, h * 0.45f),
            size = Size(w * 0.44f, h * 0.41f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        val fingerXs = listOf(0.32f, 0.43f, 0.54f, 0.65f)
        val fingerTops = listOf(0.24f, 0.15f, 0.17f, 0.27f)
        for (i in fingerXs.indices) {
            drawLine(tint, Offset(w * fingerXs[i], h * 0.52f), Offset(w * fingerXs[i], h * fingerTops[i]), sw, StrokeCap.Round)
        }
        drawLine(tint, Offset(w * 0.31f, h * 0.66f), Offset(w * 0.18f, h * 0.48f), sw, StrokeCap.Round)
        if (isRaised) {
            drawArc(
                color = tint.copy(alpha = 0.72f),
                startAngle = -140f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.04f),
                size = Size(w * 0.64f, h * 0.34f),
                style = Stroke(width = sw * 0.7f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun StudioShieldCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.85f, h * 0.25f)
            lineTo(w * 0.85f, h * 0.52f)
            cubicTo(w * 0.85f, h * 0.74f, w * 0.68f, h * 0.86f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.32f, h * 0.86f, w * 0.15f, h * 0.74f, w * 0.15f, h * 0.52f)
            lineTo(w * 0.15f, h * 0.25f)
            close()
        }
        drawPath(shield, color = tint.copy(alpha = 0.20f))
        drawPath(shield, color = tint, style = Stroke(width = (w * 0.10f).coerceAtLeast(1.6.dp.toPx()), join = StrokeJoin.Round))
        val check = Path().apply {
            moveTo(w * 0.35f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.63f)
            lineTo(w * 0.67f, h * 0.39f)
        }
        drawPath(check, color = tint, style = Stroke(width = (w * 0.10f).coerceAtLeast(1.6.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun StudioBellCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.095f).coerceAtLeast(1.6.dp.toPx())
        val bell = Path().apply {
            moveTo(w * 0.22f, h * 0.72f)
            lineTo(w * 0.78f, h * 0.72f)
            lineTo(w * 0.72f, h * 0.60f)
            lineTo(w * 0.72f, h * 0.43f)
            cubicTo(w * 0.72f, h * 0.24f, w * 0.62f, h * 0.17f, w * 0.50f, h * 0.17f)
            cubicTo(w * 0.38f, h * 0.17f, w * 0.28f, h * 0.24f, w * 0.28f, h * 0.43f)
            lineTo(w * 0.28f, h * 0.60f)
            close()
        }
        drawPath(bell, color = tint)
        drawCircle(color = tint, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.83f))
        drawLine(tint, Offset(w * 0.50f, h * 0.09f), Offset(w * 0.50f, h * 0.17f), sw, StrokeCap.Round)
    }
}

@Composable
internal fun StudioGroupCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.31f))
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.24f, h * 0.52f),
            size = Size(w * 0.52f, h * 0.46f)
        )
        drawCircle(color = tint.copy(alpha = 0.68f), radius = w * 0.10f, center = Offset(w * 0.20f, h * 0.38f))
        drawCircle(color = tint.copy(alpha = 0.68f), radius = w * 0.10f, center = Offset(w * 0.80f, h * 0.38f))
    }
}

@Composable
internal fun StudioAddSpeakerCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.10f).coerceAtLeast(1.6.dp.toPx())
        drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.40f, h * 0.32f))
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.14f, h * 0.54f),
            size = Size(w * 0.52f, h * 0.44f)
        )
        drawLine(tint, Offset(w * 0.76f, h * 0.28f), Offset(w * 0.76f, h * 0.56f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.62f, h * 0.42f), Offset(w * 0.90f, h * 0.42f), sw, StrokeCap.Round)
    }
}

@Composable
internal fun StudioCheckCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.13f).coerceAtLeast(1.8.dp.toPx())
        val p = Path().apply {
            moveTo(w * 0.20f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        drawPath(p, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun StudioCloseCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.12f).coerceAtLeast(1.8.dp.toPx())
        drawLine(tint, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), sw, StrokeCap.Round)
    }
}

@Composable
internal fun StudioBlockCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.11f).coerceAtLeast(1.8.dp.toPx())
        val r = size.minDimension * 0.36f
        val c = Offset(w / 2f, h / 2f)
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = sw))
        drawLine(tint, Offset(c.x - r * 0.68f, c.y - r * 0.68f), Offset(c.x + r * 0.68f, c.y + r * 0.68f), sw, StrokeCap.Round)
    }
}

@Composable
internal fun StudioRefreshCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.11f).coerceAtLeast(1.8.dp.toPx())
        val r = size.minDimension * 0.34f
        val c = Offset(w / 2f, h / 2f)
        drawArc(
            color = tint,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        val head = Path().apply {
            moveTo(w * 0.64f, h * 0.14f)
            lineTo(w * 0.84f, h * 0.24f)
            lineTo(w * 0.72f, h * 0.40f)
        }
        drawPath(head, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun StudioSearchCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.11f).coerceAtLeast(1.7.dp.toPx())
        val r = size.minDimension * 0.28f
        val c = Offset(w * 0.43f, h * 0.43f)
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = sw))
        drawLine(tint, Offset(c.x + r * 0.72f, c.y + r * 0.72f), Offset(w * 0.84f, h * 0.84f), sw * 1.1f, StrokeCap.Round)
    }
}

@Composable
internal fun StudioUnlockCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.11f).coerceAtLeast(1.6.dp.toPx())
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.22f, h * 0.46f),
            size = Size(w * 0.56f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.30f, h * 0.16f),
            size = Size(w * 0.40f, h * 0.46f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}

@Composable
internal fun StudioKickUserCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.10f).coerceAtLeast(1.6.dp.toPx())
        drawCircle(color = tint, radius = w * 0.15f, center = Offset(w * 0.38f, h * 0.32f))
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.12f, h * 0.54f),
            size = Size(w * 0.52f, h * 0.44f)
        )
        drawLine(tint, Offset(w * 0.64f, h * 0.46f), Offset(w * 0.90f, h * 0.46f), sw * 1.1f, StrokeCap.Round)
    }
}
