package com.example.mathoasis

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SettingsMiniStarBurst(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float
)

/**
 * نافذة «ضبط الصوت والإعدادات» الطفولية ثلاثية الأبعاد (3D) بالكامل في واحة الرياضيات الذكية:
 * - إطار 3D بحافة سفلية بارزة 6.dp، يعلوه «لَبيب» مرتدياً سماعة رأس 3D ملونة مع نوتات موسيقية متصاعدة.
 * - تحكم صوت المعلمة (مفتاح 3D + شريط مستوى صوت 3D + زر جرّب الصوت).
 * - تحكم مؤثرات الألعاب (مفتاح 3D + شريط مستوى صوت 3D + زر جرّب المؤثر مع انفجار نجوم صغيرة).
 * - مفتاح 3D للاهتزاز اللطيف + اختيار مستوى التحدي + زر 3D عريض «حفظ والعودة للواحة».
 */
@Composable
fun MathOasis3DAudioSettingsDialog(
    initialSettings: MathOasisAudioSettings,
    activeLevel: MathDifficultyLevel,
    onUpdateSettings: (MathOasisAudioSettings) -> Unit,
    onSelectLevel: (MathDifficultyLevel) -> Unit,
    onTestVoice: (Float) -> Unit,
    onTestSfx: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var draft by remember(initialSettings) { mutableStateOf(initialSettings) }
    val labeebJumpY = remember { Animatable(0f) }
    var miniBurstTrigger by remember { mutableIntStateOf(0) }
    var miniStars by remember { mutableStateOf<List<SettingsMiniStarBurst>>(emptyList()) }

    val anySoundActive = (draft.voiceEnabled && draft.voiceVolume > 0.02f) ||
        (draft.sfxEnabled && draft.sfxVolume > 0.02f)

    // انفجار نجوم صغيرة احتفالية داخل النافذة عند النقر على «جرّب المؤثر»
    LaunchedEffect(miniBurstTrigger) {
        if (miniBurstTrigger <= 0) return@LaunchedEffect
        val rng = Random(miniBurstTrigger * 971 + 43)
        val palette = listOf(Color(0xFFFACC15), Color(0xFFEC4899), Color(0xFF0EA5E9), Color(0xFF10B981), Color(0xFF8B5CF6))
        var particles = List(16) { i ->
            val angle = i * (2.0 * PI / 16.0) + (rng.nextDouble() - 0.5) * 0.25
            val speed = 0.28f + rng.nextFloat() * 0.34f
            SettingsMiniStarBurst(
                x = 0.50f,
                y = 0.56f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat() - 0.14f,
                radius = 4.5f + rng.nextFloat() * 3.5f,
                color = palette[i % palette.size],
                alpha = 1f
            )
        }
        miniStars = particles
        var prevNanos = 0L
        while (particles.isNotEmpty()) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    particles = particles.mapNotNull { p ->
                        val na = p.alpha - dt * 1.15f
                        if (na <= 0.02f) null else p.copy(
                            x = p.x + p.vx * dt,
                            y = p.y + p.vy * dt,
                            vy = p.vy + 1.1f * dt,
                            alpha = na
                        )
                    }
                    miniStars = particles
                }
                prevNanos = frameNanos
            }
        }
    }

    Dialog(
        onDismissRequest = {
            onUpdateSettings(draft)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                // إطار اللوحة 3D مع الحافة السفلية البارزة 6.dp
                Box(modifier = Modifier.fillMaxWidth()) {
                    // الطبقة السفلية البارزة (6.dp 3D rim)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color(0xFF0284C7))
                    )

                    // جسم البطاقة الأبيض-السماوي المشرق
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.Transparent,
                        border = BorderStroke(3.dp, Color(0xFF38BDF8)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFE0F7FA),
                                        Color(0xFFFFFFFF),
                                        Color(0xFFF0FDFA)
                                    )
                                )
                            )
                            .testTag("math_3d_audio_settings_dialog")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 1. «لَبيب» بسماعة رأس 3D ملونة ونوتات موسيقية متصاعدة
                                LabeebWith3DHeadphonesHero(
                                    isMusicActive = anySoundActive,
                                    jumpOffsetY = labeebJumpY.value,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                )

                                Text(
                                    text = "ضبط الصوت وإعدادات الواحة",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = MathWorldPalette.InkDark,
                                    textAlign = TextAlign.Center
                                )

                                // 2. بطاقة «صوت المعلمة (النطق الصوتي)»
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = Color(0xFFF0F9FF),
                                    border = BorderStroke(1.8.dp, Color(0xFFBAE6FD)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Math3DSpeakerWaveIcon(
                                                active = draft.voiceEnabled,
                                                muted = !draft.voiceEnabled,
                                                modifier = Modifier.size(30.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "صوت المعلمة (النطق الصوتي)",
                                                    fontFamily = MathTajawalFont,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    color = MathWorldPalette.InkDark
                                                )
                                                Text(
                                                    text = if (draft.voiceEnabled) {
                                                        "مستوى الصوت ${(draft.voiceVolume * 100).toInt().toArabicIndicDigits()}٪"
                                                    } else {
                                                        "مكتوم حالياً"
                                                    },
                                                    fontFamily = MathTajawalFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    color = MathWorldPalette.InkSoft
                                                )
                                            }
                                            Math3DToggleSwitch(
                                                checked = draft.voiceEnabled,
                                                onCheckedChange = { enabled ->
                                                    if (draft.hapticsEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    val updated = draft.copy(voiceEnabled = enabled)
                                                    draft = updated
                                                    onUpdateSettings(updated)
                                                },
                                                testTagValue = "settings_voice_toggle"
                                            )
                                        }

                                        Math3DVolumeSlider(
                                            value = draft.voiceVolume,
                                            enabled = draft.voiceEnabled,
                                            fillStart = Color(0xFF38BDF8),
                                            fillEnd = Color(0xFF0284C7),
                                            onValueChange = { v ->
                                                val updated = draft.copy(voiceVolume = v, voiceEnabled = v > 0.02f)
                                                draft = updated
                                                onUpdateSettings(updated)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_voice_slider")
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            MathPlayful3DButton(
                                                onClick = {
                                                    if (draft.hapticsEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    onTestVoice(draft.voiceVolume)
                                                    scope.launch {
                                                        labeebJumpY.animateTo(-18f, spring(stiffness = 460f))
                                                        labeebJumpY.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 300f))
                                                    }
                                                },
                                                fillColor = Color(0xFF0EA5E9),
                                                shadowColor = Color(0xFF0369A1),
                                                cornerRadius = 15.dp,
                                                lipDepth = 3.dp,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                                testTagValue = "settings_test_voice_btn"
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Math3DSpeakerWaveIcon(active = true, modifier = Modifier.size(18.dp))
                                                    Text(
                                                        text = "جرّب الصوت",
                                                        fontFamily = MathTajawalFont,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.5.sp,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 3. بطاقة «مؤثرات الألعاب (SFX)»
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = Color(0xFFFFFBEB),
                                    border = BorderStroke(1.8.dp, Color(0xFFFDE68A)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Math3DSfxBellStarIcon(
                                                active = draft.sfxEnabled,
                                                muted = !draft.sfxEnabled,
                                                modifier = Modifier.size(30.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "مؤثرات الألعاب (SFX)",
                                                    fontFamily = MathTajawalFont,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    color = MathWorldPalette.InkDark
                                                )
                                                Text(
                                                    text = if (draft.sfxEnabled) {
                                                        "مستوى المؤثرات ${(draft.sfxVolume * 100).toInt().toArabicIndicDigits()}٪"
                                                    } else {
                                                        "مكتومة حالياً"
                                                    },
                                                    fontFamily = MathTajawalFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    color = MathWorldPalette.InkSoft
                                                )
                                            }
                                            Math3DToggleSwitch(
                                                checked = draft.sfxEnabled,
                                                onCheckedChange = { enabled ->
                                                    if (draft.hapticsEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    val updated = draft.copy(sfxEnabled = enabled)
                                                    draft = updated
                                                    onUpdateSettings(updated)
                                                },
                                                testTagValue = "settings_sfx_toggle"
                                            )
                                        }

                                        Math3DVolumeSlider(
                                            value = draft.sfxVolume,
                                            enabled = draft.sfxEnabled,
                                            fillStart = Color(0xFFFACC15),
                                            fillEnd = Color(0xFFF59E0B),
                                            onValueChange = { v ->
                                                val updated = draft.copy(sfxVolume = v, sfxEnabled = v > 0.02f)
                                                draft = updated
                                                onUpdateSettings(updated)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_sfx_slider")
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            MathPlayful3DButton(
                                                onClick = {
                                                    if (draft.hapticsEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    onTestSfx(draft.sfxVolume)
                                                    miniBurstTrigger += 1
                                                },
                                                fillColor = Color(0xFFF59E0B),
                                                shadowColor = Color(0xFFB45309),
                                                cornerRadius = 15.dp,
                                                lipDepth = 3.dp,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                                testTagValue = "settings_test_sfx_btn"
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Math3DSfxBellStarIcon(active = true, modifier = Modifier.size(18.dp))
                                                    Text(
                                                        text = "جرّب المؤثر",
                                                        fontFamily = MathTajawalFont,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.5.sp,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 4. مفتاح «الاهتزاز اللطيف عند التفاعل»
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xFFF5F3FF),
                                    border = BorderStroke(1.6.dp, Color(0xFFDDD6FE)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Math3DHapticsPhoneIcon(
                                            active = draft.hapticsEnabled,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "الاهتزاز اللطيف عند التفاعل",
                                                fontFamily = MathTajawalFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp,
                                                color = MathWorldPalette.InkDark
                                            )
                                            Text(
                                                text = "نبضة خفيفة عند الفوز والقفز",
                                                fontFamily = MathTajawalFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = MathWorldPalette.InkSoft
                                            )
                                        }
                                        Math3DToggleSwitch(
                                            checked = draft.hapticsEnabled,
                                            onCheckedChange = { enabled ->
                                                if (enabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                val updated = draft.copy(hapticsEnabled = enabled)
                                                draft = updated
                                                onUpdateSettings(updated)
                                            },
                                            testTagValue = "settings_haptics_toggle"
                                        )
                                    }
                                }

                                // 5. اختيار مستوى التحدي السريع
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MathDifficultyLevel.entries.forEach { lvl ->
                                        val isSelected = activeLevel == lvl
                                        MathPlayful3DButton(
                                            onClick = { onSelectLevel(lvl) },
                                            fillColor = if (isSelected) lvl.accentColor else Color(0xFFF1F5F9),
                                            shadowColor = if (isSelected) lvl.shadowColor else Color(0xFFCBD5E1),
                                            cornerRadius = 15.dp,
                                            lipDepth = if (isSelected) 4.dp else 2.dp,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f),
                                            testTagValue = "settings_level_${lvl.name}"
                                        ) {
                                            Text(
                                                text = lvl.title,
                                                fontFamily = MathTajawalFont,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                color = if (isSelected) Color.White else MathWorldPalette.InkDark
                                            )
                                        }
                                    }
                                }

                                // 6. زر 3D عريض ومرح «حفظ والعودة للواحة»
                                MathPlayful3DButton(
                                    onClick = {
                                        onUpdateSettings(draft)
                                        onDismiss()
                                    },
                                    fillColor = Color(0xFF10B981),
                                    shadowColor = Color(0xFF047857),
                                    cornerRadius = 22.dp,
                                    lipDepth = 5.dp,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagValue = "settings_save_and_return_btn"
                                ) {
                                    Text(
                                        text = "حفظ والعودة للواحة",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = Color.White
                                    )
                                }
                            }

                            // طبقة النجوم الصغيرة المنفجرة داخل النافذة عند تجربة المؤثر
                            if (miniStars.isNotEmpty()) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val w = size.width
                                    val h = size.height
                                    miniStars.forEach { p ->
                                        drawMathFivePointStar(
                                            center = Offset(p.x * w, p.y * h),
                                            outerRadius = p.radius.dp.toPx(),
                                            innerRadius = p.radius.dp.toPx() * 0.45f,
                                            filled = true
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
}

/**
 * «لَبيب» مرتدياً سماعة رأس 3D ملونة مع نوتات موسيقية متصاعدة عند تفعيل الصوت.
 */
@Composable
private fun LabeebWith3DHeadphonesHero(
    isMusicActive: Boolean,
    jumpOffsetY: Float,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "labeeb_headphones_hero")
    val headBob by inf.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "head_bob"
    )
    val notePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "note_phase"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // النوتات الموسيقية المتصاعدة حول «لَبيب» عند تفعيل الصوت
        if (isMusicActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val noteConfigs = listOf(
                    Triple(0.24f, Color(0xFFEC4899), 0.0f),
                    Triple(0.76f, Color(0xFF0EA5E9), 0.35f),
                    Triple(0.32f, Color(0xFFF59E0B), 0.68f),
                    Triple(0.70f, Color(0xFF8B5CF6), 0.18f)
                )
                noteConfigs.forEach { (baseX, col, offsetPhase) ->
                    val t = (notePhase + offsetPhase) % 1f
                    val alpha = (sin(t * PI).toFloat()).coerceIn(0f, 1f)
                    val nx = w * baseX + sin(t * 2f * PI).toFloat() * 8.dp.toPx()
                    val ny = h * (0.76f - t * 0.62f)
                    drawMiniMusicNote(center = Offset(nx, ny), color = col.copy(alpha = alpha), scale = 0.85f + t * 0.25f)
                }
            }
        }

        // «لَبيب» + سماعة الرأس 3D الملونة فوق رأسه
        Box(
            modifier = Modifier
                .size(94.dp)
                .graphicsLayer {
                    translationY = jumpOffsetY
                    rotationZ = if (isMusicActive) headBob else 0f
                },
            contentAlignment = Alignment.Center
        ) {
            LabeebMascot(
                modifier = Modifier.size(86.dp),
                enableBreathing = isMusicActive
            )

            // سماعة رأس 3D ملونة مرسومة بـ Compose Canvas فوق «لَبيب»
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // قوس السماعة العلوي 3D
                val bandRectTop = h * 0.06f
                drawArc(
                    color = Color(0xFF0369A1),
                    startAngle = 192f,
                    sweepAngle = 156f,
                    useCenter = false,
                    topLeft = Offset(w * 0.13f, bandRectTop + 2.dp.toPx()),
                    size = Size(w * 0.74f, h * 0.64f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF38BDF8), Color(0xFFFACC15), Color(0xFF38BDF8))
                    ),
                    startAngle = 192f,
                    sweepAngle = 156f,
                    useCenter = false,
                    topLeft = Offset(w * 0.13f, bandRectTop),
                    size = Size(w * 0.74f, h * 0.64f),
                    style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // وسادتا الأذن 3D الملونتان (يسار ويمين)
                listOf(w * 0.07f, w * 0.77f).forEach { cupX ->
                    drawRoundRect(
                        brush = Brush.verticalGradient(colors = listOf(Color(0xFFFF8A75), Color(0xFFFF6B57), Color(0xFFDC2626))),
                        topLeft = Offset(cupX, h * 0.30f),
                        size = Size(w * 0.16f, h * 0.28f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFFFEF08A),
                        topLeft = Offset(cupX + w * 0.03f, h * 0.34f),
                        size = Size(w * 0.06f, h * 0.12f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniMusicNote(
    center: Offset,
    color: Color,
    scale: Float
) {
    val r = 4.5.dp.toPx() * scale
    drawOval(
        color = color,
        topLeft = Offset(center.x - r, center.y - r * 0.7f),
        size = Size(r * 2f, r * 1.45f)
    )
    drawLine(
        color = color,
        start = Offset(center.x + r * 0.8f, center.y),
        end = Offset(center.x + r * 0.8f, center.y - r * 3.1f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x + r * 0.8f, center.y - r * 3.1f),
        end = Offset(center.x + r * 2.4f, center.y - r * 2.4f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}

/**
 * مفتاح تبديل 3D عريض وممتع ينضغط وينزلق بفيزياء Spring بين الأخضر المشرق والرمادي الهادئ.
 */
@Composable
internal fun Math3DToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTagValue: String,
    modifier: Modifier = Modifier
) {
    val trackFill = if (checked) Color(0xFF22C55E) else Color(0xFF94A3B8)
    val trackShadow = if (checked) Color(0xFF15803D) else Color(0xFF64748B)
    val thumbBias by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 380f),
        label = "toggle_3d_thumb"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(width = 62.dp, height = 36.dp)
                .testTag(testTagValue)
                .semantics { contentDescription = if (checked) "مفعّل" else "مكتوم" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Switch,
                    onClick = { onCheckedChange(!checked) }
                )
        ) {
            // الحافة السفلية 3D للمسار
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackShadow)
            )
            // وجه المسار اللامع
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackFill)
            ) {
                val thumbOffsetX = (4f + thumbBias * 26f).dp
                // المقبض الدائري الأبيض اللامع 3D
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffsetX, y = 3.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.White, Color(0xFFF1F5F9), Color(0xFFCBD5E1))
                            )
                        )
                )
            }
        }
    }
}

