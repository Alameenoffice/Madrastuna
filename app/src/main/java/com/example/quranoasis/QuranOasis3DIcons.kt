package com.example.quranoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArabicFontLoader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =================================================================================================
// 1. أزرار الترويسة 3D (زر الرجوع 3D + زر إعدادات الصوت 3D + تاج الحافظ 3D + نجمة ذهبية 3D)
// =================================================================================================

@Composable
fun QuranBack3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "quran_oasis_back_button"
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_back_scale"
    )
    val pressY by animateDpAsState(
        targetValue = if (pressed) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_back_offset"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = "رجوع" }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        // Raised 3D golden-amber base lip
        Box(
            modifier = Modifier
                .size(44.dp)
                .offset(y = 2.5.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0xFF92400E))
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .offset(y = pressY)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706))
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = Color.White.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(15.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                // RTL back arrow pointing right (→)
                val arrow = Path().apply {
                    moveTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.78f, h * 0.50f)
                    moveTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.80f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.78f)
                }
                drawPath(
                    path = arrow,
                    color = Color(0xFF451A03),
                    style = Stroke(width = 3.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
fun QuranAudioSettings3DButton(
    soundEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "quran_oasis_audio_settings_button"
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_audio_scale"
    )
    val pressY by animateDpAsState(
        targetValue = if (pressed) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_audio_offset"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = "إعدادات الصوت" }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .offset(y = 2.5.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0xFF043B32))
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .offset(y = pressY)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF2DD4BF), Color(0xFF0D9488), Color(0xFF0F766E))
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = Color.White.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(15.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(23.dp)) {
                val w = size.width
                val h = size.height
                // 3D Sculpted Speaker Body
                val speaker = Path().apply {
                    moveTo(w * 0.14f, h * 0.36f)
                    lineTo(w * 0.34f, h * 0.36f)
                    lineTo(w * 0.56f, h * 0.18f)
                    lineTo(w * 0.56f, h * 0.82f)
                    lineTo(w * 0.34f, h * 0.64f)
                    lineTo(w * 0.14f, h * 0.64f)
                    close()
                }
                drawPath(path = speaker, color = Color(0xFFFEFCE8))

                if (soundEnabled) {
                    // Two radiant sound waves
                    drawArc(
                        color = Color(0xFFFDE68A),
                        startAngle = -45f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(w * 0.44f, h * 0.30f),
                        size = Size(w * 0.30f, h * 0.40f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.90f),
                        startAngle = -52f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(w * 0.48f, h * 0.18f),
                        size = Size(w * 0.42f, h * 0.64f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    // Muted diagonal slash
                    drawLine(
                        color = Color(0xFFFECACA),
                        start = Offset(w * 0.64f, h * 0.34f),
                        end = Offset(w * 0.88f, h * 0.66f),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFECACA),
                        start = Offset(w * 0.88f, h * 0.34f),
                        end = Offset(w * 0.64f, h * 0.66f),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun QuranGoldenStar3DIcon(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val outerR = this.size.minDimension * 0.46f
        val innerR = outerR * 0.46f

        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (-90.0 + i * 36.0) * (PI / 180.0)
            val px = cx + cos(angle).toFloat() * r
            val py = cy + sin(angle).toFloat() * r
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()

        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731), Color(0xFFD97706)),
                center = Offset(cx - outerR * 0.24f, cy - outerR * 0.24f),
                radius = outerR * 1.4f
            )
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.7f),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}

@Composable
fun QuranHafizCrown3DIcon(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft golden halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.45f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        // 3D Crown silhouette
        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.34f)
            lineTo(w * 0.31f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.69f, h * 0.52f)
            lineTo(w * 0.92f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.78f)
            close()
        }
        drawPath(
            path = crown,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFF5B731), Color(0xFFB45309)),
                startY = h * 0.18f,
                endY = h * 0.82f
            )
        )
        drawPath(
            path = crown,
            color = Color.White.copy(alpha = 0.65f),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
        )
        // Royal emerald jewel at center
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6EE7B7), Color(0xFF059669), Color(0xFF064E3B)),
                center = Offset(w * 0.48f, h * 0.60f),
                radius = w * 0.10f
            ),
            radius = w * 0.08f,
            center = Offset(w * 0.50f, h * 0.62f)
        )
        // Crown pearls on tips
        drawCircle(color = Color(0xFFFFFBEB), radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.18f))
        drawCircle(color = Color(0xFFFEF08A), radius = w * 0.045f, center = Offset(w * 0.09f, h * 0.33f))
        drawCircle(color = Color(0xFFFEF08A), radius = w * 0.045f, center = Offset(w * 0.91f, h * 0.33f))
    }
}

