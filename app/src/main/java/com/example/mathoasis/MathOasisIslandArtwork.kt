package com.example.mathoasis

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.ArabicFontLoader
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal val MathTajawalFont: FontFamily
    get() = ArabicFontLoader.cachedFontFamily

/**
 * تحميل خط "تجوال" (Tajawal) العريض لاستخدامه في رسم الأرقام والنصوص داخل Compose Canvas (nativeCanvas.drawText).
 */
@Composable
internal fun rememberMathTajawalBoldTypeface(): Typeface {
    val context = LocalContext.current
    val currentFamily = ArabicFontLoader.cachedFontFamily
    return remember(context, currentFamily) {
        val extraBoldFile = File(context.filesDir, "Tajawal-ExtraBold.ttf")
        val boldFile = File(context.filesDir, "Tajawal-Bold.ttf")
        when {
            extraBoldFile.exists() && extraBoldFile.length() > 10_000L ->
                runCatching { Typeface.createFromFile(extraBoldFile) }.getOrNull()
            boldFile.exists() && boldFile.length() > 10_000L ->
                runCatching { Typeface.createFromFile(boldFile) }.getOrNull()
            else -> null
        } ?: runCatching {
            val base = ResourcesCompat.getFont(context, R.font.tajawal)
            if (base != null) Typeface.create(base, Typeface.BOLD) else Typeface.DEFAULT_BOLD
        }.getOrDefault(Typeface.DEFAULT_BOLD)
    }
}

/**
 * الجزر الأربع الرئيسية في خريطة عالم "واحة الرياضيات الذكية".
 */
enum class MathOasisIslandId(
    val numberArabic: String,
    val title: String,
    val shortBadge: String,
    val comingSoonMessage: String,
    val accentColor: Color,
    val accentShadow: Color,
    val linkedGames: List<MathGameId>
) {
    NUMBERS_WRITING(
        numberArabic = "١",
        title = "جزيرة الأرقام والكتابة",
        shortBadge = "المكعبات والكتابة",
        comingSoonMessage = "تجهّز لمغامرة كتابة الأرقام والتلوين والتعرف على المكعبات العدّية الممتعة.",
        accentColor = Color(0xFF0EA5E9),
        accentShadow = Color(0xFF0369A1),
        linkedGames = listOf(MathGameId.WRITE_DIGIT, MathGameId.TEN_FRAME)
    ),
    ADD_SUBTRACT(
        numberArabic = "٢",
        title = "جزيرة الجمع والطرح",
        shortBadge = "بستان التفاح والجسر",
        comingSoonMessage = "قريباً ستقطف التفاح وتجمع الأعداد وتطرحها فوق الجسر الخشبي بأسلوب بصري ممتع.",
        accentColor = Color(0xFF10B981),
        accentShadow = Color(0xFF047857),
        linkedGames = listOf(MathGameId.VISUAL_BASKET, MathGameId.NUMBER_LINE)
    ),
    SCALE_TRAIN(
        numberArabic = "٣",
        title = "جزيرة الميزان والقطار",
        shortBadge = "الميزان والعدّ القفزي",
        comingSoonMessage = "قريباً ستقود قطار الأرقام وتوازن الكفّتين بالذهب والجوهر في تحديات مشوّقة.",
        accentColor = Color(0xFFF59E0B),
        accentShadow = Color(0xFFB45309),
        linkedGames = listOf(MathGameId.BALANCE_SCALE, MathGameId.NUMBER_TRAIN)
    ),
    BALLOONS_PUZZLES(
        numberArabic = "٤",
        title = "جزيرة البالونات والألغاز",
        shortBadge = "البالونات وصندوق الكنز",
        comingSoonMessage = "قريباً ستفتح صندوق الكنز الذهبي وتحل الألغاز الممتعة وتفرقع بالونات النواتج.",
        accentColor = Color(0xFFEC4899),
        accentShadow = Color(0xFFBE185D),
        linkedGames = listOf(
            MathGameId.MATH_BALLOONS,
            MathGameId.INTERACTIVE_CLOCK,
            MathGameId.SECRET_BOX,
            MathGameId.PATTERN_PUZZLE,
            MathGameId.FRUIT_SCALE,
            MathGameId.RESULTS_MAZE
        )
    );

    fun starsEarnedFrom(progress: MathProgressState): Int = when (this) {
        NUMBERS_WRITING -> progress.mathIsland1Stars
        ADD_SUBTRACT -> progress.mathIsland2Stars
        SCALE_TRAIN -> progress.mathIsland3Stars
        BALLOONS_PUZZLES -> progress.mathIsland4Stars
    }
}

object MathWorldPalette {
    val SkyTop = Color(0xFF4CC9F0)
    val SkyMid = Color(0xFF8BE9E1)
    val SkyHorizon = Color(0xFFD6FBF2)
    val LagoonLight = Color(0xFF9DF0E7)
    val LagoonMid = Color(0xFF6EDDD5)
    val LagoonDeep = Color(0xFF46C7C2)
    val HillBack = Color(0xFF8BE0A4)
    val HillFront = Color(0xFF4ADE80)
    val CoralOrange = Color(0xFFFF7A59)
    val CoralOrangeShadow = Color(0xFFD94E2B)
    val SunYellow = Color(0xFFFACC15)
    val SunYellowShadow = Color(0xFFD97706)
    val WoodLight = Color(0xFFFFF8E7)
    val WoodBorder = Color(0xFFD99B52)
    val WoodDark = Color(0xFF8A5424)
    val InkDark = Color(0xFF0F2F28)
    val InkSoft = Color(0xFF3E6359)
}

