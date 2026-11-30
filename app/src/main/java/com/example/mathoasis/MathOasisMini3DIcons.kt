package com.example.mathoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * كبسولة تبويب 3D لمسية موحّدة لشريط التنقل بين النشاطين في الجزر الأربع:
 * - حافة سفلية بارزة 3.dp + لمعة زجاجية علوية شفافة + ارتداد Spring عند التبديل.
 */
@Composable
internal fun Math3DActivityTabCapsule(
    title: String,
    selected: Boolean,
    activeFill: Color,
    activeShadow: Color,
    onClick: () -> Unit,
    testTagValue: String,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            selected -> 1.0f
            else -> 0.985f
        },
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 420f),
        label = "tab_capsule_scale"
    )
    val lipHeight by animateDpAsState(
        targetValue = if (selected) (if (isPressed) 1.dp else 3.dp) else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
        label = "tab_capsule_lip"
    )
    val topOffset by animateDpAsState(
        targetValue = if (selected && isPressed) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
        label = "tab_capsule_offset"
    )

    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTagValue)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
    ) {
        // الحافة السفلية ثلاثية الأبعاد (3.dp) للتبويب النشط
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = lipHeight)
                    .clip(shape)
                    .background(activeShadow)
            )
        }

        // الوجه العلوي اللامع للكبسولة
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (selected) 3.dp else 0.dp)
                .offset(y = topOffset)
                .clip(shape)
                .background(
                    if (selected) {
                        Brush.verticalGradient(
                            colors = listOf(
                                activeFill.copy(alpha = 0.96f),
                                activeFill
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                )
        ) {
            // لمعة زجاجية بيضاء شفافة أعلى الكبسولة النشطة
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .align(Alignment.TopCenter)
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.36f),
                                    Color.White.copy(alpha = 0.04f)
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                iconContent()
                Text(
                    text = title,
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    color = if (selected) Color.White else MathWorldPalette.InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

// =========================================================================
// الجزيرة 1: قلم رصاص 3D + شبكة 4 مكعبات 3D لامعة
// =========================================================================

@Composable
internal fun Math3DPencilIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_pencil")
    val tilt by inf.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(920, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pencil_tilt"
    )
    val rot = if (active) tilt else 0f

    Canvas(modifier = modifier.semantics { contentDescription = "اكتب الرقم" }) {
        val w = size.width
        val h = size.height
        // ظل ناعم سفلي
        drawOval(
            color = Color(0xFF0F172A).copy(alpha = 0.18f),
            topLeft = Offset(w * 0.18f, h * 0.84f),
            size = Size(w * 0.64f, h * 0.14f)
        )
        rotate(degrees = -34f + rot, pivot = Offset(w * 0.5f, h * 0.5f)) {
            val bodyL = w * 0.34f
            val bodyW = w * 0.32f
            val bodyTop = h * 0.22f
            val bodyH = h * 0.46f

            // الممحاة الوردية 3D
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFDA4AF), Color(0xFFF43F5E), Color(0xFFBE123C)),
                    startX = bodyL,
                    endX = bodyL + bodyW
                ),
                topLeft = Offset(bodyL, h * 0.08f),
                size = Size(bodyW, h * 0.14f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // الطوق المعدني الفضي
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1), Color(0xFF64748B)),
                    startX = bodyL,
                    endX = bodyL + bodyW
                ),
                topLeft = Offset(bodyL, h * 0.19f),
                size = Size(bodyW, h * 0.07f)
            )
            // جسم القلم الأصفر-البرتقالي 3D
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFD97706)),
                    startX = bodyL,
                    endX = bodyL + bodyW
                ),
                topLeft = Offset(bodyL, bodyTop + h * 0.04f),
                size = Size(bodyW, bodyH)
            )
            // لمعة زجاجية بيضاء على جانب القلم
            drawRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(bodyL + bodyW * 0.14f, bodyTop + h * 0.06f),
                size = Size(bodyW * 0.22f, bodyH * 0.90f)
            )
            // الطرف الخشبي المخروطي
            val tipTop = bodyTop + h * 0.04f + bodyH
            val woodPath = Path().apply {
                moveTo(bodyL, tipTop)
                lineTo(bodyL + bodyW, tipTop)
                lineTo(bodyL + bodyW * 0.5f, h * 0.92f)
                close()
            }
            drawPath(
                path = woodPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFDE68A), Color(0xFFD99B52)),
                    startX = bodyL,
                    endX = bodyL + bodyW
                )
            )
            // سن الجرافيت
            val leadPath = Path().apply {
                moveTo(bodyL + bodyW * 0.34f, h * 0.84f)
                lineTo(bodyL + bodyW * 0.66f, h * 0.84f)
                lineTo(bodyL + bodyW * 0.5f, h * 0.92f)
                close()
            }
            drawPath(path = leadPath, color = Color(0xFF1E293B))
        }
    }
}

