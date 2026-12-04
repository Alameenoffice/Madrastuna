package com.example.livebroadcast

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =========================================================================================
// OBSIDIAN EMERALD NIGHT STUDIO PALETTE TOKENS
// =========================================================================================

internal val ObsidianStudioTop = Color(0xFF05110F)
internal val ObsidianStudioMid = Color(0xFF0A1F1C)
internal val ObsidianStudioBottom = Color(0xFF061312)
internal val ObsidianSheetSurface = Color(0xFF081A17)
internal val ObsidianGlassFill = Color(0xFFFFFFFF).copy(alpha = 0.06f)
internal val ObsidianGlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.11f)

internal val StudioCyanGlow = Color(0xFF22D3EE)
internal val StudioEmeraldNeon = Color(0xFF10B981)
internal val StudioGoldGlow = Color(0xFFF5C55B)
internal val StudioCoralMuted = Color(0xFFE11D48)

/**
 * Silent floating visual reaction types drawn 100% with Compose Canvas (zero emojis).
 */
enum class StudioReactionType(val arabicLabel: String) {
    CLAP("تصفيق"),
    STAR("نجمة"),
    LIKE("إعجاب")
}

data class FloatingStudioReaction(
    val id: Long,
    val type: StudioReactionType,
    val horizontalFraction: Float
)

// =========================================================================================
// SEAMLESS OBSIDIAN NIGHT STUDIO ATMOSPHERE, CONCENTRIC HALOS & SILKY SINE WAVES
// ZERO internal rememberInfiniteTransition — driven strictly by ONE shared masterPhaseState!
// =========================================================================================

/**
 * Full-screen Obsidian Emerald Night Studio backdrop (#05110F -> #0A1F1C -> #061312)
 * with ONE soft atmospheric radial glow behind the central Host stage area.
 */
@Composable
internal fun ObsidianStudioAtmosphereBackdrop(
    modifier: Modifier = Modifier
) {
    val verticalPalette = remember {
        listOf(ObsidianStudioTop, ObsidianStudioMid, ObsidianStudioBottom)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(brush = Brush.verticalGradient(colors = verticalPalette))

        // Single soft atmospheric emerald-cyan aura behind the central Host avatar
        val glowCenter = Offset(w * 0.50f, h * 0.27f)
        val glowRadius = (w * 0.78f).coerceAtLeast(240.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    StudioEmeraldNeon.copy(alpha = 0.17f),
                    StudioCyanGlow.copy(alpha = 0.07f),
                    Color.Transparent
                ),
                center = glowCenter,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = glowCenter
        )
    }
}

/**
 * Soft concentric Canvas light halos expanding & breathing around the floating Host / Speaker avatar.
 * Reads `masterPhaseState.value` exclusively inside Canvas draw phase (ZERO recompositions!).
 */
