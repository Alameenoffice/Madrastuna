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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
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
// 1. أزرار الترويسة المعمارية الزجاجية المذهّبة + أزرار التنقل الداخلية الـ 3D
// =================================================================================================

/**
 * زر الرجوع الدائري الزجاجي المذهّب الفاخر للترويسة المعمارية الملكية في مدخل الواحة.
 */
@Composable
fun QuranGlassGoldBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "quran_oasis_back_button"
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_glass_back_scale"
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
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color(0xFF04261D).copy(alpha = 0.42f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFF6E2A4), Color(0xFFC89B3C))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val w = size.width
                val h = size.height
                // سهم رجوع RTL متجه لليمين (→) بلون ذهبي مضيء
                val arrow = Path().apply {
                    moveTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.78f, h * 0.50f)
                    moveTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.80f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.78f)
                }
                drawPath(
                    path = arrow,
                    color = Color(0xFFFFF4D2),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * زر إعدادات الصوت الدائري الزجاجي المذهّب الفاخر للترويسة المعمارية الملكية.
 */
@Composable
fun QuranGlassGoldAudioButton(
    soundEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "quran_oasis_audio_settings_button"
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quran_glass_audio_scale"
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
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color(0xFF04261D).copy(alpha = 0.42f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFF6E2A4), Color(0xFFC89B3C))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val w = size.width
                val h = size.height
                val speaker = Path().apply {
                    moveTo(w * 0.14f, h * 0.36f)
                    lineTo(w * 0.34f, h * 0.36f)
                    lineTo(w * 0.56f, h * 0.18f)
                    lineTo(w * 0.56f, h * 0.82f)
                    lineTo(w * 0.34f, h * 0.64f)
                    lineTo(w * 0.14f, h * 0.64f)
                    close()
                }
                drawPath(path = speaker, color = Color(0xFFFFF4D2))

                if (soundEnabled) {
                    drawArc(
                        color = Color(0xFFE6C275),
                        startAngle = -45f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(w * 0.44f, h * 0.30f),
                        size = Size(w * 0.30f, h * 0.40f),
                        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFFFF4D2).copy(alpha = 0.88f),
                        startAngle = -52f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(w * 0.48f, h * 0.18f),
                        size = Size(w * 0.42f, h * 0.64f),
                        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawLine(
                        color = Color(0xFFFECACA),
                        start = Offset(w * 0.64f, h * 0.34f),
                        end = Offset(w * 0.88f, h * 0.66f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFECACA),
                        start = Offset(w * 0.88f, h * 0.34f),
                        end = Offset(w * 0.64f, h * 0.66f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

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
        targetValue = if (pressed) 2.dp else 0.dp,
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
        Box(
            modifier = Modifier
                .size(43.dp)
                .offset(y = pressY)
                .shadow(
                    elevation = if (pressed) 2.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFF8B5E12).copy(alpha = 0.28f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFF5DF9E), Color(0xFFD9A742), Color(0xFFB37D1E))
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = Color(0xFFFFFBEB).copy(alpha = 0.80f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val w = size.width
                val h = size.height
                val arrow = Path().apply {
                    moveTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.78f, h * 0.50f)
                    moveTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.80f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.78f)
                }
                drawPath(
                    path = arrow,
                    color = Color(0xFF3E2204),
                    style = Stroke(width = 2.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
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
    QuranGlassGoldAudioButton(
        soundEnabled = soundEnabled,
        onClick = onClick,
        modifier = modifier,
        testTagName = testTagName
    )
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
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFF3CF6B), Color(0xFFC89B3C)),
                center = Offset(cx - outerR * 0.24f, cy - outerR * 0.24f),
                radius = outerR * 1.4f
            )
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.72f),
            style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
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

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF3DC9B).copy(alpha = 0.42f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.34f)
            lineTo(w * 0.31f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.19f)
            lineTo(w * 0.69f, h * 0.52f)
            lineTo(w * 0.92f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.78f)
            close()
        }
        drawPath(
            path = crown,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF4D2), Color(0xFFE6C275), Color(0xFFA6741E)),
                startY = h * 0.18f,
                endY = h * 0.82f
            )
        )
        drawPath(
            path = crown,
            color = Color.White.copy(alpha = 0.70f),
            style = Stroke(width = 0.95.dp.toPx(), join = StrokeJoin.Round)
        )
        // جوهرة زمردية ملكية في مركز التاج
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6EE7B7), Color(0xFF0A5945), Color(0xFF042B20)),
                center = Offset(w * 0.48f, h * 0.60f),
                radius = w * 0.10f
            ),
            radius = w * 0.085f,
            center = Offset(w * 0.50f, h * 0.62f)
        )
        drawCircle(color = Color(0xFFFFFBEB), radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.17f))
        drawCircle(color = Color(0xFFF6E2A4), radius = w * 0.044f, center = Offset(w * 0.09f, h * 0.33f))
        drawCircle(color = Color(0xFFF6E2A4), radius = w * 0.044f, center = Offset(w * 0.91f, h * 0.33f))
    }
}

