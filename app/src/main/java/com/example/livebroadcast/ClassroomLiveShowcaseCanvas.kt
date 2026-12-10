package com.example.livebroadcast

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

@Composable
fun ClassroomLiveShowcaseSceneArt(
    sceneIndex: Int, sceneProgress: Float, ambientPhase: Float, modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawStageBackdrop(ambientPhase)
        when (sceneIndex) {
            0 -> drawSmartStudioScene(sceneProgress, ambientPhase)
            1 -> drawPrivacyRoutingScene(sceneProgress, ambientPhase)
            else -> drawInstantSyncScene(sceneProgress, ambientPhase)
        }
    }
}

private fun DrawScope.drawStageBackdrop(phase: Float) {
    val cx = size.width / 2f; val cy = size.height / 2f
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFF0F3D34), Color(0xFF0B1524), Color(0xFF060B14)),
            Offset(cx, cy * 0.85f), size.maxDimension * 0.85f
        )
    )
    val step = size.width / 10f
    val grid = Color(0xFF34D399).copy(alpha = 0.06f)
    for (i in 1..9) drawLine(grid, Offset(step * i, 0f), Offset(step * i, size.height), 1f)
    for (j in 1..(size.height / step).toInt()) drawLine(grid, Offset(0f, step * j), Offset(size.width, step * j), 1f)
    for (i in 0..11) {
        val a = (phase * 2f * PI + i * 0.55).toFloat()
        val px = cx + cos(a + i) * size.width * (0.22f + (i % 4) * 0.08f)
        val py = cy + sin(a * 0.8f + i) * size.height * (0.20f + (i % 3) * 0.09f)
        val al = 0.16f + 0.18f * (0.5f + 0.5f * sin(phase * 2f * PI + i).toFloat())
        val col = if (i % 2 == 0) Color(0xFF34D399) else Color(0xFF38BDF8)
        drawCircle(col.copy(alpha = al), 2.2f + (i % 3) * 1.4f, Offset(px, py))
    }
}

private fun DrawScope.drawSmartStudioScene(progress: Float, phase: Float) {
    val w = size.width; val h = size.height
    val rev = (progress / 0.25f).coerceIn(0f, 1f)
    val bw = w * 0.76f * (0.86f + 0.14f * rev)
    val bh = h * 0.48f * (0.86f + 0.14f * rev)
    val left = (w - bw) / 2f; val top = h * 0.14f + (1f - rev) * 18f
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFF102A2E), Color(0xFF0E1D2F))), Offset(left, top), Size(bw, bh), CornerRadius(22f, 22f), alpha = rev)
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF38BDF8))), Offset(left, top), Size(bw, bh), CornerRadius(22f, 22f), style = Stroke(2.6f), alpha = rev * 0.9f)
    val drawT = ((progress - 0.18f) / 0.58f).coerceIn(0f, 1f)
    if (drawT > 0.01f) {
        val path = Path(); val steps = 40; val maxS = (steps * drawT).toInt().coerceAtLeast(1)
        var tip = Offset(left + bw * 0.12f, top + bh * 0.55f)
        for (i in 0..maxS) {
            val f = i / steps.toFloat()
            val x = left + bw * (0.10f + f * 0.52f)
            val y = top + bh * 0.56f - sin(f * 2.5f * PI + phase * 1.4f).toFloat() * bh * 0.22f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y); tip = Offset(x, y)
        }
        drawPath(path, Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF38BDF8))), style = Stroke(4.2f, cap = StrokeCap.Round))
        drawCircle(Color.White, 5.5f, tip)
        drawCircle(Color(0xFF38BDF8).copy(alpha = 0.35f), 13f, tip)
    }
    for (idx in 0..3) {
        val lt = ((progress - 0.25f - idx * 0.10f) / 0.18f).coerceIn(0f, 1f)
        if (lt > 0f) {
            val lx = left + bw * 0.68f; val ly = top + bh * (0.30f + idx * 0.15f)
            drawLine(Color(0xFF94A3B8).copy(alpha = 0.85f * lt), Offset(lx, ly), Offset(lx + bw * 0.22f * lt, ly), 4f, StrokeCap.Round)
        }
    }
    val beacon = Offset(left + bw * 0.12f, top + bh * 0.18f)
    drawCircle(Color(0xFFEF4444).copy(alpha = (1f - phase) * 0.6f), 8f + phase * 22f, beacon, style = Stroke(2.2f))
    drawCircle(Color(0xFFEF4444), 6.5f, beacon)
    val eqY = top + bh + h * 0.18f; val bars = 13; val span = bw * 0.72f; val sx = (w - span) / 2f
    for (i in 0 until bars) {
        val wv = 0.25f + 0.75f * (0.5f + 0.5f * sin(phase * 4f * PI + i * 0.75).toFloat())
        val bhBar = h * 0.11f * wv * rev; val x = sx + i * (span / (bars - 1))
        drawLine(Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF0EA5E9))), Offset(x, eqY + bhBar / 2f), Offset(x, eqY - bhBar / 2f), 6f, StrokeCap.Round)
    }
}