// =================================================================================================
// 2. أيقونات المحطات الثلاث الـ 3D المرسومة بـ Compose Canvas
// =================================================================================================

/**
 * أيقونة المحطة 1: مصحف مفتوح 3D على حامل خشبي (Rehal) بلمعة ذهبية وفواصل زمردية.
 */
@Composable
fun QuranOpenMushafStand3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f

        // Warm golden aura behind Mushaf
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.36f), Color.Transparent),
                center = Offset(cx, h * 0.44f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(cx, h * 0.44f)
        )

        // Carved Wooden Stand (حامل خشبي X-frame Rehal)
        val leftLeg = Path().apply {
            moveTo(w * 0.24f, h * 0.88f)
            lineTo(w * 0.56f, h * 0.54f)
            lineTo(w * 0.64f, h * 0.58f)
            lineTo(w * 0.34f, h * 0.90f)
            close()
        }
        val rightLeg = Path().apply {
            moveTo(w * 0.76f, h * 0.88f)
            lineTo(w * 0.44f, h * 0.54f)
            lineTo(w * 0.36f, h * 0.58f)
            lineTo(w * 0.66f, h * 0.90f)
            close()
        }
        drawPath(
            leftLeg,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFB45309), Color(0xFF78350F)),
                start = Offset(w * 0.24f, h * 0.88f),
                end = Offset(w * 0.62f, h * 0.55f)
            )
        )
        drawPath(
            rightLeg,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFD97706), Color(0xFF92400E)),
                start = Offset(w * 0.76f, h * 0.88f),
                end = Offset(w * 0.38f, h * 0.55f)
            )
        )

        // Emerald-Gold Book Cover Backing
        val coverBack = Path().apply {
            moveTo(w * 0.11f, h * 0.30f)
            quadraticTo(w * 0.31f, h * 0.37f, cx, h * 0.55f)
            quadraticTo(w * 0.69f, h * 0.37f, w * 0.89f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.62f)
            quadraticTo(w * 0.68f, h * 0.66f, cx, h * 0.73f)
            quadraticTo(w * 0.32f, h * 0.66f, w * 0.14f, h * 0.62f)
            close()
        }
        drawPath(
            coverBack,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF064E3B)),
                start = Offset(w * 0.10f, h * 0.30f),
                end = Offset(w * 0.90f, h * 0.74f)
            )
        )
        drawPath(
            coverBack,
            color = Color(0xFFF5B731),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        // Left Illuminated Cream Page
        val leftPage = Path().apply {
            moveTo(w * 0.15f, h * 0.24f)
            quadraticTo(w * 0.34f, h * 0.26f, cx, h * 0.36f)
            lineTo(cx, h * 0.67f)
            quadraticTo(w * 0.33f, h * 0.58f, w * 0.17f, h * 0.57f)
            close()
        }
        drawPath(
            leftPage,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFFFDF6), Color(0xFFFEF3C7)),
                startX = w * 0.15f,
                endX = cx
            )
        )

        // Right Illuminated Cream Page
        val rightPage = Path().apply {
            moveTo(w * 0.85f, h * 0.24f)
            quadraticTo(w * 0.66f, h * 0.26f, cx, h * 0.36f)
            lineTo(cx, h * 0.67f)
            quadraticTo(w * 0.67f, h * 0.58f, w * 0.83f, h * 0.57f)
            close()
        }
        drawPath(
            rightPage,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFDE68A), Color(0xFFFFFDF6)),
                startX = cx,
                endX = w * 0.85f
            )
        )

        // Decorative Calligraphy Lines & Verse Dots on both pages
        for (row in 0..2) {
            val yFrac = 0.34f + row * 0.08f
            drawLine(
                color = Color(0xFF065F46).copy(alpha = 0.55f),
                start = Offset(w * 0.22f, h * yFrac),
                end = Offset(w * 0.43f, h * (yFrac + 0.04f)),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF065F46).copy(alpha = 0.55f),
                start = Offset(w * 0.78f, h * yFrac),
                end = Offset(w * 0.57f, h * (yFrac + 0.04f)),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Center Spine Shadow + Golden Bookmark Ribbon
        drawLine(
            color = Color(0xFFB45309).copy(alpha = 0.45f),
            start = Offset(cx, h * 0.36f),
            end = Offset(cx, h * 0.68f),
            strokeWidth = 1.5.dp.toPx()
        )
        val ribbon = Path().apply {
            moveTo(cx - w * 0.025f, h * 0.64f)
            lineTo(cx + w * 0.025f, h * 0.64f)
            lineTo(cx + w * 0.025f, h * 0.82f)
            lineTo(cx, h * 0.77f)
            lineTo(cx - w * 0.025f, h * 0.82f)
            close()
        }
        drawPath(ribbon, color = Color(0xFFF5B731))
    }
}

