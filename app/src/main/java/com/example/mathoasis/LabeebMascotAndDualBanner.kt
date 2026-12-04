package com.example.mathoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * شخصية «لَبيب» — دب باندا صغير لطيف بستايل Chibi كرتوني ناعم خاص بـ "واحة الرياضيات الذكية":
 * - وجه وجسم أبيض ناعم مع أذنين وبقعتين حول العينين باللون الكحلي-الفيروزي الداكن (#134E4A / #0F3D4C).
 * - عينان واسعتان لامعتان بنقطة بريق بيضاء ورمشة هادئة دورية، وخدود وردية ناعمة وابتسامة بريئة حليقة تماماً.
 * - شارة نجمة ذهبية صغيرة فوق رأسه، ومِعداد خشبي صغير ملوّن (خرز أحمر وأصفر وأخضر) يحمله بين كفّيه.
 */
@Composable
fun LabeebMascot(
    modifier: Modifier = Modifier,
    enableBreathing: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "labeeb_mascot_anim")
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = if (enableBreathing) 0.985f else 1f,
        targetValue = if (enableBreathing) 1.015f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "labeeb_breathe"
    )
    val blinkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "labeeb_blink"
    )
    val isBlinking = blinkPhase > 0.93f

    Canvas(
        modifier = modifier
            .graphicsLayer {
                scaleX = breatheScale
                scaleY = breatheScale
            }
            .semantics {
                contentDescription = "لبيب صديق واحة الرياضيات"
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.50f
        val r = minOf(w, h) * 0.48f

        val darkTeal = Color(0xFF134E4A)
        val deepNavyTeal = Color(0xFF0F3D4C)
        val innerEarTeal = Color(0xFF2A7B76)
        val softWhiteTop = Color(0xFFFFFFFF)
        val softWhiteEdge = Color(0xFFEBF3F7)
        val cheekPink = Color(0xFFFDA4AF)

        // 1) Soft luminous aura behind Labeeb (mirrors Faseeh's gentle storybook glow)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFCCFBF1).copy(alpha = 0.46f),
                    Color(0xFF99F6E4).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.12f
            ),
            radius = r * 1.12f,
            center = Offset(cx, cy)
        )

        // 2) Soft contact shadow below feet
        drawOval(
            color = deepNavyTeal.copy(alpha = 0.16f),
            topLeft = Offset(cx - r * 0.50f, cy + r * 0.80f),
            size = Size(r * 1.00f, r * 0.18f)
        )

        // 3) Little rounded panda feet at the bottom
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(darkTeal, deepNavyTeal),
                startY = cy + r * 0.60f,
                endY = cy + r * 0.92f
            ),
            topLeft = Offset(cx - r * 0.44f, cy + r * 0.64f),
            size = Size(r * 0.30f, r * 0.24f)
        )
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(darkTeal, deepNavyTeal),
                startY = cy + r * 0.60f,
                endY = cy + r * 0.92f
            ),
            topLeft = Offset(cx + r * 0.14f, cy + r * 0.64f),
            size = Size(r * 0.30f, r * 0.24f)
        )
        // Soft paw pad highlights
        drawCircle(
            color = Color(0xFF5EEAD4).copy(alpha = 0.38f),
            radius = r * 0.06f,
            center = Offset(cx - r * 0.29f, cy + r * 0.77f)
        )
        drawCircle(
            color = Color(0xFF5EEAD4).copy(alpha = 0.38f),
            radius = r * 0.06f,
            center = Offset(cx + r * 0.29f, cy + r * 0.77f)
        )

        // 4) Plump Chibi panda torso (dark navy-teal upper shoulders + creamy white tummy)
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(darkTeal, deepNavyTeal),
                startY = cy + r * 0.16f,
                endY = cy + r * 0.84f
            ),
            topLeft = Offset(cx - r * 0.56f, cy + r * 0.18f),
            size = Size(r * 1.12f, r * 0.66f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(softWhiteTop, softWhiteEdge),
                center = Offset(cx, cy + r * 0.56f),
                radius = r * 0.46f
            ),
            topLeft = Offset(cx - r * 0.40f, cy + r * 0.32f),
            size = Size(r * 0.80f, r * 0.48f)
        )

        // 5) Two adorable round dark navy-teal panda ears
        val earRadius = r * 0.24f
        val leftEarCenter = Offset(cx - r * 0.52f, cy - r * 0.54f)
        val rightEarCenter = Offset(cx + r * 0.52f, cy - r * 0.54f)

        listOf(leftEarCenter, rightEarCenter).forEach { earCenter ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(darkTeal, deepNavyTeal),
                    center = Offset(earCenter.x, earCenter.y - earRadius * 0.2f),
                    radius = earRadius * 1.15f
                ),
                radius = earRadius,
                center = earCenter
            )
            drawCircle(
                color = innerEarTeal.copy(alpha = 0.55f),
                radius = earRadius * 0.48f,
                center = Offset(earCenter.x, earCenter.y + earRadius * 0.06f)
            )
        }

        // 6) Plump rounded soft-white Chibi head
        val headCenterY = cy - r * 0.16f
        val headW = r * 1.38f
        val headH = r * 1.18f
        val headTopLeft = Offset(cx - headW * 0.50f, headCenterY - headH * 0.50f)

        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(softWhiteTop, Color(0xFFF8FAFC), softWhiteEdge),
                center = Offset(cx, headCenterY - headH * 0.12f),
                radius = headW * 0.64f
            ),
            topLeft = headTopLeft,
            size = Size(headW, headH)
        )
        drawOval(
            color = Color(0xFF94A3B8).copy(alpha = 0.28f),
            topLeft = headTopLeft,
            size = Size(headW, headH),
            style = Stroke(width = (r * 0.032f).coerceAtLeast(1.2f))
        )

        // 7) Cute miniature golden star cap/badge perched on top of head
        val badgeCenter = Offset(cx, headCenterY - headH * 0.48f)
        val capPath = Path().apply {
            moveTo(badgeCenter.x - r * 0.26f, badgeCenter.y + r * 0.06f)
            cubicTo(
                badgeCenter.x - r * 0.22f, badgeCenter.y - r * 0.18f,
                badgeCenter.x + r * 0.22f, badgeCenter.y - r * 0.18f,
                badgeCenter.x + r * 0.26f, badgeCenter.y + r * 0.06f
            )
            quadraticTo(
                badgeCenter.x, badgeCenter.y + r * 0.14f,
                badgeCenter.x - r * 0.26f, badgeCenter.y + r * 0.06f
            )
            close()
        }
        drawPath(
            path = capPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF14B8A6), darkTeal),
                startY = badgeCenter.y - r * 0.16f,
                endY = badgeCenter.y + r * 0.14f
            )
        )
        drawPath(
            path = capPath,
            color = Color(0xFFFDE68A),
            style = Stroke(width = (r * 0.03f).coerceAtLeast(1.1f), join = StrokeJoin.Round)
        )
        // Golden 5-point star emblem on top of the mini cap
        val starCenter = Offset(badgeCenter.x, badgeCenter.y - r * 0.04f)
        val starOuter = r * 0.145f
        val starInner = r * 0.066f
        val starPath = Path().apply {
            for (i in 0 until 10) {
                val angle = -PI / 2.0 + i * (PI / 5.0)
                val rad = if (i % 2 == 0) starOuter else starInner
                val px = starCenter.x + (rad * cos(angle)).toFloat()
                val py = starCenter.y + (rad * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(
            path = starPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFF59E0B)),
                startY = starCenter.y - starOuter,
                endY = starCenter.y + starOuter
            )
        )
        drawPath(
            path = starPath,
            color = Color(0xFFB45309).copy(alpha = 0.65f),
            style = Stroke(width = (r * 0.02f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
        )

        // 8) Signature softly-tilted dark navy-teal panda eye patches
        val eyeY = headCenterY - r * 0.02f
        val eyeOffsetX = r * 0.27f
        val patchW = r * 0.34f
        val patchH = r * 0.40f

        rotate(degrees = -16f, pivot = Offset(cx - eyeOffsetX, eyeY)) {
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(darkTeal, deepNavyTeal),
                    startY = eyeY - patchH * 0.5f,
                    endY = eyeY + patchH * 0.5f
                ),
                topLeft = Offset(cx - eyeOffsetX - patchW * 0.5f, eyeY - patchH * 0.5f),
                size = Size(patchW, patchH)
            )
        }
        rotate(degrees = 16f, pivot = Offset(cx + eyeOffsetX, eyeY)) {
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(darkTeal, deepNavyTeal),
                    startY = eyeY - patchH * 0.5f,
                    endY = eyeY + patchH * 0.5f
                ),
                topLeft = Offset(cx + eyeOffsetX - patchW * 0.5f, eyeY - patchH * 0.5f),
                size = Size(patchW, patchH)
            )
        }

        // 9) Large glossy expressive eyes with white catchlights (or calm happy blink arcs)
        val leftEyeCenter = Offset(cx - eyeOffsetX + r * 0.015f, eyeY - r * 0.01f)
        val rightEyeCenter = Offset(cx + eyeOffsetX - r * 0.015f, eyeY - r * 0.01f)
        val eyeR = r * 0.125f

        if (isBlinking) {
            listOf(leftEyeCenter, rightEyeCenter).forEach { ec ->
                val blinkArc = Path().apply {
                    moveTo(ec.x - eyeR * 0.85f, ec.y + eyeR * 0.10f)
                    quadraticTo(
                        ec.x, ec.y - eyeR * 0.65f,
                        ec.x + eyeR * 0.85f, ec.y + eyeR * 0.10f
                    )
                }
                drawPath(
                    path = blinkArc,
                    color = Color.White.copy(alpha = 0.92f),
                    style = Stroke(
                        width = (r * 0.048f).coerceAtLeast(1.8f),
                        cap = StrokeCap.Round
                    )
                )
            }
        } else {
            listOf(leftEyeCenter, rightEyeCenter).forEach { ec ->
                // White subtle eye rim for high clarity inside dark panda patch
                drawCircle(
                    color = Color.White.copy(alpha = 0.96f),
                    radius = eyeR,
                    center = ec
                )
                // Glossy dark pupil
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1E293B), Color(0xFF09131C)),
                        center = Offset(ec.x, ec.y - eyeR * 0.15f),
                        radius = eyeR * 0.84f
                    ),
                    radius = eyeR * 0.80f,
                    center = ec
                )
                // Subtle turquoise bottom eye reflection
                drawOval(
                    color = Color(0xFF5EEAD4).copy(alpha = 0.42f),
                    topLeft = Offset(ec.x - eyeR * 0.34f, ec.y + eyeR * 0.24f),
                    size = Size(eyeR * 0.68f, eyeR * 0.30f)
                )
                // Primary crisp white upper-right catchlight
                drawCircle(
                    color = Color.White,
                    radius = eyeR * 0.30f,
                    center = Offset(ec.x + eyeR * 0.24f, ec.y - eyeR * 0.26f)
                )
                // Tiny secondary sparkle catchlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.88f),
                    radius = eyeR * 0.13f,
                    center = Offset(ec.x - eyeR * 0.24f, ec.y + eyeR * 0.18f)
                )
            }
        }

        // 10) Soft rosy pink cheeks
        drawOval(
            color = cheekPink.copy(alpha = 0.62f),
            topLeft = Offset(cx - r * 0.56f, headCenterY + r * 0.13f),
            size = Size(r * 0.22f, r * 0.13f)
        )
        drawOval(
            color = cheekPink.copy(alpha = 0.62f),
            topLeft = Offset(cx + r * 0.34f, headCenterY + r * 0.13f),
            size = Size(r * 0.22f, r * 0.13f)
        )

        // 11) Tiny rounded cute button nose + clean innocent smile (ZERO facial hair!)
        val noseCenter = Offset(cx, headCenterY + r * 0.14f)
        drawOval(
            color = deepNavyTeal,
            topLeft = Offset(noseCenter.x - r * 0.085f, noseCenter.y - r * 0.055f),
            size = Size(r * 0.17f, r * 0.11f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = r * 0.024f,
            center = Offset(noseCenter.x - r * 0.025f, noseCenter.y - r * 0.02f)
        )

        val smileY = headCenterY + r * 0.24f
        val smilePath = Path().apply {
            moveTo(cx - r * 0.14f, smileY)
            quadraticTo(cx, smileY + r * 0.13f, cx + r * 0.14f, smileY)
        }
        drawPath(
            path = smilePath,
            color = deepNavyTeal,
            style = Stroke(
                width = (r * 0.042f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )
        )

        // 12) Miniature colorful wooden abacus (مِعداد) held cheerfully in front of his tummy
        val abacusW = r * 0.88f
        val abacusH = r * 0.42f
        val abacusLeft = cx - abacusW * 0.50f
        val abacusTop = cy + r * 0.34f
        val frameCorner = CornerRadius(r * 0.09f, r * 0.09f)

        // Abacus warm cream inner backing (semi-translucent so rods & beads stay vivid)
        drawRoundRect(
            color = Color(0xFFFFFBEB),
            topLeft = Offset(abacusLeft, abacusTop),
            size = Size(abacusW, abacusH),
            cornerRadius = frameCorner
        )

        // 3 horizontal golden metal rods with glossy red, yellow, and green counting beads
        val rodFractions = listOf(0.24f, 0.50f, 0.76f)
        val beadRowSpecs = listOf(
            // Row 1: Red beads
            Triple(Color(0xFFEF4444), Color(0xFFB91C1C), listOf(0.22f, 0.38f, 0.76f)),
            // Row 2: Sunny Yellow beads
            Triple(Color(0xFFFACC15), Color(0xFFD97706), listOf(0.24f, 0.62f, 0.78f)),
            // Row 3: Fresh Green beads
            Triple(Color(0xFF22C55E), Color(0xFF15803D), listOf(0.22f, 0.38f, 0.54f, 0.78f))
        )
        val beadR = (abacusH * 0.125f).coerceAtLeast(2.2f)

        rodFractions.forEachIndexed { rowIdx, yFrac ->
            val rodY = abacusTop + abacusH * yFrac
            drawLine(
                color = Color(0xFFB45309).copy(alpha = 0.75f),
                start = Offset(abacusLeft + r * 0.05f, rodY),
                end = Offset(abacusLeft + abacusW - r * 0.05f, rodY),
                strokeWidth = (r * 0.024f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
            )
            val (beadFill, beadStroke, xPositions) = beadRowSpecs[rowIdx]
            xPositions.forEach { xFrac ->
                val bx = abacusLeft + abacusW * xFrac
                drawCircle(
                    color = beadFill,
                    radius = beadR,
                    center = Offset(bx, rodY)
                )
                drawCircle(
                    color = beadStroke.copy(alpha = 0.55f),
                    radius = beadR,
                    center = Offset(bx, rodY),
                    style = Stroke(width = (r * 0.015f).coerceAtLeast(0.7f))
                )
                // Glossy specular shine dot on each bead
                drawCircle(
                    color = Color.White.copy(alpha = 0.75f),
                    radius = beadR * 0.30f,
                    center = Offset(bx - beadR * 0.28f, rodY - beadR * 0.28f)
                )
            }
        }

        // Wooden abacus outer frame
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE0A458), Color(0xFFB4691E)),
                startY = abacusTop,
                endY = abacusTop + abacusH
            ),
            topLeft = Offset(abacusLeft, abacusTop),
            size = Size(abacusW, abacusH),
            cornerRadius = frameCorner,
            style = Stroke(width = (r * 0.075f).coerceAtLeast(2.6f))
        )
        drawRoundRect(
            color = Color(0xFF78350F).copy(alpha = 0.55f),
            topLeft = Offset(abacusLeft, abacusTop),
            size = Size(abacusW, abacusH),
            cornerRadius = frameCorner,
            style = Stroke(width = (r * 0.022f).coerceAtLeast(0.9f))
        )

        // 13) Little dark navy-teal panda paws gripping the sides of the abacus
        val pawW = r * 0.22f
        val pawH = r * 0.26f
        val pawY = abacusTop + abacusH * 0.50f - pawH * 0.50f
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(darkTeal, deepNavyTeal),
                startY = pawY,
                endY = pawY + pawH
            ),
            topLeft = Offset(abacusLeft - pawW * 0.58f, pawY),
            size = Size(pawW, pawH)
        )
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(darkTeal, deepNavyTeal),
                startY = pawY,
                endY = pawY + pawH
            ),
            topLeft = Offset(abacusLeft + abacusW - pawW * 0.42f, pawY),
            size = Size(pawW, pawH)
        )
    }
}

