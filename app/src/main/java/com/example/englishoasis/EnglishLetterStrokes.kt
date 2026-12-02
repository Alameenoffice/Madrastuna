package com.example.englishoasis

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * نقطة معيارية (0f..1f) داخل دفتر الأسطر الأربعة الإنكليزي.
 */
data class EnglishNormPoint(val x: Float, val y: Float)

/**
 * خط كتابة واحد مرقّم ضمن مسار الحرف، مع دعم النقاط السريعة للحرفين (i, j).
 */
data class EnglishLetterStroke(
    val points: List<EnglishNormPoint>,
    val isDot: Boolean = false
)

/**
 * توصيف هندسي كامل لمسارات كتابة حرف واحد (كبير أو صغير) مضبوط على الأسطر الأربعة.
 */
data class EnglishLetterStrokeSpec(
    val letter: Char,
    val isUppercase: Boolean,
    val strokes: List<EnglishLetterStroke>
)

/**
 * مسارات الكتابة الهندسية الكاملة لجميع الـ 52 شكلاً (A–Z و a–z)
 * مضبوطة بدقة على نسب دفتر الأسطر الإنكليزية الأربعة:
 * - LINE_TOP (0.16f): السطر العلوي (Sky line)
 * - LINE_MID (0.44f): السطر الأوسط المتقطّع (Waist / x-height line)
 * - LINE_BASE (0.72f): سطر الأساس الملوّن (Baseline)
 * - LINE_BOTTOM (0.90f): السطر السفلي لذيول الحروف g, j, p, q, y (Descender line)
 */
