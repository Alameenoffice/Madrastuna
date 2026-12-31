package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.example.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.*

private enum class HubHeroArt { ADMIN_GATE, TEACHER_BOOK, STUDENT_RISE, PARENT_SHIELD, CANTEEN_STORE, DRIVER_ROUTE }

private enum class HubCardIcon {
    MGMT, ADVISOR, STAFF, PRESENCE, CANTEEN, TRANSPORT,
    GRADES, HOMEWORK, ATTENDANCE, CHAT, CHAMPIONS, ALERTS
}

private enum class HubTone { EMERALD, TEAL, GOLD, BLUE }

private data class HubActionCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: HubCardIcon,
    val tone: HubTone,
    val hasLiveDot: Boolean = false,
    val onOpen: () -> Unit
)

private data class HubOasisItem(
    val id: String,
    val label: String,
    val kind: Int,
    val onOpen: () -> Unit
)

private data class HubPalette(
    val isDark: Boolean,
    val pageBg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val ink: Color,
    val subInk: Color,
    val pillBg: Color,
    val primaryBtn: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroBorder: Color,
    val goldStroke: Color
)

@Composable
private fun rememberHubPalette(): HubPalette {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) HubPalette(
            isDark = true, pageBg = Color(0xFF071612), cardBg = Color(0xFF0F241E),
            cardBorder = Color(0xFF1D3F35), ink = Color(0xFFECFDF5), subInk = Color(0xFF9EB5AC),
            pillBg = Color(0xFF123027), primaryBtn = RoyalGreen, heroStart = Color(0xFF064E3B),
            heroEnd = Color(0xFF042F24), heroBorder = GoldLight.copy(alpha = 0.55f), goldStroke = GoldLight
        ) else HubPalette(
            isDark = false, pageBg = Color(0xFFF2F7F5), cardBg = Color.White,
            cardBorder = Color(0xFFDCE7E2), ink = Color(0xFF0A2E24), subInk = Color(0xFF64748B),
            pillBg = Color(0xFFE3EFEA), primaryBtn = DeepForestGreen, heroStart = DeepForestGreen,
            heroEnd = DeepEmerald, heroBorder = GoldAccent.copy(alpha = 0.72f), goldStroke = GoldLight
        )
    }
}

private fun HubTone.accent(isDark: Boolean): Color = when (this) {
    HubTone.EMERALD -> if (isDark) Color(0xFF34D399) else DeepEmerald
    HubTone.TEAL -> if (isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E)
    HubTone.GOLD -> if (isDark) GoldLight else GoldDeep
    HubTone.BLUE -> if (isDark) Color(0xFF93C5FD) else InfoBlue
}

private fun HubTone.container(isDark: Boolean): Color = when (this) {
    HubTone.EMERALD -> if (isDark) Color(0xFF10372B) else Color(0xFFE7F6F0)
    HubTone.TEAL -> if (isDark) Color(0xFF113534) else Color(0xFFE6F4F3)
    HubTone.GOLD -> if (isDark) Color(0xFF38290C) else WarmGoldLight
    HubTone.BLUE -> if (isDark) Color(0xFF132A48) else Color(0xFFEBF3FE)
}

