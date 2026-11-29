package com.example.reading

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure as AndroidPathMeasure
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.hypot
import kotlin.math.min

// ─────────────────────────────────────────────────────────────────────────────
// محرّك مسارات كتابة الحروف العربية الـ 28 بدقة خط النسخ المدرسي (Single Source of Truth)
// يُرسم منه القالب المفرّغ المنقّط + مسار النجمة الذهبية المضيئة + قناع التقييم الهندسي
// من نفس الإحداثيات تماماً بحيث لا تخرج النجمة عن منتصف جسم الحرف أبداً!
// ─────────────────────────────────────────────────────────────────────────────

enum class GuideStrokeKind {
    PATH,
    DOT
}

sealed class StrokeSegment {
    data class MoveTo(val x: Float, val y: Float) : StrokeSegment()
    data class LineTo(val x: Float, val y: Float) : StrokeSegment()
    data class QuadTo(val cx: Float, val cy: Float, val x: Float, val y: Float) : StrokeSegment()
    data class CubicTo(
        val c1x: Float,
        val c1y: Float,
        val c2x: Float,
        val c2y: Float,
        val x: Float,
        val y: Float
    ) : StrokeSegment()
}

data class StrokePath(
    val stepNumber: Int,
    val kind: GuideStrokeKind,
    val segments: List<StrokeSegment> = emptyList(),
    val dotCenter: Offset? = null
)

data class ArabicLetterBlueprint(
    val letter: Char,
    val strokes: List<StrokePath>
)

internal data class BuiltLetterStroke(
    val stepNumber: Int,
    val kind: GuideStrokeKind,
    val androidPath: AndroidPath,
    val composePath: Path,
    val lengthPx: Float,
    val startPx: Offset,
    val dotCenterPx: Offset?,
    val sampledCenterPoints: List<Offset>
)

internal data class BuiltLetterGeometry(
    val blueprint: ArabicLetterBlueprint,
    val letterBox: RectF,
    val trackWidthPx: Float,
    val dotRadiusPx: Float,
    val strokes: List<BuiltLetterStroke>
)

object ArabicLetterStrokeGuide {

    private val diacriticMarks = setOf(
        '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u0670', '\u0640'
    )

    private fun pathStep(step: Int, vararg segs: StrokeSegment): StrokePath =
        StrokePath(stepNumber = step, kind = GuideStrokeKind.PATH, segments = segs.toList())

    private fun dotStep(step: Int, x: Float, y: Float): StrokePath =
        StrokePath(stepNumber = step, kind = GuideStrokeKind.DOT, dotCenter = Offset(x, y))