@Composable
internal fun MathPlayful3DButton(
    onClick: () -> Unit,
    fillColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    lipDepth: Dp = 4.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
    testTagValue: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    MathPlayfulBouncyButton(
        onClick = onClick,
        backgroundColor = fillColor,
        shadowColor = shadowColor,
        modifier = modifier,
        cornerRadius = cornerRadius,
        lipDepth = lipDepth,
        enabled = enabled,
        contentPadding = contentPadding,
        testTagValue = testTagValue,
        content = content
    )
}

/**
 * زر طفولي بارز بحافة سفلية ثلاثية الأبعاد وارتداد نابضي لطيف مطابق لروح واحة القراءة.
 */
@Composable
fun MathPlayfulBouncyButton(
    onClick: () -> Unit,
    backgroundColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    lipDepth: Dp = 4.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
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
        label = "math_bouncy_btn_offset"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "math_bouncy_btn_scale"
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
 * نجمة خماسية طفولية ناعمة مرسومة بالـ Canvas لشارات التقدّم.
 */
@Composable
fun MathCurvedStarIcon(
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.52f)
        val outerR = size.minDimension * 0.45f
        val innerR = outerR * 0.48f
        drawMathFivePointStar(
            center = center,
            outerRadius = outerR,
            innerRadius = innerR,
            filled = filled
        )
    }
}

fun DrawScope.drawMathFivePointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    filled: Boolean
) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()

    if (filled) {
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFF59E0B)),
                startY = center.y - outerRadius,
                endY = center.y + outerRadius
            )
        )
        drawPath(
            path = path,
            color = Color(0xFFB45309),
            style = Stroke(width = (outerRadius * 0.14f).coerceAtLeast(1.4f), join = StrokeJoin.Round)
        )
    } else {
        drawPath(
            path = path,
            color = Color(0xFFE2E8F0)
        )
        drawPath(
            path = path,
            color = Color(0xFFCBD5E1),
            style = Stroke(width = (outerRadius * 0.13f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
        )
    }
}

/**
 * جزيرة ثلاثية الأبعاد ثابتة تماماً في مكانها (بدون طفو أو اهتزاز) مع تموّج ماء خفيف حول القاعدة
 * ومعالم هندسية طفولية فريدة فوق كل جزيرة.
 */
@Composable
fun MathWorldIslandCanvas(
    islandId: MathOasisIslandId,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "math_island_ambient_${islandId.name}")
    val waterRipple by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "island_water_ripple"
    )
    val glintPulse by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "island_glint"
    )

    val tajawalBoldTypeface = rememberMathTajawalBoldTypeface()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Base terrain: lagoon shadow + gentle shoreline ripple + sculpted 3D island earth & lush grass top
        drawRaisedIslandTerrain(
            w = w,
            h = h,
            islandId = islandId,
            waterRipple = waterRipple
        )

        // 2. Landmark perched steadily on top of the island
        when (islandId) {
            MathOasisIslandId.NUMBERS_WRITING -> drawNumbersWritingLandmark(w, h, glintPulse, tajawalBoldTypeface)
            MathOasisIslandId.ADD_SUBTRACT -> drawAddSubtractOrchardLandmark(w, h)
            MathOasisIslandId.SCALE_TRAIN -> drawScaleTrainLandmark(w, h, waterRipple, glintPulse)
            MathOasisIslandId.BALLOONS_PUZZLES -> drawBalloonsTreasureLandmark(w, h, glintPulse)
        }
    }
}