private fun buildHubRoleCards(
    user: UserAccount,
    presence: PlatformLivePresenceSummary,
    isDriver: Boolean,
    isCanteenOnly: Boolean,
    isTransportSub: Boolean,
    readingOn: Boolean,
    onNav: (AppSection) -> Unit,
    onAdvisor: () -> Unit,
    onMgmt: () -> Unit,
    onPresence: () -> Unit,
    onCanteen: () -> Unit,
    onWallet: () -> Unit,
    onAlerts: () -> Unit,
    onReading: () -> Unit,
    onClassic: () -> Unit
): List<HubActionCard> = when {
    user.role == UserRole.ADMIN -> listOf(
        HubActionCard("admin_mgmt", "مركز الإدارة", "اللوحة والتقارير", HubCardIcon.MGMT, HubTone.EMERALD, onOpen = onMgmt),
        HubActionCard("admin_advisor", "المستشار الذكي", "تحليل وتوجيه", HubCardIcon.ADVISOR, HubTone.BLUE, onOpen = onAdvisor),
        HubActionCard("admin_staff", "الكوادر والطلبة", "الحسابات والصفوف", HubCardIcon.STAFF, HubTone.TEAL) { onNav(AppSection.ADMIN_ACCOUNTS) },
        HubActionCard("admin_presence", "النشاط اللحظي", if (presence.activeNowCount > 0) "${presence.activeNowCount} متصل الآن" else "المتصلون الآن", HubCardIcon.PRESENCE, HubTone.EMERALD, hasLiveDot = true, onOpen = onPresence),
        HubActionCard("admin_canteen", "الحانوت والمحفظة", "البيع والرصيد", HubCardIcon.CANTEEN, HubTone.GOLD, onOpen = onCanteen),
        HubActionCard("admin_transport", "النقل المدرسي", "الخطوط والحافلات", HubCardIcon.TRANSPORT, HubTone.TEAL) { onNav(AppSection.SCHOOL_TRANSPORT) }
    )
    isDriver -> listOf(
        HubActionCard("driver_transport", "النقل المدرسي", "الماسح والرحلات", HubCardIcon.TRANSPORT, HubTone.EMERALD, onOpen = onClassic),
        HubActionCard("driver_schedule", "الجدول اليومي", "مواعيد الخطوط", HubCardIcon.HOMEWORK, HubTone.TEAL, onOpen = onClassic),
        HubActionCard("driver_alerts", "الإشعارات", "تنبيهات المدرسة", HubCardIcon.ALERTS, HubTone.GOLD, onOpen = onClassic)
    )
    isCanteenOnly -> listOf(
        HubActionCard("canteen_main", "نقطة البيع", "الحانوت المدرسي", HubCardIcon.CANTEEN, HubTone.GOLD, onOpen = onCanteen),
        HubActionCard("canteen_schedule", "الجدول", "مواعيد الدوام", HubCardIcon.HOMEWORK, HubTone.TEAL) { onNav(AppSection.SCHEDULE_HOMEWORK) },
        HubActionCard("canteen_alerts", "الإشعارات", "تنبيهات المدرسة", HubCardIcon.ALERTS, HubTone.BLUE, onOpen = onAlerts)
    )
    user.role == UserRole.TEACHER -> buildList {
        add(HubActionCard("teacher_attendance", "الحضور والغياب", "رصد اليوم", HubCardIcon.ATTENDANCE, HubTone.EMERALD) { onNav(AppSection.ATTENDANCE) })
        add(HubActionCard("teacher_homework", "الجدول والواجبات", "الحصص والمهام", HubCardIcon.HOMEWORK, HubTone.TEAL) { onNav(AppSection.SCHEDULE_HOMEWORK) })
        add(HubActionCard("teacher_grades", "الصفوف والدرجات", "الامتحانات والنتائج", HubCardIcon.GRADES, HubTone.GOLD) { onNav(AppSection.EXAMS_GRADES) })
        add(HubActionCard("teacher_chat", "التواصل المدرسي", "رسائل الأهل", HubCardIcon.CHAT, HubTone.BLUE) { onNav(AppSection.REPORTS_CHAT) })
        if (readingOn) add(HubActionCard("teacher_champions", "أبطال القراءة", "متابعة التميّز", HubCardIcon.CHAMPIONS, HubTone.GOLD, onOpen = onReading))
        add(HubActionCard("teacher_alerts", "التنبيهات الفورية", "إشعارات المدرسة", HubCardIcon.ALERTS, HubTone.EMERALD, onOpen = onAlerts))
    }
    else -> buildList {
        add(HubActionCard("stu_lessons", "الجدول والواجبات", "حصص اليوم", HubCardIcon.HOMEWORK, HubTone.TEAL) { onNav(AppSection.SCHEDULE_HOMEWORK) })
        add(HubActionCard("stu_grades", "الدرجات والتفوق", "النتائج والتقارير", HubCardIcon.GRADES, HubTone.EMERALD) { onNav(AppSection.EXAMS_GRADES) })
        add(HubActionCard("stu_attendance", "الحضور والمواظبة", "الدوام اليومي", HubCardIcon.ATTENDANCE, HubTone.EMERALD) { onNav(AppSection.ATTENDANCE) })
        add(HubActionCard("stu_canteen", "المحفظة الذكية", "رصيد الحانوت", HubCardIcon.CANTEEN, HubTone.GOLD, onOpen = onWallet))
        if (isTransportSub) add(HubActionCard("stu_transport", "النقل المدرسي", "خط الحافلة", HubCardIcon.TRANSPORT, HubTone.TEAL) { onNav(AppSection.SCHOOL_TRANSPORT) })
        add(HubActionCard("stu_alerts", "التنبيهات الفورية", "أخبار المدرسة", HubCardIcon.ALERTS, HubTone.BLUE, onOpen = onAlerts))
    }
}

