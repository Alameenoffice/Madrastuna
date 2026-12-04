package com.example.livebroadcast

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArabicFontLoader
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Studio spatial palette tokens (Dark & Light coherent)
internal val StudioDeepIndigoTop = Color(0xFF06101E)
internal val StudioDeepEmeraldMid = Color(0xFF092320)
internal val StudioDeepFloorBottom = Color(0xFF051417)
internal val StudioCyanGlow = Color(0xFF22D3EE)
internal val StudioEmeraldNeon = Color(0xFF10B981)
internal val StudioGoldGlow = Color(0xFFF5C55B)
internal val StudioCoralMuted = Color(0xFFE11D48)

internal val StudioLightTop = Color(0xFFEDF6F4)
internal val StudioLightMid = Color(0xFFE1F1EC)
internal val StudioLightBottom = Color(0xFFE8F4F1)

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

/**
 * Lightweight Spatial Acoustic Studio Backdrop.
 * Zero recompositions triggered by audio levels; subtle slow ambient gradient & perspective floor.
 */
@Composable
internal fun SpatialStudioFloorAndSpotlightsCanvas(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColors = remember(isDark) {
        if (isDark) listOf(StudioDeepIndigoTop, StudioDeepEmeraldMid, StudioDeepFloorBottom)
        else listOf(StudioLightTop, StudioLightMid, StudioLightBottom)
    }
    val gridTint = if (isDark) StudioCyanGlow else BroadcastRichEmerald
    val gridBaseAlpha = if (isDark) 0.14f else 0.08f
    val leftBeamTint = (if (isDark) StudioCyanGlow else StudioEmeraldNeon).copy(alpha = if (isDark) 0.13f else 0.08f)
    val rightBeamTint = (if (isDark) StudioGoldGlow else BroadcastGoldAccent).copy(alpha = if (isDark) 0.10f else 0.07f)
    val centerGlowTint = (if (isDark) StudioEmeraldNeon else Color(0xFF059669)).copy(alpha = if (isDark) 0.16f else 0.09f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1) Base atmospheric studio gradient
        drawRect(brush = Brush.verticalGradient(colors = bgColors))

        // 2) Soft overhead spotlight cones
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(leftBeamTint, Color.Transparent),
                center = Offset(w * 0.22f, h * 0.12f),
                radius = w * 0.65f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(rightBeamTint, Color.Transparent),
                center = Offset(w * 0.78f, h * 0.14f),
                radius = w * 0.60f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(centerGlowTint, Color.Transparent),
                center = Offset(w * 0.5f, h * 0.28f),
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = Offset(w * 0.5f, h * 0.28f)
        )

        // 3) Subtle perspective vanishing studio floor grid
        val horizonY = h * 0.66f
        val vanishX = w * 0.5f
        val rows = 7
        for (i in 1..rows) {
            val t = i / rows.toFloat()
            val eased = t * t
            val y = horizonY + (h - horizonY) * eased
            val alpha = (gridBaseAlpha * (0.28f + 0.72f * eased)).coerceIn(0f, 0.25f)
            drawLine(
                color = gridTint.copy(alpha = alpha),
                start = Offset(w * 0.04f, y),
                end = Offset(w * 0.96f, y),
                strokeWidth = (0.7f + 0.5f * eased).dp.toPx()
            )
        }
        val rays = 8
        for (i in -rays / 2..rays / 2) {
            val bottomX = vanishX + (i.toFloat() / (rays / 2f)) * (w * 0.90f)
            drawLine(
                color = gridTint.copy(alpha = gridBaseAlpha * 0.62f),
                start = Offset(vanishX + (bottomX - vanishX) * 0.16f, horizonY),
                end = Offset(bottomX, h),
                strokeWidth = 0.8.dp.toPx()
            )
        }
    }
}

/**
 * Rich Sculpted Studio Equalizer Card ("بطاقة الاستوديو وطيف الصوت المجسّم"):
 * - Always deep emerald-indigo technical glass surface (luxurious in BOTH Light & Dark modes)
 * - Isolates audioLevel Flow collection inside this leaf composable so parent & WebView NEVER recompose!
 * - Renders 19 sculpted spectrum columns with luminous floating caps + mirrored lower reflection
 *   + gentle living standby breathing wave so the spectrum never appears frozen.
 */
