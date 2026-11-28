package com.example.reading.qiraati

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.reading.ReadingColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class StorybookCharacterKind {
    FATHER,
    MOTHER,
    BOY,
    GIRL,
    TEACHER,
    GRANDMA
}

/**
 * محرك المشاهد التربوية الطفولية بأسلوب كتب الأطفال العالمية (Storybook Layered Vector Animation):
 * طبقات متعددة بعمق وظلال ناعمة، تدرجات غنية ولمعات ضوئية شبه ثلاثية الأبعاد،
 * وجوه طفولية معبّرة ترمش وتبتسم، علم العراق المتموج بعبارة "الله أكبر" بالخط الأخضر الواضح،
 * وخريطة العراق بحدودها الجغرافية الدقيقة مع نهري دجلة والفرات المتألقين.
 */
@Composable
fun StorybookStorySceneCanvas(
    artKey: QiraatiStoryArtKey,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "storybook_scene_${artKey.name}")

    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sb_sway"
    )
    val flagPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sb_flag_wave"
    )
    val sunSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sb_sun_spin"
    )
    val cloudDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sb_cloud_drift"
    )
    val blinkPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sb_blink"
    )
    val floatCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sb_float_cycle"
    )
    val wingFlap by infinite.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sb_wing_flap"
    )

    val isBlinking = blinkPhase > 0.93f

    Canvas(modifier = modifier.clip(RoundedCornerShape(22.dp))) {
        val w = size.width
        val h = size.height

        when (artKey) {
            // ================================================================
            // الوحدة الأولى: أسرتي
            // ================================================================
            QiraatiStoryArtKey.USRATY_FAMILY_HOME -> {
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.14f, h * 0.21f),
                    sunRadius = minOf(w, h) * 0.115f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift
                )
                // تلال الحديقة متعددة الطبقات
                drawLayeredRollingHills(
                    backColorTop = Color(0xFF86EFAC),
                    backColorBottom = Color(0xFF4ADE80),
                    frontColorTop = Color(0xFF4ADE80),
                    frontColorBottom = Color(0xFF16A34A),
                    horizonY = h * 0.67f
                )
                // أشجار حديقة متعددة الطبقات على الجانبين
                drawLayeredTree(cx = w * 0.11f, baseY = h * 0.77f, scale = h * 0.0046f, sway = sway)
                drawLayeredTree(cx = w * 0.89f, baseY = h * 0.78f, scale = h * 0.0044f, sway = -sway)

                // المنزل الدافئ البارز بسقف قرميدي ونوافذ مضيئة وباب خشبي
                drawStorybookFamilyHouse(
                    left = w * 0.25f,
                    top = h * 0.24f,
                    width = w * 0.50f,
                    height = h * 0.54f,
                    sway = sway,
                    floatCycle = floatCycle
                )

                // شجيرات وأزهار حديقة متمايلة
                drawFloweringBush(cx = w * 0.19f, baseY = h * 0.80f, radius = minOf(w, h) * 0.085f, sway = sway)
                drawFloweringBush(cx = w * 0.81f, baseY = h * 0.80f, radius = minOf(w, h) * 0.085f, sway = -sway)

                // أفراد الأسرة (الأب، الأم، الولد، البنت) بملامح طفولية معبّرة ترمش وتلوّح بلطف
                drawStorybookCharacter(
                    cx = w * 0.26f,
                    baseY = h * 0.94f,
                    height = h * 0.42f,
                    kind = StorybookCharacterKind.FATHER,
                    shirtTop = Color(0xFF38BDF8),
                    shirtBottom = Color(0xFF0369A1),
                    isBlinking = isBlinking,
                    waveAngle = sway * 16f
                )
                drawStorybookCharacter(
                    cx = w * 0.41f,
                    baseY = h * 0.94f,
                    height = h * 0.40f,
                    kind = StorybookCharacterKind.MOTHER,
                    shirtTop = Color(0xFFF472B6),
                    shirtBottom = Color(0xFFBE185D),
                    isBlinking = isBlinking,
                    waveAngle = -sway * 12f
                )
                drawStorybookCharacter(
                    cx = w * 0.58f,
                    baseY = h * 0.95f,
                    height = h * 0.31f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFFFBBF24),
                    shirtBottom = Color(0xFFD97706),
                    isBlinking = isBlinking,
                    waveAngle = sway * 22f
                )
                drawStorybookCharacter(
                    cx = w * 0.72f,
                    baseY = h * 0.95f,
                    height = h * 0.29f,
                    kind = StorybookCharacterKind.GIRL,
                    shirtTop = Color(0xFFA78BFA),
                    shirtBottom = Color(0xFF6D28D9),
                    isBlinking = isBlinking,
                    waveAngle = -sway * 20f
                )

                // فراشتان ملوّنتان ترفرفان في سماء الحديقة
                drawStorybookButterfly(
                    center = Offset(w * (0.28f + sway * 0.04f), h * (0.22f - sway * 0.03f)),
                    sizePx = minOf(w, h) * 0.075f,
                    wingTop = Color(0xFFF472B6),
                    wingBottom = Color(0xFFFBBF24),
                    flap = wingFlap
                )
                drawStorybookButterfly(
                    center = Offset(w * (0.76f - sway * 0.035f), h * (0.27f + sway * 0.025f)),
                    sizePx = minOf(w, h) * 0.062f,
                    wingTop = Color(0xFF38BDF8),
                    wingBottom = Color(0xFFA78BFA),
                    flap = -wingFlap
                )
            }

            QiraatiStoryArtKey.USRATY_KITCHEN_HELP -> {
                // مطبخ مشرق دافئ بطبقات وخزائن ونافذة بستائر وطاولة فواكه وقدر دافئ
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7), Color(0xFFFDE68A))
                    )
                )
                // بلاط جداري ناعم
                for (r in 1..4) {
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = 0.10f),
                        start = Offset(0f, h * r * 0.16f),
                        end = Offset(w, h * r * 0.16f),
                        strokeWidth = 2f
                    )
                }
                // نافذة المطبخ المشرقة مع سماء وستائر لطيفة
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE))),
                    topLeft = Offset(w * 0.36f, h * 0.08f),
                    size = Size(w * 0.28f, h * 0.34f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawLine(Color.White, Offset(w * 0.50f, h * 0.08f), Offset(w * 0.50f, h * 0.42f), 4f)
                drawLine(Color.White, Offset(w * 0.36f, h * 0.25f), Offset(w * 0.64f, h * 0.25f), 4f)
                // ستارتان جانبيتان دافئتان
                val leftCurtain = Path().apply {
                    moveTo(w * 0.36f, h * 0.08f)
                    lineTo(w * 0.43f, h * 0.08f)
                    quadraticBezierTo(w * 0.40f, h * 0.24f, w * 0.36f, h * 0.38f)
                    close()
                }
                val rightCurtain = Path().apply {
                    moveTo(w * 0.64f, h * 0.08f)
                    lineTo(w * 0.57f, h * 0.08f)
                    quadraticBezierTo(w * 0.60f, h * 0.24f, w * 0.64f, h * 0.38f)
                    close()
                }
                drawPath(leftCurtain, color = Color(0xFFFB7185))
                drawPath(rightCurtain, color = Color(0xFFFB7185))
                drawRoundRect(
                    color = Color(0xFFB45309),
                    topLeft = Offset(w * 0.36f, h * 0.08f),
                    size = Size(w * 0.28f, h * 0.34f),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(4.5f)
                )

                // الأم والطفل يتعاونان بابتسامة دافئة
                drawStorybookCharacter(
                    cx = w * 0.22f,
                    baseY = h * 0.80f,
                    height = h * 0.46f,
                    kind = StorybookCharacterKind.MOTHER,
                    shirtTop = Color(0xFFF472B6),
                    shirtBottom = Color(0xFFDB2777),
                    isBlinking = isBlinking,
                    waveAngle = sway * 10f
                )
                drawStorybookCharacter(
                    cx = w * 0.78f,
                    baseY = h * 0.82f,
                    height = h * 0.38f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFF34D399),
                    shirtBottom = Color(0xFF059669),
                    isBlinking = isBlinking,
                    waveAngle = -sway * 14f
                )

                // طاولة خشبية بارزة بسطح لامع
                drawOval(
                    color = Color(0xFF78350F).copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.14f, h * 0.86f),
                    size = Size(w * 0.72f, h * 0.10f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E))),
                    topLeft = Offset(w * 0.18f, h * 0.68f),
                    size = Size(w * 0.64f, h * 0.22f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
                    topLeft = Offset(w * 0.14f, h * 0.62f),
                    size = Size(w * 0.72f, h * 0.10f),
                    cornerRadius = CornerRadius(16f, 16f)
                )

                // وعاء فواكه لامع (تفاحة، برتقالة، كمثرى)
                drawGlossyApple(center = Offset(w * 0.33f, h * 0.54f), radius = minOf(w, h) * 0.068f)
                drawGlossyOrange(center = Offset(w * 0.41f, h * 0.55f), radius = minOf(w, h) * 0.062f)
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48))),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.26f, h * 0.49f),
                    size = Size(w * 0.22f, h * 0.20f)
                )
                // قدر أزرق لامع مع بخار ناعم متصاعد
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1))),
                    topLeft = Offset(w * 0.54f, h * 0.51f),
                    size = Size(w * 0.17f, h * 0.14f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = Color(0xFF7DD3FC),
                    topLeft = Offset(w * 0.52f, h * 0.49f),
                    size = Size(w * 0.21f, h * 0.04f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                for (st in 0..1) {
                    val p = (floatCycle + st * 0.5f) % 1f
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - p) * 0.75f),
                        radius = minOf(w, h) * (0.032f + p * 0.03f),
                        center = Offset(w * (0.62f + sin(p * 5f + st).toFloat() * 0.02f), h * (0.45f - p * 0.18f))
                    )
                }
            }

            QiraatiStoryArtKey.USRATY_FAMILY_READING -> {
                // غرفة جلوس دافئة بإضاءة مصباح ناعمة وأريكة مريحة وكتاب قصصي مضيء
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFEDE9FE), Color(0xFFF5F3FF), Color(0xFFFFFBEB))
                    )
                )
                // رف كتب خلف الأريكة
                drawRoundRect(Color(0xFFD97706), Offset(w * 0.10f, h * 0.24f), Size(w * 0.30f, h * 0.04f), CornerRadius(6f, 6f))
                val bookCols = listOf(Color(0xFFEF4444), Color(0xFF0EA5E9), Color(0xFF22C55E), Color(0xFFF59E0B), Color(0xFF8B5CF6))
                bookCols.forEachIndexed { idx, col ->
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(w * (0.12f + idx * 0.052f), h * 0.10f),
                        size = Size(w * 0.042f, h * 0.14f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                // مصباح أرضي دافئ مع مخروط ضوء ناعم
                val lampPos = Offset(w * 0.84f, h * 0.26f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF7B2).copy(alpha = 0.75f), Color(0xFFFDE047).copy(alpha = 0.22f), Color.Transparent),
                        center = lampPos,
                        radius = w * 0.26f
                    ),
                    radius = w * 0.26f,
                    center = lampPos
                )
                drawLine(Color(0xFFB45309), Offset(lampPos.x, lampPos.y + h * 0.08f), Offset(lampPos.x, h * 0.86f), 6f, StrokeCap.Round)
                val shade = Path().apply {
                    moveTo(lampPos.x - w * 0.05f, lampPos.y - h * 0.08f)
                    lineTo(lampPos.x + w * 0.05f, lampPos.y - h * 0.08f)
                    lineTo(lampPos.x + w * 0.08f, lampPos.y + h * 0.08f)
                    lineTo(lampPos.x - w * 0.08f, lampPos.y + h * 0.08f)
                    close()
                }
                drawPath(shade, brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))))

                // أريكة فخمة متعددة الطبقات
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
                    topLeft = Offset(w * 0.12f, h * 0.44f),
                    size = Size(w * 0.68f, h * 0.44f),
                    cornerRadius = CornerRadius(26f, 26f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9))),
                    topLeft = Offset(w * 0.16f, h * 0.62f),
                    size = Size(w * 0.60f, h * 0.24f),
                    cornerRadius = CornerRadius(20f, 20f)
                )

                // أفراد الأسرة يقرؤون معاً بسعادة
                drawStorybookCharacter(
                    cx = w * 0.28f,
                    baseY = h * 0.80f,
                    height = h * 0.42f,
                    kind = StorybookCharacterKind.FATHER,
                    shirtTop = Color(0xFF818CF8),
                    shirtBottom = Color(0xFF4F46E5),
                    isBlinking = isBlinking
                )
                drawStorybookCharacter(
                    cx = w * 0.48f,
                    baseY = h * 0.82f,
                    height = h * 0.34f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFFFB923C),
                    shirtBottom = Color(0xFFEA580C),
                    isBlinking = isBlinking
                )
                drawStorybookCharacter(
                    cx = w * 0.66f,
                    baseY = h * 0.80f,
                    height = h * 0.40f,
                    kind = StorybookCharacterKind.MOTHER,
                    shirtTop = Color(0xFFF472B6),
                    shirtBottom = Color(0xFFDB2777),
                    isBlinking = isBlinking
                )

                // كتاب قصصي مفتوح مضيء في المنتصف
                drawOpenStorybook(center = Offset(w * 0.48f, h * 0.80f), bookW = w * 0.30f, bookH = h * 0.18f)
                drawSparkleStar(Offset(w * 0.48f, h * (0.20f + sway * 0.025f)), minOf(w, h) * 0.06f, ReadingColors.SunYellow)
            }

            QiraatiStoryArtKey.USRATY_HELPING_GRANDMA -> {
                // باب تراثي عراقي مقوّس مزدان بالورود والجدة الحنونة مع الطفل يحمل سلة فواكه
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7), Color(0xFFFDE68A))
                    )
                )
                // قوس باب خشبي متقن بإطار حجري كريمي
                val outerArch = Path().apply {
                    moveTo(w * 0.21f, h * 0.90f)
                    lineTo(w * 0.21f, h * 0.40f)
                    cubicTo(w * 0.21f, h * 0.08f, w * 0.79f, h * 0.08f, w * 0.79f, h * 0.40f)
                    lineTo(w * 0.79f, h * 0.90f)
                    close()
                }
                drawPath(outerArch, color = Color(0xFFF59E0B).copy(alpha = 0.28f))
                val archDoor = Path().apply {
                    moveTo(w * 0.26f, h * 0.90f)
                    lineTo(w * 0.26f, h * 0.42f)
                    cubicTo(w * 0.26f, h * 0.14f, w * 0.74f, h * 0.14f, w * 0.74f, h * 0.42f)
                    lineTo(w * 0.74f, h * 0.90f)
                    close()
                }
                drawPath(archDoor, brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E), Color(0xFF78350F))))
                drawPath(archDoor, color = Color(0xFFFDE68A), style = Stroke(width = 4f))
                drawLine(Color(0xFF78350F), Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.90f), 3.5f)
                drawCircle(ReadingColors.SunYellow, minOf(w, h) * 0.028f, Offset(w * 0.66f, h * 0.58f))

                // زهور متسلقة لطيفة حول القوس
                drawFloweringBush(cx = w * 0.14f, baseY = h * 0.88f, radius = minOf(w, h) * 0.09f, sway = sway)
                drawFloweringBush(cx = w * 0.86f, baseY = h * 0.88f, radius = minOf(w, h) * 0.09f, sway = -sway)

                drawStorybookCharacter(
                    cx = w * 0.40f,
                    baseY = h * 0.94f,
                    height = h * 0.46f,
                    kind = StorybookCharacterKind.GRANDMA,
                    shirtTop = Color(0xFFA78BFA),
                    shirtBottom = Color(0xFF6D28D9),
                    isBlinking = isBlinking,
                    waveAngle = sway * 10f
                )
                drawStorybookCharacter(
                    cx = w * 0.60f,
                    baseY = h * 0.95f,
                    height = h * 0.36f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFF4ADE80),
                    shirtBottom = Color(0xFF15803D),
                    isBlinking = isBlinking,
                    waveAngle = -sway * 14f
                )
                // سلة خوص مليئة بالفواكه
                drawGlossyApple(Offset(w * 0.72f, h * 0.72f), minOf(w, h) * 0.048f)
                drawGlossyOrange(Offset(w * 0.77f, h * 0.73f), minOf(w, h) * 0.044f)
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFB45309))),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.67f, h * 0.69f),
                    size = Size(w * 0.15f, h * 0.18f)
                )
                drawGlossyHeart(Offset(w * 0.50f, h * (0.28f + sway * 0.02f)), minOf(w, h) * 0.065f)
            }

            // ================================================================
            // الوحدة الثانية: مدرستي
            // ================================================================
            QiraatiStoryArtKey.MADRASATI_SCHOOL_FLAG -> {
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.13f, h * 0.19f),
                    sunRadius = minOf(w, h) * 0.11f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift
                )
                drawLayeredRollingHills(
                    backColorTop = Color(0xFFA7F3D0),
                    backColorBottom = Color(0xFF4ADE80),
                    frontColorTop = Color(0xFF4ADE80),
                    frontColorBottom = Color(0xFF15803D),
                    horizonY = h * 0.69f
                )
                // شجرة مدرسية على اليسار
                drawLayeredTree(cx = w * 0.09f, baseY = h * 0.78f, scale = h * 0.0044f, sway = sway)

                // مبنى المدرسة البارز المفصّل (بوابة مقوّسة، نوافذ بلمعة زجاجية، سقف بارز)
                drawStorybookSchoolBuilding(
                    left = w * 0.15f,
                    top = h * 0.25f,
                    width = w * 0.54f,
                    height = h * 0.52f
                )

                // سارية وعلم العراق الرسمي يرفرف بتموّج متصل وعبارة "الله أكبر" بالخط الأخضر الواضح
                drawWavingIraqiFlag(
                    poleX = w * 0.77f,
                    topY = h * 0.14f,
                    bottomY = h * 0.78f,
                    flagWidth = w * 0.20f,
                    flagHeight = h * 0.26f,
                    phase = flagPhase
                )

                // تلاميذ مبتسمون يحملون حقائبهم المدرسية الملونة بحيوية مبهجة
                drawStorybookCharacter(
                    cx = w * 0.27f,
                    baseY = h * 0.95f,
                    height = h * 0.35f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFF38BDF8),
                    shirtBottom = Color(0xFF0284C7),
                    isBlinking = isBlinking,
                    waveAngle = sway * 20f,
                    hasBackpack = true,
                    backpackColor = Color(0xFFEF4444)
                )
                drawStorybookCharacter(
                    cx = w * 0.44f,
                    baseY = h * 0.96f,
                    height = h * 0.34f,
                    kind = StorybookCharacterKind.GIRL,
                    shirtTop = Color(0xFFF472B6),
                    shirtBottom = Color(0xFFDB2777),
                    isBlinking = isBlinking,
                    waveAngle = -sway * 18f,
                    hasBackpack = true,
                    backpackColor = Color(0xFFF59E0B)
                )
                drawStorybookCharacter(
                    cx = w * 0.62f,
                    baseY = h * 0.95f,
                    height = h * 0.35f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFF4ADE80),
                    shirtBottom = Color(0xFF15803D),
                    isBlinking = isBlinking,
                    waveAngle = sway * 16f,
                    hasBackpack = true,
                    backpackColor = Color(0xFF8B5CF6)
                )
            }

            QiraatiStoryArtKey.MADRASATI_GATE_ARRIVAL -> {
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.85f, h * 0.19f),
                    sunRadius = minOf(w, h) * 0.105f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift
                )
                // ساحة وممر مرصوف مشرق
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF22C55E))),
                    topLeft = Offset(0f, h * 0.66f),
                    size = Size(w, h * 0.34f)
                )
                val walkway = Path().apply {
                    moveTo(w * 0.34f, h * 0.66f)
                    lineTo(w * 0.66f, h * 0.66f)
                    lineTo(w * 0.82f, h)
                    lineTo(w * 0.18f, h)
                    close()
                }
                drawPath(walkway, brush = Brush.verticalGradient(listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A))))

                // قوس بوابة المدرسة الفخم بعمودين بارزين
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0))),
                    topLeft = Offset(w * 0.17f, h * 0.30f),
                    size = Size(w * 0.08f, h * 0.42f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0))),
                    topLeft = Offset(w * 0.75f, h * 0.30f),
                    size = Size(w * 0.08f, h * 0.42f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val gateArch = Path().apply {
                    moveTo(w * 0.21f, h * 0.34f)
                    cubicTo(w * 0.21f, h * 0.06f, w * 0.79f, h * 0.06f, w * 0.79f, h * 0.34f)
                }
                drawPath(gateArch, color = Color(0xFF0369A1), style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawPath(gateArch, color = Color(0xFF38BDF8), style = Stroke(width = 9f, cap = StrokeCap.Round))

                drawFloweringBush(cx = w * 0.10f, baseY = h * 0.76f, radius = minOf(w, h) * 0.08f, sway = sway)
                drawFloweringBush(cx = w * 0.90f, baseY = h * 0.76f, radius = minOf(w, h) * 0.08f, sway = -sway)

                // معلمة ترحّب بالتلاميذ مع حقائبهم
                drawStorybookCharacter(
                    cx = w * 0.33f,
                    baseY = h * 0.90f,
                    height = h * 0.44f,
                    kind = StorybookCharacterKind.MOTHER,
                    shirtTop = Color(0xFF34D399),
                    shirtBottom = Color(0xFF059669),
                    isBlinking = isBlinking,
                    waveAngle = sway * 16f
                )
                drawStorybookCharacter(
                    cx = w * 0.54f,
                    baseY = h * 0.93f,
                    height = h * 0.35f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFFFB923C),
                    shirtBottom = Color(0xFFEA580C),
                    isBlinking = isBlinking,
                    waveAngle = -sway * 18f,
                    hasBackpack = true,
                    backpackColor = Color(0xFF0EA5E9)
                )
                drawStorybookCharacter(
                    cx = w * 0.70f,
                    baseY = h * 0.93f,
                    height = h * 0.34f,
                    kind = StorybookCharacterKind.GIRL,
                    shirtTop = Color(0xFFA78BFA),
                    shirtBottom = Color(0xFF7C3AED),
                    isBlinking = isBlinking,
                    waveAngle = sway * 18f,
                    hasBackpack = true,
                    backpackColor = Color(0xFFEC4899)
                )
            }

            QiraatiStoryArtKey.MADRASATI_YARD_LINEUP -> {
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.14f, h * 0.18f),
                    sunRadius = minOf(w, h) * 0.105f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift
                )
                drawLayeredRollingHills(
                    backColorTop = Color(0xFF86EFAC),
                    backColorBottom = Color(0xFF4ADE80),
                    frontColorTop = Color(0xFF4ADE80),
                    frontColorBottom = Color(0xFF16A34A),
                    horizonY = h * 0.66f
                )
                drawLayeredTree(cx = w * 0.10f, baseY = h * 0.74f, scale = h * 0.0040f, sway = sway)
                drawLayeredTree(cx = w * 0.90f, baseY = h * 0.74f, scale = h * 0.0040f, sway = -sway)

                // منصة وسارية علم العراق وسط الساحة
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))),
                    topLeft = Offset(w * 0.41f, h * 0.64f),
                    size = Size(w * 0.18f, h * 0.09f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawWavingIraqiFlag(
                    poleX = w * 0.47f,
                    topY = h * 0.11f,
                    bottomY = h * 0.66f,
                    flagWidth = w * 0.25f,
                    flagHeight = h * 0.28f,
                    phase = flagPhase
                )

                // التلاميذ في الاصطفاف الصباحي
                drawStorybookCharacter(w * 0.21f, h * 0.95f, h * 0.34f, StorybookCharacterKind.BOY, Color(0xFF38BDF8), Color(0xFF0284C7), isBlinking, sway * 10f, hasBackpack = true, backpackColor = Color(0xFFEF4444))
                drawStorybookCharacter(w * 0.36f, h * 0.95f, h * 0.33f, StorybookCharacterKind.GIRL, Color(0xFFF472B6), Color(0xFFDB2777), isBlinking, -sway * 10f, hasBackpack = true, backpackColor = Color(0xFFF59E0B))
                drawStorybookCharacter(w * 0.64f, h * 0.95f, h * 0.33f, StorybookCharacterKind.GIRL, Color(0xFF4ADE80), Color(0xFF15803D), isBlinking, sway * 10f, hasBackpack = true, backpackColor = Color(0xFF8B5CF6))
                drawStorybookCharacter(w * 0.79f, h * 0.95f, h * 0.34f, StorybookCharacterKind.BOY, Color(0xFFFBBF24), Color(0xFFD97706), isBlinking, -sway * 10f, hasBackpack = true, backpackColor = Color(0xFF0EA5E9))
            }

            QiraatiStoryArtKey.MADRASATI_CLASSROOM_LESSON -> {
                drawStorybookClassroomBackdrop()
                // السبورة الصفية بإطار خشبي بارز
                drawEmbossedChalkboard(left = w * 0.22f, top = h * 0.10f, width = w * 0.58f, height = h * 0.42f)
                // خطوط وأشكال تعليمية مضيئة على السبورة
                drawLine(Color.White.copy(alpha = 0.92f), Offset(w * 0.30f, h * 0.24f), Offset(w * 0.70f, h * 0.24f), 5f, StrokeCap.Round)
                drawLine(ReadingColors.SunYellow, Offset(w * 0.36f, h * 0.36f), Offset(w * 0.64f, h * 0.36f), 5f, StrokeCap.Round)
                drawSparkleStar(Offset(w * 0.72f, h * 0.20f), minOf(w, h) * 0.04f, ReadingColors.SunYellow)

                // المعلمة والتلاميذ مع رحلاتهم وكتبهم
                drawStorybookCharacter(
                    cx = w * 0.15f,
                    baseY = h * 0.88f,
                    height = h * 0.46f,
                    kind = StorybookCharacterKind.MOTHER,
                    shirtTop = Color(0xFF38BDF8),
                    shirtBottom = Color(0xFF0284C7),
                    isBlinking = isBlinking,
                    waveAngle = sway * 14f
                )
                drawStorybookCharacter(w * 0.43f, h * 0.85f, h * 0.34f, StorybookCharacterKind.BOY, Color(0xFFFB923C), Color(0xFFEA580C), isBlinking, -sway * 8f)
                drawStorybookCharacter(w * 0.72f, h * 0.85f, h * 0.34f, StorybookCharacterKind.GIRL, Color(0xFFA78BFA), Color(0xFF7C3AED), isBlinking, sway * 8f)
                // رحلتان خشبيتان بارزتان بكتب مفتوحة
                drawEmbossedDesk(left = w * 0.31f, top = h * 0.72f, width = w * 0.24f, height = h * 0.22f)
                drawEmbossedDesk(left = w * 0.60f, top = h * 0.72f, width = w * 0.24f, height = h * 0.22f)
                drawOpenStorybook(Offset(w * 0.43f, h * 0.72f), w * 0.14f, h * 0.09f)
                drawOpenStorybook(Offset(w * 0.72f, h * 0.72f), w * 0.14f, h * 0.09f)
            }

            // ================================================================
            // الوحدة الثالثة: وطني (خريطة العراق الدقيقة + العلم المرفرف + الصف + العيد + النشيد)
            // ================================================================
            QiraatiStoryArtKey.WATANI_CLASSROOM_MAP_FLAG -> {
                drawStorybookClassroomBackdrop()
                // سبورة بارزة بإطار خشبي أنيق
                drawEmbossedChalkboard(left = w * 0.21f, top = h * 0.07f, width = w * 0.64f, height = h * 0.50f)

                // خريطة العراق الحقيقية الدقيقة بنسبة 1:1 مع نهري دجلة والفرات وشط العرب ببريق مائي متحرك
                drawIraqAccurateMap(
                    center = Offset(w * 0.39f, h * 0.32f),
                    mapSide = minOf(w * 0.33f, h * 0.43f),
                    glowPulse = 0.94f + 0.06f * sway,
                    waterShimmer = floatCycle
                )
                // علم العراق الرسمي يرفرف على السبورة مع عبارة "الله أكبر" الخضراء
                drawWavingIraqiFlag(
                    poleX = w * 0.58f,
                    topY = h * 0.14f,
                    bottomY = h * 0.51f,
                    flagWidth = w * 0.21f,
                    flagHeight = h * 0.22f,
                    phase = flagPhase
                )

                // معلم ودود بملامح راقية يشير بلطف نحو خريطة العراق والعلم
                drawStorybookCharacter(
                    cx = w * 0.14f,
                    baseY = h * 0.92f,
                    height = h * 0.48f,
                    kind = StorybookCharacterKind.TEACHER,
                    shirtTop = Color(0xFF0EA5E9),
                    shirtBottom = Color(0xFF0369A1),
                    isBlinking = isBlinking,
                    waveAngle = 22f + sway * 10f
                )
                // عصا إشارة تعليمية لطيفة بيد المعلم باتجاه الخريطة
                drawLine(
                    color = Color(0xFFFDE68A),
                    start = Offset(w * 0.20f, h * 0.60f),
                    end = Offset(w * 0.31f, h * 0.41f + sway * 3f),
                    strokeWidth = 4.2f,
                    cap = StrokeCap.Round
                )

                // تلاميذ بملامح طفولية جميلة يرمشون ويتفاعلون بحيوية
                drawStorybookCharacter(w * 0.42f, h * 0.95f, h * 0.35f, StorybookCharacterKind.BOY, Color(0xFFFB923C), Color(0xFFEA580C), isBlinking, sway * 14f)
                drawStorybookCharacter(w * 0.61f, h * 0.95f, h * 0.34f, StorybookCharacterKind.GIRL, Color(0xFFF472B6), Color(0xFFDB2777), isBlinking, -sway * 14f)
                drawStorybookCharacter(w * 0.80f, h * 0.95f, h * 0.35f, StorybookCharacterKind.BOY, Color(0xFF4ADE80), Color(0xFF15803D), isBlinking, sway * 12f)
            }

            QiraatiStoryArtKey.WATANI_NATIONAL_DAY_PARTY -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFE0F2FE), Color(0xFFFFFBEB), Color(0xFFFEF3C7))
                    )
                )
                // شريط زينة مثلثات بألوان بهيجة يتمايل بلطف أعلى المشهد
                drawFestiveBuntingGarland(sway = sway)

                // بالونات ثلاثية الإحساس بلمعة ضوئية وخيط متموّج تتمايل في الهواء
                val bShift = sway * h * 0.032f
                drawGlossyBalloon(Offset(w * 0.11f, h * 0.28f + bShift), minOf(w, h) * 0.088f, Color(0xFFEF4444), Color(0xFFB91C1C))
                drawGlossyBalloon(Offset(w * 0.22f, h * 0.22f - bShift), minOf(w, h) * 0.082f, Color(0xFFFFFFFF), Color(0xFFCBD5E1))
                drawGlossyBalloon(Offset(w * 0.78f, h * 0.22f + bShift), minOf(w, h) * 0.084f, Color(0xFF22C55E), Color(0xFF15803D))
                drawGlossyBalloon(Offset(w * 0.89f, h * 0.30f - bShift), minOf(w, h) * 0.078f, Color(0xFFFDE047), Color(0xFFD97706))

                // علم العراق الرسمي المرفرف وسط لوحة الاحتفال
                drawWavingIraqiFlag(
                    poleX = w * 0.40f,
                    topY = h * 0.18f,
                    bottomY = h * 0.64f,
                    flagWidth = w * 0.24f,
                    flagHeight = h * 0.26f,
                    phase = flagPhase
                )

                // شرارات ونجوم احتفالية لطيفة
                drawSparkleStar(Offset(w * 0.33f, h * 0.22f), minOf(w, h) * 0.042f, ReadingColors.SunYellow)
                drawSparkleStar(Offset(w * 0.68f, h * 0.26f), minOf(w, h) * 0.045f, ReadingColors.CoralOrange)

                // أطفال العراق يحتفلون بابتسامات مشرقة
                drawStorybookCharacter(w * 0.25f, h * 0.96f, h * 0.39f, StorybookCharacterKind.BOY, Color(0xFF38BDF8), Color(0xFF0284C7), isBlinking, sway * 20f)
                drawStorybookCharacter(w * 0.50f, h * 0.96f, h * 0.38f, StorybookCharacterKind.GIRL, Color(0xFFF472B6), Color(0xFFDB2777), isBlinking, -sway * 22f)
                drawStorybookCharacter(w * 0.75f, h * 0.96f, h * 0.39f, StorybookCharacterKind.BOY, Color(0xFF4ADE80), Color(0xFF15803D), isBlinking, sway * 20f)
            }

            QiraatiStoryArtKey.WATANI_THREE_IRAQI_PALMS -> {
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.16f, h * 0.22f),
                    sunRadius = minOf(w, h) * 0.125f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift,
                    skyTop = Color(0xFF38BDF8),
                    skyMid = Color(0xFFFEF3C7),
                    skyBottom = Color(0xFFFDE68A)
                )
                // ضفة خضراء خصبة ونهر دجلة المتألق بأمواج لامعة
                drawLayeredRollingHills(
                    backColorTop = Color(0xFF86EFAC),
                    backColorBottom = Color(0xFF22C55E),
                    frontColorTop = Color(0xFF4ADE80),
                    frontColorBottom = Color(0xFF15803D),
                    horizonY = h * 0.66f
                )
                val riverPath = Path().apply {
                    moveTo(0f, h * 0.78f)
                    cubicTo(w * 0.32f, h * 0.71f, w * 0.68f, h * 0.85f, w, h * 0.76f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(riverPath, brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))))
                // تموجات ضوئية لطيفة على سطح النهر
                for (r in 0..2) {
                    val rx = w * (0.18f + r * 0.30f) + sway * 10f
                    val ry = h * (0.86f + (r % 2) * 0.05f)
                    drawLine(Color.White.copy(alpha = 0.62f), Offset(rx, ry), Offset(rx + w * 0.12f, ry), 3.5f, StrokeCap.Round)
                }

                // ثلاث نخلات عراقية باسقة بسعف ريشي متقن يتمايل مع النسيم
                drawStorybookPalmTree(baseX = w * 0.24f, baseY = h * 0.82f, height = h * 0.55f, sway = sway)
                drawStorybookPalmTree(baseX = w * 0.52f, baseY = h * 0.80f, height = h * 0.63f, sway = -sway * 0.9f)
                drawStorybookPalmTree(baseX = w * 0.80f, baseY = h * 0.82f, height = h * 0.53f, sway = sway * 0.85f)
            }

            QiraatiStoryArtKey.WATANI_IRAQ_MAP_AND_FLAG -> {
                // اللوحة الوطنية الفخمة للوحدة الثالثة ونشيد "نحن أطفال العراق":
                // سماء مشرقة، علم العراق المرفرف بعبارة "الله أكبر"، خريطة العراق الحقيقية ونهراها،
                // نخيل عراقي متقن السعف يتمايل، ونوتات موسيقية فيكتور بارزة وملونة تتصاعد بنعومة!
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFFDCFCE7))
                    )
                )
                // هالة شمسية ناعمة خلف خريطة العراق
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFBEB).copy(alpha = 0.85f),
                            Color(0xFFFDE047).copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.49f),
                        radius = minOf(w, h) * 0.46f
                    ),
                    radius = minOf(w, h) * 0.46f,
                    center = Offset(w * 0.50f, h * 0.49f)
                )

                // علم العراق المتموج بكامل فخامته على الجانب الأيمن مع عبارة "الله أكبر" بالخط الأخضر
                drawWavingIraqiFlag(
                    poleX = w * 0.69f,
                    topY = h * 0.12f,
                    bottomY = h * 0.88f,
                    flagWidth = w * 0.25f,
                    flagHeight = h * 0.32f,
                    phase = flagPhase
                )

                // نخيل عراقي باسق متقن السعف يتمايل مع النسيم على الجانبين
                drawStorybookPalmTree(baseX = w * 0.14f, baseY = h * 0.94f, height = h * 0.62f, sway = sway)
                drawStorybookPalmTree(baseX = w * 0.88f, baseY = h * 0.94f, height = h * 0.46f, sway = -sway)

                // أرضية خضراء خصبة في الأسفل
                drawLayeredRollingHills(
                    backColorTop = Color(0xFF4ADE80),
                    backColorBottom = Color(0xFF16A34A),
                    frontColorTop = Color(0xFF22C55E),
                    frontColorBottom = Color(0xFF15803D),
                    horizonY = h * 0.82f
                )

                // خريطة العراق الحقيقية الدقيقة المشرقة في المركز بنسبة 1:1 مع نهري دجلة والفرات وشط العرب
                drawIraqAccurateMap(
                    center = Offset(w * 0.45f, h * 0.50f),
                    mapSide = minOf(w * 0.44f, h * 0.72f),
                    glowPulse = 0.94f + 0.06f * sway,
                    waterShimmer = floatCycle
                )

                // نوتات موسيقية فيكتور بارزة وملونة تتصاعد وتطفو بنعومة
                val n1 = floatCycle
                val n2 = (floatCycle + 0.35f) % 1f
                val n3 = (floatCycle + 0.70f) % 1f
                drawEmbossedFloatingNote(
                    center = Offset(w * 0.26f + sin(n1 * 6.28f).toFloat() * 7f, h * (0.42f - n1 * 0.26f)),
                    radius = minOf(w, h) * 0.048f,
                    topColor = Color(0xFFF472B6),
                    bottomColor = Color(0xFFDB2777),
                    alpha = sin(n1 * PI).toFloat().coerceIn(0.25f, 1f),
                    beamed = true
                )
                drawEmbossedFloatingNote(
                    center = Offset(w * 0.63f + cos(n2 * 6.28f).toFloat() * 6f, h * (0.68f - n2 * 0.26f)),
                    radius = minOf(w, h) * 0.046f,
                    topColor = Color(0xFFFDE047),
                    bottomColor = Color(0xFFD97706),
                    alpha = sin(n2 * PI).toFloat().coerceIn(0.25f, 1f),
                    beamed = false
                )
                drawEmbossedFloatingNote(
                    center = Offset(w * 0.30f - sin(n3 * 6.28f).toFloat() * 6f, h * (0.76f - n3 * 0.24f)),
                    radius = minOf(w, h) * 0.042f,
                    topColor = Color(0xFF4ADE80),
                    bottomColor = Color(0xFF15803D),
                    alpha = sin(n3 * PI).toFloat().coerceIn(0.25f, 1f),
                    beamed = false
                )
                drawSparkleStar(Offset(w * 0.35f, h * 0.18f), minOf(w, h) * 0.045f, ReadingColors.SunYellow)
                drawSparkleStar(Offset(w * 0.60f, h * 0.16f), minOf(w, h) * 0.038f, Color.White)
            }

            // ================================================================
            // الوحدة الرابعة: صحتي وبيئتي
            // ================================================================
            QiraatiStoryArtKey.SIHATI_HYGIENE_TOOLS -> {
                // خلفية طبيعية خضراء مشرقة ومنعشة
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.12f, h * 0.18f),
                    sunRadius = minOf(w, h) * 0.095f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift,
                    skyTop = Color(0xFF7DD3FC),
                    skyMid = Color(0xFFCFFAFE),
                    skyBottom = Color(0xFFDCFCE7)
                )
                drawLayeredRollingHills(
                    backColorTop = Color(0xFF86EFAC),
                    backColorBottom = Color(0xFF4ADE80),
                    frontColorTop = Color(0xFF4ADE80),
                    frontColorBottom = Color(0xFF16A34A),
                    horizonY = h * 0.56f
                )

                // طفلان مبتسمان بملامح طفولية راقية يرمشان ويلوّحان
                drawStorybookCharacter(
                    cx = w * 0.28f,
                    baseY = h * 0.66f,
                    height = h * 0.42f,
                    kind = StorybookCharacterKind.GIRL,
                    shirtTop = Color(0xFFF472B6),
                    shirtBottom = Color(0xFFDB2777),
                    isBlinking = isBlinking,
                    waveAngle = sway * 16f
                )
                drawStorybookCharacter(
                    cx = w * 0.72f,
                    baseY = h * 0.66f,
                    height = h * 0.42f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFF38BDF8),
                    shirtBottom = Color(0xFF0284C7),
                    isBlinking = isBlinking,
                    waveAngle = -sway * 16f
                )

                // نحلة فيكتور لطيفة ترفرف بجناحيها وتطير في الخلفية الطبيعية
                drawStorybookFlyingBee(
                    center = Offset(w * (0.50f + sway * 0.08f), h * (0.24f + sin(floatCycle * 6.28f).toFloat() * 0.04f)),
                    sizePx = minOf(w, h) * 0.145f,
                    wingFlap = wingFlap
                )

                // طاولة بيضاء ناعمة بعمق وظل تعرض أدوات النظافة والفواكه بدقة وانسيابية
                drawRoundRect(
                    color = Color(0xFF0F766E).copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.06f, h * 0.62f),
                    size = Size(w * 0.88f, h * 0.34f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF0FDFA))),
                    topLeft = Offset(w * 0.06f, h * 0.59f),
                    size = Size(w * 0.88f, h * 0.34f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    color = Color(0xFF99F6E4),
                    topLeft = Offset(w * 0.06f, h * 0.59f),
                    size = Size(w * 0.88f, h * 0.34f),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(3f)
                )

                // 1) فواكه وخضار طازجة بلمعة ضوئية (تفاحة، برتقالة، جزرة)
                drawGlossyApple(Offset(w * 0.15f, h * 0.76f), minOf(w, h) * 0.072f)
                drawGlossyOrange(Offset(w * 0.24f, h * 0.79f), minOf(w, h) * 0.062f)
                drawGlossyCarrot(Offset(w * 0.29f, h * 0.75f), minOf(w, h) * 0.13f)

                // 2) فرشاة أسنان مرسومة بانسيابية ومعجون أسنان بفقاعات صابون تطفو وتلمع
                drawDetailedToothbrushAndPaste(
                    cx = w * 0.48f,
                    cy = h * 0.76f,
                    scaleW = w * 0.22f,
                    scaleH = h * 0.22f
                )

                // 3) مشط منحني متقن
                drawDetailedHairComb(
                    left = w * 0.63f,
                    top = h * 0.69f,
                    width = w * 0.14f,
                    height = h * 0.16f
                )

                // 4) مقص مدرسي لطيف مرسوم بدقة وانسيابية
                drawDetailedScissors(
                    center = Offset(w * 0.84f, h * 0.76f),
                    scale = minOf(w, h) * 0.12f
                )

                // فقاعات صابون شفافة تطفو وتلمع بألوان قوس قزح ناعمة
                val b1 = floatCycle
                val b2 = (floatCycle + 0.33f) % 1f
                val b3 = (floatCycle + 0.66f) % 1f
                drawIridescentBubble(Offset(w * 0.42f + sway * 6f, h * (0.58f - b1 * 0.34f)), minOf(w, h) * 0.055f)
                drawIridescentBubble(Offset(w * 0.56f - sway * 5f, h * (0.62f - b2 * 0.38f)), minOf(w, h) * 0.042f)
                drawIridescentBubble(Offset(w * 0.48f + sway * 4f, h * (0.54f - b3 * 0.30f)), minOf(w, h) * 0.036f)
            }

            QiraatiStoryArtKey.SIHATI_HAND_WASHING -> {
                drawRect(brush = Brush.verticalGradient(listOf(Color(0xFFE0F2FE), Color(0xFFCFFAFE), Color(0xFFCCFBF1))))
                // مرآة دائرية بلمعة زجاجية مائلة
                drawCircle(Color.White, minOf(w, h) * 0.21f, Offset(w * 0.50f, h * 0.28f))
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color.White, Color(0xFFBAE6FD))),
                    radius = minOf(w, h) * 0.18f,
                    center = Offset(w * 0.50f, h * 0.28f)
                )
                drawCircle(Color(0xFF38BDF8), minOf(w, h) * 0.21f, Offset(w * 0.50f, h * 0.28f), style = Stroke(5f))

                drawStorybookCharacter(
                    cx = w * 0.30f,
                    baseY = h * 0.90f,
                    height = h * 0.50f,
                    kind = StorybookCharacterKind.BOY,
                    shirtTop = Color(0xFF22D3EE),
                    shirtBottom = Color(0xFF0891B2),
                    isBlinking = isBlinking,
                    waveAngle = sway * 12f
                )

                // حوض مغسلة خزفي بارز مع حنفية وتيار ماء لامع
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))),
                    topLeft = Offset(w * 0.46f, h * 0.62f),
                    size = Size(w * 0.44f, h * 0.26f),
                    cornerRadius = CornerRadius(28f, 28f)
                )
                drawRoundRect(Color(0xFFCBD5E1), Offset(w * 0.46f, h * 0.62f), Size(w * 0.44f, h * 0.26f), CornerRadius(28f, 28f), style = Stroke(3f))
                // حنفية معدنية مقوّسة
                val faucet = Path().apply {
                    moveTo(w * 0.76f, h * 0.62f)
                    lineTo(w * 0.76f, h * 0.46f)
                    quadraticBezierTo(w * 0.76f, h * 0.40f, w * 0.67f, h * 0.42f)
                    lineTo(w * 0.63f, h * 0.46f)
                }
                drawPath(faucet, color = Color(0xFF64748B), style = Stroke(width = 10f, cap = StrokeCap.Round))
                drawPath(faucet, color = Color(0xFFE2E8F0), style = Stroke(width = 4f, cap = StrokeCap.Round))

                // تيار ماء متحرك لامع
                val water = Path().apply {
                    moveTo(w * 0.63f, h * 0.47f)
                    quadraticBezierTo(w * 0.61f + sway * 3f, h * 0.56f, w * 0.63f, h * 0.66f)
                }
                drawPath(water, color = Color(0xFF0EA5E9), style = Stroke(width = 10f, cap = StrokeCap.Round))
                drawPath(water, color = Color(0xFFBAE6FD), style = Stroke(width = 4f, cap = StrokeCap.Round))

                // صابونة وردية لامعة وفقاعات صابون شفافة تطفو
                drawOval(
                    brush = Brush.radialGradient(listOf(Color(0xFFFBCFE8), Color(0xFFEC4899))),
                    topLeft = Offset(w * 0.76f, h * 0.54f),
                    size = Size(w * 0.12f, h * 0.08f)
                )
                val b1 = floatCycle
                val b2 = (floatCycle + 0.4f) % 1f
                val b3 = (floatCycle + 0.75f) % 1f
                drawIridescentBubble(Offset(w * 0.56f, h * (0.58f - b1 * 0.34f)), minOf(w, h) * 0.06f)
                drawIridescentBubble(Offset(w * 0.68f, h * (0.50f - b2 * 0.30f)), minOf(w, h) * 0.048f)
                drawIridescentBubble(Offset(w * 0.50f, h * (0.64f - b3 * 0.28f)), minOf(w, h) * 0.04f)
            }

            QiraatiStoryArtKey.SIHATI_HEALTHY_BREAKFAST -> {
                drawRect(brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7), Color(0xFFFDF2F8))))
                // إشراقة الصباح
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.87f, h * 0.19f),
                    sunRadius = minOf(w, h) * 0.095f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift,
                    skyTop = Color(0xFFFFFBEB),
                    skyMid = Color(0xFFFEF3C7),
                    skyBottom = Color(0xFFFDF2F8)
                )

                drawStorybookCharacter(w * 0.23f, h * 0.76f, h * 0.44f, StorybookCharacterKind.FATHER, Color(0xFF38BDF8), Color(0xFF0284C7), isBlinking, sway * 8f)
                drawStorybookCharacter(w * 0.50f, h * 0.78f, h * 0.38f, StorybookCharacterKind.BOY, Color(0xFF4ADE80), Color(0xFF15803D), isBlinking, -sway * 10f)
                drawStorybookCharacter(w * 0.77f, h * 0.76f, h * 0.43f, StorybookCharacterKind.MOTHER, Color(0xFFF472B6), Color(0xFFDB2777), isBlinking, sway * 8f)

                // مائدة الإفطار الصحية بغطاء دافئ
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
                    topLeft = Offset(w * 0.08f, h * 0.64f),
                    size = Size(w * 0.84f, h * 0.28f),
                    cornerRadius = CornerRadius(22f, 22f)
                )
                // كوب حليب أبيض لامع
                drawRoundRect(Color.White, Offset(w * 0.19f, h * 0.52f), Size(w * 0.09f, h * 0.16f), CornerRadius(7f, 7f))
                drawRoundRect(Color(0xFFBAE6FD), Offset(w * 0.19f, h * 0.52f), Size(w * 0.09f, h * 0.16f), CornerRadius(7f, 7f), style = Stroke(2.5f))
                // طبق الجبن والزيتون
                drawOval(Color.White, Offset(w * 0.39f, h * 0.59f), Size(w * 0.22f, h * 0.12f))
                drawCircle(Color(0xFF16A34A), minOf(w, h) * 0.03f, Offset(w * 0.45f, h * 0.64f))
                drawCircle(Color(0xFF15803D), minOf(w, h) * 0.03f, Offset(w * 0.50f, h * 0.63f))
                drawRoundRect(ReadingColors.SunYellow, Offset(w * 0.52f, h * 0.61f), Size(w * 0.06f, h * 0.06f), CornerRadius(4f, 4f))
                // تفاحة وبرتقالة لامعتان
                drawGlossyApple(Offset(w * 0.70f, h * 0.61f), minOf(w, h) * 0.056f)
                drawGlossyOrange(Offset(w * 0.79f, h * 0.62f), minOf(w, h) * 0.054f)
            }

            QiraatiStoryArtKey.SIHATI_PARK_PLAY_KITE_BIKE -> {
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.86f, h * 0.19f),
                    sunRadius = minOf(w, h) * 0.105f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift
                )
                drawLayeredRollingHills(
                    backColorTop = Color(0xFF86EFAC),
                    backColorBottom = Color(0xFF4ADE80),
                    frontColorTop = Color(0xFF4ADE80),
                    frontColorBottom = Color(0xFF16A34A),
                    horizonY = h * 0.60f
                )
                drawLayeredTree(cx = w * 0.12f, baseY = h * 0.72f, scale = h * 0.0046f, sway = sway)
                drawFloweringBush(cx = w * 0.89f, baseY = h * 0.76f, radius = minOf(w, h) * 0.085f, sway = -sway)

                // طائرة ورقية بارزة وملونة مع ذيل متموج
                val kiteCenter = Offset(w * 0.62f + sway * 10f, h * 0.24f - sway * 5f)
                val kiteString = Path().apply {
                    moveTo(kiteCenter.x, kiteCenter.y + minOf(w, h) * 0.12f)
                    quadraticBezierTo(w * 0.56f, h * 0.52f, w * 0.52f, h * 0.74f)
                }
                drawPath(kiteString, color = Color.White, style = Stroke(3.2f, cap = StrokeCap.Round))
                val kR = minOf(w, h) * 0.115f
                val kitePath = Path().apply {
                    moveTo(kiteCenter.x, kiteCenter.y - kR)
                    lineTo(kiteCenter.x + kR * 0.82f, kiteCenter.y)
                    lineTo(kiteCenter.x, kiteCenter.y + kR * 1.15f)
                    lineTo(kiteCenter.x - kR * 0.82f, kiteCenter.y)
                    close()
                }
                drawPath(kitePath, brush = Brush.linearGradient(listOf(Color(0xFFEC4899), ReadingColors.SunYellow, Color(0xFF38BDF8))))
                drawPath(kitePath, color = Color.White, style = Stroke(3f, join = StrokeJoin.Round))
                drawLine(Color.White.copy(alpha = 0.8f), Offset(kiteCenter.x, kiteCenter.y - kR), Offset(kiteCenter.x, kiteCenter.y + kR * 1.15f), 2.5f)
                drawLine(Color.White.copy(alpha = 0.8f), Offset(kiteCenter.x - kR * 0.82f, kiteCenter.y), Offset(kiteCenter.x + kR * 0.82f, kiteCenter.y), 2.5f)

                // دراجة أطفال جميلة بعجلات متقنة
                val wheelR = minOf(w, h) * 0.095f
                val w1 = Offset(w * 0.24f, h * 0.84f)
                val w2 = Offset(w * 0.42f, h * 0.84f)
                listOf(w1, w2).forEach { wc ->
                    drawCircle(Color(0xFF1E293B), wheelR, wc, style = Stroke(6f))
                    drawCircle(Color.White, wheelR * 0.68f, wc, style = Stroke(2.5f))
                    drawCircle(ReadingColors.SunYellow, wheelR * 0.22f, wc)
                }
                drawLine(Color(0xFFEC4899), w1, Offset(w * 0.33f, h * 0.70f), 6f, StrokeCap.Round)
                drawLine(Color(0xFFEC4899), Offset(w * 0.33f, h * 0.70f), w2, 6f, StrokeCap.Round)
                drawLine(Color(0xFF0EA5E9), Offset(w * 0.29f, h * 0.67f), Offset(w * 0.37f, h * 0.67f), 6f, StrokeCap.Round)

                // طفلان مبتسمان يلعبان + نحلة طائرة
                drawStorybookCharacter(w * 0.54f, h * 0.94f, h * 0.36f, StorybookCharacterKind.BOY, Color(0xFF38BDF8), Color(0xFF0284C7), isBlinking, sway * 18f)
                drawStorybookCharacter(w * 0.77f, h * 0.94f, h * 0.38f, StorybookCharacterKind.GIRL, Color(0xFFF472B6), Color(0xFFDB2777), isBlinking, -sway * 18f)
                drawStorybookFlyingBee(
                    center = Offset(w * (0.36f - sway * 0.05f), h * (0.28f + sway * 0.04f)),
                    sizePx = minOf(w, h) * 0.12f,
                    wingFlap = wingFlap
                )
            }

            else -> {
                // غلاف متقن للوحدات القادمة بطبقات مشرقة
                drawStorybookSkyAndSun(
                    sunCenter = Offset(w * 0.82f, h * 0.22f),
                    sunRadius = minOf(w, h) * 0.11f,
                    sunSpin = sunSpin,
                    cloudDrift = cloudDrift,
                    skyTop = Color(0xFF38BDF8),
                    skyMid = Color(0xFF818CF8),
                    skyBottom = Color(0xFFE0E7FF)
                )
                drawLayeredRollingHills(
                    backColorTop = Color(0xFFA78BFA),
                    backColorBottom = Color(0xFF7C3AED),
                    frontColorTop = Color(0xFF60A5FA),
                    frontColorBottom = Color(0xFF2563EB),
                    horizonY = h * 0.68f
                )
                drawOpenStorybook(Offset(w * 0.50f, h * 0.60f), w * 0.34f, h * 0.28f)
                drawSparkleStar(Offset(w * 0.34f, h * 0.26f + sway * 4f), minOf(w, h) * 0.055f, ReadingColors.SunYellow)
                drawSparkleStar(Offset(w * 0.64f, h * 0.28f - sway * 4f), minOf(w, h) * 0.048f, Color.White)
            }
        }
    }
}

