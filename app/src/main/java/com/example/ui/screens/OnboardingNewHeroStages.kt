package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

enum class OnboardingHeroArt {
    LIVE_BROADCAST, GATE_BIOMETRIC, READING_OASIS, MATH_OASIS,
    QURAN_OASIS, ENGLISH_OASIS, EXAM_BUILDER, STUDY_PLAN,
    SMART_ADVISOR, SMART_CANTEEN, BUS_TRACKING,
    UNIFIED_ECOSYSTEM, SMART_TRACKING, SOCIAL_COMMUNITY
}
enum class HeroTopDotStyle { LIVE_RED, GOLD_DOT, EMERALD_DOT, EMERALD_CHECK }

object OnboardingExecPalette {
    val BgLight = Color(0xFFF2F7F5); val CardLight = Color(0xFFFFFFFF)
    val BorderLight = Color(0xFFDCE7E2); val InkLight = Color(0xFF0A2E24)
    val SubLight = Color(0xFF64748B); val PillLight = Color(0xFFE3EFEA)
    val PrimaryLight = Color(0xFF064E3B); val HeroTopLight = Color(0xFF065F46)
    val HeroBotLight = Color(0xFF044A37); val GoldBorderLight = Color(0xFFF59E0B)
    val BgDark = Color(0xFF071612); val CardDark = Color(0xFF0F241E)
    val BorderDark = Color(0xFF1D3F35); val InkDark = Color(0xFFECFDF5)
    val SubDark = Color(0xFF9EB5AC); val PillDark = Color(0xFF123027)
    val PrimaryDark = Color(0xFF059669); val HeroTopDark = Color(0xFF064E3B)
    val HeroBotDark = Color(0xFF042F24); val GoldBorderDark = Color(0xFFFDE68A)
    val PaleGold = Color(0xFFFDE68A); val GoldDot = Color(0xFFFBBF24)
    val LiveRed = Color(0xFFEF4444); val EmeraldGlow = Color(0xFF34D399)
    val SoftWhite = Color(0xFFEAF7F2)
}

