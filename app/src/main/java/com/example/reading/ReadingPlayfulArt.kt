package com.example.reading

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ReadingLessonTab {
    LEARN,
    BEACH,
    MATCH,
    ASSEMBLE,
    WRITE,
    CHALLENGE
}

/**
 * زر طفولي بارز بزوايا دائرية واسعة وحافة ظل سفلية صلبة مع ارتداد نابضي عند الضغط
 * وقياس طبيعي للمحتوى بدون أي قص للنصوص أو التشكيل.
 */
@Composable
fun PlayfulBouncyButton(
    onClick: () -> Unit,
    backgroundColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    lipDepth: Dp = 5.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    testTagValue: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) lipDepth else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "playful_btn_offset"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "playful_btn_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val effectiveBg = if (enabled) backgroundColor else Color(0xFFCBD5E1)
    val effectiveShadow = if (enabled) shadowColor else Color(0xFF94A3B8)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (testTagValue != null) Modifier.testTag(testTagValue) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipDepth)
                .clip(shape)
                .background(effectiveShadow)
        )
        Box(
            modifier = Modifier
                .padding(bottom = lipDepth)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            effectiveBg.copy(alpha = 0.98f),
                            effectiveBg
                        )
                    )
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * الشخصية التعليمية المحبوبة "فصيح" — بومة قارئة سماوية وذهبية مرسومة بالكامل على Canvas
 * بهالة توهج دافئة، طبقات تظليل ناعمة، رموش تطرف، أجنحة ترفرف بلطف، وقفزة احتفالية.
 */
@Composable
fun ReadingMascotCanvas(
    modifier: Modifier = Modifier,
    isCelebrating: Boolean = false,
    isSpeaking: Boolean = false,
    onTap: (() -> Unit)? = null
) {
    val infinite = rememberInfiniteTransition(label = "fasih_mascot_anim")
    var tapCount by remember { mutableIntStateOf(0) }
    val tapJump = remember { Animatable(0f) }
    val tapTilt = remember { Animatable(0f) }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            launch {
                tapJump.snapTo(0f)
                tapJump.animateTo(
                    targetValue = -22f,
                    animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
                )
                tapJump.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                tapTilt.animateTo(-10f, tween(90))
                tapTilt.animateTo(10f, tween(110))
                tapTilt.animateTo(-5f, tween(90))
                tapTilt.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
        }
    }

    val floatOffset by infinite.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_float"
    )

    val breatheScale by infinite.animateFloat(
        initialValue = 0.975f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_breathe"
    )

    val wingFlap by infinite.animateFloat(
        initialValue = -11f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isCelebrating || tapJump.value < -2f) 260 else 1150,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_wing"
    )

    val haloPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_halo"
    )

    val blinkPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mascot_blink"
    )

    val celebrationBounce by animateFloatAsState(
        targetValue = if (isCelebrating) -16f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "mascot_celebrate_jump"
    )

    val isHappyJump = isCelebrating || tapJump.value < -3f
    val isBlinking = blinkPhase > 0.93f && !isHappyJump

    val interactiveModifier = if (onTap != null) {
        val tapSource = remember { MutableInteractionSource() }
        modifier.clickable(
            interactionSource = tapSource,
            indication = null
        ) {
            tapCount++
            onTap()
        }
    } else {
        modifier
    }

    Canvas(
        modifier = interactiveModifier.graphicsLayer {
            translationY = floatOffset + celebrationBounce + tapJump.value
            rotationZ = tapTilt.value
            scaleX = breatheScale
            scaleY = breatheScale
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // هالة توهج دافئة ناعمة خلف فصيح
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF3A1).copy(alpha = 0.45f),
                    Color(0xFF7DD3FC).copy(alpha = 0.24f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.48f),
                radius = w * 0.50f * haloPulse
            ),
            radius = w * 0.50f * haloPulse,
            center = Offset(cx, h * 0.48f)
        )

        // ظل ناعم أسفل البومة
        drawOval(
            color = Color(0xFF0284C7).copy(alpha = 0.16f),
            topLeft = Offset(w * 0.22f, h * 0.89f),
            size = Size(w * 0.56f, h * 0.09f)
        )

        // الجناح الأيسر المجسّم بطبقة لمعان
        rotate(degrees = -wingFlap, pivot = Offset(w * 0.26f, h * 0.52f)) {
            val leftWing = Path().apply {
                moveTo(w * 0.26f, h * 0.43f)
                cubicTo(w * 0.03f, h * 0.46f, w * 0.04f, h * 0.74f, w * 0.24f, h * 0.76f)
                quadraticBezierTo(w * 0.31f, h * 0.62f, w * 0.26f, h * 0.43f)
                close()
            }
            drawPath(
                path = leftWing,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1)),
                    start = Offset(0f, h * 0.40f),
                    end = Offset(w * 0.30f, h * 0.78f)
                )
            )
            drawPath(
                path = leftWing,
                color = Color(0xFFBAE6FD).copy(alpha = 0.55f),
                style = Stroke(width = w * 0.015f)
            )
        }

        // الجناح الأيمن المجسّم بطبقة لمعان
        rotate(degrees = wingFlap, pivot = Offset(w * 0.74f, h * 0.52f)) {
            val rightWing = Path().apply {
                moveTo(w * 0.74f, h * 0.43f)
                cubicTo(w * 0.97f, h * 0.46f, w * 0.96f, h * 0.74f, w * 0.76f, h * 0.76f)
                quadraticBezierTo(w * 0.69f, h * 0.62f, w * 0.74f, h * 0.43f)
                close()
            }
            drawPath(
                path = rightWing,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1)),
                    start = Offset(w, h * 0.40f),
                    end = Offset(w * 0.70f, h * 0.78f)
                )
            )
            drawPath(
                path = rightWing,
                color = Color(0xFFBAE6FD).copy(alpha = 0.55f),
                style = Stroke(width = w * 0.015f)
            )
        }

        // القدمان الذهبيتان بتدرج دافئ
        val footBrush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B)))
        drawOval(brush = footBrush, topLeft = Offset(w * 0.33f, h * 0.80f), size = Size(w * 0.14f, h * 0.09f))
        drawOval(brush = footBrush, topLeft = Offset(w * 0.53f, h * 0.80f), size = Size(w * 0.14f, h * 0.09f))

        // الجسم السماوي الممتلئ بتدرج إشعاعي ولمعة علوية
        val bodyPath = Path().apply {
            moveTo(cx, h * 0.14f)
            cubicTo(w * 0.83f, h * 0.14f, w * 0.85f, h * 0.85f, cx, h * 0.85f)
            cubicTo(w * 0.15f, h * 0.85f, w * 0.17f, h * 0.14f, cx, h * 0.14f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFBAE6FD), Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1)),
                center = Offset(cx, h * 0.34f),
                radius = w * 0.56f
            )
        )
        drawPath(
            path = bodyPath,
            color = Color(0xFFE0F2FE).copy(alpha = 0.45f),
            style = Stroke(width = w * 0.014f)
        )

        // خصلتا الأذن الذهبيتان
        val tuftBrush = Brush.linearGradient(listOf(Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFD97706)))
        val leftTuft = Path().apply {
            moveTo(w * 0.24f, h * 0.26f)
            quadraticBezierTo(w * 0.15f, h * 0.09f, w * 0.34f, h * 0.17f)
            close()
        }
        val rightTuft = Path().apply {
            moveTo(w * 0.76f, h * 0.26f)
            quadraticBezierTo(w * 0.85f, h * 0.09f, w * 0.66f, h * 0.17f)
            close()
        }
        drawPath(leftTuft, brush = tuftBrush)
        drawPath(rightTuft, brush = tuftBrush)

        // التاج الملكي الصغير فوق رأس فصيح
        val crownPath = Path().apply {
            moveTo(w * 0.38f, h * 0.17f)
            lineTo(w * 0.41f, h * 0.05f)
            lineTo(cx, h * 0.11f)
            lineTo(w * 0.59f, h * 0.05f)
            lineTo(w * 0.62f, h * 0.17f)
            close()
        }
        drawPath(
            path = crownPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFD97706))
            )
        )
        drawCircle(color = ReadingColors.CoralOrange, radius = w * 0.024f, center = Offset(cx, h * 0.135f))

        // البطن الكريمي الناعم
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFFBEB), Color(0xFFFDE68A)),
                center = Offset(cx, h * 0.60f),
                radius = w * 0.26f
            ),
            topLeft = Offset(w * 0.28f, h * 0.51f),
            size = Size(w * 0.44f, h * 0.30f)
        )

        val featherStroke = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
        for (row in 0..1) {
            val fy = h * (0.61f + row * 0.08f)
            val cols = if (row == 0) listOf(0.41f, 0.50f, 0.59f) else listOf(0.45f, 0.55f)
            cols.forEach { fxFrac ->
                val feather = Path().apply {
                    moveTo(w * (fxFrac - 0.03f), fy)
                    quadraticBezierTo(w * fxFrac, fy + h * 0.034f, w * (fxFrac + 0.03f), fy)
                }
                drawPath(feather, color = Color(0xFFF59E0B).copy(alpha = 0.48f), style = featherStroke)
            }
        }

        // هالتا العينين مع إطار ذهبي ناعم
        val eyeRadius = w * 0.148f
        val leftEyeCenter = Offset(w * 0.37f, h * 0.39f)
        val rightEyeCenter = Offset(w * 0.63f, h * 0.39f)
        listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFF1F5F9)),
                    center = Offset(c.x - eyeRadius * 0.2f, c.y - eyeRadius * 0.2f),
                    radius = eyeRadius * 1.2f
                ),
                radius = eyeRadius,
                center = c
            )
            drawCircle(
                color = ReadingColors.SunYellow,
                radius = eyeRadius,
                center = c,
                style = Stroke(width = w * 0.024f)
            )
        }

        if (isBlinking || isHappyJump) {
            val smileEyeStroke = Stroke(width = w * 0.034f, cap = StrokeCap.Round)
            listOf(leftEyeCenter, rightEyeCenter).forEach { center ->
                val arc = Path().apply {
                    moveTo(center.x - eyeRadius * 0.55f, center.y + eyeRadius * 0.05f)
                    quadraticBezierTo(
                        center.x,
                        center.y - eyeRadius * 0.55f,
                        center.x + eyeRadius * 0.55f,
                        center.y + eyeRadius * 0.05f
                    )
                }
                drawPath(arc, color = ReadingColors.InkDark, style = smileEyeStroke)
            }
        } else {
            val pupilRadius = eyeRadius * 0.56f
            listOf(leftEyeCenter, rightEyeCenter).forEach { center ->
                drawCircle(color = ReadingColors.InkDark, radius = pupilRadius, center = center)
                drawCircle(
                    color = Color.White,
                    radius = pupilRadius * 0.35f,
                    center = Offset(center.x - pupilRadius * 0.28f, center.y - pupilRadius * 0.28f)
                )
                drawCircle(
                    color = Color(0xFFBAE6FD).copy(alpha = 0.8f),
                    radius = pupilRadius * 0.16f,
                    center = Offset(center.x + pupilRadius * 0.24f, center.y + pupilRadius * 0.24f)
                )
            }
        }

        // الخدان الورديان المتوردان
        drawOval(
            color = ReadingColors.CandyPink.copy(alpha = 0.34f),
            topLeft = Offset(w * 0.21f, h * 0.48f),
            size = Size(w * 0.12f, h * 0.065f)
        )
        drawOval(
            color = ReadingColors.CandyPink.copy(alpha = 0.34f),
            topLeft = Offset(w * 0.67f, h * 0.48f),
            size = Size(w * 0.12f, h * 0.065f)
        )

        // المنقار الذهبي اللامع
        val beakOpen = if (isSpeaking || isCelebrating) h * 0.025f else 0f
        val beakPath = Path().apply {
            moveTo(cx, h * 0.44f)
            lineTo(w * 0.565f, h * 0.50f)
            lineTo(cx, h * 0.575f + beakOpen)
            lineTo(w * 0.435f, h * 0.50f)
            close()
        }
        drawPath(
            path = beakPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF3A1), Color(0xFFFBBF24), Color(0xFFD97706))
            )
        )

        // كتاب القراءة المفتوح بلمعة ذهبية
        val bookY = h * 0.72f
        val leftPage = Path().apply {
            moveTo(cx, bookY)
            quadraticBezierTo(w * 0.38f, bookY - h * 0.045f, w * 0.29f, bookY + h * 0.01f)
            lineTo(w * 0.31f, bookY + h * 0.12f)
            quadraticBezierTo(w * 0.40f, bookY + h * 0.075f, cx, bookY + h * 0.11f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(cx, bookY)
            quadraticBezierTo(w * 0.62f, bookY - h * 0.045f, w * 0.71f, bookY + h * 0.01f)
            lineTo(w * 0.69f, bookY + h * 0.12f)
            quadraticBezierTo(w * 0.60f, bookY + h * 0.075f, cx, bookY + h * 0.11f)
            close()
        }
        drawPath(leftPage, brush = Brush.linearGradient(listOf(Color.White, Color(0xFFFEF3C7))))
        drawPath(rightPage, brush = Brush.linearGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A))))
        drawPath(leftPage, color = ReadingColors.CoralOrange, style = Stroke(width = w * 0.018f))
        drawPath(rightPage, color = ReadingColors.CoralOrange, style = Stroke(width = w * 0.018f))
    }
}

