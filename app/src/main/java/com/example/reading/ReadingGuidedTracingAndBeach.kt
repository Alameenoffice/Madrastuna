package com.example.reading

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// 1. الكتابة الموجّهة بالنجمة المضيئة + بطاقة أشكال الحرف (أول، وسط، آخر الكلمة)
// ─────────────────────────────────────────────────────────────────────────────

data class ArabicLetterForms(
    val baseLetter: String,
    val initialForm: String,
    val medialForm: String,
    val finalForm: String
)

private val nonConnectingArabicLetters = setOf(
    'ا', 'أ', 'إ', 'آ', 'د', 'ذ', 'ر', 'ز', 'و', 'ؤ', 'ة', 'ى'
)

fun extractPrimaryArabicLetter(rawText: String): Char {
    val arabicRange = '\u0621'..'\u064A'
    val cleaned = rawText.trim()
    for (ch in cleaned) {
        if (ch in arabicRange && ch != '\u0640') {
            return ch
        }
    }
    return 'ب'
}

fun resolveArabicLetterForms(rawTarget: String): ArabicLetterForms {
    val ch = extractPrimaryArabicLetter(rawTarget)
    val base = ch.toString()
    return if (ch in nonConnectingArabicLetters) {
        ArabicLetterForms(
            baseLetter = base,
            initialForm = base,
            medialForm = "ـ$base",
            finalForm = "ـ$base"
        )
    } else {
        ArabicLetterForms(
            baseLetter = base,
            initialForm = "${base}ـ",
            medialForm = "ـ${base}ـ",
            finalForm = "ـ$base"
        )
    }
}

/**
 * شرارات البريق الناعمة التي تتطاير أثناء تمرير إصبع الطفل على المسار.
 */
data class TracingSparkleParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val radius: Float,
    val createdAtMs: Long
)

/**
 * مسار إرشادي موحّد (إحداثيات نسبية 0f..1f) تتحرك عليه النجمة الذهبية المضيئة
 * من نقطة البداية الصحيحة باتجاه الكتابة العربية الصحيح (من اليمين إلى اليسار).
 */