// =================================================================================================
// 2. المشاهد الفيكتورية الـ 3D المعمارية الفخمة للمحطات الثلاث (تطفو بحرية دون حبسها داخل مربّع)
// =================================================================================================

/**
 * مشهد المحطة 1 (المصحف المعلّم): مصحف مفتوح بإضاءة نورانية دافئة على حامل مصحف خشبي مزخرف (رَحل)
 * مع خطوط كتابة ذهبية رقيقة وهالة إشعاع ناعمة حوله.
 */
@Composable
fun QuranOpenMushafStand3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 92.dp
) {
    val infinite = rememberInfiniteTransition(label = "mushaf_radiance_anim")
    val radiance by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mushaf_radiance_pulse"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "مصحف مفتوح على حامل خشبي مزخرف" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f

        // هالة إشعاع نورانية دافئة تنبعث من المصحف الشريف
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF4D2).copy(alpha = 0.44f * radiance.coerceAtMost(1f)),
                    Color(0xFFE6C275).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.42f),
                radius = w * 0.54f * radiance
            ),
            radius = w * 0.54f * radiance,
            center = Offset(cx, h * 0.42f)
        )

        // ظل ناعم تحت الحامل الخشبي
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF021F17).copy(alpha = 0.38f), Color.Transparent),
                center = Offset(cx, h * 0.90f),
                radius = w * 0.34f
            ),
            topLeft = Offset(cx - w * 0.32f, h * 0.85f),
            size = Size(w * 0.64f, h * 0.10f)
        )

        // الحامل الخشبي المزخرف (رَحل خشبي منقوش بألوان الجوز والذهب)
        val leftLeg = Path().apply {
            moveTo(w * 0.21f, h * 0.88f)
            lineTo(w * 0.56f, h * 0.52f)
            lineTo(w * 0.65f, h * 0.56f)
            lineTo(w * 0.33f, h * 0.90f)
            close()
        }
        val rightLeg = Path().apply {
            moveTo(w * 0.79f, h * 0.88f)
            lineTo(w * 0.44f, h * 0.52f)
            lineTo(w * 0.35f, h * 0.56f)
            lineTo(w * 0.67f, h * 0.90f)
            close()
        }
        drawPath(
            leftLeg,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF9A5B1F), Color(0xFF6B3910)),
                start = Offset(w * 0.22f, h * 0.88f),
                end = Offset(w * 0.62f, h * 0.54f)
            )
        )
        drawPath(
            rightLeg,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFC88332), Color(0xFF7E4514)),
                start = Offset(w * 0.78f, h * 0.88f),
                end = Offset(w * 0.38f, h * 0.54f)
            )
        )
        drawPath(leftLeg, color = Color(0xFFE6C275).copy(alpha = 0.55f), style = Stroke(width = 0.9.dp.toPx()))
        drawPath(rightLeg, color = Color(0xFFE6C275).copy(alpha = 0.55f), style = Stroke(width = 0.9.dp.toPx()))

        // معيّن ذهبي منقوش في مفصل الرَحل الخشبي
        val diamond = Path().apply {
            moveTo(cx, h * 0.63f)
            lineTo(cx + w * 0.045f, h * 0.68f)
            lineTo(cx, h * 0.73f)
            lineTo(cx - w * 0.045f, h * 0.68f)
            close()
        }
        drawPath(diamond, color = Color(0xFFE6C275))

        // غلاف المصحف الجلدي الزمردي المذهّب
        val coverBack = Path().apply {
            moveTo(w * 0.08f, h * 0.28f)
            quadraticTo(w * 0.30f, h * 0.36f, cx, h * 0.54f)
            quadraticTo(w * 0.70f, h * 0.36f, w * 0.92f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.62f)
            quadraticTo(w * 0.68f, h * 0.66f, cx, h * 0.74f)
            quadraticTo(w * 0.32f, h * 0.66f, w * 0.12f, h * 0.62f)
            close()
        }
        drawPath(
            coverBack,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF043225), Color(0xFF0A5945), Color(0xFF042B20)),
                start = Offset(w * 0.08f, h * 0.28f),
                end = Offset(w * 0.92f, h * 0.74f)
            )
        )
        drawPath(
            coverBack,
            color = Color(0xFFE6C275),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        // الصفحة اليسرى الكريمية المضيئة
        val leftPage = Path().apply {
            moveTo(w * 0.13f, h * 0.22f)
            quadraticTo(w * 0.33f, h * 0.24f, cx, h * 0.35f)
            lineTo(cx, h * 0.67f)
            quadraticTo(w * 0.32f, h * 0.57f, w * 0.15f, h * 0.56f)
            close()
        }
        drawPath(
            leftPage,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFFFDF7), Color(0xFFFAF0D4), Color(0xFFEBD39D)),
                startX = w * 0.13f,
                endX = cx
            )
        )

        // الصفحة اليمنى الكريمية المضيئة
        val rightPage = Path().apply {
            moveTo(w * 0.87f, h * 0.22f)
            quadraticTo(w * 0.67f, h * 0.24f, cx, h * 0.35f)
            lineTo(cx, h * 0.67f)
            quadraticTo(w * 0.68f, h * 0.57f, w * 0.85f, h * 0.56f)
            close()
        }
        drawPath(
            rightPage,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFEBD39D), Color(0xFFFAF0D4), Color(0xFFFFFDF7)),
                startX = cx,
                endX = w * 0.87f
            )
        )

        // إطار زخرفي ذهبي رقيق + خطوط كتابة ذهبية وزمردية ناعمة على الصفحتين
        for (row in 0..3) {
            val yFrac = 0.31f + row * 0.068f
            val lineColor = if (row == 0) Color(0xFFC89B3C) else Color(0xFF0A5945).copy(alpha = 0.62f)
            drawLine(
                color = lineColor,
                start = Offset(w * 0.20f, h * yFrac),
                end = Offset(w * 0.43f, h * (yFrac + 0.042f)),
                strokeWidth = if (row == 0) 1.7.dp.toPx() else 1.25.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = lineColor,
                start = Offset(w * 0.80f, h * yFrac),
                end = Offset(w * 0.57f, h * (yFrac + 0.042f)),
                strokeWidth = if (row == 0) 1.7.dp.toPx() else 1.25.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // خط منتصف الصفحتين + فاصل شريط حريري ذهبي متدلٍّ
        drawLine(
            color = Color(0xFF9A6A1E).copy(alpha = 0.50f),
            start = Offset(cx, h * 0.35f),
            end = Offset(cx, h * 0.68f),
            strokeWidth = 1.4.dp.toPx()
        )
        val ribbon = Path().apply {
            moveTo(cx - w * 0.026f, h * 0.64f)
            lineTo(cx + w * 0.026f, h * 0.64f)
            lineTo(cx + w * 0.026f, h * 0.83f)
            lineTo(cx, h * 0.78f)
            lineTo(cx - w * 0.026f, h * 0.83f)
            close()
        }
        drawPath(
            ribbon,
            brush = Brush.verticalGradient(colors = listOf(Color(0xFFF6E2A4), Color(0xFFC89B3C)))
        )

        // ذرات نور ذهبية دقيقة متصاعدة فوق المصحف
        drawCircle(color = Color(0xFFFFF4D2).copy(alpha = 0.85f), radius = 2.0.dp.toPx(), center = Offset(cx, h * 0.14f))
        drawCircle(color = Color(0xFFE6C275).copy(alpha = 0.70f), radius = 1.4.dp.toPx(), center = Offset(cx - w * 0.14f, h * 0.18f))
        drawCircle(color = Color(0xFFE6C275).copy(alpha = 0.70f), radius = 1.4.dp.toPx(), center = Offset(cx + w * 0.15f, h * 0.17f))
    }
}

