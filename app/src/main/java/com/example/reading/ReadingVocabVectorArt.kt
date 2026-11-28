package com.example.reading

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * رسوم فيكتور طفولية متقنة متعددة الطبقات بمسارات بيزيه منحنية ناعمة (cubicTo / quadraticTo)
 * وتدرجات وظلال ولمعات زجاجية للمفردات الـ 20.
 * عند تفعيل isSilhouette = true يُرسم نفس مسار الفيكتور تماماً بلون الظل الداكن لمطابقة لعبة "الشكل وظلّه" 100%.
 */
@Composable
fun VocabVectorArtCanvas(
    itemId: String,
    isSilhouette: Boolean = false,
    silhouetteColor: Color = Color(0xFF1E293B),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.44f

        fun col(color: Color): Color = if (isSilhouette) silhouetteColor else color
        fun brushV(top: Color, bottom: Color): Brush =
            if (isSilhouette) Brush.verticalGradient(listOf(silhouetteColor, silhouetteColor))
            else Brush.verticalGradient(listOf(top, bottom), startY = cy - r, endY = cy + r)

        fun drawExpressiveEye(x: Float, y: Float, rad: Float) {
            if (isSilhouette) return
            drawCircle(Color(0xFF0F172A), rad, Offset(x, y))
            drawCircle(Color.White, rad * 0.38f, Offset(x - rad * 0.28f, y - rad * 0.30f))
            drawCircle(Color.White.copy(alpha = 0.6f), rad * 0.16f, Offset(x + rad * 0.25f, y + rad * 0.26f))
        }

        when (itemId) {
            // ─────────────────────────────────────────────────────────────
            // المواصلات (مرسومة بمسارات منحنية فخمة وليست أشكالاً هندسية مسطحة)
            // ─────────────────────────────────────────────────────────────
            "plane" -> {
                // ذيل علوي انسيابي
                val tailFin = Path().apply {
                    moveTo(cx + r * 0.42f, cy - r * 0.06f)
                    cubicTo(cx + r * 0.64f, cy - r * 0.56f, cx + r * 0.86f, cy - r * 0.62f, cx + r * 0.94f, cy - r * 0.48f)
                    cubicTo(cx + r * 0.90f, cy - r * 0.22f, cx + r * 0.80f, cy - r * 0.02f, cx + r * 0.72f, cy + r * 0.08f)
                    close()
                }
                drawPath(tailFin, brushV(Color(0xFFF43F5E), Color(0xFFBE123C)))

                // جناح خلفي علوي خفيف
                val farWing = Path().apply {
                    moveTo(cx - r * 0.10f, cy - r * 0.14f)
                    cubicTo(cx + r * 0.04f, cy - r * 0.48f, cx + r * 0.22f, cy - r * 0.54f, cx + r * 0.34f, cy - r * 0.44f)
                    cubicTo(cx + r * 0.28f, cy - r * 0.26f, cx + r * 0.18f, cy - r * 0.12f, cx + r * 0.10f, cy - r * 0.08f)
                    close()
                }
                drawPath(farWing, col(Color(0xFF0284C7)))

                // هيكل الطائرة الانسيابي (مقدمة ناعمة وذيل رفيع)
                val fuselage = Path().apply {
                    moveTo(cx - r * 0.94f, cy + r * 0.10f)
                    cubicTo(cx - r * 0.92f, cy - r * 0.24f, cx - r * 0.38f, cy - r * 0.32f, cx + r * 0.16f, cy - r * 0.24f)
                    cubicTo(cx + r * 0.58f, cy - r * 0.18f, cx + r * 0.88f, cy - r * 0.08f, cx + r * 0.96f, cy + r * 0.04f)
                    cubicTo(cx + r * 0.84f, cy + r * 0.22f, cx + r * 0.30f, cy + r * 0.32f, cx - r * 0.34f, cy + r * 0.30f)
                    cubicTo(cx - r * 0.76f, cy + r * 0.28f, cx - r * 0.96f, cy + r * 0.22f, cx - r * 0.94f, cy + r * 0.10f)
                    close()
                }
                drawPath(fuselage, brushV(Color(0xFFF8FAFC), Color(0xFFCBD5E1)))
                if (!isSilhouette) {
                    drawPath(fuselage, Color(0xFF475569), style = Stroke(2.6f, join = StrokeJoin.Round))
                    // شريط أزرق زاهٍ على الهيكل
                    val stripe = Path().apply {
                        moveTo(cx - r * 0.82f, cy + r * 0.14f)
                        quadraticTo(cx, cy + r * 0.18f, cx + r * 0.82f, cy + r * 0.04f)
                    }
                    drawPath(stripe, Color(0xFF0EA5E9), style = Stroke(r * 0.10f, cap = StrokeCap.Round))
                    // زجاج قمرة القيادة بلمعة زجاجية
                    val cockpit = Path().apply {
                        moveTo(cx - r * 0.76f, cy - r * 0.04f)
                        cubicTo(cx - r * 0.70f, cy - r * 0.18f, cx - r * 0.48f, cy - r * 0.20f, cx - r * 0.38f, cy - r * 0.14f)
                        lineTo(cx - r * 0.42f, cy - r * 0.02f)
                        close()
                    }
                    drawPath(cockpit, Color(0xFF38BDF8))
                    // نوافذ الركاب الدائرية المضيئة
                    for (i in 0..3) {
                        val wx = cx - r * 0.20f + i * (r * 0.20f)
                        drawCircle(Color(0xFF0284C7), r * 0.07f, Offset(wx, cy - r * 0.05f))
                        drawCircle(Color(0xFFE0F2FE), r * 0.035f, Offset(wx - r * 0.015f, cy - r * 0.065f))
                    }
                }

                // الجناح الرئيسي المائل بانسيابية مع محرك
                val mainWing = Path().apply {
                    moveTo(cx - r * 0.24f, cy + r * 0.10f)
                    cubicTo(cx - r * 0.02f, cy + r * 0.14f, cx + r * 0.36f, cy + r * 0.48f, cx + r * 0.24f, cy + r * 0.64f)
                    cubicTo(cx + r * 0.06f, cy + r * 0.66f, cx - r * 0.20f, cy + r * 0.38f, cx - r * 0.36f, cy + r * 0.18f)
                    close()
                }
                drawPath(mainWing, brushV(Color(0xFF38BDF8), Color(0xFF0284C7)))
                // محرك نفاث صغير أسفل الجناح
                drawOval(
                    color = col(Color(0xFFF59E0B)),
                    topLeft = Offset(cx - r * 0.20f, cy + r * 0.30f),
                    size = Size(r * 0.30f, r * 0.16f)
                )
            }

            "ship" -> {
                // سارية العلم والراية الرفافة
                drawLine(col(Color(0xFF78350F)), Offset(cx - r * 0.04f, cy - r * 0.88f), Offset(cx - r * 0.04f, cy + r * 0.16f), r * 0.08f, StrokeCap.Round)
                val pennant = Path().apply {
                    moveTo(cx - r * 0.02f, cy - r * 0.88f)
                    quadraticTo(cx + r * 0.22f, cy - r * 0.94f, cx + r * 0.38f, cy - r * 0.78f)
                    quadraticTo(cx + r * 0.20f, cy - r * 0.72f, cx - r * 0.02f, cy - r * 0.70f)
                    close()
                }
                drawPath(pennant, col(Color(0xFFEF4444)))

                // الشراع الكبير المنتفخ بالرياح (منحني بيزيه ناعم)
                val mainSail = Path().apply {
                    moveTo(cx - r * 0.06f, cy - r * 0.78f)
                    cubicTo(cx + r * 0.64f, cy - r * 0.56f, cx + r * 0.72f, cy - r * 0.08f, cx + r * 0.52f, cy + r * 0.12f)
                    quadraticTo(cx + r * 0.22f, cy + r * 0.04f, cx - r * 0.06f, cy + r * 0.12f)
                    close()
                }
                drawPath(mainSail, brushV(Color(0xFFFFFBEB), Color(0xFFFDE68A)))
                if (!isSilhouette) {
                    drawPath(mainSail, Color(0xFFD97706), style = Stroke(2.4f, join = StrokeJoin.Round))
                }

                // الشراع الأمامي المنحني
                val jibSail = Path().apply {
                    moveTo(cx - r * 0.12f, cy - r * 0.68f)
                    cubicTo(cx - r * 0.60f, cy - r * 0.36f, cx - r * 0.74f, cy - r * 0.04f, cx - r * 0.68f, cy + r * 0.12f)
                    quadraticTo(cx - r * 0.38f, cy + r * 0.06f, cx - r * 0.12f, cy + r * 0.12f)
                    close()
                }
                drawPath(jibSail, brushV(Color(0xFFFB923C), Color(0xFFEA580C)))

                // قمرة السفينة
                drawRoundRect(
                    color = col(Color(0xFFF8FAFC)),
                    topLeft = Offset(cx - r * 0.44f, cy + r * 0.06f),
                    size = Size(r * 0.88f, r * 0.24f),
                    cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
                )

                // هيكل السفينة المنحني الفخم
                val hull = Path().apply {
                    moveTo(cx - r * 0.94f, cy + r * 0.22f)
                    quadraticTo(cx, cy + r * 0.34f, cx + r * 0.94f, cy + r * 0.20f)
                    cubicTo(cx + r * 0.82f, cy + r * 0.66f, cx + r * 0.56f, cy + r * 0.78f, cx, cy + r * 0.78f)
                    cubicTo(cx - r * 0.56f, cy + r * 0.78f, cx - r * 0.82f, cy + r * 0.66f, cx - r * 0.94f, cy + r * 0.22f)
                    close()
                }
                drawPath(hull, brushV(Color(0xFF0284C7), Color(0xFF0369A1)))
                if (!isSilhouette) {
                    // شريط أحمر أنيق ونوافذ دائرية وموجة ماء
                    drawLine(Color(0xFFF43F5E), Offset(cx - r * 0.84f, cy + r * 0.34f), Offset(cx + r * 0.84f, cy + r * 0.34f), r * 0.08f, StrokeCap.Round)
                    for (px in listOf(-0.34f, 0f, 0.34f)) {
                        drawCircle(Color(0xFFFEF08A), r * 0.09f, Offset(cx + r * px, cy + r * 0.54f))
                        drawCircle(Color(0xFF0F172A).copy(alpha = 0.25f), r * 0.09f, Offset(cx + r * px, cy + r * 0.54f), style = Stroke(2f))
                    }
                    val wave = Path().apply {
                        moveTo(cx - r * 0.94f, cy + r * 0.82f)
                        quadraticTo(cx - r * 0.45f, cy + r * 0.70f, cx, cy + r * 0.82f)
                        quadraticTo(cx + r * 0.45f, cy + r * 0.92f, cx + r * 0.94f, cy + r * 0.80f)
                    }
                    drawPath(wave, Color(0xFF38BDF8), style = Stroke(r * 0.10f, cap = StrokeCap.Round))
                }
            }

            "car" -> {
                // هيكل سيارة منحني مرح (Beetle / Hatchback)
                val body = Path().apply {
                    moveTo(cx - r * 0.92f, cy + r * 0.44f)
                    cubicTo(cx - r * 0.96f, cy + r * 0.04f, cx - r * 0.74f, cy - r * 0.08f, cx - r * 0.56f, cy - r * 0.14f)
                    cubicTo(cx - r * 0.44f, cy - r * 0.58f, cx - r * 0.10f, cy - r * 0.66f, cx + r * 0.22f, cy - r * 0.58f)
                    cubicTo(cx + r * 0.52f, cy - r * 0.50f, cx + r * 0.66f, cy - r * 0.18f, cx + r * 0.74f, cy - r * 0.08f)
                    cubicTo(cx + r * 0.94f, cy - r * 0.02f, cx + r * 0.98f, cy + r * 0.22f, cx + r * 0.92f, cy + r * 0.44f)
                    close()
                }
                drawPath(body, brushV(Color(0xFF38BDF8), Color(0xFF2563EB)))
                if (!isSilhouette) {
                    // نافذتان زجاجيتان لامعتان
                    val leftWin = Path().apply {
                        moveTo(cx - r * 0.44f, cy - r * 0.10f)
                        cubicTo(cx - r * 0.34f, cy - r * 0.46f, cx - r * 0.12f, cy - r * 0.52f, cx - r * 0.02f, cy - r * 0.48f)
                        lineTo(cx - r * 0.02f, cy - r * 0.10f)
                        close()
                    }
                    val rightWin = Path().apply {
                        moveTo(cx + r * 0.08f, cy - r * 0.48f)
                        cubicTo(cx + r * 0.34f, cy - r * 0.46f, cx + r * 0.50f, cy - r * 0.26f, cx + r * 0.56f, cy - r * 0.10f)
                        lineTo(cx + r * 0.08f, cy - r * 0.10f)
                        close()
                    }
                    drawPath(leftWin, Color(0xFFE0F2FE))
                    drawPath(rightWin, Color(0xFFBAE6FD))
                    // مصباح أمامي متوهج
                    drawCircle(Color(0xFFFEF08A), r * 0.12f, Offset(cx - r * 0.80f, cy + r * 0.16f))
                    // مصد سفلي
                    drawRoundRect(Color(0xFFF8FAFC), Offset(cx - r * 0.96f, cy + r * 0.34f), Size(r * 1.92f, r * 0.14f), CornerRadius(8f, 8f))
                }
                // العجلتان
                drawCircle(col(Color(0xFF1E293B)), r * 0.27f, Offset(cx - r * 0.50f, cy + r * 0.46f))
                drawCircle(col(Color(0xFF1E293B)), r * 0.27f, Offset(cx + r * 0.50f, cy + r * 0.46f))
                if (!isSilhouette) {
                    drawCircle(Color(0xFFF1F5F9), r * 0.13f, Offset(cx - r * 0.50f, cy + r * 0.46f))
                    drawCircle(Color(0xFFF1F5F9), r * 0.13f, Offset(cx + r * 0.50f, cy + r * 0.46f))
                    drawCircle(Color(0xFF64748B), r * 0.05f, Offset(cx - r * 0.50f, cy + r * 0.46f))
                    drawCircle(Color(0xFF64748B), r * 0.05f, Offset(cx + r * 0.50f, cy + r * 0.46f))
                }
            }

            "train" -> {
                // سحابة بخار لطيفة فوق المدخنة
                if (!isSilhouette) {
                    drawCircle(Color(0xFFE2E8F0), r * 0.16f, Offset(cx - r * 0.42f, cy - r * 0.82f))
                    drawCircle(Color(0xFFF1F5F9), r * 0.12f, Offset(cx - r * 0.22f, cy - r * 0.88f))
                }
                // مدخنة متسعة الأعلى
                val chimney = Path().apply {
                    moveTo(cx - r * 0.64f, cy - r * 0.68f)
                    lineTo(cx - r * 0.34f, cy - r * 0.68f)
                    lineTo(cx - r * 0.40f, cy - r * 0.22f)
                    lineTo(cx - r * 0.58f, cy - r * 0.22f)
                    close()
                }
                drawPath(chimney, col(Color(0xFFEF4444)))
                // مقصورة السائق بسقف منحني
                drawRoundRect(col(Color(0xFF10B981)), Offset(cx + r * 0.02f, cy - r * 0.62f), Size(r * 0.78f, r * 1.06f), CornerRadius(r * 0.14f, r * 0.14f))
                drawRoundRect(col(Color(0xFFEF4444)), Offset(cx - r * 0.06f, cy - r * 0.70f), Size(r * 0.94f, r * 0.16f), CornerRadius(r * 0.08f, r * 0.08f))
                // مرجل القطار الأمامي
                drawRoundRect(brushV(Color(0xFF22C55E), Color(0xFF059669)), Offset(cx - r * 0.80f, cy - r * 0.24f), Size(r * 1.62f, r * 0.68f), CornerRadius(r * 0.18f, r * 0.18f))
                // واقي السكة الأمامي
                val bumper = Path().apply {
                    moveTo(cx - r * 0.78f, cy + r * 0.14f)
                    lineTo(cx - r * 0.98f, cy + r * 0.46f)
                    lineTo(cx - r * 0.72f, cy + r * 0.46f)
                    close()
                }
                drawPath(bumper, col(Color(0xFFF59E0B)))
                if (!isSilhouette) {
                    drawRoundRect(Color(0xFFFEF08A), Offset(cx + r * 0.16f, cy - r * 0.46f), Size(r * 0.48f, r * 0.34f), CornerRadius(8f, 8f))
                    drawCircle(Color(0xFFFEF08A), r * 0.10f, Offset(cx - r * 0.76f, cy - r * 0.04f))
                }
                // ثلاث عجلات متصلة بقضيب
                drawCircle(col(Color(0xFF1E293B)), r * 0.24f, Offset(cx + r * 0.44f, cy + r * 0.50f))
                drawCircle(col(Color(0xFF1E293B)), r * 0.21f, Offset(cx - r * 0.04f, cy + r * 0.52f))
                drawCircle(col(Color(0xFF1E293B)), r * 0.21f, Offset(cx - r * 0.50f, cy + r * 0.52f))
                if (!isSilhouette) {
                    drawCircle(Color(0xFFFACC15), r * 0.10f, Offset(cx + r * 0.44f, cy + r * 0.50f))
                    drawCircle(Color(0xFFFACC15), r * 0.09f, Offset(cx - r * 0.04f, cy + r * 0.52f))
                    drawCircle(Color(0xFFFACC15), r * 0.09f, Offset(cx - r * 0.50f, cy + r * 0.52f))
                    drawLine(Color(0xFFCBD5E1), Offset(cx - r * 0.50f, cy + r * 0.52f), Offset(cx + r * 0.44f, cy + r * 0.50f), 4f, StrokeCap.Round)
                }
            }

            "bicycle" -> {
                val leftW = Offset(cx - r * 0.56f, cy + r * 0.34f)
                val rightW = Offset(cx + r * 0.56f, cy + r * 0.34f)
                drawCircle(col(Color(0xFF1E293B)), r * 0.34f, leftW, style = Stroke(r * 0.13f))
                drawCircle(col(Color(0xFF1E293B)), r * 0.34f, rightW, style = Stroke(r * 0.13f))
                if (!isSilhouette) {
                    drawCircle(Color(0xFF94A3B8), r * 0.25f, leftW, style = Stroke(2.5f))
                    drawCircle(Color(0xFF94A3B8), r * 0.25f, rightW, style = Stroke(2.5f))
                }
                // إطار الدراجة المنحني
                drawLine(col(Color(0xFF10B981)), leftW, Offset(cx - r * 0.16f, cy - r * 0.26f), r * 0.11f, StrokeCap.Round)
                drawLine(col(Color(0xFF10B981)), Offset(cx - r * 0.16f, cy - r * 0.26f), Offset(cx + r * 0.34f, cy - r * 0.24f), r * 0.11f, StrokeCap.Round)
                drawLine(col(Color(0xFF10B981)), Offset(cx + r * 0.34f, cy - r * 0.24f), rightW, r * 0.11f, StrokeCap.Round)
                drawLine(col(Color(0xFF10B981)), leftW, Offset(cx + r * 0.04f, cy + r * 0.32f), r * 0.10f, StrokeCap.Round)
                drawLine(col(Color(0xFF10B981)), Offset(cx + r * 0.04f, cy + r * 0.32f), Offset(cx + r * 0.34f, cy - r * 0.24f), r * 0.10f, StrokeCap.Round)
                // مقعد ومقود وسلة أمامية
                drawRoundRect(col(Color(0xFFEF4444)), Offset(cx - r * 0.36f, cy - r * 0.40f), Size(r * 0.34f, r * 0.14f), CornerRadius(8f, 8f))
                val handle = Path().apply {
                    moveTo(cx + r * 0.34f, cy - r * 0.24f)
                    lineTo(cx + r * 0.28f, cy - r * 0.50f)
                    quadraticTo(cx + r * 0.44f, cy - r * 0.56f, cx + r * 0.50f, cy - r * 0.44f)
                }
                drawPath(handle, col(Color(0xFF334155)), style = Stroke(r * 0.10f, cap = StrokeCap.Round))
                drawRoundRect(col(Color(0xFFF59E0B)), Offset(cx + r * 0.44f, cy - r * 0.36f), Size(r * 0.30f, r * 0.26f), CornerRadius(6f, 6f))
            }

            // ─────────────────────────────────────────────────────────────
            // الحيوانات (بما فيها إصلاح وضوح الأرنب الأبيض بحدود دافئة وخلفية باستيل)
            // ─────────────────────────────────────────────────────────────
            "rabbit" -> {
                // خلفية دائرية باستيل دافئة داخل البطاقة (تُخفى في وضع الظل ليطابق مسار الأرنب تماماً!)
                if (!isSilhouette) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFCE7F3), Color(0xFFFDF2F8), Color(0xFFF5D0FE).copy(alpha = 0.45f)),
                            center = Offset(cx, cy + r * 0.04f),
                            radius = r * 1.02f
                        ),
                        radius = r * 0.98f,
                        center = Offset(cx, cy + r * 0.04f)
                    )
                }
                val rabbitOutline = Color(0xFF94A3B8)
                // أذنان طويلتان مقوّستان
                val leftEar = Path().apply {
                    moveTo(cx - r * 0.22f, cy - r * 0.22f)
                    cubicTo(cx - r * 0.56f, cy - r * 0.44f, cx - r * 0.54f, cy - r * 0.98f, cx - r * 0.32f, cy - r * 0.98f)
                    cubicTo(cx - r * 0.12f, cy - r * 0.96f, cx - r * 0.08f, cy - r * 0.46f, cx - r * 0.12f, cy - r * 0.22f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + r * 0.22f, cy - r * 0.22f)
                    cubicTo(cx + r * 0.56f, cy - r * 0.44f, cx + r * 0.54f, cy - r * 0.98f, cx + r * 0.32f, cy - r * 0.98f)
                    cubicTo(cx + r * 0.12f, cy - r * 0.96f, cx + r * 0.08f, cy - r * 0.46f, cx + r * 0.12f, cy - r * 0.22f)
                    close()
                }
                drawPath(leftEar, col(Color(0xFFFFFFFF)))
                drawPath(rightEar, col(Color(0xFFFFFFFF)))
                if (!isSilhouette) {
                    drawPath(leftEar, rabbitOutline, style = Stroke(3.2f, join = StrokeJoin.Round))
                    drawPath(rightEar, rabbitOutline, style = Stroke(3.2f, join = StrokeJoin.Round))
                    drawOval(Color(0xFFF9A8D4), Offset(cx - r * 0.39f, cy - r * 0.84f), Size(r * 0.16f, r * 0.52f))
                    drawOval(Color(0xFFF9A8D4), Offset(cx + r * 0.23f, cy - r * 0.84f), Size(r * 0.16f, r * 0.52f))
                }
                // رأس الأرنب المنتفخ اللطيف
                val head = Path().apply {
                    moveTo(cx, cy - r * 0.32f)
                    cubicTo(cx + r * 0.62f, cy - r * 0.32f, cx + r * 0.72f, cy + r * 0.22f, cx + r * 0.62f, cy + r * 0.58f)
                    cubicTo(cx + r * 0.48f, cy + r * 0.86f, cx - r * 0.48f, cy + r * 0.86f, cx - r * 0.62f, cy + r * 0.58f)
                    cubicTo(cx - r * 0.72f, cy + r * 0.22f, cx - r * 0.62f, cy - r * 0.32f, cx, cy - r * 0.32f)
                    close()
                }
                drawPath(head, brushV(Color(0xFFFFFFFF), Color(0xFFF1F5F9)))
                if (!isSilhouette) {
                    drawPath(head, rabbitOutline, style = Stroke(3.4f, join = StrokeJoin.Round))
                    // خدود وردية ناعمة
                    drawCircle(Color(0xFFFBCFE8), r * 0.13f, Offset(cx - r * 0.38f, cy + r * 0.36f))
                    drawCircle(Color(0xFFFBCFE8), r * 0.13f, Offset(cx + r * 0.38f, cy + r * 0.36f))
                    drawExpressiveEye(cx - r * 0.24f, cy + r * 0.12f, r * 0.11f)
                    drawExpressiveEye(cx + r * 0.24f, cy + r * 0.12f, r * 0.11f)
                    // أنف وردي وابتسامة
                    drawOval(Color(0xFFF43F5E), Offset(cx - r * 0.11f, cy + r * 0.28f), Size(r * 0.22f, r * 0.14f))
                    drawArc(Color(0xFF64748B), 0f, 180f, false, Offset(cx - r * 0.16f, cy + r * 0.38f), Size(r * 0.16f, r * 0.14f), style = Stroke(2.8f, cap = StrokeCap.Round))
                    drawArc(Color(0xFF64748B), 0f, 180f, false, Offset(cx, cy + r * 0.38f), Size(r * 0.16f, r * 0.14f), style = Stroke(2.8f, cap = StrokeCap.Round))
                }
            }

            "lion" -> {
                // لبدة شمسية متصلة ناعمة
                val manePath = Path()
                val petals = 12
                for (i in 0 until petals) {
                    val a1 = (i * 2.0 * PI / petals)
                    val aMid = ((i + 0.5) * 2.0 * PI / petals)
                    val a2 = ((i + 1) * 2.0 * PI / petals)
                    val p1 = Offset(cx + (cos(a1) * r * 0.72f).toFloat(), cy + (sin(a1) * r * 0.72f).toFloat())
                    val ctrl = Offset(cx + (cos(aMid) * r * 1.08f).toFloat(), cy + (sin(aMid) * r * 1.08f).toFloat())
                    val p2 = Offset(cx + (cos(a2) * r * 0.72f).toFloat(), cy + (sin(a2) * r * 0.72f).toFloat())
                    if (i == 0) manePath.moveTo(p1.x, p1.y)
                    manePath.quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
                }
                manePath.close()
                drawPath(manePath, brushV(Color(0xFFEA580C), Color(0xFFB45309)))
                drawCircle(col(Color(0xFFF59E0B)), r * 0.23f, Offset(cx - r * 0.54f, cy - r * 0.52f))
                drawCircle(col(Color(0xFFF59E0B)), r * 0.23f, Offset(cx + r * 0.54f, cy - r * 0.52f))
                drawCircle(brushV(Color(0xFFFDE047), Color(0xFFF59E0B)), r * 0.64f, Offset(cx, cy))
                if (!isSilhouette) {
                    drawOval(Color(0xFFFEF3C7), Offset(cx - r * 0.34f, cy + r * 0.04f), Size(r * 0.68f, r * 0.44f))
                    drawExpressiveEye(cx - r * 0.24f, cy - r * 0.12f, r * 0.11f)
                    drawExpressiveEye(cx + r * 0.24f, cy - r * 0.12f, r * 0.11f)
                    val nose = Path().apply {
                        moveTo(cx - r * 0.14f, cy + r * 0.06f)
                        lineTo(cx + r * 0.14f, cy + r * 0.06f)
                        lineTo(cx, cy + r * 0.22f)
                        close()
                    }
                    drawPath(nose, Color(0xFF78350F))
                    drawArc(Color(0xFF78350F), 15f, 150f, false, Offset(cx - r * 0.20f, cy + r * 0.18f), Size(r * 0.40f, r * 0.20f), style = Stroke(3f, cap = StrokeCap.Round))
                }
            }

            "elephant" -> {
                val leftEar = Path().apply {
                    moveTo(cx - r * 0.38f, cy - r * 0.44f)
                    cubicTo(cx - r * 1.06f, cy - r * 0.56f, cx - r * 1.06f, cy + r * 0.48f, cx - r * 0.42f, cy + r * 0.42f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + r * 0.38f, cy - r * 0.44f)
                    cubicTo(cx + r * 1.06f, cy - r * 0.56f, cx + r * 1.06f, cy + r * 0.48f, cx + r * 0.42f, cy + r * 0.42f)
                    close()
                }
                drawPath(leftEar, brushV(Color(0xFFA78BFA), Color(0xFF7C3AED)))
                drawPath(rightEar, brushV(Color(0xFFA78BFA), Color(0xFF7C3AED)))
                if (!isSilhouette) {
                    drawOval(Color(0xFFFBCFE8), Offset(cx - r * 0.88f, cy - r * 0.32f), Size(r * 0.38f, r * 0.58f))
                    drawOval(Color(0xFFFBCFE8), Offset(cx + r * 0.50f, cy - r * 0.32f), Size(r * 0.38f, r * 0.58f))
                }
                drawCircle(brushV(Color(0xFFC4B5FD), Color(0xFF8B5CF6)), r * 0.62f, Offset(cx, cy - r * 0.06f))
                val trunk = Path().apply {
                    moveTo(cx, cy + r * 0.14f)
                    cubicTo(cx - r * 0.04f, cy + r * 0.78f, cx + r * 0.18f, cy + r * 0.90f, cx + r * 0.42f, cy + r * 0.72f)
                }
                drawPath(trunk, col(Color(0xFF8B5CF6)), style = Stroke(r * 0.26f, cap = StrokeCap.Round))
                drawExpressiveEye(cx - r * 0.24f, cy - r * 0.16f, r * 0.10f)
                drawExpressiveEye(cx + r * 0.24f, cy - r * 0.16f, r * 0.10f)
            }

            "cat" -> {
                val leftEar = Path().apply {
                    moveTo(cx - r * 0.64f, cy - r * 0.18f)
                    quadraticTo(cx - r * 0.66f, cy - r * 0.88f, cx - r * 0.48f, cy - r * 0.92f)
                    quadraticTo(cx - r * 0.26f, cy - r * 0.74f, cx - r * 0.12f, cy - r * 0.56f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + r * 0.64f, cy - r * 0.18f)
                    quadraticTo(cx + r * 0.66f, cy - r * 0.88f, cx + r * 0.48f, cy - r * 0.92f)
                    quadraticTo(cx + r * 0.26f, cy - r * 0.74f, cx + r * 0.12f, cy - r * 0.56f)
                    close()
                }
                drawPath(leftEar, col(Color(0xFFF97316)))
                drawPath(rightEar, col(Color(0xFFF97316)))
                drawOval(brushV(Color(0xFFFDBA74), Color(0xFFFB923C)), Offset(cx - r * 0.76f, cy - r * 0.58f), Size(r * 1.52f, r * 1.32f))
                if (!isSilhouette) {
                    drawExpressiveEye(cx - r * 0.28f, cy - r * 0.04f, r * 0.11f)
                    drawExpressiveEye(cx + r * 0.28f, cy - r * 0.04f, r * 0.11f)
                    drawCircle(Color(0xFFF43F5E), r * 0.09f, Offset(cx, cy + r * 0.14f))
                    drawLine(Color(0xFF7C2D12), Offset(cx - r * 0.40f, cy + r * 0.14f), Offset(cx - r * 0.86f, cy + r * 0.06f), 2.5f, StrokeCap.Round)
                    drawLine(Color(0xFF7C2D12), Offset(cx - r * 0.40f, cy + r * 0.24f), Offset(cx - r * 0.86f, cy + r * 0.30f), 2.5f, StrokeCap.Round)
                    drawLine(Color(0xFF7C2D12), Offset(cx + r * 0.40f, cy + r * 0.14f), Offset(cx + r * 0.86f, cy + r * 0.06f), 2.5f, StrokeCap.Round)
                    drawLine(Color(0xFF7C2D12), Offset(cx + r * 0.40f, cy + r * 0.24f), Offset(cx + r * 0.86f, cy + r * 0.30f), 2.5f, StrokeCap.Round)
                }
            }

            "giraffe" -> {
                val neck = Path().apply {
                    moveTo(cx - r * 0.22f, cy - r * 0.26f)
                    lineTo(cx + r * 0.22f, cy - r * 0.26f)
                    lineTo(cx + r * 0.32f, cy + r * 0.94f)
                    lineTo(cx - r * 0.32f, cy + r * 0.94f)
                    close()
                }
                drawPath(neck, brushV(Color(0xFFFDE047), Color(0xFFFACC15)))
                drawLine(col(Color(0xFFB45309)), Offset(cx - r * 0.18f, cy - r * 0.56f), Offset(cx - r * 0.26f, cy - r * 0.92f), r * 0.11f, StrokeCap.Round)
                drawLine(col(Color(0xFFB45309)), Offset(cx + r * 0.18f, cy - r * 0.56f), Offset(cx + r * 0.26f, cy - r * 0.92f), r * 0.11f, StrokeCap.Round)
                drawCircle(col(Color(0xFF92400E)), r * 0.11f, Offset(cx - r * 0.26f, cy - r * 0.94f))
                drawCircle(col(Color(0xFF92400E)), r * 0.11f, Offset(cx + r * 0.26f, cy - r * 0.94f))
                drawOval(col(Color(0xFFFACC15)), Offset(cx - r * 0.66f, cy - r * 0.64f), Size(r * 0.34f, r * 0.22f))
                drawOval(col(Color(0xFFFACC15)), Offset(cx + r * 0.32f, cy - r * 0.64f), Size(r * 0.34f, r * 0.22f))
                drawOval(brushV(Color(0xFFFEF08A), Color(0xFFFACC15)), Offset(cx - r * 0.46f, cy - r * 0.68f), Size(r * 0.92f, r * 0.66f))
                if (!isSilhouette) {
                    drawCircle(Color(0xFFD97706), r * 0.12f, Offset(cx - r * 0.08f, cy + r * 0.24f))
                    drawCircle(Color(0xFFD97706), r * 0.10f, Offset(cx + r * 0.10f, cy + r * 0.60f))
                    drawExpressiveEye(cx - r * 0.20f, cy - r * 0.38f, r * 0.09f)
                    drawExpressiveEye(cx + r * 0.20f, cy - r * 0.38f, r * 0.09f)
                }
            }

            // ─────────────────────────────────────────────────────────────
            // الطيور
            // ─────────────────────────────────────────────────────────────
            "bird" -> {
                val tail = Path().apply {
                    moveTo(cx + r * 0.38f, cy - r * 0.04f)
                    cubicTo(cx + r * 0.72f, cy - r * 0.44f, cx + r * 0.96f, cy - r * 0.42f, cx + r * 0.98f, cy - r * 0.18f)
                    quadraticTo(cx + r * 0.80f, cy + r * 0.12f, cx + r * 0.46f, cy + r * 0.18f)
                    close()
                }
                drawPath(tail, col(Color(0xFF0284C7)))
                val body = Path().apply {
                    moveTo(cx - r * 0.64f, cy - r * 0.10f)
                    cubicTo(cx - r * 0.64f, cy - r * 0.62f, cx + r * 0.04f, cy - r * 0.64f, cx + r * 0.38f, cy - r * 0.24f)
                    cubicTo(cx + r * 0.64f, cy + r * 0.08f, cx + r * 0.46f, cy + r * 0.56f, cx - r * 0.04f, cy + r * 0.56f)
                    cubicTo(cx - r * 0.50f, cy + r * 0.56f, cx - r * 0.64f, cy + r * 0.22f, cx - r * 0.64f, cy - r * 0.10f)
                    close()
                }
                drawPath(body, brushV(Color(0xFF38BDF8), Color(0xFF0284C7)))
                val beak = Path().apply {
                    moveTo(cx - r * 0.60f, cy - r * 0.22f)
                    quadraticTo(cx - r * 1.00f, cy - r * 0.10f, cx - r * 0.94f, cy + r * 0.02f)
                    quadraticTo(cx - r * 0.78f, cy + r * 0.12f, cx - r * 0.58f, cy + r * 0.08f)
                    close()
                }
                drawPath(beak, col(Color(0xFFF59E0B)))
                if (!isSilhouette) {
                    val wing = Path().apply {
                        moveTo(cx - r * 0.08f, cy - r * 0.06f)
                        cubicTo(cx + r * 0.36f, cy - r * 0.18f, cx + r * 0.52f, cy + r * 0.24f, cx + r * 0.12f, cy + r * 0.34f)
                        quadraticTo(cx - r * 0.14f, cy + r * 0.24f, cx - r * 0.08f, cy - r * 0.06f)
                        close()
                    }
                    drawPath(wing, Color(0xFF7DD3FC))
                    drawExpressiveEye(cx - r * 0.32f, cy - r * 0.20f, r * 0.11f)
                }
            }

            "duck" -> {
                val body = Path().apply {
                    moveTo(cx - r * 0.56f, cy + r * 0.10f)
                    cubicTo(cx - r * 0.40f, cy - r * 0.06f, cx + r * 0.44f, cy - r * 0.08f, cx + r * 0.84f, cy - r * 0.16f)
                    cubicTo(cx + r * 0.82f, cy + r * 0.56f, cx + r * 0.34f, cy + r * 0.78f, cx - r * 0.18f, cy + r * 0.76f)
                    cubicTo(cx - r * 0.64f, cy + r * 0.74f, cx - r * 0.72f, cy + r * 0.34f, cx - r * 0.56f, cy + r * 0.10f)
                    close()
                }
                drawPath(body, brushV(Color(0xFFFDE047), Color(0xFFEAB308)))
                drawCircle(brushV(Color(0xFFFEF08A), Color(0xFFFACC15)), r * 0.45f, Offset(cx - r * 0.24f, cy - r * 0.34f))
                val bill = Path().apply {
                    moveTo(cx - r * 0.62f, cy - r * 0.40f)
                    cubicTo(cx - r * 1.02f, cy - r * 0.42f, cx - r * 1.02f, cy - r * 0.14f, cx - r * 0.58f, cy - r * 0.18f)
                    close()
                }
                drawPath(bill, col(Color(0xFFF97316)))
                if (!isSilhouette) {
                    drawExpressiveEye(cx - r * 0.34f, cy - r * 0.42f, r * 0.10f)
                    drawArc(Color(0xFFCA8A04), 15f, 150f, false, Offset(cx - r * 0.12f, cy + r * 0.16f), Size(r * 0.64f, r * 0.38f), style = Stroke(4.5f, cap = StrokeCap.Round))
                }
            }

            "rooster" -> {
                drawCircle(col(Color(0xFFEF4444)), r * 0.17f, Offset(cx - r * 0.30f, cy - r * 0.80f))
                drawCircle(col(Color(0xFFEF4444)), r * 0.19f, Offset(cx - r * 0.06f, cy - r * 0.88f))
                drawCircle(col(Color(0xFFEF4444)), r * 0.16f, Offset(cx + r * 0.16f, cy - r * 0.76f))
                val tail = Path().apply {
                    moveTo(cx + r * 0.32f, cy - r * 0.12f)
                    cubicTo(cx + r * 0.86f, cy - r * 0.76f, cx + r * 1.06f, cy - r * 0.18f, cx + r * 0.84f, cy + r * 0.34f)
                    close()
                }
                drawPath(tail, brushV(Color(0xFF10B981), Color(0xFF047857)))
                drawOval(brushV(Color(0xFFFB923C), Color(0xFFEA580C)), Offset(cx - r * 0.56f, cy - r * 0.58f), Size(r * 1.16f, r * 1.28f))
                val beak = Path().apply {
                    moveTo(cx - r * 0.52f, cy - r * 0.28f)
                    lineTo(cx - r * 0.88f, cy - r * 0.14f)
                    lineTo(cx - r * 0.52f, cy)
                    close()
                }
                drawPath(beak, col(Color(0xFFFACC15)))
                drawExpressiveEye(cx - r * 0.24f, cy - r * 0.26f, r * 0.10f)
            }

            "owl" -> {
                val leftTuft = Path().apply {
                    moveTo(cx - r * 0.54f, cy - r * 0.54f)
                    lineTo(cx - r * 0.68f, cy - r * 0.90f)
                    lineTo(cx - r * 0.22f, cy - r * 0.70f)
                    close()
                }
                val rightTuft = Path().apply {
                    moveTo(cx + r * 0.54f, cy - r * 0.54f)
                    lineTo(cx + r * 0.68f, cy - r * 0.90f)
                    lineTo(cx + r * 0.22f, cy - r * 0.70f)
                    close()
                }
                drawPath(leftTuft, col(Color(0xFF7C3AED)))
                drawPath(rightTuft, col(Color(0xFF7C3AED)))
                drawOval(brushV(Color(0xFFA78BFA), Color(0xFF7C3AED)), Offset(cx - r * 0.72f, cy - r * 0.74f), Size(r * 1.44f, r * 1.56f))
                if (!isSilhouette) {
                    drawOval(Color(0xFFEDE9FE), Offset(cx - r * 0.44f, cy + r * 0.08f), Size(r * 0.88f, r * 0.62f))
                    drawCircle(Color.White, r * 0.27f, Offset(cx - r * 0.28f, cy - r * 0.20f))
                    drawCircle(Color.White, r * 0.27f, Offset(cx + r * 0.28f, cy - r * 0.20f))
                    drawExpressiveEye(cx - r * 0.28f, cy - r * 0.20f, r * 0.13f)
                    drawExpressiveEye(cx + r * 0.28f, cy - r * 0.20f, r * 0.13f)
                    val beak = Path().apply {
                        moveTo(cx - r * 0.12f, cy - r * 0.02f)
                        lineTo(cx + r * 0.12f, cy - r * 0.02f)
                        lineTo(cx, cy + r * 0.22f)
                        close()
                    }
                    drawPath(beak, Color(0xFFF59E0B))
                }
            }

            "parrot" -> {
                val tail = Path().apply {
                    moveTo(cx + r * 0.14f, cy + r * 0.42f)
                    lineTo(cx + r * 0.48f, cy + r * 0.96f)
                    lineTo(cx + r * 0.64f, cy + r * 0.82f)
                    lineTo(cx + r * 0.40f, cy + r * 0.28f)
                    close()
                }
                drawPath(tail, col(Color(0xFF2563EB)))
                drawOval(brushV(Color(0xFF4ADE80), Color(0xFF16A34A)), Offset(cx - r * 0.58f, cy - r * 0.78f), Size(r * 1.12f, r * 1.48f))
                val wing = Path().apply {
                    moveTo(cx - r * 0.08f, cy - r * 0.16f)
                    cubicTo(cx + r * 0.56f, cy - r * 0.18f, cx + r * 0.64f, cy + r * 0.54f, cx + r * 0.14f, cy + r * 0.64f)
                    close()
                }
                drawPath(wing, col(Color(0xFFEF4444)))
                val beak = Path().apply {
                    moveTo(cx - r * 0.48f, cy - r * 0.44f)
                    cubicTo(cx - r * 0.98f, cy - r * 0.44f, cx - r * 0.96f, cy + r * 0.02f, cx - r * 0.72f, cy + r * 0.06f)
                    quadraticTo(cx - r * 0.68f, cy - r * 0.14f, cx - r * 0.44f, cy - r * 0.14f)
                    close()
                }
                drawPath(beak, col(Color(0xFFFACC15)))
                drawExpressiveEye(cx - r * 0.20f, cy - r * 0.42f, r * 0.11f)
            }

            // ─────────────────────────────────────────────────────────────
            // الفواكه والخضروات
            // ─────────────────────────────────────────────────────────────
            "apple" -> {
                val appleBody = Path().apply {
                    moveTo(cx, cy - r * 0.34f)
                    cubicTo(cx - r * 0.52f, cy - r * 0.62f, cx - r * 0.92f, cy - r * 0.08f, cx - r * 0.72f, cy + r * 0.52f)
                    cubicTo(cx - r * 0.56f, cy + r * 0.90f, cx - r * 0.14f, cy + r * 0.86f, cx, cy + r * 0.76f)
                    cubicTo(cx + r * 0.14f, cy + r * 0.86f, cx + r * 0.56f, cy + r * 0.90f, cx + r * 0.72f, cy + r * 0.52f)
                    cubicTo(cx + r * 0.92f, cy - r * 0.08f, cx + r * 0.52f, cy - r * 0.62f, cx, cy - r * 0.34f)
                    close()
                }
                drawPath(appleBody, brushV(Color(0xFFF87171), Color(0xFFDC2626)))
                drawLine(col(Color(0xFF78350F)), Offset(cx, cy - r * 0.34f), Offset(cx + r * 0.08f, cy - r * 0.86f), r * 0.13f, StrokeCap.Round)
                val leaf = Path().apply {
                    moveTo(cx + r * 0.08f, cy - r * 0.70f)
                    cubicTo(cx + r * 0.32f, cy - r * 0.96f, cx + r * 0.66f, cy - r * 0.80f, cx + r * 0.56f, cy - r * 0.52f)
                    cubicTo(cx + r * 0.38f, cy - r * 0.48f, cx + r * 0.16f, cy - r * 0.56f, cx + r * 0.08f, cy - r * 0.70f)
                    close()
                }
                drawPath(leaf, col(Color(0xFF22C55E)))
                if (!isSilhouette) {
                    drawOval(Color.White.copy(alpha = 0.42f), Offset(cx - r * 0.52f, cy - r * 0.18f), Size(r * 0.22f, r * 0.40f))
                }
            }

            "banana" -> {
                val bananaPath = Path().apply {
                    moveTo(cx - r * 0.82f, cy + r * 0.26f)
                    cubicTo(cx - r * 0.22f, cy + r * 0.96f, cx + r * 0.64f, cy + r * 0.48f, cx + r * 0.78f, cy - r * 0.62f)
                    cubicTo(cx + r * 0.54f, cy - r * 0.10f, cx + r * 0.04f, cy + r * 0.42f, cx - r * 0.64f, cy + r * 0.06f)
                    close()
                }
                drawPath(bananaPath, brushV(Color(0xFFFEF08A), Color(0xFFEAB308)))
                if (!isSilhouette) {
                    drawPath(bananaPath, Color(0xFFCA8A04), style = Stroke(2.8f, join = StrokeJoin.Round))
                    drawCircle(Color(0xFF78350F), r * 0.09f, Offset(cx + r * 0.75f, cy - r * 0.60f))
                }
            }

            "orange" -> {
                drawCircle(brushV(Color(0xFFFB923C), Color(0xFFEA580C)), r * 0.76f, Offset(cx, cy + r * 0.12f))
                val leaf = Path().apply {
                    moveTo(cx, cy - r * 0.62f)
                    cubicTo(cx + r * 0.22f, cy - r * 0.96f, cx + r * 0.64f, cy - r * 0.84f, cx + r * 0.52f, cy - r * 0.54f)
                    close()
                }
                drawPath(leaf, col(Color(0xFF22C55E)))
                if (!isSilhouette) {
                    drawCircle(Color(0xFFFED7AA).copy(alpha = 0.62f), r * 0.18f, Offset(cx - r * 0.28f, cy - r * 0.14f))
                    drawCircle(Color(0xFFC2410C), r * 0.045f, Offset(cx + r * 0.28f, cy + r * 0.24f))
                    drawCircle(Color(0xFFC2410C), r * 0.045f, Offset(cx + r * 0.10f, cy + r * 0.44f))
                }
            }

            "carrot" -> {
                val carrot = Path().apply {
                    moveTo(cx - r * 0.44f, cy - r * 0.32f)
                    quadraticTo(cx, cy - r * 0.44f, cx + r * 0.44f, cy - r * 0.32f)
                    cubicTo(cx + r * 0.36f, cy + r * 0.28f, cx + r * 0.12f, cy + r * 0.88f, cx, cy + r * 0.94f)
                    cubicTo(cx - r * 0.12f, cy + r * 0.88f, cx - r * 0.36f, cy + r * 0.28f, cx - r * 0.44f, cy - r * 0.32f)
                    close()
                }
                drawPath(carrot, brushV(Color(0xFFFB923C), Color(0xFFEA580C)))
                val frondL = Path().apply {
                    moveTo(cx, cy - r * 0.34f)
                    cubicTo(cx - r * 0.46f, cy - r * 0.54f, cx - r * 0.38f, cy - r * 0.96f, cx - r * 0.10f, cy - r * 0.82f)
                    close()
                }
                val frondR = Path().apply {
                    moveTo(cx, cy - r * 0.34f)
                    cubicTo(cx + r * 0.46f, cy - r * 0.54f, cx + r * 0.38f, cy - r * 0.96f, cx + r * 0.10f, cy - r * 0.82f)
                    close()
                }
                drawPath(frondL, col(Color(0xFF22C55E)))
                drawPath(frondR, col(Color(0xFF16A34A)))
                if (!isSilhouette) {
                    drawLine(Color(0xFFC2410C), Offset(cx - r * 0.20f, cy - r * 0.04f), Offset(cx + r * 0.10f, cy - r * 0.04f), 3.5f, StrokeCap.Round)
                    drawLine(Color(0xFFC2410C), Offset(cx - r * 0.08f, cy + r * 0.28f), Offset(cx + r * 0.16f, cy + r * 0.28f), 3.5f, StrokeCap.Round)
                }
            }

            "tomato" -> {
                drawOval(brushV(Color(0xFFF87171), Color(0xFFDC2626)), Offset(cx - r * 0.80f, cy - r * 0.46f), Size(r * 1.60f, r * 1.32f))
                val crown = Path().apply {
                    moveTo(cx, cy - r * 0.84f)
                    quadraticTo(cx + r * 0.18f, cy - r * 0.52f, cx + r * 0.46f, cy - r * 0.36f)
                    quadraticTo(cx + r * 0.14f, cy - r * 0.36f, cx, cy - r * 0.44f)
                    quadraticTo(cx - r * 0.14f, cy - r * 0.36f, cx - r * 0.46f, cy - r * 0.36f)
                    quadraticTo(cx - r * 0.18f, cy - r * 0.52f, cx, cy - r * 0.84f)
                    close()
                }
                drawPath(crown, col(Color(0xFF16A34A)))
                if (!isSilhouette) {
                    drawOval(Color.White.copy(alpha = 0.42f), Offset(cx - r * 0.50f, cy - r * 0.22f), Size(r * 0.28f, r * 0.18f))
                }
            }

            else -> {
                drawCircle(col(ReadingColors.SunYellow), r * 0.72f, Offset(cx, cy))
            }
        }
    }
}