/**
 * شارة النجوم الموحدة في سطر واحد أفقي مريح دون أي انضغاط أو التفاف للنص،
 * مع أيقونة نجمة متوهجة بارزة وحد ذهبي ناعم.
 */
@Composable
fun ReadingStarCountBadge(
    stars: Int,
    modifier: Modifier = Modifier,
    suffix: String = "",
    testTagValue: String? = null
) {
    val label = if (suffix.isBlank()) "$stars" else "$stars $suffix"
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        shadowElevation = 5.dp,
        border = BorderStroke(1.5.dp, ReadingColors.SunYellow.copy(alpha = 0.72f)),
        modifier = modifier
            .then(if (testTagValue != null) Modifier.testTag(testTagValue) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 58.dp)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PlayfulStarIcon(filled = true, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                fontFamily = ReadingTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                color = ReadingColors.InkDark,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible
            )
        }
    }
}

/**
 * نجمة ذهبية منحنية مجسّمة الإحساس مع توهج ناعم ولمعة علوية متلألئة مرسومة على Canvas.
 */
@Composable
fun PlayfulStarIcon(
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    val shimmerScale = if (filled) {
        val inf = rememberInfiniteTransition(label = "star_shimmer")
        val v by inf.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "star_pulse"
        )
        v
    } else {
        1f
    }
    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = shimmerScale
            scaleY = shimmerScale
        }
    ) {
        drawCurvedStar(
            center = Offset(size.width / 2f, size.height / 2f),
            outerRadius = size.minDimension * 0.45f,
            innerRadius = size.minDimension * 0.22f,
            filled = filled
        )
    }
}