@Composable
internal fun Math3DCubesGridIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_cubes")
    val shimmer by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cubes_shimmer"
    )
    val s = if (active) shimmer else 1f

    Canvas(
        modifier = modifier
            .graphicsLayer { scaleX = s; scaleY = s }
            .semantics { contentDescription = "أصدقاء العشرة" }
    ) {
        val w = size.width
        val h = size.height
        val pad = w * 0.10f
        val gap = w * 0.10f
        val cell = (w - pad * 2f - gap) / 2f

        val colors = listOf(
            Triple(Color(0xFF5EEAD4), Color(0xFF14B8A6), Color(0xFF0F766E)),
            Triple(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFB45309)),
            Triple(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309)),
            Triple(Color(0xFF7DD3FC), Color(0xFF0EA5E9), Color(0xFF0369A1))
        )

        for (i in 0 until 4) {
            val r = i / 2
            val c = i % 2
            val x = pad + c * (cell + gap)
            val y = pad + r * (cell + gap)
            val (light, mid, dark) = colors[i]
            // ظل سفلي
            drawRoundRect(
                color = dark,
                topLeft = Offset(x, y + 2.dp.toPx()),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // وجه المكعب المتدرّج
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(light, mid),
                    start = Offset(x, y),
                    end = Offset(x + cell, y + cell)
                ),
                topLeft = Offset(x, y),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // لمعة زجاجية بيضاء علوية
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset(x + cell * 0.16f, y + cell * 0.12f),
                size = Size(cell * 0.54f, cell * 0.24f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

// =========================================================================
// الجزيرة 2: سلة تفاح 3D + جسر قفز 3D
// =========================================================================

@Composable
internal fun Math3DAppleBasketIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_basket")
    val bob by inf.animateFloat(
        initialValue = 0f,
        targetValue = -2.4f,
        animationSpec = infiniteRepeatable(tween(880, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "apple_bob"
    )
    val lift = if (active) bob else 0f

    Canvas(modifier = modifier.semantics { contentDescription = "سلة التفاح" }) {
        val w = size.width
        val h = size.height
        val liftPx = lift.dp.toPx()

        // ظل ناعم أسفل السلة
        drawOval(
            color = Color(0xFF0F172A).copy(alpha = 0.18f),
            topLeft = Offset(w * 0.18f, h * 0.86f),
            size = Size(w * 0.64f, h * 0.12f)
        )

        // تفاحة حمراء 3D تطلّ من داخل السلة
        val appleR = w * 0.24f
        val appleC = Offset(w * 0.50f, h * 0.38f + liftPx)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFCA5A5), Color(0xFFEF4444), Color(0xFFB91C1C)),
                center = Offset(appleC.x - appleR * 0.3f, appleC.y - appleR * 0.3f),
                radius = appleR * 1.4f
            ),
            radius = appleR,
            center = appleC
        )
        // لمعة التفاحة
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = appleR * 0.28f,
            center = Offset(appleC.x - appleR * 0.34f, appleC.y - appleR * 0.32f)
        )
        // ورقة خضراء
        drawOval(
            color = Color(0xFF22C55E),
            topLeft = Offset(appleC.x + 1.dp.toPx(), appleC.y - appleR * 1.32f),
            size = Size(w * 0.20f, h * 0.11f)
        )

        // جسم السلة الخشبية 3D المنسوجة
        val basketPath = Path().apply {
            moveTo(w * 0.14f, h * 0.52f)
            lineTo(w * 0.86f, h * 0.52f)
            lineTo(w * 0.74f, h * 0.88f)
            lineTo(w * 0.26f, h * 0.88f)
            close()
        }
        drawPath(
            path = basketPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF92400E)),
                startY = h * 0.52f,
                endY = h * 0.88f
            )
        )
        // حافة السلة البارزة
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFB45309), Color(0xFFFBBF24), Color(0xFFB45309))
            ),
            topLeft = Offset(w * 0.10f, h * 0.48f),
            size = Size(w * 0.80f, h * 0.13f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
    }
}

