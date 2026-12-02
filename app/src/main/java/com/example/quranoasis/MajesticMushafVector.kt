package com.example.quranoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * فيكتور مصحف شريف واقعي ومهيب موضوع على حامل خشبي مزخرف (رَحل) مرسوم بطبقات متعددة عبر Jetpack Compose Canvas:
 * - هالة نورانية دافئة هادئة ونجمة ثمانية إسلامية مفرّغة بخط ذهبي رقيق جداً (alpha <= 0.16f).
 * - حامل خشبي (رَحل) بلون خشب الجوز الطبيعي المتدرّج مع لمعة خشبية وزخرفة ذهبية رقيقة وظلّ أرضي راسخ.
 * - غلاف جلدي زمردي ملكي بحواف مذهّبة وطبقات أوراق جانبية متكدّسة بظلال دقيقة.
 * - صفحتان مفتوحتان بانحناء ورق طبيعي (cubicTo) ولون ورق مصحف كريمي دافئ وإطار مذهّب مزدوج
 *   وشريط عنوان سورة وسطور خطية ناعمة تتخلّلها فواصل آيات دائرية مذهّبة، مع شريط فاصل حريري بحلية ذهبية.
 */
@Composable
fun MajesticMushafVector(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    isDarkMode: Boolean = false,
    showAura: Boolean = true,
    ribbonColor: Color = Color(0xFF881337),
    contentDescriptionText: String = "المصحف الشريف على الحامل الخشبي المزخرف"
) {
    val infinite = rememberInfiniteTransition(label = "majestic_mushaf_serene_glow")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mushaf_aura_pulse"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f

        // 1) الهالة النورانية الهادئة والنجمة الثمانية الإسلامية المفرّغة بخط ذهبي رفيع (alpha <= 0.16f)
        if (showAura) {
            val auraCenter = Offset(cx, h * 0.44f)
            val auraRadius = w * 0.48f * glowPulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF6D57E).copy(alpha = if (isDarkMode) 0.24f else 0.20f),
                        Color(0xFFD4AF37).copy(alpha = if (isDarkMode) 0.10f else 0.08f),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = auraCenter
            )

            // نجمة ثمانية إسلامية مفرّغة (ربع الحزب) بخط ذهبي رفيع هادئ خلف المصحف
            val starSize = w * 0.56f
            val starTopLeft = Offset(auraCenter.x - starSize * 0.5f, auraCenter.y - starSize * 0.5f)
            val starStroke = Stroke(width = (w * 0.0085f).coerceAtLeast(0.75f))
            val starColor = Color(0xFFD4AF37).copy(alpha = if (isDarkMode) 0.15f else 0.14f)

            drawRect(
                color = starColor,
                topLeft = starTopLeft,
                size = Size(starSize, starSize),
                style = starStroke
            )
            rotate(degrees = 45f, pivot = auraCenter) {
                drawRect(
                    color = starColor,
                    topLeft = starTopLeft,
                    size = Size(starSize, starSize),
                    style = starStroke
                )
            }
            drawCircle(
                color = Color(0xFFD4AF37).copy(alpha = 0.11f),
                radius = starSize * 0.62f,
                center = auraCenter,
                style = Stroke(width = (w * 0.006f).coerceAtLeast(0.6f))
            )
        }

        // 2) ظلّ أرضي ناعم يرسّخ الحامل الخشبي بثبات ووقار
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF1A0F07).copy(alpha = if (isDarkMode) 0.42f else 0.24f),
                    Color(0xFF1A0F07).copy(alpha = if (isDarkMode) 0.16f else 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.89f),
                radius = w * 0.38f
            ),
            topLeft = Offset(w * 0.12f, h * 0.84f),
            size = Size(w * 0.76f, h * 0.11f)
        )

        // 3) الحامل الخشبي المزخرف (الرَّحل) — أرجل متقاطعة بلون جوزي طبيعي متدرّج ولمعة وحفر ذهبي رقيق
        drawOrnateWalnutRehal(w = w, h = h, cx = cx)

        // 4) الغلاف الجلدي الزمردي الملكي العميق بحوافه المذهّبة أسفل الصفحات المفتوحة
        drawEmeraldLeatherCover(w = w, h = h, cx = cx)

        // 5) تكدّس سمك الأوراق الجانبية بظلال رقيقة وتذهيب خفيف على الحافة
        drawStackedPaperEdges(w = w, h = h, cx = cx)

        // 6) الصفحتان المفتوحتان بواقعية مصحف حقيقي (منحنيات cubicTo + ظل التجليد + إطار مذهّب + سطور وفواصل آيات)
        drawOpenMushafPages(w = w, h = h, cx = cx)

        // 7) شريط فاصل حريري متدلٍّ من منتصف التجليد بحلية ذهبية صغيرة
        drawSilkenBookmarkRibbon(w = w, h = h, cx = cx, ribbonColor = ribbonColor)
    }
}

