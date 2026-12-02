package com.example.englishoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PipoMood {
    IDLE,
    SPEAKING,
    CELEBRATING
}

/**
 * شخصية المرشد «بِيبو — Pipo»: ببغاء مستكشف 3D عالي الدقة ومحبّب جداً للأطفال،
 * بريش فيروزي وأصفر ومرجاني بتدرّجات ضوئية ناعمة، عيون لامعة معبّرة، نظارة طيّار فوق رأسه،
 * جناحين لطيفين وحركة طفو ناعمة عبر infiniteTransition.
 */
@Composable
fun PipoParrot3D(
    mood: PipoMood = PipoMood.IDLE,
    isDarkMode: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 116.dp
) {
    val infinite = rememberInfiniteTransition(label = "pipo_parrot_3d")
    val floatY by infinite.animateFloat(
        initialValue = -3.4f,
        targetValue = 3.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pipo_float_y"
    )
    val wingFlap by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mood == PipoMood.SPEAKING) 460 else 1500,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pipo_wing_flap"
    )
    val tilt by infinite.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pipo_tilt"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = floatY.dp.toPx()
                rotationZ = tilt
            }
            .semantics {
                contentDescription = "شخصية بِيبو الببغاء المستكشف لتعلّم الإنكليزية"
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f

        // ظل ناعم عائم أسفل بِيبو
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF1A1048).copy(alpha = if (isDarkMode) 0.40f else 0.20f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.92f),
                radius = w * 0.34f
            ),
            topLeft = Offset(cx - w * 0.28f, h * 0.87f),
            size = Size(w * 0.56f, h * 0.10f)
        )

        // ريش الذيل السفلي (مرجاني وفيروزي)
        val tailPath = Path().apply {
            moveTo(cx - w * 0.08f, h * 0.77f)
            cubicTo(cx - w * 0.14f, h * 0.88f, cx - w * 0.04f, h * 0.92f, cx, h * 0.88f)
            cubicTo(cx + w * 0.05f, h * 0.93f, cx + w * 0.15f, h * 0.87f, cx + w * 0.09f, h * 0.77f)
            close()
        }
        drawPath(
            path = tailPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF6B6B), Color(0xFFD63E4A))
            )
        )

        // قدمان صغيرتان ذهبيتان لطيفان
        drawRoundRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(cx - w * 0.14f, h * 0.78f),
            size = Size(w * 0.10f, h * 0.075f),
            cornerRadius = CornerRadius(w * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(cx + w * 0.04f, h * 0.78f),
            size = Size(w * 0.10f, h * 0.075f),
            cornerRadius = CornerRadius(w * 0.04f)
        )

        // الجناح الأيسر المتحرك (فيروزي مع أطراف مرجانية وصفراء)
        val flapAngle = wingFlap * if (mood == PipoMood.SPEAKING) 14f else 7f
        rotate(degrees = -12f - flapAngle, pivot = Offset(cx - w * 0.22f, h * 0.55f)) {
            val leftWing = Path().apply {
                moveTo(cx - w * 0.20f, h * 0.48f)
                cubicTo(cx - w * 0.46f, h * 0.50f, cx - w * 0.44f, h * 0.76f, cx - w * 0.21f, h * 0.73f)
                close()
            }
            drawPath(
                path = leftWing,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2EE6D6), Color(0xFF14B8A6), Color(0xFF0E7490)),
                    start = Offset(cx - w * 0.44f, h * 0.48f),
                    end = Offset(cx - w * 0.18f, h * 0.75f)
                )
            )
            // لمسة ريشة صفراء ومرجانية على طرف الجناح
            drawOval(
                color = Color(0xFFFFD166).copy(alpha = 0.85f),
                topLeft = Offset(cx - w * 0.39f, h * 0.57f),
                size = Size(w * 0.12f, h * 0.08f)
            )
        }

        // الجناح الأيمن المتحرك
        rotate(degrees = 12f + flapAngle, pivot = Offset(cx + w * 0.22f, h * 0.55f)) {
            val rightWing = Path().apply {
                moveTo(cx + w * 0.20f, h * 0.48f)
                cubicTo(cx + w * 0.46f, h * 0.50f, cx + w * 0.44f, h * 0.76f, cx + w * 0.21f, h * 0.73f)
                close()
            }
            drawPath(
                path = rightWing,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2EE6D6), Color(0xFF14B8A6), Color(0xFF0E7490)),
                    start = Offset(cx + w * 0.44f, h * 0.48f),
                    end = Offset(cx + w * 0.18f, h * 0.75f)
                )
            )
            drawOval(
                color = Color(0xFFFF6B6B).copy(alpha = 0.85f),
                topLeft = Offset(cx + w * 0.27f, h * 0.57f),
                size = Size(w * 0.12f, h * 0.08f)
            )
        }

        // تاج ريش الرأس المرح (ثلاث ريشات مرجانية وصفراء وفيروزية)
        val crestCoral = Path().apply {
            moveTo(cx - w * 0.03f, h * 0.20f)
            cubicTo(cx - w * 0.16f, h * 0.05f, cx - w * 0.02f, h * 0.02f, cx + w * 0.02f, h * 0.17f)
            close()
        }
        drawPath(
            path = crestCoral,
            brush = Brush.verticalGradient(listOf(Color(0xFFFF8585), Color(0xFFFF4D6D)))
        )
        val crestGold = Path().apply {
            moveTo(cx + w * 0.01f, h * 0.18f)
            cubicTo(cx + w * 0.02f, h * 0.03f, cx + w * 0.16f, h * 0.06f, cx + w * 0.08f, h * 0.19f)
            close()
        }
        drawPath(
            path = crestGold,
            brush = Brush.verticalGradient(listOf(Color(0xFFFFEE99), Color(0xFFF59E0B)))
        )

        // الجسم الدائري الـ 3D الناعم (ريش فيروزي لامع)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF5CEEE1),
                    Color(0xFF20C5B7),
                    Color(0xFF0D9488),
                    Color(0xFF0A6968)
                ),
                center = Offset(cx - w * 0.08f, h * 0.42f),
                radius = w * 0.44f
            ),
            topLeft = Offset(cx - w * 0.29f, h * 0.23f),
            size = Size(w * 0.58f, h * 0.58f)
        )

        // بطن بِيبو الأصفر الذهبي الدافئ 3D
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF7C2),
                    Color(0xFFFFD166),
                    Color(0xFFF59E0B)
                ),
                center = Offset(cx - w * 0.04f, h * 0.58f),
                radius = w * 0.26f
            ),
            topLeft = Offset(cx - w * 0.19f, h * 0.51f),
            size = Size(w * 0.38f, h * 0.28f)
        )

        // قناع الوجه الكريمي اللطيف حول العينين
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F5FF)),
                center = Offset(cx, h * 0.41f),
                radius = w * 0.26f
            ),
            topLeft = Offset(cx - w * 0.23f, h * 0.31f),
            size = Size(w * 0.46f, h * 0.22f)
        )

        // خدان ورديان ناعمان
        drawOval(
            color = Color(0xFFFF758F).copy(alpha = 0.42f),
            topLeft = Offset(cx - w * 0.22f, h * 0.44f),
            size = Size(w * 0.09f, h * 0.055f)
        )
        drawOval(
            color = Color(0xFFFF758F).copy(alpha = 0.42f),
            topLeft = Offset(cx + w * 0.13f, h * 0.44f),
            size = Size(w * 0.09f, h * 0.055f)
        )

        // العينان الكبيرتان اللامعتان المعبّرتان
        val eyeY = h * 0.405f
        val leftEyeX = cx - w * 0.105f
        val rightEyeX = cx + w * 0.105f
        val eyeR = w * 0.072f
        listOf(leftEyeX, rightEyeX).forEach { ex ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF312E81), Color(0xFF0F172A)),
                    center = Offset(ex, eyeY),
                    radius = eyeR
                ),
                radius = eyeR,
                center = Offset(ex, eyeY)
            )
            // بؤبؤ ولمعتان زجاجيتان
            drawCircle(
                color = Color.White,
                radius = eyeR * 0.36f,
                center = Offset(ex - eyeR * 0.28f, eyeY - eyeR * 0.28f)
            )
            drawCircle(
                color = Color(0xFFCCFBF1),
                radius = eyeR * 0.18f,
                center = Offset(ex + eyeR * 0.26f, eyeY + eyeR * 0.24f)
            )
        }

        // المنقار المقوّس الـ 3D المبتسم (ذهبي-مرجاني)
        val upperBeak = Path().apply {
            moveTo(cx - w * 0.075f, h * 0.455f)
            cubicTo(cx - w * 0.02f, h * 0.415f, cx + w * 0.02f, h * 0.415f, cx + w * 0.075f, h * 0.455f)
            cubicTo(cx + w * 0.055f, h * 0.525f, cx - w * 0.055f, h * 0.525f, cx - w * 0.075f, h * 0.455f)
            close()
        }
        drawPath(
            path = upperBeak,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFE58F), Color(0xFFF59E0B), Color(0xFFEA580C))
            )
        )
        // فتحة الابتسامة المرحة عند التحدث
        val smileDrop = if (mood == PipoMood.SPEAKING) h * 0.032f else h * 0.016f
        val lowerBeak = Path().apply {
            moveTo(cx - w * 0.048f, h * 0.50f)
            cubicTo(cx, h * 0.52f + smileDrop, cx, h * 0.52f + smileDrop, cx + w * 0.048f, h * 0.50f)
            close()
        }
        drawPath(lowerBeak, color = Color(0xFFC2410C))

        // نظارة الطيّار الصغيرة فوق رأس بِيبو (حزام بني + إطارات نحاسية ذهبية + عدسات سماوية لامعة)
        val goggleY = h * 0.265f
        val goggleR = w * 0.082f
        val leftGX = cx - w * 0.105f
        val rightGX = cx + w * 0.105f

        // حزام النظارة
        drawLine(
            color = Color(0xFF78350F),
            start = Offset(cx - w * 0.26f, goggleY + h * 0.02f),
            end = Offset(cx + w * 0.26f, goggleY + h * 0.02f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        // جسر النظارة الوسطي
        drawLine(
            color = Color(0xFFF59E0B),
            start = Offset(leftGX + goggleR * 0.6f, goggleY),
            end = Offset(rightGX - goggleR * 0.6f, goggleY),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        listOf(leftGX, rightGX).forEach { gx ->
            // الإطار المعدني الذهبي الـ 3D
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFF59E0B), Color(0xFFB45309)),
                    start = Offset(gx - goggleR, goggleY - goggleR),
                    end = Offset(gx + goggleR, goggleY + goggleR)
                ),
                radius = goggleR,
                center = Offset(gx, goggleY)
            )
            // العدسة الزجاجية السماوية-الفيروزية
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0369A1)),
                    center = Offset(gx - goggleR * 0.25f, goggleY - goggleR * 0.25f),
                    radius = goggleR * 0.85f
                ),
                radius = goggleR * 0.72f,
                center = Offset(gx, goggleY)
            )
            // لمعة زجاجية قطرية داخل العدسة
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(gx - goggleR * 0.36f, goggleY - goggleR * 0.18f),
                end = Offset(gx - goggleR * 0.06f, goggleY - goggleR * 0.42f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // وشاح المستكشف الصغير حول العنق (مرجاني-ذهبي)
        val scarfPath = Path().apply {
            moveTo(cx - w * 0.17f, h * 0.515f)
            cubicTo(cx, h * 0.575f, cx, h * 0.575f, cx + w * 0.17f, h * 0.515f)
            cubicTo(cx + w * 0.15f, h * 0.56f, cx - w * 0.15f, h * 0.56f, cx - w * 0.17f, h * 0.515f)
            close()
        }
        drawPath(
            path = scarfPath,
            brush = Brush.horizontalGradient(listOf(Color(0xFFE11D48), Color(0xFFFF6B6B), Color(0xFFFFD166)))
        )
    }
}