@Composable
internal fun HostConcentricHaloCanvas(
    isMicOn: Boolean,
    isHost: Boolean,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier
) {
    val activeFactorState = animateFloatAsState(
        targetValue = if (isMicOn) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "host_halo_active_factor"
    )
    val sweepColors = remember {
        listOf(StudioCyanGlow, StudioGoldGlow, StudioEmeraldNeon, StudioCyanGlow)
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.34f
        val maxExpand = size.minDimension * 0.155f
        val phase = masterPhaseState.value
        val normCycle = (phase / (2.0 * PI).toFloat()).coerceIn(0f, 1f)
        val active = activeFactorState.value
        val breathe = 0.5f + 0.5f * sin(phase).toFloat()

        // Calm ambient inner bloom
        val bloomRadius = baseRadius + maxExpand * (0.45f + 0.55f * active * (0.65f + 0.35f * breathe))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isMicOn) StudioEmeraldNeon else StudioGoldGlow).copy(alpha = 0.10f + 0.18f * active),
                    StudioCyanGlow.copy(alpha = 0.09f * active),
                    Color.Transparent
                ),
                center = center,
                radius = bloomRadius
            ),
            radius = bloomRadius,
            center = center
        )

        if (active > 0.03f) {
            // 3 smooth staggered concentric expanding light halos
            for (ringIdx in 0..2) {
                val p = (normCycle + ringIdx * 0.333f) % 1f
                val eased = 1f - (1f - p) * (1f - p)
                val ringRadius = baseRadius + maxExpand * eased
                val ringAlpha = ((1f - p) * 0.62f * active).coerceIn(0f, 0.75f)
                val ringColor = when (ringIdx) {
                    0 -> StudioCyanGlow
                    1 -> StudioEmeraldNeon
                    else -> StudioGoldGlow
                }
                drawCircle(
                    color = ringColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = (2.2f - 1.0f * p).dp.toPx())
                )
            }

            // Luminous sculpted primary rim around avatar
            drawCircle(
                brush = Brush.sweepGradient(colors = sweepColors, center = center),
                radius = baseRadius + 1.8.dp.toPx(),
                center = center,
                alpha = 0.70f + 0.25f * breathe,
                style = Stroke(width = 2.6.dp.toPx())
            )
        } else {
            // Calm resting golden/silver rim when muted
            drawCircle(
                color = if (isHost) StudioGoldGlow.copy(alpha = 0.42f + 0.12f * breathe)
                else Color(0xFF94A3B8).copy(alpha = 0.34f),
                radius = baseRadius + 1.5.dp.toPx(),
                center = center,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
    }
}

/**
 * Integrated Silky Studio Sine Waves (NO black rectangle, NO bars/dashes!).
 * Transparent Canvas drawing 3 smooth intertwined sine waves (Cyan + Emerald + Fine Gold Thread)
 * flowing gracefully when active, and settling into a serene luminous line when muted.
 * Reads `masterPhaseState.value` strictly inside Canvas draw phase.
 */