internal fun DrawScope.drawCurvedStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    filled: Boolean
) {
    fun starPath(dx: Float = 0f, dy: Float = 0f): Path = Path().apply {
        val points = 5
        for (i in 0 until points * 2) {
            val radius = if (i % 2 == 0) outerRadius else innerRadius
            val angle = (i * PI / points) - PI / 2.0
            val x = center.x + dx + (radius * cos(angle)).toFloat()
            val y = center.y + dy + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    val path = starPath()

    if (filled) {
        // هالة توهج ذهبية دافئة خلف النجمة
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.62f), Color.Transparent),
                center = center,
                radius = outerRadius * 1.32f
            ),
            radius = outerRadius * 1.32f,
            center = center
        )
        // ظل بارز سفلي ناعم
        drawPath(
            path = starPath(dy = outerRadius * 0.14f),
            color = Color(0xFF92400E).copy(alpha = 0.28f)
        )
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), ReadingColors.StarGold, Color(0xFFD97706)),
                center = Offset(center.x - outerRadius * 0.22f, center.y - outerRadius * 0.24f),
                radius = outerRadius * 1.45f
            )
        )
        drawPath(
            path = path,
            color = Color(0xFFB45309),
            style = Stroke(width = outerRadius * 0.12f, join = StrokeJoin.Round)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.80f),
            radius = outerRadius * 0.16f,
            center = Offset(center.x - outerRadius * 0.15f, center.y - outerRadius * 0.18f)
        )
    } else {
        // نجمة فارغة مجسّمة ناعمة (بدون مظهر رمادي مسطّح باهت)
        drawPath(
            path = starPath(dy = outerRadius * 0.10f),
            color = Color(0xFF64748B).copy(alpha = 0.22f)
        )
        drawPath(
            path = path,
            brush = Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFFCBD5E1)))
        )
        drawPath(
            path = path,
            color = Color(0xFF94A3B8),
            style = Stroke(width = outerRadius * 0.12f, join = StrokeJoin.Round)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = outerRadius * 0.11f,
            center = Offset(center.x - outerRadius * 0.14f, center.y - outerRadius * 0.16f)
        )
    }
}

/**
 * مكبر صوت قصصي بارز بعمق ولمعة وموجات صوتية نابضة مرسومة بـ Canvas.
 */
@Composable
fun PlayfulSpeakerIcon(
    isSpeaking: Boolean = false,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "speaker_pulse")
    val waveAlpha by infinite.animateFloat(
        initialValue = 0.38f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(560, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speaker_wave"
    )
    val bobScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 420 else 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speaker_bob"
    )
    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = if (isSpeaking) bobScale else 1f
            scaleY = if (isSpeaking) bobScale else 1f
        }
    ) {
        val w = size.width
        val h = size.height
        fun conePath(dy: Float = 0f) = Path().apply {
            moveTo(w * 0.12f, h * 0.36f + dy)
            lineTo(w * 0.33f, h * 0.36f + dy)
            lineTo(w * 0.56f, h * 0.17f + dy)
            lineTo(w * 0.56f, h * 0.83f + dy)
            lineTo(w * 0.33f, h * 0.64f + dy)
            lineTo(w * 0.12f, h * 0.64f + dy)
            close()
        }
        // ظل سفلي ناعم للعمق
        drawPath(conePath(dy = h * 0.06f), color = Color(0xFF0F172A).copy(alpha = 0.20f))
        // جسم المكبر بتدرج بارز
        drawPath(
            conePath(),
            brush = Brush.verticalGradient(
                colors = listOf(tint, tint.copy(alpha = 0.82f))
            )
        )
        // لمعة علوية
        drawLine(
            color = Color.White.copy(alpha = 0.52f),
            start = Offset(w * 0.18f, h * 0.43f),
            end = Offset(w * 0.48f, h * 0.27f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round
        )

        val strokeW = w * 0.092f
        val alpha1 = if (isSpeaking) waveAlpha else 0.88f
        val alpha2 = if (isSpeaking) (1.28f - waveAlpha).coerceIn(0.32f, 1f) else 0.58f

        val wave1 = Path().apply {
            moveTo(w * 0.67f, h * 0.32f)
            quadraticBezierTo(w * 0.80f, h * 0.50f, w * 0.67f, h * 0.68f)
        }
        drawPath(wave1, color = tint.copy(alpha = alpha1), style = Stroke(width = strokeW, cap = StrokeCap.Round))

        val wave2 = Path().apply {
            moveTo(w * 0.79f, h * 0.20f)
            quadraticBezierTo(w * 0.96f, h * 0.50f, w * 0.79f, h * 0.80f)
        }
        drawPath(wave2, color = tint.copy(alpha = alpha2), style = Stroke(width = strokeW, cap = StrokeCap.Round))
    }
}

/**
 * قلم تلوين طفولي بارز متعدد الطبقات بلمعة زجاجية ورأس خشبي متقن مرسوم على Canvas.
 */
@Composable
fun PlayfulCrayonIcon(
    crayonColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -32f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            // ظل سفلي ناعم
            drawRoundRect(
                color = Color(0xFF0F172A).copy(alpha = 0.18f),
                topLeft = Offset(w * 0.36f, h * 0.29f),
                size = Size(w * 0.34f, h * 0.60f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            // جسم القلم المتدرج
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(crayonColor.copy(alpha = 0.85f), crayonColor, crayonColor.copy(alpha = 0.72f))
                ),
                topLeft = Offset(w * 0.33f, h * 0.26f),
                size = Size(w * 0.34f, h * 0.60f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            // شريط الورق الأبيض ذو الخطين المميزين
            drawRect(
                color = Color.White.copy(alpha = 0.90f),
                topLeft = Offset(w * 0.33f, h * 0.43f),
                size = Size(w * 0.34f, h * 0.23f)
            )
            drawLine(crayonColor, Offset(w * 0.33f, h * 0.49f), Offset(w * 0.67f, h * 0.49f), h * 0.045f)
            drawLine(crayonColor, Offset(w * 0.33f, h * 0.60f), Offset(w * 0.67f, h * 0.60f), h * 0.045f)
            // لمعة ضوئية طولية على جسم القلم
            drawLine(
                color = Color.White.copy(alpha = 0.48f),
                start = Offset(w * 0.40f, h * 0.30f),
                end = Offset(w * 0.40f, h * 0.80f),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round
            )
            // رأس القلم الخشبي والسن الملوّن
            val cone = Path().apply {
                moveTo(w * 0.35f, h * 0.27f)
                lineTo(w * 0.50f, h * 0.06f)
                lineTo(w * 0.65f, h * 0.27f)
                close()
            }
            drawPath(cone, brush = Brush.verticalGradient(listOf(Color(0xFFFEF3C7), Color(0xFFF59E0B))))
            val nib = Path().apply {
                moveTo(w * 0.44f, h * 0.15f)
                lineTo(w * 0.50f, h * 0.05f)
                lineTo(w * 0.56f, h * 0.15f)
                close()
            }
            drawPath(nib, color = crayonColor)
        }
    }
}

/**
 * تاج البطل الذهبي المتوهج البارز بتمايل ناعم وجواهر لامعة مرسوم على Canvas.
 */
@Composable
fun PlayfulCrownIcon(
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "crown_gleam")
    val swayDeg by inf.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crown_sway"
    )
    Canvas(modifier = modifier.graphicsLayer { rotationZ = swayDeg }) {
        val w = size.width
        val h = size.height
        fun crownPath(dy: Float = 0f) = Path().apply {
            moveTo(w * 0.12f, h * 0.80f + dy)
            lineTo(w * 0.07f, h * 0.30f + dy)
            lineTo(w * 0.33f, h * 0.50f + dy)
            lineTo(w * 0.50f, h * 0.14f + dy)
            lineTo(w * 0.67f, h * 0.50f + dy)
            lineTo(w * 0.93f, h * 0.30f + dy)
            lineTo(w * 0.88f, h * 0.80f + dy)
            close()
        }
        // هالة توهج وظل بارز
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFEF08A).copy(alpha = 0.50f), Color.Transparent)),
            radius = w * 0.54f,
            center = Offset(w * 0.50f, h * 0.52f)
        )
        drawPath(crownPath(dy = h * 0.06f), color = Color(0xFF92400E).copy(alpha = 0.28f))
        val crown = crownPath()
        drawPath(
            crown,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), ReadingColors.SunYellow, Color(0xFFD97706))
            )
        )
        drawPath(crown, color = Color(0xFFB45309), style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
        // ثلاث كرات ذهبية لامعة على قمم التاج
        listOf(Offset(w * 0.09f, h * 0.28f), Offset(w * 0.50f, h * 0.13f), Offset(w * 0.91f, h * 0.28f)).forEach { topPt ->
            drawCircle(Color(0xFFFFF7B2), w * 0.055f, topPt)
        }
        // جواهر بارزة بلمعة بيضاء
        drawCircle(color = ReadingColors.CoralOrange, radius = w * 0.072f, center = Offset(w * 0.50f, h * 0.63f))
        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = w * 0.024f, center = Offset(w * 0.48f, h * 0.61f))
        drawCircle(color = ReadingColors.SkyBlue, radius = w * 0.054f, center = Offset(w * 0.30f, h * 0.65f))
        drawCircle(color = ReadingColors.MeadowGreen, radius = w * 0.054f, center = Offset(w * 0.70f, h * 0.65f))
    }
}

