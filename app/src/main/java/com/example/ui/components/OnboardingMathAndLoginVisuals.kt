package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.englishoasis.LetterCube3D
import com.example.englishoasis.PipoMood
import com.example.englishoasis.PipoParrot3D
import com.example.mathoasis.LabeebMascot
import com.example.quranoasis.MajesticMushafVector
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =================================================================================================
// 1. Onboarding — مسرح «واحة الرياضيات الذكية» ثلاثي الأبعاد + أيقونة الشارة 3D
// =================================================================================================

@Composable
fun OnboardingMathOasisStage(
    size: Dp,
    isDarkMode: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "onboarding_math_oasis_stage")

    val haloScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "math_stage_halo_scale"
    )
    val floatY by infinite.animateFloat(
        initialValue = -3.8f,
        targetValue = 3.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "labeeb_float_y"
    )
    val floatAlt by infinite.animateFloat(
        initialValue = 4.2f,
        targetValue = -4.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "math_props_float_alt"
    )
    val labeebTilt by infinite.animateFloat(
        initialValue = -2.4f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "labeeb_welcome_tilt"
    )
    val sheenProgress by infinite.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, delayMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "math_stage_sheen"
    )

    Box(
        modifier = Modifier
            .size(size + 28.dp)
            .testTag("onboarding_stage_math_oasis"),
        contentAlignment = Alignment.Center
    ) {
        // حلقة ضوئية فيروزية-ذهبية ناعمة محيطة بالبطاقة
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = (this.size.minDimension / 2f) * haloScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDarkMode) Color(0xFF14B8A6).copy(alpha = 0.30f) else Color(0xFF0D9488).copy(alpha = 0.24f),
                        if (isDarkMode) Color(0xFFFDE68A).copy(alpha = 0.14f) else Color(0xFFFBBF24).copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )
            drawCircle(
                color = if (isDarkMode) Color(0xFF5EEAD4).copy(alpha = 0.24f) else Color(0xFF0F766E).copy(alpha = 0.18f),
                radius = this.size.minDimension * 0.455f,
                center = c,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // البطاقة البصرية العلوية 3D بحواف دائرية عميقة وتدرج فيروزي-سماوي دافئ
        Surface(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 15.dp,
                    shape = RoundedCornerShape(34.dp),
                    ambientColor = Color(0xFF0D9488).copy(alpha = 0.30f),
                    spotColor = Color(0xFF064E3B).copy(alpha = 0.32f)
                ),
            shape = RoundedCornerShape(34.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFEF08A).copy(alpha = 0.78f),
                        Color.White.copy(alpha = 0.50f),
                        Color(0xFF5EEAD4).copy(alpha = 0.68f)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color(0xFF083944),
                                    Color(0xFF0B5C69),
                                    Color(0xFF0E7C7B)
                                )
                            } else {
                                listOf(
                                    Color(0xFF0B5E6F),
                                    Color(0xFF0E878A),
                                    Color(0xFF21B2A8)
                                )
                            }
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // إضاءة علوية زجاجية + لمعان قطري ناعم + عناصر رياضية 3D تطفو بهدوء (نجمة ذهبية + مكعب عدّ لامع)
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height

                    // Top soft glass specular glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(w * 0.26f, h * 0.16f),
                            radius = w * 0.62f
                        ),
                        radius = w * 0.62f,
                        center = Offset(w * 0.26f, h * 0.16f)
                    )

                    // Diagonal shimmer sweep across glass surface
                    val sweepX = w * sheenProgress
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - w * 0.22f, 0f),
                            end = Offset(sweepX + w * 0.22f, h)
                        ),
                        start = Offset(sweepX - w * 0.16f, -h * 0.1f),
                        end = Offset(sweepX + w * 0.16f, h * 1.1f),
                        strokeWidth = w * 0.22f
                    )

                    // Subtle orbital ring behind Labeeb
                    val c = Offset(w * 0.50f, h * 0.44f)
                    val ringR = this.size.minDimension * 0.36f
                    drawCircle(
                        color = Color(0xFF99F6E4).copy(alpha = 0.28f),
                        radius = ringR,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFFFEF08A).copy(alpha = 0.24f),
                        radius = ringR * 0.80f,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Floating 3D Golden Star (top-right corner)
                    drawMini3DGoldenStar(
                        center = Offset(w * 0.82f, h * 0.20f + floatAlt.dp.toPx() * 0.55f),
                        radius = w * 0.072f
                    )

                    // Floating 3D Glossy Counting Cube (bottom-left above capsule)
                    drawMini3DCountingCube(
                        center = Offset(w * 0.17f, h * 0.62f + floatY.dp.toPx() * 0.6f),
                        cubeSize = w * 0.115f
                    )
                }

                // Floating 3D Arabic Numerals (١، ٢، ٣) around Labeeb
                FloatingMathDigitOrb3D(
                    digit = "١",
                    gradientColors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)),
                    textColor = Color(0xFF5C2D05),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = 16.dp)
                        .offset(y = (floatY * 0.7f).dp)
                )
                FloatingMathDigitOrb3D(
                    digit = "٢",
                    gradientColors = listOf(Color(0xFFA7F3D0), Color(0xFF10B981)),
                    textColor = Color(0xFF043B2C),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 11.dp, bottom = 14.dp)
                        .offset(y = (floatAlt * 0.65f).dp)
                )
                FloatingMathDigitOrb3D(
                    digit = "٣",
                    gradientColors = listOf(Color(0xFFBAE6FD), Color(0xFF0284C7)),
                    textColor = Color(0xFF082F49),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 46.dp)
                        .offset(y = (floatY * 0.55f).dp)
                )

                // Centerpiece: LabeebMascot + Bottom Glass Capsule
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LabeebMascot(
                        modifier = Modifier
                            .size(size * 0.64f)
                            .graphicsLayer {
                                translationY = floatY.dp.toPx()
                                rotationZ = labeebTilt
                            },
                        enableBreathing = true
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(0.95.dp, Color(0xFFFEF08A).copy(alpha = 0.62f))
                    ) {
                        Text(
                            text = "تعلّم باللعب والتفاعل الحيّ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFEFCE8),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingMathDigitOrb3D(
    digit: String,
    gradientColors: List<Color>,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(26.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f)),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(colors = gradientColors)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = digit,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * أيقونة 3D مصغّرة لشارة «ميزة تعليمية تفاعلية» في شريحة واحة الرياضيات الذكية.
 */
@Composable
fun OnboardingMathBadgeMini3DIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f
        val s = w * 0.36f

        // Isometric 3D golden-turquoise educational cube
        val topFace = Path().apply {
            moveTo(cx, cy - s)
            lineTo(cx + s * 0.92f, cy - s * 0.42f)
            lineTo(cx, cy + s * 0.14f)
            lineTo(cx - s * 0.92f, cy - s * 0.42f)
            close()
        }
        val leftFace = Path().apply {
            moveTo(cx - s * 0.92f, cy - s * 0.42f)
            lineTo(cx, cy + s * 0.14f)
            lineTo(cx, cy + s * 1.02f)
            lineTo(cx - s * 0.92f, cy + s * 0.46f)
            close()
        }
        val rightFace = Path().apply {
            moveTo(cx + s * 0.92f, cy - s * 0.42f)
            lineTo(cx, cy + s * 0.14f)
            lineTo(cx, cy + s * 1.02f)
            lineTo(cx + s * 0.92f, cy + s * 0.46f)
            close()
        }

        drawPath(topFace, color = Color(0xFFFEF08A))
        drawPath(leftFace, color = Color(0xFF0D9488))
        drawPath(rightFace, color = Color(0xFFF59E0B))
        drawPath(
            path = topFace,
            color = Color.White.copy(alpha = 0.6f),
            style = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}

// =================================================================================================
// 1B. Onboarding — مسرح «واحة القرآن الكريم والآداب» ثلاثي الأبعاد + أيقونة الشارة 3D
// =================================================================================================

@Composable
fun OnboardingQuranOasisStage(
    size: Dp,
    isDarkMode: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "onboarding_quran_oasis_stage")

    val haloScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quran_stage_halo_scale"
    )
    val ornamentFloatY by infinite.animateFloat(
        initialValue = -3.4f,
        targetValue = 3.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quran_ornament_float_y"
    )
    val ornamentFloatAlt by infinite.animateFloat(
        initialValue = 3.6f,
        targetValue = -3.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quran_ornament_float_alt"
    )
    val sheenProgress by infinite.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, delayMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "quran_stage_sheen"
    )

    Box(
        modifier = Modifier
            .size(size + 28.dp)
            .testTag("onboarding_stage_quran_oasis"),
        contentAlignment = Alignment.Center
    ) {
        // حلقة ضوئية زمردية-ذهبية ناعمة محيطة بالبطاقة
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = (this.size.minDimension / 2f) * haloScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDarkMode) Color(0xFF10B981).copy(alpha = 0.28f) else Color(0xFF065F46).copy(alpha = 0.24f),
                        if (isDarkMode) Color(0xFFE6C275).copy(alpha = 0.16f) else Color(0xFFF5B731).copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )
            drawCircle(
                color = if (isDarkMode) Color(0xFFE6C275).copy(alpha = 0.28f) else Color(0xFFB45309).copy(alpha = 0.22f),
                radius = this.size.minDimension * 0.455f,
                center = c,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // البطاقة البصرية العلوية 3D بحواف دائرية عميقة وتدرّج زمردي-ذهبي ملكي هادئ
        Surface(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 15.dp,
                    shape = RoundedCornerShape(34.dp),
                    ambientColor = Color(0xFF065F46).copy(alpha = 0.34f),
                    spotColor = Color(0xFF032C22).copy(alpha = 0.36f)
                ),
            shape = RoundedCornerShape(34.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFDE68A).copy(alpha = 0.85f),
                        Color(0xFFE6C275).copy(alpha = 0.60f),
                        Color(0xFF34D399).copy(alpha = 0.65f)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color(0xFF042D23),
                                    Color(0xFF074938),
                                    Color(0xFF0E6A52)
                                )
                            } else {
                                listOf(
                                    Color(0xFF063B2E),
                                    Color(0xFF0A5945),
                                    Color(0xFF147A5E)
                                )
                            }
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // زخرفة إسلامية شفافة + هالة ذهبية + هلال ونجوم ذهبية 3D مرسومة بـ Canvas
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height

                    // إضاءة ذهبية دافئة في المنتصف والأعلى
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFDE68A).copy(alpha = 0.24f),
                                Color(0xFFE6C275).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.50f, h * 0.42f),
                            radius = w * 0.54f
                        ),
                        radius = w * 0.54f,
                        center = Offset(w * 0.50f, h * 0.42f)
                    )

                    // زخرفة هندسية إسلامية شفافة (نجوم ثمانية خفيفة)
                    val latticeColor = Color(0xFFFDE68A).copy(alpha = 0.095f)
                    val latticeStroke = 1.dp.toPx()
                    drawOnboardingIslamicEightStar(Offset(w * 0.18f, h * 0.24f), w * 0.13f, latticeColor, latticeStroke)
                    drawOnboardingIslamicEightStar(Offset(w * 0.82f, h * 0.26f), w * 0.12f, latticeColor, latticeStroke)
                    drawOnboardingIslamicEightStar(Offset(w * 0.20f, h * 0.74f), w * 0.11f, latticeColor, latticeStroke)
                    drawOnboardingIslamicEightStar(Offset(w * 0.82f, h * 0.72f), w * 0.13f, latticeColor, latticeStroke)

                    // حلقة مدارية مذهّبة هادئة خلف المصحف الشريف
                    val c = Offset(w * 0.50f, h * 0.44f)
                    val ringR = this.size.minDimension * 0.365f
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = 0.30f),
                        radius = ringR,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF6EE7B7).copy(alpha = 0.22f),
                        radius = ringR * 0.82f,
                        center = c,
                        style = Stroke(width = 0.95.dp.toPx())
                    )

                    // لمعان زجاجي قطري لطيف
                    val sweepX = w * sheenProgress
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFEF9C3).copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - w * 0.22f, 0f),
                            end = Offset(sweepX + w * 0.22f, h)
                        ),
                        start = Offset(sweepX - w * 0.16f, -h * 0.1f),
                        end = Offset(sweepX + w * 0.16f, h * 1.1f),
                        strokeWidth = w * 0.20f
                    )

                    // هلال ذهبي يطفو بهدوء في الزاوية العلوية اليسرى
                    drawMini3DGoldenCrescent(
                        center = Offset(w * 0.20f, h * 0.21f + ornamentFloatY.dp.toPx() * 0.55f),
                        radius = w * 0.088f,
                        bgMatchColor = if (isDarkMode) Color(0xFF063D2F) else Color(0xFF084B3A)
                    )

                    // نجوم ذهبية تتوازن حول المصحف الشريف
                    drawMini3DGoldenStar(
                        center = Offset(w * 0.82f, h * 0.21f + ornamentFloatAlt.dp.toPx() * 0.55f),
                        radius = w * 0.068f
                    )
                    drawMini3DGoldenStar(
                        center = Offset(w * 0.17f, h * 0.61f + ornamentFloatAlt.dp.toPx() * 0.45f),
                        radius = w * 0.048f
                    )
                    drawMini3DGoldenStar(
                        center = Offset(w * 0.84f, h * 0.58f + ornamentFloatY.dp.toPx() * 0.50f),
                        radius = w * 0.054f
                    )
                }

                // المحتوى المركزي: المصحف الشريف على الحامل الخشبي المزخرف بوقار وثبات + كبسولة زجاجية سفلية
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    MajesticMushafVector(
                        size = size * 0.68f,
                        isDarkMode = true,
                        showAura = true,
                        ribbonColor = Color(0xFF881337)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.17f),
                        border = BorderStroke(0.95.dp, Color(0xFFFDE68A).copy(alpha = 0.66f))
                    ) {
                        Text(
                            text = "تلاوة وحفظ وآداب يومية",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFEF9C3),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * أيقونة 3D مصغّرة مرسومة بـ Canvas لشارة «ميزة تربوية وإيمانية» (هلال ذهبي لامع ونجمة ثمانية).
 */
@Composable
fun OnboardingQuranBadgeMini3DIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.52f
        val r = w * 0.42f

        // هلال ذهبي ثلاثي الأبعاد ناعم
        val crescentPath = Path().apply {
            moveTo(cx + r * 0.30f, cy - r * 0.88f)
            cubicTo(
                cx - r * 0.85f, cy - r * 0.68f,
                cx - r * 0.85f, cy + r * 0.72f,
                cx + r * 0.34f, cy + r * 0.88f
            )
            cubicTo(
                cx - r * 0.18f, cy + r * 0.56f,
                cx - r * 0.18f, cy - r * 0.54f,
                cx + r * 0.30f, cy - r * 0.88f
            )
            close()
        }
        drawPath(
            path = crescentPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFEF9C3), Color(0xFFF5B731), Color(0xFFD97706))
            )
        )
        drawCircle(
            color = Color(0xFF10B981),
            radius = w * 0.12f,
            center = Offset(cx + r * 0.36f, cy - r * 0.04f)
        )
        drawCircle(
            color = Color(0xFFFFFBEB),
            radius = w * 0.055f,
            center = Offset(cx + r * 0.33f, cy - r * 0.08f)
        )
    }
}