@Composable
fun SmartWelcomeHubScreen(
    currentUser: UserAccount,
    schoolName: String,
    presenceSummary: PlatformLivePresenceSummary,
    canManageCanteen: Boolean,
    isStudentSubscribedToTransport: Boolean,
    isSmartHubPinned: Boolean,
    onOpenReadingOasis: () -> Unit,
    onNavigateSection: (AppSection) -> Unit,
    onOpenSmartAdvisor: () -> Unit,
    onOpenManagementCenter: () -> Unit,
    onOpenLivePresence: () -> Unit,
    onOpenCanteenPos: () -> Unit,
    onOpenStudentWallet: () -> Unit,
    onOpenNotifications: () -> Unit,
    onTogglePinAsDefault: (Boolean) -> Unit,
    onGoToClassicHome: () -> Unit,
    onOpenQuranOasis: () -> Unit = {},
    onOpenMathOasis: () -> Unit = {},
    onOpenEnglishOasis: () -> Unit = {},
    oasesConfig: com.example.model.SchoolOasesConfig = com.example.model.SchoolOasesConfig(),
    modifier: Modifier = Modifier
) {
    val pal = rememberHubPalette()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val isDriver = currentUser.isBusDriverAccount
    val isCanteenOnly = canManageCanteen && currentUser.role != UserRole.ADMIN && !isDriver
    val schoolLabel = schoolName.trim().ifBlank { "مدرستي الذكية" }
    val userLabel = currentUser.fullName.trim().ifBlank { currentUser.username.trim().ifBlank { "عضو المنصة" } }
    val roleLabel = when {
        isDriver -> "بوابة النقل المدرسي"
        currentUser.role == UserRole.ADMIN -> "بوابة المدير"
        isCanteenOnly -> "بوابة الحانوت المدرسي"
        currentUser.role == UserRole.TEACHER -> "بوابة المعلم"
        currentUser.role == UserRole.STUDENT -> "بوابة الطالب"
        currentUser.role == UserRole.PARENT -> "بوابة ولي الأمر"
        else -> "بوابة الكادر"
    }
    val heroSpec = when {
        currentUser.role == UserRole.ADMIN -> Triple(HubHeroArt.ADMIN_GATE, "بوابة القيادة المدرسية", "وصول موحّد ومباشر إلى جميع أنظمة المدرسة")
        isDriver -> Triple(HubHeroArt.DRIVER_ROUTE, "بوابة النقل المدرسي", "الماسح اليومي ومتابعة الخطوط والتنبيهات")
        isCanteenOnly -> Triple(HubHeroArt.CANTEEN_STORE, "بوابة الحانوت الذكي", "إدارة المبيعات اليومية والمقصف المدرسي")
        currentUser.role == UserRole.TEACHER -> Triple(HubHeroArt.TEACHER_BOOK, "بوابة المعلم الذكية", "حصصك وطلبتك وأدواتك التعليمية في مكان واحد")
        currentUser.role == UserRole.STUDENT -> Triple(HubHeroArt.STUDENT_RISE, "رحلتك التعليمية الذكية", "دروسك ومهامك اليومية وإنجازاتك في مكان واحد")
        currentUser.role == UserRole.PARENT -> Triple(HubHeroArt.PARENT_SHIELD, "بوابة متابعة الأبناء", "الحضور والدرجات والتواصل المدرسي المباشر")
        else -> Triple(HubHeroArt.ADMIN_GATE, "بوابة مدرستي الذكية", "وصول موحّد إلى خدمات المنصة التعليمية")
    }
    val cards = remember(currentUser, presenceSummary.activeNowCount, isDriver, isCanteenOnly, isStudentSubscribedToTransport, oasesConfig.readingOasisEnabled) {
        buildHubRoleCards(
            currentUser, presenceSummary, isDriver, isCanteenOnly, isStudentSubscribedToTransport, oasesConfig.readingOasisEnabled,
            onNavigateSection, onOpenSmartAdvisor, onOpenManagementCenter, onOpenLivePresence,
            onOpenCanteenPos, onOpenStudentWallet, onOpenNotifications, onOpenReadingOasis, onGoToClassicHome
        )
    }
    val oases = remember(oasesConfig, isDriver, isCanteenOnly, onOpenQuranOasis, onOpenReadingOasis, onOpenMathOasis, onOpenEnglishOasis) {
        if (isDriver || isCanteenOnly) emptyList() else buildList {
            if (oasesConfig.quranOasisEnabled) add(HubOasisItem("quran", "القرآن", 0, onOpenQuranOasis))
            if (oasesConfig.readingOasisEnabled) add(HubOasisItem("reading", "القراءة", 1, onOpenReadingOasis))
            if (oasesConfig.mathOasisEnabled) add(HubOasisItem("math", "الرياضيات", 2, onOpenMathOasis))
            if (oasesConfig.englishOasisEnabled) add(HubOasisItem("english", "الإنكليزية", 3, onOpenEnglishOasis))
        }
    }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enterA by animateFloatAsState(if (entered) 1f else 0f, tween(520, easing = FastOutSlowInEasing), label = "ea")
    val heroRise by animateFloatAsState(if (entered) 0f else 22f, spring(0.82f, Spring.StiffnessLow), label = "hr")
    val gridRise by animateFloatAsState(if (entered) 0f else 30f, spring(0.84f, Spring.StiffnessVeryLow), label = "gr")
    val inf = rememberInfiniteTransition(label = "hub_inf")
    val pulse by inf.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hp")
    val drift by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hd")
    val shimmer by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "hs")
    val liveText = if (presenceSummary.activeNowCount > 0) "${presenceSummary.activeNowCount} متصل الآن" else "متصل الآن"
    val (heroArt, heroTitle, heroSub) = heroSpec

    Box(modifier = modifier.fillMaxSize().background(pal.pageBg).testTag("smart_welcome_hub_screen")) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = enterA },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("أهلاً بك، $userLabel", color = pal.ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Surface(shape = CircleShape, color = pal.pillBg) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(GoldAccent))
                                Text("$schoolLabel • $roleLabel", color = if (pal.isDark) GoldLight else DeepForestGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onOpenLivePresence() },
                            shape = CircleShape, color = pal.cardBg, border = BorderStroke(1.dp, pal.cardBorder)
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(7.dp).graphicsLayer { val s = 0.85f + 0.3f * pulse; scaleX = s; scaleY = s; alpha = pulse }.clip(CircleShape).background(EmeraldAccent))
                                Text(liveText, color = pal.ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                        Surface(
                            modifier = Modifier.size(38.dp).clip(CircleShape).clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onOpenNotifications() },
                            shape = CircleShape, color = pal.cardBg, border = BorderStroke(1.dp, pal.cardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                HubCardIconCanvas(HubCardIcon.ALERTS, pal.ink, Modifier.size(18.dp))
                                Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(7.dp).clip(CircleShape).background(GoldAccent))
                            }
                        }
                    }
                }
                val heroInter = remember { MutableInteractionSource() }
                val heroPressed by heroInter.collectIsPressedAsState()
                val heroScale by animateFloatAsState(if (heroPressed) 0.98f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "hcs")
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cards.firstOrNull()?.onOpen?.invoke()
                    },
                    interactionSource = heroInter,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.2.dp, pal.heroBorder),
                    color = pal.heroStart,
                    modifier = Modifier.fillMaxWidth()
                        .graphicsLayer { alpha = enterA; translationY = heroRise * density; scaleX = heroScale; scaleY = heroScale }
                        .testTag("welcome_hub_hero_card")
                ) {
                    Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(pal.heroStart, pal.heroEnd)))) {
                        Canvas(Modifier.matchParentSize()) {
                            val sx = size.width * (-0.35f + 1.7f * shimmer)
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, pal.goldStroke.copy(alpha = 0.11f), Color.Transparent),
                                    start = Offset(sx - 90f, 0f), end = Offset(sx + 90f, size.height)
                                )
                            )
                        }
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HubHeroArtCanvas(heroArt, pal.goldStroke, drift, pulse, Modifier.fillMaxWidth().height(104.dp))
                            Text(heroTitle, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            Text(heroSub, color = Color(0xFFD1FAE5), fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().graphicsLayer { alpha = enterA; translationY = gridRise * density * 0.5f },
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الوصول السريع", color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${cards.size} ${if (currentUser.role == UserRole.ADMIN) "أنظمة متاحة" else "خدمات متاحة"}", color = pal.subInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { alpha = enterA; translationY = gridRise * density },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    cards.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { card ->
                                HubQuickCard(card, pal, pulse, Modifier.weight(1f)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    card.onOpen()
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (oases.isNotEmpty()) {
                    HubOasesStrip(
                        oases = oases,
                        pal = pal,
                        modifier = Modifier.graphicsLayer { alpha = enterA; translationY = gridRise * density }
                    ) { item ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        item.onOpen()
                    }
                }
            }
            val goInter = remember { MutableInteractionSource() }
            val goPressed by goInter.collectIsPressedAsState()
            val goScale by animateFloatAsState(if (goPressed) 0.97f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "gs")
            Column(
                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = enterA },
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onGoToClassicHome() },
                    interactionSource = goInter,
                    shape = CircleShape,
                    color = pal.primaryBtn,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                        .graphicsLayer { scaleX = goScale; scaleY = goScale }
                        .testTag("welcome_hub_go_classic_home_button")
                ) {
                    Row(
                        Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Text("الانتقال إلى الرئيسية", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                        HubChevronLeftVectorCanvas(tint = GoldLight, modifier = Modifier.size(14.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.clip(CircleShape)
                            .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onTogglePinAsDefault(!isSmartHubPinned) }
                            .padding(end = 6.dp)
                            .testTag("welcome_hub_pin_default_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Switch(
                            checked = isSmartHubPinned,
                            onCheckedChange = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onTogglePinAsDefault(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GoldLight,
                                checkedTrackColor = pal.primaryBtn,
                                uncheckedThumbColor = pal.subInk,
                                uncheckedTrackColor = pal.pillBg
                            ),
                            modifier = Modifier.graphicsLayer { scaleX = 0.78f; scaleY = 0.78f }
                                .testTag("welcome_hub_pin_default_switch")
                        )
                        Text("تثبيت كرئيسية", color = pal.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    Text("بوابة الافتتاح", color = pal.subInk, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun HubQuickCard(
    card: HubActionCard,
    pal: HubPalette,
    pulse: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val inter = remember { MutableInteractionSource() }
    val pressed by inter.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "qcs")
    val accent = card.tone.accent(pal.isDark)
    val tintBg = card.tone.container(pal.isDark)
    Surface(
        onClick = onClick,
        interactionSource = inter,
        shape = RoundedCornerShape(16.dp),
        color = pal.cardBg,
        border = BorderStroke(1.dp, pal.cardBorder),
        modifier = modifier.heightIn(min = 66.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .testTag("welcome_hub_feature_${card.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                HubCardIconCanvas(card.icon, accent, Modifier.size(19.dp))
                if (card.hasLiveDot) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(4.dp).size(6.dp)
                            .graphicsLayer { alpha = pulse }.clip(CircleShape).background(EmeraldAccent)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(card.title, color = pal.ink, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(card.subtitle, color = pal.subInk, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun HubOasesStrip(
    oases: List<HubOasisItem>,
    pal: HubPalette,
    modifier: Modifier = Modifier,
    onSelect: (HubOasisItem) -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("welcome_hub_oases_strip"),
        shape = RoundedCornerShape(16.dp),
        color = pal.cardBg,
        border = BorderStroke(1.dp, pal.heroBorder.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("الواحات", color = pal.ink, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
            Box(Modifier.width(1.dp).height(26.dp).background(pal.cardBorder))
            oases.forEach { item ->
                val accent = when (item.kind) {
                    0 -> if (pal.isDark) Color(0xFF34D399) else DeepEmerald
                    1 -> if (pal.isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E)
                    2 -> if (pal.isDark) GoldLight else GoldDeep
                    else -> if (pal.isDark) Color(0xFF93C5FD) else InfoBlue
                }
                val bg = when (item.kind) {
                    0 -> HubTone.EMERALD.container(pal.isDark)
                    1 -> HubTone.TEAL.container(pal.isDark)
                    2 -> HubTone.GOLD.container(pal.isDark)
                    else -> HubTone.BLUE.container(pal.isDark)
                }
                val inter = remember { MutableInteractionSource() }
                val pressed by inter.collectIsPressedAsState()
                val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "os")
                Surface(
                    onClick = { onSelect(item) },
                    interactionSource = inter,
                    shape = RoundedCornerShape(11.dp),
                    color = bg,
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.28f)),
                    modifier = Modifier.weight(1f).graphicsLayer { scaleX = scale; scaleY = scale }
                        .testTag("welcome_hub_oasis_${item.id}")
                ) {
                    Column(
                        Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        HubOasisMiniIconCanvas(item.kind, accent, Modifier.size(14.dp))
                        Text(item.label, color = pal.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubOasisMiniIconCanvas(kind: Int, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val st = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            0 -> {
                drawArc(tint, 35f, 290f, false, Offset(w * 0.14f, h * 0.12f), Size(w * 0.72f, h * 0.76f), style = st)
                drawLine(tint, Offset(w * 0.62f, h * 0.30f), Offset(w * 0.62f, h * 0.44f), st.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.55f, h * 0.37f), Offset(w * 0.69f, h * 0.37f), st.width, StrokeCap.Round)
            }
            1 -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.26f); quadraticTo(w * 0.26f, h * 0.14f, w * 0.1f, h * 0.26f)
                    lineTo(w * 0.1f, h * 0.78f); quadraticTo(w * 0.28f, h * 0.68f, w * 0.5f, h * 0.80f)
                    quadraticTo(w * 0.72f, h * 0.68f, w * 0.9f, h * 0.78f); lineTo(w * 0.9f, h * 0.26f)
                    quadraticTo(w * 0.74f, h * 0.14f, w * 0.5f, h * 0.26f); lineTo(w * 0.5f, h * 0.80f)
                }
                drawPath(p, tint, style = st)
            }
            2 -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.42f, h * 0.30f), st.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.29f, h * 0.17f), Offset(w * 0.29f, h * 0.43f), st.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.58f, h * 0.30f), Offset(w * 0.84f, h * 0.30f), st.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.70f), Offset(w * 0.42f, h * 0.70f), st.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.58f, h * 0.63f), Offset(w * 0.84f, h * 0.63f), st.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.58f, h * 0.79f), Offset(w * 0.84f, h * 0.79f), st.width, StrokeCap.Round)
            }
            else -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.16f); lineTo(w * 0.20f, h * 0.84f)
                    moveTo(w * 0.5f, h * 0.16f); lineTo(w * 0.80f, h * 0.84f)
                    moveTo(w * 0.31f, h * 0.60f); lineTo(w * 0.69f, h * 0.60f)
                }
                drawPath(p, tint, style = st)
            }
        }
    }
}