/**
 * مشهد المحطة 2 (أدعيتي اليومية): فانوس مسجد مذهّب متوهّج وهلال مضيء يطفوان بسلاسة دون حبسها داخل مربّع.
 */
@Composable
fun QuranCrescentLantern3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    val infinite = rememberInfiniteTransition(label = "lantern_glow_anim")
    val candlePulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lantern_candle_pulse"
    )
    val floatY by infinite.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lantern_float_y"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "فانوس مسجد مذهّب وهلال مضيء" }
    ) {
        val w = this.size.width
        val h = this.size.height

        translate(top = floatY.dp.toPx()) {
            // هالة نورانية دافئة خلف الفانوس
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF4D2).copy(alpha = 0.55f * candlePulse.coerceAtMost(1f)),
                        Color(0xFFE6C275).copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.56f, h * 0.56f),
                    radius = w * 0.48f * candlePulse
                ),
                radius = w * 0.48f * candlePulse,
                center = Offset(w * 0.56f, h * 0.56f)
            )

            // هلال ذهبي ثلاثي الأبعاد متوهّج
            val moonCx = w * 0.26f
            val moonCy = h * 0.30f
            val moonR = w * 0.19f
            val crescentPath = Path().apply {
                addOval(Rect(moonCx - moonR, moonCy - moonR, moonCx + moonR, moonCy + moonR))
            }
            val cutout = Path().apply {
                addOval(
                    Rect(
                        moonCx - moonR * 0.36f,
                        moonCy - moonR * 1.16f,
                        moonCx + moonR * 1.40f,
                        moonCy + moonR * 0.64f
                    )
                )
            }
            val finalCrescent = Path.combine(PathOperation.Difference, crescentPath, cutout)
            drawPath(
                path = finalCrescent,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFDF7), Color(0xFFF3DC9B), Color(0xFFC89B3C)),
                    center = Offset(moonCx - moonR * 0.35f, moonCy + moonR * 0.10f),
                    radius = moonR * 1.55f
                )
            )

            // فانوس مسجد نحاسي مذهّب متقن
            val lx = w * 0.58f
            // حلقة التعليق العلوية
            drawCircle(
                color = Color(0xFFF6E2A4),
                radius = w * 0.052f,
                center = Offset(lx, h * 0.14f),
                style = Stroke(width = 1.9.dp.toPx())
            )
            // قبة الفانوس الأندلسية المدبّبة
            val dome = Path().apply {
                moveTo(lx - w * 0.19f, h * 0.37f)
                cubicTo(lx - w * 0.17f, h * 0.24f, lx - w * 0.06f, h * 0.19f, lx, h * 0.17f)
                cubicTo(lx + w * 0.06f, h * 0.19f, lx + w * 0.17f, h * 0.24f, lx + w * 0.19f, h * 0.37f)
                close()
            }
            drawPath(
                dome,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF4D2), Color(0xFFD4A03E), Color(0xFF8C5B14)),
                    start = Offset(lx - w * 0.18f, h * 0.18f),
                    end = Offset(lx + w * 0.18f, h * 0.37f)
                )
            )

            // جسم الفانوس الزجاجي المتوهّج بنور الشمعة
            val body = Path().apply {
                moveTo(lx - w * 0.19f, h * 0.37f)
                lineTo(lx + w * 0.19f, h * 0.37f)
                lineTo(lx + w * 0.14f, h * 0.75f)
                lineTo(lx - w * 0.14f, h * 0.75f)
                close()
            }
            drawPath(
                body,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFEF08A), Color(0xFFE6C275)),
                    center = Offset(lx, h * 0.55f),
                    radius = w * 0.26f
                )
            )
            drawPath(
                body,
                color = Color(0xFF8C5B14),
                style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round)
            )
            // قوس محراب رقيق داخل زجاج الفانوس
            val windowArch = Path().apply {
                moveTo(lx - w * 0.09f, h * 0.73f)
                lineTo(lx - w * 0.09f, h * 0.50f)
                quadraticTo(lx, h * 0.39f, lx + w * 0.09f, h * 0.50f)
                lineTo(lx + w * 0.09f, h * 0.73f)
            }
            drawPath(
                windowArch,
                color = Color(0xFF9A661A).copy(alpha = 0.65f),
                style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
            )
            // لهب مضيء في مركز الفانوس
            drawCircle(
                color = Color.White,
                radius = w * 0.055f,
                center = Offset(lx, h * 0.56f)
            )

            // قاعدة الفانوس المذهّبة
            val base = Path().apply {
                moveTo(lx - w * 0.16f, h * 0.75f)
                lineTo(lx + w * 0.16f, h * 0.75f)
                lineTo(lx + w * 0.22f, h * 0.86f)
                lineTo(lx - w * 0.22f, h * 0.86f)
                close()
            }
            drawPath(
                base,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF8C5B14), Color(0xFFF3DC9B), Color(0xFFA6741E)),
                    startX = lx - w * 0.22f,
                    endX = lx + w * 0.22f
                )
            )

            // نجمات ضوئية صغيرة ناعمة حول الفانوس والهلال
            drawCircle(color = Color(0xFFFFF4D2).copy(alpha = 0.90f), radius = 1.8.dp.toPx(), center = Offset(w * 0.16f, h * 0.58f))
            drawCircle(color = Color(0xFFF3DC9B).copy(alpha = 0.78f), radius = 1.4.dp.toPx(), center = Offset(w * 0.84f, h * 0.28f))
        }
    }
}