@Composable
internal fun SilkyStudioSineWavesCanvas(
    isActive: Boolean,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier
) {
    val amplitudeFactorState = animateFloatAsState(
        targetValue = if (isActive) 1f else 0.08f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "silky_wave_amp"
    )
    val pathCyan = remember { Path() }
    val pathEmerald = remember { Path() }
    val pathGold = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val midY = h * 0.50f
        val maxAmp = h * 0.36f * amplitudeFactorState.value
        val phase = masterPhaseState.value
        val steps = 64

        pathCyan.reset()
        pathEmerald.reset()
        pathGold.reset()

        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = t * w
            // Smooth Hanning envelope tapering cleanly to 0 at both edges
            val env = sin(t * PI).toFloat().let { it * it }

            val yCyan = midY + sin(t * PI * 3.0 + phase * 2.0).toFloat() * maxAmp * env
            val yEmerald = midY + sin(t * PI * 2.4 - phase * 1.5 + 1.2).toFloat() * (maxAmp * 0.82f) * env
            val yGold = midY + sin(t * PI * 4.2 + phase * 1.0 + 2.4).toFloat() * (maxAmp * 0.56f) * env

            if (i == 0) {
                pathCyan.moveTo(x, yCyan)
                pathEmerald.moveTo(x, yEmerald)
                pathGold.moveTo(x, yGold)
            } else {
                pathCyan.lineTo(x, yCyan)
                pathEmerald.lineTo(x, yEmerald)
                pathGold.lineTo(x, yGold)
            }
        }

        val edgeFadeCyan = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, StudioCyanGlow.copy(alpha = 0.88f), StudioCyanGlow.copy(alpha = 0.92f), Color.Transparent)
        )
        val edgeFadeEmerald = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, StudioEmeraldNeon.copy(alpha = 0.82f), StudioEmeraldNeon.copy(alpha = 0.86f), Color.Transparent)
        )
        val edgeFadeGold = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, StudioGoldGlow.copy(alpha = 0.78f), StudioGoldGlow.copy(alpha = 0.84f), Color.Transparent)
        )

        // Soft diffused under-glow strokes
        drawPath(
            path = pathCyan,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, StudioCyanGlow.copy(alpha = 0.24f), Color.Transparent)
            ),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = pathEmerald,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, StudioEmeraldNeon.copy(alpha = 0.20f), Color.Transparent)
            ),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Crisp luminous silky wave ribbons
        drawPath(
            path = pathEmerald,
            brush = edgeFadeEmerald,
            style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = pathCyan,
            brush = edgeFadeCyan,
            style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = pathGold,
            brush = edgeFadeGold,
            style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Tiny luminous connection status indicator dot for the Top Bar subtitle.
 */
@Composable
internal fun StudioConnectionStatusDotCanvas(
    connectionState: AudioEngineConnectionState,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier.size(8.dp)
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.34f
        val pulse = 0.5f + 0.5f * sin(masterPhaseState.value * 2f).toFloat()
        val dotColor = when (connectionState) {
            AudioEngineConnectionState.CONNECTED -> Color(0xFF34D399)
            AudioEngineConnectionState.CONNECTING -> StudioGoldGlow
            AudioEngineConnectionState.ERROR -> Color(0xFFF87171)
        }
        val glowAlpha = if (connectionState == AudioEngineConnectionState.CONNECTING) {
            0.25f + 0.45f * pulse
        } else {
            0.34f
        }
        drawCircle(
            color = dotColor.copy(alpha = glowAlpha),
            radius = r * (1.45f + 0.35f * pulse),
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
// SCULPTED GLOSSY ORB BUTTONS & STUDIO CANVAS ICONS (ZERO rememberInfiniteTransition!)
// =========================================================================================

/**
 * Circular sculpted glossy orb button for the Floating Night Studio Dock.
 * Renders 3-stop radial gradient sphere, outer soft glow, bottom cast shadow, rim border,
 * and glossy top specular reflection arc.
 */
@Composable
internal fun SculptedOrbButton(
    orbSize: Dp,
    orbColors: List<Color>,
    glowColor: Color,
    borderColor: Color,
    contentDescriptionText: String,
    testTagName: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sculpted_orb_press"
    )

    Box(
        modifier = Modifier
            .size(orbSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val orbR = minOf(w, h) * 0.44f

            // Outer soft atmospheric aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.54f
                ),
                radius = minOf(w, h) * 0.54f,
                center = Offset(cx, cy)
            )

            // Subtle bottom cast shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.38f),
                topLeft = Offset(cx - orbR * 0.72f, cy + orbR * 0.72f),
                size = Size(orbR * 1.44f, orbR * 0.34f)
            )

            // Main sculpted 3-stop sphere fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = orbColors,
                    center = Offset(cx - orbR * 0.28f, cy - orbR * 0.32f),
                    radius = orbR * 1.45f
                ),
                radius = orbR,
                center = Offset(cx, cy)
            )

            // Crisp luminous glass rim
            drawCircle(
                color = borderColor,
                radius = orbR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Top glossy specular reflection arc
            drawArc(
                color = Color.White.copy(alpha = 0.52f),
                startAngle = 212f,
                sweepAngle = 116f,
                useCenter = false,
                topLeft = Offset(cx - orbR * 0.84f, cy - orbR * 0.86f),
                size = Size(orbR * 1.68f, orbR * 1.68f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        content()
    }
}

/**
 * Sculpted metallic studio condenser microphone with spring perspective flip on toggle.
 * ZERO internal rememberInfiniteTransition!
 */
@Composable
internal fun SculptedMicCanvasIcon(
    isMicOn: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val density = LocalDensity.current.density
    val flipRotation by animateFloatAsState(
        targetValue = if (isMicOn) 0f else 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sculpted_mic_flip"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            cameraDistance = 12f * density
            rotationY = if (flipRotation > 90f) flipRotation - 180f else flipRotation
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val sw = (w * 0.088f).coerceAtLeast(1.8.dp.toPx())

        val bodyColors = if (isMicOn) {
            listOf(Color.White, Color(0xFFD1FAE5), Color(0xFF6EE7B7))
        } else {
            listOf(Color.White, Color(0xFFFECDD3), Color(0xFFFDA4AF))
        }
        val frameColor = Color.White.copy(alpha = 0.94f)

        val capW = w * 0.32f
        val capH = h * 0.44f
        val capTop = h * 0.12f

        // Subtle capsule drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(cx - capW / 2f + 1.dp.toPx(), capTop + 1.2.dp.toPx()),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
        )
        // Sculpted capsule body
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = bodyColors,
                start = Offset(cx - capW / 2f, capTop),
                end = Offset(cx + capW / 2f, capTop + capH)
            ),
            topLeft = Offset(cx - capW / 2f, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
        )

        // Fine acoustic grille slots
        for (g in 1..3) {
            val gy = capTop + capH * (0.20f + g * 0.14f)
            drawLine(
                color = if (isMicOn) Color(0xFF047857).copy(alpha = 0.45f) else Color(0xFF881337).copy(alpha = 0.45f),
                start = Offset(cx - capW * 0.25f, gy),
                end = Offset(cx + capW * 0.25f, gy),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Cradle U-arc, stem & base
        val arcR = w * 0.27f
        val arcCy = capTop + capH * 0.72f
        drawArc(
            color = frameColor,
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(cx - arcR, arcCy - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        val stemTop = arcCy + arcR
        val stemBottom = h * 0.86f
        drawLine(frameColor, Offset(cx, stemTop), Offset(cx, stemBottom), sw, StrokeCap.Round)
        drawLine(frameColor, Offset(cx - w * 0.19f, stemBottom), Offset(cx + w * 0.19f, stemBottom), sw * 1.05f, StrokeCap.Round)

        if (!isMicOn) {
            // Bold beveled mute slash
            drawLine(
                color = Color(0xFF4C0519).copy(alpha = 0.75f),
                start = Offset(w * 0.16f, h * 0.19f),
                end = Offset(w * 0.84f, h * 0.87f),
                strokeWidth = sw * 1.45f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.16f, h * 0.16f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = sw * 1.05f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Sculpted silver-blue audio output icon (Loudspeaker / Earpiece / Bluetooth)
 * driven strictly inside draw phase by shared `masterPhaseState`.
 */
@Composable
internal fun SculptedAudioRouteCanvasIcon(
    route: BroadcastAudioRoute,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier.size(23.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.088f).coerceAtLeast(1.7.dp.toPx())
        val waveAlpha = 0.55f + 0.45f * (0.5f + 0.5f * sin(masterPhaseState.value * 2f).toFloat())

        val metallicBrush = Brush.linearGradient(
            colors = listOf(Color.White, Color(0xFFBAE6FD), Color(0xFF7DD3FC)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )

        when (route) {
            BroadcastAudioRoute.SPEAKER -> {
                val cone = Path().apply {
                    moveTo(w * 0.12f, h * 0.37f)
                    lineTo(w * 0.32f, h * 0.37f)
                    lineTo(w * 0.54f, h * 0.17f)
                    lineTo(w * 0.54f, h * 0.83f)
                    lineTo(w * 0.32f, h * 0.63f)
                    lineTo(w * 0.12f, h * 0.63f)
                    close()
                }
                drawPath(cone, brush = metallicBrush)
                val r1 = w * 0.18f
                val r2 = w * 0.32f
                drawArc(
                    color = Color.White.copy(alpha = waveAlpha),
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(w * 0.56f - r1, h * 0.50f - r1),
                    size = Size(r1 * 2f, r1 * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = StudioCyanGlow.copy(alpha = 0.40f + 0.45f * (1f - waveAlpha * 0.4f)),
                    startAngle = -46f,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = Offset(w * 0.56f - r2, h * 0.50f - r2),
                    size = Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = sw * 0.82f, cap = StrokeCap.Round)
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
                drawPath(handset, brush = metallicBrush)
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
                    brush = metallicBrush,
                    style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * Sculpted golden-glint moderation shield driven strictly inside draw phase by `masterPhaseState`.
 */
@Composable
internal fun SculptedShieldCanvasIcon(
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier.size(23.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.088f).coerceAtLeast(1.6.dp.toPx())
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.09f)
            lineTo(w * 0.86f, h * 0.24f)
            lineTo(w * 0.86f, h * 0.53f)
            cubicTo(w * 0.86f, h * 0.75f, w * 0.68f, h * 0.87f, w * 0.50f, h * 0.93f)
            cubicTo(w * 0.32f, h * 0.87f, w * 0.14f, h * 0.75f, w * 0.14f, h * 0.53f)
            lineTo(w * 0.14f, h * 0.24f)
            close()
        }

        drawPath(
            path = shield,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFEF9C3), StudioGoldGlow, Color(0xFFD97706)),
                start = Offset(w * 0.15f, h * 0.10f),
                end = Offset(w * 0.85f, h * 0.90f)
            )
        )

        val norm = (masterPhaseState.value / (2.0 * PI).toFloat()).coerceIn(0f, 1f)
        val sx = w * (0.20f + 0.60f * norm)
        drawLine(
            color = Color.White.copy(alpha = 0.38f * sin(norm * PI).toFloat()),
            start = Offset(sx - w * 0.08f, h * 0.22f),
            end = Offset(sx + w * 0.06f, h * 0.74f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )

        drawPath(
            path = shield,
            color = Color.White.copy(alpha = 0.75f),
            style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round)
        )

        val check = Path().apply {
            moveTo(w * 0.34f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.63f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(
            path = check,
            color = Color(0xFF2D1B03),
            style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Sculpted burnished golden crown perched atop the Host's upper rim.
 */
@Composable
internal fun SculptedCrownCanvasIcon(
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.33f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.78f)
            close()
        }
        // Soft golden halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(StudioGoldGlow.copy(alpha = 0.44f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.5f, h * 0.52f)
        )
        // Burnished 3-stop gold fill
        drawPath(
            path = crown,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFEF9C3), StudioGoldGlow, Color(0xFFB45309)),
                start = Offset(0f, h * 0.16f),
                end = Offset(w, h * 0.82f)
            )
        )
        // Specular rim
        drawPath(
            path = crown,
            color = Color.White.copy(alpha = 0.75f),
            style = Stroke(width = 1.1.dp.toPx(), join = StrokeJoin.Round)
        )
        // Top jewels
        drawCircle(color = Color.White, radius = w * 0.068f, center = Offset(w * 0.50f, h * 0.16f))
        drawCircle(color = Color(0xFFFEF3C7), radius = w * 0.052f, center = Offset(w * 0.09f, h * 0.30f))
        drawCircle(color = Color(0xFFFEF3C7), radius = w * 0.052f, center = Offset(w * 0.91f, h * 0.30f))
        // Center emerald gem on crown band
        drawCircle(color = StudioEmeraldNeon, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.62f))
        // Base band
        drawRoundRect(
            color = Color(0xFF92400E),
            topLeft = Offset(w * 0.15f, h * 0.75f),
            size = Size(w * 0.70f, h * 0.11f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

/**
 * Sculpted golden raised hand driven by shared `masterPhaseState` (ZERO extra transition!).
 */
@Composable
internal fun SculptedHandRaiseCanvasIcon(
    isRaised: Boolean,
    masterPhaseState: State<Float>,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = if (isRaised) sin(masterPhaseState.value * 3f).toFloat() * 11f else 0f
        }
    ) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.105f).coerceAtLeast(2.dp.toPx())

        val palmBrush = if (isRaised) {
            Brush.linearGradient(listOf(Color(0xFFFEF9C3), StudioGoldGlow, Color(0xFFD97706)))
        } else {
            Brush.linearGradient(listOf(Color.White, Color(0xFFFEF3C7), StudioGoldGlow))
        }

        drawRoundRect(
            brush = palmBrush,
            topLeft = Offset(w * 0.27f, h * 0.44f),
            size = Size(w * 0.44f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )

        val fingerXs = listOf(0.32f, 0.43f, 0.54f, 0.65f)
        val fingerTops = listOf(0.24f, 0.15f, 0.17f, 0.27f)
        for (i in fingerXs.indices) {
            drawLine(
                brush = palmBrush,
                start = Offset(w * fingerXs[i], h * 0.52f),
                end = Offset(w * fingerXs[i], h * fingerTops[i]),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
        drawLine(
            brush = palmBrush,
            start = Offset(w * 0.30f, h * 0.65f),
            end = Offset(w * 0.17f, h * 0.47f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.62f),
            radius = w * 0.06f,
            center = Offset(w * 0.40f, h * 0.55f)
        )
    }
}

/**
 * Sculpted End-Call / Leave icon for the crimson dock orb.
 */
@Composable
internal fun SculptedEndOrLeaveCanvasIcon(
    isEndBroadcast: Boolean,
    modifier: Modifier = Modifier.size(23.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.13f).coerceAtLeast(2.1.dp.toPx())
        if (isEndBroadcast) {
            drawArc(
                color = Color.Black.copy(alpha = 0.28f),
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.38f),
                size = Size(w * 0.84f, h * 0.70f),
                style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.horizontalGradient(listOf(Color(0xFFFECDD3), Color.White, Color(0xFFFECDD3))),
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.34f),
                size = Size(w * 0.84f, h * 0.70f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        } else {
            val frame = Path().apply {
                moveTo(w * 0.52f, h * 0.18f)
                lineTo(w * 0.20f, h * 0.18f)
                lineTo(w * 0.20f, h * 0.82f)
                lineTo(w * 0.52f, h * 0.82f)
            }
            drawPath(frame, color = Color.White, style = Stroke(width = sw * 0.78f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(Color.White, Offset(w * 0.42f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw * 0.82f, StrokeCap.Round)
            val head = Path().apply {
                moveTo(w * 0.67f, h * 0.33f)
                lineTo(w * 0.84f, h * 0.50f)
                lineTo(w * 0.67f, h * 0.67f)
            }
            drawPath(head, color = Color.White, style = Stroke(width = sw * 0.82f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * Clean RTL Back Arrow drawn strictly with Compose Canvas (points right in RTL).
 */
@Composable
internal fun StudioBackArrowCanvasIcon(
    tint: Color = Color.White,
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
// SCULPTED GLASS-BEAD SILENT REACTION ORBS & RISING ANIMATED OVERLAY
// =========================================================================================

@Composable
internal fun SculptedReactionOrbButton(
    type: StudioReactionType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "reaction_orb_bounce"
    )

    val orbGradient = remember(type) {
        when (type) {
            StudioReactionType.CLAP -> listOf(Color(0xFFFEF3C7), Color(0xFFF59E0B), Color(0xFFB45309))
            StudioReactionType.STAR -> listOf(Color(0xFFFEF08A), Color(0xFFEAB308), Color(0xFF92400E))
            StudioReactionType.LIKE -> listOf(Color(0xFFA5F3FC), Color(0xFF06B6D4), Color(0xFF0E7490))
        }
    }

    Box(
        modifier = modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = type.arabicLabel }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("studio_reaction_btn_${type.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = minOf(w, h) * 0.44f
            val center = Offset(w / 2f, h / 2f - 0.8.dp.toPx())

            drawOval(
                color = Color.Black.copy(alpha = 0.30f),
                topLeft = Offset(w * 0.22f, h * 0.82f),
                size = Size(w * 0.56f, h * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = orbGradient,
                    center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                    radius = r * 1.45f
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = r,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawOval(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(center.x - r * 0.48f, center.y - r * 0.68f),
                size = Size(r * 0.52f, r * 0.26f)
            )

            val innerSize = minOf(w, h) * 0.50f
            drawContext.canvas.save()
            drawContext.canvas.translate(center.x - innerSize / 2f, center.y - innerSize / 2f)
            drawStudioReactionShape(type, innerSize, innerSize)
            drawContext.canvas.restore()
        }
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
            val outerR = minOf(w, h) * 0.47f
            val innerR = outerR * 0.46f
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
                brush = Brush.linearGradient(listOf(Color.White, Color(0xFFFEF08A), Color(0xFFF59E0B)))
            )
        }

        StudioReactionType.CLAP -> {
            val palmBack = Path().apply {
                moveTo(w * 0.24f, h * 0.80f)
                lineTo(w * 0.16f, h * 0.48f)
                lineTo(w * 0.34f, h * 0.24f)
                lineTo(w * 0.56f, h * 0.46f)
                lineTo(w * 0.44f, h * 0.82f)
                close()
            }
            val palmFront = Path().apply {
                moveTo(w * 0.44f, h * 0.86f)
                lineTo(w * 0.36f, h * 0.54f)
                lineTo(w * 0.58f, h * 0.28f)
                lineTo(w * 0.80f, h * 0.52f)
                lineTo(w * 0.64f, h * 0.88f)
                close()
            }
            drawPath(palmBack, color = Color(0xFFFEF3C7))
            drawPath(palmFront, color = Color.White)
            val sw = 1.5.dp.toPx()
            drawLine(Color.White, Offset(w * 0.68f, h * 0.16f), Offset(w * 0.78f, h * 0.08f), sw, StrokeCap.Round)
            drawLine(Color(0xFFFEF08A), Offset(w * 0.80f, h * 0.28f), Offset(w * 0.92f, h * 0.24f), sw, StrokeCap.Round)
        }

        StudioReactionType.LIKE -> {
            val thumb = Path().apply {
                moveTo(w * 0.34f, h * 0.44f)
                lineTo(w * 0.52f, h * 0.15f)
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
                color = Color(0xFFE0F2FE),
                topLeft = Offset(w * 0.14f, h * 0.45f),
                size = Size(w * 0.16f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawPath(
                path = thumb,
                brush = Brush.linearGradient(listOf(Color.White, Color(0xFFCCFBF1)))
            )
        }
    }
}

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
    val progressState = animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1850, easing = FastOutSlowInEasing),
        label = "floating_reaction_rise"
    )

    LaunchedEffect(reaction.id) {
        targetProgress = 1f
        delay(1900L)
        onFinished()
    }

    val haloColor = remember(reaction.type) {
        when (reaction.type) {
            StudioReactionType.STAR -> StudioGoldGlow
            StudioReactionType.CLAP -> Color(0xFFF59E0B)
            StudioReactionType.LIKE -> StudioCyanGlow
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val alpha = when {
            progress < 0.16f -> progress / 0.16f
            progress > 0.72f -> ((1f - progress) / 0.28f).coerceIn(0f, 1f)
            else -> 1f
        }
        if (alpha <= 0.01f) return@Canvas

        val orbR = (15.dp.toPx() * (0.85f + 0.28f * sin(progress * PI).toFloat()))
        val swayX = sin(progress * PI * 2.4).toFloat() * 18.dp.toPx()
        val x = (size.width * reaction.horizontalFraction + swayX).coerceIn(orbR * 2f, size.width - orbR * 2f)
        val y = size.height * (0.82f - 0.54f * progress)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(haloColor.copy(alpha = alpha * 0.55f), Color.Transparent),
                center = Offset(x, y),
                radius = orbR * 1.45f
            ),
            radius = orbR * 1.45f,
            center = Offset(x, y)
        )
        drawCircle(
            color = haloColor.copy(alpha = alpha * 0.85f),
            radius = orbR,
            center = Offset(x, y)
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.55f),
            radius = orbR,
            center = Offset(x, y),
            style = Stroke(width = 1.dp.toPx())
        )
        val iconSize = orbR * 1.25f
        drawContext.canvas.save()
        drawContext.canvas.translate(x - iconSize / 2f, y - iconSize / 2f)
        drawStudioReactionShape(reaction.type, iconSize, iconSize)
        drawContext.canvas.restore()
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
        drawPath(shield, color = tint.copy(alpha = 0.25f))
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