@Composable
fun OnboardingExecutiveHeroCard(
    art: OnboardingHeroArt,
    topLabel: String,
    bottomLabel: String,
    topDotStyle: HeroTopDotStyle,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 212.dp
) {
    val inf = rememberInfiniteTransition(label = "execHero_$art")
    val wavePhase by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), "w")
    val scanPhase by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), "s")
    val breathe by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), "b")
    val shape = RoundedCornerShape(22.dp)
    val heroColors = if (isDarkMode) listOf(OnboardingExecPalette.HeroTopDark, OnboardingExecPalette.HeroBotDark)
        else listOf(OnboardingExecPalette.HeroTopLight, OnboardingExecPalette.HeroBotLight)
    val borderCol = if (isDarkMode) OnboardingExecPalette.GoldBorderDark else OnboardingExecPalette.GoldBorderLight
    val gold = OnboardingExecPalette.PaleGold
    Box(
        modifier = modifier.fillMaxWidth().height(height).clip(shape)
            .background(Brush.linearGradient(heroColors, Offset.Zero, Offset(900f, 700f)))
            .border(1.25.dp, borderCol.copy(alpha = if (isDarkMode) 0.9f else 0.95f), shape)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val d = LocalDensity.current
                val wPx = with(d) { maxWidth.toPx() }; val hPx = with(d) { maxHeight.toPx() }
                val s = min(wPx / 320f, hPx / 166f)
                val dx = (wPx - 320f * s) / 2f; val dy = (hPx - 166f * s) / 2f
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF10B981).copy(alpha = 0.16f), Color.Transparent), Offset(size.width * 0.5f, size.height * 0.48f), size.minDimension * 0.72f), size.minDimension * 0.72f, Offset(size.width * 0.5f, size.height * 0.48f))
                    val sx = size.width * (-0.2f + 1.4f * wavePhase)
                    drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent), sx - 70f, sx + 70f), Offset(0f, 1.5f), Offset(size.width, 1.5f), 2.2f)
                    withTransform({ translate(dx, dy); scale(s, s, Offset.Zero) }) {
                        drawHeroArtByType(art, gold, Color(0xFFB7E4D4), wavePhase, scanPhase, breathe)
                    }
                }
                if (art == OnboardingHeroArt.EXAM_BUILDER) {
                    ExamBuilderLabelsOverlay(s, dx, dy, (breathe - 0.5f) * 3.0f, gold)
                }
                HeroTopCapsule(topLabel, topDotStyle, breathe, Modifier.align(Alignment.TopEnd))
                HeroBottomCapsule(bottomLabel, art == OnboardingHeroArt.GATE_BIOMETRIC, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun ExamBuilderLabelsOverlay(s: Float, dx: Float, dy: Float, floatY: Float, gold: Color) {
    val d = LocalDensity.current
    val fDp = with(d) { (floatY * s).toDp() }
    listOf("1.", "2.", "3.", "4.").forEachIndexed { i, t ->
        Text(t, color = gold.copy(alpha = 0.85f), fontSize = with(d) { (6.4f * s).toSp() }, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.offset(with(d) { (dx + 137f * s).toDp() }, with(d) { (dy + (62f + i * 11.5f) * s).toDp() } + fDp))
    }
    Text("f(x)", color = gold.copy(alpha = 0.95f), fontSize = with(d) { (10.5f * s).toSp() }, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium,
        modifier = Modifier.offset(with(d) { (dx + 201f * s).toDp() }, with(d) { (dy + 101f * s).toDp() } + fDp))
    Text("x", color = gold.copy(alpha = 0.95f), fontSize = with(d) { (9.2f * s).toSp() }, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium,
        modifier = Modifier.offset(with(d) { (dx + 210.5f * s).toDp() }, with(d) { (dy + 42.5f * s).toDp() } + fDp))
}
@Composable
private fun HeroTopCapsule(label: String, style: HeroTopDotStyle, breathe: Float, modifier: Modifier) {
    Box(modifier.padding(top = 12.dp, end = 12.dp).clip(RoundedCornerShape(50))
        .background(Color(0xFF03281E).copy(alpha = 0.56f)).border(0.9.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
        .padding(horizontal = 10.dp, vertical = 4.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                when (style) {
                    HeroTopDotStyle.LIVE_RED -> Box(Modifier.size(7.dp).clip(CircleShape).background(OnboardingExecPalette.LiveRed.copy(alpha = 0.55f + 0.45f * breathe)))
                    HeroTopDotStyle.GOLD_DOT -> Box(Modifier.size(6.5.dp).clip(CircleShape).background(OnboardingExecPalette.GoldDot))
                    HeroTopDotStyle.EMERALD_DOT -> Box(Modifier.size(6.5.dp).clip(CircleShape).background(OnboardingExecPalette.EmeraldGlow))
                    HeroTopDotStyle.EMERALD_CHECK -> Box(Modifier.size(13.dp).clip(CircleShape).background(OnboardingExecPalette.EmeraldGlow.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, null, tint = OnboardingExecPalette.EmeraldGlow, modifier = Modifier.size(9.dp))
                    }
                }
                Text(label, color = OnboardingExecPalette.SoftWhite, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
@Composable
private fun HeroBottomCapsule(label: String, showCheck: Boolean, modifier: Modifier) {
    Box(modifier.padding(bottom = 12.dp).clip(RoundedCornerShape(50))
        .background(Color(0xFF03281E).copy(alpha = 0.50f)).border(0.9.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
        .padding(horizontal = 13.dp, vertical = 4.5.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (showCheck) Box(Modifier.size(13.dp).clip(CircleShape).background(OnboardingExecPalette.EmeraldGlow), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, null, tint = Color(0xFF064E3B), modifier = Modifier.size(9.dp))
                }
                Text(label, color = OnboardingExecPalette.SoftWhite, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}
@Composable fun OnboardingLiveBroadcastStage(size: Dp, isDarkMode: Boolean) =
    OnboardingExecutiveHeroCard(OnboardingHeroArt.LIVE_BROADCAST, "مباشر • LIVE", "بث صفي حي ومشفّر", HeroTopDotStyle.LIVE_RED, isDarkMode, height = size.coerceAtMost(212.dp))
@Composable fun OnboardingGateBiometricStage(size: Dp, isDarkMode: Boolean) =
    OnboardingExecutiveHeroCard(OnboardingHeroArt.GATE_BIOMETRIC, "بوابة مدرستي", "حضور بالوجه والإصبع", HeroTopDotStyle.EMERALD_CHECK, isDarkMode, height = size.coerceAtMost(212.dp))

internal fun DrawScope.drawHeroArtByType(
    art: OnboardingHeroArt, gold: Color, ray: Color,
    wave: Float, scan: Float, breathe: Float
) {
    val fy = (breathe - 0.5f) * 3.0f
    when (art) {
        OnboardingHeroArt.LIVE_BROADCAST -> drawLiveBroadcastArt(gold, ray, wave, fy)
        OnboardingHeroArt.GATE_BIOMETRIC -> drawGateBiometricArt(gold, ray, scan, breathe)
        OnboardingHeroArt.READING_OASIS -> drawReadingOasisArt(gold, ray, wave, breathe, fy)
        OnboardingHeroArt.EXAM_BUILDER -> drawExamBuilderArt(gold, ray, breathe, fy)
        OnboardingHeroArt.STUDY_PLAN -> drawStudyPlanArt(gold, ray, breathe, fy)
        OnboardingHeroArt.SMART_ADVISOR -> drawSmartAdvisorArt(gold, ray, breathe, fy)
        OnboardingHeroArt.SMART_CANTEEN -> drawSmartCanteenArt(gold, ray, scan, fy)
        OnboardingHeroArt.BUS_TRACKING -> drawBusTrackingArt(gold, ray, wave, breathe, fy)
        else -> drawExtraOasisArt(art, gold, ray, wave, scan, breathe, fy)
    }
}
internal fun DrawScope.drawSideRays(c: Color, cx: Float, cy: Float, rIn: Float, rOut: Float, a: Float = 0.28f) {
    for (deg in listOf(-26f, -10f, 10f, 26f)) {
        val rad = deg * (PI / 180.0)
        val dx = cos(rad).toFloat(); val dy = sin(rad).toFloat()
        val ro = rIn + (rOut - rIn) * if (deg == -10f || deg == 10f) 1f else 0.76f
        drawLine(c.copy(alpha = a), Offset(cx + dx * rIn, cy + dy * rIn), Offset(cx + dx * ro, cy + dy * ro), 1.05f, StrokeCap.Round)
        drawLine(c.copy(alpha = a), Offset(cx - dx * rIn, cy + dy * rIn), Offset(cx - dx * ro, cy + dy * ro), 1.05f, StrokeCap.Round)
    }
}
internal fun DrawScope.drawSubtleGrid(c: Color, l: Float, t: Float, r: Float, b: Float, step: Float, a: Float = 0.08f) {
    var x = l; while (x <= r) { drawLine(c.copy(alpha = a), Offset(x, t), Offset(x, b), 0.7f); x += step }
    var y = t; while (y <= b) { drawLine(c.copy(alpha = a), Offset(l, y), Offset(r, y), 0.7f); y += step }
}
internal fun DrawScope.drawFourPointStar(cx: Float, cy: Float, r: Float, c: Color, fill: Boolean = true) {
    val k = r * 0.24f
    val p = Path().apply {
        moveTo(cx, cy - r)
        cubicTo(cx + k * 0.4f, cy - k, cx + k, cy - k * 0.4f, cx + r, cy)
        cubicTo(cx + k, cy + k * 0.4f, cx + k * 0.4f, cy + k, cx, cy + r)
        cubicTo(cx - k * 0.4f, cy + k, cx - k, cy + k * 0.4f, cx - r, cy)
        cubicTo(cx - k, cy - k * 0.4f, cx - k * 0.4f, cy - k, cx, cy - r); close()
    }
    if (fill) drawPath(p, c) else drawPath(p, c, style = Stroke(1.3f, join = StrokeJoin.Round))
}

private fun DrawScope.drawGateBiometricArt(gold: Color, ray: Color, scan: Float, breathe: Float) {
    drawSubtleGrid(ray, 92f, 34f, 228f, 122f, 10f, 0.08f)
    drawSideRays(ray, 160f, 78f, 88f, 118f, 0.30f)
    listOf(115f, 205f).forEach { mx ->
        drawCircle(Brush.radialGradient(listOf(Color(0xFF10B981).copy(alpha = 0.16f), Color(0xFF04382A).copy(alpha = 0.25f)), Offset(mx, 78f), 34f), 34f, Offset(mx, 78f))
        drawCircle(ray.copy(alpha = 0.50f), 34f, Offset(mx, 78f), style = Stroke(1.2f))
    }
    // Left medallion: biometric fingerprint whorl ridges
    val fpSt = Stroke(1.55f, cap = StrokeCap.Round)
    val fpCol = Color(0xFFE6F6EE)
    class Ridge(val rx: Float, val ry: Float, val s: Float, val sw: Float, val c: Color)
    listOf(
        Ridge(4.5f, 6.5f, 210f, 270f, gold), Ridge(8.8f, 12f, 160f, 235f, fpCol),
        Ridge(8.8f, 12f, 60f, 80f, gold), Ridge(13f, 16.5f, 195f, 190f, gold),
        Ridge(13f, 16.5f, 45f, 110f, fpCol), Ridge(17.5f, 21f, 225f, 150f, fpCol),
        Ridge(17.5f, 21f, 30f, 145f, gold), Ridge(21.5f, 24.5f, 250f, 95f, gold.copy(alpha = 0.7f)),
        Ridge(21.5f, 24.5f, 70f, 80f, fpCol.copy(alpha = 0.65f))
    ).forEach { rg ->
        drawArc(rg.c, rg.s, rg.sw, false, Offset(115f - rg.rx, 79f - rg.ry), Size(rg.rx * 2f, rg.ry * 2f), style = fpSt)
    }
    // Right medallion: corner viewfinder brackets + minimal face contour
    val brSt = Stroke(1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val br = Path().apply {
        moveTo(185f, 66f); lineTo(185f, 61f); cubicTo(185f, 59f, 186.5f, 58f, 188f, 58f); lineTo(193f, 58f)
        moveTo(217f, 58f); lineTo(222f, 58f); cubicTo(223.5f, 58f, 225f, 59f, 225f, 61f); lineTo(225f, 66f)
        moveTo(185f, 90f); lineTo(185f, 95f); cubicTo(185f, 97f, 186.5f, 98f, 188f, 98f); lineTo(193f, 98f)
        moveTo(217f, 98f); lineTo(222f, 98f); cubicTo(223.5f, 98f, 225f, 97f, 225f, 95f); lineTo(225f, 90f)
    }
    drawPath(br, gold, style = brSt)
    val fSt = Stroke(1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val face = Path().apply {
        moveTo(205f, 63f)
        cubicTo(213.5f, 63f, 215.5f, 70f, 215.5f, 78f); cubicTo(215.5f, 86f, 210.5f, 92.5f, 205f, 92.5f)
        cubicTo(199.5f, 92.5f, 194.5f, 86f, 194.5f, 78f); cubicTo(194.5f, 70f, 196.5f, 63f, 205f, 63f); close()
        moveTo(195.5f, 71.5f); cubicTo(200f, 67f, 209f, 66.5f, 214.5f, 71.5f)
        moveTo(205f, 77f); lineTo(205f, 82.5f); moveTo(201.5f, 86.2f); cubicTo(203.5f, 88f, 206.5f, 88f, 208.5f, 86.2f)
        moveTo(194.5f, 75f); cubicTo(192.2f, 75f, 192.2f, 81f, 194.7f, 81.2f)
        moveTo(215.5f, 75f); cubicTo(217.8f, 75f, 217.8f, 81f, 215.3f, 81.2f)
    }
    drawPath(face, gold, style = fSt)
    drawCircle(gold, 1.35f, Offset(200.5f, 76f)); drawCircle(gold, 1.35f, Offset(209.5f, 76f))
    // Animated horizontal laser scan beam
    val sy = 61f + 34f * scan
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, gold.copy(alpha = 0.22f + 0.10f * breathe), Color.Transparent), sy - 8f, sy + 8f), Offset(175f, sy - 8f), Size(60f, 16f))
    drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFFFF8D6), Color.Transparent), 174f, 236f), Offset(174f, sy), Offset(236f, sy), 1.8f, StrokeCap.Round)
}

private fun DrawScope.drawLiveBroadcastArt(gold: Color, ray: Color, wave: Float, fy: Float) {
    val cx = 160f; val cy = 78.5f + fy
    drawSideRays(ray, cx, 78f, 75f, 108f, 0.28f)
    drawLine(gold, Offset(154f, 65f + fy), Offset(154f, 53f + fy), 1.8f, StrokeCap.Round)
    drawCircle(gold, 2.3f, Offset(154f, 51f + fy))
    listOf(6.2f, 11.0f).forEachIndexed { i, r ->
        val a = 0.45f + 0.55f * ((sin((wave * 2 * PI) - i * 1.1) + 1.0) / 2.0).toFloat()
        val tl = Offset(154f - r, 51f + fy - r); val sz = Size(r * 2f, r * 2f)
        drawArc(gold.copy(alpha = a), -42f, 84f, false, tl, sz, style = Stroke(1.4f, cap = StrokeCap.Round))
        drawArc(gold.copy(alpha = a), 138f, 84f, false, tl, sz, style = Stroke(1.4f, cap = StrokeCap.Round))
    }
    val st = Stroke(2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(gold, Offset(136f, 65.5f + fy), Size(36f, 26f), CornerRadius(5f, 5f), style = st)
    drawRoundRect(gold.copy(alpha = 0.9f), Offset(142.5f, 71f + fy), Size(9.5f, 5.5f), CornerRadius(1.5f, 1.5f), style = Stroke(1.5f))
    val lens = Path().apply {
        moveTo(172f, 73f + fy); lineTo(185f, 66.5f + fy)
        lineTo(185f, 90.5f + fy); lineTo(172f, 84f + fy); close()
    }
    drawPath(lens, gold, style = st)
    listOf(39f, 51f, 63f).forEachIndexed { i, r ->
        val p = ((sin((wave * 2 * PI) - i * 1.15) + 1.0) / 2.0).toFloat()
        val col = if (i == 1) Color(0xFFF7F2D0) else gold
        val a = 0.42f + 0.56f * p
        val tl = Offset(cx - r, cy - r); val sz = Size(r * 2f, r * 2f)
        val wSt = Stroke(if (i == 0) 2.0f else 1.8f, cap = StrokeCap.Round)
        drawArc(col.copy(alpha = a), -36f, 72f, false, tl, sz, style = wSt)
        drawArc(col.copy(alpha = a), 144f, 72f, false, tl, sz, style = wSt)
    }
}

private fun DrawScope.drawReadingOasisArt(gold: Color, ray: Color, wave: Float, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 80f, 76f, 108f, 0.26f)
    // Flanking concentric audio wave arcs
    listOf(49f, 58f, 67f).forEachIndexed { i, r ->
        val a = 0.36f + 0.56f * ((sin((wave * 2 * PI) - i * 1.1) + 1.0) / 2.0).toFloat()
        val tl = Offset(160f - r, 81f - r); val sz = Size(r * 2f, r * 2f)
        val wSt = Stroke(1.65f, cap = StrokeCap.Round)
        drawArc(gold.copy(alpha = a), -28f, 56f, false, tl, sz, style = wSt)
        drawArc(gold.copy(alpha = a), 152f, 56f, false, tl, sz, style = wSt)
    }
    // Open geometric book (double-edge cover + raised curved pages)
    val bSt = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val book = Path().apply {
        moveTo(114f, 103f + fy); cubicTo(132f, 97f + fy, 148f, 101f + fy, 160f, 113f + fy)
        cubicTo(172f, 101f + fy, 188f, 97f + fy, 206f, 103f + fy)
        lineTo(206f, 107f + fy); cubicTo(188f, 101f + fy, 172f, 105f + fy, 160f, 117f + fy)
        cubicTo(148f, 105f + fy, 132f, 101f + fy, 114f, 107f + fy); close()
    }
    drawPath(book, gold, style = bSt)
    val pages = Path().apply {
        moveTo(160f, 111f + fy); cubicTo(148f, 99f + fy, 132f, 95f + fy, 118f, 99f + fy)
        lineTo(127f, 79f + fy); cubicTo(138f, 76f + fy, 150f, 80f + fy, 160f, 90f + fy)
        cubicTo(170f, 80f + fy, 182f, 76f + fy, 193f, 79f + fy)
        lineTo(202f, 99f + fy); cubicTo(188f, 95f + fy, 172f, 99f + fy, 160f, 111f + fy)
        moveTo(160f, 90f + fy); lineTo(160f, 111f + fy)
    }
    drawPath(pages, gold, style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Ascending streams + mini sound arcs rising to star
    val streams = Path().apply {
        moveTo(155f, 94f + fy); cubicTo(153f, 78f + fy, 149f, 68f + fy, 141f, 59f + fy)
        moveTo(165f, 94f + fy); cubicTo(167f, 78f + fy, 171f, 68f + fy, 179f, 59f + fy)
    }
    drawPath(streams, Color(0xFFEAF7F2).copy(alpha = 0.78f), style = Stroke(1.4f, cap = StrokeCap.Round))
    listOf(12f, 20f).forEachIndexed { i, r ->
        val a = 0.45f + 0.50f * ((sin((wave * 2 * PI) - i * 1.2) + 1.0) / 2.0).toFloat()
        drawArc(gold.copy(alpha = a), -130f, 80f, false, Offset(160f - r, 84f + fy - r), Size(r * 2f, r * 2f), style = Stroke(1.35f, cap = StrokeCap.Round))
    }
    // Luminous four-point star + companion spark
    val sy = 46f + fy * 0.7f
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f + 0.14f * breathe), Color.Transparent), Offset(160f, sy), 19f), 19f, Offset(160f, sy))
    drawFourPointStar(160f, sy, 10.5f, Color(0xFFFFFCE8))
    drawFourPointStar(181f, 57f + fy * 0.5f, 3.8f, gold.copy(alpha = 0.75f + 0.25f * breathe))
    listOf(-45f, 45f, 135f, 225f).forEach { deg ->
        val rad = deg * (PI / 180.0)
        drawLine(ray.copy(alpha = 0.55f), Offset(160f + cos(rad).toFloat() * 14f, sy + sin(rad).toFloat() * 14f), Offset(160f + cos(rad).toFloat() * 19f, sy + sin(rad).toFloat() * 19f), 1.0f, StrokeCap.Round)
    }
}

private fun DrawScope.drawExamBuilderArt(gold: Color, ray: Color, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 78f, 108f, 0.28f)
    val paper = Path().apply {
        moveTo(131f, 50f + fy); cubicTo(131f, 46.5f + fy, 133.5f, 44f + fy, 137f, 44f + fy)
        lineTo(177f, 44f + fy); lineTo(189f, 56f + fy); lineTo(189f, 108f + fy)
        cubicTo(189f, 111.5f + fy, 186.5f, 114f + fy, 183f, 114f + fy)
        lineTo(137f, 114f + fy); cubicTo(133.5f, 114f + fy, 131f, 111.5f + fy, 131f, 108f + fy); close()
    }
    drawPath(paper, Color(0xFF043B2D).copy(alpha = 0.72f))
    drawPath(paper, gold, style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val fold = Path().apply { moveTo(177f, 44f + fy); lineTo(177f, 56f + fy); lineTo(189f, 56f + fy) }
    drawPath(fold, gold, style = Stroke(1.4f, join = StrokeJoin.Round))
    drawRoundRect(gold.copy(alpha = 0.75f), Offset(138.5f, 51.5f + fy), Size(31f, 4.2f), CornerRadius(2f, 2f))
    repeat(4) { i ->
        val y = 66f + i * 11.5f + fy
        drawLine(ray.copy(alpha = 0.58f), Offset(147.5f, y - 1.2f), Offset(164f, y - 1.2f), 1.2f, StrokeCap.Round)
        drawLine(ray.copy(alpha = 0.35f), Offset(147.5f, y + 2.0f), Offset(159f, y + 2.0f), 1.0f, StrokeCap.Round)
        drawRoundRect(gold.copy(alpha = if (i < 2) 0.95f else 0.72f), Offset(171f, y - 4.2f), Size(8.4f, 8.4f), CornerRadius(1.6f, 1.6f), style = Stroke(1.25f))
        if (i < 2) {
            val ck = Path().apply { moveTo(173f, y); lineTo(174.6f, y + 1.8f); lineTo(177.8f, y - 2.0f) }
            drawPath(ck, gold.copy(alpha = 0.75f + 0.25f * breathe), style = Stroke(1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    val sig = Path().apply { moveTo(118.5f, 48.5f + fy); lineTo(108.5f, 48.5f + fy); lineTo(114.5f, 55f + fy); lineTo(108.5f, 61.5f + fy); lineTo(118.5f, 61.5f + fy) }
    drawPath(sig, gold, style = Stroke(1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val triL = Path().apply { moveTo(103f, 87f + fy); lineTo(121f, 70f + fy); lineTo(121f, 87f + fy); close() }
    drawPath(triL, ray.copy(alpha = 0.78f), style = Stroke(1.2f, join = StrokeJoin.Round))
    drawArc(gold, 130f, 50f, false, Offset(104f, 81f + fy), Size(12f, 12f), style = Stroke(1.1f))
    val piP = Path().apply {
        moveTo(107f, 99f + fy); lineTo(119.5f, 99f + fy)
        moveTo(110.5f, 99f + fy); lineTo(109.5f, 109.5f + fy)
        moveTo(116f, 99f + fy); cubicTo(115.5f, 106f + fy, 116f, 109.5f + fy, 119f, 108.8f + fy)
    }
    drawPath(piP, gold, style = Stroke(1.55f, cap = StrokeCap.Round))
    val rad = Path().apply { moveTo(199f, 50.5f + fy); lineTo(202f, 55f + fy); lineTo(207f, 43.2f + fy); lineTo(220.5f, 43.2f + fy) }
    drawPath(rad, gold, style = Stroke(1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val ruler = Path().apply { moveTo(198f, 92f + fy); lineTo(215f, 69f + fy); lineTo(215f, 92f + fy); close() }
    val cut = Path().apply { moveTo(204.5f, 88f + fy); lineTo(211.5f, 78.5f + fy); lineTo(211.5f, 88f + fy); close() }
    drawPath(ruler, ray.copy(alpha = 0.78f), style = Stroke(1.25f, join = StrokeJoin.Round))
    drawPath(cut, ray.copy(alpha = 0.55f), style = Stroke(1.0f, join = StrokeJoin.Round))
    repeat(4) { i -> drawLine(ray.copy(alpha = 0.65f), Offset(212.5f, 74f + i * 4.5f + fy), Offset(215f, 74f + i * 4.5f + fy), 0.9f) }
}

private fun DrawScope.drawStudyPlanArt(gold: Color, ray: Color, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 77f, 107f, 0.28f)
    drawRoundRect(Color(0xFF043B2D).copy(alpha = 0.65f), Offset(123f, 48f + fy), Size(74f, 60f), CornerRadius(7f, 7f))
    drawRoundRect(gold, Offset(123f, 48f + fy), Size(74f, 60f), CornerRadius(7f, 7f), style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(gold.copy(alpha = 0.65f), Offset(123f, 59f + fy), Offset(197f, 59f + fy), 1.2f)
    listOf(137f, 183f).forEach { rx ->
        drawRoundRect(Color(0xFF043B2D), Offset(rx - 3f, 40.5f + fy), Size(6f, 12.5f), CornerRadius(3f, 3f))
        drawRoundRect(gold, Offset(rx - 3f, 40.5f + fy), Size(6f, 12.5f), CornerRadius(3f, 3f), style = Stroke(1.45f))
    }
    listOf(138f, 153f, 168f, 183f).forEach { gx -> drawLine(ray.copy(alpha = 0.22f), Offset(gx, 59.5f + fy), Offset(gx, 107f + fy), 0.85f) }
    listOf(71.5f, 84f, 96.5f).forEach { gy -> drawLine(ray.copy(alpha = 0.22f), Offset(124f, gy + fy), Offset(196f, gy + fy), 0.85f) }
    listOf(Offset(145.5f, 90f), Offset(175.5f, 77.5f)).forEach { pt ->
        val ck = Path().apply { moveTo(pt.x - 2.6f, pt.y + fy); lineTo(pt.x - 0.7f, pt.y + 2f + fy); lineTo(pt.x + 2.8f, pt.y - 2.2f + fy) }
        drawPath(ck, gold.copy(alpha = 0.85f), style = Stroke(1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    val arc = Path().apply {
        moveTo(112f, 100f + fy)
        cubicTo(124f, 82f + fy, 134f, 76f + fy, 143f, 79f + fy)
        cubicTo(156f, 83f + fy, 165f, 89f + fy, 176f, 83f + fy)
        cubicTo(188f, 76f + fy, 198f, 64f + fy, 206f, 47f + fy)
    }
    drawPath(arc, gold, style = Stroke(1.6f, cap = StrokeCap.Round))
    val arr = Path().apply { moveTo(202.2f, 49.5f + fy); lineTo(206.5f, 46.2f + fy); lineTo(207.8f, 51.6f + fy) }
    drawPath(arr, gold, style = Stroke(1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    listOf(Offset(112f, 100f), Offset(141f, 78.5f), Offset(175f, 83.5f), Offset(202f, 55f)).forEach { n ->
        val p = Offset(n.x, n.y + fy)
        drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.45f + 0.25f * breathe), Color.Transparent), p, 8f), 8f, p)
        drawCircle(Color(0xFFFFF8D6), 2.8f, p)
    }
    withTransform({ translate(195f, 94f + fy); rotate(38f, Offset.Zero) }) {
        drawRoundRect(Color(0xFF043B2D), Offset(-4.5f, -21f), Size(9f, 24f), CornerRadius(3f, 3f))
        drawRoundRect(gold, Offset(-4.5f, -21f), Size(9f, 24f), CornerRadius(3f, 3f), style = Stroke(1.5f))
        drawLine(gold, Offset(0f, -18f), Offset(0f, -8f), 1.0f, StrokeCap.Round)
        drawLine(gold, Offset(-5f, 3f), Offset(5f, 3f), 1.6f, StrokeCap.Round)
        val nib = Path().apply { moveTo(-4.2f, 3f); lineTo(-5f, 10f); lineTo(0f, 19.5f); lineTo(5f, 10f); lineTo(4.2f, 3f); close() }
        drawPath(nib, Color(0xFF043B2D)); drawPath(nib, gold, style = Stroke(1.45f, join = StrokeJoin.Round))
        drawLine(gold, Offset(0f, 10.5f), Offset(0f, 19f), 1.0f); drawCircle(gold, 1.15f, Offset(0f, 10f))
    }
}

private fun DrawScope.drawSmartAdvisorArt(gold: Color, ray: Color, breathe: Float, fy: Float) {
    drawSubtleGrid(ray, 124f, 41f, 196f, 105f, 12f, 0.09f)
    drawSideRays(ray, 160f, 78f, 74f, 105f, 0.28f)
    drawLine(gold.copy(alpha = 0.8f), Offset(123f, 39f + fy * 0.3f), Offset(123f, 106f), 1.25f, StrokeCap.Round)
    drawLine(gold, Offset(115f, 106f), Offset(205f, 106f), 1.7f, StrokeCap.Round)
    val heights = listOf(18f, 27f, 36f, 48f)
    val xs = listOf(130f, 148f, 166f, 184f)
    heights.forEachIndexed { i, h ->
        val topY = 106f - h - (if (i == 3) breathe * 1.6f else 0f)
        drawRoundRect(
            Brush.verticalGradient(listOf(gold.copy(alpha = 0.16f), Color.Transparent), topY, 106f),
            Offset(xs[i], topY), Size(11.5f, 106f - topY), CornerRadius(2.2f, 2.2f)
        )
        val bp = Path().apply {
            moveTo(xs[i], 106f); lineTo(xs[i], topY + 2f)
            cubicTo(xs[i], topY, xs[i] + 1f, topY, xs[i] + 2f, topY)
            lineTo(xs[i] + 9.5f, topY)
            cubicTo(xs[i] + 10.5f, topY, xs[i] + 11.5f, topY, xs[i] + 11.5f, topY + 2f)
            lineTo(xs[i] + 11.5f, 106f)
        }
        drawPath(bp, gold, style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    val trend = Path().apply {
        moveTo(127f, 82f + fy * 0.4f)
        cubicTo(149f, 76f + fy * 0.3f, 170f, 65f + fy * 0.3f, 188.5f, 47.5f + fy * 0.5f)
    }
    drawPath(trend, gold, style = Stroke(1.75f, cap = StrokeCap.Round))
    val head = Path().apply {
        moveTo(183.5f, 48.2f + fy * 0.5f); lineTo(189.2f, 46.8f + fy * 0.5f); lineTo(187.8f, 52.6f + fy * 0.5f)
    }
    drawPath(head, gold, style = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val sy = 42.5f + fy * 0.6f
    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.25f + 0.18f * breathe), Color.Transparent), Offset(191f, sy), 14f), 14f, Offset(191f, sy))
    drawFourPointStar(191f, sy, 8.8f, Color(0xFFFFFCE8), fill = false)
    drawFourPointStar(202.5f, 34f + fy * 0.4f, 3.0f, gold.copy(alpha = 0.7f + 0.3f * breathe))
    drawFourPointStar(204.5f, 52f + fy * 0.4f, 3.6f, gold.copy(alpha = 0.65f + 0.35f * breathe), fill = false)
}

private fun DrawScope.drawSmartCanteenArt(gold: Color, ray: Color, scan: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 76f, 106f, 0.28f)
    withTransform({ rotate(-16f, Offset(160f, 79f)) }) {
        drawArc(ray.copy(alpha = 0.34f), 185f, 160f, false, Offset(102f, 52f), Size(116f, 52f), style = Stroke(1.2f, cap = StrokeCap.Round))
        drawArc(gold.copy(alpha = 0.45f), 25f, 145f, false, Offset(104f, 55f), Size(112f, 50f), style = Stroke(1.2f, cap = StrokeCap.Round))
    }
    withTransform({ translate(157f, 77f + fy); rotate(-10f, Offset.Zero) }) {
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFF0A634C).copy(alpha = 0.75f), Color(0xFF043B2D).copy(alpha = 0.85f))),
            Offset(-43f, -27f), Size(86f, 54f), CornerRadius(8f, 8f))
        drawRoundRect(gold, Offset(-43f, -27f), Size(86f, 54f), CornerRadius(8f, 8f), style = Stroke(1.7f))
        val qr = Path().apply {
            moveTo(-34f, -15f); lineTo(-34f, -19f); lineTo(-30f, -19f)
            moveTo(-14f, -19f); lineTo(-10f, -19f); lineTo(-10f, -15f)
            moveTo(-34f, 1f); lineTo(-34f, 5f); lineTo(-30f, 5f)
        }
        drawPath(qr, gold.copy(alpha = 0.75f), style = Stroke(1.05f, cap = StrokeCap.Round))
        listOf(Offset(-31f, -16f), Offset(-19f, -16f), Offset(-31f, -4f)).forEach { q ->
            drawRect(gold, q, Size(6.5f, 6.5f), style = Stroke(1.0f))
            drawRect(gold, Offset(q.x + 2f, q.y + 2f), Size(2.5f, 2.5f))
        }
        listOf(Offset(-21f, -6f), Offset(-18f, -6f), Offset(-14f, -6f), Offset(-21f, -2f), Offset(-16f, -1f), Offset(-13f, 2f), Offset(-19f, 2f), Offset(-22f, 0f)).forEach {
            drawRect(gold.copy(alpha = 0.88f), it, Size(2.2f, 2.2f))
        }
        val lY = -17f + 21f * scan
        drawLine(Color(0xFF34D399).copy(alpha = 0.8f), Offset(-33f, lY), Offset(-11f, lY), 1.2f, StrokeCap.Round)
        listOf(-32f, -19f, -6f).forEach { dx -> drawLine(gold.copy(alpha = 0.8f), Offset(dx, 14f), Offset(dx + 8.5f, 14f), 1.8f, StrokeCap.Round) }
        listOf(7f, 11.5f, 16f).forEach { r ->
            drawArc(gold.copy(alpha = 0.88f), -36f, 72f, false, Offset(18f - r, -10f - r), Size(r * 2f, r * 2f), style = Stroke(1.4f, cap = StrokeCap.Round))
        }
    }
    val sx = 191f; val sy = 92f + fy * 0.7f
    val sh = Path().apply {
        moveTo(sx, sy - 15f); lineTo(sx + 13f, sy - 9.5f)
        cubicTo(sx + 13f, sy + 4f, sx + 7.5f, sy + 12f, sx, sy + 16f)
        cubicTo(sx - 7.5f, sy + 12f, sx - 13f, sy + 4f, sx - 13f, sy - 9.5f); close()
    }
    drawPath(sh, Color(0xFF043B2D)); drawPath(sh, gold, style = Stroke(1.6f, join = StrokeJoin.Round))
    val ck = Path().apply { moveTo(sx - 4.8f, sy + 0.5f); lineTo(sx - 1.2f, sy + 4.2f); lineTo(sx + 5.2f, sy - 3.2f) }
    drawPath(ck, gold, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawBusTrackingArt(gold: Color, ray: Color, wave: Float, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 78f, 108f, 0.28f)
    drawCircle(ray.copy(alpha = 0.14f), 39f, Offset(160f, 74f), style = Stroke(0.9f))
    drawArc(ray.copy(alpha = 0.22f), -145f, 95f, false, Offset(112f, 26f), Size(96f, 96f), style = Stroke(0.9f))
    val body = Path().apply {
        moveTo(136f, 52f + fy); cubicTo(136f, 44.5f + fy, 144f, 42.5f + fy, 160f, 42.5f + fy)
        cubicTo(176f, 42.5f + fy, 184f, 44.5f + fy, 184f, 52f + fy)
        lineTo(184f, 94f + fy); cubicTo(184f, 96.5f + fy, 182.5f, 97.5f + fy, 180f, 97.5f + fy)
        lineTo(140f, 97.5f + fy); cubicTo(137.5f, 97.5f + fy, 136f, 96.5f + fy, 136f, 94f + fy); close()
    }
    drawPath(body, Color(0xFF043B2D).copy(alpha = 0.78f))
    drawPath(body, gold, style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    listOf(129.5f, 186.5f).forEach { mx ->
        drawRoundRect(gold, Offset(mx, 58f + fy), Size(4f, 10.5f), CornerRadius(1.5f, 1.5f), style = Stroke(1.4f))
    }
    drawLine(gold, Offset(133.5f, 61f + fy), Offset(136f, 61f + fy), 1.2f)
    drawLine(gold, Offset(184f, 61f + fy), Offset(186.5f, 61f + fy), 1.2f)
    drawRoundRect(gold, Offset(140f, 52f + fy), Size(40f, 21f), CornerRadius(3f, 3f), style = Stroke(1.45f))
    drawLine(gold, Offset(160f, 52f + fy), Offset(160f, 73f + fy), 1.25f)
    drawLine(gold.copy(alpha = 0.8f), Offset(143f, 47.5f + fy), Offset(177f, 47.5f + fy), 1.15f, StrokeCap.Round)
    listOf(144f, 176f).forEach { hx -> drawCircle(gold, 3.2f, Offset(hx, 82f + fy), style = Stroke(1.45f)) }
    listOf(79f, 82.5f, 86f).forEach { gy -> drawLine(gold.copy(alpha = 0.88f), Offset(151.5f, gy + fy), Offset(168.5f, gy + fy), 1.4f, StrokeCap.Round) }
    drawRoundRect(gold, Offset(133.5f, 89.5f + fy), Size(53f, 4.5f), CornerRadius(2f, 2f), style = Stroke(1.3f))
    listOf(140f, 173f).forEach { wx -> drawRoundRect(gold, Offset(wx, 97.5f + fy), Size(7f, 6.2f), CornerRadius(1.5f, 1.5f), style = Stroke(1.5f)) }
    val route = Path().apply { moveTo(137f, 108.5f); cubicTo(156f, 114f, 178f, 109f, 194f, 95f) }
    drawPath(route, gold.copy(alpha = 0.9f), style = Stroke(1.55f, cap = StrokeCap.Round))
    val u = (0.15f + 0.70f * ((sin(wave * 2 * PI) + 1.0) / 2.0)).toFloat(); val mu = 1f - u
    val dX = mu*mu*mu*137f + 3*mu*mu*u*156f + 3*mu*u*u*178f + u*u*u*194f
    val dY = mu*mu*mu*108.5f + 3*mu*mu*u*114f + 3*mu*u*u*109f + u*u*u*95f
    drawCircle(Brush.radialGradient(listOf(Color(0xFF34D399).copy(alpha = 0.55f + 0.3f * breathe), Color.Transparent), Offset(dX, dY), 9f), 9f, Offset(dX, dY))
    drawCircle(Color(0xFF34D399), 3.1f, Offset(dX, dY))
    val px = 198f; val py = 83f + fy * 0.6f
    val pin = Path().apply {
        moveTo(px, py + 11.5f)
        cubicTo(px - 8.5f, py + 2.5f, px - 8.5f, py - 8.5f, px, py - 8.5f)
        cubicTo(px + 8.5f, py - 8.5f, px + 8.5f, py + 2.5f, px, py + 11.5f); close()
    }
    drawPath(pin, Color(0xFF043B2D)); drawPath(pin, gold, style = Stroke(1.5f, join = StrokeJoin.Round))
    drawCircle(gold, 2.7f, Offset(px, py - 1f), style = Stroke(1.3f))
}

internal fun DrawScope.drawExtraOasisArt(
    art: OnboardingHeroArt, gold: Color, ray: Color,
    wave: Float, scan: Float, breathe: Float, fy: Float
) {
    when (art) {
        OnboardingHeroArt.MATH_OASIS -> drawMathOasisArt(gold, ray, breathe, fy)
        OnboardingHeroArt.QURAN_OASIS -> drawQuranOasisArt(gold, ray, wave, breathe, fy)
        OnboardingHeroArt.ENGLISH_OASIS -> drawEnglishOasisArt(gold, ray, wave, breathe, fy)
        OnboardingHeroArt.UNIFIED_ECOSYSTEM -> drawUnifiedEcosystemArt(gold, ray, breathe, fy)
        OnboardingHeroArt.SMART_TRACKING -> drawSmartTrackingArt(gold, ray, scan, breathe, fy)
        OnboardingHeroArt.SOCIAL_COMMUNITY -> drawSocialCommunityArt(gold, ray, wave, breathe, fy)
        else -> Unit
    }
}
private fun DrawScope.drawMathOasisArt(gold: Color, ray: Color, breathe: Float, fy: Float) {
    drawSubtleGrid(ray, 104f, 34f, 216f, 120f, 12f, 0.07f)
    drawSideRays(ray, 160f, 78f, 76f, 106f, 0.28f)
    drawCircle(ray.copy(alpha = 0.20f), 46f, Offset(160f, 78f), style = Stroke(0.95f))
    drawRoundRect(Color(0xFF043B2D).copy(alpha = 0.76f), Offset(127f, 45f + fy), Size(66f, 66f), CornerRadius(14f, 14f))
    drawRoundRect(gold, Offset(127f, 45f + fy), Size(66f, 66f), CornerRadius(14f, 14f), style = Stroke(1.65f))
    drawLine(ray.copy(alpha = 0.32f), Offset(160f, 52f + fy), Offset(160f, 104f + fy), 1.0f, StrokeCap.Round)
    drawLine(ray.copy(alpha = 0.32f), Offset(134f, 78f + fy), Offset(186f, 78f + fy), 1.0f, StrokeCap.Round)
    drawLine(gold, Offset(138f, 62f + fy), Offset(150f, 62f + fy), 1.7f, StrokeCap.Round)
    drawLine(gold, Offset(144f, 56f + fy), Offset(144f, 68f + fy), 1.7f, StrokeCap.Round)
    drawLine(ray.copy(alpha = 0.9f), Offset(170f, 62f + fy), Offset(182f, 62f + fy), 1.7f, StrokeCap.Round)
    drawLine(ray.copy(alpha = 0.9f), Offset(139.5f, 89.5f + fy), Offset(148.5f, 98.5f + fy), 1.65f, StrokeCap.Round)
    drawLine(ray.copy(alpha = 0.9f), Offset(148.5f, 89.5f + fy), Offset(139.5f, 98.5f + fy), 1.65f, StrokeCap.Round)
    drawLine(gold, Offset(170f, 94f + fy), Offset(182f, 94f + fy), 1.65f, StrokeCap.Round)
    drawCircle(gold, 1.8f, Offset(176f, 89.2f + fy)); drawCircle(gold, 1.8f, Offset(176f, 98.8f + fy))
    val tri = Path().apply { moveTo(106f, 88f - fy * 0.4f); lineTo(118f, 70f - fy * 0.4f); lineTo(118f, 88f - fy * 0.4f); close() }
    drawPath(tri, ray.copy(alpha = 0.55f), style = Stroke(1.15f, join = StrokeJoin.Round))
    drawFourPointStar(202f, 48f + fy * 0.6f, 4.2f, gold.copy(alpha = 0.7f + 0.3f * breathe))
    drawCircle(gold.copy(alpha = 0.75f), 2.8f, Offset(211f, 95f - fy * 0.4f), style = Stroke(1.2f))
}
private fun DrawScope.drawQuranOasisArt(gold: Color, ray: Color, wave: Float, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 78f, 108f, 0.26f)
    val arch = Path().apply {
        moveTo(118f, 109f); lineTo(118f, 74f)
        cubicTo(118f, 54f, 138f, 41f, 160f, 33f); cubicTo(182f, 41f, 202f, 54f, 202f, 74f); lineTo(202f, 109f)
    }
    drawPath(arch, ray.copy(alpha = 0.38f), style = Stroke(1.2f, cap = StrokeCap.Round))
    val innerArch = Path().apply {
        moveTo(123f, 109f); lineTo(123f, 75f)
        cubicTo(123f, 57f, 141f, 45f, 160f, 38f); cubicTo(179f, 45f, 197f, 57f, 197f, 75f); lineTo(197f, 109f)
    }
    drawPath(innerArch, gold.copy(alpha = 0.65f), style = Stroke(1.25f, cap = StrokeCap.Round))
    drawLine(gold, Offset(141f, 109f + fy), Offset(179f, 92f + fy), 1.6f, StrokeCap.Round)
    drawLine(gold, Offset(179f, 109f + fy), Offset(141f, 92f + fy), 1.6f, StrokeCap.Round)
    val bk = Path().apply {
        moveTo(160f, 94f + fy); cubicTo(150f, 85f + fy, 138f, 82f + fy, 128f, 86f + fy)
        lineTo(134f, 72f + fy); cubicTo(143f, 69f + fy, 152f, 72f + fy, 160f, 80f + fy)
        cubicTo(168f, 72f + fy, 177f, 69f + fy, 186f, 72f + fy)
        lineTo(192f, 86f + fy); cubicTo(182f, 82f + fy, 170f, 85f + fy, 160f, 94f + fy)
        moveTo(160f, 80f + fy); lineTo(160f, 94f + fy)
    }
    drawPath(bk, Color(0xFF043B2D).copy(alpha = 0.65f))
    drawPath(bk, gold, style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val cy = 56f + fy * 0.6f
    val moon = Path().apply {
        moveTo(163f, cy - 8.5f); cubicTo(151f, cy - 10f, 148f, cy + 10f, 163f, cy + 8.5f)
        cubicTo(155f, cy + 6f, 155f, cy - 6f, 163f, cy - 8.5f); close()
    }
    drawPath(moon, gold)
    val a = 0.65f + 0.35f * ((sin(wave * 2 * PI) + 1.0) / 2.0).toFloat()
    drawFourPointStar(166.5f, cy - 1f, 4.4f, Color(0xFFFFFCE8).copy(alpha = a))
    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.16f + 0.10f * breathe), Color.Transparent), Offset(160f, cy), 18f), 18f, Offset(160f, cy))
}

private fun DrawScope.drawEnglishOasisArt(gold: Color, ray: Color, wave: Float, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 76f, 106f, 0.28f)
    val back = Path().apply {
        moveTo(175f, 49f - fy * 0.4f); lineTo(199f, 49f - fy * 0.4f)
        cubicTo(204f, 49f - fy * 0.4f, 206f, 52f - fy * 0.4f, 206f, 56f - fy * 0.4f)
        lineTo(206f, 69f - fy * 0.4f); cubicTo(206f, 73f - fy * 0.4f, 204f, 75f - fy * 0.4f, 199f, 75f - fy * 0.4f)
        lineTo(196f, 75f - fy * 0.4f); lineTo(198f, 82f - fy * 0.4f); lineTo(189f, 75f - fy * 0.4f)
        lineTo(175f, 75f - fy * 0.4f); close()
    }
    drawPath(back, Color(0xFF043B2D).copy(alpha = 0.65f))
    drawPath(back, ray.copy(alpha = 0.72f), style = Stroke(1.35f, join = StrokeJoin.Round))
    repeat(4) { i ->
        val bx = 180f + i * 5.8f
        val bh = 4f + 7f * ((sin(wave * 2 * PI + i * 1.1) + 1.0) / 2.0).toFloat()
        drawLine(gold.copy(alpha = 0.85f), Offset(bx, 62f - bh / 2f - fy * 0.4f), Offset(bx, 62f + bh / 2f - fy * 0.4f), 1.6f, StrokeCap.Round)
    }
    val bubble = Path().apply {
        moveTo(126f, 52f + fy); lineTo(169f, 52f + fy)
        cubicTo(174.5f, 52f + fy, 178f, 55.5f + fy, 178f, 61f + fy)
        lineTo(178f, 86f + fy); cubicTo(178f, 91.5f + fy, 174.5f, 95f + fy, 169f, 95f + fy)
        lineTo(136f, 95f + fy); lineTo(124f, 105f + fy); lineTo(126f, 95f + fy)
        cubicTo(120f, 94.5f + fy, 117f, 91f + fy, 117f, 86f + fy)
        lineTo(117f, 61f + fy); cubicTo(117f, 55.5f + fy, 120.5f, 52f + fy, 126f, 52f + fy); close()
    }
    drawPath(bubble, Color(0xFF043B2D).copy(alpha = 0.85f))
    drawPath(bubble, gold, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val letterA = Path().apply {
        moveTo(139f, 84f + fy); lineTo(147.5f, 62f + fy); lineTo(156f, 84f + fy)
        moveTo(141.8f, 77f + fy); lineTo(153.2f, 77f + fy)
    }
    drawPath(letterA, gold, style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(ray.copy(alpha = 0.45f), 11f, Offset(189f, 96f + fy * 0.3f), style = Stroke(1.1f))
    drawOval(ray.copy(alpha = 0.35f), Offset(183.5f, 85f + fy * 0.3f), Size(11f, 22f), style = Stroke(0.95f))
    drawLine(ray.copy(alpha = 0.35f), Offset(178f, 96f + fy * 0.3f), Offset(200f, 96f + fy * 0.3f), 0.95f)
    drawFourPointStar(111f, 48f + fy * 0.5f, 3.8f, gold.copy(alpha = 0.65f + 0.35f * breathe))
}
private fun DrawScope.drawUnifiedEcosystemArt(gold: Color, ray: Color, breathe: Float, fy: Float) {
    drawSubtleGrid(ray, 98f, 34f, 222f, 120f, 12f, 0.06f)
    drawSideRays(ray, 160f, 78f, 80f, 108f, 0.25f)
    drawCircle(ray.copy(alpha = 0.24f), 46f, Offset(160f, 78f), style = Stroke(0.95f))
    val nodes = listOf(Offset(118f, 54f), Offset(202f, 54f), Offset(118f, 102f), Offset(202f, 102f))
    nodes.forEach { n ->
        drawLine(ray.copy(alpha = 0.38f), Offset(160f, 78f + fy * 0.5f), n, 1.0f)
        drawCircle(Color(0xFF043B2D), 8.5f, n)
        drawCircle(gold.copy(alpha = 0.8f), 8.5f, n, style = Stroke(1.3f))
        drawCircle(gold.copy(alpha = 0.55f + 0.45f * breathe), 2.3f, n)
    }
    drawCircle(Color(0xFF043B2D), 24f, Offset(160f, 78f + fy))
    drawCircle(gold, 24f, Offset(160f, 78f + fy), style = Stroke(1.65f))
    drawCircle(ray.copy(alpha = 0.32f), 20f, Offset(160f, 78f + fy), style = Stroke(0.9f))
    val cap = Path().apply {
        moveTo(160f, 65f + fy); lineTo(175f, 73f + fy); lineTo(160f, 81f + fy); lineTo(145f, 73f + fy); close()
        moveTo(150.5f, 76f + fy); lineTo(150.5f, 84f + fy)
        cubicTo(154f, 88f + fy, 166f, 88f + fy, 169.5f, 84f + fy); lineTo(169.5f, 76f + fy)
        moveTo(175f, 73f + fy); lineTo(175f, 84.5f + fy)
    }
    drawPath(cap, gold, style = Stroke(1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawSmartTrackingArt(gold: Color, ray: Color, scan: Float, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 76f, 106f, 0.28f)
    drawRoundRect(Color(0xFF043B2D).copy(alpha = 0.78f), Offset(130f, 46f + fy), Size(56f, 66f), CornerRadius(7f, 7f))
    drawRoundRect(gold, Offset(130f, 46f + fy), Size(56f, 66f), CornerRadius(7f, 7f), style = Stroke(1.65f))
    drawRoundRect(Color(0xFF043B2D), Offset(146f, 40.5f + fy), Size(24f, 9.5f), CornerRadius(3.5f, 3.5f))
    drawRoundRect(gold, Offset(146f, 40.5f + fy), Size(24f, 9.5f), CornerRadius(3.5f, 3.5f), style = Stroke(1.45f))
    listOf(0.88f, 0.65f, 0.94f).forEachIndexed { i, pct ->
        val y = 64f + i * 16f + fy
        val ck = Path().apply { moveTo(138f, y); lineTo(140.4f, y + 2.4f); lineTo(144.2f, y - 2.4f) }
        drawPath(ck, gold.copy(alpha = 0.9f), style = Stroke(1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(ray.copy(alpha = 0.28f), Offset(149f, y), Offset(177f, y), 2.4f, StrokeCap.Round)
        val fillLen = 28f * pct * (0.85f + 0.15f * scan)
        drawLine(gold.copy(alpha = 0.85f), Offset(149f, y), Offset(149f + fillLen, y), 2.4f, StrokeCap.Round)
    }
    val cx = 191f; val cy = 94f + fy * 0.7f
    drawCircle(Color(0xFF043B2D), 15.5f, Offset(cx, cy))
    drawCircle(ray.copy(alpha = 0.26f), 15.5f, Offset(cx, cy), style = Stroke(2.0f))
    drawArc(Color(0xFF34D399), -90f, 265f + 25f * breathe, false, Offset(cx - 15.5f, cy - 15.5f), Size(31f, 31f), style = Stroke(2.2f, cap = StrokeCap.Round))
    val ok = Path().apply { moveTo(cx - 5f, cy + 0.5f); lineTo(cx - 1.3f, cy + 4.3f); lineTo(cx + 5.5f, cy - 3.5f) }
    drawPath(ok, gold, style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
private fun DrawScope.drawSocialCommunityArt(gold: Color, ray: Color, wave: Float, breathe: Float, fy: Float) {
    drawSideRays(ray, 160f, 78f, 78f, 108f, 0.28f)
    val cTop = Offset(160f, 64f + fy); val cLeft = Offset(118f, 92f - fy * 0.35f); val cRight = Offset(202f, 92f - fy * 0.35f)
    val arcL = Path().apply { moveTo(cLeft.x + 14f, cLeft.y - 6f); cubicTo(135f, 71f, 143f, 66f, cTop.x - 16f, cTop.y + 4f) }
    val arcR = Path().apply { moveTo(cRight.x - 14f, cRight.y - 6f); cubicTo(185f, 71f, 177f, 66f, cTop.x + 16f, cTop.y + 4f) }
    val arcB = Path().apply { moveTo(cLeft.x + 16f, cLeft.y + 6f); cubicTo(145f, 110f, 175f, 110f, cRight.x - 16f, cRight.y + 6f) }
    listOf(arcL, arcR, arcB).forEach { drawPath(it, ray.copy(alpha = 0.45f), style = Stroke(1.2f, cap = StrokeCap.Round)) }
    val t = wave; val mt = 1f - t
    val px = mt*mt*mt*(cLeft.x + 16f) + 3*mt*mt*t*145f + 3*mt*t*t*175f + t*t*t*(cRight.x - 16f)
    val py = mt*mt*mt*(cLeft.y + 6f) + 3*mt*mt*t*110f + 3*mt*t*t*110f + t*t*t*(cRight.y + 6f)
    drawCircle(gold.copy(alpha = 0.55f + 0.4f * breathe), 2.8f, Offset(px, py))
    listOf(Triple(cTop, 17.5f, true), Triple(cLeft, 13.5f, false), Triple(cRight, 13.5f, false)).forEach { (c, r, main) ->
        drawCircle(Color(0xFF043B2D).copy(alpha = 0.9f), r, c)
        drawCircle(if (main) gold else ray.copy(alpha = 0.85f), r, c, style = Stroke(if (main) 1.7f else 1.4f))
        val hr = r * 0.25f
        drawCircle(if (main) gold else ray, hr, Offset(c.x, c.y - r * 0.20f), style = Stroke(1.35f))
        val sh = Path().apply {
            moveTo(c.x - r * 0.52f, c.y + r * 0.52f)
            cubicTo(c.x - r * 0.44f, c.y + r * 0.14f, c.x + r * 0.44f, c.y + r * 0.14f, c.x + r * 0.52f, c.y + r * 0.52f)
        }
        drawPath(sh, if (main) gold else ray, style = Stroke(1.35f, cap = StrokeCap.Round))
    }
    drawFourPointStar(160f, 38f + fy * 0.5f, 4.2f, Color(0xFFFFFCE8).copy(alpha = 0.7f + 0.3f * breathe))
}