/**
 * مشهد المحطة 3 (أخلاقي الجميلة): وسام أخلاق ذهبي مرصّع بهالة نور وورقة غصن زمردية
 * يطفو بفخامة دون حبسها داخل مربّع.
 */
@Composable
fun QuranMannersMedalHeart3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    val infinite = rememberInfiniteTransition(label = "medal_glow_anim")
    val glow by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "medal_glow_pulse"
    )
    val floatY by infinite.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "medal_float_y"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "وسام أخلاق ذهبي مرصّع وغصن زمردي" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f

        translate(top = floatY.dp.toPx()) {
            // هالة نورانية دافئة خلف الوسام
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF4D2).copy(alpha = 0.44f * glow.coerceAtMost(1f)),
                        Color(0xFFE6C275).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.44f),
                    radius = w * 0.50f * glow
                ),
                radius = w * 0.50f * glow,
                center = Offset(cx, h * 0.44f)
            )

            // شريطا الوسام الحريريان بلون زمردي ملكي
            val leftRibbon = Path().apply {
                moveTo(cx - w * 0.16f, h * 0.58f)
                lineTo(cx - w * 0.02f, h * 0.58f)
                lineTo(cx - w * 0.12f, h * 0.90f)
                lineTo(cx - w * 0.21f, h * 0.81f)
                lineTo(cx - w * 0.30f, h * 0.88f)
                close()
            }
            val rightRibbon = Path().apply {
                moveTo(cx + w * 0.16f, h * 0.58f)
                lineTo(cx + w * 0.02f, h * 0.58f)
                lineTo(cx + w * 0.12f, h * 0.90f)
                lineTo(cx + w * 0.21f, h * 0.81f)
                lineTo(cx + w * 0.30f, h * 0.88f)
                close()
            }
            drawPath(leftRibbon, brush = Brush.verticalGradient(listOf(Color(0xFF10B981), Color(0xFF064E3B))))
            drawPath(rightRibbon, brush = Brush.verticalGradient(listOf(Color(0xFF14B8A6), Color(0xFF065F46))))

            // ورقتا غصن زمرديتان أنيقتان تحيطان بأسفل الوسام
            val leftLeaf = Path().apply {
                moveTo(cx - w * 0.06f, h * 0.72f)
                cubicTo(cx - w * 0.34f, h * 0.70f, cx - w * 0.44f, h * 0.50f, cx - w * 0.38f, h * 0.38f)
                cubicTo(cx - w * 0.26f, h * 0.46f, cx - w * 0.18f, h * 0.62f, cx - w * 0.06f, h * 0.72f)
                close()
            }
            val rightLeaf = Path().apply {
                moveTo(cx + w * 0.06f, h * 0.72f)
                cubicTo(cx + w * 0.34f, h * 0.70f, cx + w * 0.44f, h * 0.50f, cx + w * 0.38f, h * 0.38f)
                cubicTo(cx + w * 0.26f, h * 0.46f, cx + w * 0.18f, h * 0.62f, cx + w * 0.06f, h * 0.72f)
                close()
            }
            drawPath(leftLeaf, brush = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF065F46))))
            drawPath(rightLeaf, brush = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF065F46))))
            drawPath(leftLeaf, color = Color(0xFFA7F3D0).copy(alpha = 0.65f), style = Stroke(width = 0.9.dp.toPx()))
            drawPath(rightLeaf, color = Color(0xFFA7F3D0).copy(alpha = 0.65f), style = Stroke(width = 0.9.dp.toPx()))

            // قرص الوسام الذهبي ثلاثي الأبعاد بحافة مثمّنة ناعمة
            val medalCenter = Offset(cx, h * 0.42f)
            val medalR = w * 0.30f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFDF7), Color(0xFFF3DC9B), Color(0xFFD4A03E), Color(0xFF8C5B14)),
                    center = Offset(cx - medalR * 0.28f, medalCenter.y - medalR * 0.28f),
                    radius = medalR * 1.48f
                ),
                radius = medalR,
                center = medalCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.78f),
                radius = medalR * 0.86f,
                center = medalCenter,
                style = Stroke(width = 1.3.dp.toPx())
            )
            // قلب زمردي مرصّع داخل الوسام الذهبي
            val heartCy = medalCenter.y + h * 0.02f
            val hs = medalR * 0.60f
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
                    colors = listOf(Color(0xFF6EE7B7), Color(0xFF0A5945), Color(0xFF042B20)),
                    center = Offset(cx - hs * 0.26f, heartCy - hs * 0.25f),
                    radius = hs * 1.35f
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.80f),
                radius = hs * 0.16f,
                center = Offset(cx - hs * 0.32f, heartCy - hs * 0.24f)
            )
        }
    }
}

