package com.example.quranoasis

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArabicFontLoader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * لوحة ألوان واحة القرآن الكريم والآداب اليومية الملكية:
 * - النهاري: ورق مصحف كريمي دافئ (#FAF6EC) وزمردي ملكي عميق (#063B2E – #0F6E56) وذهبي عتيق (#E6C275 / #C89B3C).
 * - الليلي: زمردي ليلي هادئ (#081C17 – #0F2A22) بإضاءة ذهبية ناعمة ونصوص عاجية عالية الوضوح.
 */
@Immutable
data class QuranOasisPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val cardBorder: Color,
    val royalEmerald: Color,
    val deepTeal: Color,
    val calmTurquoise: Color,
    val warmGold: Color,
    val softGold: Color,
    val goldGlow: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val subtleSurfacePill: Color,
    val geometricPatternTint: Color
)

@Composable
fun rememberQuranOasisPalette(isDarkMode: Boolean): QuranOasisPalette = remember(isDarkMode) {
    if (isDarkMode) {
        QuranOasisPalette(
            isDark = true,
            bgTop = Color(0xFF081C17),
            bgMid = Color(0xFF0A221C),
            bgBottom = Color(0xFF0C2821),
            cardSurface = Color(0xFF0E2720),
            cardSurfaceElevated = Color(0xFF0F2A22),
            cardBorder = Color(0xFF285548),
            royalEmerald = Color(0xFF10B981),
            deepTeal = Color(0xFF0F6E56),
            calmTurquoise = Color(0xFF2DD4BF),
            warmGold = Color(0xFFE6C275),
            softGold = Color(0xFFF3DC9B),
            goldGlow = Color(0xFFC89B3C),
            primaryText = Color(0xFFFAF6EC),
            secondaryText = Color(0xFFC5DDD3),
            subtleSurfacePill = Color(0xFF15392F),
            geometricPatternTint = Color(0xFFE6C275)
        )
    } else {
        QuranOasisPalette(
            isDark = false,
            bgTop = Color(0xFFFAF6EC),
            bgMid = Color(0xFFF7F2E7),
            bgBottom = Color(0xFFF3EDE0),
            cardSurface = Color(0xFFFFFDF7),
            cardSurfaceElevated = Color(0xFFFFFDF7),
            cardBorder = Color(0xFFE4D6B4),
            royalEmerald = Color(0xFF063B2E),
            deepTeal = Color(0xFF0A5945),
            calmTurquoise = Color(0xFF0F6E56),
            warmGold = Color(0xFFB78428),
            softGold = Color(0xFFE6C275),
            goldGlow = Color(0xFFFDF3D7),
            primaryText = Color(0xFF073428),
            secondaryText = Color(0xFF476359),
            subtleSurfacePill = Color(0xFFF2ECE0),
            geometricPatternTint = Color(0xFFB78428)
        )
    }
}

/**
 * غلاف الثيم المعتمد لواحة القرآن الكريم يفرض اتجاه العربية RTL وخط «تجوال» (Tajawal) المعتمد بالمنصة.
 */
@Composable
fun QuranOasisThemeWrapper(
    isDarkMode: Boolean,
    content: @Composable (QuranOasisPalette) -> Unit
) {
    val palette = rememberQuranOasisPalette(isDarkMode)
    val tajawalFamily = ArabicFontLoader.cachedFontFamily
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(
            value = MaterialTheme.typography.bodyMedium.copy(fontFamily = tajawalFamily)
        ) {
            content(palette)
        }
    }
}

/**
 * خلفية ورق المصحف الكريمي الدافئ (أو الزمردي الليلي) مع شبكة نجوم ثمانية إسلامية خفيفة
 * وذرات نور ذهبية هادئة تطفو ببطء شديد.
 */