// ============================================================================
// أدوات الرسم الفيكتور متعددة الطبقات (Storybook Layered Vector Primitives)
// ============================================================================

private fun DrawScope.drawStorybookSkyAndSun(
    sunCenter: Offset,
    sunRadius: Float,
    sunSpin: Float,
    cloudDrift: Float,
    skyTop: Color = Color(0xFF38BDF8),
    skyMid: Color = Color(0xFFBAE6FD),
    skyBottom: Color = Color(0xFFECFDF5)
) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(skyTop, skyMid, skyBottom)))

    // هالة الشمس المتوهجة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF7B2).copy(alpha = 0.82f),
                Color(0xFFFDE047).copy(alpha = 0.30f),
                Color.Transparent
            ),
            center = sunCenter,
            radius = sunRadius * 2.2f
        ),
        radius = sunRadius * 2.2f,
        center = sunCenter
    )
    // أشعة شمس دوّارة ناعمة
    rotate(degrees = sunSpin, pivot = sunCenter) {
        val rays = 12
        for (i in 0 until rays) {
            val a = i * (2.0 * PI / rays)
            val p1 = Offset(sunCenter.x + (sunRadius * 1.15f * cos(a)).toFloat(), sunCenter.y + (sunRadius * 1.15f * sin(a)).toFloat())
            val p2 = Offset(sunCenter.x + (sunRadius * 1.58f * cos(a)).toFloat(), sunCenter.y + (sunRadius * 1.58f * sin(a)).toFloat())
            drawLine(
                color = Color(0xFFFDE047).copy(alpha = 0.85f),
                start = p1,
                end = p2,
                strokeWidth = sunRadius * 0.18f,
                cap = StrokeCap.Round
            )
        }
    }
    // قرص الشمس المتدرج ثلاثي الإحساس
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFFEF08A), ReadingColors.SunYellow, Color(0xFFF59E0B)),
            center = Offset(sunCenter.x - sunRadius * 0.25f, sunCenter.y - sunRadius * 0.25f),
            radius = sunRadius * 1.35f
        ),
        radius = sunRadius,
        center = sunCenter
    )

    // غيمتان متعددة الطبقات تطفوان بانسيابية
    val c1x = ((cloudDrift * 1.3f) % 1.3f - 0.15f) * w
    val c2x = (((cloudDrift + 0.52f) * 1.25f) % 1.25f - 0.12f) * w
    drawVolumetricCloud(Offset(c1x, h * 0.18f), minOf(w, h) * 0.16f, alpha = 0.94f)
    drawVolumetricCloud(Offset(c2x, h * 0.27f), minOf(w, h) * 0.12f, alpha = 0.84f)
}

