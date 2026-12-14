package com.example.englishoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private sealed interface EnglishOasisRoute {
    data object Home : EnglishOasisRoute
    data object LettersLab : EnglishOasisRoute
    data object GamesArena : EnglishOasisRoute
    data object WordsWorlds : EnglishOasisRoute
    data object SpeakWithPipo : EnglishOasisRoute
}

/**
 * مضيف التنقّل الداخلي المستقل لـ «واحة تعلّم الإنكليزية» (com.example.englishoasis):
 * يدير دورة حياة محرّك النطق الإنكليزي (EnglishSpeechPlayer) ومسارات المحطات الأربع الكاملة
 * مع دعم كامل لزر الرجوع (BackHandler).
 */
@Composable
fun EnglishOasisNavHost(
    schoolCode: String,
    studentId: String,
    studentName: String,
    studentGrade: String = "",
    isStudentParticipant: Boolean = true,
    isDarkMode: Boolean = false,
    onClose: () -> Unit
) {
    if (com.example.ui.components.isDeveloperServiceLockedNow("oasis_english")) { com.example.ui.components.DeveloperServiceLockedScreen("واحة الإنجليزية", isOasis = true, onBack = onClose); return }

    val context = LocalContext.current
    val speechPlayer = remember(context) { EnglishSpeechPlayer(context) }
    var soundEnabled by remember { mutableStateOf(speechPlayer.isSoundEnabled) }
    var arabicExplainEnabled by remember { mutableStateOf(speechPlayer.isArabicExplainEnabled) }
    val isSpeaking by speechPlayer.isSpeaking.collectAsState()
    var currentRoute by remember { mutableStateOf<EnglishOasisRoute>(EnglishOasisRoute.Home) }

    DisposableEffect(speechPlayer) {
        onDispose {
            speechPlayer.release()
        }
    }

    BackHandler(enabled = true) {
        speechPlayer.stop()
        if (currentRoute is EnglishOasisRoute.Home) {
            onClose()
        } else {
            currentRoute = EnglishOasisRoute.Home
        }
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "english_oasis_nav_transition"
    ) { route ->
        when (route) {
            EnglishOasisRoute.Home -> EnglishOasisHomeScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                arabicExplainEnabled = arabicExplainEnabled,
                onToggleArabicExplain = { arabicExplainEnabled = !arabicExplainEnabled; speechPlayer.setArabicExplainEnabled(arabicExplainEnabled) },
                isSpeaking = isSpeaking,
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    speechPlayer.setSoundEnabled(soundEnabled)
                },
                onSpeakGreeting = {
                    speechPlayer.speakNormal(
                        text = "Hello! I am Pipo. Let's learn English!",
                        assetKey = "pipo_hello"
                    )
                },
                onOpenLettersLab = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.LettersLab
                },
                onOpenGamesArena = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.GamesArena
                },
                onOpenWordsWorlds = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.WordsWorlds
                },
                onOpenSpeakWithPipo = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.SpeakWithPipo
                },
                onBack = {
                    speechPlayer.stop()
                    onClose()
                }
            )

            EnglishOasisRoute.LettersLab -> EnglishPhonicsScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    speechPlayer.setSoundEnabled(soundEnabled)
                },
                onBack = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.Home
                }
            )

            EnglishOasisRoute.GamesArena -> EnglishGamesArenaScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    speechPlayer.setSoundEnabled(soundEnabled)
                },
                onBack = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.Home
                }
            )

            EnglishOasisRoute.WordsWorlds -> EnglishVocabWorldsScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    speechPlayer.setSoundEnabled(soundEnabled)
                },
                onBack = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.Home
                }
            )

            EnglishOasisRoute.SpeakWithPipo -> EnglishDailyTalkScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                soundEnabled = soundEnabled,
                isSpeaking = isSpeaking,
                speechPlayer = speechPlayer,
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    speechPlayer.setSoundEnabled(soundEnabled)
                },
                onBack = {
                    speechPlayer.stop()
                    currentRoute = EnglishOasisRoute.Home
                }
            )
        }
    }
}