/**
 * مكعب حرف إنكليزي ثلاثي الأبعاد حقيقي (LetterCube3D) بوجوه جانبية ولمعة علوية وظلّ ناعم،
 * مع ضبط اتجاه LTR صريح للحرف الإنكليزي.
 */
@Composable
fun LetterCube3D(
    letter: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    textColor: Color = Color.White
) {
    val topFaceColor = Color(
        red = (color.red + (1f - color.red) * 0.36f).coerceIn(0f, 1f),
        green = (color.green + (1f - color.green) * 0.36f).coerceIn(0f, 1f),
        blue = (color.blue + (1f - color.blue) * 0.36f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val sideFaceColor = Color(
        red = (color.red * 0.68f).coerceIn(0f, 1f),
        green = (color.green * 0.68f).coerceIn(0f, 1f),
        blue = (color.blue * 0.68f).coerceIn(0f, 1f),
        alpha = 1f
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val depth = w * 0.15f
                val frontLeft = w * 0.06f
                val frontTop = h * 0.18f
                val frontW = w * 0.78f
                val frontH = h * 0.74f
                val corner = w * 0.16f

                // ظل ناعم أسفل المكعب
                drawOval(
                    color = Color(0xFF150E3B).copy(alpha = 0.24f),
                    topLeft = Offset(frontLeft + w * 0.04f, frontTop + frontH - h * 0.04f),
                    size = Size(frontW + depth * 0.6f, h * 0.12f)
                )

                // الوجه العلوي المائل ثلاثي الأبعاد
                val topFace = Path().apply {
                    moveTo(frontLeft + corner * 0.5f, frontTop + 1f)
                    lineTo(frontLeft + depth + corner * 0.35f, frontTop - depth * 0.85f)
                    lineTo(frontLeft + frontW + depth - corner * 0.2f, frontTop - depth * 0.85f)
                    lineTo(frontLeft + frontW - corner * 0.15f, frontTop + 1f)
                    close()
                }
                drawPath(path = topFace, color = topFaceColor)

                // الوجه الجانبي الأيمن للعمق 3D
                val rightFace = Path().apply {
                    moveTo(frontLeft + frontW - 1f, frontTop + corner * 0.3f)
                    lineTo(frontLeft + frontW + depth - 1f, frontTop - depth * 0.65f)
                    lineTo(frontLeft + frontW + depth - 1f, frontTop + frontH - depth * 0.85f)
                    lineTo(frontLeft + frontW - 1f, frontTop + frontH - corner * 0.25f)
                    close()
                }
                drawPath(path = rightFace, color = sideFaceColor)

                // الوجه الأمامي اللامع
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(topFaceColor, color, sideFaceColor),
                        start = Offset(frontLeft, frontTop),
                        end = Offset(frontLeft + frontW, frontTop + frontH)
                    ),
                    topLeft = Offset(frontLeft, frontTop),
                    size = Size(frontW, frontH),
                    cornerRadius = CornerRadius(corner)
                )

                // لمعة زجاجية علوية رقيقة
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
                    ),
                    topLeft = Offset(frontLeft + w * 0.06f, frontTop + h * 0.04f),
                    size = Size(frontW - w * 0.12f, frontH * 0.34f),
                    cornerRadius = CornerRadius(corner * 0.7f)
                )

                // حافة مضيئة دقيقة
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.52f),
                    topLeft = Offset(frontLeft, frontTop),
                    size = Size(frontW, frontH),
                    cornerRadius = CornerRadius(corner),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Text(
                text = letter,
                fontFamily = EnglishDisplayFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.40f).sp,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.offset(x = -(size * 0.04f), y = size * 0.05f)
            )
        }
    }
}