object EnglishLetterStrokes {
    const val LINE_TOP = 0.16f
    const val LINE_MID = 0.44f
    const val LINE_BASE = 0.72f
    const val LINE_BOTTOM = 0.90f

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, steps: Int = 18): EnglishLetterStroke {
        val pts = (0..steps).map { i ->
            val t = i.toFloat() / steps.toFloat()
            EnglishNormPoint(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)
        }
        return EnglishLetterStroke(pts)
    }

    private fun polyline(vararg anchors: Pair<Float, Float>, stepsPerSegment: Int = 14): EnglishLetterStroke {
        val pts = ArrayList<EnglishNormPoint>()
        for (seg in 0 until anchors.lastIndex) {
            val (x1, y1) = anchors[seg]
            val (x2, y2) = anchors[seg + 1]
            val startIdx = if (seg == 0) 0 else 1
            for (i in startIdx..stepsPerSegment) {
                val t = i.toFloat() / stepsPerSegment.toFloat()
                pts.add(EnglishNormPoint(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t))
            }
        }
        return EnglishLetterStroke(pts)
    }

    private fun arc(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        startDeg: Float,
        sweepDeg: Float,
        steps: Int = 28
    ): EnglishLetterStroke {
        val pts = (0..steps).map { i ->
            val deg = startDeg + sweepDeg * (i.toFloat() / steps.toFloat())
            val rad = deg * (PI / 180.0)
            EnglishNormPoint(
                cx + cos(rad).toFloat() * rx,
                cy + sin(rad).toFloat() * ry
            )
        }
        return EnglishLetterStroke(pts)
    }

    private fun cubic(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        steps: Int = 24
    ): EnglishLetterStroke {
        val pts = (0..steps).map { i ->
            val t = i.toFloat() / steps.toFloat()
            val u = 1f - t
            val x = u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3
            val y = u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3
            EnglishNormPoint(x, y)
        }
        return EnglishLetterStroke(pts)
    }

    private fun concat(vararg parts: EnglishLetterStroke): EnglishLetterStroke {
        val merged = ArrayList<EnglishNormPoint>()
        parts.forEachIndexed { idx, stroke ->
            if (idx == 0) {
                merged.addAll(stroke.points)
            } else {
                val first = stroke.points.firstOrNull()
                val prev = merged.lastOrNull()
                val dropFirst = first != null && prev != null && hypot(first.x - prev.x, first.y - prev.y) < 0.004f
                merged.addAll(if (dropFirst) stroke.points.drop(1) else stroke.points)
            }
        }
        return EnglishLetterStroke(merged)
    }

    private fun dot(x: Float, y: Float): EnglishLetterStroke = EnglishLetterStroke(
        points = listOf(EnglishNormPoint(x, y), EnglishNormPoint(x, y + 0.004f)),
        isDot = true
    )

    // =========================================================================
    // الحروف الكبيرة الكاملة (26 حرفاً: A–Z) — مضبوطة بين LINE_TOP و LINE_BASE
    // =========================================================================
    private val uppercaseMap: Map<Char, EnglishLetterStrokeSpec> = mapOf(
        'A' to EnglishLetterStrokeSpec('A', true, listOf(
            line(0.50f, LINE_TOP, 0.28f, LINE_BASE),
            line(0.50f, LINE_TOP, 0.72f, LINE_BASE),
            line(0.355f, 0.52f, 0.645f, 0.52f)
        )),
        'B' to EnglishLetterStrokeSpec('B', true, listOf(
            line(0.33f, LINE_TOP, 0.33f, LINE_BASE),
            concat(
                line(0.33f, LINE_TOP, 0.52f, LINE_TOP, 8),
                arc(0.52f, 0.30f, 0.14f, 0.14f, -90f, 180f, 18),
                line(0.52f, LINE_MID, 0.33f, LINE_MID, 8)
            ),
            concat(
                line(0.33f, LINE_MID, 0.54f, LINE_MID, 8),
                arc(0.54f, 0.58f, 0.155f, 0.14f, -90f, 180f, 18),
                line(0.54f, LINE_BASE, 0.33f, LINE_BASE, 8)
            )
        )),
        'C' to EnglishLetterStrokeSpec('C', true, listOf(
            arc(0.52f, LINE_MID, 0.22f, 0.28f, -44f, -272f, 34)
        )),
        'D' to EnglishLetterStrokeSpec('D', true, listOf(
            line(0.32f, LINE_TOP, 0.32f, LINE_BASE),
            concat(
                line(0.32f, LINE_TOP, 0.48f, LINE_TOP, 8),
                arc(0.48f, LINE_MID, 0.22f, 0.28f, -90f, 180f, 26),
                line(0.48f, LINE_BASE, 0.32f, LINE_BASE, 8)
            )
        )),
        'E' to EnglishLetterStrokeSpec('E', true, listOf(
            line(0.33f, LINE_TOP, 0.33f, LINE_BASE),
            line(0.33f, LINE_TOP, 0.68f, LINE_TOP),
            line(0.33f, LINE_MID, 0.63f, LINE_MID),
            line(0.33f, LINE_BASE, 0.69f, LINE_BASE)
        )),
        'F' to EnglishLetterStrokeSpec('F', true, listOf(
            line(0.34f, LINE_TOP, 0.34f, LINE_BASE),
            line(0.34f, LINE_TOP, 0.68f, LINE_TOP),
            line(0.34f, LINE_MID, 0.63f, LINE_MID)
        )),
        'G' to EnglishLetterStrokeSpec('G', true, listOf(
            arc(0.50f, LINE_MID, 0.22f, 0.28f, -40f, -295f, 34),
            polyline(0.52f to 0.48f, 0.71f to 0.48f, 0.71f to LINE_BASE, stepsPerSegment = 12)
        )),
        'H' to EnglishLetterStrokeSpec('H', true, listOf(
            line(0.31f, LINE_TOP, 0.31f, LINE_BASE),
            line(0.69f, LINE_TOP, 0.69f, LINE_BASE),
            line(0.31f, LINE_MID, 0.69f, LINE_MID)
        )),
        'I' to EnglishLetterStrokeSpec('I', true, listOf(
            line(0.50f, LINE_TOP, 0.50f, LINE_BASE),
            line(0.36f, LINE_TOP, 0.64f, LINE_TOP),
            line(0.36f, LINE_BASE, 0.64f, LINE_BASE)
        )),
        'J' to EnglishLetterStrokeSpec('J', true, listOf(
            concat(
                line(0.58f, LINE_TOP, 0.58f, 0.57f, 16),
                arc(0.45f, 0.57f, 0.13f, 0.15f, 0f, 165f, 18)
            ),
            line(0.42f, LINE_TOP, 0.70f, LINE_TOP)
        )),
        'K' to EnglishLetterStrokeSpec('K', true, listOf(
            line(0.33f, LINE_TOP, 0.33f, LINE_BASE),
            line(0.68f, LINE_TOP, 0.34f, 0.46f),
            line(0.42f, 0.40f, 0.70f, LINE_BASE)
        )),
        'L' to EnglishLetterStrokeSpec('L', true, listOf(
            line(0.34f, LINE_TOP, 0.34f, LINE_BASE),
            line(0.34f, LINE_BASE, 0.68f, LINE_BASE)
        )),
        'M' to EnglishLetterStrokeSpec('M', true, listOf(
            line(0.25f, LINE_TOP, 0.25f, LINE_BASE),
            line(0.25f, LINE_TOP, 0.50f, 0.55f),
            line(0.50f, 0.55f, 0.75f, LINE_TOP),
            line(0.75f, LINE_TOP, 0.75f, LINE_BASE)
        )),
        'N' to EnglishLetterStrokeSpec('N', true, listOf(
            line(0.30f, LINE_TOP, 0.30f, LINE_BASE),
            line(0.30f, LINE_TOP, 0.70f, LINE_BASE),
            line(0.70f, LINE_TOP, 0.70f, LINE_BASE)
        )),
        'O' to EnglishLetterStrokeSpec('O', true, listOf(
            arc(0.50f, LINE_MID, 0.22f, 0.28f, -90f, -360f, 36)
        )),
        'P' to EnglishLetterStrokeSpec('P', true, listOf(
            line(0.34f, LINE_TOP, 0.34f, LINE_BASE),
            concat(
                line(0.34f, LINE_TOP, 0.53f, LINE_TOP, 8),
                arc(0.53f, 0.31f, 0.15f, 0.15f, -90f, 180f, 18),
                line(0.53f, 0.46f, 0.34f, 0.46f, 8)
            )
        )),
        'Q' to EnglishLetterStrokeSpec('Q', true, listOf(
            arc(0.50f, LINE_MID, 0.22f, 0.28f, -90f, -360f, 36),
            line(0.55f, 0.58f, 0.74f, 0.75f)
        )),
        'R' to EnglishLetterStrokeSpec('R', true, listOf(
            line(0.33f, LINE_TOP, 0.33f, LINE_BASE),
            concat(
                line(0.33f, LINE_TOP, 0.52f, LINE_TOP, 8),
                arc(0.52f, 0.305f, 0.15f, 0.145f, -90f, 180f, 18),
                line(0.52f, 0.45f, 0.33f, 0.45f, 8)
            ),
            line(0.49f, 0.45f, 0.70f, LINE_BASE)
        )),
        'S' to EnglishLetterStrokeSpec('S', true, listOf(
            concat(
                arc(0.50f, 0.30f, 0.17f, 0.14f, -25f, -245f, 20),
                arc(0.50f, 0.58f, 0.18f, 0.14f, -90f, 250f, 22)
            )
        )),
        'T' to EnglishLetterStrokeSpec('T', true, listOf(
            line(0.50f, LINE_TOP, 0.50f, LINE_BASE),
            line(0.27f, LINE_TOP, 0.73f, LINE_TOP)
        )),
        'U' to EnglishLetterStrokeSpec('U', true, listOf(
            concat(
                line(0.30f, LINE_TOP, 0.30f, 0.53f, 14),
                arc(0.50f, 0.53f, 0.20f, 0.19f, 180f, -180f, 22),
                line(0.70f, 0.53f, 0.70f, LINE_TOP, 14)
            )
        )),
        'V' to EnglishLetterStrokeSpec('V', true, listOf(
            line(0.28f, LINE_TOP, 0.50f, LINE_BASE),
            line(0.50f, LINE_BASE, 0.72f, LINE_TOP)
        )),
        'W' to EnglishLetterStrokeSpec('W', true, listOf(
            line(0.21f, LINE_TOP, 0.34f, LINE_BASE),
            line(0.34f, LINE_BASE, 0.50f, 0.35f),
            line(0.50f, 0.35f, 0.66f, LINE_BASE),
            line(0.66f, LINE_BASE, 0.79f, LINE_TOP)
        )),
        'X' to EnglishLetterStrokeSpec('X', true, listOf(
            line(0.30f, LINE_TOP, 0.70f, LINE_BASE),
            line(0.70f, LINE_TOP, 0.30f, LINE_BASE)
        )),
        'Y' to EnglishLetterStrokeSpec('Y', true, listOf(
            line(0.28f, LINE_TOP, 0.50f, LINE_MID),
            line(0.72f, LINE_TOP, 0.50f, LINE_MID),
            line(0.50f, LINE_MID, 0.50f, LINE_BASE)
        )),
        'Z' to EnglishLetterStrokeSpec('Z', true, listOf(
            polyline(
                0.30f to LINE_TOP,
                0.70f to LINE_TOP,
                0.30f to LINE_BASE,
                0.70f to LINE_BASE,
                stepsPerSegment = 14
            )
        ))
    )

    // =========================================================================
    // الحروف الصغيرة الكاملة (26 حرفاً: a–z) — مضبوطة بدقة على الأسطر الأربعة
    // =========================================================================
    private val lowercaseMap: Map<Char, EnglishLetterStrokeSpec> = mapOf(
        'a' to EnglishLetterStrokeSpec('a', false, listOf(
            arc(0.48f, 0.58f, 0.145f, 0.14f, -35f, -310f, 28),
            line(0.63f, LINE_MID, 0.63f, LINE_BASE)
        )),
        'b' to EnglishLetterStrokeSpec('b', false, listOf(
            line(0.36f, LINE_TOP, 0.36f, LINE_BASE),
            arc(0.50f, 0.58f, 0.145f, 0.14f, -145f, 300f, 28)
        )),
        'c' to EnglishLetterStrokeSpec('c', false, listOf(
            arc(0.51f, 0.58f, 0.145f, 0.14f, -40f, -280f, 28)
        )),
        'd' to EnglishLetterStrokeSpec('d', false, listOf(
            arc(0.49f, 0.58f, 0.145f, 0.14f, -35f, -305f, 28),
            line(0.64f, LINE_TOP, 0.64f, LINE_BASE)
        )),
        'e' to EnglishLetterStrokeSpec('e', false, listOf(
            concat(
                line(0.36f, 0.58f, 0.645f, 0.58f, 10),
                arc(0.50f, 0.58f, 0.145f, 0.14f, 0f, -318f, 28)
            )
        )),
        'f' to EnglishLetterStrokeSpec('f', false, listOf(
            concat(
                arc(0.56f, 0.25f, 0.10f, 0.09f, -20f, -160f, 14),
                line(0.46f, 0.25f, 0.46f, LINE_BASE, 16)
            ),
            line(0.35f, LINE_MID, 0.60f, LINE_MID)
        )),
        'g' to EnglishLetterStrokeSpec('g', false, listOf(
            arc(0.49f, 0.58f, 0.145f, 0.14f, -35f, -310f, 28),
            concat(
                line(0.635f, LINE_MID, 0.635f, 0.78f, 14),
                arc(0.50f, 0.78f, 0.135f, 0.12f, 0f, 158f, 16)
            )
        )),
        'h' to EnglishLetterStrokeSpec('h', false, listOf(
            line(0.36f, LINE_TOP, 0.36f, LINE_BASE),
            concat(
                arc(0.50f, 0.54f, 0.14f, 0.10f, 180f, 180f, 16),
                line(0.64f, 0.54f, 0.64f, LINE_BASE, 10)
            )
        )),
        'i' to EnglishLetterStrokeSpec('i', false, listOf(
            line(0.50f, LINE_MID, 0.50f, LINE_BASE),
            dot(0.50f, 0.32f)
        )),
        'j' to EnglishLetterStrokeSpec('j', false, listOf(
            concat(
                line(0.54f, LINE_MID, 0.54f, 0.79f, 16),
                arc(0.44f, 0.79f, 0.10f, 0.11f, 0f, 155f, 14)
            ),
            dot(0.54f, 0.32f)
        )),
        'k' to EnglishLetterStrokeSpec('k', false, listOf(
            line(0.37f, LINE_TOP, 0.37f, LINE_BASE),
            line(0.63f, LINE_MID, 0.38f, 0.59f),
            line(0.46f, 0.54f, 0.65f, LINE_BASE)
        )),
        'l' to EnglishLetterStrokeSpec('l', false, listOf(
            line(0.50f, LINE_TOP, 0.50f, LINE_BASE)
        )),
        'm' to EnglishLetterStrokeSpec('m', false, listOf(
            line(0.26f, LINE_MID, 0.26f, LINE_BASE),
            concat(
                arc(0.38f, 0.54f, 0.12f, 0.10f, 180f, 180f, 14),
                line(0.50f, 0.54f, 0.50f, LINE_BASE, 10)
            ),
            concat(
                arc(0.62f, 0.54f, 0.12f, 0.10f, 180f, 180f, 14),
                line(0.74f, 0.54f, 0.74f, LINE_BASE, 10)
            )
        )),
        'n' to EnglishLetterStrokeSpec('n', false, listOf(
            line(0.36f, LINE_MID, 0.36f, LINE_BASE),
            concat(
                arc(0.50f, 0.54f, 0.14f, 0.10f, 180f, 180f, 16),
                line(0.64f, 0.54f, 0.64f, LINE_BASE, 10)
            )
        )),
        'o' to EnglishLetterStrokeSpec('o', false, listOf(
            arc(0.50f, 0.58f, 0.145f, 0.14f, -90f, -360f, 32)
        )),
        'p' to EnglishLetterStrokeSpec('p', false, listOf(
            line(0.36f, LINE_MID, 0.36f, LINE_BOTTOM),
            arc(0.50f, 0.58f, 0.145f, 0.14f, -145f, 300f, 28)
        )),
        'q' to EnglishLetterStrokeSpec('q', false, listOf(
            arc(0.49f, 0.58f, 0.145f, 0.14f, -35f, -305f, 28),
            line(0.635f, LINE_MID, 0.635f, LINE_BOTTOM)
        )),
        'r' to EnglishLetterStrokeSpec('r', false, listOf(
            line(0.40f, LINE_MID, 0.40f, LINE_BASE),
            arc(0.52f, 0.54f, 0.12f, 0.10f, 180f, 130f, 14)
        )),
        's' to EnglishLetterStrokeSpec('s', false, listOf(
            concat(
                arc(0.50f, 0.51f, 0.12f, 0.07f, -22f, -248f, 16),
                arc(0.50f, 0.65f, 0.125f, 0.07f, -90f, 252f, 18)
            )
        )),
        't' to EnglishLetterStrokeSpec('t', false, listOf(
            concat(
                line(0.48f, 0.24f, 0.48f, 0.64f, 16),
                arc(0.55f, 0.64f, 0.07f, 0.08f, 180f, -125f, 10)
            ),
            line(0.36f, LINE_MID, 0.62f, LINE_MID)
        )),
        'u' to EnglishLetterStrokeSpec('u', false, listOf(
            concat(
                line(0.36f, LINE_MID, 0.36f, 0.60f, 10),
                arc(0.50f, 0.60f, 0.14f, 0.12f, 180f, -180f, 18),
                line(0.64f, 0.60f, 0.64f, LINE_MID, 10)
            ),
            line(0.64f, LINE_MID, 0.64f, LINE_BASE)
        )),
        'v' to EnglishLetterStrokeSpec('v', false, listOf(
            line(0.35f, LINE_MID, 0.50f, LINE_BASE),
            line(0.50f, LINE_BASE, 0.65f, LINE_MID)
        )),
        'w' to EnglishLetterStrokeSpec('w', false, listOf(
            line(0.24f, LINE_MID, 0.36f, LINE_BASE),
            line(0.36f, LINE_BASE, 0.50f, 0.50f),
            line(0.50f, 0.50f, 0.64f, LINE_BASE),
            line(0.64f, LINE_BASE, 0.76f, LINE_MID)
        )),
        'x' to EnglishLetterStrokeSpec('x', false, listOf(
            line(0.36f, LINE_MID, 0.64f, LINE_BASE),
            line(0.64f, LINE_MID, 0.36f, LINE_BASE)
        )),
        'y' to EnglishLetterStrokeSpec('y', false, listOf(
            line(0.35f, LINE_MID, 0.50f, 0.71f),
            cubic(0.65f, LINE_MID, 0.57f, 0.64f, 0.49f, 0.80f, 0.38f, LINE_BOTTOM, 22)
        )),
        'z' to EnglishLetterStrokeSpec('z', false, listOf(
            polyline(
                0.35f to LINE_MID,
                0.65f to LINE_MID,
                0.35f to LINE_BASE,
                0.65f to LINE_BASE,
                stepsPerSegment = 12
            )
        ))
    )

    fun specFor(letter: Char, isUppercase: Boolean): EnglishLetterStrokeSpec {
        return if (isUppercase) {
            uppercaseMap[letter.uppercaseChar()] ?: uppercaseMap.getValue('A')
        } else {
            lowercaseMap[letter.lowercaseChar()] ?: lowercaseMap.getValue('a')
        }
    }
}