@Composable
internal fun Math3DJumpBridgeIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_bridge")
    val glow by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(840, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bridge_glow"
    )
    val arcAlpha = if (active) glow else 0.82f

    Canvas(modifier = modifier.semantics { contentDescription = "جسر القفز" }) {
        val w = size.width
        val h = size.height

        // ماء فيروزي ناعم في الأسفل
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF38BDF8), Color(0xFF2DD4BF), Color(0xFF38BDF8))
            ),
            topLeft = Offset(w * 0.08f, h * 0.74f),
            size = Size(w * 0.84f, h * 0.18f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )

        // جسر خشبي قوسي 3D
        val bridgePath = Path().apply {
            moveTo(w * 0.08f, h * 0.74f)
            quadraticTo(w * 0.50f, h * 0.42f, w * 0.92f, h * 0.74f)
        }
        drawPath(
            path = bridgePath,
            color = Color(0xFF92400E),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = bridgePath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFD97706), Color(0xFFFDE68A), Color(0xFFD97706))
            ),
            style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
        )

        // قوس القفزة الذهبي المضيء أعلى الجسر
        val jumpArc = Path().apply {
            moveTo(w * 0.20f, h * 0.44f)
            quadraticTo(w * 0.50f, h * 0.04f, w * 0.80f, h * 0.44f)
        }
        drawPath(
            path = jumpArc,
            color = Color(0xFFFACC15).copy(alpha = arcAlpha),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        // كرة ذهبية لامعة على قمة القوس
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFFACC15), Color(0xFFD97706)),
                center = Offset(w * 0.48f, h * 0.21f),
                radius = w * 0.13f
            ),
            radius = w * 0.11f,
            center = Offset(w * 0.50f, h * 0.24f)
        )
    }
}

// =========================================================================
// الجزيرة 3: ميزان ذهبي 3D + قاطرة 3D ببخار لطيف
// =========================================================================