/**
 * أيقونة 3D للمحطة 1: مكعبات A B C متراكمة بشكل هرمي مرح.
 */
@Composable
fun EnglishAbcCubesCluster3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val cubeSize = size * 0.46f
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.size(size)) {
            LetterCube3D(
                letter = "B",
                color = Color(0xFF20C5B7),
                size = cubeSize,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = size * 0.04f, y = -(size * 0.02f))
                    .graphicsLayer { rotationZ = -6f }
            )
            LetterCube3D(
                letter = "C",
                color = Color(0xFFFFD166),
                textColor = Color(0xFF422006),
                size = cubeSize,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = -(size * 0.03f), y = -(size * 0.03f))
                    .graphicsLayer { rotationZ = 7f }
            )
            LetterCube3D(
                letter = "A",
                color = Color(0xFFFF6B6B),
                size = cubeSize * 1.06f,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = size * 0.04f)
            )
        }
    }
}

/**
 * أيقونة 3D للمحطة 2: وحدة تحكّم ألعاب 3D مع بالون حرف طائر مضيء.
 */
@Composable
fun EnglishGamesArcade3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 82.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // خيط البالون الذهبي
        val stringPath = Path().apply {
            moveTo(w * 0.72f, h * 0.44f)
            cubicTo(w * 0.76f, h * 0.54f, w * 0.66f, h * 0.60f, w * 0.69f, h * 0.68f)
        }
        drawPath(
            stringPath,
            color = Color(0xFFFFD166).copy(alpha = 0.85f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // بالون 3D فيروزي طائر خلف وحدة التحكم
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFA7F3D0), Color(0xFF20C5B7), Color(0xFF0E7490)),
                center = Offset(w * 0.66f, h * 0.18f),
                radius = w * 0.24f
            ),
            topLeft = Offset(w * 0.54f, h * 0.06f),
            size = Size(w * 0.34f, h * 0.38f)
        )
        drawOval(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.60f, h * 0.12f),
            size = Size(w * 0.08f, h * 0.11f)
        )

        // ظل وحدة التحكم 3D
        drawOval(
            color = Color(0xFF150E3B).copy(alpha = 0.28f),
            topLeft = Offset(w * 0.12f, h * 0.82f),
            size = Size(w * 0.68f, h * 0.12f)
        )

        // جسم وحدة التحكم 3D (نيلي وذهبي)
        val padPath = Path().apply {
            moveTo(w * 0.24f, h * 0.42f)
            lineTo(w * 0.66f, h * 0.42f)
            cubicTo(w * 0.82f, h * 0.42f, w * 0.88f, h * 0.66f, w * 0.78f, h * 0.79f)
            cubicTo(w * 0.71f, h * 0.88f, w * 0.60f, h * 0.78f, w * 0.54f, h * 0.71f)
            lineTo(w * 0.36f, h * 0.71f)
            cubicTo(w * 0.30f, h * 0.78f, w * 0.19f, h * 0.88f, w * 0.12f, h * 0.79f)
            cubicTo(w * 0.02f, h * 0.66f, w * 0.08f, h * 0.42f, w * 0.24f, h * 0.42f)
            close()
        }
        drawPath(
            path = padPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFDFBFF), Color(0xFFE0DCFF), Color(0xFFB5A9F7))
            )
        )
        drawPath(
            path = padPath,
            color = Color.White.copy(alpha = 0.85f),
            style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
        )

        // أزرار الاتجاهات (+) على اليسار
        val dpadX = w * 0.28f
        val dpadY = h * 0.58f
        drawRoundRect(
            color = Color(0xFF3F2A9E),
            topLeft = Offset(dpadX - w * 0.08f, dpadY - h * 0.026f),
            size = Size(w * 0.16f, h * 0.052f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF3F2A9E),
            topLeft = Offset(dpadX - w * 0.026f, dpadY - h * 0.08f),
            size = Size(w * 0.052f, h * 0.16f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )

        // أزرار اللعب الملونة 3D على اليمين
        drawCircle(Color(0xFFFF6B6B), radius = w * 0.044f, center = Offset(w * 0.66f, h * 0.53f))
        drawCircle(Color(0xFF20C5B7), radius = w * 0.044f, center = Offset(w * 0.58f, h * 0.60f))
        drawCircle(Color(0xFFFFD166), radius = w * 0.044f, center = Offset(w * 0.72f, h * 0.62f))
        drawCircle(Color(0xFF6366F1), radius = w * 0.044f, center = Offset(w * 0.64f, h * 0.67f))
    }
}