private fun DrawScope.drawVolumetricCloud(center: Offset, widthPx: Float, alpha: Float) {
    val r = widthPx * 0.30f
    // ظل سفلي لطيف للغيمة
    drawOval(
        color = Color(0xFF7DD3FC).copy(alpha = alpha * 0.35f),
        topLeft = Offset(center.x - widthPx * 0.48f, center.y + r * 0.18f),
        size = Size(widthPx * 0.96f, r * 0.92f)
    )
    val puffs = listOf(
        Offset(center.x - r * 0.95f, center.y + r * 0.12f) to r * 0.78f,
        Offset(center.x, center.y - r * 0.18f) to r * 1.05f,
        Offset(center.x + r * 0.95f, center.y + r * 0.12f) to r * 0.80f
    )
    puffs.forEach { (pt, rad) ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = alpha), Color(0xFFE0F2FE).copy(alpha = alpha)),
                center = Offset(pt.x - rad * 0.2f, pt.y - rad * 0.3f),
                radius = rad * 1.3f
            ),
            radius = rad,
            center = pt
        )
    }
}

private fun DrawScope.drawLayeredRollingHills(
    backColorTop: Color,
    backColorBottom: Color,
    frontColorTop: Color,
    frontColorBottom: Color,
    horizonY: Float
) {
    val w = size.width
    val h = size.height
    val backHill = Path().apply {
        moveTo(0f, horizonY + h * 0.04f)
        cubicTo(w * 0.26f, horizonY - h * 0.10f, w * 0.65f, horizonY + h * 0.05f, w, horizonY - h * 0.05f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(backHill, brush = Brush.verticalGradient(listOf(backColorTop, backColorBottom)))

    val frontHill = Path().apply {
        moveTo(0f, horizonY + h * 0.10f)
        cubicTo(w * 0.34f, horizonY + h * 0.01f, w * 0.70f, horizonY + h * 0.14f, w, horizonY + h * 0.04f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(frontHill, brush = Brush.verticalGradient(listOf(frontColorTop, frontColorBottom)))
}

private fun DrawScope.drawLayeredTree(cx: Float, baseY: Float, scale: Float, sway: Float) {
    val trunkH = 66f * scale
    val trunkW = 16f * scale
    // ظل أسفل الشجرة
    drawOval(
        color = Color(0xFF14532D).copy(alpha = 0.22f),
        topLeft = Offset(cx - trunkW * 1.8f, baseY - 6f * scale),
        size = Size(trunkW * 3.6f, 12f * scale)
    )
    // جذع الشجرة المقوّس بتدرج خشبي
    val trunk = Path().apply {
        moveTo(cx - trunkW * 0.7f, baseY)
        quadraticBezierTo(cx - trunkW * 0.35f, baseY - trunkH * 0.5f, cx - trunkW * 0.32f + sway * 2f, baseY - trunkH)
        lineTo(cx + trunkW * 0.32f + sway * 2f, baseY - trunkH)
        quadraticBezierTo(cx + trunkW * 0.35f, baseY - trunkH * 0.5f, cx + trunkW * 0.7f, baseY)
        close()
    }
    drawPath(trunk, brush = Brush.horizontalGradient(listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFF92400E))))

    val topX = cx + sway * 3.5f
    val topY = baseY - trunkH
    val r = 28f * scale
    // طبقة أوراق خلفية داكنة
    drawCircle(Color(0xFF15803D), r * 1.05f, Offset(topX - r * 0.45f, topY + r * 0.1f))
    drawCircle(Color(0xFF15803D), r * 1.00f, Offset(topX + r * 0.48f, topY + r * 0.14f))
    // طبقة أوراق وسطى غنية
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A)), Offset(topX - r * 0.2f, topY - r * 0.3f), r * 1.4f),
        radius = r * 1.15f,
        center = Offset(topX, topY - r * 0.25f)
    )
    // لمعة ضوئية علوية للأوراق
    drawCircle(Color(0xFFBBF7D0).copy(alpha = 0.55f), r * 0.42f, Offset(topX - r * 0.28f, topY - r * 0.55f))
}