@Composable
internal fun Math3DBalanceScaleIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_scale")
    val tilt by inf.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale_tilt"
    )
    val angle = if (active) tilt else 0f

    Canvas(modifier = modifier.semantics { contentDescription = "ميزان التوازن" }) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val pivotY = h * 0.30f

        // القاعدة والعمود الذهبي 3D
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF92400E), Color(0xFFFDE68A), Color(0xFFB45309))
            ),
            topLeft = Offset(cx - w * 0.26f, h * 0.80f),
            size = Size(w * 0.52f, h * 0.13f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawLine(
            brush = Brush.verticalGradient(colors = listOf(Color(0xFFFDE68A), Color(0xFFB45309))),
            start = Offset(cx, pivotY),
            end = Offset(cx, h * 0.82f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // العارضة المائلة وكفتا الميزان العموديتان
        val rad = angle * (PI / 180.0)
        val arm = w * 0.34f
        val lHook = Offset(cx - arm * cos(rad).toFloat(), pivotY - arm * sin(rad).toFloat())
        val rHook = Offset(cx + arm * cos(rad).toFloat(), pivotY + arm * sin(rad).toFloat())

        drawLine(
            brush = Brush.linearGradient(colors = listOf(Color(0xFFD97706), Color(0xFFFEF08A), Color(0xFFD97706)), start = lHook, end = rHook),
            start = lHook,
            end = rHook,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        listOf(lHook, rHook).forEach { hook ->
            val panY = hook.y + h * 0.28f
            drawLine(color = Color(0xFFB45309), start = hook, end = Offset(hook.x - w * 0.11f, panY), strokeWidth = 1.3.dp.toPx())
            drawLine(color = Color(0xFFB45309), start = hook, end = Offset(hook.x + w * 0.11f, panY), strokeWidth = 1.3.dp.toPx())
            drawArc(
                brush = Brush.verticalGradient(colors = listOf(Color(0xFFFEF08A), Color(0xFFD97706))),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(hook.x - w * 0.14f, panY - h * 0.06f),
                size = Size(w * 0.28f, h * 0.16f)
            )
        }
        drawCircle(color = Color(0xFFFEF08A), radius = 3.2.dp.toPx(), center = Offset(cx, pivotY))
    }
}

@Composable
internal fun Math3DTrainEngineIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_train")
    val puffPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "train_puff"
    )

    Canvas(modifier = modifier.semantics { contentDescription = "قطار الأرقام" }) {
        val w = size.width
        val h = size.height

        // بخار أبيض صغير ناعم يتصاعد من المدخنة عند التفعيل
        if (active) {
            val py = h * (0.28f - puffPhase * 0.20f)
            val px = w * (0.26f + puffPhase * 0.12f)
            val pr = w * (0.07f + puffPhase * 0.06f)
            drawCircle(
                color = Color.White.copy(alpha = (1f - puffPhase) * 0.90f),
                radius = pr,
                center = Offset(px, py)
            )
        }

        // مدخنة القاطرة
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(w * 0.20f, h * 0.24f),
            size = Size(w * 0.16f, h * 0.26f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        // جسم الغلاية الأحمر 3D
        drawRoundRect(
            brush = Brush.verticalGradient(colors = listOf(Color(0xFFFF8A75), Color(0xFFEF4444), Color(0xFFB91C1C))),
            topLeft = Offset(w * 0.12f, h * 0.42f),
            size = Size(w * 0.52f, h * 0.34f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        // كابينة السائق البرتقالية 3D
        drawRoundRect(
            brush = Brush.verticalGradient(colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309))),
            topLeft = Offset(w * 0.50f, h * 0.26f),
            size = Size(w * 0.38f, h * 0.50f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        // نافذة سماوية
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(w * 0.58f, h * 0.34f),
            size = Size(w * 0.22f, h * 0.18f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        // عجلتان 3D
        listOf(w * 0.28f, w * 0.70f).forEach { wx ->
            drawCircle(color = Color(0xFF1E293B), radius = w * 0.12f, center = Offset(wx, h * 0.80f))
            drawCircle(color = Color(0xFFFACC15), radius = w * 0.055f, center = Offset(wx, h * 0.80f))
        }
    }
}

// =========================================================================
// الجزيرة 4: بالونان 3D + صندوق كنز ذهبي 3D
// =========================================================================

@Composable
internal fun Math3DBalloonsPairIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_balloons")
    val floatY by inf.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(960, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "balloons_float"
    )
    val dy = if (active) floatY else 0f

    Canvas(modifier = modifier.semantics { contentDescription = "مهرجان البالونات" }) {
        val w = size.width
        val h = size.height
        val dyPx = dy.dp.toPx()

        // بالون خلفي أزرق سماوي
        val b2 = Offset(w * 0.66f, h * 0.42f - dyPx * 0.7f)
        drawLine(color = Color(0xFF64748B), start = Offset(b2.x, b2.y + h * 0.22f), end = Offset(w * 0.56f, h * 0.92f), strokeWidth = 1.3.dp.toPx())
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFBAE6FD), Color(0xFF0EA5E9), Color(0xFF0369A1)),
                center = Offset(b2.x - w * 0.08f, b2.y - h * 0.08f),
                radius = w * 0.34f
            ),
            topLeft = Offset(b2.x - w * 0.21f, b2.y - h * 0.25f),
            size = Size(w * 0.42f, h * 0.50f)
        )
        drawCircle(color = Color.White.copy(alpha = 0.65f), radius = w * 0.055f, center = Offset(b2.x - w * 0.08f, b2.y - h * 0.10f))

        // بالون أمامي وردي مرجاني
        val b1 = Offset(w * 0.36f, h * 0.36f + dyPx)
        drawLine(color = Color(0xFF64748B), start = Offset(b1.x, b1.y + h * 0.24f), end = Offset(w * 0.46f, h * 0.92f), strokeWidth = 1.4.dp.toPx())
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFBCFE8), Color(0xFFEC4899), Color(0xFFBE185D)),
                center = Offset(b1.x - w * 0.08f, b1.y - h * 0.08f),
                radius = w * 0.36f
            ),
            topLeft = Offset(b1.x - w * 0.23f, b1.y - h * 0.27f),
            size = Size(w * 0.46f, h * 0.54f)
        )
        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = w * 0.06f, center = Offset(b1.x - w * 0.09f, b1.y - h * 0.11f))
    }
}

