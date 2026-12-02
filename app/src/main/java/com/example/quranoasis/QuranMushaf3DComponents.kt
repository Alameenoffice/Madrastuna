package com.example.quranoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArabicFontLoader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * شارة رقم السورة داخل نجمة ثمانية إسلامية ذهبية ثلاثية الأبعاد مرسومة بـ Compose Canvas.
 */
@Composable
fun QuranEightPointNumberBadge3D(
    surahNumber: Int,
    isMastered: Boolean,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val arabicNumber = remember(surahNumber) { QuranSurahsCatalog.toArabicIndicDigits(surahNumber) }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "سورة رقم $surahNumber" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.5f
            val r = this.size.minDimension * 0.44f

            // هالة ضوئية خلف النجمة
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isMastered) Color(0xFFF5B731).copy(alpha = 0.34f)
                        else Color(0xFF10B981).copy(alpha = if (isDarkMode) 0.24f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.15f
                ),
                radius = r * 1.15f,
                center = Offset(cx, cy)
            )

            // مربعان متداخلان بزاوية 45 درجة لتشكيل النجمة الثمانية الإسلامية (Rub el Hizb)
            fun buildSquare(offsetDeg: Double): Path = Path().apply {
                for (i in 0 until 4) {
                    val angle = (i * 90.0 + offsetDeg) * (PI / 180.0)
                    val px = cx + cos(angle).toFloat() * r
                    val py = cy + sin(angle).toFloat() * r
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }

            val sqA = buildSquare(0.0)
            val sqB = buildSquare(45.0)
            val fillBrush = Brush.radialGradient(
                colors = if (isMastered) {
                    listOf(Color(0xFFFFFBEB), Color(0xFFF5B731), Color(0xFFD97706))
                } else if (isDarkMode) {
                    listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF92400E))
                } else {
                    listOf(Color(0xFFFEF08A), Color(0xFFF5B731), Color(0xFFB45309))
                },
                center = Offset(cx - r * 0.22f, cy - r * 0.22f),
                radius = r * 1.35f
            )

            drawPath(path = sqA, brush = fillBrush)
            drawPath(path = sqB, brush = fillBrush)
            drawPath(
                path = sqA,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
            )
            drawPath(
                path = sqB,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
            )

            // قلب داخلي زمردي أو كريمي يُبرز الرقم بوضوح عالٍ
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isMastered) {
                        listOf(Color(0xFF10B981), Color(0xFF065F46))
                    } else if (isDarkMode) {
                        listOf(Color(0xFF134E4A), Color(0xFF062C22))
                    } else {
                        listOf(Color(0xFFFFFDF6), Color(0xFFFEF3C7))
                    },
                    center = Offset(cx, cy),
                    radius = r * 0.64f
                ),
                radius = r * 0.60f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                radius = r * 0.60f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Text(
            text = arabicNumber,
            fontFamily = tajawal,
            fontSize = if (surahNumber >= 100) 12.sp else 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isMastered || isDarkMode) Color(0xFFFFFBEB) else Color(0xFF78350F)
        )
    }
}

/**
 * صفّ 3 نجوم ثلاثية الأبعاد تعكس مستوى إتقان الطالب للسورة (0 إلى 3 نجوم).
 */