/**
 * أيقونة 3D للمحطة 3: ألبوم كلمات مصوّر ثلاثي الأبعاد بصفحات مضيئة وعلامات تبويب ملوّنة.
 */
@Composable
fun EnglishWordsAlbum3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // ظل ناعم
        drawOval(
            color = Color(0xFF062C30).copy(alpha = 0.28f),
            topLeft = Offset(w * 0.14f, h * 0.82f),
            size = Size(w * 0.72f, h * 0.12f)
        )

        // علامات تبويب جانبية ملوّنة للألبوم
        drawRoundRect(
            color = Color(0xFFFFD166),
            topLeft = Offset(w * 0.76f, h * 0.24f),
            size = Size(w * 0.13f, h * 0.15f),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFFF6B6B),
            topLeft = Offset(w * 0.76f, h * 0.42f),
            size = Size(w * 0.13f, h * 0.15f),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF5EEAD4),
            topLeft = Offset(w * 0.76f, h * 0.60f),
            size = Size(w * 0.13f, h * 0.15f),
            cornerRadius = CornerRadius(4.dp.toPx())
        )

        // الغلاف الخلفي للألبوم
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF3F2A9E))),
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.68f, h * 0.66f),
            cornerRadius = CornerRadius(12.dp.toPx())
        )

        // الصفحات البيضاء الجانبية للسمك 3D
        drawRoundRect(
            color = Color(0xFFFFFDF7),
            topLeft = Offset(w * 0.18f, h * 0.15f),
            size = Size(w * 0.62f, h * 0.64f),
            cornerRadius = CornerRadius(10.dp.toPx())
        )

        // بطاقة صورة ملونة داخل الألبوم (شمس وجبال خضراء)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE))),
            topLeft = Offset(w * 0.26f, h * 0.23f),
            size = Size(w * 0.46f, h * 0.30f),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFFFD166),
            radius = w * 0.065f,
            center = Offset(w * 0.61f, h * 0.31f)
        )
        val hill = Path().apply {
            moveTo(w * 0.26f, h * 0.53f)
            lineTo(w * 0.42f, h * 0.37f)
            lineTo(w * 0.58f, h * 0.53f)
            close()
        }
        drawPath(hill, color = Color(0xFF20C5B7))

        // سطور نصية مصغّرة أسفل الصورة
        drawRoundRect(
            color = Color(0xFF3F2A9E).copy(alpha = 0.72f),
            topLeft = Offset(w * 0.28f, h * 0.60f),
            size = Size(w * 0.36f, h * 0.055f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF94A3B8).copy(alpha = 0.55f),
            topLeft = Offset(w * 0.28f, h * 0.68f),
            size = Size(w * 0.24f, h * 0.045f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
    }
}

