package com.example.reading

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * مكوّن فيكتور أنيميشن مخصّص وراقٍ لجزر المستوى الأول (دادا، دار، دور، بابا، ماما، نور، بوق نديم، وز)
 * مبني بالكامل بـ Compose Canvas ومنحنيات Bezier وطبقات تظليل ولمعان متطابقة مع أسلوب المستويين الثاني والثالث.
 */
@Composable
fun Level1IslandVectorArt(
    artType: LessonArtType,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "level1_island_art_${artType.name}")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "l1_phase"
    )
    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "l1_sway"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "l1_spin"
    )

    Canvas(modifier = modifier) {
        drawLevel1IslandArt(
            artType = artType,
            phase = phase,
            sway = sway,
            spin = spin
        )
    }
}

/**
 * رسوم فيكتور قصصية متعددة الطبقات ومتحركة لجميع جزر دروس المستوى الأول
 * بدون أي إيموجي أو أشكال مسطحة، وبنفس المستوى البصري لرسوم المستويين الثاني والثالث.
 */
internal fun DrawScope.drawLevel1IslandArt(
    artType: LessonArtType,
    phase: Float,
    sway: Float,
    spin: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val floatY = sway * h * 0.022f

    when (artType) {
        // =====================================================================
        // 1) دادا (د) — وجه طفل عربي مبتسم بدفء وخدود وردية وخصلة شعر لطيفة متمايلة
        // =====================================================================
        LessonArtType.DADA -> {
            val isBlinking = phase > 0.91f

            // قرص خلفي كريمي دافئ يبرز الرسم بوضوح فوق الجزيرة المرجانية
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7), Color(0xFFFDE68A)),
                    center = Offset(cx, h * 0.50f),
                    radius = w * 0.48f
                ),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f),
                style = Stroke(w * 0.036f)
            )

            // ياقة وكتفا الطفل باللون السماوي والذهبي
            val bibPath = Path().apply {
                moveTo(w * 0.24f, h * (0.86f + floatY))
                cubicTo(w * 0.26f, h * (0.71f + floatY), w * 0.74f, h * (0.71f + floatY), w * 0.76f, h * (0.86f + floatY))
                cubicTo(w * 0.62f, h * (0.93f + floatY), w * 0.38f, h * (0.93f + floatY), w * 0.24f, h * (0.86f + floatY))
                close()
            }
            drawPath(bibPath, brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))))
            drawPath(bibPath, color = Color(0xFF0369A1), style = Stroke(w * 0.024f, join = StrokeJoin.Round))
            // شريط مريلة أبيض صغير
            val collar = Path().apply {
                moveTo(w * 0.38f, h * (0.74f + floatY))
                cubicTo(w * 0.45f, h * (0.82f + floatY), w * 0.55f, h * (0.82f + floatY), w * 0.62f, h * (0.74f + floatY))
            }
            drawPath(collar, color = Color.White, style = Stroke(w * 0.045f, cap = StrokeCap.Round))

            // أذنان ناعمتان بتظليل داخلي
            drawCircle(Color(0xFFF3B387), w * 0.082f, Offset(w * 0.19f, h * (0.50f + floatY)))
            drawCircle(Color(0xFFE7996B), w * 0.042f, Offset(w * 0.19f, h * (0.50f + floatY)))
            drawCircle(Color(0xFFF3B387), w * 0.082f, Offset(w * 0.81f, h * (0.50f + floatY)))
            drawCircle(Color(0xFFE7996B), w * 0.042f, Offset(w * 0.81f, h * (0.50f + floatY)))

            // وجه الطفل المشرق بتدرج بشرة دافئ وإطار ناعم
            val headCenter = Offset(cx, h * (0.49f + floatY))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF6EA), Color(0xFFFFDFC2), Color(0xFFF3B387)),
                    center = Offset(w * 0.43f, h * (0.40f + floatY)),
                    radius = w * 0.38f
                ),
                radius = w * 0.30f,
                center = headCenter
            )
            drawCircle(
                color = Color(0xFFC27D52).copy(alpha = 0.55f),
                radius = w * 0.30f,
                center = headCenter,
                style = Stroke(w * 0.026f)
            )

            // غرّة شعر دافئة + خصلة علوية متمايلة بمنحنيات Bezier
            val hairCap = Path().apply {
                moveTo(w * 0.24f, h * (0.41f + floatY))
                cubicTo(w * 0.25f, h * (0.20f + floatY), w * 0.75f, h * (0.20f + floatY), w * 0.76f, h * (0.41f + floatY))
                cubicTo(w * 0.66f, h * (0.31f + floatY), w * 0.56f, h * (0.35f + floatY), w * 0.48f, h * (0.30f + floatY))
                cubicTo(w * 0.39f, h * (0.34f + floatY), w * 0.31f, h * (0.31f + floatY), w * 0.24f, h * (0.41f + floatY))
                close()
            }
            drawPath(hairCap, brush = Brush.verticalGradient(listOf(Color(0xFF451A03), Color(0xFF78350F))))
            val babyCurl = Path().apply {
                moveTo(w * 0.48f, h * (0.24f + floatY))
                cubicTo(
                    w * (0.36f + sway * 0.05f), h * (0.08f + floatY),
                    w * (0.64f + sway * 0.05f), h * (0.08f + floatY),
                    w * 0.55f, h * (0.24f + floatY)
                )
            }
            drawPath(babyCurl, color = Color(0xFF451A03), style = Stroke(w * 0.062f, cap = StrokeCap.Round))

            // عينان لامعتان ترمشان بلطف
            listOf(0.39f, 0.61f).forEach { ex ->
                if (isBlinking) {
                    val arc = Path().apply {
                        moveTo(w * (ex - 0.055f), h * (0.48f + floatY))
                        cubicTo(w * (ex - 0.02f), h * (0.43f + floatY), w * (ex + 0.02f), h * (0.43f + floatY), w * (ex + 0.055f), h * (0.48f + floatY))
                    }
                    drawPath(arc, color = Color(0xFF1E293B), style = Stroke(w * 0.042f, cap = StrokeCap.Round))
                } else {
                    drawCircle(Color(0xFF1E293B), w * 0.054f, Offset(w * ex, h * (0.47f + floatY)))
                    drawCircle(Color.White, w * 0.022f, Offset(w * (ex - 0.017f), h * (0.452f + floatY)))
                    drawCircle(Color.White.copy(alpha = 0.7f), w * 0.010f, Offset(w * (ex + 0.016f), h * (0.488f + floatY)))
                }
            }

            // خدان ورديان ناعمان
            drawOval(
                color = Color(0xFFF472B6).copy(alpha = 0.50f),
                topLeft = Offset(w * 0.24f, h * (0.52f + floatY)),
                size = Size(w * 0.13f, h * 0.085f)
            )
            drawOval(
                color = Color(0xFFF472B6).copy(alpha = 0.50f),
                topLeft = Offset(w * 0.63f, h * (0.52f + floatY)),
                size = Size(w * 0.13f, h * 0.085f)
            )

            // ابتسامة طفولية دافئة
            val smile = Path().apply {
                moveTo(w * 0.39f, h * (0.59f + floatY))
                cubicTo(w * 0.44f, h * (0.69f + floatY), w * 0.56f, h * (0.69f + floatY), w * 0.61f, h * (0.59f + floatY))
            }
            drawPath(smile, color = Color(0xFFE11D48), style = Stroke(w * 0.052f, cap = StrokeCap.Round))

            // بريق نجمة صغيرة بجانب الوجه
            drawCurvedStar(
                center = Offset(w * 0.80f, h * (0.24f - floatY)),
                outerRadius = w * 0.075f,
                innerRadius = w * 0.035f,
                filled = true
            )
        }

        // =====================================================================
        // 2) دار (ر) — بيت ريفي دافئ بسقف قرميدي أحمر ونافذة مضيئة وباب مقوّس ومدخنة بدخان متحرك
        // =====================================================================
        LessonArtType.DAR -> {
            // ظل أرضي عشبي ناعم
            drawOval(
                brush = Brush.horizontalGradient(listOf(Color(0xFF15803D).copy(alpha = 0.32f), Color(0xFF22C55E).copy(alpha = 0.45f), Color(0xFF15803D).copy(alpha = 0.32f))),
                topLeft = Offset(w * 0.08f, h * 0.80f),
                size = Size(w * 0.84f, h * 0.14f)
            )

            // مدخنة قرميدية + 3 سحابات دخان لطيفة متصاعدة باستمرار
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F))),
                topLeft = Offset(w * 0.64f, h * 0.19f),
                size = Size(w * 0.13f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
            drawRoundRect(
                color = Color(0xFF92400E),
                topLeft = Offset(w * 0.62f, h * 0.17f),
                size = Size(w * 0.17f, h * 0.055f),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
            )
            for (sIdx in 0..2) {
                val p = (phase + sIdx * 0.33f) % 1f
                val sy = h * (0.16f - p * 0.13f)
                val sx = w * (0.71f + sin((p * 2f * PI + sIdx).toDouble()).toFloat() * 0.045f)
                drawCircle(
                    color = Color.White.copy(alpha = (1f - p) * 0.88f),
                    radius = w * (0.042f + p * 0.048f),
                    center = Offset(sx, sy)
                )
            }

            // جدار البيت الأمامي الدافئ بتدرج كريمي وإطار واضح
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7), Color(0xFFFDE68A))),
                topLeft = Offset(w * 0.17f, h * 0.44f),
                size = Size(w * 0.66f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = Color(0xFFB45309).copy(alpha = 0.65f),
                topLeft = Offset(w * 0.17f, h * 0.44f),
                size = Size(w * 0.66f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = Stroke(w * 0.026f)
            )

            // سقف قرميدي أحمر منحني بطبقة ظل ولمعة
            val roofPath = Path().apply {
                moveTo(w * 0.08f, h * 0.49f)
                cubicTo(w * 0.24f, h * 0.32f, w * 0.40f, h * 0.19f, cx, h * 0.16f)
                cubicTo(w * 0.60f, h * 0.19f, w * 0.76f, h * 0.32f, w * 0.92f, h * 0.49f)
                cubicTo(w * 0.76f, h * 0.47f, w * 0.24f, h * 0.47f, w * 0.08f, h * 0.49f)
                close()
            }
            drawPath(
                roofPath,
                brush = Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFEF4444), Color(0xFFB91C1C)))
            )
            drawPath(roofPath, color = Color(0xFF7F1D1D), style = Stroke(w * 0.028f, join = StrokeJoin.Round))
            // لمعة ضوئية ناعمة على السقف القرميدي
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(w * 0.25f, h * 0.39f),
                end = Offset(w * 0.47f, h * 0.23f),
                strokeWidth = w * 0.036f,
                cap = StrokeCap.Round
            )

            // باب خشبي مقوّس بمقبض ذهبي
            val doorPath = Path().apply {
                moveTo(w * 0.51f, h * 0.86f)
                lineTo(w * 0.51f, h * 0.64f)
                cubicTo(w * 0.51f, h * 0.54f, w * 0.72f, h * 0.54f, w * 0.72f, h * 0.64f)
                lineTo(w * 0.72f, h * 0.86f)
                close()
            }
            drawPath(doorPath, brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E))))
            drawPath(doorPath, color = Color(0xFF78350F), style = Stroke(w * 0.022f))
            drawCircle(ReadingColors.SunYellow, w * 0.026f, Offset(w * 0.67f, h * 0.72f))

            // نافذة مضيئة دافئة بإطار أربعة مربعات
            val winGlow = 0.75f + 0.25f * ((sway + 1f) * 0.5f)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047).copy(alpha = winGlow), Color(0xFF38BDF8)),
                    center = Offset(w * 0.33f, h * 0.64f),
                    radius = w * 0.14f
                ),
                topLeft = Offset(w * 0.24f, h * 0.56f),
                size = Size(w * 0.19f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = Color(0xFF92400E),
                topLeft = Offset(w * 0.24f, h * 0.56f),
                size = Size(w * 0.19f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(w * 0.025f)
            )
            drawLine(Color(0xFF92400E), Offset(w * 0.335f, h * 0.56f), Offset(w * 0.335f, h * 0.74f), w * 0.02f)
            drawLine(Color(0xFF92400E), Offset(w * 0.24f, h * 0.65f), Offset(w * 0.43f, h * 0.65f), w * 0.02f)
        }

        // =====================================================================
        // 3) دور (و) — صف من بيتين متجاورين متناسقين مع شجرة صغيرة متمايلة بينهما
        // =====================================================================
        LessonArtType.DOOR -> {
            // قاعدة عشبية خضراء
            drawOval(
                brush = Brush.horizontalGradient(listOf(Color(0xFF16A34A), Color(0xFF4ADE80), Color(0xFF16A34A))),
                topLeft = Offset(w * 0.05f, h * 0.77f),
                size = Size(w * 0.90f, h * 0.16f)
            )

            // دالة مساعدة لرسم بيت متناسق بتفاصيل كاملة
            fun drawMiniCottage(
                leftX: Float,
                topY: Float,
                houseW: Float,
                houseH: Float,
                roofTop: Color,
                roofBot: Color,
                wallTint: Color
            ) {
                val wallTop = topY + houseH * 0.36f
                val wallH = houseH * 0.64f
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White, wallTint)),
                    topLeft = Offset(leftX + houseW * 0.08f, wallTop),
                    size = Size(houseW * 0.84f, wallH),
                    cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                )
                drawRoundRect(
                    color = Color(0xFF475569).copy(alpha = 0.55f),
                    topLeft = Offset(leftX + houseW * 0.08f, wallTop),
                    size = Size(houseW * 0.84f, wallH),
                    cornerRadius = CornerRadius(w * 0.035f, w * 0.035f),
                    style = Stroke(w * 0.020f)
                )
                val roof = Path().apply {
                    moveTo(leftX, wallTop + houseH * 0.06f)
                    cubicTo(
                        leftX + houseW * 0.22f, topY + houseH * 0.12f,
                        leftX + houseW * 0.42f, topY,
                        leftX + houseW * 0.50f, topY
                    )
                    cubicTo(
                        leftX + houseW * 0.58f, topY,
                        leftX + houseW * 0.78f, topY + houseH * 0.12f,
                        leftX + houseW, wallTop + houseH * 0.06f
                    )
                    close()
                }
                drawPath(roof, brush = Brush.verticalGradient(listOf(roofTop, roofBot)))
                drawPath(roof, color = Color(0xFF1E293B).copy(alpha = 0.45f), style = Stroke(w * 0.020f, join = StrokeJoin.Round))

                // باب مقوّس + نافذة مضيئة
                drawRoundRect(
                    color = Color(0xFFB45309),
                    topLeft = Offset(leftX + houseW * 0.52f, wallTop + wallH * 0.34f),
                    size = Size(houseW * 0.24f, wallH * 0.64f),
                    cornerRadius = CornerRadius(houseW * 0.12f, houseW * 0.12f)
                )
                drawRoundRect(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFDE047))),
                    topLeft = Offset(leftX + houseW * 0.20f, wallTop + wallH * 0.28f),
                    size = Size(houseW * 0.22f, wallH * 0.34f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
                drawRoundRect(
                    color = Color(0xFF78350F),
                    topLeft = Offset(leftX + houseW * 0.20f, wallTop + wallH * 0.28f),
                    size = Size(houseW * 0.22f, wallH * 0.34f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
                    style = Stroke(w * 0.015f)
                )
            }

            // البيت الأيسر (قرميدي دافئ)
            drawMiniCottage(
                leftX = w * 0.05f,
                topY = h * 0.24f,
                houseW = w * 0.42f,
                houseH = h * 0.58f,
                roofTop = Color(0xFFFF8A65),
                roofBot = Color(0xFFDC2626),
                wallTint = Color(0xFFFEF3C7)
            )
            // البيت الأيمن (أرجواني/نيلي مشرق)
            drawMiniCottage(
                leftX = w * 0.53f,
                topY = h * 0.28f,
                houseW = w * 0.42f,
                houseH = h * 0.54f,
                roofTop = Color(0xFFA78BFA),
                roofBot = Color(0xFF6D28D9),
                wallTint = Color(0xFFE0F2FE)
            )

            // شجرة صغيرة لطيفة متمايلة بين البيتين (جذع + تاج أوراق ثلاثي)
            val treeShift = sway * w * 0.022f
            drawRoundRect(
                color = Color(0xFF78350F),
                topLeft = Offset(w * 0.468f, h * 0.64f),
                size = Size(w * 0.064f, h * 0.20f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF86EFAC), Color(0xFF16A34A))),
                radius = w * 0.095f,
                center = Offset(w * 0.45f + treeShift, h * 0.61f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF86EFAC), Color(0xFF15803D))),
                radius = w * 0.095f,
                center = Offset(w * 0.55f + treeShift, h * 0.61f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFBBF7D0), Color(0xFF22C55E))),
                radius = w * 0.105f,
                center = Offset(cx + treeShift, h * 0.53f)
            )
        }

        // =====================================================================
        // 4) بابا (ب) — أيقونة أب لطيف مبتسم بملامح واضحة ودافئة (بدلاً من الشكل البيضاوي البني)
        // =====================================================================
        LessonArtType.BABA -> {
            val isBlinking = phase > 0.90f

            // قرص خلفي مشرق يمنح تبايناً رائعاً فوق الجزيرة البنفسجية
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE), Color(0xFFBAE6FD)),
                    center = Offset(cx, h * 0.50f),
                    radius = w * 0.47f
                ),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f),
                style = Stroke(w * 0.036f)
            )

            // الكتفان وقميص الأب الأنيق بياقة سماوية وربطة صغيرة
            val shoulders = Path().apply {
                moveTo(w * 0.18f, h * (0.86f + floatY * 0.6f))
                cubicTo(w * 0.22f, h * (0.69f + floatY * 0.6f), w * 0.78f, h * (0.69f + floatY * 0.6f), w * 0.82f, h * (0.86f + floatY * 0.6f))
                cubicTo(w * 0.65f, h * (0.94f + floatY * 0.6f), w * 0.35f, h * (0.94f + floatY * 0.6f), w * 0.18f, h * (0.86f + floatY * 0.6f))
                close()
            }
            drawPath(shoulders, brush = Brush.verticalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8))))
            drawPath(shoulders, color = Color(0xFF1E3A8A), style = Stroke(w * 0.024f))
            // ياقة بيضاء أنيقة
            val shirtCollar = Path().apply {
                moveTo(w * 0.40f, h * (0.71f + floatY * 0.6f))
                lineTo(cx, h * (0.82f + floatY * 0.6f))
                lineTo(w * 0.60f, h * (0.71f + floatY * 0.6f))
            }
            drawPath(shirtCollar, color = Color.White, style = Stroke(w * 0.048f, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // الأذنان
            drawCircle(Color(0xFFE7A97E), w * 0.072f, Offset(w * 0.22f, h * (0.48f + floatY)))
            drawCircle(Color(0xFFE7A97E), w * 0.072f, Offset(w * 0.78f, h * (0.48f + floatY)))

            // وجه الأب الدافئ بتدرج بشرة طبيعي وإطار ناعم
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF2E2), Color(0xFFFAD2B0), Color(0xFFE5A478)),
                    center = Offset(w * 0.44f, h * (0.39f + floatY)),
                    radius = w * 0.34f
                ),
                topLeft = Offset(w * 0.24f, h * (0.20f + floatY)),
                size = Size(w * 0.52f, h * 0.54f)
            )
            drawOval(
                color = Color(0xFF9A5B36).copy(alpha = 0.52f),
                topLeft = Offset(w * 0.24f, h * (0.20f + floatY)),
                size = Size(w * 0.52f, h * 0.54f),
                style = Stroke(w * 0.024f)
            )

            // شعر الأب المرتب بمنحنيات Bezier ولمعة خفيفة
            val fatherHair = Path().apply {
                moveTo(w * 0.23f, h * (0.43f + floatY))
                cubicTo(w * 0.21f, h * (0.14f + floatY), w * 0.79f, h * (0.14f + floatY), w * 0.77f, h * (0.43f + floatY))
                cubicTo(w * 0.72f, h * (0.28f + floatY), w * 0.58f, h * (0.31f + floatY), w * 0.45f, h * (0.26f + floatY))
                cubicTo(w * 0.35f, h * (0.31f + floatY), w * 0.27f, h * (0.33f + floatY), w * 0.23f, h * (0.43f + floatY))
                close()
            }
            drawPath(fatherHair, brush = Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF334155))))

            // الحاجبان والعينان المبتسمتان
            listOf(0.40f, 0.60f).forEach { ex ->
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(w * (ex - 0.055f), h * (0.38f + floatY)),
                    end = Offset(w * (ex + 0.055f), h * (0.38f + floatY)),
                    strokeWidth = w * 0.028f,
                    cap = StrokeCap.Round
                )
                if (isBlinking) {
                    val blink = Path().apply {
                        moveTo(w * (ex - 0.045f), h * (0.46f + floatY))
                        cubicTo(w * (ex - 0.015f), h * (0.42f + floatY), w * (ex + 0.015f), h * (0.42f + floatY), w * (ex + 0.045f), h * (0.46f + floatY))
                    }
                    drawPath(blink, color = Color(0xFF1E293B), style = Stroke(w * 0.036f, cap = StrokeCap.Round))
                } else {
                    drawCircle(Color(0xFF1E293B), w * 0.044f, Offset(w * ex, h * (0.46f + floatY)))
                    drawCircle(Color.White, w * 0.017f, Offset(w * (ex - 0.014f), h * (0.445f + floatY)))
                }
            }

            // شارب لطيف مرتب + ابتسامة دافئة
            val mustache = Path().apply {
                moveTo(cx, h * (0.55f + floatY))
                cubicTo(w * 0.44f, h * (0.52f + floatY), w * 0.37f, h * (0.55f + floatY), w * 0.34f, h * (0.59f + floatY))
                cubicTo(w * 0.41f, h * (0.60f + floatY), w * 0.46f, h * (0.58f + floatY), cx, h * (0.58f + floatY))
                cubicTo(w * 0.54f, h * (0.58f + floatY), w * 0.59f, h * (0.60f + floatY), w * 0.66f, h * (0.59f + floatY))
                cubicTo(w * 0.63f, h * (0.55f + floatY), w * 0.56f, h * (0.52f + floatY), cx, h * (0.55f + floatY))
                close()
            }
            drawPath(mustache, color = Color(0xFF1E293B))

            val fatherSmile = Path().apply {
                moveTo(w * 0.40f, h * (0.62f + floatY))
                cubicTo(w * 0.46f, h * (0.68f + floatY), w * 0.54f, h * (0.68f + floatY), w * 0.60f, h * (0.62f + floatY))
            }
            drawPath(fatherSmile, color = Color(0xFFDC2626), style = Stroke(w * 0.040f, cap = StrokeCap.Round))

            // قلب صغير متوهج بجانب الأب
            drawTinyHeart(Offset(w * 0.80f, h * (0.24f - floatY)), w * 0.085f, ReadingColors.CoralOrange)
        }

        // =====================================================================
        // 5) ماما (م) — أيقونة أم حنونة مبتسمة بحجاب ناعم وقلب متوهج
        // =====================================================================
        LessonArtType.MAMA -> {
            val isBlinking = phase > 0.92f

            // قرص خلفي لؤلؤي وردي ناعم
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFDF2F8), Color(0xFFFBCFE8)),
                    center = Offset(cx, h * 0.50f),
                    radius = w * 0.47f
                ),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f),
                style = Stroke(w * 0.036f)
            )

            // حجاب وشال الأم المنسدل بتدرج بنفسجي-وردي راقٍ
            val shawl = Path().apply {
                moveTo(w * 0.17f, h * (0.85f + floatY * 0.5f))
                cubicTo(w * 0.15f, h * (0.48f + floatY), w * 0.22f, h * (0.14f + floatY), cx, h * (0.14f + floatY))
                cubicTo(w * 0.78f, h * (0.14f + floatY), w * 0.85f, h * (0.48f + floatY), w * 0.83f, h * (0.85f + floatY * 0.5f))
                cubicTo(w * 0.66f, h * (0.94f + floatY * 0.5f), w * 0.34f, h * (0.94f + floatY * 0.5f), w * 0.17f, h * (0.85f + floatY * 0.5f))
                close()
            }
            drawPath(
                shawl,
                brush = Brush.verticalGradient(listOf(Color(0xFFC084FC), Color(0xFF9333EA), Color(0xFF6B21A8)))
            )
            drawPath(shawl, color = Color(0xFF581C87).copy(alpha = 0.6f), style = Stroke(w * 0.025f))

            // وجه الأم المبتسم الدافئ
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF7EE), Color(0xFFFFDFC4), Color(0xFFF2B38A)),
                    center = Offset(w * 0.45f, h * (0.43f + floatY)),
                    radius = w * 0.30f
                ),
                topLeft = Offset(w * 0.27f, h * (0.26f + floatY)),
                size = Size(w * 0.46f, h * 0.46f)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.80f),
                topLeft = Offset(w * 0.27f, h * (0.26f + floatY)),
                size = Size(w * 0.46f, h * 0.46f),
                style = Stroke(w * 0.026f)
            )

            // عينان حنونتان برموش لطيفة وخدان ورديان وابتسامة
            listOf(0.41f, 0.59f).forEach { ex ->
                if (isBlinking) {
                    val arc = Path().apply {
                        moveTo(w * (ex - 0.045f), h * (0.47f + floatY))
                        cubicTo(w * (ex - 0.015f), h * (0.43f + floatY), w * (ex + 0.015f), h * (0.43f + floatY), w * (ex + 0.045f), h * (0.47f + floatY))
                    }
                    drawPath(arc, color = Color(0xFF1E293B), style = Stroke(w * 0.036f, cap = StrokeCap.Round))
                } else {
                    drawCircle(Color(0xFF1E293B), w * 0.044f, Offset(w * ex, h * (0.47f + floatY)))
                    drawCircle(Color.White, w * 0.018f, Offset(w * (ex - 0.014f), h * (0.455f + floatY)))
                }
            }
            drawOval(
                color = Color(0xFFF472B6).copy(alpha = 0.46f),
                topLeft = Offset(w * 0.30f, h * (0.52f + floatY)),
                size = Size(w * 0.10f, h * 0.07f)
            )
            drawOval(
                color = Color(0xFFF472B6).copy(alpha = 0.46f),
                topLeft = Offset(w * 0.60f, h * (0.52f + floatY)),
                size = Size(w * 0.10f, h * 0.07f)
            )
            val momSmile = Path().apply {
                moveTo(w * 0.41f, h * (0.58f + floatY))
                cubicTo(w * 0.46f, h * (0.65f + floatY), w * 0.54f, h * (0.65f + floatY), w * 0.59f, h * (0.58f + floatY))
            }
            drawPath(momSmile, color = Color(0xFFE11D48), style = Stroke(w * 0.042f, cap = StrokeCap.Round))

            // قلب حب نابض بجانب الأم
            val heartScale = 0.92f + 0.16f * ((sway + 1f) * 0.5f)
            drawTinyHeart(Offset(w * 0.80f, h * (0.24f - floatY)), w * 0.095f * heartScale, Color(0xFFF43F5E))
        }

        // =====================================================================
        // 6) نور ونوري (ن، ي) — فانوس نور ذهبي متوهج بأشعة دوّارة فوق قرص سماوي ليلي
        // =====================================================================
        LessonArtType.NOOR -> {
            val center = Offset(cx, h * 0.50f)

            // قرص ليلي أزرق عميق لإبراز النور الذهبي بتباين فائق على الجزيرة الصفراء
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E3A8A), Color(0xFF172554)),
                    center = center,
                    radius = w * 0.46f
                ),
                radius = w * 0.46f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = w * 0.46f,
                center = center,
                style = Stroke(w * 0.036f)
            )

            // هالة نور وأشعة ذهبية دوّارة ناعمة
            val glowR = w * (0.34f + 0.04f * sway)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB).copy(alpha = 0.85f), Color(0xFFFACC15).copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(cx, h * 0.54f),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(cx, h * 0.54f)
            )
            rotate(degrees = spin * 0.4f, pivot = Offset(cx, h * 0.54f)) {
                for (i in 0 until 8) {
                    val a = i * (2.0 * PI / 8.0)
                    drawLine(
                        color = Color(0xFFFDE047).copy(alpha = 0.72f),
                        start = Offset(cx + (w * 0.24f * cos(a)).toFloat(), h * 0.54f + (h * 0.24f * sin(a)).toFloat()),
                        end = Offset(cx + (w * 0.36f * cos(a)).toFloat(), h * 0.54f + (h * 0.36f * sin(a)).toFloat()),
                        strokeWidth = w * 0.032f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // فانوس نور ذهبي عربي متمايل بلطف
            rotate(degrees = sway * 4.5f, pivot = Offset(cx, h * 0.18f)) {
                // حلقة التعليق العلوية
                drawCircle(Color(0xFFFDE047), w * 0.055f, Offset(cx, h * 0.19f), style = Stroke(w * 0.028f))
                // قبة الفانوس
                val dome = Path().apply {
                    moveTo(w * 0.33f, h * 0.36f)
                    cubicTo(w * 0.36f, h * 0.24f, w * 0.64f, h * 0.24f, w * 0.67f, h * 0.36f)
                    close()
                }
                drawPath(dome, brush = Brush.verticalGradient(listOf(Color(0xFFFFF3A1), Color(0xFFD97706))))
                // جسم الفانوس الزجاجي المضيء
                val body = Path().apply {
                    moveTo(w * 0.33f, h * 0.36f)
                    lineTo(w * 0.67f, h * 0.36f)
                    lineTo(w * 0.61f, h * 0.72f)
                    lineTo(w * 0.39f, h * 0.72f)
                    close()
                }
                drawPath(
                    body,
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFFEF08A), Color(0xFFF59E0B)),
                        center = Offset(cx, h * 0.53f),
                        radius = w * 0.22f
                    )
                )
                drawPath(body, color = Color(0xFFB45309), style = Stroke(w * 0.032f, join = StrokeJoin.Round))
                // قضيب زخرفي داخل الزجاج
                drawLine(Color(0xFFD97706), Offset(cx, h * 0.36f), Offset(cx, h * 0.72f), w * 0.024f)
                // قاعدة الفانوس
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFD97706), Color(0xFFFACC15), Color(0xFFB45309))),
                    topLeft = Offset(w * 0.34f, h * 0.71f),
                    size = Size(w * 0.32f, h * 0.09f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
            }
            // نجمتان صغيرتان متلألئتان
            drawCurvedStar(Offset(w * 0.23f, h * 0.30f), w * 0.062f, w * 0.028f, filled = true)
            drawCurvedStar(Offset(w * 0.78f, h * 0.34f), w * 0.052f, w * 0.024f, filled = true)
        }

        // =====================================================================
        // 7) بوق نديم (ق) — بوق نحاسي ذهبي لامع بنوتات موسيقية ملونة متحركة
        // =====================================================================
        LessonArtType.BOOQ -> {
            // قرص سماوي ناعم يبرز البوق الذهبي فوق الجزيرة المرجانية
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE), Color(0xFFBAE6FD)),
                    center = Offset(cx, h * 0.50f),
                    radius = w * 0.46f
                ),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.90f),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f),
                style = Stroke(w * 0.034f)
            )

            // جسم البوق النحاسي اللامع بزاوية ديناميكية مع نبض لطيف
            rotate(degrees = sway * 3.5f, pivot = Offset(w * 0.45f, h * 0.58f)) {
                val horn = Path().apply {
                    moveTo(w * 0.14f, h * 0.56f)
                    cubicTo(w * 0.36f, h * 0.52f, w * 0.56f, h * 0.42f, w * 0.76f, h * 0.24f)
                    lineTo(w * 0.84f, h * 0.74f)
                    cubicTo(w * 0.62f, h * 0.60f, w * 0.40f, h * 0.59f, w * 0.16f, h * 0.64f)
                    close()
                }
                drawPath(
                    horn,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFB45309)),
                        start = Offset(w * 0.20f, h * 0.26f),
                        end = Offset(w * 0.80f, h * 0.74f)
                    )
                )
                drawPath(horn, color = Color(0xFF78350F), style = Stroke(w * 0.028f, join = StrokeJoin.Round))

                // قطعة الفم الدائرية اليسرى + لمعة بيضاء
                drawRoundRect(
                    color = Color(0xFFD97706),
                    topLeft = Offset(w * 0.10f, h * 0.54f),
                    size = Size(w * 0.07f, h * 0.12f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(w * 0.24f, h * 0.55f),
                    end = Offset(w * 0.68f, h * 0.35f),
                    strokeWidth = w * 0.034f,
                    cap = StrokeCap.Round
                )

                // فوهة البوق المجسّمة
                drawOval(
                    brush = Brush.radialGradient(listOf(Color(0xFF7C2D12), Color(0xFFEA580C))),
                    topLeft = Offset(w * 0.72f, h * 0.25f),
                    size = Size(w * 0.14f, h * 0.48f)
                )
                drawOval(
                    color = Color(0xFF78350F),
                    topLeft = Offset(w * 0.72f, h * 0.25f),
                    size = Size(w * 0.14f, h * 0.48f),
                    style = Stroke(w * 0.024f)
                )
            }

            // نوتتان موسيقيتان ملونتان تتصاعدان بسلاسة
            val n1Y = h * (0.36f - phase * 0.18f)
            val n2Y = h * (0.32f - ((phase + 0.5f) % 1f) * 0.18f)
            val a1 = (1f - phase).coerceIn(0.25f, 1f)
            val a2 = (1f - ((phase + 0.5f) % 1f)).coerceIn(0.25f, 1f)

            drawCircle(ReadingColors.CoralOrange.copy(alpha = a1), w * 0.052f, Offset(w * 0.34f, n1Y))
            drawLine(ReadingColors.CoralOrange.copy(alpha = a1), Offset(w * 0.39f, n1Y), Offset(w * 0.39f, n1Y - h * 0.14f), w * 0.032f, cap = StrokeCap.Round)
            drawLine(ReadingColors.CoralOrange.copy(alpha = a1), Offset(w * 0.39f, n1Y - h * 0.14f), Offset(w * 0.46f, n1Y - h * 0.11f), w * 0.032f, cap = StrokeCap.Round)

            drawCircle(ReadingColors.BerryPurple.copy(alpha = a2), w * 0.048f, Offset(w * 0.53f, n2Y))
            drawLine(ReadingColors.BerryPurple.copy(alpha = a2), Offset(w * 0.575f, n2Y), Offset(w * 0.575f, n2Y - h * 0.13f), w * 0.032f, cap = StrokeCap.Round)
        }

        // =====================================================================
        // 8) وز وز (ز) — وزّة بيضاء قصصية تطفو برشاقة فوق أمواج زرقاء متلألئة
        // =====================================================================
        LessonArtType.WAZ -> {
            val bobY = sway * h * 0.032f

            // قرص مائي سماوي مشرق يعزز تباين الوزة البيضاء فوق الجزيرة الخضراء
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE0F2FE), Color(0xFF7DD3FC), Color(0xFF0284C7))
                ),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = w * 0.46f,
                center = Offset(cx, h * 0.50f),
                style = Stroke(w * 0.034f)
            )

            // جسم الوزة الأبيض المنحني بذيل مرتفع لطيف
            val bodyPath = Path().apply {
                moveTo(w * 0.16f, h * (0.55f + bobY))
                cubicTo(w * 0.22f, h * (0.47f + bobY), w * 0.42f, h * (0.48f + bobY), w * 0.58f, h * (0.52f + bobY))
                cubicTo(w * 0.72f, h * (0.55f + bobY), w * 0.74f, h * (0.72f + bobY), w * 0.56f, h * (0.75f + bobY))
                cubicTo(w * 0.36f, h * (0.77f + bobY), w * 0.20f, h * (0.70f + bobY), w * 0.16f, h * (0.55f + bobY))
                close()
            }
            drawPath(
                bodyPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFF8FAFC), Color(0xFFE2E8F0)),
                    center = Offset(w * 0.42f, h * (0.58f + bobY)),
                    radius = w * 0.34f
                )
            )
            drawPath(bodyPath, color = Color(0xFF475569).copy(alpha = 0.65f), style = Stroke(w * 0.024f, join = StrokeJoin.Round))

            // عنق ورأس الوزة الرشيق
            val neck = Path().apply {
                moveTo(w * 0.55f, h * (0.56f + bobY))
                cubicTo(w * 0.61f, h * (0.46f + bobY), w * 0.60f, h * (0.37f + bobY), w * 0.64f, h * (0.32f + bobY))
            }
            drawPath(neck, color = Color(0xFF475569).copy(alpha = 0.55f), style = Stroke(w * 0.175f, cap = StrokeCap.Round))
            drawPath(neck, color = Color.White, style = Stroke(w * 0.135f, cap = StrokeCap.Round))

            drawCircle(Color.White, w * 0.13f, Offset(w * 0.65f, h * (0.31f + bobY)))
            drawCircle(Color(0xFF475569).copy(alpha = 0.55f), w * 0.13f, Offset(w * 0.65f, h * (0.31f + bobY)), style = Stroke(w * 0.022f))

            // منقار برتقالي ذهبي وعين لامعة وجناح محفور
            val beak = Path().apply {
                moveTo(w * 0.75f, h * (0.28f + bobY))
                cubicTo(w * 0.84f, h * (0.29f + bobY), w * 0.90f, h * (0.33f + bobY), w * 0.89f, h * (0.36f + bobY))
                cubicTo(w * 0.84f, h * (0.38f + bobY), w * 0.78f, h * (0.38f + bobY), w * 0.75f, h * (0.36f + bobY))
                close()
            }
            drawPath(beak, brush = Brush.horizontalGradient(listOf(ReadingColors.SunYellow, ReadingColors.CoralOrange)))
            drawPath(beak, color = Color(0xFFB45309), style = Stroke(w * 0.018f, join = StrokeJoin.Round))

            drawCircle(Color(0xFF0F172A), w * 0.034f, Offset(w * 0.68f, h * (0.29f + bobY)))
            drawCircle(Color.White, w * 0.013f, Offset(w * 0.673f, h * (0.28f + bobY)))

            val wing = Path().apply {
                moveTo(w * 0.28f, h * (0.58f + bobY))
                cubicTo(w * 0.40f, h * (0.70f + bobY), w * 0.52f, h * (0.68f + bobY), w * 0.57f, h * (0.59f + bobY))
            }
            drawPath(wing, color = Color(0xFF94A3B8), style = Stroke(w * 0.040f, cap = StrokeCap.Round))

            // موجتان متلألئتان أسفل الوزة
            val wave1 = Path().apply {
                moveTo(w * 0.14f, h * 0.77f)
                cubicTo(w * 0.34f, h * (0.70f + sway * 0.03f), w * 0.58f, h * (0.83f - sway * 0.03f), w * 0.86f, h * 0.75f)
            }
            drawPath(wave1, color = Color.White.copy(alpha = 0.88f), style = Stroke(w * 0.052f, cap = StrokeCap.Round))
        }

        else -> Unit
    }
}

private fun DrawScope.drawTinyHeart(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y + radius * 0.95f)
        cubicTo(
            center.x - radius * 1.15f, center.y + radius * 0.25f,
            center.x - radius * 1.15f, center.y - radius * 0.85f,
            center.x, center.y - radius * 0.22f
        )
        cubicTo(
            center.x + radius * 1.15f, center.y - radius * 0.85f,
            center.x + radius * 1.15f, center.y + radius * 0.25f,
            center.x, center.y + radius * 0.95f
        )
        close()
    }
    drawPath(path, color = color)
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.22f)
    )
}