@Composable
fun QuranGeometricBackground(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = rememberQuranOasisPalette(isDarkMode)
    val infinite = rememberInfiniteTransition(label = "quran_geometric_bg")

    val motePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "quran_gold_motes_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // إضاءتان ناعمتان دافئتان على ورق الخلفية
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.softGold.copy(alpha = if (isDarkMode) 0.08f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.28f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.18f, h * 0.28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.deepTeal.copy(alpha = if (isDarkMode) 0.12f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.82f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.85f, h * 0.82f)
            )

            // شبكة نجوم ثمانية هندسية إسلامية فائقة النعومة
            val tileSize = 90.dp.toPx()
            val starRadius = tileSize * 0.34f
            val strokeColor = palette.geometricPatternTint.copy(alpha = if (isDarkMode) 0.055f else 0.048f)
            val strokeWidth = 1.0.dp.toPx()

            var row = 0
            var y = tileSize * 0.5f
            while (y < h + tileSize) {
                val xOffset = if (row % 2 == 0) 0f else tileSize * 0.5f
                var x = xOffset + tileSize * 0.25f
                while (x < w + tileSize) {
                    drawEightPointIslamicStar(
                        center = Offset(x, y),
                        radius = starRadius,
                        color = strokeColor,
                        strokeWidth = strokeWidth
                    )
                    x += tileSize
                }
                y += tileSize * 0.86f
                row++
            }

            // ذرات ضوء ذهبية دافئة تطفو بسكون
            val motes = listOf(
                Triple(0.14f, 0.32f, 3.2f),
                Triple(0.84f, 0.28f, 3.8f),
                Triple(0.28f, 0.56f, 2.8f),
                Triple(0.76f, 0.54f, 3.4f),
                Triple(0.18f, 0.78f, 3.6f),
                Triple(0.64f, 0.74f, 3.0f),
                Triple(0.88f, 0.86f, 3.1f)
            )
            motes.forEachIndexed { idx, (fx, fy, baseDp) ->
                val phase = motePhase + idx * 0.9f
                val mx = w * fx + cos(phase.toDouble()).toFloat() * 12.dp.toPx()
                val my = h * fy + sin((phase * 0.72f).toDouble()).toFloat() * 15.dp.toPx()
                val shimmer = 0.34f + 0.38f * ((sin(phase.toDouble()).toFloat() + 1f) * 0.5f)
                val rPx = baseDp.dp.toPx()

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF3DC9B).copy(alpha = shimmer * (if (isDarkMode) 0.44f else 0.36f)),
                            Color(0xFFE6C275).copy(alpha = shimmer * 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(mx, my),
                        radius = rPx * 3.2f
                    ),
                    radius = rPx * 3.2f,
                    center = Offset(mx, my)
                )
                drawCircle(
                    color = Color(0xFFFFFDF7).copy(alpha = shimmer * 0.70f),
                    radius = rPx * 0.55f,
                    center = Offset(mx, my)
                )
            }
        }

        content()
    }
}

/**
 * يرسم نجمة ثمانية هندسية إسلامية (مربعان متداخلان بزاوية 45 درجة مع نواة مثمّنة ناعمة).
 */
internal fun DrawScope.drawEightPointIslamicStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val square1 = Path().apply {
        for (i in 0 until 4) {
            val angle = (i * 90.0 + 45.0) * (PI / 180.0)
            val vx = center.x + cos(angle).toFloat() * radius
            val vy = center.y + sin(angle).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    val square2 = Path().apply {
        for (i in 0 until 4) {
            val angle = (i * 90.0) * (PI / 180.0)
            val vx = center.x + cos(angle).toFloat() * radius
            val vy = center.y + sin(angle).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    drawPath(square1, color = color, style = Stroke(width = strokeWidth))
    drawPath(square2, color = color, style = Stroke(width = strokeWidth))
    drawCircle(
        color = color,
        radius = radius * 0.24f,
        center = center,
        style = Stroke(width = strokeWidth * 0.85f)
    )
}

/**
 * يرسم شبكة نجوم ثمانية إسلامية متشابكة دقيقة للترويسة المعمارية الملكية (alpha = 0.10f).
 */
internal fun DrawScope.drawInterlockingIslamicStarLattice(
    width: Float,
    height: Float,
    tilePx: Float,
    color: Color,
    strokeWidth: Float
) {
    val starRadius = tilePx * 0.42f
    var row = 0
    var y = tilePx * 0.35f
    while (y < height + tilePx) {
        val xShift = if (row % 2 == 0) 0f else tilePx * 0.5f
        var x = xShift
        while (x < width + tilePx) {
            drawEightPointIslamicStar(
                center = Offset(x, y),
                radius = starRadius,
                color = color,
                strokeWidth = strokeWidth
            )
            // خطوط ربط هندسية دقيقة بين مراكز النجوم المجاورة
            drawLine(
                color = color.copy(alpha = color.alpha * 0.65f),
                start = Offset(x + starRadius, y),
                end = Offset(x + tilePx - starRadius, y),
                strokeWidth = strokeWidth * 0.75f
            )
            x += tilePx
        }
        y += tilePx * 0.78f
        row++
    }
}