/**
 * سهم رجوع قصصي بارز بعمق وظل ناعم ولمعة زجاجية متوافق مع الواجهة العربية.
 */
@Composable
fun PlayfulBackArrowIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val arrowShape = Path().apply {
            moveTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.46f, h * 0.15f)
            lineTo(w * 0.46f, h * 0.35f)
            lineTo(w * 0.16f, h * 0.35f)
            quadraticBezierTo(w * 0.10f, h * 0.35f, w * 0.10f, h * 0.50f)
            quadraticBezierTo(w * 0.10f, h * 0.65f, w * 0.16f, h * 0.65f)
            lineTo(w * 0.46f, h * 0.65f)
            lineTo(w * 0.46f, h * 0.85f)
            close()
        }
        val shadowShape = Path().apply {
            moveTo(w * 0.86f, h * 0.56f)
            lineTo(w * 0.46f, h * 0.21f)
            lineTo(w * 0.46f, h * 0.41f)
            lineTo(w * 0.16f, h * 0.41f)
            quadraticBezierTo(w * 0.10f, h * 0.41f, w * 0.10f, h * 0.56f)
            quadraticBezierTo(w * 0.10f, h * 0.71f, w * 0.16f, h * 0.71f)
            lineTo(w * 0.46f, h * 0.71f)
            lineTo(w * 0.46f, h * 0.91f)
            close()
        }
        drawPath(shadowShape, color = Color(0xFF0F172A).copy(alpha = 0.22f))
        drawPath(
            arrowShape,
            brush = Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0.82f)))
        )
        drawLine(
            color = Color.White.copy(alpha = 0.50f),
            start = Offset(w * 0.20f, h * 0.43f),
            end = Offset(w * 0.64f, h * 0.43f),
            strokeWidth = h * 0.08f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * ميكروفون قصصي بارز بتدرج معدني وهالة صوتية نابضة عند الاستماع.
 */
@Composable
fun PlayfulMicIcon(
    isListening: Boolean = false,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "mic_pulse")
    val aura by inf.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_aura"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.095f
        if (isListening) {
            drawCircle(
                brush = Brush.radialGradient(listOf(ReadingColors.SunYellow.copy(alpha = 0.55f), Color.Transparent)),
                radius = w * 0.48f * aura,
                center = Offset(w * 0.5f, h * 0.42f)
            )
        }
        // ظل كبسولة الميكروفون
        drawRoundRect(
            color = Color(0xFF0F172A).copy(alpha = 0.22f),
            topLeft = Offset(w * 0.35f, h * 0.16f),
            size = Size(w * 0.32f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // جسم الكبسولة المتدرج بلمعة
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(tint, tint.copy(alpha = 0.78f))),
            topLeft = Offset(w * 0.34f, h * 0.11f),
            size = Size(w * 0.32f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // خطوط شبكة الصوت اللامعة
        drawLine(Color(0xFF0F172A).copy(alpha = 0.18f), Offset(w * 0.40f, h * 0.25f), Offset(w * 0.60f, h * 0.25f), h * 0.04f, StrokeCap.Round)
        drawLine(Color(0xFF0F172A).copy(alpha = 0.18f), Offset(w * 0.40f, h * 0.35f), Offset(w * 0.60f, h * 0.35f), h * 0.04f, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.41f, h * 0.18f), Offset(w * 0.41f, h * 0.44f), w * 0.045f, StrokeCap.Round)
        val holder = Path().apply {
            moveTo(w * 0.23f, h * 0.43f)
            cubicTo(w * 0.23f, h * 0.75f, w * 0.77f, h * 0.75f, w * 0.77f, h * 0.43f)
        }
        drawPath(holder, color = tint, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        drawLine(tint, Offset(w * 0.50f, h * 0.68f), Offset(w * 0.50f, h * 0.87f), strokeW, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.87f), Offset(w * 0.68f, h * 0.87f), strokeW, cap = StrokeCap.Round)
    }
}

/**
 * ممحاة مدرسية بارزة ذات لونين متدرجين ولمعة زجاجية وظل ناعم.
 */
@Composable
fun PlayfulEraserIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -28f, pivot = Offset(w * 0.5f, h * 0.48f)) {
            drawRoundRect(
                color = Color(0xFF0F172A).copy(alpha = 0.20f),
                topLeft = Offset(w * 0.18f, h * 0.32f),
                size = Size(w * 0.66f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(tint, Color(0xFFE2E8F0))),
                topLeft = Offset(w * 0.16f, h * 0.26f),
                size = Size(w * 0.66f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF472B6), ReadingColors.CandyPink)),
                topLeft = Offset(w * 0.16f, h * 0.26f),
                size = Size(w * 0.30f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.24f, h * 0.34f), Offset(w * 0.72f, h * 0.34f), h * 0.055f, StrokeCap.Round)
        }
        drawLine(tint.copy(alpha = 0.90f), Offset(w * 0.18f, h * 0.85f), Offset(w * 0.84f, h * 0.85f), h * 0.09f, cap = StrokeCap.Round)
    }
}

/**
 * علامة صح بارزة بعمق ولمعة علوية مرسومة بـ Canvas.
 */