private fun DrawScope.drawRaisedIslandTerrain(
    w: Float,
    h: Float,
    islandId: MathOasisIslandId,
    waterRipple: Float
) {
    val baseCx = w * 0.50f
    val baseCy = h * 0.72f
    val islandRx = w * 0.43f
    val islandRy = h * 0.16f

    // Subtle animated shoreline water ripple ring (ONLY water moves gently; island stays 100% still)
    val rippleGrow = 1.04f + waterRipple * 0.08f
    drawOval(
        color = Color.White.copy(alpha = 0.42f - waterRipple * 0.16f),
        topLeft = Offset(baseCx - islandRx * rippleGrow, baseCy - islandRy * 0.55f),
        size = Size(islandRx * 2f * rippleGrow, islandRy * 2.15f),
        style = Stroke(width = (w * 0.015f).coerceAtLeast(2f))
    )

    // Soft lagoon drop shadow under island
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF0E7490).copy(alpha = 0.30f),
                Color(0xFF0E7490).copy(alpha = 0.09f),
                Color.Transparent
            ),
            center = Offset(baseCx, baseCy + islandRy * 0.65f),
            radius = islandRx * 1.12f
        ),
        topLeft = Offset(baseCx - islandRx * 1.06f, baseCy + islandRy * 0.05f),
        size = Size(islandRx * 2.12f, islandRy * 1.38f)
    )

    // 3D rocky / sandy cliff belly beneath the top meadow
    val cliffPath = Path().apply {
        moveTo(baseCx - islandRx * 0.94f, baseCy - islandRy * 0.10f)
        cubicTo(
            baseCx - islandRx * 0.88f, baseCy + islandRy * 1.18f,
            baseCx - islandRx * 0.34f, baseCy + islandRy * 1.48f,
            baseCx, baseCy + islandRy * 1.46f
        )
        cubicTo(
            baseCx + islandRx * 0.38f, baseCy + islandRy * 1.48f,
            baseCx + islandRx * 0.88f, baseCy + islandRy * 1.14f,
            baseCx + islandRx * 0.94f, baseCy - islandRy * 0.10f
        )
        close()
    }
    drawPath(
        path = cliffPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFE6B673),
                Color(0xFFC88A4B),
                Color(0xFF9C6231)
            ),
            startY = baseCy - islandRy * 0.1f,
            endY = baseCy + islandRy * 1.48f
        )
    )

    // Soft sandstone cliff facets for tactile 3D relief
    val leftFacet = Path().apply {
        moveTo(baseCx - islandRx * 0.60f, baseCy + islandRy * 0.25f)
        quadraticTo(baseCx - islandRx * 0.44f, baseCy + islandRy * 0.92f, baseCx - islandRx * 0.18f, baseCy + islandRy * 1.32f)
        lineTo(baseCx - islandRx * 0.48f, baseCy + islandRy * 1.12f)
        close()
    }
    drawPath(leftFacet, color = Color(0xFF7C4A21).copy(alpha = 0.24f))

    val rightHighlight = Path().apply {
        moveTo(baseCx + islandRx * 0.22f, baseCy + islandRy * 0.26f)
        quadraticTo(baseCx + islandRx * 0.56f, baseCy + islandRy * 0.72f, baseCx + islandRx * 0.68f, baseCy + islandRy * 0.96f)
        lineTo(baseCx + islandRx * 0.38f, baseCy + islandRy * 1.18f)
        close()
    }
    drawPath(rightHighlight, color = Color(0xFFFDE68A).copy(alpha = 0.24f))

    // Sandy beach rim lip around the top edge
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFEF0B3), Color(0xFFF4C97A)),
            startY = baseCy - islandRy * 0.95f,
            endY = baseCy + islandRy * 0.95f
        ),
        topLeft = Offset(baseCx - islandRx, baseCy - islandRy * 0.72f),
        size = Size(islandRx * 2f, islandRy * 1.56f)
    )

    // Lush contoured green meadow dome (slightly warm-green or emerald depending on island)
    val meadowTopColors = when (islandId) {
        MathOasisIslandId.NUMBERS_WRITING -> listOf(Color(0xFF86EFAC), Color(0xFF34D399), Color(0xFF10B981))
        MathOasisIslandId.ADD_SUBTRACT -> listOf(Color(0xFFA7F3D0), Color(0xFF4ADE80), Color(0xFF16A34A))
        MathOasisIslandId.SCALE_TRAIN -> listOf(Color(0xFF99F6E4), Color(0xFF34D399), Color(0xFF059669))
        MathOasisIslandId.BALLOONS_PUZZLES -> listOf(Color(0xFFBBF7D0), Color(0xFF4ADE80), Color(0xFF15803D))
    }
    drawOval(
        brush = Brush.verticalGradient(
            colors = meadowTopColors,
            startY = baseCy - islandRy * 1.05f,
            endY = baseCy + islandRy * 0.68f
        ),
        topLeft = Offset(baseCx - islandRx * 0.92f, baseCy - islandRy * 0.92f),
        size = Size(islandRx * 1.84f, islandRy * 1.38f)
    )

    // Soft sunlit highlight arc on top-left of meadow
    drawOval(
        color = Color.White.copy(alpha = 0.20f),
        topLeft = Offset(baseCx - islandRx * 0.68f, baseCy - islandRy * 0.80f),
        size = Size(islandRx * 1.10f, islandRy * 0.45f)
    )

    // Tiny decorative meadow pebbles and pastel flower dots on rim
    drawCircle(Color(0xFFFDE68A), w * 0.015f, Offset(baseCx - islandRx * 0.66f, baseCy + islandRy * 0.12f))
    drawCircle(Color(0xFFF9A8D4), w * 0.014f, Offset(baseCx + islandRx * 0.64f, baseCy + islandRy * 0.16f))
    drawCircle(Color.White.copy(alpha = 0.9f), w * 0.012f, Offset(baseCx + islandRx * 0.46f, baseCy + islandRy * 0.30f))
}

/**
 * معلم الجزيرة 1: مكعبات أرقام ثلاثية الأبعاد ملوّنة (١، ٢، ٣) وقلم خشبي لطيف مائل بجانبها.
 */