private fun DrawScope.drawPrivacyRoutingScene(progress: Float, phase: Float) {
    val cx = size.width / 2f; val cy = size.height * 0.48f
    val r = min(size.width, size.height) * 0.14f
    drawCircle(Color(0xFF34D399).copy(alpha = 0.28f), r * 1.65f, Offset(cx, cy), style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), phase * 44f)))
    drawCircle(Brush.radialGradient(listOf(Color(0xFF10B981).copy(alpha = 0.42f), Color.Transparent), Offset(cx, cy), r * 1.9f), r * 1.9f, Offset(cx, cy))
    val shield = Path().apply {
        moveTo(cx, cy - r * 0.92f); lineTo(cx + r * 0.78f, cy - r * 0.45f)
        lineTo(cx + r * 0.66f, cy + r * 0.35f); lineTo(cx, cy + r * 0.95f)
        lineTo(cx - r * 0.66f, cy + r * 0.35f); lineTo(cx - r * 0.78f, cy - r * 0.45f); close()
    }
    drawPath(shield, Color(0xFF0F2E28)); drawPath(shield, Color(0xFF34D399), style = Stroke(3.2f))
    val allowed = listOf(Offset(size.width * 0.18f, size.height * 0.22f), Offset(size.width * 0.82f, size.height * 0.22f), Offset(size.width * 0.50f, size.height * 0.84f))
    val blocked = listOf(Offset(size.width * 0.16f, size.height * 0.72f), Offset(size.width * 0.84f, size.height * 0.72f))
    val beamT = ((progress - 0.12f) / 0.55f).coerceIn(0f, 1f)
    allowed.forEachIndexed { idx, t ->
        val cur = Offset(cx + (t.x - cx) * beamT, cy + (t.y - cy) * beamT)
        drawLine(Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF38BDF8)), Offset(cx, cy), t), Offset(cx, cy), cur, 3f, StrokeCap.Round)
        val pPos = ((phase + idx * 0.33f) % 1f) * beamT
        drawCircle(Color.White, 4.5f, Offset(cx + (t.x - cx) * pPos, cy + (t.y - cy) * pPos))
        val ok = beamT > 0.85f
        drawCircle(Color(0xFF0F2937), 20f, t)
        drawCircle(if (ok) Color(0xFF34D399) else Color(0xFF475569), 20f, t, style = Stroke(2.8f))
        if (ok) drawCircle(Color(0xFF34D399).copy(alpha = (1f - phase) * 0.55f), 20f + phase * 18f, t, style = Stroke(2f))
        drawCircle(Color(0xFF34D399), 6f, t)
    }
    blocked.forEach { n ->
        drawLine(Color(0xFF64748B).copy(alpha = 0.28f), Offset(cx + (n.x - cx) * 0.45f, cy + (n.y - cy) * 0.45f), n, 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
        drawCircle(Color(0xFF1E293B), 16f, n); drawCircle(Color(0xFFEF4444).copy(alpha = 0.55f), 16f, n, style = Stroke(2f))
        drawLine(Color(0xFFEF4444).copy(alpha = 0.7f), Offset(n.x - 5f, n.y - 5f), Offset(n.x + 5f, n.y + 5f), 2.2f, StrokeCap.Round)
        drawLine(Color(0xFFEF4444).copy(alpha = 0.7f), Offset(n.x + 5f, n.y - 5f), Offset(n.x - 5f, n.y + 5f), 2.2f, StrokeCap.Round)
    }
}