private fun DrawScope.drawFloweringBush(cx: Float, baseY: Float, radius: Float, sway: Float) {
    val sx = sway * 2.5f
    drawCircle(Color(0xFF15803D), radius * 0.85f, Offset(cx - radius * 0.6f + sx, baseY - radius * 0.3f))
    drawCircle(Color(0xFF16A34A), radius * 0.90f, Offset(cx + radius * 0.6f + sx, baseY - radius * 0.3f))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF86EFAC), Color(0xFF22C55E))),
        radius = radius,
        center = Offset(cx + sx, baseY - radius * 0.52f)
    )
    // أزهار ملونة صغيرة
    val flowers = listOf(
        Triple(Offset(cx - radius * 0.45f + sx, baseY - radius * 0.55f), Color(0xFFF472B6), radius * 0.22f),
        Triple(Offset(cx + radius * 0.35f + sx, baseY - radius * 0.65f), ReadingColors.SunYellow, radius * 0.20f),
        Triple(Offset(cx + sx, baseY - radius * 0.28f), Color(0xFFFB7185), radius * 0.19f)
    )
    flowers.forEach { (pt, col, fr) ->
        drawCircle(col, fr, pt)
        drawCircle(Color.White, fr * 0.38f, pt)
    }
}

private fun DrawScope.drawStorybookFamilyHouse(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    sway: Float,
    floatCycle: Float
) {
    val wallTop = top + height * 0.34f
    val wallH = height * 0.66f
    val wallLeft = left + width * 0.08f
    val wallW = width * 0.84f

    // ظل البيت على الحديقة
    drawOval(
        color = Color(0xFF14532D).copy(alpha = 0.20f),
        topLeft = Offset(wallLeft - width * 0.04f, top + height - height * 0.06f),
        size = Size(wallW + width * 0.08f, height * 0.12f)
    )

    // مدخنة قرميدية مع دخان ناعم متصاعد
    val chimX = left + width * 0.70f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFC2410C), Color(0xFF7C2D12))),
        topLeft = Offset(chimX, top + height * 0.06f),
        size = Size(width * 0.11f, height * 0.26f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    for (s in 0..1) {
        val p = (floatCycle + s * 0.5f) % 1f
        drawCircle(
            color = Color.White.copy(alpha = (1f - p) * 0.72f),
            radius = width * (0.045f + p * 0.035f),
            center = Offset(chimX + width * 0.055f + sway * 5f, top + height * (0.05f - p * 0.16f))
        )
    }

    // واجهة البيت الكريمية الدافئة مع طبقة تظليل جانبية
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFFBEB), Color(0xFFFEF3C7))),
        topLeft = Offset(wallLeft, wallTop),
        size = Size(wallW, wallH),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = Color(0xFFFDE68A),
        topLeft = Offset(wallLeft, wallTop),
        size = Size(wallW, wallH),
        cornerRadius = CornerRadius(14f, 14f),
        style = Stroke(2.5f)
    )

    // ظل السقف أعلى الواجهة
    drawRect(
        color = Color(0xFFB45309).copy(alpha = 0.14f),
        topLeft = Offset(wallLeft, wallTop),
        size = Size(wallW, height * 0.07f)
    )

    // السقف القرميدي البارز بطبقات قرميد منحنية
    val roofPath = Path().apply {
        moveTo(left, wallTop + height * 0.05f)
        lineTo(left + width * 0.50f, top)
        lineTo(left + width, wallTop + height * 0.05f)
        close()
    }
    drawPath(
        roofPath,
        brush = Brush.verticalGradient(listOf(Color(0xFFFF8A65), Color(0xFFEA580C), Color(0xFFB91C1C)))
    )
    // صفوف القرميد اللامعة
    for (row in 1..2) {
        val ry = top + height * (0.14f + row * 0.10f)
        val halfSpan = width * (0.18f + row * 0.14f)
        drawLine(
            color = Color(0xFFFFEDD5).copy(alpha = 0.35f),
            start = Offset(left + width * 0.50f - halfSpan, ry),
            end = Offset(left + width * 0.50f + halfSpan, ry),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }
    drawPath(roofPath, color = Color(0xFF9A3412), style = Stroke(width = 3.5f, join = StrokeJoin.Round))

    // باب خشبي مقوّس متقن بمقبض ذهبي
    val doorW = wallW * 0.24f
    val doorH = wallH * 0.56f
    val doorX = wallLeft + wallW * 0.38f
    val doorY = wallTop + wallH - doorH
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E))),
        topLeft = Offset(doorX, doorY),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(doorW * 0.45f, doorW * 0.45f)
    )
    drawRoundRect(
        color = Color(0xFFFDE68A),
        topLeft = Offset(doorX, doorY),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(doorW * 0.45f, doorW * 0.45f),
        style = Stroke(2.5f)
    )
    drawCircle(ReadingColors.SunYellow, doorW * 0.10f, Offset(doorX + doorW * 0.76f, doorY + doorH * 0.55f))

    // نافذتان مضيئتان بإطار أبيض ولمعة زجاجية وحوض زهور
    val winW = wallW * 0.21f
    val winH = wallH * 0.30f
    val winY = wallTop + wallH * 0.22f
    listOf(wallLeft + wallW * 0.10f, wallLeft + wallW * 0.69f).forEach { wx ->
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFFFF7B2), Color(0xFF7DD3FC), Color(0xFF38BDF8))),
            topLeft = Offset(wx, winY),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(9f, 9f)
        )
        drawLine(Color.White, Offset(wx + winW * 0.5f, winY), Offset(wx + winW * 0.5f, winY + winH), 2.5f)
        drawLine(Color.White, Offset(wx, winY + winH * 0.5f), Offset(wx + winW, winY + winH * 0.5f), 2.5f)
        drawRoundRect(Color.White, Offset(wx, winY), Size(winW, winH), CornerRadius(9f, 9f), style = Stroke(3f))
        // حوض زهور لطيف أسفل النافذة
        drawRoundRect(Color(0xFFEA580C), Offset(wx - 2f, winY + winH + 1f), Size(winW + 4f, winH * 0.22f), CornerRadius(4f, 4f))
    }
}