/**
 * أيقونة المحطة 2: هلال ذهبي وفانوس مضيء 3D بألوان فيروزية وذهبية دافئة.
 */
@Composable
fun QuranCrescentLantern3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    val infinite = rememberInfiniteTransition(label = "lantern_glow_anim")
    val candlePulse by infinite.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lantern_candle_pulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Warm Radiant Candle Aura behind Lantern
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFEF08A).copy(alpha = 0.55f * candlePulse.coerceAtMost(1f)),
                    Color(0xFFF59E0B).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(w * 0.56f, h * 0.58f),
                radius = w * 0.44f * candlePulse
            ),
            radius = w * 0.44f * candlePulse,
            center = Offset(w * 0.56f, h * 0.58f)
        )

        // 3D Golden Crescent Moon (top-left)
        val moonCx = w * 0.28f
        val moonCy = h * 0.29f
        val moonR = w * 0.19f
        val crescentPath = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    moonCx - moonR,
                    moonCy - moonR,
                    moonCx + moonR,
                    moonCy + moonR
                )
            )
        }
        val cutout = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    moonCx - moonR * 0.38f,
                    moonCy - moonR * 1.15f,
                    moonCx + moonR * 1.38f,
                    moonCy + moonR * 0.65f
                )
            )
        }
        val finalCrescent = Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, crescentPath, cutout)
        drawPath(
            path = finalCrescent,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731), Color(0xFFD97706)),
                center = Offset(moonCx - moonR * 0.35f, moonCy + moonR * 0.1f),
                radius = moonR * 1.5f
            )
        )

        // Sculpted 3D Islamic Lantern (Fanous)
        val lx = w * 0.58f
        // Top hanging ring
        drawCircle(
            color = Color(0xFFFDE68A),
            radius = w * 0.055f,
            center = Offset(lx, h * 0.17f),
            style = Stroke(width = 2.dp.toPx())
        )
        // Lantern Dome
        val dome = Path().apply {
            moveTo(lx - w * 0.17f, h * 0.38f)
            cubicTo(lx - w * 0.15f, h * 0.24f, lx - w * 0.05f, h * 0.21f, lx, h * 0.21f)
            cubicTo(lx + w * 0.05f, h * 0.21f, lx + w * 0.15f, h * 0.24f, lx + w * 0.17f, h * 0.38f)
            close()
        }
        drawPath(
            dome,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF92400E)),
                start = Offset(lx - w * 0.16f, h * 0.22f),
                end = Offset(lx + w * 0.16f, h * 0.38f)
            )
        )

        // Lantern Glowing Glass Body
        val body = Path().apply {
            moveTo(lx - w * 0.18f, h * 0.38f)
            lineTo(lx + w * 0.18f, h * 0.38f)
            lineTo(lx + w * 0.13f, h * 0.74f)
            lineTo(lx - w * 0.13f, h * 0.74f)
            close()
        }
        drawPath(
            body,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFEF08A), Color(0xFF2DD4BF)),
                center = Offset(lx, h * 0.55f),
                radius = w * 0.24f
            )
        )
        drawPath(
            body,
            color = Color(0xFF065F46),
            style = Stroke(width = 2.0.dp.toPx(), join = StrokeJoin.Round)
        )
        // Center ornate lattice bar
        drawLine(
            color = Color(0xFF065F46).copy(alpha = 0.75f),
            start = Offset(lx, h * 0.38f),
            end = Offset(lx, h * 0.74f),
            strokeWidth = 1.6.dp.toPx()
        )
        // Warm glowing candle flame inside
        drawCircle(
            color = Color(0xFFFFFFFF),
            radius = w * 0.055f,
            center = Offset(lx, h * 0.55f)
        )

        // Lantern Base Pedestal
        val base = Path().apply {
            moveTo(lx - w * 0.15f, h * 0.74f)
            lineTo(lx + w * 0.15f, h * 0.74f)
            lineTo(lx + w * 0.20f, h * 0.84f)
            lineTo(lx - w * 0.20f, h * 0.84f)
            close()
        }
        drawPath(
            base,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF92400E), Color(0xFFF5B731), Color(0xFFB45309)),
                startX = lx - w * 0.20f,
                endX = lx + w * 0.20f
            )
        )
    }
}