// =================================================================================================
// 1C. Onboarding — مسرح «واحة الإنكليزية الذكية» ثلاثي الأبعاد + أيقونة الشارة 3D
// =================================================================================================

@Composable
fun OnboardingEnglishOasisStage(
    size: Dp,
    isDarkMode: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "onboarding_english_oasis_stage")

    val haloScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "english_stage_halo_scale"
    )
    val pipoFloatY by infinite.animateFloat(
        initialValue = -3.6f,
        targetValue = 3.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "english_pipo_float_y"
    )
    val cubeFloatAlt by infinite.animateFloat(
        initialValue = 4.2f,
        targetValue = -4.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "english_cube_float_alt"
    )
    val sheenProgress by infinite.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, delayMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "english_stage_sheen"
    )

    Box(
        modifier = Modifier
            .size(size + 28.dp)
            .testTag("onboarding_stage_english_oasis"),
        contentAlignment = Alignment.Center
    ) {
        // حلقة ضوئية نيلية-فيروزية-ذهبية ناعمة محيطة بالبطاقة
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = (this.size.minDimension / 2f) * haloScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDarkMode) Color(0xFF5A40CC).copy(alpha = 0.34f) else Color(0xFF3F2A9E).copy(alpha = 0.25f),
                        if (isDarkMode) Color(0xFF20C5B7).copy(alpha = 0.20f) else Color(0xFF20C5B7).copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )
            drawCircle(
                color = if (isDarkMode) Color(0xFF5CEEE1).copy(alpha = 0.28f) else Color(0xFF4F46E5).copy(alpha = 0.22f),
                radius = this.size.minDimension * 0.455f,
                center = c,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // البطاقة البصرية العلوية 3D بحواف دائرية عميقة وتدرّج نيلي-بنفسجي ملكي
        Surface(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 15.dp,
                    shape = RoundedCornerShape(34.dp),
                    ambientColor = Color(0xFF3F2A9E).copy(alpha = 0.34f),
                    spotColor = Color(0xFF21175B).copy(alpha = 0.36f)
                ),
            shape = RoundedCornerShape(34.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF5CEEE1).copy(alpha = 0.85f),
                        Color(0xFFFFD166).copy(alpha = 0.72f),
                        Color(0xFFA78BFA).copy(alpha = 0.75f)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color(0xFF170F44),
                                    Color(0xFF2D1E7A),
                                    Color(0xFF4731B2)
                                )
                            } else {
                                listOf(
                                    Color(0xFF21175B),
                                    Color(0xFF3F2A9E),
                                    Color(0xFF5A40CC)
                                )
                            }
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height

                    // هالة فيروزية ناعمة خلف بِيبو
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF20C5B7).copy(alpha = 0.28f),
                                Color(0xFFFFD166).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.50f, h * 0.42f),
                            radius = w * 0.56f
                        ),
                        radius = w * 0.56f,
                        center = Offset(w * 0.50f, h * 0.42f)
                    )

                    // حلقات فضائية لغوية هادئة
                    val c = Offset(w * 0.50f, h * 0.44f)
                    val ringR = this.size.minDimension * 0.365f
                    drawCircle(
                        color = Color(0xFF5CEEE1).copy(alpha = 0.28f),
                        radius = ringR,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFFFFD166).copy(alpha = 0.24f),
                        radius = ringR * 0.80f,
                        center = c,
                        style = Stroke(width = 0.95.dp.toPx())
                    )

                    // لمعان زجاجي قطري لطيف
                    val sweepX = w * sheenProgress
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - w * 0.22f, 0f),
                            end = Offset(sweepX + w * 0.22f, h)
                        ),
                        start = Offset(sweepX - w * 0.16f, -h * 0.1f),
                        end = Offset(sweepX + w * 0.16f, h * 1.1f),
                        strokeWidth = w * 0.20f
                    )

                    // نجوم ذهبية صغيرة تطفو بتوازن في الفضاء اللغوي
                    drawMini3DGoldenStar(
                        center = Offset(w * 0.18f, h * 0.62f + cubeFloatAlt.dp.toPx() * 0.45f),
                        radius = w * 0.052f
                    )
                    drawMini3DGoldenStar(
                        center = Offset(w * 0.84f, h * 0.60f + pipoFloatY.dp.toPx() * 0.48f),
                        radius = w * 0.050f
                    )
                }

                // مكعبات الحروف الإنكليزية ثلاثية الأبعاد A B C الطافية حول بِيبو
                LetterCube3D(
                    letter = "A",
                    color = Color(0xFFFF6B6B),
                    size = 30.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 13.dp, top = 14.dp)
                        .offset(y = (pipoFloatY * 0.65f).dp)
                        .graphicsLayer { rotationZ = -9f }
                )
                LetterCube3D(
                    letter = "B",
                    color = Color(0xFF20C5B7),
                    size = 29.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 13.dp, top = 16.dp)
                        .offset(y = (cubeFloatAlt * 0.65f).dp)
                        .graphicsLayer { rotationZ = 8f }
                )
                LetterCube3D(
                    letter = "C",
                    color = Color(0xFFFFD166),
                    textColor = Color(0xFF422006),
                    size = 26.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp, bottom = 8.dp)
                        .offset(y = (pipoFloatY * 0.55f).dp)
                        .graphicsLayer { rotationZ = -6f }
                )

                // المحتوى المركزي: شخصية بِيبو 3D + كبسولة زجاجية سفلية
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PipoParrot3D(
                        mood = PipoMood.IDLE,
                        isDarkMode = true,
                        size = size * 0.64f
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.17f),
                        border = BorderStroke(0.95.dp, Color(0xFF5CEEE1).copy(alpha = 0.70f))
                    ) {
                        Text(
                            text = "حروف وكلمات وألعاب تفاعلية",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFE0F2FE),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * أيقونة 3D مصغّرة مرسومة بـ Canvas لشارة «ميزة لغوية تفاعلية» في شريحة واحة الإنكليزية الذكية.
 */
@Composable
fun OnboardingEnglishBadgeMini3DIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.52f
        val s = w * 0.37f

        val topFace = Path().apply {
            moveTo(cx, cy - s)
            lineTo(cx + s * 0.92f, cy - s * 0.42f)
            lineTo(cx, cy + s * 0.14f)
            lineTo(cx - s * 0.92f, cy - s * 0.42f)
            close()
        }
        val leftFace = Path().apply {
            moveTo(cx - s * 0.92f, cy - s * 0.42f)
            lineTo(cx, cy + s * 0.14f)
            lineTo(cx, cy + s * 1.02f)
            lineTo(cx - s * 0.92f, cy + s * 0.46f)
            close()
        }
        val rightFace = Path().apply {
            moveTo(cx + s * 0.92f, cy - s * 0.42f)
            lineTo(cx, cy + s * 0.14f)
            lineTo(cx, cy + s * 1.02f)
            lineTo(cx + s * 0.92f, cy + s * 0.46f)
            close()
        }

        drawPath(topFace, color = Color(0xFFFFD166))
        drawPath(leftFace, color = Color(0xFF4F46E5))
        drawPath(rightFace, color = Color(0xFF20C5B7))
        drawPath(
            path = topFace,
            color = Color.White.copy(alpha = 0.65f),
            style = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawMini3DGoldenCrescent(
    center: Offset,
    radius: Float,
    bgMatchColor: Color
) {
    // هالة دافئة حول الهلال
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.42f), Color.Transparent),
            center = center,
            radius = radius * 1.8f
        ),
        radius = radius * 1.8f,
        center = center
    )
    // جسم الهلال الذهبي
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFD97706)),
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.25f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    // تجويف الهلال الداخلي المنسجم مع الخلفية الزمردية
    drawCircle(
        color = bgMatchColor,
        radius = radius * 0.80f,
        center = Offset(center.x + radius * 0.38f, center.y - radius * 0.16f)
    )
}