@Composable
internal fun LiveSculptedEqualizerCard(
    localAudioLevelFlow: StateFlow<Float>,
    remoteAudioLevelFlow: StateFlow<Float>,
    isLocalSpeaking: Boolean,
    isRemoteAudioActive: Boolean,
    isSelfTransmitting: Boolean,
    connectionState: AudioEngineConnectionState,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val isLiveAudioPresent = isLocalSpeaking || isRemoteAudioActive || isSelfTransmitting

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF071B22),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = if (isLiveAudioPresent) {
                    listOf(StudioCyanGlow.copy(alpha = 0.75f), StudioGoldGlow.copy(alpha = 0.55f), StudioEmeraldNeon.copy(alpha = 0.65f))
                } else {
                    listOf(StudioEmeraldNeon.copy(alpha = 0.42f), StudioCyanGlow.copy(alpha = 0.28f))
                }
            )
        ),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("central_live_studio_equalizer")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle ambient inner studio dome light
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0C2A2E), Color(0xFF06161D), Color(0xFF041016))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(StudioCyanGlow.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.22f),
                        radius = size.width * 0.52f
                    ),
                    radius = size.width * 0.52f,
                    center = Offset(size.width * 0.5f, size.height * 0.22f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PulsingLiveDotCanvas(size = 8.dp)
                        Text(
                            text = when {
                                isSelfTransmitting -> "صوتك يصل بوضوح"
                                isLiveAudioPresent -> "البث الصوتي نشط الآن"
                                connectionState == AudioEngineConnectionState.CONNECTING -> "جارٍ تثبيت قناة الصوت..."
                                else -> "الاستوديو جاهز للاستماع"
                            },
                            fontFamily = tajawal,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSelfTransmitting) StudioCyanGlow else Color.White.copy(alpha = 0.94f)
                        )
                    }

                    if (connectionState == AudioEngineConnectionState.CONNECTING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = StudioGoldGlow
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StudioEmeraldNeon.copy(alpha = 0.18f),
                            border = BorderStroke(0.75.dp, StudioCyanGlow.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = "طيف مباشر",
                                fontFamily = tajawal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudioCyanGlow,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Leaf Canvas reading StateFlow strictly inside draw phase
                LiveSculptedEqualizerCanvas(
                    localAudioLevelFlow = localAudioLevelFlow,
                    remoteAudioLevelFlow = remoteAudioLevelFlow,
                    isVoiceActive = isLiveAudioPresent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                )
            }
        }
    }
}

/**
 * Sculpted Equalizer Bars with Luminous Caps & Mirrored Reflection.
 * Reads audioLevel State inside Canvas draw scope ONLY — zero parent recomposition!
 */
