package com.example.englishoasis

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArabicFontLoader

/**
 * خط "تجوال" المعتمد للنصوص العربية داخل واحة الإنكليزية الذكية.
 */
val EnglishTajawalFont: FontFamily
    get() = ArabicFontLoader.cachedFontFamily

/**
 * خط عريض دائري واضح للحروف والكلمات الإنكليزية (مع ضبط اتجاه LTR لها).
 */
val EnglishDisplayFont: FontFamily = FontFamily.SansSerif

/**
 * لوحة ألوان «عالم المكعبات السحرية والفضاء اللغوي 3D» لواحة الإنكليزية الذكية:
 * نيلي-بنفسجي ملكي (#21175B → #3F2A9E → #5A40CC) مع فيروزي نعناعي (#20C5B7) ومرجاني (#FF6B6B) وذهبي (#FFD166)،
 * وخلفية هادئة مريحة للعين نهاراً وليلاً.
 */
@Immutable
data class EnglishOasisPalette(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val cardBorder: Color,
    val indigoDeep: Color,
    val indigoRoyal: Color,
    val indigoBright: Color,
    val mintTurquoise: Color,
    val mintDeep: Color,
    val coralVibrant: Color,
    val coralDeep: Color,
    val goldLuminous: Color,
    val goldDeep: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val subtlePatternTint: Color
)

@Composable
fun rememberEnglishOasisPalette(isDarkMode: Boolean): EnglishOasisPalette =
    remember(isDarkMode) {
        if (isDarkMode) {
            EnglishOasisPalette(
                isDark = true,
                backgroundTop = Color(0xFF0E0B22),
                backgroundBottom = Color(0xFF161135),
                surfaceCard = Color(0xFF1A143D),
                surfaceElevated = Color(0xFF231C52),
                cardBorder = Color(0xFF6D5CE7).copy(alpha = 0.36f),
                indigoDeep = Color(0xFF19114A),
                indigoRoyal = Color(0xFF342288),
                indigoBright = Color(0xFF5339C4),
                mintTurquoise = Color(0xFF20C5B7),
                mintDeep = Color(0xFF0E8F85),
                coralVibrant = Color(0xFFFF6B6B),
                coralDeep = Color(0xFFD63E4A),
                goldLuminous = Color(0xFFFFD166),
                goldDeep = Color(0xFFE09F1F),
                inkPrimary = Color(0xFFF6F4FF),
                inkSecondary = Color(0xFFC6BEF2),
                subtlePatternTint = Color(0xFF8B7CF6).copy(alpha = 0.08f)
            )
        } else {
            EnglishOasisPalette(
                isDark = false,
                backgroundTop = Color(0xFFF4F2FF),
                backgroundBottom = Color(0xFFECE9FF),
                surfaceCard = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFF8F6FF),
                cardBorder = Color(0xFF5A40CC).copy(alpha = 0.16f),
                indigoDeep = Color(0xFF21175B),
                indigoRoyal = Color(0xFF3F2A9E),
                indigoBright = Color(0xFF5A40CC),
                mintTurquoise = Color(0xFF20C5B7),
                mintDeep = Color(0xFF0D9488),
                coralVibrant = Color(0xFFFF6B6B),
                coralDeep = Color(0xFFE04856),
                goldLuminous = Color(0xFFFFD166),
                goldDeep = Color(0xFFD99416),
                inkPrimary = Color(0xFF1C144A),
                inkSecondary = Color(0xFF564C88),
                subtlePatternTint = Color(0xFF5A40CC).copy(alpha = 0.055f)
            )
        }
    }

/**
 * زخرفة هندسية خفيفة وشفافة في الخلفية الداخلية للواحة (مكعبات متماثلة وحلقات نجوم ناعمة).
 */
internal fun DrawScope.drawEnglishMagicCubesBackdrop(tint: Color) {
    val w = size.width
    val h = size.height
    val strokeW = 1.dp.toPx()

    val cubeAnchors = listOf(
        Triple(0.12f, 0.14f, 16.dp.toPx()),
        Triple(0.86f, 0.22f, 20.dp.toPx()),
        Triple(0.20f, 0.44f, 14.dp.toPx()),
        Triple(0.82f, 0.56f, 18.dp.toPx()),
        Triple(0.15f, 0.78f, 18.dp.toPx()),
        Triple(0.88f, 0.86f, 15.dp.toPx())
    )
    cubeAnchors.forEach { (fx, fy, r) ->
        drawWireframeIsometricCube(
            center = Offset(w * fx, h * fy),
            radius = r,
            color = tint,
            strokeWidth = strokeW
        )
    }

    val ringAnchors = listOf(
        Offset(w * 0.52f, h * 0.30f) to 28.dp.toPx(),
        Offset(w * 0.46f, h * 0.68f) to 22.dp.toPx()
    )
    ringAnchors.forEach { (center, rad) ->
        drawCircle(
            color = tint.copy(alpha = tint.alpha * 0.8f),
            radius = rad,
            center = center,
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = tint,
            radius = 3.dp.toPx(),
            center = Offset(center.x + rad * 0.72f, center.y - rad * 0.48f)
        )
    }
}

internal fun DrawScope.drawWireframeIsometricCube(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val dx = radius * 0.866f
    val dy = radius * 0.5f

    val hex = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + dx, center.y - dy)
        lineTo(center.x + dx, center.y + dy)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - dx, center.y + dy)
        lineTo(center.x - dx, center.y - dy)
        close()
    }
    drawPath(hex, color = color, style = Stroke(width = strokeWidth))
    drawLine(color, Offset(center.x, center.y), Offset(center.x, center.y + radius), strokeWidth = strokeWidth)
    drawLine(color, Offset(center.x, center.y), Offset(center.x - dx, center.y - dy), strokeWidth = strokeWidth)
    drawLine(color, Offset(center.x, center.y), Offset(center.x + dx, center.y - dy), strokeWidth = strokeWidth)
}