private fun DrawScope.drawStorybookSchoolBuilding(
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    // ظل المبنى
    drawOval(
        color = Color(0xFF14532D).copy(alpha = 0.20f),
        topLeft = Offset(left - width * 0.03f, top + height - height * 0.05f),
        size = Size(width * 1.06f, height * 0.11f)
    )
    // الجناحان الجانبيان
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFEF3C7))),
        topLeft = Offset(left, top + height * 0.24f),
        size = Size(width, height * 0.76f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // الواجهة المركزية البارزة
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A))),
        topLeft = Offset(left + width * 0.28f, top + height * 0.12f),
        size = Size(width * 0.44f, height * 0.88f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // سقف أخضر زمردي بارز بلمعة
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF047857))),
        topLeft = Offset(left - width * 0.03f, top + height * 0.18f),
        size = Size(width * 1.06f, height * 0.11f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    val pediment = Path().apply {
        moveTo(left + width * 0.24f, top + height * 0.18f)
        lineTo(left + width * 0.50f, top)
        lineTo(left + width * 0.76f, top + height * 0.18f)
        close()
    }
    drawPath(pediment, brush = Brush.verticalGradient(listOf(Color(0xFF10B981), Color(0xFF047857))))
    // ساعة مدرسية دائرية ذهبية في أعلى الواجهة
    val clockCenter = Offset(left + width * 0.50f, top + height * 0.16f)
    drawCircle(Color.White, width * 0.055f, clockCenter)
    drawCircle(ReadingColors.SunYellow, width * 0.055f, clockCenter, style = Stroke(3.2f))
    drawLine(ReadingColors.InkDark, clockCenter, Offset(clockCenter.x, clockCenter.y - width * 0.035f), 2.5f, StrokeCap.Round)
    drawLine(ReadingColors.InkDark, clockCenter, Offset(clockCenter.x + width * 0.025f, clockCenter.y), 2.5f, StrokeCap.Round)

    // نوافذ متعددة مضيئة بلمعة زجاجية
    val winW = width * 0.14f
    val winH = height * 0.20f
    val winXs = listOf(left + width * 0.08f, left + width * 0.78f)
    val winYs = listOf(top + height * 0.36f, top + height * 0.64f)
    winXs.forEach { wx ->
        winYs.forEach { wy ->
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8))),
                topLeft = Offset(wx, wy),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawLine(Color.White, Offset(wx + winW * 0.5f, wy), Offset(wx + winW * 0.5f, wy + winH), 2f)
            drawRoundRect(Color.White, Offset(wx, wy), Size(winW, winH), CornerRadius(7f, 7f), style = Stroke(2.5f))
        }
    }

    // بوابة المدرسة المقوّسة ودرجات الدخول
    val gateW = width * 0.24f
    val gateH = height * 0.44f
    val gateX = left + width * 0.38f
    val gateY = top + height - gateH
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E))),
        topLeft = Offset(gateX, gateY),
        size = Size(gateW, gateH),
        cornerRadius = CornerRadius(gateW * 0.48f, gateW * 0.48f)
    )
    drawLine(Color(0xFF78350F), Offset(gateX + gateW * 0.5f, gateY + gateH * 0.1f), Offset(gateX + gateW * 0.5f, gateY + gateH), 2.5f)
    drawRoundRect(Color(0xFFE2E8F0), Offset(gateX - width * 0.04f, top + height - height * 0.05f), Size(gateW + width * 0.08f, height * 0.06f), CornerRadius(6f, 6f))
}

// ملاحظة: يتم رسم خريطة العراق الحقيقية الموحدة عبر drawIraqAccurateMap في IraqAccurateMapVector.kt

/**
 * علم العراق الرسمي مرفرفاً بتموّج فيكتور متصل وواقعي (أحمر، أبيض تتوسطه عبارة "الله أكبر"
 * بالخط الأخضر الواضح، أسود) مع لمعة طيات قماش حقيقية وسارية معدنية بقمة ذهبية.
 */
