package com.example.quranoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * أيقونة سماعة 3D مع موجات صوتية نابضة تتحرّك بسلاسة أثناء التشغيل.
 */
@Composable
fun QuranSpeakerWave3DIcon(
    isAnimating: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    val infinite = rememberInfiniteTransition(label = "speaker_wave_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speaker_wave_pulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val body = Path().apply {
            moveTo(w * 0.14f, h * 0.36f)
            lineTo(w * 0.34f, h * 0.36f)
            lineTo(w * 0.56f, h * 0.17f)
            lineTo(w * 0.56f, h * 0.83f)
            lineTo(w * 0.34f, h * 0.64f)
            lineTo(w * 0.14f, h * 0.64f)
            close()
        }
        drawPath(path = body, color = tint)

        val alpha1 = if (isAnimating) 0.55f + 0.45f * pulse else 0.82f
        val alpha2 = if (isAnimating) 1.0f - 0.55f * pulse else 0.52f

        drawArc(
            color = tint.copy(alpha = alpha1),
            startAngle = -46f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = Offset(w * 0.45f, h * 0.28f),
            size = Size(w * 0.28f, h * 0.44f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = tint.copy(alpha = alpha2),
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = Offset(w * 0.48f, h * 0.15f),
            size = Size(w * 0.42f, h * 0.70f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * وسام إتمام ذهبي-زمردي 3D مرسوم بـ Canvas للأدعية المتقَنة والمواقف المنجزة.
 */
@Composable
fun QuranMasteredSeal3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "وسام الإتقان الذهبي" }
    ) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val r = this.size.minDimension * 0.45f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731), Color(0xFFD97706)),
                center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                radius = r * 1.45f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = r * 0.84f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.1.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF065F46),
            radius = r * 0.66f,
            center = Offset(cx, cy)
        )

        val check = Path().apply {
            moveTo(cx - r * 0.28f, cy + r * 0.02f)
            lineTo(cx - r * 0.05f, cy + r * 0.25f)
            lineTo(cx + r * 0.32f, cy - r * 0.20f)
        }
        drawPath(
            path = check,
            color = Color(0xFFFEF08A),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * مشاهد فيكتور 3D فخمة مرسومة بالكامل بـ Compose Canvas للأدعية اليومية الـ 12
 * بحركة طفو ولمعان هادئة ومتوافقة مع الوضعين النهاري والليلي.
 */
@Composable
fun DuaSceneIllustration3D(
    sceneType: DuaSceneType,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "dua_scene_anim")
    val floatOffset by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dua_scene_float"
    )
    val shimmer by infinite.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dua_scene_shimmer"
    )

    Canvas(
        modifier = modifier.semantics { contentDescription = "مشهد مصوّر للدعاء" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val u = minOf(w, h) / 140f

        // هالة خلفية دائرية دافئة
        val haloColor = when (sceneType) {
            DuaSceneType.MOON_LANTERN -> Color(0xFF14B8A6)
            DuaSceneType.PARENTS_HEART -> Color(0xFFF59E0B)
            DuaSceneType.MORNING_SUN, DuaSceneType.WAKE_UP_WINDOW -> Color(0xFFF5B731)
            else -> Color(0xFF10B981)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    haloColor.copy(alpha = if (isDarkMode) 0.28f * shimmer else 0.22f * shimmer),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = 66f * u
            ),
            radius = 66f * u,
            center = Offset(cx, cy)
        )

        translate(top = floatOffset * u * 0.65f) {
            when (sceneType) {
                DuaSceneType.MORNING_SUN -> drawMorningSunScene(cx, cy, u, shimmer)
                DuaSceneType.WAKE_UP_WINDOW -> drawWakeUpWindowScene(cx, cy, u, shimmer)
                DuaSceneType.FOOD_TABLE -> drawFoodTableScene(cx, cy, u)
                DuaSceneType.AFTER_FOOD_GRATITUDE -> drawAfterFoodScene(cx, cy, u, shimmer)
                DuaSceneType.LEAVE_HOME_DOOR -> drawDoorStepScene(cx, cy, u, entering = false)
                DuaSceneType.WARM_HOME -> drawWarmHomeScene(cx, cy, u)
                DuaSceneType.SCHOOL_BAG -> drawSchoolBagScene(cx, cy, u)
                DuaSceneType.KNOWLEDGE_BOOK -> drawKnowledgeBookScene(cx, cy, u, shimmer)
                DuaSceneType.MOON_LANTERN -> drawMoonLanternScene(cx, cy, u, shimmer)
                DuaSceneType.PARENTS_HEART -> drawParentsHeartScene(cx, cy, u, shimmer)
                DuaSceneType.SCHOOL_BUS -> drawSchoolBusScene(cx, cy, u)
                DuaSceneType.BLESSING_SPARK -> drawBlessingSparkScene(cx, cy, u, shimmer)
            }
        }
    }
}