@Composable
fun PlayfulCheckIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shadowPath = Path().apply {
            moveTo(w * 0.17f, h * 0.59f)
            lineTo(w * 0.42f, h * 0.82f)
            lineTo(w * 0.85f, h * 0.31f)
        }
        drawPath(shadowPath, color = Color(0xFF0F172A).copy(alpha = 0.22f), style = Stroke(width = w * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val path = Path().apply {
            moveTo(w * 0.17f, h * 0.53f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.85f, h * 0.25f)
        }
        drawPath(path, color = tint, style = Stroke(width = w * 0.17f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, color = Color.White.copy(alpha = 0.42f), style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * أيقونات فيكتور بارزة وملونة ذات عمق ولمعة وحركة ارتدادية لطيفة عند التحديد
 * لتبويبات الدرس الأربعة (تعلّم، ركّب، اكتب، تحدّي).
 */
@Composable
fun PlayfulTabIcon(
    tab: ReadingLessonTab,
    tint: Color,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false
) {
    val bounceScale by animateFloatAsState(
        targetValue = if (isSelected) 1.14f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tab_icon_bounce_${tab.name}"
    )
    val liftY by animateFloatAsState(
        targetValue = if (isSelected) -3f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tab_icon_lift_${tab.name}"
    )
    val animMod = modifier.graphicsLayer {
        scaleX = bounceScale
        scaleY = bounceScale
        translationY = liftY
    }

    when (tab) {
        ReadingLessonTab.LEARN -> {
            // كتاب مفتوح بارز بغلاف ذهبي وصفحتين مشرقتين ولمعة
            Canvas(modifier = animMod) {
                val w = size.width
                val h = size.height
                // غلاف سفلي بارز
                val cover = Path().apply {
                    moveTo(w * 0.06f, h * 0.32f)
                    quadraticBezierTo(w * 0.50f, h * 0.20f, w * 0.94f, h * 0.32f)
                    lineTo(w * 0.90f, h * 0.86f)
                    quadraticBezierTo(w * 0.50f, h * 0.76f, w * 0.10f, h * 0.86f)
                    close()
                }
                drawPath(
                    cover,
                    brush = Brush.linearGradient(
                        if (isSelected) listOf(Color(0xFFFEF08A), ReadingColors.SunYellow)
                        else listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                    )
                )
                val leftPage = Path().apply {
                    moveTo(w * 0.50f, h * 0.26f)
                    quadraticBezierTo(w * 0.28f, h * 0.14f, w * 0.12f, h * 0.27f)
                    lineTo(w * 0.14f, h * 0.76f)
                    quadraticBezierTo(w * 0.30f, h * 0.66f, w * 0.50f, h * 0.78f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(w * 0.50f, h * 0.26f)
                    quadraticBezierTo(w * 0.72f, h * 0.14f, w * 0.88f, h * 0.27f)
                    lineTo(w * 0.86f, h * 0.76f)
                    quadraticBezierTo(w * 0.70f, h * 0.66f, w * 0.50f, h * 0.78f)
                    close()
                }
                drawPath(leftPage, color = Color.White)
                drawPath(rightPage, color = Color(0xFFFFFBEB))
                drawLine(ReadingColors.SkyBlue, Offset(w * 0.22f, h * 0.44f), Offset(w * 0.42f, h * 0.44f), w * 0.07f, StrokeCap.Round)
                drawLine(ReadingColors.CoralOrange, Offset(w * 0.58f, h * 0.44f), Offset(w * 0.78f, h * 0.44f), w * 0.07f, StrokeCap.Round)
                drawLine(ReadingColors.MeadowGreen, Offset(w * 0.22f, h * 0.58f), Offset(w * 0.40f, h * 0.58f), w * 0.07f, StrokeCap.Round)
            }
        }
        ReadingLessonTab.ASSEMBLE -> {
            // قطعتا بازل متعشقتان بارزتان بلمعة وظل
            Canvas(modifier = animMod) {
                val w = size.width
                val h = size.height
                // قطعة يسرى خضراء/ذهبية بارزة
                drawRoundRect(
                    color = Color(0xFF0F172A).copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.08f, h * 0.36f),
                    size = Size(w * 0.42f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        if (isSelected) listOf(Color(0xFFFEF08A), ReadingColors.SunYellow)
                        else listOf(Color(0xFF4ADE80), ReadingColors.MeadowGreen)
                    ),
                    topLeft = Offset(w * 0.08f, h * 0.30f),
                    size = Size(w * 0.42f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                // قطعة يمنى متعشقة بعمق ولون تبايني مبهج
                drawRoundRect(
                    color = Color(0xFF0F172A).copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.52f, h * 0.24f),
                    size = Size(w * 0.40f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        if (isSelected) listOf(Color.White, Color(0xFFE0F2FE))
                        else listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                    ),
                    topLeft = Offset(w * 0.52f, h * 0.18f),
                    size = Size(w * 0.40f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                // لسان التعشيق الدائري البارز بلمعة
                drawCircle(
                    color = if (isSelected) ReadingColors.SunYellow else Color(0xFF4ADE80),
                    radius = w * 0.115f,
                    center = Offset(w * 0.51f, h * 0.52f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f),
                    radius = w * 0.045f,
                    center = Offset(w * 0.20f, h * 0.40f)
                )
            }
        }
        ReadingLessonTab.BEACH -> {
            Canvas(modifier = animMod) {
                val w = size.width
                val h = size.height
                // شمس دافئة في الزاوية
                drawCircle(
                    color = if (isSelected) ReadingColors.SunYellow else Color(0xFFF59E0B),
                    radius = w * 0.19f,
                    center = Offset(w * 0.28f, h * 0.28f)
                )
                // موجة بحر زرقاء لطيفة
                val wavePath = Path().apply {
                    moveTo(w * 0.08f, h * 0.60f)
                    quadraticTo(w * 0.34f, h * 0.44f, w * 0.54f, h * 0.58f)
                    quadraticTo(w * 0.74f, h * 0.72f, w * 0.92f, h * 0.54f)
                    lineTo(w * 0.92f, h * 0.76f)
                    lineTo(w * 0.08f, h * 0.76f)
                    close()
                }
                drawPath(
                    path = wavePath,
                    color = if (isSelected) Color(0xFFBAE6FD) else Color(0xFF0EA5E9)
                )
                // كثيب رمل ذهبي في الأسفل
                drawRoundRect(
                    color = if (isSelected) Color(0xFFFDE68A) else Color(0xFFF59E0B),
                    topLeft = Offset(w * 0.08f, h * 0.70f),
                    size = Size(w * 0.84f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
                )
            }
        }
        ReadingLessonTab.MATCH -> {
            Canvas(modifier = animMod) {
                val w = size.width
                val h = size.height
                // خط توصيل منحني ناعم بين نقطتين بارزتين
                val linkPath = Path().apply {
                    moveTo(w * 0.24f, h * 0.30f)
                    cubicTo(w * 0.52f, h * 0.30f, w * 0.48f, h * 0.70f, w * 0.76f, h * 0.70f)
                }
                drawPath(
                    path = linkPath,
                    color = if (isSelected) ReadingColors.SunYellow else tint,
                    style = Stroke(width = w * 0.13f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = if (isSelected) Color.White else Color(0xFF38BDF8),
                    radius = w * 0.18f,
                    center = Offset(w * 0.24f, h * 0.30f)
                )
                drawCircle(
                    color = if (isSelected) ReadingColors.SunYellow else Color(0xFF22C55E),
                    radius = w * 0.18f,
                    center = Offset(w * 0.76f, h * 0.70f)
                )
            }
        }
        ReadingLessonTab.WRITE -> {
            PlayfulCrayonIcon(
                crayonColor = if (isSelected) ReadingColors.SunYellow else tint,
                modifier = animMod
            )
        }
        ReadingLessonTab.CHALLENGE -> {
            PlayfulStarIcon(filled = true, modifier = animMod)
        }
    }
}

/**
 * قاطرة ملونة متحركة البخار مرسومة على Canvas تتقدم "قطار المقاطع".
 */
@Composable
fun PlayfulTrainEngineCanvas(
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "train_steam")
    val puff by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "steam_puff"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // بخار أبيض متصاعد ناعم
        drawCircle(
            color = Color.White.copy(alpha = (1f - puff * 0.6f).coerceIn(0.2f, 0.95f)),
            radius = w * (0.07f + puff * 0.03f),
            center = Offset(w * (0.75f + puff * 0.06f), h * (0.19f - puff * 0.10f))
        )
        drawCircle(
            color = Color.White.copy(alpha = (0.8f - puff * 0.6f).coerceIn(0.15f, 0.8f)),
            radius = w * 0.06f,
            center = Offset(w * (0.85f + puff * 0.04f), h * (0.10f - puff * 0.05f))
        )

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(ReadingColors.CoralOrange, ReadingColors.CoralShadow)),
            topLeft = Offset(w * 0.66f, h * 0.22f),
            size = Size(w * 0.16f, h * 0.26f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFA78BFA), ReadingColors.BerryPurple, ReadingColors.BerryShadow)),
            topLeft = Offset(w * 0.14f, h * 0.20f),
            size = Size(w * 0.36f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFF7DD3FC))),
            topLeft = Offset(w * 0.20f, h * 0.28f),
            size = Size(w * 0.22f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFE57F), ReadingColors.SunYellow, Color(0xFFD97706))),
            topLeft = Offset(w * 0.44f, h * 0.42f),
            size = Size(w * 0.44f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        val nose = Path().apply {
            moveTo(w * 0.86f, h * 0.54f)
            lineTo(w * 0.96f, h * 0.74f)
            lineTo(w * 0.86f, h * 0.74f)
            close()
        }
        drawPath(nose, color = ReadingColors.CoralOrange)

        listOf(0.28f, 0.56f, 0.78f).forEach { cxFrac ->
            drawCircle(color = ReadingColors.InkDark, radius = h * 0.14f, center = Offset(w * cxFrac, h * 0.80f))
            drawCircle(color = Color.White, radius = h * 0.06f, center = Offset(w * cxFrac, h * 0.80f))
        }
    }
}

/**
 * رسوم فنية مجسّمة الإحساس ومتحركة لكل جزيرة درس مرسومة بالكامل بـ Compose Canvas
 * باستخدام منحنيات ناعمة وطبقات تظليل ولمعان وحركة حية مستمرة.
 */
@Composable
fun LessonMiniIllustrationCanvas(
    artType: LessonArtType,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "lesson_art_${artType.name}")

    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "art_phase"
    )
    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "art_sway"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "art_spin"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        when (artType) {
            // 1) طفل مبتسم متورد الخدين يرمش بلطف بخصلة شعر متمايلة ولمعة قصصية
            LessonArtType.DADA -> {
                val isBlinking = phase > 0.91f
                // ظل ناعم
                drawOval(
                    color = Color(0xFF0F172A).copy(alpha = 0.16f),
                    topLeft = Offset(w * 0.18f, h * 0.84f),
                    size = Size(w * 0.64f, h * 0.10f)
                )
                // أذنان لطيفان
                drawCircle(Color(0xFFF4B68A), w * 0.09f, Offset(w * 0.15f, h * 0.55f))
                drawCircle(Color(0xFFF4B68A), w * 0.09f, Offset(w * 0.85f, h * 0.55f))
                // وجه الطفل الدائري البارز
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF5E8), Color(0xFFFFDAB9), Color(0xFFF4B68A)),
                        center = Offset(w * 0.43f, h * 0.44f),
                        radius = w * 0.44f
                    ),
                    radius = w * 0.36f,
                    center = Offset(w * 0.50f, h * 0.55f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = w * 0.36f,
                    center = Offset(w * 0.50f, h * 0.55f),
                    style = Stroke(w * 0.024f)
                )
                // خصلة شعر متمايلة بلطف
                val curl = Path().apply {
                    moveTo(w * 0.47f, h * 0.21f)
                    cubicTo(
                        w * (0.35f + sway * 0.045f), h * 0.04f,
                        w * (0.65f + sway * 0.045f), h * 0.05f,
                        w * 0.54f, h * 0.21f
                    )
                }
                drawPath(curl, color = Color(0xFF78350F), style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))

                // عينان ترمشان بحيوية وخدان ورديان
                listOf(0.38f, 0.62f).forEach { ex ->
                    if (isBlinking) {
                        val blinkArc = Path().apply {
                            moveTo(w * (ex - 0.06f), h * 0.50f)
                            quadraticBezierTo(w * ex, h * 0.44f, w * (ex + 0.06f), h * 0.50f)
                        }
                        drawPath(blinkArc, color = ReadingColors.InkDark, style = Stroke(w * 0.048f, cap = StrokeCap.Round))
                    } else {
                        drawCircle(color = ReadingColors.InkDark, radius = w * 0.058f, center = Offset(w * ex, h * 0.49f))
                        drawCircle(color = Color.White, radius = w * 0.022f, center = Offset(w * (ex - 0.016f), h * 0.47f))
                    }
                }
                drawOval(
                    color = ReadingColors.CandyPink.copy(alpha = 0.44f),
                    topLeft = Offset(w * 0.20f, h * 0.55f),
                    size = Size(w * 0.14f, h * 0.09f)
                )
                drawOval(
                    color = ReadingColors.CandyPink.copy(alpha = 0.44f),
                    topLeft = Offset(w * 0.66f, h * 0.55f),
                    size = Size(w * 0.14f, h * 0.09f)
                )
                val smile = Path().apply {
                    moveTo(w * 0.37f, h * 0.64f)
                    quadraticBezierTo(w * 0.50f, h * 0.79f, w * 0.63f, h * 0.64f)
                }
                drawPath(smile, color = ReadingColors.CoralOrange, style = Stroke(width = w * 0.065f, cap = StrokeCap.Round))
            }

            // 2) بيت ثلاثي الطبقات بدخان متحرك متصاعد من المدخنة ونافذة مضيئة
            LessonArtType.DAR -> {
                // مدخنة البيت ودخان متحرك متصاعد
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F))),
                    topLeft = Offset(w * 0.65f, h * 0.16f),
                    size = Size(w * 0.13f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                val smokeY1 = h * (0.14f - phase * 0.10f)
                val smokeY2 = h * (0.10f - ((phase + 0.5f) % 1f) * 0.10f)
                drawCircle(
                    color = Color.White.copy(alpha = (1f - phase) * 0.85f),
                    radius = w * (0.06f + phase * 0.04f),
                    center = Offset(w * (0.72f + sway * 0.04f), smokeY1)
                )
                drawCircle(
                    color = Color.White.copy(alpha = (1f - ((phase + 0.5f) % 1f)) * 0.75f),
                    radius = w * 0.055f,
                    center = Offset(w * (0.76f - sway * 0.03f), smokeY2)
                )

                // جدار جانبي مظلل (الطبقة الثانية لإعطاء العمق)
                val sideWall = Path().apply {
                    moveTo(w * 0.72f, h * 0.45f)
                    lineTo(w * 0.86f, h * 0.49f)
                    lineTo(w * 0.86f, h * 0.86f)
                    lineTo(w * 0.72f, h * 0.88f)
                    close()
                }
                drawPath(sideWall, brush = Brush.verticalGradient(listOf(Color(0xFFFDE68A), Color(0xFFD97706))))

                // الواجهة الأمامية الدافئة
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFEF3C7))),
                    topLeft = Offset(w * 0.16f, h * 0.44f),
                    size = Size(w * 0.58f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )

                // السقف المنحني ذو الطبقتين
                val roof = Path().apply {
                    moveTo(w * 0.08f, h * 0.48f)
                    quadraticBezierTo(w * 0.45f, h * 0.12f, w * 0.50f, h * 0.14f)
                    quadraticBezierTo(w * 0.68f, h * 0.24f, w * 0.90f, h * 0.49f)
                    close()
                }
                drawPath(
                    roof,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFF9A76), ReadingColors.CoralOrange, Color(0xFFB91C1C)),
                        start = Offset(w * 0.1f, h * 0.15f),
                        end = Offset(w * 0.9f, h * 0.50f)
                    )
                )

                // باب مقوّس ونافذة متوهجة
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E))),
                    topLeft = Offset(w * 0.38f, h * 0.60f),
                    size = Size(w * 0.17f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFF7B2), Color(0xFF38BDF8))),
                    radius = w * 0.075f,
                    center = Offset(w * 0.27f, h * 0.61f)
                )
            }

            // 3) بيتان متجاوران (دور) بعمق لوني وشجرة صغيرة متمايلة
            LessonArtType.DOOR -> {
                val houseConfigs = listOf(
                    Triple(0.06f, Color(0xFFFF7A59), Color(0xFFB91C1C)),
                    Triple(0.48f, Color(0xFFA78BFA), Color(0xFF5B21B6))
                )
                houseConfigs.forEach { (startX, topRoof, botRoof) ->
                    val r = Path().apply {
                        moveTo(w * startX, h * 0.50f)
                        quadraticBezierTo(w * (startX + 0.22f), h * 0.18f, w * (startX + 0.44f), h * 0.50f)
                        close()
                    }
                    drawPath(r, brush = Brush.verticalGradient(listOf(topRoof, botRoof)))
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFEF3C7))),
                        topLeft = Offset(w * (startX + 0.05f), h * 0.48f),
                        size = Size(w * 0.34f, h * 0.36f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                    )
                    drawRoundRect(
                        color = ReadingColors.SunYellow,
                        topLeft = Offset(w * (startX + 0.16f), h * 0.61f),
                        size = Size(w * 0.12f, h * 0.23f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                    )
                }
                // شجرة صغيرة متمايلة بين البيتين
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF86EFAC), ReadingColors.MeadowGreen)),
                    radius = w * 0.10f,
                    center = Offset(w * (0.48f + sway * 0.02f), h * 0.72f)
                )
            }

            // 4) باب خشبي مزخرف بمقبض ذهبي لامع متوهج
            LessonArtType.BABA -> {
                // إطار القوس الخارجي الذهبي
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFB45309))),
                    topLeft = Offset(w * 0.18f, h * 0.10f),
                    size = Size(w * 0.64f, h * 0.80f),
                    cornerRadius = CornerRadius(w * 0.32f, w * 0.32f)
                )
                // جسم الباب الخشبي المزخرف
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E), Color(0xFF78350F))),
                    topLeft = Offset(w * 0.25f, h * 0.17f),
                    size = Size(w * 0.50f, h * 0.73f),
                    cornerRadius = CornerRadius(w * 0.25f, w * 0.25f)
                )
                // زخرفة قوس داخلي محفور
                drawRoundRect(
                    color = Color(0xFFFDE68A).copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.32f, h * 0.25f),
                    size = Size(w * 0.36f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = Stroke(width = w * 0.025f)
                )
                // مقبض ذهبي لامع مع وميض حي
                val knobCenter = Offset(w * 0.62f, h * 0.58f)
                drawCircle(
                    color = Color(0xFFFFF3A1).copy(alpha = 0.35f + 0.25f * ((sway + 1f) * 0.5f)),
                    radius = w * 0.105f,
                    center = knobCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, ReadingColors.SunYellow, Color(0xFFB45309))),
                    radius = w * 0.062f,
                    center = knobCenter
                )
            }

            // 5) زهرة مبهجة متعددة الطبقات متمايلة برقة
            LessonArtType.MAMA -> {
                val petalColors = listOf(
                    ReadingColors.CandyPink,
                    ReadingColors.CoralOrange,
                    ReadingColors.SunYellow,
                    ReadingColors.BerryPurple,
                    ReadingColors.SkyBlue,
                    ReadingColors.MeadowGreen
                )
                drawLine(
                    color = ReadingColors.MeadowShadow,
                    start = Offset(w * 0.50f, h * 0.64f),
                    end = Offset(w * 0.50f, h * 0.92f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round
                )
                rotate(degrees = sway * 6f, pivot = Offset(w * 0.50f, h * 0.44f)) {
                    for (i in 0 until 6) {
                        val angle = i * PI / 3.0
                        val px = w * 0.50f + (w * 0.23f * cos(angle)).toFloat()
                        val py = h * 0.44f + (h * 0.23f * sin(angle)).toFloat()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.55f), petalColors[i]),
                                center = Offset(px - w * 0.04f, py - h * 0.04f),
                                radius = w * 0.18f
                            ),
                            radius = w * 0.155f,
                            center = Offset(px, py)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFF7B2), ReadingColors.SunYellow, Color(0xFFD97706))),
                        radius = w * 0.15f,
                        center = Offset(w * 0.50f, h * 0.44f)
                    )
                }
            }

            // 6) شمس/مصباح متوهج بأشعة دوّارة وهالة إشعاعية
            LessonArtType.NOOR -> {
                val center = Offset(w * 0.50f, h * 0.50f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF7B2).copy(alpha = 0.72f), Color(0xFFFFC83D).copy(alpha = 0.25f), Color.Transparent),
                        center = center,
                        radius = w * 0.50f
                    ),
                    radius = w * 0.50f,
                    center = center
                )
                rotate(degrees = spin, pivot = center) {
                    for (i in 0 until 10) {
                        val angle = i * (2.0 * PI / 10.0)
                        val sx = center.x + (w * 0.28f * cos(angle)).toFloat()
                        val sy = center.y + (h * 0.28f * sin(angle)).toFloat()
                        val ex = center.x + (w * 0.45f * cos(angle)).toFloat()
                        val ey = center.y + (h * 0.45f * sin(angle)).toFloat()
                        drawLine(
                            brush = Brush.linearGradient(listOf(Color(0xFFFFF3A1), ReadingColors.CoralOrange)),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = w * 0.07f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFD97706)),
                        center = Offset(center.x - w * 0.06f, center.y - h * 0.06f),
                        radius = w * 0.30f
                    ),
                    radius = w * 0.25f,
                    center = center
                )
            }

            // 7) بوق ذهبي لامع بنوتات موسيقية عائمة ومتحركة
            LessonArtType.BOOQ -> {
                val horn = Path().apply {
                    moveTo(w * 0.10f, h * 0.56f)
                    cubicTo(w * 0.36f, h * 0.50f, w * 0.58f, h * 0.40f, w * 0.80f, h * 0.20f)
                    lineTo(w * 0.88f, h * 0.76f)
                    cubicTo(w * 0.64f, h * 0.60f, w * 0.40f, h * 0.58f, w * 0.12f, h * 0.64f)
                    close()
                }
                drawPath(
                    horn,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFF7B2), ReadingColors.SunYellow, Color(0xFFD97706), Color(0xFF92400E)),
                        start = Offset(w * 0.15f, h * 0.25f),
                        end = Offset(w * 0.85f, h * 0.75f)
                    )
                )
                // فوهة البوق المجسّمة
                drawOval(
                    brush = Brush.radialGradient(listOf(Color(0xFF78350F), Color(0xFFB45309))),
                    topLeft = Offset(w * 0.76f, h * 0.24f),
                    size = Size(w * 0.14f, h * 0.48f)
                )
                // نوتتان موسيقيتان عائمتان للأعلى
                val note1Y = h * (0.32f - phase * 0.18f)
                val note2Y = h * (0.28f - ((phase + 0.5f) % 1f) * 0.18f)
                val alpha1 = (1f - phase).coerceIn(0.2f, 1f)
                val alpha2 = (1f - ((phase + 0.5f) % 1f)).coerceIn(0.2f, 1f)

                drawCircle(ReadingColors.CoralOrange.copy(alpha = alpha1), w * 0.055f, Offset(w * 0.36f, note1Y))
                drawLine(ReadingColors.CoralOrange.copy(alpha = alpha1), Offset(w * 0.41f, note1Y), Offset(w * 0.41f, note1Y - h * 0.14f), w * 0.035f, cap = StrokeCap.Round)

                drawCircle(ReadingColors.SkyBlue.copy(alpha = alpha2), w * 0.05f, Offset(w * 0.54f, note2Y))
                drawLine(ReadingColors.SkyBlue.copy(alpha = alpha2), Offset(w * 0.59f, note2Y), Offset(w * 0.59f, note2Y - h * 0.13f), w * 0.035f, cap = StrokeCap.Round)
            }

            // 8) وزّة لطيفة تطفو بحركة ناعمة على أمواج منحنية
            LessonArtType.WAZ -> {
                val bobY = sway * h * 0.035f
                // أمواج منحنية متحركة
                val wave1 = Path().apply {
                    moveTo(w * 0.06f, h * 0.78f)
                    cubicTo(w * 0.28f, h * (0.68f + sway * 0.03f), w * 0.54f, h * (0.86f - sway * 0.03f), w * 0.94f, h * 0.75f)
                }
                drawPath(wave1, color = Color(0xFF7DD3FC), style = Stroke(width = w * 0.085f, cap = StrokeCap.Round))

                // جسم الوزة الأبيض اللامع
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFF1F5F9), Color(0xFFCBD5E1)),
                        center = Offset(w * 0.42f, h * 0.54f + bobY),
                        radius = w * 0.34f
                    ),
                    topLeft = Offset(w * 0.18f, h * 0.45f + bobY),
                    size = Size(w * 0.54f, h * 0.32f)
                )
                // عنق ورأس الوزة
                val neck = Path().apply {
                    moveTo(w * 0.56f, h * 0.52f + bobY)
                    quadraticBezierTo(w * 0.64f, h * 0.40f + bobY, w * 0.66f, h * 0.34f + bobY)
                }
                drawPath(neck, color = Color.White, style = Stroke(width = w * 0.15f, cap = StrokeCap.Round))
                drawCircle(color = Color.White, radius = w * 0.145f, center = Offset(w * 0.66f, h * 0.33f + bobY))
                val beak = Path().apply {
                    moveTo(w * 0.77f, h * 0.30f + bobY)
                    lineTo(w * 0.94f, h * 0.37f + bobY)
                    lineTo(w * 0.77f, h * 0.41f + bobY)
                    close()
                }
                drawPath(beak, brush = Brush.linearGradient(listOf(ReadingColors.SunYellow, ReadingColors.CoralOrange)))
                drawCircle(ReadingColors.InkDark, w * 0.036f, Offset(w * 0.70f, h * 0.30f + bobY))
                val wing = Path().apply {
                    moveTo(w * 0.30f, h * 0.56f + bobY)
                    cubicTo(w * 0.42f, h * 0.70f + bobY, w * 0.54f, h * 0.68f + bobY, w * 0.60f, h * 0.57f + bobY)
                }
                drawPath(wing, color = Color(0xFF94A3B8).copy(alpha = 0.7f), style = Stroke(width = w * 0.05f, cap = StrokeCap.Round))
            }

            // رسوم المستوى الثاني والثالث المخصّصة لكل درس بدقة 100%
            LessonArtType.TANWEEN_BOOK,
            LessonArtType.SHADDA_QUILL,
            LessonArtType.SUN_AND_MOON,
            LessonArtType.ARABIC_TAA_BOARD,
            LessonArtType.SENTENCE_TRAIN,
            LessonArtType.STORY_BOOK_PALM,
            LessonArtType.HAMZA_FOUNTAIN_PEN,
            LessonArtType.PUNCTUATION_BOOK,
            LessonArtType.SPEECH_WAVES_DAD_ZA,
            LessonArtType.IRAQ_PALM_DATES,
            LessonArtType.BAGHDAD_HERITAGE_GATE -> {
                drawLevel2And3LessonArt(
                    artType = artType,
                    phase = phase,
                    sway = sway,
                    spin = spin
                )
            }
        }
    }
}