fun guidedStarWaypointsForTarget(
    targetText: String,
    customStart: TraceStartPoint?
): List<Offset> {
    val trimmed = targetText.trim()
    val base = extractPrimaryArabicLetter(trimmed)

    // للكلمات أو المقاطع الطويلة: مسار موجي سلس من اليمين إلى اليسار يغطي الحروف بالترتيب
    if (trimmed.length >= 2) {
        val sx = (customStart?.xFraction ?: 0.78f).coerceIn(0.62f, 0.86f)
        val sy = (customStart?.yFraction ?: 0.50f).coerceIn(0.32f, 0.64f)
        return listOf(
            Offset(sx, sy),
            Offset(sx - 0.14f, sy - 0.08f),
            Offset(sx - 0.28f, sy + 0.05f),
            Offset(sx - 0.42f, sy - 0.06f),
            Offset((sx - 0.56f).coerceAtLeast(0.16f), sy + 0.04f)
        )
    }

    return when (base) {
        'ا', 'أ', 'إ', 'آ' -> listOf(
            Offset(0.50f, 0.22f),
            Offset(0.50f, 0.40f),
            Offset(0.50f, 0.60f),
            Offset(0.50f, 0.78f)
        )
        'ب', 'ت', 'ث' -> listOf(
            Offset(0.73f, 0.45f),
            Offset(0.72f, 0.62f),
            Offset(0.50f, 0.65f),
            Offset(0.28f, 0.62f),
            Offset(0.27f, 0.45f)
        )
        'ج', 'ح', 'خ' -> listOf(
            Offset(0.36f, 0.34f),
            Offset(0.58f, 0.34f),
            Offset(0.66f, 0.42f),
            Offset(0.42f, 0.56f),
            Offset(0.46f, 0.74f),
            Offset(0.66f, 0.76f)
        )
        'د', 'ذ' -> listOf(
            Offset(0.56f, 0.32f),
            Offset(0.66f, 0.48f),
            Offset(0.58f, 0.64f),
            Offset(0.36f, 0.64f)
        )
        'ر', 'ز' -> listOf(
            Offset(0.60f, 0.38f),
            Offset(0.58f, 0.56f),
            Offset(0.46f, 0.72f),
            Offset(0.32f, 0.76f)
        )
        'س', 'ش' -> listOf(
            Offset(0.76f, 0.44f),
            Offset(0.66f, 0.54f),
            Offset(0.56f, 0.44f),
            Offset(0.46f, 0.56f),
            Offset(0.36f, 0.74f),
            Offset(0.24f, 0.58f)
        )
        'ص', 'ض', 'ط', 'ظ' -> listOf(
            Offset(0.60f, 0.54f),
            Offset(0.74f, 0.40f),
            Offset(0.76f, 0.58f),
            Offset(0.54f, 0.60f),
            Offset(0.34f, 0.64f),
            Offset(0.26f, 0.50f)
        )
        'ع', 'غ' -> listOf(
            Offset(0.60f, 0.32f),
            Offset(0.44f, 0.38f),
            Offset(0.56f, 0.50f),
            Offset(0.38f, 0.64f),
            Offset(0.50f, 0.78f),
            Offset(0.66f, 0.74f)
        )
        'ف', 'ق', 'و', 'م' -> listOf(
            Offset(0.60f, 0.36f),
            Offset(0.70f, 0.44f),
            Offset(0.62f, 0.54f),
            Offset(0.44f, 0.64f),
            Offset(0.28f, 0.60f)
        )
        'ك', 'ل' -> listOf(
            Offset(0.62f, 0.24f),
            Offset(0.62f, 0.56f),
            Offset(0.52f, 0.72f),
            Offset(0.34f, 0.66f),
            Offset(0.30f, 0.54f)
        )
        'ن' -> listOf(
            Offset(0.68f, 0.44f),
            Offset(0.64f, 0.68f),
            Offset(0.48f, 0.74f),
            Offset(0.32f, 0.64f),
            Offset(0.32f, 0.44f)
        )
        'ه', 'ة' -> listOf(
            Offset(0.50f, 0.34f),
            Offset(0.64f, 0.48f),
            Offset(0.50f, 0.66f),
            Offset(0.36f, 0.48f),
            Offset(0.50f, 0.34f)
        )
        'ي', 'ى' -> listOf(
            Offset(0.62f, 0.38f),
            Offset(0.46f, 0.44f),
            Offset(0.62f, 0.56f),
            Offset(0.50f, 0.74f),
            Offset(0.30f, 0.66f)
        )
        else -> {
            val sx = customStart?.xFraction ?: 0.64f
            val sy = customStart?.yFraction ?: 0.38f
            listOf(
                Offset(sx, sy),
                Offset(0.50f, 0.56f),
                Offset(0.32f, 0.60f)
            )
        }
    }
}

fun samplePointAlongPolyline(points: List<Offset>, t: Float): Offset {
    if (points.isEmpty()) return Offset(0.5f, 0.5f)
    if (points.size == 1) return points.first()
    val clamped = t.coerceIn(0f, 1f)
    val segLengths = FloatArray(points.size - 1) { i ->
        hypot(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y)
    }
    val totalLen = segLengths.sum().coerceAtLeast(0.0001f)
    var targetDist = clamped * totalLen
    for (i in segLengths.indices) {
        val len = segLengths[i]
        if (targetDist <= len || i == segLengths.lastIndex) {
            val localT = if (len > 0.0001f) (targetDist / len).coerceIn(0f, 1f) else 0f
            return Offset(
                x = points[i].x + (points[i + 1].x - points[i].x) * localT,
                y = points[i].y + (points[i + 1].y - points[i].y) * localT
            )
        }
        targetDist -= len
    }
    return points.last()
}

/**
 * يرسم الحرف/الكلمة بمسار منقّط واضح + مسار إرشادي متقطع + نجمة ذهبية مضيئة تتحرك تلقائياً
 * لتُرشد الطفل إلى نقطة البداية واتجاه الكتابة الصحيح.
 */