private fun DrawScope.drawOnboardingIslamicEightStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val sq1 = Path().apply {
        for (i in 0 until 4) {
            val a = (i * 90.0 + 45.0) * (PI / 180.0)
            val vx = center.x + cos(a).toFloat() * radius
            val vy = center.y + sin(a).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    val sq2 = Path().apply {
        for (i in 0 until 4) {
            val a = (i * 90.0) * (PI / 180.0)
            val vx = center.x + cos(a).toFloat() * radius
            val vy = center.y + sin(a).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    drawPath(sq1, color = color, style = Stroke(width = strokeWidth))
    drawPath(sq2, color = color, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawMini3DGoldenStar(center: Offset, radius: Float) {
    // Soft radial aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.50f), Color.Transparent),
            center = center,
            radius = radius * 1.75f
        ),
        radius = radius * 1.75f,
        center = center
    )

    val starPath = Path()
    val innerR = radius * 0.46f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else innerR
        val angle = (-90.0 + i * 36.0) * (PI / 180.0)
        val px = center.x + cos(angle).toFloat() * r
        val py = center.y + sin(angle).toFloat() * r
        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
    }
    starPath.close()

    drawPath(
        path = starPath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFD97706)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.3f
        )
    )
    drawPath(
        path = starPath,
        color = Color.White.copy(alpha = 0.72f),
        style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawMini3DCountingCube(center: Offset, cubeSize: Float) {
    val s = cubeSize * 0.56f
    val topFace = Path().apply {
        moveTo(center.x, center.y - s)
        lineTo(center.x + s * 0.92f, center.y - s * 0.44f)
        lineTo(center.x, center.y + s * 0.10f)
        lineTo(center.x - s * 0.92f, center.y - s * 0.44f)
        close()
    }
    val leftFace = Path().apply {
        moveTo(center.x - s * 0.92f, center.y - s * 0.44f)
        lineTo(center.x, center.y + s * 0.10f)
        lineTo(center.x, center.y + s * 1.02f)
        lineTo(center.x - s * 0.92f, center.y + s * 0.46f)
        close()
    }
    val rightFace = Path().apply {
        moveTo(center.x + s * 0.92f, center.y - s * 0.44f)
        lineTo(center.x, center.y + s * 0.10f)
        lineTo(center.x, center.y + s * 1.02f)
        lineTo(center.x + s * 0.92f, center.y + s * 0.46f)
        close()
    }

    drawPath(
        path = topFace,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFFBBF24)),
            start = Offset(center.x - s, center.y - s),
            end = Offset(center.x + s, center.y)
        )
    )
    drawPath(
        path = leftFace,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF34D399), Color(0xFF059669)),
            startY = center.y - s * 0.4f,
            endY = center.y + s
        )
    )
    drawPath(
        path = rightFace,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF59E0B), Color(0xFFB45309)),
            startY = center.y - s * 0.4f,
            endY = center.y + s
        )
    )
    drawPath(
        path = topFace,
        color = Color.White.copy(alpha = 0.65f),
        style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
    )
}

