package com.example.quranoasis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * مسارات التنقل الداخلية المستقلة لواحة القرآن الكريم والآداب اليومية.
 */
sealed interface QuranOasisRoute {
    data object Home : QuranOasisRoute
    data object MushafStation : QuranOasisRoute
    data class SurahStudy(val surahNumber: Int) : QuranOasisRoute
    data object DuasStation : QuranOasisRoute
    data object MannersStation : QuranOasisRoute
}

/**
 * مضيف التنقّل الداخلي الكامل لواحة القرآن الكريم والآداب اليومية (`QuranOasisNavHost`):
 * يربط مدخل الواحة الرئيسي بالمحطات الثلاث المكتملة:
 * 1. المصحف المعلّم (قائمة السور الـ 16 + شاشة التلاوة والحفظ واختبار الترتيب)
 * 2. أدعيتي اليومية (12 دعاءً يومياً مصوّراً بصوت المعلمة)
 * 3. أخلاقي الجميلة (10 مواقف تربوية تفاعلية ووسام الأخلاق الجميلة)
 */
@Composable
fun QuranOasisNavHost(
    schoolCode: String,
    studentId: String,
    studentName: String,
    studentGrade: String,
    isStudentParticipant: Boolean,
    isDarkMode: Boolean,
    onClose: () -> Unit
) {
    if (com.example.ui.components.isDeveloperServiceLockedNow("oasis_quran")) { com.example.ui.components.DeveloperServiceLockedScreen("واحة القرآن", isOasis = true, onBack = onClose); return }

    var activeRoute by remember { mutableStateOf<QuranOasisRoute>(QuranOasisRoute.Home) }

    BackHandler(enabled = true) {
        when (activeRoute) {
            QuranOasisRoute.Home -> onClose()
            is QuranOasisRoute.SurahStudy -> activeRoute = QuranOasisRoute.MushafStation
            else -> activeRoute = QuranOasisRoute.Home
        }
    }

    AnimatedContent(
        targetState = activeRoute,
        transitionSpec = {
            val isBackTransition =
                targetState == QuranOasisRoute.Home ||
                    (initialState is QuranOasisRoute.SurahStudy && targetState == QuranOasisRoute.MushafStation)
            if (isBackTransition) {
                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { -it / 6 })
                    .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 6 })
            } else {
                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 6 })
                    .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 6 })
            }
        },
        label = "quran_oasis_nav_transition"
    ) { route ->
        when (route) {
            QuranOasisRoute.Home -> QuranOasisHomeScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                isDarkMode = isDarkMode,
                onBack = onClose,
                onOpenMushafStation = { activeRoute = QuranOasisRoute.MushafStation },
                onOpenDuasStation = { activeRoute = QuranOasisRoute.DuasStation },
                onOpenMannersStation = { activeRoute = QuranOasisRoute.MannersStation }
            )

            QuranOasisRoute.MushafStation -> QuranSurahsScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                isDarkMode = isDarkMode,
                onBack = { activeRoute = QuranOasisRoute.Home },
                onSelectSurah = { surahNum ->
                    activeRoute = QuranOasisRoute.SurahStudy(surahNum)
                }
            )

            is QuranOasisRoute.SurahStudy -> SurahStudyScreen(
                surahNumber = route.surahNumber,
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                onBack = { activeRoute = QuranOasisRoute.MushafStation }
            )

            QuranOasisRoute.DuasStation -> DailyDuasScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                onBack = { activeRoute = QuranOasisRoute.Home }
            )

            QuranOasisRoute.MannersStation -> DailyEtiquetteScreen(
                schoolCode = schoolCode,
                studentId = studentId,
                studentName = studentName,
                studentGrade = studentGrade,
                isStudentParticipant = isStudentParticipant,
                isDarkMode = isDarkMode,
                onBack = { activeRoute = QuranOasisRoute.Home }
            )
        }
    }
}