fun DrawScope.drawGuidedDottedLetterAndStar(
    targetText: String,
    customStart: TraceStartPoint?,
    starProgress: Float,
    pulsePhase: Float,
    accentColor: Color
) {
    val fontSizePx = when {
        targetText.length <= 1 -> size.minDimension * 0.64f
        targetText.length == 2 -> size.minDimension * 0.46f
        targetText.length <= 4 -> size.minDimension * 0.33f
        else -> size.minDimension * 0.25f
    }

    // 1. رسم الحرف المنقّط (طبقة تعبئة خفيفة جداً + حدود منقّطة واضحة للطفل)
    drawIntoCanvas { canvas ->
        val fillPaint = Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = accentColor.copy(alpha = 0.08f).toArgb()
            textSize = fontSizePx
            style = Paint.Style.FILL
        }
        val dottedOutlinePaint = Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color(0xFF64748B).copy(alpha = 0.56f).toArgb()
            textSize = fontSizePx
            style = Paint.Style.STROKE
            strokeWidth = (fontSizePx * 0.032f).coerceIn(3.5f, 7.5f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            pathEffect = DashPathEffect(floatArrayOf(12f, 11f), 0f)
        }
        val fm = fillPaint.fontMetrics
        val baseline = (size.height / 2f) - ((fm.ascent + fm.descent) / 2f)
        canvas.nativeCanvas.drawText(targetText, size.width / 2f, baseline, fillPaint)
        canvas.nativeCanvas.drawText(targetText, size.width / 2f, baseline, dottedOutlinePaint)
    }

    // 2. مسار النجمة الذهبية الإرشادي المتقطع من البداية للنهاية
    val normWaypoints = guidedStarWaypointsForTarget(targetText, customStart)
    val pxWaypoints = normWaypoints.map { Offset(it.x * size.width, it.y * size.height) }

    if (pxWaypoints.size >= 2) {
        val guidePath = Path().apply {
            moveTo(pxWaypoints.first().x, pxWaypoints.first().y)
            for (i in 1 until pxWaypoints.size) {
                val prev = pxWaypoints[i - 1]
                val curr = pxWaypoints[i]
                val mid = Offset((prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
                quadraticTo(prev.x, prev.y, mid.x, mid.y)
            }
            lineTo(pxWaypoints.last().x, pxWaypoints.last().y)
        }

        drawPath(
            path = guidePath,
            color = ReadingColors.SunShadow.copy(alpha = 0.28f),
            style = Stroke(
                width = 5f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), 0f)
            )
        )
    }

    // 3. نقطة البداية المتوهجة
    val startPx = pxWaypoints.first()
    val startGlowRadius = 15f + pulsePhase * 7f
    drawCircle(
        color = ReadingColors.MeadowGreen.copy(alpha = 0.24f),
        radius = startGlowRadius,
        center = startPx
    )
    drawCircle(
        color = ReadingColors.MeadowGreen,
        radius = 8.5f,
        center = startPx
    )
    drawCircle(
        color = Color.White,
        radius = 3.5f,
        center = startPx
    )

    // 4. أثر الغبار الذهبي خلف النجمة المضيئة
    val trailSteps = 6
    for (s in 1..trailSteps) {
        val trailT = (starProgress - s * 0.045f).coerceAtLeast(0f)
        if (starProgress > s * 0.045f) {
            val pt = samplePointAlongPolyline(pxWaypoints, trailT)
            val alpha = (1f - s.toFloat() / (trailSteps + 1)) * 0.55f
            drawCircle(
                color = ReadingColors.SunYellow.copy(alpha = alpha),
                radius = (8f - s * 0.9f).coerceAtLeast(2.5f),
                center = pt
            )
        }
    }

    // 5. النجمة الذهبية المضيئة المتحركة
    val starCenter = samplePointAlongPolyline(pxWaypoints, starProgress)
    drawGlowingGoldenGuideStar(
        center = starCenter,
        outerRadius = 18f + pulsePhase * 3.5f
    )
}

fun DrawScope.drawGlowingGoldenGuideStar(
    center: Offset,
    outerRadius: Float
) {
    // هالة توهج دافئة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF59D).copy(alpha = 0.78f),
                Color(0xFFFFCA28).copy(alpha = 0.30f),
                Color.Transparent
            ),
            center = center,
            radius = outerRadius * 2.1f
        ),
        radius = outerRadius * 2.1f,
        center = center
    )

    val innerRadius = outerRadius * 0.48f
    val starPath = Path()
    for (i in 0 until 10) {
        val angle = (-PI / 2.0) + i * (PI / 5.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
    }
    starPath.close()

    drawPath(
        path = starPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF176), Color(0xFFFFB300)),
            startY = center.y - outerRadius,
            endY = center.y + outerRadius
        )
    )
    drawPath(
        path = starPath,
        color = Color(0xFFD97706),
        style = Stroke(width = 2.4f, join = StrokeJoin.Round)
    )
    // لمعة داخلية صغيرة
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = outerRadius * 0.22f,
        center = Offset(center.x - outerRadius * 0.14f, center.y - outerRadius * 0.16f)
    )
}

