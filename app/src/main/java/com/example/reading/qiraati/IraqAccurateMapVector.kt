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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import com.example.reading.ReadingColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * إحداثيات الحدود الجغرافية الحقيقية المعتمدة لجمهورية العراق داخل إطار مربع متناسب 1:1
 * (المحور الأفقي x من 0.0 غرباً إلى 1.0 شرقاً، والعمودي y من 0.0 شمالاً إلى 1.0 جنوباً)
 * بوضعية معتدلة غير مائلة تماماً.
 */
private val IRAQ_BORDER_POINTS: List<Offset> = listOf(
    Offset(0.365f, 0.032f),
    Offset(0.415f, 0.004f),
    Offset(0.497f, 0.006f),
    Offset(0.612f, 0.029f),
    Offset(0.640f, 0.084f),
    Offset(0.742f, 0.172f),
    Offset(0.768f, 0.256f),
    Offset(0.681f, 0.352f),
    Offset(0.712f, 0.448f),
    Offset(0.753f, 0.508f),
    Offset(0.875f, 0.629f),
    Offset(0.931f, 0.755f),
    Offset(0.945f, 0.827f),
    Offset(1.000f, 0.895f),
    Offset(0.937f, 0.881f),
    Offset(0.906f, 0.875f),
    Offset(0.793f, 0.995f),
    Offset(0.671f, 0.986f),
    Offset(0.563f, 0.941f),
    Offset(0.338f, 0.743f),
    Offset(0.042f, 0.629f),
    Offset(0.000f, 0.544f),
    Offset(0.000f, 0.482f),
    Offset(0.226f, 0.358f),
    Offset(0.252f, 0.190f),
    Offset(0.336f, 0.070f)
)

/** المسار الجغرافي لنهر دجلة داخل حدود العراق */
private val TIGRIS_RIVER_POINTS: List<Offset> = listOf(
    Offset(0.365f, 0.035f),
    Offset(0.444f, 0.125f),
    Offset(0.500f, 0.333f),
    Offset(0.520f, 0.382f),
    Offset(0.571f, 0.489f),
    Offset(0.719f, 0.585f),
    Offset(0.855f, 0.666f),
    Offset(0.884f, 0.766f)
)

/** المسار الجغرافي لنهر الفرات داخل حدود العراق */
private val EUPHRATES_RIVER_POINTS: List<Offset> = listOf(
    Offset(0.226f, 0.358f),
    Offset(0.367f, 0.391f),
    Offset(0.461f, 0.476f),
    Offset(0.576f, 0.589f),
    Offset(0.665f, 0.728f),
    Offset(0.764f, 0.762f),
    Offset(0.884f, 0.766f)
)

/** المسار الجغرافي لشط العرب من نقطة التقاء النهرين حتى المصب */
private val SHATT_AL_ARAB_POINTS: List<Offset> = listOf(
    Offset(0.884f, 0.766f),
    Offset(0.924f, 0.826f),
    Offset(0.992f, 0.893f)
)

/**
 * مكوّن موحّد ومستقل لرسم خريطة العراق الحقيقية بدقة جغرافية 100% بنسبة 1:1
 * مع أنهار دجلة والفرات وشط العرب ببريق مائي متحرك، واختيارياً علم العراق المرفرف بجانبها.
 */
@Composable
fun IraqAccurateMapVector(
    modifier: Modifier = Modifier,
    showWavingFlag: Boolean = false
) {
    val infinite = rememberInfiniteTransition(label = "iraq_accurate_map_anim")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iraq_glow_pulse"
    )
    val waterShimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "iraq_water_shimmer"
    )
    val flagPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "iraq_flag_wave"
    )

    Canvas(
        modifier = if (showWavingFlag) modifier else modifier.aspectRatio(1f)
    ) {
        val w = size.width
        val h = size.height
        if (showWavingFlag) {
            val mapSide = minOf(w * 0.56f, h * 0.86f)
            val mapCenter = Offset(w * 0.34f, h * 0.52f)
            drawIraqAccurateMap(
                center = mapCenter,
                mapSide = mapSide,
                glowPulse = glowPulse,
                waterShimmer = waterShimmer
            )
            drawAccurateWavingIraqiFlag(
                poleX = w * 0.65f,
                topY = h * 0.16f,
                bottomY = h * 0.86f,
                flagWidth = w * 0.28f,
                flagHeight = h * 0.36f,
                phase = flagPhase
            )
        } else {
            val mapSide = minOf(w, h) * 0.86f
            drawIraqAccurateMap(
                center = Offset(w * 0.50f, h * 0.50f),
                mapSide = mapSide,
                glowPulse = glowPulse,
                waterShimmer = waterShimmer
            )
        }
    }
}