/**
 * أيقونة 3D للمحطة 4: فقاعة محادثة مضيئة مع موجات صوتية 3D.
 */
@Composable
fun EnglishSpeakBubble3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // ظل ناعم
        drawOval(
            color = Color(0xFF4C0519).copy(alpha = 0.25f),
            topLeft = Offset(w * 0.16f, h * 0.82f),
            size = Size(w * 0.68f, h * 0.11f)
        )

        // فقاعة محادثة ثانوية ذهبية في الخلف
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFFFEE99), Color(0xFFFFD166))),
            topLeft = Offset(w * 0.40f, h * 0.12f),
            size = Size(w * 0.48f, h * 0.38f),
            cornerRadius = CornerRadius(14.dp.toPx())
        )

        // فقاعة المحادثة الرئيسية البيضاء-الزجاجية 3D
        val mainBubble = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = w * 0.10f,
                    top = h * 0.26f,
                    right = w * 0.76f,
                    bottom = h * 0.74f,
                    cornerRadius = CornerRadius(15.dp.toPx())
                )
            )
            moveTo(w * 0.26f, h * 0.72f)
            lineTo(w * 0.18f, h * 0.85f)
            lineTo(w * 0.40f, h * 0.73f)
            close()
        }
        drawPath(
            path = mainBubble,
            brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF3E8FF)))
        )
        drawPath(
            path = mainBubble,
            color = Color.White.copy(alpha = 0.88f),
            style = Stroke(width = 1.3.dp.toPx())
        )

        // أعمدة موجات صوتية حيّة داخل الفقاعة
        val barColors = listOf(Color(0xFFFF6B6B), Color(0xFF5A40CC), Color(0xFF20C5B7), Color(0xFFFFD166))
        val barHeights = listOf(0.16f, 0.28f, 0.22f, 0.14f)
        barHeights.forEachIndexed { idx, hFrac ->
            val bx = w * (0.24f + idx * 0.11f)
            val bh = h * hFrac
            drawRoundRect(
                color = barColors[idx],
                topLeft = Offset(bx, h * 0.50f - bh * 0.5f),
                size = Size(w * 0.065f, bh),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
    }
}

