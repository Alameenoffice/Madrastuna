package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

@Composable
fun ExecutiveOfflineScreen(
    isCheckingNow: Boolean,
    isUserLoggedIn: Boolean,
    onRetryConnection: () -> Unit,
    onOpenOfflineReadingOasis: () -> Unit,
    showReadingOasisOption: Boolean = true,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val brand = scheme.primary
    val sheetBg = if (isDark) Color(0xFF0E1D19) else Color.White
    val ink = if (isDark) Color(0xFFECFDF5) else Color(0xFF0A2E24)
    val sub = if (isDark) Color(0xFF9EB5AC) else Color(0xFF64748B)
    val haptic = LocalHapticFeedback.current
    val inter = remember { MutableInteractionSource() }
    val pressed by inter.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "bs")
    val drift by rememberInfiniteTransition(label = "pl").animateFloat(
        0f, if (isCheckingNow) 0f else 4f,
        infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pd"
    )
    Box(
        modifier = modifier.fillMaxSize().background(Color.Black.copy(alpha = if (isDark) 0.62f else 0.45f))
            .pointerInput(Unit) { detectTapGestures {} }.testTag("network_connectivity_guard_banner"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).pointerInput(Unit) { detectTapGestures {} },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = sheetBg, shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DisconnectedPlugIllustration(brand, ink, sheetBg, drift, Modifier.width(256.dp).height(156.dp))
                Spacer(Modifier.height(14.dp))
                Text("تحقق من اتصالك", color = ink, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text("يرجى التحقق من اتصال بيانات الهاتف\nأو Wi-Fi. والمحاولة مرة أخرى.", color = sub, fontSize = 15.sp, lineHeight = 23.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(26.dp))
                Button(
                    onClick = { if (!isCheckingNow) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRetryConnection() } },
                    enabled = !isCheckingNow, interactionSource = inter, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(brand, Color.White, brand.copy(alpha = 0.72f), Color.White),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).graphicsLayer { scaleX = scale
                    scaleY = scale }.testTag("network_retry_sync_button")
                ) {
                    if (isCheckingNow) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.4.dp, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("جاري التحقق...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("لنحاول مرة أخرى", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (isUserLoggedIn && showReadingOasisOption) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenOfflineReadingOasis() },
                        shape = CircleShape, border = BorderStroke(1.dp, brand.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(brand.copy(alpha = if (isDark) 0.14f else 0.08f), if (isDark) Color(0xFF6EE7B7) else brand),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("offline_open_reading_oasis_button")
                    ) {
                        Text("متابعة واحة القراءة بدون إنترنت", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DisconnectedPlugIllustration(accent: Color, ink: Color, fill: Color, drift: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = minOf(size.width / 280f, size.height / 170f)
        val ox = (size.width - 280f * u) / 2f
        val oy = (size.height - 170f * u) / 2f
        fun px(x: Float) = ox + x * u
        fun py(y: Float) = oy + y * u
        val st = Stroke(3.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val sh = ink.copy(alpha = 0.14f)
        val shSt = Stroke(3.2f * u, cap = StrokeCap.Round)
        val tk = Stroke(2.4f * u, cap = StrokeCap.Round)
        fun portal(cx: Float, cy: Float, isRight: Boolean) = rotate(-16f, Offset(px(cx), py(cy))) {
            drawOval(accent, Offset(px(cx - 14f), py(cy - 43f)), Size(28f * u, 86f * u))
            drawOval(Color.Black.copy(alpha = 0.24f), Offset(px(cx + if (isRight) -9f else -1f), py(cy - 31f)), Size(10f * u, 62f * u))
            drawOval(ink, Offset(px(cx - 14f), py(cy - 43f)), Size(28f * u, 86f * u), style = st)
        }
        portal(44f, 88f, false)
        portal(236f, 114f, true)
        val lx = 116f - drift
        val ly = 52f - drift * 0.4f
        drawPath(Path().apply {
            moveTo(px(45f), py(79.5f))
            cubicTo(px(72f), py(108f), px(88f), py(32f), px(lx + 2.3f), py(ly - 5.7f))
            lineTo(px(lx - 2.3f), py(ly + 5.7f))
            cubicTo(px(85f), py(45f), px(70f), py(121f), px(45f), py(92.5f))
            close()
        }, fill)
        drawPath(Path().apply { moveTo(px(47f), py(89.5f))
        cubicTo(px(71f), py(117f), px(86f), py(41f), px(lx - 1.5f), py(ly + 3.2f)) }, sh, style = shSt)
        drawPath(Path().apply {
            moveTo(px(45f), py(79.5f))
            cubicTo(px(72f), py(108f), px(88f), py(32f), px(lx + 2.3f), py(ly - 5.7f))
            moveTo(px(45f), py(92.5f))
            cubicTo(px(70f), py(121f), px(85f), py(45f), px(lx - 2.3f), py(ly + 5.7f))
        }, ink, style = st)
        rotate(22f, Offset(px(lx), py(ly))) {
            val c = Path().apply { moveTo(px(lx - 2f), py(ly - 7.5f))
            lineTo(px(lx + 8f), py(ly - 9f))
            lineTo(px(lx + 8f), py(ly + 9f))
            lineTo(px(lx - 2f), py(ly + 7.5f))
            close() }
            drawPath(c, fill)
            drawPath(c, ink, style = st)
            val b = Path().apply { moveTo(px(lx + 7f), py(ly - 12f))
            cubicTo(px(lx + 18f), py(ly - 21f), px(lx + 27f), py(ly - 20f), px(lx + 32f), py(ly - 19f))
            lineTo(px(lx + 32f), py(ly + 19f))
            cubicTo(px(lx + 27f), py(ly + 20f), px(lx + 18f), py(ly + 21f), px(lx + 7f), py(ly + 12f))
            close() }
            drawPath(b, fill)
            drawPath(Path().apply { moveTo(px(lx + 9f), py(ly + 9f))
            cubicTo(px(lx + 18f), py(ly + 16f), px(lx + 26f), py(ly + 16f), px(lx + 31f), py(ly + 15f)) }, sh, style = Stroke(5f * u, cap = StrokeCap.Round))
            drawPath(b, ink, style = st)
            drawOval(fill, Offset(px(lx + 24.5f), py(ly - 19f)), Size(15f * u, 38f * u))
            drawOval(ink, Offset(px(lx + 24.5f), py(ly - 19f)), Size(15f * u, 38f * u), style = st)
            listOf(-11.5f, 5f).forEach { dy ->
                drawRoundRect(fill, Offset(px(lx + 33f), py(ly + dy)), Size(17f * u, 6.5f * u), CornerRadius(3.2f * u))
                drawRoundRect(ink, Offset(px(lx + 33f), py(ly + dy)), Size(17f * u, 6.5f * u), CornerRadius(3.2f * u), style = st)
                drawCircle(ink, 1.3f * u, Offset(px(lx + 45.5f), py(ly + dy + 3.25f)))
            }
            drawLine(ink, Offset(px(lx + 15f), py(ly - 6f)), Offset(px(lx + 15f), py(ly + 6f)), 2f * u, StrokeCap.Round)
            drawLine(ink, Offset(px(lx + 20f), py(ly - 7f)), Offset(px(lx + 20f), py(ly + 7f)), 2f * u, StrokeCap.Round)
            drawPath(Path().apply { moveTo(px(lx + 33f), py(ly - 25f))
            lineTo(px(lx + 36f), py(ly - 31f))
            moveTo(px(lx + 41f), py(ly - 20f))
            lineTo(px(lx + 47f), py(ly - 24f))
            moveTo(px(lx + 33f), py(ly + 25f))
            lineTo(px(lx + 36f), py(ly + 31f)) }, ink, style = tk)
        }
        val rx = 162f + drift
        val ry = 120f + drift * 0.4f
        drawPath(Path().apply {
            moveTo(px(rx + 2.3f), py(ry - 5.7f))
            cubicTo(px(188f), py(127.8f), px(206f), py(79.8f), px(235f), py(107.8f))
            lineTo(px(235f), py(120.2f))
            cubicTo(px(206f), py(92.2f), px(188f), py(140.2f), px(rx - 2.3f), py(ry + 5.7f))
            close()
        }, fill)
        drawPath(Path().apply { moveTo(px(rx - 1f), py(ry + 3.2f))
        cubicTo(px(188f), py(136f), px(206f), py(88f), px(233f), py(117f)) }, sh, style = shSt)
        drawPath(Path().apply {
            moveTo(px(rx + 2.3f), py(ry - 5.7f))
            cubicTo(px(188f), py(127.8f), px(206f), py(79.8f), px(235f), py(107.8f))
            moveTo(px(rx - 2.3f), py(ry + 5.7f))
            cubicTo(px(188f), py(140.2f), px(206f), py(92.2f), px(235f), py(120.2f))
        }, ink, style = st)
        rotate(22f, Offset(px(rx), py(ry))) {
            val c = Path().apply { moveTo(px(rx + 2f), py(ry - 7.5f))
            lineTo(px(rx - 8f), py(ry - 9f))
            lineTo(px(rx - 8f), py(ry + 9f))
            lineTo(px(rx + 2f), py(ry + 7.5f))
            close() }
            drawPath(c, fill)
            drawPath(c, ink, style = st)
            val b = Path().apply { moveTo(px(rx - 7f), py(ry - 12f))
            cubicTo(px(rx - 18f), py(ry - 21f), px(rx - 27f), py(ry - 20f), px(rx - 32f), py(ry - 19f))
            lineTo(px(rx - 32f), py(ry + 19f))
            cubicTo(px(rx - 27f), py(ry + 20f), px(rx - 18f), py(ry + 21f), px(rx - 7f), py(ry + 12f))
            close() }
            drawPath(b, fill)
            drawPath(Path().apply { moveTo(px(rx - 9f), py(ry + 9f))
            cubicTo(px(rx - 18f), py(ry + 16f), px(rx - 26f), py(ry + 16f), px(rx - 31f), py(ry + 15f)) }, sh, style = Stroke(5f * u, cap = StrokeCap.Round))
            drawPath(b, ink, style = st)
            drawOval(fill, Offset(px(rx - 40.5f), py(ry - 19f)), Size(17f * u, 38f * u))
            drawOval(ink, Offset(px(rx - 40.5f), py(ry - 19f)), Size(17f * u, 38f * u), style = st)
            drawOval(accent.copy(alpha = 0.14f), Offset(px(rx - 37.5f), py(ry - 13.5f)), Size(11f * u, 27f * u))
            drawRoundRect(ink, Offset(px(rx - 34f), py(ry - 9.5f)), Size(4.2f * u, 6.8f * u), CornerRadius(2f * u))
            drawRoundRect(ink, Offset(px(rx - 34f), py(ry + 2.7f)), Size(4.2f * u, 6.8f * u), CornerRadius(2f * u))
            drawPath(Path().apply { moveTo(px(rx - 37f), py(ry + 23f))
            lineTo(px(rx - 41f), py(ry + 29f))
            moveTo(px(rx - 45f), py(ry + 14f))
            lineTo(px(rx - 51f), py(ry + 18f))
            moveTo(px(rx - 37f), py(ry - 23f))
            lineTo(px(rx - 40f), py(ry - 29f)) }, ink, style = tk)
        }
    }
}