private fun DrawScope.drawNumbersWritingLandmark(
    w: Float,
    h: Float,
    glintPulse: Float,
    digitTypeface: Typeface
) {
    val cubeSize = w * 0.195f

    // Bottom-left cube (Sky Blue - ٢)
    drawNumberCube3D(
        left = w * 0.25f,
        top = h * 0.42f,
        side = cubeSize,
        frontColor = Color(0xFF0EA5E9),
        topColor = Color(0xFF7DD3FC),
        sideColor = Color(0xFF0369A1),
        digit = 2,
        digitTypeface = digitTypeface
    )
    // Bottom-right cube (Coral Red - ١)
    drawNumberCube3D(
        left = w * 0.46f,
        top = h * 0.43f,
        side = cubeSize,
        frontColor = Color(0xFFF43F5E),
        topColor = Color(0xFFFDA4AF),
        sideColor = Color(0xFFBE123C),
        digit = 1,
        digitTypeface = digitTypeface
    )
    // Top-center stacked cube (Sunny Gold - ٣)
    drawNumberCube3D(
        left = w * 0.35f,
        top = h * 0.22f,
        side = cubeSize,
        frontColor = Color(0xFFF59E0B),
        topColor = Color(0xFFFDE68A),
        sideColor = Color(0xFFB45309),
        digit = 3,
        digitTypeface = digitTypeface
    )

    // Cute leaning colorful wooden pencil on the right side of the cubes
    val pencilPivot = Offset(w * 0.72f, h * 0.47f)
    rotate(degrees = 24f, pivot = pencilPivot) {
        val pW = w * 0.088f
        val pH = h * 0.34f
        val pLeft = pencilPivot.x - pW / 2f
        val pTop = pencilPivot.y - pH * 0.56f

        // Pink rounded eraser cap
        drawRoundRect(
            color = Color(0xFFF472B6),
            topLeft = Offset(pLeft, pTop - pW * 0.45f),
            size = Size(pW, pW * 0.75f),
            cornerRadius = CornerRadius(pW * 0.38f, pW * 0.38f)
        )
        // Silver ferrule collar
        drawRect(
            color = Color(0xFFE2E8F0),
            topLeft = Offset(pLeft, pTop + pW * 0.14f),
            size = Size(pW, pW * 0.34f)
        )
        // Warm yellow-amber body with highlight stripe
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFDE047), Color(0xFFFACC15), Color(0xFFEAB308)),
                startX = pLeft,
                endX = pLeft + pW
            ),
            topLeft = Offset(pLeft, pTop + pW * 0.46f),
            size = Size(pW, pH * 0.66f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(pLeft + pW * 0.28f, pTop + pW * 0.52f),
            end = Offset(pLeft + pW * 0.28f, pTop + pW * 0.46f + pH * 0.62f),
            strokeWidth = pW * 0.14f,
            cap = StrokeCap.Round
        )
        // Sharpened wood cone
        val coneTopY = pTop + pW * 0.46f + pH * 0.66f
        val tipY = coneTopY + pW * 1.10f
        val conePath = Path().apply {
            moveTo(pLeft, coneTopY)
            lineTo(pLeft + pW, coneTopY)
            lineTo(pLeft + pW * 0.5f, tipY)
            close()
        }
        drawPath(conePath, color = Color(0xFFFDE68A))
        // Dark graphite tip
        val tipPath = Path().apply {
            moveTo(pLeft + pW * 0.30f, coneTopY + pW * 0.66f)
            lineTo(pLeft + pW * 0.70f, coneTopY + pW * 0.66f)
            lineTo(pLeft + pW * 0.50f, tipY)
            close()
        }
        drawPath(tipPath, color = Color(0xFF1E293B))
    }

    // Subtle single star glint above top cube
    drawTinyFourPointGlint(
        center = Offset(w * 0.46f, h * 0.13f),
        radius = w * 0.036f * (0.75f + 0.25f * glintPulse),
        color = Color(0xFFFFFBEB).copy(alpha = glintPulse)
    )
}