/**
 * يرسم خطوط الكتابة بتدرج لوني زاهٍ وبارز مع شرارات بريق ناعمة.
 */
fun DrawScope.drawGradientTracingStroke(
    points: List<Offset>,
    primaryColor: Color
) {
    if (points.isEmpty()) return
    val secondaryColor = when (primaryColor) {
        ReadingColors.CoralOrange -> Color(0xFFFFB703)
        ReadingColors.SkyBlue -> Color(0xFF38BDF8)
        ReadingColors.MeadowGreen -> Color(0xFF4ADE80)
        ReadingColors.BerryPurple -> Color(0xFFF472B6)
        ReadingColors.CandyPink -> Color(0xFFFB923C)
        else -> ReadingColors.SunYellow
    }
    val gradientBrush = Brush.linearGradient(
        colors = listOf(primaryColor, secondaryColor, primaryColor.copy(alpha = 0.92f)),
        start = Offset(0f, 0f),
        end = Offset(size.width, size.height)
    )

    if (points.size == 1) {
        drawCircle(brush = gradientBrush, radius = 14f, center = points.first())
        return
    }

    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val mid = Offset((prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
            quadraticTo(prev.x, prev.y, mid.x, mid.y)
        }
        lineTo(points.last().x, points.last().y)
    }

    // هالة ناعمة خلف الخط
    drawPath(
        path = path,
        color = primaryColor.copy(alpha = 0.22f),
        style = Stroke(width = 32f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // الخط الرئيسي المتدرج
    drawPath(
        path = path,
        brush = gradientBrush,
        style = Stroke(width = 22f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // خيط لمعة أبيض خفيف يبرز التدرج
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.34f),
        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

fun DrawScope.drawTracingSparkles(
    sparkles: List<TracingSparkleParticle>,
    nowMs: Long
) {
    sparkles.forEach { p ->
        val age = ((nowMs - p.createdAtMs).coerceAtLeast(0L) / 680f).coerceIn(0f, 1f)
        if (age < 1f) {
            val alpha = (1f - age)
            val cx = p.x + p.vx * age * 44f
            val cy = p.y + p.vy * age * 44f - age * 14f
            val r = p.radius * (1f - age * 0.45f)

            // نجمة بريق رباعية لطيفة
            val sparklePath = Path().apply {
                moveTo(cx, cy - r * 1.5f)
                lineTo(cx + r * 0.45f, cy - r * 0.45f)
                lineTo(cx + r * 1.5f, cy)
                lineTo(cx + r * 0.45f, cy + r * 0.45f)
                lineTo(cx, cy + r * 1.5f)
                lineTo(cx - r * 0.45f, cy + r * 0.45f)
                lineTo(cx - r * 1.5f, cy)
                lineTo(cx - r * 0.45f, cy - r * 0.45f)
                close()
            }
            drawPath(path = sparklePath, color = p.color.copy(alpha = alpha))
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.9f),
                radius = r * 0.35f,
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * بطاقة أنيقة لأشكال الحرف العربي (أول الكلمة، وسط الكلمة، آخر الكلمة)
 * بجانب أو أعلى السبورة لتعزيز وعي الطفل بمواضع الحرف مع نطق فوري عند اللمس.
 */
@Composable
fun ArabicLetterFormsCard(
    targetText: String,
    accentColor: Color,
    engine: ReadingAudioAndProgressEngine,
    modifier: Modifier = Modifier
) {
    val forms = remember(targetText) { resolveArabicLetterForms(targetText) }
    var activePos by remember(targetText) { mutableIntStateOf(-1) }

    val items = listOf(
        Triple("أول الكلمة", forms.initialForm, ReadingColors.SkyBlue to ReadingColors.SkyBlueShadow),
        Triple("وسط الكلمة", forms.medialForm, ReadingColors.MeadowGreen to ReadingColors.MeadowShadow),
        Triple("آخر الكلمة", forms.finalForm, ReadingColors.CoralOrange to ReadingColors.CoralShadow)
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(2.dp, accentColor.copy(alpha = 0.35f)),
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayfulStarIcon(filled = true, modifier = Modifier.size(18.dp))
                    Text(
                        text = "أشكال حرف (${forms.baseLetter}) في الكلمة",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = ReadingColors.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "المس لتستمع",
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = ReadingColors.InkSoft
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEachIndexed { idx, (label, formText, colors) ->
                    val isSelected = activePos == idx
                    PlayfulBouncyButton(
                        onClick = {
                            activePos = idx
                            engine.playTapPop()
                            engine.speak(forms.baseLetter)
                        },
                        backgroundColor = if (isSelected) colors.first else colors.first.copy(alpha = 0.14f),
                        shadowColor = if (isSelected) colors.second else colors.first.copy(alpha = 0.35f),
                        cornerRadius = 16.dp,
                        lipDepth = 4.dp,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                        testTagValue = "letter_form_card_$idx"
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = formText,
                                fontFamily = ReadingTajawalFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 26.sp,
                                color = if (isSelected) Color.White else colors.second,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = label,
                                fontFamily = ReadingTajawalFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = if (isSelected) Color.White.copy(alpha = 0.95f) else ReadingColors.InkSoft,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. محطة "شاطئ الحركات التفاعلي" (الفتحة، الضمة، الكسرة)
// ─────────────────────────────────────────────────────────────────────────────

private data class BeachHarakaItem(
    val id: String,
    val name: String,
    val hint: String,
    val displayLetter: String,
    val spokenText: String,
    val accentColor: Color,
    val shadowColor: Color,
    val sandTint: Color
)

@Composable
fun HarakatBeachTab(
    lesson: ReadingLesson,
    isSpeaking: Boolean,
    engine: ReadingAudioAndProgressEngine,
    onBeachCompleted: (String) -> Unit
) {
    val baseLetter = remember(lesson.id) {
        extractPrimaryArabicLetter(lesson.letter.ifBlank { lesson.traceLetters.firstOrNull().orEmpty() }).toString()
    }

    val harakatItems = remember(lesson.id, baseLetter) {
        fun resolveSpoken(harakaMark: String, fallbackSyllable: String): String {
            val targetWithMark = "$baseLetter$harakaMark"
            val matching = lesson.syllables.firstOrNull {
                it.text.trim() == targetWithMark || it.spokenText.trim() == targetWithMark
            }
            return matching?.spokenText ?: fallbackSyllable
        }
        listOf(
            BeachHarakaItem(
                id = "fatha",
                name = "الفَتْحَة",
                hint = "افتح فمك للأعلى",
                displayLetter = "$baseLetter\u064E",
                spokenText = resolveSpoken("\u064E", "$baseLetter\u064E"),
                accentColor = ReadingColors.CoralOrange,
                shadowColor = ReadingColors.CoralShadow,
                sandTint = Color(0xFFFFE4B5)
            ),
            BeachHarakaItem(
                id = "damma",
                name = "الضَّمَّة",
                hint = "اضمم شفتيك بلطف",
                displayLetter = "$baseLetter\u064F",
                spokenText = resolveSpoken("\u064F", "$baseLetter\u064F"),
                accentColor = ReadingColors.SkyBlue,
                shadowColor = ReadingColors.SkyBlueShadow,
                sandTint = Color(0xFFFFDFB0)
            ),
            BeachHarakaItem(
                id = "kasra",
                name = "الكَسْرَة",
                hint = "ابتسم للأسفل",
                displayLetter = "$baseLetter\u0650",
                spokenText = resolveSpoken("\u0650", "$baseLetter\u0650"),
                accentColor = ReadingColors.MeadowGreen,
                shadowColor = ReadingColors.MeadowShadow,
                sandTint = Color(0xFFFFE8BE)
            )
        )
    }

    val exploredIds = remember(lesson.id) { mutableStateListOf<String>() }
    var activeIndex by remember(lesson.id) { mutableIntStateOf(-1) }
    var hasAwardedBeach by remember(lesson.id) { mutableStateOf(false) }
    var lastSpokenHint by remember(lesson.id) { mutableStateOf("اضغط على الحروف المنقوشة على الرمل لتسمع حركاتها!") }

    val scope = rememberCoroutineScope()
    val infinite = rememberInfiniteTransition(label = "harakat_beach_scene")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
        label = "beach_wave_phase"
    )
    val sunSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "beach_sun_spin"
    )
    val ballBob by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            tween(1500, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "beach_ball_bob"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // بطاقة توجيه فصيح على الشاطئ
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(2.dp, Color(0xFFFDE68A)),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReadingMascotCanvas(
                    modifier = Modifier.size(58.dp),
                    isSpeaking = isSpeaking,
                    isCelebrating = exploredIds.size == 3,
                    onTap = {
                        engine.playTapPop()
                        engine.speakSequence(*harakatItems.map { it.spokenText }.toTypedArray())
                    }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "شاطئ الحركات التفاعلي — حرف ($baseLetter)",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = ReadingColors.InkDark
                    )
                    Text(
                        text = lastSpokenHint,
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = ReadingColors.InkSoft
                    )
                }
                // شارة التقدم (0/3)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (exploredIds.size == 3) ReadingColors.MeadowGreen else Color(0xFFFFF7ED),
                    border = BorderStroke(1.5.dp, if (exploredIds.size == 3) ReadingColors.MeadowShadow else Color(0xFFFDBA74))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayfulStarIcon(filled = exploredIds.size == 3, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${exploredIds.size}/3",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = if (exploredIds.size == 3) Color.White else ReadingColors.CoralShadow
                        )
                    }
                }
            }
        }

        // مشهد شاطئ الرمل الدافئ والموج الأزرق اللطيف وكرة البحر ودلو الرمل
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFFFFF3D1),
            border = BorderStroke(3.dp, Color(0xFFFCD34D)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("harakat_beach_scene_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(356.dp)
            ) {
                // خلفية فيكتور الشاطئ المتحركة بالكامل
                HarakatBeachBackdropCanvas(
                    wavePhase = wavePhase,
                    sunSpin = sunSpin,
                    ballBob = ballBob,
                    modifier = Modifier.fillMaxSize()
                )

                // الحروف المنقوشة على الرمل الذهبي
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // شارة عنوان لطيفة فوق الشاطئ
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, Color(0xFF7DD3FC))
                    ) {
                        Text(
                            text = "انقر على الحرف المنقوش على الرمل ليقفز ويتكلم",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = Color(0xFF0369A1),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    // صف الحروف الثلاثة المنقوشة على الرمل
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        harakatItems.forEachIndexed { idx, item ->
                            val isExplored = item.id in exploredIds
                            SandCarvedHarakaMedallion(
                                item = item,
                                isActive = activeIndex == idx,
                                isExplored = isExplored,
                                modifier = Modifier.weight(1f),
                                onTap = {
                                    activeIndex = idx
                                    lastSpokenHint = "${item.name}: ${item.displayLetter} — ${item.hint}"
                                    engine.playTapPop()
                                    engine.speak(item.spokenText)
                                    if (item.id !in exploredIds) {
                                        exploredIds.add(item.id)
                                        if (exploredIds.size == 3 && !hasAwardedBeach) {
                                            hasAwardedBeach = true
                                            scope.launch {
                                                delay(700L)
                                                onBeachCompleted(baseLetter)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // زر استماع جماعي لجميع الحركات بالتتابع مع قفز متزامن
        PlayfulBouncyButton(
            onClick = {
                engine.playTapPop()
                scope.launch {
                    harakatItems.forEachIndexed { idx, item ->
                        activeIndex = idx
                        lastSpokenHint = "${item.name}: ${item.displayLetter} — ${item.hint}"
                        engine.speak(item.spokenText)
                        delay(850L)
                    }
                    activeIndex = -1
                }
            },
            backgroundColor = ReadingColors.SkyBlue,
            shadowColor = ReadingColors.SkyBlueShadow,
            cornerRadius = 22.dp,
            lipDepth = 5.dp,
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth(),
            testTagValue = "beach_listen_all_harakat_btn"
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayfulSpeakerIcon(
                    tint = Color.White,
                    isSpeaking = isSpeaking,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "استمع لحركات حرف ($baseLetter) بالترتيب",
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun SandCarvedHarakaMedallion(
    item: BeachHarakaItem,
    isActive: Boolean,
    isExplored: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val hopOffset = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val sandBurstProgress = remember { Animatable(0f) }
    var burstCount by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isActive) {
        if (isActive) {
            hopOffset.snapTo(0f)
            launch {
                hopOffset.animateTo(
                    targetValue = -18f,
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                )
                hopOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                glowAlpha.snapTo(1f)
                glowAlpha.animateTo(0f, tween(900))
            }
            launch {
                sandBurstProgress.snapTo(0f)
                sandBurstProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 166.dp)
            .graphicsLayer {
                translationY = hopOffset.value
                val scale = 1f + (-hopOffset.value / 160f)
                scaleX = scale
                scaleY = scale
            }
            .testTag("beach_haraka_${item.id}")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button
            ) {
                burstCount++
                scope.launch {
                    hopOffset.snapTo(0f)
                    launch {
                        hopOffset.animateTo(-20f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
                        hopOffset.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMediumLow))
                    }
                    launch {
                        glowAlpha.snapTo(1f)
                        glowAlpha.animateTo(0f, tween(950))
                    }
                    launch {
                        sandBurstProgress.snapTo(0f)
                        sandBurstProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                    }
                }
                onTap()
            },
        contentAlignment = Alignment.Center
    ) {
        // طبقات النقش على الرمل + توهج ذهبي + تطاير حبات الرمل
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.46f
            val r = (minOf(w, h) * 0.42f)

            // توهج ناعم عند القفز
            if (glowAlpha.value > 0.02f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            item.accentColor.copy(alpha = 0.45f * glowAlpha.value),
                            Color(0xFFFFF59D).copy(alpha = 0.25f * glowAlpha.value),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = r * 1.48f
                    ),
                    radius = r * 1.48f,
                    center = Offset(cx, cy)
                )
            }

            // حافة الرمل المرتفعة حول النقش
            drawCircle(
                color = Color(0xFFD9A05B).copy(alpha = 0.55f),
                radius = r + 5f,
                center = Offset(cx, cy + 4f)
            )
            // تجويف النقش الرملي الناعم
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE7BA7A), item.sandTint, Color(0xFFFFF3D1)),
                    startY = cy - r,
                    endY = cy + r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = if (isExplored || isActive) item.accentColor else Color(0xFFC98F49),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = if (isActive) 5f else 3.2f)
            )

            // حبات رمل متطايرة وبريق ناعم عند النقر
            val burst = sandBurstProgress.value
            if (burst in 0.02f..0.98f) {
                val pAlpha = 1f - burst
                for (i in 0 until 10) {
                    val angle = (i * 36.0 + burstCount * 17.0) * PI / 180.0
                    val dist = r * (0.85f + burst * 0.65f)
                    val px = cx + (cos(angle) * dist).toFloat()
                    val py = cy + (sin(angle) * dist).toFloat() - burst * 18f
                    drawCircle(
                        color = if (i % 2 == 0) Color(0xFFF59E0B).copy(alpha = pAlpha)
                        else item.accentColor.copy(alpha = pAlpha),
                        radius = (5.5f - burst * 3f).coerceAtLeast(1.8f),
                        center = Offset(px, py)
                    )
                }
            }
        }

        // محتوى الحرف المنقوش واسم الحركة
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Text(
                    text = item.displayLetter,
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 46.sp,
                    color = item.shadowColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                if (isExplored) {
                    PlayfulStarIcon(
                        filled = true,
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.TopEnd)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = item.accentColor,
                shadowElevation = 2.dp
            ) {
                Text(
                    text = item.name,
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun HarakatBeachBackdropCanvas(
    wavePhase: Float,
    sunSpin: Float,
    ballBob: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. سماء الشاطئ المشرقة
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFFFFBEB)),
                startY = 0f,
                endY = h * 0.45f
            ),
            size = Size(w, h * 0.48f)
        )

        // 2. شمس دافئة مشرقة بأشعة دوّارة في الزاوية
        val sunCenter = Offset(w * 0.14f, h * 0.15f)
        for (i in 0 until 10) {
            val angle = (sunSpin + i * 36f) * (PI / 180.0)
            val p1 = Offset(
                sunCenter.x + (cos(angle) * 26f).toFloat(),
                sunCenter.y + (sin(angle) * 26f).toFloat()
            )
            val p2 = Offset(
                sunCenter.x + (cos(angle) * 38f).toFloat(),
                sunCenter.y + (sin(angle) * 38f).toFloat()
            )
            drawLine(
                color = Color(0xFFFACC15),
                start = p1,
                end = p2,
                strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)),
                center = sunCenter,
                radius = 24f
            ),
            radius = 22f,
            center = sunCenter
        )

        // 3. موجة البحر الزرقاء المتمايلة بلطف في الزاوية اليمنى العليا والوسط
        val seaPath = Path().apply {
            moveTo(0f, h * 0.30f)
            val steps = 20
            for (i in 0..steps) {
                val x = w * (i.toFloat() / steps)
                val y = h * 0.28f + sin(wavePhase + i * 0.55f) * 8f
                lineTo(x, y)
            }
            lineTo(w, h * 0.50f)
            lineTo(0f, h * 0.50f)
            close()
        }
        drawPath(
            path = seaPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFF7DD3FC)),
                startY = h * 0.25f,
                endY = h * 0.48f
            )
        )

        // رغوة الموج البيضاء المتحركة
        val foamPath = Path().apply {
            moveTo(0f, h * 0.36f + sin(wavePhase) * 6f)
            for (i in 1..20) {
                val x = w * (i.toFloat() / 20f)
                val y = h * 0.36f + sin(wavePhase + i * 0.62f + 0.8f) * 7f
                lineTo(x, y)
            }
        }
        drawPath(
            path = foamPath,
            color = Color.White.copy(alpha = 0.82f),
            style = Stroke(width = 6f, cap = StrokeCap.Round)
        )

        // 4. كثبان الرمل الذهبية الدافئة
        val sandPath = Path().apply {
            moveTo(0f, h * 0.42f)
            quadraticTo(w * 0.30f, h * 0.36f, w * 0.58f, h * 0.41f)
            quadraticTo(w * 0.82f, h * 0.45f, w, h * 0.39f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = sandPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFDE68A), Color(0xFFFCD34D), Color(0xFFF5B942)),
                startY = h * 0.38f,
                endY = h
            )
        )

        // نقاط رمل ذهبية ناعمة
        val sandDots = listOf(
            Offset(w * 0.12f, h * 0.88f),
            Offset(w * 0.26f, h * 0.93f),
            Offset(w * 0.48f, h * 0.91f),
            Offset(w * 0.67f, h * 0.94f),
            Offset(w * 0.88f, h * 0.89f)
        )
        sandDots.forEach { dot ->
            drawCircle(color = Color(0xFFD97706).copy(alpha = 0.25f), radius = 4f, center = dot)
        }

        // 5. كرة الشاطئ الملونة في الزاوية السفلى اليسرى
        val ballCenter = Offset(w * 0.13f, h * 0.87f + ballBob)
        val ballR = 20f
        drawCircle(color = Color(0xFF000000).copy(alpha = 0.10f), radius = ballR * 0.85f, center = Offset(ballCenter.x, h * 0.94f))
        drawCircle(color = Color.White, radius = ballR, center = ballCenter)
        drawArc(
            color = ReadingColors.CoralOrange,
            startAngle = -30f,
            sweepAngle = 115f,
            useCenter = true,
            topLeft = Offset(ballCenter.x - ballR, ballCenter.y - ballR),
            size = Size(ballR * 2f, ballR * 2f)
        )
        drawArc(
            color = ReadingColors.SkyBlue,
            startAngle = 120f,
            sweepAngle = 115f,
            useCenter = true,
            topLeft = Offset(ballCenter.x - ballR, ballCenter.y - ballR),
            size = Size(ballR * 2f, ballR * 2f)
        )
        drawCircle(color = ReadingColors.SunYellow, radius = 5.5f, center = ballCenter)
        drawCircle(
            color = Color(0xFF1E293B).copy(alpha = 0.22f),
            radius = ballR,
            center = ballCenter,
            style = Stroke(width = 2f)
        )

        // 6. دلو رمل لطيف ومجرفة في الزاوية السفلى اليمنى
        val bucketX = w * 0.84f
        val bucketY = h * 0.84f
        val bucketPath = Path().apply {
            moveTo(bucketX - 18f, bucketY)
            lineTo(bucketX + 18f, bucketY)
            lineTo(bucketX + 13f, bucketY + 26f)
            lineTo(bucketX - 13f, bucketY + 26f)
            close()
        }
        drawPath(
            path = bucketPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFEC4899), Color(0xFFDB2777)),
                startY = bucketY,
                endY = bucketY + 26f
            )
        )
        drawRoundRect(
            color = Color(0xFFF472B6),
            topLeft = Offset(bucketX - 21f, bucketY - 5f),
            size = Size(42f, 8f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // مقبض الدلو
        drawArc(
            color = Color(0xFFFEF08A),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(bucketX - 16f, bucketY - 18f),
            size = Size(32f, 24f),
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )
        // صدفة بحرية صغيرة في المنتصف السفلي
        val shellX = w * 0.50f
        val shellY = h * 0.91f
        drawArc(
            color = Color(0xFFFFEDD5),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(shellX - 14f, shellY - 12f),
            size = Size(28f, 22f)
        )
        drawArc(
            color = Color(0xFFEA580C).copy(alpha = 0.45f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(shellX - 14f, shellY - 12f),
            size = Size(28f, 22f),
            style = Stroke(width = 2f)
        )
    }
}
