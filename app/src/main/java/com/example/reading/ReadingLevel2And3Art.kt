package com.example.reading

import android.graphics.Paint
import android.graphics.Typeface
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * رسوم فيكتور قصصية بارزة ومتحركة ومخصّصة بالكامل لدروس المستويين الثاني والثالث
 * (Storybook Embossed Layered Vector Art) بحيث تطابق كل جزيرة عنوان درسها بدقة 100%.
 */
internal fun DrawScope.drawLevel2And3LessonArt(
    artType: LessonArtType,
    phase: Float,
    sway: Float,
    spin: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f

    when (artType) {
        // =====================================================================
        // المستوى الثاني — 1) التنوين بأنواعه: كتاب مفتوح تتصاعد منه علامات التنوين الذهبية
        // =====================================================================
        LessonArtType.TANWEEN_BOOK -> {
            // ظل سفلي ناعم
            drawOval(
                color = Color(0xFF0F172A).copy(alpha = 0.18f),
                topLeft = Offset(w * 0.14f, h * 0.80f),
                size = Size(w * 0.72f, h * 0.12f)
            )
            // غلاف الكتاب الأرجواني البارز
            val cover = Path().apply {
                moveTo(w * 0.08f, h * 0.55f)
                quadraticBezierTo(cx, h * 0.45f, w * 0.92f, h * 0.55f)
                lineTo(w * 0.88f, h * 0.87f)
                quadraticBezierTo(cx, h * 0.79f, w * 0.12f, h * 0.87f)
                close()
            }
            drawPath(cover, brush = Brush.verticalGradient(listOf(Color(0xFFA78BFA), Color(0xFF6D28D9))))
            // الصفحتان المفتوحتان بلمعة
            val leftPage = Path().apply {
                moveTo(cx, h * 0.52f)
                cubicTo(w * 0.36f, h * 0.44f, w * 0.20f, h * 0.46f, w * 0.12f, h * 0.54f)
                lineTo(w * 0.15f, h * 0.82f)
                cubicTo(w * 0.26f, h * 0.75f, w * 0.40f, h * 0.77f, cx, h * 0.84f)
                close()
            }
            val rightPage = Path().apply {
                moveTo(cx, h * 0.52f)
                cubicTo(w * 0.64f, h * 0.44f, w * 0.80f, h * 0.46f, w * 0.88f, h * 0.54f)
                lineTo(w * 0.85f, h * 0.82f)
                cubicTo(w * 0.74f, h * 0.75f, w * 0.60f, h * 0.77f, cx, h * 0.84f)
                close()
            }
            drawPath(leftPage, brush = Brush.linearGradient(listOf(Color.White, Color(0xFFFEF3C7))))
            drawPath(rightPage, brush = Brush.linearGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A))))
            drawPath(leftPage, color = Color(0xFFD97706), style = Stroke(w * 0.025f, join = StrokeJoin.Round))
            drawPath(rightPage, color = Color(0xFFD97706), style = Stroke(w * 0.025f, join = StrokeJoin.Round))

            // علامات التنوين الذهبية (فتحتان، ضمتان، كسرتان) تتصاعد وتتوهج فوق الصفحات
            val bob1 = sin(phase * 2f * PI).toFloat() * h * 0.04f
            val bob2 = sin((phase + 0.35f) * 2f * PI).toFloat() * h * 0.045f
            val bob3 = sin((phase + 0.70f) * 2f * PI).toFloat() * h * 0.04f

            drawGoldenPillBadge(Offset(w * 0.25f, h * 0.31f + bob1), w * 0.145f, Color(0xFFFF7A59), Color(0xFFD14B2B))
            drawGoldenPillBadge(Offset(cx, h * 0.21f + bob2), w * 0.165f, Color(0xFFFFC83D), Color(0xFFD97706))
            drawGoldenPillBadge(Offset(w * 0.75f, h * 0.31f + bob3), w * 0.145f, Color(0xFF38BDF8), Color(0xFF0284C7))

            // رسم الحركات الواضحة فوق الشارات الثلاث
            // فتحتان (تنوين فتح)
            drawLine(Color.White, Offset(w * 0.20f, h * 0.29f + bob1), Offset(w * 0.30f, h * 0.25f + bob1), w * 0.045f, StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.20f, h * 0.36f + bob1), Offset(w * 0.30f, h * 0.32f + bob1), w * 0.045f, StrokeCap.Round)
            // ضمتان (تنوين ضم)
            drawEmbossedArabicGlyph("ٌ", Offset(cx, h * 0.26f + bob2), w * 0.30f, Color(0xFF1E293B))
            // كسرتان (تنوين كسر)
            drawLine(Color.White, Offset(w * 0.70f, h * 0.29f + bob3), Offset(w * 0.80f, h * 0.25f + bob3), w * 0.045f, StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.70f, h * 0.36f + bob3), Offset(w * 0.80f, h * 0.32f + bob3), w * 0.045f, StrokeCap.Round)
        }

        // =====================================================================
        // المستوى الثاني — 2) الشدّة والتضعيف: ريشة خط عربي ذهبية متوهجة مع حركة لمعان
        // =====================================================================
        LessonArtType.SHADDA_QUILL -> {
            // هالة توهج ذهبية دافئة
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF7B2).copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(cx, h * 0.48f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(cx, h * 0.48f)
            )
            // خط حبر ذهبي لامع متموّج
            val swirl = Path().apply {
                moveTo(w * 0.14f, h * 0.82f)
                cubicTo(w * 0.34f, h * 0.72f, w * 0.56f, h * 0.88f, w * 0.84f, h * 0.78f)
            }
            drawPath(
                swirl,
                brush = Brush.horizontalGradient(listOf(Color(0xFFFFF3A1), ReadingColors.SunYellow, ReadingColors.CoralOrange)),
                style = Stroke(w * 0.075f, cap = StrokeCap.Round)
            )
            // شارة علامة الشدّة المضيئة (w-like calligraphy mark)
            val shaddaBob = sway * h * 0.03f
            val shaddaPath = Path().apply {
                moveTo(w * 0.15f, h * 0.28f + shaddaBob)
                quadraticBezierTo(w * 0.21f, h * 0.44f + shaddaBob, w * 0.27f, h * 0.29f + shaddaBob)
                quadraticBezierTo(w * 0.33f, h * 0.44f + shaddaBob, w * 0.39f, h * 0.27f + shaddaBob)
            }
            drawPath(shaddaPath, color = Color(0xFFB45309).copy(alpha = 0.35f), style = Stroke(w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(
                shaddaPath,
                brush = Brush.linearGradient(listOf(Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFEA580C))),
                style = Stroke(w * 0.068f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // ريشة الخط العربي الذهبية المتمايلة
            rotate(degrees = sway * 6.5f, pivot = Offset(w * 0.34f, h * 0.74f)) {
                val feather = Path().apply {
                    moveTo(w * 0.32f, h * 0.75f)
                    cubicTo(w * 0.36f, h * 0.32f, w * 0.62f, h * 0.10f, w * 0.88f, h * 0.14f)
                    cubicTo(w * 0.86f, h * 0.44f, w * 0.60f, h * 0.64f, w * 0.32f, h * 0.75f)
                    close()
                }
                drawPath(
                    feather,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFEA580C)),
                        start = Offset(w * 0.86f, h * 0.12f),
                        end = Offset(w * 0.30f, h * 0.74f)
                    )
                )
                drawPath(feather, color = Color(0xFFB45309), style = Stroke(w * 0.028f, join = StrokeJoin.Round))
                drawLine(Color.White.copy(alpha = 0.90f), Offset(w * 0.30f, h * 0.77f), Offset(w * 0.80f, h * 0.22f), w * 0.045f, StrokeCap.Round)
            }
            // نجمة لمعان تتحرك
            drawCurvedStar(Offset(w * 0.78f, h * (0.20f + sway * 0.03f)), w * 0.08f, w * 0.038f, filled = true)
        }

        // =====================================================================
        // المستوى الثاني — 3) اللام الشمسية والقمرية: شمس ذهبية دوّارة + هلال فضي متلألئ ونجوم
        // =====================================================================
        LessonArtType.SUN_AND_MOON -> {
            // قرص السماء المزدوجة (صباح دافئ / ليل سماوي عميق)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFEF08A), Color(0xFF38BDF8), Color(0xFF1E3A8A)),
                    start = Offset(w * 0.15f, h * 0.15f),
                    end = Offset(w * 0.85f, h * 0.85f)
                ),
                radius = w * 0.44f,
                center = Offset(cx, h * 0.50f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.75f),
                radius = w * 0.44f,
                center = Offset(cx, h * 0.50f),
                style = Stroke(w * 0.035f)
            )
            // الشمس الذهبية الدوّارة (الجهة العلوية اليسرى)
            val sunC = Offset(w * 0.33f, h * 0.36f)
            rotate(degrees = spin, pivot = sunC) {
                for (i in 0 until 8) {
                    val a = i * (2.0 * PI / 8.0)
                    drawLine(
                        color = ReadingColors.CoralOrange,
                        start = Offset(sunC.x + (w * 0.14f * cos(a)).toFloat(), sunC.y + (h * 0.14f * sin(a)).toFloat()),
                        end = Offset(sunC.x + (w * 0.22f * cos(a)).toFloat(), sunC.y + (h * 0.22f * sin(a)).toFloat()),
                        strokeWidth = w * 0.045f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFD97706)),
                    center = Offset(sunC.x - w * 0.03f, sunC.y - h * 0.03f),
                    radius = w * 0.16f
                ),
                radius = w * 0.135f,
                center = sunC
            )

            // الهلال الفضي اللامع (الجهة السفلية اليمنى)
            val moonC = Offset(w * 0.66f, h * 0.62f)
            rotate(degrees = sway * 6f, pivot = moonC) {
                val crescent = Path().apply {
                    moveTo(moonC.x + w * 0.05f, moonC.y - h * 0.18f)
                    cubicTo(
                        moonC.x - w * 0.18f, moonC.y - h * 0.16f,
                        moonC.x - w * 0.18f, moonC.y + h * 0.18f,
                        moonC.x + w * 0.08f, moonC.y + h * 0.18f
                    )
                    cubicTo(
                        moonC.x - w * 0.04f, moonC.y + h * 0.12f,
                        moonC.x - w * 0.05f, moonC.y - h * 0.10f,
                        moonC.x + w * 0.05f, moonC.y - h * 0.18f
                    )
                    close()
                }
                drawPath(
                    crescent,
                    brush = Brush.linearGradient(listOf(Color.White, Color(0xFFE0F2FE), Color(0xFF94A3B8)))
                )
                drawPath(crescent, color = Color.White, style = Stroke(w * 0.02f, join = StrokeJoin.Round))
            }
            // نجوم صغيرة متلألئة بجوار الهلال
            val twinkleR = w * (0.052f + 0.014f * sway)
            drawCurvedStar(Offset(w * 0.74f, h * 0.42f), twinkleR, twinkleR * 0.48f, filled = true)
            drawCircle(Color.White.copy(alpha = 0.85f), w * 0.028f, Offset(w * 0.56f, h * 0.78f))
        }

        // =====================================================================
        // المستوى الثاني — 4) التاء المربوطة والمفتوحة: لوح حروف عربية ملون بارز (ة / ت)
        // =====================================================================
        LessonArtType.ARABIC_TAA_BOARD -> {
            // ظل سفلي للوح
            drawRoundRect(
                color = Color(0xFF0F172A).copy(alpha = 0.20f),
                topLeft = Offset(w * 0.10f, h * 0.22f),
                size = Size(w * 0.82f, h * 0.66f),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
            )
            // الإطار الخشبي الذهبي البارز للوح الحروف
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFFFF3A1), Color(0xFFF59E0B), Color(0xFFB45309))),
                topLeft = Offset(w * 0.08f, h * 0.16f),
                size = Size(w * 0.84f, h * 0.68f),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
            )
            // مساحة اللوح الزرقاء السماوية المشرقة
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF0369A1))),
                topLeft = Offset(w * 0.14f, h * 0.22f),
                size = Size(w * 0.72f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
            )
            // بطاقتان ملوّنتان بارزتان داخل اللوح تعرضان "ة" و"ت" بحركة تمايل لطيفة
            val liftL = sway * h * 0.025f
            val liftR = -sway * h * 0.025f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF472B6), Color(0xFFDB2777))),
                topLeft = Offset(w * 0.18f, h * 0.28f + liftL),
                size = Size(w * 0.30f, h * 0.44f),
                cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))),
                topLeft = Offset(w * 0.52f, h * 0.28f + liftR),
                size = Size(w * 0.30f, h * 0.44f),
                cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
            )
            drawEmbossedArabicGlyph("ة", Offset(w * 0.33f, h * 0.59f + liftL), w * 0.28f, Color.White)
            drawEmbossedArabicGlyph("ت", Offset(w * 0.67f, h * 0.59f + liftR), w * 0.28f, Color.White)
            // لمعة نجمة علوية
            drawCurvedStar(Offset(w * 0.85f, h * 0.16f), w * 0.075f, w * 0.036f, filled = true)
        }

        // =====================================================================
        // المستوى الثاني — 5) بناء الجمل القصيرة: قطار حروف ملون بارز يتحرك بتموّج مرح
        // =====================================================================
        LessonArtType.SENTENCE_TRAIN -> {
            val bob = sway * h * 0.028f
            // سكة القطار
            drawLine(
                color = Color(0xFF64748B).copy(alpha = 0.65f),
                start = Offset(w * 0.06f, h * 0.84f),
                end = Offset(w * 0.94f, h * 0.84f),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )
            // بخار أبيض متصاعد مرح من مدخنة القطار
            drawCircle(
                color = Color.White.copy(alpha = (1f - phase * 0.7f).coerceIn(0.2f, 0.95f)),
                radius = w * (0.065f + phase * 0.03f),
                center = Offset(w * (0.76f + phase * 0.05f), h * (0.24f - phase * 0.12f))
            )
            drawCircle(
                color = Color.White.copy(alpha = (0.85f - phase * 0.6f).coerceIn(0.15f, 0.8f)),
                radius = w * 0.05f,
                center = Offset(w * (0.64f + phase * 0.04f), h * (0.16f - phase * 0.08f))
            )
            // عربة خلفية خضراء
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))),
                topLeft = Offset(w * 0.08f, h * 0.44f - bob * 0.7f),
                size = Size(w * 0.30f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(w * 0.14f, h * 0.50f - bob * 0.7f), Size(w * 0.18f, h * 0.12f), CornerRadius(w * 0.04f, w * 0.04f))
            // وصلة العربات
            drawLine(Color(0xFF475569), Offset(w * 0.38f, h * 0.62f), Offset(w * 0.46f, h * 0.62f), w * 0.05f, StrokeCap.Round)
            // القاطرة الأمامية الزاهية (أرجواني + ذهبي + مدخنة مرجانية)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(ReadingColors.CoralOrange, ReadingColors.CoralShadow)),
                topLeft = Offset(w * 0.70f, h * 0.28f + bob),
                size = Size(w * 0.12f, h * 0.20f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFA78BFA), ReadingColors.BerryPurple)),
                topLeft = Offset(w * 0.44f, h * 0.34f + bob),
                size = Size(w * 0.24f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFD97706))),
                topLeft = Offset(w * 0.62f, h * 0.46f + bob),
                size = Size(w * 0.28f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.49f, h * 0.40f + bob), Size(w * 0.14f, h * 0.14f), CornerRadius(w * 0.04f, w * 0.04f))
            // العجلات اللامعة
            listOf(0.17f, 0.31f, 0.54f, 0.78f).forEach { wx ->
                drawCircle(ReadingColors.InkDark, w * 0.075f, Offset(w * wx, h * 0.76f))
                drawCircle(ReadingColors.SunYellow, w * 0.032f, Offset(w * wx, h * 0.76f))
            }
        }

        // =====================================================================
        // المستوى الثاني — 6) فقرات قصصية مشكّلة: كتاب قصص مفتوح تنبثق منه نخلة ونهر وعصفور
        // =====================================================================
        LessonArtType.STORY_BOOK_PALM -> {
            // كتاب قصص مفتوح بغلاف وردي/مرجاني بارز
            val cover = Path().apply {
                moveTo(w * 0.08f, h * 0.60f)
                quadraticBezierTo(cx, h * 0.52f, w * 0.92f, h * 0.60f)
                lineTo(w * 0.88f, h * 0.88f)
                quadraticBezierTo(cx, h * 0.80f, w * 0.12f, h * 0.88f)
                close()
            }
            drawPath(cover, brush = Brush.horizontalGradient(listOf(Color(0xFFEC4899), Color(0xFFDB2777))))
            val pages = Path().apply {
                moveTo(w * 0.13f, h * 0.58f)
                quadraticBezierTo(cx, h * 0.50f, w * 0.87f, h * 0.58f)
                lineTo(w * 0.84f, h * 0.82f)
                quadraticBezierTo(cx, h * 0.75f, w * 0.16f, h * 0.82f)
                close()
            }
            drawPath(pages, brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFEF3C7))))
            // شريط نهر دجلة الأزرق ينساب على الصفحات
            val river = Path().apply {
                moveTo(w * 0.22f, h * 0.73f)
                cubicTo(w * 0.38f, h * 0.64f, w * 0.62f, h * 0.76f, w * 0.78f, h * 0.67f)
            }
            drawPath(river, color = Color(0xFF38BDF8), style = Stroke(w * 0.065f, cap = StrokeCap.Round))
            // نخلة صغيرة لطيفة تنبثق من وسط الكتاب
            drawLine(Color(0xFF92400E), Offset(w * 0.38f, h * 0.64f), Offset(w * 0.42f, h * 0.36f), w * 0.065f, StrokeCap.Round)
            for (dir in listOf(-1f, 0f, 1f)) {
                val frond = Path().apply {
                    moveTo(w * 0.42f, h * 0.36f)
                    quadraticBezierTo(
                        w * (0.42f + dir * 0.18f + sway * 0.03f),
                        h * 0.20f,
                        w * (0.42f + dir * 0.26f + sway * 0.04f),
                        h * 0.38f
                    )
                }
                drawPath(frond, color = ReadingColors.MeadowGreen, style = Stroke(w * 0.055f, cap = StrokeCap.Round))
            }
            // عصفور سماوي لطيف يرفرف فوق الكتاب
            val birdY = h * (0.28f + sway * 0.04f)
            drawOval(
                brush = Brush.radialGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0284C7))),
                topLeft = Offset(w * 0.56f, birdY),
                size = Size(w * 0.24f, h * 0.16f)
            )
            drawCircle(Color(0xFF38BDF8), w * 0.075f, Offset(w * 0.76f, birdY + h * 0.04f))
            drawCircle(ReadingColors.SunYellow, w * 0.03f, Offset(w * 0.85f, birdY + h * 0.05f))
            drawCircle(ReadingColors.InkDark, w * 0.022f, Offset(w * 0.78f, birdY + h * 0.03f))
        }

        // =====================================================================
        // المستوى الثالث — 1 و 2) الهمزة المتوسطة والمتطرفة: قلم حبر بارز مع شرارات ذهبية ورمز (ء)
        // =====================================================================
        LessonArtType.HAMZA_FOUNTAIN_PEN -> {
            // هالة ذهبية متوهجة
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF7B2).copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(cx, h * 0.50f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(cx, h * 0.50f)
            )
            // دائرة شارة الهمزة المشرقة
            val badgeBob = sway * h * 0.03f
            drawGoldenPillBadge(Offset(w * 0.28f, h * 0.30f + badgeBob), w * 0.18f, Color(0xFFFFC83D), Color(0xFFD97706))
            drawEmbossedArabicGlyph("ء", Offset(w * 0.28f, h * 0.37f + badgeBob), w * 0.26f, Color(0xFF1E293B))

            // قلم الحبر الكلاسيكي الفاخر بسنّ ذهبي لامع
            rotate(degrees = 38f + sway * 4.5f, pivot = Offset(w * 0.54f, h * 0.54f)) {
                // جسم القلم الزمردي/الملكي
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF065F46))),
                    topLeft = Offset(w * 0.44f, h * 0.14f),
                    size = Size(w * 0.20f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                // حلقة ذهبية
                drawRect(ReadingColors.SunYellow, Offset(w * 0.43f, h * 0.55f), Size(w * 0.22f, h * 0.06f))
                // ريشة سن القلم الذهبي
                val nib = Path().apply {
                    moveTo(w * 0.45f, h * 0.61f)
                    lineTo(w * 0.63f, h * 0.61f)
                    lineTo(w * 0.54f, h * 0.88f)
                    close()
                }
                drawPath(nib, brush = Brush.verticalGradient(listOf(Color(0xFFFFF7B2), ReadingColors.SunYellow, Color(0xFFB45309))))
                drawLine(Color(0xFF78350F), Offset(w * 0.54f, h * 0.68f), Offset(w * 0.54f, h * 0.87f), w * 0.025f, StrokeCap.Round)
                drawCircle(Color(0xFF78350F), w * 0.025f, Offset(w * 0.54f, h * 0.69f))
            }
            // شرارات ذهبية متلألئة عند سن القلم
            drawCurvedStar(Offset(w * 0.78f, h * (0.24f - sway * 0.03f)), w * 0.085f, w * 0.04f, filled = true)
            drawCurvedStar(Offset(w * 0.26f, h * (0.76f + sway * 0.03f)), w * 0.07f, w * 0.035f, filled = true)
        }

        // =====================================================================
        // المستوى الثالث — 3) علامات الترقيم: كتاب مفتوح مع علامات (؟ ! ،) ملونة عائمة
        // =====================================================================
        LessonArtType.PUNCTUATION_BOOK -> {
            val cover = Path().apply {
                moveTo(w * 0.08f, h * 0.58f)
                quadraticBezierTo(cx, h * 0.49f, w * 0.92f, h * 0.58f)
                lineTo(w * 0.88f, h * 0.88f)
                quadraticBezierTo(cx, h * 0.80f, w * 0.12f, h * 0.88f)
                close()
            }
            drawPath(cover, brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))))
            val pages = Path().apply {
                moveTo(w * 0.13f, h * 0.56f)
                quadraticBezierTo(cx, h * 0.48f, w * 0.87f, h * 0.56f)
                lineTo(w * 0.84f, h * 0.82f)
                quadraticBezierTo(cx, h * 0.75f, w * 0.16f, h * 0.82f)
                close()
            }
            drawPath(pages, brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE0F2FE))))
            drawLine(Color(0xFF0284C7).copy(alpha = 0.35f), Offset(cx, h * 0.53f), Offset(cx, h * 0.78f), w * 0.025f)

            val b1 = sin(phase * 2f * PI).toFloat() * h * 0.045f
            val b2 = sin((phase + 0.33f) * 2f * PI).toFloat() * h * 0.05f
            val b3 = sin((phase + 0.66f) * 2f * PI).toFloat() * h * 0.045f

            drawGoldenPillBadge(Offset(w * 0.24f, h * 0.32f + b1), w * 0.145f, Color(0xFFFF7A59), Color(0xFFD14B2B))
            drawGoldenPillBadge(Offset(cx, h * 0.22f + b2), w * 0.16f, Color(0xFF8B5CF6), Color(0xFF6233C7))
            drawGoldenPillBadge(Offset(w * 0.76f, h * 0.32f + b3), w * 0.145f, Color(0xFF22C55E), Color(0xFF15803D))

            drawEmbossedArabicGlyph("!", Offset(w * 0.24f, h * 0.39f + b1), w * 0.22f, Color.White)
            drawEmbossedArabicGlyph("؟", Offset(cx, h * 0.30f + b2), w * 0.25f, Color.White)
            drawEmbossedArabicGlyph("،", Offset(w * 0.76f, h * 0.38f + b3), w * 0.24f, Color.White)
        }

        // =====================================================================
        // المستوى الثالث — 4) الضاد والظاء: فقاعة نطق بارزة بموجات صوتية وحرفي (ض / ظ)
        // =====================================================================
        LessonArtType.SPEECH_WAVES_DAD_ZA -> {
            // موجات صوتية نابضة خلف الفقاعة
            val waveScale = 0.90f + 0.14f * ((sway + 1f) * 0.5f)
            drawCircle(
                color = ReadingColors.SunYellow.copy(alpha = 0.28f),
                radius = w * 0.45f * waveScale,
                center = Offset(cx, h * 0.46f),
                style = Stroke(w * 0.04f)
            )
            // ظل الفقاعة
            drawRoundRect(
                color = Color(0xFF0F172A).copy(alpha = 0.18f),
                topLeft = Offset(w * 0.11f, h * 0.20f),
                size = Size(w * 0.80f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
            )
            // جسم فقاعة النطق البارزة المتدرجة
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFEF3C7))),
                topLeft = Offset(w * 0.10f, h * 0.15f),
                size = Size(w * 0.80f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
            )
            drawRoundRect(
                color = ReadingColors.CoralOrange,
                topLeft = Offset(w * 0.10f, h * 0.15f),
                size = Size(w * 0.80f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                style = Stroke(w * 0.045f)
            )
            // ذيل فقاعة الكلام
            val tail = Path().apply {
                moveTo(w * 0.34f, h * 0.69f)
                lineTo(w * 0.22f, h * 0.86f)
                lineTo(w * 0.50f, h * 0.69f)
                close()
            }
            drawPath(tail, color = Color(0xFFFEF3C7))
            drawPath(tail, color = ReadingColors.CoralOrange, style = Stroke(w * 0.035f, join = StrokeJoin.Round))

            // شارتا حرفي (ض) و (ظ) بتباين أنيق
            drawGoldenPillBadge(Offset(w * 0.33f, h * 0.43f), w * 0.165f, Color(0xFF38BDF8), Color(0xFF0284C7))
            drawGoldenPillBadge(Offset(w * 0.67f, h * 0.43f), w * 0.165f, Color(0xFFFF7A59), Color(0xFFD14B2B))
            drawEmbossedArabicGlyph("ض", Offset(w * 0.33f, h * 0.50f), w * 0.22f, Color.White)
            drawEmbossedArabicGlyph("ظ", Offset(w * 0.67f, h * 0.50f), w * 0.22f, Color.White)
        }

        // =====================================================================
        // المستوى الثالث — 5) نخيل العراق وثروته: نخلة عراقية بارزة بسعف أخضر متمايل وعذوق تمر ذهبية
        // =====================================================================
        LessonArtType.IRAQ_PALM_DATES -> {
            // هالة شمسية دافئة خلف النخلة
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF3A1).copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(cx, h * 0.34f),
                    radius = w * 0.44f
                ),
                radius = w * 0.44f,
                center = Offset(cx, h * 0.34f)
            )
            // تل أخضر خصب أسفل الجذع
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D))),
                topLeft = Offset(w * 0.16f, h * 0.78f),
                size = Size(w * 0.68f, h * 0.16f)
            )
            // جذع النخلة العراقي المنحني برشاقة مع حزوز الكرب
            val trunk = Path().apply {
                moveTo(w * 0.44f, h * 0.85f)
                quadraticBezierTo(w * 0.42f, h * 0.60f, w * 0.48f, h * 0.38f)
                lineTo(w * 0.54f, h * 0.38f)
                quadraticBezierTo(w * 0.52f, h * 0.60f, w * 0.56f, h * 0.85f)
                close()
            }
            drawPath(trunk, brush = Brush.horizontalGradient(listOf(Color(0xFFB45309), Color(0xFF92400E), Color(0xFF78350F))))
            for (k in 0..4) {
                val ky = h * (0.46f + k * 0.08f)
                drawLine(Color(0xFFFDE68A).copy(alpha = 0.45f), Offset(w * 0.46f, ky), Offset(w * 0.54f, ky - h * 0.02f), w * 0.022f, StrokeCap.Round)
            }

            // عذوق التمر الذهبي المتدلية أسفل السعف
            val crownC = Offset(w * 0.51f, h * 0.38f)
            val dateOffsets = listOf(
                Offset(w * 0.39f, h * 0.48f),
                Offset(w * 0.43f, h * 0.52f),
                Offset(w * 0.61f, h * 0.48f),
                Offset(w * 0.57f, h * 0.52f)
            )
            dateOffsets.forEach { dPt ->
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFF3A1), ReadingColors.SunYellow, Color(0xFFD97706))),
                    radius = w * 0.055f,
                    center = dPt
                )
            }

            // سعف النخيل الأخضر الريشي المتمايل بلطف مع النسيم
            val frondAngles = listOf(-155f, -120f, -88f, -55f, -22f, 12f)
            frondAngles.forEachIndexed { idx, baseDeg ->
                val deg = baseDeg + sway * (if (idx % 2 == 0) 5.5f else -4.5f)
                val rad = deg * PI / 180.0
                val endX = crownC.x + (w * 0.37f * cos(rad)).toFloat()
                val endY = crownC.y + (h * 0.34f * sin(rad)).toFloat() + h * 0.08f
                val ctrlX = (crownC.x + endX) * 0.5f
                val ctrlY = minOf(crownC.y, endY) - h * 0.14f
                val frond = Path().apply {
                    moveTo(crownC.x, crownC.y)
                    quadraticBezierTo(ctrlX, ctrlY, endX, endY)
                }
                drawPath(
                    frond,
                    brush = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A), Color(0xFF15803D))),
                    style = Stroke(w * 0.085f, cap = StrokeCap.Round)
                )
                drawPath(
                    frond,
                    color = Color(0xFFBBF7D0).copy(alpha = 0.65f),
                    style = Stroke(w * 0.025f, cap = StrokeCap.Round)
                )
            }
        }

        // =====================================================================
        // المستوى الثالث — 6) بوابة الحضارة والعلم (بغداد): بوابة تراثية مقوّسة ومصباح/كتاب حكمة ذهبي
        // =====================================================================
        LessonArtType.BAGHDAD_HERITAGE_GATE -> {
            // ظل سفلي
            drawOval(
                color = Color(0xFF0F172A).copy(alpha = 0.18f),
                topLeft = Offset(w * 0.12f, h * 0.84f),
                size = Size(w * 0.76f, h * 0.10f)
            )
            // واجهة البوابة التراثية البغدادية بالآجر الذهبي الدافئ
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309))),
                topLeft = Offset(w * 0.14f, h * 0.24f),
                size = Size(w * 0.72f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            // شريط القاشاني الفيروزي البغدادي في الأعلى
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF06B6D4), Color(0xFF0284C7))),
                topLeft = Offset(w * 0.12f, h * 0.18f),
                size = Size(w * 0.76f, h * 0.13f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            // قبة تراثية مصغّرة تعلو البوابة
            val dome = Path().apply {
                moveTo(w * 0.34f, h * 0.19f)
                quadraticBezierTo(cx, h * 0.02f, w * 0.66f, h * 0.19f)
                close()
            }
            drawPath(dome, brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0369A1))))
            drawCircle(ReadingColors.SunYellow, w * 0.032f, Offset(cx, h * 0.07f))

            // القوس البغدادي المدبب المضيء داخل البوابة
            val arch = Path().apply {
                moveTo(w * 0.28f, h * 0.88f)
                lineTo(w * 0.28f, h * 0.54f)
                quadraticBezierTo(w * 0.30f, h * 0.34f, cx, h * 0.30f)
                quadraticBezierTo(w * 0.70f, h * 0.34f, w * 0.72f, h * 0.54f)
                lineTo(w * 0.72f, h * 0.88f)
                close()
            }
            drawPath(arch, brush = Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F172A))))
            drawPath(arch, color = Color(0xFFFFF3A1), style = Stroke(w * 0.032f, join = StrokeJoin.Round))

            // مصباح الحكمة الذهبي المعلّق وسط القوس مع توهج نابض
            val glowAlpha = 0.45f + 0.30f * ((sway + 1f) * 0.5f)
            drawLine(ReadingColors.SunYellow, Offset(cx, h * 0.32f), Offset(cx, h * 0.48f), w * 0.025f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFF7B2).copy(alpha = glowAlpha), Color.Transparent)),
                radius = w * 0.20f,
                center = Offset(cx, h * 0.56f)
            )
            drawOval(
                brush = Brush.radialGradient(listOf(Color.White, ReadingColors.SunYellow, Color(0xFFD97706))),
                topLeft = Offset(w * 0.42f, h * 0.48f),
                size = Size(w * 0.16f, h * 0.18f)
            )
            // كتاب العلم المفتوح أسفل القوس
            val miniBook = Path().apply {
                moveTo(w * 0.34f, h * 0.74f)
                quadraticBezierTo(cx, h * 0.69f, w * 0.66f, h * 0.74f)
                lineTo(w * 0.64f, h * 0.85f)
                quadraticBezierTo(cx, h * 0.80f, w * 0.36f, h * 0.85f)
                close()
            }
            drawPath(miniBook, color = Color.White)
        }

        else -> Unit
    }
}

private fun DrawScope.drawGoldenPillBadge(
    center: Offset,
    radius: Float,
    topColor: Color,
    bottomColor: Color
) {
    drawCircle(
        color = Color(0xFF0F172A).copy(alpha = 0.18f),
        radius = radius,
        center = Offset(center.x, center.y + radius * 0.16f)
    )
    drawCircle(
        brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = radius,
        center = center,
        style = Stroke(radius * 0.14f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.42f),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f)
    )
}

private fun DrawScope.drawEmbossedArabicGlyph(
    glyph: String,
    baselineCenter: Offset,
    textSizePx: Float,
    color: Color
) {
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = textSizePx.coerceIn(14f, 64f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(2.5f, 0f, 1.5f, android.graphics.Color.argb(90, 15, 23, 42))
        }
        drawText(glyph, baselineCenter.x, baselineCenter.y, paint)
    }
}