private fun DrawScope.drawNumberCube3D(
    left: Float,
    top: Float,
    side: Float,
    frontColor: Color,
    topColor: Color,
    sideColor: Color,
    digit: Int,
    digitTypeface: Typeface
) {
    val depthX = side * 0.28f
    val depthY = side * 0.24f

    // Top parallelogram face
    val topFace = Path().apply {
        moveTo(left, top)
        lineTo(left + depthX, top - depthY)
        lineTo(left + side + depthX, top - depthY)
        lineTo(left + side, top)
        close()
    }
    drawPath(topFace, color = topColor)

    // Right side parallelogram face
    val rightFace = Path().apply {
        moveTo(left + side, top)
        lineTo(left + side + depthX, top - depthY)
        lineTo(left + side + depthX, top + side - depthY)
        lineTo(left + side, top + side)
        close()
    }
    drawPath(rightFace, color = sideColor)

    // Front square face
    drawRoundRect(
        color = frontColor,
        topLeft = Offset(left, top),
        size = Size(side, side),
        cornerRadius = CornerRadius(side * 0.14f, side * 0.14f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(left + side * 0.08f, top + side * 0.08f),
        size = Size(side * 0.84f, side * 0.84f),
        cornerRadius = CornerRadius(side * 0.10f, side * 0.10f),
        style = Stroke(width = (side * 0.06f).coerceAtLeast(1.4f))
    )

    // Crisp white Arabic-Indic numeral (١، ٢، ٣) rendered with Tajawal Bold Typeface via nativeCanvas.drawText
    val numeralText = when (digit) {
        1 -> "١"
        2 -> "٢"
        3 -> "٣"
        else -> digit.toString()
    }
    val cx = left + side * 0.50f
    val cy = top + side * 0.52f
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = digitTypeface
        textSize = side * 0.64f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val fm = textPaint.fontMetrics
    val baseline = cy - (fm.ascent + fm.descent) * 0.50f

    // Subtle soft shadow underneath numeral for 3D crispness
    textPaint.color = android.graphics.Color.argb(65, 15, 23, 42)
    drawContext.canvas.nativeCanvas.drawText(numeralText, cx, baseline + (side * 0.04f), textPaint)

    // Crisp pure white Tajawal numeral
    textPaint.color = android.graphics.Color.WHITE
    drawContext.canvas.nativeCanvas.drawText(numeralText, cx, baseline, textPaint)
}

/**
 * معلم الجزيرة 2: بستان شجرة التفاح وسلة التفاح المنسوجة وجسر خشبي صغير مقوّس.
 */
private fun DrawScope.drawAddSubtractOrchardLandmark(
    w: Float,
    h: Float
) {
    // Small sparkling blue brook & arched wooden footbridge on the left edge
    val brookPath = Path().apply {
        moveTo(w * 0.16f, h * 0.64f)
        quadraticTo(w * 0.28f, h * 0.67f, w * 0.24f, h * 0.78f)
        lineTo(w * 0.35f, h * 0.79f)
        quadraticTo(w * 0.38f, h * 0.66f, w * 0.26f, h * 0.62f)
        close()
    }
    drawPath(brookPath, color = Color(0xFF38BDF8).copy(alpha = 0.78f))

    // Cute arched wooden footbridge over the brook
    val bridgeDeck = Path().apply {
        moveTo(w * 0.13f, h * 0.66f)
        quadraticTo(w * 0.27f, h * 0.56f, w * 0.40f, h * 0.67f)
        lineTo(w * 0.38f, h * 0.72f)
        quadraticTo(w * 0.27f, h * 0.62f, w * 0.15f, h * 0.71f)
        close()
    }
    drawPath(bridgeDeck, color = Color(0xFFC2783B))
    val bridgeRail = Path().apply {
        moveTo(w * 0.15f, h * 0.62f)
        quadraticTo(w * 0.27f, h * 0.51f, w * 0.39f, h * 0.63f)
    }
    drawPath(bridgeRail, color = Color(0xFF8C4E22), style = Stroke(width = (w * 0.018f).coerceAtLeast(2.2f), cap = StrokeCap.Round))
    // Bridge vertical posts
    listOf(Offset(w * 0.17f, h * 0.61f), Offset(w * 0.27f, h * 0.56f), Offset(w * 0.37f, h * 0.62f)).forEach { post ->
        drawLine(
            color = Color(0xFF78350F),
            start = post,
            end = Offset(post.x, post.y + h * 0.065f),
            strokeWidth = (w * 0.018f).coerceAtLeast(2.2f),
            cap = StrokeCap.Round
        )
    }

    // Lush Apple Tree trunk
    val trunkPath = Path().apply {
        moveTo(w * 0.52f, h * 0.64f)
        quadraticTo(w * 0.55f, h * 0.51f, w * 0.54f, h * 0.39f)
        lineTo(w * 0.62f, h * 0.39f)
        quadraticTo(w * 0.61f, h * 0.52f, w * 0.66f, h * 0.64f)
        close()
    }
    drawPath(
        path = trunkPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF9A5B2C), Color(0xFF783F1D)),
            startX = w * 0.52f,
            endX = w * 0.66f
        )
    )

    // Fluffy multi-layered leafy tree canopy
    val canopyCenter = Offset(w * 0.58f, h * 0.30f)
    drawCircle(color = Color(0xFF15803D), radius = w * 0.145f, center = Offset(canopyCenter.x - w * 0.09f, canopyCenter.y + h * 0.04f))
    drawCircle(color = Color(0xFF15803D), radius = w * 0.145f, center = Offset(canopyCenter.x + w * 0.10f, canopyCenter.y + h * 0.04f))
    drawCircle(color = Color(0xFF16A34A), radius = w * 0.165f, center = Offset(canopyCenter.x, canopyCenter.y - h * 0.03f))
    drawCircle(color = Color(0xFF22C55E), radius = w * 0.135f, center = Offset(canopyCenter.x - w * 0.08f, canopyCenter.y - h * 0.01f))
    drawCircle(color = Color(0xFF4ADE80), radius = w * 0.110f, center = Offset(canopyCenter.x + w * 0.06f, canopyCenter.y - h * 0.05f))

    // 5 Glossy Red Apples on the tree
    val apples = listOf(
        Offset(w * 0.48f, h * 0.31f),
        Offset(w * 0.57f, h * 0.23f),
        Offset(w * 0.67f, h * 0.29f),
        Offset(w * 0.54f, h * 0.36f),
        Offset(w * 0.64f, h * 0.37f)
    )
    apples.forEach { pos ->
        drawGlossyApple(pos, w * 0.032f)
    }

    // Woven Apple Basket beside tree trunk (right foreground)
    val bLeft = w * 0.69f
    val bTop = h * 0.56f
    val bW = w * 0.16f
    val bH = h * 0.11f
    // Basket handle
    drawArc(
        color = Color(0xFFB45309),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(bLeft + bW * 0.14f, bTop - bH * 0.65f),
        size = Size(bW * 0.72f, bH * 1.1f),
        style = Stroke(width = (w * 0.016f).coerceAtLeast(2f), cap = StrokeCap.Round)
    )
    // Apples peeking inside basket
    drawGlossyApple(Offset(bLeft + bW * 0.30f, bTop), w * 0.028f)
    drawGlossyApple(Offset(bLeft + bW * 0.52f, bTop - h * 0.012f), w * 0.030f)
    drawGlossyApple(Offset(bLeft + bW * 0.72f, bTop), w * 0.028f)
    // Trapezoidal woven basket body
    val basketBody = Path().apply {
        moveTo(bLeft, bTop)
        lineTo(bLeft + bW, bTop)
        lineTo(bLeft + bW * 0.86f, bTop + bH)
        lineTo(bLeft + bW * 0.14f, bTop + bH)
        close()
    }
    drawPath(
        basketBody,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF59E0B), Color(0xFFB45309)),
            startY = bTop,
            endY = bTop + bH
        )
    )
    drawLine(
        color = Color(0xFFFEF3C7),
        start = Offset(bLeft, bTop + bH * 0.06f),
        end = Offset(bLeft + bW, bTop + bH * 0.06f),
        strokeWidth = (w * 0.018f).coerceAtLeast(2.2f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawGlossyApple(center: Offset, radius: Float) {
    drawCircle(color = Color(0xFFEF4444), radius = radius, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.28f)
    )
    drawLine(
        color = Color(0xFF78350F),
        start = Offset(center.x, center.y - radius * 0.85f),
        end = Offset(center.x + radius * 0.15f, center.y - radius * 1.35f),
        strokeWidth = (radius * 0.24f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
}

/**
 * معلم الجزيرة 3: قاطرة قطار لطيفة على سكة خشبية وميزان ذهبي صغير متوازن.
 */
private fun DrawScope.drawScaleTrainLandmark(
    w: Float,
    h: Float,
    ambientPhase: Float,
    glintPulse: Float
) {
    // Mini railway track across island front
    drawLine(
        color = Color(0xFF78350F),
        start = Offset(w * 0.16f, h * 0.65f),
        end = Offset(w * 0.70f, h * 0.65f),
        strokeWidth = (w * 0.018f).coerceAtLeast(2.2f),
        cap = StrokeCap.Round
    )
    for (i in 0..5) {
        val tx = w * (0.20f + i * 0.09f)
        drawLine(
            color = Color(0xFF92400E),
            start = Offset(tx, h * 0.635f),
            end = Offset(tx, h * 0.668f),
            strokeWidth = (w * 0.014f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }

    // Cheerful Steam Locomotive Train (Left-Center)
    // Tiny soft white steam puffs gently breathing above chimney
    val puffY = h * 0.25f - ambientPhase * h * 0.025f
    drawCircle(Color.White.copy(alpha = 0.85f), w * 0.032f, Offset(w * 0.28f, puffY))
    drawCircle(Color.White.copy(alpha = 0.68f), w * 0.024f, Offset(w * 0.23f, puffY - h * 0.035f))

    // Chimney
    drawRoundRect(
        color = Color(0xFFF59E0B),
        topLeft = Offset(w * 0.255f, h * 0.32f),
        size = Size(w * 0.06f, h * 0.13f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0xFFFDE68A),
        topLeft = Offset(w * 0.242f, h * 0.305f),
        size = Size(w * 0.086f, h * 0.036f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    // Boiler body (Vibrant Sky-Teal)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            startY = h * 0.42f,
            endY = h * 0.60f
        ),
        topLeft = Offset(w * 0.21f, h * 0.42f),
        size = Size(w * 0.25f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    // Golden brass stripe on boiler
    drawRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(w * 0.28f, h * 0.42f),
        size = Size(w * 0.028f, h * 0.16f)
    )
    // Warm headlamp
    drawCircle(Color(0xFFFEF08A), w * 0.024f, Offset(w * 0.21f, h * 0.48f))

    // Driver Cab (Warm Coral Red)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFB7185), Color(0xFFE11D48)),
            startY = h * 0.34f,
            endY = h * 0.58f
        ),
        topLeft = Offset(w * 0.42f, h * 0.35f),
        size = Size(w * 0.17f, h * 0.23f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )
    // Cab roof
    drawRoundRect(
        color = Color(0xFFF59E0B),
        topLeft = Offset(w * 0.40f, h * 0.32f),
        size = Size(w * 0.21f, h * 0.045f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Bright cab window
    drawRoundRect(
        color = Color(0xFFE0F2FE),
        topLeft = Offset(w * 0.455f, h * 0.385f),
        size = Size(w * 0.10f, h * 0.09f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    // 3 Locomotive wheels
    listOf(w * 0.26f to w * 0.044f, w * 0.38f to w * 0.044f, w * 0.51f to w * 0.056f).forEach { (wx, wr) ->
        val wy = h * 0.605f
        drawCircle(Color(0xFF991B1B), wr, Offset(wx, wy))
        drawCircle(Color(0xFFEF4444), wr * 0.78f, Offset(wx, wy))
        drawCircle(Color(0xFFFDE047), wr * 0.34f, Offset(wx, wy))
    }

    // Gleaming Small Golden Balance Scale (Right side of island)
    val scaleX = w * 0.75f
    val scaleBaseY = h * 0.62f
    // Pedestal base
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309)),
            startX = scaleX - w * 0.08f,
            endX = scaleX + w * 0.08f
        ),
        topLeft = Offset(scaleX - w * 0.08f, scaleBaseY - h * 0.04f),
        size = Size(w * 0.16f, h * 0.045f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Central vertical pillar
    drawLine(
        color = Color(0xFFD97706),
        start = Offset(scaleX, scaleBaseY - h * 0.04f),
        end = Offset(scaleX, h * 0.35f),
        strokeWidth = (w * 0.024f).coerceAtLeast(3f),
        cap = StrokeCap.Round
    )
    // Golden horizontal beam
    val beamY = h * 0.37f
    val leftPanX = scaleX - w * 0.115f
    val rightPanX = scaleX + w * 0.115f
    drawLine(
        color = Color(0xFFF59E0B),
        start = Offset(leftPanX, beamY),
        end = Offset(rightPanX, beamY),
        strokeWidth = (w * 0.022f).coerceAtLeast(2.6f),
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFFFEF08A), w * 0.022f, Offset(scaleX, h * 0.345f))

    // Left & Right hanging pans with colorful counting gems
    listOf(leftPanX to Color(0xFFEC4899), rightPanX to Color(0xFF0EA5E9)).forEach { (px, gemColor) ->
        val panY = h * 0.49f
        drawLine(Color(0xFFFDE68A), Offset(px, beamY), Offset(px - w * 0.042f, panY), strokeWidth = 1.6f)
        drawLine(Color(0xFFFDE68A), Offset(px, beamY), Offset(px + w * 0.042f, panY), strokeWidth = 1.6f)
        // Gem on pan
        drawCircle(gemColor, w * 0.022f, Offset(px, panY - w * 0.015f))
        // Curved brass pan dish
        val panPath = Path().apply {
            moveTo(px - w * 0.052f, panY)
            quadraticTo(px, panY + h * 0.052f, px + w * 0.052f, panY)
            close()
        }
        drawPath(panPath, color = Color(0xFFF59E0B))
    }

    drawTinyFourPointGlint(
        center = Offset(scaleX + w * 0.06f, h * 0.29f),
        radius = w * 0.032f * (0.7f + 0.3f * glintPulse),
        color = Color(0xFFFEF9C3).copy(alpha = glintPulse)
    )
}

/**
 * معلم الجزيرة 4: بالونات احتفالية ملوّنة وصندوق كنز ذهبي متلألئ.
 */
private fun DrawScope.drawBalloonsTreasureLandmark(
    w: Float,
    h: Float,
    glintPulse: Float
) {
    val knotAnchor = Offset(w * 0.33f, h * 0.62f)
    // Tiny wooden tie post for balloons
    drawLine(
        color = Color(0xFF92400E),
        start = Offset(knotAnchor.x, knotAnchor.y + h * 0.04f),
        end = Offset(knotAnchor.x, knotAnchor.y - h * 0.03f),
        strokeWidth = (w * 0.022f).coerceAtLeast(2.6f),
        cap = StrokeCap.Round
    )

    // 4 Colorful Festive Balloons
    val balloons = listOf(
        Triple(Offset(w * 0.22f, h * 0.34f), Color(0xFFF43F5E), w * 0.072f),
        Triple(Offset(w * 0.34f, h * 0.24f), Color(0xFFFACC15), w * 0.078f),
        Triple(Offset(w * 0.45f, h * 0.31f), Color(0xFF38BDF8), w * 0.072f),
        Triple(Offset(w * 0.31f, h * 0.39f), Color(0xFFA855F7), w * 0.066f)
    )
    balloons.forEach { (bCenter, bColor, bRad) ->
        val stringPath = Path().apply {
            moveTo(bCenter.x, bCenter.y + bRad * 1.18f)
            quadraticTo(
                (bCenter.x + knotAnchor.x) * 0.5f + w * 0.02f,
                (bCenter.y + knotAnchor.y) * 0.54f,
                knotAnchor.x,
                knotAnchor.y
            )
        }
        drawPath(stringPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))

        // Glossy oval balloon body
        drawOval(
            color = bColor,
            topLeft = Offset(bCenter.x - bRad, bCenter.y - bRad * 1.15f),
            size = Size(bRad * 2f, bRad * 2.30f)
        )
        // Specular highlight curve
        drawOval(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(bCenter.x - bRad * 0.60f, bCenter.y - bRad * 0.78f),
            size = Size(bRad * 0.42f, bRad * 0.72f)
        )
    }

    // Golden Treasure Chest (Right-Center Foreground)
    val cLeft = w * 0.48f
    val cTop = h * 0.44f
    val cW = w * 0.33f
    val cH = h * 0.20f

    // Warm treasure aura glow behind open lid
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFEF08A).copy(alpha = 0.65f * glintPulse),
                Color(0xFFFACC15).copy(alpha = 0.20f),
                Color.Transparent
            ),
            center = Offset(cLeft + cW * 0.5f, cTop + cH * 0.20f),
            radius = cW * 0.75f
        ),
        radius = cW * 0.75f,
        center = Offset(cLeft + cW * 0.5f, cTop + cH * 0.20f)
    )

    // Arched treasure lid
    val lidPath = Path().apply {
        moveTo(cLeft, cTop + cH * 0.26f)
        cubicTo(
            cLeft + cW * 0.08f, cTop - cH * 0.28f,
            cLeft + cW * 0.92f, cTop - cH * 0.28f,
            cLeft + cW, cTop + cH * 0.26f
        )
        close()
    }
    drawPath(
        lidPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFB45309), Color(0xFF78350F)),
            startY = cTop - cH * 0.25f,
            endY = cTop + cH * 0.30f
        )
    )

    // Sparkling gold coins peeking out
    listOf(0.24f, 0.38f, 0.52f, 0.66f, 0.78f).forEachIndexed { idx, fx ->
        drawCircle(
            color = if (idx % 2 == 0) Color(0xFFFEF08A) else Color(0xFFFACC15),
            radius = cW * 0.095f,
            center = Offset(cLeft + cW * fx, cTop + cH * (0.28f - (idx % 2) * 0.08f))
        )
    }

    // Chest wooden base box
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFA16207), Color(0xFF713F12)),
            startY = cTop + cH * 0.28f,
            endY = cTop + cH
        ),
        topLeft = Offset(cLeft, cTop + cH * 0.28f),
        size = Size(cW, cH * 0.74f),
        cornerRadius = CornerRadius(cW * 0.09f, cW * 0.09f)
    )

    // Metallic gold trim bands & central clasp
    val goldBandW = (cW * 0.085f).coerceAtLeast(3f)
    drawRect(Color(0xFFFACC15), topLeft = Offset(cLeft + cW * 0.14f, cTop + cH * 0.28f), size = Size(goldBandW, cH * 0.74f))
    drawRect(Color(0xFFFACC15), topLeft = Offset(cLeft + cW * 0.78f, cTop + cH * 0.28f), size = Size(goldBandW, cH * 0.74f))
    drawRoundRect(
        color = Color(0xFFFDE047),
        topLeft = Offset(cLeft, cTop + cH * 0.26f),
        size = Size(cW, cH * 0.14f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0xFFF59E0B),
        topLeft = Offset(cLeft + cW * 0.42f, cTop + cH * 0.24f),
        size = Size(cW * 0.16f, cH * 0.34f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawCircle(Color(0xFF78350F), cW * 0.032f, Offset(cLeft + cW * 0.50f, cTop + cH * 0.41f))

    // Gentle individual star glints above chest
    drawTinyFourPointGlint(
        center = Offset(cLeft + cW * 0.52f, cTop - cH * 0.32f),
        radius = w * 0.038f * (0.72f + 0.28f * glintPulse),
        color = Color(0xFFFFFBEB).copy(alpha = glintPulse)
    )
    drawTinyFourPointGlint(
        center = Offset(cLeft + cW * 0.88f, cTop - cH * 0.12f),
        radius = w * 0.026f * (1.25f - 0.25f * glintPulse),
        color = Color(0xFFFEF08A).copy(alpha = (1.15f - glintPulse).coerceIn(0.25f, 0.95f))
    )
}

fun DrawScope.drawTinyFourPointGlint(
    center: Offset,
    radius: Float,
    color: Color
) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(p, color = color)
}