/**
 * طبقة احتفال مبهجة: بالونات صغيرة ملونة تتصاعد مع شرارات ونجوم ذهبية متناثرة.
 */
@Composable
fun KidsCelebrationCanvas(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val infinite = rememberInfiniteTransition(label = "kids_celebration")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "celebration_phase"
    )

    val colors = remember {
        listOf(
            ReadingColors.SunYellow,
            ReadingColors.CoralOrange,
            ReadingColors.MeadowGreen,
            ReadingColors.BerryPurple,
            ReadingColors.CandyPink,
            ReadingColors.SkyBlue
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        for (i in 0 until 7) {
            val baseX = w * (0.12f + i * 0.125f)
            val sway = sin((progress * 2f * PI + i).toDouble()).toFloat() * 18f
            val localP = (progress + i * 0.14f) % 1f
            val y = h * (1.08f - localP * 1.25f)
            val alpha = (1f - localP).coerceIn(0.15f, 0.92f)
            val balloonColor = colors[i % colors.size].copy(alpha = alpha)

            drawOval(
                color = balloonColor,
                topLeft = Offset(baseX + sway - 16f, y - 22f),
                size = Size(32f, 40f)
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.55f),
                radius = 5f,
                center = Offset(baseX + sway - 5f, y - 10f)
            )
            drawLine(
                color = Color(0xFF64748B).copy(alpha = alpha * 0.5f),
                start = Offset(baseX + sway, y + 18f),
                end = Offset(baseX + sway + 4f, y + 44f),
                strokeWidth = 2.5f
            )
        }

        for (j in 0 until 14) {
            val angle = (j * 2.0 * PI / 14.0) + progress * 1.8
            val dist = (0.15f + (progress * 0.72f + j * 0.07f) % 0.65f) * size.minDimension * 0.55f
            val sx = w * 0.5f + (cos(angle) * dist).toFloat()
            val sy = h * 0.44f + (sin(angle) * dist).toFloat()
            val starSize = 9f + (j % 3) * 4f
            if (j % 2 == 0) {
                drawCurvedStar(
                    center = Offset(sx, sy),
                    outerRadius = starSize,
                    innerRadius = starSize * 0.48f,
                    filled = true
                )
            } else {
                drawCircle(
                    color = colors[j % colors.size].copy(alpha = 0.85f),
                    radius = starSize * 0.55f,
                    center = Offset(sx, sy)
                )
            }
        }
    }
}