/**
 * مشاهد فيكتور 3D معبّرة مرسومة بـ Compose Canvas للمواقف التربوية الـ 10 في محطة «أخلاقي الجميلة».
 */
@Composable
fun EtiquetteSceneIllustration3D(
    sceneType: EtiquetteSceneType,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "etiquette_scene_anim")
    val floatOffset by infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "etiquette_scene_float"
    )
    val glow by infinite.animateFloat(
        initialValue = 0.80f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "etiquette_scene_glow"
    )

    Canvas(
        modifier = modifier.semantics { contentDescription = "مشهد مصوّر للموقف التربوي" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val u = minOf(w, h) / 140f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF5B731).copy(alpha = if (isDarkMode) 0.26f * glow else 0.22f * glow),
                    Color(0xFF10B981).copy(alpha = if (isDarkMode) 0.14f else 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = 65f * u
            ),
            radius = 65f * u,
            center = Offset(cx, cy)
        )

        translate(top = floatOffset * u * 0.6f) {
            when (sceneType) {
                EtiquetteSceneType.HONESTY_CROWN -> drawHonestyCrownScene(cx, cy, u, glow)
                EtiquetteSceneType.TRUST_PENCIL -> drawTrustPencilScene(cx, cy, u)
                EtiquetteSceneType.PARENTS_CARE -> drawParentsHeartScene(cx, cy, u, glow)
                EtiquetteSceneType.TEACHER_BOARD -> drawTeacherBoardScene(cx, cy, u)
                EtiquetteSceneType.CLEAN_CLASSROOM -> drawCleanBinScene(cx, cy, u, glow)
                EtiquetteSceneType.SMILE_GREETING -> drawSmileSunScene(cx, cy, u, glow)
                EtiquetteSceneType.HELPING_FRIEND -> drawHelpingBooksScene(cx, cy, u)
                EtiquetteSceneType.KINDNESS_NATURE -> drawKindnessNatureScene(cx, cy, u, glow)
                EtiquetteSceneType.RESPECT_OTHERS -> drawRespectKindWordScene(cx, cy, u, glow)
                EtiquetteSceneType.PERMISSION_DOOR -> drawDoorStepScene(cx, cy, u, entering = true)
            }
        }
    }
}

// =================================================================================================
// رسومات مشاهد الأدعية الـ 12 والمواقف الـ 10 (Compose Canvas 3D)
// =================================================================================================

private fun DrawScope.drawMorningSunScene(cx: Float, cy: Float, u: Float, shimmer: Float) {
    // أشعة شمس ذهبية ناعمة
    for (i in 0 until 10) {
        val angle = (i * 36.0) * (PI / 180.0)
        val inner = 27f * u
        val outer = (39f + (i % 2) * 5f) * u
        drawLine(
            color = Color(0xFFF5B731).copy(alpha = 0.85f * shimmer),
            start = Offset(cx + cos(angle).toFloat() * inner, cy - 4f * u + sin(angle).toFloat() * inner),
            end = Offset(cx + cos(angle).toFloat() * outer, cy - 4f * u + sin(angle).toFloat() * outer),
            strokeWidth = 4.2f * u,
            cap = StrokeCap.Round
        )
    }
    // قرص الشمس ثلاثي الأبعاد
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706)),
            center = Offset(cx - 7f * u, cy - 11f * u),
            radius = 30f * u
        ),
        radius = 23f * u,
        center = Offset(cx, cy - 4f * u)
    )
    // سحابة صباحية ناعمة
    drawCloud3D(cx - 24f * u, cy + 20f * u, 1.0f * u)
    drawCloud3D(cx + 26f * u, cy + 16f * u, 0.82f * u)
}

private fun DrawScope.drawCloud3D(x: Float, y: Float, u: Float) {
    val cloudColor = Color(0xFFFFFDF8)
    drawCircle(color = cloudColor.copy(alpha = 0.94f), radius = 12f * u, center = Offset(x - 10f * u, y))
    drawCircle(color = cloudColor, radius = 15f * u, center = Offset(x + 2f * u, y - 4f * u))
    drawCircle(color = cloudColor.copy(alpha = 0.94f), radius = 11f * u, center = Offset(x + 15f * u, y))
}