/**
 * شريط مستوى صوت 3D ممتلئ بمقبض دائري لامع يكبر قليلاً عند سحبه.
 */
@Composable
internal fun Math3DVolumeSlider(
    value: Float,
    enabled: Boolean,
    fillStart: Color,
    fillEnd: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var trackSize by remember { mutableStateOf(IntSize.Zero) }
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1.0f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 420f),
        label = "slider_thumb_scale"
    )
    val clamped = value.coerceIn(0f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .height(34.dp)
                .onSizeChanged { trackSize = it }
                .pointerInput(enabled) {
                    detectTapGestures { offset ->
                        if (trackSize.width > 0) {
                            val next = (offset.x / trackSize.width.toFloat()).coerceIn(0f, 1f)
                            onValueChange(next)
                        }
                    }
                }
                .pointerInput(enabled) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (trackSize.width > 0) {
                                val next = (change.position.x / trackSize.width.toFloat()).coerceIn(0f, 1f)
                                onValueChange(next)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val padX = 14.dp.toPx()
                val usableW = (w - padX * 2f).coerceAtLeast(1f)
                val trackH = 12.dp.toPx()
                val trackTop = h / 2f - trackH / 2f

                // ظل المسار الخلفي
                drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    topLeft = Offset(padX, trackTop + 2.dp.toPx()),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                drawRoundRect(
                    color = Color(0xFFE2E8F0),
                    topLeft = Offset(padX, trackTop),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )

                // الجزء الممتلئ 3D المتدرّج
                val fillW = (usableW * clamped).coerceAtLeast(trackH * 0.8f)
                val startC = if (enabled) fillStart else Color(0xFFCBD5E1)
                val endC = if (enabled) fillEnd else Color(0xFF94A3B8)
                drawRoundRect(
                    brush = Brush.horizontalGradient(colors = listOf(startC, endC), startX = padX, endX = padX + fillW),
                    topLeft = Offset(padX, trackTop),
                    size = Size(fillW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                // لمعة بيضاء علوية رفيعة على الشريط الممتلئ
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.42f),
                    topLeft = Offset(padX + 4.dp.toPx(), trackTop + 2.dp.toPx()),
                    size = Size((fillW - 8.dp.toPx()).coerceAtLeast(0f), trackH * 0.34f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )

                // المقبض الدائري اللامع 3D (يكبر عند السحب)
                val thumbX = padX + usableW * clamped
                val thumbR = 12.dp.toPx() * thumbScale
                drawCircle(
                    color = Color(0xFF0F172A).copy(alpha = 0.18f),
                    radius = thumbR,
                    center = Offset(thumbX, h / 2f + 2.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFF8FAFC), startC.copy(alpha = 0.35f)),
                        center = Offset(thumbX - thumbR * 0.25f, h / 2f - thumbR * 0.25f),
                        radius = thumbR * 1.4f
                    ),
                    radius = thumbR,
                    center = Offset(thumbX, h / 2f)
                )
                drawCircle(
                    color = endC,
                    radius = thumbR,
                    center = Offset(thumbX, h / 2f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
        }
    }
}
