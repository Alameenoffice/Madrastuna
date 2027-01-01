package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlinx.coroutines.*

tailrec fun Context.findMadrasatiActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findMadrasatiActivity()
    else -> null
}

fun exitMadrasatiHostActivity(context: Context) {
    context.findMadrasatiActivity()?.finish()
}

@Composable
fun MadrasatiExitConfirmSheet(onConfirmExit: () -> Unit, onDismiss: () -> Unit) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sheetBg = if (isDark) Color(0xFF0F172A) else Color.White
    val primaryCol = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val primaryDeep = Color(0xFF047857)
    val titleCol = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    val bodyCol = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val cancelCol = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true, usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(0.44f))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(visible, enter = fadeIn(tween(180)) + slideInVertically(spring<IntOffset>(0.84f, Spring.StiffnessMediumLow)) { it / 2 }) {
                Surface(
                    Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) {},
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = sheetBg, shadowElevation = 24.dp
                ) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))) {
                        Canvas(Modifier.size(220.dp).align(AbsoluteAlignment.TopLeft)) {
                            val c = Offset(10.dp.toPx(), 10.dp.toPx())
                            drawCircle(primaryCol.copy(if (isDark) 0.14f else 0.09f), 148.dp.toPx(), c, style = Stroke(24.dp.toPx()))
                            drawCircle(primaryCol.copy(if (isDark) 0.18f else 0.13f), 104.dp.toPx(), c, style = Stroke(16.dp.toPx()))
                            drawCircle(Color(0xFFF59E0B).copy(if (isDark) 0.16f else 0.13f), 72.dp.toPx(), c, style = Stroke(5.dp.toPx()))
                            drawCircle(primaryDeep.copy(if (isDark) 0.16f else 0.10f), 44.dp.toPx(), c)
                        }
                        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.width(42.dp).height(4.dp).clip(RoundedCornerShape(50)).background(if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)))
                            Spacer(Modifier.height(26.dp))
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                Text("الخروج من التطبيق", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = titleCol)
                                Spacer(Modifier.height(10.dp))
                                Text("هل أنت متأكد من رغبتك في الخروج من التطبيق؟", fontSize = 17.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium, color = bodyCol)
                            }
                            Spacer(Modifier.height(28.dp))
                            Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(primaryDeep, primaryCol))).clickable(onClick = onConfirmExit), contentAlignment = Alignment.Center) {
                                Text("خروج", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                            Spacer(Modifier.height(10.dp))
                            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(46.dp)) {
                                Text("إلغاء", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cancelCol)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MadrasatiElasticPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val triggerPx = remember(density) { with(density) { 86.dp.toPx() } }
    val holdHeightPx = remember(density) { with(density) { 78.dp.toPx() } }
    val maxPullPx = remember(density) { with(density) { 168.dp.toPx() } }
    var pullOffsetPx by remember { mutableFloatStateOf(0f) }
    var triggeredHaptic by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val latestRefreshing by rememberUpdatedState(isRefreshing)
    val latestOnRefresh by rememberUpdatedState(onRefresh)

    fun animatePullTo(target: Float, damping: Float = 0.78f) {
        settleJob?.cancel()
        settleJob = scope.launch {
            Animatable(pullOffsetPx).animateTo(target, spring(damping, Spring.StiffnessMediumLow)) { pullOffsetPx = value }
        }
    }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) { if (pullOffsetPx < holdHeightPx) animatePullTo(holdHeightPx, 0.80f) }
        else { triggeredHaptic = false; if (pullOffsetPx > 0.5f) animatePullTo(0f, 0.82f) }
    }
    val nestedConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (latestRefreshing || source != NestedScrollSource.UserInput || available.y >= 0f || pullOffsetPx <= 0f) return Offset.Zero
                settleJob?.cancel()
                val cy = available.y.coerceAtLeast(-pullOffsetPx)
                pullOffsetPx = (pullOffsetPx + cy).coerceAtLeast(0f)
                if (pullOffsetPx < triggerPx) triggeredHaptic = false
                return Offset(0f, cy)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (latestRefreshing || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                settleJob?.cancel()
                val ratio = (pullOffsetPx / maxPullPx).coerceIn(0f, 0.86f)
                pullOffsetPx = (pullOffsetPx + available.y * ((1f - ratio) * 0.62f)).coerceIn(0f, maxPullPx)
                if (!triggeredHaptic && pullOffsetPx >= triggerPx) { triggeredHaptic = true; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (latestRefreshing) return Velocity.Zero
                return when {
                    pullOffsetPx >= triggerPx -> { latestOnRefresh(); animatePullTo(holdHeightPx, 0.78f); available }
                    pullOffsetPx > 0f -> { triggeredHaptic = false; animatePullTo(0f, 0.74f); available }
                    else -> Velocity.Zero
                }
            }
        }
    }
    val inf = rememberInfiniteTransition(label = "madrasati_ptr")
    val spinDeg by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(880, easing = LinearEasing)), label = "spin")
    val contentAlpha by animateFloatAsState(if (isRefreshing) 0.56f else 1f, tween(220), label = "alpha")
    val progress = (pullOffsetPx / triggerPx).coerceIn(0f, 1.35f)
    val edgeY = pullOffsetPx * 0.68f
    val bulgeY = pullOffsetPx * 0.54f

    Box(modifier.fillMaxSize().clipToBounds().nestedScroll(nestedConnection)) {
        Column(Modifier.fillMaxSize().graphicsLayer { translationY = edgeY + bulgeY * 0.42f }) {
            AnimatedVisibility(isRefreshing, enter = fadeIn(tween(180)) + expandVertically(tween(240)), exit = fadeOut(tween(200)) + shrinkVertically(tween(240))) {
                MadrasatiHeaderShimmerSkeleton(isDark)
            }
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha }) { content() }
        }
        if (pullOffsetPx > 1f) {
            val hDp = with(density) { (edgeY + bulgeY + 24f).toDp() }
            Canvas(Modifier.fillMaxWidth().height(hDp).align(Alignment.TopCenter)) {
                val w = size.width
                val band = Path().apply {
                    moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, edgeY)
                    cubicTo(w * 0.66f, edgeY + bulgeY, w * 0.34f, edgeY + bulgeY, 0f, edgeY); close()
                }
                drawPath(band, Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF059669)), 0f, (edgeY + bulgeY).coerceAtLeast(1f)))
                drawCircle(Color.White.copy(0.06f), (edgeY + bulgeY) * 0.9f, Offset(w * 0.14f, 0f), style = Stroke(16.dp.toPx()))
                drawCircle(Color(0xFFFBBF24).copy(0.08f), (edgeY + bulgeY) * 0.72f, Offset(w * 0.88f, 0f), style = Stroke(10.dp.toPx()))
                val rim = Path().apply { moveTo(w, edgeY); cubicTo(w * 0.66f, edgeY + bulgeY, w * 0.34f, edgeY + bulgeY, 0f, edgeY) }
                drawPath(rim, Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFFBBF24).copy(0.85f), Color.Transparent)), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                if (pullOffsetPx > 18f) {
                    val orbR = (10f + 12f * progress.coerceAtMost(1f)).dp.toPx()
                    val orbCy = (edgeY + bulgeY * 0.56f).coerceAtLeast(orbR + 6f)
                    val cx = w / 2f
                    drawCircle(Color.Black.copy(0.16f), orbR + 2.dp.toPx(), Offset(cx, orbCy + 2.dp.toPx()))
                    drawCircle(if (isDark) Color(0xFF0F172A) else Color.White, orbR, Offset(cx, orbCy))
                    val arcR = orbR * 0.56f
                    val tl = Offset(cx - arcR, orbCy - arcR)
                    val sz = Size(arcR * 2f, arcR * 2f)
                    if (isRefreshing) {
                        drawArc(Color(0xFF059669), spinDeg, 250f, false, tl, sz, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(Color(0xFFF59E0B), spinDeg + 195f, 48f, false, tl, sz, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
                    } else {
                        drawArc(Color(0xFF059669), -90f, (progress * 300f).coerceIn(18f, 320f), false, tl, sz, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

@Composable
private fun MadrasatiHeaderShimmerSkeleton(isDark: Boolean) {
    val inf = rememberInfiniteTransition(label = "shimmer")
    val shift by inf.animateFloat(-0.6f, 1.8f, infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing)), label = "sh")
    val base = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val hi = if (isDark) Color(0xFF334155) else Color(0xFFF8FAFC)
    val brush = Brush.linearGradient(listOf(base, hi, base), Offset(shift * 420f - 180f, 0f), Offset(shift * 420f + 180f, 40f))
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(brush))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth(0.55f).height(14.dp).clip(RoundedCornerShape(8.dp)).background(brush))
            Box(Modifier.fillMaxWidth(0.36f).height(10.dp).clip(RoundedCornerShape(8.dp)).background(brush))
        }
    }
}
