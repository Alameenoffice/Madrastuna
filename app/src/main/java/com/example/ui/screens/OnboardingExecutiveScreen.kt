package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

private data class ExecOnboardingSlide(
    val art: OnboardingHeroArt, val heroTop: String, val heroBot: String,
    val dot: HeroTopDotStyle, val badge: String, val title: String,
    val desc: String, val points: List<String>, val goldCheck: Boolean = false
)
private val ExecutiveOnboardingSlides = listOf(
    ExecOnboardingSlide(OnboardingHeroArt.LIVE_BROADCAST, "مباشر • LIVE", "بث صفي حي ومشفّر", HeroTopDotStyle.LIVE_RED, "بث صفي حي ومشفّر", "البث المباشر للحصص الدراسية", "انقل الشرح والسبورة بالصوت والصورة الحية لطلبتك وأولياء الأمور بخصوصية وأمان تام.", listOf("بث فائق الوضوح ينقل الدرس مباشرة من الصف", "خصوصية كاملة محصورة بطلبة وأهالي الشعبة", "تنبيه فوري للانضمام بلمسة واحدة عند البدء")),
    ExecOnboardingSlide(OnboardingHeroArt.GATE_BIOMETRIC, "بوابة مدرستي", "حضور بالوجه والإصبع", HeroTopDotStyle.EMERALD_CHECK, "تطبيق بوابة مدرستي", "الحضور والانصراف ببصمة الوجه والإصبع", "تطبيق مخصص لبوابة المدرسة يسجل حضور وانصراف الطلبة والكادر بدقة عالية.", listOf("تسجيل فوري ودقيق بالوجه أو بصمة الإصبع", "إشعار لحظي لولي الأمر عند الدخول والمغادرة", "مزامنة تلقائية مع سجلات الدوام اليومي للإدارة")),
    ExecOnboardingSlide(OnboardingHeroArt.READING_OASIS, "ميزة حصرية", "تعلّم بصوت وصورة حيّة", HeroTopDotStyle.GOLD_DOT, "ميزة تعليمية حصرية", "واحة القراءة الذكية", "رحلة تفاعلية لتعليم القراءة العربية بالطريقة المقطعية العراقية بأسلوب بصري وصوتي حيّ.", listOf("منهج قراءتي الجديدة التفاعلي بوحداته الأربع", "نطق صوتي للتقطيع والأناشيد يعمل بدون إنترنت", "ألعاب تعليمية، تدريب كتابة، وأبطال القراءة"), true),
    ExecOnboardingSlide(OnboardingHeroArt.MATH_OASIS, "تفاعلية • بدون إنترنت", "أربع جزر تعليمية شيّقة", HeroTopDotStyle.EMERALD_DOT, "ميزة تعليمية تفاعلية", "واحة الرياضيات الذكية", "رحلة بصرية وتفاعلية لتأسيس الأرقام والحساب والمنطق الرياضي بأسلوب لعبي يناسب طلبتنا.", listOf("أربع جزر لكتابة الأرقام والجمع والطرح والأنماط", "نطق صوتي واضح ومؤثرات ألعاب بدون إنترنت", "نجوم محفوظة تتوحّد في دوري أبطال الصف")),
    ExecOnboardingSlide(OnboardingHeroArt.QURAN_OASIS, "تربية وإيمان", "تلاوة واضحة ومعلّمة", HeroTopDotStyle.GOLD_DOT, "ميزة تربوية وإيمانية", "واحة القرآن الكريم والآداب", "بيئة محبّبة لتحفيظ السور القصيرة بتلاوة واضحة وترسيخ الأدعية اليومية والأخلاق الجميلة.", listOf("المصحف المعلّم لـ ١٦ سورة قصيرة وترتيب الآيات", "١٢ دعاءً مصوّراً و١٠ مواقف تربوية تفاعلية", "تاج الحافظ ونجوم موحّدة في دوري أبطال الصف"), true),
    ExecOnboardingSlide(OnboardingHeroArt.ENGLISH_OASIS, "مختبر اللغة", "حروف وأصوات وعبارات", HeroTopDotStyle.EMERALD_DOT, "ميزة لغوية تفاعلية", "واحة تعلّم الإنكليزية", "عالم لغوي ممتع لتعلّم الحروف والكلمات والعبارات اليومية بصوت واضح مع الببغاء بِيبو.", listOf("٢٦ حرفاً بنطق واضح وبطيء وكتابة موجّهة", "ألعاب تفاعلية مع ٣٢ كلمة و١٠ عبارات يومية", "نجوم وأوسمة مستكشف في دوري أبطال الصف")),
    ExecOnboardingSlide(OnboardingHeroArt.EXAM_BUILDER, "طباعة • PDF", "معادلات علمية بدقة عالية", HeroTopDotStyle.GOLD_DOT, "أداة المعلم الذكية", "إعداد الأسئلة والامتحانات", "صمّم أوراق امتحانية متكاملة مع معادلات الرياضيات والفيزياء والكيمياء وجاهزة للطباعة فوراً.", listOf("كتابة وتنسيق المعادلات العلمية بدقة تامة", "قوالب رسمية منظّمة جاهزة للتصدير PDF", "توزيع الأسئلة والدرجات تلقائياً بدون جهد"), true)
)

