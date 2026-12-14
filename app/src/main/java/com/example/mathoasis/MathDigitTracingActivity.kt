package com.example.mathoasis

import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure as AndroidPathMeasure
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.min

/**
 * مولّد المسارات المنحنية الناعمة (cubicTo + PathMeasure) للأرقام العربية الشرقية (٠ إلى ٩):
 * - خالٍ تماماً من المضلّعات والخطوط المكسّرة.
 * - يحوّل كل مسار عبر PathMeasure إلى 64 نقطة ناعمة لحركة النجمة الذهبية وفحص الرسم المرن للطفل.
 */
private object MathDigitStrokeGuide {
    private const val SAMPLE_COUNT = 64

    fun buildAndroidPath(digit: Int, boardW: Float, boardH: Float): AndroidPath {
        val g = min(boardW, boardH) * 0.76f
        val ox = (boardW - g) * 0.5f
        val oy = (boardH - g) * 0.5f
        fun px(nx: Float) = ox + nx * g
        fun py(ny: Float) = oy + ny * g

        return AndroidPath().apply {
            when (digit.coerceIn(0, 9)) {
                0 -> {
                    // حلقة إرشادية دائرية ناعمة بـ 4 منحنيات cubicTo متمركزة فوق دائرة الصفر
                    val cx = boardW * 0.50f
                    val cy = boardH * 0.50f
                    val rad = (min(boardW, boardH) * 0.085f).coerceAtLeast(18f)
                    val k = rad * 0.55228f
                    moveTo(cx, cy - rad)
                    cubicTo(cx + k, cy - rad, cx + rad, cy - k, cx + rad, cy)
                    cubicTo(cx + rad, cy + k, cx + k, cy + rad, cx, cy + rad)
                    cubicTo(cx - k, cy + rad, cx - rad, cy + k, cx - rad, cy)
                    cubicTo(cx - rad, cy - k, cx - k, cy - rad, cx, cy - rad)
                }
                1 -> {
                    // خط عمودي ناعم ومتوازن تماماً في منتصف اللوحة
                    moveTo(px(0.50f), py(0.14f))
                    cubicTo(px(0.50f), py(0.38f), px(0.50f), py(0.62f), px(0.50f), py(0.86f))
                }
                2 -> {
                    // انحناءة علوية ناعمة من اليمين لليسار ثم نزول عمودي مستقيم للأسفل
                    moveTo(px(0.68f), py(0.18f))
                    cubicTo(px(0.64f), py(0.35f), px(0.44f), py(0.36f), px(0.38f), py(0.20f))
                    cubicTo(px(0.38f), py(0.42f), px(0.38f), py(0.64f), px(0.38f), py(0.86f))
                }
                3 -> {
                    // قوسان علويان ناعمان متسعان وواضحان بـ cubicTo ثم نزول عمودي مستقيم للأسفل
                    moveTo(px(0.80f), py(0.19f))
                    cubicTo(px(0.76f), py(0.37f), px(0.59f), py(0.37f), px(0.55f), py(0.20f))
                    cubicTo(px(0.51f), py(0.37f), px(0.34f), py(0.37f), px(0.30f), py(0.20f))
                    cubicTo(px(0.30f), py(0.42f), px(0.30f), py(0.64f), px(0.30f), py(0.86f))
                }
                4 -> {
                    // قوسان ناعمان متتاليان مفتوحان نحو اليمين بـ cubicTo متوازنان عمودياً
                    moveTo(px(0.67f), py(0.15f))
                    cubicTo(px(0.28f), py(0.18f), px(0.28f), py(0.48f), px(0.64f), py(0.49f))
                    cubicTo(px(0.26f), py(0.52f), px(0.26f), py(0.83f), px(0.68f), py(0.85f))
                }
                5 -> {
                    // شكل بيضاوي مغلق ناعم تماماً بـ 4 منحنيات cubicTo بفتحة وسطى واضحة
                    val cx = px(0.50f)
                    val cy = py(0.50f)
                    val rx = g * 0.28f
                    val ry = g * 0.34f
                    val kx = rx * 0.55228f
                    val ky = ry * 0.55228f
                    moveTo(cx, cy - ry)
                    cubicTo(cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy)
                    cubicTo(cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry)
                    cubicTo(cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy)
                    cubicTo(cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry)
                }
                6 -> {
                    // خط علوي ناعم من اليسار لليمين ينعطف بانسيابية للأسفل
                    moveTo(px(0.28f), py(0.20f))
                    cubicTo(px(0.44f), py(0.19f), px(0.64f), py(0.18f), px(0.66f), py(0.30f))
                    cubicTo(px(0.66f), py(0.48f), px(0.66f), py(0.68f), px(0.66f), py(0.86f))
                }
                7 -> {
                    // ضلعان مائلان ناعمان يلتقيان بزاوية مستديرة لطيفة في الأسفل
                    moveTo(px(0.22f), py(0.16f))
                    cubicTo(px(0.32f), py(0.44f), px(0.42f), py(0.82f), px(0.50f), py(0.84f))
                    cubicTo(px(0.58f), py(0.82f), px(0.68f), py(0.44f), px(0.78f), py(0.16f))
                }
                8 -> {
                    // ضلعان مائلان ناعمان يلتقيان بقمة مستديرة لطيفة في الأعلى
                    moveTo(px(0.22f), py(0.84f))
                    cubicTo(px(0.32f), py(0.56f), px(0.42f), py(0.18f), px(0.50f), py(0.16f))
                    cubicTo(px(0.58f), py(0.18f), px(0.68f), py(0.56f), px(0.78f), py(0.84f))
                }
                else -> {
                    // ٩: حلقة علوية دائرية ناعمة وواضحة بـ cubicTo تتصل بساق نازلة بانحناء لطيف للأسفل
                    val lcx = px(0.48f)
                    val lcy = py(0.33f)
                    val lr = g * 0.18f
                    val lk = lr * 0.55228f
                    moveTo(lcx + lr, lcy)
                    cubicTo(lcx + lr, lcy - lk, lcx + lk, lcy - lr, lcx, lcy - lr)
                    cubicTo(lcx - lk, lcy - lr, lcx - lr, lcy - lk, lcx - lr, lcy)
                    cubicTo(lcx - lr, lcy + lk, lcx - lk, lcy + lr, lcx, lcy + lr)
                    cubicTo(lcx + lk, lcy + lr, lcx + lr, lcy + lk, lcx + lr, lcy)
                    cubicTo(px(0.66f), py(0.53f), px(0.63f), py(0.71f), px(0.56f), py(0.86f))
                }
            }
        }
    }