private fun DrawScope.drawWakeUpWindowScene(cx: Float, cy: Float, u: Float, shimmer: Float) {
    val arch = Path().apply {
        moveTo(cx - 30f * u, cy + 32f * u)
        lineTo(cx - 30f * u, cy - 6f * u)
        cubicTo(cx - 30f * u, cy - 36f * u, cx + 30f * u, cy - 36f * u, cx + 30f * u, cy - 6f * u)
        lineTo(cx + 30f * u, cy + 32f * u)
        close()
    }
    drawPath(
        path = arch,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFFFEF08A), Color(0xFFFDE68A)),
            startY = cy - 34f * u,
            endY = cy + 32f * u
        )
    )
    // شمس الشروق داخل النافذة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFF59E0B)),
            center = Offset(cx, cy + 12f * u),
            radius = 22f * u * shimmer
        ),
        radius = 18f * u,
        center = Offset(cx, cy + 14f * u)
    )
    // إطار النافذة الذهبي-الزمردي
    drawPath(
        path = arch,
        color = Color(0xFF065F46),
        style = Stroke(width = 4.5f * u, join = StrokeJoin.Round)
    )
    drawLine(
        color = Color(0xFF065F46),
        start = Offset(cx, cy - 30f * u),
        end = Offset(cx, cy + 32f * u),
        strokeWidth = 3f * u
    )
    drawLine(
        color = Color(0xFF065F46),
        start = Offset(cx - 30f * u, cy + 4f * u),
        end = Offset(cx + 30f * u, cy + 4f * u),
        strokeWidth = 3f * u
    )
    drawRoundRect(
        color = Color(0xFFD97706),
        topLeft = Offset(cx - 36f * u, cy + 30f * u),
        size = Size(72f * u, 7f * u),
        cornerRadius = CornerRadius(4f * u, 4f * u)
    )
}

private fun DrawScope.drawFoodTableScene(cx: Float, cy: Float, u: Float) {
    // صحن طعام ثلاثي الأبعاد دافئ
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFDF6), Color(0xFFE5E7EB)),
            startY = cy + 6f * u,
            endY = cy + 32f * u
        ),
        topLeft = Offset(cx - 38f * u, cy + 10f * u),
        size = Size(76f * u, 24f * u)
    )
    // وعاء زمردي أنيق
    val bowl = Path().apply {
        moveTo(cx - 28f * u, cy + 2f * u)
        lineTo(cx + 28f * u, cy + 2f * u)
        cubicTo(cx + 24f * u, cy + 26f * u, cx - 24f * u, cy + 26f * u, cx - 28f * u, cy + 2f * u)
        close()
    }
    drawPath(
        path = bowl,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF14B8A6), Color(0xFF065F46)),
            startY = cy,
            endY = cy + 26f * u
        )
    )
    // تفاحة حمراء لامعة وتمرتان
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFCA5A5), Color(0xFFEF4444), Color(0xFFB91C1C)),
            center = Offset(cx - 12f * u, cy - 8f * u),
            radius = 16f * u
        ),
        radius = 12f * u,
        center = Offset(cx - 8f * u, cy - 4f * u)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF92400E)),
            center = Offset(cx + 12f * u, cy - 4f * u),
            radius = 12f * u
        ),
        radius = 9f * u,
        center = Offset(cx + 14f * u, cy - 2f * u)
    )
    // بخار طعام ناعم
    for (dx in listOf(-10f, 4f, 18f)) {
        val steam = Path().apply {
            moveTo(cx + dx * u, cy - 18f * u)
            quadraticTo(cx + (dx - 5f) * u, cy - 26f * u, cx + dx * u, cy - 34f * u)
        }
        drawPath(
            path = steam,
            color = Color(0xFFF5B731).copy(alpha = 0.72f),
            style = Stroke(width = 2.6f * u, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawAfterFoodScene(cx: Float, cy: Float, u: Float, shimmer: Float) {
    // إكليل شكر وحمد ذهبي متوهّج
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A), Color(0xFFD97706)),
            center = Offset(cx - 6f * u, cy - 6f * u),
            radius = 38f * u
        ),
        radius = 31f * u,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFF065F46),
        radius = 23f * u,
        center = Offset(cx, cy)
    )
    drawSculptedHeart(cx, cy + 2f * u, 13f * u, Color(0xFFFEF08A), Color(0xFFF59E0B))
    // نقاط لمعان لطيفة حول الوسام
    for (i in 0 until 6) {
        val a = (i * 60.0) * (PI / 180.0)
        drawCircle(
            color = Color(0xFFF5B731).copy(alpha = 0.85f * shimmer),
            radius = 3.2f * u,
            center = Offset(cx + cos(a).toFloat() * 40f * u, cy + sin(a).toFloat() * 40f * u)
        )
    }
}