private fun DrawScope.drawWavingIraqiFlag(
    poleX: Float,
    topY: Float,
    bottomY: Float,
    flagWidth: Float,
    flagHeight: Float,
    phase: Float
) {
    // السارية المعدنية بلمعة وتاج كروي ذهبي
    drawLine(Color(0xFF475569), Offset(poleX, topY), Offset(poleX, bottomY), 6.5f, StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), Offset(poleX - 1.2f, topY + 2f), Offset(poleX - 1.2f, bottomY - 2f), 2.2f, StrokeCap.Round)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White, ReadingColors.SunYellow, Color(0xFFB45309))),
        radius = 7f,
        center = Offset(poleX, topY)
    )

    val stripeH = flagHeight / 3f
    val startY = topY + 5f
    val segments = 18
    val maxAmp = flagHeight * 0.11f

    fun waveYOffset(u: Float): Float {
        // السارية ثابتة (u = 0) والتموّج يزداد طبيعياً نحو الطرف الحر
        return sin(phase - u * 4.4f) * maxAmp * u
    }

    fun buildWavingStripe(y0: Float, hStripe: Float): Path = Path().apply {
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val x = poleX + 3f + u * flagWidth
            val y = y0 + waveYOffset(u)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        for (i in segments downTo 0) {
            val u = i.toFloat() / segments
            val x = poleX + 3f + u * flagWidth
            val y = y0 + hStripe + waveYOffset(u)
            lineTo(x, y)
        }
        close()
    }

    // الألوان الرسمية للعلم العراقي
    drawPath(buildWavingStripe(startY, stripeH), color = Color(0xFFCE1126))
    drawPath(buildWavingStripe(startY + stripeH, stripeH), color = Color.White)
    drawPath(buildWavingStripe(startY + stripeH * 2f, stripeH), color = Color(0xFF0F172A))

    // لمعة وتظليل طيّات القماش المتموّجة لإحساس شبه ثلاثي الأبعاد
    for (i in 0 until segments) {
        val u1 = i.toFloat() / segments
        val u2 = (i + 1).toFloat() / segments
        val slope = cos(phase - ((u1 + u2) * 0.5f) * 4.4f)
        val shadeAlpha = (slope * 0.14f).coerceIn(-0.14f, 0.14f)
        if (shadeAlpha != 0f) {
            val x1 = poleX + 3f + u1 * flagWidth
            val x2 = poleX + 3f + u2 * flagWidth
            val y1 = startY + waveYOffset(u1)
            val y2 = startY + waveYOffset(u2)
            val strip = Path().apply {
                moveTo(x1, y1)
                lineTo(x2, y2)
                lineTo(x2, y2 + flagHeight)
                lineTo(x1, y1 + flagHeight)
                close()
            }
            drawPath(
                strip,
                color = if (shadeAlpha > 0f) Color.White.copy(alpha = shadeAlpha) else Color.Black.copy(alpha = -shadeAlpha)
            )
        }
    }

    // عبارة "الله أكبر" بالخط العربي الأخضر الرسمي الواضح وسط الشريط الأبيض وتتحرك مع الموجة
    val midU = 0.50f
    val textX = poleX + 3f + flagWidth * midU
    val textY = startY + stripeH * 1.50f + waveYOffset(midU)
    val slopeDeg = (cos(phase - midU * 4.4f) * -6.5f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFF007A3D).toArgb()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = (stripeH * 0.72f).coerceIn(10f, 22f)
    }
    val fm = paint.fontMetrics
    val baselineOffset = -(fm.ascent + fm.descent) * 0.5f

    drawContext.canvas.nativeCanvas.apply {
        save()
        rotate(slopeDeg, textX, textY)
        drawText("الله أكبر", textX, textY + baselineOffset, paint)
        restore()
    }
}

/**
 * نخلة عراقية باسقة متعددة الطبقات بجذع محفور وعذوق تمر ذهبية وسعف ريشي متقن يتمايل مع النسيم.
 */
private fun DrawScope.drawStorybookPalmTree(
    baseX: Float,
    baseY: Float,
    height: Float,
    sway: Float
) {
    val topX = baseX + sway * 7f
    val topY = baseY - height
    val baseHalfW = (height * 0.068f).coerceIn(5.5f, 11f)
    val topHalfW = baseHalfW * 0.48f

    // جذع النخلة المقوّس
    val trunk = Path().apply {
        moveTo(baseX - baseHalfW, baseY)
        quadraticBezierTo(baseX - baseHalfW * 0.3f + sway * 3f, baseY - height * 0.52f, topX - topHalfW, topY)
        lineTo(topX + topHalfW, topY)
        quadraticBezierTo(baseX + baseHalfW * 0.5f + sway * 3f, baseY - height * 0.52f, baseX + baseHalfW, baseY)
        close()
    }
    drawPath(trunk, brush = Brush.horizontalGradient(listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFF92400E))))

    // خطوط الكَرَب المائلة على جذع النخلة
    val rings = 6
    for (i in 1 until rings) {
        val t = i.toFloat() / rings
        val rx = baseX + (topX - baseX) * t
        val ry = baseY - height * t
        val hw = baseHalfW * (1f - t * 0.45f)
        drawLine(Color(0xFF78350F).copy(alpha = 0.65f), Offset(rx - hw, ry), Offset(rx + hw, ry - 3f), 2.2f, StrokeCap.Round)
    }

    // عذوق التمر الذهبية اللامعة
    listOf(-1f, 1f).forEach { dir ->
        val cx = topX + dir * topHalfW * 2.1f
        val cy = topY + height * 0.08f
        drawLine(Color(0xFFB45309), Offset(topX, topY + 2f), Offset(cx, cy), 2.5f)
        drawCircle(Color(0xFFD97706), topHalfW * 1.15f, Offset(cx, cy + 4f))
        drawCircle(ReadingColors.SunYellow, topHalfW * 0.9f, Offset(cx - dir * 2f, cy))
        drawCircle(Color(0xFFFEF08A), topHalfW * 0.4f, Offset(cx - dir * 2.5f, cy - 1.5f))
    }

    // سعف النخيل الريشي متعدد الطبقات
    val fronds = listOf(
        Triple(-165.0, 0.46f, Color(0xFF15803D)),
        Triple(-135.0, 0.50f, Color(0xFF16A34A)),
        Triple(-105.0, 0.45f, Color(0xFF22C55E)),
        Triple(-75.0, 0.45f, Color(0xFF22C55E)),
        Triple(-45.0, 0.50f, Color(0xFF16A34A)),
        Triple(-15.0, 0.46f, Color(0xFF15803D)),
        Triple(16.0, 0.36f, Color(0xFF15803D)),
        Triple(164.0, 0.36f, Color(0xFF15803D))
    )
    fronds.forEach { (deg, lenFrac, frondColor) ->
        val rad = deg * PI / 180.0
        val len = height * lenFrac
        val endX = topX + (len * cos(rad)).toFloat() + sway * 4f
        val endY = topY + (len * sin(rad)).toFloat() + len * 0.28f
        val ctrlX = topX + (len * 0.52f * cos(rad)).toFloat()
        val ctrlY = topY + (len * 0.52f * sin(rad)).toFloat() - len * 0.18f

        // ورقة السعفة العريضة المقوّسة
        val blade = Path().apply {
            moveTo(topX, topY)
            quadraticBezierTo(ctrlX, ctrlY - len * 0.14f, endX, endY)
            quadraticBezierTo(ctrlX, ctrlY + len * 0.13f, topX, topY)
            close()
        }
        drawPath(blade, brush = Brush.linearGradient(listOf(frondColor, Color(0xFF4ADE80))))
        // عرق السعفة الوسطي المضيء
        val spine = Path().apply {
            moveTo(topX, topY)
            quadraticBezierTo(ctrlX, ctrlY, endX, endY)
        }
        drawPath(spine, color = Color(0xFFBBF7D0).copy(alpha = 0.65f), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    }
}

/**
 * شخصية طفولية/تربوية راقية بأسلوب كتب الأطفال (Storybook Character):
 * تظليل جسم وملابس، عنق، وجه بيضاوي متدرج، أذنان، شعر/حجاب مفصّل بلمعة،
 * عينان لامعتان ترمشان مع بؤبؤ ولمعتين ضوئيتين، خدود وردية، ابتسامة معبّرة، ويد تلوّح وحقيبة مدرسية.
 */