    fun samplePoints(androidPath: AndroidPath): List<Offset> {
        val measure = AndroidPathMeasure(androidPath, false)
        val totalLen = measure.length
        if (totalLen <= 1f) return emptyList()
        val pos = FloatArray(2)
        val out = ArrayList<Offset>(SAMPLE_COUNT)
        for (i in 0 until SAMPLE_COUNT) {
            val d = (i.toFloat() / (SAMPLE_COUNT - 1).toFloat()) * totalLen
            measure.getPosTan(d, pos, null)
            out.add(Offset(pos[0], pos[1]))
        }
        return out
    }

    fun evaluateTracing(
        digit: Int,
        boardW: Float,
        boardH: Float,
        guidePoints: List<Offset>,
        userPoints: List<Offset>
    ): Boolean {
        if (userPoints.isEmpty() || boardW <= 0f || boardH <= 0f) return false
        val minDim = min(boardW, boardH)
        if (digit == 0) {
            val center = Offset(boardW * 0.5f, boardH * 0.5f)
            val nearCenter = userPoints.count {
                hypot((it.x - center.x).toDouble(), (it.y - center.y).toDouble()) <= minDim * 0.28
            }
            return nearCenter >= 1
        }
        if (guidePoints.isEmpty() || userPoints.size < 8) return false

        val coverTolerance = minDim * 0.20f
        val strayTolerance = minDim * 0.27f

        var covered = 0
        for (gp in guidePoints) {
            val hit = userPoints.any { up ->
                hypot((up.x - gp.x).toDouble(), (up.y - gp.y).toDouble()) <= coverTolerance
            }
            if (hit) covered++
        }
        val coverageRatio = covered.toFloat() / guidePoints.size.toFloat()

        var inBounds = 0
        for (up in userPoints) {
            val near = guidePoints.any { gp ->
                hypot((up.x - gp.x).toDouble(), (up.y - gp.y).toDouble()) <= strayTolerance
            }
            if (near) inBounds++
        }
        val cleanlinessRatio = inBounds.toFloat() / userPoints.size.toFloat()

        return coverageRatio >= 0.48f && cleanlinessRatio >= 0.42f
    }
}