private fun DrawScope.drawDoorStepScene(cx: Float, cy: Float, u: Float, entering: Boolean) {
    // إطار باب مقوّس خشبي 3D
    val frame = Path().apply {
        moveTo(cx - 24f * u, cy + 34f * u)
        lineTo(cx - 24f * u, cy - 12f * u)
        cubicTo(cx - 24f * u, cy - 36f * u, cx + 24f * u, cy - 36f * u, cx + 24f * u, cy - 12f * u)
        lineTo(cx + 24f * u, cy + 34f * u)
        close()
    }
    drawPath(
        path = frame,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFD97706), Color(0xFF92400E), Color(0xFF78350F)),
            startY = cy - 34f * u,
            endY = cy + 34f * u
        )
    )
    drawPath(
        path = frame,
        color = Color(0xFFFDE68A),
        style = Stroke(width = 2.4f * u, join = StrokeJoin.Round)
    )
    // مقبض ذهبي لامع
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731)),
            center = Offset(cx - 11f * u, cy + 4f * u),
            radius = 6f * u
        ),
        radius = 4.6f * u,
        center = Offset(cx - 10f * u, cy + 5f * u)
    )
    // حلقات استئذان أو طريق نور ذهبي
    if (entering) {
        for (rMult in listOf(1.6f, 2.5f)) {
            drawArc(
                color = Color(0xFF10B981).copy(alpha = 0.72f),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx + 12f * u - 8f * u * rMult, cy - 6f * u - 8f * u * rMult),
                size = Size(16f * u * rMult, 16f * u * rMult),
                style = Stroke(width = 2.4f * u, cap = StrokeCap.Round)
            )
        }
    } else {
        // ممر نور ذهبي من أمام الباب
        val pathRay = Path().apply {
            moveTo(cx - 18f * u, cy + 34f * u)
            lineTo(cx + 18f * u, cy + 34f * u)
            lineTo(cx + 34f * u, cy + 48f * u)
            lineTo(cx - 34f * u, cy + 48f * u)
            close()
        }
        drawPath(
            path = pathRay,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.7f), Color.Transparent),
                startY = cy + 34f * u,
                endY = cy + 48f * u
            )
        )
    }
}

private fun DrawScope.drawWarmHomeScene(cx: Float, cy: Float, u: Float) {
    // جسم البيت الدافئ
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFDF6), Color(0xFFFEF3C7)),
            startY = cy - 4f * u,
            endY = cy + 34f * u
        ),
        topLeft = Offset(cx - 30f * u, cy - 2f * u),
        size = Size(60f * u, 36f * u),
        cornerRadius = CornerRadius(8f * u, 8f * u)
    )
    // سقف زمردي 3D
    val roof = Path().apply {
        moveTo(cx - 38f * u, cy + 2f * u)
        lineTo(cx, cy - 32f * u)
        lineTo(cx + 38f * u, cy + 2f * u)
        close()
    }
    drawPath(
        path = roof,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF10B981), Color(0xFF065F46)),
            startY = cy - 32f * u,
            endY = cy + 2f * u
        )
    )
    // باب دافئ ونافذة مضيئة
    drawRoundRect(
        color = Color(0xFFD97706),
        topLeft = Offset(cx - 8f * u, cy + 12f * u),
        size = Size(16f * u, 22f * u),
        cornerRadius = CornerRadius(6f * u, 6f * u)
    )
    drawCircle(
        color = Color(0xFFFDE047),
        radius = 6f * u,
        center = Offset(cx + 16f * u, cy + 12f * u)
    )
    drawSculptedHeart(cx, cy - 11f * u, 7f * u, Color(0xFFFEF08A), Color(0xFFF59E0B))
}