private fun DrawScope.drawOrnateWalnutRehal(w: Float, h: Float, cx: Float) {
    val woodLight = Color(0xFF7C4822)
    val woodMid = Color(0xFF4A2711)
    val woodDeep = Color(0xFF3A1E0C)
    val goldCarving = Color(0xFFD9B253)

    // الجناح الأيمن المتقاطع (من أعلى اليسار إلى أسفل اليمين)
    val legLeftToRight = Path().apply {
        moveTo(w * 0.22f, h * 0.52f)
        lineTo(w * 0.30f, h * 0.49f)
        lineTo(w * 0.76f, h * 0.86f)
        quadraticTo(w * 0.73f, h * 0.90f, w * 0.67f, h * 0.88f)
        lineTo(w * 0.20f, h * 0.57f)
        close()
    }
    drawPath(
        path = legLeftToRight,
        brush = Brush.linearGradient(
            colors = listOf(woodDeep, woodMid, woodLight, woodDeep),
            start = Offset(w * 0.22f, h * 0.50f),
            end = Offset(w * 0.75f, h * 0.88f)
        )
    )
    drawPath(
        path = legLeftToRight,
        color = Color(0xFF281205).copy(alpha = 0.60f),
        style = Stroke(width = (w * 0.008f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
    )

    // الجناح الأيسر المتقاطع (من أعلى اليمين إلى أسفل اليسار)
    val legRightToLeft = Path().apply {
        moveTo(w * 0.78f, h * 0.52f)
        lineTo(w * 0.70f, h * 0.49f)
        lineTo(w * 0.24f, h * 0.86f)
        quadraticTo(w * 0.27f, h * 0.90f, w * 0.33f, h * 0.88f)
        lineTo(w * 0.80f, h * 0.57f)
        close()
    }
    drawPath(
        path = legRightToLeft,
        brush = Brush.linearGradient(
            colors = listOf(woodLight, woodMid, woodDeep),
            start = Offset(w * 0.78f, h * 0.50f),
            end = Offset(w * 0.25f, h * 0.88f)
        )
    )
    drawPath(
        path = legRightToLeft,
        color = Color(0xFF281205).copy(alpha = 0.58f),
        style = Stroke(width = (w * 0.008f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
    )

    // لمعة خشبية ناعمة على الحافة العلوية للرجلين
    drawLine(
        color = Color(0xFFA96E3D).copy(alpha = 0.50f),
        start = Offset(w * 0.31f, h * 0.82f),
        end = Offset(w * 0.68f, h * 0.54f),
        strokeWidth = (w * 0.010f).coerceAtLeast(0.9f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFA96E3D).copy(alpha = 0.36f),
        start = Offset(w * 0.69f, h * 0.82f),
        end = Offset(w * 0.33f, h * 0.55f),
        strokeWidth = (w * 0.008f).coerceAtLeast(0.8f),
        cap = StrokeCap.Round
    )

    // عقدة التقاطع الوسطى المزخرفة بحفر ذهبي رقيق
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6B3C1B), woodDeep),
            center = Offset(cx, h * 0.72f),
            radius = w * 0.055f
        ),
        radius = w * 0.048f,
        center = Offset(cx, h * 0.72f)
    )
    drawCircle(
        color = goldCarving.copy(alpha = 0.82f),
        radius = w * 0.032f,
        center = Offset(cx, h * 0.72f),
        style = Stroke(width = (w * 0.009f).coerceAtLeast(0.8f))
    )
    drawCircle(
        color = Color(0xFFFDE68A).copy(alpha = 0.90f),
        radius = w * 0.011f,
        center = Offset(cx, h * 0.72f)
    )

    // حفر زخرفي ذهبي رقيق على طرفي الأرجل السفلية للرَحل
    listOf(Offset(w * 0.31f, h * 0.85f), Offset(w * 0.69f, h * 0.85f)).forEach { tip ->
        drawCircle(
            color = goldCarving.copy(alpha = 0.75f),
            radius = w * 0.014f,
            center = tip
        )
        drawCircle(
            color = woodDeep,
            radius = w * 0.0055f,
            center = tip
        )
    }
}