@Composable
fun QuranStarRatingRow3D(
    stars: Int,
    maxStars: Int = 3,
    starSize: Dp = 19.dp,
    isDarkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.semantics { contentDescription = "مستوى الإتقان $stars من $maxStars نجوم" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..maxStars) {
            val earned = i <= stars
            Canvas(modifier = Modifier.size(starSize)) {
                val cx = this.size.width * 0.5f
                val cy = this.size.height * 0.5f
                val outerR = this.size.minDimension * 0.46f
                val innerR = outerR * 0.46f

                val path = Path()
                for (k in 0 until 10) {
                    val r = if (k % 2 == 0) outerR else innerR
                    val angle = (-90.0 + k * 36.0) * (PI / 180.0)
                    val px = cx + cos(angle).toFloat() * r
                    val py = cy + sin(angle).toFloat() * r
                    if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()

                if (earned) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.48f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = outerR * 1.2f
                        ),
                        radius = outerR * 1.2f,
                        center = Offset(cx, cy)
                    )
                    drawPath(
                        path = path,
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731), Color(0xFFD97706)),
                            center = Offset(cx - outerR * 0.25f, cy - outerR * 0.25f),
                            radius = outerR * 1.45f
                        )
                    )
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = 0.72f),
                        style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                    )
                } else {
                    drawPath(
                        path = path,
                        color = if (isDarkMode) Color(0xFF1F4B40) else Color(0xFFE7DFC9)
                    )
                    drawPath(
                        path = path,
                        color = if (isDarkMode) Color(0xFF3A7364) else Color(0xFFCBB994),
                        style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

/**
 * فاصل آية دائري ذهبي مزخرف مرسوم بـ Canvas يحمل الرقم العربي المشرقي (١، ٢، ٣...)
 * مع توهّج زمردي-ذهبي عند تفعيل الآية.
 */
@Composable
fun QuranAyahEndMedallion3D(
    ayahNumber: Int,
    isActive: Boolean,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val arabicDigit = remember(ayahNumber) { QuranSurahsCatalog.toArabicIndicDigits(ayahNumber) }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "الآية رقم $ayahNumber" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.5f
            val outerR = this.size.minDimension * 0.45f

            if (isActive) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF5B731).copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = outerR * 1.25f
                    ),
                    radius = outerR * 1.25f,
                    center = Offset(cx, cy)
                )
            }

            // بتلات زخرفية محيطة بفاصل الآية (8 أقواس لطيفة)
            val petalCount = 8
            val rosette = Path()
            for (i in 0 until petalCount) {
                val a1 = (i * 360.0 / petalCount) * (PI / 180.0)
                val aMid = ((i + 0.5) * 360.0 / petalCount) * (PI / 180.0)
                val px = cx + cos(a1).toFloat() * (outerR * 0.84f)
                val py = cy + sin(a1).toFloat() * (outerR * 0.84f)
                val cxCtrl = cx + cos(aMid).toFloat() * (outerR * 1.12f)
                val cyCtrl = cy + sin(aMid).toFloat() * (outerR * 1.12f)
                val a2 = ((i + 1) * 360.0 / petalCount) * (PI / 180.0)
                val nx = cx + cos(a2).toFloat() * (outerR * 0.84f)
                val ny = cy + sin(a2).toFloat() * (outerR * 0.84f)
                if (i == 0) rosette.moveTo(px, py)
                rosette.quadraticTo(cxCtrl, cyCtrl, nx, ny)
            }
            rosette.close()

            drawPath(
                path = rosette,
                brush = Brush.radialGradient(
                    colors = if (isActive) {
                        listOf(Color(0xFFFEF08A), Color(0xFFF5B731), Color(0xFFB45309))
                    } else if (isDarkMode) {
                        listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF78350F))
                    } else {
                        listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFB45309))
                    },
                    center = Offset(cx - outerR * 0.2f, cy - outerR * 0.2f),
                    radius = outerR * 1.3f
                )
            )

            // قرص داخلي لوضوح رقم الآية
            drawCircle(
                color = when {
                    isActive -> Color(0xFF065F46)
                    isDarkMode -> Color(0xFF0E2F27)
                    else -> Color(0xFFFFFDF5)
                },
                radius = outerR * 0.68f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFFF5B731).copy(alpha = 0.85f),
                radius = outerR * 0.68f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Text(
            text = arabicDigit,
            fontFamily = tajawal,
            fontSize = if (ayahNumber >= 10) 11.5.sp else 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = when {
                isActive -> Color(0xFFFFFBEB)
                isDarkMode -> Color(0xFFFDE68A)
                else -> Color(0xFF78350F)
            }
        )
    }
}

/**
 * إطار المصحف الذهبي المزدوج الرفيع مرسوم بالكامل بـ Compose Canvas مع زخارف زوايا رشيقة.
 */
@Composable
fun QuranMushafDoubleGoldBorderOverlay(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        val outerInset = 5.dp.toPx()
        val innerInset = 10.dp.toPx()
        val outerGold = if (isDarkMode) Color(0xFFF5B731).copy(alpha = 0.62f) else Color(0xFFD97706).copy(alpha = 0.65f)
        val innerGold = if (isDarkMode) Color(0xFFFDE68A).copy(alpha = 0.36f) else Color(0xFFF5B731).copy(alpha = 0.55f)

        // الإطار الذهبي الخارجي
        drawRoundRect(
            color = outerGold,
            topLeft = Offset(outerInset, outerInset),
            size = Size(w - outerInset * 2f, h - outerInset * 2f),
            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
        // الإطار الذهبي الداخلي الرفيع
        drawRoundRect(
            color = innerGold,
            topLeft = Offset(innerInset, innerInset),
            size = Size(w - innerInset * 2f, h - innerInset * 2f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = 0.9.dp.toPx())
        )

        // لمسات زخرفية ذهبية ناعمة في الزوايا الأربع
        val cornerDist = 17.dp.toPx()
        val cornerDotR = 2.6.dp.toPx()
        val corners = listOf(
            Offset(cornerDist, cornerDist),
            Offset(w - cornerDist, cornerDist),
            Offset(cornerDist, h - cornerDist),
            Offset(w - cornerDist, h - cornerDist)
        )
        corners.forEach { pt ->
            drawCircle(color = outerGold, radius = cornerDotR, center = pt)
            drawCircle(
                color = innerGold,
                radius = cornerDotR * 2.0f,
                center = pt,
                style = Stroke(width = 0.85.dp.toPx())
            )
        }
    }
}