@Composable
internal fun Math3DTreasureChestIcon(
    active: Boolean,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_chest")
    val glow by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "chest_glow"
    )

    Canvas(modifier = modifier.semantics { contentDescription = "صندوق الكنز والأنماط" }) {
        val w = size.width
        val h = size.height

        // لمعة ضوء ذهبية علوية خفيفة
        if (active) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFEF08A).copy(alpha = glow), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.24f),
                    radius = w * 0.44f
                ),
                radius = w * 0.44f,
                center = Offset(w * 0.5f, h * 0.24f)
            )
        }

        // جسم الصندوق الخشبي 3D
        drawRoundRect(
            brush = Brush.verticalGradient(colors = listOf(Color(0xFFD97706), Color(0xFF92400E), Color(0xFF78350F))),
            topLeft = Offset(w * 0.12f, h * 0.34f),
            size = Size(w * 0.76f, h * 0.54f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        // حدود وشرائط ذهبية
        drawRoundRect(
            color = Color(0xFFFACC15),
            topLeft = Offset(w * 0.12f, h * 0.34f),
            size = Size(w * 0.76f, h * 0.54f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        drawLine(
            color = Color(0xFFFDE68A),
            start = Offset(w * 0.12f, h * 0.54f),
            end = Offset(w * 0.88f, h * 0.54f),
            strokeWidth = 2.dp.toPx()
        )
        // قفل ذهبي في المنتصف
        drawRoundRect(
            brush = Brush.verticalGradient(colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))),
            topLeft = Offset(w * 0.42f, h * 0.46f),
            size = Size(w * 0.16f, h * 0.20f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

// =========================================================================
// أيقونات الأزرار المساعدة 3D (تلميح، استمع، مسح، أنهيت الكتابة، ترس الإعدادات، جرس المؤثرات، الاهتزاز)
// =========================================================================

@Composable
internal fun Math3DLightbulbHintIcon(
    modifier: Modifier = Modifier.size(22.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_bulb")
    val glow by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bulb_glow"
    )

    Canvas(modifier = modifier.semantics { contentDescription = "تلميح بصري" }) {
        val w = size.width
        val h = size.height
        val bulbCenter = Offset(w * 0.5f, h * 0.42f)
        val bulbR = w * 0.30f

        // هالة توهج ذهبية دافئة
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A).copy(alpha = glow * 0.72f), Color.Transparent),
                center = bulbCenter,
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = bulbCenter
        )
        // زجاج المصباح الذهبي 3D
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFFEF08A), Color(0xFFF59E0B)),
                center = Offset(bulbCenter.x - bulbR * 0.28f, bulbCenter.y - bulbR * 0.28f),
                radius = bulbR * 1.45f
            ),
            radius = bulbR,
            center = bulbCenter
        )
        drawCircle(
            color = Color(0xFFB45309).copy(alpha = 0.55f),
            radius = bulbR,
            center = bulbCenter,
            style = Stroke(width = 1.2.dp.toPx())
        )
        // قاعدة المصباح المعدنية
        drawRoundRect(
            brush = Brush.horizontalGradient(colors = listOf(Color(0xFF64748B), Color(0xFFE2E8F0), Color(0xFF475569))),
            topLeft = Offset(w * 0.36f, h * 0.68f),
            size = Size(w * 0.28f, h * 0.19f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        // لمعة علوية
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = bulbR * 0.24f,
            center = Offset(bulbCenter.x - bulbR * 0.30f, bulbCenter.y - bulbR * 0.28f)
        )
    }
}