private fun DrawScope.drawEmeraldLeatherCover(w: Float, h: Float, cx: Float) {
    val emeraldDark = Color(0xFF032A20)
    val emeraldRoyal = Color(0xFF064233)
    val emeraldSheen = Color(0xFF0B5C47)
    val goldEdge = Color(0xFFD4AF37)

    // الجناح الأيسر للغلاف الجلدي الزمردي
    val leftCover = Path().apply {
        moveTo(cx, h * 0.665f)
        cubicTo(w * 0.36f, h * 0.650f, w * 0.21f, h * 0.635f, w * 0.085f, h * 0.595f)
        lineTo(w * 0.120f, h * 0.295f)
        cubicTo(w * 0.24f, h * 0.280f, w * 0.40f, h * 0.305f, cx, h * 0.340f)
        close()
    }
    drawPath(
        path = leftCover,
        brush = Brush.linearGradient(
            colors = listOf(emeraldDark, emeraldRoyal, emeraldSheen),
            start = Offset(w * 0.08f, h * 0.58f),
            end = Offset(cx, h * 0.35f)
        )
    )
    drawPath(
        path = leftCover,
        color = goldEdge.copy(alpha = 0.88f),
        style = Stroke(width = (w * 0.011f).coerceAtLeast(1.0f), join = StrokeJoin.Round)
    )

    // الجناح الأيمن للغلاف الجلدي الزمردي
    val rightCover = Path().apply {
        moveTo(cx, h * 0.665f)
        cubicTo(w * 0.64f, h * 0.650f, w * 0.79f, h * 0.635f, w * 0.915f, h * 0.595f)
        lineTo(w * 0.880f, h * 0.295f)
        cubicTo(w * 0.76f, h * 0.280f, w * 0.60f, h * 0.305f, cx, h * 0.340f)
        close()
    }
    drawPath(
        path = rightCover,
        brush = Brush.linearGradient(
            colors = listOf(emeraldSheen, emeraldRoyal, emeraldDark),
            start = Offset(cx, h * 0.35f),
            end = Offset(w * 0.92f, h * 0.58f)
        )
    )
    drawPath(
        path = rightCover,
        color = goldEdge.copy(alpha = 0.88f),
        style = Stroke(width = (w * 0.011f).coerceAtLeast(1.0f), join = StrokeJoin.Round)
    )

    // كعب التجليد السفلي الصغير في المنتصف
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(emeraldDark, emeraldSheen, emeraldDark)),
        topLeft = Offset(cx - w * 0.045f, h * 0.635f),
        size = Size(w * 0.090f, h * 0.044f),
        cornerRadius = CornerRadius(w * 0.018f)
    )
    drawRoundRect(
        color = goldEdge.copy(alpha = 0.80f),
        topLeft = Offset(cx - w * 0.045f, h * 0.635f),
        size = Size(w * 0.090f, h * 0.044f),
        cornerRadius = CornerRadius(w * 0.018f),
        style = Stroke(width = (w * 0.008f).coerceAtLeast(0.75f))
    )
}