@Composable
internal fun LiveSculptedEqualizerCanvas(
    localAudioLevelFlow: StateFlow<Float>,
    remoteAudioLevelFlow: StateFlow<Float>,
    isVoiceActive: Boolean,
    modifier: Modifier = Modifier
) {
    val localState = localAudioLevelFlow.collectAsState()
    val remoteState = remoteAudioLevelFlow.collectAsState()

    val infinite = rememberInfiniteTransition(label = "sculpted_eq_anim")
    val phaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sculpted_eq_phase"
    )

    val barPalette = remember {
        listOf(
            Color(0xFFFDE68A),
            StudioCyanGlow,
            StudioEmeraldNeon,
            Color(0xFF047857)
        )
    }
    val reflectPalette = remember {
        listOf(StudioCyanGlow.copy(alpha = 0.34f), Color.Transparent)
    }

    Canvas(modifier = modifier) {
        val barCount = 19
        val w = size.width
        val h = size.height
        val baselineY = h * 0.68f
        val maxUpperH = baselineY - 7.dp.toPx()
        val maxReflectH = (h - baselineY) * 0.80f
        val slotW = w / barCount
        val barW = (slotW * 0.56f).coerceIn(4.dp.toPx(), 11.dp.toPx())
        val corner = CornerRadius(barW * 0.42f, barW * 0.42f)
        val capH = 3.dp.toPx()

        val liveEnergy = maxOf(localState.value, remoteState.value).coerceIn(0f, 1f)
        val effectiveEnergy = when {
            liveEnergy > 0.03f -> (0.24f + liveEnergy * 0.76f).coerceIn(0.24f, 1f)
            isVoiceActive -> 0.42f
            else -> 0.16f // Calm living standby wave so spectrum is never static
        }
        val phase = phaseState.value

        // Horizon glass line
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, StudioCyanGlow.copy(alpha = 0.48f), StudioGoldGlow.copy(alpha = 0.42f), Color.Transparent)
            ),
            start = Offset(0f, baselineY),
            end = Offset(w, baselineY),
            strokeWidth = 1.1.dp.toPx()
        )

        val centerIdx = (barCount - 1) / 2f
        val bodyBrush = Brush.verticalGradient(
            colors = barPalette,
            startY = 4.dp.toPx(),
            endY = baselineY
        )

        for (i in 0 until barCount) {
            val dist = abs(i - centerIdx) / centerIdx
            val envelope = (1f - dist * 0.62f).coerceIn(0.26f, 1f)
            val wave1 = 0.52f + 0.48f * sin(phase + i * 0.58f).toFloat()
            val wave2 = 0.50f + 0.50f * cos(phase * 1.35f - i * 0.44f).toFloat()
            val normH = (0.12f * envelope + effectiveEnergy * (0.40f + 0.60f * wave1 * (0.68f + 0.32f * wave2)) * envelope)
                .coerceIn(0.10f, 0.96f)

            val upperH = maxUpperH * normH
            val reflectH = maxReflectH * normH * 0.65f
            val x = i * slotW + (slotW - barW) / 2f
            val topY = baselineY - upperH

            // Soft outer depth shadow behind bar
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.32f),
                topLeft = Offset(x + 1.dp.toPx(), topY + 1.5.dp.toPx()),
                size = Size(barW, upperH),
                cornerRadius = corner
            )

            // Main sculpted gradient column
            drawRoundRect(
                brush = bodyBrush,
                topLeft = Offset(x, topY),
                size = Size(barW, upperH),
                cornerRadius = corner
            )

            // Specular glossy edge highlight along left side of column
            drawLine(
                color = Color.White.copy(alpha = 0.40f),
                start = Offset(x + barW * 0.22f, topY + 2.dp.toPx()),
                end = Offset(x + barW * 0.22f, baselineY - 2.dp.toPx()),
                strokeWidth = (barW * 0.16f).coerceAtLeast(1.dp.toPx()),
                cap = StrokeCap.Round
            )

            // Luminous floating peak cap above column
            drawRoundRect(
                color = if (normH > 0.55f) StudioGoldGlow else Color(0xFFA5F3FC),
                topLeft = Offset(x, (topY - capH - 2.2.dp.toPx()).coerceAtLeast(1.dp.toPx())),
                size = Size(barW, capH),
                cornerRadius = CornerRadius(capH / 2f, capH / 2f)
            )

            // Mirrored glass reflection below baseline
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = reflectPalette,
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
 * Compact live waveform bar under active speaker name. Reads Flow strictly inside Canvas draw phase.
 */