private fun DrawScope.drawInstantSyncScene(progress: Float, phase: Float) {
    val w = size.width; val h = size.height
    val txL = w * 0.10f; val txT = h * 0.24f; val txW = w * 0.28f; val txH = h * 0.52f
    drawRoundRect(Color(0xFF132238), Offset(txL, txT), Size(txW, txH), CornerRadius(18f, 18f))
    drawRoundRect(Color(0xFF38BDF8), Offset(txL, txT), Size(txW, txH), CornerRadius(18f, 18f), style = Stroke(2.5f))
    val txC = Offset(txL + txW / 2f, txT + txH * 0.45f)
    drawCircle(Color(0xFFEF4444).copy(alpha = (1f - phase) * 0.55f), 10f + phase * 22f, txC, style = Stroke(2.2f))
    drawCircle(Color(0xFFEF4444), 9f, txC)

    val rxL = w * 0.62f; val rxT = h * 0.20f; val rxW = w * 0.28f; val rxH = h * 0.60f
    val syncT = ((progress - 0.15f) / 0.50f).coerceIn(0f, 1f)
    val arrT = ((progress - 0.55f) / 0.35f).coerceIn(0f, 1f)
    drawRoundRect(Color(0xFF0E2528), Offset(rxL, rxT), Size(rxW, rxH), CornerRadius(20f, 20f))
    drawRoundRect(if (arrT > 0.2f) Color(0xFF34D399) else Color(0xFF475569), Offset(rxL, rxT), Size(rxW, rxH), CornerRadius(20f, 20f), style = Stroke(2.8f))

    val sx = txL + txW + 6f; val ex = rxL - 6f; val sy = h * 0.48f
    val arc = Path().apply { moveTo(sx, sy); quadraticBezierTo(w * 0.50f, h * 0.20f, sx + (ex - sx) * syncT, sy) }
    drawPath(arc, Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF34D399))), style = Stroke(3.8f, cap = StrokeCap.Round))
    if (syncT > 0.05f) {
        val px = sx + (ex - sx) * (phase * syncT)
        val py = sy - sin(phase * PI).toFloat() * h * 0.14f * syncT
        drawCircle(Color.White, 5f, Offset(px, py))
        drawCircle(Color(0xFF34D399).copy(alpha = 0.4f), 11f, Offset(px, py))
    }
    if (arrT > 0.05f) {
        val pTop = rxT + 14f - (1f - arrT) * 14f
        drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF059669), Color(0xFF0EA5E9))), Offset(rxL + 10f, pTop), Size(rxW - 20f, rxH * 0.16f), CornerRadius(10f, 10f), alpha = arrT)
        drawRoundRect(Color(0xFF16373B), Offset(rxL + 10f, rxT + rxH * 0.28f), Size(rxW - 20f, rxH * 0.42f), CornerRadius(12f, 12f), alpha = arrT)
        val pcx = rxL + rxW / 2f; val pcy = rxT + rxH * 0.49f
        val tri = Path().apply { moveTo(pcx - 7f, pcy - 9f); lineTo(pcx + 10f, pcy); lineTo(pcx - 7f, pcy + 9f); close() }
        drawPath(tri, Color(0xFF34D399).copy(alpha = arrT))
    }
}