/**
 * وسام المستكشف 3D داخل ترويسة واحة الإنكليزية.
 */
@Composable
fun EnglishExplorerMedal3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.46f
        val r = w * 0.36f

        // شريطا الوسام السفليان
        val leftRibbon = Path().apply {
            moveTo(cx - r * 0.55f, cy + r * 0.55f)
            lineTo(cx - r * 0.75f, h * 0.96f)
            lineTo(cx - r * 0.10f, h * 0.84f)
            lineTo(cx - r * 0.05f, cy + r * 0.65f)
            close()
        }
        val rightRibbon = Path().apply {
            moveTo(cx + r * 0.55f, cy + r * 0.55f)
            lineTo(cx + r * 0.75f, h * 0.96f)
            lineTo(cx + r * 0.10f, h * 0.84f)
            lineTo(cx + r * 0.05f, cy + r * 0.65f)
            close()
        }
        drawPath(leftRibbon, color = Color(0xFFFF6B6B))
        drawPath(rightRibbon, color = Color(0xFF20C5B7))

        // قرص الوسام الذهبي 3D
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFFD166), Color(0xFFD97706)),
                center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                radius = r * 1.35f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF3F2A9E),
            radius = r * 0.68f,
            center = Offset(cx, cy)
        )
        // نجمة ذهبية صغيرة في قلب الوسام
        drawEnglishFivePointStar(
            center = Offset(cx, cy),
            radius = r * 0.44f,
            color = Color(0xFFFFD166)
        )
    }
}