private fun DrawScope.drawSchoolBagScene(cx: Float, cy: Float, u: Float) {
    // مقبض الحقيبة
    drawArc(
        color = Color(0xFF065F46),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - 14f * u, cy - 38f * u),
        size = Size(28f * u, 22f * u),
        style = Stroke(width = 4.5f * u, cap = StrokeCap.Round)
    )
    // جسم الحقيبة المدرسية 3D
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF14B8A6), Color(0xFF0F766E), Color(0xFF065F46)),
            startY = cy - 26f * u,
            endY = cy + 34f * u
        ),
        topLeft = Offset(cx - 28f * u, cy - 24f * u),
        size = Size(56f * u, 58f * u),
        cornerRadius = CornerRadius(16f * u, 16f * u)
    )
    // الغطاء العلوي الذهبي
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFF5B731)),
            startY = cy - 24f * u,
            endY = cy + 2f * u
        ),
        topLeft = Offset(cx - 28f * u, cy - 24f * u),
        size = Size(56f * u, 24f * u),
        cornerRadius = CornerRadius(14f * u, 14f * u)
    )
    // جيب أمامي وأبازيم ذهبية
    drawRoundRect(
        color = Color(0xFFFFFDF6).copy(alpha = 0.22f),
        topLeft = Offset(cx - 18f * u, cy + 8f * u),
        size = Size(36f * u, 18f * u),
        cornerRadius = CornerRadius(8f * u, 8f * u)
    )
    drawCircle(color = Color(0xFF78350F), radius = 3.5f * u, center = Offset(cx - 12f * u, cy - 4f * u))
    drawCircle(color = Color(0xFF78350F), radius = 3.5f * u, center = Offset(cx + 12f * u, cy - 4f * u))
}

private fun DrawScope.drawKnowledgeBookScene(cx: Float, cy: Float, u: Float, shimmer: Float) {
    // كتاب علم مفتوح يفيض نوراً ذهبياً
    val leftPage = Path().apply {
        moveTo(cx - 36f * u, cy - 8f * u)
        quadraticTo(cx - 16f * u, cy - 16f * u, cx, cy - 4f * u)
        lineTo(cx, cy + 26f * u)
        quadraticTo(cx - 18f * u, cy + 16f * u, cx - 34f * u, cy + 22f * u)
        close()
    }
    val rightPage = Path().apply {
        moveTo(cx + 36f * u, cy - 8f * u)
        quadraticTo(cx + 16f * u, cy - 16f * u, cx, cy - 4f * u)
        lineTo(cx, cy + 26f * u)
        quadraticTo(cx + 18f * u, cy + 16f * u, cx + 34f * u, cy + 22f * u)
        close()
    }
    drawPath(leftPage, color = Color(0xFFFFFDF6))
    drawPath(rightPage, color = Color(0xFFFEF3C7))
    drawPath(leftPage, color = Color(0xFF065F46), style = Stroke(width = 2.4f * u, join = StrokeJoin.Round))
    drawPath(rightPage, color = Color(0xFF065F46), style = Stroke(width = 2.4f * u, join = StrokeJoin.Round))

    // ذرات نور علمية متصاعدة فوق الكتاب
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731).copy(alpha = 0.8f * shimmer), Color.Transparent),
            center = Offset(cx, cy - 24f * u),
            radius = 18f * u
        ),
        radius = 18f * u,
        center = Offset(cx, cy - 24f * u)
    )
    drawCircle(color = Color(0xFFFEF08A), radius = 4f * u, center = Offset(cx - 16f * u, cy - 26f * u))
    drawCircle(color = Color(0xFF6EE7B7), radius = 3.5f * u, center = Offset(cx + 18f * u, cy - 22f * u))
}