private fun DrawScope.drawStackedPaperEdges(w: Float, h: Float, cx: Float) {
    val stackColors = listOf(
        Color(0xFFDCC99E),
        Color(0xFFE9DBB8),
        Color(0xFFF3E6C7)
    )

    // 3 طبقات متدرّجة لسمك أوراق المصحف على اليسار واليمين لإبراز الواقعية والعمق
    for (layer in 0 until 3) {
        val dy = (2 - layer) * h * 0.017f
        val dx = (2 - layer) * w * 0.008f
        val fill = stackColors[layer]

        // حافة الأوراق اليسرى
        val leftBlock = Path().apply {
            moveTo(cx, h * 0.620f + dy)
            cubicTo(w * 0.37f, h * 0.585f + dy, w * 0.22f, h * 0.595f + dy, w * 0.105f + dx, h * 0.562f + dy)
            lineTo(w * 0.132f + dx, h * 0.268f + dy * 0.45f)
            cubicTo(w * 0.25f, h * 0.250f + dy * 0.4f, w * 0.39f, h * 0.280f + dy * 0.4f, cx, h * 0.335f + dy * 0.4f)
            close()
        }
        drawPath(leftBlock, fill)
        drawPath(
            path = leftBlock,
            color = Color(0xFFAA9263).copy(alpha = 0.42f),
            style = Stroke(width = (w * 0.006f).coerceAtLeast(0.6f))
        )

        // حافة الأوراق اليمنى
        val rightBlock = Path().apply {
            moveTo(cx, h * 0.620f + dy)
            cubicTo(w * 0.63f, h * 0.585f + dy, w * 0.78f, h * 0.595f + dy, w * 0.895f - dx, h * 0.562f + dy)
            lineTo(w * 0.868f - dx, h * 0.268f + dy * 0.45f)
            cubicTo(w * 0.75f, h * 0.250f + dy * 0.4f, w * 0.61f, h * 0.280f + dy * 0.4f, cx, h * 0.335f + dy * 0.4f)
            close()
        }
        drawPath(rightBlock, fill)
        drawPath(
            path = rightBlock,
            color = Color(0xFFAA9263).copy(alpha = 0.42f),
            style = Stroke(width = (w * 0.006f).coerceAtLeast(0.6f))
        )
    }

    // تذهيب خفيف على حافة سمك الأوراق السفلية
    val giltLeft = Path().apply {
        moveTo(w * 0.112f, h * 0.582f)
        cubicTo(w * 0.24f, h * 0.614f, w * 0.38f, h * 0.608f, cx, h * 0.638f)
    }
    val giltRight = Path().apply {
        moveTo(cx, h * 0.638f)
        cubicTo(w * 0.62f, h * 0.608f, w * 0.76f, h * 0.614f, w * 0.888f, h * 0.582f)
    }
    val giltStroke = Stroke(width = (w * 0.009f).coerceAtLeast(0.8f), cap = StrokeCap.Round)
    drawPath(giltLeft, Color(0xFFD4AF37).copy(alpha = 0.58f), style = giltStroke)
    drawPath(giltRight, Color(0xFFD4AF37).copy(alpha = 0.58f), style = giltStroke)
}

