package com.example.englishoasis

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class SampledStrokeGeometry(
    val pixelPoints: List<Offset>,
    val cumulativeLengths: List<Float>,
    val totalLength: Float,
    val isDot: Boolean
) {
    fun pointAtProgress(progress: Float): Offset {
        if (pixelPoints.isEmpty()) return Offset.Zero
        if (pixelPoints.size == 1 || totalLength <= 0.001f) return pixelPoints.first()
        val target = progress.coerceIn(0f, 1f) * totalLength
        for (i in 1 until cumulativeLengths.size) {
            val prevLen = cumulativeLengths[i - 1]
            val curLen = cumulativeLengths[i]
            if (target <= curLen || i == cumulativeLengths.lastIndex) {
                val segLen = (curLen - prevLen).coerceAtLeast(0.0001f)
                val localT = ((target - prevLen) / segLen).coerceIn(0f, 1f)
                val a = pixelPoints[i - 1]
                val b = pixelPoints[i]
                return Offset(a.x + (b.x - a.x) * localT, a.y + (b.y - a.y) * localT)
            }
        }
        return pixelPoints.last()
    }

    fun initialDirectionAngleRad(): Float {
        if (pixelPoints.size < 2) return 0f
        val start = pixelPoints.first()
        val lookAhead = pixelPoints.firstOrNull { hypot(it.x - start.x, it.y - start.y) > 8f } ?: pixelPoints[1]
        return atan2(lookAhead.y - start.y, lookAhead.x - start.x)
    }

    fun buildFullPath(): Path = Path().apply {
        if (pixelPoints.isNotEmpty()) {
            moveTo(pixelPoints.first().x, pixelPoints.first().y)
            for (i in 1 until pixelPoints.size) {
                lineTo(pixelPoints[i].x, pixelPoints[i].y)
            }
        }
    }

    fun buildPartialPath(progress: Float): Path = Path().apply {
        if (pixelPoints.isEmpty() || progress <= 0f) return@apply
        if (progress >= 0.999f || totalLength <= 0.001f) {
            moveTo(pixelPoints.first().x, pixelPoints.first().y)
            for (i in 1 until pixelPoints.size) {
                lineTo(pixelPoints[i].x, pixelPoints[i].y)
            }
            return@apply
        }
        val target = progress.coerceIn(0f, 1f) * totalLength
        moveTo(pixelPoints.first().x, pixelPoints.first().y)
        for (i in 1 until pixelPoints.size) {
            val prevLen = cumulativeLengths[i - 1]
            val curLen = cumulativeLengths[i]
            if (curLen <= target) {
                lineTo(pixelPoints[i].x, pixelPoints[i].y)
            } else {
                val segLen = (curLen - prevLen).coerceAtLeast(0.0001f)
                val localT = ((target - prevLen) / segLen).coerceIn(0f, 1f)
                val a = pixelPoints[i - 1]
                val b = pixelPoints[i]
                lineTo(a.x + (b.x - a.x) * localT, a.y + (b.y - a.y) * localT)
                break
            }
        }
    }

    /**
     * يحسب أقرب نقطة أمامية على المسار ضمن نافذة تقدّم مسموحة (لمنع القفز العشوائي وتسهيل التتبّع للأطفال).
     */
    fun projectFingerForward(touch: Offset, currentProgress: Float, tolerancePx: Float): Float? {
        if (pixelPoints.isEmpty()) return null
        if (isDot) {
            val d = hypot(touch.x - pixelPoints.first().x, touch.y - pixelPoints.first().y)
            return if (d <= tolerancePx * 1.15f) 1f else null
        }
        if (totalLength <= 0.001f) return 1f

        val minProg = (currentProgress - 0.06f).coerceAtLeast(0f)
        val maxProg = (currentProgress + 0.34f).coerceAtMost(1f)
        var bestDist = Float.MAX_VALUE
        var bestProg: Float? = null

        for (i in 0 until pixelPoints.lastIndex) {
            val a = pixelPoints[i]
            val b = pixelPoints[i + 1]
            val segLen = (cumulativeLengths[i + 1] - cumulativeLengths[i]).coerceAtLeast(0.0001f)
            val dx = b.x - a.x
            val dy = b.y - a.y
            val lenSq = (dx * dx + dy * dy).coerceAtLeast(0.0001f)
            val t = (((touch.x - a.x) * dx + (touch.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
            val projX = a.x + dx * t
            val projY = a.y + dy * t
            val prog = (cumulativeLengths[i] + segLen * t) / totalLength
            if (prog in minProg..maxProg) {
                val dist = hypot(touch.x - projX, touch.y - projY)
                if (dist < bestDist) {
                    bestDist = dist
                    bestProg = prog
                }
            }
        }

        return if (bestProg != null && bestDist <= tolerancePx) {
            maxOf(currentProgress, bestProg)
        } else {
            null
        }
    }
}

/**
 * لوحة تعليم كتابة الحروف الإنكليزية الموجّهة بالنجمة على دفتر الأسطر الأربعة المدرسي:
 * - ترسم الأسطر الإنكليزية الأربعة (العلوي السماوي، الأوسط المتقطّع، سطر الأساس الملوّن، والسطر السفلي للذيول).
 * - تقود الطفل خطوةً بخطوة عبر نجمة مضيئة تنبض على بداية كل خط وتتقدّم أمام إصبعه مع أرقام البداية وسهم الاتجاه.
 * - تدعم وضع العرض التلقائي «شاهد كيف يُكتب» واحتفالية النجوم والجسيمات الملوّنة عند الإكمال.
 */
@Composable
fun EnglishLetterTracingBoard(
    strokeSpec: EnglishLetterStrokeSpec,
    accentColor: Color,
    isDarkMode: Boolean,
    resetTrigger: Int,
    demoTrigger: Int,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var boardSize by remember { mutableStateOf(IntSize.Zero) }

    var activeStrokeIndex by remember(strokeSpec, resetTrigger) { mutableIntStateOf(0) }
    var activeStrokeProgress by remember(strokeSpec, resetTrigger) { mutableFloatStateOf(0f) }
    var isCompleted by remember(strokeSpec, resetTrigger) { mutableStateOf(false) }
    var isTracingActive by remember(strokeSpec, resetTrigger) { mutableStateOf(false) }

    // وضع العرض التلقائي «شاهد كيف يُكتب»
    var isDemoPlaying by remember(strokeSpec, resetTrigger) { mutableStateOf(false) }
    var demoStrokeIndex by remember(strokeSpec, resetTrigger) { mutableIntStateOf(0) }
    val demoProgressAnim = remember(strokeSpec, resetTrigger) { Animatable(0f) }

    // احتفالية النجوم والجسيمات عند إكمال الحرف
    val celebrationAnim = remember(strokeSpec, resetTrigger) { Animatable(0f) }

    LaunchedEffect(demoTrigger) {
        if (demoTrigger > 0) {
            isDemoPlaying = true
            isTracingActive = false
            for (idx in strokeSpec.strokes.indices) {
                demoStrokeIndex = idx
                demoProgressAnim.snapTo(0f)
                val duration = if (strokeSpec.strokes[idx].isDot) 280 else 780
                demoProgressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
                )
                delay(180)
            }
            delay(320)
            isDemoPlaying = false
            demoStrokeIndex = 0
            demoProgressAnim.snapTo(0f)
        }
    }

    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            celebrationAnim.snapTo(0f)
            celebrationAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "tracing_star_pulse")
    val starPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_pulse_scale"
    )
    val starSpin by infinite.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_gentle_wiggle"
    )

    // حساب الإحداثيات البكسلية للمسارات نسبةً لمربع متناسق وسط دفتر الأسطر الأربعة
    val sampledStrokes = remember(strokeSpec, boardSize) {
        if (boardSize.width <= 0 || boardSize.height <= 0) {
            emptyList()
        } else {
            val w = boardSize.width.toFloat()
            val h = boardSize.height.toFloat()
            val squareSize = min(w * 0.86f, h * 0.94f)
            val offsetX = (w - squareSize) * 0.5f
            val offsetY = (h - squareSize) * 0.5f

            strokeSpec.strokes.map { stroke ->
                val pxPoints = stroke.points.map { pt ->
                    Offset(offsetX + pt.x * squareSize, offsetY + pt.y * squareSize)
                }
                val cum = ArrayList<Float>(pxPoints.size)
                var total = 0f
                pxPoints.forEachIndexed { idx, pt ->
                    if (idx > 0) {
                        total += hypot(pt.x - pxPoints[idx - 1].x, pt.y - pxPoints[idx - 1].y)
                    }
                    cum.add(total)
                }
                SampledStrokeGeometry(
                    pixelPoints = pxPoints,
                    cumulativeLengths = cum,
                    totalLength = total,
                    isDot = stroke.isDot
                )
            }
        }
    }

    fun advanceOrFinishStroke() {
        val nextIdx = activeStrokeIndex + 1
        if (nextIdx >= strokeSpec.strokes.size) {
            activeStrokeIndex = strokeSpec.strokes.size
            activeStrokeProgress = 1f
            isTracingActive = false
            if (!isCompleted) {
                isCompleted = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCompleted()
            }
        } else {
            activeStrokeIndex = nextIdx
            activeStrokeProgress = 0f
            isTracingActive = false
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val paperBg = if (isDarkMode) Color(0xFF19143A) else Color(0xFFFFFDF9)
    val boardBorder = if (isCompleted) {
        Color(0xFF20C5B7)
    } else if (isDarkMode) {
        Color(0xFF6D5CE7).copy(alpha = 0.50f)
    } else {
        Color(0xFF5A40CC).copy(alpha = 0.24f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = paperBg,
            shadowElevation = if (isDarkMode) 4.dp else 8.dp,
            border = BorderStroke(if (isCompleted) 2.2.dp else 1.4.dp, boardBorder),
            modifier = modifier
                .clip(RoundedCornerShape(26.dp))
                .testTag("english_letter_tracing_board")
                .semantics {
                    contentDescription = "لوحة كتابة الحرف ${strokeSpec.letter} على الأسطر الأربعة، اسحب النجمة على المسار"
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(paperBg)
                    .onSizeChanged { boardSize = it }
                    .pointerInput(strokeSpec, resetTrigger, sampledStrokes, isDemoPlaying) {
                        detectTapGestures { tapOffset ->
                            if (isDemoPlaying || isCompleted || sampledStrokes.isEmpty()) return@detectTapGestures
                            val idx = activeStrokeIndex.coerceIn(0, sampledStrokes.lastIndex)
                            val geom = sampledStrokes[idx]
                            val tolerance = min(size.width, size.height).toFloat() * 0.155f
                            if (geom.isDot) {
                                val projected = geom.projectFingerForward(tapOffset, activeStrokeProgress, tolerance)
                                if (projected != null) {
                                    advanceOrFinishStroke()
                                }
                            }
                        }
                    }
                    .pointerInput(strokeSpec, resetTrigger, sampledStrokes, isDemoPlaying) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                if (isDemoPlaying || isCompleted || sampledStrokes.isEmpty()) return@detectDragGestures
                                val idx = activeStrokeIndex.coerceIn(0, sampledStrokes.lastIndex)
                                val geom = sampledStrokes[idx]
                                val tolerance = min(size.width, size.height).toFloat() * 0.155f
                                val currentStarPos = geom.pointAtProgress(activeStrokeProgress)
                                val distToStar = hypot(startOffset.x - currentStarPos.x, startOffset.y - currentStarPos.y)
                                if (geom.isDot && distToStar <= tolerance * 1.15f) {
                                    advanceOrFinishStroke()
                                } else if (distToStar <= tolerance) {
                                    isTracingActive = true
                                    geom.projectFingerForward(startOffset, activeStrokeProgress, tolerance)?.let { next ->
                                        activeStrokeProgress = next
                                        if (activeStrokeProgress >= 0.88f) advanceOrFinishStroke()
                                    }
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (isDemoPlaying || isCompleted || sampledStrokes.isEmpty()) return@detectDragGestures
                                val idx = activeStrokeIndex.coerceIn(0, sampledStrokes.lastIndex)
                                val geom = sampledStrokes[idx]
                                val tolerance = min(size.width, size.height).toFloat() * 0.165f
                                val pos = change.position
                                if (!isTracingActive) {
                                    val starPos = geom.pointAtProgress(activeStrokeProgress)
                                    if (hypot(pos.x - starPos.x, pos.y - starPos.y) <= tolerance) {
                                        isTracingActive = true
                                    }
                                }
                                if (isTracingActive) {
                                    geom.projectFingerForward(pos, activeStrokeProgress, tolerance)?.let { next ->
                                        activeStrokeProgress = next
                                        if (activeStrokeProgress >= 0.88f) {
                                            advanceOrFinishStroke()
                                        }
                                    }
                                }
                            },
                            onDragEnd = { isTracingActive = false },
                            onDragCancel = { isTracingActive = false }
                        )
                    }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val squareSize = min(w * 0.86f, h * 0.94f)
                    val offsetY = (h - squareSize) * 0.5f

                    // 1) رسم دفتر الأسطر الإنكليزية الأربعة المدرسي بوضوح وألوان لطيفة
                    drawFourLineEnglishNotebook(
                        width = w,
                        offsetY = offsetY,
                        squareSize = squareSize,
                        isDarkMode = isDarkMode
                    )

                    if (sampledStrokes.isEmpty()) return@Canvas

                    val strokeTrackWidth = (squareSize * 0.095f).coerceIn(20.dp.toPx(), 34.dp.toPx())
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 9.dp.toPx()), 0f)
                    val guideTrackColor = if (isDarkMode) {
                        Color(0xFF9E92E8).copy(alpha = 0.22f)
                    } else {
                        Color(0xFF3F2A9E).copy(alpha = 0.13f)
                    }
                    val guideDashColor = if (isDarkMode) {
                        Color(0xFFC4B5FD).copy(alpha = 0.45f)
                    } else {
                        Color(0xFF5A40CC).copy(alpha = 0.36f)
                    }

                    // 2) رسم قوالب جميع الخطوط (المسار الباهت + الخط المتقطّع الداخلي)
                    sampledStrokes.forEach { geom ->
                        if (geom.isDot) {
                            val pt = geom.pixelPoints.first()
                            drawCircle(color = guideTrackColor, radius = strokeTrackWidth * 0.56f, center = pt)
                            drawCircle(
                                color = guideDashColor,
                                radius = strokeTrackWidth * 0.48f,
                                center = pt,
                                style = Stroke(width = 2.dp.toPx(), pathEffect = dashEffect)
                            )
                        } else {
                            val fullPath = geom.buildFullPath()
                            drawPath(
                                path = fullPath,
                                color = guideTrackColor,
                                style = Stroke(width = strokeTrackWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = fullPath,
                                color = guideDashColor,
                                style = Stroke(
                                    width = 2.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = dashEffect
                                )
                            )
                        }
                    }

                    // 3) رسم الحبر اللامع للخطوط المكتملة والجارية (في وضع التتبّع أو وضع العرض التلقائي)
                    val inkBrush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF3F2A9E),
                            accentColor,
                            Color(0xFF20C5B7)
                        )
                    )
                    val inkWidth = strokeTrackWidth * 0.88f

                    if (isDemoPlaying) {
                        // العرض التلقائي «شاهد كيف يُكتب»
                        sampledStrokes.forEachIndexed { idx, geom ->
                            val prog = when {
                                idx < demoStrokeIndex -> 1f
                                idx == demoStrokeIndex -> demoProgressAnim.value
                                else -> 0f
                            }
                            if (prog > 0f) {
                                drawTracingInkStroke(geom, prog, inkBrush, inkWidth)
                            }
                        }
                        val activeDemoGeom = sampledStrokes.getOrNull(demoStrokeIndex)
                        if (activeDemoGeom != null) {
                            val demoStarPos = activeDemoGeom.pointAtProgress(demoProgressAnim.value)
                            drawGuidedTracingStar(
                                center = demoStarPos,
                                radius = strokeTrackWidth * 0.62f,
                                pulse = 1.08f,
                                spinDeg = 0f,
                                highlightColor = Color(0xFF20C5B7)
                            )
                        }
                    } else {
                        // وضع التتبّع التفاعلي للطفل
                        sampledStrokes.forEachIndexed { idx, geom ->
                            val prog = when {
                                idx < activeStrokeIndex || isCompleted -> 1f
                                idx == activeStrokeIndex -> activeStrokeProgress
                                else -> 0f
                            }
                            if (prog > 0f) {
                                drawTracingInkStroke(geom, prog, inkBrush, inkWidth)
                            }
                        }

                        // أرقام بداية الخطوط وسهم الاتجاه على الخط الحالي
                        if (!isCompleted) {
                            sampledStrokes.forEachIndexed { idx, geom ->
                                if (idx >= activeStrokeIndex) {
                                    val startPt = geom.pixelPoints.first()
                                    val isCurrent = idx == activeStrokeIndex
                                    if (isCurrent && !geom.isDot && activeStrokeProgress < 0.18f) {
                                        drawDirectionArrowCue(
                                            start = startPt,
                                            angleRad = geom.initialDirectionAngleRad(),
                                            offsetDist = strokeTrackWidth * 0.92f,
                                            color = Color(0xFF20C5B7)
                                        )
                                    }
                                    if (!isCurrent || activeStrokeProgress < 0.06f) {
                                        drawStrokeNumberBadge(
                                            center = Offset(
                                                startPt.x - strokeTrackWidth * 0.56f,
                                                startPt.y - strokeTrackWidth * 0.42f
                                            ),
                                            number = idx + 1,
                                            isActive = isCurrent,
                                            isDarkMode = isDarkMode
                                        )
                                    }
                                }
                            }

                            // النجمة الذهبية المضيئة الموجّهة على النقطة الحالية من المسار
                            val curGeom = sampledStrokes.getOrNull(activeStrokeIndex)
                            if (curGeom != null) {
                                val starPos = curGeom.pointAtProgress(activeStrokeProgress)
                                drawGuidedTracingStar(
                                    center = starPos,
                                    radius = strokeTrackWidth * 0.58f,
                                    pulse = if (isTracingActive) 1.12f else starPulse,
                                    spinDeg = starSpin,
                                    highlightColor = Color(0xFFFFD166)
                                )
                            }
                        }
                    }

                    // 4) احتفالية النجوم والجسيمات الملوّنة بـ Canvas عند إكمال جميع خطوط الحرف
                    if (isCompleted && celebrationAnim.value > 0f) {
                        drawTracingCelebrationBurst(
                            center = Offset(w * 0.5f, h * 0.46f),
                            maxRadius = min(w, h) * 0.46f,
                            progress = celebrationAnim.value
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawFourLineEnglishNotebook(
    width: Float,
    offsetY: Float,
    squareSize: Float,
    isDarkMode: Boolean
) {
    val marginX = 14.dp.toPx()
    val rightX = width - 14.dp.toPx()

    val yTop = offsetY + EnglishLetterStrokes.LINE_TOP * squareSize
    val yMid = offsetY + EnglishLetterStrokes.LINE_MID * squareSize
    val yBase = offsetY + EnglishLetterStrokes.LINE_BASE * squareSize
    val yBottom = offsetY + EnglishLetterStrokes.LINE_BOTTOM * squareSize

    // تظليل ناعم جداً لمنطقة جسم الحروف الصغيرة (بين السطر الأوسط وسطر الأساس) لتسهيل الإدراك البصري
    drawRect(
        color = if (isDarkMode) Color(0xFF20C5B7).copy(alpha = 0.055f) else Color(0xFF5A40CC).copy(alpha = 0.035f),
        topLeft = Offset(marginX, yMid),
        size = androidx.compose.ui.geometry.Size(rightX - marginX, yBase - yMid)
    )

    // 1. السطر العلوي (سماوي خفيف)
    drawLine(
        color = if (isDarkMode) Color(0xFF60A5FA).copy(alpha = 0.62f) else Color(0xFF38BDF8).copy(alpha = 0.68f),
        start = Offset(marginX, yTop),
        end = Offset(rightX, yTop),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFF38BDF8), radius = 3.2.dp.toPx(), center = Offset(marginX, yTop))

    // 2. السطر الأوسط المتقطّع (بنفسجي/رمادي ناعم)
    drawLine(
        color = if (isDarkMode) Color(0xFFA78BFA).copy(alpha = 0.55f) else Color(0xFF8B7CF6).copy(alpha = 0.52f),
        start = Offset(marginX, yMid),
        end = Offset(rightX, yMid),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 7.dp.toPx()), 0f),
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFF8B7CF6), radius = 3.dp.toPx(), center = Offset(marginX, yMid))

    // 3. سطر الأساس (ملوّن وواضح يرتكز عليه الحرف)
    drawLine(
        color = if (isDarkMode) Color(0xFF2DD4BF).copy(alpha = 0.88f) else Color(0xFF0D9488).copy(alpha = 0.78f),
        start = Offset(marginX, yBase),
        end = Offset(rightX, yBase),
        strokeWidth = 2.3.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFF20C5B7), radius = 3.8.dp.toPx(), center = Offset(marginX, yBase))

    // 4. السطر السفلي لذيول الحروف (g, j, p, q, y)
    drawLine(
        color = if (isDarkMode) Color(0xFFFB7185).copy(alpha = 0.45f) else Color(0xFFF43F5E).copy(alpha = 0.36f),
        start = Offset(marginX, yBottom),
        end = Offset(rightX, yBottom),
        strokeWidth = 1.4.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()), 0f),
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFFFF6B6B).copy(alpha = 0.78f), radius = 2.8.dp.toPx(), center = Offset(marginX, yBottom))
}