private data class DigitInkStroke(
    val points: List<Offset>
)

@Composable
internal fun MathDigitTracingActivity(
    engine: MathOasisAudioAndProgressEngine,
    sfxPlayer: MathSfxPlayer,
    onCelebrateConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    val persistedProgress by engine.progress.collectAsState()
    val masteredDigits = persistedProgress.masteredDigits
    var selectedDigit by remember { mutableIntStateOf(1) }
    val strokes = remember { mutableStateListOf<DigitInkStroke>() }
    var currentStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var boardSize by remember { mutableStateOf(IntSize.Zero) }
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showNextButton by remember { mutableStateOf(false) }

    val labeebBounce = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // النجمة الذهبية المتحركة بسلاسة على طول مسار الرقم
    val infinite = rememberInfiniteTransition(label = "math_digit_star_guide")
    val starProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "digit_star_progress"
    )

    val digitPathAndSamples = remember(selectedDigit, boardSize) {
        if (boardSize.width <= 0 || boardSize.height <= 0) {
            null
        } else {
            val ap = MathDigitStrokeGuide.buildAndroidPath(
                digit = selectedDigit,
                boardW = boardSize.width.toFloat(),
                boardH = boardSize.height.toFloat()
            )
            val samples = MathDigitStrokeGuide.samplePoints(ap)
            Pair(ap.asComposePath(), samples)
        }
    }

    LaunchedEffect(selectedDigit) {
        strokes.clear()
        currentStrokePoints = emptyList()
        feedbackBanner = null
        showNextButton = false
        engine.speakNumber(selectedDigit)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1) شريط الأرقام الأفقي (٠ - ٩) بخط تجوال العريض مع علامة إنجاز على كل رقم متقن
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (d in 0..9) {
                val isSelected = d == selectedDigit
                val isMastered = masteredDigits.contains(d)
                val bgColor = when {
                    isSelected -> Color(0xFF0EA5E9)
                    isMastered -> Color(0xFF10B981)
                    else -> Color.White
                }
                val shadowColor = when {
                    isSelected -> Color(0xFF0369A1)
                    isMastered -> Color(0xFF047857)
                    else -> Color(0xFFCBD5E1)
                }
                val textColor = if (isSelected || isMastered) Color.White else MathWorldPalette.InkDark

                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 52.dp)
                        .testTag("math_digit_chip_$d")
                ) {
                    MathPlayful3DButton(
                        onClick = {
                            engine.stopAllOasisAudio()
                            selectedDigit = d
                        },
                        fillColor = bgColor,
                        shadowColor = shadowColor,
                        cornerRadius = 15.dp,
                        lipDepth = 4.dp,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = d.toArabicIndicDigits(),
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = textColor
                        )
                    }
                    if (isMastered) {
                        Surface(
                            shape = CircleShape,
                            color = MathWorldPalette.SunYellow,
                            border = BorderStroke(1.2.dp, Color.White),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "مُتقَن",
                                    tint = MathWorldPalette.InkDark,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2) بطاقة التوجيه والعدّ البصري مع «لَبيب»
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
            border = BorderStroke(1.8.dp, Color(0xFFBAE6FD)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeebMascot(
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer { translationY = labeebBounce.value },
                    enableBreathing = true
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "الرقم ${selectedDigit.toArabicIndicDigits()} • ${MathOasisSpokenCatalog.spokenForSingleDigit(selectedDigit)}",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = MathWorldPalette.InkDark
                        )
                    }
                    // صف العدّ البصري المرسوم بـ Canvas لربط الرقم بمعناه الكمي
                    VisualDigitCountRow(
                        digit = selectedDigit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )
                }
            }
        }

        // 3) لوحة الكتابة الذكية (طبقة الظل بخط تجوال الحقيقي + مسار cubicTo المتقطع + النجمة الذهبية + حبر فيروزي)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFFFFDF7),
            shadowElevation = 6.dp,
            border = BorderStroke(3.dp, Color(0xFF38BDF8)),
            modifier = Modifier
                .fillMaxWidth()
                .height(288.dp)
                .testTag("math_digit_tracing_board")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26.dp))
                    .onSizeChanged { boardSize = it }
                    .pointerInput(selectedDigit) {
                        detectTapGestures { tapOffset ->
                            strokes.add(DigitInkStroke(listOf(tapOffset)))
                            feedbackBanner = null
                        }
                    }
                    .pointerInput(selectedDigit) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                feedbackBanner = null
                                currentStrokePoints = listOf(startOffset)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                currentStrokePoints = currentStrokePoints + change.position
                            },
                            onDragEnd = {
                                if (currentStrokePoints.isNotEmpty()) {
                                    strokes.add(DigitInkStroke(currentStrokePoints))
                                    currentStrokePoints = emptyList()
                                }
                            },
                            onDragCancel = {
                                if (currentStrokePoints.isNotEmpty()) {
                                    strokes.add(DigitInkStroke(currentStrokePoints))
                                    currentStrokePoints = emptyList()
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val minDim = min(w, h)

                    // خطوط دفتر لطيفة جداً في الخلفية
                    drawLine(
                        color = Color(0xFFCBD5E1).copy(alpha = 0.35f),
                        start = Offset(w * 0.08f, h * 0.50f),
                        end = Offset(w * 0.92f, h * 0.50f),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                    drawLine(
                        color = Color(0xFF93C5FD).copy(alpha = 0.35f),
                        start = Offset(w * 0.08f, h * 0.85f),
                        end = Offset(w * 0.92f, h * 0.85f),
                        strokeWidth = 2.5f
                    )

                    // 3 طبقات متطابقة هندسياً 100% من مسار الـ Path الواحد (بدون أي drawText مزدوج)
                    val digitBodyColor = Color(0xFFE2EDF3)
                    val digitOuterBorderColor = Color(0xFFCBDCE6)
                    val guideDashColor = Color(0xFF7DD3FC)

                    if (selectedDigit == 0) {
                        // الرقم ٠: دائرة ممتلئة ناعمة في المنتصف (نصف قطر ~26.dp) مع حلقة إرشادية متقطّعة رفيعة ونجمة ذهبية صغيرة فوقها
                        val center = Offset(w * 0.50f, h * 0.50f)
                        val dotRadius = 26.dp.toPx()
                        val guideRingRadius = 17.dp.toPx()

                        // الطبقة 1: جسم الرقم الدائري الممتلئ مع حدّ خارجي خفيف
                        drawCircle(
                            color = digitOuterBorderColor,
                            radius = dotRadius + 1.8.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = digitBodyColor,
                            radius = dotRadius,
                            center = center
                        )

                        // الطبقة 2: حلقة إرشادية متقطّعة رفيعة داخل دائرة الصفر تماماً
                        drawCircle(
                            color = guideDashColor,
                            radius = guideRingRadius,
                            center = center,
                            style = Stroke(
                                width = 3.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(6.dp.toPx(), 6.dp.toPx()),
                                    0f
                                )
                            )
                        )

                        // الطبقة 3: نجمة ذهبية صغيرة فوق دائرة الصفر
                        val starCenter = Offset(center.x, center.y - dotRadius - 12.dp.toPx())
                        val starOuter = 10.5.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFEF08A).copy(alpha = 0.78f),
                                    Color(0xFFFACC15).copy(alpha = 0.25f),
                                    Color.Transparent
                                ),
                                center = starCenter,
                                radius = starOuter * 1.85f
                            ),
                            radius = starOuter * 1.85f,
                            center = starCenter
                        )
                        drawMathFivePointStar(
                            center = starCenter,
                            outerRadius = starOuter,
                            innerRadius = starOuter * 0.47f,
                            filled = true
                        )
                    } else {
                        val guideData = digitPathAndSamples
                        if (guideData != null) {
                            val (composeGuidePath, samplePts) = guideData
                            val bodyStrokePx = 36.dp.toPx()
                            val borderStrokePx = 39.dp.toPx()
                            val dashStrokePx = 3.5.dp.toPx()

                            // الطبقة 1: جسم الرقم العريض (36.dp) كطريق ناعم بلون رمادي-سماوي (#E2EDF3) مع حدّ خارجي خفيف جداً
                            drawPath(
                                path = composeGuidePath,
                                color = digitOuterBorderColor,
                                style = Stroke(
                                    width = borderStrokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawPath(
                                path = composeGuidePath,
                                color = digitBodyColor,
                                style = Stroke(
                                    width = bodyStrokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // الطبقة 2: الخط الإرشادي المتقطّع الرفيع (3.5.dp، #7DD3FC) في منتصف نفس الـ Path تماماً
                            drawPath(
                                path = composeGuidePath,
                                color = guideDashColor,
                                style = Stroke(
                                    width = dashStrokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(9.dp.toPx(), 9.dp.toPx()),
                                        0f
                                    )
                                )
                            )

                            // الطبقة 3 (أ): نقطة البداية الخضراء والنجمة الذهبية المتحركة بدقة من أول نقطة حتى آخر نقطة على نفس الـ Path
                            if (samplePts.size >= 2) {
                                val startPt = samplePts.first()
                                drawCircle(
                                    color = Color(0xFF10B981).copy(alpha = 0.26f),
                                    radius = 12.dp.toPx(),
                                    center = startPt
                                )
                                drawCircle(
                                    color = Color(0xFF10B981),
                                    radius = 6.5.dp.toPx(),
                                    center = startPt
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.6.dp.toPx(),
                                    center = startPt
                                )

                                // استيفاء سلس للنجمة من نقطة البداية (0f) إلى نقطة النهاية (1f) بالضبط
                                val exactPos = starProgress.coerceIn(0f, 1f) * (samplePts.size - 1)
                                val idx0 = exactPos.toInt().coerceIn(0, samplePts.lastIndex)
                                val idx1 = (idx0 + 1).coerceIn(0, samplePts.lastIndex)
                                val frac = exactPos - idx0
                                val p0 = samplePts[idx0]
                                val p1 = samplePts[idx1]
                                val starPt = Offset(
                                    x = p0.x + (p1.x - p0.x) * frac,
                                    y = p0.y + (p1.y - p0.y) * frac
                                )
                                val starOuter = 13.dp.toPx()
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFEF08A).copy(alpha = 0.78f),
                                            Color(0xFFFACC15).copy(alpha = 0.28f),
                                            Color.Transparent
                                        ),
                                        center = starPt,
                                        radius = starOuter * 1.85f
                                    ),
                                    radius = starOuter * 1.85f,
                                    center = starPt
                                )
                                drawMathFivePointStar(
                                    center = starPt,
                                    outerRadius = starOuter,
                                    innerRadius = starOuter * 0.47f,
                                    filled = true
                                )
                            }
                        }
                    }

                    // الطبقة 3 (ب): حبر إصبع الطفل الفيروزي بسماكة متناسقة (22.dp) تملأ جسم الرقم بأناقة
                    val inkWidth = 22.dp.toPx()
                    val allStrokes = if (currentStrokePoints.isNotEmpty()) {
                        strokes + DigitInkStroke(currentStrokePoints)
                    } else {
                        strokes
                    }
                    allStrokes.forEach { stroke ->
                        drawSmoothTurquoiseInk(stroke.points, inkWidth)
                    }
                }
            }
        }

        // شريط تشجيع لطيف من «لَبيب» مع زر اختياري للانتقال للرقم التالي
        AnimatedVisibility(
            visible = feedbackBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            val (passed, msg) = feedbackBanner ?: return@AnimatedVisibility
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (passed) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                border = BorderStroke(1.6.dp, if (passed) Color(0xFF34D399) else Color(0xFFFBBF24)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (passed) Color(0xFF065F46) else Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                    if (showNextButton && selectedDigit < 9) {
                        Spacer(modifier = Modifier.width(8.dp))
                        MathPlayful3DButton(
                            onClick = {
                                engine.stopAllOasisAudio()
                                selectedDigit = (selectedDigit + 1).coerceAtMost(9)
                            },
                            fillColor = Color(0xFF0EA5E9),
                            shadowColor = Color(0xFF0369A1),
                            cornerRadius = 14.dp,
                            lipDepth = 3.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            testTagValue = "math_digit_next_btn"
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "الرقم التالي",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "الرقم التالي",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4) الأزرار الثلاثة السفلية ثلاثية الأبعاد: اسمع | مسح | أنهيت الكتابة
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MathPlayful3DButton(
                onClick = {
                    engine.speakSequence(
                        MathOasisSpokenCatalog.spokenForSingleDigit(selectedDigit),
                        MathOasisSpokenCatalog.INSTR_WRITE_DIGIT
                    )
                },
                fillColor = Color(0xFF0EA5E9),
                shadowColor = Color(0xFF0369A1),
                cornerRadius = 18.dp,
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
                testTagValue = "math_digit_listen_btn",
                modifier = Modifier.weight(0.95f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Math3DSpeakerWaveIcon(
                        active = true,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "اسمع",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }

            MathPlayful3DButton(
                onClick = {
                    strokes.clear()
                    currentStrokePoints = emptyList()
                    feedbackBanner = null
                    showNextButton = false
                    engine.playTapPop()
                },
                fillColor = Color(0xFFF59E0B),
                shadowColor = Color(0xFFB45309),
                cornerRadius = 18.dp,
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
                testTagValue = "math_digit_clear_btn",
                modifier = Modifier.weight(0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Math3DClearRefreshIcon(
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "مسح",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }

            MathPlayful3DButton(
                onClick = checkClick@{
                    if (showNextButton) return@checkClick
                    val userPts = strokes.flatMap { it.points } + currentStrokePoints
                    val samples = digitPathAndSamples?.second.orEmpty()
                    val ok = MathDigitStrokeGuide.evaluateTracing(
                        digit = selectedDigit,
                        boardW = boardSize.width.toFloat(),
                        boardH = boardSize.height.toFloat(),
                        guidePoints = samples,
                        userPoints = userPts
                    )
                    if (ok) {
                        engine.recordMasteredDigit(selectedDigit)
                        engine.recordGameStarWin(MathGameId.WRITE_DIGIT, earnedStars = 1)
                        sfxPlayer.playWin()
                        engine.playEncouragement(true)
                        feedbackBanner = Pair(true, "أحسنت يا بطل! كتبت الرقم ${selectedDigit.toArabicIndicDigits()} ببراعة")
                        showNextButton = true
                        onCelebrateConfetti()
                        scope.launch {
                            labeebBounce.animateTo(-16f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                            labeebBounce.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                        }
                    } else {
                        sfxPlayer.playTry()
                        engine.speak(MathOasisSpokenCatalog.TRY_AGAIN_HERO)
                        feedbackBanner = Pair(false, "حاول مرة أخرى يا بطل! تتبّع النجمة الذهبية بهدوء")
                        showNextButton = false
                    }
                },
                fillColor = Color(0xFF10B981),
                shadowColor = Color(0xFF047857),
                cornerRadius = 18.dp,
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
                testTagValue = "math_digit_done_btn",
                modifier = Modifier.weight(1.35f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Math3DCheckBadgeIcon(
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "أنهيت الكتابة",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

private fun DrawScope.drawSmoothTurquoiseInk(points: List<Offset>, strokeWidthPx: Float) {
    if (points.isEmpty()) return
    val inkBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF0D9488), Color(0xFF14B8A6), Color(0xFF0EA5E9))
    )
    if (points.size == 1) {
        drawCircle(brush = inkBrush, radius = strokeWidthPx * 0.52f, center = points.first())
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = strokeWidthPx * 0.18f,
            center = Offset(points.first().x - strokeWidthPx * 0.14f, points.first().y - strokeWidthPx * 0.14f)
        )
        return
    }
    val smoothPath = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            quadraticTo(prev.x, prev.y, (prev.x + curr.x) * 0.5f, (prev.y + curr.y) * 0.5f)
        }
        lineTo(points.last().x, points.last().y)
    }
    drawPath(
        path = smoothPath,
        brush = inkBrush,
        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = smoothPath,
        color = Color.White.copy(alpha = 0.25f),
        style = Stroke(width = strokeWidthPx * 0.28f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * صف العدّ البصري أسفل اسم الرقم (نجوم ذهبية وتفاحات لطيفة للـ ١..٩، أو سلة فارغة للرقم ٠).
 */
@Composable
private fun VisualDigitCountRow(
    digit: Int,
    modifier: Modifier = Modifier
) {
    if (digit == 0) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val w = size.width
                val h = size.height
                val basket = Path().apply {
                    moveTo(w * 0.14f, h * 0.42f)
                    lineTo(w * 0.86f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.88f)
                    lineTo(w * 0.24f, h * 0.88f)
                    close()
                }
                drawPath(basket, color = Color(0xFFD99B52))
                drawPath(basket, color = Color(0xFF92400E), style = Stroke(width = 2.2f, join = StrokeJoin.Round))
                drawRoundRect(
                    color = Color(0xFFB45309),
                    topLeft = Offset(w * 0.10f, h * 0.34f),
                    size = Size(w * 0.80f, h * 0.14f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            Text(
                text = "سلة فارغة (لا يوجد عناصر)",
                fontFamily = MathTajawalFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                color = MathWorldPalette.InkSoft,
                textAlign = TextAlign.Start
            )
        }
    } else {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val slotW = min(w / 9.4f, h * 1.05f)
            val totalRowW = slotW * digit
            val startX = w - totalRowW + slotW * 0.5f // محاذاة يمينية طبيعية للعرض العربي RTL
            val cy = h * 0.50f
            val itemR = min(slotW, h) * 0.40f

            for (i in 0 until digit) {
                val cx = startX + i * slotW
                if (digit % 2 == 1) {
                    // نجمة ذهبية لطيفة
                    drawMathFivePointStar(
                        center = Offset(cx, cy),
                        outerRadius = itemR * 1.05f,
                        innerRadius = itemR * 0.48f,
                        filled = true
                    )
                } else {
                    // تفاحة حمراء لامعة لطيفة مع ورقة خضراء صغيرة
                    drawCircle(
                        color = Color(0xFFEF4444),
                        radius = itemR * 0.88f,
                        center = Offset(cx, cy + itemR * 0.12f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = itemR * 0.24f,
                        center = Offset(cx - itemR * 0.26f, cy - itemR * 0.14f)
                    )
                    drawOval(
                        color = Color(0xFF22C55E),
                        topLeft = Offset(cx, cy - itemR * 1.05f),
                        size = Size(itemR * 0.65f, itemR * 0.40f)
                    )
                }
            }
        }
    }
}