private fun DrawScope.drawOpenMushafPages(w: Float, h: Float, cx: Float) {
    val paperCreamLight = Color(0xFFFFF9EC)
    val paperCreamWarm = Color(0xFFF4E7C8)
    val spineShade = Color(0xFFD3BE94)
    val goldBorder = Color(0xFFC59B33)
    val goldBright = Color(0xFFE7C664)
    val inkSoft = Color(0xFF2E241B)

    // الصفحة اليسرى بانحناء ورق طبيعي عبر cubicTo
    val leftPage = Path().apply {
        moveTo(cx, h * 0.608f)
        cubicTo(w * 0.38f, h * 0.545f, w * 0.24f, h * 0.562f, w * 0.125f, h * 0.542f)
        lineTo(w * 0.154f, h * 0.244f)
        cubicTo(w * 0.26f, h * 0.220f, w * 0.40f, h * 0.252f, cx, h * 0.324f)
        close()
    }
    drawPath(
        path = leftPage,
        brush = Brush.horizontalGradient(
            colors = listOf(paperCreamWarm, paperCreamLight, paperCreamLight, spineShade),
            startX = w * 0.125f,
            endX = cx
        )
    )

    // الصفحة اليمنى بانحناء ورق طبيعي متناظر عبر cubicTo
    val rightPage = Path().apply {
        moveTo(cx, h * 0.608f)
        cubicTo(w * 0.62f, h * 0.545f, w * 0.76f, h * 0.562f, w * 0.875f, h * 0.542f)
        lineTo(w * 0.846f, h * 0.244f)
        cubicTo(w * 0.74f, h * 0.220f, w * 0.60f, h * 0.252f, cx, h * 0.324f)
        close()
    }
    drawPath(
        path = rightPage,
        brush = Brush.horizontalGradient(
            colors = listOf(spineShade, paperCreamLight, paperCreamLight, paperCreamWarm),
            startX = cx,
            endX = w * 0.875f
        )
    )

    // ظلّ التجليد الناعم في المنتصف (Spine Shadow)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF5A4224).copy(alpha = 0.24f),
                Color(0xFF3E2B14).copy(alpha = 0.36f),
                Color(0xFF5A4224).copy(alpha = 0.22f),
                Color.Transparent
            ),
            startX = cx - w * 0.045f,
            endX = cx + w * 0.045f
        ),
        topLeft = Offset(cx - w * 0.045f, h * 0.318f),
        size = Size(w * 0.090f, h * 0.292f)
    )

    // خط التجليد الأوسط الدقيق
    drawLine(
        color = Color(0xFF6B4F2B).copy(alpha = 0.45f),
        start = Offset(cx, h * 0.324f),
        end = Offset(cx, h * 0.608f),
        strokeWidth = (w * 0.007f).coerceAtLeast(0.75f)
    )

    // تفاصيل زخرفة الصفحتين: إطار مذهّب مزدوج + شريط سورة مذهّب + سطور خطية وفواصل آيات دائرية مذهّبة
    drawSingleMushafPageDetails(
        isRightPage = false,
        w = w,
        h = h,
        cx = cx,
        goldBorder = goldBorder,
        goldBright = goldBright,
        inkSoft = inkSoft
    )
    drawSingleMushafPageDetails(
        isRightPage = true,
        w = w,
        h = h,
        cx = cx,
        goldBorder = goldBorder,
        goldBright = goldBright,
        inkSoft = inkSoft
    )
}