// =================================================================================================
// 3. بطاقة الدخول الـ 3D المرجعية (محفوظة للتوافق الكامل)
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

    val tajawal = ArabicFontLoader.cachedFontFamily
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 4.dp else 12.dp,
                shape = shape,
                ambientColor = Color(0xFF063B2E).copy(alpha = 0.28f),
                spotColor = Color(0xFF042F25).copy(alpha = 0.32f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (isDarkMode) {
                        listOf(Color(0xFF063B2E), Color(0xFF0A5945), Color(0xFF0F6E56))
                    } else {
                        listOf(Color(0xFF063B2E), Color(0xFF0A5945), Color(0xFF137A5E))
                    }
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFE6C275), Color(0xFFFFF4D2), Color(0xFFE6C275))
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onOpenQuranOasis
            )
            .testTag("student_home_quran_oasis_entry_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            drawEightPointIslamicStar(
                center = Offset(w * 0.16f, h * 0.50f),
                radius = h * 0.44f,
                color = Color(0xFFE6C275).copy(alpha = 0.08f),
                strokeWidth = 1.1.dp.toPx()
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.45f
                ),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                size = Size(w, h * 0.45f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MajesticMushafVector(
                size = 74.dp,
                isDarkMode = true,
                showAura = true,
                ribbonColor = Color(0xFF881337)
            )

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
                        color = Color(0xFFE6C275).copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, Color(0xFFF3DC9B).copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "واحة النور والآداب",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tajawal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFFF4D2),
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
                    color = Color(0xFFFFFDF7),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "المصحف المعلّم • الأدعية • الأخلاق",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = tajawal,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFCCFBF1),
                    maxLines = 1
                )
            }
        }
    }
}