private fun DrawScope.drawMoonLanternScene(cx: Float, cy: Float, u: Float, shimmer: Float) {
    // هلال ذهبي 3D
    val moonC = Offset(cx - 14f * u, cy - 12f * u)
    val moonR = 20f * u
    val outer = Path().apply {
        addOval(Rect(moonC.x - moonR, moonC.y - moonR, moonC.x + moonR, moonC.y + moonR))
    }
    val cut = Path().apply {
        addOval(Rect(moonC.x - moonR * 0.35f, moonC.y - moonR * 1.1f, moonC.x + moonR * 1.4f, moonC.y + moonR * 0.7f))
    }
    val crescent = Path.combine(PathOperation.Difference, outer, cut)
    drawPath(
        path = crescent,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFF5B731), Color(0xFFD97706)),
            center = Offset(moonC.x - 6f * u, moonC.y),
            radius = moonR * 1.5f
        )
    )
    // فانوس مضيء 3D بجانب الهلال
    val lx = cx + 16f * u
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFEF08A).copy(alpha = shimmer), Color(0xFF2DD4BF)),
            center = Offset(lx, cy + 8f * u),
            radius = 18f * u
        ),
        topLeft = Offset(lx - 13f * u, cy - 6f * u),
        size = Size(26f * u, 28f * u),
        cornerRadius = CornerRadius(6f * u, 6f * u)
    )
    drawRoundRect(
        color = Color(0xFF065F46),
        topLeft = Offset(lx - 13f * u, cy - 6f * u),
        size = Size(26f * u, 28f * u),
        cornerRadius = CornerRadius(6f * u, 6f * u),
        style = Stroke(width = 2.4f * u)
    )
    drawRoundRect(
        color = Color(0xFFD97706),
        topLeft = Offset(lx - 15f * u, cy + 22f * u),
        size = Size(30f * u, 6f * u),
        cornerRadius = CornerRadius(3f * u, 3f * u)
    )
    drawRoundRect(
        color = Color(0xFFD97706),
        topLeft = Offset(lx - 11f * u, cy - 12f * u),
        size = Size(22f * u, 7f * u),
        cornerRadius = CornerRadius(4f * u, 4f * u)
    )
}

private fun DrawScope.drawParentsHeartScene(cx: Float, cy: Float, u: Float, shimmer: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.48f * shimmer), Color.Transparent),
            center = Offset(cx, cy),
            radius = 44f * u
        ),
        radius = 44f * u,
        center = Offset(cx, cy)
    )
    drawSculptedHeart(cx - 10f * u, cy + 2f * u, 24f * u, Color(0xFF6EE7B7), Color(0xFF065F46))
    drawSculptedHeart(cx + 12f * u, cy + 5f * u, 20f * u, Color(0xFFFEF08A), Color(0xFFD97706))
}

private fun DrawScope.drawSchoolBusScene(cx: Float, cy: Float, u: Float) {
    // جسم الحافلة الـ 3D
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706)),
            startY = cy - 22f * u,
            endY = cy + 22f * u
        ),
        topLeft = Offset(cx - 42f * u, cy - 18f * u),
        size = Size(84f * u, 36f * u),
        cornerRadius = CornerRadius(12f * u, 12f * u)
    )
    // النوافذ الزجاجية الزرقاء اللامعة
    for (i in 0..2) {
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(cx - 33f * u + i * 24f * u, cy - 11f * u),
            size = Size(18f * u, 14f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u)
        )
    }
    // شريط زمردي أنيق
    drawRect(
        color = Color(0xFF065F46),
        topLeft = Offset(cx - 42f * u, cy + 7f * u),
        size = Size(84f * u, 4.5f * u)
    )
    // العجلتان
    for (wx in listOf(cx - 24f * u, cx + 24f * u)) {
        drawCircle(color = Color(0xFF1F2937), radius = 10f * u, center = Offset(wx, cy + 20f * u))
        drawCircle(color = Color(0xFFFDE68A), radius = 4.5f * u, center = Offset(wx, cy + 20f * u))
    }
}

private fun DrawScope.drawBlessingSparkScene(cx: Float, cy: Float, u: Float, shimmer: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFCCFBF1), Color(0xFF14B8A6), Color(0xFF065F46)),
            center = Offset(cx - 8f * u, cy - 8f * u),
            radius = 34f * u
        ),
        radius = 28f * u,
        center = Offset(cx, cy)
    )
    // نجمة ثمانية ذهبية مضيئة في الوسط
    drawEightPointIslamicStar(
        center = Offset(cx, cy),
        radius = 16f * u * shimmer,
        color = Color(0xFFFEF08A),
        strokeWidth = 2.4f * u
    )
}

private fun DrawScope.drawHonestyCrownScene(cx: Float, cy: Float, u: Float, glow: Float) {
    val crown = Path().apply {
        moveTo(cx - 30f * u, cy + 20f * u)
        lineTo(cx - 36f * u, cy - 12f * u)
        lineTo(cx - 14f * u, cy + 2f * u)
        lineTo(cx, cy - 24f * u)
        lineTo(cx + 14f * u, cy + 2f * u)
        lineTo(cx + 36f * u, cy - 12f * u)
        lineTo(cx + 30f * u, cy + 20f * u)
        close()
    }
    drawPath(
        path = crown,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFF5B731), Color(0xFFB45309)),
            startY = cy - 26f * u,
            endY = cy + 22f * u
        )
    )
    drawCircle(color = Color(0xFF10B981), radius = 6.5f * u, center = Offset(cx, cy + 8f * u))
    drawCircle(color = Color(0xFFFFFBEB).copy(alpha = glow), radius = 4.5f * u, center = Offset(cx, cy - 26f * u))
}