@Composable
private fun HubHeroArtCanvas(art: HubHeroArt, gold: Color, drift: Float, pulse: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = minOf(size.width / 220f, size.height / 104f)
        val cx = size.width / 2f; val cy = size.height / 2f + 4f * u
        val st = Stroke(2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val faint = Stroke(1.2f * u, cap = StrokeCap.Round)
        val soft = gold.copy(alpha = 0.28f + 0.16f * pulse); val wht = Color.White.copy(alpha = 0.88f)
        for (i in -1..1) {
            val ry = cy + i * 13f * u; val reach = (16f + (if (i == 0) 6f else 0f) + drift * 2f) * u
            drawLine(soft, Offset(cx - 64f * u, ry), Offset(cx - 64f * u - reach, ry + i * 5f * u), faint.width, StrokeCap.Round)
            drawLine(soft, Offset(cx + 64f * u, ry), Offset(cx + 64f * u + reach, ry + i * 5f * u), faint.width, StrokeCap.Round)
        }
        when (art) {
            HubHeroArt.ADMIN_GATE -> {
                val baseY = cy + 36f * u; val open = (4f + drift * 2.2f) * u
                drawLine(gold, Offset(cx - 50f * u, baseY), Offset(cx + 50f * u, baseY), st.width, StrokeCap.Round)
                drawArc(gold, 180f, 180f, false, Offset(cx - 32f * u, baseY - 62f * u), Size(64f * u, 64f * u), style = st)
                drawArc(wht, 180f, 180f, false, Offset(cx - 24f * u, baseY - 54f * u), Size(48f * u, 48f * u), style = faint)
                listOf(-1f, 1f).forEach { s ->
                    drawLine(gold, Offset(cx + s * 32f * u, baseY - 30f * u), Offset(cx + s * 32f * u, baseY), st.width, StrokeCap.Round)
                    val dx = cx + s * (22f * u - open * 0.4f); val ix = cx + s * (6f * u + open * 0.6f)
                    val p = Path().apply { moveTo(dx, baseY); lineTo(dx, baseY - 38f * u); lineTo(ix, baseY - 30f * u); lineTo(ix, baseY - 2f * u); close() }
                    drawPath(p, Color(0xFF064E3B).copy(alpha = 0.55f)); drawPath(p, gold, style = st)
                    drawCircle(gold, 1.8f * u, Offset(cx + s * (12f * u + open * 0.35f), baseY - 17f * u))
                }
                drawRoundRect(gold, Offset(cx - 6f * u, baseY - 68f * u), Size(12f * u, 7f * u), CornerRadius(2f * u), style = st)
            }
            HubHeroArt.TEACHER_BOOK -> {
                val by = cy + 32f * u; val ny = cy - 22f * u + drift * 2.5f * u
                val book = Path().apply {
                    moveTo(cx, by - 22f * u); cubicTo(cx - 18f * u, by - 30f * u, cx - 34f * u, by - 24f * u, cx - 38f * u, by - 20f * u)
                    lineTo(cx - 38f * u, by + 4f * u); cubicTo(cx - 28f * u, by - 2f * u, cx - 12f * u, by + 2f * u, cx, by + 6f * u)
                    cubicTo(cx + 12f * u, by + 2f * u, cx + 28f * u, by - 2f * u, cx + 38f * u, by + 4f * u)
                    lineTo(cx + 38f * u, by - 20f * u); cubicTo(cx + 34f * u, by - 24f * u, cx + 18f * u, by - 30f * u, cx, by - 22f * u); lineTo(cx, by + 6f * u)
                }
                drawPath(book, gold, style = st)
                for (i in 0..2) {
                    val ly = by - (15f - i * 6f) * u
                    drawLine(soft, Offset(cx - 30f * u, ly), Offset(cx - 8f * u, ly - 1.5f * u), faint.width, StrokeCap.Round)
                    drawLine(soft, Offset(cx + 8f * u, ly - 1.5f * u), Offset(cx + 30f * u, ly), faint.width, StrokeCap.Round)
                }
                val nib = Path().apply { moveTo(cx, ny - 16f * u); lineTo(cx + 9f * u, ny); lineTo(cx + 5f * u, ny + 9f * u); lineTo(cx - 5f * u, ny + 9f * u); lineTo(cx - 9f * u, ny); close() }
                drawPath(nib, wht, style = st); drawCircle(gold, 2.0f * u, Offset(cx, ny - 3f * u))
                drawArc(soft, 210f, 120f, false, Offset(cx - 48f * u, cy - 34f * u), Size(96f * u, 52f * u), style = faint)
            }
            HubHeroArt.STUDENT_RISE -> {
                val by = cy + 34f * u; val sy = cy - 22f * u + drift * 2.2f * u
                val book = Path().apply {
                    moveTo(cx, by - 14f * u); cubicTo(cx - 18f * u, by - 22f * u, cx - 34f * u, by - 16f * u, cx - 40f * u, by - 12f * u)
                    lineTo(cx - 40f * u, by + 2f * u); cubicTo(cx - 26f * u, by - 4f * u, cx - 12f * u, by - 1f * u, cx, by + 3f * u)
                    cubicTo(cx + 12f * u, by - 1f * u, cx + 26f * u, by - 4f * u, cx + 40f * u, by + 2f * u)
                    lineTo(cx + 40f * u, by - 12f * u); cubicTo(cx + 34f * u, by - 16f * u, cx + 18f * u, by - 22f * u, cx, by - 14f * u); lineTo(cx, by + 3f * u)
                }
                drawPath(book, gold, style = st)
                listOf(-18f, 0f, 18f).forEach { dx -> drawLine(soft, Offset(cx + dx * u, by - 14f * u), Offset(cx + dx * 0.35f * u, cy - 10f * u), faint.width, StrokeCap.Round) }
                val star = Path().apply {
                    for (i in 0..7) {
                        val r = if (i % 2 == 0) (11f + 2f * pulse) * u else 3.8f * u
                        val a = (-90.0 + i * 45.0) * PI / 180.0
                        val px = cx + (r * cos(a)).toFloat(); val py = sy + (r * sin(a)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }; close()
                }
                drawPath(star, wht, style = st)
            }
            HubHeroArt.PARENT_SHIELD -> {
                val sh = Path().apply {
                    moveTo(cx, cy - 34f * u); lineTo(cx + 32f * u, cy - 22f * u); lineTo(cx + 28f * u, cy + 8f * u)
                    cubicTo(cx + 24f * u, cy + 26f * u, cx + 10f * u, cy + 34f * u, cx, cy + 38f * u)
                    cubicTo(cx - 10f * u, cy + 34f * u, cx - 24f * u, cy + 26f * u, cx - 28f * u, cy + 8f * u)
                    lineTo(cx - 32f * u, cy - 22f * u); close()
                }
                drawPath(sh, gold, style = st)
                drawCircle(wht, 6f * u, Offset(cx - 8f * u, cy - 2f * u + drift * 1.5f * u), style = faint)
                drawCircle(wht, 4.5f * u, Offset(cx + 9f * u, cy + 2f * u + drift * 1.5f * u), style = faint)
                drawArc(wht, 180f, 180f, false, Offset(cx - 17f * u, cy + 6f * u), Size(18f * u, 16f * u), style = st)
                drawArc(wht, 180f, 180f, false, Offset(cx + 2f * u, cy + 9f * u), Size(14f * u, 13f * u), style = st)
            }
            HubHeroArt.CANTEEN_STORE -> {
                drawRoundRect(gold, Offset(cx - 34f * u, cy - 2f * u), Size(68f * u, 34f * u), CornerRadius(6f * u), style = st)
                val roof = Path().apply { moveTo(cx - 42f * u, cy - 2f * u); lineTo(cx - 32f * u, cy - 24f * u); lineTo(cx + 32f * u, cy - 24f * u); lineTo(cx + 42f * u, cy - 2f * u); close() }
                drawPath(roof, wht, style = st); drawCircle(gold, (10f + 1.5f * pulse) * u, Offset(cx, cy + 15f * u), style = st)
                drawLine(gold, Offset(cx - 4f * u, cy + 15f * u), Offset(cx + 4f * u, cy + 15f * u), faint.width, StrokeCap.Round)
            }
            HubHeroArt.DRIVER_ROUTE -> {
                drawRoundRect(gold, Offset(cx - 28f * u, cy - 26f * u), Size(56f * u, 38f * u), CornerRadius(8f * u), style = st)
                drawRoundRect(wht, Offset(cx - 20f * u, cy - 18f * u), Size(40f * u, 16f * u), CornerRadius(4f * u), style = faint)
                drawCircle(gold, 4f * u, Offset(cx - 15f * u, cy + 14f * u), style = st); drawCircle(gold, 4f * u, Offset(cx + 15f * u, cy + 14f * u), style = st)
                drawArc(soft, 200f, 140f, false, Offset(cx - 46f * u, cy + 18f * u), Size(92f * u, 28f * u), style = st)
                drawCircle(EmeraldAccent, (3.2f + pulse * 1.4f) * u, Offset(cx + drift * 22f * u, cy + 20f * u))
            }
        }
    }
}

@Composable
private fun HubCardIconCanvas(icon: HubCardIcon, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height; val sw = 1.7.dp.toPx()
        val st = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (icon) {
            HubCardIcon.MGMT -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), CornerRadius(w * 0.14f), style = st)
                drawLine(tint, Offset(w * 0.32f, h * 0.68f), Offset(w * 0.32f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.68f), Offset(w * 0.50f, h * 0.34f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.68f), Offset(w * 0.68f, h * 0.44f), sw, StrokeCap.Round)
            }
            HubCardIcon.ADVISOR -> {
                val p = Path().apply {
                    moveTo(w * 0.46f, h * 0.14f); lineTo(w * 0.55f, h * 0.41f); lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.55f, h * 0.59f); lineTo(w * 0.46f, h * 0.86f); lineTo(w * 0.37f, h * 0.59f)
                    lineTo(w * 0.10f, h * 0.50f); lineTo(w * 0.37f, h * 0.41f); close()
                }
                drawPath(p, tint, style = st)
                drawCircle(tint, sw * 0.75f, Offset(w * 0.80f, h * 0.22f))
            }
            HubCardIcon.STAFF -> {
                drawCircle(tint, w * 0.15f, Offset(w * 0.38f, h * 0.32f), style = st)
                drawArc(tint, 180f, 180f, false, Offset(w * 0.12f, h * 0.54f), Size(w * 0.52f, h * 0.42f), style = st)
                drawCircle(tint, w * 0.11f, Offset(w * 0.70f, h * 0.38f), style = st)
                drawArc(tint, 200f, 140f, false, Offset(w * 0.54f, h * 0.58f), Size(w * 0.34f, h * 0.32f), style = st)
            }
            HubCardIcon.PRESENCE -> {
                drawCircle(tint, w * 0.09f, Offset(w * 0.50f, h * 0.50f))
                drawArc(tint, 130f, 100f, false, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.48f), style = st)
                drawArc(tint, -50f, 100f, false, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.48f), style = st)
                drawArc(tint, 135f, 90f, false, Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), style = st)
                drawArc(tint, -45f, 90f, false, Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), style = st)
            }
            HubCardIcon.CANTEEN -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.54f), CornerRadius(w * 0.14f), style = st)
                drawLine(tint, Offset(w * 0.20f, h * 0.26f), Offset(w * 0.72f, h * 0.16f), sw, StrokeCap.Round)
                drawRoundRect(tint, Offset(w * 0.58f, h * 0.44f), Size(w * 0.30f, h * 0.20f), CornerRadius(w * 0.07f), style = st)
                drawCircle(tint, sw * 0.65f, Offset(w * 0.68f, h * 0.54f))
            }
            HubCardIcon.TRANSPORT -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.16f), Size(w * 0.64f, h * 0.60f), CornerRadius(w * 0.14f), style = st)
                drawRoundRect(tint, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.22f), CornerRadius(w * 0.06f), style = st)
                drawCircle(tint, sw * 0.7f, Offset(w * 0.32f, h * 0.62f))
                drawCircle(tint, sw * 0.7f, Offset(w * 0.68f, h * 0.62f))
                drawLine(tint, Offset(w * 0.30f, h * 0.76f), Offset(w * 0.30f, h * 0.86f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, h * 0.76f), Offset(w * 0.70f, h * 0.86f), sw, StrokeCap.Round)
            }
            HubCardIcon.GRADES -> {
                drawRoundRect(tint, Offset(w * 0.20f, h * 0.12f), Size(w * 0.60f, h * 0.76f), CornerRadius(w * 0.10f), style = st)
                drawLine(tint, Offset(w * 0.34f, h * 0.34f), Offset(w * 0.66f, h * 0.34f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.70f), Offset(w * 0.54f, h * 0.70f), sw, StrokeCap.Round)
            }
            HubCardIcon.HOMEWORK -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.22f), Size(w * 0.72f, h * 0.64f), CornerRadius(w * 0.12f), style = st)
                drawLine(tint, Offset(w * 0.14f, h * 0.42f), Offset(w * 0.86f, h * 0.42f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.28f), sw, StrokeCap.Round)
                drawCircle(tint, sw * 0.65f, Offset(w * 0.36f, h * 0.60f))
                drawCircle(tint, sw * 0.65f, Offset(w * 0.64f, h * 0.60f))
            }
            HubCardIcon.ATTENDANCE -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.68f), CornerRadius(w * 0.11f), style = st)
                drawRoundRect(tint, Offset(w * 0.35f, h * 0.11f), Size(w * 0.30f, h * 0.13f), CornerRadius(w * 0.05f), style = st)
                val ck = Path().apply { moveTo(w * 0.33f, h * 0.56f); lineTo(w * 0.45f, h * 0.68f); lineTo(w * 0.69f, h * 0.42f) }
                drawPath(ck, tint, style = st)
            }
            HubCardIcon.CHAT -> {
                val b = Path().apply {
                    moveTo(w * 0.18f, h * 0.20f); lineTo(w * 0.82f, h * 0.20f); lineTo(w * 0.82f, h * 0.66f)
                    lineTo(w * 0.42f, h * 0.66f); lineTo(w * 0.22f, h * 0.84f); lineTo(w * 0.22f, h * 0.66f)
                    lineTo(w * 0.18f, h * 0.66f); close()
                }
                drawPath(b, tint, style = st)
                drawLine(tint, Offset(w * 0.34f, h * 0.38f), Offset(w * 0.66f, h * 0.38f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.54f, h * 0.52f), sw, StrokeCap.Round)
            }
            HubCardIcon.CHAMPIONS -> {
                drawCircle(tint, w * 0.24f, Offset(w * 0.50f, h * 0.38f), style = st)
                drawCircle(tint, sw * 0.7f, Offset(w * 0.50f, h * 0.38f))
                val r = Path().apply {
                    moveTo(w * 0.36f, h * 0.58f); lineTo(w * 0.28f, h * 0.88f); lineTo(w * 0.44f, h * 0.78f)
                    moveTo(w * 0.64f, h * 0.58f); lineTo(w * 0.72f, h * 0.88f); lineTo(w * 0.56f, h * 0.78f)
                }
                drawPath(r, tint, style = st)
            }
            HubCardIcon.ALERTS -> {
                val bl = Path().apply {
                    moveTo(w * 0.20f, h * 0.68f); lineTo(w * 0.28f, h * 0.38f)
                    cubicTo(w * 0.30f, h * 0.16f, w * 0.70f, h * 0.16f, w * 0.72f, h * 0.38f)
                    lineTo(w * 0.80f, h * 0.68f); close()
                }
                drawPath(bl, tint, style = st)
                drawArc(tint, 10f, 160f, false, Offset(w * 0.40f, h * 0.70f), Size(w * 0.20f, h * 0.16f), style = st)
            }
        }
    }
}