private val ExecutiveOnboardingSlidesPart2 = listOf(
    ExecOnboardingSlide(OnboardingHeroArt.STUDY_PLAN, "تنظيم العام الدراسي", "خطط يومية وفصلية وسنوية", HeroTopDotStyle.GOLD_DOT, "إدارة المنهاج بذكاء", "الخطة الدراسية والتحضير اليومي", "نظّم مفردات المنهج والأهداف اليومية والخطط السنوية بربط مباشر مع جدول الحصص.", listOf("إنشاء الخطط اليومية والفصلية والسنوية بسهولة", "متابعة نسبة إنجاز المنهاج لكل صف ومادة", "تصدير ومشاركة الخطة مع الإدارة بلمسة واحدة")),
    ExecOnboardingSlide(OnboardingHeroArt.SMART_ADVISOR, "تحليل فوري • AI", "رؤى دقيقة لدعم القرار", HeroTopDotStyle.GOLD_DOT, "مساعد ذكي للإدارة والمعلم", "المستشار الذكي والتقارير الفورية", "اقرأ مؤشرات الأداء والحضور والدرجات بسرعة واحصل على توصيات عملية لتحسين النتائج.", listOf("تحليل فوري لمستوى الصفوف ونسب النجاح", "اكتشاف الطلبة المتعثرين والمتفوقين مبكراً", "تقارير جاهزة وتوصيات تربوية بنقرة واحدة")),
    ExecOnboardingSlide(OnboardingHeroArt.SMART_CANTEEN, "دفع رقمي آمن", "بطاقة الطالب الذكية", HeroTopDotStyle.EMERALD_DOT, "المقصف المدرسي الرقمي", "الحانوت والمحفظة الذكية", "حوّل مشتريات الحانوت إلى تجربة رقمية سريعة وآمنة برصيد مسبق ورقابة كاملة لولي الأمر.", listOf("شراء سريع بمسح البطاقة بدون نقود ورقية", "تحديد سقف الصرف اليومي من ولي الأمر", "سجل فوري للمشتريات وإشعارات بكل عملية"), true),
    ExecOnboardingSlide(OnboardingHeroArt.BUS_TRACKING, "متابعة فورية • GPS", "متابعة الرحلة لحظة بلحظة", HeroTopDotStyle.EMERALD_DOT, "أمان الطلبة في الطريق", "تتبّع النقل المدرسي المباشر", "اطمئن على رحلة الطالب من الباب إلى المدرسة عبر ماسح السائق وتنبيهات الصعود والنزول.", listOf("تسجيل صعود ونزول الطالب بمسح سريع", "إشعار لحظي لولي الأمر عند كل محطة", "إدارة الخطوط والمركبات والاشتراكات بسهولة")),
    ExecOnboardingSlide(OnboardingHeroArt.SMART_TRACKING, "سجل شامل ومباشر", "حضور وواجبات ودرجات", HeroTopDotStyle.EMERALD_CHECK, "متابعة ذكية ومباشرة", "رصد الحضور والواجبات والدرجات", "متابعة يومية دقيقة لسجل الحضور والجدول الأسبوعي والتحضير وكشف الدرجات التلقائي.", listOf("تنبيه فوري لولي الأمر عند الغياب أو التأخر", "نشر الواجبات والتحضير لكل صف وشعبة", "كشف درجات يحسب السعي السنوي والتقدير آلياً")),
    ExecOnboardingSlide(OnboardingHeroArt.SOCIAL_COMMUNITY, "تفاعل آمن وراقٍ", "منصة إبداعات الطلبة", HeroTopDotStyle.EMERALD_DOT, "تفاعل ومجتمع تربوي", "مجتمع تفاعلي ومنصة تواصل تربوية", "مساحة اجتماعية آمنة تجمع الطلبة والأساتذة لمشاركة الإبداعات ومتابعة الفعاليات المدرسية.", listOf("مشاركة المواهب والمشاريع العلمية والفنية", "تفاعل حي ومباشر بالإعجاب والتعليقات الراقية", "متابعة فورية للفعاليات والأخبار المصورة"))
)
private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
@Composable
fun OnboardingExecutiveScreen(isDarkMode: Boolean, onToggleDarkMode: () -> Unit, onFinishOnboarding: () -> Unit) {
    val slides = remember { ExecutiveOnboardingSlides + ExecutiveOnboardingSlidesPart2 }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        view.context.findHostActivity()?.window?.let { w ->
            WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = !isDarkMode
        }
    }
    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }
    val bg = if (isDarkMode) OnboardingExecPalette.BgDark else OnboardingExecPalette.BgLight
    val card = if (isDarkMode) OnboardingExecPalette.CardDark else OnboardingExecPalette.CardLight
    val border = if (isDarkMode) OnboardingExecPalette.BorderDark else OnboardingExecPalette.BorderLight
    val ink = if (isDarkMode) OnboardingExecPalette.InkDark else OnboardingExecPalette.InkLight
    val sub = if (isDarkMode) OnboardingExecPalette.SubDark else OnboardingExecPalette.SubLight
    val pill = if (isDarkMode) OnboardingExecPalette.PillDark else OnboardingExecPalette.PillLight
    val primary = if (isDarkMode) OnboardingExecPalette.PrimaryDark else OnboardingExecPalette.PrimaryLight
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 16.dp).testTag("onboarding_full_screen_root")
        ) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(if (isDarkMode) pill else card)
                        .border(1.dp, border, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.School, null, tint = OnboardingExecPalette.PaleGold, modifier = Modifier.size(13.dp))
                    }
                    Text("منصة مدرستي الذكية", color = ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(if (isDarkMode) pill else card)
                        .border(1.dp, border, RoundedCornerShape(50)).testTag("onboarding_theme_toggle")
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleDarkMode() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode, null,
                        tint = if (isDarkMode) OnboardingExecPalette.PaleGold else primary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(if (isDarkMode) pill else card)
                        .border(1.dp, border, RoundedCornerShape(50)).testTag("skip_onboarding_button")
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onFinishOnboarding() }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("تخطي", color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = ink, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalPager(pagerState, Modifier.fillMaxWidth().weight(1f).testTag("onboarding_pager"), pageSpacing = 12.dp) { idx ->
                ExecSlidePageBody(slides[idx], isDarkMode, card, border, ink, sub, pill)
            }
            Spacer(Modifier.height(10.dp))
            ExecDotsRow(slides.size, pagerState.currentPage, isDarkMode, primary, border, sub)
            Spacer(Modifier.height(12.dp))
            ExecBottomActions(
                isFirst = pagerState.currentPage == 0, isLast = pagerState.currentPage == slides.lastIndex,
                card = card, border = border, ink = ink, primary = primary,
                onPrev = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                onNext = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); if (pagerState.currentPage == slides.lastIndex) onFinishOnboarding() else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ExecSlidePageBody(
    s: ExecOnboardingSlide, isDark: Boolean, card: Color, border: Color, ink: Color, sub: Color, pill: Color
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingExecutiveHeroCard(s.art, s.heroTop, s.heroBot, s.dot, isDark, height = 204.dp)
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(pill).border(0.9.dp, border, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(6.5.dp).clip(CircleShape).background(OnboardingExecPalette.GoldDot))
            Text(s.badge, color = ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(12.dp))
        Text(s.title, color = ink, fontSize = 20.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 27.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 6.dp))
        Spacer(Modifier.height(7.dp))
        Text(s.desc, color = sub, fontSize = 13.sp, lineHeight = 19.5.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 10.dp))
        Spacer(Modifier.height(16.dp))
        s.points.forEach { txt ->
            val iconBg = if (s.goldCheck) (if (isDark) Color(0xFF2D2712) else Color(0xFFFEF3C7)) else (if (isDark) Color(0xFF143A2F) else Color(0xFFE3EFEA))
            val iconFg = if (s.goldCheck) (if (isDark) OnboardingExecPalette.PaleGold else Color(0xFF0A2E24)) else (if (isDark) OnboardingExecPalette.EmeraldGlow else Color(0xFF065F46))
            Row(
                Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(14.dp))
                    .background(card).border(1.dp, border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(iconBg), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, null, tint = iconFg, modifier = Modifier.size(15.dp))
                }
                Text(txt, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp, modifier = Modifier.weight(1f))
            }
        }
    }
}
@Composable
private fun ExecDotsRow(count: Int, active: Int, isDark: Boolean, primary: Color, border: Color, sub: Color) {
    val activeBrush = Brush.horizontalGradient(if (isDark) listOf(Color(0xFF059669), OnboardingExecPalette.PaleGold) else listOf(Color(0xFF064E3B), Color(0xFFF59E0B)))
    val inactiveCol = if (isDark) Color(0xFF214037) else Color(0xFFB8CCC3)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(count) { i ->
                val isCur = i == active
                val w by animateDpAsState(if (isCur) 22.dp else 5.5.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dotW")
                Box(Modifier.width(w).height(5.5.dp).clip(RoundedCornerShape(50)).let { if (isCur) it.background(activeBrush) else it.background(inactiveCol) })
            }
        }
        Spacer(Modifier.width(10.dp))
        Text("\u200E${active + 1} / $count", color = sub, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(50)).border(0.8.dp, border, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
    }
}
@Composable
private fun ExecBottomActions(isFirst: Boolean, isLast: Boolean, card: Color, border: Color, ink: Color, primary: Color, onPrev: () -> Unit, onNext: () -> Unit) {
    val nextInter = remember { MutableInteractionSource() }; val nextDown by nextInter.collectIsPressedAsState()
    val nextScale by animateFloatAsState(if (nextDown) 0.97f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "ns")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!isFirst) {
            Row(
                Modifier.weight(0.35f).height(50.dp).clip(RoundedCornerShape(50)).background(card)
                    .border(1.dp, border, RoundedCornerShape(50)).testTag("onboarding_prev_button").clickable(onClick = onPrev),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = ink, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("السابق", color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        Row(
            Modifier.weight(if (isFirst) 1f else 0.65f).height(50.dp)
                .graphicsLayer { scaleX = nextScale; scaleY = nextScale }.clip(RoundedCornerShape(50)).background(primary)
                .testTag("start_now_button").clickable(interactionSource = nextInter, indication = null, onClick = onNext),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(if (isLast) "ابدأ الآن" else "التالي", transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "btnTxt") { label ->
                Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Spacer(Modifier.width(7.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = OnboardingExecPalette.PaleGold, modifier = Modifier.size(17.dp))
        }
    }
}