/**
 * أيقونة المحطة 3: وسام ذهبي وقلب 3D متوهّج يرمز للأخلاق الجميلة والآداب التربوية.
 */
@Composable
fun QuranMannersMedalHeart3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f

        // Soft warm aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx, h * 0.44f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(cx, h * 0.44f)
        )

        // Emerald Ribbon Tails behind Medal
        val leftRibbon = Path().apply {
            moveTo(cx - w * 0.16f, h * 0.56f)
            lineTo(cx - w * 0.02f, h * 0.56f)
            lineTo(cx - w * 0.12f, h * 0.89f)
            lineTo(cx - w * 0.21f, h * 0.80f)
            lineTo(cx - w * 0.30f, h * 0.87f)
            close()
        }
        val rightRibbon = Path().apply {
            moveTo(cx + w * 0.16f, h * 0.56f)
            lineTo(cx + w * 0.02f, h * 0.56f)
            lineTo(cx + w * 0.12f, h * 0.89f)
            lineTo(cx + w * 0.21f, h * 0.80f)
            lineTo(cx + w * 0.30f, h * 0.87f)
            close()
        }
        drawPath(
            leftRibbon,
            brush = Brush.verticalGradient(colors = listOf(Color(0xFF10B981), Color(0xFF065F46)))
        )
        drawPath(
            rightRibbon,
            brush = Brush.verticalGradient(colors = listOf(Color(0xFF14B8A6), Color(0xFF0F766E)))
        )

        // 3D Sculpted Golden Medal Disc
        val medalCenter = Offset(cx, h * 0.42f)
        val medalR = w * 0.31f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731), Color(0xFFD97706), Color(0xFF92400E)),
                center = Offset(cx - medalR * 0.28f, medalCenter.y - medalR * 0.28f),
                radius = medalR * 1.45f
            ),
            radius = medalR,
            center = medalCenter
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.70f),
            radius = medalR * 0.85f,
            center = medalCenter,
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Glossy 3D Heart sculpted inside the Golden Medal
        val heartCy = medalCenter.y + h * 0.02f
        val hs = medalR * 0.62f
        val heartPath = Path().apply {
            moveTo(cx, heartCy + hs * 0.86f)
            cubicTo(
                cx - hs * 1.15f, heartCy + hs * 0.18f,
                cx - hs * 1.05f, heartCy - hs * 0.92f,
                cx, heartCy - hs * 0.28f
            )
            cubicTo(
                cx + hs * 1.05f, heartCy - hs * 0.92f,
                cx + hs * 1.15f, heartCy + hs * 0.18f,
                cx, heartCy + hs * 0.86f
            )
            close()
        }
        drawPath(
            path = heartPath,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6EE7B7), Color(0xFF059669), Color(0xFF064E3B)),
                center = Offset(cx - hs * 0.26f, heartCy - hs * 0.25f),
                radius = hs * 1.35f
            )
        )
        // Specular heart shine dot
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = hs * 0.16f,
            center = Offset(cx - hs * 0.34f, heartCy - hs * 0.24f)
        )
    }
}