@Composable
internal fun Math3DSpeakerWaveIcon(
    active: Boolean = true,
    muted: Boolean = false,
    modifier: Modifier = Modifier.size(22.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_speaker")
    val wave by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(780, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "speaker_wave"
    )

    Canvas(modifier = modifier.semantics { contentDescription = "الصوت" }) {
        val w = size.width
        val h = size.height

        // جسم السماعة الأزرق-السماوي 3D
        val bodyPath = Path().apply {
            moveTo(w * 0.14f, h * 0.36f)
            lineTo(w * 0.34f, h * 0.36f)
            lineTo(w * 0.56f, h * 0.18f)
            lineTo(w * 0.56f, h * 0.82f)
            lineTo(w * 0.34f, h * 0.64f)
            lineTo(w * 0.14f, h * 0.64f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = if (muted) {
                    listOf(Color(0xFFCBD5E1), Color(0xFF64748B))
                } else {
                    listOf(Color(0xFFBAE6FD), Color(0xFF0284C7), Color(0xFF075985))
                }
            )
        )
        drawPath(
            path = bodyPath,
            color = Color.White.copy(alpha = 0.72f),
            style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
        )

        if (muted) {
            drawLine(
                color = Color(0xFFEF4444),
                start = Offset(w * 0.64f, h * 0.34f),
                end = Offset(w * 0.90f, h * 0.66f),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFEF4444),
                start = Offset(w * 0.90f, h * 0.34f),
                end = Offset(w * 0.64f, h * 0.66f),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            val w1Alpha = if (active) wave else 0.85f
            val w2Alpha = if (active) (1.35f - wave).coerceIn(0.25f, 1f) else 0.65f
            drawArc(
                color = Color.White.copy(alpha = w1Alpha),
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(w * 0.42f, h * 0.28f),
                size = Size(w * 0.30f, h * 0.44f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFFEF08A).copy(alpha = w2Alpha),
                startAngle = -46f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(w * 0.48f, h * 0.16f),
                size = Size(w * 0.42f, h * 0.68f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun Math3DClearRefreshIcon(
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier.semantics { contentDescription = "مسح" }) {
        val w = size.width
        val h = size.height
        val pad = w * 0.16f
        // حلقة تدوير 3D بيضاء لامعة
        drawArc(
            color = Color(0xFF78350F).copy(alpha = 0.28f),
            startAngle = -55f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(pad, pad + 1.5.dp.toPx()),
            size = Size(w - pad * 2f, h - pad * 2f),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            brush = Brush.linearGradient(colors = listOf(Color.White, Color(0xFFFEF08A))),
            startAngle = -55f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        // رأس سهم واضح
        val arrow = Path().apply {
            moveTo(w * 0.64f, h * 0.10f)
            lineTo(w * 0.86f, h * 0.26f)
            lineTo(w * 0.62f, h * 0.36f)
            close()
        }
        drawPath(path = arrow, color = Color.White)
    }
}

@Composable
internal fun Math3DCheckBadgeIcon(
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier.semantics { contentDescription = "أنهيت الكتابة" }) {
        val w = size.width
        val h = size.height
        val r = min(w, h) * 0.44f
        val c = Offset(w * 0.5f, h * 0.5f)
        // ظل خفيف
        drawCircle(color = Color(0xFF065F46), radius = r, center = Offset(c.x, c.y + 1.5.dp.toPx()))
        // قرص أخضر زمردي 3D لامع
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF86EFAC), Color(0xFF22C55E), Color(0xFF15803D)),
                center = Offset(c.x - r * 0.3f, c.y - r * 0.3f),
                radius = r * 1.4f
            ),
            radius = r,
            center = c
        )
        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = r, center = c, style = Stroke(width = 1.4.dp.toPx()))
        // شارة صح بيضاء عريضة
        val check = Path().apply {
            moveTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.66f)
            lineTo(w * 0.72f, h * 0.36f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun Math3DSettingsGearIcon(
    spinTrigger: Int = 0,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val rotation by animateFloatAsState(
        targetValue = spinTrigger * 90f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 220f),
        label = "gear_3d_spin"
    )

    Canvas(modifier = modifier.semantics { contentDescription = "إعدادات الصوت" }) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        val outerR = min(w, h) * 0.45f
        val innerR = outerR * 0.70f

        rotate(degrees = rotation, pivot = c) {
            val gearPath = Path()
            val teeth = 8
            for (i in 0 until teeth * 2) {
                val a = i * (PI / teeth)
                val r = if (i % 2 == 0) outerR else innerR
                val x = c.x + (cos(a) * r).toFloat()
                val y = c.y + (sin(a) * r).toFloat()
                if (i == 0) gearPath.moveTo(x, y) else gearPath.lineTo(x, y)
            }
            gearPath.close()

            // ظل سفلي
            drawPath(path = gearPath, color = Color(0xFF0E7490).copy(alpha = 0.35f))
            // جسم الترس المعدني-الفيروزي 3D
            drawPath(
                path = gearPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFBAE6FD), Color(0xFF0EA5E9), Color(0xFF0369A1)),
                    center = Offset(c.x - outerR * 0.25f, c.y - outerR * 0.25f),
                    radius = outerR * 1.4f
                )
            )
            drawPath(
                path = gearPath,
                color = Color.White.copy(alpha = 0.7f),
                style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
            )
            // ثقب المركز اللامع
            drawCircle(color = Color.White, radius = outerR * 0.32f, center = c)
            drawCircle(color = Color(0xFF0369A1), radius = outerR * 0.32f, center = c, style = Stroke(width = 1.4.dp.toPx()))
        }
    }
}