private fun DrawScope.drawTrustPencilScene(cx: Float, cy: Float, u: Float) {
    rotate(degrees = -32f, pivot = Offset(cx, cy)) {
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B)),
                startX = cx - 32f * u,
                endX = cx + 24f * u
            ),
            topLeft = Offset(cx - 30f * u, cy - 8f * u),
            size = Size(54f * u, 16f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u)
        )
        val tip = Path().apply {
            moveTo(cx + 24f * u, cy - 8f * u)
            lineTo(cx + 40f * u, cy)
            lineTo(cx + 24f * u, cy + 8f * u)
            close()
        }
        drawPath(tip, color = Color(0xFFFEF3C7))
        drawCircle(color = Color(0xFF065F46), radius = 3.5f * u, center = Offset(cx + 37f * u, cy))
        drawRoundRect(
            color = Color(0xFF10B981),
            topLeft = Offset(cx - 40f * u, cy - 8f * u),
            size = Size(11f * u, 16f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u)
        )
    }
}

private fun DrawScope.drawTeacherBoardScene(cx: Float, cy: Float, u: Float) {
    drawRoundRect(
        color = Color(0xFFB45309),
        topLeft = Offset(cx - 38f * u, cy - 26f * u),
        size = Size(76f * u, 50f * u),
        cornerRadius = CornerRadius(10f * u, 10f * u)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF065F46), Color(0xFF043B2E)),
            startY = cy - 22f * u,
            endY = cy + 20f * u
        ),
        topLeft = Offset(cx - 33f * u, cy - 21f * u),
        size = Size(66f * u, 40f * u),
        cornerRadius = CornerRadius(7f * u, 7f * u)
    )
    for (row in 0..2) {
        drawLine(
            color = Color(0xFFFEF08A).copy(alpha = 0.85f),
            start = Offset(cx - 22f * u, cy - 10f * u + row * 10f * u),
            end = Offset(cx + (20f - row * 7f) * u, cy - 10f * u + row * 10f * u),
            strokeWidth = 3f * u,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCleanBinScene(cx: Float, cy: Float, u: Float, glow: Float) {
    val bin = Path().apply {
        moveTo(cx - 22f * u, cy - 12f * u)
        lineTo(cx + 22f * u, cy - 12f * u)
        lineTo(cx + 16f * u, cy + 30f * u)
        lineTo(cx - 16f * u, cy + 30f * u)
        close()
    }
    drawPath(
        path = bin,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF10B981), Color(0xFF065F46)),
            startY = cy - 12f * u,
            endY = cy + 30f * u
        )
    )
    drawRoundRect(
        color = Color(0xFFF5B731),
        topLeft = Offset(cx - 26f * u, cy - 18f * u),
        size = Size(52f * u, 7f * u),
        cornerRadius = CornerRadius(4f * u, 4f * u)
    )
    drawCircle(
        color = Color(0xFFFFFBEB).copy(alpha = 0.9f * glow),
        radius = 8f * u,
        center = Offset(cx, cy - 30f * u)
    )
}

private fun DrawScope.drawSmileSunScene(cx: Float, cy: Float, u: Float, glow: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), Color(0xFFF59E0B)),
            center = Offset(cx - 8f * u, cy - 8f * u),
            radius = 36f * u
        ),
        radius = 29f * u,
        center = Offset(cx, cy)
    )
    // عينان باسمتان وابتسامة دافئة
    drawCircle(color = Color(0xFF451A03), radius = 3.6f * u, center = Offset(cx - 10f * u, cy - 6f * u))
    drawCircle(color = Color(0xFF451A03), radius = 3.6f * u, center = Offset(cx + 10f * u, cy - 6f * u))
    drawArc(
        color = Color(0xFF451A03),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - 14f * u, cy - 4f * u),
        size = Size(28f * u, 20f * u),
        style = Stroke(width = 3.4f * u, cap = StrokeCap.Round)
    )
    drawCircle(color = Color(0xFF10B981).copy(alpha = 0.55f * glow), radius = 4f * u, center = Offset(cx + 34f * u, cy - 22f * u))
}