    // جسم الباء/التاء/الثاء المشترك (يبدأ من السن الأيمن نزولاً -> خط أفقي يساراً على السطر 0.64 -> صعود بالسن الأيسر)
    private fun baaBoatSegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.80f, 0.44f),
        StrokeSegment.CubicTo(0.80f, 0.56f, 0.77f, 0.64f, 0.68f, 0.64f),
        StrokeSegment.LineTo(0.32f, 0.64f),
        StrokeSegment.CubicTo(0.23f, 0.64f, 0.20f, 0.56f, 0.20f, 0.44f)
    )

    // جسم الجيم/الحاء/الخاء المشترك (حاجب علوي من اليسار لليمين ثم نزول وبطن عميق تحت السطر)
    private fun jeemBodySegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.32f, 0.34f),
        StrokeSegment.CubicTo(0.42f, 0.28f, 0.58f, 0.28f, 0.68f, 0.33f),
        StrokeSegment.CubicTo(0.54f, 0.40f, 0.36f, 0.48f, 0.34f, 0.62f),
        StrokeSegment.CubicTo(0.32f, 0.77f, 0.48f, 0.84f, 0.70f, 0.78f)
    )

    // جسم الدال/الذال المشترك (من أعلى اليمين نزولاً بانحناءة لطيفة ثم استقرار أفقي يساراً على السطر 0.64)
    private fun dalBodySegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.54f, 0.30f),
        StrokeSegment.CubicTo(0.66f, 0.38f, 0.70f, 0.54f, 0.64f, 0.64f),
        StrokeSegment.LineTo(0.34f, 0.64f)
    )

    // جسم الراء/الزاي المشترك (بداية أعلى قليلاً من السطر ثم انزلاقة هلالية ناعمة تحت السطر نحو اليسار)
    private fun raaBodySegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.64f, 0.44f),
        StrokeSegment.CubicTo(0.64f, 0.60f, 0.54f, 0.76f, 0.30f, 0.80f)
    )

    // جسم السين/الشين المشترك (السن الأول -> الثاني -> الثالث -> كأس عميقة تحت السطر تصعد يساراً)
    private fun seenBodySegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.84f, 0.47f),
        StrokeSegment.QuadTo(0.80f, 0.64f, 0.72f, 0.60f),
        StrokeSegment.QuadTo(0.69f, 0.53f, 0.68f, 0.48f),
        StrokeSegment.QuadTo(0.64f, 0.64f, 0.56f, 0.60f),
        StrokeSegment.QuadTo(0.53f, 0.53f, 0.52f, 0.48f),
        StrokeSegment.CubicTo(0.50f, 0.74f, 0.38f, 0.84f, 0.24f, 0.76f),
        StrokeSegment.QuadTo(0.16f, 0.70f, 0.16f, 0.54f)
    )

    // جسم الصاد/الضاد المشترك (رأس بيضوي من أسفل اليسار صعوداً لليمين وعودة للسطر -> سن -> كأس عميقة)
    private fun sadBodySegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.56f, 0.62f),
        StrokeSegment.CubicTo(0.62f, 0.44f, 0.76f, 0.40f, 0.84f, 0.50f),
        StrokeSegment.CubicTo(0.86f, 0.60f, 0.74f, 0.64f, 0.54f, 0.64f),
        StrokeSegment.LineTo(0.50f, 0.54f),
        StrokeSegment.CubicTo(0.48f, 0.75f, 0.36f, 0.84f, 0.22f, 0.76f),
        StrokeSegment.QuadTo(0.15f, 0.70f, 0.16f, 0.54f)
    )

    // جسم الطاء/الظاء المشترك (حلقة الطاء على السطر ثم امتداد يساراً؛ الخطوة 2 هي العصا العمودية)
    private fun taaLoopSegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.44f, 0.64f),
        StrokeSegment.CubicTo(0.52f, 0.44f, 0.70f, 0.40f, 0.80f, 0.52f),
        StrokeSegment.CubicTo(0.82f, 0.62f, 0.68f, 0.64f, 0.46f, 0.64f),
        StrokeSegment.LineTo(0.24f, 0.64f)
    )

    // جسم العين/الغين المشترك (رأس هلالي صغير علوي مفتوح لليمين ثم بطن كبير عميق مفتوح لليمين)
    private fun ainBodySegments(): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(0.62f, 0.28f),
        StrokeSegment.CubicTo(0.46f, 0.22f, 0.38f, 0.34f, 0.46f, 0.43f),
        StrokeSegment.QuadTo(0.54f, 0.47f, 0.66f, 0.44f),
        StrokeSegment.CubicTo(0.44f, 0.50f, 0.32f, 0.62f, 0.36f, 0.75f),
        StrokeSegment.CubicTo(0.40f, 0.84f, 0.56f, 0.84f, 0.70f, 0.78f)
    )

    // الهمزة التعليمية الصغيرة
    private fun hamzaSegments(cx: Float, topY: Float, scale: Float = 1f): List<StrokeSegment> = listOf(
        StrokeSegment.MoveTo(cx + 0.07f * scale, topY + 0.02f * scale),
        StrokeSegment.CubicTo(
            cx - 0.04f * scale, topY - 0.02f * scale,
            cx - 0.07f * scale, topY + 0.07f * scale,
            cx + 0.06f * scale, topY + 0.09f * scale
        ),
        StrokeSegment.LineTo(cx - 0.07f * scale, topY + 0.12f * scale)
    )

    /**
     * خريطة شاملة ومعتمدة لجميع الحروف العربية الـ 28 (مع أشكال الألف والتاء المربوطة والألف المقصورة).
     */
    private val blueprints: Map<Char, ArabicLetterBlueprint> = mapOf(
        // 1. الألف (ا، أ، إ، آ)
        'ا' to ArabicLetterBlueprint(
            'ا',
            listOf(
                pathStep(1, StrokeSegment.MoveTo(0.50f, 0.16f), StrokeSegment.LineTo(0.50f, 0.66f))
            )
        ),
        'أ' to ArabicLetterBlueprint(
            'أ',
            listOf(
                pathStep(1, StrokeSegment.MoveTo(0.50f, 0.28f), StrokeSegment.LineTo(0.50f, 0.70f)),
                StrokePath(2, GuideStrokeKind.PATH, hamzaSegments(cx = 0.50f, topY = 0.10f, scale = 1.05f))
            )
        ),
        'إ' to ArabicLetterBlueprint(
            'إ',
            listOf(
                pathStep(1, StrokeSegment.MoveTo(0.50f, 0.16f), StrokeSegment.LineTo(0.50f, 0.60f)),
                StrokePath(2, GuideStrokeKind.PATH, hamzaSegments(cx = 0.50f, topY = 0.68f, scale = 1.0f))
            )
        ),
        'آ' to ArabicLetterBlueprint(
            'آ',
            listOf(
                pathStep(1, StrokeSegment.MoveTo(0.50f, 0.28f), StrokeSegment.LineTo(0.50f, 0.70f)),
                pathStep(
                    2,
                    StrokeSegment.MoveTo(0.66f, 0.17f),
                    StrokeSegment.CubicTo(0.58f, 0.10f, 0.44f, 0.22f, 0.34f, 0.14f)
                )
            )
        ),

        // 2-4. الباء والتاء والثاء
        'ب' to ArabicLetterBlueprint(
            'ب',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, baaBoatSegments()),
                dotStep(2, 0.50f, 0.78f)
            )
        ),
        'ت' to ArabicLetterBlueprint(
            'ت',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, baaBoatSegments()),
                dotStep(2, 0.57f, 0.44f),
                dotStep(3, 0.43f, 0.44f)
            )
        ),
        'ث' to ArabicLetterBlueprint(
            'ث',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, baaBoatSegments()),
                dotStep(2, 0.58f, 0.46f),
                dotStep(3, 0.42f, 0.46f),
                dotStep(4, 0.50f, 0.34f)
            )
        ),

        // 5-7. الجيم والحاء والخاء
        'ج' to ArabicLetterBlueprint(
            'ج',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, jeemBodySegments()),
                dotStep(2, 0.52f, 0.62f)
            )
        ),
        'ح' to ArabicLetterBlueprint(
            'ح',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, jeemBodySegments())
            )
        ),
        'خ' to ArabicLetterBlueprint(
            'خ',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, jeemBodySegments()),
                dotStep(2, 0.50f, 0.18f)
            )
        ),

        // 8-9. الدال والذال
        'د' to ArabicLetterBlueprint(
            'د',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, dalBodySegments())
            )
        ),
        'ذ' to ArabicLetterBlueprint(
            'ذ',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, dalBodySegments()),
                dotStep(2, 0.56f, 0.18f)
            )
        ),

        // 10-11. الراء والزاي
        'ر' to ArabicLetterBlueprint(
            'ر',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, raaBodySegments())
            )
        ),
        'ز' to ArabicLetterBlueprint(
            'ز',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, raaBodySegments()),
                dotStep(2, 0.60f, 0.28f)
            )
        ),

        // 12-13. السين والشين
        'س' to ArabicLetterBlueprint(
            'س',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, seenBodySegments())
            )
        ),
        'ش' to ArabicLetterBlueprint(
            'ش',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, seenBodySegments()),
                dotStep(2, 0.74f, 0.34f),
                dotStep(3, 0.60f, 0.34f),
                dotStep(4, 0.67f, 0.22f)
            )
        ),

        // 14-15. الصاد والضاد
        'ص' to ArabicLetterBlueprint(
            'ص',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, sadBodySegments())
            )
        ),
        'ض' to ArabicLetterBlueprint(
            'ض',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, sadBodySegments()),
                dotStep(2, 0.70f, 0.28f)
            )
        ),

        // 16-17. الطاء والظاء (الحلقة أولاً ثم العصا العمودية من الأعلى للأسفل، ثم النقطة للظاء)
        'ط' to ArabicLetterBlueprint(
            'ط',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, taaLoopSegments()),
                pathStep(2, StrokeSegment.MoveTo(0.50f, 0.16f), StrokeSegment.LineTo(0.50f, 0.56f))
            )
        ),
        'ظ' to ArabicLetterBlueprint(
            'ظ',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, taaLoopSegments()),
                pathStep(2, StrokeSegment.MoveTo(0.50f, 0.16f), StrokeSegment.LineTo(0.50f, 0.56f)),
                dotStep(3, 0.68f, 0.28f)
            )
        ),

        // 18-19. العين والغين
        'ع' to ArabicLetterBlueprint(
            'ع',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, ainBodySegments())
            )
        ),
        'غ' to ArabicLetterBlueprint(
            'غ',
            listOf(
                StrokePath(1, GuideStrokeKind.PATH, ainBodySegments()),
                dotStep(2, 0.52f, 0.15f)
            )
        ),

        // 20. الفاء (إغلاق الرأس ثم عنق قصير واستقامة أفقية على السطر لليسار، ثم النقطة فوق الرأس)
        'ف' to ArabicLetterBlueprint(
            'ف',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.75f, 0.48f),
                    StrokeSegment.CubicTo(0.77f, 0.34f, 0.61f, 0.32f, 0.59f, 0.44f),
                    StrokeSegment.CubicTo(0.58f, 0.52f, 0.72f, 0.53f, 0.76f, 0.49f),
                    StrokeSegment.CubicTo(0.79f, 0.58f, 0.75f, 0.64f, 0.65f, 0.64f),
                    StrokeSegment.LineTo(0.30f, 0.64f),
                    StrokeSegment.QuadTo(0.20f, 0.64f, 0.20f, 0.48f)
                ),
                dotStep(2, 0.67f, 0.22f)
            )
        ),

        // 21. القاف (الخطوة 1: دوران الرأس وإغلاق الحلقة -> نزول بقوس كأس عميقة تحت السطر وصعود يساراً؛ الخطوة 2 و3: نقطتان)
        'ق' to ArabicLetterBlueprint(
            'ق',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.72f, 0.44f),
                    StrokeSegment.CubicTo(0.74f, 0.30f, 0.56f, 0.28f, 0.55f, 0.42f),
                    StrokeSegment.CubicTo(0.55f, 0.51f, 0.70f, 0.52f, 0.73f, 0.45f),
                    StrokeSegment.CubicTo(0.76f, 0.68f, 0.64f, 0.83f, 0.46f, 0.83f),
                    StrokeSegment.CubicTo(0.30f, 0.83f, 0.23f, 0.70f, 0.25f, 0.52f)
                ),
                dotStep(2, 0.71f, 0.18f),
                dotStep(3, 0.56f, 0.18f)
            )
        ),

        // 22. الكاف (الخطوة 1: ساق طويلة من الأعلى للسطر ثم امتداد أفقي يساراً؛ الخطوة 2: شارة الكاف الداخلية)
        'ك' to ArabicLetterBlueprint(
            'ك',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.74f, 0.18f),
                    StrokeSegment.LineTo(0.74f, 0.58f),
                    StrokeSegment.QuadTo(0.74f, 0.64f, 0.66f, 0.64f),
                    StrokeSegment.LineTo(0.28f, 0.64f),
                    StrokeSegment.QuadTo(0.20f, 0.64f, 0.20f, 0.50f)
                ),
                StrokePath(2, GuideStrokeKind.PATH, hamzaSegments(cx = 0.49f, topY = 0.34f, scale = 1.1f))
            )
        ),

        // 23. اللام (ساق عمودية من الأعلى تنزل تحت السطر وتلتف بقوس ناعم صعوداً لليسار)
        'ل' to ArabicLetterBlueprint(
            'ل',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.66f, 0.16f),
                    StrokeSegment.LineTo(0.66f, 0.62f),
                    StrokeSegment.CubicTo(0.66f, 0.80f, 0.50f, 0.84f, 0.36f, 0.78f),
                    StrokeSegment.QuadTo(0.26f, 0.72f, 0.27f, 0.54f)
                )
            )
        ),

        // 24. الميم (رأس دائري صغير من اليمين وإغلاقه ثم امتداد قصير يساراً ونزول ساق مستقيمة تحت السطر)
        'م' to ArabicLetterBlueprint(
            'م',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.56f, 0.46f),
                    StrokeSegment.CubicTo(0.62f, 0.33f, 0.78f, 0.38f, 0.75f, 0.50f),
                    StrokeSegment.CubicTo(0.72f, 0.58f, 0.58f, 0.56f, 0.52f, 0.50f),
                    StrokeSegment.QuadTo(0.40f, 0.48f, 0.36f, 0.56f),
                    StrokeSegment.LineTo(0.36f, 0.84f)
                )
            )
        ),

        // 25. النون (الخطوة 1: كأس مستديرة عميقة من اليمين تحت السطر وتصعد يساراً؛ الخطوة 2: نقطة في المنتصف)
        'ن' to ArabicLetterBlueprint(
            'ن',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.75f, 0.44f),
                    StrokeSegment.CubicTo(0.76f, 0.74f, 0.64f, 0.84f, 0.50f, 0.84f),
                    StrokeSegment.CubicTo(0.36f, 0.84f, 0.24f, 0.74f, 0.25f, 0.44f)
                ),
                dotStep(2, 0.50f, 0.44f)
            )
        ),

        // 26. الهاء والتاء المربوطة
        'ه' to ArabicLetterBlueprint(
            'ه',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.50f, 0.30f),
                    StrokeSegment.CubicTo(0.70f, 0.30f, 0.72f, 0.64f, 0.50f, 0.64f),
                    StrokeSegment.CubicTo(0.28f, 0.64f, 0.30f, 0.30f, 0.50f, 0.30f)
                )
            )
        ),
        'ة' to ArabicLetterBlueprint(
            'ة',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.50f, 0.34f),
                    StrokeSegment.CubicTo(0.70f, 0.34f, 0.72f, 0.64f, 0.50f, 0.64f),
                    StrokeSegment.CubicTo(0.28f, 0.64f, 0.30f, 0.34f, 0.50f, 0.34f)
                ),
                dotStep(2, 0.58f, 0.20f),
                dotStep(3, 0.42f, 0.20f)
            )
        ),

        // 27. الواو (البداية من أسفل/يمين الرأس -> صعود ودوران لإغلاق الحلقة -> نزول وانحناءة ذيل مقوّس لليسار تحت السطر)
        'و' to ArabicLetterBlueprint(
            'و',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.64f, 0.48f),
                    StrokeSegment.CubicTo(0.67f, 0.32f, 0.46f, 0.30f, 0.45f, 0.44f),
                    StrokeSegment.CubicTo(0.45f, 0.54f, 0.61f, 0.55f, 0.65f, 0.48f),
                    StrokeSegment.CubicTo(0.67f, 0.66f, 0.53f, 0.80f, 0.28f, 0.80f)
                )
            )
        ),

        // 28. الياء والألف المقصورة (رأس من اليمين ينثني يساراً ثم يميناً -> كأس عميقة تصعد يساراً؛ ثم النقطتان تحت الكأس)
        'ي' to ArabicLetterBlueprint(
            'ي',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.66f, 0.34f),
                    StrokeSegment.CubicTo(0.52f, 0.32f, 0.44f, 0.40f, 0.52f, 0.46f),
                    StrokeSegment.QuadTo(0.62f, 0.50f, 0.68f, 0.52f),
                    StrokeSegment.CubicTo(0.66f, 0.72f, 0.52f, 0.80f, 0.36f, 0.78f),
                    StrokeSegment.QuadTo(0.22f, 0.74f, 0.24f, 0.54f)
                ),
                dotStep(2, 0.56f, 0.90f),
                dotStep(3, 0.42f, 0.90f)
            )
        ),
        'ى' to ArabicLetterBlueprint(
            'ى',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.66f, 0.34f),
                    StrokeSegment.CubicTo(0.52f, 0.32f, 0.44f, 0.40f, 0.52f, 0.46f),
                    StrokeSegment.QuadTo(0.62f, 0.50f, 0.68f, 0.52f),
                    StrokeSegment.CubicTo(0.66f, 0.72f, 0.52f, 0.80f, 0.36f, 0.78f),
                    StrokeSegment.QuadTo(0.22f, 0.74f, 0.24f, 0.54f)
                )
            )
        ),

        // 29. الهمزة المنفردة على السطر (قوس علوي مفتوح نحو اليمين كرأس العين الصغيرة ثم سحبة قاعدة مائلة لليسار)
        'ء' to ArabicLetterBlueprint(
            'ء',
            listOf(
                pathStep(
                    1,
                    StrokeSegment.MoveTo(0.62f, 0.30f),
                    StrokeSegment.CubicTo(0.46f, 0.24f, 0.36f, 0.36f, 0.44f, 0.48f),
                    StrokeSegment.CubicTo(0.50f, 0.54f, 0.60f, 0.53f, 0.66f, 0.50f),
                    StrokeSegment.LineTo(0.32f, 0.64f)
                )
            )
        )
    )

    /**
     * يُرجع مخطط المسارات الدقيق للحرف العربي المفرد (جميع الحروف الـ 28 + ة، ء، ا، إ، آ، ى، هـ).
     */
    fun blueprintFor(targetText: String): ArabicLetterBlueprint? {
        val baseLetters = targetText
            .trim()
            .replace("\u0640", "")
            .filter { it !in diacriticMarks && !it.isWhitespace() }
        if (baseLetters.length != 1) return null
        return blueprints[baseLetters.first()]
    }

    /**
     * يبني هندسة الحرف الكاملة بالبكسل مع محاذاة السطر المرجعي (y = 0.64) مباشرة على السطر البرتقالي للدفتر.
     */
    internal fun buildGeometry(
        blueprint: ArabicLetterBlueprint,
        boardWidth: Float,
        boardHeight: Float
    ): BuiltLetterGeometry {
        val boxSize = min(boardWidth, boardHeight) * 0.90f
        val left = (boardWidth - boxSize) * 0.5f
        val idealTop = (boardHeight * 0.64f) - (boxSize * 0.64f)
        val top = idealTop.coerceIn(boardHeight * 0.02f, (boardHeight - boxSize - boardHeight * 0.02f).coerceAtLeast(0f))
        val letterBox = RectF(left, top, left + boxSize, top + boxSize)

        fun mapX(nx: Float): Float = letterBox.left + nx * letterBox.width()
        fun mapY(ny: Float): Float = letterBox.top + ny * letterBox.height()

        val builtStrokes = blueprint.strokes.map { step ->
            if (step.kind == GuideStrokeKind.DOT && step.dotCenter != null) {
                val center = Offset(mapX(step.dotCenter.x), mapY(step.dotCenter.y))
                val aPath = AndroidPath().apply {
                    addCircle(center.x, center.y, 1f, AndroidPath.Direction.CW)
                }
                BuiltLetterStroke(
                    stepNumber = step.stepNumber,
                    kind = GuideStrokeKind.DOT,
                    androidPath = aPath,
                    composePath = aPath.asComposePath(),
                    lengthPx = 0f,
                    startPx = center,
                    dotCenterPx = center,
                    sampledCenterPoints = listOf(center)
                )
            } else {
                val aPath = AndroidPath()
                step.segments.forEach { seg ->
                    when (seg) {
                        is StrokeSegment.MoveTo -> aPath.moveTo(mapX(seg.x), mapY(seg.y))
                        is StrokeSegment.LineTo -> aPath.lineTo(mapX(seg.x), mapY(seg.y))
                        is StrokeSegment.QuadTo -> aPath.quadTo(mapX(seg.cx), mapY(seg.cy), mapX(seg.x), mapY(seg.y))
                        is StrokeSegment.CubicTo -> aPath.cubicTo(
                            mapX(seg.c1x), mapY(seg.c1y),
                            mapX(seg.c2x), mapY(seg.c2y),
                            mapX(seg.x), mapY(seg.y)
                        )
                    }
                }
                val pm = AndroidPathMeasure(aPath, false)
                val len = pm.length.coerceAtLeast(1f)
                val pos = FloatArray(2)
                pm.getPosTan(0f, pos, null)
                val startOffset = Offset(pos[0], pos[1])

                val sampleCount = 36
                val samples = List(sampleCount + 1) { i ->
                    pm.getPosTan((i.toFloat() / sampleCount.toFloat()) * len, pos, null)
                    Offset(pos[0], pos[1])
                }
                BuiltLetterStroke(
                    stepNumber = step.stepNumber,
                    kind = GuideStrokeKind.PATH,
                    androidPath = aPath,
                    composePath = aPath.asComposePath(),
                    lengthPx = len,
                    startPx = startOffset,
                    dotCenterPx = null,
                    sampledCenterPoints = samples
                )
            }
        }

        val trackWidth = (boxSize * 0.138f).coerceIn(28f, 64f)
        val dotRadius = (trackWidth * 0.42f).coerceIn(12f, 24f)

        return BuiltLetterGeometry(
            blueprint = blueprint,
            letterBox = letterBox,
            trackWidthPx = trackWidth,
            dotRadiusPx = dotRadius,
            strokes = builtStrokes
        )
    }

    /**
     * يحسب النقطة الدقيقة على طول المسار عبر Android PathMeasure.
     */
    internal fun sampleStrokePosition(stroke: BuiltLetterStroke, fraction: Float): Offset {
        if (stroke.kind == GuideStrokeKind.DOT) {
            return stroke.dotCenterPx ?: stroke.startPx
        }
        val pm = AndroidPathMeasure(stroke.androidPath, false)
        val len = pm.length.coerceAtLeast(1f)
        val pos = FloatArray(2)
        pm.getPosTan(fraction.coerceIn(0f, 1f) * len, pos, null)
        return Offset(pos[0], pos[1])
    }

    /**
     * يرسم قناع التقييم الدقيق وقناع السماحية في Bitmap التقييم من نفس المسارات الخطية 100%
     * بحيث يطابق تقييم كتابة الطفل المسار المرئي والنجمة الذهبية بدون أي انحراف.
     */
    fun renderGuideMasksForEvaluation(
        targetText: String,
        boardWidth: Float,
        boardHeight: Float,
        exactCanvas: AndroidCanvas,
        toleranceCanvas: AndroidCanvas
    ): Boolean {
        val bp = blueprintFor(targetText) ?: return false
        val geom = buildGeometry(bp, boardWidth, boardHeight)

        val exactStrokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = AndroidPaint.Style.STROKE
            strokeWidth = geom.trackWidthPx * 0.92f
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val exactDotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = AndroidPaint.Style.FILL
        }

        val tolStrokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = AndroidPaint.Style.STROKE
            strokeWidth = geom.trackWidthPx * 2.25f
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val tolDotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = AndroidPaint.Style.FILL
        }

        geom.strokes.forEach { st ->
            if (st.kind == GuideStrokeKind.DOT && st.dotCenterPx != null) {
                exactCanvas.drawCircle(st.dotCenterPx.x, st.dotCenterPx.y, geom.dotRadiusPx * 1.15f, exactDotPaint)
                toleranceCanvas.drawCircle(st.dotCenterPx.x, st.dotCenterPx.y, geom.dotRadiusPx * 2.4f, tolDotPaint)
            } else {
                exactCanvas.drawPath(st.androidPath, exactStrokePaint)
                toleranceCanvas.drawPath(st.androidPath, tolStrokePaint)
            }
        }
        return true
    }

    /**
     * يرسم القالب المفرّغ المنقّط + التلوين التدريجي خلف إصبع الطفل + النقطة الخضراء للبداية
     * برقم الخطوة + النجمة الذهبية المضيئة المتحركة عبر PathMeasure في منتصف جسم الحرف تماماً.
     */
    internal fun DrawScope.drawBlueprintLetterAndAnimatedStar(
        blueprint: ArabicLetterBlueprint,
        starProgress: Float,
        pulsePhase: Float,
        accentColor: Color,
        userDrawnPoints: List<Offset>
    ) {
        val geom = buildGeometry(blueprint, size.width, size.height)
        val trackW = geom.trackWidthPx
        val dotR = geom.dotRadiusPx

        // 1) طبقة القالب المفرّغ المنقّط للحرف (نفس المسار الهندسي تماماً — استحالة خروج النجمة عن الحرف)
        val dashedBorderEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 11f), 0f)
        geom.strokes.forEach { st ->
            if (st.kind == GuideStrokeKind.DOT && st.dotCenterPx != null) {
                // نقطة مفرغة بإطار منقّط واضح
                drawCircle(
                    color = accentColor.copy(alpha = 0.08f),
                    radius = dotR + 5f,
                    center = st.dotCenterPx
                )
                drawCircle(
                    color = ReadingColors.NotebookPaper,
                    radius = dotR,
                    center = st.dotCenterPx
                )
                drawCircle(
                    color = Color(0xFF475569).copy(alpha = 0.62f),
                    radius = dotR,
                    center = st.dotCenterPx,
                    style = Stroke(width = 4.2f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 8f), 0f))
                )
            } else {
                // هالة لونية ناعمة حول القناة
                drawPath(
                    path = st.composePath,
                    color = accentColor.copy(alpha = 0.09f),
                    style = Stroke(width = trackW + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // الإطار الخارجي المنقّط المزدوج للجسم المفرّغ
                drawPath(
                    path = st.composePath,
                    color = Color(0xFF475569).copy(alpha = 0.62f),
                    style = Stroke(
                        width = trackW + 4f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = dashedBorderEffect
                    )
                )
                // القناة الداخلية المفرّغة بلون الورقة الناعم + مسحة لونية خفيفة
                drawPath(
                    path = st.composePath,
                    color = ReadingColors.NotebookPaper,
                    style = Stroke(width = trackW - 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = st.composePath,
                    color = accentColor.copy(alpha = 0.07f),
                    style = Stroke(width = trackW - 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        // 2) تلوين تدريجي ذكي داخل القناة المفرّغة خلف إصبع الطفل أثناء الكتابة
        if (userDrawnPoints.isNotEmpty()) {
            val hitRadius = trackW * 0.92f
            val fillPaintBrush = Brush.linearGradient(
                colors = listOf(accentColor.copy(alpha = 0.34f), ReadingColors.SunYellow.copy(alpha = 0.32f)),
                start = Offset(geom.letterBox.left, geom.letterBox.top),
                end = Offset(geom.letterBox.right, geom.letterBox.bottom)
            )
            geom.strokes.forEach { st ->
                if (st.kind == GuideStrokeKind.DOT && st.dotCenterPx != null) {
                    val touched = userDrawnPoints.any { pt ->
                        hypot(pt.x - st.dotCenterPx.x, pt.y - st.dotCenterPx.y) <= dotR * 1.9f
                    }
                    if (touched) {
                        drawCircle(brush = fillPaintBrush, radius = dotR - 2f, center = st.dotCenterPx)
                    }
                } else {
                    val samples = st.sampledCenterPoints
                    for (i in 0 until samples.lastIndex) {
                        val a = samples[i]
                        val b = samples[i + 1]
                        val midX = (a.x + b.x) * 0.5f
                        val midY = (a.y + b.y) * 0.5f
                        val nearFinger = userDrawnPoints.any { pt ->
                            hypot(pt.x - midX, pt.y - midY) <= hitRadius
                        }
                        if (nearFinger) {
                            drawLine(
                                brush = fillPaintBrush,
                                start = a,
                                end = b,
                                strokeWidth = trackW - 10f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

        // 3) تحديد الخطوة النشطة حالياً وتوزيع زمن النجمة الذهبية على الخطوات بالتتابع الصحيح
        val weights = geom.strokes.map { st ->
            if (st.kind == GuideStrokeKind.DOT) 0.18f else st.lengthPx.coerceAtLeast(80f) / 260f
        }
        val totalWeight = weights.sum().coerceAtLeast(0.001f)
        val clampedProgress = starProgress.coerceIn(0f, 0.9999f)

        var activeIndex = 0
        var localT = 0f
        var acc = 0f
        for (i in geom.strokes.indices) {
            val wFrac = weights[i] / totalWeight
            if (clampedProgress <= acc + wFrac || i == geom.strokes.lastIndex) {
                activeIndex = i
                localT = ((clampedProgress - acc) / wFrac.coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
                break
            }
            acc += wFrac
        }

        val activeStroke = geom.strokes[activeIndex]
        val hasMultipleSteps = geom.strokes.size > 1

        // 4) خط المنتصف الإرشادي المتقطع داخل الخطوة النشطة (في منتصف جسم الحرف بدقة 100%)
        if (activeStroke.kind == GuideStrokeKind.PATH) {
            drawPath(
                path = activeStroke.composePath,
                color = ReadingColors.SunShadow.copy(alpha = 0.46f),
                style = Stroke(
                    width = 4.5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), 0f)
                )
            )
        } else if (activeStroke.dotCenterPx != null) {
            drawCircle(
                color = ReadingColors.SunYellow.copy(alpha = 0.42f + pulsePhase * 0.25f),
                radius = dotR * (1.25f + localT * 0.45f),
                center = activeStroke.dotCenterPx,
                style = Stroke(width = 4f)
            )
        }

        // 5) شارات أرقام خفيفة لبقية الخطوات غير النشطة (عند تعدد الخطوات فقط)
        if (hasMultipleSteps) {
            geom.strokes.forEachIndexed { idx, st ->
                if (idx != activeIndex) {
                    val badgePos = st.startPx
                    drawCircle(
                        color = Color(0xFF94A3B8).copy(alpha = 0.30f),
                        radius = 12f,
                        center = badgePos
                    )
                    drawStepNumberText(
                        number = st.stepNumber,
                        center = badgePos,
                        textColor = Color(0xFF475569),
                        textSizePx = 15f
                    )
                }
            }
        }

        // 6) النقطة الخضراء للبداية — تظهر بوضوح في بداية الخطوة الحالية فقط (مع رقم الخطوة عند تعددها)
        val activeStart = activeStroke.startPx
        val greenGlowR = 17f + pulsePhase * 7f
        drawCircle(
            color = ReadingColors.MeadowGreen.copy(alpha = 0.26f),
            radius = greenGlowR,
            center = activeStart
        )
        drawCircle(
            color = ReadingColors.MeadowGreen,
            radius = if (hasMultipleSteps) 13.5f else 10f,
            center = activeStart
        )
        drawCircle(
            color = Color.White,
            radius = if (hasMultipleSteps) 13.5f else 10f,
            center = activeStart,
            style = Stroke(width = 2.5f)
        )
        if (hasMultipleSteps) {
            drawStepNumberText(
                number = activeStroke.stepNumber,
                center = activeStart,
                textColor = Color.White,
                textSizePx = 17f
            )
        } else {
            drawCircle(
                color = Color.White,
                radius = 4f,
                center = activeStart
            )
        }

        // 7) أثر الغبار الذهبي خلف النجمة المضيئة على طول PathMeasure الحقيقي
        if (activeStroke.kind == GuideStrokeKind.PATH) {
            val trailSteps = 7
            for (s in 1..trailSteps) {
                val trailT = localT - s * 0.042f
                if (trailT > 0f) {
                    val pt = sampleStrokePosition(activeStroke, trailT)
                    val alpha = (1f - s.toFloat() / (trailSteps + 1)) * 0.62f
                    drawCircle(
                        color = ReadingColors.SunYellow.copy(alpha = alpha),
                        radius = (8.5f - s * 0.9f).coerceAtLeast(2.5f),
                        center = pt
                    )
                }
            }
        }

        // 8) النجمة الذهبية المضيئة المتحركة في منتصف جسم الحرف تماماً عبر PathMeasure
        val starCenter = sampleStrokePosition(activeStroke, localT)
        val starRadius = if (activeStroke.kind == GuideStrokeKind.DOT) {
            16f + pulsePhase * 4.5f
        } else {
            18f + pulsePhase * 3.5f
        }
        drawGlowingGoldenGuideStar(
            center = starCenter,
            outerRadius = starRadius
        )
    }

    private fun DrawScope.drawStepNumberText(
        number: Int,
        center: Offset,
        textColor: Color,
        textSizePx: Float
    ) {
        drawIntoCanvas { canvas ->
            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = textColor.toArgb()
                textSize = textSizePx
                textAlign = AndroidPaint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val fm = paint.fontMetrics
            val baseline = center.y - ((fm.ascent + fm.descent) * 0.5f)
            canvas.nativeCanvas.drawText(number.toString(), center.x, baseline, paint)
        }
    }
}