/**
 * نجمة ذهبية 3D مرسومة بـ Canvas لعداد نجوم واحة الإنكليزية.
 */
@Composable
fun EnglishGoldenStar3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val r = this.size.minDimension * 0.46f
        val path = Path()
        val inner = r * 0.46f
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else inner
            val angle = (-90.0 + i * 36.0) * (PI / 180.0)
            val x = c.x + cos(angle).toFloat() * rad
            val y = c.y + sin(angle).toFloat() * rad
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFFD166), Color(0xFFD97706)),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                radius = r * 1.3f
            )
        )
    }
}

/**
 * زر الرجوع الدائري الزجاجي الـ 3D المرسوم بـ Canvas (48.dp هدف لمس آمن).
 */
@Composable
fun EnglishBack3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagValue: String = "english_oasis_back_btn"
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color(0xFF20C5B7).copy(alpha = 0.20f)
                    )
                )
            )
            .border(1.2.dp, Color(0xFFFFD166).copy(alpha = 0.65f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "رجوع" }
            .testTag(testTagValue),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            // سهم للخلف في واجهة RTL (يشير لليمين)
            val arrow = Path().apply {
                moveTo(w * 0.42f, h * 0.22f)
                lineTo(w * 0.74f, h * 0.50f)
                lineTo(w * 0.42f, h * 0.78f)
            }
            drawLine(
                color = Color(0xFFFFFBEB),
                start = Offset(w * 0.22f, h * 0.50f),
                end = Offset(w * 0.72f, h * 0.50f),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawPath(
                path = arrow,
                color = Color(0xFFFFFBEB),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * زر كتم/تفعيل الصوت الدائري الزجاجي الـ 3D المرسوم بـ Canvas.
 */
@Composable
fun EnglishSoundToggle3DButton(
    soundEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagValue: String = "english_oasis_sound_btn"
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = if (soundEnabled) {
                        listOf(Color(0xFF20C5B7).copy(alpha = 0.34f), Color(0xFFFFD166).copy(alpha = 0.24f))
                    } else {
                        listOf(Color(0xFFFF6B6B).copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f))
                    }
                )
            )
            .border(
                1.2.dp,
                if (soundEnabled) Color(0xFFFFD166).copy(alpha = 0.72f) else Color(0xFFFF8585).copy(alpha = 0.65f),
                CircleShape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = if (soundEnabled) "كتم الصوت" else "تفعيل الصوت"
            }
            .testTag(testTagValue),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val tint = if (soundEnabled) Color(0xFFFFFBEB) else Color(0xFFFFC1C1)

            val speaker = Path().apply {
                moveTo(w * 0.16f, h * 0.38f)
                lineTo(w * 0.34f, h * 0.38f)
                lineTo(w * 0.56f, h * 0.20f)
                lineTo(w * 0.56f, h * 0.80f)
                lineTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.16f, h * 0.62f)
                close()
            }
            drawPath(path = speaker, color = tint)

            if (soundEnabled) {
                drawArc(
                    color = Color(0xFFFFD166),
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(w * 0.46f, h * 0.28f),
                    size = Size(w * 0.28f, h * 0.44f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFF5EEAD4),
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.52f, h * 0.18f),
                    size = Size(w * 0.38f, h * 0.64f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                drawLine(
                    color = Color(0xFFFF6B6B),
                    start = Offset(w * 0.66f, h * 0.34f),
                    end = Offset(w * 0.88f, h * 0.66f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFF6B6B),
                    start = Offset(w * 0.88f, h * 0.34f),
                    end = Offset(w * 0.66f, h * 0.66f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * أيقونة نطق صوتي 3D مرسومة بـ Canvas لزر التحية الإنكليزية الفورية مع بِيبو.
 */
@Composable
fun EnglishSpeakerPlay3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = Color(0xFF1C144A)
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val speaker = Path().apply {
            moveTo(w * 0.14f, h * 0.36f)
            lineTo(w * 0.34f, h * 0.36f)
            lineTo(w * 0.58f, h * 0.18f)
            lineTo(w * 0.58f, h * 0.82f)
            lineTo(w * 0.34f, h * 0.64f)
            lineTo(w * 0.14f, h * 0.64f)
            close()
        }
        drawPath(path = speaker, color = tint)
        drawArc(
            color = tint,
            startAngle = -42f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(w * 0.52f, h * 0.28f),
            size = Size(w * 0.28f, h * 0.44f),
            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = tint.copy(alpha = 0.72f),
            startAngle = -44f,
            sweepAngle = 88f,
            useCenter = false,
            topLeft = Offset(w * 0.58f, h * 0.18f),
            size = Size(w * 0.36f, h * 0.64f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

internal fun DrawScope.drawEnglishFivePointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path()
    val inner = radius * 0.46f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else inner
        val angle = (-90.0 + i * 36.0) * (PI / 180.0)
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