private fun DrawScope.drawHelpingBooksScene(cx: Float, cy: Float, u: Float) {
    // ثلاثة كتب متراصة بألوان زمردية وذهبية وفيروزية مع قلب تعاون
    val colors = listOf(Color(0xFF065F46), Color(0xFFD97706), Color(0xFF0D9488))
    colors.forEachIndexed { idx, col ->
        val topY = cy + (12f - idx * 14f) * u
        drawRoundRect(
            color = col,
            topLeft = Offset(cx - 32f * u, topY),
            size = Size(64f * u, 13f * u),
            cornerRadius = CornerRadius(5f * u, 5f * u)
        )
        drawRect(
            color = Color(0xFFFFFDF6),
            topLeft = Offset(cx - 24f * u, topY + 3f * u),
            size = Size(48f * u, 3f * u)
        )
    }
    drawSculptedHeart(cx, cy - 26f * u, 11f * u, Color(0xFFFEF08A), Color(0xFFF59E0B))
}

private fun DrawScope.drawKindnessNatureScene(cx: Float, cy: Float, u: Float, glow: Float) {
    // أصيص نبات صغير وزهرة متفتّحة وقطرة ماء رحيمة
    val pot = Path().apply {
        moveTo(cx - 18f * u, cy + 8f * u)
        lineTo(cx + 18f * u, cy + 8f * u)
        lineTo(cx + 13f * u, cy + 32f * u)
        lineTo(cx - 13f * u, cy + 32f * u)
        close()
    }
    drawPath(pot, color = Color(0xFFD97706))
    drawLine(
        color = Color(0xFF059669),
        start = Offset(cx, cy + 8f * u),
        end = Offset(cx, cy - 16f * u),
        strokeWidth = 4f * u,
        cap = StrokeCap.Round
    )
    // بتلات زهرة ذهبية ناعمة
    for (i in 0 until 6) {
        val a = (i * 60.0) * (PI / 180.0)
        drawCircle(
            color = Color(0xFFFDE047),
            radius = 7.5f * u,
            center = Offset(cx + cos(a).toFloat() * 11f * u, cy - 18f * u + sin(a).toFloat() * 11f * u)
        )
    }
    drawCircle(color = Color(0xFF065F46), radius = 6.5f * u, center = Offset(cx, cy - 18f * u))
    // قطرة ماء لامعة
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8).copy(alpha = glow)),
            center = Offset(cx + 26f * u, cy - 14f * u),
            radius = 10f * u
        ),
        radius = 8f * u,
        center = Offset(cx + 26f * u, cy - 14f * u)
    )
}

private fun DrawScope.drawRespectKindWordScene(cx: Float, cy: Float, u: Float, glow: Float) {
    // فقاعة كلمة طيبة 3D تحمل قلباً ذهبياً
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF10B981), Color(0xFF065F46)),
            startY = cy - 26f * u,
            endY = cy + 16f * u
        ),
        topLeft = Offset(cx - 34f * u, cy - 24f * u),
        size = Size(68f * u, 42f * u),
        cornerRadius = CornerRadius(18f * u, 18f * u)
    )
    val tail = Path().apply {
        moveTo(cx - 10f * u, cy + 16f * u)
        lineTo(cx - 22f * u, cy + 30f * u)
        lineTo(cx + 2f * u, cy + 16f * u)
        close()
    }
    drawPath(tail, color = Color(0xFF065F46))
    drawSculptedHeart(cx, cy - 2f * u, 13f * u * glow, Color(0xFFFEF08A), Color(0xFFF59E0B))
}

private fun DrawScope.drawSculptedHeart(
    cx: Float,
    cy: Float,
    hs: Float,
    topColor: Color,
    bottomColor: Color
) {
    val heart = Path().apply {
        moveTo(cx, cy + hs * 0.85f)
        cubicTo(
            cx - hs * 1.15f, cy + hs * 0.16f,
            cx - hs * 1.05f, cy - hs * 0.90f,
            cx, cy - hs * 0.28f
        )
        cubicTo(
            cx + hs * 1.05f, cy - hs * 0.90f,
            cx + hs * 1.15f, cy + hs * 0.16f,
            cx, cy + hs * 0.85f
        )
        close()
    }
    drawPath(
        path = heart,
        brush = Brush.radialGradient(
            colors = listOf(topColor, bottomColor),
            center = Offset(cx - hs * 0.25f, cy - hs * 0.25f),
            radius = hs * 1.4f
        )
    )
}