private fun DrawScope.drawTracingInkStroke(
    geom: SampledStrokeGeometry,
    progress: Float,
    inkBrush: Brush,
    inkWidth: Float
) {
    if (geom.isDot) {
        val pt = geom.pixelPoints.first()
        drawCircle(brush = inkBrush, radius = inkWidth * 0.56f, center = pt)
        drawCircle(color = Color.White.copy(alpha = 0.45f), radius = inkWidth * 0.22f, center = Offset(pt.x - 3f, pt.y - 3f))
        return
    }
    val partialPath = geom.buildPartialPath(progress)
    // ظل ناعم للحبر
    drawPath(
        path = partialPath,
        color = Color(0xFF21175B).copy(alpha = 0.16f),
        style = Stroke(width = inkWidth + 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // طبقة الحبر الأساسية اللامعة
    drawPath(
        path = partialPath,
        brush = inkBrush,
        style = Stroke(width = inkWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // لمعة ضوئية داخلية رفيعة على الحبر
    drawPath(
        path = partialPath,
        color = Color.White.copy(alpha = 0.36f),
        style = Stroke(width = inkWidth * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawGuidedTracingStar(
    center: Offset,
    radius: Float,
    pulse: Float,
    spinDeg: Float,
    highlightColor: Color
) {
    val r = radius * pulse
    // هالة مضيئة ناعمة حول النجمة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                highlightColor.copy(alpha = 0.56f),
                highlightColor.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.9f
        ),
        radius = r * 1.9f,
        center = center
    )

    val starPath = Path()
    val innerR = r * 0.48f
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else innerR
        val angle = (-90.0 + spinDeg + i * 36.0) * (PI / 180.0)
        val px = center.x + cos(angle).toFloat() * rad
        val py = center.y + sin(angle).toFloat() * rad
        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
    }
    starPath.close()

    drawPath(
        path = starPath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFFD166), Color(0xFFF59E0B)),
            center = Offset(center.x - r * 0.2f, center.y - r * 0.2f),
            radius = r * 1.3f
        )
    )
    drawPath(
        path = starPath,
        color = Color.White.copy(alpha = 0.90f),
        style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawDirectionArrowCue(
    start: Offset,
    angleRad: Float,
    offsetDist: Float,
    color: Color
) {
    val tip = Offset(
        start.x + cos(angleRad) * (offsetDist + 10.dp.toPx()),
        start.y + sin(angleRad) * (offsetDist + 10.dp.toPx())
    )
    val base = Offset(
        start.x + cos(angleRad) * (offsetDist * 0.52f),
        start.y + sin(angleRad) * (offsetDist * 0.52f)
    )
    drawLine(color = color, start = base, end = tip, strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
    val headLen = 7.dp.toPx()
    val leftAngle = angleRad + 2.45f
    val rightAngle = angleRad - 2.45f
    drawLine(
        color = color,
        start = tip,
        end = Offset(tip.x + cos(leftAngle) * headLen, tip.y + sin(leftAngle) * headLen),
        strokeWidth = 2.8.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = tip,
        end = Offset(tip.x + cos(rightAngle) * headLen, tip.y + sin(rightAngle) * headLen),
        strokeWidth = 2.8.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawStrokeNumberBadge(
    center: Offset,
    number: Int,
    isActive: Boolean,
    isDarkMode: Boolean
) {
    val r = 10.5.dp.toPx()
    val safeX = center.x.coerceIn(r + 4f, size.width - r - 4f)
    val safeY = center.y.coerceIn(r + 4f, size.height - r - 4f)
    val pos = Offset(safeX, safeY)

    drawCircle(
        color = if (isActive) Color(0xFF3F2A9E) else if (isDarkMode) Color(0xFF352C68) else Color(0xFFE5E1FF),
        radius = r,
        center = pos
    )
    drawCircle(
        color = if (isActive) Color(0xFFFFD166) else Color(0xFF8B7CF6).copy(alpha = 0.6f),
        radius = r,
        center = pos,
        style = Stroke(width = 1.4.dp.toPx())
    )
    val paint = Paint().apply {
        isAntiAlias = true
        color = if (isActive) android.graphics.Color.WHITE else if (isDarkMode) android.graphics.Color.LTGRAY else android.graphics.Color.rgb(45, 30, 122)
        textSize = 11.dp.toPx()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    drawContext.canvas.nativeCanvas.drawText(
        number.toString(),
        pos.x,
        pos.y - (paint.descent() + paint.ascent()) * 0.5f,
        paint
    )
}

private fun DrawScope.drawTracingCelebrationBurst(
    center: Offset,
    maxRadius: Float,
    progress: Float
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    val colors = listOf(
        Color(0xFFFFD166),
        Color(0xFF20C5B7),
        Color(0xFFFF6B6B),
        Color(0xFF8B7CF6),
        Color(0xFF38BDF8)
    )
    for (i in 0 until 14) {
        val angle = (i * (360.0 / 14.0)) * (PI / 180.0)
        val dist = maxRadius * (0.20f + 0.85f * progress)
        val px = center.x + cos(angle).toFloat() * dist
        val py = center.y + sin(angle).toFloat() * dist + progress * progress * 22.dp.toPx()
        val col = colors[i % colors.size].copy(alpha = alpha)
        if (i % 2 == 0) {
            drawEnglishFivePointStar(Offset(px, py), (9.dp.toPx() * (0.7f + 0.3f * alpha)), col)
        } else {
            drawCircle(color = col, radius = 5.dp.toPx() * (0.6f + 0.4f * alpha), center = Offset(px, py))
        }
    }
}