internal fun DrawScope.drawStorybookCharacter(
    cx: Float,
    baseY: Float,
    height: Float,
    kind: StorybookCharacterKind,
    shirtTop: Color,
    shirtBottom: Color,
    isBlinking: Boolean,
    waveAngle: Float = 0f,
    hasBackpack: Boolean = false,
    backpackColor: Color = Color(0xFFEF4444)
) {
    val headR = height * 0.245f
    val headCy = baseY - height * 0.72f
    val shoulderY = headCy + headR * 1.15f
    val hipY = baseY - height * 0.22f

    // ظل ناعم تحت القدمين
    drawOval(
        color = Color(0xFF0F172A).copy(alpha = 0.16f),
        topLeft = Offset(cx - headR * 1.05f, baseY - headR * 0.24f),
        size = Size(headR * 2.1f, headR * 0.42f)
    )

    // حقيبة مدرسية ثلاثية الإحساس خلف الكتفين (للتلاميذ)
    if (hasBackpack) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(backpackColor, backpackColor.copy(alpha = 0.75f))),
            topLeft = Offset(cx - headR * 1.18f, shoulderY - headR * 0.08f),
            size = Size(headR * 2.36f, (hipY - shoulderY) * 1.05f),
            cornerRadius = CornerRadius(headR * 0.42f, headR * 0.42f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(cx - headR * 1.18f, shoulderY - headR * 0.08f),
            size = Size(headR * 2.36f, (hipY - shoulderY) * 1.05f),
            cornerRadius = CornerRadius(headR * 0.42f, headR * 0.42f),
            style = Stroke(2f)
        )
    }

    // القدمان والحذاءان
    val legColor = when (kind) {
        StorybookCharacterKind.FATHER, StorybookCharacterKind.TEACHER -> Color(0xFF334155)
        StorybookCharacterKind.MOTHER, StorybookCharacterKind.GRANDMA -> shirtBottom
        else -> Color(0xFF1E3A8A)
    }
    drawRoundRect(legColor, Offset(cx - headR * 0.56f, hipY - 4f), Size(headR * 0.40f, baseY - hipY), CornerRadius(6f, 6f))
    drawRoundRect(legColor, Offset(cx + headR * 0.16f, hipY - 4f), Size(headR * 0.40f, baseY - hipY), CornerRadius(6f, 6f))
    drawOval(Color(0xFF1E293B), Offset(cx - headR * 0.68f, baseY - headR * 0.30f), Size(headR * 0.58f, headR * 0.30f))
    drawOval(Color(0xFF1E293B), Offset(cx + headR * 0.10f, baseY - headR * 0.30f), Size(headR * 0.58f, headR * 0.30f))

    // الذراع اليسرى واليمنى (اليمنى تلوّح بحيوية)
    val leftShoulder = Offset(cx - headR * 0.78f, shoulderY + headR * 0.22f)
    val rightShoulder = Offset(cx + headR * 0.78f, shoulderY + headR * 0.22f)
    drawLine(shirtBottom, leftShoulder, Offset(cx - headR * 1.08f, hipY - headR * 0.08f), headR * 0.34f, StrokeCap.Round)
    drawCircle(Color(0xFFFCD9B6), headR * 0.20f, Offset(cx - headR * 1.08f, hipY - headR * 0.06f))

    rotate(degrees = -24f + waveAngle, pivot = rightShoulder) {
        drawLine(shirtTop, rightShoulder, Offset(rightShoulder.x + headR * 0.68f, rightShoulder.y - headR * 0.38f), headR * 0.34f, StrokeCap.Round)
        drawCircle(Color(0xFFFCD9B6), headR * 0.21f, Offset(rightShoulder.x + headR * 0.72f, rightShoulder.y - headR * 0.42f))
    }

    // جسم الملابس بتدرج ناعم وياقة بيضاء أنيقة
    val torso = Path().apply {
        val bottomHalfW = if (kind == StorybookCharacterKind.GIRL || kind == StorybookCharacterKind.MOTHER || kind == StorybookCharacterKind.GRANDMA) {
            headR * 1.24f
        } else {
            headR * 0.96f
        }
        moveTo(cx - headR * 0.82f, shoulderY)
        quadraticBezierTo(cx, shoulderY - headR * 0.22f, cx + headR * 0.82f, shoulderY)
        lineTo(cx + bottomHalfW, hipY + headR * 0.18f)
        quadraticBezierTo(cx, hipY + headR * 0.30f, cx - bottomHalfW, hipY + headR * 0.18f)
        close()
    }
    drawPath(torso, brush = Brush.verticalGradient(listOf(shirtTop, shirtBottom)))
    // ياقة قميص بيضاء لطيفة
    val collar = Path().apply {
        moveTo(cx - headR * 0.36f, shoulderY - headR * 0.05f)
        lineTo(cx, shoulderY + headR * 0.34f)
        lineTo(cx + headR * 0.36f, shoulderY - headR * 0.05f)
    }
    drawPath(collar, color = Color.White.copy(alpha = 0.88f), style = Stroke(width = headR * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // أحزمة الحقيبة المدرسية فوق الكتفين
    if (hasBackpack) {
        drawLine(ReadingColors.SunYellow, Offset(cx - headR * 0.56f, shoulderY), Offset(cx - headR * 0.62f, hipY - headR * 0.15f), headR * 0.14f, StrokeCap.Round)
        drawLine(ReadingColors.SunYellow, Offset(cx + headR * 0.56f, shoulderY), Offset(cx + headR * 0.62f, hipY - headR * 0.15f), headR * 0.14f, StrokeCap.Round)
    }

    // الرقبة
    drawRoundRect(
        color = Color(0xFFF6C69C),
        topLeft = Offset(cx - headR * 0.22f, headCy + headR * 0.72f),
        size = Size(headR * 0.44f, headR * 0.48f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // خلفية الشعر / الحجاب حسب الشخصية
    val hairMain = when (kind) {
        StorybookCharacterKind.GRANDMA -> Color(0xFFE2E8F0)
        StorybookCharacterKind.GIRL -> Color(0xFF451A03)
        StorybookCharacterKind.MOTHER -> Color(0xFF7C2D12)
        else -> Color(0xFF1E293B)
    }
    if (kind == StorybookCharacterKind.MOTHER || kind == StorybookCharacterKind.GRANDMA) {
        // طرحة / حجاب ناعم ملون ومنسدل بجمال
        val scarfColorTop = if (kind == StorybookCharacterKind.GRANDMA) Color(0xFFE2E8F0) else Color(0xFFFDF2F8)
        val scarfColorBot = if (kind == StorybookCharacterKind.GRANDMA) Color(0xFFCBD5E1) else Color(0xFFFBCFE8)
        drawCircle(
            brush = Brush.verticalGradient(listOf(scarfColorTop, scarfColorBot)),
            radius = headR * 1.18f,
            center = Offset(cx, headCy + headR * 0.08f)
        )
    } else if (kind == StorybookCharacterKind.GIRL) {
        // ضفيرتان جانبيتان لطيفان مع شريطتين ملونتين
        drawCircle(hairMain, headR * 0.44f, Offset(cx - headR * 1.02f, headCy + headR * 0.12f))
        drawCircle(hairMain, headR * 0.44f, Offset(cx + headR * 1.02f, headCy + headR * 0.12f))
        drawCircle(ReadingColors.SunYellow, headR * 0.18f, Offset(cx - headR * 0.88f, headCy - headR * 0.16f))
        drawCircle(ReadingColors.SunYellow, headR * 0.18f, Offset(cx + headR * 0.88f, headCy - headR * 0.16f))
    }

    // الأذنان اللطيفتان
    drawCircle(Color(0xFFF6C69C), headR * 0.22f, Offset(cx - headR * 0.94f, headCy + headR * 0.06f))
    drawCircle(Color(0xFFF6C69C), headR * 0.22f, Offset(cx + headR * 0.94f, headCy + headR * 0.06f))

    // الوجه المتدرج بنعومة ثلاثية الإحساس
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF1E6), Color(0xFFFED7AA), Color(0xFFFDBA74)),
            center = Offset(cx - headR * 0.22f, headCy - headR * 0.20f),
            radius = headR * 1.35f
        ),
        topLeft = Offset(cx - headR * 0.95f, headCy - headR * 0.96f),
        size = Size(headR * 1.90f, headR * 1.98f)
    )

    // خصلات الشعر الأمامية اللامعة
    val bangs = Path().apply {
        moveTo(cx - headR * 0.96f, headCy - headR * 0.12f)
        cubicTo(cx - headR * 0.98f, headCy - headR * 1.16f, cx + headR * 0.98f, headCy - headR * 1.16f, cx + headR * 0.96f, headCy - headR * 0.12f)
        quadraticBezierTo(cx + headR * 0.45f, headCy - headR * 0.56f, cx, headCy - headR * 0.42f)
        quadraticBezierTo(cx - headR * 0.45f, headCy - headR * 0.60f, cx - headR * 0.96f, headCy - headR * 0.12f)
        close()
    }
    drawPath(bangs, color = hairMain)
    // لمعة ناعمة على الشعر
    drawLine(
        color = Color.White.copy(alpha = 0.30f),
        start = Offset(cx - headR * 0.45f, headCy - headR * 0.72f),
        end = Offset(cx + headR * 0.10f, headCy - headR * 0.80f),
        strokeWidth = headR * 0.12f,
        cap = StrokeCap.Round
    )

    // الحاجبان اللطيفان
    val browStroke = Stroke(width = (headR * 0.085f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
    drawArc(hairMain, 200f, 140f, false, Offset(cx - headR * 0.56f, headCy - headR * 0.34f), Size(headR * 0.36f, headR * 0.18f), style = browStroke)
    drawArc(hairMain, 200f, 140f, false, Offset(cx + headR * 0.20f, headCy - headR * 0.34f), Size(headR * 0.36f, headR * 0.18f), style = browStroke)

    // العينان اللامعتان (مع حركة رمش طبيعية)
    val leftEye = Offset(cx - headR * 0.36f, headCy + headR * 0.02f)
    val rightEye = Offset(cx + headR * 0.36f, headCy + headR * 0.02f)
    val eyeR = headR * 0.20f
    if (isBlinking) {
        val blinkStroke = Stroke(width = (headR * 0.10f).coerceAtLeast(2f), cap = StrokeCap.Round)
        listOf(leftEye, rightEye).forEach { ec ->
            val arc = Path().apply {
                moveTo(ec.x - eyeR, ec.y)
                quadraticBezierTo(ec.x, ec.y - eyeR * 0.85f, ec.x + eyeR, ec.y)
            }
            drawPath(arc, color = Color(0xFF1E293B), style = blinkStroke)
        }
    } else {
        listOf(leftEye, rightEye).forEach { ec ->
            drawCircle(Color.White, eyeR, ec)
            drawCircle(Color(0xFF3E2723), eyeR * 0.68f, ec)
            drawCircle(Color(0xFF0F172A), eyeR * 0.42f, ec)
            // لمعتان بيضاوان مشرقتان داخل العين
            drawCircle(Color.White, eyeR * 0.26f, Offset(ec.x - eyeR * 0.26f, ec.y - eyeR * 0.26f))
            drawCircle(Color.White.copy(alpha = 0.8f), eyeR * 0.12f, Offset(ec.x + eyeR * 0.22f, ec.y + eyeR * 0.22f))
        }
    }

    // نظارة لطيفة للجدة أو المعلم
    if (kind == StorybookCharacterKind.GRANDMA || kind == StorybookCharacterKind.TEACHER) {
        val gCol = if (kind == StorybookCharacterKind.GRANDMA) Color(0xFFD97706) else Color(0xFF1E293B)
        drawCircle(gCol, eyeR * 1.28f, leftEye, style = Stroke(width = (headR * 0.08f).coerceAtLeast(1.8f)))
        drawCircle(gCol, eyeR * 1.28f, rightEye, style = Stroke(width = (headR * 0.08f).coerceAtLeast(1.8f)))
        drawLine(gCol, Offset(leftEye.x + eyeR * 1.25f, leftEye.y), Offset(rightEye.x - eyeR * 1.25f, rightEye.y), (headR * 0.08f).coerceAtLeast(1.8f))
    }

    // خدان ورديان متوردان ناعمان
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFB7185).copy(alpha = 0.48f), Color.Transparent)),
        radius = headR * 0.28f,
        center = Offset(cx - headR * 0.56f, headCy + headR * 0.30f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFB7185).copy(alpha = 0.48f), Color.Transparent)),
        radius = headR * 0.28f,
        center = Offset(cx + headR * 0.56f, headCy + headR * 0.30f)
    )

    // أنف صغير لطيف + ابتسامة دافئة معبّرة
    drawCircle(Color(0xFFE59866), headR * 0.07f, Offset(cx, headCy + headR * 0.22f))
    val smile = Path().apply {
        moveTo(cx - headR * 0.32f, headCy + headR * 0.42f)
        quadraticBezierTo(cx, headCy + headR * 0.72f, cx + headR * 0.32f, headCy + headR * 0.42f)
    }
    drawPath(smile, color = Color(0xFFBE123C), style = Stroke(width = (headR * 0.11f).coerceAtLeast(2.2f), cap = StrokeCap.Round))
}

private fun DrawScope.drawStorybookClassroomBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFFE0F2FE), Color(0xFFFFFBEB), Color(0xFFFEF3C7))))
    // شريط خشبي أسفل جدار الصف
    drawRect(Color(0xFFFDE68A), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
    drawLine(Color(0xFFD97706).copy(alpha = 0.4f), Offset(0f, h * 0.72f), Offset(w, h * 0.72f), 4f)
}

private fun DrawScope.drawEmbossedChalkboard(left: Float, top: Float, width: Float, height: Float) {
    // ظل السبورة على الجدار
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.14f),
        topLeft = Offset(left + 4f, top + 6f),
        size = Size(width, height),
        cornerRadius = CornerRadius(18f, 18f)
    )
    // إطار خشبي دافئ بارز
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFF92400E), Color(0xFFB45309))),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(18f, 18f)
    )
    // سطح السبورة الزمردي الداكن بلمعة ناعمة
    val inset = 8f
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF064E3B))),
        topLeft = Offset(left + inset, top + inset),
        size = Size(width - inset * 2f, height - inset * 2f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // رف الطباشير السفلي
    drawRoundRect(
        color = Color(0xFF78350F),
        topLeft = Offset(left + width * 0.14f, top + height - 4f),
        size = Size(width * 0.72f, 10f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawRoundRect(Color.White, Offset(left + width * 0.24f, top + height - 8f), Size(width * 0.08f, 5f), CornerRadius(3f, 3f))
    drawRoundRect(ReadingColors.SunYellow, Offset(left + width * 0.36f, top + height - 8f), Size(width * 0.06f, 5f), CornerRadius(3f, 3f))
}

private fun DrawScope.drawEmbossedDesk(left: Float, top: Float, width: Float, height: Float) {
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F))),
        topLeft = Offset(left + width * 0.08f, top + height * 0.25f),
        size = Size(width * 0.84f, height * 0.75f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
        topLeft = Offset(left, top),
        size = Size(width, height * 0.32f),
        cornerRadius = CornerRadius(10f, 10f)
    )
}

private fun DrawScope.drawOpenStorybook(center: Offset, bookW: Float, bookH: Float) {
    val cover = Path().apply {
        moveTo(center.x - bookW * 0.54f, center.y - bookH * 0.25f)
        lineTo(center.x + bookW * 0.54f, center.y - bookH * 0.25f)
        lineTo(center.x + bookW * 0.50f, center.y + bookH * 0.45f)
        lineTo(center.x - bookW * 0.50f, center.y + bookH * 0.45f)
        close()
    }
    drawPath(cover, color = Color(0xFFEA580C))
    val leftPage = Path().apply {
        moveTo(center.x, center.y - bookH * 0.28f)
        quadraticBezierTo(center.x - bookW * 0.28f, center.y - bookH * 0.52f, center.x - bookW * 0.48f, center.y - bookH * 0.24f)
        lineTo(center.x - bookW * 0.44f, center.y + bookH * 0.36f)
        quadraticBezierTo(center.x - bookW * 0.24f, center.y + bookH * 0.16f, center.x, center.y + bookH * 0.38f)
        close()
    }
    val rightPage = Path().apply {
        moveTo(center.x, center.y - bookH * 0.28f)
        quadraticBezierTo(center.x + bookW * 0.28f, center.y - bookH * 0.52f, center.x + bookW * 0.48f, center.y - bookH * 0.24f)
        lineTo(center.x + bookW * 0.44f, center.y + bookH * 0.36f)
        quadraticBezierTo(center.x + bookW * 0.24f, center.y + bookH * 0.16f, center.x, center.y + bookH * 0.38f)
        close()
    }
    drawPath(leftPage, color = Color.White)
    drawPath(rightPage, color = Color(0xFFFFFBEB))
    drawLine(Color(0xFF38BDF8), Offset(center.x - bookW * 0.34f, center.y - bookH * 0.04f), Offset(center.x - bookW * 0.10f, center.y - bookH * 0.04f), 3f, StrokeCap.Round)
    drawLine(Color(0xFF22C55E), Offset(center.x + bookW * 0.10f, center.y - bookH * 0.04f), Offset(center.x + bookW * 0.34f, center.y - bookH * 0.04f), 3f, StrokeCap.Round)
}

private fun DrawScope.drawStorybookButterfly(
    center: Offset,
    sizePx: Float,
    wingTop: Color,
    wingBottom: Color,
    flap: Float
) {
    val squeeze = (0.62f + 0.38f * (flap / 18f)).coerceIn(0.35f, 1f)
    // الأجنحة الأربعة المتدرجة
    drawOval(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f), wingTop)),
        topLeft = Offset(center.x - sizePx * squeeze, center.y - sizePx * 0.65f),
        size = Size(sizePx * 0.95f * squeeze, sizePx * 0.78f)
    )
    drawOval(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f), wingTop)),
        topLeft = Offset(center.x + sizePx * 0.05f, center.y - sizePx * 0.65f),
        size = Size(sizePx * 0.95f * squeeze, sizePx * 0.78f)
    )
    drawOval(
        color = wingBottom,
        topLeft = Offset(center.x - sizePx * 0.75f * squeeze, center.y + sizePx * 0.02f),
        size = Size(sizePx * 0.70f * squeeze, sizePx * 0.58f)
    )
    drawOval(
        color = wingBottom,
        topLeft = Offset(center.x + sizePx * 0.05f, center.y + sizePx * 0.02f),
        size = Size(sizePx * 0.70f * squeeze, sizePx * 0.58f)
    )
    // جسم الفراشة وقرناها
    drawRoundRect(Color(0xFF334155), Offset(center.x - sizePx * 0.10f, center.y - sizePx * 0.42f), Size(sizePx * 0.20f, sizePx * 0.92f), CornerRadius(6f, 6f))
}

private fun DrawScope.drawStorybookFlyingBee(center: Offset, sizePx: Float, wingFlap: Float) {
    // الجناحان الشفافان اللذان يرفرفان بسرعة ناعمة
    rotate(degrees = wingFlap, pivot = Offset(center.x - sizePx * 0.12f, center.y - sizePx * 0.18f)) {
        drawOval(
            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.92f), Color(0xFF67E8F9).copy(alpha = 0.58f))),
            topLeft = Offset(center.x - sizePx * 0.55f, center.y - sizePx * 0.76f),
            size = Size(sizePx * 0.52f, sizePx * 0.58f)
        )
    }
    rotate(degrees = -wingFlap, pivot = Offset(center.x + sizePx * 0.12f, center.y - sizePx * 0.18f)) {
        drawOval(
            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.92f), Color(0xFF67E8F9).copy(alpha = 0.58f))),
            topLeft = Offset(center.x + sizePx * 0.04f, center.y - sizePx * 0.76f),
            size = Size(sizePx * 0.52f, sizePx * 0.58f)
        )
    }
    // جسم النحلة الذهبي الممتلئ
    drawOval(
        brush = Brush.radialGradient(listOf(Color(0xFFFEF08A), ReadingColors.SunYellow, Color(0xFFD97706))),
        topLeft = Offset(center.x - sizePx * 0.55f, center.y - sizePx * 0.34f),
        size = Size(sizePx * 1.10f, sizePx * 0.74f)
    )
    // شرائط النحلة البنية الدافئة
    drawLine(Color(0xFF451A03), Offset(center.x - sizePx * 0.18f, center.y - sizePx * 0.30f), Offset(center.x - sizePx * 0.18f, center.y + sizePx * 0.36f), sizePx * 0.14f, StrokeCap.Round)
    drawLine(Color(0xFF451A03), Offset(center.x + sizePx * 0.06f, center.y - sizePx * 0.32f), Offset(center.x + sizePx * 0.06f, center.y + sizePx * 0.38f), sizePx * 0.14f, StrokeCap.Round)
    // عين لامعة وخد وردي
    drawCircle(Color.White, sizePx * 0.12f, Offset(center.x + sizePx * 0.32f, center.y - sizePx * 0.06f))
    drawCircle(ReadingColors.InkDark, sizePx * 0.065f, Offset(center.x + sizePx * 0.34f, center.y - sizePx * 0.06f))
    drawCircle(Color.White, sizePx * 0.028f, Offset(center.x + sizePx * 0.32f, center.y - sizePx * 0.09f))
    drawCircle(Color(0xFFFB7185).copy(alpha = 0.55f), sizePx * 0.08f, Offset(center.x + sizePx * 0.28f, center.y + sizePx * 0.12f))
}