/**
 * غلاف دخول متتابع نابض ومرح لبطاقات الحروف والمقاطع عند فتح المحطة أو الدرس.
 */
@Composable
fun StaggeredSpringEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    delayPerItemMs: Long = 55L,
    content: @Composable () -> Unit
) {
    val progress = remember(index) { Animatable(0f) }

    LaunchedEffect(index) {
        delay((index.coerceIn(0, 12) * delayPerItemMs))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            val s = 0.78f + p * 0.22f
            scaleX = s
            scaleY = s
            translationY = (1f - p) * 24f
        }
    ) {
        content()
    }
}

/**
 * انفجار نجوم ولمعان احتفالي موضعي خفيف حول قطع البازل المتعشّقة لحظة نجاح الدمج.
 */
@Composable
fun PuzzleCelebrationBurstCanvas(
    burstTrigger: Int,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0f) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            anim.snapTo(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
    }

    val p = anim.value
    if (burstTrigger <= 0 || p <= 0.005f || p >= 0.995f) return

    val particleColors = remember {
        listOf(
            ReadingColors.SunYellow,
            ReadingColors.CoralOrange,
            ReadingColors.SkyBlue,
            ReadingColors.MeadowGreen,
            ReadingColors.CandyPink,
            ReadingColors.BerryPurple
        )
    }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val maxDist = size.minDimension * 0.56f
        val fade = (1f - ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)).coerceIn(0f, 1f)

        // حلقة توهج ذهبية تتوسع بهدوء
        drawCircle(
            color = ReadingColors.SunYellow.copy(alpha = fade * 0.42f),
            radius = maxDist * (0.28f + p * 0.74f),
            center = Offset(cx, cy),
            style = Stroke(width = (8f * (1f - p * 0.65f)).coerceAtLeast(1.5f))
        )

        val count = 12
        for (i in 0 until count) {
            val angle = (i * 2.0 * PI / count) + p * 0.45
            val dist = maxDist * (0.18f + p * (0.72f + (i % 3) * 0.10f))
            val px = cx + (cos(angle) * dist).toFloat()
            val py = cy + (sin(angle) * dist).toFloat()
            val starR = (7f + (i % 3) * 3f) * (0.65f + (1f - p) * 0.55f)

            if (i % 2 == 0) {
                drawCurvedStar(
                    center = Offset(px, py),
                    outerRadius = starR,
                    innerRadius = starR * 0.46f,
                    filled = true
                )
            } else {
                drawCircle(
                    color = particleColors[i % particleColors.size].copy(alpha = fade * 0.92f),
                    radius = starR * 0.55f,
                    center = Offset(px, py)
                )
            }
        }
    }
}

/**
 * حاجز أمان علوي ثابت يحمي شريط الحالة ومنطقة النوتش/الكاميرا (Status Bar + Display Cutout)
 * مع هامش علوي لطيف، ويوضع دائماً خارج الحاويات القابلة للتمرير لمنع اختفاء أي عنوان أو محتوى خلف الساعة والبطارية.
 */
@Composable
fun OasisStatusBarSafeShield(
    backgroundColor: Color,
    extraBuffer: Dp = 6.dp
) {
    val safeTopInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(safeTopInsets)
        )
        if (extraBuffer > 0.dp) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(extraBuffer)
            )
        }
    }
}