// =================================================================================================
// 2. UnifiedLoginScreen — Executive Modern 3D + Glass Visual Components
// =================================================================================================

/**
 * ترويسة شعار الدرع الذهبي-الزمردي الفخمة لشاشة تسجيل الدخول الرئيسية:
 * - هالة دائرية متحركة هادئة + لمعان ضوئي قطري ناعم (Shimmer Sweep) يمر كل بضع ثوانٍ
 * - ظل 3D عميق وتباعد مضغوط بذكاء لمنع قصّ زر الباركود السفلي على شاشات الهواتف القياسية.
 */
@Composable
fun ExecutiveLoginCrestHeader(
    isDarkMode: Boolean,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "executive_login_crest")

    val haloPulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_halo_pulse"
    )
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "crest_halo_rotate"
    )
    val shimmerSweep by infinite.animateFloat(
        initialValue = -0.55f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, delayMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "crest_shimmer_sweep"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val crestScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "crest_press_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(106.dp)
                .graphicsLayer {
                    scaleX = crestScale
                    scaleY = crestScale
                },
            contentAlignment = Alignment.Center
        ) {
            // 1. Calm animated circular halo + subtle orbital emerald-gold aura + deep 3D shadow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val baseR = size.minDimension * 0.49f

                // Outer breathing radial halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF10B981).copy(alpha = if (isDarkMode) 0.30f else 0.18f),
                            Color(0xFFFBBF24).copy(alpha = if (isDarkMode) 0.16f else 0.13f),
                            Color.Transparent
                        ),
                        center = c,
                        radius = baseR * haloPulse
                    ),
                    radius = baseR * haloPulse,
                    center = c
                )

                // Slow rotating subtle luminous ring
                rotate(degrees = ringRotation, pivot = c) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFBBF24).copy(alpha = if (isDarkMode) 0.62f else 0.48f),
                                Color(0xFF34D399).copy(alpha = if (isDarkMode) 0.50f else 0.38f),
                                Color.Transparent
                            ),
                            center = c
                        ),
                        radius = size.minDimension * 0.44f,
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Soft 3D drop shadow under shield
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF022C22).copy(alpha = if (isDarkMode) 0.48f else 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(c.x, size.height * 0.90f),
                        radius = size.width * 0.36f
                    ),
                    topLeft = Offset(c.x - size.width * 0.32f, size.height * 0.84f),
                    size = Size(size.width * 0.64f, size.height * 0.12f)
                )
            }

            // 2. Royal Academic Shield Crest + Diagonal Shimmer Sweep overlay
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onLogoClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                ChoreographedRoyalEmblemAnimation(size = 86.dp)

                // Periodic diagonal golden-white Shimmer Sweep across the shield
                Canvas(modifier = Modifier.matchParentSize()) {
                    if (shimmerSweep in -0.45f..1.45f) {
                        val w = size.width
                        val h = size.height
                        val sx = w * shimmerSweep
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFFFFBEB).copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.56f),
                                    Color(0xFFFEF08A).copy(alpha = 0.35f),
                                    Color.Transparent
                                ),
                                start = Offset(sx - w * 0.24f, 0f),
                                end = Offset(sx + w * 0.24f, h)
                            ),
                            start = Offset(sx - w * 0.18f, -h * 0.12f),
                            end = Offset(sx + w * 0.18f, h * 1.12f),
                            strokeWidth = w * 0.19f
                        )
                    }
                }
            }
        }

        Text(
            text = "منصة مدرستي الذكية",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 19.5.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF03221B),
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Text(
            text = "MADRASATI",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.2.sp
            ),
            color = if (isDarkMode) Color(0xFFF4D068) else Color(0xFFB47B0A),
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Text(
            text = "بوابة تسجيل الدخول الموحدة والآمنة للهيئة الإدارية والتدريسية والطلبة وأولياء الأمور",
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (isDarkMode) Color(0xFFA7F3D0).copy(alpha = 0.88f) else Color(0xFF065F46),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

/**
 * أيقونة درع أمان 3D مصغّرة مرسومة بـ Canvas لعنوان بطاقة تسجيل الدخول.
 */
@Composable
fun LoginSecurityShieldMini3DIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(34.dp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Soft glowing emerald-gold backing circle
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF10B981).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, h * 0.5f),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(cx, h * 0.5f)
        )

        // 3D Sculpted Shield Path
        val shield = Path().apply {
            moveTo(cx, h * 0.10f)
            lineTo(w * 0.84f, h * 0.24f)
            lineTo(w * 0.80f, h * 0.56f)
            cubicTo(w * 0.76f, h * 0.77f, cx + w * 0.10f, h * 0.87f, cx, h * 0.91f)
            cubicTo(cx - w * 0.10f, h * 0.87f, w * 0.24f, h * 0.77f, w * 0.20f, h * 0.56f)
            lineTo(w * 0.16f, h * 0.24f)
            close()
        }

        drawPath(
            path = shield,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF065F46)),
                center = Offset(cx - w * 0.12f, h * 0.28f),
                radius = w * 0.75f
            )
        )
        drawPath(
            path = shield,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFD97706)),
                start = Offset(w * 0.15f, h * 0.10f),
                end = Offset(w * 0.85f, h * 0.90f)
            ),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        // Crisp white checkmark inside shield
        val check = Path().apply {
            moveTo(w * 0.35f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.62f)
            lineTo(w * 0.67f, h * 0.39f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * أيقونة معلومات 3D مصغّرة لشريط الملاحظة الناعم (Soft Info Pill).
 */
@Composable
fun LoginInfoMini3DIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.46f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF065F46)),
                center = Offset(cx - r * 0.3f, cy - r * 0.3f),
                radius = r * 1.4f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 0.9.dp.toPx())
        )
        // "i" dot & stem
        drawCircle(
            color = Color.White,
            radius = r * 0.14f,
            center = Offset(cx, cy - r * 0.34f)
        )
        drawLine(
            color = Color.White,
            start = Offset(cx, cy - r * 0.06f),
            end = Offset(cx, cy + r * 0.44f),
            strokeWidth = r * 0.22f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * حقل إدخال تفاعلي حديث بزوايا 18.dp:
 * خلفية نعناعية-رمادية فائقة النعومة تتحول عند التركيز إلى خلفية مشرقة مع حد زمردي متوهّج متحرك
 * وشارات أيقونات دائرية متناسقة تتفاعل لونياً مع التركيز.
 */
@Composable
fun ExecutiveLoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    isDarkMode: Boolean,
    testTagName: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onToggleShowPassword: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    var isFocused by remember { mutableStateOf(false) }

    val containerBg by animateColorAsState(
        targetValue = when {
            isFocused && isDarkMode -> Color(0xFF152936)
            isFocused && !isDarkMode -> Color.White
            !isFocused && isDarkMode -> Color(0xFF0F1D27)
            else -> Color(0xFFF2F7F5)
        },
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "login_field_bg_$testTagName"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color(0xFF10B981)
            isDarkMode -> Color(0xFF284252)
            else -> Color(0xFFD5E6DF)
        },
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "login_field_border_$testTagName"
    )
    val iconBadgeBg by animateColorAsState(
        targetValue = when {
            isFocused && isDarkMode -> Color(0xFF10B981).copy(alpha = 0.26f)
            isFocused && !isDarkMode -> Color(0xFFD1FAE5)
            isDarkMode -> Color(0xFF1E3240)
            else -> Color(0xFFE3F2EC)
        },
        animationSpec = tween(durationMillis = 220),
        label = "login_field_icon_bg_$testTagName"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isFocused -> if (isDarkMode) Color(0xFF34D399) else Color(0xFF047857)
            isDarkMode -> Color(0xFF94A3B8)
            else -> Color(0xFF059669)
        },
        animationSpec = tween(durationMillis = 220),
        label = "login_field_icon_tint_$testTagName"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 1.7.dp else 1.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "login_field_border_w_$testTagName"
    )

    val fieldShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isFocused) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = fieldShape,
                        ambientColor = Color(0xFF10B981).copy(alpha = 0.26f),
                        spotColor = Color(0xFF10B981).copy(alpha = 0.28f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(fieldShape)
            .background(containerBg)
            .border(width = borderWidth, color = borderColor, shape = fieldShape)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Leading circular icon badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isFocused) {
                        if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF047857)
                    } else {
                        if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF47655B)
                    },
                    maxLines = 1
                )

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = keyboardOptions,
                    visualTransformation = if (isPassword && !showPassword) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                    ),
                    cursorBrush = SolidColor(Color(0xFF10B981)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(testTagName),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = if (isDarkMode) Color(0xFF64748B) else Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            if (isPassword && onToggleShowPassword != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDarkMode) Color.White.copy(alpha = 0.06f)
                            else Color(0xFF059669).copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onToggleShowPassword,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "إظهار كلمة المرور",
                            tint = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF047857),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * زر «تسجيل الدخول» اللمسي 3D:
 * تدرّج زمردي غني (#10B981 إلى #047857) + حافة سفلية 3D بارزة (3.dp) + لمعة علوية شفافة + حركة Spring.
 */
@Composable
fun ExecutiveTactile3DLoginButton(
    text: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "login_3d_btn_scale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed && enabled) 2.5.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "login_3d_btn_offset"
    )

    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (enabled) 1f else 0.62f
            }
            .testTag(testTagName)
    ) {
        // Raised 3D dark emerald bottom lip (3.dp depth)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(51.dp)
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = if (isPressed) 3.dp else 10.dp,
                    shape = shape,
                    ambientColor = Color(0xFF047857).copy(alpha = 0.35f),
                    spotColor = Color(0xFF064E3B).copy(alpha = 0.42f)
                )
                .clip(shape)
                .background(Color(0xFF064E3B))
        )

        // Top glossy emerald interactive surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(51.dp)
                .align(Alignment.TopCenter)
                .offset(y = pressOffsetY)
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF10B981),
                            Color(0xFF059669),
                            Color(0xFF047857)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.44f),
                            Color.Transparent
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle upper glossy specular strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        strokeWidth = 2.2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        tint = Color(0xFFFEF08A),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * أيقونة QR 3D مرسومة بـ Canvas داخل مربع متوهّج يمرّ عبره خط ماسح ضوئي أخضر ناعم
 * يتحرك للأعلى والأسفل عبر rememberInfiniteTransition.
 */
