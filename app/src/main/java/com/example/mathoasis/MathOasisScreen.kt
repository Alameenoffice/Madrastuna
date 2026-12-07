package com.example.mathoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * الشاشة الرئيسية لـ "واحة الرياضيات الذكية":
 * - تعرض خريطة العالم الطفولية الكاملة على Compose Canvas (4 جزر ثلاثية الأبعاد على طريق متعرج).
 * - عند فتح أي جزيرة تنتقل بسلاسة إلى شاشة مؤقتة نظيفة ("قريباً في المرحلة القادمة").
 */
@Composable
fun MathOasisScreen(
    schoolCode: String,
    studentId: String,
    studentName: String,
    studentGrade: String = "",
    isStudentParticipant: Boolean = true,
    onClose: () -> Unit
) {
    if (com.example.ui.components.isDeveloperServiceLockedNow("oasis_math")) { com.example.ui.components.DeveloperServiceLockedScreen("واحة الرياضيات", isOasis = true, onBack = onClose); return }

    val context = LocalContext.current
    val effectiveSchoolCode = schoolCode.ifBlank { "default_school" }
    val effectiveStudentId = studentId.ifBlank { "guest_student" }
    val effectiveStudentName = studentName.ifBlank { "بطل الرياضيات" }

    val engine = remember(effectiveSchoolCode, effectiveStudentId, effectiveStudentName, studentGrade, isStudentParticipant) {
        MathOasisAudioAndProgressEngine(
            context = context,
            schoolCode = effectiveSchoolCode,
            studentId = effectiveStudentId,
            studentName = effectiveStudentName,
            studentGrade = studentGrade,
            isStudentParticipant = isStudentParticipant
        )
    }
    DisposableEffect(engine) {
        onDispose {
            engine.stopAllOasisAudio()
            engine.release()
        }
    }

    val progress by engine.progress.collectAsState()
    val audioSettings by engine.audioSettings.collectAsState()
    val dialogSfxPreviewPlayer = remember(context) { MathSfxPlayer(context) }
    dialogSfxPreviewPlayer.applySettings(audioSettings)
    DisposableEffect(dialogSfxPreviewPlayer) {
        onDispose { dialogSfxPreviewPlayer.release() }
    }

    val defaultLevel = remember(studentGrade) {
        MathDifficultyLevel.detectFromGrade(studentGrade)
    }
    var activeLevel by remember(defaultLevel) { mutableStateOf(defaultLevel) }
    var selectedIsland by remember { mutableStateOf<MathOasisIslandId?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    BackHandler {
        engine.stopAllOasisAudio()
        when {
            showSettingsDialog -> showSettingsDialog = false
            selectedIsland != null -> selectedIsland = null
            else -> onClose()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(
            value = MaterialTheme.typography.bodyMedium.copy(fontFamily = MathTajawalFont)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MathWorldPalette.SkyTop)
            ) {
                AnimatedContent(
                    targetState = selectedIsland,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { fullW ->
                            if (targetState != null) -fullW / 6 else fullW / 6
                        }).togetherWith(
                            fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { fullW ->
                                if (targetState != null) fullW / 8 else -fullW / 8
                            }
                        )
                    },
                    label = "math_oasis_world_nav"
                ) { activeIsland ->
                    if (activeIsland == null) {
                        MathOasisWorldMapScreen(
                            studentName = effectiveStudentName,
                            activeLevel = activeLevel,
                            progress = progress,
                            onSelectLevel = { chosen ->
                                engine.stopAllOasisAudio()
                                activeLevel = chosen
                            },
                            onSelectIsland = { island ->
                                engine.stopAllOasisAudio()
                                selectedIsland = island
                            },
                            onOpenSettings = {
                                showSettingsDialog = true
                            },
                            onBack = {
                                engine.stopAllOasisAudio()
                                onClose()
                            }
                        )
                    } else if (activeIsland == MathOasisIslandId.NUMBERS_WRITING) {
                        MathNumbersIslandScreen(
                            activeLevel = activeLevel,
                            progress = progress,
                            soundEnabled = audioSettings.sfxEnabled,
                            engine = engine,
                            onBackToMap = {
                                engine.stopAllOasisAudio()
                                selectedIsland = null
                            }
                        )
                    } else if (activeIsland == MathOasisIslandId.ADD_SUBTRACT) {
                        MathAddSubtractIslandScreen(
                            activeLevel = activeLevel,
                            progress = progress,
                            soundEnabled = audioSettings.sfxEnabled,
                            engine = engine,
                            onBackToMap = {
                                engine.stopAllOasisAudio()
                                selectedIsland = null
                            }
                        )
                    } else if (activeIsland == MathOasisIslandId.SCALE_TRAIN) {
                        MathScaleTrainIslandScreen(
                            activeLevel = activeLevel,
                            progress = progress,
                            soundEnabled = audioSettings.sfxEnabled,
                            engine = engine,
                            onBackToMap = {
                                engine.stopAllOasisAudio()
                                selectedIsland = null
                            }
                        )
                    } else if (activeIsland == MathOasisIslandId.BALLOONS_PUZZLES) {
                        MathBalloonsPuzzlesIslandScreen(
                            activeLevel = activeLevel,
                            progress = progress,
                            soundEnabled = audioSettings.sfxEnabled,
                            engine = engine,
                            onBackToMap = {
                                engine.stopAllOasisAudio()
                                selectedIsland = null
                            }
                        )
                    } else {
                        MathIslandComingSoonScreen(
                            island = activeIsland,
                            activeLevel = activeLevel,
                            onBackToMap = {
                                engine.stopAllOasisAudio()
                                selectedIsland = null
                            }
                        )
                    }
                }

                if (showSettingsDialog) {
                    MathOasis3DAudioSettingsDialog(
                        initialSettings = audioSettings,
                        activeLevel = activeLevel,
                        onUpdateSettings = { updated ->
                            engine.updateAudioSettings(updated)
                        },
                        onSelectLevel = { chosen ->
                            activeLevel = chosen
                        },
                        onTestVoice = { volume ->
                            engine.speakPreview(MathOasisSpokenCatalog.PRAISE_EXCELLENT, volume)
                        },
                        onTestSfx = { volume ->
                            dialogSfxPreviewPlayer.playPreview(volume)
                        },
                        onDismiss = {
                            showSettingsDialog = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * بطاقة دخول طفولية مبهجة لـ "واحة الرياضيات الذكية" (احتياطية للاستدعاء المباشر عند الحاجة).
 */
@Composable
fun MathOasisHomeEntryCard(
    schoolCode: String,
    studentId: String,
    studentGrade: String = "",
    onOpenMathOasis: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mathRevision by MathOasisAudioAndProgressEngine.progressRevision.collectAsState()
    val earnedStars = remember(schoolCode, studentId, mathRevision) {
        MathOasisAudioAndProgressEngine.loadCachedTotalStars(
            context = context,
            schoolCode = schoolCode.ifBlank { "default_school" },
            studentId = studentId.ifBlank { "guest_student" }
        )
    }
    val detectedLevel = remember(studentGrade) {
        MathDifficultyLevel.detectFromGrade(studentGrade)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            shadowElevation = 6.dp,
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .border(2.5.dp, MathWorldPalette.SunYellow, RoundedCornerShape(26.dp))
                .clickable { onOpenMathOasis() }
                .testTag("home_math_oasis_entry_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0D9488),
                                Color(0xFF14B8A6),
                                Color(0xFF38BDF8)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MathOasisMiniHomeIslandCanvas(
                        modifier = Modifier.size(76.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "واحة الرياضيات الذكية",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Text(
                            text = "${detectedLevel.title} (${detectedLevel.gradesLabel}) — مغامرة الأرقام والجمع والألغاز",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color.White.copy(alpha = 0.94f),
                            lineHeight = 18.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MathWorldPalette.SunYellow
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MathCurvedStarIcon(filled = true, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "$earnedStars نجمة",
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = MathWorldPalette.InkDark
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "ابدأ المغامرة",
                                    fontFamily = MathTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
