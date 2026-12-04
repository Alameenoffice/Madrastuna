package com.example.livebroadcast

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Studio spatial palette tokens (Dark & Light coherent)
internal val StudioDeepIndigoTop = Color(0xFF07111F)
internal val StudioDeepEmeraldMid = Color(0xFF0A2420)
internal val StudioDeepFloorBottom = Color(0xFF061616)
internal val StudioCyanGlow = Color(0xFF22D3EE)
internal val StudioEmeraldNeon = Color(0xFF10B981)
internal val StudioGoldGlow = Color(0xFFF5C55B)
internal val StudioCoralMuted = Color(0xFFEF4444)

internal val StudioLightTop = Color(0xFFF1F7F6)
internal val StudioLightMid = Color(0xFFE4F4EE)
internal val StudioLightBottom = Color(0xFFEDF6F3)

/**
 * Silent floating visual reaction types drawn 100% with Compose Canvas (zero emojis).
 */
enum class StudioReactionType(val arabicLabel: String) {
    CLAP("تصفيق"),
    STAR("نجمة تشجيع"),
    LIKE("إعجاب")
}

data class FloatingStudioReaction(
    val id: Long,
    val type: StudioReactionType,
    val horizontalFraction: Float
)

/**
 * Spatial acoustic studio backdrop:
 * - Deep indigo-emerald gradient (Dark) or luminous emerald-mist (Light)
 * - Soft overhead studio spotlight beams
 * - Perspective vanishing grid floor fading smoothly into the horizon
 */
@Composable
internal fun SpatialStudioFloorAndSpotlightsCanvas(
    isDark: Boolean,
    audioEnergy: Float,
    modifier: Modifier = Modifier
) {
    val clampedEnergy = audioEnergy.coerceIn(0f, 1f)
    val smoothEnergy by animateFloatAsState(
        targetValue = clampedEnergy,
        animationSpec = tween(durationMillis = 160),
        label = "studio_bg_energy"
    )
    val infinite = rememberInfiniteTransition(label = "studio_spotlight_drift")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "studio_drift_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1) Base studio atmospheric gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(StudioDeepIndigoTop, StudioDeepEmeraldMid, StudioDeepFloorBottom)
                } else {
                    listOf(StudioLightTop, StudioLightMid, StudioLightBottom)
                }
            )
        )

        // 2) Soft overhead spotlight cones
        val beamBoost = 0.06f * smoothEnergy
        val leftBeamX = w * (0.24f + 0.03f * sin(drift))
        val rightBeamX = w * (0.76f + 0.03f * cos(drift))

        val leftBeam = Path().apply {
            moveTo(leftBeamX - w * 0.05f, 0f)
            lineTo(leftBeamX + w * 0.05f, 0f)
            lineTo(leftBeamX + w * 0.34f, h * 0.62f)
            lineTo(leftBeamX - w * 0.28f, h * 0.62f)
            close()
        }
        drawPath(
            path = leftBeam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (isDark) StudioCyanGlow else StudioEmeraldNeon).copy(alpha = (if (isDark) 0.14f else 0.09f) + beamBoost),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.62f
            )
        )

        val rightBeam = Path().apply {
            moveTo(rightBeamX - w * 0.05f, 0f)
            lineTo(rightBeamX + w * 0.05f, 0f)
            lineTo(rightBeamX + w * 0.28f, h * 0.62f)
            lineTo(rightBeamX - w * 0.34f, h * 0.62f)
            close()
        }
        drawPath(
            path = rightBeam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (isDark) StudioGoldGlow else BroadcastGoldAccent).copy(alpha = (if (isDark) 0.11f else 0.08f) + beamBoost * 0.7f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.62f
            )
        )

        // Central overhead ambient radial glow behind Host pedestal
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) StudioEmeraldNeon else Color(0xFF059669)).copy(
                        alpha = (if (isDark) 0.18f else 0.10f) + smoothEnergy * 0.14f
                    ),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.28f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.5f, h * 0.28f)
        )

        // 3) Perspective vanishing studio grid floor fading into depth
        val horizonY = h * 0.66f
        val vanishX = w * 0.5f
        val gridTint = if (isDark) StudioCyanGlow else BroadcastRichEmerald
        val gridBaseAlpha = if (isDark) 0.16f else 0.10f

        // Horizontal perspective depth lines (exponentially spaced toward horizon)
        val rows = 8
        for (i in 1..rows) {
            val t = i / rows.toFloat()
            val eased = t * t
            val y = horizonY + (h - horizonY) * eased
            val alpha = (gridBaseAlpha * (0.25f + 0.75f * eased)).coerceIn(0f, 0.3f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        gridTint.copy(alpha = alpha),
                        Color.Transparent
                    )
                ),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = (0.7f + 0.6f * eased).dp.toPx()
            )
        }

        // Radial perspective converging rays from vanishing point
        val rays = 10
        for (i in -rays / 2..rays / 2) {
            val bottomX = vanishX + (i.toFloat() / (rays / 2f)) * (w * 0.92f)
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        gridTint.copy(alpha = gridBaseAlpha * 0.85f)
                    ),
                    startY = horizonY,
                    endY = h
                ),
                start = Offset(vanishX + (bottomX - vanishX) * 0.14f, horizonY),
                end = Offset(bottomX, h),
                strokeWidth = 0.85.dp.toPx()
            )
        }
    }
}