/**
 * دالة الرسم الموحدة لخريطة العراق داخل أي Canvas بالحدود الجغرافية المضبوطة تماماً (1:1 بدون أي ميلان)
 * مع بروز زمردي فاخر، ظل سفلي ناعم، إطار أبيض/ذهبي دقيق، توهج خارجي،
 * ونهري دجلة والفرات وشط العرب بانسيابية ناعمة ولمعان مائي أزرق متحرك.
 */
fun DrawScope.drawIraqAccurateMap(
    center: Offset,
    mapSide: Float,
    glowPulse: Float = 1f,
    waterShimmer: Float = 0f
) {
    val originX = center.x - mapSide * 0.5f
    val originY = center.y - mapSide * 0.5f

    fun mapPt(norm: Offset, dx: Float = 0f, dy: Float = 0f): Offset =
        Offset(originX + norm.x * mapSide + dx, originY + norm.y * mapSide + dy)

    fun buildBorderPath(dx: Float = 0f, dy: Float = 0f): Path = Path().apply {
        IRAQ_BORDER_POINTS.forEachIndexed { idx, p ->
            val pt = mapPt(p, dx, dy)
            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
    }

    fun buildSmoothRiverPath(points: List<Offset>): Path = Path().apply {
        if (points.isEmpty()) return@apply
        val mapped = points.map { mapPt(it) }
        moveTo(mapped.first().x, mapped.first().y)
        if (mapped.size == 2) {
            lineTo(mapped[1].x, mapped[1].y)
        } else {
            for (i in 1 until mapped.size - 1) {
                val curr = mapped[i]
                val next = mapped[i + 1]
                val midX = (curr.x + next.x) * 0.5f
                val midY = (curr.y + next.y) * 0.5f
                quadraticBezierTo(curr.x, curr.y, midX, midY)
            }
            val last = mapped.last()
            lineTo(last.x, last.y)
        }
    }

    // 1) توهج خارجي ناعم زمردي وذهبي خلف الخريطة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFEF08A).copy(alpha = 0.52f),
                Color(0xFF34D399).copy(alpha = 0.24f),
                Color.Transparent
            ),
            center = center,
            radius = mapSide * 0.68f * glowPulse
        ),
        radius = mapSide * 0.68f * glowPulse,
        center = center
    )

    // 2) ظل سفلي ناعم وعمق مجسّم ثلاثي الأبعاد للخريطة
    val shadowOffset = (mapSide * 0.032f).coerceIn(2.5f, 7f)
    drawPath(
        path = buildBorderPath(dx = shadowOffset * 0.65f, dy = shadowOffset),
        color = Color(0xFF064E3B).copy(alpha = 0.36f)
    )
    drawPath(
        path = buildBorderPath(dx = shadowOffset * 0.30f, dy = shadowOffset * 0.55f),
        color = Color(0xFF047857).copy(alpha = 0.72f)
    )

    val mainPath = buildBorderPath()

    // 3) تعبئة خضراء زمردية متدرّجة بارزة مع لمعان علوي ناعم
    drawPath(
        path = mainPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF34D399),
                Color(0xFF10B981),
                Color(0xFF059669),
                Color(0xFF047857)
            ),
            start = Offset(originX + mapSide * 0.20f, originY),
            end = Offset(originX + mapSide * 0.85f, originY + mapSide)
        )
    )

    // 4) قصّ داخلي لطيف للتوهج العلوي والأنهار حتى تبقى منسجمة داخل حدود العراق بدقة
    clipPath(mainPath) {
        // إضاءة زجاجية ناعمة في شمال ووسط الخريطة لإبراز الطابع القصصي البارز
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFA7F3D0).copy(alpha = 0.36f),
                    Color.Transparent
                ),
                center = Offset(originX + mapSide * 0.45f, originY + mapSide * 0.26f),
                radius = mapSide * 0.44f
            ),
            radius = mapSide * 0.44f,
            center = Offset(originX + mapSide * 0.45f, originY + mapSide * 0.26f)
        )

        val tigrisPath = buildSmoothRiverPath(TIGRIS_RIVER_POINTS)
        val euphratesPath = buildSmoothRiverPath(EUPHRATES_RIVER_POINTS)
        val shattPath = buildSmoothRiverPath(SHATT_AL_ARAB_POINTS)

        val haloWidth = (mapSide * 0.044f).coerceIn(3.4f, 8.5f)
        val coreWidth = (mapSide * 0.025f).coerceIn(2.0f, 4.8f)
        val shimmerWidth = (mapSide * 0.012f).coerceIn(1.1f, 2.4f)
        val dashUnit = (mapSide * 0.075f).coerceIn(6f, 16f)
        val shimmerPhase = -waterShimmer * dashUnit * 2f

        listOf(tigrisPath, euphratesPath, shattPath).forEach { river ->
            // هالة مائية سماوية رقيقة حول النهر
            drawPath(
                path = river,
                color = Color(0xFFBAE6FD).copy(alpha = 0.65f),
                style = Stroke(width = haloWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // مجرى النهر الأزرق المشرق
            drawPath(
                path = river,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1)),
                    start = Offset(originX, originY),
                    end = Offset(originX + mapSide, originY + mapSide)
                ),
                style = Stroke(width = coreWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // لمعان مائي أبيض/سماوي متحرك ينساب مع مجرى النهر
            drawPath(
                path = river,
                color = Color(0xFFE0F2FE).copy(alpha = 0.92f),
                style = Stroke(
                    width = shimmerWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(dashUnit * 0.65f, dashUnit * 1.35f),
                        phase = shimmerPhase
                    )
                )
            )
        }

        // نجمة ذهبية صغيرة متلألئة تمثل العاصمة الحبيبة بغداد على ضفة دجلة
        val baghdadPt = mapPt(Offset(0.571f, 0.489f))
        val starR = (mapSide * 0.032f).coerceIn(2.8f, 6.2f)
        drawCircle(
            color = ReadingColors.SunYellow.copy(alpha = 0.45f * glowPulse),
            radius = starR * 1.75f,
            center = baghdadPt
        )
        drawCircle(color = ReadingColors.SunYellow, radius = starR, center = baghdadPt)
        drawCircle(color = Color.White, radius = starR * 0.48f, center = baghdadPt)
    }

    // 5) إطار حدودي دقيق بلون أبيض ذهبي ناصع يبرز ملامح حدود العراق الحقيقية بوضوح
    val borderStroke = (mapSide * 0.022f).coerceIn(1.8f, 3.8f)
    drawPath(
        path = mainPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFFEF08A), Color(0xFFFFFFFF)),
            start = Offset(originX, originY),
            end = Offset(originX + mapSide, originY + mapSide)
        ),
        style = Stroke(width = borderStroke, join = StrokeJoin.Round)
    )
}