// =================================================================================================
// 3. بطاقة الدخول الـ 3D الفخمة لـ «واحة القرآن الكريم والآداب» في شاشة الطالب الرئيسية
// =================================================================================================

@Composable
fun QuranOasisHomeEntryCard3D(
    schoolCode: String,
    studentId: String,
    isDarkMode: Boolean,
    onOpenQuranOasis: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val revision by QuranOasisProgressStore.progressRevision.collectAsState()
    val progressState = remember(schoolCode, studentId, revision) {
        QuranOasisProgressStore.loadProgress(context, schoolCode, studentId)
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_home_card_scale"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_home_card_offset"
    )

    val tajawal = ArabicFontLoader.cachedFontFamily
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(106.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("student_home_quran_oasis_entry_card")
    ) {
        // Raised 3D Deep Emerald-Gold Bottom Edge (4.dp depth)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp)
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = if (pressed) 4.dp else 12.dp,
                    shape = shape,
                    ambientColor = Color(0xFF065F46).copy(alpha = 0.28f),
                    spotColor = Color(0xFF042F25).copy(alpha = 0.35f)
                )
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF03372A), Color(0xFF064E3B), Color(0xFF92400E))
                    )
                )
        )

        // Top Glossy Surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp)
                .align(Alignment.TopCenter)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = if (isDarkMode) {
                            listOf(
                                Color(0xFF073B30),
                                Color(0xFF0C5A4C),
                                Color(0xFF126B5B)
                            )
                        } else {
                            listOf(
                                Color(0xFF065F46),
                                Color(0xFF0F766E),
                                Color(0xFF0D9488)
                            )
                        }
                    )
                )
                .border(
                    width = 1.3.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.45f),
                            Color(0xFF5EEAD4).copy(alpha = 0.70f)
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onOpenQuranOasis
                )
        ) {
            // Subtle Islamic Geometric Watermark + Upper Specular Gloss
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = this.size.width
                val h = this.size.height
                drawEightPointIslamicStar(
                    center = Offset(w * 0.16f, h * 0.50f),
                    radius = h * 0.44f,
                    color = Color(0xFFFDE68A).copy(alpha = 0.08f),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawEightPointIslamicStar(
                    center = Offset(w * 0.84f, h * 0.45f),
                    radius = h * 0.36f,
                    color = Color.White.copy(alpha = 0.07f),
                    strokeWidth = 1.dp.toPx()
                )
                // Upper glossy sheen
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.48f
                    ),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    size = Size(w, h * 0.48f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live 3D Hudhud Mascot inside soft luminous medallion
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color(0xFFFDE68A).copy(alpha = 0.52f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    HudhudMascot3D(
                        mood = HudhudMood.IDLE,
                        isDarkMode = true,
                        size = 72.dp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFF5B731).copy(alpha = 0.24f),
                            border = BorderStroke(0.8.dp, Color(0xFFFDE68A).copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "واحة النور والآداب",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tajawal,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color(0xFFFEF08A),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (progressState.totalStars > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    QuranGoldenStar3DIcon(size = 13.dp)
                                    Text(
                                        text = "${progressState.totalStars}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tajawal,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = Color(0xFFFFFBEB)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "واحة القرآن الكريم والآداب",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tajawal,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFFFFDF6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "المصحف المعلّم • أدعيتي اليومية • أخلاقي الجميلة",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFFCCFBF1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Sleek Golden Entry Chevron Medallion
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val w = this.size.width
                        val h = this.size.height
                        // Forward chevron pointing left in RTL (<)
                        val chevron = Path().apply {
                            moveTo(w * 0.65f, h * 0.22f)
                            lineTo(w * 0.30f, h * 0.50f)
                            lineTo(w * 0.65f, h * 0.78f)
                        }
                        drawPath(
                            path = chevron,
                            color = Color(0xFF451A03),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }
    }
}