@Composable
fun LoginQrScanner3DCanvasIcon(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "qr_laser_scan")
    val laserProgress by infinite.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "qr_laser_y"
    )

    Box(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = if (isDarkMode) {
                        listOf(Color(0xFF0A3D31), Color(0xFF064E3B))
                    } else {
                        listOf(Color(0xFFE6FAF1), Color(0xFFD1FAE5))
                    }
                )
            )
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0.72f),
                        Color(0xFFF59E0B).copy(alpha = 0.52f)
                    )
                ),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            val w = size.width
            val h = size.height
            val qrColor = if (isDarkMode) Color(0xFFD1FAE5) else Color(0xFF065F46)
            val accentGold = if (isDarkMode) Color(0xFFFBBF24) else Color(0xFFD97706)
            val cornerSize = w * 0.30f
            val strokeW = 2.0.dp.toPx()

            // Top-left finder square
            drawRoundRect(
                color = qrColor,
                topLeft = Offset(0f, 0f),
                size = Size(cornerSize, cornerSize),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                style = Stroke(width = strokeW)
            )
            drawRoundRect(
                color = qrColor,
                topLeft = Offset(cornerSize * 0.30f, cornerSize * 0.30f),
                size = Size(cornerSize * 0.40f, cornerSize * 0.40f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )

            // Top-right finder square
            drawRoundRect(
                color = qrColor,
                topLeft = Offset(w - cornerSize, 0f),
                size = Size(cornerSize, cornerSize),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                style = Stroke(width = strokeW)
            )
            drawRoundRect(
                color = accentGold,
                topLeft = Offset(w - cornerSize + cornerSize * 0.30f, cornerSize * 0.30f),
                size = Size(cornerSize * 0.40f, cornerSize * 0.40f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )

            // Bottom-left finder square
            drawRoundRect(
                color = qrColor,
                topLeft = Offset(0f, h - cornerSize),
                size = Size(cornerSize, cornerSize),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                style = Stroke(width = strokeW)
            )
            drawRoundRect(
                color = qrColor,
                topLeft = Offset(cornerSize * 0.30f, h - cornerSize + cornerSize * 0.30f),
                size = Size(cornerSize * 0.40f, cornerSize * 0.40f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )

            // Inner QR data modules
            val cell = w * 0.12f
            val modules = listOf(
                Offset(w * 0.45f, h * 0.14f),
                Offset(w * 0.45f, h * 0.44f),
                Offset(w * 0.62f, h * 0.46f),
                Offset(w * 0.80f, h * 0.46f),
                Offset(w * 0.46f, h * 0.68f),
                Offset(w * 0.66f, h * 0.72f),
                Offset(w * 0.82f, h * 0.82f)
            )
            modules.forEachIndexed { idx, pt ->
                drawRoundRect(
                    color = if (idx == 1) accentGold else qrColor.copy(alpha = 0.85f),
                    topLeft = pt,
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                )
            }

            // Animated soft luminous green scanner beam sweeping up and down
            val laserY = h * laserProgress
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF10B981).copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    startY = (laserY - h * 0.18f).coerceAtLeast(0f),
                    endY = (laserY + h * 0.18f).coerceAtMost(h)
                ),
                topLeft = Offset(-2.dp.toPx(), (laserY - h * 0.18f).coerceAtLeast(0f)),
                size = Size(w + 4.dp.toPx(), h * 0.36f)
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0.25f),
                        Color(0xFF34D399),
                        Color(0xFFFEF08A),
                        Color(0xFF34D399),
                        Color(0xFF10B981).copy(alpha = 0.25f)
                    )
                ),
                start = Offset(-2.dp.toPx(), laserY),
                end = Offset(w + 2.dp.toPx(), laserY),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * بطاقة/زر الدخول السريع بباركود الهوية الطلابية بتصميم حديث وحد زمردي-ذهبي
 * وأيقونة QR 3D بماسح ضوئي متحرك.
 */