@Composable
private fun HubChevronLeftVectorCanvas(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply { moveTo(w * 0.64f, h * 0.20f); lineTo(w * 0.32f, h * 0.50f); lineTo(w * 0.64f, h * 0.80f) }
        drawPath(p, tint, style = Stroke(2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HubPinStarVectorCanvas(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val outerR = size.minDimension * 0.44f; val innerR = size.minDimension * 0.20f
        val p = Path().apply {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = (-90.0 + i * 36.0) * PI / 180.0
                val px = cx + (r * cos(a)).toFloat(); val py = cy + (r * sin(a)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }; close()
        }
        drawPath(p, tint, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HubClassicGridVectorCanvas(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val cell = w * 0.36f; val gap = w * 0.14f; val start = w * 0.07f
        val st = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        listOf(Offset(start, start), Offset(start + cell + gap, start), Offset(start, start + cell + gap), Offset(start + cell + gap, start + cell + gap)).forEach {
            drawRoundRect(tint, it, Size(cell, cell), CornerRadius(4f, 4f), style = st)
        }
    }
}

@Composable
fun PlatformInterfaceCustomizationCard(
    isSmartHubDefault: Boolean,
    onOpenSmartWelcomeHub: () -> Unit,
    onToggleSmartHubDefault: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colorScheme.primary.copy(alpha = 0.12f),
                spotColor = colorScheme.primary.copy(alpha = 0.10f)
            )
            .testTag("settings_platform_interface_customization_card"),
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surface,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    colorScheme.primary.copy(alpha = 0.40f),
                    colorScheme.tertiary.copy(alpha = 0.32f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        HubPinStarVectorCanvas(
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "تخصيص واجهة المنصة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "تحكّم بواجهة البداية المفضلة لحسابك على جميع أجهزتك",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            // Button: Open Interactive Interface anytime
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .clickable(onClick = onOpenSmartWelcomeHub)
                    .testTag("settings_open_smart_welcome_hub_button"),
                shape = RoundedCornerShape(15.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    colorScheme.primary,
                                    DeepEmerald,
                                    colorScheme.primary
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HubClassicGridVectorCanvas(
                            tint = GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "فتح الواجهة التفاعلية",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Switch: Set Interactive Interface as default startup screen
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onToggleSmartHubDefault(!isSmartHubDefault) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSmartHubDefault) {
                    colorScheme.primaryContainer.copy(alpha = 0.42f)
                } else {
                    colorScheme.surfaceVariant.copy(alpha = 0.48f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSmartHubDefault) colorScheme.primary.copy(alpha = 0.42f) else colorScheme.outline.copy(alpha = 0.30f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "اعتماد الواجهة التفاعلية عند فتح التطبيق",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = if (isSmartHubDefault) {
                                "مفعّل — يفتح التطبيق على الواجهة التفاعلية مع زر انتقال سريع إلى الرئيسية"
                            } else {
                                "متوقف — يفتح التطبيق على الرئيسية مباشرة"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isSmartHubDefault,
                        onCheckedChange = onToggleSmartHubDefault,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colorScheme.primary
                        ),
                        modifier = Modifier.testTag("settings_default_smart_hub_switch")
                    )
                }
            }
        }
    }
}