/**
 * Central Technical Audio Equalizer with translucent glass gradient bars
 * and a soft mirrored reflection below, driven live by WebView AnalyserNode audio levels.
 */
@Composable
internal fun LiveStudioEqualizerCanvas(
    audioLevel: Float,
    isActive: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val targetLevel = if (isActive) audioLevel.coerceIn(0.08f, 1f) else 0.04f
    val smoothLevel by animateFloatAsState(
        targetValue = targetLevel,
        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
        label = "studio_eq_level"
    )
    val infinite = rememberInfiniteTransition(label = "studio_eq_wave")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "studio_eq_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 21
        val w = size.width
        val h = size.height
        val baselineY = h * 0.66f
        val maxUpperH = baselineY - 4.dp.toPx()
        val maxReflectH = (h - baselineY) * 0.78f

        val slotW = w / barCount
        val barW = (slotW * 0.56f).coerceIn(3.dp.toPx(), 10.dp.toPx())
        val corner = CornerRadius(barW / 2f, barW / 2f)

        // Subtle horizon glass line
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (isDark) StudioCyanGlow else BroadcastRichEmerald).copy(alpha = 0.38f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, baselineY),
            end = Offset(w, baselineY),
            strokeWidth = 1.dp.toPx()
        )

        val centerIdx = (barCount - 1) / 2f
        for (i in 0 until barCount) {
            val distFromCenter = kotlin.math.abs(i - centerIdx) / centerIdx
            val envelope = (1f - distFromCenter * 0.68f).coerceIn(0.22f, 1f)
            val harmonic = 0.52f + 0.48f * sin(wavePhase + i * 0.62f).toFloat()
            val harmonic2 = 0.5f + 0.5f * cos(wavePhase * 1.4f - i * 0.41f).toFloat()
            val idleFloor = 0.11f * envelope
            val activeAmp = (smoothLevel * (0.45f + 0.55f * harmonic * (0.7f + 0.3f * harmonic2)) * envelope)
            val normHeight = (idleFloor + activeAmp).coerceIn(0.08f, 1f)

            val upperH = maxUpperH * normHeight
            val reflectH = maxReflectH * normHeight * 0.62f
            val x = i * slotW + (slotW - barW) / 2f

            val barBrush = Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(
                        StudioGoldGlow.copy(alpha = 0.92f),
                        StudioCyanGlow.copy(alpha = 0.88f),
                        StudioEmeraldNeon.copy(alpha = 0.76f)
                    )
                } else {
                    listOf(
                        BroadcastGoldAccent.copy(alpha = 0.92f),
                        Color(0xFF0D9488).copy(alpha = 0.88f),
                        BroadcastRichEmerald.copy(alpha = 0.80f)
                    )
                },
                startY = baselineY - upperH,
                endY = baselineY
            )

            // Main luminous glass bar
            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(x, baselineY - upperH),
                size = Size(barW, upperH),
                cornerRadius = corner
            )

            // Soft mirrored reflection below baseline
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        (if (isDark) StudioCyanGlow else StudioEmeraldNeon).copy(alpha = if (isActive) 0.28f else 0.14f),
                        Color.Transparent
                    ),
                    startY = baselineY + 1.5.dp.toPx(),
                    endY = baselineY + 1.5.dp.toPx() + reflectH
                ),
                topLeft = Offset(x, baselineY + 1.5.dp.toPx()),
                size = Size(barW, reflectH),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Compact inline waveform bar displayed beneath an active promoted speaker's name.
 */