private fun DrawScope.drawSingleMushafPageDetails(
    isRightPage: Boolean,
    w: Float,
    h: Float,
    cx: Float,
    goldBorder: Color,
    goldBright: Color,
    inkSoft: Color
) {
    // helper يحوّل إحداثي محلي (u in 0..1 من التجليد نحو الطرف، v in 0..1 من الأعلى للأسفل) إلى إحداثي مقوّس مطابق لانحناء الصفحة
    fun pagePoint(u: Float, v: Float): Offset {
        val dir = if (isRightPage) 1f else -1f
        val topSpan = w * 0.346f
        val botSpan = w * 0.375f
        val span = topSpan + (botSpan - topSpan) * v
        val x = cx + dir * (u * span)

        // ارتفاع القوس الطبيعي للورقة المفتوحة (يرتفع قليلاً عند u ~ 0.55 ثم يهبط برقة عند الحافة)
        val archLift = -h * 0.054f * kotlin.math.sin(u * Math.PI * 0.88).toFloat()
        val topY = h * 0.324f - u * h * 0.050f + archLift * 0.85f
        val botY = h * 0.608f - u * h * 0.044f + archLift * 0.72f
        val y = topY + (botY - topY) * v
        return Offset(x, y)
    }

    // إطار مذهّب مزدوج أنيق يتبع انحناء الورق
    val outerInsets = listOf(0.09f to 0.90f, 0.13f to 0.86f)
    outerInsets.forEachIndexed { idx, (uStart, uEnd) ->
        val vTop = if (idx == 0) 0.09f else 0.125f
        val vBot = if (idx == 0) 0.90f else 0.865f
        val borderPath = Path().apply {
            val tl = pagePoint(uStart, vTop)
            val tm = pagePoint((uStart + uEnd) * 0.5f, vTop)
            val tr = pagePoint(uEnd, vTop)
            val br = pagePoint(uEnd, vBot)
            val bm = pagePoint((uStart + uEnd) * 0.5f, vBot)
            val bl = pagePoint(uStart, vBot)

            moveTo(tl.x, tl.y)
            quadraticTo(tm.x, tm.y - h * 0.008f, tr.x, tr.y)
            lineTo(br.x, br.y)
            quadraticTo(bm.x, bm.y - h * 0.006f, bl.x, bl.y)
            close()
        }
        drawPath(
            path = borderPath,
            color = if (idx == 0) goldBorder.copy(alpha = 0.86f) else goldBright.copy(alpha = 0.65f),
            style = Stroke(width = (w * (if (idx == 0) 0.0085f else 0.005f)).coerceAtLeast(0.65f))
        )
    }

    // شريط عنوان السورة المذهّب أعلى الصفحة (Cartouche)
    val headerPath = Path().apply {
        val hl = pagePoint(0.18f, 0.17f)
        val hmTop = pagePoint(0.50f, 0.16f)
        val hr = pagePoint(0.82f, 0.17f)
        val hrBot = pagePoint(0.82f, 0.26f)
        val hmBot = pagePoint(0.50f, 0.25f)
        val hlBot = pagePoint(0.18f, 0.26f)
        moveTo(hl.x, hl.y)
        quadraticTo(hmTop.x, hmTop.y - h * 0.005f, hr.x, hr.y)
        lineTo(hrBot.x, hrBot.y)
        quadraticTo(hmBot.x, hmBot.y - h * 0.005f, hlBot.x, hlBot.y)
        close()
    }
    drawPath(
        path = headerPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF0A604A).copy(alpha = 0.85f), Color(0xFF147D61).copy(alpha = 0.85f))
        )
    )
    drawPath(
        path = headerPath,
        color = goldBright,
        style = Stroke(width = (w * 0.007f).coerceAtLeast(0.7f))
    )
    // خط عنوان صغير مذهّب وسط الشريط + وردتان صغيرتان على طرفيه
    val titleA = pagePoint(0.32f, 0.215f)
    val titleB = pagePoint(0.68f, 0.215f)
    drawLine(
        color = Color(0xFFFFF3C4),
        start = titleA,
        end = titleB,
        strokeWidth = (w * 0.011f).coerceAtLeast(1.0f),
        cap = StrokeCap.Round
    )
    drawCircle(goldBright, (w * 0.010f).coerceAtLeast(1.0f), pagePoint(0.22f, 0.215f))
    drawCircle(goldBright, (w * 0.010f).coerceAtLeast(1.0f), pagePoint(0.78f, 0.215f))

    // 5 سطور رشيقة منتظمة بلون حبر داكن ناعم تتخلّلها فواصل آيات دائرية مذهّبة صغيرة
    val lineStroke = (w * 0.010f).coerceAtLeast(0.95f)
    val medallionSpecs = listOf(
        0.35f to 0.44f,
        0.47f to 0.72f,
        0.59f to 0.34f,
        0.71f to 0.62f,
        0.81f to 0.50f
    )
    medallionSpecs.forEachIndexed { rowIdx, (vPos, verseU) ->
        val pStart = pagePoint(0.18f, vPos)
        val pVerseBefore = pagePoint((verseU - 0.06f).coerceAtLeast(0.20f), vPos)
        val pVerse = pagePoint(verseU, vPos)
        val pVerseAfter = pagePoint((verseU + 0.06f).coerceAtMost(0.80f), vPos)
        val pEnd = pagePoint(if (rowIdx == 4) 0.74f else 0.82f, vPos)

        // الجزء الأول من السطر
        if (verseU - 0.06f > 0.20f) {
            val seg1 = Path().apply {
                val mid = pagePoint((0.18f + verseU - 0.06f) * 0.5f, vPos)
                moveTo(pStart.x, pStart.y)
                quadraticTo(mid.x, mid.y - h * 0.004f, pVerseBefore.x, pVerseBefore.y)
            }
            drawPath(seg1, inkSoft.copy(alpha = 0.72f), style = Stroke(lineStroke, cap = StrokeCap.Round))
        }

        // الجزء الثاني من السطر
        val endU = if (rowIdx == 4) 0.74f else 0.82f
        if (verseU + 0.06f < endU) {
            val seg2 = Path().apply {
                val mid = pagePoint((verseU + 0.06f + endU) * 0.5f, vPos)
                moveTo(pVerseAfter.x, pVerseAfter.y)
                quadraticTo(mid.x, mid.y - h * 0.004f, pEnd.x, pEnd.y)
            }
            drawPath(seg2, inkSoft.copy(alpha = 0.72f), style = Stroke(lineStroke, cap = StrokeCap.Round))
        }

        // فاصل الآية الدائري المذهّب الصغير
        val rosetteR = (w * 0.0135f).coerceAtLeast(1.3f)
        drawCircle(
            color = goldBorder,
            radius = rosetteR,
            center = pVerse
        )
        drawCircle(
            color = Color(0xFFFFF8DC),
            radius = rosetteR * 0.45f,
            center = pVerse
        )
    }
}