/**
 * أيقونة عين 3D مرسومة بـ Canvas لميزة «اختبار الذاكرة السريع» (إخفاء/كشف نص الآيات).
 */
@Composable
fun QuranEyeToggle3DIcon(
    isHidden: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cy = h * 0.5f

        val eyeOutline = Path().apply {
            moveTo(w * 0.08f, cy)
            cubicTo(w * 0.28f, h * 0.16f, w * 0.72f, h * 0.16f, w * 0.92f, cy)
            cubicTo(w * 0.72f, h * 0.84f, w * 0.28f, h * 0.84f, w * 0.08f, cy)
            close()
        }
        drawPath(
            path = eyeOutline,
            color = tint,
            style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = tint,
            radius = w * 0.14f,
            center = Offset(w * 0.5f, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = w * 0.045f,
            center = Offset(w * 0.46f, cy - h * 0.04f)
        )
        if (isHidden) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.82f),
                end = Offset(w * 0.84f, h * 0.18f),
                strokeWidth = 2.3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

enum class QuranPlaybackIconType {
    PLAY,
    PAUSE,
    PREVIOUS,
    NEXT,
    REPEAT,
    QUIZ_PUZZLE,
    AUDIO_WAVE
}

/**
 * أيقونات تحكّم ثلاثية الأبعاد مرسومة بـ Compose Canvas (بديلة تماماً لـ Icons.Default.*).
 */
@Composable
fun QuranPlayback3DIcon(
    type: QuranPlaybackIconType,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = 2.3.dp.toPx()

        when (type) {
            QuranPlaybackIconType.PLAY -> {
                val tri = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.82f)
                    close()
                }
                drawPath(path = tri, color = tint)
                drawPath(
                    path = tri,
                    color = tint,
                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            QuranPlaybackIconType.PAUSE -> {
                val barW = w * 0.20f
                val barH = h * 0.62f
                val topY = h * 0.19f
                val rad = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.22f, topY),
                    size = Size(barW, barH),
                    cornerRadius = rad
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.58f, topY),
                    size = Size(barW, barH),
                    cornerRadius = rad
                )
            }

            QuranPlaybackIconType.PREVIOUS -> {
                // في RTL: السابق يشير لليمين (نحو بداية السورة)
                val barX = w * 0.72f
                drawLine(
                    color = tint,
                    start = Offset(barX, h * 0.24f),
                    end = Offset(barX, h * 0.76f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                val tri = Path().apply {
                    moveTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.22f, h * 0.22f)
                    lineTo(w * 0.22f, h * 0.78f)
                    close()
                }
                drawPath(path = tri, color = tint)
            }

            QuranPlaybackIconType.NEXT -> {
                // في RTL: التالي يشير لليسار (نحو الآية التالية)
                val barX = w * 0.28f
                drawLine(
                    color = tint,
                    start = Offset(barX, h * 0.24f),
                    end = Offset(barX, h * 0.76f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                val tri = Path().apply {
                    moveTo(w * 0.38f, h * 0.50f)
                    lineTo(w * 0.78f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.78f)
                    close()
                }
                drawPath(path = tri, color = tint)
            }

            QuranPlaybackIconType.REPEAT -> {
                val loop = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    cubicTo(w * 0.22f, h * 0.22f, w * 0.45f, h * 0.18f, w * 0.74f, h * 0.24f)
                }
                drawPath(path = loop, color = tint, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                val headTop = Path().apply {
                    moveTo(w * 0.64f, h * 0.12f)
                    lineTo(w * 0.80f, h * 0.25f)
                    lineTo(w * 0.63f, h * 0.36f)
                }
                drawPath(
                    path = headTop,
                    color = tint,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val loopBottom = Path().apply {
                    moveTo(w * 0.78f, h * 0.56f)
                    cubicTo(w * 0.78f, h * 0.78f, w * 0.55f, h * 0.82f, w * 0.26f, h * 0.76f)
                }
                drawPath(path = loopBottom, color = tint, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                val headBot = Path().apply {
                    moveTo(w * 0.36f, h * 0.64f)
                    lineTo(w * 0.20f, h * 0.75f)
                    lineTo(w * 0.37f, h * 0.88f)
                }
                drawPath(
                    path = headBot,
                    color = tint,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            QuranPlaybackIconType.QUIZ_PUZZLE -> {
                // درع نجمي صغير يرمز لاختبار الحفظ والتفوّق
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    lineTo(w * 0.84f, h * 0.24f)
                    lineTo(w * 0.78f, h * 0.62f)
                    quadraticTo(w * 0.66f, h * 0.82f, w * 0.50f, h * 0.90f)
                    quadraticTo(w * 0.34f, h * 0.82f, w * 0.22f, h * 0.62f)
                    lineTo(w * 0.16f, h * 0.24f)
                    close()
                }
                drawPath(
                    path = shield,
                    color = tint.copy(alpha = 0.20f)
                )
                drawPath(
                    path = shield,
                    color = tint,
                    style = Stroke(width = 2.0.dp.toPx(), join = StrokeJoin.Round)
                )
                val check = Path().apply {
                    moveTo(w * 0.34f, h * 0.52f)
                    lineTo(w * 0.46f, h * 0.64f)
                    lineTo(w * 0.68f, h * 0.38f)
                }
                drawPath(
                    path = check,
                    color = tint,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            QuranPlaybackIconType.AUDIO_WAVE -> {
                val barYs = listOf(0.32f, 0.16f, 0.26f, 0.12f, 0.34f)
                barYs.forEachIndexed { idx, topFrac ->
                    val x = w * (0.16f + idx * 0.17f)
                    drawLine(
                        color = tint,
                        start = Offset(x, h * topFrac),
                        end = Offset(x, h * (1f - topFrac)),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private data class QuranConfettiPiece(
    val startXFrac: Float,
    val startYFrac: Float,
    val speedY: Float,
    val driftX: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val initialPhase: Float,
    val color: Color,
    val isStar: Boolean
)

/**
 * قصاصات احتفالية ذهبية وزمردية ناعمة تعتمد على withFrameNanos لشاشة تهنئة إتمام السورة.
 */
@Composable
fun QuranCelebrationConfettiCanvas(
    modifier: Modifier = Modifier
) {
    val pieces = remember {
        val rng = Random(2026)
        val palette = listOf(
            Color(0xFFF5B731),
            Color(0xFFFDE68A),
            Color(0xFF10B981),
            Color(0xFF2DD4BF),
            Color(0xFFD97706),
            Color(0xFFFFFBEB)
        )
        List(34) { idx ->
            QuranConfettiPiece(
                startXFrac = rng.nextFloat(),
                startYFrac = -rng.nextFloat() * 0.65f,
                speedY = 0.18f + rng.nextFloat() * 0.22f,
                driftX = (rng.nextFloat() - 0.5f) * 0.08f,
                sizeDp = 6f + rng.nextFloat() * 7f,
                rotationSpeed = (if (idx % 2 == 0) 1f else -1f) * (60f + rng.nextFloat() * 110f),
                initialPhase = rng.nextFloat() * 6.28f,
                color = palette[idx % palette.size],
                isStar = idx % 3 != 0
            )
        }
    }

    var elapsedSec by remember { mutableLongStateOf(0L) }
    var elapsedFloat by remember { mutableLongStateOf(0L) }
    val timePulse = rememberInfiniteTransition(label = "quran_confetti_shimmer")
    val shimmer by timePulse.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "confetti_shimmer"
    )

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frame ->
                elapsedFloat = (frame - startNanos) / 1_000_000L
                elapsedSec = elapsedFloat / 1000L
            }
        }
    }

    Canvas(modifier = modifier) {
        val t = elapsedFloat / 1000f
        val w = this.size.width
        val h = this.size.height
        if (w <= 0f || h <= 0f) return@Canvas

        pieces.forEach { p ->
            val rawY = (p.startYFrac + t * p.speedY) % 1.25f
            val y = (rawY - 0.12f) * h
            val x = ((p.startXFrac + sin((t * 2.2f + p.initialPhase).toDouble()).toFloat() * 0.035f + t * p.driftX)
                .mod(1f)) * w
            val sz = p.sizeDp.dp.toPx()
            val rot = t * p.rotationSpeed

            rotate(degrees = rot, pivot = Offset(x, y)) {
                if (p.isStar) {
                    val star = Path()
                    val outer = sz * 0.65f
                    val inner = outer * 0.45f
                    for (k in 0 until 10) {
                        val r = if (k % 2 == 0) outer else inner
                        val ang = (-90.0 + k * 36.0) * (PI / 180.0)
                        val px = x + cos(ang).toFloat() * r
                        val py = y + sin(ang).toFloat() * r
                        if (k == 0) star.moveTo(px, py) else star.lineTo(px, py)
                    }
                    star.close()
                    drawPath(star, color = p.color.copy(alpha = 0.90f * shimmer))
                } else {
                    val diamond = Path().apply {
                        moveTo(x, y - sz * 0.55f)
                        lineTo(x + sz * 0.42f, y)
                        lineTo(x, y + sz * 0.55f)
                        lineTo(x - sz * 0.42f, y)
                        close()
                    }
                    drawPath(diamond, color = p.color.copy(alpha = 0.85f))
                }
            }
        }
    }
}
