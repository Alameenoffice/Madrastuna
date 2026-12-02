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
 * لوحة ألوان واحة القرآن الكريم والآداب اليومية المتناغمة مع «منصة مدرستي الذكية»
 * بدعم كامل للوضعين النهاري (كريمي-زمردي-ذهبي دافئ) والليلي (زمردي ليلي داكن مع إضاءة ذهبية).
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
            bgTop = Color(0xFF071A17),
            bgMid = Color(0xFF0A241F),
            bgBottom = Color(0xFF0D2B24),
            cardSurface = Color(0xFF102E27),
            cardSurfaceElevated = Color(0xFF14382F),
            cardBorder = Color(0xFF28574A),
            royalEmerald = Color(0xFF10B981),
            deepTeal = Color(0xFF0F766E),
            calmTurquoise = Color(0xFF2DD4BF),
            warmGold = Color(0xFFF5B731),
            softGold = Color(0xFFFDE68A),
            goldGlow = Color(0xFFD97706),
            primaryText = Color(0xFFFAF7EE),
            secondaryText = Color(0xFFCBE4DA),
            subtleSurfacePill = Color(0xFF173D33),
            geometricPatternTint = Color(0xFFF5B731)
        )
    } else {
        QuranOasisPalette(
            isDark = false,
            bgTop = Color(0xFFFFFDF6),
            bgMid = Color(0xFFF8FBF7),
            bgBottom = Color(0xFFF1F8F4),
            cardSurface = Color(0xFFFFFFFF),
            cardSurfaceElevated = Color(0xFFFFFCF3),
            cardBorder = Color(0xFFD8EBE2),
            royalEmerald = Color(0xFF065F46),
            deepTeal = Color(0xFF0F766E),
            calmTurquoise = Color(0xFF0D9488),
            warmGold = Color(0xFFD97706),
            softGold = Color(0xFFF5B731),
            goldGlow = Color(0xFFFEF3C7),
            primaryText = Color(0xFF063A2C),
            secondaryText = Color(0xFF3E5E53),
            subtleSurfacePill = Color(0xFFECF7F2),
            geometricPatternTint = Color(0xFF065F46)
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
 * خلفية زخرفية إسلامية هندسية خفيفة بـ Compose Canvas:
 * - تدرج نهاري كريمي-نعناعي دافئ (#FFFDF6 إلى #F1F8F4) أو زمردي ليلي داكن (#071A17 إلى #0D2B24).
 * - شبكة نجوم ثمانية إسلامية (Rub el Hizb) شفافة جداً (alpha = 0.05f).
 * - ذرات ضوء ذهبية دافئة تطفو ببطء شديد وهدوء.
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
            animation = tween(durationMillis = 16000, easing = LinearEasing),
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

            // هالتان هادئتان ناعمتان في الزوايا
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.softGold.copy(alpha = if (isDarkMode) 0.11f else 0.13f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.16f, h * 0.22f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.16f, h * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.calmTurquoise.copy(alpha = if (isDarkMode) 0.13f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.86f, h * 0.78f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.86f, h * 0.78f)
            )

            // شبكة نجوم ثمانية هندسية إسلامية شفافة جداً (alpha = 0.05f)
            val tileSize = 86.dp.toPx()
            val starRadius = tileSize * 0.34f
            val strokeColor = palette.geometricPatternTint.copy(alpha = 0.05f)
            val strokeWidth = 1.1.dp.toPx()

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

            // ذرات ضوء ذهبية دافئة تطفو ببطء
            val motes = listOf(
                Triple(0.14f, 0.28f, 3.6f),
                Triple(0.84f, 0.22f, 4.4f),
                Triple(0.28f, 0.52f, 3.0f),
                Triple(0.76f, 0.48f, 3.8f),
                Triple(0.18f, 0.76f, 4.2f),
                Triple(0.64f, 0.70f, 3.2f),
                Triple(0.88f, 0.84f, 3.5f),
                Triple(0.45f, 0.34f, 2.8f)
            )
            motes.forEachIndexed { idx, (fx, fy, baseDp) ->
                val phase = motePhase + idx * 0.85f
                val mx = w * fx + cos(phase.toDouble()).toFloat() * 14.dp.toPx()
                val my = h * fy + sin((phase * 0.75f).toDouble()).toFloat() * 18.dp.toPx()
                val shimmer = 0.38f + 0.42f * ((sin(phase.toDouble()).toFloat() + 1f) * 0.5f)
                val rPx = baseDp.dp.toPx()

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = shimmer * (if (isDarkMode) 0.52f else 0.42f)),
                            Color(0xFFF5B731).copy(alpha = shimmer * 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(mx, my),
                        radius = rPx * 3.4f
                    ),
                    radius = rPx * 3.4f,
                    center = Offset(mx, my)
                )
                drawCircle(
                    color = Color(0xFFFFFBEB).copy(alpha = shimmer * 0.75f),
                    radius = rPx * 0.62f,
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