@Composable
fun ExecutiveQrBarcodeQuickLoginCard(
    isDarkMode: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "qr_quick_card_scale"
    )

    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTagName),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.horizontalGradient(
                colors = if (isDarkMode) {
                    listOf(
                        Color(0xFF10B981).copy(alpha = 0.72f),
                        Color(0xFFF59E0B).copy(alpha = 0.56f),
                        Color(0xFF34D399).copy(alpha = 0.65f)
                    )
                } else {
                    listOf(
                        Color(0xFF059669).copy(alpha = 0.68f),
                        Color(0xFFD97706).copy(alpha = 0.48f),
                        Color(0xFF10B981).copy(alpha = 0.68f)
                    )
                }
            )
        ),
        shadowElevation = if (isDarkMode) 2.dp else 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (isDarkMode) {
                            listOf(
                                Color(0xFF093127).copy(alpha = 0.82f),
                                Color(0xFF0F2630).copy(alpha = 0.88f),
                                Color(0xFF1B2418).copy(alpha = 0.75f)
                            )
                        } else {
                            listOf(
                                Color(0xFFECFDF5),
                                Color(0xFFF7FEFA),
                                Color(0xFFFFFBEB)
                            )
                        }
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // Start (Right in RTL): 3D QR Canvas Icon with live green laser sweep
            LoginQrScanner3DCanvasIcon(isDarkMode = isDarkMode)

            // Center: Clear title + concise subtitle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "الدخول بباركود الهوية الطلابية",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isDarkMode) Color(0xFFECFDF5) else Color(0xFF064E3B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "امسح رمز QR من بطاقة الطالب مباشرةً",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isDarkMode) Color(0xFFA7F3D0).copy(alpha = 0.82f) else Color(0xFF047857),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // End (Left in RTL): Sleek directional arrow inside a small circular badge
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDarkMode) Color(0xFF10B981).copy(alpha = 0.22f)
                        else Color(0xFF059669).copy(alpha = 0.12f)
                    )
                    .border(
                        width = 0.9.dp,
                        color = if (isDarkMode) Color(0xFF34D399).copy(alpha = 0.42f) else Color(0xFF10B981).copy(alpha = 0.32f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "فتح الماسح",
                    tint = if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF047857),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
