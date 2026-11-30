package com.example.mathoasis

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * تحويل أي عدد صحيح إلى أرقام عربية شرقية واضحة (٠١٢٣٤٥٦٧٨٩).
 */
internal fun Int.toArabicIndicDigits(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    val raw = this.toString()
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        if (ch in '0'..'9') sb.append(arabicDigits[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

/**
 * مساعد صوتي آمن لتشغيل المؤثرات الحقيقية من res/raw عبر getIdentifier:
 * - يعمل بصمت تام دون أي خطأ إذا لم يُرفع الملف بعد.
 * - يعمل فوراً بمجرد وجود الملفات: math_sfx_snap، math_sfx_win، math_sfx_try.
 */
class MathSfxPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val activePlayers = CopyOnWriteArrayList<MediaPlayer>()

    @Volatile
    var isEnabled: Boolean = true

    @Volatile
    var volume: Float = 0.88f

    @Volatile
    var hapticsEnabled: Boolean = true

    fun applySettings(settings: MathOasisAudioSettings) {
        isEnabled = settings.sfxEnabled
        volume = settings.sfxVolume.coerceIn(0f, 1f)
        hapticsEnabled = settings.hapticsEnabled
    }

    fun playSnap() = playRawByName(SFX_SNAP)
    fun playJump() = playRawByName(SFX_JUMP)
    fun playBalance() = playRawByName(SFX_BALANCE)
    fun playTrain() = playRawByName(SFX_TRAIN)
    fun playPop() = playRawByName(SFX_POP)
    fun playWin() = playRawByName(SFX_WIN)
    fun playTry() = playRawByName(SFX_TRY)

    fun playPreview(volumeOverride: Float = volume) {
        val v = volumeOverride.coerceIn(0.08f, 1f)
        if (!playRawByName(SFX_POP, ignoreMute = true, volumeOverride = v)) {
            playRawByName(SFX_WIN, ignoreMute = true, volumeOverride = v)
        }
    }

    private fun playRawByName(
        rawName: String,
        ignoreMute: Boolean = false,
        volumeOverride: Float? = null
    ): Boolean {
        if (!ignoreMute && (!isEnabled || volume <= 0.01f)) return false
        val resId = appContext.resources.getIdentifier(rawName, "raw", appContext.packageName)
        if (resId == 0) return false
        val v = (volumeOverride ?: volume).coerceIn(0f, 1f)
        return runCatching {
            val mp = MediaPlayer.create(appContext, resId) ?: return false
            activePlayers.add(mp)
            mp.setVolume(v, v)
            mp.setOnCompletionListener { player ->
                activePlayers.remove(player)
                runCatching { player.release() }
            }
            mp.setOnErrorListener { player, _, _ ->
                activePlayers.remove(player)
                runCatching { player.release() }
                true
            }
            mp.start()
            true
        }.getOrDefault(false)
    }

    fun release() {
        val snapshot = activePlayers.toList()
        activePlayers.clear()
        snapshot.forEach { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
    }

    companion object {
        const val SFX_SNAP = "math_sfx_snap"
        const val SFX_JUMP = "math_sfx_jump"
        const val SFX_BALANCE = "math_sfx_balance"
        const val SFX_TRAIN = "math_sfx_train"
        const val SFX_POP = "math_sfx_pop"
        const val SFX_WIN = "math_sfx_win"
        const val SFX_TRY = "math_sfx_try"
    }
}

private data class MathConfettiParticle(
    val startXFrac: Float,
    val startYFrac: Float,
    val vx: Float,
    val vy: Float,
    val gravity: Float,
    val color: Color,
    val sizeDp: Float,
    val initialAngle: Float,
    val spinDegPerSec: Float,
    val shapeKind: Int // 0 = ribbon rect, 1 = circle, 2 = star
)

/**
 * طبقة قصاصات احتفال (Confetti) سلسة تعمل بـ withFrameNanos بـ 60 إطار/ثانية عند كل فوز أو إنجاز.
 * مرّر triggerKey > 0 وتزداد قيمته في كل مرة لإطلاق انفجار احتفالي جديد.
 */
@Composable
internal fun MathConfettiBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    var elapsedSec by remember(triggerKey) { mutableStateOf(0f) }
    var isRunning by remember(triggerKey) { mutableStateOf(true) }
    var lastFrameNanos by remember(triggerKey) { mutableLongStateOf(0L) }

    val particles = remember(triggerKey) {
        val rng = Random(triggerKey * 7919 + 131)
        val palette = listOf(
            Color(0xFFFACC15),
            Color(0xFF14B8A6),
            Color(0xFF38BDF8),
            Color(0xFFFF7A59),
            Color(0xFFEC4899),
            Color(0xFF22C55E),
            Color(0xFF8B5CF6)
        )
        List(44) { idx ->
            val angle = (-PI * 0.88 + rng.nextDouble() * PI * 0.76)
            val speed = 0.42f + rng.nextFloat() * 0.68f
            MathConfettiParticle(
                startXFrac = 0.18f + rng.nextFloat() * 0.64f,
                startYFrac = 0.28f + rng.nextFloat() * 0.20f,
                vx = (cos(angle) * speed * 0.65).toFloat(),
                vy = (sin(angle) * speed * 0.95).toFloat() - 0.16f,
                gravity = 1.05f + rng.nextFloat() * 0.45f,
                color = palette[idx % palette.size],
                sizeDp = 5.5f + rng.nextFloat() * 5.5f,
                initialAngle = rng.nextFloat() * 360f,
                spinDegPerSec = (if (rng.nextBoolean()) 1f else -1f) * (140f + rng.nextFloat() * 220f),
                shapeKind = idx % 3
            )
        }
    }

    LaunchedEffect(triggerKey) {
        elapsedSec = 0f
        isRunning = true
        lastFrameNanos = 0L
        while (elapsedSec < 2.15f) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastFrameNanos = frameNanos
            }
        }
        isRunning = false
    }

    if (!isRunning) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        val alpha = (1f - ((t - 1.35f) / 0.80f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
        if (alpha <= 0.01f) return@Canvas

        particles.forEach { p ->
            val px = (p.startXFrac + p.vx * t) * w
            val py = (p.startYFrac + p.vy * t + 0.5f * p.gravity * t * t) * h
            if (py > h + 40f || px < -40f || px > w + 40f) return@forEach

            val sz = p.sizeDp.dp.toPx()
            val rot = p.initialAngle + p.spinDegPerSec * t
            val drawColor = p.color.copy(alpha = alpha)

            when (p.shapeKind) {
                0 -> {
                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        drawRoundRect(
                            color = drawColor,
                            topLeft = Offset(px - sz * 0.65f, py - sz * 0.32f),
                            size = Size(sz * 1.3f, sz * 0.64f),
                            cornerRadius = CornerRadius(sz * 0.2f, sz * 0.2f)
                        )
                    }
                }
                1 -> {
                    drawCircle(
                        color = drawColor,
                        radius = sz * 0.46f,
                        center = Offset(px, py)
                    )
                }
                else -> {
                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        drawMathFivePointStar(
                            center = Offset(px, py),
                            outerRadius = sz * 0.62f,
                            innerRadius = sz * 0.28f,
                            filled = true
                        )
                    }
                }
            }
        }
    }
}