private fun DrawScope.drawFestiveBuntingGarland(sway: Float) {
    val w = size.width
    val h = size.height
    val wire = Path().apply {
        moveTo(0f, h * 0.08f)
        quadraticBezierTo(w * 0.50f, h * 0.28f + sway * 5f, w, h * 0.08f)
    }
    drawPath(wire, color = Color(0xFF0284C7), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    val flagCols = listOf(Color(0xFFCE1126), Color.White, Color(0xFF007A3D), ReadingColors.SunYellow, Color(0xFF0EA5E9))
    for (i in 0..8) {
        val t = (i + 0.5f) / 9f
        val x = w * t
        val y = (1f - t) * (1f - t) * h * 0.08f + 2f * (1f - t) * t * (h * 0.28f + sway * 5f) + t * t * h * 0.08f
        val tri = Path().apply {
            moveTo(x - w * 0.036f, y)
            lineTo(x + w * 0.036f, y)
            lineTo(x + sway * 2f, y + h * 0.11f)
            close()
        }
        drawPath(tri, color = flagCols[i % flagCols.size])
        drawPath(tri, color = Color(0xFF0F172A).copy(alpha = 0.14f), style = Stroke(1.5f))
    }
}

private fun DrawScope.drawGlossyBalloon(center: Offset, radius: Float, lightCol: Color, darkCol: Color) {
    // خيط البالون المتموج
    val str = Path().apply {
        moveTo(center.x, center.y + radius * 1.24f)
        quadraticBezierTo(center.x - radius * 0.25f, center.y + radius * 1.75f, center.x + radius * 0.15f, center.y + radius * 2.25f)
    }
    drawPath(str, color = Color(0xFF64748B).copy(alpha = 0.65f), style = Stroke(width = 2.4f, cap = StrokeCap.Round))

    // جسم البالون المتدرج شبه ثلاثي الأبعاد
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.85f), lightCol, darkCol),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f),
            radius = radius * 1.55f
        ),
        topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 1.12f),
        size = Size(radius * 1.84f, radius * 2.24f)
    )
    // لمعة ضوئية منحنية
    val shine = Path().apply {
        moveTo(center.x - radius * 0.52f, center.y - radius * 0.24f)
        quadraticBezierTo(center.x - radius * 0.56f, center.y - radius * 0.72f, center.x - radius * 0.16f, center.y - radius * 0.82f)
    }
    drawPath(shine, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = radius * 0.18f, cap = StrokeCap.Round))
    // عقدة البالون السفلية
    val knot = Path().apply {
        moveTo(center.x, center.y + radius * 1.10f)
        lineTo(center.x - radius * 0.18f, center.y + radius * 1.28f)
        lineTo(center.x + radius * 0.18f, center.y + radius * 1.28f)
        close()
    }
    drawPath(knot, color = darkCol)
}

private fun DrawScope.drawGlossyApple(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFCA5A5), Color(0xFFEF4444), Color(0xFFB91C1C)),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f),
            radius = radius * 1.45f
        ),
        radius = radius,
        center = center
    )
    // لمعة زجاجية
    drawCircle(Color.White.copy(alpha = 0.65f), radius * 0.24f, Offset(center.x - radius * 0.34f, center.y - radius * 0.32f))
    // ساق وورقة خضراء
    drawLine(Color(0xFF78350F), Offset(center.x, center.y - radius * 0.82f), Offset(center.x + radius * 0.12f, center.y - radius * 1.28f), radius * 0.22f, StrokeCap.Round)
    val leaf = Path().apply {
        moveTo(center.x + radius * 0.08f, center.y - radius * 1.05f)
        cubicTo(center.x + radius * 0.75f, center.y - radius * 1.45f, center.x + radius * 0.90f, center.y - radius * 0.82f, center.x + radius * 0.10f, center.y - radius * 0.92f)
        close()
    }
    drawPath(leaf, color = Color(0xFF22C55E))
}

private fun DrawScope.drawGlossyOrange(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFFB923C), Color(0xFFEA580C)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.45f
        ),
        radius = radius,
        center = center
    )
    drawCircle(Color.White.copy(alpha = 0.55f), radius * 0.22f, Offset(center.x - radius * 0.32f, center.y - radius * 0.30f))
    drawCircle(Color(0xFF15803D), radius * 0.16f, Offset(center.x, center.y - radius * 0.90f))
}

private fun DrawScope.drawGlossyCarrot(topCenter: Offset, length: Float) {
    rotate(degrees = 24f, pivot = topCenter) {
        // أوراق الجزر الخضراء
        drawLine(Color(0xFF16A34A), Offset(topCenter.x, topCenter.y), Offset(topCenter.x - length * 0.16f, topCenter.y - length * 0.24f), 4f, StrokeCap.Round)
        drawLine(Color(0xFF22C55E), Offset(topCenter.x, topCenter.y), Offset(topCenter.x, topCenter.y - length * 0.30f), 4f, StrokeCap.Round)
        drawLine(Color(0xFF16A34A), Offset(topCenter.x, topCenter.y), Offset(topCenter.x + length * 0.16f, topCenter.y - length * 0.24f), 4f, StrokeCap.Round)
        val body = Path().apply {
            moveTo(topCenter.x - length * 0.20f, topCenter.y)
            quadraticBezierTo(topCenter.x, topCenter.y - length * 0.08f, topCenter.x + length * 0.20f, topCenter.y)
            lineTo(topCenter.x, topCenter.y + length * 0.84f)
            close()
        }
        drawPath(body, brush = Brush.horizontalGradient(listOf(Color(0xFFFDBA74), Color(0xFFF97316), Color(0xFFC2410C))))
    }
}

private fun DrawScope.drawDetailedToothbrushAndPaste(cx: Float, cy: Float, scaleW: Float, scaleH: Float) {
    // أنبوب معجون أسنان لامع بغطاء أبيض وتموّج نعناعي
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF059669))),
        topLeft = Offset(cx - scaleW * 0.42f, cy + scaleH * 0.08f),
        size = Size(scaleW * 0.64f, scaleH * 0.34f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(cx - scaleW * 0.28f, cy + scaleH * 0.18f), Size(scaleW * 0.34f, scaleH * 0.12f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFFE2E8F0), Offset(cx + scaleW * 0.22f, cy + scaleH * 0.14f), Size(scaleW * 0.14f, scaleH * 0.22f), CornerRadius(5f, 5f))

    // فرشاة أسنان مقوّسة بانسيابية مع شعيرات بيضاء ومعجون نعناعي متموج
    rotate(degrees = -16f, pivot = Offset(cx, cy - scaleH * 0.08f)) {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
            topLeft = Offset(cx - scaleW * 0.46f, cy - scaleH * 0.14f),
            size = Size(scaleW * 0.92f, scaleH * 0.18f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // شعيرات الفرشاة البيضاء
        val brStart = cx + scaleW * 0.16f
        for (b in 0..4) {
            val bx = brStart + b * (scaleW * 0.06f)
            drawLine(Color.White, Offset(bx, cy - scaleH * 0.14f), Offset(bx, cy - scaleH * 0.36f), 4.5f, StrokeCap.Round)
        }
        // خيط معجون نعناعي لطيف فوق الشعيرات
        val paste = Path().apply {
            moveTo(brStart - 2f, cy - scaleH * 0.36f)
            cubicTo(brStart + scaleW * 0.08f, cy - scaleH * 0.56f, brStart + scaleW * 0.22f, cy - scaleH * 0.28f, brStart + scaleW * 0.28f, cy - scaleH * 0.44f)
        }
        drawPath(paste, color = Color(0xFF5EEAD4), style = Stroke(width = 7f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawDetailedHairComb(left: Float, top: Float, width: Float, height: Float) {
    // ظهر المشط المنحني الذهبي اللامع
    val spine = Path().apply {
        moveTo(left, top + height * 0.30f)
        quadraticBezierTo(left + width * 0.50f, top - height * 0.08f, left + width, top + height * 0.30f)
        lineTo(left + width, top + height * 0.46f)
        quadraticBezierTo(left + width * 0.50f, top + height * 0.20f, left, top + height * 0.46f)
        close()
    }
    drawPath(spine, brush = Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706))))
    // أسنان المشط المتناسقة والمنحنية
    val teeth = 7
    for (t in 0 until teeth) {
        val tx = left + width * (0.10f + t * 0.80f / (teeth - 1))
        drawLine(Color(0xFFD97706), Offset(tx, top + height * 0.36f), Offset(tx, top + height * 0.96f), 4f, StrokeCap.Round)
    }
}

private fun DrawScope.drawDetailedScissors(center: Offset, scale: Float) {
    // نصلا المقص المعدنيان بلمعة
    drawLine(Color(0xFF94A3B8), Offset(center.x - scale * 0.20f, center.y + scale * 0.16f), Offset(center.x + scale * 0.46f, center.y - scale * 0.56f), 6.5f, StrokeCap.Round)
    drawLine(Color(0xFFCBD5E1), Offset(center.x + scale * 0.20f, center.y + scale * 0.16f), Offset(center.x - scale * 0.46f, center.y - scale * 0.56f), 6.5f, StrokeCap.Round)
    // برغي الوسط الذهبي
    drawCircle(ReadingColors.SunYellow, scale * 0.12f, Offset(center.x, center.y - scale * 0.16f))
    // حلقتا الأصابع البنفسجيتان البارزتان
    drawCircle(Color(0xFF8B5CF6), scale * 0.28f, Offset(center.x - scale * 0.34f, center.y + scale * 0.42f), style = Stroke(width = 6.5f))
    drawCircle(Color(0xFFA78BFA), scale * 0.28f, Offset(center.x + scale * 0.34f, center.y + scale * 0.42f), style = Stroke(width = 6.5f))
}

private fun DrawScope.drawIridescentBubble(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                Color(0xFFBAE6FD).copy(alpha = 0.42f),
                Color(0xFFFBCFE8).copy(alpha = 0.36f)
            ),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.2f
        ),
        radius = radius,
        center = center
    )
    drawCircle(Color.White.copy(alpha = 0.85f), radius, center, style = Stroke(width = 2.2f))
    drawCircle(Color.White.copy(alpha = 0.92f), radius * 0.25f, Offset(center.x - radius * 0.32f, center.y - radius * 0.32f))
}

private fun DrawScope.drawEmbossedFloatingNote(
    center: Offset,
    radius: Float,
    topColor: Color,
    bottomColor: Color,
    alpha: Float,
    beamed: Boolean
) {
    val cTop = topColor.copy(alpha = alpha)
    val cBot = bottomColor.copy(alpha = alpha)
    // ظل ناعم
    drawOval(
        color = Color(0xFF0F172A).copy(alpha = alpha * 0.22f),
        topLeft = Offset(center.x - radius + 2f, center.y - radius * 0.7f + 3f),
        size = Size(radius * 2f, radius * 1.45f)
    )
    drawOval(
        brush = Brush.verticalGradient(listOf(cTop, cBot)),
        topLeft = Offset(center.x - radius, center.y - radius * 0.72f),
        size = Size(radius * 2f, radius * 1.45f)
    )
    drawCircle(Color.White.copy(alpha = alpha * 0.70f), radius * 0.28f, Offset(center.x - radius * 0.30f, center.y - radius * 0.22f))
    drawLine(cBot, Offset(center.x + radius * 0.80f, center.y), Offset(center.x + radius * 0.80f, center.y - radius * 3.1f), radius * 0.42f, StrokeCap.Round)

    if (beamed) {
        val c2 = Offset(center.x + radius * 2.35f, center.y - radius * 0.45f)
        drawOval(
            brush = Brush.verticalGradient(listOf(cTop, cBot)),
            topLeft = Offset(c2.x - radius, c2.y - radius * 0.72f),
            size = Size(radius * 2f, radius * 1.45f)
        )
        drawCircle(Color.White.copy(alpha = alpha * 0.70f), radius * 0.28f, Offset(c2.x - radius * 0.30f, c2.y - radius * 0.22f))
        drawLine(cBot, Offset(c2.x + radius * 0.80f, c2.y), Offset(c2.x + radius * 0.80f, c2.y - radius * 3.1f), radius * 0.42f, StrokeCap.Round)
        drawLine(cTop, Offset(center.x + radius * 0.80f, center.y - radius * 2.95f), Offset(c2.x + radius * 0.80f, c2.y - radius * 2.95f), radius * 0.62f, StrokeCap.Round)
    } else {
        val flag = Path().apply {
            moveTo(center.x + radius * 0.80f, center.y - radius * 3.0f)
            cubicTo(center.x + radius * 2.3f, center.y - radius * 2.5f, center.x + radius * 2.2f, center.y - radius * 1.2f, center.x + radius * 1.4f, center.y - radius * 0.9f)
        }
        drawPath(flag, color = cTop, style = Stroke(width = radius * 0.48f, cap = StrokeCap.Round))
    }
}

internal fun DrawScope.drawGlossyHeart(center: Offset, r: Float) {
    val heart = Path().apply {
        moveTo(center.x, center.y + r * 0.9f)
        cubicTo(center.x - r * 1.45f, center.y, center.x - r * 0.85f, center.y - r * 1.15f, center.x, center.y - r * 0.30f)
        cubicTo(center.x + r * 0.85f, center.y - r * 1.15f, center.x + r * 1.45f, center.y, center.x, center.y + r * 0.9f)
        close()
    }
    drawPath(heart, brush = Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48))))
    drawCircle(Color.White.copy(alpha = 0.6f), r * 0.22f, Offset(center.x - r * 0.38f, center.y - r * 0.30f))
}

private fun DrawScope.drawSparkleStar(center: Offset, r: Float, color: Color) {
    val star = Path().apply {
        for (i in 0 until 8) {
            val rad = if (i % 2 == 0) r else r * 0.38f
            val a = i * (PI / 4.0) - PI / 2.0
            val x = center.x + (rad * cos(a)).toFloat()
            val y = center.y + (rad * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(star, color = color)
}