/**
 * أيقونة مشهد مصغّر طفولي لبطاقة دخول "واحة الرياضيات الذكية" في الشاشة الرئيسية للطالب وولي الأمر،
 * بمستوى البهجة نفسه الموجود في بطاقة "واحة القراءة الذكية".
 */
@Composable
fun MathOasisMiniHomeIslandCanvas(
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "home_math_island_badge")
    val sunSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "home_math_sun_spin"
    )
    val glint by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "home_math_glint"
    )

    val tajawalBoldTypeface = rememberMathTajawalBoldTypeface()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = min(w, h) * 0.47f
        val cx = w * 0.5f
        val cy = h * 0.5f

        // Soft bright circular badge sky & lagoon
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF7DD3FC), Color(0xFF99F6E4), Color(0xFF2DD4BF)),
                startY = cy - r,
                endY = cy + r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (w * 0.042f).coerceAtLeast(2.4f))
        )

        // Radiant mini sun in upper corner
        val sunC = Offset(cx - r * 0.45f, cy - r * 0.45f)
        rotate(degrees = sunSpin, pivot = sunC) {
            for (i in 0 until 8) {
                val a = i * PI / 4.0
                drawLine(
                    color = Color(0xFFFDE047),
                    start = Offset(sunC.x + (r * 0.16f * cos(a)).toFloat(), sunC.y + (r * 0.16f * sin(a)).toFloat()),
                    end = Offset(sunC.x + (r * 0.27f * cos(a)).toFloat(), sunC.y + (r * 0.27f * sin(a)).toFloat()),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
        drawCircle(Color(0xFFFACC15), r * 0.15f, sunC)

        // Mini green-sand raised island at bottom of medallion
        drawOval(
            color = Color(0xFFD9A05B),
            topLeft = Offset(cx - r * 0.68f, cy + r * 0.18f),
            size = Size(r * 1.36f, r * 0.52f)
        )
        drawOval(
            color = Color(0xFF34D399),
            topLeft = Offset(cx - r * 0.66f, cy + r * 0.08f),
            size = Size(r * 1.32f, r * 0.44f)
        )

        // Two bright stacked mini number blocks + golden star
        val blockS = r * 0.36f
        drawNumberCube3D(
            left = cx - blockS * 1.02f,
            top = cy - blockS * 0.24f,
            side = blockS,
            frontColor = Color(0xFFF43F5E),
            topColor = Color(0xFFFDA4AF),
            sideColor = Color(0xFFBE123C),
            digit = 1,
            digitTypeface = tajawalBoldTypeface
        )
        drawNumberCube3D(
            left = cx + blockS * 0.06f,
            top = cy - blockS * 0.20f,
            side = blockS,
            frontColor = Color(0xFF0EA5E9),
            topColor = Color(0xFF7DD3FC),
            sideColor = Color(0xFF0369A1),
            digit = 2,
            digitTypeface = tajawalBoldTypeface
        )
        drawMathFivePointStar(
            center = Offset(cx + r * 0.38f, cy - r * 0.44f),
            outerRadius = r * 0.22f * (0.90f + 0.10f * glint),
            innerRadius = r * 0.10f,
            filled = true
        )
    }
}