@Composable
internal fun MiniSpeakerWaveformCanvas(
    audioLevelFlow: StateFlow<Float>,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val levelState = audioLevelFlow.collectAsState()
    val infinite = rememberInfiniteTransition(label = "mini_wave_anim")
    val phaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_wave_phase"
    )

    Canvas(modifier = modifier) {
        val bars = 9
        val slotW = size.width / bars
        val barW = (slotW * 0.52f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
        val midY = size.height / 2f
        val lvl = if (isActive) maxOf(0.28f, levelState.value) else 0.14f
        val phase = phaseState.value

        for (i in 0 until bars) {
            val weight = 1f - abs(i - 4) / 5.2f
            val osc = if (isActive) 0.45f + 0.55f * sin(phase + i * 0.85f).toFloat() else 0.25f
            val halfH = (size.height * 0.45f * lvl * weight * osc).coerceAtLeast(1.8.dp.toPx())
            val x = i * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = accentColor.copy(alpha = if (isActive) 0.92f else 0.36f),
                topLeft = Offset(x, midY - halfH),
                size = Size(barW, halfH * 2f),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Audio signal quality Canvas indicator (4 ascending sculpted signal bars).
 */
@Composable
internal fun StudioSignalQualityCanvas(
    connectionState: AudioEngineConnectionState,
    modifier: Modifier = Modifier
) {
    val activeBars = when (connectionState) {
        AudioEngineConnectionState.CONNECTED -> 4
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
            drawRoundRect(
                color = if (i < activeBars) activeColor else Color.White.copy(alpha = 0.24f),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Multi-layered sculpted acoustic halo ring around Host and Promoted Speakers.
 * Collects audioLevelFlow inside this leaf composable and reads .value strictly inside Canvas draw!
 */
@Composable
internal fun SpeakerLiveSpectrumRingCanvas(
    audioLevelFlow: StateFlow<Float>,
    isSpeaking: Boolean,
    isMicOn: Boolean,
    isHost: Boolean,
    modifier: Modifier = Modifier
) {
    val levelState = audioLevelFlow.collectAsState()
    val infinite = rememberInfiniteTransition(label = "speaker_halo_anim")
    val ripple1State = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_r1"
    )
    val ripple2State = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, delayMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_r2"
    )
    val breatheState = infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_breathe"
    )

    val sweepColors = remember {
        listOf(StudioCyanGlow, StudioGoldGlow, StudioEmeraldNeon, StudioCyanGlow)
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.365f
        val lvl = levelState.value.coerceIn(0f, 1f)
        val activeSpeech = isMicOn && (isSpeaking || lvl > 0.05f)
        val r1 = ripple1State.value
        val r2 = ripple2State.value
        val breathe = breatheState.value

        if (activeSpeech) {
            val expand = size.minDimension * (0.095f + 0.055f * maxOf(0.25f, lvl))
            // Soft outer atmospheric bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StudioCyanGlow.copy(alpha = 0.22f * breathe), Color.Transparent),
                    center = center,
                    radius = baseRadius + expand
                ),
                radius = baseRadius + expand,
                center = center
            )
            // Expanding concentric wave 1
            drawCircle(
                brush = Brush.sweepGradient(colors = sweepColors, center = center),
                radius = baseRadius + expand * r1,
                center = center,
                alpha = (1f - r1) * 0.72f,
                style = Stroke(width = 2.6.dp.toPx())
            )
            // Expanding concentric wave 2
            drawCircle(
                color = StudioGoldGlow.copy(alpha = (1f - r2) * 0.56f),
                radius = baseRadius + expand * r2,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            // Primary luminous sculpted inner rim
            drawCircle(
                brush = Brush.sweepGradient(colors = sweepColors, center = center),
                radius = baseRadius + 2.dp.toPx(),
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
        } else if (isMicOn) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        StudioEmeraldNeon.copy(alpha = 0.55f * breathe),
                        StudioCyanGlow.copy(alpha = 0.45f * breathe),
                        StudioGoldGlow.copy(alpha = 0.40f * breathe),
                        StudioEmeraldNeon.copy(alpha = 0.55f * breathe)
                    ),
                    center = center
                ),
                radius = baseRadius + (1.5f + 2.5f * breathe).dp.toPx(),
                center = center,
                style = Stroke(width = 2.2.dp.toPx())
            )
        } else {
            drawCircle(
                color = if (isHost) StudioGoldGlow.copy(alpha = 0.48f) else Color(0xFF94A3B8).copy(alpha = 0.34f),
                radius = baseRadius + 1.5.dp.toPx(),
                center = center,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
    }
}

// =========================================================================================
// SCULPTED ANIMATED STUDIO CANVAS ICONS (METALLIC/GLASS GRADIENTS, SPECULAR RIM & SHADOWS)
// =========================================================================================

/**
 * Sculpted metallic studio condenser microphone with:
 * - Soft depth shadow, 3-stop metallic gradient body, acoustic grille lines, and top specular rim
 * - Perspective rotationY spring flip when toggling Open <-> Muted
 * - Breathing cyan-emerald halo & live acoustic arcs when open; beveled coral mute slash when muted
 */
@Composable
internal fun SculptedMicCanvasIcon(
    isMicOn: Boolean,
    audioLevelFlow: StateFlow<Float>? = null,
    modifier: Modifier = Modifier.size(28.dp)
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
    val levelState = audioLevelFlow?.collectAsState()

    val infinite = rememberInfiniteTransition(label = "sculpted_mic_breathe")
    val pulseState = infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse"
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
        val pulse = pulseState.value
        val lvl = levelState?.value ?: 0f

        val activeVisual = isMicOn
        val bodyColors = if (activeVisual) {
            listOf(Color(0xFFA7F3D0), Color(0xFF10B981), Color(0xFF047857))
        } else {
            listOf(Color(0xFFFDA4AF), Color(0xFFE11D48), Color(0xFF881337))
        }
        val frameColor = if (activeVisual) Color(0xFFE0F2FE) else Color(0xFFFECDD3)

        // Breathing luminous aura when mic is open
        if (activeVisual) {
            val auraR = w * (0.44f + 0.06f * pulse + 0.06f * lvl)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StudioCyanGlow.copy(alpha = 0.34f * pulse), Color.Transparent),
                    center = Offset(cx, h * 0.38f),
                    radius = auraR
                ),
                radius = auraR,
                center = Offset(cx, h * 0.38f)
            )
        }

        // Ground shadow under mic base
        drawOval(
            color = Color.Black.copy(alpha = 0.32f),
            topLeft = Offset(cx - w * 0.24f, h * 0.85f),
            size = Size(w * 0.48f, h * 0.11f)
        )

        // Sculpted metallic capsule body + drop shadow
        val capW = w * 0.32f
        val capH = h * 0.44f
        val capTop = h * 0.12f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(cx - capW / 2f + 1.dp.toPx(), capTop + 1.5.dp.toPx()),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
        )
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

        // Fine acoustic grille slots across capsule
        for (g in 1..3) {
            val gy = capTop + capH * (0.20f + g * 0.14f)
            drawLine(
                color = Color.White.copy(alpha = 0.38f),
                start = Offset(cx - capW * 0.26f, gy),
                end = Offset(cx + capW * 0.26f, gy),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Top specular rim highlight on capsule
        drawArc(
            color = Color.White.copy(alpha = 0.72f),
            startAngle = 205f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(cx - capW / 2f + 1.dp.toPx(), capTop + 1.dp.toPx()),
            size = Size(capW - 2.dp.toPx(), capW - 2.dp.toPx()),
            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
        )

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

        if (activeVisual) {
            // Subtle side acoustic waves
            val rWave = w * (0.40f + 0.04f * pulse)
            val waveAlpha = (0.45f + 0.50f * maxOf(pulse * 0.5f, lvl)).coerceIn(0.3f, 0.95f)
            drawArc(
                color = StudioCyanGlow.copy(alpha = waveAlpha),
                startAngle = -32f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = Offset(cx - rWave, h * 0.35f - rWave),
                size = Size(rWave * 2f, rWave * 2f),
                style = Stroke(width = sw * 0.72f, cap = StrokeCap.Round)
            )
            drawArc(
                color = StudioCyanGlow.copy(alpha = waveAlpha),
                startAngle = 148f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = Offset(cx - rWave, h * 0.35f - rWave),
                size = Size(rWave * 2f, rWave * 2f),
                style = Stroke(width = sw * 0.72f, cap = StrokeCap.Round)
            )
        } else {
            // Bold beveled mute slash with dark shadow + bright white core
            drawLine(
                color = Color(0xFF4C0519).copy(alpha = 0.75f),
                start = Offset(w * 0.16f, h * 0.18f),
                end = Offset(w * 0.84f, h * 0.86f),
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
 * Sculpted metallic audio output icon (Loudspeaker / Earpiece / Bluetooth) with pulsing arcs.
 */
@Composable
internal fun SculptedAudioRouteCanvasIcon(
    route: BroadcastAudioRoute,
    modifier: Modifier = Modifier.size(28.dp)
) {
    val infinite = rememberInfiniteTransition(label = "sculpted_route_pulse")
    val waveState = infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "route_wave"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.088f).coerceAtLeast(1.8.dp.toPx())
        val waveAlpha = waveState.value

        val metallicBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0284C7)),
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
                // Drop shadow
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.25f),
                    topLeft = Offset(w * 0.14f, h * 0.40f),
                    size = Size(w * 0.40f, h * 0.26f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawPath(cone, brush = metallicBrush)
                // Specular top highlight
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(w * 0.33f, h * 0.38f),
                    end = Offset(w * 0.51f, h * 0.22f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val r1 = w * 0.18f
                val r2 = w * 0.32f
                drawArc(
                    color = StudioCyanGlow.copy(alpha = 0.55f + 0.45f * waveAlpha),
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(w * 0.56f - r1, h * 0.50f - r1),
                    size = Size(r1 * 2f, r1 * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFFBAE6FD).copy(alpha = 0.30f + 0.55f * (1f - waveAlpha * 0.5f)),
                    startAngle = -46f,
                    sweepAngle = 92f,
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
                drawPath(handset, brush = metallicBrush)
                drawPath(
                    handset,
                    color = Color.White.copy(alpha = 0.45f),
                    style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            BroadcastAudioRoute.BLUETOOTH -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.28f * waveAlpha), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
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
 * Sculpted emerald-gold moderation shield with subtle sweeping metallic highlight.
 */
@Composable
internal fun SculptedShieldCanvasIcon(
    modifier: Modifier = Modifier.size(28.dp)
) {
    val infinite = rememberInfiniteTransition(label = "sculpted_shield_sheen")
    val sheenState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shield_sheen"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.085f).coerceAtLeast(1.6.dp.toPx())
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.09f)
            lineTo(w * 0.86f, h * 0.24f)
            lineTo(w * 0.86f, h * 0.53f)
            cubicTo(w * 0.86f, h * 0.75f, w * 0.68f, h * 0.87f, w * 0.50f, h * 0.93f)
            cubicTo(w * 0.32f, h * 0.87f, w * 0.14f, h * 0.75f, w * 0.14f, h * 0.53f)
            lineTo(w * 0.14f, h * 0.24f)
            close()
        }

        // Shadow base
        drawOval(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.24f, h * 0.84f),
            size = Size(w * 0.52f, h * 0.10f)
        )

        // 3-stop sculpted metallic fill
        drawPath(
            path = shield,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF6EE7B7), Color(0xFF059669), Color(0xFF064E3B)),
                start = Offset(w * 0.15f, h * 0.10f),
                end = Offset(w * 0.85f, h * 0.90f)
            )
        )

        // Sweeping specular light sheen
        val sPos = sheenState.value
        val sx = w * (0.12f + 0.76f * sPos)
        drawLine(
            color = Color.White.copy(alpha = 0.32f * sin(sPos * PI).toFloat()),
            start = Offset(sx - w * 0.10f, h * 0.22f),
            end = Offset(sx + w * 0.08f, h * 0.74f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round
        )

        // Golden specular rim
        drawPath(
            path = shield,
            brush = Brush.linearGradient(listOf(Color(0xFFFEF3C7), StudioGoldGlow, Color(0xFFB45309))),
            style = Stroke(width = sw, join = StrokeJoin.Round)
        )

        // Sculpted inner checkmark
        val check = Path().apply {
            moveTo(w * 0.34f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.63f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = sw * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Sculpted burnished golden crown with glowing jewel accent above Host pedestal.
 */
@Composable
internal fun SculptedCrownCanvasIcon(
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.33f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.78f)
            close()
        }
        // Soft golden halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(StudioGoldGlow.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(w * 0.5f, h * 0.52f)
        )
        // Metallic gold fill
        drawPath(
            path = crown,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFEF9C3), StudioGoldGlow, Color(0xFFB45309)),
                start = Offset(0f, h * 0.18f),
                end = Offset(w, h * 0.82f)
            )
        )
        // Specular rim
        drawPath(
            path = crown,
            color = Color.White.copy(alpha = 0.65f),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
        )
        // Top jewels
        drawCircle(color = Color.White, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.18f))
        drawCircle(color = Color(0xFFFEF3C7), radius = w * 0.05f, center = Offset(w * 0.09f, h * 0.30f))
        drawCircle(color = Color(0xFFFEF3C7), radius = w * 0.05f, center = Offset(w * 0.91f, h * 0.30f))
        // Base band
        drawRoundRect(
            color = Color(0xFF92400E),
            topLeft = Offset(w * 0.15f, h * 0.75f),
            size = Size(w * 0.70f, h * 0.10f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

/**
 * Sculpted golden raised hand that gently waves when active!
 */
@Composable
internal fun SculptedHandRaiseCanvasIcon(
    isRaised: Boolean,
    modifier: Modifier = Modifier.size(28.dp)
) {
    val infinite = rememberInfiniteTransition(label = "sculpted_hand_wave")
    val waveAngle by infinite.animateFloat(
        initialValue = if (isRaised) -10f else 0f,
        targetValue = if (isRaised) 10f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hand_wave_angle"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = if (isRaised) waveAngle else 0f
        }
    ) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.105f).coerceAtLeast(2.dp.toPx())

        val palmBrush = if (isRaised) {
            Brush.linearGradient(listOf(Color(0xFFFEF9C3), StudioGoldGlow, Color(0xFFD97706)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFA7F3D0), Color(0xFF34D399), Color(0xFF059669)))
        }

        if (isRaised) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StudioGoldGlow.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.48f)
            )
        }

        // Palm shadow + sculpted rounded palm
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(w * 0.29f, h * 0.47f),
            size = Size(w * 0.44f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        drawRoundRect(
            brush = palmBrush,
            topLeft = Offset(w * 0.27f, h * 0.44f),
            size = Size(w * 0.44f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )

        // Four upright fingers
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
        // Thumb
        drawLine(
            brush = palmBrush,
            start = Offset(w * 0.30f, h * 0.65f),
            end = Offset(w * 0.17f, h * 0.47f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        // Top specular glint on palm
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = w * 0.06f,
            center = Offset(w * 0.40f, h * 0.55f)
        )
    }
}

/**
 * Sculpted crimson End-Call / Leave icon for the bottom console.
 */
@Composable
internal fun SculptedEndOrLeaveCanvasIcon(
    isEndBroadcast: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.13f).coerceAtLeast(2.2.dp.toPx())
        if (isEndBroadcast) {
            drawArc(
                color = Color.Black.copy(alpha = 0.30f),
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

// =========================================================================================
// SCULPTED GLASS-BEAD SILENT REACTION ORBS & RISING ANIMATED OVERLAY
// =========================================================================================

/**
 * Glossy sculpted glass-bead reaction sphere (Clap / Star / Like) with top white specular catchlight,
 * drop shadow, and spring bounce on tap.
 */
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
            .size(40.dp)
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
            val center = Offset(w / 2f, h / 2f - 1.dp.toPx())

            // Bottom cast shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.30f),
                topLeft = Offset(w * 0.22f, h * 0.82f),
                size = Size(w * 0.56f, h * 0.14f)
            )
            // Glass bead sphere body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = orbGradient,
                    center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                    radius = r * 1.45f
                ),
                radius = r,
                center = center
            )
            // Rim highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = r,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // White glossy specular catchlight at top-left
            drawOval(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(center.x - r * 0.48f, center.y - r * 0.68f),
                size = Size(r * 0.52f, r * 0.26f)
            )

            // Inner sculpted reaction icon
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
        animationSpec = tween(durationMillis = 1950, easing = FastOutSlowInEasing),
        label = "floating_reaction_rise"
    )

    LaunchedEffect(reaction.id) {
        targetProgress = 1f
        delay(2000L)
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

        val orbR = (16.dp.toPx() * (0.85f + 0.30f * sin(progress * PI).toFloat()))
        val swayX = sin(progress * PI * 2.4).toFloat() * 18.dp.toPx()
        val x = (size.width * reaction.horizontalFraction + swayX).coerceIn(orbR * 2f, size.width - orbR * 2f)
        val y = size.height * (0.84f - 0.56f * progress)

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