@Composable
internal fun Math3DSfxBellStarIcon(
    active: Boolean = true,
    muted: Boolean = false,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_bell")
    val swing by inf.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bell_swing"
    )
    val rot = if (active && !muted) swing else 0f

    Canvas(modifier = modifier.semantics { contentDescription = "مؤثرات الألعاب" }) {
        val w = size.width
        val h = size.height
        rotate(degrees = rot, pivot = Offset(w * 0.5f, h * 0.18f)) {
            // لسان الجرس السفلي
            drawCircle(
                color = if (muted) Color(0xFF94A3B8) else Color(0xFFB45309),
                radius = w * 0.11f,
                center = Offset(w * 0.5f, h * 0.82f)
            )
            // جسم الجرس الذهبي 3D
            val bellPath = Path().apply {
                moveTo(w * 0.50f, h * 0.16f)
                cubicTo(w * 0.24f, h * 0.18f, w * 0.22f, h * 0.56f, w * 0.14f, h * 0.72f)
                lineTo(w * 0.86f, h * 0.72f)
                cubicTo(w * 0.78f, h * 0.56f, w * 0.76f, h * 0.18f, w * 0.50f, h * 0.16f)
                close()
            }
            drawPath(
                path = bellPath,
                brush = Brush.radialGradient(
                    colors = if (muted) {
                        listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
                    } else {
                        listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFD97706))
                    },
                    center = Offset(w * 0.38f, h * 0.34f),
                    radius = w * 0.55f
                )
            )
            drawPath(
                path = bellPath,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Round)
            )
            // لمعة صغيرة
            drawCircle(color = Color.White.copy(alpha = 0.72f), radius = w * 0.065f, center = Offset(w * 0.38f, h * 0.36f))
        }
    }
}

@Composable
internal fun Math3DHapticsPhoneIcon(
    active: Boolean = true,
    modifier: Modifier = Modifier.size(26.dp)
) {
    val inf = rememberInfiniteTransition(label = "icon_3d_haptics")
    val buzz by inf.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haptics_buzz"
    )
    val rot = if (active) buzz else 0f

    Canvas(modifier = modifier.semantics { contentDescription = "الاهتزاز اللطيف" }) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        rotate(degrees = rot, pivot = c) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (active) listOf(Color(0xFFC4B5FD), Color(0xFF8B5CF6), Color(0xFF6D28D9)) else listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
                ),
                topLeft = Offset(w * 0.28f, h * 0.14f),
                size = Size(w * 0.44f, h * 0.72f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.34f, h * 0.24f),
                size = Size(w * 0.32f, h * 0.44f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
        if (active) {
            drawArc(
                color = Color(0xFF8B5CF6),
                startAngle = 140f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(w * 0.06f, h * 0.24f),
                size = Size(w * 0.24f, h * 0.52f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF8B5CF6),
                startAngle = -40f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(w * 0.70f, h * 0.24f),
                size = Size(w * 0.24f, h * 0.52f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