private fun DrawScope.drawSilkenBookmarkRibbon(
    w: Float,
    h: Float,
    cx: Float,
    ribbonColor: Color
) {
    val ribbonWidth = w * 0.044f
    val topY = h * 0.602f
    val botY = h * 0.795f

    // شريط فاصل حريري متدلٍّ برقي من منتصف المصحف وينتهي بقصّة ذيل سنونو وحلية ذهبية
    val ribbonPath = Path().apply {
        moveTo(cx - ribbonWidth * 0.50f, topY)
        lineTo(cx + ribbonWidth * 0.50f, topY)
        cubicTo(
            cx + ribbonWidth * 0.58f, (topY + botY) * 0.52f,
            cx + ribbonWidth * 0.72f, botY - h * 0.04f,
            cx + ribbonWidth * 0.60f, botY
        )
        lineTo(cx + ribbonWidth * 0.08f, botY - h * 0.028f)
        lineTo(cx - ribbonWidth * 0.42f, botY)
        cubicTo(
            cx - ribbonWidth * 0.36f, botY - h * 0.04f,
            cx - ribbonWidth * 0.48f, (topY + botY) * 0.52f,
            cx - ribbonWidth * 0.50f, topY
        )
        close()
    }

    drawPath(
        path = ribbonPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                ribbonColor,
                ribbonColor.copy(alpha = 0.92f),
                Color(0xFF4C0519).copy(alpha = 0.92f)
            ),
            startY = topY,
            endY = botY
        )
    )
    // خيط ذهبي حريري رفيع وسط الشريط وحلية ذهبية صغيرة في طرفه
    drawLine(
        color = Color(0xFFE7C664).copy(alpha = 0.75f),
        start = Offset(cx + ribbonWidth * 0.04f, topY + h * 0.02f),
        end = Offset(cx + ribbonWidth * 0.08f, botY - h * 0.038f),
        strokeWidth = (w * 0.006f).coerceAtLeast(0.6f),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = Color(0xFFF6D57E),
        radius = (w * 0.012f).coerceAtLeast(1.2f),
        center = Offset(cx + ribbonWidth * 0.08f, botY - h * 0.026f)
    )
}