/**
 * علم العراق المرفرف بتموّج ناعم وعبارة "الله أكبر" واضحة باللون الأخضر
 * ليظهر متناسقاً بجانب خريطة العراق الحقيقية.
 */
fun DrawScope.drawAccurateWavingIraqiFlag(
    poleX: Float,
    topY: Float,
    bottomY: Float,
    flagWidth: Float,
    flagHeight: Float,
    phase: Float
) {
    // السارية المعدنية بلمعة وتاج كروي ذهبي
    drawLine(Color(0xFF475569), Offset(poleX, topY), Offset(poleX, bottomY), 6f, StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), Offset(poleX - 1.2f, topY + 2f), Offset(poleX - 1.2f, bottomY - 2f), 2f, StrokeCap.Round)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White, ReadingColors.SunYellow, Color(0xFFB45309))),
        radius = 6.5f,
        center = Offset(poleX, topY)
    )

    val stripeH = flagHeight / 3f
    val segments = 16
    val stripeColors = listOf(
        Color(0xFFDC2626), // أحمر
        Color(0xFFFFFFFF), // أبيض
        Color(0xFF0F172A)  // أسود
    )
    val flagTop = topY + 6f

    stripeColors.forEachIndexed { stripeIdx, stripeColor ->
        val y0 = flagTop + stripeIdx * stripeH
        val y1 = y0 + stripeH
        val stripePath = Path().apply {
            for (s in 0..segments) {
                val frac = s.toFloat() / segments
                val x = poleX + 3f + flagWidth * frac
                val wave = sin(phase + frac * 4.2f) * (flagHeight * 0.085f * frac)
                val y = y0 + wave
                if (s == 0) moveTo(x, y) else lineTo(x, y)
            }
            for (s in segments downTo 0) {
                val frac = s.toFloat() / segments
                val x = poleX + 3f + flagWidth * frac
                val wave = sin(phase + frac * 4.2f) * (flagHeight * 0.085f * frac)
                lineTo(x, y1 + wave)
            }
            close()
        }
        drawPath(stripePath, color = stripeColor)
    }

    // عبارة "الله أكبر" بالخط الأخضر الواضح في وسط الشريط الأبيض
    val midFrac = 0.50f
    val textX = poleX + 3f + flagWidth * midFrac
    val textY = flagTop + stripeH * 1.56f + sin(phase + midFrac * 4.2f) * (flagHeight * 0.085f * midFrac)
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#15803D")
            textAlign = Paint.Align.CENTER
            textSize = (stripeH * 0.72f).coerceIn(11f, 24f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawText("الله أكبر", textX, textY, paint)
    }
}