/**
 * بانر الواحتين التفاعلي العريض بعرض الشاشة الكامل (Edge-to-Edge):
 * - يدمج "واحة القراءة الذكية" (النصف الأيمن في RTL مع فصيح) و"واحة الرياضيات الذكية" (النصف الأيسر في RTL مع لبيب)
 *   في بانر واحد متلاصق بدون هوامش جانبية وبدون زوايا دائرية، مع فاصل منحني ناعم على شكل حرف S بخط أبيض شفاف مضيء.
 */
@Composable
fun DualOasisEdgeToEdgeBanner(
    schoolCode: String,
    studentId: String,
    onOpenReadingOasis: () -> Unit,
    onOpenMathOasis: () -> Unit,
    showReading: Boolean = true,
    showMath: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!showReading && !showMath) return

    val context = LocalContext.current
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    val mathRevision by MathOasisAudioAndProgressEngine.progressRevision.collectAsState()
    var prefsChangeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(context) {
        val readingPrefs = context.applicationContext.getSharedPreferences(
            "reading_oasis_progress_prefs",
            Context.MODE_PRIVATE
        )
        val mathPrefs = context.applicationContext.getSharedPreferences(
            "math_oasis_progress_prefs",
            Context.MODE_PRIVATE
        )
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            prefsChangeTick += 1
        }
        readingPrefs.registerOnSharedPreferenceChangeListener(listener)
        mathPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            readingPrefs.unregisterOnSharedPreferenceChangeListener(listener)
            mathPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    LaunchedEffect(effectiveSchool, effectiveStudent) {
        MathOasisAudioAndProgressEngine.refreshFromCloudIfAvailable(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
        prefsChangeTick += 1
    }

    val readingStars = remember(effectiveSchool, effectiveStudent, prefsChangeTick) {
        com.example.reading.ReadingAudioAndProgressEngine.loadCachedTotalStars(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
    }
    val mathStars = remember(effectiveSchool, effectiveStudent, mathRevision, prefsChangeTick) {
        MathOasisAudioAndProgressEngine.loadCachedTotalStars(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
    }

    val readingInteraction = remember { MutableInteractionSource() }
    val mathInteraction = remember { MutableInteractionSource() }
    val isReadingPressed by readingInteraction.collectIsPressedAsState()
    val isMathPressed by mathInteraction.collectIsPressedAsState()

    val readingScale by animateFloatAsState(
        targetValue = if (isReadingPressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "reading_half_scale"
    )
    val mathScale by animateFloatAsState(
        targetValue = if (isMathPressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "math_half_scale"
    )

    val tajawalFont = MathTajawalFont

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(
            value = MaterialTheme.typography.bodyMedium.copy(fontFamily = tajawalFont)
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(164.dp)
            ) {
                when {
                    showReading && showMath -> {
                        // Full-width seamless Canvas background with smooth S-curve center divider
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val midX = w * 0.50f
                            val amp = (w * 0.036f).coerceIn(10.dp.toPx(), 16.dp.toPx())

                            // 1) Physical LEFT half (Math Oasis in RTL) — full-rect base so zero seam ever appears
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF059669),
                                        Color(0xFF0D9488),
                                        Color(0xFF14B8A6),
                                        Color(0xFF2DD4BF)
                                    ),
                                    start = Offset(0f, h),
                                    end = Offset(w * 0.56f, 0f)
                                ),
                                size = Size(w, h)
                            )

                            drawCircle(
                                color = Color.White.copy(alpha = 0.11f),
                                radius = h * 0.44f,
                                center = Offset(w * 0.08f, h * 0.18f)
                            )
                            drawCircle(
                                color = Color(0xFFCCFBF1).copy(alpha = 0.14f),
                                radius = h * 0.28f,
                                center = Offset(w * 0.34f, h * 0.88f)
                            )

                            // 2) Physical RIGHT half (Reading Oasis in RTL) bounded cleanly by smooth S-curve
                            val rightReadingPath = Path().apply {
                                moveTo(midX + amp, 0f)
                                cubicTo(
                                    midX - amp * 1.45f, h * 0.34f,
                                    midX + amp * 1.45f, h * 0.66f,
                                    midX - amp, h
                                )
                                lineTo(w, h)
                                lineTo(w, 0f)
                                close()
                            }
                            drawPath(
                                path = rightReadingPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF38BDF8),
                                        Color(0xFF6366F1),
                                        Color(0xFF8B5CF6)
                                    ),
                                    start = Offset(w * 0.45f, 0f),
                                    end = Offset(w, h)
                                )
                            )

                            drawCircle(
                                color = Color.White.copy(alpha = 0.11f),
                                radius = h * 0.46f,
                                center = Offset(w * 0.93f, h * 0.16f)
                            )
                            drawCircle(
                                color = Color(0xFFE0F2FE).copy(alpha = 0.14f),
                                radius = h * 0.26f,
                                center = Offset(w * 0.68f, h * 0.90f)
                            )

                            // 3) Smooth vertical S-curve luminous semi-transparent white divider thread
                            val sCurveStrokePath = Path().apply {
                                moveTo(midX + amp, 0f)
                                cubicTo(
                                    midX - amp * 1.45f, h * 0.34f,
                                    midX + amp * 1.45f, h * 0.66f,
                                    midX - amp, h
                                )
                            }
                            drawPath(
                                path = sCurveStrokePath,
                                color = Color.White.copy(alpha = 0.14f),
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = sCurveStrokePath,
                                color = Color.White.copy(alpha = 0.38f),
                                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                            )

                            drawLine(
                                color = Color.White.copy(alpha = 0.26f),
                                start = Offset(0f, 0.5f),
                                end = Offset(w, 0.5f),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = Color(0xFF0F172A).copy(alpha = 0.10f),
                                start = Offset(0f, h - 0.5f),
                                end = Offset(w, h - 0.5f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Two independent interactive halves side-by-side (RTL: First = Right Reading, Second = Left Math)
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = readingInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onOpenReadingOasis
                                    )
                                    .testTag("home_reading_oasis_entry_card")
                                    .semantics {
                                        contentDescription = "واحة القراءة الذكية، تعلّم مع فصيح"
                                    }
                                    .padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = readingScale
                                        scaleY = readingScale
                                    }
                                ) {
                                    com.example.reading.ReadingMascotCanvas(
                                        modifier = Modifier.size(66.dp),
                                        isCelebrating = readingStars > 0
                                    )
                                    Text(
                                        text = "واحة القراءة الذكية",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "تعلّم مع فصيح",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    DualBannerStarPill(
                                        starsCount = readingStars,
                                        phaseOffsetFraction = 0.22f
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = mathInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onOpenMathOasis
                                    )
                                    .testTag("home_math_oasis_entry_card")
                                    .semantics {
                                        contentDescription = "واحة الرياضيات الذكية، تعلّم مع لبيب"
                                    }
                                    .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = mathScale
                                        scaleY = mathScale
                                    }
                                ) {
                                    LabeebMascot(
                                        modifier = Modifier.size(66.dp),
                                        enableBreathing = true
                                    )
                                    Text(
                                        text = "واحة الرياضيات الذكية",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "تعلّم مع لبيب",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    DualBannerStarPill(
                                        starsCount = mathStars,
                                        phaseOffsetFraction = 0.52f
                                    )
                                }
                            }
                        }
                    }

                    showReading -> {
                        // التمدّد التلقائي الكامل بعرض الشاشة لواحة القراءة عند إيقاف الرياضيات
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF0284C7),
                                        Color(0xFF38BDF8),
                                        Color(0xFF6366F1),
                                        Color(0xFF8B5CF6)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(w, h)
                                ),
                                size = Size(w, h)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.12f),
                                radius = h * 0.52f,
                                center = Offset(w * 0.90f, h * 0.22f)
                            )
                            drawCircle(
                                color = Color(0xFFE0F2FE).copy(alpha = 0.14f),
                                radius = h * 0.38f,
                                center = Offset(w * 0.14f, h * 0.84f)
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.26f),
                                start = Offset(0f, 0.5f),
                                end = Offset(w, 0.5f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = readingInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onOpenReadingOasis
                                )
                                .testTag("home_reading_oasis_entry_card")
                                .semantics {
                                    contentDescription = "واحة القراءة الذكية، تعلّم مع فصيح"
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = readingScale
                                        scaleY = readingScale
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                com.example.reading.ReadingMascotCanvas(
                                    modifier = Modifier.size(84.dp),
                                    isCelebrating = readingStars > 0
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DualBannerStarPill(
                                        starsCount = readingStars,
                                        phaseOffsetFraction = 0.22f
                                    )
                                    Text(
                                        text = "واحة القراءة الذكية",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "تعلّم مع فصيح • الحروف والكلمات والقراءة المقطعية",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // التمدّد التلقائي الكامل بعرض الشاشة لواحة الرياضيات عند إيقاف القراءة
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF047857),
                                        Color(0xFF059669),
                                        Color(0xFF0D9488),
                                        Color(0xFF14B8A6)
                                    ),
                                    start = Offset(0f, h),
                                    end = Offset(w, 0f)
                                ),
                                size = Size(w, h)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.12f),
                                radius = h * 0.50f,
                                center = Offset(w * 0.12f, h * 0.22f)
                            )
                            drawCircle(
                                color = Color(0xFFCCFBF1).copy(alpha = 0.15f),
                                radius = h * 0.36f,
                                center = Offset(w * 0.86f, h * 0.82f)
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.26f),
                                start = Offset(0f, 0.5f),
                                end = Offset(w, 0.5f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = mathInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onOpenMathOasis
                                )
                                .testTag("home_math_oasis_entry_card")
                                .semantics {
                                    contentDescription = "واحة الرياضيات الذكية، تعلّم مع لبيب"
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = mathScale
                                        scaleY = mathScale
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                LabeebMascot(
                                    modifier = Modifier.size(84.dp),
                                    enableBreathing = true
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DualBannerStarPill(
                                        starsCount = mathStars,
                                        phaseOffsetFraction = 0.52f
                                    )
                                    Text(
                                        text = "واحة الرياضيات الذكية",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "تعلّم مع لبيب • الأرقام والحساب التفاعلي والألغاز",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DualBannerStarPill(
    starsCount: Int,
    phaseOffsetFraction: Float = 0f
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MathWorldPalette.SunYellow,
        shadowElevation = 2.dp,
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            com.example.ui.components.AnimatedGoldenStar(
                size = 16.dp,
                starCount = starsCount,
                phaseOffsetFraction = phaseOffsetFraction,
                showAura = false,
                showTwinkleGlints = true
            )
            Text(
                text = "$starsCount نجمة",
                fontFamily = MathTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.5.sp,
                color = MathWorldPalette.InkDark,
                maxLines = 1
            )
        }
    }
}
