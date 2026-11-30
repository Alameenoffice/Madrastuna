package com.example.mathoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class MathScaleTrainIslandTab(val title: String) {
    BALANCE_SCALE("ميزان التوازن (> < =)"),
    NUMBER_TRAIN("قطار الأرقام")
}

/**
 * شاشة الجزيرة 3: «جزيرة الميزان والقطار» داخل "واحة الرياضيات الذكية":
 * - الشريط العلوي الموحّد (زر ← الخريطة البرتقالي ثلاثي الأبعاد يميناً + العنوان والمستوى النشط وسطاً + شارة النجوم الذهبية يساراً).
 * - مبدّل النشاطين (ميزان التوازن > < = | قطار الأرقام) بخط تجوال.
 * - إيقاف فوري للصوت عند التبديل أو الرجوع، وطبقة احتفال Confetti بـ withFrameNanos.
 */
@Composable
fun MathScaleTrainIslandScreen(
    activeLevel: MathDifficultyLevel,
    progress: MathProgressState,
    soundEnabled: Boolean,
    engine: MathOasisAudioAndProgressEngine,
    onBackToMap: () -> Unit
) {
    val context = LocalContext.current
    val audioSettings by engine.audioSettings.collectAsState()
    val sfxPlayer = remember(context) { MathSfxPlayer(context) }
    sfxPlayer.applySettings(audioSettings.copy(sfxEnabled = soundEnabled && audioSettings.sfxEnabled))

    DisposableEffect(sfxPlayer) {
        onDispose {
            engine.stopAllOasisAudio()
            sfxPlayer.release()
        }
    }

    BackHandler {
        engine.stopAllOasisAudio()
        onBackToMap()
    }

    var activeTab by remember { mutableStateOf(MathScaleTrainIslandTab.BALANCE_SCALE) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MathWorldPalette.SkyTop,
                        MathWorldPalette.SkyMid,
                        MathWorldPalette.SkyHorizon,
                        Color(0xFFFFFBEB)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // شريط الحالة الآمن
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                    .background(MathWorldPalette.SkyTop)
            )

            // الشريط العلوي للجزيرة
            MathScaleTrainIslandHeaderBar(
                activeLevel = activeLevel,
                totalStars = progress.totalStars,
                onBackToMap = {
                    engine.stopAllOasisAudio()
                    onBackToMap()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            )

            // مبدّل النشاطين (كبسولتان ناعمتان بخط تجوال)
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 3.dp,
                border = BorderStroke(1.6.dp, Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MathScaleTrainIslandTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val (activeFill, activeShadow) = if (tab == MathScaleTrainIslandTab.BALANCE_SCALE) {
                            Color(0xFFF59E0B) to Color(0xFFB45309)
                        } else {
                            Color(0xFF0EA5E9) to Color(0xFF0369A1)
                        }
                        Math3DActivityTabCapsule(
                            title = tab.title,
                            selected = selected,
                            activeFill = activeFill,
                            activeShadow = activeShadow,
                            onClick = {
                                if (activeTab != tab) {
                                    engine.stopAllOasisAudio()
                                    activeTab = tab
                                }
                            },
                            testTagValue = "math_island3_tab_${tab.name}",
                            modifier = Modifier.weight(1f)
                        ) {
                            if (tab == MathScaleTrainIslandTab.BALANCE_SCALE) {
                                Math3DBalanceScaleIcon(active = selected, modifier = Modifier.size(24.dp))
                            } else {
                                Math3DTrainEngineIcon(active = selected, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }

            // محتوى النشاط المختار
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(200)).togetherWith(fadeOut(tween(160)))
                    },
                    label = "math_island3_tab_content"
                ) { currentTab ->
                    when (currentTab) {
                        MathScaleTrainIslandTab.BALANCE_SCALE -> {
                            MathBalanceScaleActivity(
                                activeLevel = activeLevel,
                                engine = engine,
                                sfxPlayer = sfxPlayer,
                                onCelebrateConfetti = { confettiTrigger += 1 }
                            )
                        }
                        MathScaleTrainIslandTab.NUMBER_TRAIN -> {
                            MathNumberTrainActivity(
                                activeLevel = activeLevel,
                                engine = engine,
                                sfxPlayer = sfxPlayer,
                                onCelebrateConfetti = { confettiTrigger += 1 }
                            )
                        }
                    }
                }
            }
        }

        // طبقة Confetti احتفالية ناعمة بـ withFrameNanos فوق الشاشة بالكامل
        MathConfettiBurstOverlay(triggerKey = confettiTrigger)
    }
}

@Composable
private fun MathScaleTrainIslandHeaderBar(
    activeLevel: MathDifficultyLevel,
    totalStars: Int,
    onBackToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // يميناً في RTL: زر ← الخريطة البرتقالي ثلاثي الأبعاد
        MathPlayful3DButton(
            onClick = onBackToMap,
            fillColor = MathWorldPalette.CoralOrange,
            shadowColor = MathWorldPalette.CoralOrangeShadow,
            cornerRadius = 18.dp,
            lipDepth = 4.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            testTagValue = "math_island3_back_to_map_btn"
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "العودة إلى الخريطة",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "الخريطة",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = Color.White
                )
            }
        }

        // وسطاً: عنوان الجزيرة وتحته المستوى النشط
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "جزيرة الميزان والقطار",
                fontFamily = MathTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.5.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.24f),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "المستوى: ${activeLevel.title}",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp)
                )
            }
        }

        // يساراً في RTL: شارة النجوم الذهبية
        Surface(
            shape = RoundedCornerShape(50),
            color = MathWorldPalette.SunYellow,
            shadowElevation = 3.dp,
            border = BorderStroke(1.5.dp, Color.White),
            modifier = Modifier.testTag("math_island3_stars_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MathCurvedStarIcon(
                    filled = true,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = totalStars.toArabicIndicDigits(),
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                    color = MathWorldPalette.InkDark
                )
            }
        }
    }
}