@Composable
internal fun MiniSpeakerWaveformCanvas(
    audioLevel: Float,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "mini_speaker_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_speaker_phase"
    )
    val smoothLevel by animateFloatAsState(
        targetValue = if (isActive) audioLevel.coerceIn(0.22f, 1f) else 0.10f,
        animationSpec = tween(durationMillis = 120),
        label = "mini_speaker_level"
    )

    Canvas(modifier = modifier) {
        val bars = 9
        val slotW = size.width / bars
        val barW = (slotW * 0.52f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
        val midY = size.height / 2f

        for (i in 0 until bars) {
            val weight = 1f - kotlin.math.abs(i - 4) / 5.5f
            val osc = if (isActive) 0.45f + 0.55f * sin(phase + i * 0.85f).toFloat() else 0.2f
            val halfH = (size.height * 0.45f * smoothLevel * weight * osc).coerceAtLeast(1.8.dp.toPx())
            val x = i * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = accentColor.copy(alpha = if (isActive) 0.90f else 0.35f),
                topLeft = Offset(x, midY - halfH),
                size = Size(barW, halfH * 2f),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Canvas Audio Signal Quality indicator (4 ascending bars colored by connection status).
 */
@Composable
internal fun StudioSignalQualityCanvas(
    connectionState: AudioEngineConnectionState,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val activeBars = when (connectionState) {
        AudioEngineConnectionState.CONNECTED -> if (audioLevel > 0.04f) 4 else 3
        AudioEngineConnectionState.CONNECTING -> 2
        AudioEngineConnectionState.ERROR -> 1
    }
    val activeColor = when (connectionState) {
        AudioEngineConnectionState.CONNECTED -> Color(0xFF34D399)
        AudioEngineConnectionState.CONNECTING -> StudioGoldGlow
        AudioEngineConnectionState.ERROR -> Color(0xFFF87171)
    }

    Canvas(modifier = modifier) {
        val barCount = 4
        val gap = 2.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val frac = (i + 1) / barCount.toFloat()
            val barH = size.height * (0.34f + 0.66f * frac)
            val x = i * (barW + gap)
            val y = size.height - barH
            val isLit = i < activeBars
            drawRoundRect(
                color = if (isLit) activeColor else Color.White.copy(alpha = 0.25f),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Expanding cyan-gold acoustic spectrum ring surrounding active speakers,
 * driven directly by live AnalyserNode audio level.
 */
@Composable
internal fun SpeakerLiveSpectrumRingCanvas(
    audioLevel: Float,
    isSpeaking: Boolean,
    isMicOn: Boolean,
    isHost: Boolean,
    modifier: Modifier = Modifier
) {
    val smoothLevel by animateFloatAsState(
        targetValue = if (isMicOn && isSpeaking) audioLevel.coerceIn(0.28f, 1f) else if (isMicOn) 0.14f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "speaker_ring_energy"
    )
    val infinite = rememberInfiniteTransition(label = "speaker_spectrum_ring")
    val ripple1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_r1"
    )
    val ripple2 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, delayMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_r2"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.365f
        val maxExpand = size.minDimension * (0.095f + 0.055f * smoothLevel)

        if (isMicOn && isSpeaking) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(StudioCyanGlow, StudioGoldGlow, StudioEmeraldNeon, StudioCyanGlow),
                    center = center
                ),
                radius = baseRadius + maxExpand * ripple1,
                center = center,
                alpha = (1f - ripple1) * (0.48f + 0.32f * smoothLevel),
                style = Stroke(width = 2.6.dp.toPx())
            )
            drawCircle(
                color = StudioGoldGlow.copy(alpha = (1f - ripple2) * (0.38f + 0.25f * smoothLevel)),
                radius = baseRadius + maxExpand * ripple2,
                center = center,
                style = Stroke(width = 1.9.dp.toPx())
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(StudioCyanGlow, StudioEmeraldNeon, StudioGoldGlow, StudioCyanGlow),
                    center = center
                ),
                radius = baseRadius + 2.dp.toPx(),
                center = center,
                style = Stroke(width = 2.8.dp.toPx())
            )
        } else if (isMicOn) {
            drawCircle(
                color = StudioEmeraldNeon.copy(alpha = 0.45f),
                radius = baseRadius + 2.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        } else {
            drawCircle(
                color = if (isHost) StudioGoldGlow.copy(alpha = 0.42f) else Color(0xFF94A3B8).copy(alpha = 0.32f),
                radius = baseRadius + 1.5.dp.toPx(),
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}

// =========================================================================================
// STUDIO CANVAS VECTOR ICONS (ZERO EMOJIS, ZERO Icons.Default.*, ZERO AutoAwesome)
// =========================================================================================

/**
 * Studio condenser microphone icon with live acoustic waves when active, or bold coral mute slash.
 */
@Composable
internal fun StudioMicCanvasIcon(
    isMicOn: Boolean,
    tint: Color,
    audioLevel: Float = 0f,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.095f).coerceAtLeast(1.8.dp.toPx())
        val cx = w * 0.5f

        // Capsule body
        val capW = w * 0.30f
        val capH = h * 0.44f
        val capTop = h * 0.13f
        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - capW / 2f, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
        )

        // Cradle U-arc
        val arcR = w * 0.26f
        val arcCenterY = capTop + capH * 0.72f
        drawArc(
            color = tint,
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(cx - arcR, arcCenterY - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Stem & Base
        val stemTop = arcCenterY + arcR
        val stemBottom = h * 0.87f
        drawLine(
            color = tint,
            start = Offset(cx, stemTop),
            end = Offset(cx, stemBottom),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(cx - w * 0.18f, stemBottom),
            end = Offset(cx + w * 0.18f, stemBottom),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        if (isMicOn) {
            // Subtle side acoustic arcs pulsing with audioLevel
            val waveAlpha = (0.45f + 0.55f * audioLevel.coerceIn(0f, 1f))
            val rWave = w * 0.39f
            drawArc(
                color = tint.copy(alpha = waveAlpha),
                startAngle = -34f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = Offset(cx - rWave, h * 0.35f - rWave),
                size = Size(rWave * 2f, rWave * 2f),
                style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round)
            )
            drawArc(
                color = tint.copy(alpha = waveAlpha),
                startAngle = 146f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = Offset(cx - rWave, h * 0.35f - rWave),
                size = Size(rWave * 2f, rWave * 2f),
                style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round)
            )
        } else {
            // Bold mute diagonal slash
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.16f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = strokeW * 1.15f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Audio output route Canvas icon: Loudspeaker / Earpiece / Bluetooth headset.
 */
@Composable
internal fun StudioAudioRouteCanvasIcon(
    route: BroadcastAudioRoute,
    tint: Color,
    modifier: Modifier = Modifier.size(21.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.09f).coerceAtLeast(1.7.dp.toPx())

        when (route) {
            BroadcastAudioRoute.SPEAKER -> {
                // Speaker cone + 2 sound waves
                val cone = Path().apply {
                    moveTo(w * 0.14f, h * 0.38f)
                    lineTo(w * 0.33f, h * 0.38f)
                    lineTo(w * 0.54f, h * 0.20f)
                    lineTo(w * 0.54f, h * 0.80f)
                    lineTo(w * 0.33f, h * 0.62f)
                    lineTo(w * 0.14f, h * 0.62f)
                    close()
                }
                drawPath(cone, color = tint)
                val r1 = w * 0.18f
                val r2 = w * 0.31f
                drawArc(
                    color = tint,
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(w * 0.55f - r1, h * 0.5f - r1),
                    size = Size(r1 * 2f, r1 * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint.copy(alpha = 0.75f),
                    startAngle = -46f,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = Offset(w * 0.55f - r2, h * 0.5f - r2),
                    size = Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }

            BroadcastAudioRoute.EARPIECE -> {
                // Phone handset / ear acoustic receiver curve
                val handset = Path().apply {
                    moveTo(w * 0.26f, h * 0.18f)
                    cubicTo(w * 0.14f, h * 0.38f, w * 0.28f, h * 0.72f, w * 0.58f, h * 0.82f)
                    cubicTo(w * 0.70f, h * 0.86f, w * 0.82f, h * 0.76f, w * 0.80f, h * 0.65f)
                    lineTo(w * 0.66f, h * 0.58f)
                    lineTo(w * 0.58f, h * 0.65f)
                    cubicTo(w * 0.44f, h * 0.58f, w * 0.37f, h * 0.46f, w * 0.36f, h * 0.34f)
                    lineTo(w * 0.44f, h * 0.27f)
                    lineTo(w * 0.37f, h * 0.16f)
                    close()
                }
                drawPath(handset, color = tint)
            }

            BroadcastAudioRoute.BLUETOOTH -> {
                // Crisp Bluetooth rune inside subtle headset arc
                val bt = Path().apply {
                    moveTo(w * 0.32f, h * 0.31f)
                    lineTo(w * 0.68f, h * 0.67f)
                    lineTo(w * 0.50f, h * 0.85f)
                    lineTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.68f, h * 0.33f)
                    lineTo(w * 0.32f, h * 0.69f)
                }
                drawPath(
                    path = bt,
                    color = tint,
                    style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * Raised hand Canvas icon for listeners requesting the stage microphone.
 */
@Composable
internal fun StudioHandRaiseCanvasIcon(
    tint: Color,
    isRaised: Boolean = false,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.10f).coerceAtLeast(1.8.dp.toPx())

        // Palm rounded base
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.28f, h * 0.45f),
            size = Size(w * 0.44f, h * 0.41f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // Four upright fingers
        val fingerXs = listOf(0.32f, 0.43f, 0.54f, 0.65f)
        val fingerTops = listOf(0.24f, 0.15f, 0.17f, 0.27f)
        for (i in fingerXs.indices) {
            drawLine(
                color = tint,
                start = Offset(w * fingerXs[i], h * 0.52f),
                end = Offset(w * fingerXs[i], h * fingerTops[i]),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
        // Thumb on side
        drawLine(
            color = tint,
            start = Offset(w * 0.31f, h * 0.66f),
            end = Offset(w * 0.18f, h * 0.48f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        if (isRaised) {
            // Subtle energetic halo arc above raised hand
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

/**
 * Moderation shield Canvas icon.
 */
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
        drawPath(shield, color = tint.copy(alpha = 0.25f))
        drawPath(
            shield,
            color = tint,
            style = Stroke(width = (w * 0.10f).coerceAtLeast(1.6.dp.toPx()), join = StrokeJoin.Round)
        )
        // Checkmark inside shield
        val check = Path().apply {
            moveTo(w * 0.35f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.63f)
            lineTo(w * 0.67f, h * 0.39f)
        }
        drawPath(
            check,
            color = tint,
            style = Stroke(width = (w * 0.10f).coerceAtLeast(1.6.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Bell / Urgent invite Canvas icon.
 */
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
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.09f),
            end = Offset(w * 0.50f, h * 0.17f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Audience / Participants Canvas icon.
 */
@Composable
internal fun StudioGroupCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Center person
        drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.31f))
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.24f, h * 0.52f),
            size = Size(w * 0.52f, h * 0.46f)
        )
        // Side person hint
        drawCircle(color = tint.copy(alpha = 0.68f), radius = w * 0.10f, center = Offset(w * 0.20f, h * 0.38f))
        drawCircle(color = tint.copy(alpha = 0.68f), radius = w * 0.10f, center = Offset(w * 0.80f, h * 0.38f))
    }
}

/**
 * Add speaker / Co-host Canvas icon.
 */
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
        // Plus symbol
        drawLine(
            color = tint,
            start = Offset(w * 0.76f, h * 0.28f),
            end = Offset(w * 0.76f, h * 0.56f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.62f, h * 0.42f),
            end = Offset(w * 0.90f, h * 0.42f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

/**
 * End broadcast / hang-up handset Canvas icon.
 */
@Composable
internal fun StudioEndCallCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.15f).coerceAtLeast(2.4.dp.toPx())
        drawArc(
            color = tint,
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.34f),
            size = Size(w * 0.84f, h * 0.72f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}

/**
 * Leave room door/arrow Canvas icon.
 */
@Composable
internal fun StudioLeaveDoorCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.10f).coerceAtLeast(1.7.dp.toPx())
        // Door frame
        val frame = Path().apply {
            moveTo(w * 0.52f, h * 0.18f)
            lineTo(w * 0.20f, h * 0.18f)
            lineTo(w * 0.20f, h * 0.82f)
            lineTo(w * 0.52f, h * 0.82f)
        }
        drawPath(frame, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Outgoing arrow
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.50f),
            end = Offset(w * 0.84f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.68f, h * 0.34f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.68f, h * 0.66f)
        }
        drawPath(arrowHead, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Checkmark, Close (X), Block, Refresh, Search, Crown, and Speaker-Demote Canvas icons.
 */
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
        drawLine(
            color = tint,
            start = Offset(c.x - r * 0.68f, c.y - r * 0.68f),
            end = Offset(c.x + r * 0.68f, c.y + r * 0.68f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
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
        drawLine(
            color = tint,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(w * 0.84f, h * 0.84f),
            strokeWidth = sw * 1.1f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun StudioCrownCanvasIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(15.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.76f)
            lineTo(w * 0.10f, h * 0.30f)
            lineTo(w * 0.33f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.90f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.76f)
            close()
        }
        drawPath(crown, color = tint)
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
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.46f),
            end = Offset(w * 0.90f, h * 0.46f),
            strokeWidth = sw * 1.1f,
            cap = StrokeCap.Round
        )
    }
}

// =========================================================================================
// SILENT FLOATING CANVAS REACTIONS (CLAP / ENCOURAGEMENT STAR / LIKE — ZERO EMOJIS)
// =========================================================================================

@Composable
internal fun StudioReactionCanvasIcon(
    type: StudioReactionType,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        drawStudioReactionShape(type, size.width, size.height)
    }
}

private fun DrawScope.drawStudioReactionShape(
    type: StudioReactionType,
    w: Float,
    h: Float
) {
    when (type) {
        StudioReactionType.STAR -> {
            val cx = w / 2f
            val cy = h / 2f
            val outerR = minOf(w, h) * 0.46f
            val innerR = outerR * 0.45f
            val star = Path()
            for (i in 0 until 10) {
                val angle = (-PI / 2.0) + i * (PI / 5.0)
                val r = if (i % 2 == 0) outerR else innerR
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
            }
            star.close()
            drawPath(
                path = star,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))
                )
            )
            drawPath(
                path = star,
                color = Color(0xFFFFFBEB).copy(alpha = 0.7f),
                style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
            )
        }

        StudioReactionType.CLAP -> {
            // Stylized two clapping palms + golden spark rays
            val palmBack = Path().apply {
                moveTo(w * 0.24f, h * 0.78f)
                lineTo(w * 0.16f, h * 0.48f)
                lineTo(w * 0.34f, h * 0.24f)
                lineTo(w * 0.56f, h * 0.46f)
                lineTo(w * 0.44f, h * 0.80f)
                close()
            }
            val palmFront = Path().apply {
                moveTo(w * 0.44f, h * 0.84f)
                lineTo(w * 0.36f, h * 0.54f)
                lineTo(w * 0.58f, h * 0.28f)
                lineTo(w * 0.78f, h * 0.52f)
                lineTo(w * 0.64f, h * 0.86f)
                close()
            }
            drawPath(palmBack, color = Color(0xFFFBBF24))
            drawPath(palmFront, color = Color(0xFFFDE68A))
            // Impact spark rays at top-right
            val sw = 1.6.dp.toPx()
            drawLine(StudioCyanGlow, Offset(w * 0.68f, h * 0.16f), Offset(w * 0.78f, h * 0.08f), sw, StrokeCap.Round)
            drawLine(StudioGoldGlow, Offset(w * 0.80f, h * 0.28f), Offset(w * 0.92f, h * 0.24f), sw, StrokeCap.Round)
            drawLine(StudioCyanGlow, Offset(w * 0.54f, h * 0.14f), Offset(w * 0.56f, h * 0.05f), sw, StrokeCap.Round)
        }

        StudioReactionType.LIKE -> {
            // Crisp glowing cyan-emerald thumbs-up vector
            val thumb = Path().apply {
                moveTo(w * 0.34f, h * 0.44f)
                lineTo(w * 0.52f, h * 0.16f)
                cubicTo(w * 0.60f, h * 0.14f, w * 0.64f, h * 0.22f, w * 0.60f, h * 0.34f)
                lineTo(w * 0.56f, h * 0.42f)
                lineTo(w * 0.78f, h * 0.42f)
                cubicTo(w * 0.86f, h * 0.42f, w * 0.88f, h * 0.50f, w * 0.84f, h * 0.60f)
                lineTo(w * 0.78f, h * 0.76f)
                cubicTo(w * 0.75f, h * 0.83f, w * 0.69f, h * 0.85f, w * 0.60f, h * 0.85f)
                lineTo(w * 0.34f, h * 0.85f)
                close()
            }
            drawRoundRect(
                color = StudioCyanGlow,
                topLeft = Offset(w * 0.14f, h * 0.45f),
                size = Size(w * 0.16f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawPath(
                path = thumb,
                brush = Brush.linearGradient(
                    colors = listOf(StudioCyanGlow, StudioEmeraldNeon)
                )
            )
        }
    }
}

/**
 * Full-overlay silent floating reaction stream rising smoothly above the studio floor.
 */
@Composable
internal fun FloatingStudioReactionsOverlay(
    reactions: List<FloatingStudioReaction>,
    onReactionExpired: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        reactions.forEach { reaction ->
            androidx.compose.runtime.key(reaction.id) {
                SingleRisingStudioReaction(
                    reaction = reaction,
                    onFinished = { onReactionExpired(reaction.id) }
                )
            }
        }
    }
}

@Composable
private fun SingleRisingStudioReaction(
    reaction: FloatingStudioReaction,
    onFinished: () -> Unit
) {
    var targetProgress by remember { mutableFloatStateOf(0f) }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1950, easing = FastOutSlowInEasing),
        label = "floating_reaction_rise"
    )

    LaunchedEffect(reaction.id) {
        targetProgress = 1f
        delay(2000L)
        onFinished()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val alpha = when {
            progress < 0.18f -> progress / 0.18f
            progress > 0.72f -> ((1f - progress) / 0.28f).coerceIn(0f, 1f)
            else -> 1f
        }
        val iconSize = (28.dp.toPx() * (0.85f + 0.35f * sin(progress * PI).toFloat()))
        val swayX = sin(progress * PI * 2.5).toFloat() * 18.dp.toPx()
        val x = (size.width * reaction.horizontalFraction + swayX).coerceIn(iconSize, size.width - iconSize)
        val y = size.height * (0.86f - 0.56f * progress)

        if (alpha > 0.01f) {
            // Soft luminous halo behind rising reaction
            drawCircle(
                color = when (reaction.type) {
                    StudioReactionType.STAR -> StudioGoldGlow.copy(alpha = alpha * 0.28f)
                    StudioReactionType.CLAP -> Color(0xFFFBBF24).copy(alpha = alpha * 0.26f)
                    StudioReactionType.LIKE -> StudioCyanGlow.copy(alpha = alpha * 0.28f)
                },
                radius = iconSize * 0.78f,
                center = Offset(x, y)
            )
            drawContext.canvas.save()
            drawContext.canvas.translate(x - iconSize / 2f, y - iconSize / 2f)
            drawStudioReactionShape(reaction.type, iconSize, iconSize)
            drawContext.canvas.restore()
        }
    }
}
